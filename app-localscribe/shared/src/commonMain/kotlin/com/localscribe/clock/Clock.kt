package com.localscribe.clock

import kotlin.time.TimeMark
import kotlin.time.TimeSource

interface Clock {
    fun markNow(): TimeMark
}

object SystemClock : Clock {
    override fun markNow(): TimeMark = TimeSource.Monotonic.markNow()
}
