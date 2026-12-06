package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import org.json.JSONObject
import kotlin.math.pow

object DeveloperJellyToolsB {
    private fun d(
        id: String,
        title: String,
        subtitle: String,
        kw: List<String>,
        fields: List<ToolField>,
        action: String = "Generate",
        exec: (Map<String, String>) -> ToolResultOutput
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.DEVELOPER, kw, fields = fields, actionLabel = action, execute = exec)

    val all: List<UtilityToolDef> = listOf(
        // 56
        d("dev_regex_library", "Common Regex Pattern Reference", "Copy battle-tested regex for Email, URL, IPv4, Hex & Phone", listOf("regex", "pattern"),
            listOf(ToolField.ChoiceField("t", "Pattern", listOf("Email", "URL", "IPv4", "Hex Color", "Strong Password", "ISO Date"), 0))) { m ->
            val map = mapOf(
                "Email" to "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                "URL" to "^https?://[\\w.-]+(:\\d+)?(/\\S*)?$",
                "IPv4" to "^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$",
                "Hex Color" to "^#?([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$",
                "Strong Password" to "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&]).{8,}$",
                "ISO Date" to "^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$"
            )
            val sel = ToolExec.str(m, "t", "Email")
            val rx = map[sel].orEmpty()
            ToolResultOutput(sel, detailText = rx, copyText = rx)
        },
        // 57
        d("dev_ieee754_float", "IEEE-754 Float Bit Inspector", "Inspect 32-bit sign, exponent & mantissa of floats", listOf("float", "ieee754", "bits"),
            listOf(ToolField.NumberField("f", "Float Value", "3.14", "3.14")), "Inspect") { m ->
            val v = ToolExec.num(m, "f", 3.14).toFloat()
            val bits = java.lang.Float.floatToIntBits(v)
            val bin = Integer.toBinaryString(bits).padStart(32, '0')
            val d = "Hex: 0x${Integer.toHexString(bits).uppercase()}\nSign: ${bin[0]}\nExponent: ${bin.substring(1, 9)}\nMantissa: ${bin.substring(9)}"
            ToolResultOutput("0x${Integer.toHexString(bits).uppercase()}", detailText = d, copyText = d)
        },
        // 58
        d("dev_twos_complement", "Two's Complement Binary Inspector", "Convert signed integers to 8/16-bit two's complement", listOf("binary", "signed"),
            listOf(ToolField.NumberField("n", "Signed Integer (-128..127)", "-42", "-42", false)), "Convert") { m ->
            val n = ToolExec.intVal(m, "n", -42).coerceIn(-32768, 32767)
            val b8 = (n and 0xFF).toString(2).padStart(8, '0')
            val b16 = (n and 0xFFFF).toString(2).padStart(16, '0')
            ToolResultOutput("8-bit: $b8", detailText = "16-bit: $b16\nHex: 0x${(n and 0xFFFF).toString(16).uppercase()}", copyText = b8)
        },
        // 59
        d("dev_unicode_escape", "Unicode \\uXXXX Escaper", "Convert text with emojis/symbols to \\uXXXX escapes", listOf("unicode", "escape"),
            listOf(ToolField.TextField("s", "Text", "Café ✓", "Café ✓")), "Escape") { m ->
            val out = ToolExec.str(m, "s").map { ch -> if (ch.code > 127) "\\u%04X".format(ch.code) else ch.toString() }.joinToString("")
            ToolResultOutput(out, copyText = out)
        },
        // 60
        d("dev_basic_auth", "HTTP Basic Auth Header Builder", "Encode username:password into Authorization: Basic ...", listOf("http", "auth", "basic"),
            listOf(ToolField.TextField("u", "Username", "admin", "admin"), ToolField.TextField("p", "Password", "secret", "secret"))) { m ->
            val tok = java.util.Base64.getEncoder().encodeToString("${ToolExec.str(m, "u")}:${ToolExec.str(m, "p")}".toByteArray())
            val hdr = "Authorization: Basic $tok"
            ToolResultOutput("Header Ready", detailText = hdr, copyText = hdr)
        },
        // 61
        d("dev_bearer_curl", "Bearer Token Header Formatter", "Wrap API key into Authorization: Bearer header", listOf("bearer", "token", "header"),
            listOf(ToolField.TextField("t", "Token", "tok_live_12345", "tok_live_12345"))) { m ->
            val hdr = "Authorization: Bearer ${ToolExec.str(m, "t").trim()}"
            ToolResultOutput("Bearer Header", detailText = hdr, copyText = hdr)
        },
        // 62
        d("dev_cors_headers", "CORS Response Headers Builder", "Generate standard Access-Control-Allow-* headers", listOf("cors", "http", "headers"),
            listOf(
                ToolField.TextField("origin", "Allowed Origin", "https://example.com", "https://example.com"),
                ToolField.TextField("methods", "Methods", "GET, POST, OPTIONS", "GET, POST, OPTIONS")
            )) { m ->
            val out = "Access-Control-Allow-Origin: ${ToolExec.str(m, "origin", "*")}\nAccess-Control-Allow-Methods: ${ToolExec.str(m, "methods", "GET, POST")}\nAccess-Control-Allow-Headers: Content-Type, Authorization"
            ToolResultOutput("CORS Headers", detailText = out, copyText = out)
        },
        // 63
        d("dev_nginx_proxy", "Nginx Reverse Proxy Snippet", "Generate server block forwarding traffic to local port", listOf("nginx", "proxy", "server"),
            listOf(
                ToolField.TextField("dom", "Domain", "api.example.com", "api.example.com"),
                ToolField.NumberField("port", "Upstream Port", "3000", "3000", false)
            )) { m ->
            val dom = ToolExec.str(m, "dom", "example.com")
            val p = ToolExec.intVal(m, "port", 3000)
            val cfg = "server {\n  listen 80;\n  server_name $dom;\n  location / {\n    proxy_pass http://127.0.0.1:$p;\n    proxy_set_header Host \$host;\n    proxy_set_header X-Real-IP \$remote_addr;\n  }\n}"
            ToolResultOutput("Nginx Config", detailText = cfg, copyText = cfg)
        },
        // 64
        d("dev_dockerfile_gen", "Dockerfile Template Generator", "Generate multi-stage or slim Dockerfile starter", listOf("docker", "dockerfile"),
            listOf(ToolField.ChoiceField("stack", "Runtime", listOf("Node 22 Alpine", "Python 3.12 Slim", "Static Nginx"), 0))) { m ->
            val df = when (ToolExec.str(m, "stack")) {
                "Python 3.12 Slim" -> "FROM python:3.12-slim\nWORKDIR /app\nCOPY requirements.txt .\nRUN pip install --no-cache-dir -r requirements.txt\nCOPY . .\nCMD [\"python\", \"main.py\"]"
                "Static Nginx" -> "FROM nginx:alpine\nCOPY dist /usr/share/nginx/html\nEXPOSE 80"
                else -> "FROM node:22-alpine\nWORKDIR /app\nCOPY package*.json ./\nRUN npm ci --omit=dev\nCOPY . .\nCMD [\"node\", \"index.js\"]"
            }
            ToolResultOutput("Dockerfile", detailText = df, copyText = df)
        },
        // 65
        d("dev_package_scripts", "Node package.json Starter", "Generate clean ESM package.json manifest", listOf("npm", "node", "json"),
            listOf(ToolField.TextField("n", "Package Name", "rare-utility", "rare-utility"), ToolField.TextField("v", "Version", "1.0.0", "1.0.0"))) { m ->
            val out = JSONObject().apply {
                put("name", ToolExec.str(m, "n", "app"))
                put("version", ToolExec.str(m, "v", "1.0.0"))
                put("type", "module")
                put("scripts", JSONObject().apply { put("dev", "node src/index.js"); put("test", "node --test") })
            }.toString(2)
            ToolResultOutput("package.json", detailText = out, copyText = out)
        },
        // 66
        d("dev_license_mit", "MIT License Generator", "Generate ready-to-save LICENSE file text", listOf("license", "mit", "opensource"),
            listOf(ToolField.TextField("holder", "Copyright Holder", "RareMind", "RareMind"), ToolField.NumberField("yr", "Year", "2026", "2026", false))) { m ->
            val y = ToolExec.intVal(m, "yr", 2026)
            val h = ToolExec.str(m, "holder", "Author")
            val txt = "MIT License\n\nCopyright (c) $y $h\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, subject to the following conditions:\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND."
            ToolResultOutput("MIT License ($y)", detailText = txt, copyText = txt)
        },
        // 67
        d("dev_readme_tmpl", "Project README.md Generator", "Create structured README markdown with install & usage", listOf("readme", "markdown", "docs"),
            listOf(ToolField.TextField("t", "Project Name", "Rare Tools", "Rare Tools"), ToolField.TextField("d", "Description", "Fast privacy-first Android utilities.", "Fast privacy-first Android utilities."))) { m ->
            val name = ToolExec.str(m, "t", "Project")
            val desc = ToolExec.str(m, "d", "Description")
            val md = "# $name\n\n$desc\n\n## Features\n- Fast local processing\n- Zero sign-up required\n\n## Getting Started\n```bash\ngit clone https://example.com/$name\n```"
            ToolResultOutput("README.md", detailText = md, copyText = md)
        },
        // 68
        d("dev_changelog_entry", "Keep-a-Changelog Entry Builder", "Format semantic Added / Changed / Fixed release notes", listOf("changelog", "release"),
            listOf(
                ToolField.TextField("v", "Version", "1.2.0", "1.2.0"),
                ToolField.TextField("added", "Added", "548 unique tools across 12 categories", "548 unique tools across 12 categories"),
                ToolField.TextField("fixed", "Fixed", "Improved responsiveness on compact screens", "Improved responsiveness on compact screens")
            )) { m ->
            val out = "## [${ToolExec.str(m, "v")}] - ${java.time.LocalDate.now()}\n### Added\n- ${ToolExec.str(m, "added")}\n### Fixed\n- ${ToolExec.str(m, "fixed")}"
            ToolResultOutput("Changelog Entry", detailText = out, copyText = out)
        },
        // 69
        d("dev_makefile_gen", "Makefile Starter Generator", "Generate clean build/test/clean Makefile targets", listOf("makefile", "build"),
            listOf(ToolField.TextField("app", "Binary / App Name", "app", "app"))) { m ->
            val a = ToolExec.str(m, "app", "app")
            val out = ".PHONY: build test clean\n\nbuild:\n\t@echo Building $a...\n\ntest:\n\t@echo Running tests...\n\nclean:\n\trm -rf build/ dist/"
            ToolResultOutput("Makefile", detailText = out, copyText = out)
        },
        // 70
        d("dev_android_strings", "Android strings.xml Builder", "Generate valid <string name=\"...\"> XML entries", listOf("android", "strings", "xml"),
            listOf(ToolField.TextField("k", "Key (snake_case)", "welcome_title", "welcome_title"), ToolField.TextField("v", "Value", "Welcome to Rare Tools", "Welcome to Rare Tools"))) { m ->
            val k = ToolExec.str(m, "k", "key").lowercase().replace(Regex("[^a-z0-9_]"), "_")
            val v = ToolExec.str(m, "v").replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'")
            val out = "<string name=\"$k\">$v</string>"
            ToolResultOutput(out, copyText = out)
        },
        // 71
        d("dev_manifest_perm", "Android Manifest Permission Snippet", "Copy exact <uses-permission> XML tag for Android", listOf("android", "manifest", "permission"),
            listOf(ToolField.ChoiceField("p", "Permission", listOf("INTERNET", "ACCESS_NETWORK_STATE", "CAMERA", "POST_NOTIFICATIONS", "VIBRATE", "RECORD_AUDIO"), 0))) { m ->
            val p = ToolExec.str(m, "p", "INTERNET")
            val tag = "<uses-permission android:name=\"android.permission.$p\" />"
            ToolResultOutput(p, detailText = tag, copyText = tag)
        },
        // 72
        d("dev_svg_to_uri", "SVG to CSS Data URI", "Encode raw SVG markup for CSS background-image url(...)", listOf("svg", "css", "datauri"),
            listOf(ToolField.TextField("svg", "SVG Code", "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24'><circle cx='12' cy='12' r='10' fill='#0B57D0'/></svg>", "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24'><circle cx='12' cy='12' r='10' fill='#0B57D0'/></svg>", false, 3)), "Encode") { m ->
            val enc = java.net.URLEncoder.encode(ToolExec.str(m, "svg").trim(), "UTF-8").replace("+", "%20")
            val out = "url(\"data:image/svg+xml,$enc\")"
            ToolResultOutput("CSS SVG Data URI", detailText = out, copyText = out)
        },
        // 73
        d("dev_css_var_gen", "CSS Custom Properties Generator", "Convert key=value tokens into :root CSS variables", listOf("css", "variables", "tokens"),
            listOf(ToolField.TextField("t", "Tokens (name=value)", "primary=#0B57D0\nbg=#F8FAFD\nradius=16px", "primary=#0B57D0\nbg=#F8FAFD\nradius=16px", false, 3))) { m ->
            val vars = ToolExec.lines(ToolExec.str(m, "t")).filter { "=" in it }.joinToString("\n") {
                "  --${it.substringBefore("=").trim()}: ${it.substringAfter("=").trim()};"
            }
            val out = ":root {\n$vars\n}"
            ToolResultOutput("CSS :root Tokens", detailText = out, copyText = out)
        },
        // 74
        d("dev_tailwind_px", "Tailwind Spacing Scale Lookup", "Convert Tailwind spacing class (p-4, m-6) to rem & px", listOf("tailwind", "css", "spacing"),
            listOf(ToolField.NumberField("u", "Tailwind Unit (e.g. 4, 6, 8)", "4", "4")), "Lookup") { m ->
            val u = ToolExec.num(m, "u", 4.0)
            val rem = u * 0.25
            val px = rem * 16.0
            ToolResultOutput("${ToolExec.fmt(rem)}rem / ${ToolExec.fmt(px, 0)}px", copyText = "${ToolExec.fmt(rem)}rem")
        },
        // 75
        d("dev_json_ld_article", "JSON-LD Structured Data Builder", "Create schema.org Article JSON-LD for SEO", listOf("jsonld", "schema", "seo"),
            listOf(
                ToolField.TextField("h", "Headline", "548 Fast Online Utilities", "548 Fast Online Utilities"),
                ToolField.TextField("a", "Author", "RareMind", "RareMind")
            )) { m ->
            val json = JSONObject().apply {
                put("@context", "https://schema.org")
                put("@type", "Article")
                put("headline", ToolExec.str(m, "h"))
                put("author", JSONObject().apply { put("@type", "Organization"); put("name", ToolExec.str(m, "a")) })
            }.toString(2)
            val out = "<script type=\"application/ld+json\">\n$json\n</script>"
            ToolResultOutput("JSON-LD Script", detailText = out, copyText = out)
        },
        // 76
        d("dev_sql_create_table", "SQL CREATE TABLE Generator", "Generate SQL table DDL from column:type list", listOf("sql", "ddl", "table"),
            listOf(
                ToolField.TextField("tbl", "Table Name", "tools", "tools"),
                ToolField.TextField("cols", "Columns (name:TYPE)", "id:INTEGER PRIMARY KEY\ntitle:TEXT NOT NULL\ncategory:TEXT", "id:INTEGER PRIMARY KEY\ntitle:TEXT NOT NULL\ncategory:TEXT", false, 3)
            )) { m ->
            val cols = ToolExec.lines(ToolExec.str(m, "cols")).filter { ":" in it }.joinToString(",\n  ") {
                "${it.substringBefore(":").trim()} ${it.substringAfter(":").trim()}"
            }
            val out = "CREATE TABLE IF NOT EXISTS ${ToolExec.str(m, "tbl", "items")} (\n  $cols\n);"
            ToolResultOutput("DDL Generated", detailText = out, copyText = out)
        },
        // 77
        d("dev_graphql_type", "GraphQL Type Generator", "Generate GraphQL type definition from field:Type lines", listOf("graphql", "schema"),
            listOf(
                ToolField.TextField("n", "Type Name", "Tool", "Tool"),
                ToolField.TextField("f", "Fields", "id: ID!\ntitle: String!\ncount: Int", "id: ID!\ntitle: String!\ncount: Int", false, 3)
            )) { m ->
            val fields = ToolExec.lines(ToolExec.str(m, "f")).filter { it.isNotBlank() }.joinToString("\n") { "  ${it.trim()}" }
            val out = "type ${ToolExec.str(m, "n", "Item")} {\n$fields\n}"
            ToolResultOutput("GraphQL Type", detailText = out, copyText = out)
        },
        // 78
        d("dev_openapi_path", "OpenAPI 3.0 Path Stub Builder", "Generate YAML OpenAPI path definition for GET/POST", listOf("openapi", "swagger", "yaml"),
            listOf(
                ToolField.TextField("p", "Path", "/v1/tools", "/v1/tools"),
                ToolField.TextField("sum", "Summary", "List available utilities", "List available utilities")
            )) { m ->
            val out = "paths:\n  ${ToolExec.str(m, "p", "/items")}:\n    get:\n      summary: ${ToolExec.str(m, "sum", "Fetch items")}\n      responses:\n        '200':\n          description: OK"
            ToolResultOutput("OpenAPI Path YAML", detailText = out, copyText = out)
        },
        // 79
        d("dev_git_ssh_config", "SSH Config Host Entry Builder", "Build ~/.ssh/config entry for GitHub/VPS hosts", listOf("ssh", "git", "config"),
            listOf(
                ToolField.TextField("alias", "Host Alias", "github-work", "github-work"),
                ToolField.TextField("host", "HostName", "github.com", "github.com"),
                ToolField.TextField("key", "IdentityFile", "~/.ssh/id_ed25519", "~/.ssh/id_ed25519")
            )) { m ->
            val out = "Host ${ToolExec.str(m, "alias")}\n  HostName ${ToolExec.str(m, "host")}\n  User git\n  IdentityFile ${ToolExec.str(m, "key")}\n  AddKeysToAgent yes"
            ToolResultOutput("SSH Host Block", detailText = out, copyText = out)
        },
        // 80
        d("dev_systemd_unit", "Linux Systemd Service Builder", "Generate .service unit file for background daemons", listOf("linux", "systemd"),
            listOf(
                ToolField.TextField("desc", "Description", "Rare API Worker", "Rare API Worker"),
                ToolField.TextField("cmd", "ExecStart", "/usr/bin/node /opt/app/server.js", "/usr/bin/node /opt/app/server.js")
            )) { m ->
            val out = "[Unit]\nDescription=${ToolExec.str(m, "desc")}\nAfter=network.target\n\n[Service]\nType=simple\nExecStart=${ToolExec.str(m, "cmd")}\nRestart=on-failure\n\n[Install]\nWantedBy=multi-user.target"
            ToolResultOutput("Systemd Unit", detailText = out, copyText = out)
        },
        // 81
        d("dev_jwt_claim_exp", "JWT Expiry Timestamp Helper", "Calculate future exp Unix epoch from minutes/hours", listOf("jwt", "exp", "epoch"),
            listOf(ToolField.NumberField("mins", "Expires In (minutes)", "60", "60", false)), "Calculate") { m ->
            val mins = ToolExec.intVal(m, "mins", 60).coerceAtLeast(1)
            val now = System.currentTimeMillis() / 1000L
            val exp = now + mins * 60L
            ToolResultOutput("exp: $exp", metrics = listOf(ToolResultMetric("iat", "$now")), copyText = "$exp")
        },
        // 82
        d("dev_base_64_size", "Base64 Payload Overhead Calculator", "Estimate encoded byte size (+33%) from raw bytes", listOf("base64", "size"),
            listOf(ToolField.NumberField("kb", "Raw Size (KB)", "100", "100")), "Calculate") { m ->
            val kb = ToolExec.num(m, "kb", 100.0).coerceAtLeast(0.0)
            val b64 = kotlin.math.ceil(kb * 1024.0 / 3.0) * 4.0 / 1024.0
            ToolResultOutput("${ToolExec.fmt(b64)} KB (~+33%)", copyText = ToolExec.fmt(b64))
        },
        // 83
        d("dev_crc32_hash", "CRC32 Checksum Generator", "Compute 32-bit CRC checksum of any input string", listOf("crc32", "checksum"),
            listOf(ToolField.TextField("v", "Input", "Rare Tools", "Rare Tools")), "Compute") { m ->
            val crc = java.util.zip.CRC32().apply { update(ToolExec.str(m, "v").toByteArray(Charsets.UTF_8)) }.value
            val hex = "%08x".format(crc)
            ToolResultOutput("0x${hex.uppercase()}", metrics = listOf(ToolResultMetric("Unsigned", "$crc")), copyText = hex)
        },
        // 84
        d("dev_adler32_hash", "Adler-32 Checksum Generator", "Compute fast Adler-32 rolling checksum", listOf("adler32", "checksum"),
            listOf(ToolField.TextField("v", "Input", "Rare Tools", "Rare Tools")), "Compute") { m ->
            val adl = java.util.zip.Adler32().apply { update(ToolExec.str(m, "v").toByteArray(Charsets.UTF_8)) }.value
            val hex = "%08x".format(adl)
            ToolResultOutput("0x${hex.uppercase()}", copyText = hex)
        },
        // 85
        d("dev_ipv6_expand", "IPv6 Address Expander", "Expand compressed :: notation to full 8 hextets", listOf("ipv6", "network"),
            listOf(ToolField.TextField("ip", "IPv6", "2001:db8::1", "2001:db8::1")), "Expand") { m ->
            val raw = ToolExec.str(m, "ip").trim()
            if ("::" in raw) {
                val halves = raw.split("::", limit = 2)
                val left = if (halves[0].isEmpty()) emptyList() else halves[0].split(":")
                val right = if (halves[1].isEmpty()) emptyList() else halves[1].split(":")
                val missing = (8 - left.size - right.size).coerceAtLeast(0)
                val full = (left + List(missing) { "0000" } + right).joinToString(":") { it.padStart(4, '0') }
                ToolResultOutput(full, copyText = full)
            } else {
                val parts = raw.split(":")
                if (parts.size != 8) return@d ToolExec.err("Enter valid IPv6 address")
                val full = parts.joinToString(":") { it.padStart(4, '0') }
                ToolResultOutput(full, copyText = full)
            }
        },
        // 86
        d("dev_port_lookup", "Well-Known TCP/UDP Port Lookup", "Look up common service ports (22, 80, 443, 5432, etc.)", listOf("port", "tcp", "network"),
            listOf(ToolField.NumberField("p", "Port Number", "5432", "5432", false)), "Lookup") { m ->
            val p = ToolExec.intVal(m, "p", 5432)
            val ports = mapOf(
                20 to "FTP Data", 21 to "FTP Control", 22 to "SSH", 23 to "Telnet", 25 to "SMTP",
                53 to "DNS", 80 to "HTTP", 110 to "POP3", 143 to "IMAP", 443 to "HTTPS",
                3306 to "MySQL", 5432 to "PostgreSQL", 6379 to "Redis", 8080 to "HTTP Alt", 27017 to "MongoDB"
            )
            ToolResultOutput("$p — ${ports[p] ?: "Custom / Ephemeral Port"}")
        },
        // 87
        d("dev_mime_lookup", "File Extension ↔ MIME Type Lookup", "Find official MIME Content-Type for extensions", listOf("mime", "content-type"),
            listOf(ToolField.TextField("ext", "Extension", "webp", "webp")), "Lookup") { m ->
            val e = ToolExec.str(m, "ext").trim().lowercase().removePrefix(".")
            val mimes = mapOf(
                "png" to "image/png", "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "webp" to "image/webp",
                "svg" to "image/svg+xml", "pdf" to "application/pdf", "json" to "application/json",
                "csv" to "text/csv", "html" to "text/html", "css" to "text/css", "js" to "application/javascript",
                "zip" to "application/zip", "mp4" to "video/mp4", "mp3" to "audio/mpeg", "txt" to "text/plain"
            )
            val res = mimes[e] ?: "application/octet-stream"
            ToolResultOutput(res, copyText = res)
        },
        // 88
        d("dev_http_methods", "HTTP Methods & Idempotency Guide", "Check safety, idempotency & body rules for HTTP verbs", listOf("http", "rest", "methods"),
            listOf(ToolField.ChoiceField("v", "Method", listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS"), 0)), "Inspect") { m ->
            val v = ToolExec.str(m, "v", "GET")
            val info = when (v) {
                "GET" -> "Safe: Yes · Idempotent: Yes · Cacheable: Yes"
                "HEAD" -> "Safe: Yes · Idempotent: Yes · No response body"
                "POST" -> "Safe: No · Idempotent: No · Creates resource"
                "PUT" -> "Safe: No · Idempotent: Yes · Replaces full resource"
                "PATCH" -> "Safe: No · Idempotent: Varies · Partial update"
                "DELETE" -> "Safe: No · Idempotent: Yes · Removes resource"
                else -> "Safe: Yes · Idempotent: Yes · Preflight / CORS"
            }
            ToolResultOutput(v, detailText = info)
        },
        // 89
        d("dev_big_o_calc", "Algorithm Complexity Estimator", "Compare operations for N inputs across O(1)..O(N²)", listOf("bigo", "complexity"),
            listOf(ToolField.NumberField("n", "Input Size (N)", "1000", "1000", false)), "Estimate") { m ->
            val n = ToolExec.num(m, "n", 1000.0).coerceAtLeast(1.0)
            val logN = kotlin.math.log2(n)
            val d = "O(1): 1 ops\nO(log N): ${ToolExec.fmt(logN, 1)} ops\nO(N): ${ToolExec.fmt(n, 0)} ops\nO(N log N): ${ToolExec.fmt(n * logN, 0)} ops\nO(N²): ${ToolExec.fmt(n * n, 0)} ops"
            ToolResultOutput("N log N ≈ ${ToolExec.fmt(n * logN, 0)} ops", detailText = d)
        },
        // 90
        d("dev_hex_rgb_css", "CSS Hex ↔ RGB/RGBA Converter", "Convert #RRGGBB + Alpha % into CSS rgba()", listOf("css", "rgba", "hex"),
            listOf(ToolField.TextField("h", "Hex", "#0B57D0", "#0B57D0"), ToolField.NumberField("a", "Alpha (0-1)", "0.85", "0.85")), "Convert") { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "h")) ?: return@d ToolExec.err("Invalid hex")
            val r = android.graphics.Color.red(c)
            val g = android.graphics.Color.green(c)
            val b = android.graphics.Color.blue(c)
            val a = ToolExec.num(m, "a", 1.0).coerceIn(0.0, 1.0)
            val rgba = "rgba($r, $g, $b, ${ToolExec.fmt(a)})"
            ToolResultOutput(rgba, copyText = rgba, previewColors = listOf(ToolExec.colorHex6(c)))
        },
        // 91
        d("dev_json_escape_back", "Backslash / String Escaper", "Escape quotes, tabs, and newlines for Java/Kotlin/JS", listOf("escape", "string"),
            listOf(ToolField.TextField("s", "Text", "Hello\n\"Rare\"\tTools", "Hello\n\"Rare\"\tTools", false, 3)), "Escape") { m ->
            val out = ToolExec.str(m, "s").replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\t", "\\t")
            ToolResultOutput("Escaped String", detailText = "\"$out\"", copyText = "\"$out\"")
        },
        // 92
        d("dev_string_literal_unescape", "Escaped String Unescaper", "Turn \\n, \\t, \\\" literals back into readable text", listOf("unescape", "string"),
            listOf(ToolField.TextField("s", "Escaped", "Line 1\\nLine 2\\tDone", "Line 1\\nLine 2\\tDone", false, 3)), "Unescape") { m ->
            val out = ToolExec.str(m, "s").replace("\\n", "\n").replace("\\t", "\t").replace("\\\"", "\"").replace("\\\\", "\\")
            ToolResultOutput("Unescaped", detailText = out, copyText = out)
        },
        // 93
        d("dev_epoch_diff", "Two Epoch Timestamp Diff", "Calculate exact duration between two Unix timestamps", listOf("epoch", "diff", "duration"),
            listOf(ToolField.NumberField("a", "Start Epoch (s)", "1765000000", "1765000000", false), ToolField.NumberField("b", "End Epoch (s)", "1765090000", "1765090000", false)), "Calculate") { m ->
            val a = ToolExec.num(m, "a", 1765000000.0).toLong()
            val b = ToolExec.num(m, "b", 1765090000.0).toLong()
            val diff = kotlin.math.abs(b - a)
            ToolResultOutput("${ToolExec.formatDurationSeconds(diff)} (${diff}s)", metrics = listOf(ToolResultMetric("Hours", ToolExec.fmt(diff / 3600.0))))
        },
        // 94
        d("dev_ascii_hex_dump", "Text to C / Rust Byte Array", "Generate uint8_t[] / [u8] byte array from text", listOf("bytes", "c", "rust", "array"),
            listOf(ToolField.TextField("s", "Text", "RARE", "RARE")), "Generate") { m ->
            val bytes = ToolExec.str(m, "s").toByteArray(Charsets.UTF_8)
            val hexList = bytes.joinToString(", ") { "0x%02X".format(it) }
            val out = "const uint8_t data[${bytes.size}] = { $hexList };"
            ToolResultOutput("${bytes.size} bytes", detailText = out, copyText = out)
        },
        // 95
        d("dev_user_agent_hint", "HTTP User-Agent Parser", "Inspect browser, OS & mobile flags in any User-Agent", listOf("user-agent", "browser"),
            listOf(ToolField.TextField("ua", "User-Agent", "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/130.0 Mobile", "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/130.0 Mobile", false, 2)), "Parse") { m ->
            val ua = ToolExec.str(m, "ua")
            val os = when { "Android" in ua -> "Android"; "iPhone" in ua || "iPad" in ua -> "iOS"; "Windows" in ua -> "Windows"; "Mac OS" in ua -> "macOS"; "Linux" in ua -> "Linux"; else -> "Other" }
            val browser = when { "Edg/" in ua -> "Edge"; "Chrome/" in ua -> "Chrome"; "Firefox/" in ua -> "Firefox"; "Safari/" in ua -> "Safari"; else -> "Other/Bot" }
            val mobile = "Mobile" in ua || "Android" in ua || "iPhone" in ua
            ToolResultOutput("$browser on $os", metrics = listOf(ToolResultMetric("Mobile", if (mobile) "Yes" else "No")))
        },
        // 96
        d("dev_ipv4_subnet_mask", "Prefix (/24) ↔ Subnet Mask", "Convert CIDR prefix /0../32 to dotted netmask & wildcard", listOf("subnet", "cidr", "netmask"),
            listOf(ToolField.NumberField("p", "CIDR Prefix (0-32)", "24", "24", false)), "Convert") { m ->
            val p = ToolExec.intVal(m, "p", 24).coerceIn(0, 32)
            val mask = if (p == 0) 0L else (0xFFFFFFFFL shl (32 - p)) and 0xFFFFFFFFL
            val wild = mask.inv() and 0xFFFFFFFFL
            val fmt: (Long) -> String = { v -> "${(v shr 24) and 255}.${(v shr 16) and 255}.${(v shr 8) and 255}.${v and 255}" }
            ToolResultOutput(fmt(mask), metrics = listOf(ToolResultMetric("Wildcard", fmt(wild)), ToolResultMetric("Total IPs", "${2.0.pow(32 - p).toLong()}")))
        },
        // 97
        d("dev_robots_ai_block", "AI Crawler Block Robots Snippet", "Generate robots.txt rules blocking AI training bots", listOf("robots", "ai", "crawler"),
            emptyList(), "Generate") {
            val out = "User-agent: GPTBot\nDisallow: /\n\nUser-agent: CCBot\nDisallow: /\n\nUser-agent: Google-Extended\nDisallow: /"
            ToolResultOutput("AI Bot Disallow Rules", detailText = out, copyText = out)
        },
        // 98
        d("dev_html_table_gen", "HTML <table> Generator", "Turn CSV rows into clean semantic HTML <table>", listOf("html", "table", "csv"),
            listOf(ToolField.TextField("csv", "CSV", "Name,Value\nTools,548\nCategories,12", "Name,Value\nTools,548\nCategories,12", false, 3)), "Build HTML") { m ->
            val rows = ToolExec.lines(ToolExec.str(m, "csv")).filter { it.isNotBlank() }.map { it.split(",").map { c -> c.trim() } }
            if (rows.isEmpty()) return@d ToolExec.err("Enter CSV rows")
            val head = "  <thead><tr>${rows.first().joinToString("") { "<th>$it</th>" }}</tr></thead>"
            val body = rows.drop(1).joinToString("\n") { r -> "    <tr>${r.joinToString("") { "<td>$it</td>" }}</tr>" }
            val out = "<table>\n$head\n  <tbody>\n$body\n  </tbody>\n</table>"
            ToolResultOutput("${rows.size} row HTML table", detailText = out, copyText = out)
        },
        // 99
        d("dev_markdown_link", "Markdown Link & Image Formatter", "Format clean [text](url) or ![alt](url) snippets", listOf("markdown", "link"),
            listOf(
                ToolField.TextField("t", "Label / Alt", "Rare Tools", "Rare Tools"),
                ToolField.TextField("u", "URL", "https://example.com", "https://example.com"),
                ToolField.ChoiceField("k", "Kind", listOf("Link", "Image"), 0)
            ), "Format") { m ->
            val prefix = if (ToolExec.str(m, "k") == "Image") "!" else ""
            val out = "$prefix[${ToolExec.str(m, "t")}](${ToolExec.str(m, "u")})"
            ToolResultOutput(out, copyText = out)
        },
        // 100
        d("dev_slug_gen", "URL Slug Generator", "Turn titles into lowercase SEO-safe kebab slugs", listOf("slug", "url", "seo"),
            listOf(ToolField.TextField("s", "Title", "548 Fast Client-Side Utilities!", "548 Fast Client-Side Utilities!")), "Slugify") { m ->
            val slug = ToolExec.str(m, "s").lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
            ToolResultOutput(slug, copyText = slug)
        },
        // 101
        d("dev_gitignore_preset", ".gitignore Preset Generator", "Generate clean .gitignore for Android, Node or Python", listOf("gitignore", "git"),
            listOf(ToolField.ChoiceField("s", "Stack", listOf("Android / Kotlin", "Node.js", "Python"), 0))) { m ->
            val out = when (ToolExec.str(m, "s")) {
                "Node.js" -> "node_modules/\ndist/\n.env\n*.log"
                "Python" -> "__pycache__/\n*.pyc\n.venv/\n.env\ndist/"
                else -> ".gradle/\nbuild/\nlocal.properties\n*.iml\n.idea/\n*.apk\n*.aab"
            }
            ToolResultOutput("${ToolExec.str(m, "s")} .gitignore", detailText = out, copyText = out)
        },
        // 102
        d("dev_editorconfig_gen", ".editorconfig Generator", "Generate consistent indentation rules across editors", listOf("editorconfig", "lint"),
            listOf(ToolField.NumberField("size", "Indent Size", "4", "4", false))) { m ->
            val sz = ToolExec.intVal(m, "size", 4).coerceIn(2, 8)
            val out = "root = true\n\n[*]\ncharset = utf-8\nindent_style = space\nindent_size = $sz\nend_of_line = lf\ninsert_final_newline = true\ntrim_trailing_whitespace = true"
            ToolResultOutput(".editorconfig (size=$sz)", detailText = out, copyText = out)
        },
        // 103
        d("dev_css_media_bp", "CSS Responsive Breakpoint Generator", "Generate mobile-first @media min-width query", listOf("css", "media", "responsive"),
            listOf(ToolField.ChoiceField("bp", "Breakpoint", listOf("sm (640px)", "md (768px)", "lg (1024px)", "xl (1280px)"), 1))) { m ->
            val px = when {
                "640" in ToolExec.str(m, "bp") -> "640px"
                "1024" in ToolExec.str(m, "bp") -> "1024px"
                "1280" in ToolExec.str(m, "bp") -> "1280px"
                else -> "768px"
            }
            val out = "@media (min-width: $px) {\n  .container {\n    max-width: $px;\n  }\n}"
            ToolResultOutput("@media ($px)", detailText = out, copyText = out)
        },
        // 104
        d("dev_hash_tag_anchor", "Markdown Heading Anchor IDs", "Convert Markdown # headings into GitHub anchor links", listOf("markdown", "toc", "anchor"),
            listOf(ToolField.TextField("h", "Heading", "## Getting Started Today", "## Getting Started Today"))) { m ->
            val clean = ToolExec.str(m, "h").trim().trimStart('#').trim()
            val anchor = "#" + clean.lowercase().replace(Regex("[^a-z0-9\\s-]"), "").replace(Regex("\\s+"), "-")
            val toc = "- [$clean]($anchor)"
            ToolResultOutput(anchor, detailText = toc, copyText = toc)
        },
        // 105
        d("dev_sql_like_escape", "SQL LIKE Wildcard Escaper", "Escape % and _ in user search terms safely", listOf("sql", "like", "escape"),
            listOf(ToolField.TextField("q", "Search Term", "100%_off", "100%_off"))) { m ->
            val esc = ToolExec.str(m, "q").replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
            val out = "LIKE '%$esc%' ESCAPE '\\'"
            ToolResultOutput(out, copyText = out)
        },
        // 106
        d("dev_regex_split", "Regex Text Splitter", "Split text cleanly using any regular expression", listOf("regex", "split"),
            listOf(
                ToolField.TextField("p", "Delimiter Regex", "[,;|\\s]+", "[,;|\\s]+"),
                ToolField.TextField("s", "Input", "alpha, beta; gamma | delta", "alpha, beta; gamma | delta")
            ), "Split") { m ->
            val rx = runCatching { Regex(ToolExec.str(m, "p")) }.getOrElse { return@d ToolExec.err("Invalid regex") }
            val parts = ToolExec.str(m, "s").split(rx).filter { it.isNotEmpty() }
            ToolResultOutput("${parts.size} token(s)", detailText = parts.joinToString("\n"), copyText = parts.joinToString("\n"))
        },
        // 107
        d("dev_punycode_check", "ASCII vs International Domain Checker", "Detect non-ASCII characters in domain names", listOf("domain", "idn", "ascii"),
            listOf(ToolField.TextField("d", "Domain", "raretools.example.com", "raretools.example.com")), "Check") { m ->
            val dom = ToolExec.str(m, "d").trim()
            val pureAscii = dom.all { it.code < 128 }
            ToolResultOutput(if (pureAscii) "Pure ASCII Domain" else "Contains Unicode (IDN)")
        },
        // 108
        d("dev_json_validate_array", "JSON Array Length & Type Checker", "Inspect item count and element types of JSON arrays", listOf("json", "array"),
            listOf(ToolField.TextField("j", "JSON Array", "[1, \"two\", true, {\"k\":3}]", "[1, \"two\", true, {\"k\":3}]", false, 3)), "Inspect") { m ->
            val arr = runCatching { org.json.JSONArray(ToolExec.str(m, "j")) }.getOrElse { return@d ToolExec.err("Enter a JSON array [...]") }
            val types = (0 until arr.length()).map { i -> "[$i] ${arr.get(i).javaClass.simpleName}: ${arr.get(i)}" }
            ToolResultOutput("${arr.length()} elements", detailText = types.joinToString("\n"))
        },
        // 109
        d("dev_base10_to_ipv4", "32-bit Integer to IPv4", "Convert 32-bit unsigned integer back to a.b.c.d", listOf("ip", "int"),
            listOf(ToolField.NumberField("v", "32-bit Integer", "3232235777", "3232235777", false)), "Convert") { m ->
            val v = ToolExec.str(m, "v").trim().toLongOrNull() ?: return@d ToolExec.err("Enter integer")
            val ip = "${(v shr 24) and 255}.${(v shr 16) and 255}.${(v shr 8) and 255}.${v and 255}"
            ToolResultOutput(ip, copyText = ip)
        },
        // 110
        d("dev_env_example_gen", ".env.example Key Stripper", "Strip secret values from .env leaving safe placeholders", listOf("env", "secrets"),
            listOf(ToolField.TextField("e", ".env", "API_KEY=secret123\nDB_PASS=hunter2\nPORT=8080", "API_KEY=secret123\nDB_PASS=hunter2\nPORT=8080", false, 3)), "Sanitize") { m ->
            val out = ToolExec.lines(ToolExec.str(m, "e")).map { line ->
                val t = line.trim()
                if (t.isEmpty() || t.startsWith("#") || "=" !in t) line else "${t.substringBefore("=").trim()}="
            }.joinToString("\n")
            ToolResultOutput("Sanitized .env.example", detailText = out, copyText = out)
        }
    )
}
