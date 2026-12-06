package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.text.Normalizer
import kotlin.math.ceil

object TextJellyTools {
    private fun tx(id: String, title: String, subtitle: String, kw: List<String>, fields: List<ToolField>, action: String = "Transform", exec: (Map<String, String>) -> ToolResultOutput) =
        UtilityToolDef(id, title, subtitle, ToolCategory.TEXT, kw, fields = fields, actionLabel = action, execute = exec)

    private fun simpleTransform(id: String, title: String, subtitle: String, kw: List<String>, defaultText: String, fn: (String) -> String) =
        tx(id, title, subtitle, kw, listOf(ToolField.TextField("s", "Text", defaultText, defaultText, false, 4)), "Apply") { m ->
            val out = fn(ToolExec.str(m, "s"))
            ToolResultOutput(out.lines().firstOrNull()?.take(40).orEmpty().ifBlank { "Done" }, detailText = out, copyText = out)
        }

    val all: List<UtilityToolDef> = listOf(
        // 1
        tx("txt_word_counter", "Word & Character Counter Pro", "Count words, characters, sentences, paragraphs & reading time", listOf("word", "character", "count", "reading"),
            listOf(ToolField.TextField("s", "Text", "Rare Tools gives you 548 fast local utilities in 12 clean categories.", "Rare Tools gives you 548 fast local utilities in 12 clean categories.", false, 4)), "Count") { m ->
            val raw = ToolExec.str(m, "s")
            val words = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
            val chars = raw.length
            val charsNoSpace = raw.count { !it.isWhitespace() }
            val sentences = raw.split(Regex("[.!?]+")).count { it.isNotBlank() }
            val lines = if (raw.isEmpty()) 0 else ToolExec.lines(raw).size
            val readSec = ceil((words / 200.0) * 60.0).toLong()
            ToolResultOutput(
                headline = "$words words · $chars chars",
                metrics = listOf(
                    ToolResultMetric("No Spaces", "$charsNoSpace"),
                    ToolResultMetric("Sentences", "$sentences"),
                    ToolResultMetric("Lines", "$lines"),
                    ToolResultMetric("Read Time", ToolExec.formatDurationSeconds(readSec))
                )
            )
        },
        // 2
        tx("txt_case_converter", "All-In-One Case Converter", "Convert to UPPER, lower, Title, Sentence, camel, snake & kebab", listOf("case", "uppercase", "lowercase", "camel", "snake"),
            listOf(
                ToolField.TextField("s", "Text", "rare tools fast utility", "rare tools fast utility", false, 2),
                ToolField.ChoiceField("c", "Case", listOf("Title Case", "UPPERCASE", "lowercase", "Sentence case", "camelCase", "PascalCase", "snake_case", "CONSTANT_CASE", "kebab-case", "dot.case"), 0)
            ), "Convert") { m ->
            val raw = ToolExec.str(m, "s")
            val words = raw.trim().split(Regex("[\\s_-]+")).filter { it.isNotEmpty() }
            val out = when (ToolExec.str(m, "c")) {
                "UPPERCASE" -> raw.uppercase()
                "lowercase" -> raw.lowercase()
                "Sentence case" -> raw.lowercase().replaceFirstChar { it.uppercase() }
                "camelCase" -> words.mapIndexed { i, w -> if (i == 0) w.lowercase() else w.lowercase().replaceFirstChar { it.uppercase() } }.joinToString("")
                "PascalCase" -> words.joinToString("") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
                "snake_case" -> words.joinToString("_") { it.lowercase() }
                "CONSTANT_CASE" -> words.joinToString("_") { it.uppercase() }
                "kebab-case" -> words.joinToString("-") { it.lowercase() }
                "dot.case" -> words.joinToString(".") { it.lowercase() }
                else -> words.joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
            }
            ToolResultOutput(out.take(40), detailText = out, copyText = out)
        },
        // 3..25 Quick Text Transforms
        simpleTransform("txt_remove_spaces", "Extra Whitespace Cleaner", "Collapse repeated spaces and trim blank lines", listOf("spaces", "whitespace", "clean"), "Too    many   spaces\n\n  here") { s ->
            ToolExec.lines(s).map { it.trim().replace(Regex("\\s+"), " ") }.filter { it.isNotEmpty() }.joinToString("\n")
        },
        simpleTransform("txt_remove_empty_lines", "Blank Line Remover", "Delete empty lines from pasted lists or code", listOf("blank", "lines", "clean"), "First\n\nSecond\n   \nThird") { s ->
            ToolExec.lines(s).filter { it.isNotBlank() }.joinToString("\n")
        },
        simpleTransform("txt_dedup_lines", "Duplicate Line Remover", "Keep only unique lines while preserving order", listOf("duplicate", "unique", "lines"), "apple\nbanana\napple\norange") { s ->
            ToolExec.lines(s).map { it.trimEnd() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")
        },
        simpleTransform("txt_sort_lines_az", "Sort Lines A → Z", "Sort lines alphabetically (case-insensitive)", listOf("sort", "alphabetical"), "Zebra\nApple\nMango\nBanana") { s ->
            ToolExec.lines(s).filter { it.isNotBlank() }.sortedWith(String.CASE_INSENSITIVE_ORDER).joinToString("\n")
        },
        simpleTransform("txt_sort_lines_za", "Sort Lines Z → A", "Sort lines in reverse alphabetical order", listOf("sort", "reverse"), "Apple\nMango\nZebra") { s ->
            ToolExec.lines(s).filter { it.isNotBlank() }.sortedWith(String.CASE_INSENSITIVE_ORDER.reversed()).joinToString("\n")
        },
        simpleTransform("txt_sort_by_length", "Sort Lines by Length", "Order lines from shortest to longest", listOf("sort", "length"), "medium line\nhi\nlongest line here") { s ->
            ToolExec.lines(s).filter { it.isNotBlank() }.sortedBy { it.length }.joinToString("\n")
        },
        simpleTransform("txt_shuffle_lines", "Randomize / Shuffle Lines", "Randomly shuffle lines or list items", listOf("shuffle", "random", "lines"), "Item 1\nItem 2\nItem 3\nItem 4") { s ->
            ToolExec.lines(s).filter { it.isNotBlank() }.shuffled().joinToString("\n")
        },
        simpleTransform("txt_reverse_lines", "Reverse Line Order", "Flip the line order from bottom to top", listOf("reverse", "lines"), "Line 1\nLine 2\nLine 3") { s ->
            ToolExec.lines(s).reversed().joinToString("\n")
        },
        simpleTransform("txt_reverse_chars", "Reverse Text Characters", "Mirror every character backwards", listOf("reverse", "mirror"), "Rare Tools") { it.reversed() },
        simpleTransform("txt_reverse_words", "Reverse Word Order", "Reverse sentence word by word", listOf("reverse", "words"), "Fast local tools") { s ->
            s.trim().split(Regex("\\s+")).reversed().joinToString(" ")
        },
        simpleTransform("txt_add_line_numbers", "Add Line Numbers", "Prefix every line with 1. 2. 3.", listOf("number", "lines"), "First task\nSecond task\nThird task") { s ->
            ToolExec.lines(s).mapIndexed { i, line -> "${i + 1}. $line" }.joinToString("\n")
        },
        simpleTransform("txt_smart_quotes", "Smart Quotes to Straight Quotes", "Convert curly typography quotes to ASCII quotes", listOf("quotes", "curly", "clean"), "“Hello” — it’s ‘clean’…") { s ->
            s.replace('“', '"').replace('”', '"').replace('‘', '\'').replace('’', '\'').replace("—", "--").replace("…", "...")
        },
        simpleTransform("txt_remove_accents", "Diacritics / Accent Remover", "Strip accents (é -> e, ü -> u, ñ -> n)", listOf("accents", "unicode", "normalize"), "Café Crème Brûlée & Jalapeño") { s ->
            Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        },
        simpleTransform("txt_remove_punct", "Punctuation Stripper", "Remove punctuation keeping letters, digits & spaces", listOf("punctuation", "clean"), "Hello, World! #2026?") { s ->
            s.replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
        },
        simpleTransform("txt_extract_emails", "Email Address Extractor", "Extract all unique emails from messy text", listOf("email", "extract"), "Contact support@raremind.com or admin@example.org") { s ->
            Regex("[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").findAll(s).map { it.value }.distinct().joinToString("\n").ifBlank { "No emails found" }
        },
        simpleTransform("txt_extract_urls", "URL & Link Extractor", "Pull all http/https links from pasted text", listOf("url", "links", "extract"), "Check https://example.com and http://raretools.dev/docs") { s ->
            Regex("https?://[^\\s)\"'>]+").findAll(s).map { it.value }.distinct().joinToString("\n").ifBlank { "No URLs found" }
        },
        simpleTransform("txt_extract_phones", "Phone Number Extractor", "Find phone numbers inside notes or emails", listOf("phone", "extract"), "Call +1 (555) 234-5678 or 0300-1234567") { s ->
            Regex("\\+?\\d[\\d\\s()-]{6,}\\d").findAll(s).map { it.value.trim() }.distinct().joinToString("\n").ifBlank { "No phone numbers found" }
        },
        simpleTransform("txt_extract_hashtags", "Hashtag & Mention Extractor", "Extract #hashtags and @mentions cleanly", listOf("hashtag", "mention"), "Loving #RareTools with @creator #AndroidDev") { s ->
            Regex("[#@][A-Za-z0-9_]+").findAll(s).map { it.value }.distinct().joinToString("\n").ifBlank { "None found" }
        },
        simpleTransform("txt_lines_to_csv", "Lines to Comma-Separated List", "Join newline items into comma-separated string", listOf("csv", "join", "lines"), "React\nKotlin\nCompose") { s ->
            ToolExec.lines(s).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
        },
        simpleTransform("txt_csv_to_lines", "Comma List to Separate Lines", "Split comma-separated values onto separate lines", listOf("split", "lines"), "One, Two, Three, Four") { s ->
            s.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        },
        simpleTransform("txt_strip_emojis", "Emoji Stripper", "Remove emojis from captions or datasets", listOf("emoji", "strip", "clean"), "Fast 🚀 Clean ✨ Tools 🔥") { s ->
            s.replace(Regex("[\\p{So}\\p{Cn}]+"), "").replace(Regex("\\s+"), " ").trim()
        },
        simpleTransform("txt_alternating_case", "aLtErNaTiNg cAsE Generator", "Convert text into alternating uppercase/lowercase", listOf("alternating", "case", "meme"), "Rare Tools") { s ->
            var idx = 0
            s.map { ch -> if (ch.isLetter()) (if (idx++ % 2 == 0) ch.lowercaseChar() else ch.uppercaseChar()) else ch }.joinToString("")
        },
        simpleTransform("txt_markdown_bold", "Bullet List to Markdown Checklist", "Turn plain lines into - [ ] Markdown task checkboxes", listOf("markdown", "checklist", "todo"), "Buy milk\nSend invoice\nReview build") { s ->
            ToolExec.lines(s).filter { it.isNotBlank() }.joinToString("\n") { "- [ ] ${it.trim().removePrefix("- ")}" }
        },

        // 26..58 Advanced Text, Unicode Fonts, Diff, Generators, Redactors (33 tools -> total 58)
        tx("txt_prefix_suffix", "Add Prefix & Suffix to Lines", "Wrap every line with custom prefix and suffix", listOf("prefix", "suffix", "wrap"),
            listOf(ToolField.TextField("s", "Lines", "alpha\nbeta\ngamma", "alpha\nbeta\ngamma", false, 3), ToolField.TextField("pre", "Prefix", "• ", "• "), ToolField.TextField("suf", "Suffix", ";", ";")), "Apply") { m ->
            val pre = ToolExec.str(m, "pre")
            val suf = ToolExec.str(m, "suf")
            val out = ToolExec.lines(ToolExec.str(m, "s")).filter { it.isNotBlank() }.joinToString("\n") { "$pre$it$suf" }
            ToolResultOutput("Wrapped Lines", detailText = out, copyText = out)
        },
        tx("txt_find_replace", "Plain Text Find & Replace", "Replace exact substrings across large text", listOf("find", "replace"),
            listOf(ToolField.TextField("s", "Text", "old app is old", "old app is old", false, 2), ToolField.TextField("f", "Find", "old", "old"), ToolField.TextField("r", "Replace", "new", "new")), "Replace All") { m ->
            val f = ToolExec.str(m, "f")
            if (f.isEmpty()) return@tx ToolExec.err("Enter text to find")
            val src = ToolExec.str(m, "s")
            val count = Regex(Regex.escape(f)).findAll(src).count()
            val out = src.replace(f, ToolExec.str(m, "r"))
            ToolResultOutput("$count replacement(s)", detailText = out, copyText = out)
        },
        tx("txt_word_freq", "Word Frequency Analyzer", "Find the most repeated words in any article or essay", listOf("frequency", "keywords", "seo"),
            listOf(ToolField.TextField("s", "Text", "fast tools make fast workflows and clean tools save time", "fast tools make fast workflows and clean tools save time", false, 3)), "Analyze") { m ->
            val words = Regex("[A-Za-z0-9']+").findAll(ToolExec.str(m, "s").lowercase()).map { it.value }.toList()
            val top = words.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(12)
            val d = top.joinToString("\n") { "${it.key}: ${it.value}" }
            ToolResultOutput("${words.size} words · ${words.distinct().size} unique", detailText = d, copyText = d)
        },
        tx("txt_char_freq", "Character Frequency Counter", "Count occurrences of every letter & symbol", listOf("character", "frequency"),
            listOf(ToolField.TextField("s", "Text", "banana", "banana")), "Analyze") { m ->
            val counts = ToolExec.str(m, "s").filter { !it.isWhitespace() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
            val d = counts.take(15).joinToString("\n") { "'${it.key}' -> ${it.value}" }
            ToolResultOutput("${counts.size} distinct chars", detailText = d)
        },
        tx("txt_fancy_unicode", "Fancy Unicode Font Styler", "Convert normal text into Bold, Script, Monospace & Wide styles", listOf("fancy", "font", "unicode", "bio"),
            listOf(ToolField.TextField("s", "Text", "Rare Tools", "Rare Tools")), "Style") { m ->
            val raw = ToolExec.str(m, "s")
            val bold = mapAscii(raw, 0x1D400, 0x1D41A)
            val mono = mapAscii(raw, 0x1D670, 0x1D68A)
            val wide = raw.map { if (it in '!'..'~') (it.code + 0xFEE0).toChar() else it }.joinToString("")
            val d = "Bold:\n$bold\n\nMonospace:\n$mono\n\nVaporwave:\n$wide"
            ToolResultOutput(bold, detailText = d, copyText = bold)
        },
        tx("txt_zalgo_glitch", "Zalgo Glitch Text Generator", "Add creepy combining diacritics for stylized headlines", listOf("zalgo", "glitch", "unicode"),
            listOf(ToolField.TextField("s", "Text", "RARE", "RARE")), "Glitch") { m ->
            val marks = listOf('\u0300', '\u0301', '\u0302', '\u0303', '\u0308', '\u0323', '\u0327')
            val out = ToolExec.str(m, "s").map { ch -> if (ch.isLetter()) "$ch${marks.random()}${marks.random()}" else "$ch" }.joinToString("")
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_upside_down", "Upside-Down Text Flipper", "Flip English characters 180 degrees upside down", listOf("upside down", "flip"),
            listOf(ToolField.TextField("s", "Text", "Rare Tools", "Rare Tools")), "Flip") { m ->
            val map = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".zip("ɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz∀qƆpƎℲפHIſʞ˥WNOԀQɹS┴∩ΛMX⅄Z").toMap()
            val out = ToolExec.str(m, "s").reversed().map { map[it] ?: it }.joinToString("")
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_morse_code", "Morse Code Translator", "Convert text to Morse dots/dashes or decode back", listOf("morse", "code"),
            listOf(ToolField.TextField("s", "Input", "SOS RARE", "SOS RARE"), ToolField.ChoiceField("m", "Mode", listOf("Text -> Morse", "Morse -> Text"), 0)), "Translate") { m ->
            val table = mapOf(
                'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.", 'G' to "--.",
                'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.",
                'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-", 'U' to "..-",
                'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--", 'Z' to "--..",
                '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-", '5' to ".....",
                '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----."
            )
            val s = ToolExec.str(m, "s")
            val out = if (ToolExec.str(m, "m").startsWith("Morse")) {
                val rev = table.entries.associate { (k, v) -> v to k }
                s.trim().split(" / ").joinToString(" ") { w -> w.trim().split(" ").mapNotNull { rev[it] }.joinToString("") }
            } else {
                s.uppercase().trim().split(Regex("\\s+")).joinToString(" / ") { w -> w.mapNotNull { table[it] }.joinToString(" ") }
            }
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_binary_ascii", "Text ↔ Binary (0101) Converter", "Encode plain text to 8-bit binary or decode binary", listOf("binary", "0101", "text"),
            listOf(ToolField.TextField("s", "Input", "Hi", "Hi"), ToolField.ChoiceField("m", "Mode", listOf("Text -> Binary", "Binary -> Text"), 0)), "Convert") { m ->
            val s = ToolExec.str(m, "s")
            val out = if (ToolExec.str(m, "m").startsWith("Binary")) {
                s.trim().split(Regex("\\s+")).mapNotNull { b -> b.toIntOrNull(2)?.toChar() }.joinToString("")
            } else {
                s.toByteArray(Charsets.UTF_8).joinToString(" ") { "%8s".format(Integer.toBinaryString(it.toInt() and 0xFF)).replace(' ', '0') }
            }
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_nato_phonetic", "NATO Phonetic Alphabet Speller", "Spell codes & IDs aloud using Alfa Bravo Charlie", listOf("nato", "phonetic", "spell"),
            listOf(ToolField.TextField("s", "Code / Word", "RARE-42", "RARE-42")), "Spell") { m ->
            val nato = mapOf('A' to "Alfa", 'B' to "Bravo", 'C' to "Charlie", 'D' to "Delta", 'E' to "Echo", 'F' to "Foxtrot", 'G' to "Golf", 'H' to "Hotel", 'I' to "India", 'J' to "Juliett", 'K' to "Kilo", 'L' to "Lima", 'M' to "Mike", 'N' to "November", 'O' to "Oscar", 'P' to "Papa", 'Q' to "Quebec", 'R' to "Romeo", 'S' to "Sierra", 'T' to "Tango", 'U' to "Uniform", 'V' to "Victor", 'W' to "Whiskey", 'X' to "X-ray", 'Y' to "Yankee", 'Z' to "Zulu")
            val out = ToolExec.str(m, "s").uppercase().map { nato[it] ?: it.toString() }.joinToString(" ")
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_lorem_ipsum", "Lorem Ipsum Placeholder Generator", "Generate clean dummy paragraphs for layouts", listOf("lorem", "placeholder", "dummy"),
            listOf(ToolField.NumberField("p", "Paragraphs (1-10)", "2", "2", false)), "Generate") { m ->
            val n = ToolExec.intVal(m, "p", 2).coerceIn(1, 10)
            val base = "Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat."
            val out = List(n) { base }.joinToString("\n\n")
            ToolResultOutput("$n paragraph(s)", detailText = out, copyText = out)
        },
        tx("txt_readability", "Flesch Readability & Grade Checker", "Estimate reading ease score and school grade level", listOf("readability", "flesch", "grade"),
            listOf(ToolField.TextField("s", "Essay / Paragraph", "Clear writing uses short sentences and simple everyday words that readers grasp right away.", "Clear writing uses short sentences and simple everyday words that readers grasp right away.", false, 3)), "Score") { m ->
            val raw = ToolExec.str(m, "s")
            val words = Regex("[A-Za-z]+").findAll(raw).map { it.value }.toList()
            val sentences = raw.split(Regex("[.!?]+")).count { it.isNotBlank() }.coerceAtLeast(1)
            val wCount = words.size.coerceAtLeast(1)
            val syllables = words.sumOf { countSyllables(it) }.coerceAtLeast(1)
            val score = 206.835 - 1.015 * (wCount.toDouble() / sentences) - 84.6 * (syllables.toDouble() / wCount)
            val label = when { score >= 70 -> "Easy"; score >= 50 -> "Standard"; else -> "Complex" }
            ToolResultOutput("${ToolExec.fmt(score, 1)} ($label)", metrics = listOf(ToolResultMetric("Words", "$wCount"), ToolResultMetric("Syllables", "$syllables")))
        },
        tx("txt_speech_timer", "Speech & Script Duration Estimator", "Calculate speaking minutes at slow, medium, or fast pace", listOf("speech", "script", "wpm", "duration"),
            listOf(ToolField.TextField("s", "Script", "Welcome back! Today we explore 548 fast local utilities designed for everyday productivity.", "Welcome back! Today we explore 548 fast local utilities designed for everyday productivity.", false, 3), ToolField.ChoiceField("p", "Pace", listOf("Slow (110 WPM)", "Normal (140 WPM)", "Fast (170 WPM)"), 1)), "Estimate") { m ->
            val words = ToolExec.str(m, "s").trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
            val wpm = when { "110" in ToolExec.str(m, "p") -> 110.0; "170" in ToolExec.str(m, "p") -> 170.0; else -> 140.0 }
            val sec = ((words / wpm) * 60.0).toLong()
            ToolResultOutput(ToolExec.formatDurationSeconds(sec), metrics = listOf(ToolResultMetric("Words", "$words"), ToolResultMetric("Rate", "${wpm.toInt()} WPM")))
        },
        tx("txt_palindrome_check", "Palindrome & Symmetrical Checker", "Check whether phrase reads identically forwards and backwards", listOf("palindrome", "check"),
            listOf(ToolField.TextField("s", "Phrase", "A man, a plan, a canal: Panama!", "A man, a plan, a canal: Panama!")), "Check") { m ->
            val clean = ToolExec.str(m, "s").lowercase().filter { it.isLetterOrDigit() }
            val isPal = clean.isNotEmpty() && clean == clean.reversed()
            ToolResultOutput(if (isPal) "Yes — Palindrome!" else "Not a Palindrome")
        },
        tx("txt_anagram_check", "Anagram & Word Comparison Checker", "Test if two words or phrases use the exact same letters", listOf("anagram", "letters"),
            listOf(ToolField.TextField("a", "Word A", "listen", "listen"), ToolField.TextField("b", "Word B", "silent", "silent")), "Check") { m ->
            val ca = ToolExec.str(m, "a").lowercase().filter { it.isLetterOrDigit() }.toCharArray().sorted()
            val cb = ToolExec.str(m, "b").lowercase().filter { it.isLetterOrDigit() }.toCharArray().sorted()
            ToolResultOutput(if (ca.isNotEmpty() && ca == cb) "Exact Anagram!" else "Not an Anagram")
        },
        tx("txt_text_repeater", "Text & Line Repeater", "Repeat any phrase N times with custom separator", listOf("repeat", "multiplier"),
            listOf(ToolField.TextField("s", "Text", "Rare Tools", "Rare Tools"), ToolField.NumberField("n", "Count", "5", "5", false), ToolField.ChoiceField("sep", "Separator", listOf("New Line", "Space", "Comma"), 0)), "Repeat") { m ->
            val s = ToolExec.str(m, "s")
            val n = ToolExec.intVal(m, "n", 5).coerceIn(1, 200)
            val sep = when (ToolExec.str(m, "sep")) { "Space" -> " "; "Comma" -> ", "; else -> "\n" }
            val out = List(n) { s }.joinToString(sep)
            ToolResultOutput("Repeated $n times", detailText = out, copyText = out)
        },
        tx("txt_truncate_chars", "Smart Text Truncator", "Trim long captions to exact max characters + ellipsis", listOf("truncate", "limit", "ellipsis"),
            listOf(ToolField.TextField("s", "Text", "This long sentence will be cleanly truncated at a word boundary.", "This long sentence will be cleanly truncated at a word boundary.", false, 2), ToolField.NumberField("max", "Max Length", "40", "40", false)), "Trim") { m ->
            val s = ToolExec.str(m, "s").trim()
            val max = ToolExec.intVal(m, "max", 40).coerceAtLeast(4)
            val out = if (s.length <= max) s else s.take(max - 1).trimEnd() + "…"
            ToolResultOutput("${out.length} chars", detailText = out, copyText = out)
        },
        tx("txt_number_to_words", "Number to English Words", "Spell integers (up to 999,999,999) into English words", listOf("number", "words", "check", "spell"),
            listOf(ToolField.NumberField("n", "Integer", "2026", "2026", false)), "Spell") { m ->
            val n = ToolExec.str(m, "n").trim().toLongOrNull() ?: return@tx ToolExec.err("Enter an integer")
            val out = numberToWords(n)
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_column_align", "Pad & Fixed-Width Formatter", "Pad lines left or right to fixed column width", listOf("pad", "align", "columns"),
            listOf(ToolField.TextField("s", "Items", "42\n7\n1200", "42\n7\n1200", false, 3), ToolField.NumberField("w", "Width", "6", "6", false), ToolField.TextField("ch", "Pad Char", "0", "0")), "Pad") { m ->
            val w = ToolExec.intVal(m, "w", 6).coerceIn(1, 40)
            val ch = ToolExec.str(m, "ch", "0").firstOrNull() ?: '0'
            val out = ToolExec.lines(ToolExec.str(m, "s")).joinToString("\n") { it.trim().padStart(w, ch) }
            ToolResultOutput("Padded to $w chars", detailText = out, copyText = out)
        },
        tx("txt_markdown_to_plain", "Markdown to Clean Plain Text", "Strip #, **, __, `, and []() links from Markdown", listOf("markdown", "plain", "strip"),
            listOf(ToolField.TextField("md", "Markdown", "## Hello **World**\nVisit [Rare](https://example.com) today.", "## Hello **World**\nVisit [Rare](https://example.com) today.", false, 3)), "Clean") { m ->
            val out = ToolExec.str(m, "md")
                .replace(Regex("(?m)^#{1,6}\\s+"), "")
                .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
                .replace("**", "").replace("__", "").replace("`", "")
            ToolResultOutput("Plain Text", detailText = out, copyText = out)
        },
        tx("txt_markdown_to_html", "Markdown to HTML Converter", "Convert headings, bold, italics, code & lists to HTML", listOf("markdown", "html"),
            listOf(ToolField.TextField("md", "Markdown", "# Rare Tools\nFast **local** utilities.\n- 548 tools", "# Rare Tools\nFast **local** utilities.\n- 548 tools", false, 4)), "Convert") { m ->
            val html = ToolExec.lines(ToolExec.str(m, "md")).joinToString("\n") { raw ->
                var l = raw.trim()
                l = l.replace(Regex("\\*\\*(.+?)\\*\\*"), "<strong>$1</strong>")
                    .replace(Regex("\\*(.+?)\\*"), "<em>$1</em>")
                    .replace(Regex("`(.+?)`"), "<code>$1</code>")
                when {
                    l.startsWith("### ") -> "<h3>${l.drop(4)}</h3>"
                    l.startsWith("## ") -> "<h2>${l.drop(3)}</h2>"
                    l.startsWith("# ") -> "<h1>${l.drop(2)}</h1>"
                    l.startsWith("- ") -> "<li>${l.drop(2)}</li>"
                    l.isBlank() -> ""
                    else -> "<p>$l</p>"
                }
            }
            ToolResultOutput("HTML Ready", detailText = html, copyText = html)
        },
        tx("txt_latex_math_escape", "LaTeX Special Character Escaper", "Escape %, $, #, _, {, } for LaTeX documents", listOf("latex", "tex", "escape"),
            listOf(ToolField.TextField("s", "Text", "Save 50% on #1_plan & $20!", "Save 50% on #1_plan & $20!")), "Escape") { m ->
            val out = ToolExec.str(m, "s")
                .replace("\\", "\\textbackslash ")
                .replace("&", "\\&").replace("%", "\\%").replace("$", "\\$")
                .replace("#", "\\#").replace("_", "\\_").replace("{", "\\{").replace("}", "\\}")
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_initials_gen", "Full Name to Initials Extractor", "Extract clean initials (e.g. Muhammad Ali -> MA)", listOf("initials", "name"),
            listOf(ToolField.TextField("n", "Full Name", "Muhammad Ali Khan", "Muhammad Ali Khan")), "Extract") { m ->
            val ini = ToolExec.str(m, "n").trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.map { it.first().uppercaseChar() }.joinToString("")
            ToolResultOutput(ini, copyText = ini)
        },
        tx("txt_acronym_gen", "Phrase to Acronym Builder", "Turn multi-word project titles into crisp acronyms", listOf("acronym", "title"),
            listOf(ToolField.TextField("n", "Phrase", "Fast Local Utility Engine", "Fast Local Utility Engine")), "Build") { m ->
            val acr = ToolExec.str(m, "n").trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString("") { it.first().uppercase() }
            ToolResultOutput(acr, copyText = acr)
        },
        tx("txt_vowel_consonant", "Vowels & Consonants Counter", "Count vowels, consonants, digits & symbols", listOf("vowels", "consonants"),
            listOf(ToolField.TextField("s", "Text", "Rare Tools 2026!", "Rare Tools 2026!")), "Count") { m ->
            val s = ToolExec.str(m, "s")
            val v = s.count { it.lowercaseChar() in "aeiou" }
            val c = s.count { it.isLetter() && it.lowercaseChar() !in "aeiou" }
            val d = s.count { it.isDigit() }
            ToolResultOutput("$v vowels · $c consonants", metrics = listOf(ToolResultMetric("Digits", "$d")))
        },
        tx("txt_split_chunks", "Fixed-Length Text Splitter", "Split long text into N-character chunks (SMS / Tweets)", listOf("split", "chunks", "sms"),
            listOf(ToolField.TextField("s", "Long Text", "Split any long paragraph cleanly into exact character chunks for SMS or threads.", "Split any long paragraph cleanly into exact character chunks for SMS or threads.", false, 3), ToolField.NumberField("len", "Chunk Size", "30", "30", false)), "Split") { m ->
            val len = ToolExec.intVal(m, "len", 30).coerceIn(5, 500)
            val chunks = ToolExec.str(m, "s").chunked(len)
            val out = chunks.mapIndexed { i, c -> "[${i + 1}/${chunks.size}] $c" }.joinToString("\n\n")
            ToolResultOutput("${chunks.size} chunk(s)", detailText = out, copyText = out)
        },
        tx("txt_rot_cipher", "ROT13 Text Transformer", "Apply reversible ROT13 letter shift to text", listOf("rot13", "cipher"),
            listOf(ToolField.TextField("s", "Text", "Hello Rare Tools", "Hello Rare Tools")), "ROT13") { m ->
            val out = ToolExec.str(m, "s").map { ch ->
                when (ch) {
                    in 'a'..'z' -> ('a'.code + (ch.code - 'a'.code + 13) % 26).toChar()
                    in 'A'..'Z' -> ('A'.code + (ch.code - 'A'.code + 13) % 26).toChar()
                    else -> ch
                }
            }.joinToString("")
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_strip_numbers", "Remove All Digits from Text", "Strip numbers 0-9 leaving clean words", listOf("digits", "strip"),
            listOf(ToolField.TextField("s", "Text", "Item123 Apple456 Banana789", "Item123 Apple456 Banana789")), "Clean") { m ->
            val out = ToolExec.str(m, "s").replace(Regex("\\d+"), "").replace(Regex("\\s+"), " ").trim()
            ToolResultOutput(out, copyText = out)
        },
        tx("txt_keep_numbers", "Extract Only Numbers from Text", "Pull all numeric values (including decimals) from text", listOf("numbers", "extract"),
            listOf(ToolField.TextField("s", "Text", "Invoice #45: $12.50 + $7.50 = $20.00", "Invoice #45: $12.50 + $7.50 = $20.00")), "Extract") { m ->
            val nums = Regex("-?\\d+(?:\\.\\d+)?").findAll(ToolExec.str(m, "s")).map { it.value }.toList()
            ToolResultOutput("${nums.size} numbers", detailText = nums.joinToString("\n"), copyText = nums.joinToString(", "))
        },
        tx("txt_line_diff_filter", "List A Minus List B (Set Diff)", "Find items present in List A that are missing from List B", listOf("list", "diff", "set"),
            listOf(ToolField.TextField("a", "List A", "apple\nbanana\ncherry", "apple\nbanana\ncherry", false, 3), ToolField.TextField("b", "List B", "banana", "banana", false, 2)), "Subtract") { m ->
            val bSet = ToolExec.lines(ToolExec.str(m, "b")).map { it.trim() }.toSet()
            val diff = ToolExec.lines(ToolExec.str(m, "a")).map { it.trim() }.filter { it.isNotEmpty() && it !in bSet }
            ToolResultOutput("${diff.size} remaining", detailText = diff.joinToString("\n"), copyText = diff.joinToString("\n"))
        },
        tx("txt_list_intersect", "Common Items in Two Lists", "Find exact intersection between List A and List B", listOf("list", "intersection", "common"),
            listOf(ToolField.TextField("a", "List A", "red\nblue\ngreen", "red\nblue\ngreen", false, 3), ToolField.TextField("b", "List B", "blue\nyellow\ngreen", "blue\nyellow\ngreen", false, 3)), "Find Common") { m ->
            val bSet = ToolExec.lines(ToolExec.str(m, "b")).map { it.trim() }.toSet()
            val common = ToolExec.lines(ToolExec.str(m, "a")).map { it.trim() }.filter { it.isNotEmpty() && it in bSet }.distinct()
            ToolResultOutput("${common.size} common", detailText = common.joinToString("\n"), copyText = common.joinToString("\n"))
        },
        tx("txt_invisible_char_chk", "Zero-Width & Hidden Char Detector", "Detect hidden ZWSP/NBSP characters pasted from web", listOf("invisible", "zwsp", "clean"),
            listOf(ToolField.TextField("s", "Text", "Clean\u200BText", "Clean\u200BText")), "Inspect & Clean") { m ->
            val raw = ToolExec.str(m, "s")
            val hidden = raw.count { it in listOf('\u200B', '\u200C', '\u200D', '\uFEFF', '\u00A0') }
            val cleaned = raw.replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "").replace('\u00A0', ' ')
            ToolResultOutput("$hidden hidden char(s) removed", detailText = cleaned, copyText = cleaned)
        },
        tx("txt_wrap_80", "Word-Wrap Text to N Columns", "Hard-wrap paragraphs to 80 chars for plain-text emails/docs", listOf("wrap", "80col", "email"),
            listOf(ToolField.TextField("s", "Paragraph", "Wrap long lines cleanly at word boundaries so plain text emails and code comments stay easy to read.", "Wrap long lines cleanly at word boundaries so plain text emails and code comments stay easy to read.", false, 3), ToolField.NumberField("w", "Max Columns", "40", "40", false)), "Wrap") { m ->
            val w = ToolExec.intVal(m, "w", 40).coerceIn(10, 200)
            val out = wordWrap(ToolExec.str(m, "s"), w)
            ToolResultOutput("Wrapped to $w cols", detailText = out, copyText = out)
        }
    )

    private fun mapAscii(s: String, upperStart: Int, lowerStart: Int): String = s.map { ch ->
        when (ch) {
            in 'A'..'Z' -> String(Character.toChars(upperStart + (ch - 'A')))
            in 'a'..'z' -> String(Character.toChars(lowerStart + (ch - 'a')))
            else -> ch.toString()
        }
    }.joinToString("")

    private fun countSyllables(word: String): Int {
        var count = 0
        var prevVowel = false
        for (ch in word.lowercase()) {
            val isV = ch in "aeiouy"
            if (isV && !prevVowel) count++
            prevVowel = isV
        }
        if (word.endsWith("e") && count > 1) count--
        return count.coerceAtLeast(1)
    }

    private fun wordWrap(text: String, maxCol: Int): String {
        val out = mutableListOf<String>()
        var line = StringBuilder()
        text.trim().split(Regex("\\s+")).forEach { w ->
            if (line.isEmpty()) line.append(w)
            else if (line.length + 1 + w.length <= maxCol) line.append(" ").append(w)
            else {
                out.add(line.toString())
                line = StringBuilder(w)
            }
        }
        if (line.isNotEmpty()) out.add(line.toString())
        return out.joinToString("\n")
    }

    private fun numberToWords(n: Long): String {
        if (n == 0L) return "zero"
        if (n < 0L) return "minus ${numberToWords(-n)}"
        val ones = arrayOf("", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen")
        val tens = arrayOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
        fun belowThousand(v: Int): String = when {
            v < 20 -> ones[v]
            v < 100 -> tens[v / 10] + if (v % 10 != 0) "-${ones[v % 10]}" else ""
            else -> "${ones[v / 100]} hundred" + if (v % 100 != 0) " ${belowThousand(v % 100)}" else ""
        }
        var num = n
        val parts = mutableListOf<String>()
        val scales = listOf(1_000_000_000L to "billion", 1_000_000L to "million", 1_000L to "thousand", 1L to "")
        for ((div, name) in scales) {
            if (num >= div) {
                val chunk = (num / div).toInt()
                num %= div
                parts.add(if (name.isEmpty()) belowThousand(chunk) else "${belowThousand(chunk)} $name")
            }
        }
        return parts.joinToString(" ")
    }
}
