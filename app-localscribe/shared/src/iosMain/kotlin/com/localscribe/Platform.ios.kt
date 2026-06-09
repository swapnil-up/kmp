package com.localscribe

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSTimeZone
import kotlinx.cinterop.ExperimentalForeignApi

actual fun currentTimeIsoString(): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
    formatter.timeZone = NSTimeZone.timeZoneWithAbbreviation("UTC")
    return formatter.stringFromDate(NSDate())
}
