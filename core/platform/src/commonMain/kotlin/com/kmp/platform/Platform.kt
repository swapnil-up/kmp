package com.kmp.platform

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
