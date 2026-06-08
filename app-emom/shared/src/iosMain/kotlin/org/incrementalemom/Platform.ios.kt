package org.incrementalemom

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSBundle
import platform.UIKit.UIDevice
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

class IOSPlatform: Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun triggerHaptic() {
    val generator = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    generator.prepare()
    generator.impactOccurred()
}

private val activePlayers = mutableListOf<AVAudioPlayer>()

actual fun playSound(name: String) {
    try {
        val url = NSBundle.mainBundle.URLForResource(name, "mp3") ?: return
        val player = AVAudioPlayer(contentsOf = url, error = null)
        player?.let {
            activePlayers.add(it)
            it.play()
        }
    } catch (e: Exception) {
        println("playSound failed: ${e.message}")
    }
}

actual fun stopAllSounds() {
    activePlayers.forEach { it.stop() }
    activePlayers.clear()
}

actual fun currentTimeMillis(): Long =
    (platform.Foundation.NSDate().timeIntervalSince1970 * 1000).toLong()

actual fun createSqlDriver(): SqlDriver {
    return NativeSqliteDriver(
        schema = org.incrementalemom.db.ProudUtilityDatabase.Schema,
        name = "proudutility.db"
    )
}

actual fun getPlatform(): Platform = IOSPlatform()

actual fun startTimerService() {}

actual fun stopTimerService() {}

actual fun navigationBarBottomDp(): Float = 0f
