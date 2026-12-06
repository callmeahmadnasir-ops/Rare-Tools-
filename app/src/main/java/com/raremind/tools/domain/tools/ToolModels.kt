package com.raremind.tools.domain.tools

enum class ToolCategory(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String
) {
    DEVELOPER(
        id = "developer",
        title = "Developer",
        shortLabel = "Developer",
        description = "Formatters, diff, regex, JWT, HTTP, Git & encodings"
    ),
    IMAGES(
        id = "images",
        title = "Images",
        shortLabel = "Images",
        description = "Compress, resize, crop, filter, convert & strip EXIF"
    ),
    UTILITIES(
        id = "utilities",
        title = "Utilities",
        shortLabel = "Utilities",
        description = "QR codes, barcodes, converters, clocks & calculators"
    ),
    TEXT(
        id = "text",
        title = "Text",
        shortLabel = "Text",
        description = "Word count, case transform, clean, diff & Markdown"
    ),
    PDF(
        id = "pdf",
        title = "PDF",
        shortLabel = "PDF",
        description = "Merge, split, compress, rotate, watermark & PDF docs"
    ),
    DESIGN(
        id = "design",
        title = "Design",
        shortLabel = "Design",
        description = "Gradients, shadows, glassmorphism, palettes & CSS"
    ),
    MEDIA(
        id = "media",
        title = "Media",
        shortLabel = "Media",
        description = "Video frames, metadata, BPM, bitrate & subtitles"
    ),
    DATA(
        id = "data",
        title = "Data",
        shortLabel = "Data",
        description = "JSON, CSV, YAML, XML, SQL & statistical tools"
    ),
    SECURITY(
        id = "security",
        title = "Security",
        shortLabel = "Security",
        description = "Passwords, hashes, AES-256, redaction & token checks"
    ),
    SOCIAL(
        id = "social",
        title = "Social",
        shortLabel = "Social",
        description = "Captions, hashtags, OG cards, limits & creator metrics"
    ),
    BUSINESS(
        id = "business",
        title = "Business",
        shortLabel = "Business",
        description = "Invoices, receipts, quotes, margins, ROI & payroll"
    ),
    FILES(
        id = "files",
        title = "Files",
        shortLabel = "Files",
        description = "ZIP creator/extractor, hex dump, magic bytes & hashes"
    )
}

sealed interface ToolField {
    val key: String
    val label: String

    data class NumberField(
        override val key: String,
        override val label: String,
        val hint: String = "",
        val defaultValue: String = "",
        val allowDecimal: Boolean = true
    ) : ToolField

    data class TextField(
        override val key: String,
        override val label: String,
        val hint: String = "",
        val defaultValue: String = "",
        val singleLine: Boolean = true,
        val minLines: Int = 1
    ) : ToolField

    data class ChoiceField(
        override val key: String,
        override val label: String,
        val options: List<String>,
        val defaultIndex: Int = 0
    ) : ToolField
}

enum class ToolKind {
    STANDARD,
    IMAGE_COMPRESSOR_NATIVE,
    QR_GENERATOR_NATIVE,
    NATIVE_IMAGE_OP,
    NATIVE_PDF_OP,
    NATIVE_FILE_OP,
    NATIVE_MEDIA_OP,
    TIMER_POMODORO,
    TIMER_STOPWATCH,
    TIMER_INTERVAL,
    TIMER_BREATHING,
    TYPING_WPM,
    TAP_TEMPO_BPM,
    SCIENTIFIC_CALC,
    TALLY_COUNTER
}

data class ToolResultMetric(
    val label: String,
    val value: String
)

data class BarcodeSpec(
    val content: String,
    val formatName: String
)

data class ToolResultOutput(
    val headline: String,
    val metrics: List<ToolResultMetric> = emptyList(),
    val detailText: String = "",
    val copyText: String = detailText.ifBlank { headline },
    val isError: Boolean = false,
    val previewColors: List<String> = emptyList(),
    val barcodeSpec: BarcodeSpec? = null
)

data class UtilityToolDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ToolCategory,
    val keywords: List<String> = emptyList(),
    val kind: ToolKind = ToolKind.STANDARD,
    val nativeOp: String = "",
    val fields: List<ToolField> = emptyList(),
    val actionLabel: String = "Run Tool",
    val execute: (Map<String, String>) -> ToolResultOutput = { ToolResultOutput("Ready") }
)
