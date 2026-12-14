package bg.tihapauza.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Haptic
import bg.tihapauza.app.data.Garden
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Stats
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/*
 * Тефтер с печати – тихата игра за навик (замества цветната градинка).
 * Всеки ден, в който си направил пауза, получава мастилен печат. В печата се отпечатват
 * знаците на видовете пауза: вълни за Дъх, око за Очи и тяло, кръгче за Ум.
 * Ден с трите вида е „пълен ден“ – печатът получава двоен кант и венец от точки.
 * Само мастило и линии, без цветове. Данните и точките идват от data/Garden.kt.
 */

private val WEEK = listOf("п", "в", "с", "ч", "п", "с", "н")
private val DM = DateTimeFormatter.ofPattern("d MMM", Locale("bg"))
private fun numStyle() = TextStyle(fontFeatureSettings = "lnum, tnum")

/** Леко килване на печата, различно за всеки ден – като ударен на ръка. */
private fun tilt(day: LocalDate): Float = ((day.toEpochDay() * 37 % 11) - 5).toFloat() * 1.6f

/* ---------- печатът ---------- */

/** Състояние на клетката: печат, празен минал ден, днес без печат, бъдещ ден. */
enum class StampState { STAMP, EMPTY, TODAY, FUTURE }

@Composable
fun Stamp(kinds: Set<Int>, state: StampState, day: LocalDate, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    val ink = p.ink.copy(alpha = .88f)
    Canvas(modifier) {
        val c = center; val s = size.minDimension; val u = s / 40f
        when (state) {
            StampState.FUTURE -> drawCircle(p.ink.copy(alpha = .14f), 1.6f * u, c)
            StampState.EMPTY -> drawCircle(p.ink.copy(alpha = .22f), s * .42f, c,
                style = Stroke(1f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.2f * u, 3f * u))))
            StampState.TODAY -> drawCircle(p.accent, s * .42f, c,
                style = Stroke(1.3f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.6f * u, 2.6f * u))))
            StampState.STAMP -> rotate(tilt(day), c) { drawStamp(kinds, ink, u) }
        }
    }
}

private fun DrawScope.drawStamp(kinds: Set<Int>, ink: Color, u: Float) {
    val c = center; val s = size.minDimension
    val full = kinds.size == 3
    drawCircle(ink, s * .44f, c, style = Stroke(1.5f * u))
    if (full) {
        drawCircle(ink, s * .385f, c, style = Stroke(.7f * u))
        for (i in 0 until 16) { val a = i * 2 * PI / 16; drawCircle(ink, .55f * u, Offset(c.x + cos(a).toFloat() * s * .412f, c.y + sin(a).toFloat() * s * .412f)) }
    }
    drawCircle(ink, if (full) s * .33f else s * .36f, c, style = Stroke(.6f * u))
    val ks = kinds.sorted().ifEmpty { listOf(0) }
    val pos: List<Offset> = when (ks.size) {
        1 -> listOf(Offset(0f, 0f))
        2 -> listOf(Offset(-.11f, 0f), Offset(.11f, 0f))
        else -> listOf(Offset(0f, -.1f), Offset(-.11f, .085f), Offset(.11f, .085f))
    }
    val k = if (ks.size == 1) 1f else if (ks.size == 2) .72f else .6f
    ks.forEachIndexed { i, kind -> glyph(kind, Offset(c.x + pos[i].x * s, c.y + pos[i].y * s), s * .2f * k, ink, u) }
}

/** Знаците: вълни – Дъх, око – Очи и тяло, кръгче с точка – Ум. */
private fun DrawScope.glyph(kind: Int, o: Offset, r: Float, ink: Color, u: Float) {
    val w = 1.25f * u
    when (kind) {
        Garden.BREATH -> for (j in -1..1) {
            val y = o.y + j * r * .55f
            val path = Path().apply {
                moveTo(o.x - r, y)
                cubicTo(o.x - r * .5f, y - r * .28f, o.x - r * .5f, y + r * .28f, o.x, y)
                cubicTo(o.x + r * .5f, y - r * .28f, o.x + r * .5f, y + r * .28f, o.x + r, y)
            }
            drawPath(path, ink, style = Stroke(w, cap = StrokeCap.Round))
        }
        Garden.BODY -> {
            val path = Path().apply {
                moveTo(o.x - r, o.y); quadraticTo(o.x, o.y - r * 1.05f, o.x + r, o.y); quadraticTo(o.x, o.y + r * 1.05f, o.x - r, o.y); close()
            }
            drawPath(path, ink, style = Stroke(w))
            drawCircle(ink, r * .28f, o)
        }
        else -> { drawCircle(ink, r * .78f, o, style = Stroke(w)); drawCircle(ink, r * .2f, o) }
    }
}

private fun stateOf(day: LocalDate, kinds: Set<Int>): StampState {
    val today = LocalDate.now()
    return when { kinds.isNotEmpty() -> StampState.STAMP; day.isAfter(today) -> StampState.FUTURE; day == today -> StampState.TODAY; else -> StampState.EMPTY }
}

/** Ред от седем поредни дни с печатите им. */
@Composable
private fun WeekRow(monday: LocalDate, ev: List<Garden.Ev>, cell: Dp, labels: Boolean) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (i in 0 until 7) {
            val day = monday.plusDays(i.toLong()); val k = Garden.petalsOn(day, ev)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (labels) Text(WEEK[day.dayOfWeek.value - 1], color = if (day == LocalDate.now()) p.ink else p.muted, fontFamily = Body,
                    fontWeight = if (day == LocalDate.now()) FontWeight.Bold else FontWeight.Medium, fontSize = 11.sp)
                Stamp(k, stateOf(day, k), day, Modifier.size(cell))
            }
        }
    }
}

private fun mondayOf(d: LocalDate): LocalDate = d.with(DayOfWeek.MONDAY)

/* ---------- карта на Начало и в Дневника ---------- */

@Composable
fun GardenCard(modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Stats.version
    val ev = Garden.events(); val d = Garden.drops(); val lv = Garden.levelIndex(d); val st = Garden.streak(ev)
    val sh = RoundedCornerShape(R_CARD)
    Column(modifier.fillMaxWidth().press(sh) { Nav.open("garden") }.background(p.surface).border(1.dp, p.line, sh)
        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("Тефтер · последните 7 дни"); Spacer(Modifier.weight(1f))
            if (st.days > 0) Text("${st.days} ${if (st.days == 1) "ден" else "дни"} подред", color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
        // последните седем дни, днес е най-вдясно – така поредицата се вижда и в понеделник
        WeekRow(LocalDate.now().minusDays(6), ev, 38.dp, labels = true)
        Rule()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$d", color = p.ink, fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 24.sp, style = numStyle())
            Text("  точки  ·  ", color = p.muted, fontFamily = Body, fontSize = 12.sp)
            Text(Garden.LEVELS[lv].name, color = p.muted, fontFamily = Display, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 17.sp, modifier = Modifier.weight(1f), maxLines = 1)
            Icon(Ic.chev, null, tint = p.faint, modifier = Modifier.size(18.dp))
        }
    }
}

/* ---------- съобщение на екрана „Готово“: печатът пада върху листа ---------- */

@Composable
fun GardenGain() {
    val g = Garden.last ?: return
    val p = LocalPal.current
    val today = LocalDate.now(); val kinds = Garden.petalsOn(today)
    val lines = buildList {
        if (g.bloomed) add("Пълен ден – трите вида пауза")
        else g.petal?.let { add("В печата за днес: ${Garden.PETALS[it]}") }
        g.levelUp?.let { add("Ново ниво: ${it.name}") }
        g.badges.forEach { add("Ново отличие: ${it.name}") }
        g.challenge?.let { add("Задачата за седмицата е изпълнена") }
    }
    val sc = remember { Animatable(1.9f) }; val al = remember { Animatable(0f) }; val rot = remember { Animatable(-22f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(350)
        kotlinx.coroutines.coroutineScope {
            launch { al.animateTo(1f, tween(160)) }
            launch { rot.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
            sc.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        }
        Haptic.cue()
    }
    val sh = RoundedCornerShape(R_CARD)
    Row(Modifier.fillMaxWidth().press(sh) { Nav.open("garden") }.border(1.dp, p.line, sh).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Stamp(kinds, StampState.STAMP, today, Modifier.size(60.dp).graphicsLayer { scaleX = sc.value; scaleY = sc.value; alpha = al.value; rotationZ = rot.value })
        Column(Modifier.weight(1f)) {
            Text("+${g.drops} точки в тефтера", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 22.sp)
            lines.forEach { Text(it, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 17.sp) }
        }
        Icon(Fg.arrow, null, tint = p.muted, modifier = Modifier.size(18.dp))
    }
}

/* ---------- екранът на тефтера ---------- */

@Composable
fun ColumnScope.GardenScreen() {
    val p = LocalPal.current
    Stats.version
    val ev = Garden.events(); val d = Garden.drops(); val lv = Garden.levelIndex(d)
    val today = LocalDate.now(); val tk = Garden.petalsOn(today, ev); val st = Garden.streak(ev)
    TopBar("Тефтер", Garden.LEVELS[lv].name)

    // точки и ниво – регистър
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$d", color = p.ink, fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 56.sp, lineHeight = 56.sp, style = numStyle())
            Text("  точки", color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 6.dp)) {
                Text(Garden.LEVELS[lv].name, color = p.ink, fontFamily = Display, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 22.sp)
                Text(Garden.toNext(d)?.let { "още $it до „${Garden.LEVELS[lv + 1].name}“" } ?: "най-високото ниво", color = p.muted, fontFamily = Body, fontSize = 12.sp)
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(p.line)) {
            Box(Modifier.fillMaxWidth(Garden.levelProgress(d).coerceIn(.01f, 1f)).height(2.dp).background(p.ink))
        }
    }

    // днес: голям печат и трите вида пауза
    Column {
        Rule(strong = true)
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Stamp(tk, stateOf(today, tk), today, Modifier.size(112.dp))
            Column(Modifier.weight(1f)) {
                Text(if (tk.size == 3) "Пълен ден" else "Печатът за днес", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                Spacer(Modifier.height(4.dp))
                Garden.PETALS.forEachIndexed { i, n ->
                    val on = i in tk
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).press(RoundedCornerShape(8.dp)) { Nav.open(Garden.PETAL_GO[i]) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Stamp(setOf(i), if (on) StampState.STAMP else StampState.EMPTY, today, Modifier.size(22.dp))
                        Text(n, color = if (on) p.ink else p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp).weight(1f))
                        Text(if (on) "готово" else "започни", color = if (on) p.muted else p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
        Rule()
    }
    Note("Всяка пауза оставя знака си в печата за деня. Съберат ли се трите, денят е пълен и носи +${Garden.BLOOM_BONUS} точки.")

    // поредица | задача за седмицата
    val ch = Garden.challenge(); val pr = Garden.progress(ch, ev); val claimed = Garden.challengeClaimed()
    Column {
        Rule(strong = true)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Column(Modifier.weight(1f).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${st.days}", color = p.ink, fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 34.sp, lineHeight = 36.sp, style = numStyle())
                Text(if (st.days == 1) "ден подред" else "дни подред", color = p.ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text(if (st.restUsedThisWeek) "Почивният ден за седмицата е използван" else "Имаш 1 почивен ден тази седмица", color = p.muted, fontFamily = Body, fontSize = 11.sp, lineHeight = 14.sp)
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(p.line)); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Eyebrow("Задача за седмицата")
                Text(ch.text, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 20.sp)
                Box(Modifier.fillMaxWidth().height(2.dp).background(p.line)) {
                    Box(Modifier.fillMaxWidth((pr.toFloat() / ch.target).coerceIn(.01f, 1f)).height(2.dp).background(p.ink))
                }
                Text(if (claimed) "Изпълнена · +${Garden.CHALLENGE_BONUS} точки" else "$pr от ${ch.target} · +${Garden.CHALLENGE_BONUS} точки", color = p.muted, fontFamily = Body, fontSize = 11.sp)
            }
        }
        Rule()
    }

    // страниците: последните 4 седмици
    SectionHead("Страници")
    val mon = mondayOf(today)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            WEEK.forEach { Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) { Text(it, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 11.sp) } }
        }
        for (w in 3 downTo 0) {
            val m = mon.minusWeeks(w.toLong())
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${m.format(DM)} – ${m.plusDays(6).format(DM)}", color = p.muted, fontFamily = Display, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                WeekRow(m, ev, 40.dp, labels = false)
            }
        }
    }

    // отличия
    val got = Garden.badges()
    SectionHead("Отличия · ${got.size} от ${Garden.BADGES.size}")
    Column {
        Rule(strong = true)
        Garden.BADGES.forEach { b ->
            val on = got[b.id]
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    if (on != null) Stamp(setOf(0, 1, 2), StampState.STAMP, runCatching { LocalDate.parse(on) }.getOrDefault(today), Modifier.size(34.dp))
                    else Stamp(emptySet(), StampState.EMPTY, today, Modifier.size(34.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(b.name, color = if (on != null) p.ink else p.muted, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 21.sp)
                    Text(b.desc, color = p.muted, fontFamily = Body, fontSize = 12.sp, lineHeight = 15.sp)
                }
                if (on != null) Text(runCatching { LocalDate.parse(on).format(DM) }.getOrDefault(""), color = p.muted, fontFamily = Body, fontSize = 12.sp, textAlign = TextAlign.End)
            }
            Rule()
        }
    }

    // вечерно напомняне
    val ctx = androidx.compose.ui.platform.LocalContext.current
    ListBox {
        SwitchRow("Вечерно напомняне", "Само ако денят още не е пълен", Prefs.gardenRem) { Prefs.gardenRem = it; bg.tihapauza.app.sys.Reminders.sync(ctx) }
    }
    if (Prefs.gardenRem) ChipRow { listOf("19:00", "20:00", "21:00", "22:00").forEach { t -> Chip(t, Prefs.gardenAt == t) { Prefs.gardenAt = t; bg.tihapauza.app.sys.Reminders.sync(ctx) } } }
    Text("Тефтерът е само на твоя телефон. Точки се дават за завършени упражнения, най-много 40 на ден от минутите.", color = p.muted, fontFamily = Body, fontSize = 12.sp, lineHeight = 16.sp)
}
