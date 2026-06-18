package com.stridezen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(
    onStart: (targetSpm: Int) -> Unit
) {
    var target by remember { mutableIntStateOf(180) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111111))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(48.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "StrideZen",
                    fontSize = 20.sp,
                    letterSpacing = 4.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = target.toString(),
                    fontSize = 140.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "TARGET SPM",
                    fontSize = 14.sp,
                    letterSpacing = 3.sp,
                    color = Color.White.copy(alpha = 0.4f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "—",
                    fontSize = 48.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(64.dp)
                        .noRippleClickable {
                            if (target > 120) target -= 5
                        }
                        .wrapContentSize(Alignment.Center)
                )

                Text(
                    text = "START",
                    fontSize = 22.sp,
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF6BBF8A),
                    modifier = Modifier
                        .padding(horizontal = 32.dp, vertical = 16.dp)
                        .noRippleClickable { onStart(target) }
                )

                Text(
                    text = "+",
                    fontSize = 48.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(64.dp)
                        .noRippleClickable {
                            if (target < 240) target += 5
                        }
                        .wrapContentSize(Alignment.Center)
                )
            }
        }
    }
}
