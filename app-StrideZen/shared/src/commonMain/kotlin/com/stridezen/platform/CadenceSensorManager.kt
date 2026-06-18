package com.stridezen.platform

import com.stridezen.analytics.AccelerometerSample

interface CadenceSensorManager {
    fun startListening(onSample: (AccelerometerSample) -> Unit)
    fun stopListening()
}
