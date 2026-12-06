package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object DataJellyTools {
    private fun dt(
        id: String,
        title: String,
        subtitle: String,
        kw: List<String>,
        fields: List<ToolField>,
        action: String = "Process",
        exec: (Map<String, String>) -> ToolResultOutput
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.DATA, kw, fields = fields, actionLabel = action, execute = exec)

    private fun parseCsvRows(raw: String, delim: Char = ','): List<List<String>> {
        return ToolExec.lines(raw.trim()).filter { it.isNotBlank() }.map { line ->
            val out = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuotes = false
            for (ch in line) {
                when {
                    ch == '"' -> inQuotes = !inQuotes
                    ch == delim && !inQuotes -> { out.add(cur.toString().trim()); cur.clear() }
                    else -> cur.append(ch)
                }
            }
            out.add(cur.toString().trim())
            out
        }
    }

    val all: List<UtilityToolDef> = listOf(
        // 1
        dt("data_csv_to_json", "CSV to JSON Converter", "Convert CSV rows with headers into clean JSON array", listOf("csv", "json", "convert"),
            listOf(ToolField.TextField("csv", "CSV Data", "name,role,score\nAli,Dev,96\nSara,Design,92", "name,role,score\nAli,Dev,96\nSara,Design,92", false, 4))) { m ->
            val rows = parseCsvRows(ToolExec.str(m, "csv"))
            if (rows.size < 2) return@dt ToolExec.err("Provide header + at least 1 data row")
            val headers = rows.first()
            val arr = JSONArray()
            rows.drop(1).forEach { r ->
                val obj = JSONObject()
                headers.forEachIndexed { idx, h -> obj.put(h.ifBlank { "col$idx" }, r.getOrElse(idx) { "" }) }
                arr.put(obj)
            }
            val out = arr.toString(2)
            ToolResultOutput("${arr.length()} JSON records", detailText = out, copyText = out)
        },
        // 2
        dt("data_json_to_csv", "JSON Array to CSV Converter", "Flatten JSON object array into downloadable CSV", listOf("json", "csv", "export"),
            listOf(ToolField.TextField("json", "JSON Array", "[{\"name\":\"Ali\",\"score\":96},{\"name\":\"Sara\",\"score\":92}]", "[{\"name\":\"Ali\",\"score\":96},{\"name\":\"Sara\",\"score\":92}]", false, 4))) { m ->
            val arr = runCatching { JSONArray(ToolExec.str(m, "json").trim()) }.getOrElse { return@dt ToolExec.err("Enter a JSON array of objects") }
            if (arr.length() == 0) return@dt ToolExec.err("JSON array is empty")
            val keys = linkedSetOf<String>()
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.keys()?.forEach { keys.add(it) }
            val cols = keys.toList()
            val csv = buildString {
                appendLine(cols.joinToString(","))
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    appendLine(cols.joinToString(",") { k ->
                        val v = obj.opt(k)?.toString() ?: ""
                        if (',' in v || '"' in v) "\"${v.replace("\"", "\"\"")}\"" else v
                    })
                }
            }.trim()
            ToolResultOutput("${arr.length()} CSV rows", detailText = csv, copyText = csv)
        },
        // 3
        dt("data_csv_to_tsv", "CSV ↔ TSV Tab Converter", "Swap delimiters between comma-separated and tab-separated text", listOf("csv", "tsv", "tab"),
            listOf(
                ToolField.TextField("v", "Input", "a,b,c\n1,2,3", "a,b,c\n1,2,3", false, 3),
                ToolField.ChoiceField("dir", "Direction", listOf("CSV -> TSV", "TSV -> CSV"), 0)
            )) { m ->
            val toTsv = ToolExec.str(m, "dir").startsWith("CSV")
            val rows = parseCsvRows(ToolExec.str(m, "v"), if (toTsv) ',' else '\t')
            val sep = if (toTsv) "\t" else ","
            val out = rows.joinToString("\n") { it.joinToString(sep) }
            ToolResultOutput("${rows.size} rows converted", detailText = out, copyText = out)
        },
        // 4
        dt("data_csv_to_md", "CSV to Markdown Table", "Format CSV rows into aligned Markdown pipe tables", listOf("csv", "markdown", "table"),
            listOf(ToolField.TextField("csv", "CSV", "Tool,Category,Status\nCompressor,Images,Ready\nQR,Utilities,Ready", "Tool,Category,Status\nCompressor,Images,Ready\nQR,Utilities,Ready", false, 4))) { m ->
            val rows = parseCsvRows(ToolExec.str(m, "csv"))
            if (rows.isEmpty()) return@dt ToolExec.err("Provide CSV lines")
            val h = rows.first()
            val out = buildString {
                appendLine("| ${h.joinToString(" | ")} |")
                appendLine("| ${h.joinToString(" | ") { "---" }} |")
                rows.drop(1).forEach { r -> appendLine("| ${h.indices.joinToString(" | ") { r.getOrElse(it) { "" } }} |") }
            }.trim()
            ToolResultOutput("Markdown table (${rows.size} rows)", detailText = out, copyText = out)
        },
        // 5
        dt("data_csv_column", "CSV Column Extractor", "Extract a single column (by 1-based index) from CSV data", listOf("csv", "column", "extract"),
            listOf(
                ToolField.TextField("csv", "CSV", "id,email,plan\n1,a@ex.com,pro\n2,b@ex.com,free", "id,email,plan\n1,a@ex.com,pro\n2,b@ex.com,free", false, 4),
                ToolField.NumberField("col", "Column # (1-based)", "2", "2", false)
            )) { m ->
            val idx = (ToolExec.intVal(m, "col", 1) - 1).coerceAtLeast(0)
            val rows = parseCsvRows(ToolExec.str(m, "csv"))
            val out = rows.mapNotNull { it.getOrNull(idx) }.joinToString("\n")
            ToolResultOutput("Extracted column ${idx + 1}", detailText = out, copyText = out)
        },
        // 6
        dt("data_csv_filter", "CSV Row Search & Filter", "Keep header + CSV rows matching keyword", listOf("csv", "filter", "search"),
            listOf(
                ToolField.TextField("csv", "CSV", "name,city,status\nAli,Lahore,paid\nZain,Karachi,due\nSara,Lahore,paid", "name,city,status\nAli,Lahore,paid\nZain,Karachi,due", false, 4),
                ToolField.TextField("q", "Match Keyword", "paid", "paid")
            )) { m ->
            val lines = ToolExec.lines(ToolExec.str(m, "csv").trim()).filter { it.isNotBlank() }
            val q = ToolExec.str(m, "q")
            if (lines.isEmpty()) return@dt ToolExec.err("Enter CSV lines")
            val matches = listOf(lines.first()) + lines.drop(1).filter { it.contains(q, ignoreCase = true) }
            val out = matches.joinToString("\n")
            ToolResultOutput("${matches.size - 1} matching rows", detailText = out, copyText = out)
        },
        // 7
        dt("data_json_flatten", "JSON Flattener (Dot Notation)", "Flatten nested JSON objects into dot.path=value keys", listOf("json", "flatten", "keys"),
            listOf(ToolField.TextField("json", "JSON Object", "{\"user\":{\"name\":\"Ali\",\"prefs\":{\"theme\":\"light\"}}}", "{\"user\":{\"name\":\"Ali\",\"prefs\":{\"theme\":\"light\"}}}", false, 4))) { m ->
            val obj = runCatching { JSONObject(ToolExec.str(m, "json").trim()) }.getOrElse { return@dt ToolExec.err("Enter a JSON object") }
            val flat = linkedMapOf<String, String>()
            fun walk(prefix: String, v: Any?) {
                when (v) {
                    is JSONObject -> v.keys().forEach { k -> walk(if (prefix.isEmpty()) k else "$prefix.$k", v.opt(k)) }
                    is JSONArray -> for (i in 0 until v.length()) walk("$prefix[$i]", v.opt(i))
                    else -> flat[prefix] = v?.toString() ?: "null"
                }
            }
            walk("", obj)
            val out = flat.entries.joinToString("\n") { "${it.key} = ${it.value}" }
            ToolResultOutput("${flat.size} flat keys", detailText = out, copyText = out)
        },
        // 8
        dt("data_json_sort_keys", "JSON Alphabetical Key Sorter", "Sort JSON keys A->Z recursively for clean diffs", listOf("json", "sort", "keys"),
            listOf(ToolField.TextField("json", "JSON", "{\"z\":1,\"a\":2,\"m\":{\"d\":4,\"b\":2}}", "{\"z\":1,\"a\":2,\"m\":{\"d\":4,\"b\":2}}", false, 3))) { m ->
            fun sortAny(v: Any?): Any? = when (v) {
                is JSONObject -> JSONObject().apply {
                    v.keys().asSequence().toList().sorted().forEach { k -> put(k, sortAny(v.opt(k))) }
                }
                is JSONArray -> JSONArray().apply {
                    for (i in 0 until v.length()) put(sortAny(v.opt(i)))
                }
                else -> v
            }
            val parsed = runCatching { JSONTokener(ToolExec.str(m, "json").trim()).nextValue() }.getOrElse { return@dt ToolExec.err("Invalid JSON") }
            val out = when (val sorted = sortAny(parsed)) {
                is JSONObject -> sorted.toString(2)
                is JSONArray -> sorted.toString(2)
                else -> sorted.toString()
            }
            ToolResultOutput("Sorted JSON keys", detailText = out, copyText = out)
        },
        // 9
        dt("data_kv_to_json", "Key=Value / YAML-Lite to JSON", "Convert simple key: value or key=value pairs into JSON", listOf("yaml", "properties", "json"),
            listOf(ToolField.TextField("kv", "Key/Value Lines", "name: Rare Tools\nversion: 2.0\nonlineOnly: true", "name: Rare Tools\nversion: 2.0\nonlineOnly: true", false, 4))) { m ->
            val obj = JSONObject()
            ToolExec.lines(ToolExec.str(m, "kv")).forEach { line ->
                val clean = line.trim()
                if (clean.isEmpty() || clean.startsWith("#")) return@forEach
                val sep = if (":" in clean) ':' else '='
                val idx = clean.indexOf(sep)
                if (idx > 0) {
                    val k = clean.substring(0, idx).trim()
                    val vRaw = clean.substring(idx + 1).trim()
                    val v: Any = vRaw.toLongOrNull() ?: vRaw.toDoubleOrNull() ?: if (vRaw == "true" || vRaw == "false") vRaw.toBoolean() else vRaw
                    obj.put(k, v)
                }
            }
            val out = obj.toString(2)
            ToolResultOutput("${obj.length()} JSON fields", detailText = out, copyText = out)
        },
        // 10
        dt("data_csv_to_sql", "CSV to SQL INSERT Generator", "Turn CSV table rows into parameterized SQL INSERT statements", listOf("sql", "insert", "csv", "database"),
            listOf(
                ToolField.TextField("tbl", "Table Name", "users", "users"),
                ToolField.TextField("csv", "CSV", "name,email\nAli,ali@rare.app\nSara,sara@rare.app", "name,email\nAli,ali@rare.app\nSara,sara@rare.app", false, 4)
            ), "Generate SQL") { m ->
            val rows = parseCsvRows(ToolExec.str(m, "csv"))
            if (rows.size < 2) return@dt ToolExec.err("Provide header + data rows")
            val tbl = ToolExec.str(m, "tbl", "items")
            val cols = rows.first().joinToString(", ")
            val sql = rows.drop(1).joinToString("\n") { r ->
                val vals = rows.first().indices.joinToString(", ") { i ->
                    val raw = r.getOrElse(i) { "" }
                    if (raw.toDoubleOrNull() != null) raw else "'${raw.replace("'", "''")}'"
                }
                "INSERT INTO $tbl ($cols) VALUES ($vals);"
            }
            ToolResultOutput("${rows.size - 1} SQL statements", detailText = sql, copyText = sql)
        },
        // 11
        dt("data_desc_stats", "Descriptive Statistics Analyzer", "Calculate mean, median, mode, min, max, sum & std dev", listOf("stats", "mean", "median", "stddev"),
            listOf(ToolField.TextField("nums", "Numbers", "12, 15, 18, 22, 22, 27, 34", "12, 15, 18, 22, 22, 27, 34", false, 3)), "Analyze") { m ->
            val xs = ToolExec.numList(ToolExec.str(m, "nums"))
            if (xs.isEmpty()) return@dt ToolExec.err("Enter numbers")
            val sorted = xs.sorted()
            val mean = xs.average()
            val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
            val variance = xs.sumOf { (it - mean).pow(2) } / xs.size
            val sd = sqrt(variance)
            val mode = xs.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: xs.first()
            ToolResultOutput("Mean: ${ToolExec.fmt(mean)}", metrics = listOf(
                ToolResultMetric("Median", ToolExec.fmt(median)),
                ToolResultMetric("Mode", ToolExec.fmt(mode)),
                ToolResultMetric("Std Dev", ToolExec.fmt(sd)),
                ToolResultMetric("Sum", ToolExec.fmt(xs.sum())),
                ToolResultMetric("Range", "${ToolExec.fmt(sorted.first())} – ${ToolExec.fmt(sorted.last())}")
            ))
        },
        // 12
        dt("data_quartiles_iqr", "Quartiles (Q1/Q2/Q3) & Outlier IQR", "Find Q1, Q3, Interquartile Range & outlier fences", listOf("iqr", "quartile", "outliers", "box plot"),
            listOf(ToolField.TextField("nums", "Dataset", "10, 14, 15, 18, 21, 24, 29, 85", "10, 14, 15, 18, 21, 24, 29, 85", false, 2)), "Analyze") { m ->
            val s = ToolExec.numList(ToolExec.str(m, "nums")).sorted()
            if (s.size < 4) return@dt ToolExec.err("Enter at least 4 numbers")
            fun med(list: List<Double>) = if (list.size % 2 == 1) list[list.size / 2] else (list[list.size / 2 - 1] + list[list.size / 2]) / 2.0
            val q1 = med(s.subList(0, s.size / 2))
            val q3 = med(s.subList((s.size + 1) / 2, s.size))
            val iqr = q3 - q1
            val low = q1 - 1.5 * iqr
            val high = q3 + 1.5 * iqr
            val outliers = s.filter { it < low || it > high }
            ToolResultOutput("IQR = ${ToolExec.fmt(iqr)}", metrics = listOf(
                ToolResultMetric("Q1 / Q3", "${ToolExec.fmt(q1)} / ${ToolExec.fmt(q3)}"),
                ToolResultMetric("Outliers", if (outliers.isEmpty()) "None" else outliers.joinToString { ToolExec.fmt(it) })
            ))
        },
        // 13
        dt("data_linear_reg", "Linear Regression (y = mx + b & R²)", "Fit least-squares trendline across X & Y pairs", listOf("regression", "trendline", "r2", "slope"),
            listOf(
                ToolField.TextField("x", "X values", "1, 2, 3, 4, 5", "1, 2, 3, 4, 5"),
                ToolField.TextField("y", "Y values", "2.1, 3.9, 6.2, 7.8, 10.1", "2.1, 3.9, 6.2, 7.8, 10.1")
            ), "Fit Line") { m ->
            val xs = ToolExec.numList(ToolExec.str(m, "x"))
            val ys = ToolExec.numList(ToolExec.str(m, "y"))
            val n = minOf(xs.size, ys.size)
            if (n < 2) return@dt ToolExec.err("Need at least 2 (X,Y) pairs")
            val mx = xs.take(n).average()
            val my = ys.take(n).average()
            var num = 0.0; var denX = 0.0; var denY = 0.0
            for (i in 0 until n) {
                val dx = xs[i] - mx; val dy = ys[i] - my
                num += dx * dy; denX += dx * dx; denY += dy * dy
            }
            val slope = if (denX == 0.0) 0.0 else num / denX
            val intercept = my - slope * mx
            val r = if (denX * denY == 0.0) 0.0 else num / sqrt(denX * denY)
            ToolResultOutput("y = ${ToolExec.fmt(slope, 3)}x + ${ToolExec.fmt(intercept, 3)}", metrics = listOf(
                ToolResultMetric("R²", ToolExec.fmt(r * r, 4)),
                ToolResultMetric("Correlation r", ToolExec.fmt(r, 4))
            ))
        },
        // 14
        dt("data_zscore_norm", "Z-Score & Min-Max Normalizer", "Standardize numbers into Z-scores and 0..1 normalized range", listOf("zscore", "normalize", "ml"),
            listOf(ToolField.TextField("nums", "Numbers", "10, 20, 30, 40, 50", "10, 20, 30, 40, 50")), "Normalize") { m ->
            val xs = ToolExec.numList(ToolExec.str(m, "nums"))
            if (xs.size < 2) return@dt ToolExec.err("Enter at least 2 numbers")
            val mean = xs.average()
            val sd = sqrt(xs.sumOf { (it - mean).pow(2) } / xs.size).coerceAtLeast(1e-9)
            val min = xs.min(); val span = (xs.max() - min).coerceAtLeast(1e-9)
            val d = xs.joinToString("\n") { x ->
                "${ToolExec.fmt(x)} -> Z=${ToolExec.fmt((x - mean) / sd, 2)}, MinMax=${ToolExec.fmt((x - min) / span, 2)}"
            }
            ToolResultOutput("${xs.size} values normalized", detailText = d, copyText = d)
        },
        // 15
        dt("data_weighted_avg", "Weighted Average Calculator", "Compute weighted score from comma-separated value:weight pairs", listOf("weighted", "average", "gpa"),
            listOf(ToolField.TextField("pairs", "Value:Weight pairs", "90:3, 85:4, 95:2", "90:3, 85:4, 95:2"))) { m ->
            var wSum = 0.0; var vSum = 0.0
            ToolExec.str(m, "pairs").split(",", "\n").forEach { item ->
                val p = item.trim().split(":")
                if (p.size == 2) {
                    val v = p[0].trim().toDoubleOrNull(); val w = p[1].trim().toDoubleOrNull()
                    if (v != null && w != null) { vSum += v * w; wSum += w }
                }
            }
            if (wSum == 0.0) return@dt ToolExec.err("Use value:weight pairs")
            ToolResultOutput("Weighted Avg: ${ToolExec.fmt(vSum / wSum, 3)}", metrics = listOf(ToolResultMetric("Total Weight", ToolExec.fmt(wSum))))
        },
        // 16
        dt("data_moving_avg", "Simple Moving Average (SMA)", "Smooth time-series numbers with an N-period rolling window", listOf("sma", "moving average", "series"),
            listOf(
                ToolField.TextField("nums", "Series", "10, 12, 15, 14, 18, 22, 25", "10, 12, 15, 14, 18, 22, 25"),
                ToolField.NumberField("w", "Window Size", "3", "3", false)
            )) { m ->
            val xs = ToolExec.numList(ToolExec.str(m, "nums"))
            val w = ToolExec.intVal(m, "w", 3).coerceIn(1, xs.size.coerceAtLeast(1))
            if (xs.size < w) return@dt ToolExec.err("Need at least $w values")
            val sma = (0..xs.size - w).map { i -> xs.subList(i, i + w).average() }
            val txt = sma.joinToString(", ") { ToolExec.fmt(it, 2) }
            ToolResultOutput("${sma.size} SMA(${w}) points", detailText = txt, copyText = txt)
        },
        // 17
        dt("data_freq_pivot", "Frequency Table & Pivot Counter", "Count unique occurrences & percentages in any text list", listOf("frequency", "pivot", "count"),
            listOf(ToolField.TextField("items", "Items (line/comma)", "Apple, Banana, Apple, Mango, Apple, Banana", "Apple, Banana, Apple, Mango, Apple, Banana", false, 3)), "Count") { m ->
            val items = ToolExec.str(m, "items").split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
            if (items.isEmpty()) return@dt ToolExec.err("Enter items")
            val counts = items.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
            val d = counts.joinToString("\n") { (k, c) -> "$k: $c (${ToolExec.fmt(c * 100.0 / items.size, 1)}%)" }
            ToolResultOutput("${counts.size} unique values", detailText = d, copyText = d)
        },
        // 18
        dt("data_ascii_bar", "ASCII Bar Chart Generator", "Render quick text bar charts from Label:Value lines", listOf("chart", "bar", "ascii", "plot"),
            listOf(ToolField.TextField("rows", "Label:Value lines", "Mobile: 68\nDesktop: 24\nTablet: 8", "Mobile: 68\nDesktop: 24\nTablet: 8", false, 4)), "Plot") { m ->
            val pairs = ToolExec.lines(ToolExec.str(m, "rows")).mapNotNull { l ->
                val p = l.split(":")
                if (p.size >= 2) p[0].trim() to (p[1].trim().toDoubleOrNull() ?: 0.0) else null
            }
            if (pairs.isEmpty()) return@dt ToolExec.err("Use Label: Value lines")
            val maxV = pairs.maxOf { it.second }.coerceAtLeast(1.0)
            val d = pairs.joinToString("\n") { (k, v) ->
                val bars = ((v / maxV) * 18.0).roundToInt().coerceAtLeast(1)
                "${k.padEnd(10).take(10)} | ${"█".repeat(bars)} ${ToolExec.fmt(v)}"
            }
            ToolResultOutput("${pairs.size} chart bars", detailText = d, copyText = d)
        },
        // 19
        dt("data_mock_users", "Sample JSON/CSV Dataset Generator", "Generate clean test records (ID, Name, Email, Role)", listOf("mock", "sample", "users", "json"),
            listOf(
                ToolField.NumberField("n", "Row Count (1-30)", "5", "5", false),
                ToolField.ChoiceField("fmt", "Format", listOf("JSON", "CSV"), 0)
            ), "Generate") { m ->
            val n = ToolExec.intVal(m, "n", 5).coerceIn(1, 30)
            val firsts = listOf("Ali", "Sara", "Hamza", "Zara", "Bilal", "Noor", "Usman", "Ayesha")
            val roles = listOf("Admin", "Editor", "Analyst", "Viewer")
            val out = if (ToolExec.str(m, "fmt") == "CSV") {
                buildString {
                    appendLine("id,name,email,role")
                    for (i in 1..n) {
                        val fn = firsts[(i - 1) % firsts.size]
                        appendLine("$i,$fn,${fn.lowercase()}$i@example.com,${roles[(i - 1) % roles.size]}")
                    }
                }.trim()
            } else {
                JSONArray().apply {
                    for (i in 1..n) {
                        val fn = firsts[(i - 1) % firsts.size]
                        put(JSONObject().put("id", i).put("name", fn).put("email", "${fn.lowercase()}$i@example.com").put("role", roles[(i - 1) % roles.size]))
                    }
                }.toString(2)
            }
            ToolResultOutput("$n Sample Records", detailText = out, copyText = out)
        },
        // 20
        dt("data_sample_size", "Survey Sample Size Calculator", "Find statistically significant sample size (95% confidence)", listOf("survey", "sample", "margin of error"),
            listOf(
                ToolField.NumberField("pop", "Population Size", "10000", "10000", false),
                ToolField.NumberField("moe", "Margin of Error (%)", "5", "5")
            )) { m ->
            val pop = ToolExec.num(p = ToolExec.num(m, "pop", 10000.0))
            val e = (ToolExec.num(m, "moe", 5.0) / 100.0).coerceIn(0.005, 0.25)
            val z = 1.96
            val num = (z * z * 0.25) / (e * e)
            val sample = (num / (1.0 + (num - 1.0) / pop)).roundToInt()
            ToolResultOutput("$sample respondents", metrics = listOf(ToolResultMetric("Confidence", "95%"), ToolResultMetric("MoE", "±${ToolExec.fmt(e * 100, 1)}%")))
        },
        // 21
        dt("data_ab_test", "A/B Conversion Lift & Significance", "Compare Control vs Variant conversion rate & relative lift", listOf("ab test", "conversion", "lift", "analytics"),
            listOf(
                ToolField.NumberField("va", "Control Visitors", "1000", "1000", false),
                ToolField.NumberField("ca", "Control Conversions", "45", "45", false),
                ToolField.NumberField("vb", "Variant Visitors", "1000", "1000", false),
                ToolField.NumberField("cb", "Variant Conversions", "62", "62", false)
            )) { m ->
            val va = ToolExec.num(m, "va", 1000.0).coerceAtLeast(1.0)
            val ca = ToolExec.num(m, "ca", 45.0)
            val vb = ToolExec.num(m, "vb", 1000.0).coerceAtLeast(1.0)
            val cb = ToolExec.num(m, "cb", 62.0)
            val ra = ca / va; val rb = cb / vb
            val lift = if (ra == 0.0) 0.0 else ((rb - ra) / ra) * 100.0
            val se = sqrt((ra * (1 - ra) / va) + (rb * (1 - rb) / vb)).coerceAtLeast(1e-9)
            val z = (rb - ra) / se
            ToolResultOutput("${if (lift >= 0) "+" else ""}${ToolExec.fmt(lift, 1)}% Lift", metrics = listOf(
                ToolResultMetric("A / B Rate", "${ToolExec.fmt(ra * 100)}% vs ${ToolExec.fmt(rb * 100)}%"),
                ToolResultMetric("Z-Score", "${ToolExec.fmt(z, 2)} (${if (kotlin.math.abs(z) >= 1.96) "95%+ Sig" else "Not Sig"})")
            ))
        },
        // 22
        dt("data_percentile", "Percentile & Rank Finder", "Find P50, P90, P95, P99 or any custom percentile in data", listOf("percentile", "p95", "p99", "latency"),
            listOf(
                ToolField.TextField("nums", "Dataset", "42, 55, 61, 68, 72, 88, 95, 110, 145, 210", "42, 55, 61, 68, 72, 88, 95, 110, 145, 210"),
                ToolField.NumberField("p", "Percentile (0-100)", "95", "95")
            )) { m ->
            val s = ToolExec.numList(ToolExec.str(m, "nums")).sorted()
            if (s.isEmpty()) return@dt ToolExec.err("Enter numeric data")
            val pct = ToolExec.num(m, "p", 95.0).coerceIn(0.0, 100.0)
            val idx = ((pct / 100.0) * (s.size - 1)).roundToInt()
            ToolResultOutput("P${pct.toInt()} = ${ToolExec.fmt(s[idx])}", metrics = listOf(ToolResultMetric("P50", ToolExec.fmt(s[(0.5 * (s.size - 1)).roundToInt()])), ToolResultMetric("Max", ToolExec.fmt(s.last()))))
        },
        // 23
        dt("data_cagr", "CAGR Compound Growth Rate", "Calculate annual growth rate between start & end values", listOf("cagr", "growth", "analytics"),
            listOf(
                ToolField.NumberField("s", "Starting Value", "10000", "10000"),
                ToolField.NumberField("e", "Ending Value", "24500", "24500"),
                ToolField.NumberField("y", "Periods / Years", "3", "3")
            )) { m ->
            val s = ToolExec.num(m, "s", 10000.0).coerceAtLeast(0.001)
            val e = ToolExec.num(m, "e", 24500.0).coerceAtLeast(0.001)
            val y = ToolExec.num(m, "y", 3.0).coerceAtLeast(0.1)
            val cagr = ((e / s).pow(1.0 / y) - 1.0) * 100.0
            ToolResultOutput("${ToolExec.fmt(cagr, 2)}% CAGR", metrics = listOf(ToolResultMetric("Total Growth", "${ToolExec.fmt(((e - s) / s) * 100, 1)}%")))
        },
        // 24
        dt("data_pct_dist", "Percentage Share Breakdown", "Convert raw counts into percentage share of the total sum", listOf("percentage", "share", "breakdown"),
            listOf(ToolField.TextField("nums", "Numbers", "120, 80, 45, 55", "120, 80, 45, 55"))) { m ->
            val xs = ToolExec.numList(ToolExec.str(m, "nums"))
            val sum = xs.sum().takeIf { it != 0.0 } ?: return@dt ToolExec.err("Enter non-zero numbers")
            val d = xs.joinToString("\n") { "${ToolExec.fmt(it)} -> ${ToolExec.fmt((it / sum) * 100.0, 2)}%" }
            ToolResultOutput("Total: ${ToolExec.fmt(sum)}", detailText = d, copyText = d)
        },
        // 25
        dt("data_num_dedup_sort", "Numeric Sorter & Deduplicator", "Sort numbers ascending/descending and remove duplicates", listOf("sort", "numbers", "dedup"),
            listOf(
                ToolField.TextField("nums", "Numbers", "45, 12, 88, 12, 3, 99, 45", "45, 12, 88, 12, 3, 99, 45"),
                ToolField.ChoiceField("ord", "Order", listOf("Ascending Unique", "Descending Unique"), 0)
            )) { m ->
            val xs = ToolExec.numList(ToolExec.str(m, "nums")).distinct()
            val sorted = if (ToolExec.str(m, "ord").startsWith("Desc")) xs.sortedDescending() else xs.sorted()
            val txt = sorted.joinToString(", ") { ToolExec.fmt(it) }
            ToolResultOutput("${sorted.size} unique values", detailText = txt, copyText = txt)
        },
        // 26
        dt("data_xml_to_json", "Simple XML Tag Extractor & JSON", "Parse flat XML elements into key-value JSON map", listOf("xml", "json", "parse"),
            listOf(ToolField.TextField("xml", "XML Snippet", "<item><name>Rare Tools</name><count>548</count></item>", "<item><name>Rare Tools</name><count>548</count></item>", false, 3))) { m ->
            val matches = Regex("<([A-Za-z0-9_:-]+)>([^<]+)</\\1>").findAll(ToolExec.str(m, "xml"))
            val obj = JSONObject()
            matches.forEach { mr -> obj.put(mr.groupValues[1], mr.groupValues[2].trim()) }
            val out = obj.toString(2)
            ToolResultOutput("${obj.length()} XML tags parsed", detailText = out, copyText = out)
        },
        // 27
        dt("data_bayes_prob", "Bayes Theorem Posterior Calculator", "Compute P(A|B) from prior P(A), sensitivity & false positive rate", listOf("bayes", "probability", "stats"),
            listOf(
                ToolField.NumberField("pa", "Prior P(A) %", "1", "1"),
                ToolField.NumberField("sens", "True Positive P(B|A) %", "99", "99"),
                ToolField.NumberField("fp", "False Positive P(B|¬A) %", "5", "5")
            )) { m ->
            val pa = ToolExec.num(m, "pa", 1.0) / 100.0
            val pba = ToolExec.num(m, "sens", 99.0) / 100.0
            val pbn = ToolExec.num(m, "fp", 5.0) / 100.0
            val pb = pba * pa + pbn * (1.0 - pa)
            val post = if (pb == 0.0) 0.0 else (pba * pa) / pb
            ToolResultOutput("P(A|B) = ${ToolExec.fmt(post * 100.0, 2)}%")
        },
        // 28
        dt("data_matrix_2x2", "2x2 Matrix Determinant & Inverse", "Compute determinant, trace & inverse of a 2x2 matrix", listOf("matrix", "determinant", "algebra"),
            listOf(
                ToolField.NumberField("a", "a (row1 col1)", "4", "4"),
                ToolField.NumberField("b", "b (row1 col2)", "7", "7"),
                ToolField.NumberField("c", "c (row2 col1)", "2", "2"),
                ToolField.NumberField("d", "d (row2 col2)", "6", "6")
            )) { m ->
            val a = ToolExec.num(m, "a", 4.0); val b = ToolExec.num(m, "b", 7.0)
            val c = ToolExec.num(m, "c", 2.0); val d = ToolExec.num(m, "d", 6.0)
            val det = a * d - b * c
            val detail = if (det == 0.0) "Singular matrix (no inverse)" else {
                "[ ${ToolExec.fmt(d / det, 3)} , ${ToolExec.fmt(-b / det, 3)} ]\n[ ${ToolExec.fmt(-c / det, 3)} , ${ToolExec.fmt(a / det, 3)} ]"
            }
            ToolResultOutput("det = ${ToolExec.fmt(det)}", detailText = detail, copyText = detail)
        },
        // 29
        dt("data_vector_dot", "2D/3D Vector Dot Product & Angle", "Compute dot product, magnitudes & cosine similarity", listOf("vector", "cosine", "similarity", "dot"),
            listOf(
                ToolField.TextField("u", "Vector U", "3, 4, 0", "3, 4, 0"),
                ToolField.TextField("v", "Vector V", "4, 3, 0", "4, 3, 0")
            )) { m ->
            val u = ToolExec.numList(ToolExec.str(m, "u"))
            val v = ToolExec.numList(ToolExec.str(m, "v"))
            val n = minOf(u.size, v.size)
            if (n == 0) return@dt ToolExec.err("Enter numeric vectors")
            val dot = (0 until n).sumOf { u[it] * v[it] }
            val mu = sqrt(u.take(n).sumOf { it * it })
            val mv = sqrt(v.take(n).sumOf { it * it })
            val cos = if (mu * mv == 0.0) 0.0 else (dot / (mu * mv)).coerceIn(-1.0, 1.0)
            val deg = Math.toDegrees(kotlin.math.acos(cos))
            ToolResultOutput("Cosine Sim: ${ToolExec.fmt(cos, 4)}", metrics = listOf(ToolResultMetric("Dot Product", ToolExec.fmt(dot)), ToolResultMetric("Angle", "${ToolExec.fmt(deg, 2)}°")))
        },
        // 30
        dt("data_confusion_matrix", "ML Classification Metrics (F1 / Accuracy)", "Compute Precision, Recall, Specificity & F1 from TP/FP/FN/TN", listOf("f1", "precision", "recall", "ml"),
            listOf(
                ToolField.NumberField("tp", "True Positives (TP)", "85", "85", false),
                ToolField.NumberField("fp", "False Positives (FP)", "10", "10", false),
                ToolField.NumberField("fn", "False Negatives (FN)", "15", "15", false),
                ToolField.NumberField("tn", "True Negatives (TN)", "90", "90", false)
            )) { m ->
            val tp = ToolExec.num(m, "tp", 85.0); val fp = ToolExec.num(m, "fp", 10.0)
            val fn = ToolExec.num(m, "fn", 15.0); val tn = ToolExec.num(m, "tn", 90.0)
            val acc = (tp + tn) / (tp + fp + fn + tn).coerceAtLeast(1.0)
            val prec = tp / (tp + fp).coerceAtLeast(1.0)
            val rec = tp / (tp + fn).coerceAtLeast(1.0)
            val f1 = if (prec + rec == 0.0) 0.0 else 2 * prec * rec / (prec + rec)
            ToolResultOutput("F1 Score: ${ToolExec.fmt(f1 * 100, 1)}%", metrics = listOf(
                ToolResultMetric("Accuracy", "${ToolExec.fmt(acc * 100, 1)}%"),
                ToolResultMetric("Precision", "${ToolExec.fmt(prec * 100, 1)}%"),
                ToolResultMetric("Recall", "${ToolExec.fmt(rec * 100, 1)}%")
            ))
        }
    )

    private fun ToolExec.num(p: Double): Double = p
}
