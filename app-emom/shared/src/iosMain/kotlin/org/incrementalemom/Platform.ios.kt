package org.incrementalemom

import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSBundle
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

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

actual fun startTimerService() {}

actual fun stopTimerService() {}

actual fun navigationBarBottomDp(): Float = 0f
