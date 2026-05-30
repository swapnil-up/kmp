package org.example.kmp.timer

interface AlertPlayer {
    fun playSound(name: String)
    fun stopAllSounds()
    fun triggerHaptic()
}