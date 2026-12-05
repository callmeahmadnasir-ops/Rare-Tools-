package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

object MathTools {
    val all: List<UtilityToolDef> = listOf(
        // 1
        UtilityToolDef(
            id = "mth_percent_change",
            title = "Percentage Change & Difference",
            subtitle = "Calculate % increase, decrease, and X% of Y instantly",
            category = ToolCategory.MATH,
            keywords = listOf("percentage", "change", "increase", "decrease", "diff"),
            fields = listOf(
                ToolField.NumberField("from", "Original Value", "200", "200"),
                ToolField.NumberField("to", "New Value", "250", "250")
            ),
            execute = { inputs ->
                val a = ToolExec.num(inputs, "from", 200.0)
                val b = ToolExec.num(inputs, "to", 250.0)
                if (a == 0.0) return@UtilityToolDef ToolExec.err("Original value cannot be 0")
                val change = ((b - a) / abs(a)) * 100.0
                val sign = if (change >= 0) "+" else ""
                ToolResultOutput(
                    headline = "$sign${ToolExec.fmt(change)}%",
                    metrics = listOf(ToolResultMetric("Difference", ToolExec.fmt(b - a)))
                )
            }
        ),
        // 2
        UtilityToolDef(
            id = "mth_discount_tax",
            title = "Discount & Sales Tax Calculator",
            subtitle = "Compute final price after discount % and optional tax %",
            category = ToolCategory.MATH,
            keywords = listOf("discount", "sale", "tax", "shopping", "price"),
            fields = listOf(
                ToolField.NumberField("price", "Original Price", "120", "120"),
                ToolField.NumberField("discount", "Discount (%)", "25", "25"),
                ToolField.NumberField("tax", "Sales Tax / GST (%)", "8", "8")
            ),
            execute = { inputs ->
                val p = ToolExec.num(inputs, "price", 120.0).coerceAtLeast(0.0)
                val disc = ToolExec.num(inputs, "discount", 25.0).coerceIn(0.0, 100.0)
                val tax = ToolExec.num(inputs, "tax", 8.0).coerceAtLeast(0.0)
                val saved = p * (disc / 100.0)
                val afterDisc = p - saved
                val taxAmt = afterDisc * (tax / 100.0)
                val finalTotal = afterDisc + taxAmt
                ToolResultOutput(
                    headline = "Pay: ${ToolExec.fmt(finalTotal)}",
                    metrics = listOf(
                        ToolResultMetric("You Save", ToolExec.fmt(saved)),
                        ToolResultMetric("Tax Added", ToolExec.fmt(taxAmt))
                    )
                )
            }
        ),
        // 3
        UtilityToolDef(
            id = "mth_tip_splitter",
            title = "Tip & Restaurant Bill Splitter",
            subtitle = "Split bill + tip evenly across friends with exact per-person cost",
            category = ToolCategory.MATH,
            keywords = listOf("tip", "split", "bill", "restaurant", "friends"),
            fields = listOf(
                ToolField.NumberField("bill", "Bill Amount", "85.50", "85.50"),
                ToolField.NumberField("tipPct", "Tip (%)", "15", "15"),
                ToolField.NumberField("people", "People", "4", "4", allowDecimal = false)
            ),
            execute = { inputs ->
                val bill = ToolExec.num(inputs, "bill", 85.5).coerceAtLeast(0.0)
                val tipPct = ToolExec.num(inputs, "tipPct", 15.0).coerceAtLeast(0.0)
                val people = ToolExec.intVal(inputs, "people", 4).coerceAtLeast(1)
                val tip = bill * (tipPct / 100.0)
                val total = bill + tip
                ToolResultOutput(
                    headline = "${ToolExec.fmt(total / people)} / person",
                    metrics = listOf(
                        ToolResultMetric("Total Bill", ToolExec.fmt(total)),
                        ToolResultMetric("Total Tip", ToolExec.fmt(tip))
                    )
                )
            }
        ),
        // 4
        UtilityToolDef(
            id = "mth_age_calc",
            title = "Exact Age Calculator",
            subtitle = "Calculate exact age in years, months, days, and total days",
            category = ToolCategory.MATH,
            keywords = listOf("age", "birthday", "dob", "years", "days"),
            fields = listOf(
                ToolField.TextField("dob", "Birth Date (YYYY-MM-DD)", "2000-05-15", "2000-05-15")
            ),
            execute = { inputs ->
                val dob = runCatching { LocalDate.parse(ToolExec.str(inputs, "dob").trim()) }.getOrNull()
                    ?: return@UtilityToolDef ToolExec.err("Use YYYY-MM-DD format (e.g. 2000-05-15)")
                val today = LocalDate.now()
                if (dob.isAfter(today)) return@UtilityToolDef ToolExec.err("Birth date cannot be in the future")
                val period = Period.between(dob, today)
                val totalDays = ChronoUnit.DAYS.between(dob, today)
                ToolResultOutput(
                    headline = "${period.years}y ${period.months}m ${period.days}d",
                    metrics = listOf(ToolResultMetric("Total Days Lived", ToolExec.fmt(totalDays.toDouble(), 0)))
                )
            }
        ),
        // 5
        UtilityToolDef(
            id = "mth_date_diff",
            title = "Date Difference & Add Days",
            subtitle = "Find days between two dates and weeks count",
            category = ToolCategory.MATH,
            keywords = listOf("date", "days", "between", "calendar", "duration"),
            fields = listOf(
                ToolField.TextField("start", "Start Date (YYYY-MM-DD)", "2026-01-01", "2026-01-01"),
                ToolField.TextField("end", "End Date (YYYY-MM-DD)", "2026-12-31", "2026-12-31")
            ),
            execute = { inputs ->
                val d1 = runCatching { LocalDate.parse(ToolExec.str(inputs, "start").trim()) }.getOrNull()
                    ?: return@UtilityToolDef ToolExec.err("Invalid start date (YYYY-MM-DD)")
                val d2 = runCatching { LocalDate.parse(ToolExec.str(inputs, "end").trim()) }.getOrNull()
                    ?: return@UtilityToolDef ToolExec.err("Invalid end date (YYYY-MM-DD)")
                val days = abs(ChronoUnit.DAYS.between(d1, d2))
                ToolResultOutput(
                    headline = "$days days",
                    metrics = listOf(ToolResultMetric("Weeks", ToolExec.fmt(days / 7.0, 1)))
                )
            }
        ),
        // 6
        UtilityToolDef(
            id = "mth_bmi_calc",
            title = "BMI & Healthy Weight Range",
            subtitle = "Compute Body Mass Index and ideal weight range for height",
            category = ToolCategory.MATH,
            keywords = listOf("bmi", "weight", "height", "health", "fitness"),
            fields = listOf(
                ToolField.NumberField("weightKg", "Weight (kg)", "70", "70"),
                ToolField.NumberField("heightCm", "Height (cm)", "175", "175")
            ),
            execute = { inputs ->
                val w = ToolExec.num(inputs, "weightKg", 70.0).coerceAtLeast(1.0)
                val hM = (ToolExec.num(inputs, "heightCm", 175.0).coerceAtLeast(50.0)) / 100.0
                val bmi = w / (hM * hM)
                val cat = when {
                    bmi < 18.5 -> "Underweight"
                    bmi < 25.0 -> "Healthy Weight"
                    bmi < 30.0 -> "Overweight"
                    else -> "Obesity"
                }
                val minHealthy = 18.5 * hM * hM
                val maxHealthy = 24.9 * hM * hM
                ToolResultOutput(
                    headline = "BMI ${ToolExec.fmt(bmi, 1)} ($cat)",
                    metrics = listOf(ToolResultMetric("Ideal Range", "${ToolExec.fmt(minHealthy, 1)}–${ToolExec.fmt(maxHealthy, 1)} kg"))
                )
            }
        ),
        // 7
        UtilityToolDef(
            id = "mth_tdee_calories",
            title = "BMR & Daily Calorie (TDEE)",
            subtitle = "Estimate daily calorie needs using Mifflin-St Jeor equation",
            category = ToolCategory.MATH,
            keywords = listOf("bmr", "tdee", "calories", "diet", "fitness"),
            fields = listOf(
                ToolField.ChoiceField("sex", "Sex", listOf("Male", "Female"), 0),
                ToolField.NumberField("age", "Age (years)", "25", "25", allowDecimal = false),
                ToolField.NumberField("weightKg", "Weight (kg)", "72", "72"),
                ToolField.NumberField("heightCm", "Height (cm)", "175", "175"),
                ToolField.ChoiceField("activity", "Activity", listOf("Sedentary (1.2×)", "Moderate (1.55×)", "Active (1.725×)"), 1)
            ),
            execute = { inputs ->
                val w = ToolExec.num(inputs, "weightKg", 72.0)
                val h = ToolExec.num(inputs, "heightCm", 175.0)
                val a = ToolExec.num(inputs, "age", 25.0)
                val offset = if (ToolExec.str(inputs, "sex") == "Female") -161.0 else 5.0
                val bmr = 10.0 * w + 6.25 * h - 5.0 * a + offset
                val mult = when {
                    ToolExec.str(inputs, "activity").contains("1.2") -> 1.2
                    ToolExec.str(inputs, "activity").contains("1.725") -> 1.725
                    else -> 1.55
                }
                val tdee = bmr * mult
                ToolResultOutput(
                    headline = "${ToolExec.fmt(tdee, 0)} kcal/day",
                    metrics = listOf(
                        ToolResultMetric("BMR (Rest)", "${ToolExec.fmt(bmr, 0)} kcal"),
                        ToolResultMetric("Fat Loss (-500)", "${ToolExec.fmt(tdee - 500, 0)} kcal")
                    )
                )
            }
        ),
        // 8
        UtilityToolDef(
            id = "mth_loan_emi",
            title = "Loan / EMI Calculator",
            subtitle = "Compute monthly EMI installment, total interest & payout",
            category = ToolCategory.MATH,
            keywords = listOf("loan", "emi", "mortgage", "monthly", "finance"),
            fields = listOf(
                ToolField.NumberField("principal", "Loan Amount", "50000", "50000"),
                ToolField.NumberField("rate", "Annual Interest Rate (%)", "8.5", "8.5"),
                ToolField.NumberField("months", "Tenure (Months)", "36", "36", allowDecimal = false)
            ),
            execute = { inputs ->
                val p = ToolExec.num(inputs, "principal", 50000.0).coerceAtLeast(0.0)
                val annual = ToolExec.num(inputs, "rate", 8.5).coerceAtLeast(0.0)
                val n = ToolExec.intVal(inputs, "months", 36).coerceAtLeast(1)
                val r = annual / 12.0 / 100.0
                val emi = if (r == 0.0) p / n else {
                    val factor = (1.0 + r).pow(n)
                    (p * r * factor) / (factor - 1.0)
                }
                val totalPay = emi * n
                ToolResultOutput(
                    headline = "EMI: ${ToolExec.fmt(emi)} / mo",
                    metrics = listOf(
                        ToolResultMetric("Total Interest", ToolExec.fmt(totalPay - p)),
                        ToolResultMetric("Total Payment", ToolExec.fmt(totalPay))
                    )
                )
            }
        ),
        // 9
        UtilityToolDef(
            id = "mth_compound_interest",
            title = "Compound Interest Calculator",
            subtitle = "Project investment growth with annual/monthly compounding",
            category = ToolCategory.MATH,
            keywords = listOf("compound", "interest", "investment", "savings", "roi"),
            fields = listOf(
                ToolField.NumberField("principal", "Starting Principal", "10000", "10000"),
                ToolField.NumberField("rate", "Annual Return (%)", "10", "10"),
                ToolField.NumberField("years", "Years", "5", "5"),
                ToolField.ChoiceField("freq", "Compounding", listOf("Monthly (12×)", "Quarterly (4×)", "Annually (1×)"), 0)
            ),
            execute = { inputs ->
                val p = ToolExec.num(inputs, "principal", 10000.0).coerceAtLeast(0.0)
                val r = ToolExec.num(inputs, "rate", 10.0) / 100.0
                val t = ToolExec.num(inputs, "years", 5.0).coerceAtLeast(0.0)
                val n = when {
                    ToolExec.str(inputs, "freq").contains("4") -> 4.0
                    ToolExec.str(inputs, "freq").contains("1×") -> 1.0
                    else -> 12.0
                }
                val amount = p * (1.0 + r / n).pow(n * t)
                ToolResultOutput(
                    headline = "Final: ${ToolExec.fmt(amount)}",
                    metrics = listOf(ToolResultMetric("Interest Earned", ToolExec.fmt(amount - p)))
                )
            }
        ),
        // 10
        UtilityToolDef(
            id = "mth_simple_interest",
            title = "Simple Interest Calculator",
            subtitle = "Fast P × R × T simple interest and maturity total",
            category = ToolCategory.MATH,
            keywords = listOf("simple", "interest", "principal", "rate"),
            fields = listOf(
                ToolField.NumberField("p", "Principal", "5000", "5000"),
                ToolField.NumberField("r", "Rate (% / year)", "6", "6"),
                ToolField.NumberField("t", "Time (years)", "3", "3")
            ),
            execute = { inputs ->
                val p = ToolExec.num(inputs, "p", 5000.0)
                val r = ToolExec.num(inputs, "r", 6.0)
                val t = ToolExec.num(inputs, "t", 3.0)
                val si = (p * r * t) / 100.0
                ToolResultOutput(
                    headline = "Interest: ${ToolExec.fmt(si)}",
                    metrics = listOf(ToolResultMetric("Total Maturity", ToolExec.fmt(p + si)))
                )
            }
        ),
        // 11
        UtilityToolDef(
            id = "mth_profit_margin",
            title = "Profit Margin & Markup Calc",
            subtitle = "Compute gross profit, margin %, and markup % from cost & price",
            category = ToolCategory.MATH,
            keywords = listOf("profit", "margin", "markup", "business", "ecommerce"),
            fields = listOf(
                ToolField.NumberField("cost", "Cost Price", "60", "60"),
                ToolField.NumberField("sell", "Selling Price", "95", "95")
            ),
            execute = { inputs ->
                val cost = ToolExec.num(inputs, "cost", 60.0)
                val sell = ToolExec.num(inputs, "sell", 95.0)
                if (cost <= 0.0 || sell <= 0.0) return@UtilityToolDef ToolExec.err("Cost and selling price must be > 0")
                val profit = sell - cost
                val margin = (profit / sell) * 100.0
                val markup = (profit / cost) * 100.0
                ToolResultOutput(
                    headline = "Margin: ${ToolExec.fmt(margin)}%",
                    metrics = listOf(
                        ToolResultMetric("Net Profit", ToolExec.fmt(profit)),
                        ToolResultMetric("Markup", "${ToolExec.fmt(markup)}%")
                    )
                )
            }
        ),
        // 12
        UtilityToolDef(
            id = "mth_breakeven",
            title = "Break-Even Units Calculator",
            subtitle = "Find minimum units to sell to cover fixed & variable costs",
            category = ToolCategory.MATH,
            keywords = listOf("breakeven", "business", "fixed", "units", "profit"),
            fields = listOf(
                ToolField.NumberField("fixed", "Fixed Costs", "5000", "5000"),
                ToolField.NumberField("price", "Unit Selling Price", "25", "25"),
                ToolField.NumberField("varCost", "Variable Cost / Unit", "10", "10")
            ),
            execute = { inputs ->
                val fixed = ToolExec.num(inputs, "fixed", 5000.0).coerceAtLeast(0.0)
                val price = ToolExec.num(inputs, "price", 25.0)
                val vc = ToolExec.num(inputs, "varCost", 10.0)
                val contrib = price - vc
                if (contrib <= 0.0) return@UtilityToolDef ToolExec.err("Selling price must exceed variable cost")
                val units = kotlin.math.ceil(fixed / contrib).toInt()
                ToolResultOutput(
                    headline = "$units units to break even",
                    metrics = listOf(ToolResultMetric("Break-Even Revenue", ToolExec.fmt(units * price)))
                )
            }
        ),
        // 13
        UtilityToolDef(
            id = "mth_fuel_cost",
            title = "Trip Fuel Cost & Mileage",
            subtitle = "Calculate fuel required and total trip fuel expense",
            category = ToolCategory.MATH,
            keywords = listOf("fuel", "petrol", "gas", "mileage", "trip"),
            fields = listOf(
                ToolField.NumberField("distKm", "Trip Distance (km)", "240", "240"),
                ToolField.NumberField("kmPerL", "Vehicle Mileage (km/L)", "15", "15"),
                ToolField.NumberField("pricePerL", "Fuel Price / Liter", "1.40", "1.40")
            ),
            execute = { inputs ->
                val dist = ToolExec.num(inputs, "distKm", 240.0).coerceAtLeast(0.0)
                val eff = ToolExec.num(inputs, "kmPerL", 15.0).coerceAtLeast(0.1)
                val price = ToolExec.num(inputs, "pricePerL", 1.40).coerceAtLeast(0.0)
                val liters = dist / eff
                val cost = liters * price
                ToolResultOutput(
                    headline = "Cost: ${ToolExec.fmt(cost)}",
                    metrics = listOf(ToolResultMetric("Fuel Needed", "${ToolExec.fmt(liters)} L"))
                )
            }
        ),
        // 14
        UtilityToolDef(
            id = "mth_speed_distance",
            title = "Speed, Distance & Travel Time",
            subtitle = "Compute ETA travel duration and average speed",
            category = ToolCategory.MATH,
            keywords = listOf("speed", "distance", "eta", "travel", "pace"),
            fields = listOf(
                ToolField.NumberField("dist", "Distance (km)", "150", "150"),
                ToolField.NumberField("speed", "Average Speed (km/h)", "75", "75")
            ),
            execute = { inputs ->
                val d = ToolExec.num(inputs, "dist", 150.0).coerceAtLeast(0.0)
                val s = ToolExec.num(inputs, "speed", 75.0).coerceAtLeast(0.1)
                val secs = ((d / s) * 3600.0).toLong()
                ToolResultOutput(
                    headline = ToolExec.formatDurationSeconds(secs),
                    metrics = listOf(ToolResultMetric("Hours", ToolExec.fmt(d / s)))
                )
            }
        ),
        // 15
        UtilityToolDef(
            id = "mth_ohms_law",
            title = "Ohm's Law (V, I, R, Power)",
            subtitle = "Find Current (A) and Power (W) from Voltage & Resistance",
            category = ToolCategory.MATH,
            keywords = listOf("ohm", "voltage", "current", "resistance", "watts", "electronics"),
            fields = listOf(
                ToolField.NumberField("v", "Voltage (Volts)", "12", "12"),
                ToolField.NumberField("r", "Resistance (Ohms Ω)", "4", "4")
            ),
            execute = { inputs ->
                val v = ToolExec.num(inputs, "v", 12.0)
                val r = ToolExec.num(inputs, "r", 4.0)
                if (r <= 0.0) return@UtilityToolDef ToolExec.err("Resistance must be > 0 Ω")
                val i = v / r
                val p = v * i
                ToolResultOutput(
                    headline = "I = ${ToolExec.fmt(i, 3)} A · P = ${ToolExec.fmt(p)} W"
                )
            }
        ),
        // 16
        UtilityToolDef(
            id = "mth_pythagoras",
            title = "Right Triangle (Pythagoras)",
            subtitle = "Find hypotenuse, area, and perimeter from legs a and b",
            category = ToolCategory.MATH,
            keywords = listOf("triangle", "pythagoras", "hypotenuse", "geometry"),
            fields = listOf(
                ToolField.NumberField("a", "Side a", "3", "3"),
                ToolField.NumberField("b", "Side b", "4", "4")
            ),
            execute = { inputs ->
                val a = ToolExec.num(inputs, "a", 3.0).coerceAtLeast(0.0)
                val b = ToolExec.num(inputs, "b", 4.0).coerceAtLeast(0.0)
                val c = sqrt(a * a + b * b)
                val area = 0.5 * a * b
                ToolResultOutput(
                    headline = "Hypotenuse c = ${ToolExec.fmt(c, 4)}",
                    metrics = listOf(
                        ToolResultMetric("Area", ToolExec.fmt(area)),
                        ToolResultMetric("Perimeter", ToolExec.fmt(a + b + c))
                    )
                )
            }
        ),
        // 17
        UtilityToolDef(
            id = "mth_circle_calc",
            title = "Circle Area & Circumference",
            subtitle = "Compute diameter, circumference, and area from radius",
            category = ToolCategory.MATH,
            keywords = listOf("circle", "radius", "area", "circumference", "pi"),
            fields = listOf(
                ToolField.NumberField("r", "Radius (r)", "7", "7")
            ),
            execute = { inputs ->
                val r = ToolExec.num(inputs, "r", 7.0).coerceAtLeast(0.0)
                val area = PI * r * r
                val circ = 2 * PI * r
                ToolResultOutput(
                    headline = "Area = ${ToolExec.fmt(area, 3)}",
                    metrics = listOf(
                        ToolResultMetric("Circumference", ToolExec.fmt(circ, 3)),
                        ToolResultMetric("Diameter", ToolExec.fmt(2 * r))
                    )
                )
            }
        ),
        // 18
        UtilityToolDef(
            id = "mth_cylinder_volume",
            title = "Cylinder & Tank Volume",
            subtitle = "Find cylinder volume in cubic units and liters",
            category = ToolCategory.MATH,
            keywords = listOf("cylinder", "volume", "tank", "liters", "geometry"),
            fields = listOf(
                ToolField.NumberField("rCm", "Radius (cm)", "10", "10"),
                ToolField.NumberField("hCm", "Height (cm)", "30", "30")
            ),
            execute = { inputs ->
                val r = ToolExec.num(inputs, "rCm", 10.0).coerceAtLeast(0.0)
                val h = ToolExec.num(inputs, "hCm", 30.0).coerceAtLeast(0.0)
                val volCm3 = PI * r * r * h
                val liters = volCm3 / 1000.0
                ToolResultOutput(
                    headline = "${ToolExec.fmt(liters)} Liters",
                    metrics = listOf(ToolResultMetric("Cubic cm", "${ToolExec.fmt(volCm3)} cm³"))
                )
            }
        ),
        // 19
        UtilityToolDef(
            id = "mth_npr_ncr",
            title = "Permutations & Combinations",
            subtitle = "Compute nPr and nCr for probability and discrete math",
            category = ToolCategory.MATH,
            keywords = listOf("permutation", "combination", "npr", "ncr", "probability"),
            fields = listOf(
                ToolField.NumberField("n", "Total Items (n, 1–20)", "10", "10", allowDecimal = false),
                ToolField.NumberField("r", "Chosen Items (r)", "3", "3", allowDecimal = false)
            ),
            execute = { inputs ->
                val n = ToolExec.intVal(inputs, "n", 10).coerceIn(0, 20)
                val r = ToolExec.intVal(inputs, "r", 3).coerceIn(0, n)
                fun fact(k: Int): Double {
                    var res = 1.0
                    for (i in 2..k) res *= i
                    return res
                }
                val npr = fact(n) / fact(n - r)
                val ncr = npr / fact(r)
                ToolResultOutput(
                    headline = "nCr = ${ToolExec.fmt(ncr, 0)} · nPr = ${ToolExec.fmt(npr, 0)}"
                )
            }
        ),
        // 20
        UtilityToolDef(
            id = "mth_random_rng",
            title = "Random Number & Dice Roller",
            subtitle = "Generate random integers in any min–max range or roll dice",
            category = ToolCategory.MATH,
            keywords = listOf("random", "number", "dice", "rng", "coin"),
            fields = listOf(
                ToolField.NumberField("min", "Min", "1", "1", allowDecimal = false),
                ToolField.NumberField("max", "Max", "100", "100", allowDecimal = false),
                ToolField.NumberField("count", "Count (1–10)", "1", "1", allowDecimal = false)
            ),
            actionLabel = "Generate",
            execute = { inputs ->
                val min = ToolExec.intVal(inputs, "min", 1)
                val max = ToolExec.intVal(inputs, "max", 100).coerceAtLeast(min)
                val count = ToolExec.intVal(inputs, "count", 1).coerceIn(1, 10)
                val picks = List(count) { Random.nextInt(min, max + 1) }
                val out = picks.joinToString(", ")
                ToolResultOutput(headline = out, copyText = out)
            }
        )
    )
}
