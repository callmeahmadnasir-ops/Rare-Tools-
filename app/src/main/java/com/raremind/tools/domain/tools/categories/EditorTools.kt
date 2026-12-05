package com.raremind.tools.domain.tools.categories

import android.graphics.Color
import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object EditorTools {
    val all: List<UtilityToolDef> = listOf(
        // 1 (Native Flagship Image Compressor)
        UtilityToolDef(
            id = "image_compressor",
            title = "Image Compressor",
            subtitle = "Shrink photos in JPEG, WebP, or PNG with resize presets",
            category = ToolCategory.EDITORS,
            keywords = listOf("image", "photo", "compress", "jpeg", "webp", "png", "resize", "mb", "kb"),
            kind = ToolKind.IMAGE_COMPRESSOR_NATIVE
        ),
        // 2
        UtilityToolDef(
            id = "ed_aspect_ratio",
            title = "Aspect Ratio & Resize Scaler",
            subtitle = "Simplify pixel ratio and compute scaled width/height",
            category = ToolCategory.EDITORS,
            keywords = listOf("aspect", "ratio", "16:9", "resize", "width", "height"),
            fields = listOf(
                ToolField.NumberField("w", "Original Width (px)", "1920", "1920", allowDecimal = false),
                ToolField.NumberField("h", "Original Height (px)", "1080", "1080", allowDecimal = false),
                ToolField.NumberField("targetW", "New Width (px)", "1280", "1280", allowDecimal = false)
            ),
            execute = { inputs ->
                val w = ToolExec.intVal(inputs, "w", 1920).coerceAtLeast(1)
                val h = ToolExec.intVal(inputs, "h", 1080).coerceAtLeast(1)
                val tw = ToolExec.intVal(inputs, "targetW", 1280).coerceAtLeast(1)
                val g = ToolExec.gcd(w.toLong(), h.toLong()).toInt()
                val th = ((tw.toDouble() * h) / w).roundToInt().coerceAtLeast(1)
                ToolResultOutput(
                    headline = "${tw} × ${th} px",
                    metrics = listOf(
                        ToolResultMetric("Aspect Ratio", "${w / g}:${h / g}"),
                        ToolResultMetric("Decimal", ToolExec.fmt(w.toDouble() / h, 3))
                    )
                )
            }
        ),
        // 3
        UtilityToolDef(
            id = "ed_megapixel_calc",
            title = "Megapixel & Print Size (DPI)",
            subtitle = "Calculate megapixels and crisp print dimensions at 300 DPI",
            category = ToolCategory.EDITORS,
            keywords = listOf("megapixel", "dpi", "ppi", "print", "poster", "canvas"),
            fields = listOf(
                ToolField.NumberField("w", "Width (px)", "4000", "4000", allowDecimal = false),
                ToolField.NumberField("h", "Height (px)", "3000", "3000", allowDecimal = false),
                ToolField.NumberField("dpi", "Print DPI", "300", "300", allowDecimal = false)
            ),
            execute = { inputs ->
                val w = ToolExec.num(inputs, "w", 4000.0).coerceAtLeast(1.0)
                val h = ToolExec.num(inputs, "h", 3000.0).coerceAtLeast(1.0)
                val dpi = ToolExec.num(inputs, "dpi", 300.0).coerceAtLeast(1.0)
                val mp = (w * h) / 1_000_000.0
                val inW = w / dpi
                val inH = h / dpi
                ToolResultOutput(
                    headline = "${ToolExec.fmt(mp)} MP",
                    metrics = listOf(
                        ToolResultMetric("Print (in)", "${ToolExec.fmt(inW)}\" × ${ToolExec.fmt(inH)}\""),
                        ToolResultMetric("Print (cm)", "${ToolExec.fmt(inW * 2.54)} × ${ToolExec.fmt(inH * 2.54)} cm")
                    )
                )
            }
        ),
        // 4
        UtilityToolDef(
            id = "ed_color_converter",
            title = "Color HEX ↔ RGB ↔ HSL",
            subtitle = "Convert HEX colors into RGB, HSL, and CSS strings",
            category = ToolCategory.EDITORS,
            keywords = listOf("color", "hex", "rgb", "hsl", "picker", "css"),
            fields = listOf(
                ToolField.TextField("hex", "HEX Color", "#0B57D0", "#0B57D0")
            ),
            execute = { inputs ->
                val colorInt = ToolExec.parseHexColor(ToolExec.str(inputs, "hex", "#0B57D0"))
                    ?: return@UtilityToolDef ToolExec.err("Enter valid HEX like #0B57D0")
                val r = Color.red(colorInt)
                val g = Color.green(colorInt)
                val b = Color.blue(colorInt)
                val hsl = FloatArray(3)
                androidx.core.graphics.ColorUtils.RGBToHSL(r, g, b, hsl)
                val rgbStr = "rgb($r, $g, $b)"
                val hslStr = "hsl(${hsl[0].roundToInt()}°, ${(hsl[1] * 100).roundToInt()}%, ${(hsl[2] * 100).roundToInt()}%)"
                ToolResultOutput(
                    headline = String.format("#%06X", 0xFFFFFF and colorInt),
                    metrics = listOf(
                        ToolResultMetric("RGB", rgbStr),
                        ToolResultMetric("HSL", hslStr)
                    ),
                    copyText = "$rgbStr | $hslStr"
                )
            }
        ),
        // 5
        UtilityToolDef(
            id = "ed_wcag_contrast",
            title = "WCAG Color Contrast Checker",
            subtitle = "Verify AA & AAA readability contrast between text and background",
            category = ToolCategory.EDITORS,
            keywords = listOf("contrast", "wcag", "accessibility", "aa", "aaa", "color"),
            fields = listOf(
                ToolField.TextField("fg", "Foreground HEX", "#0B57D0", "#0B57D0"),
                ToolField.TextField("bg", "Background HEX", "#FFFFFF", "#FFFFFF")
            ),
            execute = { inputs ->
                val fg = ToolExec.parseHexColor(ToolExec.str(inputs, "fg"))
                    ?: return@UtilityToolDef ToolExec.err("Invalid foreground HEX")
                val bg = ToolExec.parseHexColor(ToolExec.str(inputs, "bg"))
                    ?: return@UtilityToolDef ToolExec.err("Invalid background HEX")
                val ratio = androidx.core.graphics.ColorUtils.calculateContrast(fg, bg)
                val grade = when {
                    ratio >= 7.0 -> "AAA Pass (Normal & Large)"
                    ratio >= 4.5 -> "AA Pass (Normal & Large)"
                    ratio >= 3.0 -> "AA Large Text Only"
                    else -> "Fail (< 3.0:1)"
                }
                ToolResultOutput(
                    headline = "${ToolExec.fmt(ratio)}:1 Contrast",
                    metrics = listOf(ToolResultMetric("WCAG Status", grade))
                )
            }
        ),
        // 6
        UtilityToolDef(
            id = "ed_color_harmony",
            title = "Color Palette Harmony",
            subtitle = "Generate complementary, analogous, and triadic HEX palettes",
            category = ToolCategory.EDITORS,
            keywords = listOf("palette", "complementary", "triadic", "harmony", "design"),
            fields = listOf(
                ToolField.TextField("hex", "Base HEX Color", "#0B57D0", "#0B57D0")
            ),
            execute = { inputs ->
                val base = ToolExec.parseHexColor(ToolExec.str(inputs, "hex", "#0B57D0"))
                    ?: return@UtilityToolDef ToolExec.err("Invalid HEX color")
                val hsl = FloatArray(3)
                androidx.core.graphics.ColorUtils.colorToHSL(base, hsl)
                fun shift(deg: Float): String {
                    val copy = floatArrayOf((hsl[0] + deg + 360f) % 360f, hsl[1], hsl[2])
                    val c = androidx.core.graphics.ColorUtils.HSLToColor(copy)
                    return String.format("#%06X", 0xFFFFFF and c)
                }
                val comp = shift(180f)
                val tri1 = shift(120f)
                val tri2 = shift(240f)
                val ana1 = shift(-30f)
                val ana2 = shift(30f)
                val out = "Complementary: $comp\nTriadic: $tri1, $tri2\nAnalogous: $ana1, $ana2"
                ToolResultOutput(headline = "Comp: $comp", detailText = out, copyText = out)
            }
        ),
        // 7
        UtilityToolDef(
            id = "ed_tint_shades",
            title = "Color Tints & Shades Generator",
            subtitle = "Create lighter tints and darker shades from a brand HEX",
            category = ToolCategory.EDITORS,
            keywords = listOf("tints", "shades", "ui", "brand", "hex"),
            fields = listOf(
                ToolField.TextField("hex", "Brand HEX", "#0B57D0", "#0B57D0")
            ),
            execute = { inputs ->
                val base = ToolExec.parseHexColor(ToolExec.str(inputs, "hex", "#0B57D0"))
                    ?: return@UtilityToolDef ToolExec.err("Invalid HEX color")
                val levels = listOf(0.8f to "Tint 80%", 0.4f to "Tint 40%", 0.0f to "Base", -0.3f to "Shade 30%", -0.6f to "Shade 60%")
                val lines = levels.map { (amt, label) ->
                    val blended = if (amt >= 0f) {
                        androidx.core.graphics.ColorUtils.blendARGB(base, Color.WHITE, amt)
                    } else {
                        androidx.core.graphics.ColorUtils.blendARGB(base, Color.BLACK, -amt)
                    }
                    "$label: #${String.format("%06X", 0xFFFFFF and blended)}"
                }
                val out = lines.joinToString("\n")
                ToolResultOutput(headline = "5-Step Scale Ready", detailText = out, copyText = out)
            }
        ),
        // 8
        UtilityToolDef(
            id = "ed_slowmo_fps",
            title = "Slow-Motion FPS Calculator",
            subtitle = "Find slowdown % and new clip duration for 60/120/240fps footage",
            category = ToolCategory.EDITORS,
            keywords = listOf("slowmo", "fps", "speed", "120fps", "60fps", "24fps"),
            fields = listOf(
                ToolField.NumberField("recordedFps", "Recorded FPS", "120", "120", allowDecimal = false),
                ToolField.NumberField("timelineFps", "Timeline FPS", "24", "24", allowDecimal = false),
                ToolField.NumberField("clipSec", "Raw Clip Duration (sec)", "5", "5")
            ),
            execute = { inputs ->
                val rec = ToolExec.num(inputs, "recordedFps", 120.0).coerceAtLeast(1.0)
                val tl = ToolExec.num(inputs, "timelineFps", 24.0).coerceAtLeast(1.0)
                val sec = ToolExec.num(inputs, "clipSec", 5.0).coerceAtLeast(0.0)
                val speedPct = (tl / rec) * 100.0
                val newDuration = sec * (rec / tl)
                ToolResultOutput(
                    headline = "${ToolExec.fmt(speedPct)}% Speed (${ToolExec.fmt(rec / tl)}× slower)",
                    metrics = listOf(ToolResultMetric("New Duration", "${ToolExec.fmt(newDuration)} sec"))
                )
            }
        ),
        // 9
        UtilityToolDef(
            id = "ed_180_shutter",
            title = "180° Shutter Speed Rule",
            subtitle = "Get the cinematic shutter speed for any camera frame rate",
            category = ToolCategory.EDITORS,
            keywords = listOf("shutter", "180", "cinematic", "fps", "camera"),
            fields = listOf(
                ToolField.NumberField("fps", "Shooting FPS", "24", "24"),
                ToolField.NumberField("angle", "Shutter Angle (deg)", "180", "180")
            ),
            execute = { inputs ->
                val fps = ToolExec.num(inputs, "fps", 24.0).coerceAtLeast(1.0)
                val angle = ToolExec.num(inputs, "angle", 180.0).coerceIn(1.0, 360.0)
                val denom = fps * (360.0 / angle)
                ToolResultOutput(
                    headline = "1/${ToolExec.fmt(denom, 0)} sec",
                    metrics = listOf(ToolResultMetric("Exact", "1/${ToolExec.fmt(denom)} s"))
                )
            }
        ),
        // 10
        UtilityToolDef(
            id = "ed_bpm_delay",
            title = "Audio BPM to Milliseconds",
            subtitle = "Convert song BPM to quarter, eighth, and dotted delay times",
            category = ToolCategory.EDITORS,
            keywords = listOf("bpm", "delay", "reverb", "ms", "music", "audio"),
            fields = listOf(
                ToolField.NumberField("bpm", "Tempo (BPM)", "120", "120")
            ),
            execute = { inputs ->
                val bpm = ToolExec.num(inputs, "bpm", 120.0).coerceAtLeast(1.0)
                val quarter = 60_000.0 / bpm
                val detail = "1/4 Note: ${ToolExec.fmt(quarter)} ms\n1/8 Note: ${ToolExec.fmt(quarter / 2)} ms\n1/16 Note: ${ToolExec.fmt(quarter / 4)} ms\nDotted 1/8: ${ToolExec.fmt(quarter * 0.75)} ms"
                ToolResultOutput(
                    headline = "1/4 = ${ToolExec.fmt(quarter)} ms",
                    detailText = detail,
                    copyText = detail
                )
            }
        ),
        // 11
        UtilityToolDef(
            id = "ed_golden_ratio",
            title = "Golden Ratio Layout Calculator",
            subtitle = "Split any width or height cleanly using φ = 1.618",
            category = ToolCategory.EDITORS,
            keywords = listOf("golden", "ratio", "phi", "layout", "design"),
            fields = listOf(
                ToolField.NumberField("total", "Total Size (px or dp)", "1080", "1080")
            ),
            execute = { inputs ->
                val total = ToolExec.num(inputs, "total", 1080.0).coerceAtLeast(1.0)
                val major = total / 1.6180339887
                val minor = total - major
                ToolResultOutput(
                    headline = "${ToolExec.fmt(major)} + ${ToolExec.fmt(minor)}",
                    metrics = listOf(
                        ToolResultMetric("Major (61.8%)", ToolExec.fmt(major)),
                        ToolResultMetric("Minor (38.2%)", ToolExec.fmt(minor))
                    )
                )
            }
        ),
        // 12
        UtilityToolDef(
            id = "ed_rule_of_thirds",
            title = "Rule-of-Thirds Grid Points",
            subtitle = "Find exact X/Y pixel intersection points for any canvas",
            category = ToolCategory.EDITORS,
            keywords = listOf("rule of thirds", "grid", "composition", "pixels"),
            fields = listOf(
                ToolField.NumberField("w", "Canvas Width (px)", "1920", "1920", allowDecimal = false),
                ToolField.NumberField("h", "Canvas Height (px)", "1080", "1080", allowDecimal = false)
            ),
            execute = { inputs ->
                val w = ToolExec.intVal(inputs, "w", 1920).coerceAtLeast(1)
                val h = ToolExec.intVal(inputs, "h", 1080).coerceAtLeast(1)
                val x1 = w / 3
                val x2 = (w * 2) / 3
                val y1 = h / 3
                val y2 = (h * 2) / 3
                val pts = "X lines: $x1 px, $x2 px\nY lines: $y1 px, $y2 px\nCenter: ${w / 2} × ${h / 2} px"
                ToolResultOutput(headline = "Grid at ($x1, $y1) & ($x2, $y2)", detailText = pts, copyText = pts)
            }
        ),
        // 13
        UtilityToolDef(
            id = "ed_crop_calc",
            title = "Target Aspect Crop Dimensions",
            subtitle = "Calculate max centered crop box inside your image",
            category = ToolCategory.EDITORS,
            keywords = listOf("crop", "aspect", "16:9", "4:5", "9:16"),
            fields = listOf(
                ToolField.NumberField("w", "Source Width (px)", "4000", "4000", allowDecimal = false),
                ToolField.NumberField("h", "Source Height (px)", "3000", "3000", allowDecimal = false),
                ToolField.ChoiceField("target", "Crop Ratio", listOf("16:9", "9:16", "4:5", "1:1", "3:2"), 0)
            ),
            execute = { inputs ->
                val w = ToolExec.num(inputs, "w", 4000.0).coerceAtLeast(1.0)
                val h = ToolExec.num(inputs, "h", 3000.0).coerceAtLeast(1.0)
                val parts = ToolExec.str(inputs, "target", "16:9").split(":")
                val rw = parts[0].toDouble()
                val rh = parts[1].toDouble()
                val targetRatio = rw / rh
                val (cw, ch) = if (w / h > targetRatio) (h * targetRatio) to h else w to (w / targetRatio)
                ToolResultOutput(
                    headline = "${cw.roundToInt()} × ${ch.roundToInt()} px",
                    metrics = listOf(ToolResultMetric("Target", "${parts[0]}:${parts[1]}"))
                )
            }
        ),
        // 14
        UtilityToolDef(
            id = "ed_sd_card_calc",
            title = "Camera SD Card Video Capacity",
            subtitle = "See how many minutes of 4K/RAW video fit on your SD card",
            category = ToolCategory.EDITORS,
            keywords = listOf("sd card", "storage", "4k", "recording", "camera"),
            fields = listOf(
                ToolField.NumberField("cardGb", "SD Card Capacity (GB)", "128", "128"),
                ToolField.NumberField("bitrateMbps", "Camera Bitrate (Mbps)", "100", "100")
            ),
            execute = { inputs ->
                val gb = ToolExec.num(inputs, "cardGb", 128.0).coerceAtLeast(1.0)
                val mbps = ToolExec.num(inputs, "bitrateMbps", 100.0).coerceAtLeast(1.0)
                val usableMb = gb * 0.92 * 1024.0
                val secs = ((usableMb * 8.0) / mbps).toLong()
                ToolResultOutput(
                    headline = ToolExec.formatDurationSeconds(secs),
                    metrics = listOf(ToolResultMetric("Minutes", ToolExec.fmt(secs / 60.0)))
                )
            }
        ),
        // 15
        UtilityToolDef(
            id = "ed_photo_count_sd",
            title = "Photo Capacity on Memory Card",
            subtitle = "Estimate how many RAW or JPEG photos fit on your card",
            category = ToolCategory.EDITORS,
            keywords = listOf("raw", "jpeg", "sd card", "photos", "capacity"),
            fields = listOf(
                ToolField.NumberField("cardGb", "Card Size (GB)", "64", "64"),
                ToolField.NumberField("avgMb", "Avg File Size (MB)", "25", "25")
            ),
            execute = { inputs ->
                val gb = ToolExec.num(inputs, "cardGb", 64.0).coerceAtLeast(1.0)
                val mb = ToolExec.num(inputs, "avgMb", 25.0).coerceAtLeast(0.1)
                val count = ((gb * 930.0) / mb).toInt()
                ToolResultOutput(headline = "~$count photos")
            }
        ),
        // 16
        UtilityToolDef(
            id = "ed_batch_rename",
            title = "Batch Photo Filename Formatter",
            subtitle = "Generate sequential clean filenames (e.g. shoot_001.jpg)",
            category = ToolCategory.EDITORS,
            keywords = listOf("rename", "batch", "filename", "sequence", "prefix"),
            fields = listOf(
                ToolField.TextField("prefix", "Filename Prefix", "wedding_edit", "wedding_edit"),
                ToolField.NumberField("count", "Count (1–50)", "8", "8", allowDecimal = false),
                ToolField.ChoiceField("ext", "Extension", listOf("jpg", "png", "webp", "mp4"), 0)
            ),
            execute = { inputs ->
                val prefix = ToolExec.str(inputs, "prefix", "clip").trim().replace(" ", "_")
                val count = ToolExec.intVal(inputs, "count", 8).coerceIn(1, 50)
                val ext = ToolExec.str(inputs, "ext", "jpg")
                val list = (1..count).joinToString("\n") { i -> "${prefix}_%03d.$ext".format(i) }
                ToolResultOutput(headline = "$count Names Generated", detailText = list, copyText = list)
            }
        ),
        // 17
        UtilityToolDef(
            id = "ed_timelapse_calc",
            title = "Timelapse Interval & Shot Calc",
            subtitle = "Compute shooting interval and total shots for timelapse video",
            category = ToolCategory.EDITORS,
            keywords = listOf("timelapse", "interval", "shots", "camera", "fps"),
            fields = listOf(
                ToolField.NumberField("eventMins", "Real Event Duration (min)", "60", "60"),
                ToolField.NumberField("clipSecs", "Final Video Length (sec)", "15", "15"),
                ToolField.NumberField("fps", "Playback FPS", "30", "30", allowDecimal = false)
            ),
            execute = { inputs ->
                val eventMins = ToolExec.num(inputs, "eventMins", 60.0).coerceAtLeast(1.0)
                val clipSecs = ToolExec.num(inputs, "clipSecs", 15.0).coerceAtLeast(1.0)
                val fps = ToolExec.num(inputs, "fps", 30.0).coerceAtLeast(1.0)
                val totalShots = (clipSecs * fps).roundToInt()
                val intervalSec = (eventMins * 60.0) / totalShots
                ToolResultOutput(
                    headline = "Shoot every ${ToolExec.fmt(intervalSec, 1)}s",
                    metrics = listOf(ToolResultMetric("Total Shots", "$totalShots photos"))
                )
            }
        ),
        // 18
        UtilityToolDef(
            id = "ed_diagonal_ppi",
            title = "Screen PPI & Pixel Density",
            subtitle = "Compute pixels-per-inch from resolution and screen inches",
            category = ToolCategory.EDITORS,
            keywords = listOf("ppi", "dpi", "screen", "monitor", "retina"),
            fields = listOf(
                ToolField.NumberField("w", "Width (px)", "2560", "2560", allowDecimal = false),
                ToolField.NumberField("h", "Height (px)", "1440", "1440", allowDecimal = false),
                ToolField.NumberField("diag", "Diagonal Size (inches)", "27", "27")
            ),
            execute = { inputs ->
                val w = ToolExec.num(inputs, "w", 2560.0).coerceAtLeast(1.0)
                val h = ToolExec.num(inputs, "h", 1440.0).coerceAtLeast(1.0)
                val d = ToolExec.num(inputs, "diag", 27.0).coerceAtLeast(0.5)
                val ppi = sqrt(w * w + h * h) / d
                ToolResultOutput(
                    headline = "${ToolExec.fmt(ppi, 1)} PPI",
                    metrics = listOf(ToolResultMetric("Dot Pitch", "${ToolExec.fmt(25.4 / ppi, 3)} mm"))
                )
            }
        ),
        // 19
        UtilityToolDef(
            id = "ed_uncompressed_rgb",
            title = "Uncompressed Image RAM Size",
            subtitle = "Calculate raw bitmap memory usage (ARGB_8888 vs RGB_565)",
            category = ToolCategory.EDITORS,
            keywords = listOf("bitmap", "ram", "memory", "raw", "rgb"),
            fields = listOf(
                ToolField.NumberField("w", "Width (px)", "4000", "4000", allowDecimal = false),
                ToolField.NumberField("h", "Height (px)", "3000", "3000", allowDecimal = false)
            ),
            execute = { inputs ->
                val w = ToolExec.num(inputs, "w", 4000.0).coerceAtLeast(1.0)
                val h = ToolExec.num(inputs, "h", 3000.0).coerceAtLeast(1.0)
                val argbMb = (w * h * 4.0) / (1024.0 * 1024.0)
                val rgb565Mb = (w * h * 2.0) / (1024.0 * 1024.0)
                ToolResultOutput(
                    headline = "${ToolExec.fmt(argbMb)} MB (32-bit)",
                    metrics = listOf(ToolResultMetric("16-bit (RGB565)", "${ToolExec.fmt(rgb565Mb)} MB"))
                )
            }
        ),
        // 20
        UtilityToolDef(
            id = "ed_color_mixer",
            title = "Two-Color HEX Blender",
            subtitle = "Mix any two HEX colors at a custom blend percentage",
            category = ToolCategory.EDITORS,
            keywords = listOf("blend", "mix", "color", "hex", "gradient"),
            fields = listOf(
                ToolField.TextField("c1", "Color 1 HEX", "#0B57D0", "#0B57D0"),
                ToolField.TextField("c2", "Color 2 HEX", "#FFFFFF", "#FFFFFF"),
                ToolField.NumberField("pct", "Color 2 Ratio (%)", "30", "30")
            ),
            execute = { inputs ->
                val c1 = ToolExec.parseHexColor(ToolExec.str(inputs, "c1")) ?: return@UtilityToolDef ToolExec.err("Invalid Color 1 HEX")
                val c2 = ToolExec.parseHexColor(ToolExec.str(inputs, "c2")) ?: return@UtilityToolDef ToolExec.err("Invalid Color 2 HEX")
                val ratio = (ToolExec.num(inputs, "pct", 30.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
                val mixed = androidx.core.graphics.ColorUtils.blendARGB(c1, c2, ratio)
                val hex = String.format("#%06X", 0xFFFFFF and mixed)
                ToolResultOutput(headline = hex, copyText = hex)
            }
        )
    )
}
