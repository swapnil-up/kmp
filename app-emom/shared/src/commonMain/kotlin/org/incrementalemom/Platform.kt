package org.incrementalemom

import app.cash.sqldelight.db.SqlDriver

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun currentTimeMillis(): Long

expect fun createSqlDriver(): SqlDriver

expect fun triggerHaptic()

expect fun playSound(name: String)

expect fun stopAllSounds()

expect fun startTimerService()

expect fun stopTimerService()

expect fun navigationBarBottomDp(): Float