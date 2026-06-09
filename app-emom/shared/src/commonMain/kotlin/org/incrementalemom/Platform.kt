package org.incrementalemom

expect fun triggerHaptic()

expect fun playSound(name: String)

expect fun stopAllSounds()

expect fun startTimerService()

expect fun stopTimerService()

expect fun navigationBarBottomDp(): Float