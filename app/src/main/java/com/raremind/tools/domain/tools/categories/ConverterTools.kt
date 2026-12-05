package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object ConverterTools {
    private fun unitTool(
        id: String,
        title: String,
        subtitle: String,
        keywords: List<String>,
        factorsToBase: LinkedHashMap<String, Double>,
        defaultVal: String = "1"
    ): UtilityToolDef {
        val units = factorsToBase.keys.toList()
        return UtilityToolDef(
            id = id,
            title = title,
            subtitle = subtitle,
            category = ToolCategory.CONVERTERS,
            keywords = keywords,
            fields = listOf(
                ToolField.NumberField("val", "Value", defaultVal, defaultVal),
                ToolField.ChoiceField("from", "From Unit", units, 0),
                ToolField.ChoiceField("to", "To Unit", units, if (units.size > 1) 1 else 0)
            ),
            execute = { inputs ->
                val v = ToolExec.num(inputs, "val", defaultVal.toDoubleOrNull() ?: 1.0)
                val from = ToolExec.str(inputs, "from", units.first())
                val to = ToolExec.str(inputs, "to", units.getOrElse(1) { units.first() })
                val fFactor = factorsToBase[from] ?: 1.0
                val tFactor = factorsToBase[to] ?: 1.0
                val out = (v * fFactor) / tFactor
                val formatted = "${ToolExec.fmt(out, 4)} $to"
                ToolResultOutput(headline = formatted, copyText = ToolExec.fmt(out, 4))
            }
        )
    }

    val all: List<UtilityToolDef> = listOf(
        // 1
        unitTool(
            id = "cnv_length",
            title = "Length Converter",
            subtitle = "Meters, Kilometers, Miles, Feet, Inches & Centimeters",
            keywords = listOf("length", "meter", "km", "mile", "feet", "inch", "cm"),
            factorsToBase = linkedMapOf(
                "Meter (m)" to 1.0,
                "Kilometer (km)" to 1000.0,
                "Centimeter (cm)" to 0.01,
                "Millimeter (mm)" to 0.001,
                "Inch (in)" to 0.0254,
                "Foot (ft)" to 0.3048,
                "Mile (mi)" to 1609.344
            ),
            defaultVal = "100"
        ),
        // 2
        unitTool(
            id = "cnv_weight",
            title = "Weight & Mass Converter",
            subtitle = "Kilograms, Grams, Pounds, Ounces & Metric Tons",
            keywords = listOf("weight", "mass", "kg", "pound", "lbs", "grams", "ounce"),
            factorsToBase = linkedMapOf(
                "Kilogram (kg)" to 1.0,
                "Pound (lb)" to 0.45359237,
                "Gram (g)" to 0.001,
                "Ounce (oz)" to 0.0283495231,
                "Metric Ton (t)" to 1000.0
            ),
            defaultVal = "70"
        ),
        // 3
        UtilityToolDef(
            id = "cnv_temperature",
            title = "Temperature Converter",
            subtitle = "Convert Celsius, Fahrenheit & Kelvin accurately",
            category = ToolCategory.CONVERTERS,
            keywords = listOf("temperature", "celsius", "fahrenheit", "kelvin", "weather"),
            fields = listOf(
                ToolField.NumberField("val", "Temperature", "25", "25"),
                ToolField.ChoiceField("from", "From", listOf("Celsius (°C)", "Fahrenheit (°F)", "Kelvin (K)"), 0)
            ),
            execute = { inputs ->
                val v = ToolExec.num(inputs, "val", 25.0)
                val from = ToolExec.str(inputs, "from", "Celsius (°C)")
                val c = when {
                    from.startsWith("Fahrenheit") -> (v - 32.0) * 5.0 / 9.0
                    from.startsWith("Kelvin") -> v - 273.15
                    else -> v
                }
                val f = c * 9.0 / 5.0 + 32.0
                val k = c + 273.15
                ToolResultOutput(
                    headline = "${ToolExec.fmt(c)} °C / ${ToolExec.fmt(f)} °F",
                    metrics = listOf(ToolResultMetric("Kelvin", "${ToolExec.fmt(k)} K"))
                )
            }
        ),
        // 4
        unitTool(
            id = "cnv_area",
            title = "Area & Land Converter",
            subtitle = "Sq Meters, Sq Feet, Acres, Hectares & Kanal/Marla",
            keywords = listOf("area", "land", "sqft", "acre", "hectare", "marla"),
            factorsToBase = linkedMapOf(
                "Sq Meter (m²)" to 1.0,
                "Sq Foot (ft²)" to 0.09290304,
                "Acre" to 4046.8564224,
                "Hectare (ha)" to 10000.0,
                "Marla (272.25 ft²)" to 25.29285264,
                "Sq Kilometer (km²)" to 1_000_000.0
            ),
            defaultVal = "1000"
        ),
        // 5
        unitTool(
            id = "cnv_volume",
            title = "Liquid Volume Converter",
            subtitle = "Liters, Milliliters, US Gallons, Cups & Fluid Ounces",
            keywords = listOf("volume", "liter", "ml", "gallon", "cup", "cooking"),
            factorsToBase = linkedMapOf(
                "Liter (L)" to 1.0,
                "Milliliter (mL)" to 0.001,
                "US Gallon" to 3.785411784,
                "Cup (240 mL)" to 0.24,
                "Fluid Oz (fl oz)" to 0.02957353
            ),
            defaultVal = "2"
        ),
        // 6
        unitTool(
            id = "cnv_speed",
            title = "Speed Converter",
            subtitle = "km/h, mph, m/s & Knots",
            keywords = listOf("speed", "kmh", "mph", "knots", "velocity"),
            factorsToBase = linkedMapOf(
                "km/h" to 0.277777778,
                "mph" to 0.44704,
                "m/s" to 1.0,
                "Knot" to 0.514444444
            ),
            defaultVal = "100"
        ),
        // 7
        unitTool(
            id = "cnv_data_storage",
            title = "Data Storage (KB / MB / GB / TB)",
            subtitle = "Convert binary storage sizes cleanly",
            keywords = listOf("storage", "kb", "mb", "gb", "tb", "bytes"),
            factorsToBase = linkedMapOf(
                "GB" to 1024.0 * 1024.0 * 1024.0,
                "MB" to 1024.0 * 1024.0,
                "KB" to 1024.0,
                "TB" to 1024.0 * 1024.0 * 1024.0 * 1024.0,
                "Bytes" to 1.0
            ),
            defaultVal = "4"
        ),
        // 8
        unitTool(
            id = "cnv_bandwidth",
            title = "Internet Speed (Mbps ↔ MB/s)",
            subtitle = "Convert ISP Mbps/Gbps into real download MB/s speeds",
            keywords = listOf("bandwidth", "mbps", "mb/s", "internet", "download"),
            factorsToBase = linkedMapOf(
                "Mbps" to 1.0,
                "MB/s" to 8.0,
                "Gbps" to 1000.0,
                "KB/s" to 0.008
            ),
            defaultVal = "100"
        ),
        // 9
        unitTool(
            id = "cnv_time",
            title = "Time Duration Converter",
            subtitle = "Seconds, Minutes, Hours, Days & Weeks",
            keywords = listOf("time", "hours", "minutes", "seconds", "days", "weeks"),
            factorsToBase = linkedMapOf(
                "Hours" to 3600.0,
                "Minutes" to 60.0,
                "Seconds" to 1.0,
                "Days" to 86400.0,
                "Weeks" to 604800.0
            ),
            defaultVal = "24"
        ),
        // 10
        unitTool(
            id = "cnv_pressure",
            title = "Pressure Converter (PSI / Bar / kPa)",
            subtitle = "Convert tire PSI, Bar, Atmospheres & Pascals",
            keywords = listOf("pressure", "psi", "bar", "atm", "kpa", "tire"),
            factorsToBase = linkedMapOf(
                "PSI" to 6894.757,
                "Bar" to 100000.0,
                "kPa" to 1000.0,
                "atm" to 101325.0
            ),
            defaultVal = "32"
        ),
        // 11
        unitTool(
            id = "cnv_energy",
            title = "Energy (kcal / Joule / kWh)",
            subtitle = "Convert food Calories (kcal), Joules, and Watt-hours",
            keywords = listOf("energy", "calories", "kcal", "joule", "kwh"),
            factorsToBase = linkedMapOf(
                "kcal (Food Cal)" to 4184.0,
                "kJ (Kilojoule)" to 1000.0,
                "Joule (J)" to 1.0,
                "kWh" to 3_600_000.0
            ),
            defaultVal = "500"
        ),
        // 12
        unitTool(
            id = "cnv_power",
            title = "Power (Watts / kW / Horsepower)",
            subtitle = "Convert electrical Watts, Kilowatts, and Horsepower",
            keywords = listOf("power", "watt", "kw", "horsepower", "hp"),
            factorsToBase = linkedMapOf(
                "Horsepower (HP)" to 745.7,
                "Kilowatt (kW)" to 1000.0,
                "Watt (W)" to 1.0
            ),
            defaultVal = "150"
        ),
        // 13
        unitTool(
            id = "cnv_angle",
            title = "Angle (Degrees ↔ Radians)",
            subtitle = "Convert Degrees, Radians, and Gradians",
            keywords = listOf("angle", "degrees", "radians", "gradians", "trig"),
            factorsToBase = linkedMapOf(
                "Degrees (°)" to 1.0,
                "Radians (rad)" to 57.295779513,
                "Gradians (grad)" to 0.9
            ),
            defaultVal = "180"
        ),
        // 14
        unitTool(
            id = "cnv_frequency",
            title = "Frequency (Hz / kHz / MHz / GHz)",
            subtitle = "Convert wave, audio, and clock frequencies",
            keywords = listOf("frequency", "hz", "khz", "mhz", "ghz"),
            factorsToBase = linkedMapOf(
                "GHz" to 1_000_000_000.0,
                "MHz" to 1_000_000.0,
                "kHz" to 1000.0,
                "Hz" to 1.0
            ),
            defaultVal = "2.4"
        ),
        // 15
        UtilityToolDef(
            id = "cnv_fuel_economy",
            title = "Fuel Economy (km/L ↔ MPG)",
            subtitle = "Convert km/L, US MPG, and L/100km seamlessly",
            category = ToolCategory.CONVERTERS,
            keywords = listOf("fuel", "mileage", "mpg", "kml", "car"),
            fields = listOf(
                ToolField.NumberField("val", "Value", "15", "15"),
                ToolField.ChoiceField("from", "Input Unit", listOf("km/L", "US MPG", "L/100km"), 0)
            ),
            execute = { inputs ->
                val v = ToolExec.num(inputs, "val", 15.0).coerceAtLeast(0.01)
                val kml = when (ToolExec.str(inputs, "from")) {
                    "US MPG" -> v * 0.425144
                    "L/100km" -> 100.0 / v
                    else -> v
                }
                val mpg = kml / 0.425144
                val l100 = 100.0 / kml
                ToolResultOutput(
                    headline = "${ToolExec.fmt(kml)} km/L · ${ToolExec.fmt(mpg)} MPG",
                    metrics = listOf(ToolResultMetric("Consumption", "${ToolExec.fmt(l100)} L/100km"))
                )
            }
        ),
        // 16
        UtilityToolDef(
            id = "cnv_shoe_size",
            title = "Shoe Size (US / UK / EU)",
            subtitle = "Convert adult footwear sizes across US, UK, EU, and cm",
            category = ToolCategory.CONVERTERS,
            keywords = listOf("shoe", "size", "us", "uk", "eu", "shopping"),
            fields = listOf(
                ToolField.NumberField("usSize", "US Men's Size (5–14)", "9.5", "9.5")
            ),
            execute = { inputs ->
                val us = ToolExec.num(inputs, "usSize", 9.5).coerceIn(4.0, 16.0)
                val uk = us - 1.0
                val eu = us + 33.0
                val cm = (us + 18.0) * 0.98
                ToolResultOutput(
                    headline = "EU ${ToolExec.fmt(eu, 1)} · UK ${ToolExec.fmt(uk, 1)}",
                    metrics = listOf(ToolResultMetric("Foot Length", "~${ToolExec.fmt(cm, 1)} cm"))
                )
            }
        ),
        // 17
        UtilityToolDef(
            id = "cnv_timezone_offset",
            title = "UTC Timezone Offset Converter",
            subtitle = "Convert 24h time between any two UTC offsets (e.g. +5 to -5)",
            category = ToolCategory.CONVERTERS,
            keywords = listOf("timezone", "utc", "gmt", "clock", "convert"),
            fields = listOf(
                ToolField.NumberField("hour", "Hour (0–23)", "14", "14", allowDecimal = false),
                ToolField.NumberField("min", "Minute (0–59)", "30", "30", allowDecimal = false),
                ToolField.NumberField("fromUtc", "From UTC Offset (hrs)", "5", "5"),
                ToolField.NumberField("toUtc", "To UTC Offset (hrs)", "-5", "-5")
            ),
            execute = { inputs ->
                val h = ToolExec.intVal(inputs, "hour", 14).coerceIn(0, 23)
                val m = ToolExec.intVal(inputs, "min", 30).coerceIn(0, 59)
                val fOff = (ToolExec.num(inputs, "fromUtc", 5.0) * 60.0).toInt()
                val tOff = (ToolExec.num(inputs, "toUtc", -5.0) * 60.0).toInt()
                val totalMins = h * 60 + m - fOff + tOff
                val wrapped = ((totalMins % 1440) + 1440) % 1440
                val dayShift = when {
                    totalMins < 0 -> " (Previous day)"
                    totalMins >= 1440 -> " (Next day)"
                    else -> ""
                }
                val out = "%02d:%02d%s".format(wrapped / 60, wrapped % 60, dayShift)
                ToolResultOutput(headline = out, copyText = "%02d:%02d".format(wrapped / 60, wrapped % 60))
            }
        ),
        // 18
        UtilityToolDef(
            id = "cnv_unix_epoch",
            title = "Unix Timestamp ↔ Date",
            subtitle = "Convert epoch seconds/milliseconds to readable local date",
            category = ToolCategory.CONVERTERS,
            keywords = listOf("unix", "epoch", "timestamp", "date", "time"),
            fields = listOf(
                ToolField.TextField("epoch", "Unix Timestamp (sec or ms)", "1796510000", "1796510000")
            ),
            execute = { inputs ->
                val raw = ToolExec.str(inputs, "epoch").trim().toLongOrNull()
                    ?: return@UtilityToolDef ToolExec.err("Enter numeric epoch timestamp")
                val millis = if (raw > 99_999_999_999L || raw < -99_999_999_999L) raw else raw * 1000L
                val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
                val local = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(fmt)
                val utc = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).format(fmt)
                ToolResultOutput(
                    headline = local,
                    metrics = listOf(ToolResultMetric("UTC", utc)),
                    copyText = local
                )
            }
        ),
        // 19
        UtilityToolDef(
            id = "cnv_number_base",
            title = "Binary / Octal / Decimal / Hex",
            subtitle = "Convert integers between Base-2, Base-8, Base-10 & Base-16",
            category = ToolCategory.CONVERTERS,
            keywords = listOf("binary", "hex", "octal", "decimal", "base"),
            fields = listOf(
                ToolField.TextField("value", "Value", "255", "255"),
                ToolField.ChoiceField("base", "Input Base", listOf("Decimal (10)", "Binary (2)", "Hex (16)", "Octal (8)"), 0)
            ),
            execute = { inputs ->
                val radix = when {
                    ToolExec.str(inputs, "base").contains("2") -> 2
                    ToolExec.str(inputs, "base").contains("16") -> 16
                    ToolExec.str(inputs, "base").contains("8") -> 8
                    else -> 10
                }
                val num = ToolExec.str(inputs, "value").trim().removePrefix("0x").toLongOrNull(radix)
                    ?: return@UtilityToolDef ToolExec.err("Invalid number for selected base")
                val detail = "DEC: $num\nHEX: 0x${num.toString(16).uppercase()}\nBIN: ${num.toString(2)}\nOCT: ${num.toString(8)}"
                ToolResultOutput(headline = "HEX: 0x${num.toString(16).uppercase()}", detailText = detail, copyText = detail)
            }
        ),
        // 20
        UtilityToolDef(
            id = "cnv_custom_currency",
            title = "Custom Rate Currency Converter",
            subtitle = "Convert any amount using your exact exchange rate",
            category = ToolCategory.CONVERTERS,
            keywords = listOf("currency", "exchange", "rate", "usd", "pkr", "eur"),
            fields = listOf(
                ToolField.NumberField("amount", "Amount", "100", "100"),
                ToolField.NumberField("rate", "Exchange Rate (1 Unit = ?)", "278.50", "278.50")
            ),
            execute = { inputs ->
                val amt = ToolExec.num(inputs, "amount", 100.0)
                val rate = ToolExec.num(inputs, "rate", 278.5).coerceAtLeast(0.0)
                val converted = amt * rate
                ToolResultOutput(
                    headline = ToolExec.fmt(converted),
                    metrics = listOf(ToolResultMetric("Inverse (1/rate)", ToolExec.fmt(if (rate > 0) 1.0 / rate else 0.0, 5)))
                )
            }
        )
    )
}
