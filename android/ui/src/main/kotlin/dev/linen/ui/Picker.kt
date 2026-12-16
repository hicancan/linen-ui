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
import androidx.compose.ui.text.font.FontWeight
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

/** A page scope or toolbar value. Descriptions belong in the menu, never in the single-line trigger. */
@Composable fun <T> TextPicker(
    label: String, value: T, options: List<ChoiceOption<T>>, modifier: Modifier = Modifier,
    enabled: Boolean = true, search: PickerSearch? = null, placeholder: String? = null,
    action: MenuCommand? = null, onChange: (T) -> Unit,
) {
    Picker(label, value, options, modifier, enabled, search, placeholder, rememberSaveable { mutableStateOf(false) },
        onChange, textOnly = true, action = action)
}

@Composable internal fun <T> Picker(
    label: String, value: T, options: List<ChoiceOption<T>>, modifier: Modifier,
    enabled: Boolean, search: PickerSearch?, placeholder: String?,
    expandedState: MutableState<Boolean>, onChange: (T) -> Unit, textOnly: Boolean = false, action: MenuCommand? = null,
) {
    var expanded by expandedState
    val current = options.firstOrNull { it.id == value }
    val name = current?.label ?: placeholder ?: label
    val canOpen = enabled && (options.isNotEmpty() || action != null)
    val open = expanded && canOpen
    LaunchedEffect(canOpen) { if (!canOpen) expanded = false }
    @Composable fun Trigger(outer: Modifier) {
        Row(outer.returnFocus(open).semantics {
            if (label.isNotEmpty()) contentDescription = label
        }.clickable(enabled = canOpen, role = Role.Button) { expanded = true }
            .sizeIn(minWidth = Linen.Size.target.dp, minHeight = Linen.Size.target.dp)
            .padding(horizontal = if (textOnly) 0.dp else 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Plain(name, if (textOnly) Linen.Type.Label.size.sp else 13.sp, if (canOpen) Ink.text else Ink.faint, FontWeight.Medium,
                Modifier.weight(1f, fill = false), maxLines = if (textOnly) 1 else Int.MAX_VALUE)
            Chevron(expanded = true)
        }
    }
    if (textOnly) Trigger(modifier)
    else Surface(modifier, color = Ink.paper, shape = MaterialTheme.shapes.small, border = BorderStroke(1.dp, Ink.line)) {
        Trigger(Modifier)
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
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).selectableGroup(), state = state,
            verticalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp)) {
            itemsIndexed(visible) { _, item ->
                ChoiceTile(item, item.id == value, enabled, Modifier.fillMaxWidth(), 12.dp, multiline = true) {
                    expanded = false
                    if (item.id != value) onChange(item.id)
                }
            }
        }
        if (action != null) {
            Box(Modifier.fillMaxWidth().topHairline(Ink.line)) {
                TextAction(action.label, enabled = action.disabledReason == null, onClick = {
                    expanded = false
                    action.invoke()
                })
            }
            action.disabledReason?.let { Plain(it, 12.sp, Ink.muted) }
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
