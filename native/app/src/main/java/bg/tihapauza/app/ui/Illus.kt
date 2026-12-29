package bg.tihapauza.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/* Илюстрациите са рисувани в кутия 100×100 и се мащабират до квадрат в средата. */

private val SKIN = Color(0xFFE2AC84); private val SKIN_D = Color(0xFFD59A72); private val HAIR = Color(0xFF3C2822); private val INK = Color(0xFF231D19)

/** Рисува `block` в кутия 100×100, вписана в средата. */
fun DrawScope.box100(block: DrawScope.() -> Unit) {
    val k = size.minDimension / 100f
    withTransform({ translate((size.width - 100 * k) / 2, (size.height - 100 * k) / 2); scale(k, k, Offset.Zero) }) { block() }
}

private fun DrawScope.line(col: Color, w: Float, vararg pts: Float, alpha: Float = 1f) {
    val p = Path(); var i = 0
    while (i < pts.size) { if (i == 0) p.moveTo(pts[0], pts[1]) else p.lineTo(pts[i], pts[i + 1]); i += 2 }
    drawPath(p, col, alpha = alpha, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
private fun DrawScope.dot(col: Color, x: Float, y: Float, r: Float, alpha: Float = 1f) = drawCircle(col, r, Offset(x, y), alpha = alpha)
private fun DrawScope.oval(col: Color, cx: Float, cy: Float, rx: Float, ry: Float) = drawOval(col, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))

private fun isIn(phase: String) = phase.startsWith("in")

/* ---------- дробове ---------- */

private fun lungPath() = Path().apply {
    moveTo(41f, 22f); cubicTo(33f, 22f, 24f, 34f, 20f, 50f); cubicTo(16f, 64f, 16f, 74f, 22f, 78f)
    cubicTo(28f, 81f, 38f, 79f, 45f, 76f); cubicTo(47f, 66f, 46f, 50f, 45f, 40f); cubicTo(45f, 30f, 44f, 23f, 41f, 22f); close()
}

/** Дробовете се пълнят като с течност (b = 0…1): нивото се вдига с вълничка, въздухът тече по трахеята. */
fun DrawScope.lungsArt(p: Pal, b: Float, phase: String, t: Float) = box100 {
    val lung = lungPath()
    val line = p.ink.copy(alpha = .55f)
    val level = 79f - 56f * b
    // спомагателни линии за нивата
    for (y in listOf(36f, 50f, 64f)) {
        var x = 14f; while (x < 86f) { drawLine(p.muted, Offset(x, y), Offset(x + 2.4f, y), .5f, alpha = .45f); x += 4.6f }
    }
    for (m in listOf(1f, -1f)) {
        withTransform({ if (m < 0) scale(-1f, 1f, Offset(50f, 50f)) }) {
            drawPath(lung, p.surface.copy(alpha = .55f))
            clipPath(lung) {
                val wave = Path().apply {
                    moveTo(10f, 100f); lineTo(10f, level)
                    var x = 10f; while (x <= 50f) { lineTo(x, level + sin((x / 9f + t * 5f * m).toDouble()).toFloat() * (1.2f + 1.4f * (1 - b))); x += 1f }
                    lineTo(50f, 100f); close()
                }
                drawPath(wave, Brush.verticalGradient(listOf(lerp(p.accent, Color.White, .35f), p.accent), startY = level, endY = 82f))
                drawLine(Color.White.copy(alpha = .6f), Offset(10f, level), Offset(50f, level), .8f)
            }
            drawPath(lung, line, style = Stroke(1.4f))
            val tree = Path().apply { moveTo(44f, 41f); quadraticTo(38f, 44f, 31f, 50f); moveTo(38f, 45f); lineTo(34f, 38f); moveTo(35f, 48f); lineTo(36f, 56f) }
            drawPath(tree, line, style = Stroke(1.1f, cap = StrokeCap.Round))
        }
    }
    // трахея с пръстенчета
    drawLine(line, Offset(48f, 4f), Offset(48f, 32f), 1.2f); drawLine(line, Offset(52f, 4f), Offset(52f, 32f), 1.2f)
    var y = 7f; while (y < 31f) { drawLine(line, Offset(48f, y), Offset(52f, y), .9f); y += 4f }
    drawPath(Path().apply { moveTo(48f, 32f); quadraticTo(47f, 37f, 43f, 40f); moveTo(52f, 32f); quadraticTo(53f, 37f, 57f, 40f) }, line, style = Stroke(1.2f, cap = StrokeCap.Round))
    if (phase != "hold" && phase.isNotEmpty()) for (j in 0 until 4) {
        var u = (t * .9f + j / 4f) % 1f; if (!isIn(phase)) u = 1 - u
        dot(p.accent, 50f, 2f + u * 30f, 1.3f, (.9f * sin(u * PI)).toFloat())
    }
}

/* ---------- нос и уста ---------- */

private val NOSE_PATH = floatArrayOf(104f, 52f, 86f, 56.5f, 76f, 52f, 66f, 56f, 62f, 66f, 60f, 82f, 58f, 104f)
private val MOUTH_PATH = floatArrayOf(104f, 64f, 83f, 64f, 70f, 64f, 63f, 70f, 60f, 82f, 58f, 104f)
private fun along(pts: FloatArray, u: Float): Offset {
    var total = 0f; val seg = FloatArray(pts.size / 2 - 1) { i -> hypot(pts[i * 2 + 2] - pts[i * 2], pts[i * 2 + 3] - pts[i * 2 + 1]).also { total += it } }
    var s = u * total
    for (i in seg.indices) { if (s <= seg[i]) { val f = s / seg[i]; return Offset(pts[i * 2] + (pts[i * 2 + 2] - pts[i * 2]) * f, pts[i * 2 + 1] + (pts[i * 2 + 3] - pts[i * 2 + 1]) * f) }; s -= seg[i] }
    return Offset(pts[pts.size - 2], pts[pts.size - 1])
}

/** Профил: вдишване през носа (сини точици), издишване през носа или устата (топли точици). */
fun DrawScope.noseArt(p: Pal, phase: String, t: Float) = box100 {
    val head = Path().apply {
        moveTo(36f, 104f); cubicTo(37f, 92f, 36f, 84f, 30f, 74f); cubicTo(20f, 60f, 20f, 30f, 36f, 18f)
        cubicTo(48f, 8f, 68f, 8f, 76f, 20f); cubicTo(80f, 27f, 80f, 33f, 79f, 38f)
        cubicTo(80f, 42f, 86f, 50f, 89f, 55f); cubicTo(90f, 57f, 88f, 58f, 84f, 58f)
        cubicTo(84f, 60f, 85f, 61f, 84f, 62f); lineTo(82f, 63.5f); cubicTo(84f, 64.5f, 85f, 66f, 83f, 68f)
        cubicTo(83f, 72f, 82f, 76f, 78f, 78f); cubicTo(72f, 80f, 66f, 80f, 62f, 84f); lineTo(60f, 104f); close()
    }
    drawPath(head, SKIN)
    val hair = Path().apply { moveTo(30f, 74f); cubicTo(16f, 56f, 20f, 28f, 36f, 18f); cubicTo(48f, 8f, 68f, 8f, 76f, 20f); cubicTo(70f, 16f, 58f, 16f, 50f, 22f); cubicTo(44f, 30f, 44f, 44f, 40f, 52f); cubicTo(38f, 60f, 34f, 68f, 30f, 74f); close() }
    drawPath(hair, HAIR)
    oval(SKIN_D, 48f, 46f, 4f, 6.5f)
    drawPath(Path().apply { moveTo(70f, 38f); quadraticTo(73f, 40.5f, 76f, 38.5f) }, INK, style = Stroke(1.2f, cap = StrokeCap.Round))
    val mouth = phase == "outm"
    line(Color.White, 3.2f, *NOSE_PATH.copyOfRange(2, NOSE_PATH.size), alpha = .5f)
    if (mouth) line(Color.White, 3.2f, *MOUTH_PATH.copyOfRange(2, 8), alpha = .5f)
    if (phase != "hold" && phase.isNotEmpty()) {
        val inn = isIn(phase); val col = if (inn) Color(0xFF78B4DC) else p.accent
        for (j in 0 until 7) {
            var u = (t * .55f + j / 7f) % 1f; if (!inn) u = 1 - u
            val q = along(if (mouth) MOUTH_PATH else NOSE_PATH, u); dot(col, q.x, q.y, 1.8f, sin(u * PI).toFloat())
        }
    }
}

/* ---------- медитиращ човек ---------- */

/** Седнал с кръстосани крака; гърдите се повдигат с дъха (b = 0…1). */
fun DrawScope.meditatorArt(b: Float, top: Color = Color(0xFFF2E7D5), pant: Color = Color(0xFF2F5049)) = box100 {
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .32f + .22f * b), Color.Transparent), Offset(50f, 52f), 48f), 48f, Offset(50f, 52f))
    oval(Color(0xFFC7684A), 50f, 89f, 32f, 6f)
    drawPath(Path().apply { moveTo(18f, 86f); cubicTo(14f, 75f, 30f, 70f, 50f, 72f); cubicTo(70f, 70f, 86f, 75f, 82f, 86f); cubicTo(68f, 91f, 32f, 91f, 18f, 86f); close() }, pant)
    drawPath(Path().apply { moveTo(32f, 84f); cubicTo(44f, 79.5f, 56f, 79.5f, 68f, 84f); cubicTo(56f, 86.5f, 44f, 86.5f, 32f, 84f); close() }, lerp(pant, Color.Black, .2f))
    rotate(-12f, Offset(36f, 84f)) { oval(SKIN, 36f, 84f, 5f, 2.4f) }; rotate(12f, Offset(64f, 84f)) { oval(SKIN, 64f, 84f, 5f, 2.4f) }
    val k = 1f + .03f * b
    scale(k, k, Offset(50f, 76f)) {
        val torso = Path().apply { moveTo(37f, 76f); cubicTo(36f, 66f, 39f, 58f, 38f, 48f); cubicTo(37f, 42f, 42f, 36f, 50f, 36f); cubicTo(58f, 36f, 63f, 42f, 62f, 48f); cubicTo(61f, 58f, 64f, 66f, 63f, 76f); close() }
        drawPath(torso, top)
        val sl = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(Path().apply { moveTo(40f, 43f); quadraticTo(33f, 52f, 33f, 62f) }, top, style = sl)
        drawPath(Path().apply { moveTo(60f, 43f); quadraticTo(67f, 52f, 67f, 62f) }, top, style = sl)
        line(SKIN, 5f, 33f, 62f, 26f, 78f); line(SKIN, 5f, 67f, 62f, 74f, 78f)
        dot(SKIN, 25.5f, 79.5f, 3f); dot(SKIN, 74.5f, 79.5f, 3f)
        drawRect(SKIN, Offset(47f, 29f), Size(6f, 8f))
        dot(SKIN, 50f, 24f, 9f)
        drawArc(HAIR, 183f, 174f, true, Offset(40.4f, 13.4f), Size(19.2f, 19.2f)); dot(HAIR, 50f, 12.5f, 4f)
        val st = Stroke(.9f, cap = StrokeCap.Round)
        drawPath(Path().apply { moveTo(45.5f, 25f); quadraticTo(47f, 26.4f, 48.5f, 25f); moveTo(51.5f, 25f); quadraticTo(53f, 26.4f, 54.5f, 25f); moveTo(48.5f, 29f); quadraticTo(50f, 30f, 51.5f, 29f) }, INK, style = st)
    }
}

/* ---------- лице за очите ---------- */

/**
 * Лице, което изпълнява упражненията: (dx, dy) е посоката на погледа (−1…1),
 * `cross` събира зениците към носа (близо), `palm` слага дланите върху очите.
 */
fun DrawScope.faceArt(dx: Float, dy: Float, closed: Boolean, smile: Boolean, palm: Boolean, cross: Float = 0f, pupil: Float = 1f) = box100 {
    oval(HAIR, 50f, 44f, 34f, 38f)
    drawPath(Path().apply { moveTo(50f, 90f); cubicTo(30f, 90f, 20f, 72f, 20f, 52f); cubicTo(20f, 32f, 32f, 18f, 50f, 18f); cubicTo(68f, 18f, 80f, 32f, 80f, 52f); cubicTo(80f, 72f, 70f, 90f, 50f, 90f); close() }, SKIN)
    drawPath(Path().apply { moveTo(18f, 46f); cubicTo(20f, 22f, 40f, 10f, 56f, 14f); cubicTo(70f, 18f, 80f, 28f, 82f, 46f); cubicTo(74f, 30f, 60f, 26f, 48f, 30f); cubicTo(36f, 32f, 26f, 38f, 18f, 46f); close() }, HAIR)
    oval(SKIN_D, 19f, 55f, 4f, 7f); oval(SKIN_D, 81f, 55f, 4f, 7f)
    val lift = if (smile) -.6f else 0f
    drawPath(Path().apply { moveTo(31f, 42f + lift); quadraticTo(37f, 39f + lift, 43f, 41f + lift); moveTo(57f, 41f + lift); quadraticTo(63f, 39f + lift, 69f, 42f + lift) }, HAIR, style = Stroke(2f, cap = StrokeCap.Round))
    for ((i, ex) in listOf(37f, 63f).withIndex()) {
        if (closed) { drawPath(Path().apply { moveTo(ex - 7, 52f); quadraticTo(ex, 56f, ex + 7, 52f) }, INK, style = Stroke(1.6f, cap = StrokeCap.Round)); continue }
        val eye = Path().apply { moveTo(ex - 8, 52f); quadraticTo(ex, 44f, ex + 8, 52f); quadraticTo(ex, 58f, ex - 8, 52f); close() }
        val px = ex + dx * 4.2f + (if (i == 0) 1 else -1) * cross * 3f; val py = 51.5f + dy * 3f
        clipPath(eye) {
            drawRect(Color.White, Offset(ex - 9, 43f), Size(18f, 16f))
            dot(Color(0xFF6A4A35), px, py, 3.8f); dot(INK, px, py, 1.8f * pupil); dot(Color.White, px + 1.2f, py - 1.2f, .9f)
        }
        drawPath(Path().apply { moveTo(ex - 8, 52f); quadraticTo(ex, 44f, ex + 8, 52f) }, INK, style = Stroke(1.3f, cap = StrokeCap.Round))
    }
    drawPath(Path().apply { moveTo(50f, 56f); quadraticTo(47f, 64f, 50f, 66f) }, Color(0xFFC58A63), style = Stroke(1.4f, cap = StrokeCap.Round))
    drawPath(Path().apply { if (smile) { moveTo(43f, 74f); quadraticTo(50f, 79f, 57f, 74f) } else { moveTo(45f, 75f); quadraticTo(50f, 76.5f, 55f, 75f) } }, Color(0xFFB25A48), style = Stroke(1.8f, cap = StrokeCap.Round))
    dot(Color(0xFFE0704F), 30f, 64f, 4.5f, .18f); dot(Color(0xFFE0704F), 70f, 64f, 4.5f, .18f)
    if (palm) for ((x, r) in listOf(36f to -14f, 64f to 14f)) rotate(r, Offset(x, 56f)) {
        val hand = Color(0xFFD8A07A)
        oval(hand, x, 58f, 13f, 10f)
        for (j in 0 until 4) { val fx = x - 7.5f + j * 5f; line(hand, 4.4f, fx, 54f, fx + (if (x < 50) 1f else -1f) * .5f, 38f + kotlin.math.abs(j - 1.5f) * 2.2f) }
        line(lerp(hand, Color.Black, .12f), .8f, x - 10f, 62f, x + 10f, 62f, alpha = .5f)
    }
}

/** Квадратът в средата, за подреждане на пръстени и надписи около илюстрациите. */
fun DrawScope.squareRect(): Rect { val s = size.minDimension; return Rect(Offset((size.width - s) / 2, (size.height - s) / 2), Size(s, s)) }
