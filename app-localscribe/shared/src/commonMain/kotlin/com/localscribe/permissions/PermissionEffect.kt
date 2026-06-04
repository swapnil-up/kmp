package com.localscribe.permissions

import androidx.compose.runtime.Composable

@Composable
expect fun RequestRecordAudioPermission(
    trigger: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
)
