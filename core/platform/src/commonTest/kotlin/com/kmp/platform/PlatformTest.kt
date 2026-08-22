package com.kmp.platform

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PlatformTest {

    @Test
    fun `currentTimeMillis returns positive value`() {
        val millis = currentTimeMillis()
        assertTrue(millis > 1700000000000L)
    }

    @Test
    fun `IoDispatcher is not null`() {
        assertNotNull(IoDispatcher)
    }
}
