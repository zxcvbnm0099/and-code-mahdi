package com.yugahashimoto.andcode.core.prompts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickActionPromptsTest {
    @Test
    fun `provides unique bilingual quick action prompts`() {
        val ids = QuickActionPrompts.all.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(QuickActionPrompts.all.size >= 6)
        QuickActionPrompts.all.forEach { item ->
            assertTrue(item.title(isArabic = false).isNotBlank())
            assertTrue(item.title(isArabic = true).isNotBlank())
            assertTrue(item.prompt(isArabic = false).isNotBlank())
            assertTrue(item.prompt(isArabic = true).isNotBlank())
        }
    }
}
