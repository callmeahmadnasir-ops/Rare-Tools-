package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.sqrt

object StudentTools {
    val all: List<UtilityToolDef> = listOf(
        // 1
        UtilityToolDef(
            id = "stu_gpa_calc",
            title = "Semester GPA Calculator",
            subtitle = "Calculate weighted GPA from grade points and credits",
            category = ToolCategory.STUDENTS,
            keywords = listOf("gpa", "grade", "college", "semester", "credits"),
            fields = listOf(
                ToolField.TextField(
                    key = "entries",
                    label = "Courses (gradePoint:credits per line)",
                    hint = "4.0:3\n3.7:4\n3.3:3",
                    defaultValue = "4.0:3\n3.7:4\n3.3:3",
                    singleLine = false,
                    minLines = 3
                )
            ),
            execute = { inputs ->
                val pairs = ToolExec.lines(ToolExec.str(inputs, "entries"))
                    .mapNotNull { line ->
                        val parts = line.split(":", ",", " ").filter { it.isNotBlank() }
                        if (parts.size >= 2) {
                            val gp = parts[0].toDoubleOrNull()
                            val cr = parts[1].toDoubleOrNull()
                            if (gp != null && cr != null && cr > 0) gp to cr else null
                        } else null
                    }
                if (pairs.isEmpty()) return@UtilityToolDef ToolExec.err("Enter lines like 3.7:3 (gradePoint:credits)")
                val totalCredits = pairs.sumOf { it.second }
                val gpa = pairs.sumOf { it.first * it.second } / totalCredits
                ToolResultOutput(
                    headline = "GPA: ${ToolExec.fmt(gpa)}",
                    metrics = listOf(
                        ToolResultMetric("Courses", "${pairs.size}"),
                        ToolResultMetric("Total Credits", ToolExec.fmt(totalCredits))
                    )
                )
            }
        ),
        // 2
        UtilityToolDef(
            id = "stu_cgpa_percent",
            title = "CGPA to Percentage",
            subtitle = "Convert CGPA on 4.0 or 10.0 scale to percentage",
            category = ToolCategory.STUDENTS,
            keywords = listOf("cgpa", "percentage", "scale", "marks"),
            fields = listOf(
                ToolField.NumberField("cgpa", "CGPA", "3.6", "3.6"),
                ToolField.ChoiceField("scale", "Scale", listOf("4.0 Scale", "10.0 Scale (×9.5)", "10.0 Scale (×10)"), 0)
            ),
            execute = { inputs ->
                val cgpa = ToolExec.num(inputs, "cgpa", 3.6)
                val scale = ToolExec.str(inputs, "scale", "4.0 Scale")
                val pct = when (scale) {
                    "10.0 Scale (×9.5)" -> cgpa * 9.5
                    "10.0 Scale (×10)" -> cgpa * 10.0
                    else -> (cgpa / 4.0) * 100.0
                }
                ToolResultOutput(
                    headline = "${ToolExec.fmt(pct)}%",
                    metrics = listOf(
                        ToolResultMetric("CGPA", ToolExec.fmt(cgpa)),
                        ToolResultMetric("Scale", scale)
                    )
                )
            }
        ),
        // 3
        UtilityToolDef(
            id = "stu_final_grade_needed",
            title = "Final Exam Score Needed",
            subtitle = "Find the final exam score required to hit your target grade",
            category = ToolCategory.STUDENTS,
            keywords = listOf("final", "exam", "target", "grade", "needed"),
            fields = listOf(
                ToolField.NumberField("current", "Current Grade (%)", "82", "82"),
                ToolField.NumberField("target", "Target Overall Grade (%)", "90", "90"),
                ToolField.NumberField("weight", "Final Exam Weight (%)", "30", "30")
            ),
            execute = { inputs ->
                val cur = ToolExec.num(inputs, "current", 82.0)
                val target = ToolExec.num(inputs, "target", 90.0)
                val w = ToolExec.num(inputs, "weight", 30.0) / 100.0
                if (w <= 0.0 || w > 1.0) return@UtilityToolDef ToolExec.err("Weight must be between 1% and 100%")
                val needed = (target - cur * (1.0 - w)) / w
                val note = when {
                    needed > 100.0 -> "Above 100% — extra credit needed"
                    needed <= 0.0 -> "Already achieved!"
                    else -> "Achievable"
                }
                ToolResultOutput(
                    headline = "Need ${ToolExec.fmt(needed)}%",
                    metrics = listOf(
                        ToolResultMetric("Status", note),
                        ToolResultMetric("Current Weight", "${ToolExec.fmt((1 - w) * 100)}%")
                    )
                )
            }
        ),
        // 4
        UtilityToolDef(
            id = "stu_weighted_grade",
            title = "Weighted Grade Calculator",
            subtitle = "Compute overall course score from scores and weights",
            category = ToolCategory.STUDENTS,
            keywords = listOf("weighted", "assignment", "midterm", "course"),
            fields = listOf(
                ToolField.TextField(
                    key = "items",
                    label = "Items (score:weight% per line)",
                    hint = "88:25\n92:35\n80:40",
                    defaultValue = "88:25\n92:35\n80:40",
                    singleLine = false,
                    minLines = 3
                )
            ),
            execute = { inputs ->
                val rows = ToolExec.lines(ToolExec.str(inputs, "items")).mapNotNull { line ->
                    val p = line.split(":", ",", " ").filter { it.isNotBlank() }
                    if (p.size >= 2) {
                        val s = p[0].toDoubleOrNull()
                        val w = p[1].toDoubleOrNull()
                        if (s != null && w != null && w > 0) s to w else null
                    } else null
                }
                if (rows.isEmpty()) return@UtilityToolDef ToolExec.err("Enter lines as score:weight")
                val totalW = rows.sumOf { it.second }
                val weighted = rows.sumOf { it.first * it.second } / totalW
                ToolResultOutput(
                    headline = "${ToolExec.fmt(weighted)}%",
                    metrics = listOf(
                        ToolResultMetric("Total Weight", "${ToolExec.fmt(totalW)}%"),
                        ToolResultMetric("Entries", "${rows.size}")
                    )
                )
            }
        ),
        // 5
        UtilityToolDef(
            id = "stu_reading_time",
            title = "Study Reading Time",
            subtitle = "Estimate time to read chapters or academic papers",
            category = ToolCategory.STUDENTS,
            keywords = listOf("reading", "pages", "words", "study", "time"),
            fields = listOf(
                ToolField.NumberField("words", "Word Count (or Pages × 300)", "3000", "3000"),
                ToolField.ChoiceField("pace", "Reading Pace", listOf("Deep Study (130 wpm)", "Normal (200 wpm)", "Skim (320 wpm)"), 1)
            ),
            execute = { inputs ->
                val words = ToolExec.num(inputs, "words", 3000.0).coerceAtLeast(0.0)
                val pace = ToolExec.str(inputs, "pace")
                val wpm = when {
                    pace.contains("130") -> 130.0
                    pace.contains("320") -> 320.0
                    else -> 200.0
                }
                val mins = words / wpm
                val secs = (mins * 60.0).toLong()
                ToolResultOutput(
                    headline = ToolExec.formatDurationSeconds(secs),
                    metrics = listOf(
                        ToolResultMetric("Minutes", ToolExec.fmt(mins)),
                        ToolResultMetric("Pages (~300w)", ToolExec.fmt(words / 300.0, 1))
                    )
                )
            }
        ),
        // 6
        UtilityToolDef(
            id = "stu_essay_counter",
            title = "Essay Word & Paragraph Counter",
            subtitle = "Check word, character, sentence, and paragraph targets",
            category = ToolCategory.STUDENTS,
            keywords = listOf("essay", "words", "paragraphs", "characters", "assignment"),
            fields = listOf(
                ToolField.TextField("text", "Essay Text", "Paste your essay draft here…", "Education opens doors to lifelong curiosity and practical skills.", false, 4),
                ToolField.NumberField("target", "Target Word Count", "500", "500")
            ),
            execute = { inputs ->
                val text = ToolExec.str(inputs, "text")
                val target = ToolExec.intVal(inputs, "target", 500).coerceAtLeast(1)
                val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
                val chars = text.length
                val sentences = text.split(Regex("[.!?]+")).count { it.isNotBlank() }
                val paragraphs = text.split(Regex("\\n\\s*\\n")).count { it.isNotBlank() }
                val progress = (words * 100.0) / target
                ToolResultOutput(
                    headline = "$words / $target words (${ToolExec.fmt(progress)}%)",
                    metrics = listOf(
                        ToolResultMetric("Characters", "$chars"),
                        ToolResultMetric("Sentences", "$sentences"),
                        ToolResultMetric("Paragraphs", "$paragraphs")
                    )
                )
            }
        ),
        // 7
        UtilityToolDef(
            id = "stu_citation_builder",
            title = "APA / MLA / Chicago Citation",
            subtitle = "Format book or web references cleanly in seconds",
            category = ToolCategory.STUDENTS,
            keywords = listOf("citation", "apa", "mla", "chicago", "bibliography"),
            fields = listOf(
                ToolField.ChoiceField("style", "Citation Style", listOf("APA 7th", "MLA 9th", "Chicago"), 0),
                ToolField.TextField("author", "Author (Last, First)", "Newport, Cal", "Newport, Cal"),
                ToolField.TextField("year", "Year", "2016", "2016"),
                ToolField.TextField("title", "Title", "Deep Work", "Deep Work"),
                ToolField.TextField("source", "Publisher / Website", "Grand Central Publishing", "Grand Central Publishing")
            ),
            actionLabel = "Format Citation",
            execute = { inputs ->
                val style = ToolExec.str(inputs, "style", "APA 7th")
                val author = ToolExec.str(inputs, "author", "Author")
                val year = ToolExec.str(inputs, "year", "n.d.")
                val title = ToolExec.str(inputs, "title", "Untitled")
                val source = ToolExec.str(inputs, "source", "Publisher")
                val citation = when (style) {
                    "MLA 9th" -> "$author. $title. $source, $year."
                    "Chicago" -> "$author. $title. $source, $year."
                    else -> "$author ($year). $title. $source."
                }
                ToolResultOutput(headline = "$style Citation Ready", detailText = citation, copyText = citation)
            }
        ),
        // 8
        UtilityToolDef(
            id = "stu_quadratic_solver",
            title = "Quadratic Equation Solver",
            subtitle = "Solve ax² + bx + c = 0 with discriminant & real/complex roots",
            category = ToolCategory.STUDENTS,
            keywords = listOf("quadratic", "algebra", "roots", "discriminant", "equation"),
            fields = listOf(
                ToolField.NumberField("a", "Coefficient a", "1", "1"),
                ToolField.NumberField("b", "Coefficient b", "-5", "-5"),
                ToolField.NumberField("c", "Coefficient c", "6", "6")
            ),
            execute = { inputs ->
                val a = ToolExec.num(inputs, "a", 1.0)
                val b = ToolExec.num(inputs, "b", -5.0)
                val c = ToolExec.num(inputs, "c", 6.0)
                if (a == 0.0) return@UtilityToolDef ToolExec.err("'a' cannot be zero in a quadratic equation")
                val d = b * b - 4 * a * c
                val detail = if (d >= 0) {
                    val x1 = (-b + sqrt(d)) / (2 * a)
                    val x2 = (-b - sqrt(d)) / (2 * a)
                    "x₁ = ${ToolExec.fmt(x1, 4)}\nx₂ = ${ToolExec.fmt(x2, 4)}"
                } else {
                    val real = -b / (2 * a)
                    val imag = sqrt(abs(d)) / (2 * a)
                    "x₁ = ${ToolExec.fmt(real, 4)} + ${ToolExec.fmt(imag, 4)}i\nx₂ = ${ToolExec.fmt(real, 4)} - ${ToolExec.fmt(imag, 4)}i"
                }
                ToolResultOutput(
                    headline = if (d >= 0) "Real Roots Found" else "Complex Roots Found",
                    metrics = listOf(ToolResultMetric("Discriminant (Δ)", ToolExec.fmt(d, 4))),
                    detailText = detail
                )
            }
        ),
        // 9
        UtilityToolDef(
            id = "stu_prime_factors",
            title = "Prime Factorization & Check",
            subtitle = "Check primality and factor any positive integer",
            category = ToolCategory.STUDENTS,
            keywords = listOf("prime", "factors", "number", "math"),
            fields = listOf(
                ToolField.NumberField("n", "Integer (≥ 2)", "360", "360", allowDecimal = false)
            ),
            execute = { inputs ->
                val n = ToolExec.intVal(inputs, "n", 360).toLong()
                if (n < 2L) return@UtilityToolDef ToolExec.err("Enter an integer ≥ 2")
                var rem = n
                val factors = mutableListOf<Long>()
                var d = 2L
                while (d * d <= rem) {
                    while (rem % d == 0L) {
                        factors.add(d)
                        rem /= d
                    }
                    d++
                }
                if (rem > 1L) factors.add(rem)
                val isPrime = factors.size == 1
                val expr = factors.joinToString(" × ")
                ToolResultOutput(
                    headline = if (isPrime) "$n is Prime" else "$n = $expr",
                    metrics = listOf(
                        ToolResultMetric("Prime?", if (isPrime) "Yes" else "No"),
                        ToolResultMetric("Prime Factors", "${factors.size}")
                    ),
                    copyText = expr
                )
            }
        ),
        // 10
        UtilityToolDef(
            id = "stu_gcd_lcm",
            title = "GCD & LCM Calculator",
            subtitle = "Find greatest common divisor and least common multiple",
            category = ToolCategory.STUDENTS,
            keywords = listOf("gcd", "hcf", "lcm", "divisor", "multiple"),
            fields = listOf(
                ToolField.NumberField("a", "First Integer", "24", "24", allowDecimal = false),
                ToolField.NumberField("b", "Second Integer", "36", "36", allowDecimal = false)
            ),
            execute = { inputs ->
                val a = ToolExec.intVal(inputs, "a", 24).toLong()
                val b = ToolExec.intVal(inputs, "b", 36).toLong()
                val g = ToolExec.gcd(a, b)
                val l = ToolExec.lcm(a, b)
                ToolResultOutput(
                    headline = "GCD: $g · LCM: $l",
                    metrics = listOf(
                        ToolResultMetric("GCD (HCF)", "$g"),
                        ToolResultMetric("LCM", "$l")
                    )
                )
            }
        ),
        // 11
        UtilityToolDef(
            id = "stu_fraction_simplifier",
            title = "Fraction Simplifier",
            subtitle = "Reduce fractions to lowest terms, mixed number, and decimal",
            category = ToolCategory.STUDENTS,
            keywords = listOf("fraction", "simplify", "ratio", "decimal"),
            fields = listOf(
                ToolField.NumberField("num", "Numerator", "42", "42", allowDecimal = false),
                ToolField.NumberField("den", "Denominator", "28", "28", allowDecimal = false)
            ),
            execute = { inputs ->
                val n = ToolExec.intVal(inputs, "num", 42).toLong()
                val d = ToolExec.intVal(inputs, "den", 28).toLong()
                if (d == 0L) return@UtilityToolDef ToolExec.err("Denominator cannot be 0")
                val sign = if ((n < 0) xor (d < 0)) -1L else 1L
                val an = abs(n)
                val ad = abs(d)
                val g = ToolExec.gcd(an, ad)
                val sn = sign * (an / g)
                val sd = ad / g
                val whole = sn / sd
                val rem = abs(sn % sd)
                val mixed = if (whole != 0L && rem != 0L) "$whole ${rem}/$sd" else "$sn/$sd"
                ToolResultOutput(
                    headline = "$sn/$sd",
                    metrics = listOf(
                        ToolResultMetric("Mixed", mixed),
                        ToolResultMetric("Decimal", ToolExec.fmt(sn.toDouble() / sd.toDouble(), 4))
                    )
                )
            }
        ),
        // 12
        UtilityToolDef(
            id = "stu_stats_summary",
            title = "Mean, Median & Std Dev",
            subtitle = "Compute descriptive statistics from any number dataset",
            category = ToolCategory.STUDENTS,
            keywords = listOf("statistics", "mean", "median", "mode", "variance", "std"),
            fields = listOf(
                ToolField.TextField("data", "Numbers (comma or space separated)", "12, 15, 18, 22, 22, 25", "12, 15, 18, 22, 22, 25", false, 3)
            ),
            execute = { inputs ->
                val nums = ToolExec.numList(ToolExec.str(inputs, "data")).sorted()
                if (nums.isEmpty()) return@UtilityToolDef ToolExec.err("Enter at least one number")
                val mean = nums.average()
                val median = if (nums.size % 2 == 0) {
                    (nums[nums.size / 2 - 1] + nums[nums.size / 2]) / 2.0
                } else nums[nums.size / 2]
                val variance = nums.sumOf { (it - mean).pow(2) } / nums.size
                val stdDev = sqrt(variance)
                ToolResultOutput(
                    headline = "Mean: ${ToolExec.fmt(mean)} · SD: ${ToolExec.fmt(stdDev)}",
                    metrics = listOf(
                        ToolResultMetric("Count", "${nums.size}"),
                        ToolResultMetric("Median", ToolExec.fmt(median)),
                        ToolResultMetric("Min / Max", "${ToolExec.fmt(nums.first())} / ${ToolExec.fmt(nums.last())}")
                    )
                )
            }
        ),
        // 13
        UtilityToolDef(
            id = "stu_matrix_2x2",
            title = "2×2 Matrix Determinant & Inverse",
            subtitle = "Solve determinant, trace, and inverse of a 2×2 matrix",
            category = ToolCategory.STUDENTS,
            keywords = listOf("matrix", "determinant", "inverse", "linear algebra"),
            fields = listOf(
                ToolField.NumberField("a", "a (row 1, col 1)", "4", "4"),
                ToolField.NumberField("b", "b (row 1, col 2)", "7", "7"),
                ToolField.NumberField("c", "c (row 2, col 1)", "2", "2"),
                ToolField.NumberField("d", "d (row 2, col 2)", "6", "6")
            ),
            execute = { inputs ->
                val a = ToolExec.num(inputs, "a", 4.0)
                val b = ToolExec.num(inputs, "b", 7.0)
                val c = ToolExec.num(inputs, "c", 2.0)
                val d = ToolExec.num(inputs, "d", 6.0)
                val det = a * d - b * c
                val invText = if (det == 0.0) {
                    "Singular matrix (det = 0, no inverse)"
                } else {
                    "[ ${ToolExec.fmt(d / det, 3)}, ${ToolExec.fmt(-b / det, 3)} ]\n[ ${ToolExec.fmt(-c / det, 3)}, ${ToolExec.fmt(a / det, 3)} ]"
                }
                ToolResultOutput(
                    headline = "det(A) = ${ToolExec.fmt(det)}",
                    metrics = listOf(ToolResultMetric("Trace", ToolExec.fmt(a + d))),
                    detailText = invText
                )
            }
        ),
        // 14
        UtilityToolDef(
            id = "stu_line_slope",
            title = "Slope & Distance Between Points",
            subtitle = "Calculate slope, midpoint, distance, and line equation",
            category = ToolCategory.STUDENTS,
            keywords = listOf("slope", "distance", "midpoint", "geometry", "line"),
            fields = listOf(
                ToolField.NumberField("x1", "x₁", "1", "1"),
                ToolField.NumberField("y1", "y₁", "2", "2"),
                ToolField.NumberField("x2", "x₂", "5", "5"),
                ToolField.NumberField("y2", "y₂", "10", "10")
            ),
            execute = { inputs ->
                val x1 = ToolExec.num(inputs, "x1", 1.0)
                val y1 = ToolExec.num(inputs, "y1", 2.0)
                val x2 = ToolExec.num(inputs, "x2", 5.0)
                val y2 = ToolExec.num(inputs, "y2", 10.0)
                val dx = x2 - x1
                val dy = y2 - y1
                val dist = sqrt(dx * dx + dy * dy)
                val slopeText = if (dx == 0.0) "Undefined (vertical)" else ToolExec.fmt(dy / dx, 4)
                val mid = "(${ToolExec.fmt((x1 + x2) / 2.0)}, ${ToolExec.fmt((y1 + y2) / 2.0)})"
                val eq = if (dx == 0.0) "x = ${ToolExec.fmt(x1)}" else {
                    val m = dy / dx
                    val b = y1 - m * x1
                    "y = ${ToolExec.fmt(m)}x + ${ToolExec.fmt(b)}"
                }
                ToolResultOutput(
                    headline = "Distance: ${ToolExec.fmt(dist, 3)}",
                    metrics = listOf(
                        ToolResultMetric("Slope (m)", slopeText),
                        ToolResultMetric("Midpoint", mid)
                    ),
                    detailText = eq
                )
            }
        ),
        // 15
        UtilityToolDef(
            id = "stu_roman_numeral",
            title = "Roman Numeral Converter",
            subtitle = "Convert numbers (1–3999) to Roman numerals or back",
            category = ToolCategory.STUDENTS,
            keywords = listOf("roman", "numeral", "history", "convert"),
            fields = listOf(
                ToolField.TextField("value", "Number or Roman Numeral", "2026 or MMXXVI", "2026")
            ),
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "value", "2026").trim().uppercase()
                val asInt = raw.toIntOrNull()
                if (asInt != null) {
                    if (asInt !in 1..3999) return@UtilityToolDef ToolExec.err("Enter 1 to 3999")
                    val vals = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
                    val syms = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
                    var rem = asInt
                    val sb = StringBuilder()
                    for (i in vals.indices) {
                        while (rem >= vals[i]) {
                            sb.append(syms[i])
                            rem -= vals[i]
                        }
                    }
                    val out = sb.toString()
                    ToolResultOutput(headline = out, copyText = out)
                } else {
                    val map = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50, 'C' to 100, 'D' to 500, 'M' to 1000)
                    if (raw.isEmpty() || raw.any { it !in map }) {
                        return@UtilityToolDef ToolExec.err("Invalid Roman numeral or number")
                    }
                    var total = 0
                    for (i in raw.indices) {
                        val cur = map[raw[i]] ?: 0
                        val next = if (i + 1 < raw.length) map[raw[i + 1]] ?: 0 else 0
                        total += if (cur < next) -cur else cur
                    }
                    ToolResultOutput(headline = "$total", copyText = "$total")
                }
            }
        ),
        // 16
        UtilityToolDef(
            id = "stu_study_schedule",
            title = "Exam Prep Study Planner",
            subtitle = "Split syllabus pages/topics across days until your exam",
            category = ToolCategory.STUDENTS,
            keywords = listOf("exam", "syllabus", "planner", "topics", "days"),
            fields = listOf(
                ToolField.NumberField("topics", "Total Chapters / Topics", "24", "24", allowDecimal = false),
                ToolField.NumberField("days", "Days Left Before Exam", "10", "10", allowDecimal = false),
                ToolField.NumberField("hours", "Study Hours / Day", "3", "3")
            ),
            execute = { inputs ->
                val topics = ToolExec.intVal(inputs, "topics", 24).coerceAtLeast(1)
                val days = ToolExec.intVal(inputs, "days", 10).coerceAtLeast(1)
                val hours = ToolExec.num(inputs, "hours", 3.0).coerceAtLeast(0.5)
                val perDay = ceil(topics.toDouble() / days).toInt()
                val minsPerTopic = (hours * 60.0) / perDay
                ToolResultOutput(
                    headline = "$perDay topics / day",
                    metrics = listOf(
                        ToolResultMetric("Time / Topic", "${ToolExec.fmt(minsPerTopic)} min"),
                        ToolResultMetric("Total Study", "${ToolExec.fmt(hours * days)} hrs")
                    )
                )
            }
        ),
        // 17
        UtilityToolDef(
            id = "stu_flashcard_splitter",
            title = "Flashcard Line Shuffler",
            subtitle = "Shuffle study terms or Q&A lines for active recall practice",
            category = ToolCategory.STUDENTS,
            keywords = listOf("flashcard", "quiz", "shuffle", "memorize"),
            fields = listOf(
                ToolField.TextField("cards", "Cards (Term - Definition per line)", "Osmosis - Water diffusion\nMitosis - Cell division\nATP - Energy currency", "Osmosis - Water diffusion\nMitosis - Cell division\nATP - Energy currency", false, 4)
            ),
            actionLabel = "Shuffle Deck",
            execute = { inputs ->
                val list = ToolExec.lines(ToolExec.str(inputs, "cards")).map { it.trim() }.filter { it.isNotEmpty() }.shuffled()
                if (list.isEmpty()) return@UtilityToolDef ToolExec.err("Add at least 1 card line")
                val out = list.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n")
                ToolResultOutput(headline = "${list.size} Cards Shuffled", detailText = out, copyText = out)
            }
        ),
        // 18
        UtilityToolDef(
            id = "stu_si_prefix",
            title = "SI Metric Prefix Converter",
            subtitle = "Convert between nano, micro, milli, base, kilo, mega, giga",
            category = ToolCategory.STUDENTS,
            keywords = listOf("si", "metric", "prefix", "kilo", "milli", "micro", "nano"),
            fields = listOf(
                ToolField.NumberField("val", "Value", "2.5", "2.5"),
                ToolField.ChoiceField("from", "From Prefix", listOf("nano (10⁻⁹)", "micro (10⁻⁶)", "milli (10⁻³)", "base (1)", "kilo (10³)", "mega (10⁶)", "giga (10⁹)"), 4),
                ToolField.ChoiceField("to", "To Prefix", listOf("nano (10⁻⁹)", "micro (10⁻⁶)", "milli (10⁻³)", "base (1)", "kilo (10³)", "mega (10⁶)", "giga (10⁹)"), 2)
            ),
            execute = { inputs ->
                fun exp(label: String): Int = when {
                    label.startsWith("nano") -> -9
                    label.startsWith("micro") -> -6
                    label.startsWith("milli") -> -3
                    label.startsWith("kilo") -> 3
                    label.startsWith("mega") -> 6
                    label.startsWith("giga") -> 9
                    else -> 0
                }
                val v = ToolExec.num(inputs, "val", 2.5)
                val fExp = exp(ToolExec.str(inputs, "from", "kilo (10³)"))
                val tExp = exp(ToolExec.str(inputs, "to", "milli (10⁻³)"))
                val res = v * 10.0.pow((fExp - tExp).toDouble())
                val formatted = ToolExec.fmt(res, 6)
                ToolResultOutput(headline = formatted, copyText = formatted)
            }
        ),
        // 19
        UtilityToolDef(
            id = "stu_molarity_calc",
            title = "Chemistry Molarity Calculator",
            subtitle = "Find molarity (M) from mass, molar mass, and volume",
            category = ToolCategory.STUDENTS,
            keywords = listOf("chemistry", "molarity", "moles", "solution", "lab"),
            fields = listOf(
                ToolField.NumberField("mass", "Solute Mass (grams)", "58.44", "58.44"),
                ToolField.NumberField("molarMass", "Molar Mass (g/mol)", "58.44", "58.44"),
                ToolField.NumberField("volume", "Solution Volume (L)", "0.5", "0.5")
            ),
            execute = { inputs ->
                val mass = ToolExec.num(inputs, "mass", 58.44)
                val mm = ToolExec.num(inputs, "molarMass", 58.44)
                val vol = ToolExec.num(inputs, "volume", 0.5)
                if (mm <= 0.0 || vol <= 0.0) return@UtilityToolDef ToolExec.err("Molar mass and volume must be > 0")
                val moles = mass / mm
                val molarity = moles / vol
                ToolResultOutput(
                    headline = "${ToolExec.fmt(molarity, 4)} M (mol/L)",
                    metrics = listOf(ToolResultMetric("Moles (n)", "${ToolExec.fmt(moles, 4)} mol"))
                )
            }
        ),
        // 20
        UtilityToolDef(
            id = "stu_attendance_calc",
            title = "Attendance Percentage Tracker",
            subtitle = "See current % and classes you can miss or must attend",
            category = ToolCategory.STUDENTS,
            keywords = listOf("attendance", "classes", "bunk", "college", "percent"),
            fields = listOf(
                ToolField.NumberField("attended", "Classes Attended", "34", "34", allowDecimal = false),
                ToolField.NumberField("total", "Total Classes Held", "40", "40", allowDecimal = false),
                ToolField.NumberField("required", "Minimum Required (%)", "75", "75")
            ),
            execute = { inputs ->
                val attended = ToolExec.intVal(inputs, "attended", 34).coerceAtLeast(0)
                val total = ToolExec.intVal(inputs, "total", 40).coerceAtLeast(1)
                val req = ToolExec.num(inputs, "required", 75.0).coerceIn(1.0, 99.0) / 100.0
                val currentPct = (attended * 100.0) / total
                val statusText = if (attended.toDouble() / total >= req) {
                    val canSkip = kotlin.math.floor((attended / req) - total).toInt().coerceAtLeast(0)
                    "Safe: can miss $canSkip next class(es)"
                } else {
                    val need = ceil((req * total - attended) / (1.0 - req)).toInt().coerceAtLeast(1)
                    "Attend next $need class(es) straight"
                }
                ToolResultOutput(
                    headline = "${ToolExec.fmt(currentPct)}%",
                    metrics = listOf(ToolResultMetric("Status", statusText))
                )
            }
        )
    )
}
