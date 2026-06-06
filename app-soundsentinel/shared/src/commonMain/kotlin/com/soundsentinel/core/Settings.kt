package com.soundsentinel.core

data class Settings(
    val triggerSensitivity: Int,
    val preBufferSeconds: Int,
    val tailSeconds: Int,
    val storageLimitMb: Int,
    val retentionDays: Int?,
    val resumeAfterBoot: Boolean
) {
    companion object {
        val Default = Settings(
            triggerSensitivity = 50,
            preBufferSeconds = 7,
            tailSeconds = 5,
            storageLimitMb = 2048,
            retentionDays = null,
            resumeAfterBoot = false
        )
    }
}
