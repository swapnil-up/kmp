package org.incrementalemom

import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSBundle
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import kotlinx.cinterop.ExperimentalForeignApi

actual fun triggerHaptic() {
    val generator = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    generator.prepare()
    generator.impactOccurred()
}

private val activePlayers = mutableListOf<AVAudioPlayer>()

@OptIn(ExperimentalForeignApi::class)
actual fun playSound(name: String) {
    try {
        val url = NSBundle.mainBundle.URLForResource(name, "mp3") ?: return
        // The Kotlin/Native binding for `-[AVAudioPlayer initWithContentsOfURL:error:]`
        // is the constructor `AVAudioPlayer(url, error)`. The `error` out-parameter
        // is nullable, so `null` means "no error pointer".
        val player = AVAudioPlayer(url, null)
        if (player == null) return
        activePlayers.add(player)
        player.prepareToPlay()
        player.play()
    } catch (e: Exception) {
        println("playSound failed: ${e.message}")
    }
}

actual fun stopAllSounds() {
    activePlayers.forEach { it.stop() }
    activePlayers.clear()
}

actual fun startTimerService() {}

actual fun stopTimerService() {}

actual fun navigationBarBottomDp(): Float = 0f
