package com.kmp.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class NeoDimsTest {

    @Test
    fun `border is 2_5 dp`() {
        assertEquals(2.5.dp, NeoDims.border)
    }

    @Test
    fun `radius card is 8 dp`() {
        assertEquals(8.dp, NeoDims.radiusCard)
    }

    @Test
    fun `radius pill is 9999 dp`() {
        assertEquals(9999.dp, NeoDims.radiusPill)
    }
}
