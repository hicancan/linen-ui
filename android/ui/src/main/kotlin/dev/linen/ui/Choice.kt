package dev.linen.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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

@Composable fun TextTabs(
    items: List<Pair<String, String>>, selected: String, gap: Dp = 22.dp,
    separateBefore: String? = null, onSelect: (String) -> Unit,
) {
    val targets = focusTargets(items.map { it.first })
    Row(Modifier.fillMaxWidth().bottomHairline(Ink.line).horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(gap)) {
        items.forEach { (id, label) -> key(id) {
            if (id == separateBefore) Box(Modifier.width(1.dp).height(16.dp).background(Ink.line).align(Alignment.CenterVertically))
            val selectedTab = selected == id
            val ink = Ink.brand
            Box(Modifier.heightIn(min = Linen.Size.target.dp).widthIn(min = 32.dp)
                .navigation(targets, id, selected, onSelect).focusFrame()
                .selectable(selectedTab, role = Role.Tab) { if (!selectedTab) onSelect(id) }
                .drawBehind {
                    if (selectedTab) drawRect(ink, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx()))
                }, contentAlignment = Alignment.Center) {
                Plain(label, 14.sp, if (selectedTab) ink else Ink.muted,
                    if (selectedTab) FontWeight.SemiBold else FontWeight.Normal)
            }
        } }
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
    val ink = if (chosen) Ink.onBrand else if (active) Ink.text else Ink.faint
    val caption = if (chosen) Ink.onBrand else Ink.muted
    val radius = (Linen.Radius.control - 2).dp
    val shape = RoundedCornerShape(radius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Indicate presses at the edge only. A ripple over a brand fill can wash out the text.
    val base = modifier.clip(shape).background(if (chosen) Ink.brand else Color.Transparent)
        .focusFrame(if (chosen) Ink.onBrand else Ink.brand, radius)
        .then(if (pressed) Modifier.border(1.dp, ink, shape) else Modifier)
        .selectable(chosen, interactionSource = interaction, indication = null,
            enabled = active, role = Role.RadioButton, onClick = onClick)
        .sizeIn(minWidth = Linen.Size.target.dp, minHeight = Linen.Size.target.dp)
        .padding(horizontal = pad, vertical = 6.dp)
    if (multiline) {
        Column(base, verticalArrangement = Arrangement.Center) {
            Plain(option.label, 14.sp, ink, FontWeight.Medium)
            option.detail?.let { Plain(it, 12.sp, caption) }
            option.disabledReason?.let { Plain(it, 12.sp, caption) }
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
