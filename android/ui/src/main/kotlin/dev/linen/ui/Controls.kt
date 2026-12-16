package dev.linen.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit

object Ink {
    val line @Composable get() = MaterialTheme.colorScheme.outlineVariant
    val text @Composable get() = MaterialTheme.colorScheme.onSurface
    val muted @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val faint @Composable get() = MaterialTheme.colorScheme.outline
    val sunken @Composable get() = MaterialTheme.colorScheme.surfaceDim
    val brand @Composable get() = MaterialTheme.colorScheme.primary
    val onBrand @Composable get() = MaterialTheme.colorScheme.onPrimary
    val paper @Composable get() = MaterialTheme.colorScheme.background
}
@Composable fun Plain(text: String, size: TextUnit = 15.sp, color: Color = Ink.text, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, lineHeight: TextUnit = size * 1.4f) =
    Text(text, modifier, color = color, style = TextStyle(fontSize = size, fontWeight = weight, lineHeight = lineHeight), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
fun Modifier.topHairline(color: Color) = drawBehind { drawLine(color, Offset(0f, 0f), Offset(size.width, 0f), 1f) }
fun Modifier.bottomHairline(color: Color) = drawBehind { drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), 1f) }

@Composable fun Chip(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null) =
    Surface(onClick, modifier.focusFrame().heightIn(min = Linen.Size.target.dp), shape = RoundedCornerShape(Linen.Radius.pill.dp), color = Ink.paper, border = BorderStroke(1.dp, Ink.line)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            leading?.invoke()
            Plain(text, 13.sp)
        }
    }
@Composable fun ActionButton(text: String, go: Boolean = false, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Surface(onClick, modifier.focusFrame(if (go) Ink.onBrand else Ink.brand).heightIn(min = Linen.Size.target.dp), enabled = enabled, shape = RoundedCornerShape((if (go) Linen.Radius.pill else Linen.Radius.control).dp), color = if (!enabled) Ink.sunken else if (go) Ink.brand else Ink.paper, border = if (go) null else BorderStroke(1.dp, Ink.line)) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) { Plain(text, 14.sp, if (!enabled) Ink.muted else if (go) Ink.onBrand else Ink.text, FontWeight.Medium) }
    }

/** Quiet page tools are aligned with the selected value. Only committing actions need a filled surface. */
@Composable fun ToolAction(text: String, icon: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick, modifier.focusFrame().heightIn(min = Linen.Size.target.dp),
        contentPadding = PaddingValues(horizontal = Linen.Space.xs.dp, vertical = Linen.Space.s.dp)) {
        LineIcon(icon, size = 16.dp)
        Spacer(Modifier.width(6.dp))
        Plain(text, Linen.Type.Label.size.sp, Ink.text, FontWeight.Medium)
    }
}

/** A previous/next affordance with a stable tap target and a keyboard focus ring. */
@Composable fun StepAction(label: String, previous: Boolean, enabled: Boolean = true, action: () -> Unit) {
    Box(Modifier.size(Linen.Size.target.dp).focusFrame().clickable(enabled = enabled, role = Role.Button, onClick = action)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(if (previous) Modifier.rotate(180f) else Modifier) { Chevron(color = if (enabled) Ink.muted else Ink.faint) }
    }
}

/** Secondary actions stay with the text they act on; their touch target is larger than their visible ink. */
@Composable fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, refresh: Boolean = false, muted: Boolean = false) =
    TextButton(onClick, modifier.focusFrame().heightIn(min = Linen.Size.target.dp), enabled = enabled, shape = RoundedCornerShape(Linen.Radius.pill.dp), contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp)) {
        if (refresh) { LineIcon("Refresh", size = 16.dp, color = if (enabled) Ink.brand else Ink.faint); Spacer(Modifier.width(5.dp)) }
        Plain(text, 14.sp, if (!enabled) Ink.faint else if (muted) Ink.muted else Ink.brand, FontWeight.Medium)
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
    ModalBottomSheet(
        onDismissRequest = onClose, properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        containerColor = Ink.paper, shape = RoundedCornerShape(topStart = Linen.Radius.sheet.dp, topEnd = Linen.Radius.sheet.dp),
        dragHandle = null, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        // The same sheet instance can move between nested pages and its root. Read the current destination on every back.
        BackHandler(onBack = back ?: onClose)
        Column(Modifier.fillMaxWidth().onKeyEvent { event ->
            if (event.key == Key.Escape && event.type == KeyEventType.KeyUp) {
                (back ?: onClose)(); true
            } else false
        }.padding(top = if (top != null) 12.dp else if (head != null) 0.dp else if (back != null) 8.dp else 18.dp, bottom = 24.dp).navigationBarsPadding()) {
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
