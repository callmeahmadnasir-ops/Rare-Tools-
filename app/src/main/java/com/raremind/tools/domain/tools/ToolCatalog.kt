package com.raremind.tools.domain.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.ui.graphics.vector.ImageVector
import com.raremind.tools.domain.tools.categories.BusinessJellyTools
import com.raremind.tools.domain.tools.categories.DataJellyTools
import com.raremind.tools.domain.tools.categories.DesignJellyTools
import com.raremind.tools.domain.tools.categories.DeveloperJellyToolsA
import com.raremind.tools.domain.tools.categories.DeveloperJellyToolsB
import com.raremind.tools.domain.tools.categories.FilesJellyTools
import com.raremind.tools.domain.tools.categories.ImagesJellyTools
import com.raremind.tools.domain.tools.categories.MediaJellyTools
import com.raremind.tools.domain.tools.categories.PdfJellyTools
import com.raremind.tools.domain.tools.categories.SecurityJellyTools
import com.raremind.tools.domain.tools.categories.SocialJellyTools
import com.raremind.tools.domain.tools.categories.TextJellyTools
import com.raremind.tools.domain.tools.categories.UtilitiesJellyTools

object ToolCatalog {
    val categories: List<ToolCategory> = ToolCategory.entries

    val allTools: List<UtilityToolDef> = (
        DeveloperJellyToolsA.all +
            DeveloperJellyToolsB.all +
            ImagesJellyTools.all +
            UtilitiesJellyTools.all +
            TextJellyTools.all +
            PdfJellyTools.all +
            DesignJellyTools.all +
            MediaJellyTools.all +
            DataJellyTools.all +
            SecurityJellyTools.all +
            SocialJellyTools.all +
            BusinessJellyTools.all +
            FilesJellyTools.all
        )

    private val byId: Map<String, UtilityToolDef> = allTools.associateBy { it.id }

    private val byCategory: Map<ToolCategory, List<UtilityToolDef>> = allTools.groupBy { it.category }

    val popularTools: List<UtilityToolDef> = listOf(
        "image_compressor",
        "qr_generator",
        "pdf_merge",
        "pdf_images_to_pdf",
        "txt_word_counter",
        "util_len_conv",
        "pdf_compress",
        "img_resizer",
        "sec_password_gen",
        "util_sci_calc"
    ).mapNotNull { byId[it] }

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
        ToolCategory.DEVELOPER -> Icons.Outlined.Code
        ToolCategory.IMAGES -> Icons.Outlined.PhotoLibrary
        ToolCategory.UTILITIES -> Icons.Outlined.Build
        ToolCategory.TEXT -> Icons.Outlined.TextFields
        ToolCategory.PDF -> Icons.Outlined.PictureAsPdf
        ToolCategory.DESIGN -> Icons.Outlined.Palette
        ToolCategory.MEDIA -> Icons.Outlined.AudioFile
        ToolCategory.DATA -> Icons.Outlined.TableChart
        ToolCategory.SECURITY -> Icons.Outlined.Security
        ToolCategory.SOCIAL -> Icons.Outlined.Share
        ToolCategory.BUSINESS -> Icons.Outlined.BusinessCenter
        ToolCategory.FILES -> Icons.Outlined.FolderZip
    }
}
