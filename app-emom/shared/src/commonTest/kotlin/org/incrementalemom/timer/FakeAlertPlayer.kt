package org.incrementalemom.timer

class FakeAlertPlayer : AlertPlayer {
    val playedSounds = mutableListOf<String>()
    var hapticCount = 0
    var stopped = false

    override fun playSound(name: String) { playedSounds.add(name) }
    override fun stopAllSounds() { stopped = true }
    override fun triggerHaptic() { hapticCount++ }

    fun reset() {
        playedSounds.clear()
        hapticCount = 0
        stopped = false
    }
}
