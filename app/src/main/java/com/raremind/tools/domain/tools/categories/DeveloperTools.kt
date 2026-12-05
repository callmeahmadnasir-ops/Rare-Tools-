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

object DeveloperTools {
    private val httpStatusDescriptions = mapOf(
        200 to "OK — Request succeeded",
        201 to "Created — Resource created successfully",
        204 to "No Content — Succeeded with empty body",
        301 to "Moved Permanently — Permanent redirect",
        302 to "Found — Temporary redirect",
        304 to "Not Modified — Use cached response",
        400 to "Bad Request — Invalid syntax or parameters",
        401 to "Unauthorized — Authentication required",
        403 to "Forbidden — Authenticated but lacks permission",
        404 to "Not Found — Resource does not exist",
        405 to "Method Not Allowed — HTTP verb not supported",
        408 to "Request Timeout — Server timed out waiting",
        409 to "Conflict — Resource state conflict",
        413 to "Payload Too Large — Request body exceeds limit",
        415 to "Unsupported Media Type — Wrong Content-Type",
        422 to "Unprocessable Entity — Validation failed",
        429 to "Too Many Requests — Rate limit exceeded",
        500 to "Internal Server Error — Unexpected server failure",
        502 to "Bad Gateway — Invalid upstream response",
        503 to "Service Unavailable — Server overloaded or down",
        504 to "Gateway Timeout — Upstream did not respond in time"
    )

    val all: List<UtilityToolDef> = listOf(
        // 1
        UtilityToolDef(
            id = "dev_json_format",
            title = "JSON Pretty Formatter & Validator",
            subtitle = "Validate JSON syntax and indent cleanly for reading",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("json", "format", "pretty", "validate", "lint"),
            fields = listOf(
                ToolField.TextField("json", "Raw JSON", "{\"app\":\"Rare Tools\",\"tools\":200,\"online\":true}", "{\"app\":\"Rare Tools\",\"tools\":200,\"online\":true}", singleLine = false, minLines = 4)
            ),
            actionLabel = "Format JSON",
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "json").trim()
                val formatted = runCatching {
                    when (val parsed = JSONTokener(raw).nextValue()) {
                        is JSONObject -> parsed.toString(2)
                        is JSONArray -> parsed.toString(2)
                        else -> return@UtilityToolDef ToolExec.err("Enter a JSON object {...} or array [...]")
                    }
                }.getOrElse { e ->
                    return@UtilityToolDef ToolExec.err("Invalid JSON: ${e.message ?: "syntax error"}")
                }
                ToolResultOutput(
                    headline = "Valid JSON (${ToolExec.lines(formatted).size} lines)",
                    detailText = formatted,
                    copyText = formatted
                )
            }
        ),
        // 2
        UtilityToolDef(
            id = "dev_json_minify",
            title = "JSON Minifier & Byte Saver",
            subtitle = "Strip indentation and whitespace from JSON payloads",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("json", "minify", "compact", "whitespace"),
            fields = listOf(
                ToolField.TextField("json", "JSON Input", "{\n  \"name\": \"Rare Tools\",\n  \"v\": 1\n}", "{\n  \"name\": \"Rare Tools\",\n  \"v\": 1\n}", singleLine = false, minLines = 4)
            ),
            actionLabel = "Minify",
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "json").trim()
                val minified = runCatching {
                    when (val parsed = JSONTokener(raw).nextValue()) {
                        is JSONObject -> parsed.toString()
                        is JSONArray -> parsed.toString()
                        else -> return@UtilityToolDef ToolExec.err("Enter a JSON object or array")
                    }
                }.getOrElse { return@UtilityToolDef ToolExec.err("Invalid JSON syntax") }
                ToolResultOutput(
                    headline = "${minified.length} chars (saved ${(raw.length - minified.length).coerceAtLeast(0)})",
                    detailText = minified,
                    copyText = minified
                )
            }
        ),
        // 3
        UtilityToolDef(
            id = "dev_csv_to_json",
            title = "CSV to JSON Converter",
            subtitle = "Convert header + rows CSV text into JSON array",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("csv", "json", "convert", "table"),
            fields = listOf(
                ToolField.TextField("csv", "CSV Data", "name,role\nAli,Editor\nSara,Student", "name,role\nAli,Editor\nSara,Student", singleLine = false, minLines = 4)
            ),
            actionLabel = "Convert",
            execute = { inputs ->
                val rows = ToolExec.lines(ToolExec.str(inputs, "csv")).map { it.trim() }.filter { it.isNotEmpty() }
                if (rows.size < 2) return@UtilityToolDef ToolExec.err("Provide a header row and at least 1 data row")
                val headers = rows.first().split(",").map { it.trim() }
                val arr = JSONArray()
                for (r in rows.drop(1)) {
                    val cols = r.split(",").map { it.trim() }
                    val obj = JSONObject()
                    headers.forEachIndexed { idx, h ->
                        obj.put(h, cols.getOrElse(idx) { "" })
                    }
                    arr.put(obj)
                }
                val out = arr.toString(2)
                ToolResultOutput(headline = "${arr.length()} JSON objects", detailText = out, copyText = out)
            }
        ),
        // 4
        UtilityToolDef(
            id = "dev_regex_tester",
            title = "Live Regex Match Tester",
            subtitle = "Test Kotlin/Java regular expressions and see every match",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("regex", "pattern", "match", "test"),
            fields = listOf(
                ToolField.TextField("pattern", "Regex Pattern", "#[A-Za-z0-9_]+", "#[A-Za-z0-9_]+"),
                ToolField.TextField("sample", "Sample Text", "Testing #RareTools and #Android2026!", "Testing #RareTools and #Android2026!", singleLine = false, minLines = 3)
            ),
            actionLabel = "Test Regex",
            execute = { inputs ->
                val pat = ToolExec.str(inputs, "pattern")
                val text = ToolExec.str(inputs, "sample")
                if (pat.isEmpty()) return@UtilityToolDef ToolExec.err("Enter a regex pattern")
                val regex = runCatching { Regex(pat) }.getOrElse { e ->
                    return@UtilityToolDef ToolExec.err("Regex error: ${e.message}")
                }
                val matches = regex.findAll(text).mapIndexed { idx, m ->
                    "${idx + 1}. \"${m.value}\" [${m.range.first}..${m.range.last}]"
                }.toList()
                ToolResultOutput(
                    headline = "${matches.size} match(es) found",
                    detailText = if (matches.isEmpty()) "No matches" else matches.joinToString("\n"),
                    copyText = matches.joinToString("\n")
                )
            }
        ),
        // 5
        UtilityToolDef(
            id = "dev_dp_px",
            title = "Android dp / sp ↔ px Converter",
            subtitle = "Convert dp to pixels across mdpi, hdpi, xhdpi, xxhdpi, xxxhdpi",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("android", "dp", "px", "sp", "density", "dpi"),
            fields = listOf(
                ToolField.NumberField("dp", "Size (dp)", "16", "16")
            ),
            execute = { inputs ->
                val dp = ToolExec.num(inputs, "dp", 16.0)
                val densities = listOf("mdpi (1x)" to 1.0, "hdpi (1.5x)" to 1.5, "xhdpi (2x)" to 2.0, "xxhdpi (3x)" to 3.0, "xxxhdpi (4x)" to 4.0)
                val detail = densities.joinToString("\n") { (name, scale) -> "$name -> ${ToolExec.fmt(dp * scale, 1)} px" }
                ToolResultOutput(
                    headline = "xxhdpi: ${ToolExec.fmt(dp * 3.0, 1)} px",
                    detailText = detail,
                    copyText = detail
                )
            }
        ),
        // 6
        UtilityToolDef(
            id = "dev_css_px_rem",
            title = "CSS px ↔ rem Converter",
            subtitle = "Convert pixel measurements to rem using root font size",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("css", "px", "rem", "em", "web"),
            fields = listOf(
                ToolField.NumberField("px", "Pixels (px)", "24", "24"),
                ToolField.NumberField("base", "Root Base (px)", "16", "16")
            ),
            execute = { inputs ->
                val px = ToolExec.num(inputs, "px", 24.0)
                val base = ToolExec.num(inputs, "base", 16.0).coerceAtLeast(1.0)
                val rem = px / base
                ToolResultOutput(
                    headline = "${ToolExec.fmt(rem, 4)} rem",
                    metrics = listOf(ToolResultMetric("Pixels", "${ToolExec.fmt(px, 1)} px")),
                    copyText = "${ToolExec.fmt(rem, 4)}rem"
                )
            }
        ),
        // 7
        UtilityToolDef(
            id = "dev_utm_builder",
            title = "UTM Campaign Link Builder",
            subtitle = "Generate clean Google Analytics / marketing tracking URLs",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("utm", "url", "campaign", "analytics", "seo"),
            fields = listOf(
                ToolField.TextField("url", "Website URL", "https://example.com/offer", "https://example.com/offer"),
                ToolField.TextField("source", "utm_source", "youtube", "youtube"),
                ToolField.TextField("medium", "utm_medium", "video", "video"),
                ToolField.TextField("campaign", "utm_campaign", "spring_launch", "spring_launch")
            ),
            actionLabel = "Build Link",
            execute = { inputs ->
                val base = ToolExec.str(inputs, "url").trim()
                if (base.isEmpty()) return@UtilityToolDef ToolExec.err("Enter destination URL")
                val params = listOf(
                    "utm_source" to ToolExec.str(inputs, "source").trim(),
                    "utm_medium" to ToolExec.str(inputs, "medium").trim(),
                    "utm_campaign" to ToolExec.str(inputs, "campaign").trim()
                ).filter { it.second.isNotEmpty() }
                val sep = if ("?" in base) "&" else "?"
                val query = params.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }
                val finalUrl = if (query.isEmpty()) base else "$base$sep$query"
                ToolResultOutput(headline = "Tracking URL Ready", detailText = finalUrl, copyText = finalUrl)
            }
        ),
        // 8
        UtilityToolDef(
            id = "dev_seo_meta",
            title = "SEO Meta Tags & Snippet Checker",
            subtitle = "Check title/description lengths and build HTML <meta> tags",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("seo", "meta", "html", "title", "description"),
            fields = listOf(
                ToolField.TextField("title", "Page Title (max ~60)", "Rare Tools — Fast Online Utilities", "Rare Tools — Fast Online Utilities"),
                ToolField.TextField("desc", "Meta Description (max ~155)", "Compress photos, generate QR codes, calculate formulas, and run 200 fast utilities.", "Compress photos, generate QR codes, calculate formulas, and run 200 fast utilities.", singleLine = false, minLines = 2)
            ),
            actionLabel = "Build Tags",
            execute = { inputs ->
                val t = ToolExec.str(inputs, "title").trim()
                val d = ToolExec.str(inputs, "desc").trim()
                val tags = "<title>$t</title>\n<meta name=\"description\" content=\"${d.replace("\"", "&quot;")}\" />"
                ToolResultOutput(
                    headline = "Title ${t.length}/60 · Desc ${d.length}/155",
                    detailText = tags,
                    copyText = tags
                )
            }
        ),
        // 9
        UtilityToolDef(
            id = "dev_robots_txt",
            title = "robots.txt Generator",
            subtitle = "Generate standard crawler directives + sitemap line",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("robots", "seo", "crawler", "sitemap"),
            fields = listOf(
                ToolField.ChoiceField("policy", "Crawler Policy", listOf("Allow All", "Disallow /admin & /api", "Disallow All"), 1),
                ToolField.TextField("sitemap", "Sitemap URL", "https://example.com/sitemap.xml", "https://example.com/sitemap.xml")
            ),
            actionLabel = "Generate",
            execute = { inputs ->
                val policy = ToolExec.str(inputs, "policy")
                val sitemap = ToolExec.str(inputs, "sitemap").trim()
                val rules = when {
                    policy.contains("Allow All") -> "User-agent: *\nAllow: /"
                    policy.contains("Disallow All") -> "User-agent: *\nDisallow: /"
                    else -> "User-agent: *\nDisallow: /admin/\nDisallow: /api/"
                }
                val out = if (sitemap.isNotEmpty()) "$rules\n\nSitemap: $sitemap" else rules
                ToolResultOutput(headline = "robots.txt Generated", detailText = out, copyText = out)
            }
        ),
        // 10
        UtilityToolDef(
            id = "dev_opengraph_tags",
            title = "OpenGraph Social Meta Builder",
            subtitle = "Create og:title, og:description & og:url tags for link previews",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("opengraph", "og", "social", "preview", "meta"),
            fields = listOf(
                ToolField.TextField("title", "og:title", "Rare Tools", "Rare Tools"),
                ToolField.TextField("desc", "og:description", "200 fast utility tools on Android.", "200 fast utility tools on Android."),
                ToolField.TextField("url", "og:url", "https://raretools.example.com", "https://raretools.example.com")
            ),
            actionLabel = "Build OG",
            execute = { inputs ->
                val t = ToolExec.str(inputs, "title")
                val d = ToolExec.str(inputs, "desc")
                val u = ToolExec.str(inputs, "url")
                val out = """
                    <meta property="og:type" content="website" />
                    <meta property="og:title" content="$t" />
                    <meta property="og:description" content="$d" />
                    <meta property="og:url" content="$u" />
                """.trimIndent()
                ToolResultOutput(headline = "4 OpenGraph Tags Ready", detailText = out, copyText = out)
            }
        ),
        // 11
        UtilityToolDef(
            id = "dev_markdown_table",
            title = "CSV to Markdown Table",
            subtitle = "Convert comma-separated rows into aligned Markdown tables",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("markdown", "table", "readme", "docs"),
            fields = listOf(
                ToolField.TextField("csv", "CSV Rows", "Tool,Category,Status\nCompressor,Editors,Ready\nQR Code,Security,Ready", "Tool,Category,Status\nCompressor,Editors,Ready\nQR Code,Security,Ready", singleLine = false, minLines = 4)
            ),
            actionLabel = "Build Table",
            execute = { inputs ->
                val rows = ToolExec.lines(ToolExec.str(inputs, "csv")).map { it.trim() }.filter { it.isNotEmpty() }
                if (rows.isEmpty()) return@UtilityToolDef ToolExec.err("Enter at least 1 row")
                val splitRows = rows.map { it.split(",").map { c -> c.trim() } }
                val colCount = splitRows.maxOf { it.size }
                val header = (0 until colCount).joinToString(" | ", "| ", " |") { splitRows.first().getOrElse(it) { "" } }
                val sep = (0 until colCount).joinToString(" | ", "| ", " |") { "---" }
                val body = splitRows.drop(1).map { r ->
                    (0 until colCount).joinToString(" | ", "| ", " |") { r.getOrElse(it) { "" } }
                }
                val md = (listOf(header, sep) + body).joinToString("\n")
                ToolResultOutput(headline = "${splitRows.size} Row Table", detailText = md, copyText = md)
            }
        ),
        // 12
        UtilityToolDef(
            id = "dev_sql_in_list",
            title = "SQL IN (...) Clause Formatter",
            subtitle = "Turn raw lines or IDs into quoted SQL IN ('a', 'b') lists",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("sql", "in", "query", "ids"),
            fields = listOf(
                ToolField.TextField("items", "Values (lines/commas)", "101\n102\n105", "101\n102\n105", singleLine = false, minLines = 3),
                ToolField.ChoiceField("quote", "Quotes", listOf("Single Quoted ('val')", "Numeric (unquoted)"), 0)
            ),
            actionLabel = "Format SQL",
            execute = { inputs ->
                val items = ToolExec.str(inputs, "items").split(",", "\n", ";")
                    .map { it.trim() }.filter { it.isNotEmpty() }
                if (items.isEmpty()) return@UtilityToolDef ToolExec.err("Add at least 1 value")
                val quoted = ToolExec.str(inputs, "quote").startsWith("Single")
                val joined = items.joinToString(", ") { v ->
                    if (quoted) "'${v.replace("'", "''")}'" else v
                }
                val out = "IN ($joined)"
                ToolResultOutput(headline = "${items.size} items in IN()", detailText = out, copyText = out)
            }
        ),
        // 13
        UtilityToolDef(
            id = "dev_env_sorter",
            title = ".env Config Sorter & Validator",
            subtitle = "Sort KEY=VALUE environment lines & detect duplicates",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("env", "dotenv", "config", "sort"),
            fields = listOf(
                ToolField.TextField("env", ".env Content", "PORT=8080\nAPI_URL=https://api.example.com\nDEBUG=false", "PORT=8080\nAPI_URL=https://api.example.com\nDEBUG=false", singleLine = false, minLines = 4)
            ),
            actionLabel = "Sort & Validate",
            execute = { inputs ->
                val validLines = ToolExec.lines(ToolExec.str(inputs, "env"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                val pairs = validLines.mapNotNull { line ->
                    val idx = line.indexOf('=')
                    if (idx <= 0) null else line.substring(0, idx).trim() to line.substring(idx + 1).trim()
                }
                val dupKeys = pairs.groupBy { it.first }.filter { it.value.size > 1 }.keys
                val sorted = pairs.sortedBy { it.first }.joinToString("\n") { "${it.first}=${it.second}" }
                ToolResultOutput(
                    headline = "${pairs.size} keys (${dupKeys.size} duplicates)",
                    detailText = sorted,
                    copyText = sorted
                )
            }
        ),
        // 14
        UtilityToolDef(
            id = "dev_query_parser",
            title = "URL Query String Inspector",
            subtitle = "Break any URL into scheme, host, path & decoded query params",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("url", "query", "params", "parse", "uri"),
            fields = listOf(
                ToolField.TextField("url", "Full URL", "https://api.example.com/v2/search?q=android+tools&page=3", "https://api.example.com/v2/search?q=android+tools&page=3", singleLine = false, minLines = 2)
            ),
            actionLabel = "Parse URL",
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "url").trim()
                val uri = runCatching { URI(raw) }.getOrElse { return@UtilityToolDef ToolExec.err("Invalid URI syntax") }
                val params = (uri.rawQuery ?: "").split("&").filter { it.isNotEmpty() }.map { kv ->
                    val p = kv.split("=", limit = 2)
                    val k = URLDecoder.decode(p[0], "UTF-8")
                    val v = if (p.size > 1) URLDecoder.decode(p[1], "UTF-8") else ""
                    "$k = $v"
                }
                val out = buildString {
                    appendLine("Scheme: ${uri.scheme ?: "—"}")
                    appendLine("Host: ${uri.host ?: "—"}")
                    appendLine("Path: ${uri.path ?: "/"}")
                    appendLine("Params (${params.size}):")
                    params.forEach { appendLine("• $it") }
                }.trim()
                ToolResultOutput(headline = "${params.size} Query Param(s)", detailText = out, copyText = out)
            }
        ),
        // 15
        UtilityToolDef(
            id = "dev_utf8_inspector",
            title = "UTF-8 Byte & Codepoint Inspector",
            subtitle = "Inspect exact UTF-8 byte count and U+ codepoints per character",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("utf8", "unicode", "codepoint", "bytes", "emoji"),
            fields = listOf(
                ToolField.TextField("text", "Text", "Rare 🚀", "Rare 🚀")
            ),
            actionLabel = "Inspect",
            execute = { inputs ->
                val text = ToolExec.str(inputs, "text")
                val bytes = text.toByteArray(Charsets.UTF_8).size
                val cps = text.codePoints().toArray().map { cp ->
                    "U+${cp.toString(16).uppercase().padStart(4, '0')} (${String(Character.toChars(cp))})"
                }
                ToolResultOutput(
                    headline = "$bytes UTF-8 bytes · ${cps.size} codepoints",
                    detailText = cps.joinToString("\n"),
                    copyText = cps.joinToString(", ")
                )
            }
        ),
        // 16
        UtilityToolDef(
            id = "dev_ipv4_cidr",
            title = "IPv4 CIDR Subnet Calculator",
            subtitle = "Compute network address, broadcast, netmask & usable hosts",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("ip", "ipv4", "cidr", "subnet", "network"),
            fields = listOf(
                ToolField.TextField("cidr", "CIDR Block", "192.168.1.10/24", "192.168.1.10/24")
            ),
            execute = { inputs ->
                val parts = ToolExec.str(inputs, "cidr").trim().split("/")
                if (parts.size != 2) return@UtilityToolDef ToolExec.err("Use format a.b.c.d/prefix")
                val octets = parts[0].split(".").mapNotNull { it.toIntOrNull() }
                val prefix = parts[1].toIntOrNull()
                if (octets.size != 4 || octets.any { it !in 0..255 } || prefix == null || prefix !in 0..32) {
                    return@UtilityToolDef ToolExec.err("Invalid IPv4 address or prefix (0-32)")
                }
                val ip = ((octets[0].toLong() shl 24) or (octets[1].toLong() shl 16) or (octets[2].toLong() shl 8) or octets[3].toLong()) and 0xFFFFFFFFL
                val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
                val net = ip and mask
                val bcast = net or (mask.inv() and 0xFFFFFFFFL)
                val usable = if (prefix >= 31) (if (prefix == 32) 1L else 2L) else (bcast - net - 1L).coerceAtLeast(0L)
                val toIp: (Long) -> String = { v -> "${(v shr 24) and 255}.${(v shr 16) and 255}.${(v shr 8) and 255}.${v and 255}" }
                val detail = "Network: ${toIp(net)}\nBroadcast: ${toIp(bcast)}\nNetmask: ${toIp(mask)}\nUsable Hosts: $usable"
                ToolResultOutput(headline = "${toIp(net)}/$prefix ($usable hosts)", detailText = detail, copyText = detail)
            }
        ),
        // 17
        UtilityToolDef(
            id = "dev_mac_formatter",
            title = "MAC Address Formatter",
            subtitle = "Reformat hardware MAC addresses into colon, dash & Cisco dots",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("mac", "network", "format", "hardware"),
            fields = listOf(
                ToolField.TextField("mac", "MAC Address", "a4:83:e7:2b:90:1f", "a4:83:e7:2b:90:1f")
            ),
            actionLabel = "Format",
            execute = { inputs ->
                val clean = ToolExec.str(inputs, "mac").filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }.uppercase()
                if (clean.length != 12) return@UtilityToolDef ToolExec.err("MAC address must contain 12 hex digits")
                val pairs = clean.chunked(2)
                val colon = pairs.joinToString(":")
                val dash = pairs.joinToString("-")
                val dot = clean.chunked(4).joinToString(".")
                val out = "Colon: $colon\nDash: $dash\nCisco Dot: $dot\nPlain: $clean"
                ToolResultOutput(headline = colon, detailText = out, copyText = colon)
            }
        ),
        // 18
        UtilityToolDef(
            id = "dev_compose_color",
            title = "Hex to Jetpack Compose Color()",
            subtitle = "Convert #RRGGBB hex to Compose Color(0xFF...) & Android XML",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("compose", "kotlin", "color", "hex", "android"),
            fields = listOf(
                ToolField.TextField("hex", "Hex Color", "#0B57D0", "#0B57D0")
            ),
            actionLabel = "Convert",
            execute = { inputs ->
                val color = ToolExec.parseHexColor(ToolExec.str(inputs, "hex"))
                    ?: return@UtilityToolDef ToolExec.err("Enter valid hex like #0B57D0")
                val argbHex = "%08X".format(color)
                val compose = "Color(0x$argbHex)"
                val xml = "<color name=\"brand_color\">#$argbHex</color>"
                ToolResultOutput(headline = compose, detailText = "$compose\n$xml", copyText = compose)
            }
        ),
        // 19
        UtilityToolDef(
            id = "dev_semver_compare",
            title = "Semantic Version (SemVer) Comparer",
            subtitle = "Compare two Major.Minor.Patch version strings accurately",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("semver", "version", "compare", "release"),
            fields = listOf(
                ToolField.TextField("v1", "Version A", "1.4.12", "1.4.12"),
                ToolField.TextField("v2", "Version B", "1.10.0", "1.10.0")
            ),
            actionLabel = "Compare",
            execute = { inputs ->
                val p1 = ToolExec.str(inputs, "v1").trim().removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
                val p2 = ToolExec.str(inputs, "v2").trim().removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
                if (p1.isEmpty() || p2.isEmpty()) return@UtilityToolDef ToolExec.err("Use numeric versions like 1.2.3")
                val maxLen = maxOf(p1.size, p2.size)
                var cmp = 0
                for (i in 0 until maxLen) {
                    val a = p1.getOrElse(i) { 0 }
                    val b = p2.getOrElse(i) { 0 }
                    if (a != b) {
                        cmp = a.compareTo(b)
                        break
                    }
                }
                val msg = when {
                    cmp > 0 -> "${ToolExec.str(inputs, "v1")} is NEWER than ${ToolExec.str(inputs, "v2")}"
                    cmp < 0 -> "${ToolExec.str(inputs, "v2")} is NEWER than ${ToolExec.str(inputs, "v1")}"
                    else -> "Both versions are EQUAL"
                }
                ToolResultOutput(headline = msg)
            }
        ),
        // 20
        UtilityToolDef(
            id = "dev_http_status",
            title = "HTTP Status Code Lookup",
            subtitle = "Look up meaning of HTTP 2xx, 3xx, 4xx & 5xx status codes",
            category = ToolCategory.DEVELOPER,
            keywords = listOf("http", "status", "404", "500", "api", "rest"),
            fields = listOf(
                ToolField.NumberField("code", "Status Code", "429", "429", allowDecimal = false)
            ),
            actionLabel = "Lookup",
            execute = { inputs ->
                val code = ToolExec.intVal(inputs, "code", 429)
                val desc = httpStatusDescriptions[code] ?: when (code) {
                    in 100..199 -> "1xx Informational"
                    in 200..299 -> "2xx Success"
                    in 300..399 -> "3xx Redirection"
                    in 400..499 -> "4xx Client Error"
                    in 500..599 -> "5xx Server Error"
                    else -> "Unknown HTTP Status Code"
                }
                ToolResultOutput(headline = "$code — $desc")
            }
        )
    )
}
