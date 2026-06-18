package com.kmp.permissions

import androidx.compose.runtime.Composable

@Composable
expect fun RequestRecordAudioPermission(
    trigger: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
)

@Composable
expect fun RequestCameraPermission(
    trigger: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
)
