package com.yugahashimoto.andcode.core.skills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInSkillsCatalogTest {
    @Test
    fun `contains curated unique skills across all categories`() {
        assertTrue(BuiltInSkillsCatalog.all.size >= 12)
        assertEquals(
            BuiltInSkillsCatalog.all.size,
            BuiltInSkillsCatalog.all.map { it.id }.distinct().size,
        )
        assertEquals(
            SkillCategory.entries.toSet(),
            BuiltInSkillsCatalog.all.map { it.category }.toSet(),
        )
    }

    @Test
    fun `filters by category and Arabic or English search query`() {
        val security = BuiltInSkillsCatalog.filter(SkillCategory.DEBUG_SECURITY, "أمني")
        assertEquals(1, security.size)
        assertEquals("security_hardener", security.first().id)

        val perf = BuiltInSkillsCatalog.filter(null, "120fps")
        assertEquals(1, perf.size)
        assertEquals("perf_120fps", perf.first().id)
    }

    @Test
    fun `appendSkill is idempotent and preserves existing instructions`() {
        val skill = BuiltInSkillsCatalog.all.first()
        val once = BuiltInSkillsCatalog.appendSkill("Use Arabic.", skill)
        assertTrue(once.startsWith("Use Arabic."))
        assertTrue(once.contains(skill.promptBlock))
        assertEquals(once, BuiltInSkillsCatalog.appendSkill(once, skill))
    }
}
