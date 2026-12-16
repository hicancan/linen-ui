package dev.linen.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap

private val outlines = ConcurrentHashMap<String, Path>()
private val line = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Decorative 24-unit artwork. Its containing row or action supplies the accessible name. */
@Composable fun LineIcon(name: String, modifier: Modifier = Modifier, size: Dp = 18.dp, color: Color = Ink.muted) {
    val outline = outlines.computeIfAbsent(name) { id ->
        val data = requireNotNull(LinenIcons.paths[id]) { "Unknown Linen icon: $id" }
        PathParser().parsePathString(data).toPath()
    }
    Canvas(modifier.size(size)) {
        val side = this.size.minDimension
        translate((this.size.width - side) / 2f, (this.size.height - side) / 2f) {
            scale(side / 24f, pivot = Offset.Zero) { drawPath(outline, color, style = line) }
        }
    }
}
