package app.skindiary.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** values 為 0..1；0.5 那一圈（虛線）是基準，最外圈是 1 */
@Composable
fun RadarChart(labels: List<String>, values: List<Float>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    val textStyle = MaterialTheme.typography.bodySmall.copy(
        color = MaterialTheme.colorScheme.onSurface,
    )
    val count = labels.size

    Canvas(modifier.fillMaxWidth().aspectRatio(1f)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2 * 0.68f

        fun point(index: Int, fraction: Float): Offset {
            val angle = -PI / 2 + 2 * PI * index / count
            return Offset(
                center.x + (cos(angle) * radius * fraction).toFloat(),
                center.y + (sin(angle) * radius * fraction).toFloat(),
            )
        }

        fun polygon(fractions: List<Float>): Path = Path().apply {
            fractions.forEachIndexed { i, f ->
                val p = point(i, f)
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }

        drawPath(polygon(List(count) { 1f }), gridColor, style = Stroke(1.dp.toPx()))
        drawPath(
            polygon(List(count) { 0.5f }),
            gridColor,
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
            ),
        )
        repeat(count) { drawLine(gridColor, center, point(it, 1f), 1.dp.toPx()) }

        val shape = polygon(values)
        drawPath(shape, accent.copy(alpha = 0.25f), style = Fill)
        drawPath(shape, accent, style = Stroke(2.dp.toPx()))

        labels.forEachIndexed { i, label ->
            val layout = measurer.measure(label, textStyle)
            val p = point(i, 1.2f)
            drawText(layout, topLeft = Offset(p.x - layout.size.width / 2, p.y - layout.size.height / 2))
        }
    }
}
