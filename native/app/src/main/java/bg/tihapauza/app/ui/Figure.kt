package bg.tihapauza.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Pose
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Цветове на илюстрацията: кръг, постелка, облекло, кожа, коса. */
data class FigColors(val bg: Color, val mat: Color, val top: Color, val pant: Color, val skin: Color = Color(0xFFE2AC84), val hair: Color = Color(0xFF3C2822))

val FIG_COLORS = listOf(
    FigColors(Color(0xFF8FB3A6), Color(0xFF6F978A), Color(0xFFF2E7D5), Color(0xFF2F5049)),   // градински зелено
    FigColors(Color(0xFF8E6A80), Color(0xFF725266), Color(0xFF2C6860), Color(0xFF22504A)),   // слива
    FigColors(Color(0xFFE2B85C), Color(0xFFC79C45), Color(0xFF2C6860), Color(0xFF2B3A5E)),   // охра
    FigColors(Color(0xFF5D628F), Color(0xFF474B75), Color(0xFFE9A47E), Color(0xFF2A2C47)),   // индиго
    FigColors(Color(0xFFD88A68), Color(0xFFBC704F), Color(0xFF2C5A54), Color(0xFF2B3A40)),   // теракота
)

private const val L_T = 25f; private const val L_N = 4f; private const val R_H = 7f
private const val L_UA = 12.5f; private const val L_FA = 11.5f; private const val L_TH = 17f; private const val L_SH = 16f; private const val L_FT = 6f

private fun dir(a: Float, l: Float): Offset { val r = Math.toRadians(a.toDouble()); return Offset((cos(r) * l).toFloat(), (sin(r) * l).toFloat()) }
private fun Color.shade(k: Float) = Color(red * k, green * k, blue * k, alpha)

/** Смесва две пози; ъглите вървят по по-късия път. */
fun mixPose(a: Pose, b: Pose, f: Float): FloatArray = FloatArray(a.v.size) { i ->
    val x = a.v[i]; val y = b.v[i]
    if (i in 2..13) { var d = (y - x) % 360f; if (d > 180f) d -= 360f; if (d < -180f) d += 360f; x + d * f } else x + (y - x) * f
}

/**
 * Анимирана илюстрация: фигурата преминава плавно между позите `a` и `b` (ако има втора),
 * задържа се във всяка. Рисувана е в кутия 100×100 и се мащабира.
 */
@Composable
fun PoseArt(poses: List<String>, colors: FigColors, modifier: Modifier = Modifier, cycle: Float = 6f, animate: Boolean = true) {
    val a = Content.poses[poses.firstOrNull() ?: "stand"] ?: return
    val b = poses.getOrNull(1)?.let { Content.poses[it] }
    val tr = rememberInfiniteTransition(label = "pose")
    val u by tr.animateFloat(0f, 1f, infiniteRepeatable(tween((cycle * 1000).toInt(), easing = LinearEasing), RepeatMode.Restart), label = "u")
    // 0–35 % към B, 35–60 % задържане, 60–90 % обратно, 90–100 % задържане
    val f = if (b == null || !animate) (if (b != null && !animate) 1f else 0f) else when {
        u < .35f -> ease((u / .35f).toDouble()).toFloat()
        u < .6f -> 1f
        u < .9f -> 1f - ease(((u - .6f) / .3f).toDouble()).toFloat()
        else -> 0f
    }
    Canvas(modifier) { drawFigure(if (b == null) a.v else mixPose(a, b, f), a.front, a.props + (b?.props ?: emptySet()), colors) }
}

fun DrawScope.drawFigure(v: FloatArray, front: Boolean, props: Set<String>, c: FigColors, circle: Boolean = true) {
    val k = size.minDimension / 100f
    val ox = (size.width - 100 * k) / 2; val oy = (size.height - 100 * k) / 2
    translate(ox, oy) {
        fun z(o: Offset) = Offset(o.x * k, o.y * k)
        val clip = Path().apply { if (circle) addOval(Rect(2 * k, 2 * k, 98 * k, 98 * k)) else addRect(Rect(0f, 0f, 100 * k, 100 * k)) }
        clipPath(clip) {
            drawRect(c.bg, Offset.Zero, Size(100 * k, 100 * k))
            if ("wall" in props) drawRect(c.bg.shade(.86f), Offset(72 * k, 0f), Size(28 * k, 88 * k))
            drawRect(c.mat, Offset(0f, 88 * k), Size(100 * k, 12 * k))
        }
        fun circ(o: Offset, r: Float, col: Color) = drawCircle(col, r * k, z(o))
        fun cap(a: Offset, b: Offset, w: Float, col: Color, w2: Float = w) {
            val ang = atan2(b.y - a.y, b.x - a.x) + (Math.PI / 2).toFloat()
            val nx = cos(ang); val ny = sin(ang)
            val p = Path().apply {
                moveTo((a.x + nx * w / 2) * k, (a.y + ny * w / 2) * k); lineTo((b.x + nx * w2 / 2) * k, (b.y + ny * w2 / 2) * k)
                lineTo((b.x - nx * w2 / 2) * k, (b.y - ny * w2 / 2) * k); lineTo((a.x - nx * w / 2) * k, (a.y - ny * w / 2) * k); close()
            }
            drawPath(p, col); circ(a, w / 2, col); circ(b, w2 / 2, col)
        }
        val x = v[0]; val y = v[1]; val t = v[2]; val n = v[3]
        val hip = Offset(x, y); val sh = hip + dir(t, L_T + v[15])
        val sw = (if (front) 7.5f else 0f) * v[16]; val hw = if (front) 4.2f else 0f
        val s = arrayOf(sh + dir(t + 90, -sw), sh + dir(t + 90, sw)); val h = arrayOf(hip + dir(t + 90, -hw), hip + dir(t + 90, hw))
        val e = Array(2) { i -> s[i] + dir(v[4 + i * 2], L_UA) }; val w = Array(2) { i -> e[i] + dir(v[5 + i * 2], L_FA) }
        val kn = Array(2) { i -> h[i] + dir(v[8 + i * 2], L_TH * v[17 + i]) }; val an = Array(2) { i -> kn[i] + dir(v[9 + i * 2], L_SH) }
        val toe = Array(2) { i -> an[i] + dir(v[12 + i], L_FT) }
        // стол
        val wood = Color(0xFFBE9654); val wood2 = Color(0xFFA07C40)
        if ("chair" in props) { val cx = x - 3; val cy = y + 5.5f
            cap(Offset(cx - 7, cy), Offset(cx + 13, cy), 3f, wood); cap(Offset(cx - 7, cy), Offset(cx - 9, cy - 27), 3f, wood)
            cap(Offset(cx - 5, cy), Offset(cx - 7, 88f), 2.2f, wood2); cap(Offset(cx + 11, cy), Offset(cx + 13, 88f), 2.2f, wood2) }
        if ("chairf" in props) { val cy = y + 3
            cap(Offset(36f, cy - 30), Offset(64f, cy - 30), 3f, wood2); cap(Offset(37f, cy - 30), Offset(37f, cy), 2.6f, wood2); cap(Offset(63f, cy - 30), Offset(63f, cy), 2.6f, wood2)
            cap(Offset(34f, cy + 1), Offset(66f, cy + 1), 4f, wood); cap(Offset(36f, cy + 2), Offset(36f, 88f), 2.4f, wood2); cap(Offset(64f, cy + 2), Offset(64f, 88f), 2.4f, wood2) }
        fun leg(i: Int, d: Float) {
            cap(h[i], kn[i], 9f, c.pant.shade(d), 8f); cap(kn[i], an[i], 7.6f, c.pant.shade(d), 5.6f); cap(an[i], toe[i], 3.6f, c.skin.shade(d), 2.8f)
        }
        fun arm(i: Int, d: Float) {
            cap(s[i], e[i], 5.6f, c.top.shade(d), 4.6f); cap(e[i], w[i], 4.2f, c.skin.shade(d), 3.4f); circ(w[i], 2.3f, c.skin.shade(d))
        }
        if (!front) { arm(1, .78f); leg(1, .78f); leg(0, 1f) } else { leg(0, 1f); leg(1, 1f) }
        // тяло: извита лента с талия
        val mid = Offset((hip.x + sh.x) / 2, (hip.y + sh.y) / 2) + dir(t + 90, v[14])
        val ws = if (front) floatArrayOf(0f, 16f, .4f, 13.5f, .78f, 17f, 1f, 18f) else floatArrayOf(0f, 12.5f, .35f, 10.6f, .72f, 13f, 1f, 11.5f)
        fun wf(u: Float): Float { var i = 0; while (i < 4 && u > ws[i + 2]) i += 2; val u0 = ws[i]; val u1 = ws[i + 2]; val q = ((u - u0) / (u1 - u0)).coerceIn(0f, 1f); return ws[i + 1] + (ws[i + 3] - ws[i + 1]) * (q * q * (3 - 2 * q)) }
        val left = ArrayList<Offset>(); val right = ArrayList<Offset>()
        for (j in 0..20) {
            val u = j / 20f
            val q = Offset((1 - u) * (1 - u) * hip.x + 2 * u * (1 - u) * mid.x + u * u * sh.x, (1 - u) * (1 - u) * hip.y + 2 * u * (1 - u) * mid.y + u * u * sh.y)
            val dx = 2 * (1 - u) * (mid.x - hip.x) + 2 * u * (sh.x - mid.x); val dy = 2 * (1 - u) * (mid.y - hip.y) + 2 * u * (sh.y - mid.y)
            val nn = hypot(dx, dy).coerceAtLeast(.001f); val half = wf(u) / 2
            left += Offset(q.x - dy / nn * half, q.y + dx / nn * half); right += Offset(q.x + dy / nn * half, q.y - dx / nn * half)
        }
        drawPath(Path().apply { left.forEachIndexed { j, o -> if (j == 0) moveTo(o.x * k, o.y * k) else lineTo(o.x * k, o.y * k) }; right.asReversed().forEach { lineTo(it.x * k, it.y * k) }; close() }, c.top)
        circ(sh, wf(1f) / 2, c.top); circ(hip, wf(0f) / 2, if (front) c.pant else c.top)
        if (front) cap(h[0], h[1], 9f, c.pant)
        // врат и глава
        val neck = sh + dir(n, L_N); val head = neck + dir(n, R_H)
        cap(sh, neck, 4.4f, c.skin); circ(head, R_H, c.skin)
        val tl = Offset((head.x - R_H - .5f) * k, (head.y - R_H - .5f) * k); val sz = Size((2 * R_H + 1) * k, (2 * R_H + 1) * k)
        if (!front) {
            drawArc(c.hair, n - 150, 175f, true, tl, sz)
            circ(head + dir(n - 55, 7.4f), 3.5f, c.hair)
            circ(head + dir(n - 95, 1.2f), 1.4f, c.skin.shade(.86f))
            arm(0, 1f)
        } else {
            drawArc(c.hair, n - 100, 200f, false, tl, sz)
            circ(head + dir(n, 7.6f), 3.4f, c.hair)
            arm(0, 1f); arm(1, 1f)
        }
    }
}

/** Цвят на илюстрацията според темата (за тъмна тема кръгът е по-приглушен). */
fun figColors(i: Int, dark: Boolean): FigColors {
    val c = FIG_COLORS[i.mod(FIG_COLORS.size)]
    return if (!dark) c else c.copy(bg = lerp(c.bg, Color(0xFF1E1A17), .35f), mat = lerp(c.mat, Color(0xFF1E1A17), .35f))
}
