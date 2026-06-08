package org.incrementalemom

class WasmPlatform: Platform {
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()

actual fun startTimerService() {}

actual fun stopTimerService() {}

actual fun navigationBarBottomDp(): Float = 0f