package com.kmp.grep.ui

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DateFormattingTest {

    @Test
    fun `formats a Monday`() {
        // 2024-01-01 was a Monday.
        assertEquals(
            "Mon, Jan 1",
            buildDateString(
                LocalDateTime(2024, 1, 1, 0, 0, 0, 0),
            ),
        )
    }

    @Test
    fun `formats a Sunday`() {
        // 2024-01-07 was a Sunday.
        assertEquals(
            "Sun, Jan 7",
            buildDateString(
                LocalDateTime(2024, 1, 7, 0, 0, 0, 0),
            ),
        )
    }

    @Test
    fun `formats the last day of a month`() {
        assertEquals(
            "Wed, Jul 31",
            buildDateString(
                LocalDateTime(2024, 7, 31, 0, 0, 0, 0),
            ),
        )
    }

    @Test
    fun `formats December`() {
        assertEquals(
            "Mon, Dec 25",
            buildDateString(
                LocalDateTime(2023, 12, 25, 0, 0, 0, 0),
            ),
        )
    }
}
