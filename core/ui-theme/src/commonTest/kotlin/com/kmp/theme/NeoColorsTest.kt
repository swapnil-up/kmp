package com.kmp.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class NeoColorsTest {

    @Test
    fun `bg is off white`() {
        assertEquals(Color(0xFFFAFAFA), NeoColors.BG)
    }

    @Test
    fun `bg dark is off black`() {
        assertEquals(Color(0xFF0F0F0F), NeoColors.BG_DARK)
    }

    @Test
    fun `ink is near black`() {
        assertEquals(Color(0xFF0A0A0A), NeoColors.INK)
    }

    @Test
    fun `ink dark is near white`() {
        assertEquals(Color(0xFFF5F5F5), NeoColors.INK_DARK)
    }

    @Test
    fun `green is iOS green`() {
        assertEquals(Color(0xFF34C759), NeoColors.GREEN)
    }

    @Test
    fun `red is iOS red`() {
        assertEquals(Color(0xFFFF3B30), NeoColors.RED)
    }
}
