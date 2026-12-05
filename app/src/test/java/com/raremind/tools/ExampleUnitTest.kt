package com.raremind.tools

import com.raremind.tools.domain.tools.ToolCatalog
import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun catalogHasExactly200UniqueToolsAcross10Categories() {
        assertEquals(10, ToolCatalog.categories.size)
        assertEquals(200, ToolCatalog.allTools.size)
        val uniqueIds = ToolCatalog.allTools.map { it.id }.toSet()
        assertEquals(200, uniqueIds.size)

        ToolCategory.entries.forEach { category ->
            val count = ToolCatalog.toolsFor(category).size
            assertEquals("Expected 20 tools in ${category.name}", 20, count)
        }
    }

    @Test
    fun pureJvmStandardToolsExecuteWithDefaults() {
        val androidFrameworkCategories = setOf(ToolCategory.EDITORS, ToolCategory.DEVELOPER)
        ToolCatalog.allTools
            .filter { it.kind == ToolKind.STANDARD && it.category !in androidFrameworkCategories }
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
}
