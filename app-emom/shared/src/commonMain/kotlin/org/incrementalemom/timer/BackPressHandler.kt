package org.incrementalemom.timer

interface BackPressHandler {
    var callback: (() -> Unit)?
    fun handleBackPressed()
}

object DefaultBackPressHandler : BackPressHandler {
    override var callback: (() -> Unit)? = null
    override fun handleBackPressed() { callback?.invoke() }
}
