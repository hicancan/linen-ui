package dev.linen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.*

object Ink {
    val line @Composable get() = MaterialTheme.colorScheme.outlineVariant
    val text @Composable get() = MaterialTheme.colorScheme.onSurface
    val muted @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val faint @Composable get() = MaterialTheme.colorScheme.outline
    val sunken @Composable get() = MaterialTheme.colorScheme.surfaceDim
    val brand @Composable get() = MaterialTheme.colorScheme.primary
    val paper @Composable get() = MaterialTheme.colorScheme.background
}
@Composable fun Plain(text: String, size: TextUnit = 15.sp, color: Color = Ink.text, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, lineHeight: TextUnit = size * 1.4f) =
    Text(text, modifier, color = color, style = TextStyle(fontSize = size, fontWeight = weight, lineHeight = lineHeight), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
fun Modifier.topHairline(color: Color) = drawBehind { drawLine(color, Offset(0f, 0f), Offset(size.width, 0f), 1f) }
fun Modifier.bottomHairline(color: Color) = drawBehind { drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), 1f) }

/** A plain row under a hairline, the one list item used everywhere. A trailing lambda is what a tap does; a control
 * at its end is passed by name (trailing = …). */
@Composable fun KeyRow(key: String?, value: String, note: String? = null, color: Color = Ink.text, chevron: Boolean = false, leading: @Composable (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null, onClick: (() -> Unit)? = null) {
    KeyRow(key, chevron, leading, trailing, onClick) {
        Plain(value, 14.sp, color)
        if (note != null) Plain(note, 12.sp, Ink.muted)
    }
}

/** Rich values such as a flow of tappable names use the same label column. */
@Composable fun KeyRow(
    key: String?, chevron: Boolean = false,
    leading: @Composable (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) {
    val base = Modifier.fillMaxWidth().heightIn(min = Linen.Size.target.dp).topHairline(Ink.line)
    Row((if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base).padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (key != null) {
            // Scale one glyph before multiplying. Android scales headings and captions differently.
            val column = with(LocalDensity.current) { 12.5.sp.toDp() * 4 + 2.dp }.coerceIn(56.dp, 88.dp)
            Plain(key, 12.5.sp, Ink.muted, modifier = Modifier.width(column))
        }
        leading?.invoke()
        Column(Modifier.weight(1f), content = content)
        trailing?.invoke()
        if (chevron) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(16.dp), tint = Ink.faint)
    }
}
private fun Modifier.navigation(targets: List<FocusRequester>, index: Int, select: (Int) -> Unit) =
    focusRequester(targets[index]).onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val next = when (event.key) {
            Key.DirectionLeft -> (index + targets.size - 1) % targets.size
            Key.DirectionRight -> (index + 1) % targets.size
            Key.MoveHome -> 0
            Key.MoveEnd -> targets.lastIndex
            else -> return@onPreviewKeyEvent false
        }
        targets[next].requestFocus()
        select(next)
        true
    }

@Composable fun TextTabs(items: List<Pair<String, String>>, selected: String, gap: Dp = 22.dp, separateBefore: String? = null, onSelect: (String) -> Unit) {
    val targets = remember(items.size) { List(items.size) { FocusRequester() } }
    Row(Modifier.fillMaxWidth().bottomHairline(Ink.line).horizontalScroll(rememberScrollState()).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(gap)) {
        items.forEachIndexed { index, (key, label) ->
            if (key == separateBefore) Box(Modifier.width(1.dp).height(16.dp).background(Ink.line).align(Alignment.CenterVertically))
            val on = key == selected
            val ink = Ink.brand
            Box(Modifier.heightIn(min = Linen.Size.target.dp).widthIn(min = 32.dp)
                .navigation(targets, index) { onSelect(items[it].first) }
                .selectable(on, role = Role.Tab) { onSelect(key) }.drawBehind { if (on) drawRect(ink, Offset(0f, size.height - 2.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx())) }, contentAlignment = Alignment.Center) {
                Plain(label, 14.sp, if (on) Ink.brand else Ink.muted, if (on) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}
/** One of a few, all in view. */
@Composable fun Choice(items: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val targets = remember(items.size) { List(items.size) { FocusRequester() } }
    val padH = if (items.size >= 5) 10.dp else 14.dp
    Row(Modifier.selectableGroup().clip(RoundedCornerShape(Linen.Radius.control.dp)).background(Ink.sunken).padding(2.dp)) {
        items.forEachIndexed { index, (key, label) ->
            val on = key == selected
            Box(Modifier.navigation(targets, index) { onSelect(items[it].first) }
                .clip(RoundedCornerShape((Linen.Radius.control - 2).dp)).background(if (on) Ink.paper else Color.Transparent).selectable(on, role = Role.RadioButton) { onSelect(key) }.heightIn(min = Linen.Size.search.dp).padding(horizontal = padH, vertical = 6.dp), contentAlignment = Alignment.Center) {
                Plain(label, 13.sp, if (on) Ink.text else Ink.muted, if (on) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

@Composable fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) = androidx.compose.material3.Switch(on, onChange, colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = Ink.brand))

@Composable fun Chip(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    Surface(onClick, modifier.heightIn(min = 32.dp), shape = RoundedCornerShape(Linen.Radius.pill.dp), color = Ink.paper, border = BorderStroke(1.dp, Ink.line)) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) { Plain(text, 13.sp) }
    }
@Composable fun ActionButton(text: String, go: Boolean = false, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Surface(onClick, modifier.heightIn(min = Linen.Size.control.dp), enabled = enabled, shape = RoundedCornerShape((if (go) Linen.Radius.pill else Linen.Radius.control).dp), color = if (!enabled) Ink.sunken else if (go) Ink.brand else Ink.paper, border = if (go) null else BorderStroke(1.dp, Ink.line)) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) { Plain(text, 14.sp, if (!enabled) Ink.muted else if (go) MaterialTheme.colorScheme.onPrimary else Ink.text, FontWeight.Medium, maxLines = 1) }
    }

/** Secondary actions stay with the text they act on; their touch target is larger than their visible ink. */
@Composable fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, refresh: Boolean = false, muted: Boolean = false) =
    TextButton(onClick, modifier.heightIn(min = Linen.Size.control.dp), enabled = enabled, shape = RoundedCornerShape(Linen.Radius.pill.dp), contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp)) {
        if (refresh) { Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp), tint = if (enabled) Ink.brand else Ink.faint); Spacer(Modifier.width(5.dp)) }
        Plain(text, 14.sp, if (!enabled) Ink.faint else if (muted) Ink.muted else Ink.brand, FontWeight.Medium, maxLines = 1)
    }
@Composable fun SmallTag(text: String, bg: Color, fg: Color) =
    Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(4.dp)).background(bg).padding(horizontal = 6.dp, vertical = 1.dp)) { Plain(text, 11.sp, fg, FontWeight.SemiBold) }
@OptIn(ExperimentalMaterial3Api::class)
/**
 * A sheet over the page. Return stays beside the title; `head` colours the title band (background, ink), as a tile's colour
 * dresses the sheet it opens.
 */
@Composable fun PlainSheet(title: String, onClose: () -> Unit, top: (@Composable () -> Unit)? = null, head: Pair<Color, Color>? = null,
    back: (() -> Unit)? = null, backLabel: String? = null, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Ink.paper, shape = RoundedCornerShape(topStart = Linen.Radius.sheet.dp, topEnd = Linen.Radius.sheet.dp), dragHandle = null, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(top = if (top != null) 12.dp else if (head != null) 0.dp else if (back != null) 8.dp else 18.dp, bottom = 24.dp).navigationBarsPadding()) {
            if (top != null) Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 10.dp)) { top() }
            // A sheet whose content names itself (a task, its title editable) has no title row.
            if (title.isNotEmpty()) Row(Modifier.fillMaxWidth().then(if (head != null) Modifier.background(head.first).padding(vertical = 14.dp) else Modifier)
                .padding(start = if (back != null) 10.dp else 20.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                if (back != null) IconButton(onClick = back, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, requireNotNull(backLabel), Modifier.size(21.dp), tint = Ink.muted)
                }
                Plain(title, Linen.Type.Heading.size.sp, head?.second ?: Ink.text, weight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() }.padding(bottom = if (back == null) 4.dp else 0.dp))
            }
            Column(Modifier.padding(horizontal = 20.dp).padding(top = if (head != null && title.isNotEmpty()) 12.dp else 0.dp)) { content() }
        }
    }
}
