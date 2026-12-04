package bg.tihapauza.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** Ядрото на сферата: радиален градиент #9CC2B5 → #729F92 → #5E8B7E с меко сияние. */
private fun DrawScope.core(p: Pal, c: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(p.orbMid.copy(alpha = .30f), p.orbMid.copy(alpha = .12f), Color.Transparent), c, r * 1.8f), r * 1.8f, c)
    drawCircle(Brush.radialGradient(0f to p.orbHi, .55f to p.orbMid, 1f to p.orbLo, center = Offset(c.x - r * .18f, c.y - r * .25f), radius = r * 1.15f), r, c)
}

/**
 * Сферата от началния екран (236 висока: пръстени 232 и 196, ядро 160).
 * `b` = 0…1 – колко е „вдишала“; ядрото и пръстените се разширяват с дъха.
 */
@Composable
fun HomeSphere(label: String, b: Float, modifier: Modifier) {
    val p = LocalPal.current
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.height / 236f; val c = center; val k = .86f + .14f * b
            drawCircle(p.ink.copy(alpha = .08f), 116 * u * (.97f + .03f * b), c, style = Stroke(1.dp.toPx()))
            drawCircle(p.accent.copy(alpha = .05f), 98 * u * (.95f + .05f * b), c)
            drawCircle(p.ink.copy(alpha = .10f), 98 * u * (.95f + .05f * b), c, style = Stroke(1.dp.toPx()))
            core(p, c, 80 * u * k)
        }
        Italic(label, 20.sp)
    }
}

/**
 * Сферата с прогрес от екрана за дишане (320 висока): пътека 300, дъга в пясък,
 * бял маркер в края ѝ, пръстен 250 и ядро 200 с броя секунди.
 */
@Composable
fun BreathSphere(b: Float, progress: Float, number: String, unit: String, modifier: Modifier) {
    val p = LocalPal.current
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.height / 320f; val c = center
            val R = 150 * u; val sw = 6 * u
            drawCircle(p.accent.copy(alpha = .14f), R - sw / 2, c, style = Stroke(sw))
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 0f) drawArc(p.warm, -90f, sweep, false, Offset(c.x - R + sw / 2, c.y - R + sw / 2), Size(2 * R - sw, 2 * R - sw), style = Stroke(sw, cap = StrokeCap.Round))
            val a = Math.toRadians((-90.0 + sweep))
            val m = Offset(c.x + ((R - sw / 2) * cos(a)).toFloat(), c.y + ((R - sw / 2) * sin(a)).toFloat())
            drawCircle(p.ink.copy(alpha = .12f), 9 * u, Offset(m.x, m.y + 2 * u))
            drawCircle(Color.White, 7 * u, m)
            val k = .84f + .16f * b
            drawCircle(p.accent.copy(alpha = .08f), 125 * u * (.94f + .06f * b), c)
            drawCircle(p.accent.copy(alpha = .22f), 125 * u * (.94f + .06f * b), c, style = Stroke(1.dp.toPx()))
            core(p, c, 100 * u * k)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(number, color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraLight, fontSize = 76.sp, lineHeight = 80.sp, style = numStyle)
            if (unit.isNotEmpty()) Text(unit, color = Color.White, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
    }
}

/** Плавен цикъл на дишане за началния екран: 4 вдишване, 2 задържане, 6 издишване. */
@Composable
fun idleBreath(): Pair<Float, String> {
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { val t0 = System.nanoTime(); while (true) withFrameNanos { now = it - t0 } }
    val t = (now / 1e9) % 12.0
    return when {
        t < 4 -> ease(t / 4).toFloat() to "вдишай"
        t < 6 -> 1f to "задръж"
        else -> (1 - ease((t - 6) / 6)).toFloat() to "издишай"
    }
}
