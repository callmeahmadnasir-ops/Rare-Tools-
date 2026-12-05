package com.raremind.tools.domain.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import com.raremind.tools.domain.tools.categories.ConverterTools
import com.raremind.tools.domain.tools.categories.CreatorTools
import com.raremind.tools.domain.tools.categories.DeveloperTools
import com.raremind.tools.domain.tools.categories.EditorTools
import com.raremind.tools.domain.tools.categories.MathTools
import com.raremind.tools.domain.tools.categories.ProductivityTools
import com.raremind.tools.domain.tools.categories.SecurityTools
import com.raremind.tools.domain.tools.categories.StudentTools
import com.raremind.tools.domain.tools.categories.TeacherTools
import com.raremind.tools.domain.tools.categories.TextTools

object ToolCatalog {
    val categories: List<ToolCategory> = ToolCategory.entries

    val allTools: List<UtilityToolDef> = (
        StudentTools.all +
            CreatorTools.all +
            TeacherTools.all +
            EditorTools.all +
            TextTools.all +
            MathTools.all +
            ConverterTools.all +
            SecurityTools.all +
            ProductivityTools.all +
            DeveloperTools.all
        )

    private val byId: Map<String, UtilityToolDef> = allTools.associateBy { it.id }

    private val byCategory: Map<ToolCategory, List<UtilityToolDef>> = allTools.groupBy { it.category }

    fun findById(id: String): UtilityToolDef? = byId[id]

    fun toolsFor(category: ToolCategory?): List<UtilityToolDef> {
        return if (category == null) allTools else byCategory[category].orEmpty()
    }

    fun filter(query: String, category: ToolCategory? = null): List<UtilityToolDef> {
        val base = toolsFor(category)
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return base
        return base.filter { tool ->
            tool.title.contains(trimmed, ignoreCase = true) ||
                tool.subtitle.contains(trimmed, ignoreCase = true) ||
                tool.category.shortLabel.contains(trimmed, ignoreCase = true) ||
                tool.keywords.any { it.contains(trimmed, ignoreCase = true) }
        }
    }

    fun categoryIcon(category: ToolCategory): ImageVector = when (category) {
        ToolCategory.STUDENTS -> Icons.Outlined.School
        ToolCategory.YOUTUBERS -> Icons.Outlined.SmartDisplay
        ToolCategory.TEACHERS -> Icons.Outlined.WorkspacePremium
        ToolCategory.EDITORS -> Icons.Outlined.AutoFixHigh
        ToolCategory.TEXT -> Icons.Outlined.TextFields
        ToolCategory.MATH -> Icons.Outlined.Calculate
        ToolCategory.CONVERTERS -> Icons.Outlined.SwapHoriz
        ToolCategory.SECURITY -> Icons.Outlined.Security
        ToolCategory.PRODUCTIVITY -> Icons.Outlined.Timer
        ToolCategory.DEVELOPER -> Icons.Outlined.Code
    }
}
