package dev.linen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Search and empty-result text are supplied together and belong to the host language. */
data class PickerSearch(val label: String, val empty: String)

@Composable private fun Modifier.returnFocus(open: Boolean): Modifier {
    val target = remember { FocusRequester() }
    val input = LocalInputModeManager.current
    var restore by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) restore = true
        else if (restore && input.inputMode == InputMode.Keyboard) {
            restore = false
            target.requestFocus()
        }
    }
    return focusRequester(target).focusFrame()
}

/** A single value, optionally searchable. Dismissing the list leaves the supplied value untouched. */
@Composable fun <T> SelectionField(
    label: String, value: T, options: List<ChoiceOption<T>>, modifier: Modifier = Modifier,
    enabled: Boolean = true, search: PickerSearch? = null, placeholder: String? = null,
    onChange: (T) -> Unit,
) {
    Picker(label, value, options, modifier, enabled, search, placeholder, rememberSaveable { mutableStateOf(false) }, onChange)
}

@Composable internal fun <T> Picker(
    label: String, value: T, options: List<ChoiceOption<T>>, modifier: Modifier,
    enabled: Boolean, search: PickerSearch?, placeholder: String?,
    expandedState: MutableState<Boolean>, onChange: (T) -> Unit,
) {
    var expanded by expandedState
    val current = options.firstOrNull { it.id == value }
    val name = current?.label ?: placeholder ?: label
    val canOpen = enabled && options.isNotEmpty()
    val open = expanded && canOpen
    LaunchedEffect(canOpen) { if (!canOpen) expanded = false }
    // Keep the trigger height steady when just one value carries an annotation.
    val minimum = if (options.any { it.detail != null }) {
        val measure = rememberTextMeasurer()
        with(LocalDensity.current) {
            val labelHeight = measure.measure(name, TextStyle(fontSize = 13.sp, lineHeight = 13.sp * 1.4f), softWrap = false).size.height
            val noteHeight = measure.measure(options.firstNotNullOf { it.detail },
                TextStyle(fontSize = 12.sp, lineHeight = 12.sp * 1.4f), softWrap = false).size.height
            maxOf(Linen.Size.target.dp, (labelHeight + noteHeight + 2 * 6.dp.roundToPx()).toDp())
        }
    } else Linen.Size.target.dp
    Surface(modifier, color = Ink.paper, shape = MaterialTheme.shapes.small, border = BorderStroke(1.dp, Ink.line)) {
        Row(Modifier.returnFocus(open).semantics {
            if (label.isNotEmpty()) contentDescription = label
        }.clickable(enabled = canOpen, role = Role.Button) { expanded = true }
            .heightIn(min = minimum).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(1f, fill = false)) {
                Plain(name, 13.sp, if (canOpen) Ink.text else Ink.faint)
                current?.detail?.let { Plain(it, 12.sp, Ink.muted) }
            }
            Chevron(expanded = true)
        }
    }
    if (open) PlainSheet(label, { expanded = false }) {
        var query by rememberSaveable { mutableStateOf("") }
        if (search != null) Field(query, search.label, { query = it })
        val visible = remember(query, options) {
            if (query.isBlank()) options else options.filter {
                it.label.contains(query.trim(), ignoreCase = true) || it.detail?.contains(query.trim(), ignoreCase = true) == true
            }
        }
        val state = rememberLazyListState(initialFirstVisibleItemIndex = visible.indexOf(current).coerceAtLeast(0))
        LaunchedEffect(query) {
            state.scrollToItem(if (query.isEmpty()) visible.indexOf(current).coerceAtLeast(0) else 0)
        }
        if (visible.isEmpty() && search != null) Notice(search.empty)
        LazyColumn(Modifier.fillMaxWidth().selectableGroup(), state = state,
            verticalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp)) {
            itemsIndexed(visible) { _, item ->
                ChoiceTile(item, item.id == value, enabled, Modifier.fillMaxWidth(), 12.dp, multiline = true) {
                    expanded = false
                    if (item.id != value) onChange(item.id)
                }
            }
        }
    }
}

data class MenuCommand(
    val label: String, val destructive: Boolean = false, val disabledReason: String? = null,
    val invoke: () -> Unit,
)

/** Commands execute once. Unlike a picker they never acquire a selected state. */
@Composable fun CommandMenu(
    label: String, commands: List<MenuCommand>, modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = { Icon(Icons.Outlined.MoreVert, null, tint = Ink.muted) },
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        IconButton({ expanded = true }, Modifier.returnFocus(expanded).semantics { contentDescription = label },
            enabled = commands.isNotEmpty(), content = icon)
        DropdownMenu(expanded && commands.isNotEmpty(), { expanded = false }, containerColor = Ink.paper) {
            commands.forEach { command ->
                val enabled = command.disabledReason == null
                DropdownMenuItem(text = {
                    Column {
                        Plain(command.label, 14.sp, when {
                            !enabled -> Ink.faint
                            command.destructive -> MaterialTheme.colorScheme.error
                            else -> Ink.text
                        })
                        command.disabledReason?.let { Plain(it, 12.sp, Ink.muted) }
                    }
                }, enabled = enabled, onClick = {
                    expanded = false
                    command.invoke()
                })
            }
        }
    }
}
