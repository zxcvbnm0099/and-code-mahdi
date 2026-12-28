package com.yugahashimoto.andcode.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeEngineTest {
    @Test
    fun `theme engine exposes at least 25 unique built-in themes`() {
        val keys = AppTheme.entries.map(AppTheme::key).toSet()
        assertTrue(AppTheme.entries.size >= 25)
        assertEquals(AppTheme.entries.size, keys.size)
    }

    @Test
    fun `fromKey round-trips every theme and falls back to DARK for unknown keys`() {
        AppTheme.entries.forEach { theme ->
            assertEquals(theme, AppTheme.fromKey(theme.key))
        }
        assertEquals(AppTheme.DARK, AppTheme.fromKey("does-not-exist"))
    }

    @Test
    fun `light palettes are accurately flagged`() {
        assertTrue(AppTheme.LIGHT.isLightPalette)
        assertTrue(AppTheme.SOLARIZED_LIGHT.isLightPalette)
        assertTrue(AppTheme.SEPIA.isLightPalette)
        assertTrue(!AppTheme.AMOLED.isLightPalette)
        assertTrue(!AppTheme.CYBERPUNK.isLightPalette)
    }
}
