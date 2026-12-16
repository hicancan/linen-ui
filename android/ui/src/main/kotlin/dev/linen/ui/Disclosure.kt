package dev.linen.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The trailing indicator for a destination, or for a disclosure whose children are visible. */
@Composable fun Chevron(expanded: Boolean = false, color: Color = Ink.muted) {
    val closed = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 180f else 0f
    val angle = animateFloatAsState(if (expanded) 90f else closed, tween(Linen.Motion.quick), label = "chevron")
    Canvas(Modifier.size(14.dp).graphicsLayer { rotationZ = angle.value }) {
        val unit = size.width / 16f
        val tip = Offset(10.5f * unit, 8f * unit)
        drawLine(color, Offset(6f * unit, 3.5f * unit), tip, 1.6f * unit, StrokeCap.Round)
        drawLine(color, tip, Offset(6f * unit, 12.5f * unit), 1.6f * unit, StrokeCap.Round)
    }
}

@Composable fun Disclosure(
    label: String, expanded: Boolean, modifier: Modifier = Modifier, note: String? = null, onChange: (Boolean) -> Unit,
) = Disclosure(expanded, modifier, onChange) {
    Plain(label, 14.sp)
    if (note != null) Plain(note, 12.sp, Ink.muted)
}

/** State belongs to the caller so accordions and nested rows share the same keyboard and touch behavior. */
@Composable fun Disclosure(
    expanded: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit,
    summary: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = Linen.Size.target.dp)
            .focusFrame().clickable(role = Role.Button) { onChange(!expanded) }
            .semantics {
                if (expanded) collapse { onChange(false); true } else expand { onChange(true); true }
            }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), content = summary)
        Chevron(expanded)
    }
}
