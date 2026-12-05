package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.random.Random

object ProductivityTools {
    val all: List<UtilityToolDef> = listOf(
        // 1 (Interactive Pomodoro Timer)
        UtilityToolDef(
            id = "prd_pomodoro",
            title = "Pomodoro Focus Timer",
            subtitle = "25-minute focus & 5-minute break live countdown timer",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("pomodoro", "focus", "timer", "study", "break"),
            kind = ToolKind.TIMER_POMODORO
        ),
        // 2 (Interactive Stopwatch)
        UtilityToolDef(
            id = "prd_stopwatch",
            title = "Precision Stopwatch & Laps",
            subtitle = "Real-time stopwatch with instant lap recording",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("stopwatch", "lap", "timer", "chronometer"),
            kind = ToolKind.TIMER_STOPWATCH
        ),
        // 3 (Interactive Interval Timer)
        UtilityToolDef(
            id = "prd_interval_timer",
            title = "Interval & HIIT Timer",
            subtitle = "Alternating work/rest rounds for workouts or sprints",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("interval", "hiit", "workout", "rounds", "timer"),
            kind = ToolKind.TIMER_INTERVAL
        ),
        // 4 (Interactive Breathing Guide)
        UtilityToolDef(
            id = "prd_breathing_guide",
            title = "Calm Breathing Guide (4-7-8 / Box)",
            subtitle = "Animated inhale, hold, and exhale pacer for stress relief",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("breathing", "calm", "relax", "4-7-8", "box", "focus"),
            kind = ToolKind.TIMER_BREATHING
        ),
        // 5 (Interactive Typing Speed Test)
        UtilityToolDef(
            id = "prd_typing_wpm",
            title = "Typing Speed (WPM) Test",
            subtitle = "Measure real words-per-minute and typing accuracy",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("typing", "wpm", "speed", "accuracy", "keyboard"),
            kind = ToolKind.TYPING_WPM
        ),
        // 6
        UtilityToolDef(
            id = "prd_decision_picker",
            title = "Random Decision & Option Picker",
            subtitle = "Pick fairly from comma-separated or line-separated options",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("random", "picker", "choice", "wheel", "decision"),
            fields = listOf(
                ToolField.TextField("options", "Options", "Pizza, Biryani, Tacos, Pasta", "Pizza, Biryani, Tacos, Pasta", singleLine = false, minLines = 3)
            ),
            actionLabel = "Pick One",
            execute = { inputs ->
                val list = ToolExec.str(inputs, "options").split(",", "\n", ";")
                    .map { it.trim() }.filter { it.isNotEmpty() }
                if (list.isEmpty()) return@UtilityToolDef ToolExec.err("Add at least 1 option")
                val picked = list[Random.nextInt(list.size)]
                ToolResultOutput(
                    headline = picked,
                    metrics = listOf(ToolResultMetric("Choices", list.size.toString())),
                    copyText = picked
                )
            }
        ),
        // 7
        UtilityToolDef(
            id = "prd_meeting_cost",
            title = "Meeting Time & Cost Calculator",
            subtitle = "See true team-hours and cost spent in a meeting",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("meeting", "cost", "team", "salary", "time"),
            fields = listOf(
                ToolField.NumberField("people", "Attendees", "6", "6", allowDecimal = false),
                ToolField.NumberField("mins", "Duration (minutes)", "45", "45", allowDecimal = false),
                ToolField.NumberField("hourly", "Avg Hourly Rate", "35", "35")
            ),
            execute = { inputs ->
                val people = ToolExec.intVal(inputs, "people", 6).coerceAtLeast(1)
                val mins = ToolExec.num(inputs, "mins", 45.0).coerceAtLeast(0.0)
                val rate = ToolExec.num(inputs, "hourly", 35.0).coerceAtLeast(0.0)
                val personHours = people * (mins / 60.0)
                val totalCost = personHours * rate
                ToolResultOutput(
                    headline = ToolExec.fmt(totalCost),
                    metrics = listOf(
                        ToolResultMetric("Team Effort", "${ToolExec.fmt(personHours)} hrs"),
                        ToolResultMetric("Per Minute", ToolExec.fmt(if (mins > 0) totalCost / mins else 0.0))
                    )
                )
            }
        ),
        // 8
        UtilityToolDef(
            id = "prd_water_intake",
            title = "Daily Water Intake Estimator",
            subtitle = "Recommended hydration based on body weight and exercise",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("water", "hydration", "health", "liters"),
            fields = listOf(
                ToolField.NumberField("weight", "Body Weight (kg)", "70", "70"),
                ToolField.NumberField("exercise", "Exercise (min/day)", "30", "30", allowDecimal = false)
            ),
            execute = { inputs ->
                val kg = ToolExec.num(inputs, "weight", 70.0).coerceAtLeast(10.0)
                val ex = ToolExec.num(inputs, "exercise", 30.0).coerceAtLeast(0.0)
                val liters = kg * 0.033 + (ex / 30.0) * 0.35
                val glasses = ceil(liters / 0.25).toInt()
                ToolResultOutput(
                    headline = "${ToolExec.fmt(liters)} Liters / day",
                    metrics = listOf(
                        ToolResultMetric("250ml Glasses", "$glasses glasses"),
                        ToolResultMetric("Ounces", "${ToolExec.fmt(liters * 33.814, 0)} oz")
                    )
                )
            }
        ),
        // 9
        UtilityToolDef(
            id = "prd_sleep_cycles",
            title = "Sleep Cycle Wake-Up Planner",
            subtitle = "Compute ideal wake times using 90-minute sleep cycles",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("sleep", "cycle", "wake", "alarm", "rem"),
            fields = listOf(
                ToolField.NumberField("hour", "Bedtime Hour (0-23)", "23", "23", allowDecimal = false),
                ToolField.NumberField("minute", "Bedtime Minute (0-59)", "0", "0", allowDecimal = false)
            ),
            execute = { inputs ->
                val h = ToolExec.intVal(inputs, "hour", 23).coerceIn(0, 23)
                val m = ToolExec.intVal(inputs, "minute", 0).coerceIn(0, 59)
                val startMins = h * 60 + m + 15 // +15m to fall asleep
                val cycles = listOf(4, 5, 6).map { c ->
                    val wake = (startMins + c * 90) % (24 * 60)
                    val wh = wake / 60
                    val wm = wake % 60
                    val hrs = ToolExec.fmt(c * 1.5, 1)
                    "$c cycles ($hrs hrs) -> %02d:%02d".format(wh, wm)
                }
                ToolResultOutput(
                    headline = cycles[1],
                    detailText = "Assuming ~15 min to fall asleep:\n" + cycles.joinToString("\n"),
                    copyText = cycles.joinToString("\n")
                )
            }
        ),
        // 10
        UtilityToolDef(
            id = "prd_grocery_unit_price",
            title = "Grocery Unit Price Comparator",
            subtitle = "Compare two pack sizes to spot the true cheaper deal",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("grocery", "price", "compare", "deal", "unit"),
            fields = listOf(
                ToolField.NumberField("p1", "Pack A Price", "4.50", "4.50"),
                ToolField.NumberField("q1", "Pack A Size (g/ml/pcs)", "500", "500"),
                ToolField.NumberField("p2", "Pack B Price", "7.80", "7.80"),
                ToolField.NumberField("q2", "Pack B Size (g/ml/pcs)", "1000", "1000")
            ),
            execute = { inputs ->
                val p1 = ToolExec.num(inputs, "p1", 4.5)
                val q1 = ToolExec.num(inputs, "q1", 500.0).coerceAtLeast(0.0001)
                val p2 = ToolExec.num(inputs, "p2", 7.8)
                val q2 = ToolExec.num(inputs, "q2", 1000.0).coerceAtLeast(0.0001)
                val u1 = p1 / q1
                val u2 = p2 / q2
                val winner = when {
                    u1 < u2 -> "Pack A is cheaper by ${ToolExec.fmt(((u2 - u1) / u2) * 100)}%"
                    u2 < u1 -> "Pack B is cheaper by ${ToolExec.fmt(((u1 - u2) / u1) * 100)}%"
                    else -> "Both cost the exact same per unit"
                }
                ToolResultOutput(
                    headline = winner,
                    metrics = listOf(
                        ToolResultMetric("Pack A / 100", ToolExec.fmt(u1 * 100)),
                        ToolResultMetric("Pack B / 100", ToolExec.fmt(u2 * 100))
                    )
                )
            }
        ),
        // 11
        UtilityToolDef(
            id = "prd_salary_breakdown",
            title = "Hourly ↔ Annual Salary Converter",
            subtitle = "Convert hourly rate to weekly, monthly & yearly income",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("salary", "hourly", "annual", "pay", "income"),
            fields = listOf(
                ToolField.NumberField("amount", "Amount", "25", "25"),
                ToolField.ChoiceField("basis", "Input Basis", listOf("Hourly", "Monthly", "Annual"), 0),
                ToolField.NumberField("hours", "Hours / Week", "40", "40")
            ),
            execute = { inputs ->
                val amt = ToolExec.num(inputs, "amount", 25.0).coerceAtLeast(0.0)
                val hrs = ToolExec.num(inputs, "hours", 40.0).coerceAtLeast(1.0)
                val annual = when (ToolExec.str(inputs, "basis", "Hourly")) {
                    "Monthly" -> amt * 12.0
                    "Annual" -> amt
                    else -> amt * hrs * 52.0
                }
                val monthly = annual / 12.0
                val weekly = annual / 52.0
                val hourly = weekly / hrs
                ToolResultOutput(
                    headline = "${ToolExec.fmt(annual)} / year",
                    metrics = listOf(
                        ToolResultMetric("Monthly", ToolExec.fmt(monthly)),
                        ToolResultMetric("Weekly", ToolExec.fmt(weekly)),
                        ToolResultMetric("Hourly", ToolExec.fmt(hourly))
                    )
                )
            }
        ),
        // 12
        UtilityToolDef(
            id = "prd_bill_splitter",
            title = "Group Expense & Tip Splitter",
            subtitle = "Split restaurant bills or shared rent with optional tip",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("split", "bill", "tip", "roommate", "dinner"),
            fields = listOf(
                ToolField.NumberField("bill", "Total Bill", "120", "120"),
                ToolField.NumberField("tip", "Tip %", "10", "10"),
                ToolField.NumberField("people", "People", "4", "4", allowDecimal = false)
            ),
            execute = { inputs ->
                val bill = ToolExec.num(inputs, "bill", 120.0).coerceAtLeast(0.0)
                val tipPct = ToolExec.num(inputs, "tip", 10.0).coerceAtLeast(0.0)
                val people = ToolExec.intVal(inputs, "people", 4).coerceAtLeast(1)
                val tip = bill * (tipPct / 100.0)
                val total = bill + tip
                val perPerson = total / people
                ToolResultOutput(
                    headline = "${ToolExec.fmt(perPerson)} / person",
                    metrics = listOf(
                        ToolResultMetric("Tip", ToolExec.fmt(tip)),
                        ToolResultMetric("Grand Total", ToolExec.fmt(total))
                    )
                )
            }
        ),
        // 13
        UtilityToolDef(
            id = "prd_date_countdown",
            title = "Days Until Target Date",
            subtitle = "Count exact days and weeks between today and any YYYY-MM-DD",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("countdown", "days", "date", "deadline"),
            fields = listOf(
                ToolField.TextField("date", "Target Date (YYYY-MM-DD)", "2027-01-01", "2027-01-01")
            ),
            execute = { inputs ->
                val target = runCatching { LocalDate.parse(ToolExec.str(inputs, "date").trim()) }
                    .getOrElse { return@UtilityToolDef ToolExec.err("Use YYYY-MM-DD format (e.g. 2027-01-01)") }
                val today = LocalDate.now()
                val days = ChronoUnit.DAYS.between(today, target)
                val weeks = days / 7.0
                val label = when {
                    days > 0 -> "$days days remaining"
                    days < 0 -> "${-days} days ago"
                    else -> "Today!"
                }
                ToolResultOutput(
                    headline = label,
                    metrics = listOf(
                        ToolResultMetric("Weeks", ToolExec.fmt(weeks, 1)),
                        ToolResultMetric("From Today", today.toString())
                    )
                )
            }
        ),
        // 14
        UtilityToolDef(
            id = "prd_workday_progress",
            title = "Shift & Workday Break Planner",
            subtitle = "Calculate net paid work hours after unpaid lunch breaks",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("shift", "workday", "hours", "break", "timesheet"),
            fields = listOf(
                ToolField.NumberField("startH", "Shift Length (hrs)", "8.5", "8.5"),
                ToolField.NumberField("breakM", "Unpaid Break (min)", "30", "30", allowDecimal = false),
                ToolField.NumberField("days", "Days / Week", "5", "5", allowDecimal = false)
            ),
            execute = { inputs ->
                val shift = ToolExec.num(inputs, "startH", 8.5).coerceAtLeast(0.0)
                val brk = ToolExec.num(inputs, "breakM", 30.0).coerceAtLeast(0.0) / 60.0
                val days = ToolExec.intVal(inputs, "days", 5).coerceIn(1, 7)
                val netDay = (shift - brk).coerceAtLeast(0.0)
                val netWeek = netDay * days
                ToolResultOutput(
                    headline = "${ToolExec.fmt(netDay)} hrs / day",
                    metrics = listOf(
                        ToolResultMetric("Weekly Total", "${ToolExec.fmt(netWeek)} hrs"),
                        ToolResultMetric("Monthly (~4.33w)", "${ToolExec.fmt(netWeek * 4.33)} hrs")
                    )
                )
            }
        ),
        // 15
        UtilityToolDef(
            id = "prd_habit_streak",
            title = "Habit Consistency Score",
            subtitle = "Track completion percentage and projected yearly wins",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("habit", "streak", "consistency", "goal"),
            fields = listOf(
                ToolField.NumberField("done", "Completed Days", "21", "21", allowDecimal = false),
                ToolField.NumberField("total", "Total Days Elapsed", "30", "30", allowDecimal = false)
            ),
            execute = { inputs ->
                val done = ToolExec.intVal(inputs, "done", 21).coerceAtLeast(0)
                val total = ToolExec.intVal(inputs, "total", 30).coerceAtLeast(1)
                val pct = (done.toDouble() / total) * 100.0
                val projectedYear = (pct / 100.0) * 365.0
                ToolResultOutput(
                    headline = "${ToolExec.fmt(pct)}% Consistency",
                    metrics = listOf(
                        ToolResultMetric("Missed", "${(total - done).coerceAtLeast(0)} days"),
                        ToolResultMetric("Year Pace", "${ToolExec.fmt(projectedYear, 0)} / 365")
                    )
                )
            }
        ),
        // 16
        UtilityToolDef(
            id = "prd_focus_blocks",
            title = "Deep Work Block Planner",
            subtitle = "Split available hours into focused sessions + recovery breaks",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("deep work", "blocks", "schedule", "focus"),
            fields = listOf(
                ToolField.NumberField("availMins", "Available Time (min)", "180", "180", allowDecimal = false),
                ToolField.NumberField("focusMins", "Focus Block (min)", "50", "50", allowDecimal = false),
                ToolField.NumberField("breakMins", "Break Length (min)", "10", "10", allowDecimal = false)
            ),
            execute = { inputs ->
                val avail = ToolExec.intVal(inputs, "availMins", 180).coerceAtLeast(10)
                val focus = ToolExec.intVal(inputs, "focusMins", 50).coerceAtLeast(5)
                val brk = ToolExec.intVal(inputs, "breakMins", 10).coerceAtLeast(0)
                val cycle = focus + brk
                val blocks = (avail / cycle).coerceAtLeast(1)
                val netFocus = blocks * focus
                ToolResultOutput(
                    headline = "$blocks Focus Blocks",
                    metrics = listOf(
                        ToolResultMetric("Net Focus", "$netFocus min"),
                        ToolResultMetric("Buffer Left", "${(avail - blocks * cycle).coerceAtLeast(0)} min")
                    )
                )
            }
        ),
        // 17
        UtilityToolDef(
            id = "prd_eisenhower_score",
            title = "Task Priority & ROI Scorer",
            subtitle = "Score tasks using (Impact × Urgency) ÷ Effort",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("priority", "eisenhower", "task", "score", "matrix"),
            fields = listOf(
                ToolField.NumberField("impact", "Impact (1-10)", "8", "8"),
                ToolField.NumberField("urgency", "Urgency (1-10)", "7", "7"),
                ToolField.NumberField("effort", "Effort (1-10)", "3", "3")
            ),
            execute = { inputs ->
                val imp = ToolExec.num(inputs, "impact", 8.0).coerceIn(1.0, 10.0)
                val urg = ToolExec.num(inputs, "urgency", 7.0).coerceIn(1.0, 10.0)
                val eff = ToolExec.num(inputs, "effort", 3.0).coerceIn(1.0, 10.0)
                val score = (imp * urg) / eff
                val quadrant = when {
                    imp >= 6 && urg >= 6 -> "Do Now (Q1)"
                    imp >= 6 && urg < 6 -> "Schedule (Q2)"
                    imp < 6 && urg >= 6 -> "Delegate (Q3)"
                    else -> "Defer / Drop (Q4)"
                }
                ToolResultOutput(
                    headline = "$quadrant · Score ${ToolExec.fmt(score)}",
                    metrics = listOf(ToolResultMetric("ROI Ratio", ToolExec.fmt(score)))
                )
            }
        ),
        // 18
        UtilityToolDef(
            id = "prd_commute_yearly",
            title = "Yearly Commute Time Audit",
            subtitle = "See how many full days per year your daily commute takes",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("commute", "travel", "time", "audit"),
            fields = listOf(
                ToolField.NumberField("oneWay", "One-Way Commute (min)", "35", "35", allowDecimal = false),
                ToolField.NumberField("days", "Commute Days / Week", "5", "5", allowDecimal = false)
            ),
            execute = { inputs ->
                val oneWay = ToolExec.num(inputs, "oneWay", 35.0).coerceAtLeast(0.0)
                val days = ToolExec.num(inputs, "days", 5.0).coerceIn(0.0, 7.0)
                val hrsYear = (oneWay * 2.0 / 60.0) * days * 50.0
                val fullDays = hrsYear / 24.0
                ToolResultOutput(
                    headline = "${ToolExec.fmt(hrsYear, 1)} hrs / year",
                    metrics = listOf(
                        ToolResultMetric("24h Days Lost", "${ToolExec.fmt(fullDays, 1)} days"),
                        ToolResultMetric("Per Week", "${ToolExec.fmt((oneWay * 2.0 / 60.0) * days, 1)} hrs")
                    )
                )
            }
        ),
        // 19
        UtilityToolDef(
            id = "prd_subscription_audit",
            title = "Subscription Annual Cost Audit",
            subtitle = "Add monthly plans to see their true yearly & 5-year impact",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("subscription", "monthly", "yearly", "budget"),
            fields = listOf(
                ToolField.TextField("costs", "Monthly Costs (comma separated)", "9.99, 14.99, 5.00, 12.00", "9.99, 14.99, 5.00, 12.00")
            ),
            execute = { inputs ->
                val vals = ToolExec.numList(ToolExec.str(inputs, "costs"))
                if (vals.isEmpty()) return@UtilityToolDef ToolExec.err("Enter numeric subscription prices")
                val monthly = vals.sum()
                val yearly = monthly * 12.0
                ToolResultOutput(
                    headline = "${ToolExec.fmt(yearly)} / year",
                    metrics = listOf(
                        ToolResultMetric("Monthly", ToolExec.fmt(monthly)),
                        ToolResultMetric("5-Year Total", ToolExec.fmt(yearly * 5.0))
                    )
                )
            }
        ),
        // 20
        UtilityToolDef(
            id = "prd_caffeine_half_life",
            title = "Caffeine Half-Life Estimator",
            subtitle = "Estimate remaining mg of caffeine after N hours (~5h half-life)",
            category = ToolCategory.PRODUCTIVITY,
            keywords = listOf("caffeine", "coffee", "sleep", "half-life"),
            fields = listOf(
                ToolField.NumberField("mg", "Initial Caffeine (mg)", "150", "150"),
                ToolField.NumberField("hours", "Hours Elapsed", "6", "6")
            ),
            execute = { inputs ->
                val mg = ToolExec.num(inputs, "mg", 150.0).coerceAtLeast(0.0)
                val hrs = ToolExec.num(inputs, "hours", 6.0).coerceAtLeast(0.0)
                val remaining = mg * 0.5.pow(hrs / 5.0)
                ToolResultOutput(
                    headline = "${ToolExec.fmt(remaining, 1)} mg remaining",
                    metrics = listOf(
                        ToolResultMetric("% Active", "${ToolExec.fmt(if (mg > 0) (remaining / mg) * 100 else 0.0, 0)}%"),
                        ToolResultMetric("Half-Life Used", "5.0 hrs")
                    )
                )
            }
        )
    )
}
