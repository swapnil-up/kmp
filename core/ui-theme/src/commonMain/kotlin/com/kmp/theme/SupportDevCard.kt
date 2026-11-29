package com.kmp.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * A card that invites the user to support the developer.
 *
 * This is deliberately the quietest thing on a settings screen. It is a
 * courtesy, not a nag: there is no countdown, no modal, and no attempt to
 * interrupt what the user came to do. The card sits at the bottom of the
 * settings list and says what it does.
 *
 * The whole card is the tap target. A link that has to be hit precisely is
 * a link that gets missed, and the target is padded to the 48dp minimum
 * even though the text inside it is smaller.
 *
 * @param title The heading, e.g. "Enjoying the app?".
 * @param message The explanation, e.g. "Support development".
 * @param actionLabel What the link does, e.g. "Open GitHub Sponsors".
 * @param onClick What happens when the card is tapped. The caller opens
 *   the browser — this component does not know about URLs, so it works the
 *   same in an app that links somewhere else.
 */
@Composable
fun SupportDevCard(
    title: String,
    message: String,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = "$title $message $actionLabel"

    NeoCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                // The whole card is the target, so it reads as one thing
                // to a screen reader rather than a pile of text.
                .semantics { contentDescription = description }
                .clickable(onClick = onClick)
                .heightIn(min = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )

                SupportArrow(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/**
 * A right-pointing arrow drawn as a path.
 *
 * It is drawn rather than shipped as an image so that it takes the theme's
 * colour, stays sharp at any size, and adds no asset to the bundle.
 */
@Composable
private fun SupportArrow(
    modifier: Modifier = Modifier,
    color: Color,
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.16f
        val inset = stroke / 2f
        val width = size.width
        val height = size.height

        drawLine(
            color = color,
            start = Offset(inset, height / 2f),
            end = Offset(width - inset, height / 2f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(width - inset - stroke * 1.6f, height / 2f - stroke * 1.6f),
            end = Offset(width - inset, height / 2f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(width - inset - stroke * 1.6f, height / 2f + stroke * 1.6f),
            end = Offset(width - inset, height / 2f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
