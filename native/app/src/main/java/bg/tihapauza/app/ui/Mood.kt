package bg.tihapauza.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Stats
import bg.tihapauza.app.data.Store
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

/* ---------- настроение ---------- */

/** 4 настроения: 1 тревожно … 4 чудесно. Цветът идва от плочките на палитрата. */
object Mood {
    val names = listOf("Тревожно", "Уморено", "Спокойно", "Чудесно")
    fun name(m: Int) = names[(m - 1).coerceIn(0, 3)]
    fun color(p: Pal, m: Int) = when (m) { 1 -> p.tiles[4]; 2 -> p.tiles[2]; 3 -> p.tiles[1]; else -> p.tiles[3] }

    /** Записва настроение (where: "day" от Началото или "after" след практика). */
    fun log(m: Int, note: String = "", where: String = "day", what: String = "") {
        val a = Store.arr("tp.mood2")
        a.put(JSONObject().put("t", System.currentTimeMillis()).put("d", Store.today()).put("m", m).put("n", note.trim()).put("w", where).put("x", what))
        while (a.length() > 400) a.remove(0)
        Store.putArr("tp.mood2", a); Stats.bump()
    }
    /** Сменя настроението в последния запис (когато човек промени избора си). */
    fun relog(m: Int) { val a = Store.arr("tp.mood2"); if (a.length() == 0) return; a.optJSONObject(a.length() - 1)?.put("m", m); Store.putArr("tp.mood2", a); Stats.bump() }
    data class Entry(val t: Long, val d: String, val m: Int, val note: String, val where: String, val what: String)
    fun all(): List<Entry> { val a = Store.arr("tp.mood2"); return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
        .map { Entry(it.optLong("t"), it.optString("d"), it.optInt("m", 3), it.optString("n"), it.optString("w"), it.optString("x")) } }
    /** Последното настроение за деня (или null). */
    fun on(date: LocalDate): Int? = all().lastOrNull { it.d == date.toString() }?.m
    fun today(): Int? = all().lastOrNull { it.d == Store.today() && it.where == "day" }?.m
}

/** Препоръката в Началото: според настроението и часа. */
data class Rec(val title: String, val why: String, val tags: List<String>, val start: () -> Unit)

fun recommend(): Rec {
    val h = LocalTime.now().hour
    fun breath(id: String, min: String) = { Prefs.breathPat = id; Prefs.breathDur = min; BreathUi.autoStart = true; Nav.open("breathe") }
    fun med(id: String, min: String) = { Prefs.medType = id; Prefs.medDur = min; Nav.open("meditate") }
    return when (Mood.today()) {
        1 -> Rec("Физиологична въздишка", "Бързо сваля напрежението", listOf("2 мин", "Дишане"), breath("sigh", "2"))
        2 -> if (h in 5..17) Rec("Будно дишане", "Връща енергията без кафе", listOf("3 мин", "Дишане"), breath("wake", "3"))
             else Rec("Дишане 4-7-8", "Подготвя тялото за сън", listOf("5 мин", "Сън"), breath("478", "5"))
        else -> when (h) {
            in 5..10 -> Rec("Сутрешно събуждане", "Препоръчано за теб сега", listOf("3 мин", "Дишане"), breath("wake", "3"))
            in 11..16 -> Rec("Почивка за очите", "След работа пред екран", listOf("3½ мин", "Очи"), { Nav.open("eyes") })
            in 17..20 -> Rec("Сканиране на тялото", "Остави деня зад себе си", listOf("10 мин", "Медитация"), med("body", "10"))
            else -> Rec("Дишане 4-7-8", "Подготвя тялото за сън", listOf("5 мин", "Сън"), breath("478", "5"))
        }
    }
}

/* ---------- лица ---------- */

/** Малко лице: кръг с очи и уста според настроението. */
@Composable
fun Face(m: Int, size: Dp = 30.dp, color: Color = Mood.color(LocalPal.current, m), modifier: Modifier = Modifier) {
    val ink = LocalPal.current.tileInk
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 30f
        drawCircle(color, 14f * s, center)
        drawCircle(ink, 1.8f * s, Offset(10.5f * s, 12.5f * s)); drawCircle(ink, 1.8f * s, Offset(19.5f * s, 12.5f * s))
        val bend = when (m) { 1 -> -3.5f; 2 -> 0f; 3 -> 3.5f; else -> 5.5f }
        val y = if (m == 1) 21f else 19f
        val path = Path().apply { moveTo(10f * s, y * s); quadraticTo(15f * s, (y + bend) * s, 20f * s, y * s) }
        drawPath(path, ink, style = Stroke(1.9f * s, cap = StrokeCap.Round))
    }
}

/** Редица от 4 лица за избор; избраното е по-голямо и с рамка. */
@Composable
fun FaceRow(selected: Int?, size: Dp = 34.dp, gap: Dp = 6.dp, onPick: (Int) -> Unit) {
    val p = LocalPal.current
    Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
        (1..4).forEach { m ->
            val on = selected == m
            val sc by animateFloatAsState(if (on) 1.12f else if (selected != null) .9f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "face")
            Box(Modifier.scale(sc).press(CircleShape) { onPick(m) }, contentAlignment = Alignment.Center) {
                if (on) Canvas(Modifier.size(size + 6.dp)) { drawCircle(p.ink, this.size.minDimension / 2, style = Stroke(2.2.dp.toPx())) }
                Face(m, size)
            }
        }
    }
}

/** Голямото лице на екрана „Как се чувстваш“. Устата и веждите се движат плавно. */
@Composable
fun BigFace(m: Int, modifier: Modifier = Modifier) {
    val ink = LocalPal.current.tileInk
    val bend by animateFloatAsState(when (m) { 1 -> -9f; 2 -> 0f; 3 -> 9f; else -> 14f }, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "mouth")
    val brow by animateFloatAsState(when (m) { 1 -> 1f; 2 -> .4f; else -> 0f }, label = "brow")
    val lid by animateFloatAsState(if (m == 2) .45f else 0f, label = "lid")
    val lidC = Mood.color(LocalPal.current, 2)
    Canvas(modifier) {
        val s = minOf(size.width / 120f, size.height / 100f)
        translate((size.width - 120f * s) / 2, (size.height - 100f * s) / 2) {
            fun o(x: Float, y: Float) = Offset(x * s, y * s)
            // очи
            listOf(38f, 82f).forEach { cx ->
                drawOval(Color.White, o(cx - 15f, 25f), Size(30f * s, 38f * s))
                drawCircle(ink, 9f * s, o(cx + 3f, 48f)); drawCircle(Color.White, 3f * s, o(cx + 6f, 44f))
                if (lid > 0f) drawRect(lidC, o(cx - 16f, 24f), Size(32f * s, 38f * s * lid))
            }
            // бузи
            drawOval(Color.White.copy(alpha = .7f), o(11f, 69f), Size(22f * s, 10f * s)); drawOval(Color.White.copy(alpha = .7f), o(87f, 69f), Size(22f * s, 10f * s))
            // уста
            val mp = Path().apply { moveTo(48f * s, 82f * s); quadraticTo(60f * s, (82f + bend) * s, 72f * s, 82f * s) }
            drawPath(mp, ink, style = Stroke(3.2f * s, cap = StrokeCap.Round))
            // вежди / лъчи
            val st = Stroke(2.6f * s, cap = StrokeCap.Round)
            listOf(38f to 1f, 82f to -1f).forEach { (cx, dir) ->
                if (brow > .05f) drawLine(ink, o(cx - 13f, 16f + 5f * brow * dir), o(cx + 13f, 16f - 5f * brow * dir), st.width, StrokeCap.Round)
                else { drawLine(ink, o(cx - 8f, 17f), o(cx - 11f, 9f), st.width, StrokeCap.Round); drawLine(ink, o(cx, 15f), o(cx, 6f), st.width, StrokeCap.Round); drawLine(ink, o(cx + 8f, 17f), o(cx + 11f, 9f), st.width, StrokeCap.Round) }
            }
        }
    }
}

/* ---------- илюстрации за плочките ---------- */

private val paths = HashMap<String, Path>()
private fun DrawScope.svg(d: String, c: Color, stroke: Float = 0f) {
    val path = paths.getOrPut(d) { PathParser().parsePathString(d).toPath() }
    if (stroke > 0f) drawPath(path, c, style = Stroke(stroke, cap = StrokeCap.Round)) else drawPath(path, c)
}

/** Илюстрация в долния десен ъгъл на плочка (рисувана в поле 80×80). */
@Composable
fun Illus(kind: String, accent: Color, modifier: Modifier = Modifier) {
    val ink = Color(0xFF231D19); val w = Color.White
    Canvas(modifier) {
        val k = size.minDimension / 80f
        scale(k, k, pivot = Offset.Zero) {
            when (kind) {
                "lungs" -> {
                    svg("M36 30c-10-6-22 4-24 22-1 12 6 18 14 14 8-3 10-14 10-36z", w.copy(alpha = .8f))
                    svg("M44 30c10-6 22 4 24 22 1 12-6 18-14 14-8-3-10-14-10-36z", w.copy(alpha = .8f))
                    svg("M38 10v24M42 10v24", ink, 3f)
                    svg("M36 34l-10 10M44 34l10 10M30 40l-4 12M50 40l4 12", accent, 2f)
                }
                "sit" -> {
                    drawCircle(w, 9f, Offset(44f, 22f))
                    svg("M44 32c-10 0-14 10-14 22h28c0-12-4-22-14-22z", w)
                    drawOval(ink.copy(alpha = .85f), Offset(18f, 49f), Size(52f, 18f))
                    drawCircle(w.copy(alpha = .6f), 4f, Offset(20f, 18f)); drawCircle(w.copy(alpha = .6f), 3f, Offset(66f, 14f))
                }
                "moon" -> {
                    svg("M54 14a26 26 0 1 0 14 38A22 22 0 0 1 54 14z", ink)
                    drawCircle(w, 2.5f, Offset(24f, 20f)); drawCircle(w, 1.6f, Offset(36f, 10f)); drawCircle(w, 1.6f, Offset(16f, 34f))
                }
                "eye" -> {
                    svg("M8 44s14-22 34-22 34 22 34 22-14 22-34 22S8 44 8 44z", w)
                    drawCircle(ink, 11f, Offset(42f, 44f)); drawCircle(w, 3.5f, Offset(46f, 40f))
                    svg("M20 20l-4-7M42 15V7M64 20l4-7", ink, 2.5f)
                }
                "brain" -> {
                    svg("M40 16c-6-6-18-2-18 8-8 2-10 14-4 20-4 8 2 18 12 16 4 6 10 6 10 0z", w)
                    svg("M40 16c6-6 18-2 18 8 8 2 10 14 4 20 4 8-2 18-12 16-4 6-10 6-10 0z", w.copy(alpha = .75f))
                    svg("M40 16v44M30 30q6 2 4 8M50 30q-6 2-4 8", ink, 2f)
                }
            }
        }
    }
}

/* ---------- мисъл за деня ---------- */

val QUOTES = listOf(
    "Не е нужно да спреш света. Достатъчно е да спреш за минута.",
    "Дъхът винаги е тук. Върни се при него, когато се изгубиш.",
    "Бавното не е мързел. Бавното е внимание.",
    "Не можеш да спреш вълните, но можеш да се научиш да плуваш.",
    "Мислите са облаци. Ти си небето.",
    "Една спокойна минута е по-ценна от час тревога.",
    "Почивката е част от работата, не награда след нея.",
    "Където е вниманието ти, там е и животът ти.",
    "Издишай. Това, което не можеш да промениш, може да почака.",
    "Малките паузи се натрупват в голямо спокойствие.",
    "Бъди мил към себе си. Правиш най-доброто, което можеш днес.",
    "Тишината не е празнота. В нея има място за теб.",
    "Не всичко трябва да се реши днес.",
    "Тялото помни всяка грижа, която му даваш.",
)
fun quoteOfDay(): String = QUOTES[LocalDate.now().dayOfYear % QUOTES.size]
