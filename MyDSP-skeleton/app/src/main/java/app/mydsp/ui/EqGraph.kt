package app.mydsp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mydsp.eq.EqMath
import app.mydsp.eq.EqProfile
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.max

/** Frequency response of the filters, 20 Hz to 20 kHz. */
@Composable
fun EqGraph(profile: EqProfile, active: Boolean, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val zeroColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val points = remember(profile) { EqMath.curve(profile, 180) }
    val peak = points.maxOf { abs(it.second) }
    val range = max(6.0, ceil(peak / 3.0) * 3.0).coerceAtMost(30.0)
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true } }
    val strength = if (active) 1f else 0.35f

    Canvas(modifier = modifier) {
        val left = 34.dp.toPx()
        val right = 8.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = 20.dp.toPx()
        val plotW = size.width - left - right
        val plotH = size.height - top - bottom

        fun xOf(f: Double): Float = left + (((log10(f) - log10(20.0)) / 3.0).toFloat()) * plotW
        fun yOf(db: Double): Float = top + ((range - db.coerceIn(-range, range)) / (2.0 * range)).toFloat() * plotH

        paint.textSize = 10.sp.toPx()
        paint.color = labelColor.toArgb()

        for (k in -2..2) {
            val db = range * k / 2.0
            val y = yOf(db)
            drawLine(
                color = if (k == 0) zeroColor else gridColor,
                start = Offset(left, y),
                end = Offset(left + plotW, y),
                strokeWidth = 1.dp.toPx(),
            )
            val text = if (k == 0) "0" else String.format(Locale.US, "%+.0f", db)
            paint.textAlign = android.graphics.Paint.Align.RIGHT
            drawIntoCanvas { it.nativeCanvas.drawText(text, left - 6.dp.toPx(), y + 4.dp.toPx(), paint) }
        }

        val marks = listOf(100.0 to "100", 1000.0 to "1k", 10000.0 to "10k")
        for ((f, text) in marks) {
            val x = xOf(f)
            drawLine(
                color = gridColor,
                start = Offset(x, top),
                end = Offset(x, top + plotH),
                strokeWidth = 1.dp.toPx(),
            )
            paint.textAlign = android.graphics.Paint.Align.CENTER
            drawIntoCanvas { it.nativeCanvas.drawText(text, x, size.height - 4.dp.toPx(), paint) }
        }

        val line = Path()
        points.forEachIndexed { i, (f, db) ->
            if (i == 0) line.moveTo(xOf(f), yOf(db)) else line.lineTo(xOf(f), yOf(db))
        }
        val fillPath = Path().apply {
            addPath(line)
            lineTo(xOf(20000.0), yOf(0.0))
            lineTo(xOf(20.0), yOf(0.0))
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primary.copy(alpha = 0.26f * strength), primary.copy(alpha = 0.02f)),
                startY = top,
                endY = top + plotH,
            ),
        )
        drawPath(
            path = line,
            color = primary.copy(alpha = 0.22f * strength),
            style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = line,
            color = primary.copy(alpha = strength),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
