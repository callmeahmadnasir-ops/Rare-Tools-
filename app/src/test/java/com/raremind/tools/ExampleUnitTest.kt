package com.raremind.tools

import com.raremind.tools.domain.tools.ToolCatalog
import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.ui.screens.SettingsLegalDocs
import com.raremind.tools.ui.screens.SettingsSheetType
import com.raremind.tools.ui.theme.ToolVisuals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun catalogHasExactly548UniqueToolsAcross12Categories() {
        assertEquals(12, ToolCatalog.categories.size)
        assertEquals(548, ToolCatalog.allTools.size)

        val uniqueIds = ToolCatalog.allTools.map { it.id }.toSet()
        assertEquals("Tool IDs must all be unique", 548, uniqueIds.size)

        val uniqueTitles = ToolCatalog.allTools.map { it.title }.toSet()
        assertEquals("Tool titles must all be unique", 548, uniqueTitles.size)

        val expectedCounts = mapOf(
            ToolCategory.DEVELOPER to 110,
            ToolCategory.IMAGES to 72,
            ToolCategory.UTILITIES to 74,
            ToolCategory.TEXT to 58,
            ToolCategory.PDF to 44,
            ToolCategory.DESIGN to 38,
            ToolCategory.MEDIA to 30,
            ToolCategory.DATA to 30,
            ToolCategory.SECURITY to 28,
            ToolCategory.SOCIAL to 24,
            ToolCategory.BUSINESS to 24,
            ToolCategory.FILES to 16
        )

        expectedCounts.forEach { (category, expected) ->
            assertEquals("Category ${category.name} count mismatch", expected, ToolCatalog.toolsFor(category).size)
        }
    }

    @Test
    fun pureJvmStandardToolsExecuteWithDefaults() {
        val androidAndJsonCategories = setOf(ToolCategory.DEVELOPER, ToolCategory.DATA, ToolCategory.DESIGN)
        ToolCatalog.allTools
            .filter { it.kind == ToolKind.STANDARD && it.category !in androidAndJsonCategories }
            .forEach { tool ->
                val defaults = tool.fields.associate { field ->
                    field.key to when (field) {
                        is ToolField.NumberField -> field.defaultValue
                        is ToolField.TextField -> field.defaultValue
                        is ToolField.ChoiceField -> field.options.getOrElse(field.defaultIndex) { "" }
                    }
                }
                val result = tool.execute(defaults)
                assertTrue("Tool ${tool.id} returned blank headline", result.headline.isNotBlank())
            }
    }

    @Test
    fun toolVisualsHaveUniqueCategoriesAndVariedIcons() {
        val categoryDrawables = ToolCatalog.categories.map { ToolVisuals.categoryDrawableRes(it) }.toSet()
        assertEquals("Every category must have a unique 3D drawable", 12, categoryDrawables.size)

        val categoryAccents = ToolCatalog.categories.map { ToolVisuals.categoryAccent(it) }.toSet()
        assertEquals("Every category must have a distinct accent color", 12, categoryAccents.size)

        val distinctContainers = ToolCatalog.allTools.map { ToolVisuals.badgeColorsFor(it).container }.toSet()
        assertTrue("Expected at least 8 distinct badge colors, got ${distinctContainers.size}", distinctContainers.size >= 8)

        val distinctIcons = ToolCatalog.allTools.map { ToolVisuals.toolIcon(it).name }.toSet()
        assertTrue("Expected at least 50 distinct tool icons across 548 tools, got ${distinctIcons.size}", distinctIcons.size >= 50)
    }

    @Test
    fun settingsLegalDocsCoverAllSections() {
        SettingsSheetType.entries.forEach { type ->
            val sections = SettingsLegalDocs.sectionsFor(type)
            assertTrue("Expected >= 4 sections for $type", sections.size >= 4)
            sections.forEach { section ->
                assertTrue("Heading should not be blank", section.heading.isNotBlank())
                assertTrue("Body should not be blank", section.body.isNotBlank())
            }
        }
    }

    @Test
    fun popularToolsCuratedFromExisting548Catalog() {
        assertEquals(548, ToolCatalog.allTools.size)
        assertEquals(10, ToolCatalog.popularTools.size)
        val ids = ToolCatalog.popularTools.map { it.id }.toSet()
        assertTrue("image_compressor" in ids)
        assertTrue("qr_generator" in ids)
        assertTrue("pdf_merge" in ids)
        assertTrue("pdf_images_to_pdf" in ids)
        assertTrue("txt_word_counter" in ids)
        assertTrue("util_len_conv" in ids)
    }
}
