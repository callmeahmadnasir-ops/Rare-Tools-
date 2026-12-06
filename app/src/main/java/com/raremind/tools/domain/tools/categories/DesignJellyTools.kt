package com.raremind.tools.domain.tools.categories

import android.graphics.Color
import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object DesignJellyTools {
    private fun d(id: String, title: String, subtitle: String, kw: List<String>, fields: List<ToolField>, action: String = "Generate", exec: (Map<String, String>) -> ToolResultOutput) =
        UtilityToolDef(id, title, subtitle, ToolCategory.DESIGN, kw, fields = fields, actionLabel = action, execute = exec)

    val all: List<UtilityToolDef> = listOf(
        // 1
        d("des_wcag_contrast", "WCAG Color Contrast Checker", "Check AA/AAA accessibility ratio between foreground & background", listOf("wcag", "contrast", "accessibility"),
            listOf(ToolField.TextField("fg", "Text Hex", "#0B57D0", "#0B57D0"), ToolField.TextField("bg", "Background Hex", "#FFFFFF", "#FFFFFF")), "Check") { m ->
            val fg = ToolExec.parseHexColor(ToolExec.str(m, "fg")) ?: return@d ToolExec.err("Invalid FG hex")
            val bg = ToolExec.parseHexColor(ToolExec.str(m, "bg")) ?: return@d ToolExec.err("Invalid BG hex")
            val l1 = relLum(fg); val l2 = relLum(bg)
            val ratio = (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
            val grade = when { ratio >= 7.0 -> "AAA Pass"; ratio >= 4.5 -> "AA Pass"; ratio >= 3.0 -> "AA Large Only"; else -> "Fail" }
            ToolResultOutput("${ToolExec.fmt(ratio)}:1 ($grade)", previewColors = listOf(ToolExec.colorHex6(fg), ToolExec.colorHex6(bg)))
        },
        // 2
        d("des_linear_gradient", "CSS Linear Gradient Generator", "Build multi-stop linear-gradient CSS with live color preview", listOf("gradient", "css", "linear"),
            listOf(ToolField.NumberField("ang", "Angle (°)", "135", "135", false), ToolField.TextField("c1", "Start Hex", "#0B57D0", "#0B57D0"), ToolField.TextField("c2", "End Hex", "#3B82F6", "#3B82F6"))) { m ->
            val c1 = ToolExec.parseHexColor(ToolExec.str(m, "c1")) ?: return@d ToolExec.err("Invalid start hex")
            val c2 = ToolExec.parseHexColor(ToolExec.str(m, "c2")) ?: return@d ToolExec.err("Invalid end hex")
            val h1 = ToolExec.colorHex6(c1); val h2 = ToolExec.colorHex6(c2)
            val ang = ToolExec.intVal(m, "ang", 135) % 360
            val css = "background: linear-gradient(${ang}deg, $h1 0%, $h2 100%);"
            ToolResultOutput("${ang}° Gradient", detailText = css, copyText = css, previewColors = listOf(h1, h2))
        },
        // 3
        d("des_radial_gradient", "CSS Radial Gradient Generator", "Build centered radial-gradient CSS snippet", listOf("gradient", "radial", "css"),
            listOf(ToolField.TextField("c1", "Inner Hex", "#60A5FA", "#60A5FA"), ToolField.TextField("c2", "Outer Hex", "#0B57D0", "#0B57D0"))) { m ->
            val c1 = ToolExec.parseHexColor(ToolExec.str(m, "c1")) ?: return@d ToolExec.err("Invalid inner hex")
            val c2 = ToolExec.parseHexColor(ToolExec.str(m, "c2")) ?: return@d ToolExec.err("Invalid outer hex")
            val h1 = ToolExec.colorHex6(c1); val h2 = ToolExec.colorHex6(c2)
            val css = "background: radial-gradient(circle at center, $h1 0%, $h2 100%);"
            ToolResultOutput("Radial Gradient", detailText = css, copyText = css, previewColors = listOf(h1, h2))
        },
        // 4
        d("des_palette_harmony", "Color Palette Harmony Builder", "Generate Complementary, Triadic & Analogous hex schemes", listOf("palette", "harmony", "colors"),
            listOf(ToolField.TextField("h", "Base Hex", "#0B57D0", "#0B57D0"))) { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "h")) ?: return@d ToolExec.err("Invalid hex")
            val hsv = FloatArray(3); Color.colorToHSV(c, hsv)
            fun rot(deg: Float): String {
                val n = hsv.copyOf().apply { this[0] = (this[0] + deg + 360f) % 360f }
                return ToolExec.colorHex6(Color.HSVToColor(n))
            }
            val list = listOf(rot(0f), rot(180f), rot(120f), rot(240f), rot(30f))
            val d = "Base: ${list[0]}\nComplement: ${list[1]}\nTriadic: ${list[2]}, ${list[3]}\nAnalogous: ${list[4]}"
            ToolResultOutput("5-Color Harmony", detailText = d, copyText = list.joinToString(", "), previewColors = list)
        },
        // 5
        d("des_shades_tints", "Color Shades & Tints Scale (100-900)", "Generate Material-style light-to-dark color ramp", listOf("shades", "tints", "ramp", "tailwind"),
            listOf(ToolField.TextField("h", "Brand Hex", "#0B57D0", "#0B57D0"))) { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "h")) ?: return@d ToolExec.err("Invalid hex")
            val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
            val ramp = listOf(0.85, 0.65, 0.35, 0.0, -0.25, -0.5, -0.7).mapIndexed { idx, amt ->
                val nr = if (amt >= 0) (r + (255 - r) * amt).roundToInt() else (r * (1 + amt)).roundToInt()
                val ng = if (amt >= 0) (g + (255 - g) * amt).roundToInt() else (g * (1 + amt)).roundToInt()
                val nb = if (amt >= 0) (b + (255 - b) * amt).roundToInt() else (b * (1 + amt)).roundToInt()
                val hex = "#%02X%02X%02X".format(nr.coerceIn(0, 255), ng.coerceIn(0, 255), nb.coerceIn(0, 255))
                "${(idx + 1) * 100}" to hex
            }
            ToolResultOutput("7-Step Ramp", detailText = ramp.joinToString("\n") { "${it.first}: ${it.second}" }, copyText = ramp.joinToString("\n") { "${it.first}: ${it.second}" }, previewColors = ramp.map { it.second })
        },
        // 6
        d("des_random_palette", "Random Curated Color Palette", "Generate fresh 5-swatch design palette on every tap", listOf("random", "palette", "inspiration"),
            emptyList(), "Shuffle Palette") {
            val baseHue = Random.nextFloat() * 360f
            val list = List(5) { i ->
                val h = (baseHue + i * 32f) % 360f
                val s = 0.55f + (i % 2) * 0.2f
                val v = 0.92f - i * 0.08f
                ToolExec.colorHex6(Color.HSVToColor(floatArrayOf(h, s, v)))
            }
            ToolResultOutput(list.joinToString(" "), copyText = list.joinToString(", "), previewColors = list)
        },
        // 7
        d("des_hex_to_all", "Color Format Converter (Hex/RGB/HSL/CMYK)", "Convert any #RRGGBB color across CSS & print color spaces", listOf("hex", "rgb", "hsl", "cmyk"),
            listOf(ToolField.TextField("h", "Hex", "#0B57D0", "#0B57D0")), "Convert") { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "h")) ?: return@d ToolExec.err("Invalid hex")
            val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
            val rf = r / 255f; val gf = g / 255f; val bf = b / 255f
            val max = maxOf(rf, gf, bf); val min = minOf(rf, gf, bf)
            val l = (max + min) / 2f; val d = max - min
            val s = if (d == 0f) 0f else d / (1f - kotlin.math.abs(2f * l - 1f))
            val h = when { d == 0f -> 0f; max == rf -> 60f * (((gf - bf) / d) % 6f); max == gf -> 60f * (((bf - rf) / d) + 2f); else -> 60f * (((rf - gf) / d) + 4f) }.let { if (it < 0) it + 360f else it }
            val k = 1f - max
            val cy = if (k < 1f) (1f - rf - k) / (1f - k) else 0f
            val mg = if (k < 1f) (1f - gf - k) / (1f - k) else 0f
            val y = if (k < 1f) (1f - bf - k) / (1f - k) else 0f
            val out = "HEX: ${ToolExec.colorHex6(c)}\nRGB: rgb($r, $g, $b)\nHSL: hsl(${h.roundToInt()}, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)\nCMYK: ${(cy * 100).roundToInt()}%, ${(mg * 100).roundToInt()}%, ${(y * 100).roundToInt()}%, ${(k * 100).roundToInt()}%"
            ToolResultOutput("rgb($r, $g, $b)", detailText = out, copyText = out, previewColors = listOf(ToolExec.colorHex6(c)))
        },
        // 8
        d("des_rgb_to_hex", "RGB to Hex Color Converter", "Convert R, G, B (0-255) integers to #RRGGBB", listOf("rgb", "hex"),
            listOf(ToolField.NumberField("r", "R", "11", "11", false), ToolField.NumberField("g", "G", "87", "87", false), ToolField.NumberField("b", "B", "208", "208", false)), "Convert") { m ->
            val r = ToolExec.intVal(m, "r", 11).coerceIn(0, 255)
            val g = ToolExec.intVal(m, "g", 87).coerceIn(0, 255)
            val b = ToolExec.intVal(m, "b", 208).coerceIn(0, 255)
            val hex = "#%02X%02X%02X".format(r, g, b)
            ToolResultOutput(hex, copyText = hex, previewColors = listOf(hex))
        },
        // 9
        d("des_color_mixer", "Two-Color Blend & Mixer", "Blend two hex colors by exact mix percentage", listOf("mix", "blend", "color"),
            listOf(ToolField.TextField("a", "Color A", "#0B57D0", "#0B57D0"), ToolField.TextField("b", "Color B", "#FFFFFF", "#FFFFFF"), ToolField.NumberField("p", "Weight B %", "35", "35")), "Mix") { m ->
            val ca = ToolExec.parseHexColor(ToolExec.str(m, "a")) ?: return@d ToolExec.err("Invalid Color A")
            val cb = ToolExec.parseHexColor(ToolExec.str(m, "b")) ?: return@d ToolExec.err("Invalid Color B")
            val t = ToolExec.num(m, "p", 35.0).coerceIn(0.0, 100.0) / 100.0
            val r = (Color.red(ca) * (1 - t) + Color.red(cb) * t).roundToInt()
            val g = (Color.green(ca) * (1 - t) + Color.green(cb) * t).roundToInt()
            val b = (Color.blue(ca) * (1 - t) + Color.blue(cb) * t).roundToInt()
            val hex = "#%02X%02X%02X".format(r, g, b)
            ToolResultOutput(hex, copyText = hex, previewColors = listOf(ToolExec.colorHex6(ca), hex, ToolExec.colorHex6(cb)))
        },
        // 10
        d("des_colorblind_sim", "Color Blindness Luminance Sim", "Preview protanopia/deuteranopia perceived color approximation", listOf("colorblind", "accessibility", "a11y"),
            listOf(ToolField.TextField("h", "Input Hex", "#E11D48", "#E11D48")), "Simulate") { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "h")) ?: return@d ToolExec.err("Invalid hex")
            val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
            val prot = "#%02X%02X%02X".format((0.567 * r + 0.433 * g).roundToInt(), (0.558 * r + 0.442 * g).roundToInt(), (0.242 * g + 0.758 * b).roundToInt())
            val deut = "#%02X%02X%02X".format((0.625 * r + 0.375 * g).roundToInt(), (0.70 * r + 0.30 * g).roundToInt(), (0.30 * g + 0.70 * b).roundToInt())
            ToolResultOutput("Protan: $prot · Deutan: $deut", previewColors = listOf(ToolExec.colorHex6(c), prot, deut))
        },
        // 11
        d("des_box_shadow", "CSS Box Shadow Generator", "Generate crisp layered elevation box-shadow CSS", listOf("shadow", "box-shadow", "css"),
            listOf(ToolField.NumberField("x", "Offset X", "0", "0", false), ToolField.NumberField("y", "Offset Y", "10", "10", false), ToolField.NumberField("blur", "Blur (px)", "24", "24", false), ToolField.NumberField("op", "Opacity (0-1)", "0.14", "0.14"))) { m ->
            val css = "box-shadow: ${ToolExec.intVal(m, "x", 0)}px ${ToolExec.intVal(m, "y", 10)}px ${ToolExec.intVal(m, "blur", 24)}px rgba(15, 23, 42, ${ToolExec.fmt(ToolExec.num(m, "op", 0.14).coerceIn(0.0, 1.0))});"
            ToolResultOutput("CSS Shadow Ready", detailText = css, copyText = css)
        },
        // 12
        d("des_glassmorphism", "Glassmorphism Card CSS Generator", "Generate frosted backdrop-filter glass UI CSS", listOf("glass", "blur", "css", "glassmorphism"),
            listOf(ToolField.NumberField("blur", "Backdrop Blur (px)", "16", "16", false), ToolField.NumberField("alpha", "Bg Opacity (0-1)", "0.65", "0.65"))) { m ->
            val blur = ToolExec.intVal(m, "blur", 16)
            val a = ToolExec.fmt(ToolExec.num(m, "alpha", 0.65).coerceIn(0.05, 0.95))
            val css = "background: rgba(255, 255, 255, $a);\nbackdrop-filter: blur(${blur}px);\n-webkit-backdrop-filter: blur(${blur}px);\nborder: 1px solid rgba(255, 255, 255, 0.35);\nborder-radius: 20px;"
            ToolResultOutput("Glassmorphism CSS", detailText = css, copyText = css)
        },
        // 13
        d("des_neumorphism", "Neumorphism Soft UI CSS Builder", "Calculate light & dark shadow offsets for soft UI cards", listOf("neumorphism", "soft ui", "css"),
            listOf(ToolField.TextField("bg", "Surface Hex", "#E6ECF5", "#E6ECF5"), ToolField.NumberField("dist", "Distance (px)", "8", "8", false))) { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "bg")) ?: return@d ToolExec.err("Invalid hex")
            val bg = ToolExec.colorHex6(c)
            val d = ToolExec.intVal(m, "dist", 8)
            val css = "background: $bg;\nborder-radius: 24px;\nbox-shadow: ${d}px ${d}px ${d * 2}px #c3c9d1, -${d}px -${d}px ${d * 2}px #ffffff;"
            ToolResultOutput("Neumorphic CSS", detailText = css, copyText = css, previewColors = listOf(bg))
        },
        // 14
        d("des_border_radius", "4-Corner Border Radius Builder", "Generate CSS & Compose RoundedCornerShape snippets", listOf("border-radius", "corners", "css"),
            listOf(ToolField.NumberField("tl", "Top-Left", "24", "24", false), ToolField.NumberField("tr", "Top-Right", "24", "24", false), ToolField.NumberField("br", "Bottom-Right", "8", "8", false), ToolField.NumberField("bl", "Bottom-Left", "8", "8", false))) { m ->
            val tl = ToolExec.intVal(m, "tl", 24); val tr = ToolExec.intVal(m, "tr", 24)
            val br = ToolExec.intVal(m, "br", 8); val bl = ToolExec.intVal(m, "bl", 8)
            val css = "border-radius: ${tl}px ${tr}px ${br}px ${bl}px;"
            val compose = "RoundedCornerShape(topStart = ${tl}.dp, topEnd = ${tr}.dp, bottomEnd = ${br}.dp, bottomLeft = ${bl}.dp)"
            ToolResultOutput(css, detailText = "$css\n\n$compose", copyText = css)
        },
        // 15
        d("des_type_scale", "Modular Typography Scale Generator", "Generate Major Third / Golden Ratio font hierarchy (px & rem)", listOf("typography", "scale", "fonts"),
            listOf(ToolField.NumberField("base", "Base Font (px)", "16", "16"), ToolField.ChoiceField("r", "Scale Ratio", listOf("Major Third (1.25)", "Perfect Fourth (1.333)", "Golden Ratio (1.618)"), 0))) { m ->
            val base = ToolExec.num(m, "base", 16.0)
            val ratio = when { "1.333" in ToolExec.str(m, "r") -> 1.333; "1.618" in ToolExec.str(m, "r") -> 1.618; else -> 1.25 }
            val steps = listOf("caption" to -1, "body" to 0, "h4" to 1, "h3" to 2, "h2" to 3, "h1" to 4)
            val d = steps.joinToString("\n") { (name, p) -> val px = base * ratio.pow(p); "$name: ${ToolExec.fmt(px, 1)}px (${ToolExec.fmt(px / 16.0, 3)}rem)" }
            ToolResultOutput("H1 = ${ToolExec.fmt(base * ratio.pow(4), 1)}px", detailText = d, copyText = d)
        },
        // 16
        d("des_spacing_scale", "8dp / 4pt Spacing Token Scale", "Generate consistent UI padding & gap scale", listOf("spacing", "tokens", "8pt"),
            listOf(ToolField.NumberField("u", "Base Unit (dp/px)", "4", "4", false))) { m ->
            val u = ToolExec.intVal(m, "u", 4).coerceAtLeast(1)
            val mults = listOf("xs" to 1, "sm" to 2, "md" to 4, "lg" to 6, "xl" to 8, "2xl" to 12)
            val d = mults.joinToString("\n") { (k, v) -> "--space-$k: ${v * u}px;" }
            ToolResultOutput("Base ${u}px Grid", detailText = d, copyText = d)
        },
        // 17
        d("des_flexbox_gen", "CSS Flexbox Alignment Builder", "Generate display:flex center/between/column CSS", listOf("flexbox", "css", "layout"),
            listOf(ToolField.ChoiceField("dir", "Direction", listOf("row", "column"), 0), ToolField.ChoiceField("just", "Justify", listOf("center", "space-between", "flex-start", "space-evenly"), 1), ToolField.NumberField("gap", "Gap (px)", "16", "16", false))) { m ->
            val css = "display: flex;\nflex-direction: ${ToolExec.str(m, "dir", "row")};\njustify-content: ${ToolExec.str(m, "just", "space-between")};\nalign-items: center;\ngap: ${ToolExec.intVal(m, "gap", 16)}px;"
            ToolResultOutput("Flexbox CSS", detailText = css, copyText = css)
        },
        // 18
        d("des_css_grid_gen", "CSS Auto-Fit Responsive Grid", "Generate zero-media-query repeat(auto-fit) grid CSS", listOf("grid", "css", "responsive"),
            listOf(ToolField.NumberField("min", "Min Card Width (px)", "240", "240", false), ToolField.NumberField("gap", "Gap (px)", "16", "16", false))) { m ->
            val css = "display: grid;\ngrid-template-columns: repeat(auto-fit, minmax(${ToolExec.intVal(m, "min", 240)}px, 1fr));\ngap: ${ToolExec.intVal(m, "gap", 16)}px;"
            ToolResultOutput("Auto-Fit Grid CSS", detailText = css, copyText = css)
        },
        // 19
        d("des_fluid_clamp", "CSS Fluid clamp() Typography Calc", "Compute responsive clamp(min, vw, max) for smooth scaling", listOf("clamp", "fluid", "css"),
            listOf(ToolField.NumberField("min", "Min px (@360px)", "18", "18"), ToolField.NumberField("max", "Max px (@1200px)", "36", "36"))) { m ->
            val minPx = ToolExec.num(m, "min", 18.0); val maxPx = ToolExec.num(m, "max", 36.0)
            val slope = ((maxPx - minPx) / (1200.0 - 360.0)) * 100.0
            val intercept = minPx - (slope * 360.0 / 100.0)
            val css = "font-size: clamp(${ToolExec.fmt(minPx / 16.0, 3)}rem, ${ToolExec.fmt(intercept / 16.0, 3)}rem + ${ToolExec.fmt(slope, 2)}vw, ${ToolExec.fmt(maxPx / 16.0, 3)}rem);"
            ToolResultOutput("Fluid clamp()", detailText = css, copyText = css)
        },
        // 20
        d("des_svg_wave", "SVG Section Wave Divider Builder", "Generate crisp smooth SVG wave separator for hero banners", listOf("svg", "wave", "divider"),
            listOf(ToolField.TextField("col", "Fill Hex", "#0B57D0", "#0B57D0"))) { m ->
            val col = ToolExec.str(m, "col", "#0B57D0")
            val svg = "<svg viewBox=\"0 0 1440 120\" xmlns=\"http://www.w3.org/2000/svg\"><path fill=\"$col\" d=\"M0,64 C320,120 720,0 1440,64 L1440,120 L0,120 Z\"/></svg>"
            ToolResultOutput("SVG Wave Ready", detailText = svg, copyText = svg, previewColors = listOf(col))
        },
        // 21
        d("des_svg_blob", "Organic SVG Blob Shape Maker", "Generate smooth vector organic blob path with custom color", listOf("svg", "blob", "shape"),
            listOf(ToolField.TextField("col", "Fill Hex", "#3B82F6", "#3B82F6"))) { m ->
            val col = ToolExec.str(m, "col", "#3B82F6")
            val svg = "<svg viewBox=\"0 0 200 200\" xmlns=\"http://www.w3.org/2000/svg\"><path fill=\"$col\" d=\"M44.7,-64.2C57.1,-55.8,65.7,-41.5,71.2,-26.1C76.7,-10.7,79.1,5.8,74.2,20.2C69.3,34.6,57.1,46.9,43.3,56.3C29.5,65.7,14.8,72.2,-0.8,73.3C-16.4,74.4,-32.8,70.1,-46.4,60.6C-60,51.1,-70.8,36.4,-74.8,20.1C-78.8,3.8,-76,-14.1,-67.6,-29.2C-59.2,-44.3,-45.2,-56.6,-30.4,-64.1C-15.6,-71.6,0,-74.3,15.2,-71.8C30.4,-69.3,32.3,-72.6,44.7,-64.2Z\" transform=\"translate(100 100)\"/></svg>"
            ToolResultOutput("SVG Blob", detailText = svg, copyText = svg, previewColors = listOf(col))
        },
        // 22
        d("des_svg_badge", "Shields-Style SVG Pill Badge", "Generate custom status pill SVG badge for READMEs", listOf("badge", "svg", "readme"),
            listOf(ToolField.TextField("l", "Left Label", "tools", "tools"), ToolField.TextField("r", "Right Value", "548", "548"), ToolField.TextField("c", "Color", "#0B57D0", "#0B57D0"))) { m ->
            val l = ToolExec.str(m, "l", "tools"); val r = ToolExec.str(m, "r", "548"); val c = ToolExec.str(m, "c", "#0B57D0")
            val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"130\" height=\"24\"><rect width=\"65\" height=\"24\" rx=\"4\" fill=\"#475569\"/><rect x=\"65\" width=\"65\" height=\"24\" rx=\"4\" fill=\"$c\"/><text x=\"32\" y=\"16\" fill=\"#fff\" font-size=\"12\" text-anchor=\"middle\" font-family=\"sans-serif\">$l</text><text x=\"97\" y=\"16\" fill=\"#fff\" font-size=\"12\" text-anchor=\"middle\" font-family=\"sans-serif\">$r</text></svg>"
            ToolResultOutput("$l | $r", detailText = svg, copyText = svg, previewColors = listOf("#475569", c))
        },
        // 23..38 Extra Design & CSS Utilities (16 tools -> total 38)
        d("des_pattern_dots", "CSS Polka-Dot Background Pattern", "Generate pure CSS radial-gradient dot grid pattern", listOf("pattern", "dots", "css"),
            listOf(ToolField.TextField("dot", "Dot Color", "#CBD5E1", "#CBD5E1"), ToolField.NumberField("sp", "Grid Spacing (px)", "20", "20", false))) { m ->
            val dot = ToolExec.str(m, "dot", "#CBD5E1"); val sp = ToolExec.intVal(m, "sp", 20)
            val css = "background-image: radial-gradient($dot 1.5px, transparent 1.5px);\nbackground-size: ${sp}px ${sp}px;"
            ToolResultOutput("${sp}px Dot Grid", detailText = css, copyText = css, previewColors = listOf(dot))
        },
        d("des_pattern_stripes", "CSS Diagonal Stripes Pattern", "Generate repeating-linear-gradient diagonal stripes", listOf("stripes", "pattern", "css"),
            listOf(ToolField.TextField("c1", "Stripe A", "#EFF6FF", "#EFF6FF"), ToolField.TextField("c2", "Stripe B", "#DBEAFE", "#DBEAFE"))) { m ->
            val c1 = ToolExec.str(m, "c1", "#EFF6FF"); val c2 = ToolExec.str(m, "c2", "#DBEAFE")
            val css = "background: repeating-linear-gradient(45deg, $c1, $c1 12px, $c2 12px, $c2 24px);"
            ToolResultOutput("Stripe CSS", detailText = css, copyText = css, previewColors = listOf(c1, c2))
        },
        d("des_cubic_bezier", "CSS Transition Easing Presets", "Copy smooth Material & iOS cubic-bezier() timing curves", listOf("easing", "animation", "bezier"),
            listOf(ToolField.ChoiceField("p", "Curve", listOf("Material Standard", "Decelerate (Enter)", "Accelerate (Exit)", "Spring Overshoot"), 0))) { m ->
            val curve = when (ToolExec.str(m, "p")) {
                "Decelerate (Enter)" -> "cubic-bezier(0.0, 0.0, 0.2, 1)"
                "Accelerate (Exit)" -> "cubic-bezier(0.4, 0.0, 1, 1)"
                "Spring Overshoot" -> "cubic-bezier(0.34, 1.56, 0.64, 1)"
                else -> "cubic-bezier(0.2, 0.0, 0, 1)"
            }
            ToolResultOutput(curve, detailText = "transition: all 220ms $curve;", copyText = curve)
        },
        d("des_keyframe_pulse", "CSS @keyframes Pulse Animation", "Generate clean scale & opacity CSS pulse keyframe", listOf("keyframes", "animation", "css"),
            listOf(ToolField.NumberField("dur", "Duration (s)", "1.6", "1.6"))) { m ->
            val dur = ToolExec.fmt(ToolExec.num(m, "dur", 1.6))
            val css = "@keyframes pulse {\n  0%, 100% { transform: scale(1); opacity: 1; }\n  50% { transform: scale(1.06); opacity: 0.78; }\n}\n.pulse { animation: pulse ${dur}s ease-in-out infinite; }"
            ToolResultOutput("Pulse (${dur}s)", detailText = css, copyText = css)
        },
        d("des_text_gradient", "CSS Gradient Headline Text", "Create background-clip: text gradient typography CSS", listOf("text", "gradient", "css"),
            listOf(ToolField.TextField("a", "Start Hex", "#0B57D0", "#0B57D0"), ToolField.TextField("b", "End Hex", "#06B6D4", "#06B6D4"))) { m ->
            val a = ToolExec.str(m, "a", "#0B57D0"); val b = ToolExec.str(m, "b", "#06B6D4")
            val css = "background: linear-gradient(90deg, $a, $b);\n-webkit-background-clip: text;\n-webkit-text-fill-color: transparent;"
            ToolResultOutput("Gradient Text CSS", detailText = css, copyText = css, previewColors = listOf(a, b))
        },
        d("des_m3_tonal_pair", "Material 3 Container / OnContainer Calc", "Derive soft container tint & readable foreground from primary hex", listOf("material3", "theme", "color"),
            listOf(ToolField.TextField("p", "Primary Hex", "#0B57D0", "#0B57D0"))) { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "p")) ?: return@d ToolExec.err("Invalid hex")
            val cont = Color.rgb((Color.red(c) * 0.16 + 255 * 0.84).roundToInt(), (Color.green(c) * 0.16 + 255 * 0.84).roundToInt(), (Color.blue(c) * 0.16 + 255 * 0.84).roundToInt())
            val onCont = Color.rgb((Color.red(c) * 0.45).roundToInt(), (Color.green(c) * 0.45).roundToInt(), (Color.blue(c) * 0.45).roundToInt())
            val pHex = ToolExec.colorHex6(c); val cHex = ToolExec.colorHex6(cont); val oHex = ToolExec.colorHex6(onCont)
            ToolResultOutput("Container: $cHex · Ink: $oHex", detailText = "Primary: $pHex\nContainer: $cHex\nOnContainer: $oHex", copyText = "Container=$cHex, OnContainer=$oHex", previewColors = listOf(pHex, cHex, oHex))
        },
        d("des_luminance_chk", "Perceived Brightness & Dark/Light Text", "Check whether white or dark ink reads best on a background", listOf("brightness", "ink", "luminance"),
            listOf(ToolField.TextField("bg", "Background Hex", "#0B57D0", "#0B57D0")), "Check") { m ->
            val c = ToolExec.parseHexColor(ToolExec.str(m, "bg")) ?: return@d ToolExec.err("Invalid hex")
            val lum = relLum(c)
            val ink = if (lum > 0.179) "#0F172A (Dark Ink)" else "#FFFFFF (White Ink)"
            ToolResultOutput("Use $ink", metrics = listOf(ToolResultMetric("Luminance", ToolExec.fmt(lum, 3))), previewColors = listOf(ToolExec.colorHex6(c)))
        },
        d("des_golden_grid_cols", "Golden Ratio Sidebar & Main Widths", "Split container width into 38.2% sidebar + 61.8% content", listOf("golden ratio", "layout", "sidebar"),
            listOf(ToolField.NumberField("w", "Container Width (px)", "1200", "1200", false))) { m ->
            val w = ToolExec.num(m, "w", 1200.0)
            val main = (w / 1.6180339887).roundToInt()
            ToolResultOutput("Sidebar ${w.roundToInt() - main}px · Main ${main}px")
        },
        d("des_svg_avatar_initials", "SVG Initials Avatar Generator", "Generate crisp vector circular avatar SVG with 2 initials", listOf("avatar", "svg", "initials"),
            listOf(ToolField.TextField("i", "Initials", "RT", "RT"), ToolField.TextField("bg", "Bg Hex", "#0B57D0", "#0B57D0"))) { m ->
            val i = ToolExec.str(m, "i", "RT").take(3).uppercase(); val bg = ToolExec.str(m, "bg", "#0B57D0")
            val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 120 120\"><circle cx=\"60\" cy=\"60\" r=\"60\" fill=\"$bg\"/><text x=\"60\" y=\"72\" text-anchor=\"middle\" font-family=\"sans-serif\" font-size=\"42\" font-weight=\"700\" fill=\"#fff\">$i</text></svg>"
            ToolResultOutput("$i Avatar SVG", detailText = svg, copyText = svg, previewColors = listOf(bg))
        },
        d("des_css_scrollbar", "Clean Custom Scrollbar CSS", "Generate subtle modern ::-webkit-scrollbar styling", listOf("scrollbar", "css"),
            listOf(ToolField.TextField("thumb", "Thumb Hex", "#94A3B8", "#94A3B8"))) { m ->
            val c = ToolExec.str(m, "thumb", "#94A3B8")
            val css = "::-webkit-scrollbar { width: 8px; height: 8px; }\n::-webkit-scrollbar-thumb { background: $c; border-radius: 999px; }"
            ToolResultOutput("Scrollbar CSS", detailText = css, copyText = css, previewColors = listOf(c))
        },
        d("des_clip_path", "CSS Clip-Path Polygon Generator", "Copy clean polygon clip-path for angled sections & cards", listOf("clip-path", "polygon", "css"),
            listOf(ToolField.ChoiceField("s", "Shape", listOf("Slanted Banner", "Hexagon", "Chevron Arrow", "Diamond"), 0))) { m ->
            val poly = when (ToolExec.str(m, "s")) {
                "Hexagon" -> "clip-path: polygon(25% 0%, 75% 0%, 100% 50%, 75% 100%, 25% 100%, 0% 50%);"
                "Chevron Arrow" -> "clip-path: polygon(0% 0%, 80% 0%, 100% 50%, 80% 100%, 0% 100%, 20% 50%);"
                "Diamond" -> "clip-path: polygon(50% 0%, 100% 50%, 50% 100%, 0% 50%);"
                else -> "clip-path: polygon(0 0, 100% 0, 100% 86%, 0 100%);"
            }
            ToolResultOutput(poly, copyText = poly)
        },
        d("des_aspect_css", "CSS aspect-ratio Property Snippets", "Copy modern CSS aspect-ratio rules for cards & embeds", listOf("aspect-ratio", "css"),
            listOf(ToolField.ChoiceField("r", "Preset", listOf("16 / 9 (Video)", "4 / 3 (Photo)", "1 / 1 (Square)", "9 / 16 (Shorts)"), 0))) { m ->
            val r = ToolExec.str(m, "r").substringBefore(" (")
            val css = "aspect-ratio: $r;\nobject-fit: cover;\nwidth: 100%;"
            ToolResultOutput("aspect-ratio: $r", detailText = css, copyText = css)
        },
        d("des_skeleton_shimmer", "CSS Skeleton Shimmer Loader", "Copy animated loading skeleton placeholder CSS", listOf("skeleton", "shimmer", "loading"),
            emptyList(), "Generate") {
            val css = "@keyframes shimmer { 100% { transform: translateX(100%); } }\n.skeleton { background: #E2E8F0; position: relative; overflow: hidden; }"
            ToolResultOutput("Shimmer CSS Ready", detailText = css, copyText = css, previewColors = listOf("#E2E8F0", "#F8FAFD"))
        },
        d("des_line_height_calc", "Optimal Body Line-Height Calculator", "Calculate ideal CSS line-height & measure from font size", listOf("line-height", "typography"),
            listOf(ToolField.NumberField("fs", "Font Size (px)", "16", "16"))) { m ->
            val fs = ToolExec.num(m, "fs", 16.0)
            ToolResultOutput("Line-Height: ${ToolExec.fmt(fs * 1.5, 1)}px (1.5)", metrics = listOf(ToolResultMetric("Max Width", "${ToolExec.fmt(fs * 38, 0)}px")))
        },
        d("des_css_reset_min", "Modern Minimal CSS Reset", "Copy lightweight box-sizing + img block CSS reset", listOf("css", "reset"),
            emptyList(), "Generate") {
            val css = "*, *::before, *::after { box-sizing: border-box; }\nbody { margin: 0; line-height: 1.5; -webkit-font-smoothing: antialiased; }\nimg, svg { display: block; max-width: 100%; }"
            ToolResultOutput("Minimal CSS Reset", detailText = css, copyText = css)
        },
        d("des_gradient_mesh_tokens", "UI Surface Color Token Set", "Generate Clean White & Cobalt surface elevation hexes", listOf("surface", "tokens", "theme"),
            emptyList(), "Generate") {
            val cols = listOf("#F8FAFD", "#FFFFFF", "#F1F5F9", "#0B57D0", "#0F172A")
            val d = "Canvas: #F8FAFD\nCard: #FFFFFF\nContainer: #F1F5F9\nPrimary: #0B57D0\nText: #0F172A"
            ToolResultOutput("Clean Surface Tokens", detailText = d, copyText = d, previewColors = cols)
        }
    )

    private fun relLum(color: Int): Double {
        fun lin(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(Color.red(color)) + 0.7152 * lin(Color.green(color)) + 0.0722 * lin(Color.blue(color))
    }
}
