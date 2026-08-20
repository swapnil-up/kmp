package org.incrementalemom.timer

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kmp.theme.CoreIcons
import org.jetbrains.compose.resources.painterResource

private val IconSize = Modifier.size(24.dp)

@Composable
fun PlayArrowIcon(tint: Color) {
    Icon(painterResource(CoreIcons.PlayArrow), contentDescription = null, tint = tint, modifier = IconSize)
}

@Composable
fun ListIcon(tint: Color) {
    Icon(painterResource(CoreIcons.List), contentDescription = null, tint = tint, modifier = IconSize)
}

@Composable
fun ArrowBackIcon(tint: Color) {
    Icon(painterResource(CoreIcons.ArrowBack), contentDescription = null, tint = tint, modifier = IconSize)
}

@Composable
fun SettingsIcon(tint: Color) {
    Icon(painterResource(CoreIcons.Settings), contentDescription = null, tint = tint, modifier = IconSize)
}

@Composable
fun HelpIcon(tint: Color) {
    Icon(painterResource(CoreIcons.Help), contentDescription = null, tint = tint, modifier = IconSize)
}

@Composable
fun ScheduleIcon(tint: Color) {
    Icon(painterResource(CoreIcons.Work), contentDescription = null, tint = tint, modifier = IconSize)
}
