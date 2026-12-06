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
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Base64
import java.util.UUID

object DeveloperJellyToolsA {
    private fun t(
        id: String,
        title: String,
        subtitle: String,
        kw: List<String>,
        fields: List<ToolField>,
        action: String = "Run",
        exec: (Map<String, String>) -> ToolResultOutput
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.DEVELOPER, kw, fields = fields, actionLabel = action, execute = exec)

    val all: List<UtilityToolDef> = listOf(
        // 1
        t("dev_json_formatter", "JSON Formatter & Validator", "Pretty-print and validate JSON syntax", listOf("json", "format", "lint"),
            listOf(ToolField.TextField("v", "JSON", "{\"app\":\"Rare Tools\",\"tools\":548}", "{\"app\":\"Rare Tools\",\"tools\":548}", false, 4)), "Format") { m ->
            val raw = ToolExec.str(m, "v").trim()
            val out = runCatching {
                when (val p = JSONTokener(raw).nextValue()) {
                    is JSONObject -> p.toString(2)
                    is JSONArray -> p.toString(2)
                    else -> return@t ToolExec.err("Enter valid JSON object or array")
                }
            }.getOrElse { return@t ToolExec.err("Invalid JSON: ${it.message}") }
            ToolResultOutput("Valid JSON (${ToolExec.lines(out).size} lines)", detailText = out, copyText = out)
        },
        // 2
        t("dev_json_minifier", "JSON Minifier", "Strip whitespace from JSON payloads", listOf("json", "minify"),
            listOf(ToolField.TextField("v", "JSON", "{\n  \"a\": 1,\n  \"b\": 2\n}", "{\n  \"a\": 1,\n  \"b\": 2\n}", false, 3)), "Minify") { m ->
            val raw = ToolExec.str(m, "v").trim()
            val out = runCatching {
                when (val p = JSONTokener(raw).nextValue()) {
                    is JSONObject -> p.toString()
                    is JSONArray -> p.toString()
                    else -> return@t ToolExec.err("Invalid JSON")
                }
            }.getOrElse { return@t ToolExec.err("Invalid JSON: ${it.message}") }
            ToolResultOutput("${out.length} chars", detailText = out, copyText = out)
        },
        // 3
        t("dev_json_escape", "JSON String Escaper", "Escape or unescape string literals for JSON", listOf("json", "escape"),
            listOf(
                ToolField.TextField("v", "Text", "Line 1\n\"Quoted\" \\ Path", "Line 1\n\"Quoted\" \\ Path", false, 3),
                ToolField.ChoiceField("mode", "Mode", listOf("Escape", "Unescape"), 0)
            ), "Convert") { m ->
            val raw = ToolExec.str(m, "v")
            val out = if (ToolExec.str(m, "mode") == "Unescape") {
                raw.replace("\\n", "\n").replace("\\t", "\t").replace("\\\"", "\"").replace("\\\\", "\\")
            } else {
                JSONObject.quote(raw)
            }
            ToolResultOutput("Converted", detailText = out, copyText = out)
        },
        // 4
        t("dev_json_sort_keys", "JSON Key Sorter", "Sort top-level JSON object keys alphabetically", listOf("json", "sort"),
            listOf(ToolField.TextField("v", "JSON Object", "{\"z\":1,\"a\":2,\"m\":3}", "{\"z\":1,\"a\":2,\"m\":3}", false, 3)), "Sort") { m ->
            val obj = runCatching { JSONObject(ToolExec.str(m, "v")) }.getOrElse { return@t ToolExec.err("Enter a JSON object") }
            val sorted = linkedMapOf<String, Any?>()
            obj.keys().asSequence().toList().sorted().forEach { k -> sorted[k] = obj.get(k) }
            val out = JSONObject(sorted).toString(2)
            ToolResultOutput("Sorted ${sorted.size} keys", detailText = out, copyText = out)
        },
        // 5
        t("dev_regex_tester", "Regex Tester", "Test regular expressions and list all matches", listOf("regex", "match"),
            listOf(
                ToolField.TextField("p", "Pattern", "#[A-Za-z0-9_]+", "#[A-Za-z0-9_]+"),
                ToolField.TextField("s", "Sample", "Try #RareTools & #Jellykit548", "Try #RareTools & #Jellykit548", false, 3)
            ), "Test") { m ->
            val rx = runCatching { Regex(ToolExec.str(m, "p")) }.getOrElse { return@t ToolExec.err("Regex error: ${it.message}") }
            val hits = rx.findAll(ToolExec.str(m, "s")).mapIndexed { i, r -> "${i + 1}. ${r.value} [${r.range.first}..${r.range.last}]" }.toList()
            ToolResultOutput("${hits.size} match(es)", detailText = hits.ifEmpty { listOf("No matches") }.joinToString("\n"))
        },
        // 6
        t("dev_regex_replace", "Regex Find & Replace", "Replace pattern matches globally in text", listOf("regex", "replace"),
            listOf(
                ToolField.TextField("p", "Regex", "\\s+", "\\s+"),
                ToolField.TextField("r", "Replacement", "-", "-"),
                ToolField.TextField("s", "Input", "fast  local   tools", "fast  local   tools", false, 2)
            ), "Replace") { m ->
            val rx = runCatching { Regex(ToolExec.str(m, "p")) }.getOrElse { return@t ToolExec.err("Invalid regex") }
            val out = rx.replace(ToolExec.str(m, "s"), ToolExec.str(m, "r"))
            ToolResultOutput(out.take(40), detailText = out, copyText = out)
        },
        // 7
        t("dev_diff_checker", "Code & Text Diff Checker", "Compare two snippets line-by-line", listOf("diff", "compare"),
            listOf(
                ToolField.TextField("a", "Original", "line1\noldLine\nline3", "line1\noldLine\nline3", false, 3),
                ToolField.TextField("b", "Modified", "line1\nnewLine\nline3\nline4", "line1\nnewLine\nline3\nline4", false, 3)
            ), "Compare") { m ->
            val la = ToolExec.lines(ToolExec.str(m, "a"))
            val lb = ToolExec.lines(ToolExec.str(m, "b"))
            val max = maxOf(la.size, lb.size)
            var diffs = 0
            val out = (0 until max).map { i ->
                val x = la.getOrNull(i)
                val y = lb.getOrNull(i)
                when {
                    x == y -> "  ${x.orEmpty()}"
                    x == null -> { diffs++; "+ $y" }
                    y == null -> { diffs++; "- $x" }
                    else -> { diffs++; "- $x\n+ $y" }
                }
            }.joinToString("\n")
            ToolResultOutput("$diffs differing line(s)", detailText = out, copyText = out)
        },
        // 8
        t("dev_jwt_decoder", "JWT Decoder", "Decode JWT header and payload JSON locally", listOf("jwt", "token"),
            listOf(ToolField.TextField("t", "JWT", "eyJhbGciOiJIUzI1NiJ9.eyJ1c2VyIjoiUmFyZSJ9.sig", "eyJhbGciOiJIUzI1NiJ9.eyJ1c2VyIjoiUmFyZSJ9.sig", false, 3)), "Decode") { m ->
            val parts = ToolExec.str(m, "t").trim().split(".")
            if (parts.size < 2) return@t ToolExec.err("Invalid JWT format")
            val dec = Base64.getUrlDecoder()
            val h = runCatching { String(dec.decode(parts[0]), Charsets.UTF_8) }.getOrElse { return@t ToolExec.err("Invalid header") }
            val p = runCatching { String(dec.decode(parts[1]), Charsets.UTF_8) }.getOrElse { return@t ToolExec.err("Invalid payload") }
            val d = "HEADER:\n$h\n\nPAYLOAD:\n$p"
            ToolResultOutput("JWT Decoded", detailText = d, copyText = p)
        },
        // 9
        t("dev_base64_enc_dec", "Base64 Encoder & Decoder", "Encode or decode standard and URL-safe Base64", listOf("base64", "encode", "decode"),
            listOf(
                ToolField.TextField("v", "Input", "Rare Tools", "Rare Tools", false, 3),
                ToolField.ChoiceField("m", "Mode", listOf("Encode", "Decode", "Encode URL-Safe", "Decode URL-Safe"), 0)
            ), "Convert") { m ->
            val raw = ToolExec.str(m, "v")
            val mode = ToolExec.str(m, "m", "Encode")
            val out = runCatching {
                when (mode) {
                    "Decode" -> String(Base64.getDecoder().decode(raw.trim()), Charsets.UTF_8)
                    "Encode URL-Safe" -> Base64.getUrlEncoder().withoutPadding().encodeToString(raw.toByteArray(Charsets.UTF_8))
                    "Decode URL-Safe" -> String(Base64.getUrlDecoder().decode(raw.trim()), Charsets.UTF_8)
                    else -> Base64.getEncoder().encodeToString(raw.toByteArray(Charsets.UTF_8))
                }
            }.getOrElse { return@t ToolExec.err("Invalid Base64 input") }
            ToolResultOutput("${out.length} chars", detailText = out, copyText = out)
        },
        // 10
        t("dev_url_enc_dec", "URL Encoder & Decoder", "Percent-encode or decode URLs cleanly", listOf("url", "percent"),
            listOf(
                ToolField.TextField("v", "URL / Text", "https://example.com/?q=hello world", "https://example.com/?q=hello world", false, 2),
                ToolField.ChoiceField("m", "Mode", listOf("Encode", "Decode"), 0)
            ), "Convert") { m ->
            val raw = ToolExec.str(m, "v")
            val out = runCatching {
                if (ToolExec.str(m, "m") == "Decode") URLDecoder.decode(raw, "UTF-8") else URLEncoder.encode(raw, "UTF-8")
            }.getOrElse { return@t ToolExec.err("Malformed URL encoding") }
            ToolResultOutput("Converted", detailText = out, copyText = out)
        },
        // 11
        t("dev_url_parser", "URL Query Parser", "Inspect scheme, host, path & decoded parameters", listOf("url", "query", "uri"),
            listOf(ToolField.TextField("u", "URL", "https://api.example.com/v1/items?page=2&sort=asc", "https://api.example.com/v1/items?page=2&sort=asc", false, 2)), "Parse") { m ->
            val uri = runCatching { URI(ToolExec.str(m, "u").trim()) }.getOrElse { return@t ToolExec.err("Invalid URI") }
            val params = (uri.rawQuery ?: "").split("&").filter { it.isNotEmpty() }.map {
                val kv = it.split("=", limit = 2)
                "${URLDecoder.decode(kv[0], "UTF-8")} = ${URLDecoder.decode(kv.getOrElse(1) { "" }, "UTF-8")}"
            }
            val d = "Host: ${uri.host ?: "—"}\nPath: ${uri.path ?: "/"}\nParams:\n${params.joinToString("\n")}"
            ToolResultOutput("${params.size} query param(s)", detailText = d, copyText = d)
        },
        // 12
        t("dev_url_cleaner", "URL Tracking Stripper", "Remove utm_*, fbclid, gclid, mc_cid trackers", listOf("url", "utm", "clean", "privacy"),
            listOf(ToolField.TextField("u", "URL", "https://example.com/post?id=9&utm_source=x&fbclid=123", "https://example.com/post?id=9&utm_source=x&fbclid=123", false, 2)), "Clean URL") { m ->
            val raw = ToolExec.str(m, "u").trim()
            val idx = raw.indexOf('?')
            if (idx < 0) return@t ToolResultOutput("Already Clean", detailText = raw, copyText = raw)
            val base = raw.substring(0, idx)
            val kept = raw.substring(idx + 1).split("&").filter { kv ->
                val k = kv.substringBefore("=").lowercase()
                !k.startsWith("utm_") && k !in setOf("fbclid", "gclid", "mc_cid", "mc_eid", "ref", "igshid")
            }
            val clean = if (kept.isEmpty()) base else "$base?${kept.joinToString("&")}"
            ToolResultOutput("Cleaned URL", detailText = clean, copyText = clean)
        },
        // 13
        t("dev_uuid_v4", "UUID Generator (v4 & Bulk)", "Generate 1 to 50 random Version-4 UUIDs", listOf("uuid", "guid"),
            listOf(ToolField.NumberField("n", "Count (1-50)", "5", "5", false)), "Generate") { m ->
            val n = ToolExec.intVal(m, "n", 5).coerceIn(1, 50)
            val list = List(n) { UUID.randomUUID().toString() }
            ToolResultOutput(list.first(), detailText = list.joinToString("\n"), copyText = list.joinToString("\n"))
        },
        // 14
        t("dev_ulid_sim", "Time-Ordered ID (v7-Style) Generator", "Generate sortable timestamp-prefixed unique IDs", listOf("ulid", "uuidv7", "id"),
            listOf(ToolField.NumberField("n", "Count", "5", "5", false)), "Generate") { m ->
            val n = ToolExec.intVal(m, "n", 5).coerceIn(1, 30)
            val ts = System.currentTimeMillis().toString(16).padStart(12, '0')
            val list = List(n) { "$ts-${UUID.randomUUID().toString().substring(9)}" }
            ToolResultOutput(list.first(), detailText = list.joinToString("\n"), copyText = list.joinToString("\n"))
        },
        // 15
        t("dev_cidr_calc", "IPv4 CIDR Subnet Calculator", "Compute network, broadcast, netmask & usable hosts", listOf("cidr", "ip", "subnet"),
            listOf(ToolField.TextField("c", "CIDR", "10.0.0.12/24", "10.0.0.12/24"))) { m ->
            val parts = ToolExec.str(m, "c").trim().split("/")
            val oct = parts.getOrNull(0)?.split(".")?.mapNotNull { it.toIntOrNull() }.orEmpty()
            val pfx = parts.getOrNull(1)?.toIntOrNull()
            if (oct.size != 4 || oct.any { it !in 0..255 } || pfx == null || pfx !in 0..32) return@t ToolExec.err("Use a.b.c.d/0-32")
            val ip = ((oct[0].toLong() shl 24) or (oct[1].toLong() shl 16) or (oct[2].toLong() shl 8) or oct[3].toLong()) and 0xFFFFFFFFL
            val mask = if (pfx == 0) 0L else (0xFFFFFFFFL shl (32 - pfx)) and 0xFFFFFFFFL
            val net = ip and mask
            val bc = net or (mask.inv() and 0xFFFFFFFFL)
            val hosts = if (pfx >= 31) (if (pfx == 32) 1L else 2L) else (bc - net - 1L).coerceAtLeast(0L)
            val fmt: (Long) -> String = { v -> "${(v shr 24) and 255}.${(v shr 16) and 255}.${(v shr 8) and 255}.${v and 255}" }
            val d = "Network: ${fmt(net)}\nBroadcast: ${fmt(bc)}\nNetmask: ${fmt(mask)}\nHosts: $hosts"
            ToolResultOutput("${fmt(net)}/$pfx ($hosts hosts)", detailText = d, copyText = d)
        },
        // 16
        t("dev_ip_int_conv", "IPv4 ↔ 32-bit Integer Converter", "Convert dotted IPv4 to decimal/hex integer", listOf("ip", "int", "hex"),
            listOf(ToolField.TextField("ip", "IPv4 Address", "192.168.1.1", "192.168.1.1"))) { m ->
            val oct = ToolExec.str(m, "ip").trim().split(".").mapNotNull { it.toIntOrNull() }
            if (oct.size != 4 || oct.any { it !in 0..255 }) return@t ToolExec.err("Enter valid IPv4")
            val v = (oct[0].toLong() shl 24) or (oct[1].toLong() shl 16) or (oct[2].toLong() shl 8) or oct[3].toLong()
            ToolResultOutput("$v", metrics = listOf(ToolResultMetric("Hex", "0x${v.toString(16).uppercase()}")), copyText = "$v")
        },
        // 17
        t("dev_mac_fmt", "MAC Address Formatter", "Convert MAC address to colon, dash & Cisco formats", listOf("mac", "network"),
            listOf(ToolField.TextField("mac", "MAC", "a4:83:e7:2b:90:1f", "a4:83:e7:2b:90:1f"))) { m ->
            val c = ToolExec.str(m, "mac").filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }.uppercase()
            if (c.length != 12) return@t ToolExec.err("Enter 12 hex digits")
            val d = "Colon: ${c.chunked(2).joinToString(":")}\nDash: ${c.chunked(2).joinToString("-")}\nCisco: ${c.chunked(4).joinToString(".")}"
            ToolResultOutput(c.chunked(2).joinToString(":"), detailText = d, copyText = d)
        },
        // 18
        t("dev_http_status", "HTTP Status Code Reference", "Look up any HTTP 1xx-5xx status code", listOf("http", "status", "rest"),
            listOf(ToolField.NumberField("c", "Code", "429", "429", false))) { m ->
            val code = ToolExec.intVal(m, "c", 429)
            val map = mapOf(
                200 to "OK", 201 to "Created", 204 to "No Content", 301 to "Moved Permanently", 302 to "Found",
                304 to "Not Modified", 400 to "Bad Request", 401 to "Unauthorized", 403 to "Forbidden",
                404 to "Not Found", 409 to "Conflict", 413 to "Payload Too Large", 422 to "Unprocessable Entity",
                429 to "Too Many Requests", 500 to "Internal Server Error", 502 to "Bad Gateway",
                503 to "Service Unavailable", 504 to "Gateway Timeout"
            )
            val text = map[code] ?: "${code / 100}xx Status"
            ToolResultOutput("$code — $text")
        },
        // 19
        t("dev_curl_builder", "cURL Command Generator", "Build ready-to-paste cURL API test commands", listOf("curl", "http", "api"),
            listOf(
                ToolField.ChoiceField("method", "Method", listOf("GET", "POST", "PUT", "DELETE"), 1),
                ToolField.TextField("url", "Endpoint URL", "https://api.example.com/v1/users", "https://api.example.com/v1/users"),
                ToolField.TextField("body", "JSON Body (optional)", "{\"name\":\"Ali\"}", "{\"name\":\"Ali\"}")
            ), "Build") { m ->
            val method = ToolExec.str(m, "method", "POST")
            val url = ToolExec.str(m, "url")
            val body = ToolExec.str(m, "body").trim()
            val cmd = buildString {
                append("curl -X $method \"$url\" \\\n  -H \"Content-Type: application/json\"")
                if (body.isNotEmpty() && method != "GET") append(" \\\n  -d '$body'")
            }
            ToolResultOutput("$method cURL Ready", detailText = cmd, copyText = cmd)
        },
        // 20
        t("dev_curl_to_fetch", "cURL / Endpoint to JS Fetch", "Generate clean JavaScript fetch() snippet", listOf("fetch", "javascript", "api"),
            listOf(
                ToolField.ChoiceField("method", "Method", listOf("GET", "POST"), 1),
                ToolField.TextField("url", "URL", "https://api.example.com/data", "https://api.example.com/data"),
                ToolField.TextField("body", "JSON Body", "{\"ok\":true}", "{\"ok\":true}")
            ), "Generate") { m ->
            val method = ToolExec.str(m, "method", "POST")
            val url = ToolExec.str(m, "url")
            val body = ToolExec.str(m, "body").trim()
            val code = if (method == "GET") {
                "const res = await fetch(\"$url\");\nconst data = await res.json();"
            } else {
                "const res = await fetch(\"$url\", {\n  method: \"$method\",\n  headers: { \"Content-Type\": \"application/json\" },\n  body: JSON.stringify($body)\n});\nconst data = await res.json();"
            }
            ToolResultOutput("fetch() Snippet", detailText = code, copyText = code)
        },
        // 21
        t("dev_semver_compare", "SemVer Comparer", "Compare two Semantic Version strings (x.y.z)", listOf("semver", "version"),
            listOf(ToolField.TextField("a", "Version A", "1.4.12", "1.4.12"), ToolField.TextField("b", "Version B", "1.10.0", "1.10.0"))) { m ->
            val p1 = ToolExec.str(m, "a").removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
            val p2 = ToolExec.str(m, "b").removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
            if (p1.isEmpty() || p2.isEmpty()) return@t ToolExec.err("Use Major.Minor.Patch")
            var cmp = 0
            for (i in 0 until maxOf(p1.size, p2.size)) {
                val c = p1.getOrElse(i) { 0 }.compareTo(p2.getOrElse(i) { 0 })
                if (c != 0) { cmp = c; break }
            }
            ToolResultOutput(when { cmp > 0 -> "A > B (Newer)"; cmp < 0 -> "B > A (Newer)"; else -> "Equal (A == B)" })
        },
        // 22
        t("dev_cron_explain", "Cron Expression Explainer", "Decode 5-part cron schedules (min hr dom mon dow)", listOf("cron", "schedule"),
            listOf(ToolField.TextField("c", "Cron (5 fields)", "30 9 * * 1-5", "30 9 * * 1-5")), "Explain") { m ->
            val parts = ToolExec.str(m, "c").trim().split(Regex("\\s+"))
            if (parts.size != 5) return@t ToolExec.err("Enter 5 space-separated fields")
            val labels = listOf("Minute", "Hour", "Day of Month", "Month", "Day of Week")
            val detail = parts.mapIndexed { i, v -> "${labels[i]}: ${if (v == "*") "Every" else v}" }.joinToString("\n")
            ToolResultOutput("Valid 5-field Cron", detailText = detail, copyText = detail)
        },
        // 23
        t("dev_unix_timestamp", "Unix Timestamp Converter", "Convert epoch seconds/ms to ISO & local UTC", listOf("epoch", "unix", "timestamp"),
            listOf(ToolField.TextField("ts", "Epoch", "1765000000", "1765000000"))) { m ->
            val raw = ToolExec.str(m, "ts").trim().toLongOrNull() ?: return@t ToolExec.err("Enter numeric timestamp")
            val ms = if (kotlin.math.abs(raw) > 99_999_999_999L) raw else raw * 1000L
            val iso = java.time.Instant.ofEpochMilli(ms).toString()
            ToolResultOutput(iso, metrics = listOf(ToolResultMetric("Millis", "$ms")), copyText = iso)
        },
        // 24
        t("dev_iso8601_now", "Current Epoch & ISO Generator", "Generate current UTC ISO-8601 and Unix epoch", listOf("iso", "now", "epoch"),
            emptyList(), "Refresh Time") {
            val now = java.time.Instant.now()
            val d = "ISO-8601: $now\nEpoch Seconds: ${now.epochSecond}\nEpoch Millis: ${now.toEpochMilli()}"
            ToolResultOutput("${now.epochSecond}", detailText = d, copyText = now.toString())
        },
        // 25
        t("dev_html_escape", "HTML Entities Escaper", "Escape or unescape HTML reserved characters", listOf("html", "xss", "escape"),
            listOf(
                ToolField.TextField("v", "HTML / Text", "<b>Rare & Fast</b>", "<b>Rare & Fast</b>", false, 3),
                ToolField.ChoiceField("m", "Mode", listOf("Escape", "Unescape"), 0)
            ), "Convert") { m ->
            val s = ToolExec.str(m, "v")
            val out = if (ToolExec.str(m, "m") == "Unescape") {
                s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&")
            } else {
                s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")
            }
            ToolResultOutput("Converted", detailText = out, copyText = out)
        },
        // 26
        t("dev_html_stripper", "HTML Tag Stripper", "Remove HTML/XML markup and keep clean text", listOf("html", "strip", "clean"),
            listOf(ToolField.TextField("h", "HTML", "<h1>Title</h1><p>Hello <b>World</b></p>", "<h1>Title</h1><p>Hello <b>World</b></p>", false, 3)), "Strip Tags") { m ->
            val clean = ToolExec.str(m, "h").replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
            ToolResultOutput(clean.take(40), detailText = clean, copyText = clean)
        },
        // 27
        t("dev_css_minify", "CSS Minifier", "Strip comments and extra spaces from CSS", listOf("css", "minify"),
            listOf(ToolField.TextField("c", "CSS", "/* card */\n.box {\n  color: #0B57D0;\n  padding: 16px;\n}", "/* card */\n.box {\n  color: #0B57D0;\n  padding: 16px;\n}", false, 4)), "Minify") { m ->
            val out = ToolExec.str(m, "c")
                .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
                .replace(Regex("\\s+"), " ")
                .replace(" {", "{").replace("{ ", "{").replace(": ", ":").replace("; ", ";").replace(" }", "}").trim()
            ToolResultOutput("${out.length} bytes", detailText = out, copyText = out)
        },
        // 28
        t("dev_sql_formatter", "SQL Query Formatter", "Format SQL clauses onto clean indented lines", listOf("sql", "format"),
            listOf(ToolField.TextField("s", "SQL", "select id, name from tools where active = 1 order by name limit 20", "select id, name from tools where active = 1 order by name limit 20", false, 3)), "Format SQL") { m ->
            var s = ToolExec.str(m, "s").replace(Regex("\\s+"), " ").trim()
            listOf("SELECT", "FROM", "WHERE", "INNER JOIN", "LEFT JOIN", "GROUP BY", "ORDER BY", "HAVING", "LIMIT", "VALUES", "SET").forEach { kw ->
                s = s.replace(Regex("\\b$kw\\b", RegexOption.IGNORE_CASE), "\n$kw")
            }
            val out = s.trim()
            ToolResultOutput("SQL Formatted", detailText = out, copyText = out)
        },
        // 29
        t("dev_sql_in_clause", "SQL IN (...) List Builder", "Turn raw IDs or strings into SQL IN list", listOf("sql", "in"),
            listOf(
                ToolField.TextField("v", "Values", "101\n102\n103", "101\n102\n103", false, 3),
                ToolField.ChoiceField("q", "Type", listOf("Strings ('a')", "Numbers (1)"), 0)
            ), "Build") { m ->
            val items = ToolExec.str(m, "v").split(",", "\n", ";").map { it.trim() }.filter { it.isNotEmpty() }
            if (items.isEmpty()) return@t ToolExec.err("Add at least 1 value")
            val strMode = ToolExec.str(m, "q").startsWith("Strings")
            val out = "IN (${items.joinToString(", ") { if (strMode) "'${it.replace("'", "''")}'" else it }})"
            ToolResultOutput("${items.size} items", detailText = out, copyText = out)
        },
        // 30
        t("dev_xml_formatter", "XML Pretty Formatter", "Indent nested XML tags neatly", listOf("xml", "format"),
            listOf(ToolField.TextField("x", "XML", "<root><tool id=\"1\"><name>Rare</name></tool></root>", "<root><tool id=\"1\"><name>Rare</name></tool></root>", false, 3)), "Format") { m ->
            val raw = ToolExec.str(m, "x").replace(Regex(">\\s+<"), "><").trim()
            val tokens = raw.replace("<", "\n<").replace(">", ">\n").split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            var indent = 0
            val sb = StringBuilder()
            tokens.forEach { tok ->
                if (tok.startsWith("</")) {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append("  ".repeat(indent)).appendLine(tok)
                } else if (tok.startsWith("<") && !tok.endsWith("/>") && !tok.startsWith("<?")) {
                    sb.append("  ".repeat(indent)).appendLine(tok)
                    indent++
                } else {
                    sb.append("  ".repeat(indent)).appendLine(tok)
                }
            }
            val out = sb.toString().trim()
            ToolResultOutput("XML Indented", detailText = out, copyText = out)
        },
        // 31
        t("dev_xml_escape", "XML / Android String Escaper", "Escape apostrophes & entities for strings.xml", listOf("xml", "android", "escape"),
            listOf(ToolField.TextField("v", "Text", "User's \"Fast\" & Clean App", "User's \"Fast\" & Clean App")), "Escape") { m ->
            val out = ToolExec.str(m, "v").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "\\'").replace("\"", "\\\"")
            ToolResultOutput("Escaped", detailText = out, copyText = out)
        },
        // 32
        t("dev_env_validator", ".env Validator & Sorter", "Sort KEY=VALUE environment entries alphabetically", listOf("env", "dotenv"),
            listOf(ToolField.TextField("e", ".env", "PORT=8080\nAPP_NAME=RareTools\nDEBUG=false", "PORT=8080\nAPP_NAME=RareTools\nDEBUG=false", false, 4)), "Sort") { m ->
            val pairs = ToolExec.lines(ToolExec.str(m, "e")).map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
                .map { it.substringBefore("=").trim() to it.substringAfter("=").trim() }
            val sorted = pairs.sortedBy { it.first }.joinToString("\n") { "${it.first}=${it.second}" }
            ToolResultOutput("${pairs.size} keys", detailText = sorted, copyText = sorted)
        },
        // 33
        t("dev_env_to_json", ".env to JSON Converter", "Convert .env KEY=VALUE pairs into JSON object", listOf("env", "json"),
            listOf(ToolField.TextField("e", ".env", "HOST=localhost\nPORT=3000", "HOST=localhost\nPORT=3000", false, 3)), "Convert") { m ->
            val obj = JSONObject()
            ToolExec.lines(ToolExec.str(m, "e")).map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
                .forEach { obj.put(it.substringBefore("=").trim(), it.substringAfter("=").trim()) }
            val out = obj.toString(2)
            ToolResultOutput("${obj.length()} fields", detailText = out, copyText = out)
        },
        // 34
        t("dev_git_commit", "Conventional Commit Builder", "Format semantic feat/fix/chore commit messages", listOf("git", "commit", "semver"),
            listOf(
                ToolField.ChoiceField("type", "Type", listOf("feat", "fix", "refactor", "docs", "chore", "perf"), 0),
                ToolField.TextField("scope", "Scope (optional)", "tools", "tools"),
                ToolField.TextField("msg", "Summary", "add 548 unique utilities", "add 548 unique utilities")
            ), "Build") { m ->
            val type = ToolExec.str(m, "type", "feat")
            val scope = ToolExec.str(m, "scope").trim()
            val msg = ToolExec.str(m, "msg").trim()
            val s = if (scope.isNotEmpty()) "($scope)" else ""
            val out = "$type$s: $msg"
            ToolResultOutput(out, copyText = out)
        },
        // 35
        t("dev_git_branch", "Git Branch Name Slugifier", "Create clean kebab-case feature branch names", listOf("git", "branch"),
            listOf(
                ToolField.ChoiceField("p", "Prefix", listOf("feat/", "fix/", "hotfix/", "chore/"), 0),
                ToolField.TextField("t", "Task Title", "Add Offline PDF Merger", "Add Offline PDF Merger")
            ), "Generate") { m ->
            val slug = ToolExec.str(m, "t").lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
            val branch = "${ToolExec.str(m, "p", "feat/")}$slug"
            ToolResultOutput(branch, copyText = branch)
        },
        // 36
        t("dev_dp_px", "Android dp / sp ↔ px Converter", "Convert dp to pixels for mdpi through xxxhdpi", listOf("android", "dp", "px", "sp"),
            listOf(ToolField.NumberField("dp", "dp", "16", "16"))) { m ->
            val dp = ToolExec.num(m, "dp", 16.0)
            val d = listOf("mdpi (1x)" to 1.0, "hdpi (1.5x)" to 1.5, "xhdpi (2x)" to 2.0, "xxhdpi (3x)" to 3.0, "xxxhdpi (4x)" to 4.0)
                .joinToString("\n") { (n, f) -> "$n: ${ToolExec.fmt(dp * f, 1)} px" }
            ToolResultOutput("xxhdpi: ${ToolExec.fmt(dp * 3.0, 1)} px", detailText = d, copyText = d)
        },
        // 37
        t("dev_compose_color", "Hex to Compose Color()", "Convert #RRGGBB hex to Jetpack Compose Color(0xFF...)", listOf("compose", "kotlin", "color"),
            listOf(ToolField.TextField("h", "Hex", "#0B57D0", "#0B57D0"))) { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "h")) ?: return@t ToolExec.err("Invalid hex color")
            val code = "Color(0x%08X)".format(c)
            ToolResultOutput(code, copyText = code, previewColors = listOf(ToolExec.colorHex6(c)))
        },
        // 38
        t("dev_css_px_rem", "CSS px ↔ rem Converter", "Convert pixels to rem using root font size", listOf("css", "px", "rem"),
            listOf(ToolField.NumberField("px", "px", "24", "24"), ToolField.NumberField("base", "Root px", "16", "16"))) { m ->
            val px = ToolExec.num(m, "px", 24.0)
            val base = ToolExec.num(m, "base", 16.0).coerceAtLeast(1.0)
            val rem = "${ToolExec.fmt(px / base, 4)}rem"
            ToolResultOutput(rem, copyText = rem)
        },
        // 39
        t("dev_utf8_inspector", "UTF-8 Byte & Codepoint Inspector", "Inspect UTF-8 bytes and U+ Unicode codepoints", listOf("utf8", "unicode"),
            listOf(ToolField.TextField("s", "Text", "Rare 🚀", "Rare 🚀")), "Inspect") { m ->
            val s = ToolExec.str(m, "s")
            val bytes = s.toByteArray(Charsets.UTF_8).size
            val cps = s.codePoints().toArray().map { "U+${it.toString(16).uppercase().padStart(4, '0')} (${String(Character.toChars(it))})" }
            ToolResultOutput("$bytes bytes · ${cps.size} chars", detailText = cps.joinToString("\n"), copyText = cps.joinToString(", "))
        },
        // 40
        t("dev_ascii_table", "ASCII / Char Code Converter", "Convert characters to decimal/hex ASCII codes or back", listOf("ascii", "char", "hex"),
            listOf(ToolField.TextField("v", "Text", "ABC123", "ABC123")), "Convert") { m ->
            val s = ToolExec.str(m, "v")
            val d = s.map { "'$it' -> DEC ${it.code} | HEX 0x${it.code.toString(16).uppercase()} | BIN ${it.code.toString(2).padStart(8, '0')}" }.joinToString("\n")
            ToolResultOutput("${s.length} character(s)", detailText = d, copyText = d)
        },
        // 41
        t("dev_bitwise_calc", "Bitwise AND / OR / XOR Calculator", "Evaluate 32-bit bitwise operations in Dec, Hex & Bin", listOf("bitwise", "xor", "binary"),
            listOf(
                ToolField.NumberField("a", "A (int)", "12", "12", false),
                ToolField.NumberField("b", "B (int)", "10", "10", false)
            )) { m ->
            val a = ToolExec.intVal(m, "a", 12)
            val b = ToolExec.intVal(m, "b", 10)
            val d = "A & B (AND): ${a and b}\nA | B (OR): ${a or b}\nA ^ B (XOR): ${a xor b}\nA << 1: ${a shl 1}\nA >> 1: ${a shr 1}"
            ToolResultOutput("AND ${a and b} · OR ${a or b} · XOR ${a xor b}", detailText = d, copyText = d)
        },
        // 42
        t("dev_chmod_calc", "Linux Chmod Permission Calculator", "Convert 3-digit chmod (e.g. 755) to rwx flags", listOf("chmod", "linux", "permissions"),
            listOf(ToolField.TextField("m", "Octal Mode (3 digits)", "755", "755"))) { m ->
            val s = ToolExec.str(m, "m").trim()
            if (s.length != 3 || s.any { it !in '0'..'7' }) return@t ToolExec.err("Enter 3 octal digits (000 - 777)")
            val toRwx: (Char) -> String = { ch ->
                val v = ch - '0'
                "${if (v and 4 != 0) 'r' else '-'}${if (v and 2 != 0) 'w' else '-'}${if (v and 1 != 0) 'x' else '-'}"
            }
            val rwx = "${toRwx(s[0])}${toRwx(s[1])}${toRwx(s[2])}"
            ToolResultOutput("$s -> -$rwx", detailText = "chmod $s file\nOwner: ${toRwx(s[0])}\nGroup: ${toRwx(s[1])}\nOthers: ${toRwx(s[2])}", copyText = "chmod $s")
        },
        // 43
        t("dev_robots_builder", "robots.txt Generator", "Create crawler Allow/Disallow directives + sitemap", listOf("robots", "seo"),
            listOf(
                ToolField.ChoiceField("p", "Rule", listOf("Allow All", "Disallow /admin", "Disallow All"), 1),
                ToolField.TextField("s", "Sitemap URL", "https://example.com/sitemap.xml", "https://example.com/sitemap.xml")
            ), "Generate") { m ->
            val body = when (ToolExec.str(m, "p")) {
                "Allow All" -> "User-agent: *\nAllow: /"
                "Disallow All" -> "User-agent: *\nDisallow: /"
                else -> "User-agent: *\nDisallow: /admin/\nDisallow: /private/"
            }
            val sm = ToolExec.str(m, "s").trim()
            val out = if (sm.isNotEmpty()) "$body\n\nSitemap: $sm" else body
            ToolResultOutput("robots.txt Ready", detailText = out, copyText = out)
        },
        // 44
        t("dev_seo_meta", "SEO Meta Tag Builder", "Build <title> & <meta name=\"description\"> tags", listOf("seo", "meta", "html"),
            listOf(
                ToolField.TextField("t", "Page Title", "Rare Tools — Fast Utilities", "Rare Tools — Fast Utilities"),
                ToolField.TextField("d", "Description", "548 privacy-first utilities on Android.", "548 privacy-first utilities on Android.", false, 2)
            ), "Build") { m ->
            val title = ToolExec.str(m, "t")
            val desc = ToolExec.str(m, "d")
            val out = "<title>$title</title>\n<meta name=\"description\" content=\"${desc.replace("\"", "&quot;")}\" />"
            ToolResultOutput("Title ${title.length}/60 · Desc ${desc.length}/155", detailText = out, copyText = out)
        },
        // 45
        t("dev_sitemap_xml", "XML Sitemap Generator", "Generate sitemap.xml entries from a list of URLs", listOf("sitemap", "xml", "seo"),
            listOf(ToolField.TextField("u", "URLs (one per line)", "https://example.com/\nhttps://example.com/tools", "https://example.com/\nhttps://example.com/tools", false, 3)), "Generate") { m ->
            val urls = ToolExec.lines(ToolExec.str(m, "u")).map { it.trim() }.filter { it.isNotEmpty() }
            val entries = urls.joinToString("\n") { "  <url><loc>$it</loc></url>" }
            val xml = "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n$entries\n</urlset>"
            ToolResultOutput("${urls.size} URL(s) in sitemap", detailText = xml, copyText = xml)
        },
        // 46
        t("dev_base_converter", "Radix Converter (Bin / Oct / Dec / Hex)", "Convert integers across Base 2, 8, 10 & 16", listOf("binary", "hex", "octal"),
            listOf(
                ToolField.TextField("v", "Value", "255", "255"),
                ToolField.ChoiceField("r", "Input Base", listOf("Decimal (10)", "Hex (16)", "Binary (2)", "Octal (8)"), 0)
            )) { m ->
            val radix = when {
                ToolExec.str(m, "r").contains("16") -> 16
                ToolExec.str(m, "r").contains("2") -> 2
                ToolExec.str(m, "r").contains("8") -> 8
                else -> 10
            }
            val n = ToolExec.str(m, "v").trim().removePrefix("0x").toLongOrNull(radix) ?: return@t ToolExec.err("Invalid number for base-$radix")
            val d = "DEC: $n\nHEX: 0x${n.toString(16).uppercase()}\nBIN: ${n.toString(2)}\nOCT: ${n.toString(8)}"
            ToolResultOutput("0x${n.toString(16).uppercase()}", detailText = d, copyText = d)
        },
        // 47
        t("dev_hex_string", "String ↔ Hex Bytes", "Encode UTF-8 text to hex bytes or decode hex", listOf("hex", "bytes"),
            listOf(
                ToolField.TextField("v", "Input", "Rare", "Rare"),
                ToolField.ChoiceField("m", "Mode", listOf("Text -> Hex", "Hex -> Text"), 0)
            ), "Convert") { m ->
            val s = ToolExec.str(m, "v")
            if (ToolExec.str(m, "m").startsWith("Hex")) {
                val c = s.replace(" ", "")
                if (c.length % 2 != 0) return@t ToolExec.err("Even hex digit count required")
                val out = runCatching { String(ByteArray(c.length / 2) { i -> c.substring(i * 2, i * 2 + 2).toInt(16).toByte() }, Charsets.UTF_8) }
                    .getOrElse { return@t ToolExec.err("Invalid hex") }
                ToolResultOutput(out, copyText = out)
            } else {
                val hex = s.toByteArray(Charsets.UTF_8).joinToString(" ") { "%02x".format(it) }
                ToolResultOutput(hex, copyText = hex)
            }
        },
        // 48
        t("dev_json_to_ts", "JSON to TypeScript Interface", "Infer TypeScript interface types from sample JSON", listOf("typescript", "json", "codegen"),
            listOf(
                ToolField.TextField("name", "Interface Name", "ToolItem", "ToolItem"),
                ToolField.TextField("j", "JSON Object", "{\"id\":\"1\",\"count\":548,\"active\":true}", "{\"id\":\"1\",\"count\":548,\"active\":true}", false, 3)
            ), "Generate TS") { m ->
            val obj = runCatching { JSONObject(ToolExec.str(m, "j")) }.getOrElse { return@t ToolExec.err("Enter a JSON object") }
            val name = ToolExec.str(m, "name", "Item").replace(Regex("[^A-Za-z0-9_]"), "")
            val fields = obj.keys().asSequence().map { k ->
                val v = obj.get(k)
                val tsType = when (v) {
                    is Boolean -> "boolean"
                    is Number -> "number"
                    is JSONArray -> "unknown[]"
                    is JSONObject -> "Record<string, unknown>"
                    else -> "string"
                }
                "  $k: $tsType;"
            }.joinToString("\n")
            val out = "export interface $name {\n$fields\n}"
            ToolResultOutput("interface $name", detailText = out, copyText = out)
        },
        // 49
        t("dev_json_to_kotlin", "JSON to Kotlin Data Class", "Generate Kotlin data class from sample JSON", listOf("kotlin", "json", "codegen"),
            listOf(
                ToolField.TextField("name", "Class Name", "ToolDto", "ToolDto"),
                ToolField.TextField("j", "JSON Object", "{\"id\":\"t1\",\"title\":\"Rare\",\"score\":99}", "{\"id\":\"t1\",\"title\":\"Rare\",\"score\":99}", false, 3)
            ), "Generate KT") { m ->
            val obj = runCatching { JSONObject(ToolExec.str(m, "j")) }.getOrElse { return@t ToolExec.err("Enter a JSON object") }
            val name = ToolExec.str(m, "name", "Model").replace(Regex("[^A-Za-z0-9_]"), "")
            val fields = obj.keys().asSequence().map { k ->
                val v = obj.get(k)
                val kt = when (v) {
                    is Boolean -> "Boolean"
                    is Int, is Long -> "Long"
                    is Double, is Float -> "Double"
                    is JSONArray -> "List<String>"
                    else -> "String"
                }
                "    val $k: $kt"
            }.joinToString(",\n")
            val out = "data class $name(\n$fields\n)"
            ToolResultOutput("data class $name", detailText = out, copyText = out)
        },
        // 50
        t("dev_json_path_keys", "JSON Keys & Depth Inspector", "List every nested key path inside JSON", listOf("json", "keys", "inspect"),
            listOf(ToolField.TextField("j", "JSON", "{\"app\":{\"name\":\"Rare\",\"ver\":1},\"ok\":true}", "{\"app\":{\"name\":\"Rare\",\"ver\":1},\"ok\":true}", false, 3)), "Inspect") { m ->
            val obj = runCatching { JSONObject(ToolExec.str(m, "j")) }.getOrElse { return@t ToolExec.err("Enter a JSON object") }
            val paths = mutableListOf<String>()
            fun walk(prefix: String, o: JSONObject) {
                o.keys().forEach { k ->
                    val p = if (prefix.isEmpty()) k else "$prefix.$k"
                    val v = o.get(k)
                    paths.add("$p (${v.javaClass.simpleName})")
                    if (v is JSONObject) walk(p, v)
                }
            }
            walk("", obj)
            ToolResultOutput("${paths.size} key path(s)", detailText = paths.joinToString("\n"), copyText = paths.joinToString("\n"))
        },
        // 51
        t("dev_query_to_json", "Query String to JSON", "Convert a=1&b=hello into a JSON object", listOf("query", "json"),
            listOf(ToolField.TextField("q", "Query String", "page=1&limit=25&sort=desc", "page=1&limit=25&sort=desc")), "Convert") { m ->
            val obj = JSONObject()
            ToolExec.str(m, "q").trim().removePrefix("?").split("&").filter { it.isNotEmpty() }.forEach { kv ->
                val p = kv.split("=", limit = 2)
                obj.put(URLDecoder.decode(p[0], "UTF-8"), URLDecoder.decode(p.getOrElse(1) { "" }, "UTF-8"))
            }
            val out = obj.toString(2)
            ToolResultOutput("${obj.length()} key(s)", detailText = out, copyText = out)
        },
        // 52
        t("dev_json_to_query", "JSON to Query String", "Convert flat JSON key-values into URL query string", listOf("json", "query", "url"),
            listOf(ToolField.TextField("j", "Flat JSON", "{\"q\":\"rare tools\",\"page\":2}", "{\"q\":\"rare tools\",\"page\":2}", false, 2)), "Convert") { m ->
            val obj = runCatching { JSONObject(ToolExec.str(m, "j")) }.getOrElse { return@t ToolExec.err("Enter a JSON object") }
            val qs = obj.keys().asSequence().map { k ->
                "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(obj.get(k).toString(), "UTF-8")}"
            }.joinToString("&")
            ToolResultOutput("?$qs", detailText = qs, copyText = qs)
        },
        // 53
        t("dev_js_minify", "JavaScript Comment & Space Stripper", "Compact simple JS snippets for bookmarklets", listOf("js", "minify"),
            listOf(ToolField.TextField("js", "JS Code", "// log\nfunction hi(name) {\n  return 'Hi ' + name;\n}", "// log\nfunction hi(name) {\n  return 'Hi ' + name;\n}", false, 3)), "Compact") { m ->
            val out = ToolExec.lines(ToolExec.str(m, "js"))
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("//") }
                .joinToString(" ")
                .replace(Regex("\\s+"), " ")
            ToolResultOutput("${out.length} chars", detailText = out, copyText = out)
        },
        // 54
        t("dev_uuid_validator", "UUID Format Validator", "Verify UUID version and variant RFC-4122 format", listOf("uuid", "validate"),
            listOf(ToolField.TextField("u", "UUID", "550e8400-e29b-41d4-a716-446655440000", "550e8400-e29b-41d4-a716-446655440000")), "Validate") { m ->
            val raw = ToolExec.str(m, "u").trim()
            val parsed = runCatching { UUID.fromString(raw) }.getOrNull()
                ?: return@t ToolResultOutput("Invalid UUID", isError = true)
            ToolResultOutput("Valid UUID (v${parsed.version()})", metrics = listOf(ToolResultMetric("Variant", parsed.variant().toString())))
        },
        // 55
        t("dev_docker_cmd", "Docker Run Command Builder", "Generate clean docker run flags for local containers", listOf("docker", "container", "cli"),
            listOf(
                ToolField.TextField("img", "Image", "nginx:alpine", "nginx:alpine"),
                ToolField.TextField("name", "Container Name", "web-proxy", "web-proxy"),
                ToolField.TextField("port", "Port Map (host:container)", "8080:80", "8080:80")
            ), "Build") { m ->
            val cmd = "docker run -d --name ${ToolExec.str(m, "name", "app")} -p ${ToolExec.str(m, "port", "8080:80")} --restart unless-stopped ${ToolExec.str(m, "img", "nginx:alpine")}"
            ToolResultOutput("Docker Command Ready", detailText = cmd, copyText = cmd)
        }
    )
}
