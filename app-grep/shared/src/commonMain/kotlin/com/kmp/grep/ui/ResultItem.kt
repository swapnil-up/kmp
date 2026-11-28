package com.kmp.grep.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kmp.grep.search.ResultType
import com.kmp.grep.search.SearchResult

@Composable
fun ResultItem(
    result: SearchResult,
    onAction: (com.kmp.grep.search.SearchAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable { result.actions.firstOrNull()?.let(onAction) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TypeIndicator(type = result.type)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (result.subtitle != null) {
                    Text(
                        text = result.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (result.actions.size > 1) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.padding(start = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                result.actions.drop(1).forEach { action ->
                    ActionChip(
                        action = action,
                        onClick = { onAction(action) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeIndicator(type: ResultType) {
    val (symbol, color) = when (type) {
        ResultType.CONTACT -> "@" to MaterialTheme.colorScheme.secondary
        ResultType.APP -> ">" to MaterialTheme.colorScheme.primary
        ResultType.CALCULATOR -> "=" to MaterialTheme.colorScheme.tertiary
        ResultType.WEB -> "~" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ActionChip(
    action: com.kmp.grep.search.SearchAction,
    onClick: () -> Unit,
) {
    val label = when (action) {
        is com.kmp.grep.search.SearchAction.Call -> "call"
        is com.kmp.grep.search.SearchAction.Text -> "text"
        is com.kmp.grep.search.SearchAction.Email -> "email"
        is com.kmp.grep.search.SearchAction.OpenApp -> null
        is com.kmp.grep.search.SearchAction.OpenContact -> "open"
        is com.kmp.grep.search.SearchAction.WebSearch -> "search"
        is com.kmp.grep.search.SearchAction.CopyToClipboard -> "copy"
    }
    if (label != null) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}
