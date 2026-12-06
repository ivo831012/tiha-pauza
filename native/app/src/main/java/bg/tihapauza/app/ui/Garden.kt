package bg.tihapauza.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Garden
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Stats
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/* ---------- цветове ---------- */

private val LEAF = Color(0xFF6DB48D)
private val LEAF_DARK = Color(0xFF4E9A72)
private val TRUNK = Color(0xFF9A6B4F)
private val DRY = Color(0xFFBFAE8E)
private val SOIL = Color(0xFF6E4B3A)
private val POT = Color(0xFFE2704F)
private val POT_DARK = Color(0xFFC4553A)
private val INK = Color(0xFF231D19)

/** Цветът на листенцата на дневното цвете: Дъх, Очи и тяло, Ум. */
@Composable
fun petalColors(): List<Color> { val p = LocalPal.current; return listOf(p.tiles[0], p.tiles[4], p.tiles[2]) }

fun moodLine(m: Int): String = when (m) {
    0 -> "Цъфнала е и е щастлива!"
    1 -> "Пие вода и расте."
    2 -> "Жадна е. Едно упражнение и пак е свежа."
    3 -> "Поувехнала е, но те чака. Не се е отказала от теб."
    else -> "Посади я с първото си упражнение."
}

/* ---------- растението ---------- */

/** Саксийка с личице; `stage` е нивото (0..11), `mood` – виж Garden.mood(). */
@Composable
fun Plant(stage: Int, mood: Int, modifier: Modifier = Modifier, petals: List<Color> = petalColors()) {
    val sway = rememberInfiniteTransition(label = "sway")
    val a by sway.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "a")
    Canvas(modifier) {
        val w = size.width; val h = size.height; val u = w / 100f
        val wilt = when (mood) { 3 -> .75f; 2 -> .3f; else -> 0f }
        val leaf = lerp(LEAF, DRY, wilt); val leafD = lerp(LEAF_DARK, DRY, wilt)
        val potTop = h * .66f; val cx = w / 2
        // земята и растението (над саксията), леко поклащане и навеждане при жажда
        rotate(a * (1 - wilt) + wilt * 9f, Offset(cx, potTop)) {
            drawPlant(stage, cx, potTop, u, leaf, leafD, petals, wilt)
        }
        // саксия
        val pot = Path().apply {
            moveTo(cx - 30 * u, potTop); lineTo(cx + 30 * u, potTop)
            lineTo(cx + 23 * u, h * .97f); quadraticTo(cx, h * .995f, cx - 23 * u, h * .97f); close()
        }
        drawPath(pot, POT)
        drawRoundRect(POT_DARK, Offset(cx - 33 * u, potTop - 4 * u), Size(66 * u, 9 * u), CornerRadius(4.5f * u))
        drawOval(SOIL, Offset(cx - 29 * u, potTop - 2.5f * u), Size(58 * u, 4 * u))
        // личице
        val ey = potTop + 13 * u; val ex = 8.5f * u
        val stroke = Stroke(2.6f * u, cap = StrokeCap.Round)
        when (mood) {
            0 -> { // щастливи затворени очи ^ ^
                for (s in listOf(-1, 1)) drawArc(INK, 200f, 140f, false, Offset(cx + s * ex - 4 * u, ey - 2 * u), Size(8 * u, 7 * u), style = stroke)
            }
            3 -> for (s in listOf(-1, 1)) drawLine(INK, Offset(cx + s * ex - 3.5f * u, ey + 1 * u), Offset(cx + s * ex + 3.5f * u, ey + 1 * u), 2.6f * u, StrokeCap.Round)
            else -> for (s in listOf(-1, 1)) drawCircle(INK, 2.6f * u, Offset(cx + s * ex, ey))
        }
        val my = ey + 8 * u
        when (mood) {
            0, -1 -> drawArc(INK, 20f, 140f, false, Offset(cx - 7 * u, my - 6 * u), Size(14 * u, 10 * u), style = stroke)
            1 -> drawArc(INK, 30f, 120f, false, Offset(cx - 5 * u, my - 4 * u), Size(10 * u, 6 * u), style = stroke)
            2 -> drawLine(INK, Offset(cx - 4 * u, my), Offset(cx + 4 * u, my), 2.6f * u, StrokeCap.Round)
            else -> drawArc(INK, 210f, 120f, false, Offset(cx - 5 * u, my), Size(10 * u, 7 * u), style = stroke)
        }
        if (mood == 0 || mood == 1) for (s in listOf(-1, 1)) drawCircle(Color(0xFFF6A6A0).copy(alpha = .8f), 3.4f * u, Offset(cx + s * 15 * u, ey + 5 * u))
        if (mood == 2 || mood == 3) { // капчица – иска вода
            val dx = cx + 27 * u; val dy = potTop - 26 * u
            val drop = Path().apply { moveTo(dx, dy - 6 * u); quadraticTo(dx + 5 * u, dy + 1 * u, dx, dy + 4 * u); quadraticTo(dx - 5 * u, dy + 1 * u, dx, dy - 6 * u); close() }
            drawPath(drop, Color(0xFF9CC8EF))
        }
    }
}

private fun DrawScope.leafAt(x: Float, y: Float, len: Float, angle: Float, c: Color) {
    rotate(angle, Offset(x, y)) {
        val p = Path().apply { moveTo(x, y); quadraticTo(x + len * .5f, y - len * .42f, x + len, y); quadraticTo(x + len * .5f, y + len * .42f, x, y); close() }
        drawPath(p, c)
    }
}

private fun DrawScope.flower(x: Float, y: Float, r: Float, colors: List<Color>, open: Float = 1f) {
    for (i in 0 until 5) {
        val ang = Math.toRadians(i * 72.0 - 90).toFloat()
        drawCircle(colors[i % colors.size], r * .55f, Offset(x + cos(ang) * r * .62f * open, y + sin(ang) * r * .62f * open))
    }
    drawCircle(Color(0xFFF4C75A), r * .4f, Offset(x, y))
}

private fun DrawScope.crown(cx: Float, cy: Float, r: Float, c: Color, d: Color) {
    drawCircle(d, r * .78f, Offset(cx - r * .55f, cy + r * .2f))
    drawCircle(d, r * .78f, Offset(cx + r * .55f, cy + r * .2f))
    drawCircle(c, r, Offset(cx, cy - r * .15f))
    drawCircle(c, r * .7f, Offset(cx - r * .62f, cy - r * .05f))
    drawCircle(c, r * .7f, Offset(cx + r * .62f, cy - r * .05f))
}

private fun DrawScope.drawPlant(stage: Int, cx: Float, top: Float, u: Float, leaf: Color, leafD: Color, petals: List<Color>, wilt: Float) {
    val stem = Stroke(3.2f * u, cap = StrokeCap.Round)
    fun stemTo(hgt: Float) = drawLine(leafD, Offset(cx, top), Offset(cx, top - hgt), 3.2f * u, StrokeCap.Round)
    val droop = wilt * 35f
    when (stage) {
        0 -> { // семенце
            drawOval(Color(0xFFC9862B), Offset(cx - 4 * u, top - 6 * u), Size(8 * u, 5.5f * u))
            drawLine(leaf, Offset(cx, top - 5 * u), Offset(cx + 1 * u, top - 10 * u), 2.2f * u, StrokeCap.Round)
        }
        1 -> { stemTo(14 * u); leafAt(cx, top - 13 * u, 9 * u, -30f + droop, leaf); leafAt(cx, top - 13 * u, 9 * u, 210f - droop, leaf) }
        2 -> { stemTo(26 * u); leafAt(cx, top - 14 * u, 12 * u, -25f + droop, leaf); leafAt(cx, top - 24 * u, 11 * u, 205f - droop, leaf) }
        3 -> {
            stemTo(34 * u)
            listOf(10f to -20f, 18f to 200f, 26f to -28f, 33f to 208f).forEach { (y, ang) -> leafAt(cx, top - y * u, 13 * u, ang + (if (ang > 90) -droop else droop), leaf) }
        }
        4, 5 -> {
            stemTo(40 * u)
            listOf(12f to -22f, 20f to 202f, 28f to -26f).forEach { (y, ang) -> leafAt(cx, top - y * u, 14 * u, ang + (if (ang > 90) -droop else droop), leaf) }
            if (stage == 4) { // пъпка
                val bud = Path().apply { moveTo(cx, top - 54 * u); quadraticTo(cx + 7 * u, top - 46 * u, cx, top - 40 * u); quadraticTo(cx - 7 * u, top - 46 * u, cx, top - 54 * u); close() }
                drawPath(bud, petals[0])
                leafAt(cx, top - 41 * u, 6 * u, -60f, leafD); leafAt(cx, top - 41 * u, 6 * u, 240f, leafD)
            } else flower(cx, top - 46 * u, 11 * u, petals, 1f - wilt * .3f)
        }
        6 -> { // храст
            crown(cx, top - 18 * u, 17 * u, leaf, leafD)
            if (wilt < .5f) listOf(-14f to -22f, 10f to -30f, 2f to -12f, 18f to -14f).forEachIndexed { i, (x, y) -> flower(cx + x * u, top + y * u, 4.5f * u, listOf(petals[i % 3])) }
        }
        else -> {
            val trees = if (stage >= 11) listOf(-24f to .62f, 24f to .62f, 0f to 1f) else listOf(0f to 1f)
            for ((dx, sc) in trees) {
                val tx = cx + dx * u; val big = if (stage >= 8) 1f else .75f
                val th = (30 + (stage - 7) * 4).coerceAtMost(44) * u * sc * big
                drawLine(TRUNK, Offset(tx, top), Offset(tx, top - th), (3.5f + (stage - 7)) * u * sc, StrokeCap.Round)
                val r = (15 + (stage - 7) * 2.5f).coerceAtMost(25f) * u * sc * big
                crown(tx, top - th - r * .45f, r, leaf, leafD)
                if (stage >= 9 && wilt < .5f) { // цъфнало
                    for (i in 0 until 7) {
                        val ang = i * 51.4 * Math.PI / 180
                        drawCircle(Color(0xFFF6A6A0), r * .13f, Offset(tx + cos(ang).toFloat() * r * .7f, top - th - r * .45f + sin(ang).toFloat() * r * .55f))
                    }
                }
            }
            if (stage == 10) listOf(-26f, 26f).forEachIndexed { i, x -> // цветя около дървото
                drawLine(leafD, Offset(cx + x * u, top), Offset(cx + x * u, top - 12 * u), 2f * u, StrokeCap.Round)
                flower(cx + x * u, top - 14 * u, 5f * u, listOf(petals[i + 1]))
            }
        }
    }
}

/* ---------- дневното цвете ---------- */

/** Три листенца: оцветено – направено днес. */
@Composable
fun DayFlower(done: Set<Int>, modifier: Modifier = Modifier) {
    val p = LocalPal.current; val cols = petalColors()
    Canvas(modifier) {
        val c = center; val r = size.minDimension / 2
        for (i in 0..2) {
            val ang = (i * 120.0 - 90).toFloat()
            rotate(ang + 90f, c) {
                val path = Path().apply {
                    moveTo(c.x, c.y); quadraticTo(c.x + r * .62f, c.y - r * .55f, c.x, c.y - r * .98f)
                    quadraticTo(c.x - r * .62f, c.y - r * .55f, c.x, c.y); close()
                }
                if (i in done) drawPath(path, cols[i]) else { drawPath(path, p.line); drawPath(path, cols[i].copy(alpha = .55f), style = Stroke(1.6.dp.toPx())) }
            }
        }
        drawCircle(if (done.size == 3) Color(0xFFF4C75A) else p.faint, r * .18f, c)
    }
}

/* ---------- карта на началния екран ---------- */

@Composable
fun GardenCard(modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Stats.version
    val ev = Garden.events(); val d = Garden.drops(); val lv = Garden.levelIndex(d); val mood = Garden.mood(ev)
    val today = Garden.petalsOn(LocalDate.now(), ev)
    Row(modifier.fillMaxWidth().softShadow(RoundedCornerShape(26.dp), p).press(RoundedCornerShape(26.dp)) { Nav.open("garden") }
        .background(p.surface).padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Plant(lv, mood, Modifier.size(92.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Градинката", color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                    Text(Garden.LEVELS[lv].name, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(moodLine(mood), color = p.muted, fontFamily = Body, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2)
                }
                DayFlower(today, Modifier.size(38.dp))
            }
            GBar(Garden.levelProgress(d), p.tiles[4])
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Garden.PETALS.forEachIndexed { i, n -> PetalChip(n.substringBefore(' '), i in today, petalColors()[i]) }
            }
        }
    }
}

@Composable
private fun PetalChip(t: String, on: Boolean, c: Color) {
    val p = LocalPal.current
    Row(Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) c.copy(alpha = .9f) else p.line).padding(horizontal = 9.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        if (on) { Icon(Fg.check, null, tint = p.tileInk, modifier = Modifier.size(11.dp)); Spacer(Modifier.width(3.dp)) }
        Text(t, color = if (on) p.tileInk else p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
    }
}

@Composable
private fun GBar(v: Float, c: Color, h: Dp = 8.dp) {
    val p = LocalPal.current
    Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(h)).background(p.line)) {
        Box(Modifier.fillMaxWidth(v.coerceIn(0.02f, 1f)).height(h).clip(RoundedCornerShape(h)).background(c))
    }
}

/* ---------- съобщение на екрана „Готово“ ---------- */

@Composable
fun GardenGain() {
    val g = Garden.last ?: return
    val p = LocalPal.current
    val lines = buildList {
        if (g.bloomed) add("Цветето за днес цъфна! 🌸")
        else g.petal?.let { add("Листенцето ${Garden.PETALS[it]} е оцветено") }
        g.levelUp?.let { add("Ново ниво: ${it.name}") }
        g.badges.forEach { add("Нова значка: ${it.name}") }
        g.challenge?.let { add("Предизвикателството е изпълнено!") }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).press(RoundedCornerShape(22.dp)) { Nav.open("garden") }.background(p.tiles[4].copy(alpha = .28f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DayFlower(Garden.petalsOn(LocalDate.now()), Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text("+${g.drops} капки за градинката", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            lines.forEach { Text(it, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 17.sp) }
        }
        Icon(Fg.arrow, null, tint = p.muted, modifier = Modifier.size(18.dp))
    }
}

/* ---------- екранът на градинката ---------- */

private val DM = DateTimeFormatter.ofPattern("d MMM", Locale("bg"))

@Composable
fun ColumnScope.GardenScreen() {
    val p = LocalPal.current
    Stats.version
    val ev = Garden.events(); val d = Garden.drops(); val lv = Garden.levelIndex(d); val mood = Garden.mood(ev)
    val today = Garden.petalsOn(LocalDate.now(), ev); val st = Garden.streak(ev)
    TopBar("Градинката", Garden.LEVELS[lv].name, action = Ic.info) { Nav.info("garden") }

    // сцената
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
        .background(Brush.verticalGradient(listOf(p.tiles[4].copy(alpha = .35f), p.tiles[3].copy(alpha = .3f)))), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 14.dp)) {
            Plant(lv, mood, Modifier.size(210.dp))
            Text(moodLine(mood), color = p.ink, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row { Text("💧 $d капки", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(Garden.toNext(d)?.let { "още $it до „${Garden.LEVELS[lv + 1].name}“" } ?: "най-високото ниво", color = p.muted, fontFamily = Body, fontSize = 13.sp) }
        GBar(Garden.levelProgress(d), p.tiles[4], 10.dp)
    }

    // днес
    Card(Modifier.fillMaxWidth(), pad = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            DayFlower(today, Modifier.size(84.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (today.size == 3) "Цветето за днес цъфна" else "Цветето за днес", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Garden.PETALS.forEachIndexed { i, n ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).press(RoundedCornerShape(12.dp)) { Nav.open(Garden.PETAL_GO[i]) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (i in today) petalColors()[i] else p.line))
                        Text(n, color = if (i in today) p.ink else p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp).weight(1f))
                        Text(if (i in today) "готово" else "започни", color = if (i in today) p.muted else p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
    Text("Всяко упражнение оцветява листенцето си. Събереш ли трите, цветето цъфва и дава +${Garden.BLOOM_BONUS} капки.", color = p.muted, fontFamily = Body, fontSize = 12.sp, lineHeight = 16.sp)

    // поредица и предизвикателство
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(Modifier.weight(1f), pad = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${st.days} ${if (st.days == 1) "ден" else "дни"}", color = p.accent, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                Text("подред", color = p.ink, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                Text(if (st.restUsedThisWeek) "Почивният ден за седмицата е използван" else "Имаш 1 почивен ден тази седмица", color = p.muted, fontFamily = Body, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
        val ch = Garden.challenge(); val pr = Garden.progress(ch, ev); val claimed = Garden.challengeClaimed()
        Card(Modifier.weight(1f), pad = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Тази седмица", color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                Text(ch.text, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp)
                GBar(pr.toFloat() / ch.target, p.tiles[1])
                Text(if (claimed) "Изпълнено! +${Garden.CHALLENGE_BONUS} 💧" else "$pr от ${ch.target} · +${Garden.CHALLENGE_BONUS} 💧", color = p.muted, fontFamily = Body, fontSize = 11.sp)
            }
        }
    }

    // последните 4 седмици
    Eyebrow("Последните 4 седмици")
    val start = LocalDate.now().minusDays(27)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (w in 0 until 4) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 0 until 7) {
                val day = start.plusDays((w * 7 + i).toLong()); val pd = Garden.petalsOn(day, ev)
                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    if (pd.isEmpty()) Box(Modifier.size(8.dp).clip(CircleShape).background(p.line))
                    else DayFlower(pd, Modifier.size(if (pd.size == 3) 32.dp else 24.dp))
                    if (day == LocalDate.now()) Box(Modifier.size(34.dp).clip(CircleShape).background(p.accent.copy(alpha = .1f)))
                }
            }
        }
    }

    // значки
    val got = Garden.badges()
    Eyebrow("Значки · ${got.size} от ${Garden.BADGES.size}")
    Garden.BADGES.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEachIndexed { i, b ->
                val on = got[b.id]
                Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (on != null) p.tiles[(Garden.BADGES.indexOf(b)) % 6].copy(alpha = .3f) else p.line.copy(alpha = .5f)).padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(if (on != null) p.tiles[(Garden.BADGES.indexOf(b)) % 6] else p.line), contentAlignment = Alignment.Center) {
                        Text(if (on != null) "★" else "?", color = if (on != null) p.tileInk else p.muted, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    }
                    Text(b.name, color = if (on != null) p.ink else p.muted, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 15.sp, maxLines = 2)
                    Text(on?.let { runCatching { LocalDate.parse(it).format(DM) }.getOrDefault("") } ?: b.desc, color = p.muted, fontFamily = Body, fontSize = 10.sp, textAlign = TextAlign.Center, lineHeight = 13.sp, maxLines = 3)
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

    // вечерно напомняне
    val ctx = androidx.compose.ui.platform.LocalContext.current
    ListBox {
        SwitchRow("Вечерно напомняне", "Само ако цветето за деня още не е цъфнало", Prefs.gardenRem) { Prefs.gardenRem = it; bg.tihapauza.app.sys.Reminders.sync(ctx) }
    }
    if (Prefs.gardenRem) ChipRow { listOf("19:00", "20:00", "21:00", "22:00").forEach { t -> Chip(t, Prefs.gardenAt == t) { Prefs.gardenAt = t; bg.tihapauza.app.sys.Reminders.sync(ctx) } } }
    Text("Градинката е само на твоя телефон. Капки се дават за завършени упражнения, най-много ${40} на ден от минутите.", color = p.muted, fontFamily = Body, fontSize = 12.sp, lineHeight = 16.sp)
}
