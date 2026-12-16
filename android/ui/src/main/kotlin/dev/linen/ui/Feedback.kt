package dev.linen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A message can change without moving focus or removing adjacent content. */
@Composable fun Notice(text: String, color: Color = Ink.muted, action: (@Composable () -> Unit)? = null) {
    RowWithEnd(Modifier, action) {
        Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = color, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable fun ErrorNotice(text: String, retry: String, onRetry: () -> Unit) {
    Notice(text, MaterialTheme.colorScheme.error) { TextAction(retry, onRetry, refresh = true) }
}

@Composable fun EmptyState(
    title: String, modifier: Modifier = Modifier, detail: String? = null, action: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().padding(vertical = Linen.Space.l.dp),
        verticalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp)) {
        Text(title, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = Ink.text, style = MaterialTheme.typography.bodyMedium)
        if (detail != null) Plain(detail, 13.sp, Ink.muted)
        action?.invoke()
    }
}

/** Null is indeterminate. Zero is a known value and must not start an indeterminate animation. */
@Composable fun ProgressLine(label: String, modifier: Modifier = Modifier, fraction: Float? = null) {
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Linen.Space.s.dp)) {
        Text(label, color = Ink.muted, style = MaterialTheme.typography.labelMedium)
        if (fraction == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        else LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
    }
}

data class ProgressSegment(val amount: Int, val color: Color, val label: String)

/** Segments partition a total. The host supplies the meaning and units of each value. */
@Composable fun SegmentedBar(parts: List<ProgressSegment>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(10.dp).clip(CircleShape)
        .semantics { contentDescription = parts.joinToString(", ") { it.label } },
        horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        parts.forEach { part ->
            if (part.amount > 0) Box(Modifier.weight(part.amount.toFloat()).fillMaxHeight().background(part.color))
        }
    }
}
