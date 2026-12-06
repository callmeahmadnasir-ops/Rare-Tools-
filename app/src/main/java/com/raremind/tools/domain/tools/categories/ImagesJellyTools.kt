package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ImagesJellyTools {
    private fun nativeImg(id: String, title: String, subtitle: String, op: String, kw: List<String>, fields: List<ToolField> = emptyList()) =
        UtilityToolDef(id, title, subtitle, ToolCategory.IMAGES, kw, kind = ToolKind.NATIVE_IMAGE_OP, nativeOp = op, fields = fields)

    private fun calc(id: String, title: String, subtitle: String, kw: List<String>, fields: List<ToolField>, action: String = "Calculate", exec: (Map<String, String>) -> ToolResultOutput) =
        UtilityToolDef(id, title, subtitle, ToolCategory.IMAGES, kw, fields = fields, actionLabel = action, execute = exec)

    private fun presetSpec(id: String, title: String, subtitle: String, w: Int, h: Int, format: String, maxMb: String) =
        calc(id, title, subtitle, listOf("size", "preset", "dimensions"), listOf(ToolField.NumberField("scale", "Scale Factor (1x / 2x)", "1", "1")), "Inspect Spec") { m ->
            val s = ToolExec.num(m, "scale", 1.0).coerceIn(0.25, 4.0)
            val sw = (w * s).roundToInt()
            val sh = (h * s).roundToInt()
            val g = ToolExec.gcd(sw.toLong(), sh.toLong())
            ToolResultOutput(
                headline = "${sw} x ${sh} px",
                metrics = listOf(
                    ToolResultMetric("Aspect", "${sw / g}:${sh / g}"),
                    ToolResultMetric("Format", format),
                    ToolResultMetric("Target Limit", maxMb)
                ),
                copyText = "${sw}x${sh}"
            )
        }

    val all: List<UtilityToolDef> = listOf(
        // 1 (Native Flagship Image Compressor)
        UtilityToolDef("image_compressor", "Image Compressor", "Shrink JPEG, WebP, or PNG photos with resize presets", ToolCategory.IMAGES,
            listOf("compress", "jpeg", "webp", "png", "mb", "kb"), kind = ToolKind.IMAGE_COMPRESSOR_NATIVE),
        // 2..29 Native Real Image Studio Tools (Photo Picker -> Bitmap -> Save/Share)
        nativeImg("img_resizer", "Image Resizer (Custom px)", "Resize any photo to exact pixel width and height", "resize_custom", listOf("resize", "dimensions"),
            listOf(ToolField.NumberField("a", "Target Width (px)", "1080", "1080", false), ToolField.NumberField("b", "Target Height (px)", "1080", "1080", false))),
        nativeImg("img_half_size", "Image 50% Downscaler", "Shrink photo dimensions by 50% cleanly", "resize_50", listOf("downscale", "50%", "resize")),
        nativeImg("img_rotate_90", "Rotate Image 90° Clockwise", "Rotate any photo 90 degrees right", "rotate_90", listOf("rotate", "90")),
        nativeImg("img_rotate_180", "Rotate Image 180°", "Turn any photo upside down cleanly", "rotate_180", listOf("rotate", "180")),
        nativeImg("img_rotate_270", "Rotate Image 270° (90° Left)", "Rotate photo 90 degrees counter-clockwise", "rotate_270", listOf("rotate", "270")),
        nativeImg("img_flip_horizontal", "Flip Image Horizontally", "Mirror photo left-to-right", "flip_h", listOf("flip", "mirror", "horizontal")),
        nativeImg("img_flip_vertical", "Flip Image Vertically", "Flip photo top-to-bottom", "flip_v", listOf("flip", "vertical")),
        nativeImg("img_crop_square", "Square Cropper (1:1)", "Center-crop any photo into 1:1 square", "crop_square", listOf("crop", "square", "1:1")),
        nativeImg("img_crop_16_9", "Widescreen Cropper (16:9)", "Center-crop photo to 16:9 video aspect", "crop_16_9", listOf("crop", "16:9", "widescreen")),
        nativeImg("img_crop_9_16", "Portrait Story Cropper (9:16)", "Center-crop photo for Stories, Shorts & Reels", "crop_9_16", listOf("crop", "9:16", "stories")),
        nativeImg("img_crop_4_5", "Portrait Feed Cropper (4:5)", "Center-crop photo for Instagram 4:5 posts", "crop_4_5", listOf("crop", "4:5", "feed")),
        nativeImg("img_circle_crop", "Circle Avatar Cropper", "Mask photo into transparent circular PNG avatar", "crop_circle", listOf("circle", "avatar", "png")),
        nativeImg("img_rounded_corners", "Rounded Corners Maker", "Apply smooth rounded corners with transparent edges", "rounded_corners", listOf("rounded", "corners", "png")),
        nativeImg("img_grayscale", "Black & White Filter", "Convert color photos to clean grayscale", "grayscale", listOf("bw", "grayscale", "filter")),
        nativeImg("img_sepia", "Vintage Sepia Filter", "Apply warm classic sepia tone to photos", "sepia", listOf("sepia", "vintage", "filter")),
        nativeImg("img_invert", "Color Negative Inverter", "Invert RGB channels for negative effect", "invert", listOf("invert", "negative")),
        nativeImg("img_brightness", "Photo Brightness Booster", "Brighten underexposed photos locally", "brightness_boost", listOf("brightness", "light", "exposure")),
        nativeImg("img_contrast", "Photo Contrast Booster", "Increase midtone contrast and punch", "contrast_boost", listOf("contrast", "filter")),
        nativeImg("img_vibrance", "Color Saturation Booster", "Make photo colors pop cleanly", "vibrance_boost", listOf("saturation", "vibrance", "color")),
        nativeImg("img_pixelate", "Pixelate & Censor Image", "Pixelate photo for retro art or privacy masking", "pixelate", listOf("pixelate", "censor", "redact"),
            listOf(ToolField.NumberField("a", "Block Strength (4-64)", "18", "18", false))),
        nativeImg("img_blur", "Soft Privacy Blur", "Apply fast Gaussian-style soft blur to photos", "blur_soft", listOf("blur", "privacy")),
        nativeImg("img_watermark", "Image Watermark Stamper", "Stamp custom copyright watermark text on photo", "watermark", listOf("watermark", "copyright"),
            listOf(ToolField.TextField("a", "Watermark Text", "© Rare Tools", "© Rare Tools"))),
        nativeImg("img_polaroid_border", "White Border Frame Adder", "Add crisp white gallery border around photos", "border_frame", listOf("border", "frame", "polaroid")),
        nativeImg("img_convert_png", "Image to PNG Converter", "Convert JPEG/WebP/HEIC into lossless PNG", "convert_png", listOf("png", "convert")),
        nativeImg("img_convert_jpg", "Image to JPEG Converter", "Convert PNG/WebP to universal JPEG", "convert_jpg", listOf("jpg", "jpeg", "convert")),
        nativeImg("img_convert_webp", "Image to WebP Converter", "Convert photos into compact modern WebP", "convert_webp", listOf("webp", "convert")),
        nativeImg("img_strip_exif", "EXIF & GPS Metadata Stripper", "Re-encode photo cleanly with zero camera/GPS EXIF tags", "strip_exif_jpg", listOf("exif", "gps", "privacy", "metadata")),
        nativeImg("img_inspector", "Image Info & Palette Extractor", "Read dimensions, EXIF tags & dominant hex colors", "inspect_info", listOf("exif", "info", "palette", "colors")),
        nativeImg("img_to_base64", "Image to Base64 Data URI", "Encode local photo as Base64 data:image string", "to_base64", listOf("base64", "datauri")),
        nativeImg("img_favicon_512", "Favicon 512x512 Square PNG", "Crop and resize any logo into crisp 512px PNG icon", "favicon_512", listOf("favicon", "icon", "512")),
        nativeImg("img_yt_thumb", "1280x720 Thumbnail Resizer", "Auto-crop and scale image to 1280x720 HD", "youtube_thumb_1280", listOf("thumbnail", "1280x720")),
        nativeImg("img_avatar_maker", "Profile Picture Rounder (512px)", "Crop & resize crisp 512px circular avatar PNG", "social_avatar", listOf("avatar", "profile")),

        // 34..72 Image Math, Aspect, Print, DPI, Sprite, SVG & Format Calculators (39 tools -> total 72)
        calc("img_aspect_calc", "Aspect Ratio & Scaler", "Simplify W:H ratio and scale to target width", listOf("aspect", "ratio", "scale"),
            listOf(ToolField.NumberField("w", "Width", "1920", "1920", false), ToolField.NumberField("h", "Height", "1080", "1080", false), ToolField.NumberField("tw", "Target Width", "1280", "1280", false))) { m ->
            val w = ToolExec.intVal(m, "w", 1920).coerceAtLeast(1)
            val h = ToolExec.intVal(m, "h", 1080).coerceAtLeast(1)
            val tw = ToolExec.intVal(m, "tw", 1280).coerceAtLeast(1)
            val g = ToolExec.gcd(w.toLong(), h.toLong()).toInt()
            val th = ((tw.toDouble() * h) / w).roundToInt().coerceAtLeast(1)
            ToolResultOutput("${tw} x $th (${w / g}:${h / g})", metrics = listOf(ToolResultMetric("Ratio", "${w / g}:${h / g}"), ToolResultMetric("Scaled Height", "$th px")))
        },
        calc("img_megapixel_calc", "Megapixel & Print Size Calculator", "Calculate total pixels & inches at 300 DPI", listOf("megapixel", "print", "dpi"),
            listOf(ToolField.NumberField("w", "Width (px)", "4000", "4000", false), ToolField.NumberField("h", "Height (px)", "3000", "3000", false), ToolField.NumberField("dpi", "Print DPI", "300", "300", false))) { m ->
            val w = ToolExec.num(m, "w", 4000.0).coerceAtLeast(1.0)
            val h = ToolExec.num(m, "h", 3000.0).coerceAtLeast(1.0)
            val dpi = ToolExec.num(m, "dpi", 300.0).coerceAtLeast(1.0)
            ToolResultOutput("${ToolExec.fmt((w * h) / 1_000_000.0)} MP", metrics = listOf(ToolResultMetric("Print (in)", "${ToolExec.fmt(w / dpi, 1)} x ${ToolExec.fmt(h / dpi, 1)}"), ToolResultMetric("Raw RGBA", "${ToolExec.fmt((w * h * 4) / (1024 * 1024))} MB")))
        },
        calc("img_print_to_px", "Print Inches/CM to Pixels (DPI)", "Convert physical print dimensions to exact canvas px", listOf("print", "inches", "cm", "dpi"),
            listOf(ToolField.NumberField("w", "Width (in)", "8.5", "8.5"), ToolField.NumberField("h", "Height (in)", "11", "11"), ToolField.NumberField("dpi", "DPI", "300", "300", false))) { m ->
            val w = ToolExec.num(m, "w", 8.5)
            val h = ToolExec.num(m, "h", 11.0)
            val dpi = ToolExec.num(m, "dpi", 300.0)
            ToolResultOutput("${(w * dpi).roundToInt()} x ${(h * dpi).roundToInt()} px")
        },
        calc("img_ppi_screen", "Screen PPI Density Calculator", "Calculate exact Pixels Per Inch from diagonal & resolution", listOf("ppi", "dpi", "display"),
            listOf(ToolField.NumberField("w", "Width px", "2400", "2400", false), ToolField.NumberField("h", "Height px", "1080", "1080", false), ToolField.NumberField("diag", "Diagonal (in)", "6.5", "6.5"))) { m ->
            val w = ToolExec.num(m, "w", 2400.0)
            val h = ToolExec.num(m, "h", 1080.0)
            val d = ToolExec.num(m, "diag", 6.5).coerceAtLeast(0.1)
            val ppi = sqrt(w * w + h * h) / d
            ToolResultOutput("${ToolExec.fmt(ppi, 1)} PPI")
        },
        calc("img_raw_bitmap_mem", "Android Bitmap RAM Estimator", "Calculate ARGB_8888 vs RGB_565 decoded memory usage", listOf("bitmap", "ram", "memory"),
            listOf(ToolField.NumberField("w", "Width px", "4032", "4032", false), ToolField.NumberField("h", "Height px", "3024", "3024", false))) { m ->
            val px = ToolExec.num(m, "w", 4032.0) * ToolExec.num(m, "h", 3024.0)
            ToolResultOutput("ARGB_8888: ${ToolExec.fmt((px * 4) / (1024 * 1024))} MB", metrics = listOf(ToolResultMetric("RGB_565", "${ToolExec.fmt((px * 2) / (1024 * 1024))} MB")))
        },
        calc("img_placeholder_svg", "Placeholder Image SVG Generator", "Generate crisp WxH placeholder SVG with custom color & label", listOf("placeholder", "svg", "mockup"),
            listOf(
                ToolField.NumberField("w", "Width", "800", "800", false),
                ToolField.NumberField("h", "Height", "450", "450", false),
                ToolField.TextField("bg", "Background Hex", "#E2E8F0", "#E2E8F0"),
                ToolField.TextField("lbl", "Label", "800 x 450", "800 x 450")
            ), "Generate SVG") { m ->
            val w = ToolExec.intVal(m, "w", 800).coerceAtLeast(10)
            val h = ToolExec.intVal(m, "h", 450).coerceAtLeast(10)
            val bg = ToolExec.str(m, "bg", "#E2E8F0")
            val lbl = ToolExec.str(m, "lbl", "$w x $h")
            val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"$w\" height=\"$h\"><rect width=\"100%\" height=\"100%\" fill=\"$bg\"/><text x=\"50%\" y=\"50%\" dominant-baseline=\"middle\" text-anchor=\"middle\" font-family=\"sans-serif\" font-size=\"28\" fill=\"#334155\">$lbl</text></svg>"
            ToolResultOutput("${w}x${h} SVG Ready", detailText = svg, copyText = svg, previewColors = listOf(bg))
        },
        calc("img_svg_favicon", "Emoji / Initials Favicon SVG", "Generate lightweight SVG favicon with emoji or letter", listOf("favicon", "svg", "icon"),
            listOf(ToolField.TextField("e", "Emoji or Initial", "⚡", "⚡"), ToolField.TextField("bg", "Bg Hex", "#0B57D0", "#0B57D0")), "Generate") { m ->
            val e = ToolExec.str(m, "e", "⚡")
            val bg = ToolExec.str(m, "bg", "#0B57D0")
            val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 100 100\"><rect width=\"100\" height=\"100\" rx=\"22\" fill=\"$bg\"/><text y=\"0.9em\" x=\"50%\" text-anchor=\"middle\" font-size=\"70\">$e</text></svg>"
            ToolResultOutput("SVG Favicon Ready", detailText = svg, copyText = svg, previewColors = listOf(bg))
        },
        calc("img_favicon_html", "Favicon HTML <link> Tags Builder", "Copy full multi-size favicon & Apple Touch Icon HTML", listOf("favicon", "html"),
            emptyList(), "Generate HTML") {
            val out = "<link rel=\"icon\" type=\"image/png\" sizes=\"32x32\" href=\"/favicon-32x32.png\">\n<link rel=\"icon\" type=\"image/png\" sizes=\"16x16\" href=\"/favicon-16x16.png\">\n<link rel=\"apple-touch-icon\" sizes=\"180x180\" href=\"/apple-touch-icon.png\">"
            ToolResultOutput("Favicon HTML Tags", detailText = out, copyText = out)
        },
        calc("img_sprite_coords", "Sprite Sheet Grid Calculator", "Compute exact X,Y offsets for N frames in a sprite sheet", listOf("sprite", "gamedev", "grid"),
            listOf(ToolField.NumberField("w", "Tile Width", "64", "64", false), ToolField.NumberField("h", "Tile Height", "64", "64", false), ToolField.NumberField("cols", "Columns", "4", "4", false), ToolField.NumberField("idx", "Frame Index (0-based)", "5", "5", false))) { m ->
            val w = ToolExec.intVal(m, "w", 64)
            val h = ToolExec.intVal(m, "h", 64)
            val cols = ToolExec.intVal(m, "cols", 4).coerceAtLeast(1)
            val idx = ToolExec.intVal(m, "idx", 5).coerceAtLeast(0)
            val x = (idx % cols) * w
            val y = (idx / cols) * h
            ToolResultOutput("x=$x, y=$y (${w}x${h})", copyText = "background-position: -${x}px -${y}px;")
        },
        calc("img_srcset_gen", "Responsive <img> srcset Builder", "Generate responsive HTML srcset & sizes snippet", listOf("srcset", "responsive", "html"),
            listOf(ToolField.TextField("base", "Image Base Path", "/img/hero", "/img/hero"), ToolField.TextField("ext", "Extension", "webp", "webp")), "Build") { m ->
            val b = ToolExec.str(m, "base", "/img/hero")
            val e = ToolExec.str(m, "ext", "webp")
            val out = "<img src=\"$b-800.$e\"\n  srcset=\"$b-400.$e 400w, $b-800.$e 800w, $b-1600.$e 1600w\"\n  sizes=\"(max-width: 600px) 100vw, 800px\" alt=\"Image\" loading=\"lazy\" />"
            ToolResultOutput("srcset Ready", detailText = out, copyText = out)
        },
        calc("img_picture_webp", "HTML <picture> AVIF/WebP Fallback", "Build progressive <picture> tag with JPEG fallback", listOf("picture", "avif", "webp"),
            listOf(ToolField.TextField("n", "Image Name", "banner", "banner")), "Generate") { m ->
            val n = ToolExec.str(m, "n", "banner")
            val out = "<picture>\n  <source srcset=\"$n.avif\" type=\"image/avif\" />\n  <source srcset=\"$n.webp\" type=\"image/webp\" />\n  <img src=\"$n.jpg\" alt=\"$n\" loading=\"lazy\" />\n</picture>"
            ToolResultOutput("<picture> Snippet", detailText = out, copyText = out)
        },
        calc("img_golden_crop", "Golden Ratio Crop Dimensions", "Calculate 1.618:1 landscape & portrait crop box", listOf("golden ratio", "crop", "composition"),
            listOf(ToolField.NumberField("w", "Long Side (px)", "1920", "1920", false))) { m ->
            val w = ToolExec.num(m, "w", 1920.0)
            val shortSide = (w / 1.6180339887).roundToInt()
            ToolResultOutput("${w.roundToInt()} x $shortSide px")
        },
        calc("img_rule_thirds", "Rule of Thirds Guide Coordinates", "Calculate 1/3 and 2/3 power-point lines for any image", listOf("thirds", "composition", "grid"),
            listOf(ToolField.NumberField("w", "Width (px)", "1920", "1920", false), ToolField.NumberField("h", "Height (px)", "1080", "1080", false))) { m ->
            val w = ToolExec.intVal(m, "w", 1920)
            val h = ToolExec.intVal(m, "h", 1080)
            val d = "Vertical X: ${w / 3}px, ${(w * 2) / 3}px\nHorizontal Y: ${h / 3}px, ${(h * 2) / 3}px"
            ToolResultOutput("X: ${w / 3}, ${(w * 2) / 3} · Y: ${h / 3}, ${(h * 2) / 3}", detailText = d)
        },
        calc("img_css_filter_gen", "CSS Image Filter Builder", "Generate CSS filter string for blur, grayscale, contrast & hue", listOf("css", "filter", "blur"),
            listOf(ToolField.NumberField("blur", "Blur (px)", "0", "0"), ToolField.NumberField("bri", "Brightness %", "105", "105"), ToolField.NumberField("con", "Contrast %", "110", "110"), ToolField.NumberField("sat", "Saturate %", "115", "115")), "Build CSS") { m ->
            val css = "filter: blur(${ToolExec.intVal(m, "blur", 0)}px) brightness(${ToolExec.intVal(m, "bri", 105)}%) contrast(${ToolExec.intVal(m, "con", 110)}%) saturate(${ToolExec.intVal(m, "sat", 115)}%);"
            ToolResultOutput("CSS Filter Ready", detailText = css, copyText = css)
        },
        calc("img_paper_a_series", "ISO Paper Sizes to Pixels (300 DPI)", "Look up A3, A4, A5 & A6 exact pixel dimensions at 300 DPI", listOf("a4", "a5", "paper", "dpi"),
            listOf(ToolField.ChoiceField("p", "Paper", listOf("A4 (210x297mm)", "A3 (297x420mm)", "A5 (148x210mm)", "US Letter (8.5x11in)"), 0))) { m ->
            val out = when {
                "A3" in ToolExec.str(m, "p") -> "3508 x 4961 px"
                "A5" in ToolExec.str(m, "p") -> "1748 x 2480 px"
                "Letter" in ToolExec.str(m, "p") -> "2550 x 3300 px"
                else -> "2480 x 3508 px"
            }
            ToolResultOutput("$out @ 300 DPI", copyText = out)
        },
        calc("img_passport_px", "Passport Photo Pixel Size Calc", "Get exact pixel canvas for 2x2in or 35x45mm ID photos", listOf("passport", "id photo", "35x45"),
            listOf(ToolField.ChoiceField("t", "Standard", listOf("US 2x2 in (600x600)", "UK/EU/PK 35x45mm (413x531)"), 0))) { m ->
            val out = if ("35x45" in ToolExec.str(m, "t")) "413 x 531 px @ 300 DPI" else "600 x 600 px @ 300 DPI"
            ToolResultOutput(out, copyText = out)
        },
        calc("img_format_advisor", "Image Format Selector Guide", "Choose best format (WebP, AVIF, PNG, JPEG, SVG) for your use case", listOf("webp", "avif", "png", "jpeg"),
            listOf(ToolField.ChoiceField("u", "Use Case", listOf("Web Photo (Smallest)", "Transparent Logo", "Crisp UI Icon", "Universal Email/Print"), 0))) { m ->
            val rec = when {
                "Transparent" in ToolExec.str(m, "u") -> "WebP Lossless or PNG-24"
                "Icon" in ToolExec.str(m, "u") -> "SVG Vector (infinite scaling)"
                "Universal" in ToolExec.str(m, "u") -> "JPEG (90% quality)"
                else -> "WebP or AVIF (25-40% smaller than JPEG)"
            }
            ToolResultOutput(rec)
        },
        calc("img_aspect_gcd", "Exact Ratio Simplifier", "Reduce any pixel width & height to lowest integer ratio", listOf("ratio", "gcd"),
            listOf(ToolField.NumberField("w", "Width", "2560", "2560", false), ToolField.NumberField("h", "Height", "1440", "1440", false))) { m ->
            val w = ToolExec.intVal(m, "w", 2560).toLong().coerceAtLeast(1)
            val h = ToolExec.intVal(m, "h", 1440).toLong().coerceAtLeast(1)
            val g = ToolExec.gcd(w, h)
            ToolResultOutput("${w / g}:${h / g}")
        },
        calc("img_resize_percent", "Percentage Scale Calculator", "Calculate new width & height after percentage zoom", listOf("percent", "resize"),
            listOf(ToolField.NumberField("w", "Width", "1920", "1920", false), ToolField.NumberField("h", "Height", "1080", "1080", false), ToolField.NumberField("p", "Scale %", "75", "75"))) { m ->
            val s = ToolExec.num(m, "p", 75.0) / 100.0
            val nw = (ToolExec.num(m, "w", 1920.0) * s).roundToInt()
            val nh = (ToolExec.num(m, "h", 1080.0) * s).roundToInt()
            ToolResultOutput("${nw} x $nh px")
        },
        calc("img_fit_box", "Contain / Fit-Inside Box Calculator", "Scale image proportionally to fit max bounding box", listOf("fit", "contain", "bounds"),
            listOf(ToolField.NumberField("w", "Image W", "4000", "4000", false), ToolField.NumberField("h", "Image H", "2250", "2250", false), ToolField.NumberField("mw", "Max W", "1080", "1080", false), ToolField.NumberField("mh", "Max H", "1080", "1080", false))) { m ->
            val w = ToolExec.num(m, "w", 4000.0).coerceAtLeast(1.0)
            val h = ToolExec.num(m, "h", 2250.0).coerceAtLeast(1.0)
            val s = minOf(ToolExec.num(m, "mw", 1080.0) / w, ToolExec.num(m, "mh", 1080.0) / h)
            ToolResultOutput("${(w * s).roundToInt()} x ${(h * s).roundToInt()} px")
        },
        calc("img_cover_crop", "Cover / Center-Crop Calculator", "Calculate source crop rect for exact target aspect", listOf("cover", "crop"),
            listOf(ToolField.NumberField("w", "Source W", "1920", "1920", false), ToolField.NumberField("h", "Source H", "1080", "1080", false), ToolField.NumberField("tw", "Target W", "1080", "1080", false), ToolField.NumberField("th", "Target H", "1350", "1350", false))) { m ->
            val w = ToolExec.num(m, "w", 1920.0)
            val h = ToolExec.num(m, "h", 1080.0)
            val tr = ToolExec.num(m, "tw", 1080.0) / ToolExec.num(m, "th", 1350.0).coerceAtLeast(1.0)
            val cw = if (w / h > tr) (h * tr).roundToInt() else w.roundToInt()
            val ch = if (w / h > tr) h.roundToInt() else (w / tr).roundToInt()
            ToolResultOutput("Crop Box: ${cw} x $ch px")
        },
        calc("img_grid_3x3_calc", "3x3 Photo Grid Split Dimensions", "Compute each tile pixel size for a 3x3 grid post", listOf("grid", "3x3", "split"),
            listOf(ToolField.NumberField("w", "Image W", "3240", "3240", false), ToolField.NumberField("h", "Image H", "3240", "3240", false))) { m ->
            ToolResultOutput("Each of 9 tiles: ${ToolExec.intVal(m, "w", 3240) / 3} x ${ToolExec.intVal(m, "h", 3240) / 3} px")
        },
        calc("img_pixel_pitch", "Display Pixel Pitch (mm) Calculator", "Measure sub-pixel dot pitch in millimeters", listOf("pitch", "monitor", "mm"),
            listOf(ToolField.NumberField("ppi", "Screen PPI", "109", "109"))) { m ->
            val ppi = ToolExec.num(m, "ppi", 109.0).coerceAtLeast(1.0)
            ToolResultOutput("${ToolExec.fmt(25.4 / ppi, 4)} mm")
        },
        calc("img_file_size_est", "Uncompressed vs JPEG Size Estimator", "Estimate compressed JPEG file size from resolution & quality", listOf("filesize", "jpeg", "estimate"),
            listOf(ToolField.NumberField("w", "Width", "1920", "1920", false), ToolField.NumberField("h", "Height", "1080", "1080", false), ToolField.NumberField("q", "JPEG Quality (1-100)", "80", "80", false))) { m ->
            val rawKb = (ToolExec.num(m, "w", 1920.0) * ToolExec.num(m, "h", 1080.0) * 3.0) / 1024.0
            val ratio = (100 - ToolExec.num(m, "q", 80.0).coerceIn(10.0, 99.0)) * 0.45 + 6.0
            ToolResultOutput("~${ToolExec.fmt(rawKb / ratio, 0)} KB JPEG", metrics = listOf(ToolResultMetric("Raw RGB", "${ToolExec.fmt(rawKb / 1024.0)} MB")))
        },
        calc("img_svg_circle_path", "SVG Circle & Ring Progress Builder", "Generate SVG ring progress meter with custom %", listOf("svg", "ring", "progress"),
            listOf(ToolField.NumberField("pct", "Percent (0-100)", "75", "75"), ToolField.TextField("col", "Stroke Hex", "#0B57D0", "#0B57D0")), "Generate") { m ->
            val pct = ToolExec.num(m, "pct", 75.0).coerceIn(0.0, 100.0)
            val c = 251.327
            val offset = c * (1.0 - pct / 100.0)
            val col = ToolExec.str(m, "col", "#0B57D0")
            val svg = "<svg viewBox=\"0 0 100 100\" width=\"100\" height=\"100\"><circle cx=\"50\" cy=\"50\" r=\"40\" stroke=\"#E2E8F0\" stroke-width=\"10\" fill=\"none\"/><circle cx=\"50\" cy=\"50\" r=\"40\" stroke=\"$col\" stroke-width=\"10\" fill=\"none\" stroke-dasharray=\"$c\" stroke-dashoffset=\"${ToolExec.fmt(offset, 1)}\" transform=\"rotate(-90 50 50)\"/></svg>"
            ToolResultOutput("${pct.roundToInt()}% SVG Ring", detailText = svg, copyText = svg, previewColors = listOf(col))
        },
        calc("img_base64_to_bytes", "Image Base64 Size Inspector", "Compute decoded image size from Base64 string length", listOf("base64", "size"),
            listOf(ToolField.NumberField("chars", "Base64 Characters", "136534", "136534", false))) { m ->
            val chars = ToolExec.num(m, "chars", 136534.0)
            val bytes = chars * 0.75
            ToolResultOutput("~${ToolExec.fmt(bytes / 1024.0)} KB decoded")
        },
        calc("img_android_mipmap", "Android Launcher Icon Sizes", "Calculate exact px for mdpi, hdpi, xhdpi, xxhdpi & xxxhdpi", listOf("android", "mipmap", "icon"),
            listOf(ToolField.NumberField("base", "Base Size (dp, default 48)", "48", "48", false))) { m ->
            val b = ToolExec.intVal(m, "base", 48)
            val d = "mdpi: ${b}px\nhdpi: ${(b * 1.5).roundToInt()}px\nxhdpi: ${b * 2}px\nxxhdpi: ${b * 3}px\nxxxhdpi: ${b * 4}px\nPlay Store: 512px"
            ToolResultOutput("${b}dp -> ${b * 4}px xxxhdpi", detailText = d, copyText = d)
        },
        calc("img_ios_icon_sizes", "iOS AppIcon Pixel Matrix", "List @2x and @3x icon pixel sizes from point size", listOf("ios", "icon", "px"),
            listOf(ToolField.NumberField("pt", "Base Points (e.g. 60)", "60", "60", false))) { m ->
            val pt = ToolExec.intVal(m, "pt", 60)
            ToolResultOutput("@2x: ${pt * 2}px · @3x: ${pt * 3}px")
        },
        calc("img_social_ig_square", "Instagram Square Post Spec", "Optimal 1:1 photo dimensions and compression guide", listOf("instagram", "square"), listOf(), "Inspect") {
            ToolResultOutput("1080 x 1080 px (1:1)")
        },
        // 62..72 Social & Web Image Dimension Presets (11 tools)
        presetSpec("img_spec_ig_portrait", "Instagram Portrait Post Spec", "Optimal 4:5 vertical feed dimensions", 1080, 1350, "JPEG/PNG", "30 MB"),
        presetSpec("img_spec_story", "Stories / Reels / Shorts Spec", "Full-screen 9:16 vertical canvas dimensions", 1080, 1920, "PNG/JPEG", "30 MB"),
        presetSpec("img_spec_yt_banner", "YouTube Channel Banner Spec", "TV/Desktop/Mobile safe banner resolution", 2560, 1440, "PNG/JPEG", "6 MB"),
        presetSpec("img_spec_yt_thumb_spec", "YouTube Thumbnail Spec", "16:9 HD thumbnail dimensions", 1280, 720, "JPEG/PNG", "2 MB"),
        presetSpec("img_spec_og_card", "OpenGraph Link Preview Spec", "Standard og:image social share card size", 1200, 630, "PNG/JPEG", "5 MB"),
        presetSpec("img_spec_x_header", "X / Twitter Header Spec", "3:1 widescreen profile banner resolution", 1500, 500, "PNG/JPEG", "5 MB"),
        presetSpec("img_spec_li_banner", "LinkedIn Cover Banner Spec", "4:1 personal profile cover size", 1584, 396, "PNG/JPEG", "8 MB"),
        presetSpec("img_spec_fb_cover", "Facebook Page Cover Spec", "Desktop & mobile balanced cover image", 851, 315, "PNG/JPEG", "4 MB"),
        presetSpec("img_spec_play_feature", "Google Play Feature Graphic", "Required Play Store listing banner size", 1024, 500, "PNG/JPEG", "15 MB"),
        presetSpec("img_spec_4k_wall", "4K UHD Wallpaper Spec", "Ultra-HD 16:9 desktop/TV wallpaper", 3840, 2160, "PNG/WebP", "10 MB")
    )
}
