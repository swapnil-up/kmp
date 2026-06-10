package com.kmp.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class NeoColorSchemeTest {

    private val accent = Color(0xFFFFD60A)

    @Test
    fun `light scheme uses bg background`() {
        val scheme = neoColorScheme(accent, isDark = false)
        assertEquals(NeoColors.BG, scheme.background)
    }

    @Test
    fun `dark scheme uses bg dark background`() {
        val scheme = neoColorScheme(accent, isDark = true)
        assertEquals(NeoColors.BG_DARK, scheme.background)
    }

    @Test
    fun `accent is primary in light scheme`() {
        val scheme = neoColorScheme(accent, isDark = false)
        assertEquals(accent, scheme.primary)
    }

    @Test
    fun `accent is primary in dark scheme`() {
        val scheme = neoColorScheme(accent, isDark = true)
        assertEquals(accent, scheme.primary)
    }

    @Test
    fun `error is red in light scheme`() {
        val scheme = neoColorScheme(accent, isDark = false)
        assertEquals(NeoColors.RED, scheme.error)
    }

    @Test
    fun `error is red in dark scheme`() {
        val scheme = neoColorScheme(accent, isDark = true)
        assertEquals(NeoColors.RED, scheme.error)
    }
}
