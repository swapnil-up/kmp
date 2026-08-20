package org.incrementalemom.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.incrementalemom.theme.Dims

@Composable
fun FinishedScreen(state: TimerState.Finished) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = Strings.DONE,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 4.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
        )

        Spacer(Modifier.height(Dims.sm + 4.dp))

        Text(
            text = state.message,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
