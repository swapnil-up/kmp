package com.soundsentinel.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.ClipStatus
import com.soundsentinel.core.Session
import kotlin.uuid.Uuid

@Composable
fun RecordingsSection(
    sessions: List<Session>,
    clips: List<AudioClip>,
    playingClipId: Uuid?,
    isPlaying: Boolean,
    playbackPosition: Long,
    playbackDuration: Long,
    onPlayClip: (AudioClip) -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekPlayback: (Long) -> Unit,
    onShareClip: (AudioClip) -> Unit,
    onMergeSession: (List<AudioClip>) -> Unit,
) {
    val sessionClips = sessions.associateBy({ it.id }, { session ->
        clips.filter { it.sessionId == session.id }
    })

    Text(
        text = "Recordings",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(12.dp))

    if (sessions.isEmpty()) {
        Text(
            text = "No recordings yet",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    sessions.forEach { session ->
        val sessionClipList = sessionClips[session.id] ?: emptyList()
        SessionCard(
            session = session,
            clips = sessionClipList,
            playingClipId = playingClipId,
            isPlaying = isPlaying,
            playbackPosition = playbackPosition,
            playbackDuration = playbackDuration,
            onPlayClip = onPlayClip,
            onTogglePlayback = onTogglePlayback,
            onSeekPlayback = onSeekPlayback,
            onShareClip = onShareClip,
            onMergeSession = onMergeSession,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SessionCard(
    session: Session,
    clips: List<AudioClip>,
    playingClipId: Uuid?,
    isPlaying: Boolean,
    playbackPosition: Long,
    playbackDuration: Long,
    onPlayClip: (AudioClip) -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekPlayback: (Long) -> Unit,
    onShareClip: (AudioClip) -> Unit,
    onMergeSession: (List<AudioClip>) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = session.status.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${clips.size} clip(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = session.startTime.toString().take(19),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (clips.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                clips.forEach { clip ->
                    val isThisPlaying = clip.id == playingClipId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (clip.status == ClipStatus.COMPLETED) {
                                    if (isThisPlaying) onTogglePlayback()
                                    else onPlayClip(clip)
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (clip.status == ClipStatus.COMPLETED) "\u25B6" else "\u23F1",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (clip.status == ClipStatus.COMPLETED) Color(0xFF4CAF50) else Color(0xFFFF9800),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = clip.id.toString().take(8),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${clip.durationMs / 1000.0}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (clip.status == ClipStatus.COMPLETED) {
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "\u2197",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { onShareClip(clip) },
                            )
                        }
                    }

                    if (isThisPlaying && playbackDuration > 0) {
                        Spacer(Modifier.height(4.dp))
                        Slider(
                            value = if (playbackDuration > 0) (playbackPosition.toFloat() / playbackDuration.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { frac ->
                                onSeekPlayback((frac * playbackDuration).toLong())
                            },
                            modifier = Modifier.fillMaxWidth().height(24.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${playbackPosition / 1000}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (isPlaying) "\u25B6\uFE0F" else "\u23F8\uFE0F",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "${playbackDuration / 1000}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            val completedClips = clips.filter { it.status == ClipStatus.COMPLETED }
            if (completedClips.size > 1) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Merge & Share (\u2197)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMergeSession(completedClips) },
                )
            }
        }
    }
}
