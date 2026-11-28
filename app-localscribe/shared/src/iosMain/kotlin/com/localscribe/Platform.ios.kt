package com.localscribe

import platform.Foundation.*
import kotlinx.cinterop.ExperimentalForeignApi

actual fun currentTimeIsoString(): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
    // `+timeZoneWithName:` is a class method on `NSTimeZone`. The Kotlin/Native
    // bindings expose it through the companion object, and the companion's
    // members are only in scope with a star import of `platform.Foundation` —
    // a named import of `NSTimeZone` alone does not bring them in.
    //
    // The factory returns null for an unknown name, so fall back to UTC.
    formatter.timeZone = NSTimeZone.timeZoneWithName("UTC")
        ?: NSTimeZone.timeZoneWithName("GMT")
        ?: NSTimeZone.systemTimeZone()
    return formatter.stringFromDate(NSDate())
}
