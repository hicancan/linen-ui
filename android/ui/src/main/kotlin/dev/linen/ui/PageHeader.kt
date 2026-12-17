package dev.linen.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class Part { Leading, Title, Scope, Actions, Utilities, Navigation, Toolbar }

/** Choose complete rows before reserving space for the page body. Only the active
 * controls are placed. Callers keep values shared between the two arrangements. */
@Composable fun PageControls(
    modifier: Modifier = Modifier,
    compact: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val measuringOnly = remember { mutableStateOf(false) }
    SubcomposeLayout(modifier.fillMaxWidth()) { bounds ->
        val room = bounds.copy(minHeight = 0)
        val height = room.maxHeight
        val limit = if (room.hasBoundedHeight) height - minOf((height * .55f).toInt(), 168.dp.roundToPx()) else height
        val full = subcompose(false) {
            val scroll = if (compact == null && room.hasBoundedHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier
            // A measured but unplaced slot still contributes semantics to Compose.
            val visibility = if (measuringOnly.value) Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false } else Modifier
            Column(visibility.then(scroll), content = content)
        }.single().measure(room.copy(maxHeight = if (compact == null) limit else Constraints.Infinity))
        val fits = compact == null || full.height <= limit
        measuringOnly.value = !fits
        val controls = if (compact == null || fits) full else {
            // Keep the compact controls whole even if that leaves less than the preferred
            // body height. Scroll only when a single target must still fit below them.
            val remaining = height - minOf(height / 2, Linen.Size.target.dp.roundToPx())
            subcompose(true) {
                Column(Modifier.verticalScroll(rememberScrollState()), content = compact)
            }.single().measure(room.copy(maxHeight = remaining))
        }
        layout(controls.width, maxOf(bounds.minHeight, controls.height)) {
            controls.placeRelative(0, 0)
        }
    }
}

private fun Placeable.baseline(): Int = this[FirstBaseline].takeUnless { it == AlignmentLine.Unspecified } ?: (height / 2)

/**
 * Page scope and actions share a baseline. The toolbar centres under the actions when both fit.
 * On smaller screens, move controls together, then wrap the toolbar before compressing navigation.
 */
@Composable fun PageHeader(
    title: String, modifier: Modifier = Modifier, detail: String? = null,
    leading: (@Composable () -> Unit)? = null, scope: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null, utilities: (@Composable () -> Unit)? = null,
    navigation: (@Composable () -> Unit)? = null, toolbar: (@Composable () -> Unit)? = null,
    navigationItems: Int = 0,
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
        val target = Linen.Size.target.dp.roundToPx()
        val width = if (bounds.hasBoundedWidth) bounds.maxWidth else Linen.Layout.reading.dp.roundToPx()
        val slots = children.associateBy { it.layoutId }
        fun measure(part: Part, room: Int = width) =
            slots[part]?.measure(bounds.copy(minWidth = 0, minHeight = 0, maxWidth = room.coerceAtLeast(0)))
        val lead = measure(Part.Leading)
        val start = lead?.let { it.width + gap } ?: 0
        val utility = measure(Part.Utilities, width - start - target)
        val end = width - (utility?.let { it.width + gap } ?: 0)
        val action = measure(Part.Actions)
        val tools = measure(Part.Toolbar)
        val rail = maxOf(action?.width ?: 0, tools?.width ?: 0)
        val scopeRoom = width - (action?.let { it.width + gap } ?: 0)
        val minTrigger = target + 4 * Linen.Type.Label.size.sp.roundToPx()
        val group = measure(Part.Scope, if (scopeRoom >= minTrigger) scopeRoom else width)
        val groupSize = group?.let { it.width + gap } ?: 0
        val titleRoom = end - start - groupSize - if (rail > 0) rail + gap else 0
        val inline = titleRoom >= 7 * Linen.Type.Title.size.sp.roundToPx() &&
            (group == null || width >= Linen.Layout.compact.dp.roundToPx())
        val name = measure(Part.Title, if (inline) titleRoom else end - start)!!
        val headerHeight = maxOf(name.height, lead?.height ?: 0, utility?.height ?: 0)
        val wrapAction = group != null && action != null && group.width > scopeRoom
        val ascent = maxOf(group?.baseline() ?: 0, action?.baseline() ?: 0)
        val descent = maxOf(group?.let { it.height - it.baseline() } ?: 0, action?.let { it.height - it.baseline() } ?: 0)
        val controlHeight = if (wrapAction) group.height + rowGap + action.height else ascent + descent
        val topHeight = if (inline) maxOf(headerHeight, controlHeight) else headerHeight
        val controlTop = if (inline) (topHeight - controlHeight) / 2 else topHeight + rowGap
        val controlsBottom = if (inline || controlHeight == 0) topHeight else controlTop + controlHeight

        val controlEnd = if (inline) end else width
        val together = action != null && tools != null && groupSize + rail <= controlEnd
        val actionWidth = if (together) rail else action?.width ?: 0
        val toolbarWidth = if (together) rail else tools?.width ?: 0
        val toolEnd = if (together) controlEnd else width
        val available = if (tools == null) width else toolEnd - toolbarWidth - gap
        val wrapTools = tools != null && navigation != null && available < navigationItems * target
        val nav = measure(Part.Navigation, if (wrapTools) width else available)
        val navTop = if (nav == null && tools == null) controlsBottom else controlsBottom + rowGap
        val toolHeight = tools?.height ?: 0
        val navHeight = maxOf(nav?.height ?: 0, if (wrapTools) 0 else toolHeight)
        val height = navTop + navHeight + if (wrapTools) toolHeight else 0
        layout(width, height) {
            lead?.placeRelative(0, (topHeight - lead.height) / 2)
            name.placeRelative(start, (topHeight - name.height) / 2)
            utility?.placeRelative(width - utility.width, (topHeight - utility.height) / 2)
            group?.placeRelative(if (inline) end - group.width - (if (actionWidth > 0) actionWidth + gap else 0) else 0,
                controlTop + if (wrapAction) 0 else ascent - group.baseline())
            action?.placeRelative(controlEnd - (actionWidth + action.width) / 2,
                controlTop + if (wrapAction) controlHeight - action.height else ascent - action.baseline())
            nav?.placeRelative(0, navTop + (navHeight - nav.height) / 2)
            tools?.placeRelative(toolEnd - (toolbarWidth + tools.width) / 2,
                navTop + if (wrapTools) navHeight else (navHeight - toolHeight) / 2)
        }
    }
}
