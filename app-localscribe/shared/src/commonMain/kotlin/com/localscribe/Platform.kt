package com.localscribe

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
expect fun currentTimeIsoString(): String
