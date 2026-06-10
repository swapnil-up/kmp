package com.kmp.theme

import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class NeoTypeTest {

    @Test
    fun `type is not null`() {
        assertNotNull(NeoType)
    }

    @Test
    fun `display large has black weight`() {
        assertEquals(FontWeight.Black, NeoType.displayLarge.fontWeight)
    }

    @Test
    fun `body large has medium weight`() {
        assertEquals(FontWeight.Medium, NeoType.bodyLarge.fontWeight)
    }

    @Test
    fun `label large has bold weight`() {
        assertEquals(FontWeight.Bold, NeoType.labelLarge.fontWeight)
    }
}
