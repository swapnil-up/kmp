package com.stridezen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kmp.platform.openUrl
import com.kmp.support.SupportLink
import com.stridezen.presentation.TrackedRunUiState

@Composable
fun SummaryScreen(
    uiState: TrackedRunUiState,
    onShareGpx: () -> Unit,
    onDiscard: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111111))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "RUN COMPLETE",
            fontSize = 14.sp,
            letterSpacing = 4.sp,
            color = Color.White.copy(alpha = 0.4f)
        )

        Spacer(Modifier.height(48.dp))

        StatRow(label = "TIME", value = formatElapsedTime(uiState.elapsedSeconds))
        Spacer(Modifier.height(24.dp))
        StatRow(label = "AVG CADENCE", value = "${uiState.averageCadence.toInt()} spm")
        Spacer(Modifier.height(24.dp))
        StatRow(label = "TARGET", value = "${uiState.targetSpm} spm")

        Spacer(Modifier.height(64.dp))

        Text(
            text = "EXPORT GPX",
            fontSize = 18.sp,
            letterSpacing = 3.sp,
            color = Color(0xFF6BBF8A),
            modifier = Modifier.noRippleClickable { onShareGpx() }
        )

        Spacer(Modifier.height(24.dp))

        Text(
            text = "DISCARD",
            fontSize = 14.sp,
            letterSpacing = 2.sp,
            color = Color.White.copy(alpha = 0.3f),
            modifier = Modifier.noRippleClickable { onDiscard() }
        )

        Spacer(Modifier.height(40.dp))

        // The support link is the last thing on the screen and the quietest.
        // A run is a solitary activity; the ask is a small line at the very
        // bottom, styled like the other secondary text rather than like a
        // call to action.
        Text(
            text = "Enjoying StrideZen? Support development",
            fontSize = 12.sp,
            letterSpacing = 1.sp,
            color = Color.White.copy(alpha = 0.25f),
            modifier = Modifier.noRippleClickable { openUrl(SupportLink.url) }
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            letterSpacing = 2.sp,
            color = Color.White.copy(alpha = 0.4f)
        )
        Text(
            text = value,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
