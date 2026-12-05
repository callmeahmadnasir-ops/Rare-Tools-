package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef

object TextTools {
    val all: List<UtilityToolDef> = listOf(
        // 1
        UtilityToolDef(
            id = "txt_case_converter",
            title = "Text Case Converter",
            subtitle = "Convert to UPPER, lower, Title, Sentence, camelCase, or snake_case",
            category = ToolCategory.TEXT,
            keywords = listOf("case", "uppercase", "lowercase", "title", "camel", "snake"),
            fields = listOf(
                ToolField.TextField("text", "Input Text", "Hello rare tools app", "Hello rare tools app", false, 3),
                ToolField.ChoiceField("mode", "Target Case", listOf("UPPERCASE", "lowercase", "Title Case", "camelCase", "snake_case", "kebab-case"), 2)
            ),
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "text")
                val words = raw.trim().split(Regex("[\\s_\\-]+")).filter { it.isNotBlank() }
                val out = when (ToolExec.str(inputs, "mode")) {
                    "UPPERCASE" -> raw.uppercase()
                    "lowercase" -> raw.lowercase()
                    "camelCase" -> words.mapIndexed { i, w ->
                        if (i == 0) w.lowercase() else w.lowercase().replaceFirstChar { it.uppercase() }
                    }.joinToString("")
                    "snake_case" -> words.joinToString("_") { it.lowercase() }
                    "kebab-case" -> words.joinToString("-") { it.lowercase() }
                    else -> words.joinToString(" ") { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
                }
                ToolResultOutput(headline = "Converted", detailText = out, copyText = out)
            }
        ),
        // 2
        UtilityToolDef(
            id = "txt_word_char_counter",
            title = "Word & Character Counter",
            subtitle = "Count words, characters with/without spaces, lines & sentences",
            category = ToolCategory.TEXT,
            keywords = listOf("word", "character", "count", "lines", "length"),
            fields = listOf(
                ToolField.TextField("text", "Text", "Paste any text here…", "Rare Tools runs cleanly on every Android device.", false, 4)
            ),
            execute = { inputs ->
                val text = ToolExec.str(inputs, "text")
                val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
                val noSpace = text.count { !it.isWhitespace() }
                val lines = if (text.isEmpty()) 0 else ToolExec.lines(text).size
                ToolResultOutput(
                    headline = "$words words · ${text.length} chars",
                    metrics = listOf(
                        ToolResultMetric("No Spaces", "$noSpace"),
                        ToolResultMetric("Lines", "$lines")
                    )
                )
            }
        ),
        // 3
        UtilityToolDef(
            id = "txt_remove_duplicates",
            title = "Remove Duplicate Lines",
            subtitle = "Deduplicate any list while preserving original line order",
            category = ToolCategory.TEXT,
            keywords = listOf("duplicate", "unique", "lines", "dedupe", "list"),
            fields = listOf(
                ToolField.TextField("text", "Lines", "apple\nbanana\napple\norange\nbanana", "apple\nbanana\napple\norange\nbanana", false, 4)
            ),
            execute = { inputs ->
                val rawLines = ToolExec.lines(ToolExec.str(inputs, "text")).map { it.trim() }.filter { it.isNotEmpty() }
                val unique = rawLines.distinct()
                val out = unique.joinToString("\n")
                ToolResultOutput(
                    headline = "${unique.size} unique (removed ${rawLines.size - unique.size})",
                    detailText = out,
                    copyText = out
                )
            }
        ),
        // 4
        UtilityToolDef(
            id = "txt_sort_lines",
            title = "Sort Text Lines (A–Z / Z–A)",
            subtitle = "Alphabetically or length-sort lines in one tap",
            category = ToolCategory.TEXT,
            keywords = listOf("sort", "alphabetical", "lines", "order"),
            fields = listOf(
                ToolField.TextField("text", "Lines", "Zebra\nApple\nMango\nBanana", "Zebra\nApple\nMango\nBanana", false, 4),
                ToolField.ChoiceField("order", "Sort Order", listOf("A → Z", "Z → A", "Shortest First", "Longest First"), 0)
            ),
            execute = { inputs ->
                val list = ToolExec.lines(ToolExec.str(inputs, "text")).filter { it.isNotBlank() }
                val sorted = when (ToolExec.str(inputs, "order")) {
                    "Z → A" -> list.sortedDescending()
                    "Shortest First" -> list.sortedBy { it.length }
                    "Longest First" -> list.sortedByDescending { it.length }
                    else -> list.sorted()
                }
                val out = sorted.joinToString("\n")
                ToolResultOutput(headline = "${sorted.size} lines sorted", detailText = out, copyText = out)
            }
        ),
        // 5
        UtilityToolDef(
            id = "txt_find_replace",
            title = "Find & Replace Text",
            subtitle = "Replace all matches cleanly with optional case-sensitivity",
            category = ToolCategory.TEXT,
            keywords = listOf("find", "replace", "substitute", "edit"),
            fields = listOf(
                ToolField.TextField("text", "Source Text", "Hello world! Welcome to the world of tools.", "Hello world! Welcome to the world of tools.", false, 3),
                ToolField.TextField("find", "Find", "world", "world"),
                ToolField.TextField("replace", "Replace With", "Rare Tools", "Rare Tools")
            ),
            execute = { inputs ->
                val src = ToolExec.str(inputs, "text")
                val find = ToolExec.str(inputs, "find")
                val rep = ToolExec.str(inputs, "replace")
                if (find.isEmpty()) return@UtilityToolDef ToolExec.err("Enter text to find")
                val count = Regex(Regex.escape(find)).findAll(src).count()
                val out = src.replace(find, rep)
                ToolResultOutput(
                    headline = "$count replacement(s)",
                    detailText = out,
                    copyText = out
                )
            }
        ),
        // 6
        UtilityToolDef(
            id = "txt_whitespace_cleaner",
            title = "Extra Space & Blank Line Cleaner",
            subtitle = "Collapse double spaces, tabs, and empty lines cleanly",
            category = ToolCategory.TEXT,
            keywords = listOf("clean", "whitespace", "spaces", "trim", "blank"),
            fields = listOf(
                ToolField.TextField("text", "Messy Text", "Hello   world\n\n\n   Clean   this   up  ", "Hello   world\n\n\n   Clean   this   up  ", false, 4)
            ),
            execute = { inputs ->
                val out = ToolExec.lines(ToolExec.str(inputs, "text"))
                    .map { it.trim().replace(Regex("\\s+"), " ") }
                    .filter { it.isNotEmpty() }
                    .joinToString("\n")
                ToolResultOutput(headline = "Cleaned Text", detailText = out, copyText = out)
            }
        ),
        // 7
        UtilityToolDef(
            id = "txt_line_prefix_suffix",
            title = "Add Line Numbers / Prefix / Suffix",
            subtitle = "Wrap every line with numbering, bullets, or custom prefix",
            category = ToolCategory.TEXT,
            keywords = listOf("prefix", "suffix", "numbering", "bullets", "lines"),
            fields = listOf(
                ToolField.TextField("text", "Lines", "First item\nSecond item\nThird item", "First item\nSecond item\nThird item", false, 3),
                ToolField.TextField("prefix", "Prefix", "• ", "• "),
                ToolField.TextField("suffix", "Suffix", "", "")
            ),
            execute = { inputs ->
                val pre = ToolExec.str(inputs, "prefix")
                val suf = ToolExec.str(inputs, "suffix")
                val out = ToolExec.lines(ToolExec.str(inputs, "text"))
                    .filter { it.isNotBlank() }
                    .joinToString("\n") { "$pre$it$suf" }
                ToolResultOutput(headline = "Lines Updated", detailText = out, copyText = out)
            }
        ),
        // 8
        UtilityToolDef(
            id = "txt_line_diff",
            title = "Two-Text Line Comparator",
            subtitle = "Compare Text A vs Text B to spot added or missing lines",
            category = ToolCategory.TEXT,
            keywords = listOf("diff", "compare", "lines", "difference"),
            fields = listOf(
                ToolField.TextField("a", "Text A", "alpha\nbeta\ngamma", "alpha\nbeta\ngamma", false, 3),
                ToolField.TextField("b", "Text B", "alpha\ndelta\ngamma", "alpha\ndelta\ngamma", false, 3)
            ),
            execute = { inputs ->
                val setA = ToolExec.lines(ToolExec.str(inputs, "a")).map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                val setB = ToolExec.lines(ToolExec.str(inputs, "b")).map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                val onlyA = setA - setB
                val onlyB = setB - setA
                val out = buildString {
                    appendLine("Only in A (${onlyA.size}): ${onlyA.joinToString(", ").ifEmpty { "None" }}")
                    appendLine("Only in B (${onlyB.size}): ${onlyB.joinToString(", ").ifEmpty { "None" }}")
                    append("Matching: ${setA.intersect(setB).size}")
                }
                ToolResultOutput(headline = "${onlyA.size + onlyB.size} differences found", detailText = out, copyText = out)
            }
        ),
        // 9
        UtilityToolDef(
            id = "txt_reverse",
            title = "Reverse Text & Words",
            subtitle = "Flip characters backwards or reverse word order",
            category = ToolCategory.TEXT,
            keywords = listOf("reverse", "mirror", "backwards", "flip"),
            fields = listOf(
                ToolField.TextField("text", "Input Text", "Rare Tools", "Rare Tools"),
                ToolField.ChoiceField("mode", "Mode", listOf("Reverse Characters", "Reverse Words"), 0)
            ),
            execute = { inputs ->
                val src = ToolExec.str(inputs, "text")
                val out = if (ToolExec.str(inputs, "mode") == "Reverse Words") {
                    src.trim().split(Regex("\\s+")).reversed().joinToString(" ")
                } else {
                    src.reversed()
                }
                ToolResultOutput(headline = out, detailText = out, copyText = out)
            }
        ),
        // 10
        UtilityToolDef(
            id = "txt_repeater",
            title = "Text Multiplier / Repeater",
            subtitle = "Repeat any phrase N times separated by newline or space",
            category = ToolCategory.TEXT,
            keywords = listOf("repeat", "multiplier", "spam", "copy"),
            fields = listOf(
                ToolField.TextField("text", "Text to Repeat", "Hello!", "Hello!"),
                ToolField.NumberField("times", "Repeat Count (1–200)", "5", "5", allowDecimal = false),
                ToolField.ChoiceField("sep", "Separator", listOf("New Line", "Space", "Comma"), 0)
            ),
            execute = { inputs ->
                val text = ToolExec.str(inputs, "text", "Hello!")
                val n = ToolExec.intVal(inputs, "times", 5).coerceIn(1, 200)
                val sep = when (ToolExec.str(inputs, "sep")) {
                    "Space" -> " "
                    "Comma" -> ", "
                    else -> "\n"
                }
                val out = List(n) { text }.joinToString(sep)
                ToolResultOutput(headline = "Repeated $n times", detailText = out, copyText = out)
            }
        ),
        // 11
        UtilityToolDef(
            id = "txt_slug_generator",
            title = "URL Slug Generator",
            subtitle = "Convert article titles into clean SEO-friendly URL slugs",
            category = ToolCategory.TEXT,
            keywords = listOf("slug", "url", "seo", "permalink", "hyphen"),
            fields = listOf(
                ToolField.TextField("title", "Title / Heading", "10 Tips for Fast Mobile Apps in 2026!", "10 Tips for Fast Mobile Apps in 2026!")
            ),
            execute = { inputs ->
                val slug = ToolExec.str(inputs, "title")
                    .lowercase()
                    .replace(Regex("[^a-z0-9\\s-]"), "")
                    .trim()
                    .replace(Regex("[\\s-]+"), "-")
                ToolResultOutput(headline = slug.ifEmpty { "—" }, copyText = slug)
            }
        ),
        // 12
        UtilityToolDef(
            id = "txt_morse_code",
            title = "Morse Code Translator",
            subtitle = "Translate plain English text into dots & dashes or decode back",
            category = ToolCategory.TEXT,
            keywords = listOf("morse", "code", "dots", "dashes", "translate"),
            fields = listOf(
                ToolField.TextField("input", "Text or Morse (space separated)", "SOS RARE", "SOS RARE")
            ),
            execute = { inputs ->
                val map = mapOf(
                    'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
                    'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
                    'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
                    'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
                    'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
                    'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--",
                    '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..",
                    '9' to "----."
                )
                val rev = map.entries.associate { (k, v) -> v to k }
                val raw = ToolExec.str(inputs, "input").trim()
                val isMorse = raw.isNotEmpty() && raw.all { it in setOf('.', '-', '/', ' ') }
                val out = if (isMorse) {
                    raw.split(" / ").joinToString(" ") { word ->
                        word.split(" ").mapNotNull { rev[it] }.joinToString("")
                    }
                } else {
                    raw.uppercase().split(" ").joinToString(" / ") { word ->
                        word.mapNotNull { map[it] }.joinToString(" ")
                    }
                }
                ToolResultOutput(headline = if (isMorse) "Decoded Text" else "Morse Code", detailText = out, copyText = out)
            }
        ),
        // 13
        UtilityToolDef(
            id = "txt_nato_phonetic",
            title = "NATO Phonetic Speller",
            subtitle = "Spell out codes, plates, or passwords using Alpha Bravo Charlie",
            category = ToolCategory.TEXT,
            keywords = listOf("nato", "phonetic", "alpha", "bravo", "spell"),
            fields = listOf(
                ToolField.TextField("code", "Code or Word", "RARE-42", "RARE-42")
            ),
            execute = { inputs ->
                val nato = mapOf(
                    'A' to "Alpha", 'B' to "Bravo", 'C' to "Charlie", 'D' to "Delta", 'E' to "Echo",
                    'F' to "Foxtrot", 'G' to "Golf", 'H' to "Hotel", 'I' to "India", 'J' to "Juliett",
                    'K' to "Kilo", 'L' to "Lima", 'M' to "Mike", 'N' to "November", 'O' to "Oscar",
                    'P' to "Papa", 'Q' to "Quebec", 'R' to "Romeo", 'S' to "Sierra", 'T' to "Tango",
                    'U' to "Uniform", 'V' to "Victor", 'W' to "Whiskey", 'X' to "X-ray", 'Y' to "Yankee",
                    'Z' to "Zulu", '0' to "Zero", '1' to "One", '2' to "Two", '3' to "Three",
                    '4' to "Four", '5' to "Five", '6' to "Six", '7' to "Seven", '8' to "Eight", '9' to "Nine"
                )
                val out = ToolExec.str(inputs, "code").uppercase().map { ch ->
                    nato[ch] ?: if (ch == ' ') "/" else ch.toString()
                }.joinToString(" · ")
                ToolResultOutput(headline = "NATO Spelling", detailText = out, copyText = out)
            }
        ),
        // 14
        UtilityToolDef(
            id = "txt_fancy_unicode",
            title = "Unicode Bold & Monospace Style",
            subtitle = "Style social bios with Unicode Bold, Italic, or Monospace glyphs",
            category = ToolCategory.TEXT,
            keywords = listOf("fancy", "bold", "unicode", "font", "instagram"),
            fields = listOf(
                ToolField.TextField("text", "Plain Text", "Rare Tools", "Rare Tools"),
                ToolField.ChoiceField("style", "Font Style", listOf("Bold Serif", "Bold Sans", "Monospace"), 1)
            ),
            execute = { inputs ->
                val src = ToolExec.str(inputs, "text")
                val style = ToolExec.str(inputs, "style")
                fun mapChar(c: Char, upperStart: Int, lowerStart: Int): String {
                    return when (c) {
                        in 'A'..'Z' -> String(Character.toChars(upperStart + (c - 'A')))
                        in 'a'..'z' -> String(Character.toChars(lowerStart + (c - 'a')))
                        else -> c.toString()
                    }
                }
                val out = when (style) {
                    "Bold Serif" -> src.map { mapChar(it, 0x1D400, 0x1D41A) }.joinToString("")
                    "Monospace" -> src.map { mapChar(it, 0x1D670, 0x1D68A) }.joinToString("")
                    else -> src.map { mapChar(it, 0x1D5D4, 0x1D5EE) }.joinToString("")
                }
                ToolResultOutput(headline = out, detailText = out, copyText = out)
            }
        ),
        // 15
        UtilityToolDef(
            id = "txt_upside_down",
            title = "Upside-Down Text Flipper",
            subtitle = "Flip text upside down for fun captions and statuses",
            category = ToolCategory.TEXT,
            keywords = listOf("upside", "down", "flip", "unicode", "fun"),
            fields = listOf(
                ToolField.TextField("text", "Text", "Rare Tools", "Rare Tools")
            ),
            execute = { inputs ->
                val normal = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.,!?"
                val flipped = "ɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz∀qƆpƎℲפHIſʞ˥WNOԀQɹS┴∩ΛMX⅄Z0ƖᄅƐㄣϛ9ㄥ86˙'¡¿"
                val map = normal.zip(flipped).toMap()
                val out = ToolExec.str(inputs, "text").map { map[it] ?: it }.reversed().joinToString("")
                ToolResultOutput(headline = out, copyText = out)
            }
        ),
        // 16
        UtilityToolDef(
            id = "txt_lorem_ipsum",
            title = "Lorem Ipsum Placeholder Text",
            subtitle = "Generate clean paragraphs of classic Lorem Ipsum copy",
            category = ToolCategory.TEXT,
            keywords = listOf("lorem", "ipsum", "placeholder", "dummy", "paragraphs"),
            fields = listOf(
                ToolField.NumberField("paras", "Paragraphs (1–10)", "2", "2", allowDecimal = false)
            ),
            execute = { inputs ->
                val count = ToolExec.intVal(inputs, "paras", 2).coerceIn(1, 10)
                val pool = listOf(
                    "Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.",
                    "Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat.",
                    "Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur.",
                    "Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
                )
                val out = (0 until count).joinToString("\n\n") { i -> pool[i % pool.size] }
                ToolResultOutput(headline = "$count Paragraph(s) Ready", detailText = out, copyText = out)
            }
        ),
        // 17
        UtilityToolDef(
            id = "txt_markdown_strip",
            title = "Markdown to Plain Text",
            subtitle = "Strip headings, bold, links, and code backticks from Markdown",
            category = ToolCategory.TEXT,
            keywords = listOf("markdown", "strip", "plain", "clean"),
            fields = listOf(
                ToolField.TextField("md", "Markdown Input", "## Title\nUse **Rare Tools** at [example.com](https://example.com)!", "## Title\nUse **Rare Tools** at [example.com](https://example.com)!", false, 3)
            ),
            execute = { inputs ->
                val out = ToolExec.str(inputs, "md")
                    .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
                    .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")
                    .replace(Regex("[*_`~>]"), "")
                    .trim()
                ToolResultOutput(headline = "Plain Text", detailText = out, copyText = out)
            }
        ),
        // 18
        UtilityToolDef(
            id = "txt_extract_emails",
            title = "Extract Emails from Text",
            subtitle = "Pull every unique email address out of messy notes or logs",
            category = ToolCategory.TEXT,
            keywords = listOf("email", "extract", "regex", "parse", "contacts"),
            fields = listOf(
                ToolField.TextField("text", "Text Blob", "Reach support@raremind.com or sales@example.org today.", "Reach support@raremind.com or sales@example.org today.", false, 4)
            ),
            execute = { inputs ->
                val regex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
                val emails = regex.findAll(ToolExec.str(inputs, "text")).map { it.value }.distinct().toList()
                val out = emails.joinToString("\n")
                ToolResultOutput(
                    headline = "${emails.size} email(s) found",
                    detailText = if (out.isEmpty()) "No email addresses matched" else out,
                    copyText = out
                )
            }
        ),
        // 19
        UtilityToolDef(
            id = "txt_extract_urls",
            title = "Extract URLs & Links",
            subtitle = "Find and list all http/https links inside any text block",
            category = ToolCategory.TEXT,
            keywords = listOf("url", "links", "extract", "http", "https"),
            fields = listOf(
                ToolField.TextField("text", "Text", "Docs: https://developer.android.com and https://kotlinlang.org", "Docs: https://developer.android.com and https://kotlinlang.org", false, 4)
            ),
            execute = { inputs ->
                val regex = Regex("https?://[^\\s<>\"'\\)]+")
                val urls = regex.findAll(ToolExec.str(inputs, "text")).map { it.value }.distinct().toList()
                val out = urls.joinToString("\n")
                ToolResultOutput(
                    headline = "${urls.size} URL(s) found",
                    detailText = if (out.isEmpty()) "No URLs found" else out,
                    copyText = out
                )
            }
        ),
        // 20
        UtilityToolDef(
            id = "txt_extract_sum_numbers",
            title = "Extract Numbers & Auto-Sum",
            subtitle = "Pull every number out of an invoice/note and sum them up",
            category = ToolCategory.TEXT,
            keywords = listOf("extract", "numbers", "sum", "total", "receipt"),
            fields = listOf(
                ToolField.TextField("text", "Text with Numbers", "Coffee 4.50, Lunch 14.25, Taxi 11.25", "Coffee 4.50, Lunch 14.25, Taxi 11.25", false, 3)
            ),
            execute = { inputs ->
                val nums = Regex("-?\\d+(?:\\.\\d+)?")
                    .findAll(ToolExec.str(inputs, "text"))
                    .mapNotNull { it.value.toDoubleOrNull() }
                    .toList()
                if (nums.isEmpty()) return@UtilityToolDef ToolExec.err("No numbers found in text")
                val sum = nums.sum()
                ToolResultOutput(
                    headline = "Sum: ${ToolExec.fmt(sum)}",
                    metrics = listOf(
                        ToolResultMetric("Count", "${nums.size}"),
                        ToolResultMetric("Average", ToolExec.fmt(nums.average()))
                    ),
                    detailText = nums.joinToString(" + ") { ToolExec.fmt(it) }
                )
            }
        )
    )
}
