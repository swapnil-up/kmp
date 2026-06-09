package com.localscribe

interface PlatformActions {
    fun copyToClipboard(text: String, label: String)
    fun shareText(text: String, subject: String)
    fun showToast(message: String)
}

expect fun currentTimeIsoString(): String
