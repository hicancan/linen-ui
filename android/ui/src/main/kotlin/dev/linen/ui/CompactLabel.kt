package dev.linen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A projected interval. Widen only the label, splitting every free gap at its midpoint. */
data class TrackSpan(val start: Dp, val end: Dp) {
    val length get() = end - start

    private fun available(extent: Dp, occupied: Iterable<TrackSpan>, lines: Iterable<Dp> = emptyList()): TrackSpan {
        var low = 0.dp
        var high = extent
        for (other in occupied) {
            if (other === this) continue
            when {
                other.end <= start -> low = maxOf(low, (other.end + start) / 2)
                other.start >= end -> high = minOf(high, (other.start + end) / 2)
                else -> return this // Stacked layers keep their own exposed fragment.
            }
        }
        // Even an empty column shares the same half-gap to each grid line.
        for (line in lines) {
            if (line <= start) low = maxOf(low, (line + start) / 2)
            if (line >= end) high = minOf(high, (line + end) / 2)
        }
        return TrackSpan(low, high)
    }

    /** On a single track the label may slide to fit a whole line. */
    fun label(target: Dp, extent: Dp, occupied: Iterable<TrackSpan>): TrackSpan {
        if (length >= target) return this
        val (low, high) = available(extent, occupied)
        if (high - low <= target) return TrackSpan(low, high)
        val top = (start - (target - length) / 2).coerceIn(low, high - target)
        return TrackSpan(top, top + target)
    }

    /** Across parallel tracks the projected midpoint is fixed. Never expand through a grid line. */
    fun anchoredLabel(target: Dp, extent: Dp, occupied: Iterable<TrackSpan>, lines: Iterable<Dp>): TrackSpan {
        if (length >= target) return this
        val (low, high) = available(extent, occupied, lines)
        val room = minOf((target - length) / 2, start - low, high - end)
        return TrackSpan(start - room, end + room)
    }
}

/** The host supplies a complete accessible description, even when only the mark fits. */
@Composable fun CompactLabel(text: String, color: Color, modifier: Modifier = Modifier) {
    Layout(modifier = modifier, content = {
        Box(Modifier.size(4.dp).background(color, CircleShape))
        // Try two whole-line sizes. Both respect the user's font scale.
        for (size in 11 downTo 10) {
            BasicText(text, Modifier.clearAndSetSemantics { }, maxLines = 1, softWrap = false,
                style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight.Medium, lineHeight = (size + 3).sp))
        }
    }) { children, box ->
        val mark = children.asSequence().drop(1).map { it.measure(Constraints()) }
            .firstOrNull { it.width <= box.maxWidth && it.height <= box.maxHeight }
            ?: children[0].measure(box.copy(minWidth = 0, minHeight = 0))
        val width = mark.width.coerceIn(box.minWidth, box.maxWidth)
        val height = mark.height.coerceIn(box.minHeight, box.maxHeight)
        layout(width, height) {
            mark.placeRelative((width - mark.width) / 2, (height - mark.height) / 2)
        }
    }
}
