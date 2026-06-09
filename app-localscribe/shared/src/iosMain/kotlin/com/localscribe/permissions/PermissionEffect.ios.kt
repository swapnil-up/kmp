package com.localscribe.permissions

import androidx.compose.runtime.Composable

@Composable
actual fun RequestRecordAudioPermission(
    trigger: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
) {
}
