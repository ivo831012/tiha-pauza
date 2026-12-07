package bg.tihapauza.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import bg.tihapauza.app.data.Phase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

val ANIMS = listOf("lungs" to ("Дробове" to "Дробовете се пълнят и изпразват"), "nose" to ("Нос и уста" to "Как влиза и излиза въздухът"), "sphere" to ("Сфера" to "Дишаща сфера с прогрес"), "flower" to ("Цвете" to "Венчелистчета, които се разтварят"), "shape" to ("Форма" to "Светлина обикаля фигура"),
    "wave" to ("Вълна" to "Мека вълна се надига и спада"), "blob" to ("Жива капка" to "Течна форма, която се издува"))

fun ease(x: Double) = if (x < .5) 2 * x * x else 1 - (-2 * x + 2).pow(2) / 2

/** Състоянието на дъха: b = 0 (празни дробове) … 1 (пълни); i/f = фаза и колко от нея е минало. */
class BreathState {
    var running by mutableStateOf(false)
    var phases by mutableStateOf<List<Phase>>(listOf(Phase("in", 4.0), Phase("hold", 4.0), Phase("out", 4.0), Phase("hold", 4.0)))
    var i by mutableStateOf(0)
    var start = 0L; var dur = 1.0; var b0 = .2; var b1 = .2
    fun set(target: Double, durSec: Double, idx: Int, now: Long = System.nanoTime()) { b0 = value(now).first; b1 = target; dur = durSec; start = now; i = idx; running = true }
    fun value(now: Long): Pair<Double, Double> {
        if (!running) return (.22 + .1 * sin(now / 1e9 * .55)) to 0.0
        val f = ((now - start) / 1e9 / dur).coerceIn(0.0, 1.0)
        return (b0 + (b1 - b0) * ease(f)) to f
    }
}

/** Пример за настройките: диша сама в ритъм 4-4-4-4. */
class DemoState : (Long) -> Triple<Double, Int, Double> {
    override fun invoke(now: Long): Triple<Double, Int, Double> {
        val c = (now / 1e9) % 16; val i = (c / 4).toInt(); val f = (c - i * 4) / 4
        val b = when (i) { 0 -> ease(f); 1 -> 1.0; 2 -> 1 - ease(f); else -> 0.0 }
        return Triple(b, i, f)
    }
}

@Composable
fun BreathCanvas(kind: String, state: BreathState?, modifier: Modifier = Modifier, demo: Boolean = false) {
    val p = LocalPal.current
    var now by remember { mutableLongStateOf(System.nanoTime()) }
    val demoFn = remember { DemoState() }
    LaunchedEffect(Unit) { while (true) withFrameNanos { now = it } }
    Canvas(modifier) {
        val t = now / 1e9
        val (b, i, f) = if (demo || state == null) demoFn(now) else { val (bv, fv) = state.value(Session.clock()); Triple(bv, state.i, fv) }
        val running = demo || state?.running == true
        val phases = state?.phases ?: listOf(Phase("in", 4.0), Phase("hold", 4.0), Phase("out", 4.0), Phase("hold", 4.0))
        val ph = when { demo || state == null -> listOf("in", "hold", "out", "hold").getOrElse(i) { "" }; state.running -> phases.getOrNull(i)?.kind ?: ""; else -> "" }
        when (kind) {
            "lungs" -> lungsArt(p, b.toFloat(), ph, t.toFloat())
            "nose" -> noseArt(p, ph, t.toFloat())
            "sphere" -> sphereMini(p, b)
            "shape" -> shape(p, b, i, f, phases.size, running)
            "wave" -> wave(p, b, t)
            "blob" -> blob(p, b, t)
            else -> flower(p, b, t)
        }
    }
}

private fun DrawScope.flower(p: Pal, b: Double, t: Double) {
    val u = size.minDimension / 480f; val c = center; val open = (.3 + .7 * b).toFloat()
    val rot = (t * .06 + b * .4) * 180 / PI
    val mode = if (p.dark) BlendMode.Plus else BlendMode.Multiply
    for (k in 0 until 8) {
        rotate((rot + k * 45).toFloat(), c) {
            val w = (30 + 22 * open) * u * 2; val h = (56 + 78 * open) * u * 2
            drawOval(p.accent.copy(alpha = .15f), Offset(c.x - w / 2, c.y - 78 * open * u - h / 2), Size(w, h), blendMode = mode)
        }
    }
    val r = (12 + 12 * b).toFloat() * u
    drawCircle(Brush.radialGradient(listOf(p.accent2.copy(alpha = .9f), p.accent.copy(alpha = 0f)), c, r * 3), r * 3, c)
    drawCircle(p.accent2, r, c)
}

private fun DrawScope.shape(p: Pal, b: Double, i: Int, f: Double, n: Int, running: Boolean) {
    val u = size.minDimension / 480f; val c = center; val R = 170 * u
    var px: Float; var py: Float
    if (n >= 3) {
        val pts = (0 until n).map { k -> val a = PI * .5 + PI / n + k * 2 * PI / n; Offset(c.x + (cos(a) * R).toFloat(), c.y + (sin(a) * R).toFloat()) }
        val outline = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; close() }
        drawPath(outline, p.muted.copy(alpha = .3f), style = Stroke(2.5f * u))
        val a = pts[i % n]; val e = pts[(i + 1) % n]
        px = a.x + (e.x - a.x) * f.toFloat(); py = a.y + (e.y - a.y) * f.toFloat()
        if (running) {
            if (i > 0) { val done = Path().apply { moveTo(pts[0].x, pts[0].y); for (k in 1..i) lineTo(pts[k % n].x, pts[k % n].y) }; drawPath(done, p.accent.copy(alpha = .35f), style = Stroke(3f * u, cap = StrokeCap.Round)) }
            drawLine(p.accent, a, Offset(px, py), 5f * u, StrokeCap.Round)
        } else { px = pts[0].x; py = pts[0].y }
    } else {
        drawCircle(p.muted.copy(alpha = .3f), R, c, style = Stroke(2.5f * u))
        val frac = if (i == 0) f else 1 + f
        val ang = PI / 2 + frac * PI
        px = c.x + (cos(ang) * R).toFloat(); py = c.y + (sin(ang) * R).toFloat()
        if (running) drawArc(p.accent, (90 + (if (i == 0) 0.0 else 180.0)).toFloat(), (f * 180).toFloat(), false, Offset(c.x - R, c.y - R), Size(2 * R, 2 * R), style = Stroke(5f * u, cap = StrokeCap.Round))
        else { px = c.x; py = c.y + R }
    }
    val o = Offset(px, py)
    drawCircle(Brush.radialGradient(listOf(p.accent2.copy(alpha = .9f), p.accent.copy(alpha = 0f)), o, 48 * u), 48 * u, o)
    drawCircle(p.accent2, 9 * u, o)
}

private fun DrawScope.wave(p: Pal, b: Double, t: Double) {
    val W = size.width; val H = size.height; val u = size.minDimension / 480f
    val base = H * .8f - H * .55f * b.toFloat()
    for (L in 2 downTo 0) {
        val path = Path().apply {
            moveTo(0f, H); var x = 0f
            while (x <= W) { lineTo(x, base + L * 24 * u + (sin(x / (70 * u) + t * (.6 + L * .25) + L) * (9 + L * 4) * u).toFloat()); x += 6 * u }
            lineTo(W, H); close()
        }
        drawPath(path, (if (L == 0) p.accent2 else p.accent).copy(alpha = if (L == 0) .32f else .18f))
    }
    val line = Path(); var x = 0f; var first = true
    while (x <= W) { val y = base + (sin(x / (70 * u) + t * .6) * 9 * u).toFloat(); if (first) { line.moveTo(x, y); first = false } else line.lineTo(x, y); x += 6 * u }
    drawPath(line, p.accent2, style = Stroke(2.5f * u))
}

private fun DrawScope.blob(p: Pal, b: Double, t: Double) {
    val u = size.minDimension / 480f; val c = center; val R = ((70 + 115 * b) * u).toFloat()
    fun ring(r: Float, k: Double) = Path().apply {
        for (i in 0..120) {
            val a = i / 120.0 * 2 * PI
            val d = 1 + .07 * sin(3 * a + t * .9 + k) + .05 * sin(5 * a - t * .7 + k * 2) + .03 * sin(7 * a + t * 1.3)
            val x = c.x + (cos(a) * r * d).toFloat(); val y = c.y + (sin(a) * r * d).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(ring(R * 1.25f, 1.0), p.accent.copy(alpha = .12f))
    drawPath(ring(R, 0.0), Brush.radialGradient(listOf(p.accent2, p.accent), Offset(c.x - R * .3f, c.y - R * .35f), max(R * 1.1f, 1f)))
}

private fun DrawScope.sphereMini(p: Pal, b: Double) {
    val c = center; val r = size.minDimension * .32f * (.84f + .16f * b.toFloat())
    drawCircle(p.ink.copy(alpha = .08f), size.minDimension * .44f, c, style = Stroke(2f))
    drawCircle(Brush.radialGradient(listOf(p.orbMid.copy(alpha = .3f), Color.Transparent), c, r * 1.7f), r * 1.7f, c)
    drawCircle(Brush.radialGradient(0f to p.orbHi, .55f to p.orbMid, 1f to p.orbLo, center = Offset(c.x - r * .18f, c.y - r * .25f), radius = r * 1.15f), r, c)
}
