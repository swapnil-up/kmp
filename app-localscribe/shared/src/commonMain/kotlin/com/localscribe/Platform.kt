package com.localscribe

interface Platform {
    val name: String
}

interface PlatformActions {
    fun copyToClipboard(text: String, label: String)
    fun shareText(text: String, subject: String)
    fun showToast(message: String)
}

expect fun getPlatform(): Platform
expect fun currentTimeIsoString(): String
