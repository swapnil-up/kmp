package com.kmp.permissions

import androidx.compose.runtime.Composable

@Composable
actual fun RequestRecordAudioPermission(
    trigger: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
)

@Composable
actual fun RequestCameraPermission(
    trigger: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
)
