package com.raremind.tools.domain.tools

enum class ToolCategory(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String
) {
    STUDENTS(
        id = "students",
        title = "Students & Study",
        shortLabel = "Students",
        description = "GPA, grades, citations, equations & study calculators"
    ),
    YOUTUBERS(
        id = "youtubers",
        title = "YouTubers & Creators",
        shortLabel = "YouTubers",
        description = "Titles, tags, RPM, bitrate, chapters & channel tools"
    ),
    TEACHERS(
        id = "teachers",
        title = "Teachers & Class",
        shortLabel = "Teachers",
        description = "Grading, bell curves, attendance, rubrics & teams"
    ),
    EDITORS(
        id = "editors",
        title = "Editors & Media",
        shortLabel = "Editors",
        description = "Image compression, colors, contrast, DPI, FPS & aspect"
    ),
    TEXT(
        id = "text",
        title = "Text & Writing",
        shortLabel = "Text",
        description = "Case, cleanup, diff, extractors & text transforms"
    ),
    MATH(
        id = "math",
        title = "Math & Finance",
        shortLabel = "Math",
        description = "EMI, interest, margins, geometry, stats & health"
    ),
    CONVERTERS(
        id = "converters",
        title = "Unit Converters",
        shortLabel = "Converters",
        description = "Length, weight, temp, data, time & number bases"
    ),
    SECURITY(
        id = "security",
        title = "QR & Security",
        shortLabel = "Security",
        description = "QR codes, passwords, hashes, Base64 & JWT"
    ),
    PRODUCTIVITY(
        id = "productivity",
        title = "Productivity & Daily",
        shortLabel = "Productivity",
        description = "Timers, stopwatch, WPM, splits & focus tools"
    ),
    DEVELOPER(
        id = "developer",
        title = "Developer & SEO",
        shortLabel = "Developer",
        description = "JSON, regex, UTM, CIDR, dp/px & CSS generators"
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
    TIMER_POMODORO,
    TIMER_STOPWATCH,
    TIMER_INTERVAL,
    TIMER_BREATHING,
    TYPING_WPM
}

data class ToolResultMetric(
    val label: String,
    val value: String
)

data class ToolResultOutput(
    val headline: String,
    val metrics: List<ToolResultMetric> = emptyList(),
    val detailText: String = "",
    val copyText: String = detailText.ifBlank { headline },
    val isError: Boolean = false
)

data class UtilityToolDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ToolCategory,
    val keywords: List<String> = emptyList(),
    val kind: ToolKind = ToolKind.STANDARD,
    val fields: List<ToolField> = emptyList(),
    val actionLabel: String = "Calculate",
    val execute: (Map<String, String>) -> ToolResultOutput = { ToolResultOutput("Ready") }
)
