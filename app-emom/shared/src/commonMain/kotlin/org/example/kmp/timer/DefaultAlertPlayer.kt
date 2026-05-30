package org.example.kmp.timer

object DefaultAlertPlayer : AlertPlayer {
    override fun playSound(name: String) = org.example.kmp.playSound(name)
    override fun stopAllSounds() = org.example.kmp.stopAllSounds()
    override fun triggerHaptic() = org.example.kmp.triggerHaptic()
}