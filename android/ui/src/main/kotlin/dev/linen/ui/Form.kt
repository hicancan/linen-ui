package dev.linen.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable fun Heading(
    title: String, detail: String? = null, modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Linen.Space.m.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, color = Ink.text, style = MaterialTheme.typography.titleLarge)
            if (!detail.isNullOrEmpty()) Text(detail, color = Ink.muted, style = MaterialTheme.typography.labelMedium)
        }
        actions?.invoke(this)
    }
}

@Composable fun Field(
    value: String, label: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    hint: String? = null, problem: String? = null, enabled: Boolean = true,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp)) {
        Text(label, Modifier.clearAndSetSemantics {}, color = Ink.muted, style = MaterialTheme.typography.labelMedium)
        OutlinedTextField(value = value, onValueChange = onChange, singleLine = true, enabled = enabled,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                if (problem != null) error(problem)
            }, shape = MaterialTheme.shapes.medium, isError = problem != null,
            placeholder = if (hint != null) { { Plain(hint, 15.sp, Ink.faint) } } else null,
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Ink.line, focusedBorderColor = Ink.brand))
        if (problem != null) Notice(problem, MaterialTheme.colorScheme.error)
    }
}

@Composable fun Notice(text: String, color: Color = Ink.muted, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            color = color, style = MaterialTheme.typography.labelMedium)
        action?.invoke()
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
                busy -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                destructive -> TextButton(onClick = onAccept) {
                    Plain(accept, 14.sp, MaterialTheme.colorScheme.error, FontWeight.Medium)
                }
                else -> ActionButton(accept, go = true, onClick = onAccept)
            }
        },
    )
}
