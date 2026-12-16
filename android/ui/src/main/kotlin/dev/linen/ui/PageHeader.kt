package dev.linen.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class Part { Leading, Title, Scope, Actions, Utilities, Navigation, Toolbar }

/**
 * Page-level controls belong above the view navigation. Each slot is measured once.
 * When they cannot share a row the scope and actions move together. Only the optional
 * toolbar follows the navigation on very short lines.
 */
@Composable fun PageHeader(
    title: String, modifier: Modifier = Modifier, detail: String? = null,
    leading: (@Composable () -> Unit)? = null, scope: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null, utilities: (@Composable () -> Unit)? = null,
    navigation: (@Composable () -> Unit)? = null, toolbar: (@Composable () -> Unit)? = null,
) {
    Layout(modifier = modifier.fillMaxWidth(), content = {
        if (leading != null) Box(Modifier.layoutId(Part.Leading)) { leading() }
        Column(Modifier.layoutId(Part.Title), verticalArrangement = Arrangement.spacedBy(Linen.Space.xs.dp)) {
            Text(title, Modifier.fillMaxWidth().semantics { heading() }, color = Ink.text, style = MaterialTheme.typography.titleLarge)
            if (!detail.isNullOrEmpty()) Text(detail, color = Ink.muted, style = MaterialTheme.typography.labelMedium)
        }
        if (scope != null) Box(Modifier.layoutId(Part.Scope)) { scope() }
        if (actions != null) Box(Modifier.layoutId(Part.Actions)) { actions() }
        if (utilities != null) Box(Modifier.layoutId(Part.Utilities)) { utilities() }
        if (navigation != null) Box(Modifier.layoutId(Part.Navigation)) { navigation() }
        if (toolbar != null) Box(Modifier.layoutId(Part.Toolbar)) { toolbar() }
    }) { children, bounds ->
        val gap = Linen.Space.m.dp.roundToPx()
        val rowGap = Linen.Space.s.dp.roundToPx()
        val width = if (bounds.hasBoundedWidth) bounds.maxWidth else Linen.Layout.reading.dp.roundToPx()
        val slots = children.associateBy { it.layoutId }
        fun measure(part: Part, room: Int = width) =
            slots[part]?.measure(bounds.copy(minWidth = 0, minHeight = 0, maxWidth = room.coerceAtLeast(0)))
        val lead = measure(Part.Leading)
        val start = lead?.let { it.width + gap } ?: 0
        val utility = measure(Part.Utilities, width - start - Linen.Size.target.dp.roundToPx())
        val end = width - (utility?.let { it.width + gap } ?: 0)
        val action = measure(Part.Actions)
        val actionSize = action?.let { it.width + gap } ?: 0
        val scopeRoom = width - actionSize
        // Reserve a readable trigger, even when the action itself uses a full line.
        val minTrigger = Linen.Size.target.dp.roundToPx() + 4 * 13.sp.roundToPx()
        val group = measure(Part.Scope, if (scopeRoom >= minTrigger) scopeRoom else width)
        val groupSize = group?.let { it.width + gap } ?: 0
        val titleRoom = end - start - actionSize - groupSize
        val inline = titleRoom >= 7 * Linen.Type.Title.size.sp.roundToPx() &&
            (group == null || width >= Linen.Layout.compact.dp.roundToPx())
        val name = measure(Part.Title, if (inline) titleRoom else end - start)!!
        val headerHeight = maxOf(name.height, lead?.height ?: 0, utility?.height ?: 0)
        val controlHeight = maxOf(group?.height ?: 0, action?.height ?: 0)
        val topHeight = if (inline) maxOf(headerHeight, controlHeight) else headerHeight
        val wrapAction = group != null && group.width > scopeRoom && action != null
        val controlTop = if (inline) 0 else topHeight + rowGap
        val controlLine = when {
            inline -> topHeight
            wrapAction -> group.height
            else -> controlHeight
        }
        val actionTop = if (wrapAction) controlTop + controlLine + rowGap else controlTop
        val controlsBottom = when {
            inline || controlHeight == 0 -> topHeight
            wrapAction -> actionTop + action.height
            else -> controlTop + controlLine
        }
        val tools = measure(Part.Toolbar)
        val available = width - (tools?.let { it.width + gap } ?: 0)
        val wrapTools = tools != null && available < 5 * Linen.Size.target.dp.roundToPx()
        val nav = measure(Part.Navigation, if (wrapTools) width else available)
        val navTop = if (nav == null && tools == null) controlsBottom else controlsBottom + rowGap
        val toolHeight = tools?.height ?: 0
        val navHeight = maxOf(nav?.height ?: 0, if (wrapTools) 0 else toolHeight)
        val height = navTop + navHeight + if (wrapTools) toolHeight else 0
        layout(width, height) {
            lead?.placeRelative(0, (topHeight - lead.height) / 2)
            name.placeRelative(start, (topHeight - name.height) / 2)
            utility?.placeRelative(width - utility.width, (topHeight - utility.height) / 2)
            group?.placeRelative(if (inline) end - actionSize - group.width else 0,
                controlTop + (controlLine - group.height) / 2)
            action?.placeRelative((if (inline) end else width) - action.width,
                actionTop + if (wrapAction) 0 else (controlLine - action.height) / 2)
            nav?.placeRelative(0, navTop + (navHeight - nav.height) / 2)
            tools?.placeRelative(width - tools.width, navTop + if (wrapTools) navHeight else (navHeight - toolHeight) / 2)
        }
    }
}
