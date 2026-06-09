package org.incrementalemom.timer

interface AlertPlayer {
    fun playSound(name: String)
    fun stopAllSounds()
    fun triggerHaptic()
}