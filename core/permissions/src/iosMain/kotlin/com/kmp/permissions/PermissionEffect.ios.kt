package com.kmp.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

// TODO: Implement real iOS permission flow using AVAudioSession / AVCaptureDevice
// when building on a Mac. For now, assume granted so callers don't hang.

@Composable
actual fun RequestRecordAudioPermission(
    trigger: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
) {
    LaunchedEffect(trigger) {
        if (trigger) onGranted()
    }
}

@Composable
actual fun RequestCameraPermission(
    trigger: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
) {
    LaunchedEffect(trigger) {
        if (trigger) onGranted()
    }
}
