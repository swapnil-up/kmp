package com.kmp.platform

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PlatformTest {

    @Test
    fun `getPlatform returns non-null`() {
        val platform = getPlatform()
        assertNotNull(platform)
    }

    @Test
    fun `platform name is not blank`() {
        val platform = getPlatform()
        assertTrue(platform.name.isNotBlank())
    }

    @Test
    fun `currentTimeMillis returns positive value`() {
        val millis = currentTimeMillis()
        assertTrue(millis > 1700000000000L)
    }
}
