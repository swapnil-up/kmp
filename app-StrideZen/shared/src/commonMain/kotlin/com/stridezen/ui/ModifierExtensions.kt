package com.stridezen.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier = this.then(
    Modifier.pointerInput(onClick) {
        detectTapGestures(onTap = { onClick() })
    }
)
