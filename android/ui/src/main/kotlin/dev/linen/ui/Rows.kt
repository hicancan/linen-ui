package dev.linen.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable fun KeyRow(
    key: String?, value: String, note: String? = null, color: Color = Ink.text, chevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    KeyRow(key, chevron, leading, trailing, onClick) {
        Plain(value, 14.sp, color)
        if (note != null) Plain(note, 12.sp, Ink.muted)
    }
}

/** Give a long trailing action its own line before the primary text is reduced to single characters. */
@Composable internal fun RowWithEnd(
    modifier: Modifier, end: (@Composable () -> Unit)?, body: @Composable () -> Unit,
) {
    Layout(modifier = modifier.fillMaxWidth(), content = {
        Box { body() }
        if (end != null) Box { end() }
    }) { items, bounds ->
        val room = bounds.copy(minWidth = 0, minHeight = 0)
        val trailing = items.getOrNull(1)?.measure(room)
        val gap = if (trailing == null) 0 else Linen.Space.m.dp.roundToPx()
        val available = bounds.maxWidth - (trailing?.width ?: 0) - gap
        val stacked = trailing != null && available < 7 * 14.sp.roundToPx()
        val width = if (stacked || !bounds.hasBoundedWidth) bounds.maxWidth else available
        val main = items.first().measure(room.copy(maxWidth = width))
        val height = maxOf(bounds.minHeight, if (stacked) main.height + trailing.height else maxOf(main.height, trailing?.height ?: 0))
        val totalWidth = if (bounds.hasBoundedWidth) bounds.maxWidth else main.width + gap + (trailing?.width ?: 0)
        layout(totalWidth, height) {
            main.placeRelative(0, if (stacked) 0 else (height - main.height) / 2)
            trailing?.placeRelative(totalWidth - trailing.width,
                if (stacked) main.height else (height - trailing.height) / 2)
        }
    }
}

@Composable fun KeyRow(
    key: String?, chevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) {
    val base = Modifier.heightIn(min = Linen.Size.target.dp).topHairline(Ink.line)
    val action = if (onClick == null) base else base.focusFrame().clickable(role = Role.Button, onClick = onClick)
    Row(action.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Linen.Space.m.dp)) {
        leading?.invoke()
        if (key != null) {
            val column = with(LocalDensity.current) { 12.5.sp.toDp() * 4 + 2.dp }.coerceIn(56.dp, 88.dp)
            Plain(key, 12.5.sp, Ink.muted, modifier = Modifier.width(column))
        }
        RowWithEnd(Modifier.weight(1f), trailing) { Column(content = content) }
        if (chevron) Chevron()
    }
}

@Composable fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) =
    Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Ink.brand))

/** The row and switch have a single touch target and a single announcement. */
@Composable fun ToggleRow(
    label: String, checked: Boolean, modifier: Modifier = Modifier, note: String? = null,
    enabled: Boolean = true, onChange: (Boolean) -> Unit,
) {
    Row(modifier.fillMaxWidth().topHairline(Ink.line).focusFrame()
        .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
        .heightIn(min = Linen.Size.target.dp).padding(vertical = Linen.Space.s.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Linen.Space.m.dp)) {
        Column(Modifier.weight(1f)) {
            Plain(label, 14.sp, if (enabled) Ink.text else Ink.faint, FontWeight.Medium)
            if (note != null) Plain(note, 12.sp, Ink.muted)
        }
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}
