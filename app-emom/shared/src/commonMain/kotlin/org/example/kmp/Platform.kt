package org.example.kmp

import app.cash.sqldelight.db.SqlDriver

interface Platform {
    val name: String
}

object DeviceBackHandler {
    var onBackPressed: (() -> Unit)? = null
}

expect fun getPlatform(): Platform

expect fun createSqlDriver(): SqlDriver

expect fun triggerHaptic()

expect fun playSound(name: String)

expect fun stopAllSounds()