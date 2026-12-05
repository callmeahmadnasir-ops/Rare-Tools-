package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import kotlin.math.ceil
import kotlin.math.sqrt

object TeacherTools {
    val all: List<UtilityToolDef> = listOf(
        // 1
        UtilityToolDef(
            id = "tch_batch_grader",
            title = "Batch Marks-to-Grade Sheet",
            subtitle = "Convert a list of student scores into percentages and letter grades",
            category = ToolCategory.TEACHERS,
            keywords = listOf("grade", "marks", "sheet", "batch", "letter"),
            fields = listOf(
                ToolField.NumberField("maxMarks", "Total Marks", "100", "100"),
                ToolField.TextField("scores", "Student Scores (comma or newline)", "92, 84, 76, 65, 51", "92, 84, 76, 65, 51", false, 3)
            ),
            execute = { inputs ->
                val max = ToolExec.num(inputs, "maxMarks", 100.0).coerceAtLeast(1.0)
                val scores = ToolExec.numList(ToolExec.str(inputs, "scores"))
                if (scores.isEmpty()) return@UtilityToolDef ToolExec.err("Enter at least one score")
                val rows = scores.mapIndexed { i, s ->
                    val pct = (s / max) * 100.0
                    val letter = when {
                        pct >= 90 -> "A+"
                        pct >= 85 -> "A"
                        pct >= 80 -> "A-"
                        pct >= 75 -> "B+"
                        pct >= 70 -> "B"
                        pct >= 60 -> "C"
                        pct >= 50 -> "D"
                        else -> "F"
                    }
                    "#${i + 1}: ${ToolExec.fmt(s)}/${ToolExec.fmt(max)} → ${ToolExec.fmt(pct)}% ($letter)"
                }
                val avg = scores.average()
                val out = rows.joinToString("\n")
                ToolResultOutput(
                    headline = "Class Avg: ${ToolExec.fmt((avg / max) * 100.0)}%",
                    metrics = listOf(ToolResultMetric("Students", "${scores.size}")),
                    detailText = out,
                    copyText = out
                )
            }
        ),
        // 2
        UtilityToolDef(
            id = "tch_bell_curve",
            title = "Exam Curve / Scale Calculator",
            subtitle = "Apply flat boost or square-root curve to a set of exam scores",
            category = ToolCategory.TEACHERS,
            keywords = listOf("curve", "scale", "exam", "boost", "normalize"),
            fields = listOf(
                ToolField.TextField("scores", "Raw Scores (out of 100)", "55, 68, 72, 81, 88", "55, 68, 72, 81, 88", false, 3),
                ToolField.ChoiceField("method", "Curve Method", listOf("Shift Highest to 100", "Square-Root Curve (10×√x)", "Flat +5 Boost"), 0)
            ),
            execute = { inputs ->
                val scores = ToolExec.numList(ToolExec.str(inputs, "scores"))
                if (scores.isEmpty()) return@UtilityToolDef ToolExec.err("Enter scores out of 100")
                val method = ToolExec.str(inputs, "method")
                val maxScore = scores.max()
                val curved = scores.map { s ->
                    when {
                        method.startsWith("Square-Root") -> (10.0 * sqrt(s.coerceAtLeast(0.0))).coerceAtMost(100.0)
                        method.startsWith("Flat") -> (s + 5.0).coerceAtMost(100.0)
                        else -> (s + (100.0 - maxScore)).coerceAtMost(100.0)
                    }
                }
                val detail = scores.zip(curved).joinToString("\n") { (old, cur) ->
                    "${ToolExec.fmt(old)} → ${ToolExec.fmt(cur)}"
                }
                ToolResultOutput(
                    headline = "New Avg: ${ToolExec.fmt(curved.average())}%",
                    metrics = listOf(ToolResultMetric("Old Avg", "${ToolExec.fmt(scores.average())}%")),
                    detailText = detail,
                    copyText = detail
                )
            }
        ),
        // 3
        UtilityToolDef(
            id = "tch_class_analyzer",
            title = "Class Pass Rate & Score Analyzer",
            subtitle = "Get pass/fail count, high, low, median, and class average",
            category = ToolCategory.TEACHERS,
            keywords = listOf("class", "pass", "fail", "average", "median"),
            fields = listOf(
                ToolField.TextField("scores", "Scores", "42, 58, 64, 73, 85, 91, 49, 77", "42, 58, 64, 73, 85, 91, 49, 77", false, 3),
                ToolField.NumberField("passMark", "Passing Score", "50", "50")
            ),
            execute = { inputs ->
                val scores = ToolExec.numList(ToolExec.str(inputs, "scores")).sorted()
                if (scores.isEmpty()) return@UtilityToolDef ToolExec.err("Enter numeric scores")
                val passMark = ToolExec.num(inputs, "passMark", 50.0)
                val passed = scores.count { it >= passMark }
                val passPct = (passed * 100.0) / scores.size
                val median = if (scores.size % 2 == 0) {
                    (scores[scores.size / 2 - 1] + scores[scores.size / 2]) / 2.0
                } else scores[scores.size / 2]
                ToolResultOutput(
                    headline = "Pass Rate: ${ToolExec.fmt(passPct)}% ($passed/${scores.size})",
                    metrics = listOf(
                        ToolResultMetric("Mean / Median", "${ToolExec.fmt(scores.average())} / ${ToolExec.fmt(median)}"),
                        ToolResultMetric("Low / High", "${ToolExec.fmt(scores.first())} / ${ToolExec.fmt(scores.last())}")
                    )
                )
            }
        ),
        // 4
        UtilityToolDef(
            id = "tch_random_student",
            title = "Random Student Cold-Caller",
            subtitle = "Fairly pick a random student from your class roster",
            category = ToolCategory.TEACHERS,
            keywords = listOf("random", "student", "picker", "class", "call"),
            fields = listOf(
                ToolField.TextField("roster", "Student Names (one per line)", "Ayesha\nBilal\nFatima\nUsman\nZainab", "Ayesha\nBilal\nFatima\nUsman\nZainab", false, 4)
            ),
            actionLabel = "Pick Student",
            execute = { inputs ->
                val list = ToolExec.lines(ToolExec.str(inputs, "roster")).map { it.trim() }.filter { it.isNotBlank() }
                if (list.isEmpty()) return@UtilityToolDef ToolExec.err("Add student names")
                val picked = list.random()
                ToolResultOutput(
                    headline = "Selected: $picked",
                    metrics = listOf(ToolResultMetric("Class Size", "${list.size}")),
                    copyText = picked
                )
            }
        ),
        // 5
        UtilityToolDef(
            id = "tch_group_splitter",
            title = "Classroom Group / Team Splitter",
            subtitle = "Randomly divide students into balanced project groups",
            category = ToolCategory.TEACHERS,
            keywords = listOf("group", "teams", "students", "classroom", "split"),
            fields = listOf(
                ToolField.TextField("roster", "Students (one per line)", "Ali\nSara\nHamza\nNoor\nZara\nSaad", "Ali\nSara\nHamza\nNoor\nZara\nSaad", false, 4),
                ToolField.NumberField("groups", "Number of Groups", "3", "3", allowDecimal = false)
            ),
            actionLabel = "Create Groups",
            execute = { inputs ->
                val names = ToolExec.lines(ToolExec.str(inputs, "roster")).map { it.trim() }.filter { it.isNotBlank() }.shuffled()
                val k = ToolExec.intVal(inputs, "groups", 3).coerceIn(1, names.size.coerceAtLeast(1))
                if (names.isEmpty()) return@UtilityToolDef ToolExec.err("Enter student names")
                val buckets = List(k) { mutableListOf<String>() }
                names.forEachIndexed { idx, name -> buckets[idx % k].add(name) }
                val out = buckets.mapIndexed { idx, members ->
                    "Group ${idx + 1}: ${members.joinToString(", ")}"
                }.joinToString("\n")
                ToolResultOutput(headline = "$k Balanced Groups Ready", detailText = out, copyText = out)
            }
        ),
        // 6
        UtilityToolDef(
            id = "tch_mcq_grader",
            title = "MCQ Answer Key Grader",
            subtitle = "Compare student MCQ answers against an answer key instantly",
            category = ToolCategory.TEACHERS,
            keywords = listOf("mcq", "answer", "key", "grader", "quiz"),
            fields = listOf(
                ToolField.TextField("key", "Correct Answer Key (e.g. ABCDABCD)", "ABCDABCD", "ABCDABCD"),
                ToolField.TextField("student", "Student Answers", "ABCCABCD", "ABCCABCD")
            ),
            execute = { inputs ->
                val key = ToolExec.str(inputs, "key").uppercase().filter { !it.isWhitespace() && it != ',' }
                val stu = ToolExec.str(inputs, "student").uppercase().filter { !it.isWhitespace() && it != ',' }
                if (key.isEmpty()) return@UtilityToolDef ToolExec.err("Enter answer key")
                var correct = 0
                val missed = mutableListOf<String>()
                for (i in key.indices) {
                    val sChar = stu.getOrNull(i) ?: '-'
                    if (sChar == key[i]) correct++ else missed.add("Q${i + 1} (${sChar}→${key[i]})")
                }
                val pct = (correct * 100.0) / key.length
                ToolResultOutput(
                    headline = "Score: $correct / ${key.length} (${ToolExec.fmt(pct)}%)",
                    detailText = if (missed.isEmpty()) "All answers correct!" else "Missed: ${missed.joinToString(", ")}"
                )
            }
        ),
        // 7
        UtilityToolDef(
            id = "tch_readability",
            title = "Reading Grade Level (Flesch)",
            subtitle = "Check Flesch-Kincaid grade level & ease score for handouts",
            category = ToolCategory.TEACHERS,
            keywords = listOf("readability", "flesch", "grade", "level", "english"),
            fields = listOf(
                ToolField.TextField("passage", "Passage / Worksheet Text", "The water cycle moves water from oceans into clouds and back to land as rain.", "The water cycle moves water from oceans into clouds and back to land as rain.", false, 4)
            ),
            execute = { inputs ->
                val text = ToolExec.str(inputs, "passage").trim()
                val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
                if (words.isEmpty()) return@UtilityToolDef ToolExec.err("Enter passage text")
                val sentences = text.split(Regex("[.!?]+")).count { it.isNotBlank() }.coerceAtLeast(1)
                fun syllables(w: String): Int {
                    val clean = w.lowercase().filter { it in 'a'..'z' }
                    if (clean.length <= 3) return 1
                    val groups = Regex("[aeiouy]+").findAll(clean.removeSuffix("e")).count()
                    return groups.coerceAtLeast(1)
                }
                val totalSyllables = words.sumOf { syllables(it) }
                val wps = words.size.toDouble() / sentences
                val spw = totalSyllables.toDouble() / words.size
                val ease = 206.835 - 1.015 * wps - 84.6 * spw
                val grade = (0.39 * wps + 11.8 * spw - 15.59).coerceAtLeast(1.0)
                ToolResultOutput(
                    headline = "Grade Level: ~${ToolExec.fmt(grade, 1)}",
                    metrics = listOf(
                        ToolResultMetric("Reading Ease", ToolExec.fmt(ease, 1)),
                        ToolResultMetric("Avg Words/Sent", ToolExec.fmt(wps, 1))
                    )
                )
            }
        ),
        // 8
        UtilityToolDef(
            id = "tch_text_similarity",
            title = "Text Overlap / Similarity Check",
            subtitle = "Compare two student submissions for shared word overlap",
            category = ToolCategory.TEACHERS,
            keywords = listOf("plagiarism", "similarity", "compare", "overlap", "essay"),
            fields = listOf(
                ToolField.TextField("docA", "Submission A", "Photosynthesis converts sunlight into chemical energy in plants.", "Photosynthesis converts sunlight into chemical energy in plants.", false, 3),
                ToolField.TextField("docB", "Submission B", "Plants use photosynthesis to turn sunlight into chemical energy.", "Plants use photosynthesis to turn sunlight into chemical energy.", false, 3)
            ),
            execute = { inputs ->
                fun tokens(s: String) = s.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length > 2 }.toSet()
                val a = tokens(ToolExec.str(inputs, "docA"))
                val b = tokens(ToolExec.str(inputs, "docB"))
                if (a.isEmpty() || b.isEmpty()) return@UtilityToolDef ToolExec.err("Enter both texts")
                val inter = a.intersect(b)
                val union = a.union(b)
                val jaccard = (inter.size * 100.0) / union.size
                ToolResultOutput(
                    headline = "${ToolExec.fmt(jaccard)}% Word Overlap",
                    metrics = listOf(ToolResultMetric("Shared Terms", "${inter.size} / ${union.size}")),
                    detailText = "Common words: ${inter.take(20).joinToString(", ")}"
                )
            }
        ),
        // 9
        UtilityToolDef(
            id = "tch_lesson_splitter",
            title = "Lesson Plan Time Allocator",
            subtitle = "Split a class period into warmup, lecture, activity & wrap-up",
            category = ToolCategory.TEACHERS,
            keywords = listOf("lesson", "plan", "period", "minutes", "teaching"),
            fields = listOf(
                ToolField.NumberField("mins", "Class Duration (minutes)", "50", "50", allowDecimal = false)
            ),
            execute = { inputs ->
                val m = ToolExec.intVal(inputs, "mins", 50).coerceAtLeast(10)
                val warmup = (m * 0.12).toInt().coerceAtLeast(2)
                val instruct = (m * 0.38).toInt()
                val practice = (m * 0.36).toInt()
                val wrap = (m - warmup - instruct - practice).coerceAtLeast(2)
                val plan = "• Warmup / Review: $warmup min\n• Direct Instruction: $instruct min\n• Guided Practice: $practice min\n• Exit Ticket / Wrap-up: $wrap min"
                ToolResultOutput(headline = "$m-Minute Lesson Breakdown", detailText = plan, copyText = plan)
            }
        ),
        // 10
        UtilityToolDef(
            id = "tch_paper_blueprint",
            title = "Exam Paper Mark Distributor",
            subtitle = "Allocate MCQs, short & long questions to match total marks",
            category = ToolCategory.TEACHERS,
            keywords = listOf("exam", "blueprint", "marks", "questions", "paper"),
            fields = listOf(
                ToolField.NumberField("mcq", "MCQs (1 mark each)", "20", "20", allowDecimal = false),
                ToolField.NumberField("shortQ", "Short Qs (3 marks each)", "10", "10", allowDecimal = false),
                ToolField.NumberField("longQ", "Long Qs (10 marks each)", "5", "5", allowDecimal = false)
            ),
            execute = { inputs ->
                val mcq = ToolExec.intVal(inputs, "mcq", 20).coerceAtLeast(0)
                val sQ = ToolExec.intVal(inputs, "shortQ", 10).coerceAtLeast(0)
                val lQ = ToolExec.intVal(inputs, "longQ", 5).coerceAtLeast(0)
                val total = mcq + (sQ * 3) + (lQ * 10)
                ToolResultOutput(
                    headline = "Total: $total Marks",
                    metrics = listOf(
                        ToolResultMetric("MCQs / Short / Long", "$mcq / ${sQ * 3} / ${lQ * 10}"),
                        ToolResultMetric("Total Questions", "${mcq + sQ + lQ}")
                    )
                )
            }
        ),
        // 11
        UtilityToolDef(
            id = "tch_rubric_calc",
            title = "Rubric Point Scorer",
            subtitle = "Sum multi-criteria rubric scores into total & percentage",
            category = ToolCategory.TEACHERS,
            keywords = listOf("rubric", "criteria", "points", "scoring"),
            fields = listOf(
                ToolField.NumberField("c1", "Content & Accuracy (/10)", "9", "9"),
                ToolField.NumberField("c2", "Structure & Flow (/10)", "8", "8"),
                ToolField.NumberField("c3", "Originality (/10)", "8.5", "8.5"),
                ToolField.NumberField("c4", "Presentation (/10)", "9", "9")
            ),
            execute = { inputs ->
                val sum = ToolExec.num(inputs, "c1", 9.0) +
                    ToolExec.num(inputs, "c2", 8.0) +
                    ToolExec.num(inputs, "c3", 8.5) +
                    ToolExec.num(inputs, "c4", 9.0)
                val pct = (sum / 40.0) * 100.0
                ToolResultOutput(
                    headline = "${ToolExec.fmt(sum)} / 40 (${ToolExec.fmt(pct)}%)"
                )
            }
        ),
        // 12
        UtilityToolDef(
            id = "tch_percentile_rank",
            title = "Student Percentile Rank",
            subtitle = "Calculate a student's percentile rank inside their class",
            category = ToolCategory.TEACHERS,
            keywords = listOf("percentile", "rank", "class", "score"),
            fields = listOf(
                ToolField.NumberField("target", "Student Score", "82", "82"),
                ToolField.TextField("all", "All Class Scores", "55, 62, 70, 75, 80, 82, 88, 94", "55, 62, 70, 75, 80, 82, 88, 94", false, 3)
            ),
            execute = { inputs ->
                val target = ToolExec.num(inputs, "target", 82.0)
                val scores = ToolExec.numList(ToolExec.str(inputs, "all"))
                if (scores.isEmpty()) return@UtilityToolDef ToolExec.err("Enter class scores")
                val below = scores.count { it < target }
                val equal = scores.count { it == target }
                val pct = ((below + 0.5 * equal) / scores.size) * 100.0
                val rank = scores.count { it > target } + 1
                ToolResultOutput(
                    headline = "${ToolExec.fmt(pct)}th Percentile",
                    metrics = listOf(ToolResultMetric("Rank", "#$rank of ${scores.size}"))
                )
            }
        ),
        // 13
        UtilityToolDef(
            id = "tch_ptm_slots",
            title = "Parent-Teacher Slot Scheduler",
            subtitle = "Calculate total meeting duration and break buffers",
            category = ToolCategory.TEACHERS,
            keywords = listOf("parent", "teacher", "meeting", "slots", "schedule"),
            fields = listOf(
                ToolField.NumberField("parents", "Number of Parents", "18", "18", allowDecimal = false),
                ToolField.NumberField("slotMins", "Minutes per Slot", "10", "10", allowDecimal = false),
                ToolField.NumberField("bufferMins", "Buffer Between Slots (min)", "2", "2", allowDecimal = false)
            ),
            execute = { inputs ->
                val p = ToolExec.intVal(inputs, "parents", 18).coerceAtLeast(1)
                val s = ToolExec.intVal(inputs, "slotMins", 10).coerceAtLeast(1)
                val b = ToolExec.intVal(inputs, "bufferMins", 2).coerceAtLeast(0)
                val totalMins = p * s + (p - 1) * b
                ToolResultOutput(
                    headline = "${totalMins / 60}h ${totalMins % 60}m total",
                    metrics = listOf(ToolResultMetric("Total Minutes", "$totalMins min"))
                )
            }
        ),
        // 14
        UtilityToolDef(
            id = "tch_syllabus_pacing",
            title = "Syllabus Weekly Pacing",
            subtitle = "Compute units per week and lessons per unit across a term",
            category = ToolCategory.TEACHERS,
            keywords = listOf("syllabus", "pacing", "semester", "weeks", "units"),
            fields = listOf(
                ToolField.NumberField("units", "Total Chapters / Units", "14", "14", allowDecimal = false),
                ToolField.NumberField("weeks", "Teaching Weeks", "16", "16", allowDecimal = false),
                ToolField.NumberField("classesPerWeek", "Classes / Week", "4", "4", allowDecimal = false)
            ),
            execute = { inputs ->
                val u = ToolExec.intVal(inputs, "units", 14).coerceAtLeast(1)
                val w = ToolExec.intVal(inputs, "weeks", 16).coerceAtLeast(1)
                val c = ToolExec.intVal(inputs, "classesPerWeek", 4).coerceAtLeast(1)
                val totalClasses = w * c
                val classesPerUnit = totalClasses.toDouble() / u
                ToolResultOutput(
                    headline = "${ToolExec.fmt(classesPerUnit, 1)} classes / unit",
                    metrics = listOf(
                        ToolResultMetric("Total Sessions", "$totalClasses"),
                        ToolResultMetric("Units / Week", ToolExec.fmt(u.toDouble() / w))
                    )
                )
            }
        ),
        // 15
        UtilityToolDef(
            id = "tch_homework_load",
            title = "Homework Time Load Estimator",
            subtitle = "Estimate student evening study load from assigned problems",
            category = ToolCategory.TEACHERS,
            keywords = listOf("homework", "assignment", "time", "load"),
            fields = listOf(
                ToolField.NumberField("readingPages", "Reading Pages", "8", "8", allowDecimal = false),
                ToolField.NumberField("problems", "Practice Problems", "12", "12", allowDecimal = false),
                ToolField.NumberField("minsPerProblem", "Avg Min / Problem", "3", "3")
            ),
            execute = { inputs ->
                val pages = ToolExec.intVal(inputs, "readingPages", 8).coerceAtLeast(0)
                val probs = ToolExec.intVal(inputs, "problems", 12).coerceAtLeast(0)
                val mpp = ToolExec.num(inputs, "minsPerProblem", 3.0).coerceAtLeast(0.5)
                val total = pages * 2.5 + probs * mpp
                ToolResultOutput(
                    headline = "~${ToolExec.fmt(total, 0)} minutes",
                    metrics = listOf(ToolResultMetric("Hours", ToolExec.fmt(total / 60.0)))
                )
            }
        ),
        // 16
        UtilityToolDef(
            id = "tch_quiz_table",
            title = "Quick Score-to-% Lookup Table",
            subtitle = "Generate a complete 0-to-max score percentage chart",
            category = ToolCategory.TEACHERS,
            keywords = listOf("quiz", "chart", "table", "percentage", "marks"),
            fields = listOf(
                ToolField.NumberField("max", "Quiz Total Marks (1–50)", "20", "20", allowDecimal = false)
            ),
            execute = { inputs ->
                val max = ToolExec.intVal(inputs, "max", 20).coerceIn(1, 50)
                val rows = (max downTo 0).joinToString("\n") { s ->
                    "$s/$max = ${ToolExec.fmt((s * 100.0) / max, 1)}%"
                }
                ToolResultOutput(headline = "Lookup Chart (/$max)", detailText = rows, copyText = rows)
            }
        ),
        // 17
        UtilityToolDef(
            id = "tch_z_score",
            title = "Standard Z-Score Calculator",
            subtitle = "Evaluate how far a student score sits from the class mean",
            category = ToolCategory.TEACHERS,
            keywords = listOf("z-score", "zscore", "standard", "deviation", "normal"),
            fields = listOf(
                ToolField.NumberField("score", "Student Score (x)", "86", "86"),
                ToolField.NumberField("mean", "Class Mean (μ)", "74", "74"),
                ToolField.NumberField("sd", "Std Deviation (σ)", "8", "8")
            ),
            execute = { inputs ->
                val x = ToolExec.num(inputs, "score", 86.0)
                val m = ToolExec.num(inputs, "mean", 74.0)
                val sd = ToolExec.num(inputs, "sd", 8.0)
                if (sd <= 0.0) return@UtilityToolDef ToolExec.err("Standard deviation must be > 0")
                val z = (x - m) / sd
                ToolResultOutput(
                    headline = "z = ${ToolExec.fmt(z, 3)}",
                    metrics = listOf(
                        ToolResultMetric("Direction", if (z >= 0) "Above mean" else "Below mean")
                    )
                )
            }
        ),
        // 18
        UtilityToolDef(
            id = "tch_seating_rows",
            title = "Exam Hall Seating Grid",
            subtitle = "Compute rows & columns needed for socially spaced exam desks",
            category = ToolCategory.TEACHERS,
            keywords = listOf("seating", "exam", "hall", "rows", "desks"),
            fields = listOf(
                ToolField.NumberField("students", "Total Students", "45", "45", allowDecimal = false),
                ToolField.NumberField("cols", "Desks per Row", "6", "6", allowDecimal = false)
            ),
            execute = { inputs ->
                val s = ToolExec.intVal(inputs, "students", 45).coerceAtLeast(1)
                val c = ToolExec.intVal(inputs, "cols", 6).coerceAtLeast(1)
                val rows = ceil(s.toDouble() / c).toInt()
                val empty = rows * c - s
                ToolResultOutput(
                    headline = "$rows rows × $c columns",
                    metrics = listOf(ToolResultMetric("Spare Seats", "$empty"))
                )
            }
        ),
        // 19
        UtilityToolDef(
            id = "tch_late_penalty",
            title = "Late Submission Penalty Calc",
            subtitle = "Deduct daily % penalties cleanly from an assignment grade",
            category = ToolCategory.TEACHERS,
            keywords = listOf("late", "penalty", "deduction", "assignment"),
            fields = listOf(
                ToolField.NumberField("raw", "Original Score (%)", "90", "90"),
                ToolField.NumberField("days", "Days Late", "2", "2", allowDecimal = false),
                ToolField.NumberField("perDay", "Penalty / Day (%)", "5", "5")
            ),
            execute = { inputs ->
                val raw = ToolExec.num(inputs, "raw", 90.0)
                val days = ToolExec.intVal(inputs, "days", 2).coerceAtLeast(0)
                val pen = ToolExec.num(inputs, "perDay", 5.0).coerceAtLeast(0.0)
                val deducted = days * pen
                val finalScore = (raw - deducted).coerceAtLeast(0.0)
                ToolResultOutput(
                    headline = "Final Score: ${ToolExec.fmt(finalScore)}%",
                    metrics = listOf(ToolResultMetric("Deducted", "-${ToolExec.fmt(deducted)}%"))
                )
            }
        ),
        // 20
        UtilityToolDef(
            id = "tch_grading_scale",
            title = "Custom GPA-to-Letter Scale",
            subtitle = "Map any numeric percentage directly to GPA & letter grade",
            category = ToolCategory.TEACHERS,
            keywords = listOf("scale", "letter", "gpa", "percentage"),
            fields = listOf(
                ToolField.NumberField("pct", "Score Percentage (%)", "87", "87")
            ),
            execute = { inputs ->
                val p = ToolExec.num(inputs, "pct", 87.0).coerceIn(0.0, 100.0)
                val (letter, gpa) = when {
                    p >= 93 -> "A" to "4.0"
                    p >= 90 -> "A-" to "3.7"
                    p >= 87 -> "B+" to "3.3"
                    p >= 83 -> "B" to "3.0"
                    p >= 80 -> "B-" to "2.7"
                    p >= 77 -> "C+" to "2.3"
                    p >= 73 -> "C" to "2.0"
                    p >= 70 -> "C-" to "1.7"
                    p >= 65 -> "D" to "1.0"
                    else -> "F" to "0.0"
                }
                ToolResultOutput(
                    headline = "$letter ($gpa GPA)",
                    metrics = listOf(ToolResultMetric("Score", "${ToolExec.fmt(p)}%"))
                )
            }
        )
    )
}
