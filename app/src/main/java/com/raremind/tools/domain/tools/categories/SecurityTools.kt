package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.log2

object SecurityTools {
    private val secureRandom = SecureRandom()

    private val diceWords = listOf(
        "amber", "anchor", "apple", "arctic", "arrow", "atlas", "autumn", "badge",
        "bamboo", "beacon", "berry", "breeze", "bridge", "bronze", "canyon", "cedar",
        "circle", "cloud", "clover", "cobalt", "comet", "coral", "cosmos", "crater",
        "crystal", "cypress", "dawn", "delta", "desert", "echo", "ember", "emerald",
        "falcon", "fern", "flame", "forest", "frost", "galaxy", "garden", "glacier",
        "granite", "harbor", "hazel", "horizon", "indigo", "island", "ivory", "jasper",
        "jungle", "kernel", "lagoon", "lantern", "laurel", "lemon", "lunar", "magnet",
        "maple", "marble", "meadow", "meteor", "mint", "mist", "nebula", "nickel",
        "north", "oasis", "ocean", "olive", "onyx", "orbit", "orchid", "origin",
        "otter", "pebble", "pepper", "photon", "pine", "pixel", "planet", "prism",
        "pulse", "quartz", "quest", "raven", "reef", "ridge", "ripple", "river",
        "rocket", "saffron", "sage", "sapphire", "saturn", "scout", "shadow", "signal",
        "silver", "sky", "slate", "solar", "spark", "spruce", "star", "stone",
        "storm", "stream", "summit", "sun", "swift", "terra", "thistle", "thunder",
        "timber", "topaz", "trail", "tundra", "valley", "velvet", "vertex", "violet",
        "voyage", "wave", "willow", "wind", "winter", "zenith", "zephyr", "zinc"
    )

    val all: List<UtilityToolDef> = listOf(
        // 1 (Native Flagship QR Code Generator)
        UtilityToolDef(
            id = "qr_generator",
            title = "QR Code Generator",
            subtitle = "Create crisp scannable QR PNGs for links, text, Wi-Fi & email",
            category = ToolCategory.SECURITY,
            keywords = listOf("qr", "code", "barcode", "wifi", "url", "link", "png", "scan"),
            kind = ToolKind.QR_GENERATOR_NATIVE
        ),
        // 2
        UtilityToolDef(
            id = "sec_password_gen",
            title = "Strong Password Generator",
            subtitle = "Cryptographically random passwords using SecureRandom",
            category = ToolCategory.SECURITY,
            keywords = listOf("password", "random", "secure", "strong", "generator"),
            fields = listOf(
                ToolField.NumberField("len", "Length (6 - 64)", "16", "16", allowDecimal = false),
                ToolField.ChoiceField("set", "Character Set", listOf("All (Letters + Digits + Symbols)", "Alphanumeric Only", "Lower + Digits"), 0)
            ),
            actionLabel = "Generate",
            execute = { inputs ->
                val len = ToolExec.intVal(inputs, "len", 16).coerceIn(6, 64)
                val set = ToolExec.str(inputs, "set", "All (Letters + Digits + Symbols)")
                val lower = "abcdefghijkmnopqrstuvwxyz"
                val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
                val digits = "23456789"
                val symbols = "!@#\$%&*+-_=?"
                val pool = when {
                    set.startsWith("Lower") -> lower + digits
                    set.startsWith("Alphanumeric") -> lower + upper + digits
                    else -> lower + upper + digits + symbols
                }
                val pwd = buildString {
                    repeat(len) { append(pool[secureRandom.nextInt(pool.length)]) }
                }
                val entropy = len * log2(pool.length.toDouble())
                ToolResultOutput(
                    headline = pwd,
                    metrics = listOf(
                        ToolResultMetric("Length", "$len chars"),
                        ToolResultMetric("Entropy", "${ToolExec.fmt(entropy, 1)} bits")
                    ),
                    copyText = pwd
                )
            }
        ),
        // 3
        UtilityToolDef(
            id = "sec_passphrase_gen",
            title = "Memorable Passphrase Generator",
            subtitle = "Generate easy-to-type multi-word passphrases",
            category = ToolCategory.SECURITY,
            keywords = listOf("passphrase", "words", "diceware", "password"),
            fields = listOf(
                ToolField.NumberField("words", "Word Count (3 - 10)", "4", "4", allowDecimal = false),
                ToolField.ChoiceField("sep", "Separator", listOf("Hyphen (-)", "Space ( )", "Underscore (_)"), 0)
            ),
            actionLabel = "Generate",
            execute = { inputs ->
                val count = ToolExec.intVal(inputs, "words", 4).coerceIn(3, 10)
                val sepChoice = ToolExec.str(inputs, "sep", "Hyphen (-)")
                val sep = when {
                    sepChoice.contains("Space") -> " "
                    sepChoice.contains("Underscore") -> "_"
                    else -> "-"
                }
                val chosen = List(count) { diceWords[secureRandom.nextInt(diceWords.size)] }
                val phrase = chosen.joinToString(sep)
                ToolResultOutput(
                    headline = phrase,
                    metrics = listOf(ToolResultMetric("Words", count.toString())),
                    copyText = phrase
                )
            }
        ),
        // 4
        UtilityToolDef(
            id = "sec_password_strength",
            title = "Password Strength & Entropy Checker",
            subtitle = "Estimate bit entropy and brute-force resistance locally",
            category = ToolCategory.SECURITY,
            keywords = listOf("password", "strength", "entropy", "check", "crack"),
            fields = listOf(
                ToolField.TextField("pwd", "Password to Test", "Rare#Tools2026!", "Rare#Tools2026!")
            ),
            actionLabel = "Analyze",
            execute = { inputs ->
                val pwd = ToolExec.str(inputs, "pwd")
                if (pwd.isEmpty()) return@UtilityToolDef ToolExec.err("Enter a password to analyze")
                var pool = 0
                if (pwd.any { it.isLowerCase() }) pool += 26
                if (pwd.any { it.isUpperCase() }) pool += 26
                if (pwd.any { it.isDigit() }) pool += 10
                if (pwd.any { !it.isLetterOrDigit() }) pool += 32
                val entropy = pwd.length * log2(pool.coerceAtLeast(1).toDouble())
                val rating = when {
                    entropy >= 80 -> "Very Strong"
                    entropy >= 60 -> "Strong"
                    entropy >= 40 -> "Moderate"
                    else -> "Weak"
                }
                ToolResultOutput(
                    headline = "$rating (${ToolExec.fmt(entropy, 1)} bits)",
                    metrics = listOf(
                        ToolResultMetric("Length", "${pwd.length}"),
                        ToolResultMetric("Pool Size", "$pool chars")
                    )
                )
            }
        ),
        // 5
        UtilityToolDef(
            id = "sec_sha256",
            title = "SHA-256 Hash Generator",
            subtitle = "Compute 256-bit cryptographic digest of text",
            category = ToolCategory.SECURITY,
            keywords = listOf("sha256", "hash", "digest", "checksum", "crypto"),
            fields = listOf(
                ToolField.TextField("text", "Input Text", "Rare Tools", "Rare Tools", singleLine = false, minLines = 3)
            ),
            actionLabel = "Hash",
            execute = { inputs ->
                val hex = ToolExec.hashHex("SHA-256", ToolExec.str(inputs, "text"))
                ToolResultOutput(
                    headline = "${hex.take(18)}…",
                    detailText = hex,
                    copyText = hex
                )
            }
        ),
        // 6
        UtilityToolDef(
            id = "sec_sha512",
            title = "SHA-512 Hash Generator",
            subtitle = "Compute 512-bit SHA-2 digest",
            category = ToolCategory.SECURITY,
            keywords = listOf("sha512", "hash", "digest", "checksum"),
            fields = listOf(
                ToolField.TextField("text", "Input Text", "Rare Tools", "Rare Tools", singleLine = false, minLines = 3)
            ),
            actionLabel = "Hash",
            execute = { inputs ->
                val hex = ToolExec.hashHex("SHA-512", ToolExec.str(inputs, "text"))
                ToolResultOutput(
                    headline = "${hex.take(18)}…",
                    detailText = hex,
                    copyText = hex
                )
            }
        ),
        // 7
        UtilityToolDef(
            id = "sec_md5_sha1",
            title = "MD5 & SHA-1 Checksum",
            subtitle = "Generate legacy MD5 and SHA-1 digests for file verification",
            category = ToolCategory.SECURITY,
            keywords = listOf("md5", "sha1", "checksum", "hash"),
            fields = listOf(
                ToolField.TextField("text", "Input Text", "hello", "hello", singleLine = false, minLines = 2)
            ),
            actionLabel = "Compute",
            execute = { inputs ->
                val text = ToolExec.str(inputs, "text")
                val md5 = ToolExec.hashHex("MD5", text)
                val sha1 = ToolExec.hashHex("SHA-1", text)
                val detail = "MD5:\n$md5\n\nSHA-1:\n$sha1"
                ToolResultOutput(headline = "MD5: ${md5.take(16)}…", detailText = detail, copyText = detail)
            }
        ),
        // 8
        UtilityToolDef(
            id = "sec_hmac_sha256",
            title = "HMAC-SHA256 Signer",
            subtitle = "Sign a payload message with a secret key using HMAC-SHA256",
            category = ToolCategory.SECURITY,
            keywords = listOf("hmac", "sha256", "signature", "webhook", "api"),
            fields = listOf(
                ToolField.TextField("message", "Message / Payload", "{\"id\":42}", "{\"id\":42}", singleLine = false, minLines = 2),
                ToolField.TextField("secret", "Secret Key", "my-secret-key", "my-secret-key")
            ),
            actionLabel = "Sign",
            execute = { inputs ->
                val msg = ToolExec.str(inputs, "message")
                val key = ToolExec.str(inputs, "secret")
                if (key.isEmpty()) return@UtilityToolDef ToolExec.err("Enter a secret key")
                val mac = Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
                val hex = mac.doFinal(msg.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
                ToolResultOutput(headline = "${hex.take(18)}…", detailText = hex, copyText = hex)
            }
        ),
        // 9
        UtilityToolDef(
            id = "sec_base64_encode",
            title = "Base64 Encoder",
            subtitle = "Encode UTF-8 text into standard or URL-safe Base64",
            category = ToolCategory.SECURITY,
            keywords = listOf("base64", "encode", "utf8", "string"),
            fields = listOf(
                ToolField.TextField("text", "Plain Text", "Hello Rare Tools!", "Hello Rare Tools!", singleLine = false, minLines = 3),
                ToolField.ChoiceField("variant", "Variant", listOf("Standard", "URL-Safe"), 0)
            ),
            actionLabel = "Encode",
            execute = { inputs ->
                val bytes = ToolExec.str(inputs, "text").toByteArray(Charsets.UTF_8)
                val out = if (ToolExec.str(inputs, "variant").startsWith("URL")) {
                    Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
                } else {
                    Base64.getEncoder().encodeToString(bytes)
                }
                ToolResultOutput(headline = "${out.take(28)}${if (out.length > 28) "…" else ""}", detailText = out, copyText = out)
            }
        ),
        // 10
        UtilityToolDef(
            id = "sec_base64_decode",
            title = "Base64 Decoder",
            subtitle = "Decode Base64 or Base64Url strings back to readable text",
            category = ToolCategory.SECURITY,
            keywords = listOf("base64", "decode", "text"),
            fields = listOf(
                ToolField.TextField("b64", "Base64 String", "SGVsbG8gUmFyZSBUb29scyE=", "SGVsbG8gUmFyZSBUb29scyE=", singleLine = false, minLines = 3)
            ),
            actionLabel = "Decode",
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "b64").trim()
                val decoded = runCatching {
                    String(Base64.getDecoder().decode(raw), Charsets.UTF_8)
                }.recoverCatching {
                    String(Base64.getUrlDecoder().decode(raw), Charsets.UTF_8)
                }.getOrElse {
                    return@UtilityToolDef ToolExec.err("Invalid Base64 string")
                }
                ToolResultOutput(headline = "Decoded (${decoded.length} chars)", detailText = decoded, copyText = decoded)
            }
        ),
        // 11
        UtilityToolDef(
            id = "sec_url_encode",
            title = "URL Encode & Decode",
            subtitle = "Percent-encode query strings or decode %20 URLs",
            category = ToolCategory.SECURITY,
            keywords = listOf("url", "encode", "decode", "percent"),
            fields = listOf(
                ToolField.TextField("text", "Input", "https://example.com/?q=rare tools & tips", "https://example.com/?q=rare tools & tips", singleLine = false, minLines = 2),
                ToolField.ChoiceField("mode", "Action", listOf("Encode", "Decode"), 0)
            ),
            actionLabel = "Convert",
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "text")
                val out = if (ToolExec.str(inputs, "mode") == "Decode") {
                    runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrElse { return@UtilityToolDef ToolExec.err("Invalid URL encoding") }
                } else {
                    URLEncoder.encode(raw, "UTF-8")
                }
                ToolResultOutput(headline = "Converted (${out.length} chars)", detailText = out, copyText = out)
            }
        ),
        // 12
        UtilityToolDef(
            id = "sec_html_escape",
            title = "HTML Entity Escape / Unescape",
            subtitle = "Safely escape <, >, &, quotes or decode HTML entities",
            category = ToolCategory.SECURITY,
            keywords = listOf("html", "escape", "xss", "entities", "unescape"),
            fields = listOf(
                ToolField.TextField("text", "Input", "<div class=\"card\">A & B</div>", "<div class=\"card\">A & B</div>", singleLine = false, minLines = 3),
                ToolField.ChoiceField("mode", "Action", listOf("Escape", "Unescape"), 0)
            ),
            actionLabel = "Convert",
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "text")
                val out = if (ToolExec.str(inputs, "mode") == "Unescape") {
                    raw.replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace("&quot;", "\"")
                        .replace("&#39;", "'")
                        .replace("&amp;", "&")
                } else {
                    raw.replace("&", "&amp;")
                        .replace("<", "&lt;")
                        .replace(">", "&gt;")
                        .replace("\"", "&quot;")
                        .replace("'", "&#39;")
                }
                ToolResultOutput(headline = "Result Ready", detailText = out, copyText = out)
            }
        ),
        // 13
        UtilityToolDef(
            id = "sec_caesar_rot13",
            title = "ROT13 & Caesar Cipher",
            subtitle = "Shift English letters by 13 (ROT13) or custom offset",
            category = ToolCategory.SECURITY,
            keywords = listOf("rot13", "caesar", "cipher", "shift"),
            fields = listOf(
                ToolField.TextField("text", "Message", "Rare Tools Secret", "Rare Tools Secret", singleLine = false, minLines = 2),
                ToolField.NumberField("shift", "Shift (13 = ROT13)", "13", "13", allowDecimal = false)
            ),
            actionLabel = "Transform",
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "text")
                val shift = ((ToolExec.intVal(inputs, "shift", 13) % 26) + 26) % 26
                val out = raw.map { ch ->
                    when (ch) {
                        in 'a'..'z' -> ('a'.code + (ch.code - 'a'.code + shift) % 26).toChar()
                        in 'A'..'Z' -> ('A'.code + (ch.code - 'A'.code + shift) % 26).toChar()
                        else -> ch
                    }
                }.joinToString("")
                ToolResultOutput(headline = out.take(36), detailText = out, copyText = out)
            }
        ),
        // 14
        UtilityToolDef(
            id = "sec_jwt_decoder",
            title = "JWT Payload Inspector",
            subtitle = "Decode Header & Payload JSON of any JWT locally (no upload)",
            category = ToolCategory.SECURITY,
            keywords = listOf("jwt", "token", "decode", "auth", "bearer"),
            fields = listOf(
                ToolField.TextField(
                    "jwt",
                    "JWT Token",
                    "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IlJhcmUgVG9vbHMiLCJpYXQiOjE3MDAwMDAwMDB9.sig",
                    "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IlJhcmUgVG9vbHMiLCJpYXQiOjE3MDAwMDAwMDB9.sig",
                    singleLine = false,
                    minLines = 3
                )
            ),
            actionLabel = "Decode JWT",
            execute = { inputs ->
                val parts = ToolExec.str(inputs, "jwt").trim().split(".")
                if (parts.size < 2) return@UtilityToolDef ToolExec.err("JWT must have header.payload.signature")
                val dec = Base64.getUrlDecoder()
                val header = runCatching { String(dec.decode(parts[0]), Charsets.UTF_8) }
                    .getOrElse { return@UtilityToolDef ToolExec.err("Could not decode JWT header") }
                val payload = runCatching { String(dec.decode(parts[1]), Charsets.UTF_8) }
                    .getOrElse { return@UtilityToolDef ToolExec.err("Could not decode JWT payload") }
                val detail = "HEADER:\n$header\n\nPAYLOAD:\n$payload"
                ToolResultOutput(
                    headline = "Decoded ${parts.size} segments",
                    detailText = detail,
                    copyText = payload
                )
            }
        ),
        // 15
        UtilityToolDef(
            id = "sec_uuid_gen",
            title = "UUID v4 Bulk Generator",
            subtitle = "Generate 1 to 25 random Version-4 UUIDs",
            category = ToolCategory.SECURITY,
            keywords = listOf("uuid", "guid", "id", "random"),
            fields = listOf(
                ToolField.NumberField("count", "How many? (1-25)", "5", "5", allowDecimal = false),
                ToolField.ChoiceField("case", "Format", listOf("lowercase", "UPPERCASE"), 0)
            ),
            actionLabel = "Generate",
            execute = { inputs ->
                val count = ToolExec.intVal(inputs, "count", 5).coerceIn(1, 25)
                val upper = ToolExec.str(inputs, "case") == "UPPERCASE"
                val uuids = List(count) {
                    val u = UUID.randomUUID().toString()
                    if (upper) u.uppercase() else u
                }
                ToolResultOutput(
                    headline = uuids.first(),
                    detailText = uuids.joinToString("\n"),
                    copyText = uuids.joinToString("\n")
                )
            }
        ),
        // 16
        UtilityToolDef(
            id = "sec_otp_pin_gen",
            title = "Secure PIN & OTP Generator",
            subtitle = "Generate random numeric codes for PINs or testing",
            category = ToolCategory.SECURITY,
            keywords = listOf("pin", "otp", "numeric", "code"),
            fields = listOf(
                ToolField.NumberField("digits", "Digits (4-12)", "6", "6", allowDecimal = false),
                ToolField.NumberField("count", "Count (1-10)", "5", "5", allowDecimal = false)
            ),
            actionLabel = "Generate",
            execute = { inputs ->
                val digits = ToolExec.intVal(inputs, "digits", 6).coerceIn(4, 12)
                val count = ToolExec.intVal(inputs, "count", 5).coerceIn(1, 10)
                val codes = List(count) {
                    buildString { repeat(digits) { append(secureRandom.nextInt(10)) } }
                }
                ToolResultOutput(
                    headline = codes.first(),
                    detailText = codes.joinToString("\n"),
                    copyText = codes.joinToString("\n")
                )
            }
        ),
        // 17
        UtilityToolDef(
            id = "sec_hex_bytes",
            title = "Text ↔ Hexadecimal Converter",
            subtitle = "Inspect UTF-8 hex bytes or convert hex back to text",
            category = ToolCategory.SECURITY,
            keywords = listOf("hex", "bytes", "utf8", "ascii"),
            fields = listOf(
                ToolField.TextField("input", "Input", "Rare Tools", "Rare Tools", singleLine = false, minLines = 2),
                ToolField.ChoiceField("mode", "Direction", listOf("Text -> Hex", "Hex -> Text"), 0)
            ),
            actionLabel = "Convert",
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "input")
                if (ToolExec.str(inputs, "mode").startsWith("Hex")) {
                    val cleaned = raw.replace(" ", "").replace("\n", "")
                    if (cleaned.length % 2 != 0) return@UtilityToolDef ToolExec.err("Hex string must have even number of digits")
                    val bytes = runCatching {
                        ByteArray(cleaned.length / 2) { i ->
                            cleaned.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                        }
                    }.getOrElse { return@UtilityToolDef ToolExec.err("Invalid hex characters") }
                    val txt = String(bytes, Charsets.UTF_8)
                    ToolResultOutput(headline = txt.take(36), detailText = txt, copyText = txt)
                } else {
                    val hex = raw.toByteArray(Charsets.UTF_8).joinToString(" ") { "%02x".format(it) }
                    ToolResultOutput(headline = "${hex.take(29)}…", detailText = hex, copyText = hex)
                }
            }
        ),
        // 18
        UtilityToolDef(
            id = "sec_luhn_check",
            title = "Luhn Checksum Validator",
            subtitle = "Verify Luhn check digit for IMEI, test cards & numeric IDs",
            category = ToolCategory.SECURITY,
            keywords = listOf("luhn", "imei", "checksum", "validate", "digit"),
            fields = listOf(
                ToolField.TextField("digits", "Number Sequence", "79927398713", "79927398713")
            ),
            actionLabel = "Validate",
            execute = { inputs ->
                val digits = ToolExec.str(inputs, "digits").filter { it.isDigit() }
                if (digits.length < 2) return@UtilityToolDef ToolExec.err("Enter at least 2 digits")
                var sum = 0
                var alternate = false
                for (i in digits.length - 1 downTo 0) {
                    var n = digits[i] - '0'
                    if (alternate) {
                        n *= 2
                        if (n > 9) n -= 9
                    }
                    sum += n
                    alternate = !alternate
                }
                val valid = sum % 10 == 0
                ToolResultOutput(
                    headline = if (valid) "Valid Luhn Checksum" else "Invalid Luhn Checksum",
                    metrics = listOf(
                        ToolResultMetric("Digits", digits.length.toString()),
                        ToolResultMetric("Mod 10 Sum", sum.toString())
                    )
                )
            }
        ),
        // 19
        UtilityToolDef(
            id = "sec_wifi_qr_payload",
            title = "Wi-Fi QR String Builder",
            subtitle = "Build raw WIFI:T:WPA;S:... payload for sharing or QR tools",
            category = ToolCategory.SECURITY,
            keywords = listOf("wifi", "qr", "ssid", "wpa", "payload"),
            fields = listOf(
                ToolField.TextField("ssid", "Network Name (SSID)", "HomeFiber_5G", "HomeFiber_5G"),
                ToolField.TextField("pass", "Password", "MyPass123", "MyPass123"),
                ToolField.ChoiceField("sec", "Encryption", listOf("WPA", "WEP", "nopass"), 0)
            ),
            actionLabel = "Build Payload",
            execute = { inputs ->
                val ssid = ToolExec.str(inputs, "ssid")
                val pass = ToolExec.str(inputs, "pass")
                val sec = ToolExec.str(inputs, "sec", "WPA")
                if (ssid.isBlank()) return@UtilityToolDef ToolExec.err("Enter SSID name")
                val esc: (String) -> String = { it.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:") }
                val payload = if (sec == "nopass") {
                    "WIFI:T:nopass;S:${esc(ssid)};;"
                } else {
                    "WIFI:T:$sec;S:${esc(ssid)};P:${esc(pass)};;"
                }
                ToolResultOutput(headline = "Wi-Fi Payload Ready", detailText = payload, copyText = payload)
            }
        ),
        // 20
        UtilityToolDef(
            id = "sec_hash_compare",
            title = "Checksum / Hash Comparer",
            subtitle = "Compare two long SHA/MD5 digests ignoring case & spaces",
            category = ToolCategory.SECURITY,
            keywords = listOf("hash", "compare", "verify", "sha256", "md5"),
            fields = listOf(
                ToolField.TextField("a", "Expected Hash", "e3b0c44298fc1c149afbf4c8996fb924", "e3b0c44298fc1c149afbf4c8996fb924"),
                ToolField.TextField("b", "Actual Hash", "E3B0C44298FC1C149AFBF4C8996FB924", "E3B0C44298FC1C149AFBF4C8996FB924")
            ),
            actionLabel = "Compare",
            execute = { inputs ->
                val a = ToolExec.str(inputs, "a").trim().lowercase()
                val b = ToolExec.str(inputs, "b").trim().lowercase()
                if (a.isEmpty() || b.isEmpty()) return@UtilityToolDef ToolExec.err("Paste both hashes")
                val match = a == b
                ToolResultOutput(
                    headline = if (match) "Exact Match" else "Hashes Do Not Match",
                    metrics = listOf(
                        ToolResultMetric("Expected Len", "${a.length}"),
                        ToolResultMetric("Actual Len", "${b.length}")
                    )
                )
            }
        )
    )
}
