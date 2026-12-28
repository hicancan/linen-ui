package dev.linen.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*

/** The annotation belongs to an option, independently of which value the user selected. */
data class ChoiceOption<T>(
    val id: T, val label: String, val detail: String? = null, val disabledReason: String? = null,
)

@Composable internal fun Modifier.focusFrame(
    ink: Color = Ink.brand, radius: Dp = Linen.Radius.control.dp,
): Modifier {
    var focused by remember { mutableStateOf(false) }
    return onFocusChanged { focused = it.isFocused }.drawWithContent {
        drawContent()
        if (focused) {
            val stroke = Linen.Focus.width.dp.toPx()
            val inset = Linen.Focus.offset.dp.toPx()
            if (size.minDimension > 2 * inset) {
                drawRoundRect(ink, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
                    CornerRadius((radius.toPx() - inset).coerceAtLeast(0f)), style = Stroke(stroke))
            }
        }
    }
}

// Key both the focus target and its composition by identity, not by visual position.
@Composable private fun <T> focusTargets(keys: List<T>) = keys.associateWith { id ->
    key(id) { remember { FocusRequester() } }
}

@Composable private fun <T> Modifier.navigation(
    targets: Map<T, FocusRequester>, id: T, selected: T, onSelect: (T) -> Unit,
): Modifier {
    val target = targets[id] ?: return this
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return focusRequester(target).onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val ids = targets.keys.toList()
        val index = ids.indexOf(id)
        val next = when (event.key) {
            Key.DirectionLeft -> (index + if (rtl) 1 else ids.size - 1) % ids.size
            Key.DirectionRight -> (index + if (rtl) ids.size - 1 else 1) % ids.size
            Key.MoveHome -> 0
            Key.MoveEnd -> ids.lastIndex
            else -> return@onPreviewKeyEvent false
        }
        val destination = ids[next]
        targets.getValue(destination).requestFocus()
        if (destination != selected) onSelect(destination)
        true
    }
}

/** Navigation stays a tab strip at every width. Filters change the result set, never the page. */
@Composable fun TextTabs(
    items: List<Pair<String, String>>, selected: String, gap: Dp = 22.dp, separateBefore: String? = null,
    label: String = "", enabled: Boolean = true, onSelect: (String) -> Unit,
) = TextStrip(items, selected, label, enabled, gap, separateBefore, tabs = true, onSelect)

@Composable fun <T> TextFilter(
    label: String, items: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier,
    enabled: Boolean = true, onSelect: (T) -> Unit,
) {
    if (items.isEmpty()) return
    val expanded = rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(modifier) {
        // Preserve the strip on phones. A tiny toolbar slot cannot expose even two touch targets.
        if (maxWidth < (Linen.Size.target * 2 + Linen.Space.s).dp || expanded.value) {
            Picker(label, selected, items.map { ChoiceOption(it.first, it.second) }, Modifier, enabled,
                null, null, expanded, onSelect, textOnly = true)
        } else TextStrip(items, selected, label, enabled, Linen.Space.m.dp, null, tabs = false, onSelect)
    }
}

/** A controlled, one-based page window. Keep both arrows and the current page in view. */
@Composable fun Pagination(
    page: Int, pageCount: Int, label: String, previousLabel: String, nextLabel: String,
    modifier: Modifier = Modifier, onPage: (Int) -> Unit,
) {
    if (pageCount <= 1) return
    val current = page.coerceIn(1, pageCount)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Linen.Space.s.dp),
        verticalAlignment = Alignment.CenterVertically) {
        StepAction(previousLabel, previous = true, enabled = current > 1) { onPage(current - 1) }
        BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            val gap = Linen.Space.m.dp
            val style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            val digits = rememberTextMeasurer().measure(pageCount.toString(), style, softWrap = false).size.width
            val count = with(LocalDensity.current) {
                val slot = maxOf(Linen.Size.target.dp.roundToPx(), digits)
                val extra = (constraints.maxWidth - slot).coerceAtLeast(0) / (slot + gap.roundToPx())
                minOf(pageCount, 5, 1 + extra)
            }
            val first = (current - (count - 1) / 2).coerceIn(1, pageCount - count + 1)
            val items = List(count) { index -> (first + index).let { it to it.toString() } }
            TextStrip(items, current, label, true, gap, null, tabs = false, onPage)
        }
        StepAction(nextLabel, previous = false, enabled = current < pageCount) { onPage(current + 1) }
    }
}

@Composable private fun <T> TextStrip(
    items: List<Pair<T, String>>, selected: T, label: String, enabled: Boolean, gap: Dp,
    separateBefore: T?, tabs: Boolean, onSelect: (T) -> Unit,
) {
    val targets = focusTargets(if (enabled) items.map { it.first } else emptyList())
    val scroll = rememberScrollState()
    val strip = if (tabs) Modifier.fillMaxWidth().bottomHairline(Ink.line) else Modifier
    Row(strip.horizontalScroll(scroll).selectableGroup().semantics {
        if (label.isNotBlank()) contentDescription = label
    }, horizontalArrangement = Arrangement.spacedBy(gap)) {
        items.forEach { (id, text) -> key(id) {
            if (separateBefore != null && id == separateBefore) Box(Modifier.width(1.dp).height(16.dp).background(Ink.line).align(Alignment.CenterVertically))
            val chosen = selected == id
            val ink = Ink.brand
            val request = remember { BringIntoViewRequester() }
            if (chosen) LaunchedEffect(scroll.maxValue, scroll.viewportSize, items) {
                if (scroll.viewportSize > 0 && scroll.maxValue > 0) request.bringIntoView()
            }
            Box(Modifier.sizeIn(minWidth = Linen.Size.target.dp, minHeight = Linen.Size.target.dp)
                .bringIntoViewRequester(request).navigation(targets, id, selected, onSelect).focusFrame()
                .selectable(chosen, enabled = enabled, role = if (tabs) Role.Tab else Role.RadioButton) { if (!chosen) onSelect(id) }
                .drawBehind {
                    if (tabs && chosen) drawRect(ink, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx()))
                }, contentAlignment = Alignment.Center) {
                Plain(text, if (tabs) 14.sp else 13.sp, if (!enabled) Ink.faint else if (chosen) ink else Ink.muted,
                    if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = if (gap == 0.dp) Modifier.padding(horizontal = Linen.Space.xs.dp) else Modifier, maxLines = 1)
            }
        } }
    }
}

/** Each value is independent. A check mark distinguishes the selected state even without colour. */
@Composable fun <T> MultiChoice(
    items: List<Pair<T, String>>, on: (T) -> Boolean, modifier: Modifier = Modifier,
    enabled: Boolean = true, onTap: (T) -> Unit,
) {
    val shape = RoundedCornerShape(Linen.Radius.control.dp)
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Linen.Space.s.dp),
        verticalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp)) {
        for ((id, text) in items) key(id) {
            val checked = on(id)
            val color = if (!enabled) Ink.faint else if (checked) MaterialTheme.colorScheme.onPrimaryContainer else Ink.muted
            Row(Modifier.sizeIn(minWidth = Linen.Size.target.dp, minHeight = Linen.Size.target.dp)
                .clip(shape).background(if (checked) MaterialTheme.colorScheme.primaryContainer else Ink.sunken)
                .focusFrame().toggleable(checked, enabled, Role.Checkbox) { onTap(id) }
                .padding(horizontal = Linen.Space.s.dp, vertical = Linen.Space.xs.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp)) {
                Box(Modifier.size(14.dp).border(1.dp, color, RoundedCornerShape(4.dp))) {
                    if (checked) Icon(Icons.Outlined.Check, null, tint = color)
                }
                Plain(text, 13.sp, color, FontWeight.Medium)
            }
        }
    }
}

@Composable fun Choice(items: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) =
    Choice("", items.map { ChoiceOption(it.first, it.second) }, selected, onSelect = onSelect)

/** A short group stays directly operable while all its labels fit. A narrow window uses one picker. */
@Composable fun <T> Choice(
    label: String, options: List<ChoiceOption<T>>, selected: T, modifier: Modifier = Modifier,
    enabled: Boolean = true, onSelect: (T) -> Unit,
) {
    if (options.isEmpty()) return
    val measurer = rememberTextMeasurer()
    val pad = if (options.size >= 5) 10.dp else 14.dp
    val style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium)
    val required = options.map { option ->
        val name = measurer.measure(option.label, style, softWrap = false).size.width
        val detail = option.detail?.let { measurer.measure(it, TextStyle(fontSize = 12.sp), softWrap = false).size.width }
        val reason = option.disabledReason?.let { measurer.measure(it, TextStyle(fontSize = 12.sp), softWrap = false).size.width } ?: 0
        Triple(name, detail, reason)
    }
    val expanded = rememberSaveable { mutableStateOf(false) }
    var pendingFocus by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier) {
        val width = with(LocalDensity.current) {
            required.sumOf { (name, detail, reason) ->
                maxOf(Linen.Size.target.dp.roundToPx(), 2 * pad.roundToPx() + maxOf(reason, name +
                    if (detail == null) 0 else detail + Linen.Space.xs.dp.roundToPx()))
            } + 2 * 2.dp.roundToPx()
        }
        // Keep an open sheet alive when the available width changes. Upon dismissal,
        // focus the selected radio if it has replaced the original trigger.
        if (width > constraints.maxWidth || expanded.value) {
            val input = LocalInputModeManager.current
            LaunchedEffect(expanded.value) {
                pendingFocus = expanded.value && input.inputMode == InputMode.Keyboard
            }
            Picker(label, selected, options, Modifier, enabled, null, null, expanded, onSelect)
        } else {
            val available = options.filter { enabled && it.disabledReason == null }.map { it.id }
            val targets = focusTargets(available)
            if (pendingFocus) LaunchedEffect(Unit) {
                (targets[selected] ?: targets.values.firstOrNull())?.requestFocus()
                pendingFocus = false
            }
            Row(Modifier.height(IntrinsicSize.Min).selectableGroup().semantics { if (label.isNotEmpty()) contentDescription = label }
                .background(Ink.sunken, RoundedCornerShape(Linen.Radius.control.dp)).padding(2.dp),
                verticalAlignment = Alignment.CenterVertically) {
                options.forEach { option -> key(option.id) {
                    ChoiceTile(option, selected == option.id, enabled,
                        Modifier.fillMaxHeight().navigation(targets, option.id, selected, onSelect), pad) {
                        if (option.id != selected) onSelect(option.id)
                    }
                } }
            }
        }
    }
}

@Composable internal fun <T> ChoiceTile(
    option: ChoiceOption<T>, chosen: Boolean, enabled: Boolean,
    modifier: Modifier, pad: Dp, multiline: Boolean = false, onClick: () -> Unit,
) {
    val active = enabled && option.disabledReason == null
    val ink = if (!active) Ink.faint else if (chosen) MaterialTheme.colorScheme.onPrimaryContainer else Ink.text
    val caption = if (chosen) ink else Ink.muted
    val radius = (Linen.Radius.control - 2).dp
    val shape = RoundedCornerShape(radius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val base = modifier.clip(shape).background(if (chosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
        .focusFrame(radius = radius)
        .then(if (pressed) Modifier.border(1.dp, ink, shape) else Modifier)
        .selectable(chosen, interactionSource = interaction, indication = null,
            enabled = active, role = Role.RadioButton, onClick = onClick)
        .sizeIn(minWidth = Linen.Size.target.dp, minHeight = Linen.Size.target.dp)
        .padding(horizontal = pad, vertical = 6.dp)
    if (multiline) {
        Row(base, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Linen.Space.s.dp)) {
            Column(Modifier.weight(1f)) {
                Plain(option.label, 14.sp, ink, if (chosen) FontWeight.SemiBold else FontWeight.Medium)
                option.detail?.let { Plain(it, 12.sp, caption) }
                option.disabledReason?.let { Plain(it, 12.sp, caption) }
            }
            if (chosen) Icon(Icons.Outlined.Check, null, Modifier.size(18.dp), tint = ink)
        }
    } else {
        Column(base, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp), verticalAlignment = Alignment.CenterVertically) {
                Plain(option.label, 13.sp, ink, FontWeight.Medium)
                option.detail?.let { Plain(it, 12.sp, caption) }
            }
            option.disabledReason?.let { Plain(it, 12.sp, caption) }
        }
    }
}
