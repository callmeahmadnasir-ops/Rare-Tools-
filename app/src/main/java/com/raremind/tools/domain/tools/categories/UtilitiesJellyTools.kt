package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.BarcodeSpec
import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

object UtilitiesJellyTools {
    private fun u(id: String, title: String, subtitle: String, kw: List<String>, fields: List<ToolField> = emptyList(), action: String = "Calculate", exec: (Map<String, String>) -> ToolResultOutput) =
        UtilityToolDef(id, title, subtitle, ToolCategory.UTILITIES, kw, fields = fields, actionLabel = action, execute = exec)

    private fun unit(id: String, title: String, subtitle: String, kw: List<String>, factors: LinkedHashMap<String, Double>, defVal: String = "10"): UtilityToolDef {
        val units = factors.keys.toList()
        return u(id, title, subtitle, kw, listOf(ToolField.NumberField("v", "Value", defVal, defVal), ToolField.ChoiceField("f", "From", units, 0), ToolField.ChoiceField("t", "To", units, if (units.size > 1) 1 else 0)), "Convert") { m ->
            val v = ToolExec.num(m, "v", defVal.toDoubleOrNull() ?: 1.0)
            val f = ToolExec.str(m, "f", units.first())
            val t = ToolExec.str(m, "t", units.getOrElse(1) { units.first() })
            val res = (v * (factors[f] ?: 1.0)) / (factors[t] ?: 1.0)
            val txt = "${ToolExec.fmt(res, 4)} $t"
            ToolResultOutput(txt, copyText = ToolExec.fmt(res, 4))
        }
    }

    private fun barcode(id: String, title: String, subtitle: String, formatName: String, sample: String, hint: String) =
        u(id, title, subtitle, listOf("barcode", formatName.lowercase(), "scan"), listOf(ToolField.TextField("c", "Barcode Value ($hint)", sample, sample)), "Generate Barcode") { m ->
            val c = ToolExec.str(m, "c", sample).trim()
            if (c.isEmpty()) return@u ToolExec.err("Enter barcode content")
            ToolResultOutput("$formatName: $c", copyText = c, barcodeSpec = BarcodeSpec(c, formatName))
        }

    val all: List<UtilityToolDef> = listOf(
        // 1 Native QR Flagship
        UtilityToolDef("qr_generator", "QR Code Generator", "Create crisp scannable QR PNGs for URLs, text, Wi-Fi & email", ToolCategory.UTILITIES,
            listOf("qr", "qrcode", "wifi", "url", "png"), kind = ToolKind.QR_GENERATOR_NATIVE),
        // 2..6 Interactive Utility Apps
        UtilityToolDef("util_sci_calc", "Scientific Calculator Pro", "Full expression calculator with trig, logs, powers & roots", ToolCategory.UTILITIES,
            listOf("calculator", "scientific", "sin", "cos", "log"), kind = ToolKind.SCIENTIFIC_CALC),
        UtilityToolDef("util_pomodoro", "Pomodoro Focus Timer", "Live 25m/5m focus & break timer with session counter", ToolCategory.UTILITIES,
            listOf("pomodoro", "timer", "focus", "study"), kind = ToolKind.TIMER_POMODORO),
        UtilityToolDef("util_stopwatch", "Precision Stopwatch & Laps", "Live stopwatch with lap splits", ToolCategory.UTILITIES,
            listOf("stopwatch", "timer", "laps"), kind = ToolKind.TIMER_STOPWATCH),
        UtilityToolDef("util_interval_timer", "Interval & HIIT Timer", "Work/rest rounds countdown for fitness & sprints", ToolCategory.UTILITIES,
            listOf("hiit", "interval", "timer", "workout"), kind = ToolKind.TIMER_INTERVAL),
        UtilityToolDef("util_breathing_guide", "Breathing Pacer (4-7-8 & Box)", "Animated breathing timer for calm focus", ToolCategory.UTILITIES,
            listOf("breathing", "relax", "timer"), kind = ToolKind.TIMER_BREATHING),
        UtilityToolDef("util_tally_counter", "Multi-Click Tally Counter", "Tap-to-count scorekeeper, zikr, reps or inventory counter", ToolCategory.UTILITIES,
            listOf("counter", "tally", "clicker"), kind = ToolKind.TALLY_COUNTER),

        // 8..13 Scannable ZXing Barcode Generators (6 tools)
        barcode("util_barcode_code128", "Code-128 Barcode Generator", "Generate inventory & shipping Code-128 barcodes", "CODE_128", "RARE-2026-88", "Letters & Digits"),
        barcode("util_barcode_ean13", "EAN-13 Retail Barcode Generator", "Generate 12/13-digit European Article retail barcodes", "EAN_13", "5901234123457", "13 Digits"),
        barcode("util_barcode_upca", "UPC-A Product Barcode Generator", "Generate 12-digit North American product barcodes", "UPC_A", "036000291452", "12 Digits"),
        barcode("util_barcode_code39", "Code-39 Asset Barcode Generator", "Generate alphanumeric ID badge & warehouse barcodes", "CODE_39", "ASSET-409", "A-Z, 0-9, -"),
        barcode("util_barcode_datamatrix", "Data Matrix 2D Generator", "Generate compact square 2D industrial Data Matrix codes", "DATA_MATRIX", "ITEM-90421", "Text/ID"),
        barcode("util_barcode_pdf417", "PDF417 Stacked Barcode Generator", "Generate high-capacity 2D PDF417 boarding/ticket codes", "PDF_417", "PASS-RARE-2026", "Text/Data"),

        // 14..31 Comprehensive Unit Converters (18 tools)
        unit("util_len_conv", "Length & Distance Converter", "Convert m, km, cm, mm, inches, feet, yards & miles", listOf("length", "meters", "feet", "miles"),
            linkedMapOf("Meter (m)" to 1.0, "Kilometer (km)" to 1000.0, "Centimeter (cm)" to 0.01, "Millimeter (mm)" to 0.001, "Inch (in)" to 0.0254, "Foot (ft)" to 0.3048, "Yard (yd)" to 0.9144, "Mile (mi)" to 1609.344)),
        unit("util_weight_conv", "Weight & Mass Converter", "Convert kg, g, mg, pounds, ounces & metric tons", listOf("weight", "mass", "kg", "lbs"),
            linkedMapOf("Kilogram (kg)" to 1.0, "Gram (g)" to 0.001, "Milligram (mg)" to 0.000001, "Pound (lb)" to 0.45359237, "Ounce (oz)" to 0.0283495, "Metric Ton" to 1000.0), "70"),
        u("util_temp_conv", "Temperature Converter (°C / °F / K)", "Convert Celsius, Fahrenheit and Kelvin accurately", listOf("temperature", "celsius", "fahrenheit"),
            listOf(ToolField.NumberField("v", "Temperature", "25", "25"), ToolField.ChoiceField("f", "From", listOf("Celsius (°C)", "Fahrenheit (°F)", "Kelvin (K)"), 0)), "Convert") { m ->
            val v = ToolExec.num(m, "v", 25.0)
            val c = when {
                "Fahrenheit" in ToolExec.str(m, "f") -> (v - 32.0) * 5.0 / 9.0
                "Kelvin" in ToolExec.str(m, "f") -> v - 273.15
                else -> v
            }
            val f = c * 9.0 / 5.0 + 32.0
            val k = c + 273.15
            ToolResultOutput("${ToolExec.fmt(c)} °C = ${ToolExec.fmt(f)} °F", metrics = listOf(ToolResultMetric("Kelvin", "${ToolExec.fmt(k)} K")))
        },
        unit("util_area_conv", "Area & Land Unit Converter", "Convert m², ft², acres, hectares, km² & marla", listOf("area", "land", "sqft", "acre", "marla"),
            linkedMapOf("Sq Meter (m²)" to 1.0, "Sq Foot (ft²)" to 0.092903, "Acre" to 4046.856, "Hectare" to 10000.0, "Marla (272.25 ft²)" to 25.29285, "Sq Km" to 1_000_000.0), "1000"),
        unit("util_vol_conv", "Volume & Cooking Converter", "Convert liters, mL, gallons, cups, tbsp & fl oz", listOf("volume", "liter", "cup", "gallon"),
            linkedMapOf("Liter (L)" to 1.0, "Milliliter (mL)" to 0.001, "US Gallon" to 3.78541, "Cup (240 mL)" to 0.24, "Tablespoon" to 0.015, "Fluid Oz" to 0.0295735), "2"),
        unit("util_speed_conv", "Speed Converter", "Convert km/h, mph, m/s & knots", listOf("speed", "kmh", "mph", "knots"),
            linkedMapOf("km/h" to 0.277778, "mph" to 0.44704, "m/s" to 1.0, "Knot" to 0.514444), "100"),
        unit("util_storage_conv", "Digital Storage Converter", "Convert Bytes, KB, MB, GB & TB (binary 1024)", listOf("storage", "mb", "gb", "tb"),
            linkedMapOf("GB" to 1073741824.0, "MB" to 1048576.0, "KB" to 1024.0, "Byte" to 1.0, "TB" to 1099511627776.0), "4"),
        unit("util_bandwidth_conv", "Network Speed Converter", "Convert Mbps, Gbps, MB/s & KB/s", listOf("bandwidth", "mbps", "gbps"),
            linkedMapOf("Mbps" to 1.0, "Gbps" to 1000.0, "MB/s" to 8.0, "KB/s" to 0.008), "100"),
        unit("util_time_conv", "Time Unit Converter", "Convert seconds, minutes, hours, days & weeks", listOf("time", "hours", "minutes"),
            linkedMapOf("Hour" to 3600.0, "Minute" to 60.0, "Second" to 1.0, "Day" to 86400.0, "Week" to 604800.0), "24"),
        unit("util_pressure_conv", "Pressure Converter", "Convert PSI, Bar, kPa, atm & mmHg", listOf("pressure", "psi", "bar"),
            linkedMapOf("Bar" to 100000.0, "PSI" to 6894.76, "kPa" to 1000.0, "atm" to 101325.0), "32"),
        unit("util_energy_conv", "Energy & Calorie Converter", "Convert Joules, kJ, kcal, Wh & kWh", listOf("energy", "kcal", "kwh", "joule"),
            linkedMapOf("kcal" to 4184.0, "kJ" to 1000.0, "Joule" to 1.0, "kWh" to 3_600_000.0), "500"),
        unit("util_power_conv", "Power Converter (W / kW / HP)", "Convert Watts, Kilowatts & Horsepower", listOf("power", "watts", "hp"),
            linkedMapOf("Kilowatt (kW)" to 1000.0, "Watt (W)" to 1.0, "Horsepower (HP)" to 745.7), "150"),
        unit("util_angle_conv", "Angle Converter (Deg / Rad / Grad)", "Convert degrees, radians and gradians", listOf("angle", "degrees", "radians"),
            linkedMapOf("Degree (°)" to 1.0, "Radian (rad)" to 57.2957795, "Gradian" to 0.9), "180"),
        unit("util_freq_conv", "Frequency Converter (Hz / kHz / MHz / GHz)", "Convert Hertz scales for audio & RF", listOf("frequency", "hz", "mhz"),
            linkedMapOf("MHz" to 1_000_000.0, "kHz" to 1000.0, "Hz" to 1.0, "GHz" to 1_000_000_000.0), "2400"),
        unit("util_fuel_conv", "Fuel Economy (L/100km ↔ MPG)", "Convert km/L, MPG (US) & L/100km", listOf("fuel", "mpg", "mileage"),
            linkedMapOf("km/L" to 1.0, "MPG (US)" to 0.425144, "MPG (UK)" to 0.354006), "15"),
        u("util_shoe_size", "Shoe Size Reference (US / EU / UK / CM)", "Convert foot length (cm) to EU, US & UK shoe sizes", listOf("shoe", "size", "eu", "us"),
            listOf(ToolField.NumberField("cm", "Foot Length (cm)", "26.5", "26.5")), "Convert") { m ->
            val cm = ToolExec.num(m, "cm", 26.5).coerceIn(15.0, 34.0)
            val eu = ((cm + 1.5) * 1.5).toInt()
            val usMen = (cm - 18.0).coerceAtLeast(3.0)
            val uk = (usMen - 0.5).coerceAtLeast(2.5)
            ToolResultOutput("EU $eu · US ${ToolExec.fmt(usMen, 1)} · UK ${ToolExec.fmt(uk, 1)}")
        },
        u("util_roman_numeral", "Roman Numeral ↔ Integer Converter", "Convert numbers (1-3999) to Roman numerals or decode", listOf("roman", "numeral"),
            listOf(ToolField.TextField("v", "Number or Roman", "2026", "2026")), "Convert") { m ->
            val raw = ToolExec.str(m, "v").trim().uppercase()
            val asInt = raw.toIntOrNull()
            if (asInt != null) {
                if (asInt !in 1..3999) return@u ToolExec.err("Enter 1 - 3999")
                ToolResultOutput(toRoman(asInt), copyText = toRoman(asInt))
            } else {
                val n = fromRoman(raw) ?: return@u ToolExec.err("Invalid Roman numeral")
                ToolResultOutput("$n", copyText = "$n")
            }
        },
        u("util_fraction_dec", "Decimal to Simplified Fraction", "Convert decimals (e.g. 0.375) into simplified fractions", listOf("fraction", "decimal"),
            listOf(ToolField.NumberField("d", "Decimal", "0.375", "0.375")), "Convert") { m ->
            val d = ToolExec.num(m, "d", 0.375)
            val scale = 10_000L
            val num = kotlin.math.round(d * scale).toLong()
            val g = ToolExec.gcd(num, scale)
            ToolResultOutput("${num / g} / ${scale / g}", copyText = "${num / g}/${scale / g}")
        },

        // 32..55 Math, Finance, Date/Time & Health Calculators (24 tools)
        u("util_percent_calc", "Percentage Change & Value", "Calculate X% of Y and percentage increase/decrease", listOf("percentage", "percent"),
            listOf(ToolField.NumberField("a", "Original / Value A", "120", "120"), ToolField.NumberField("b", "New / Percent B", "150", "150"))) { m ->
            val a = ToolExec.num(m, "a", 120.0)
            val b = ToolExec.num(m, "b", 150.0)
            val chg = if (a != 0.0) ((b - a) / a) * 100.0 else 0.0
            ToolResultOutput("${ToolExec.fmt(chg)}% change", metrics = listOf(ToolResultMetric("B% of A", ToolExec.fmt(a * (b / 100.0)))))
        },
        u("util_rule_of_three", "Rule of Three Proportion Solver", "Solve A is to B as C is to X", listOf("ratio", "proportion"),
            listOf(ToolField.NumberField("a", "A", "4", "4"), ToolField.NumberField("b", "B", "100", "100"), ToolField.NumberField("c", "C", "7", "7"))) { m ->
            val a = ToolExec.num(m, "a", 4.0)
            if (a == 0.0) return@u ToolExec.err("A cannot be 0")
            val x = (ToolExec.num(m, "b", 100.0) * ToolExec.num(m, "c", 7.0)) / a
            ToolResultOutput("X = ${ToolExec.fmt(x, 4)}")
        },
        u("util_compound_interest", "Compound Interest Calculator", "Project investment growth with compounding & contributions", listOf("compound", "interest", "finance"),
            listOf(ToolField.NumberField("p", "Principal", "10000", "10000"), ToolField.NumberField("r", "Annual Rate %", "8", "8"), ToolField.NumberField("y", "Years", "5", "5"))) { m ->
            val p = ToolExec.num(m, "p", 10000.0).coerceAtLeast(0.0)
            val r = ToolExec.num(m, "r", 8.0) / 100.0
            val y = ToolExec.num(m, "y", 5.0).coerceAtLeast(0.0)
            val total = p * (1.0 + r / 12.0).pow(12.0 * y)
            ToolResultOutput(ToolExec.fmt(total), metrics = listOf(ToolResultMetric("Interest", ToolExec.fmt(total - p))))
        },
        u("util_loan_emi", "Loan & Mortgage EMI Calculator", "Compute monthly installment, total payment & interest", listOf("loan", "emi", "mortgage"),
            listOf(ToolField.NumberField("p", "Loan Amount", "500000", "500000"), ToolField.NumberField("r", "Interest %/yr", "10", "10"), ToolField.NumberField("m", "Months", "36", "36", false))) { m ->
            val p = ToolExec.num(m, "p", 500000.0)
            val mr = ToolExec.num(m, "r", 10.0) / 1200.0
            val n = ToolExec.intVal(m, "m", 36).coerceAtLeast(1)
            val emi = if (mr == 0.0) p / n else (p * mr * (1 + mr).pow(n)) / ((1 + mr).pow(n) - 1)
            ToolResultOutput("${ToolExec.fmt(emi)} / mo", metrics = listOf(ToolResultMetric("Total Paid", ToolExec.fmt(emi * n)), ToolResultMetric("Interest", ToolExec.fmt(emi * n - p))))
        },
        u("util_gpa_calc", "GPA / Grade Average Calculator", "Average any list of grades or GPA points (0-4 or 0-100)", listOf("gpa", "grades", "student"),
            listOf(ToolField.TextField("g", "Grades (comma separated)", "3.8, 3.5, 4.0, 3.2", "3.8, 3.5, 4.0, 3.2"))) { m ->
            val nums = ToolExec.numList(ToolExec.str(m, "g"))
            if (nums.isEmpty()) return@u ToolExec.err("Enter grades")
            ToolResultOutput("Average: ${ToolExec.fmt(nums.average())}", metrics = listOf(ToolResultMetric("Count", "${nums.size}"), ToolResultMetric("High", ToolExec.fmt(nums.max()))))
        },
        u("util_final_exam", "Final Exam Score Needed", "Find what score you need on final exam for target grade", listOf("exam", "grade", "student"),
            listOf(ToolField.NumberField("cur", "Current %", "82", "82"), ToolField.NumberField("tgt", "Target %", "90", "90"), ToolField.NumberField("w", "Final Weight %", "30", "30"))) { m ->
            val w = ToolExec.num(m, "w", 30.0).coerceIn(1.0, 99.0) / 100.0
            val need = (ToolExec.num(m, "tgt", 90.0) - ToolExec.num(m, "cur", 82.0) * (1.0 - w)) / w
            ToolResultOutput("Need ${ToolExec.fmt(need, 1)}%")
        },
        u("util_quadratic", "Quadratic Equation Solver (ax²+bx+c)", "Solve real & complex roots with discriminant", listOf("quadratic", "algebra", "roots"),
            listOf(ToolField.NumberField("a", "a", "1", "1"), ToolField.NumberField("b", "b", "-5", "-5"), ToolField.NumberField("c", "c", "6", "6")), "Solve") { m ->
            val a = ToolExec.num(m, "a", 1.0)
            if (a == 0.0) return@u ToolExec.err("a cannot be 0")
            val b = ToolExec.num(m, "b", -5.0)
            val c = ToolExec.num(m, "c", 6.0)
            val d = b * b - 4 * a * c
            if (d >= 0) {
                val x1 = (-b + sqrt(d)) / (2 * a)
                val x2 = (-b - sqrt(d)) / (2 * a)
                ToolResultOutput("x1=${ToolExec.fmt(x1, 3)}, x2=${ToolExec.fmt(x2, 3)}", metrics = listOf(ToolResultMetric("Discriminant", ToolExec.fmt(d))))
            } else {
                val re = -b / (2 * a)
                val im = sqrt(-d) / (2 * a)
                ToolResultOutput("${ToolExec.fmt(re, 2)} ± ${ToolExec.fmt(im, 2)}i")
            }
        },
        u("util_gcd_lcm", "GCD & LCM Calculator", "Find Greatest Common Divisor and Least Common Multiple", listOf("gcd", "lcm", "math"),
            listOf(ToolField.NumberField("a", "A", "24", "24", false), ToolField.NumberField("b", "B", "36", "36", false))) { m ->
            val a = ToolExec.intVal(m, "a", 24).toLong()
            val b = ToolExec.intVal(m, "b", 36).toLong()
            ToolResultOutput("GCD: ${ToolExec.gcd(a, b)} · LCM: ${ToolExec.lcm(a, b)}")
        },
        u("util_prime_factors", "Prime Check & Factorizer", "Check primality and list all prime factors", listOf("prime", "factors", "math"),
            listOf(ToolField.NumberField("n", "Integer", "360", "360", false)), "Factorize") { m ->
            var n = ToolExec.str(m, "n").trim().toLongOrNull() ?: return@u ToolExec.err("Enter integer >= 2")
            if (n < 2) return@u ToolExec.err("Enter integer >= 2")
            val orig = n
            val factors = mutableListOf<Long>()
            var f = 2L
            while (f * f <= n) {
                while (n % f == 0L) { factors.add(f); n /= f }
                f++
            }
            if (n > 1) factors.add(n)
            ToolResultOutput(if (factors.size == 1) "$orig is PRIME" else "$orig = ${factors.joinToString(" × ")}")
        },
        u("util_triangle_solver", "Pythagorean & Triangle Solver", "Find hypotenuse, area & perimeter from legs a & b", listOf("triangle", "geometry", "hypotenuse"),
            listOf(ToolField.NumberField("a", "Leg a", "3", "3"), ToolField.NumberField("b", "Leg b", "4", "4"))) { m ->
            val a = ToolExec.num(m, "a", 3.0).coerceAtLeast(0.0)
            val b = ToolExec.num(m, "b", 4.0).coerceAtLeast(0.0)
            val c = sqrt(a * a + b * b)
            ToolResultOutput("c = ${ToolExec.fmt(c, 4)}", metrics = listOf(ToolResultMetric("Area", ToolExec.fmt(0.5 * a * b)), ToolResultMetric("Perimeter", ToolExec.fmt(a + b + c))))
        },
        u("util_circle_calc", "Circle Area & Circumference", "Calculate radius, diameter, circumference & area", listOf("circle", "pi", "geometry"),
            listOf(ToolField.NumberField("r", "Radius", "10", "10"))) { m ->
            val r = ToolExec.num(m, "r", 10.0).coerceAtLeast(0.0)
            ToolResultOutput("Area: ${ToolExec.fmt(PI * r * r)}", metrics = listOf(ToolResultMetric("Circumference", ToolExec.fmt(2 * PI * r)), ToolResultMetric("Diameter", ToolExec.fmt(2 * r))))
        },
        u("util_bmi_calc", "BMI Health Calculator", "Calculate Body Mass Index and category from height & weight", listOf("bmi", "health", "weight"),
            listOf(ToolField.NumberField("kg", "Weight (kg)", "70", "70"), ToolField.NumberField("cm", "Height (cm)", "175", "175"))) { m ->
            val kg = ToolExec.num(m, "kg", 70.0)
            val hm = ToolExec.num(m, "cm", 175.0).coerceAtLeast(10.0) / 100.0
            val bmi = kg / (hm * hm)
            val cat = when { bmi < 18.5 -> "Underweight"; bmi < 25 -> "Normal"; bmi < 30 -> "Overweight"; else -> "Obese" }
            ToolResultOutput("${ToolExec.fmt(bmi, 1)} ($cat)")
        },
        u("util_bmr_calories", "Daily Calorie / TDEE Estimator", "Estimate BMR & daily maintenance calories", listOf("calories", "bmr", "tdee", "fitness"),
            listOf(ToolField.NumberField("kg", "Weight (kg)", "70", "70"), ToolField.NumberField("cm", "Height (cm)", "175", "175"), ToolField.NumberField("age", "Age", "26", "26", false), ToolField.ChoiceField("g", "Sex", listOf("Male", "Female"), 0))) { m ->
            val offset = if (ToolExec.str(m, "g") == "Female") -161.0 else 5.0
            val bmr = 10 * ToolExec.num(m, "kg", 70.0) + 6.25 * ToolExec.num(m, "cm", 175.0) - 5 * ToolExec.num(m, "age", 26.0) + offset
            ToolResultOutput("BMR: ${bmr.toInt()} kcal/day", metrics = listOf(ToolResultMetric("Light Active", "${(bmr * 1.375).toInt()}"), ToolResultMetric("Moderate", "${(bmr * 1.55).toInt()}")))
        },
        u("util_water_calc", "Daily Water Intake Planner", "Recommended daily liters & glasses by weight + exercise", listOf("water", "hydration"),
            listOf(ToolField.NumberField("kg", "Weight (kg)", "70", "70"), ToolField.NumberField("ex", "Exercise (min)", "30", "30", false))) { m ->
            val l = ToolExec.num(m, "kg", 70.0) * 0.033 + (ToolExec.num(m, "ex", 30.0) / 30.0) * 0.35
            ToolResultOutput("${ToolExec.fmt(l)} L / day", metrics = listOf(ToolResultMetric("250ml Glasses", "${ceil(l / 0.25).toInt()}")))
        },
        u("util_age_calc", "Exact Age & Days Alive Calculator", "Compute exact years, months, days from birth date", listOf("age", "birthday", "date"),
            listOf(ToolField.TextField("dob", "Birth Date (YYYY-MM-DD)", "2000-05-15", "2000-05-15"))) { m ->
            val dob = runCatching { LocalDate.parse(ToolExec.str(m, "dob").trim()) }.getOrElse { return@u ToolExec.err("Use YYYY-MM-DD") }
            val today = LocalDate.now()
            val p = java.time.Period.between(dob, today)
            val totalDays = ChronoUnit.DAYS.between(dob, today)
            ToolResultOutput("${p.years}y ${p.months}m ${p.days}d", metrics = listOf(ToolResultMetric("Days Alive", "$totalDays")))
        },
        u("util_date_diff", "Date Difference & Countdown", "Count exact days & weeks between two YYYY-MM-DD dates", listOf("date", "days", "countdown"),
            listOf(ToolField.TextField("a", "Start Date", "2026-01-01", "2026-01-01"), ToolField.TextField("b", "End Date", "2026-12-31", "2026-12-31"))) { m ->
            val d1 = runCatching { LocalDate.parse(ToolExec.str(m, "a").trim()) }.getOrElse { return@u ToolExec.err("Use YYYY-MM-DD") }
            val d2 = runCatching { LocalDate.parse(ToolExec.str(m, "b").trim()) }.getOrElse { return@u ToolExec.err("Use YYYY-MM-DD") }
            val days = ChronoUnit.DAYS.between(d1, d2)
            ToolResultOutput("$days days (${ToolExec.fmt(days / 7.0, 1)} weeks)")
        },
        u("util_world_clock", "World Time Zone Snapshot", "Compare UTC, London, New York, Dubai, Karachi & Tokyo now", listOf("world", "clock", "timezone"),
            emptyList(), "Refresh Clocks") {
            val fmt = DateTimeFormatter.ofPattern("EEE HH:mm")
            val now = Instant.now()
            val zones = listOf("UTC" to "UTC", "London" to "Europe/London", "New York" to "America/New_York", "Dubai" to "Asia/Dubai", "Karachi" to "Asia/Karachi", "Tokyo" to "Asia/Tokyo")
            val detail = zones.joinToString("\n") { (label, z) -> "$label: ${now.atZone(ZoneId.of(z)).format(fmt)}" }
            ToolResultOutput("UTC ${now.atZone(ZoneId.of("UTC")).format(fmt)}", detailText = detail, copyText = detail)
        },
        u("util_dice_roller", "Dice & Coin Flip Simulator", "Roll D6/D20 RPG dice or flip a fair coin", listOf("dice", "coin", "random"),
            listOf(ToolField.NumberField("sides", "Dice Sides (2=Coin, 6, 20)", "6", "6", false), ToolField.NumberField("rolls", "Count (1-10)", "2", "2", false)), "Roll") { m ->
            val sides = ToolExec.intVal(m, "sides", 6).coerceIn(2, 100)
            val rolls = ToolExec.intVal(m, "rolls", 2).coerceIn(1, 10)
            val res = List(rolls) { Random.nextInt(1, sides + 1) }
            val lbl = if (sides == 2) res.joinToString(", ") { if (it == 1) "Heads" else "Tails" } else res.joinToString(", ")
            ToolResultOutput(lbl, metrics = if (sides > 2) listOf(ToolResultMetric("Sum", "${res.sum()}")) else emptyList())
        },
        u("util_rng_range", "Random Number Generator", "Generate random integers between Min and Max", listOf("random", "number", "rng"),
            listOf(ToolField.NumberField("min", "Min", "1", "1", false), ToolField.NumberField("max", "Max", "100", "100", false), ToolField.NumberField("cnt", "Count", "5", "5", false)), "Generate") { m ->
            val lo = ToolExec.intVal(m, "min", 1)
            val hi = ToolExec.intVal(m, "max", 100).coerceAtLeast(lo)
            val cnt = ToolExec.intVal(m, "cnt", 5).coerceIn(1, 25)
            val vals = List(cnt) { Random.nextInt(lo, hi + 1) }
            ToolResultOutput(vals.first().toString(), detailText = vals.joinToString(", "), copyText = vals.joinToString(", "))
        },
        u("util_wheel_picker", "Random Winner & Choice Picker", "Pick randomly from comma or newline-separated choices", listOf("picker", "winner", "choice"),
            listOf(ToolField.TextField("items", "Options", "Option A, Option B, Option C, Option D", "Option A, Option B, Option C, Option D", false, 3)), "Pick Winner") { m ->
            val list = ToolExec.str(m, "items").split(",", "\n", ";").map { it.trim() }.filter { it.isNotEmpty() }
            if (list.isEmpty()) return@u ToolExec.err("Enter options")
            val pick = list[Random.nextInt(list.size)]
            ToolResultOutput(pick, copyText = pick)
        },
        u("util_sleep_cycles", "Sleep Cycle Wake-Up Times", "Calculate ideal 90-minute REM cycle alarm times", listOf("sleep", "alarm", "cycle"),
            listOf(ToolField.NumberField("h", "Bedtime Hour (0-23)", "23", "23", false), ToolField.NumberField("min", "Minute", "0", "0", false))) { m ->
            val start = ToolExec.intVal(m, "h", 23).coerceIn(0, 23) * 60 + ToolExec.intVal(m, "min", 0).coerceIn(0, 59) + 15
            val list = listOf(4, 5, 6).map { c ->
                val w = (start + c * 90) % 1440
                "$c cycles (${c * 1.5}h) -> %02d:%02d".format(w / 60, w % 60)
            }
            ToolResultOutput(list[1], detailText = list.joinToString("\n"), copyText = list.joinToString("\n"))
        },
        u("util_tip_split", "Tip & Restaurant Bill Splitter", "Split bill + tip evenly across any number of people", listOf("tip", "bill", "split"),
            listOf(ToolField.NumberField("b", "Bill", "100", "100"), ToolField.NumberField("t", "Tip %", "15", "15"), ToolField.NumberField("p", "People", "4", "4", false))) { m ->
            val total = ToolExec.num(m, "b", 100.0) * (1.0 + ToolExec.num(m, "t", 15.0) / 100.0)
            val people = ToolExec.intVal(m, "p", 4).coerceAtLeast(1)
            ToolResultOutput("${ToolExec.fmt(total / people)} / person", metrics = listOf(ToolResultMetric("Total", ToolExec.fmt(total))))
        },
        u("util_electricity_cost", "Appliance Electricity Cost Calc", "Estimate kWh and monthly power bill for any device", listOf("electricity", "watts", "kwh"),
            listOf(ToolField.NumberField("w", "Watts", "1500", "1500"), ToolField.NumberField("hrs", "Hours / Day", "4", "4"), ToolField.NumberField("rate", "Cost / kWh", "0.18", "0.18"))) { m ->
            val kwhDay = (ToolExec.num(m, "w", 1500.0) * ToolExec.num(m, "hrs", 4.0)) / 1000.0
            val monthCost = kwhDay * 30.0 * ToolExec.num(m, "rate", 0.18)
            ToolResultOutput("${ToolExec.fmt(monthCost)} / month", metrics = listOf(ToolResultMetric("Monthly kWh", ToolExec.fmt(kwhDay * 30.0))))
        },
        u("util_download_eta", "Download Time & ETA Calculator", "Calculate download time from file size (GB/MB) & Mbps", listOf("download", "eta", "mbps"),
            listOf(ToolField.NumberField("mb", "File Size (MB)", "2500", "2500"), ToolField.NumberField("mbps", "Speed (Mbps)", "50", "50"))) { m ->
            val sec = ((ToolExec.num(m, "mb", 2500.0) * 8.0) / ToolExec.num(m, "mbps", 50.0).coerceAtLeast(0.1)).toLong()
            ToolResultOutput(ToolExec.formatDurationSeconds(sec))
        },

        // 56..74 Extra Everyday Physics, Geometry, Finance & Chemistry Utilities (19 tools -> total 74)
        u("util_ohms_law", "Ohm's Law (V / I / R / P) Calculator", "Compute Resistance and Power from Voltage & Current", listOf("ohm", "voltage", "current", "electronics"),
            listOf(ToolField.NumberField("v", "Voltage (V)", "12", "12"), ToolField.NumberField("i", "Current (A)", "2", "2"))) { m ->
            val v = ToolExec.num(m, "v", 12.0)
            val i = ToolExec.num(m, "i", 2.0).coerceAtLeast(0.0001)
            ToolResultOutput("R = ${ToolExec.fmt(v / i)} Ω · P = ${ToolExec.fmt(v * i)} W")
        },
        u("util_resistor_color", "4-Band Resistor Color Value Calc", "Decode Ohms from Band 1, Band 2 & Multiplier", listOf("resistor", "electronics", "ohm"),
            listOf(ToolField.NumberField("b1", "Band 1 (0-9)", "4", "4", false), ToolField.NumberField("b2", "Band 2 (0-9)", "7", "7", false), ToolField.NumberField("mul", "MultiplierZeros (0-6)", "2", "2", false))) { m ->
            val ohms = (ToolExec.intVal(m, "b1", 4).coerceIn(0, 9) * 10 + ToolExec.intVal(m, "b2", 7).coerceIn(0, 9)) * 10.0.pow(ToolExec.intVal(m, "mul", 2).coerceIn(0, 6))
            ToolResultOutput(if (ohms >= 1000) "${ToolExec.fmt(ohms / 1000.0)} kΩ" else "${ohms.toInt()} Ω")
        },
        u("util_battery_life", "Battery Runtime Estimator", "Estimate hours from mAh capacity & load mA", listOf("battery", "mah", "runtime"),
            listOf(ToolField.NumberField("mah", "Battery (mAh)", "5000", "5000"), ToolField.NumberField("load", "Load (mA)", "450", "450"))) { m ->
            val hrs = (ToolExec.num(m, "mah", 5000.0) * 0.85) / ToolExec.num(m, "load", 450.0).coerceAtLeast(1.0)
            ToolResultOutput("${ToolExec.fmt(hrs, 1)} hrs (85% eff.)")
        },
        u("util_pace_calc", "Running Pace & Finish Time Calc", "Calculate min/km & min/mile pace from distance & minutes", listOf("pace", "running", "km", "mile"),
            listOf(ToolField.NumberField("km", "Distance (km)", "5", "5"), ToolField.NumberField("mins", "Time (minutes)", "25", "25"))) { m ->
            val km = ToolExec.num(m, "km", 5.0).coerceAtLeast(0.1)
            val mins = ToolExec.num(m, "mins", 25.0)
            ToolResultOutput("${ToolExec.fmt(mins / km)} min/km", metrics = listOf(ToolResultMetric("Speed", "${ToolExec.fmt(km / (mins / 60.0))} km/h")))
        },
        u("util_ideal_gas", "Ideal Gas Law (PV = nRT) Solver", "Calculate Pressure in kPa from n, T(K) & V(L)", listOf("chemistry", "gas", "physics"),
            listOf(ToolField.NumberField("n", "Moles (n)", "1", "1"), ToolField.NumberField("t", "Temp (K)", "298.15", "298.15"), ToolField.NumberField("v", "Volume (L)", "22.4", "22.4"))) { m ->
            val p = (ToolExec.num(m, "n", 1.0) * 8.31446 * ToolExec.num(m, "t", 298.15)) / ToolExec.num(m, "v", 22.4).coerceAtLeast(0.01)
            ToolResultOutput("${ToolExec.fmt(p)} kPa")
        },
        u("util_kinetic_energy", "Kinetic Energy (½mv²) Calc", "Compute Joules from mass (kg) & velocity (m/s)", listOf("physics", "energy", "velocity"),
            listOf(ToolField.NumberField("m", "Mass (kg)", "10", "10"), ToolField.NumberField("v", "Velocity (m/s)", "15", "15"))) { m ->
            val ke = 0.5 * ToolExec.num(m, "m", 10.0) * ToolExec.num(m, "v", 15.0).pow(2)
            ToolResultOutput("${ToolExec.fmt(ke)} J")
        },
        u("util_sphere_vol", "Sphere Volume & Surface Area", "Compute 3D sphere metrics from radius r", listOf("sphere", "volume", "3d"),
            listOf(ToolField.NumberField("r", "Radius", "5", "5"))) { m ->
            val r = ToolExec.num(m, "r", 5.0).coerceAtLeast(0.0)
            ToolResultOutput("Vol: ${ToolExec.fmt((4.0 / 3.0) * PI * r.pow(3))}", metrics = listOf(ToolResultMetric("Surface", ToolExec.fmt(4 * PI * r * r))))
        },
        u("util_cylinder_vol", "Cylinder Volume & Area", "Compute tank or pipe volume from radius & height", listOf("cylinder", "volume", "tank"),
            listOf(ToolField.NumberField("r", "Radius", "3", "3"), ToolField.NumberField("h", "Height", "10", "10"))) { m ->
            val r = ToolExec.num(m, "r", 3.0)
            val h = ToolExec.num(m, "h", 10.0)
            ToolResultOutput("Vol: ${ToolExec.fmt(PI * r * r * h)}", metrics = listOf(ToolResultMetric("Surface", ToolExec.fmt(2 * PI * r * (r + h)))))
        },
        u("util_trig_calc", "Trigonometry (sin / cos / tan)", "Compute sin, cos & tan for any angle in degrees", listOf("trig", "sin", "cos", "tan"),
            listOf(ToolField.NumberField("deg", "Angle (°)", "45", "45"))) { m ->
            val rad = Math.toRadians(ToolExec.num(m, "deg", 45.0))
            ToolResultOutput("sin=${ToolExec.fmt(sin(rad), 4)} · cos=${ToolExec.fmt(cos(rad), 4)}", metrics = listOf(ToolResultMetric("tan", ToolExec.fmt(tan(rad), 4))))
        },
        u("util_log_calc", "Logarithm (ln, log10, log2)", "Compute natural log, base-10 & base-2 logarithms", listOf("log", "math"),
            listOf(ToolField.NumberField("x", "Value (> 0)", "64", "64"))) { m ->
            val x = ToolExec.num(m, "x", 64.0).coerceAtLeast(0.0001)
            ToolResultOutput("log2=${ToolExec.fmt(ln(x) / ln(2.0), 4)}", metrics = listOf(ToolResultMetric("log10", ToolExec.fmt(kotlin.math.log10(x), 4)), ToolResultMetric("ln", ToolExec.fmt(ln(x), 4))))
        },
        u("util_factorial_comb", "Factorial, nPr & nCr Calculator", "Compute n!, permutations (nPr) and combinations (nCr)", listOf("factorial", "ncr", "npr"),
            listOf(ToolField.NumberField("n", "n (0-20)", "10", "10", false), ToolField.NumberField("r", "r (0-n)", "3", "3", false))) { m ->
            val n = ToolExec.intVal(m, "n", 10).coerceIn(0, 20)
            val r = ToolExec.intVal(m, "r", 3).coerceIn(0, n)
            fun fact(k: Int): Long { var res = 1L; for (i in 2..k) res *= i; return res }
            val npr = fact(n) / fact(n - r)
            val ncr = npr / fact(r)
            ToolResultOutput("nCr = $ncr · nPr = $npr", metrics = listOf(ToolResultMetric("$n!", "${fact(n)}")))
        },
        u("util_slope_dist", "2D Line Slope & Distance", "Find Euclidean distance, slope & midpoint between (x1,y1) & (x2,y2)", listOf("slope", "distance", "geometry"),
            listOf(ToolField.NumberField("x1", "x1", "1", "1"), ToolField.NumberField("y1", "y1", "2", "2"), ToolField.NumberField("x2", "x2", "4", "4"), ToolField.NumberField("y2", "y2", "6", "6"))) { m ->
            val x1 = ToolExec.num(m, "x1", 1.0); val y1 = ToolExec.num(m, "y1", 2.0)
            val x2 = ToolExec.num(m, "x2", 4.0); val y2 = ToolExec.num(m, "y2", 6.0)
            val dist = sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
            val slope = if (x2 != x1) ToolExec.fmt((y2 - y1) / (x2 - x1), 3) else "Undefined"
            ToolResultOutput("Dist: ${ToolExec.fmt(dist, 3)} · Slope: $slope")
        },
        u("util_paint_wall", "Wall Paint & Tile Estimator", "Calculate paint liters & tiles needed for wall dimensions", listOf("paint", "tile", "room"),
            listOf(ToolField.NumberField("area", "Area (sq m)", "45", "45"), ToolField.NumberField("coats", "Coats", "2", "2", false))) { m ->
            val l = (ToolExec.num(m, "area", 45.0) * ToolExec.intVal(m, "coats", 2)) / 10.0
            ToolResultOutput("${ToolExec.fmt(l, 1)} Liters paint (~10 m²/L)")
        },
        u("util_unit_price", "Grocery Best-Deal Comparator", "Compare two pack prices per 100g/ml/unit", listOf("grocery", "unit price", "deal"),
            listOf(ToolField.NumberField("p1", "A Price", "4.5", "4.5"), ToolField.NumberField("q1", "A Size", "500", "500"), ToolField.NumberField("p2", "B Price", "7.8", "7.8"), ToolField.NumberField("q2", "B Size", "1000", "1000"))) { m ->
            val u1 = ToolExec.num(m, "p1", 4.5) / ToolExec.num(m, "q1", 500.0).coerceAtLeast(0.01)
            val u2 = ToolExec.num(m, "p2", 7.8) / ToolExec.num(m, "q2", 1000.0).coerceAtLeast(0.01)
            val msg = if (u1 < u2) "Option A is cheaper" else if (u2 < u1) "Option B is cheaper" else "Same unit price"
            ToolResultOutput(msg, metrics = listOf(ToolResultMetric("A/100", ToolExec.fmt(u1 * 100)), ToolResultMetric("B/100", ToolExec.fmt(u2 * 100))))
        },
        u("util_fuel_trip", "Road Trip Fuel Cost Estimator", "Estimate fuel liters and trip cost from distance & mileage", listOf("fuel", "trip", "gas"),
            listOf(ToolField.NumberField("km", "Distance (km)", "320", "320"), ToolField.NumberField("kml", "Mileage (km/L)", "14", "14"), ToolField.NumberField("price", "Fuel Price / L", "260", "260"))) { m ->
            val liters = ToolExec.num(m, "km", 320.0) / ToolExec.num(m, "kml", 14.0).coerceAtLeast(0.1)
            ToolResultOutput("Cost: ${ToolExec.fmt(liters * ToolExec.num(m, "price", 260.0))}", metrics = listOf(ToolResultMetric("Fuel", "${ToolExec.fmt(liters)} L")))
        },
        u("util_caffeine_rem", "Caffeine Half-Life Estimator", "Estimate active mg of caffeine remaining after N hours", listOf("caffeine", "coffee", "sleep"),
            listOf(ToolField.NumberField("mg", "Initial mg", "150", "150"), ToolField.NumberField("hrs", "Hours Elapsed", "5", "5"))) { m ->
            val rem = ToolExec.num(m, "mg", 150.0) * 0.5.pow(ToolExec.num(m, "hrs", 5.0) / 5.0)
            ToolResultOutput("${ToolExec.fmt(rem, 1)} mg active")
        },
        u("util_heart_zones", "Target Heart Rate Training Zones", "Calculate Max HR and 5 cardio fat-burn/peak zones", listOf("heart rate", "fitness", "cardio"),
            listOf(ToolField.NumberField("age", "Age", "26", "26", false))) { m ->
            val maxHr = (220 - ToolExec.intVal(m, "age", 26).coerceIn(10, 95))
            val d = "Zone 2 (Fat Burn 60-70%): ${(maxHr * 0.6).toInt()}-${(maxHr * 0.7).toInt()} bpm\nZone 3 (Aerobic 70-80%): ${(maxHr * 0.7).toInt()}-${(maxHr * 0.8).toInt()} bpm\nZone 4 (Threshold 80-90%): ${(maxHr * 0.8).toInt()}-${(maxHr * 0.9).toInt()} bpm"
            ToolResultOutput("Max HR: $maxHr bpm", detailText = d)
        },
        u("util_discount_after_tax", "Discount + Sales Tax Calculator", "Calculate final checkout total after % off and tax", listOf("discount", "tax", "shopping"),
            listOf(ToolField.NumberField("p", "Price", "100", "100"), ToolField.NumberField("disc", "Discount %", "20", "20"), ToolField.NumberField("tax", "Tax %", "8", "8"))) { m ->
            val p = ToolExec.num(m, "p", 100.0)
            val afterDisc = p * (1.0 - ToolExec.num(m, "disc", 20.0) / 100.0)
            val total = afterDisc * (1.0 + ToolExec.num(m, "tax", 8.0) / 100.0)
            ToolResultOutput("Final: ${ToolExec.fmt(total)}", metrics = listOf(ToolResultMetric("Saved", ToolExec.fmt(p - afterDisc))))
        },
        u("util_work_eta", "Project Task Time Estimator (PERT)", "Compute weighted PERT estimate (O + 4M + P) / 6", listOf("pert", "project", "estimate"),
            listOf(ToolField.NumberField("o", "Optimistic (hrs)", "4", "4"), ToolField.NumberField("m", "Most Likely", "8", "8"), ToolField.NumberField("p", "Pessimistic", "16", "16"))) { m ->
            val est = (ToolExec.num(m, "o", 4.0) + 4.0 * ToolExec.num(m, "m", 8.0) + ToolExec.num(m, "p", 16.0)) / 6.0
            ToolResultOutput("${ToolExec.fmt(est, 1)} hours")
        }
    )

    private fun toRoman(num: Int): String {
        val vals = intArrayOf(1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1)
        val syms = arrayOf("M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I")
        var n = num
        val sb = StringBuilder()
        for (i in vals.indices) {
            while (n >= vals[i]) { n -= vals[i]; sb.append(syms[i]) }
        }
        return sb.toString()
    }

    private fun fromRoman(s: String): Int? {
        val map = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50, 'C' to 100, 'D' to 500, 'M' to 1000)
        if (s.isEmpty() || s.any { it !in map }) return null
        var total = 0
        for (i in s.indices) {
            val cur = map.getValue(s[i])
            val next = if (i + 1 < s.length) map.getValue(s[i + 1]) else 0
            total += if (cur < next) -cur else cur
        }
        return total
    }
}
