package dev.linen.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable fun Heading(
    title: String, detail: String? = null, modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
) = PageHeader(title, modifier, detail, actions = actions?.let { row -> { Row(content = row) } })

data class PasswordLabels(val show: String, val hide: String)

/** Values and validation belong to the form. Only the reveal button has local state. */
@Composable fun Field(
    value: String, label: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    hint: String? = null, problem: String? = null, enabled: Boolean = true,
    help: String? = null, password: Boolean = false, reveal: PasswordLabels? = null,
    minLines: Int = 1, maxLines: Int = minLines,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val secret = password || reveal != null
    var visible by remember(label, enabled, reveal) { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp)) {
        Text(label, Modifier.clearAndSetSemantics {}, color = Ink.muted, style = MaterialTheme.typography.labelMedium)
        OutlinedTextField(
            value = value, onValueChange = onChange, enabled = enabled,
            singleLine = secret || maxLines == 1,
            minLines = if (secret) 1 else minLines, maxLines = if (secret) 1 else maxLines,
            keyboardOptions = if (secret) keyboardOptions.copy(keyboardType = KeyboardType.Password) else keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = if (secret && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = if (reveal == null) null else { {
                IconButton(onClick = { visible = !visible }, enabled = enabled) {
                    if (visible) Icon(Icons.Outlined.VisibilityOff, reveal.hide)
                    else Icon(Icons.Outlined.Visibility, reveal.show)
                }
            } },
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                if (problem != null) error(problem)
            }, shape = MaterialTheme.shapes.medium, isError = problem != null,
            placeholder = if (hint != null) { { Plain(hint, 15.sp, Ink.faint) } } else null,
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Ink.line, focusedBorderColor = Ink.brand),
        )
        if (problem != null) Notice(problem, MaterialTheme.colorScheme.error)
        else if (help != null) Text(help, color = Ink.muted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable fun ConfirmDialog(
    title: String, message: String, accept: String, cancel: String,
    onCancel: () -> Unit, busy: Boolean = false, destructive: Boolean = false, onAccept: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onCancel() }, containerColor = Ink.paper, shape = MaterialTheme.shapes.extraLarge,
        title = { Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        dismissButton = { TextAction(cancel, onCancel, enabled = !busy, muted = true) },
        confirmButton = {
            when {
                busy -> CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = accept }, strokeWidth = 2.dp)
                destructive -> TextButton(onClick = onAccept) {
                    Plain(accept, 14.sp, MaterialTheme.colorScheme.error, FontWeight.Medium)
                }
                else -> ActionButton(accept, go = true, onClick = onAccept)
            }
        },
    )
}
