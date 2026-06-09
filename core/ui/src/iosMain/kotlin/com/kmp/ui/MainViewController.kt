package com.kmp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.ComposeUIViewController

fun iosMainViewController(app: @Composable () -> Unit) = ComposeUIViewController { app() }
