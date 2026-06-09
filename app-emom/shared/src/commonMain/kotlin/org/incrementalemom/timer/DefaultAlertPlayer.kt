package org.incrementalemom.timer

object DefaultAlertPlayer : AlertPlayer {
    override fun playSound(name: String) = org.incrementalemom.playSound(name)
    override fun stopAllSounds() = org.incrementalemom.stopAllSounds()
    override fun triggerHaptic() = org.incrementalemom.triggerHaptic()
}