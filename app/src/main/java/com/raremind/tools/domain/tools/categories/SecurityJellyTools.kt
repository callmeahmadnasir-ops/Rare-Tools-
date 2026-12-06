package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.ln

object SecurityJellyTools {
    private val rng = SecureRandom()

    private fun s(
        id: String,
        title: String,
        subtitle: String,
        kw: List<String>,
        fields: List<ToolField>,
        action: String = "Run",
        exec: (Map<String, String>) -> ToolResultOutput
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.SECURITY, kw, fields = fields, actionLabel = action, execute = exec)

    private fun hashTool(id: String, title: String, alg: String) =
        s(id, title, "Compute deterministic $alg digest locally", listOf("hash", alg.lowercase(), "digest"),
            listOf(ToolField.TextField("v", "Input Text", "Rare Tools 2026", "Rare Tools 2026", false, 3)), "Hash") { m ->
            val out = ToolExec.hashHex(alg, ToolExec.str(m, "v"))
            ToolResultOutput("${out.take(22)}…", detailText = out, copyText = out)
        }

    val all: List<UtilityToolDef> = listOf(
        // 1
        s("sec_password_gen", "Strong Password Generator", "Cryptographically random passwords via SecureRandom", listOf("password", "generator", "strong"),
            listOf(
                ToolField.NumberField("len", "Length (8-64)", "18", "18", false),
                ToolField.ChoiceField("set", "Character Set", listOf("Letters + Digits + Symbols", "Alphanumeric Only", "Digits + Hex"), 0)
            ), "Generate") { m ->
            val len = ToolExec.intVal(m, "len", 18).coerceIn(8, 64)
            val chars = when (ToolExec.str(m, "set")) {
                "Alphanumeric Only" -> "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
                "Digits + Hex" -> "0123456789ABCDEF"
                else -> "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#\$%^&*-_+=?"
            }
            val pwd = (1..len).map { chars[rng.nextInt(chars.length)] }.joinToString("")
            ToolResultOutput(pwd, metrics = listOf(ToolResultMetric("Length", "$len chars")), copyText = pwd)
        },
        // 2
        s("sec_passphrase", "Memorable Passphrase Generator", "Generate multi-word passphrase with separator & number", listOf("passphrase", "diceware", "words"),
            listOf(
                ToolField.NumberField("cnt", "Words (3-8)", "4", "4", false),
                ToolField.TextField("sep", "Separator", "-", "-")
            ), "Generate") { m ->
            val words = listOf(
                "amber", "anchor", "atlas", "aurora", "bamboo", "beacon", "breeze", "cactus", "canyon", "cedar",
                "cipher", "cobalt", "comet", "compass", "coral", "crystal", "delta", "ember", "falcon", "fjord",
                "forest", "glacier", "harbor", "horizon", "indigo", "island", "jasper", "kernel", "lagoon", "lantern",
                "lotus", "marble", "meadow", "meteor", "mirage", "nebula", "nectar", "nordic", "obsidian", "olive",
                "onyx", "orbit", "osprey", "pacific", "pebble", "phoenix", "pixel", "planet", "prism", "quartz",
                "raven", "ripple", "saffron", "saturn", "sequoia", "shadow", "silver", "solstice", "spark", "spruce",
                "summit", "timber", "topaz", "tundra", "velvet", "vertex", "voyager", "walnut", "willow", "zenith"
            )
            val cnt = ToolExec.intVal(m, "cnt", 4).coerceIn(3, 8)
            val sep = ToolExec.str(m, "sep", "-")
            val out = (1..cnt).map { words[rng.nextInt(words.size)] }.joinToString(sep) + sep + rng.nextInt(10, 99)
            ToolResultOutput(out, copyText = out)
        },
        // 3
        s("sec_api_key_gen", "API Key & Secret Token Generator", "Create prefixed Bearer API keys or 256-bit hex secrets", listOf("api", "token", "secret", "key"),
            listOf(
                ToolField.TextField("pfx", "Prefix", "rk_live_", "rk_live_"),
                ToolField.ChoiceField("enc", "Encoding", listOf("Base64URL (256-bit)", "Hex (256-bit)", "Hex (128-bit)"), 0)
            ), "Generate Key") { m ->
            val pfx = ToolExec.str(m, "pfx", "rk_live_")
            val out = when (ToolExec.str(m, "enc")) {
                "Hex (128-bit)" -> ByteArray(16).also { rng.nextBytes(it) }.joinToString("") { "%02x".format(it) }
                "Hex (256-bit)" -> ByteArray(32).also { rng.nextBytes(it) }.joinToString("") { "%02x".format(it) }
                else -> Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { rng.nextBytes(it) })
            }
            val full = "$pfx$out"
            ToolResultOutput("${full.take(26)}…", detailText = full, copyText = full)
        },
        // 4
        s("sec_pin_otp", "Random PIN & OTP Code Generator", "Generate 4, 6, 8 or 10-digit numeric PINs securely", listOf("pin", "otp", "digits"),
            listOf(ToolField.NumberField("d", "Digits (4-12)", "6", "6", false)), "Generate PIN") { m ->
            val d = ToolExec.intVal(m, "d", 6).coerceIn(4, 12)
            val pin = (1..d).map { rng.nextInt(10) }.joinToString("")
            ToolResultOutput(pin, copyText = pin)
        },
        // 5
        s("sec_entropy_checker", "Password Entropy & Strength Auditor", "Calculate bits of entropy & estimated brute-force time", listOf("password", "strength", "entropy", "crack"),
            listOf(ToolField.TextField("pwd", "Sample Password", "Tr0ub4dor&3!Rare", "Tr0ub4dor&3!Rare")), "Audit") { m ->
            val p = ToolExec.str(m, "pwd")
            if (p.isEmpty()) return@s ToolExec.err("Enter password to audit")
            var pool = 0
            if (p.any { it.isLowerCase() }) pool += 26
            if (p.any { it.isUpperCase() }) pool += 26
            if (p.any { it.isDigit() }) pool += 10
            if (p.any { !it.isLetterOrDigit() }) pool += 32
            val entropy = p.length * (ln(pool.coerceAtLeast(1).toDouble()) / ln(2.0))
            val rating = when {
                entropy >= 80 -> "Very Strong"
                entropy >= 60 -> "Strong"
                entropy >= 40 -> "Moderate"
                else -> "Weak"
            }
            ToolResultOutput("$rating (${ToolExec.fmt(entropy, 1)} bits)", metrics = listOf(
                ToolResultMetric("Length", "${p.length}"),
                ToolResultMetric("Pool Size", "$pool chars")
            ))
        },
        // 6
        s("sec_aes_encrypt", "AES-256-GCM Text Encryptor", "Encrypt sensitive text locally with PBKDF2 + AES-GCM", listOf("aes", "encrypt", "cipher", "gcm"),
            listOf(
                ToolField.TextField("txt", "Plain Text", "Secret note to lock safely", "Secret note to lock safely", false, 3),
                ToolField.TextField("pwd", "Passphrase", "MyStrongKey99", "MyStrongKey99")
            ), "Encrypt") { m ->
            val txt = ToolExec.str(m, "txt")
            val pwd = ToolExec.str(m, "pwd")
            if (pwd.length < 4) return@s ToolExec.err("Use a passphrase of 4+ chars")
            val cipher = ToolExec.aesEncryptBase64(txt, pwd)
            ToolResultOutput("AES-256-GCM Encrypted", detailText = cipher, copyText = cipher)
        },
        // 7
        s("sec_aes_decrypt", "AES-256-GCM Text Decryptor", "Decrypt Base64 AES-GCM cipher text with matching passphrase", listOf("aes", "decrypt", "unlock"),
            listOf(
                ToolField.TextField("ct", "Encrypted Base64 Payload", "", "", false, 3),
                ToolField.TextField("pwd", "Passphrase", "", "")
            ), "Decrypt") { m ->
            val ct = ToolExec.str(m, "ct")
            val pwd = ToolExec.str(m, "pwd")
            if (ct.isBlank() || pwd.isEmpty()) return@s ToolExec.err("Paste encrypted Base64 payload and passphrase")
            val plain = runCatching { ToolExec.aesDecryptBase64(ct, pwd) }
                .getOrElse { return@s ToolExec.err("Decryption failed: wrong passphrase or invalid payload") }
            ToolResultOutput("Decrypted Text", detailText = plain, copyText = plain)
        },
        // 8..12 Hash Algorithms
        hashTool("sec_sha256", "SHA-256 Hash Generator", "SHA-256"),
        hashTool("sec_sha512", "SHA-512 Hash Generator", "SHA-512"),
        hashTool("sec_sha384", "SHA-384 Hash Generator", "SHA-384"),
        hashTool("sec_sha1", "SHA-1 Legacy Checksum", "SHA-1"),
        hashTool("sec_md5", "MD5 Checksum Calculator", "MD5"),
        // 13
        s("sec_hmac_sha256", "HMAC-SHA256 Webhook Signer", "Sign API payloads with a shared secret using HMAC-SHA256", listOf("hmac", "webhook", "signature"),
            listOf(
                ToolField.TextField("msg", "Payload", "{\"event\":\"payment.ok\"}", "{\"event\":\"payment.ok\"}", false, 2),
                ToolField.TextField("sec", "Secret Key", "whsec_demo_secret", "whsec_demo_secret")
            ), "Sign") { m ->
            val msg = ToolExec.str(m, "msg")
            val sec = ToolExec.str(m, "sec", "secret")
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(sec.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            val sig = mac.doFinal(msg.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
            ToolResultOutput("${sig.take(22)}…", detailText = sig, copyText = sig)
        },
        // 14
        s("sec_sri_hash", "SRI Integrity Attribute Builder", "Create Subresource Integrity sha256-... string for <script>", listOf("sri", "integrity", "html", "cdn"),
            listOf(ToolField.TextField("code", "Script / CSS Content", "console.log('rare');", "console.log('rare');", false, 3)), "Compute SRI") { m ->
            val digest = java.security.MessageDigest.getInstance("SHA-256").digest(ToolExec.str(m, "code").toByteArray())
            val b64 = Base64.getEncoder().encodeToString(digest)
            val sri = "sha256-$b64"
            ToolResultOutput(sri.take(28), detailText = "integrity=\"$sri\" crossorigin=\"anonymous\"", copyText = sri)
        },
        // 15
        s("sec_csp_builder", "Content-Security-Policy (CSP) Builder", "Build strict CSP HTTP security header strings", listOf("csp", "header", "xss", "web"),
            listOf(
                ToolField.TextField("self", "Allowed Script Domain", "'self'", "'self'"),
                ToolField.TextField("img", "Allowed Image Domain", "'self' data: https:", "'self' data: https:")
            ), "Build CSP") { m ->
            val sc = ToolExec.str(m, "self", "'self'")
            val im = ToolExec.str(m, "img", "'self' data:")
            val hdr = "Content-Security-Policy: default-src 'none'; script-src $sc; style-src 'self' 'unsafe-inline'; img-src $im; object-src 'none'; base-uri 'self'; frame-ancestors 'none';"
            ToolResultOutput("Strict CSP Header", detailText = hdr, copyText = hdr)
        },
        // 16
        s("sec_pii_redactor", "PII Privacy Redactor (Logs & Text)", "Mask emails, phone numbers, credit cards & IPv4 in logs", listOf("redact", "pii", "mask", "privacy"),
            listOf(ToolField.TextField("txt", "Log / Message", "User ali@example.com called from 192.168.1.44 or +92-300-5551234", "User ali@example.com called from 192.168.1.44 or +92-300-5551234", false, 4)), "Redact") { m ->
            var out = ToolExec.str(m, "txt")
            out = out.replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[EMAIL_REDACTED]")
            out = out.replace(Regex("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b"), "[IP_REDACTED]")
            out = out.replace(Regex("\\+?[\\d][\\d\\s()-]{7,16}\\d"), "[PHONE_REDACTED]")
            ToolResultOutput("PII Masked", detailText = out, copyText = out)
        },
        // 17
        s("sec_luhn_check", "Credit Card / Luhn Checksum Validator", "Verify Luhn mod-10 digit validity offline (zero storage)", listOf("luhn", "card", "checksum", "validate"),
            listOf(ToolField.TextField("num", "Digit Sequence", "4532015112830366", "4532015112830366")), "Verify") { m ->
            val digits = ToolExec.str(m, "num").filter { it.isDigit() }
            if (digits.length < 8) return@s ToolExec.err("Enter at least 8 digits")
            var sum = 0; var alt = false
            for (i in digits.length - 1 downTo 0) {
                var n = digits[i] - '0'
                if (alt) { n *= 2; if (n > 9) n -= 9 }
                sum += n; alt = !alt
            }
            val valid = sum % 10 == 0
            ToolResultOutput(if (valid) "Valid Luhn Checksum" else "Invalid Luhn Checksum", metrics = listOf(ToolResultMetric("Digits", "${digits.length}"), ToolResultMetric("Mod 10", "${sum % 10}")))
        },
        // 18
        s("sec_hash_compare", "Constant-Time Hash Comparer", "Compare two SHA/MD5 hashes cleanly without visual typos", listOf("hash", "compare", "verify"),
            listOf(
                ToolField.TextField("h1", "Expected Hash", "e3b0c44298fc1c149afbf4c8996fb924", "e3b0c44298fc1c149afbf4c8996fb924"),
                ToolField.TextField("h2", "Actual Hash", "E3B0C44298FC1C149AFBF4C8996FB924", "E3B0C44298FC1C149AFBF4C8996FB924")
            ), "Compare") { m ->
            val a = ToolExec.str(m, "h1").trim().lowercase()
            val b = ToolExec.str(m, "h2").trim().lowercase()
            val same = a.isNotEmpty() && a.length == b.length && a.zip(b).fold(0) { acc, (x, y) -> acc or (x.code xor y.code) } == 0
            ToolResultOutput(if (same) "EXACT MATCH" else "DOES NOT MATCH", metrics = listOf(ToolResultMetric("Length", "${a.length} vs ${b.length}")))
        },
        // 19
        s("sec_totp_uri", "2FA TOTP otpauth:// URI Builder", "Create standard Authenticator QR payload URI locally", listOf("2fa", "totp", "otpauth", "authenticator"),
            listOf(
                ToolField.TextField("iss", "Issuer", "RareTools", "RareTools"),
                ToolField.TextField("acc", "Account Email", "user@rare.app", "user@rare.app"),
                ToolField.TextField("sec", "Base32 Secret", "JBSWY3DPEHPK3PXP", "JBSWY3DPEHPK3PXP")
            ), "Build URI") { m ->
            val iss = ToolExec.str(m, "iss", "RareTools")
            val acc = ToolExec.str(m, "acc", "user@rare.app")
            val sec = ToolExec.str(m, "sec", "JBSWY3DPEHPK3PXP").uppercase().filter { it in 'A'..'Z' || it in '2'..'7' }
            val uri = "otpauth://totp/$iss:$acc?secret=$sec&issuer=$iss&algorithm=SHA1&digits=6&period=30"
            ToolResultOutput("TOTP URI Ready", detailText = uri, copyText = uri)
        },
        // 20
        s("sec_wifi_wpa_string", "Wi-Fi WPA Security Payload Maker", "Generate standard WIFI:T:WPA;... payload for QR/printing", listOf("wifi", "wpa", "security"),
            listOf(
                ToolField.TextField("ssid", "Wi-Fi SSID", "MyHomeFiber", "MyHomeFiber"),
                ToolField.TextField("pwd", "Wi-Fi Password", "SecureWifi#2026", "SecureWifi#2026"),
                ToolField.ChoiceField("enc", "Security", listOf("WPA", "WEP", "nopass"), 0)
            ), "Generate") { m ->
            val s = ToolExec.str(m, "ssid", "MyHomeFiber")
            val p = ToolExec.str(m, "pwd")
            val e = ToolExec.str(m, "enc", "WPA")
            val out = "WIFI:T:$e;S:$s;P:$p;;"
            ToolResultOutput("Wi-Fi Payload Built", detailText = out, copyText = out)
        },
        // 21
        s("sec_base32_encode", "Base32 Encoder & Validator", "Encode text into RFC 4648 Base32 format", listOf("base32", "encode", "totp"),
            listOf(ToolField.TextField("txt", "Text", "RareToolsKey", "RareToolsKey")), "Encode") { m ->
            val alpha = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
            val bytes = ToolExec.str(m, "txt").toByteArray(Charsets.UTF_8)
            val sb = StringBuilder()
            var buffer = 0; var bitsLeft = 0
            for (b in bytes) {
                buffer = (buffer shl 8) or (b.toInt() and 0xFF)
                bitsLeft += 8
                while (bitsLeft >= 5) {
                    bitsLeft -= 5
                    sb.append(alpha[(buffer shr bitsLeft) and 0x1F])
                }
            }
            if (bitsLeft > 0) sb.append(alpha[(buffer shl (5 - bitsLeft)) and 0x1F])
            val out = sb.toString()
            ToolResultOutput(out, copyText = out)
        },
        // 22
        s("sec_cookie_header", "Secure Set-Cookie Header Maker", "Generate HttpOnly, Secure & SameSite cookie directives", listOf("cookie", "samesite", "httponly", "http"),
            listOf(
                ToolField.TextField("name", "Cookie Name", "__Host-session", "__Host-session"),
                ToolField.ChoiceField("ss", "SameSite Policy", listOf("Lax", "Strict", "None"), 0),
                ToolField.NumberField("age", "Max-Age (sec)", "604800", "604800", false)
            ), "Generate") { m ->
            val n = ToolExec.str(m, "name", "__Host-session")
            val ss = ToolExec.str(m, "ss", "Lax")
            val age = ToolExec.intVal(m, "age", 604800)
            val out = "Set-Cookie: $n=<token>; Path=/; HttpOnly; Secure; SameSite=$ss; Max-Age=$age"
            ToolResultOutput("Hardened Cookie Header", detailText = out, copyText = out)
        },
        // 23
        s("sec_salt_gen", "Cryptographic Salt & Nonce Maker", "Generate random Base64 or Hex salt for hashing/KDF", listOf("salt", "nonce", "crypto", "kdf"),
            listOf(ToolField.NumberField("bytes", "Bytes (16-64)", "16", "16", false)), "Generate Salt") { m ->
            val n = ToolExec.intVal(m, "bytes", 16).coerceIn(8, 64)
            val b = ByteArray(n).also { rng.nextBytes(it) }
            val hex = b.joinToString("") { "%02x".format(it) }
            val b64 = Base64.getEncoder().encodeToString(b)
            ToolResultOutput("$n-byte Salt Generated", detailText = "Hex:\n$hex\n\nBase64:\n$b64", copyText = hex)
        },
        // 24
        s("sec_secret_masker", "JSON & .ENV Secret Value Masker", "Hide API keys & tokens in JSON or config before sharing", listOf("mask", "secret", "redact", "env"),
            listOf(ToolField.TextField("txt", "Config / .env", "API_KEY=sk_live_9988776655\nDB_PASS=supersecret123\nPORT=8080", "API_KEY=sk_live_9988776655\nDB_PASS=supersecret123\nPORT=8080", false, 4)), "Mask Secrets") { m ->
            val out = ToolExec.lines(ToolExec.str(m, "txt")).joinToString("\n") { line ->
                val eq = line.indexOf('=')
                if (eq > 0 && Regex("(KEY|SECRET|PASS|TOKEN|PWD|AUTH)", RegexOption.IGNORE_CASE).containsMatchIn(line.substring(0, eq))) {
                    val v = line.substring(eq + 1).trim()
                    "${line.substring(0, eq + 1)}${if (v.length > 6) v.take(3) + "****" + v.takeLast(2) else "****"}"
                } else line
            }
            ToolResultOutput("Sensitive Keys Masked", detailText = out, copyText = out)
        },
        // 25
        s("sec_domain_confusable", "Suspicious Homoglyph / Domain Inspector", "Check domain names for non-ASCII Punycode homoglyph chars", listOf("phishing", "homoglyph", "punycode", "domain"),
            listOf(ToolField.TextField("dom", "Domain or URL", "paypаl.com", "paypаl.com")), "Inspect") { m ->
            val dom = ToolExec.str(m, "dom")
            val nonAscii = dom.filter { it.code > 127 }
            val warn = if (nonAscii.isEmpty()) "Clean ASCII domain" else "WARNING: ${nonAscii.length} non-ASCII char(s) detected: ${nonAscii.toList().distinct()}"
            ToolResultOutput(if (nonAscii.isEmpty()) "Safe ASCII" else "Homoglyph Alert!", detailText = warn, copyText = warn)
        },
        // 26
        s("sec_sec_headers", "HTTP Security Headers Audit Bundle", "Generate recommended HSTS, X-Frame & Referrer-Policy block", listOf("hsts", "headers", "security"),
            listOf(ToolField.ChoiceField("srv", "Format", listOf("Nginx", "Apache .htaccess", "Raw Headers"), 0)), "Generate") { m ->
            val out = when (ToolExec.str(m, "srv")) {
                "Apache .htaccess" -> "Header always set Strict-Transport-Security \"max-age=31536000; includeSubDomains\"\nHeader always set X-Content-Type-Options \"nosniff\"\nHeader always set X-Frame-Options \"DENY\"\nHeader always set Referrer-Policy \"strict-origin-when-cross-origin\""
                "Raw Headers" -> "Strict-Transport-Security: max-age=31536000; includeSubDomains\nX-Content-Type-Options: nosniff\nX-Frame-Options: DENY\nReferrer-Policy: strict-origin-when-cross-origin"
                else -> "add_header Strict-Transport-Security \"max-age=31536000; includeSubDomains\" always;\nadd_header X-Content-Type-Options \"nosniff\" always;\nadd_header X-Frame-Options \"DENY\" always;\nadd_header Referrer-Policy \"strict-origin-when-cross-origin\" always;"
            }
            ToolResultOutput("Security Header Bundle", detailText = out, copyText = out)
        },
        // 27
        s("sec_pkce_verifier", "OAuth2 PKCE Verifier & S256 Challenge", "Generate fresh PKCE code_verifier & SHA-256 code_challenge", listOf("pkce", "oauth", "s256", "auth"),
            listOf(), "Generate PKCE Pair") {
            val bytes = ByteArray(32).also { rng.nextBytes(it) }
            val verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
            val hash = java.security.MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
            val challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(hash)
            val d = "code_verifier:\n$verifier\n\ncode_challenge (S256):\n$challenge"
            ToolResultOutput("PKCE S256 Pair Ready", detailText = d, copyText = verifier)
        },
        // 28
        s("sec_caesar_rot", "Caesar & ROT Cipher Tool", "Shift alphabetic letters by N (1-25) for classic ciphers", listOf("caesar", "rot13", "cipher"),
            listOf(
                ToolField.TextField("txt", "Text", "Attack at dawn!", "Attack at dawn!"),
                ToolField.NumberField("shift", "Shift (1-25)", "13", "13", false)
            ), "Apply Shift") { m ->
            val shift = ((ToolExec.intVal(m, "shift", 13) % 26) + 26) % 26
            val out = ToolExec.str(m, "txt").map { ch ->
                when (ch) {
                    in 'A'..'Z' -> ('A' + ((ch - 'A' + shift) % 26))
                    in 'a'..'z' -> ('a' + ((ch - 'a' + shift) % 26))
                    else -> ch
                }
            }.joinToString("")
            ToolResultOutput(out, copyText = out)
        }
    )
}
