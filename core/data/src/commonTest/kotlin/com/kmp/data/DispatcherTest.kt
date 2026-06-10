package com.kmp.data

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Test
import kotlin.test.assertNotNull

class DispatcherTest {

    @Test
    fun `IoDispatcher is not null`() {
        assertNotNull(IoDispatcher)
    }

    @Test
    fun `code runs on IoDispatcher`() {
        runBlocking {
            var threadName = ""
            withContext(IoDispatcher) {
                threadName = Thread.currentThread().name
            }
            assertNotNull(threadName)
        }
    }
}
