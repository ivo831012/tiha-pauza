package bg.tihapauza.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Haptic
import bg.tihapauza.app.audio.Sound
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Stats
import bg.tihapauza.app.data.Store
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

object BrainUi { var game by mutableStateOf<String?>(null) }

private data class Game(val id: String, val name: String, val sub: String)
private val GAMES = listOf(
    Game("schulte", "Таблица на Шулте", "Числата от 1 до 25 по ред"),
    Game("seq", "Запомни реда", "Повтори светлините, всяко ниво е по-дълго"),
    Game("nback", "N назад", "Натисни, когато мястото се повтаря"),
    Game("stroop", "Цвят или дума", "Избери цвета, не думата"),
    Game("pairs", "Двойки", "Обърни картите и намери еднаквите"))

private fun fmtBest(k: String, v: Double) = when (k) {
    "schulte" -> String.format(Locale("bg"), "%.1f с", v / 10); "seq" -> "ниво ${v.toInt()}"; "nback" -> "${v.toInt()}%"; "stroop" -> "${v.toInt()} верни"; else -> "${v.toInt()} хода"
}
private fun record(k: String, v: Double, lower: Boolean = false) = Store.setBest(k, v, lower).also { Stats.bump() }

@Composable
fun ColumnScope.BrainScreen() {
    val p = LocalPal.current
    Stats.version
    val g = BrainUi.game
    DisposableEffect(Unit) { onDispose { BrainUi.game = null } }
    if (g == null) {
        TopBar("Памет и внимание", "Кратки игри от 1 до 3 минути", action = Ic.info) { Nav.info("brain") }
        Lede("Прави ги спокойно, с внимание, а не на бързо.", size = 14.sp)
        GAMES.forEachIndexed { i, x ->
            val b = Store.best(x.id)
            Appear(i) {
                Row(Modifier.fillMaxWidth().softShadow(RoundedCornerShape(22.dp), p).press(RoundedCornerShape(22.dp)) { BrainUi.game = x.id }.background(p.surface).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(p.tiles[i % p.tiles.size]), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", color = p.tileInk, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(x.name, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(x.sub + (if (b != null) " · рекорд ${fmtBest(x.id, b)}" else ""), color = p.muted, fontFamily = Body, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    Icon(Fg.arrow, null, tint = p.muted, modifier = Modifier.size(20.dp))
                }
            }
        }
        return
    }
    val game = GAMES.first { it.id == g }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Fg.back, desc = "Игри", size = 48.dp) { BrainUi.game = null }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(game.name, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            Text(Store.best(g)?.let { "рекорд ${fmtBest(g, it)}" } ?: "Памет и внимание", color = p.muted, fontFamily = Body, fontSize = 12.sp)
        }
        RoundIcon(Ic.info, desc = "За какво помага", size = 48.dp) { Nav.info(g) }
    }
    when (g) { "schulte" -> Schulte(); "seq" -> Simon(); "nback" -> NBack(); "stroop" -> Stroop(); else -> Pairs() }
}

/** Квадратна клетка в мрежа. */
@Composable
private fun Cell(modifier: Modifier, bg: Color, onClick: (() -> Unit)?, content: @Composable () -> Unit) {
    val c by animateColorAsState(bg, tween(180), label = "cell")
    val sh = RoundedCornerShape(16.dp)
    Box((if (onClick != null) modifier.press(sh, onClick = onClick) else modifier.clip(sh)).background(c), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Grid(cols: Int, n: Int, gap: Int = 8, ratio: Float = 1f, cell: @Composable (Int, Modifier) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap.dp)) {
        (0 until n step cols).forEach { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap.dp)) {
                (r until minOf(n, r + cols)).forEach { i -> cell(i, Modifier.weight(1f).aspectRatio(ratio)) }
            }
        }
    }
}

@Composable
private fun Bar(left: String, right: String) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth()) {
        Text(left, color = p.ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(right, color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, style = numStyle)
    }
}

/* ---- Шулте ---- */
@Composable
private fun Schulte() {
    val p = LocalPal.current
    var round by remember { mutableIntStateOf(0) }
    val nums = remember(round) { (1..25).shuffled() }
    var next by remember(round) { mutableIntStateOf(1) }
    var t0 by remember(round) { mutableLongStateOf(0L) }
    var now by remember(round) { mutableLongStateOf(0L) }
    var wrong by remember(round) { mutableIntStateOf(-1) }
    LaunchedEffect(t0, next) { while (t0 != 0L && next <= 25) { now = System.currentTimeMillis(); delay(100) } }
    Lede("Гледай центъра на таблицата и намирай числата от 1 до 25 по ред, без да местиш много погледа.", size = 14.sp)
    Bar("Следващо: ${if (next <= 25) next else "✓"}", String.format(Locale("bg"), "%.1f с", if (t0 == 0L) 0.0 else (now - t0) / 1000.0))
    Grid(5, 25, 6) { i, m ->
        val x = nums[i]; val done = x < next
        Cell(m, if (done) p.accent.copy(alpha = .25f) else if (wrong == x) p.tiles[5] else p.surface2, {
            if (next > 25) return@Cell
            if (x != next) { wrong = x; Haptic.cue(); return@Cell }
            wrong = -1
            if (next == 1) t0 = System.currentTimeMillis()
            Sound.tone(440.0 + next * 12, .15, .03); next++
            if (next > 25) {
                now = System.currentTimeMillis(); val t = ((now - t0) / 100).toInt()
                val rec = record("schulte", t.toDouble(), true); Store.logSession(t / 10.0, "brain"); Sound.bell(528.0, 2.0)
                Nav.say((if (rec) "Нов рекорд: " else "Време: ") + String.format(Locale("bg"), "%.1f с", t / 10.0))
            }
        }) { Text("$x", color = if (done) p.accent else p.ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
    }
    if (next > 25) Btn("Пак", Modifier.fillMaxWidth()) { round++ }
}

/* ---- Запомни реда ---- */
@Composable
private fun Simon() {
    val p = LocalPal.current
    val scope = rememberCoroutineScope()
    val tones = listOf(262.0, 294.0, 330.0, 349.0, 392.0, 440.0, 494.0, 523.0, 587.0)
    val seq = remember { mutableStateListOf<Int>() }
    var lit by remember { mutableIntStateOf(-1) }
    var level by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(true) }
    var pos by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("Натисни „Започни“") }
    var over by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    fun flash(i: Int, ms: Long = 420) { lit = i; Sound.tone(tones[i], .3, .05); scope.launch { delay(ms); if (lit == i) lit = -1 } }
    fun play() {
        busy = true; pos = 0; msg = "Гледай…"
        job = scope.launch { delay(700); for (t in seq.toList()) { flash(t); delay(650) }; busy = false; msg = "Твой ред" }
    }
    fun start() { seq.clear(); seq.add((0..8).random()); seq.add((0..8).random()); level = 1; over = false; play() }
    Lede("Гледай кои квадратчета светват и ги натисни в същия ред.", size = 14.sp)
    Bar("Ниво: $level", msg)
    Grid(3, 9, 10) { i, m ->
        Cell(m, if (lit == i) p.tiles[i % 4] else p.surface2, {
            if (busy || over) return@Cell
            flash(i, 200)
            if (i != seq[pos]) {
                busy = true; over = true; Haptic.cue(); val done = level - 1
                if (done > 0) Store.logSession(done * 6.0, "brain")
                val rec = record("seq", done.toDouble()); msg = "Грешка"
                Nav.say(if (rec) "Нов рекорд: ниво $done" else "Стигна до ниво $done")
                return@Cell
            }
            pos++
            if (pos == seq.size) { busy = true; msg = "Браво"; scope.launch { delay(700); level++; seq.add((0..8).random()); play() } }
        }) {}
    }
    if (level == 0 || over) Btn(if (over) "Пак" else "Започни", Modifier.fillMaxWidth()) { job?.cancel(); start() }
}

/* ---- N назад ---- */
@Composable
private fun NBack() {
    val p = LocalPal.current
    val scope = rememberCoroutineScope()
    val n = Prefs.nbackN.toIntOrNull() ?: 2; val trials = 20 + n
    val hist = remember(n) { mutableStateListOf<Int>() }
    var k by remember(n) { mutableIntStateOf(0) }
    var lit by remember(n) { mutableIntStateOf(-1) }
    var hits by remember(n) { mutableIntStateOf(0) }
    var fa by remember(n) { mutableIntStateOf(0) }
    var pressed by remember(n) { mutableStateOf(false) }
    var running by remember(n) { mutableStateOf(false) }
    var msg by remember(n) { mutableStateOf(" ") }
    var finished by remember(n) { mutableStateOf(false) }
    fun isMatch(i: Int) = i >= n && hist[i] == hist[i - n]
    Lede("Квадратче светва на различни места. Натисни „Съвпада“, когато е на същото място като преди $n ${if (n == 1) "ход" else "хода"}.", size = 14.sp)
    if (!running) ChipRow { listOf("1", "2", "3").forEach { x -> Chip("$x назад", Prefs.nbackN == x) { Prefs.nbackN = x } } }
    Bar("Ход $k от $trials", msg)
    Grid(3, 9, 10) { i, m -> Cell(m, if (lit == i) p.accent else p.surface2, null) {} }
    if (running) Btn("Съвпада", Modifier.fillMaxWidth()) {
        if (pressed || k == 0) return@Btn
        pressed = true
        if (isMatch(k - 1)) { hits++; msg = "Вярно"; Sound.tone(660.0, .2, .05) } else { fa++; msg = "Не съвпада"; Haptic.cue() }
    } else Btn(if (finished) "Пак" else "Започни", Modifier.fillMaxWidth()) {
        hist.clear(); k = 0; hits = 0; fa = 0; msg = " "; finished = false; running = true
        scope.launch {
            while (k < trials) {
                pressed = false
                var pos = (0..8).random()
                if (k >= n && Math.random() < .3) pos = hist[k - n] else if (k >= n && pos == hist[k - n]) pos = (pos + 1 + (0..7).random()) % 9
                hist.add(pos); lit = pos; k++
                delay(900); lit = -1; delay(1600)
            }
            running = false; finished = true
            val targets = hist.indices.count { isMatch(it) }
            val acc = maxOf(0, (100 * (hits - fa * .5) / maxOf(1, targets)).toInt())
            val rec = record("nback$n", acc.toDouble()); if (n == 2) record("nback", acc.toDouble())
            Store.logSession(trials * 2.5, "brain"); msg = "$hits от $targets · $fa излишни"
            Nav.say((if (rec) "Нов рекорд: " else "Точност: ") + "$acc%")
        }
    }
}

/* ---- Цвят или дума ---- */
@Composable
private fun Stroop() {
    val p = LocalPal.current
    val scope = rememberCoroutineScope()
    val cs = listOf("ЧЕРВЕНО" to Color(0xFFE0574F), "СИНЬО" to Color(0xFF4C8DF0), "ЗЕЛЕНО" to Color(0xFF3FAE6A), "ЖЪЛТО" to Color(0xFFE8B931))
    var ok by remember { mutableIntStateOf(0) }
    var bad by remember { mutableIntStateOf(0) }
    var word by remember { mutableIntStateOf(-1) }
    var ink by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(45) }
    var running by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    fun nextWord() { val w = (0..3).random(); var i = (0..3).random(); if (Math.random() < .75 && i == w) i = (i + 1 + (0..2).random()) % 4; word = w; ink = i }
    Lede("Натисни бутона с цвета, с който е изписана думата, а не това, което пише. 45 секунди.", size = 14.sp)
    Bar("Верни: $ok · грешни: $bad", "0:${"%02d".format(left)}")
    Box(Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
        Text(if (word >= 0 && running) cs[word].first else if (done) "$ok верни" else "Готов ли си?",
            color = if (word >= 0 && running) cs[ink].second else p.ink, fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 40.sp, textAlign = TextAlign.Center)
    }
    Grid(2, 4, 10, 2.6f) { i, m ->
        Cell(m, p.surface2, {
            if (!running) return@Cell
            if (i == ink) { ok++; Sound.tone(600.0, .12, .03) } else { bad++; Haptic.cue() }
            nextWord()
        }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(cs[i].second))
                Text("  " + cs[i].first.lowercase().replaceFirstChar { it.uppercase() }, color = p.ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
    }
    if (!running) Btn(if (done) "Пак" else "Започни", Modifier.fillMaxWidth()) {
        ok = 0; bad = 0; left = 45; done = false; running = true; nextWord()
        scope.launch {
            val t0 = System.currentTimeMillis()
            while (left > 0) { delay(200); left = maxOf(0, 45 - ((System.currentTimeMillis() - t0) / 1000).toInt()) }
            running = false; done = true; Store.logSession(45.0, "brain")
            val rec = record("stroop", ok.toDouble()); Nav.say((if (rec) "Нов рекорд! " else "") + "$ok верни")
        }
    }
}

/* ---- Двойки ---- */
@Composable
private fun Pairs() {
    val p = LocalPal.current
    val scope = rememberCoroutineScope()
    val icons = listOf(Fg.wind, Fg.moon, Fg.eye, Fg.leaf, Fg.flame, Fg.heart, Fg.headphones, Fg.sound)
    var round by remember { mutableIntStateOf(0) }
    val deck = remember(round) { (icons.indices + icons.indices).shuffled() }
    val up = remember(round) { mutableStateListOf<Int>() }
    val found = remember(round) { mutableStateListOf<Int>() }
    var moves by remember(round) { mutableIntStateOf(0) }
    var lock by remember(round) { mutableStateOf(false) }
    val t0 = remember(round) { System.currentTimeMillis() }
    Lede("Обръщай по две карти. Запомняй къде какво има и намери всички 8 двойки с възможно най-малко ходове.", size = 14.sp)
    Bar("Ходове: $moves", "Двойки: ${found.size / 2} от 8")
    Grid(4, 16, 8) { i, m ->
        val shown = i in up || i in found
        Cell(m, if (i in found) p.accent.copy(alpha = .25f) else if (shown) p.surface2 else p.tiles[1], {
            if (lock || shown) return@Cell
            up.add(i); Sound.tone(500.0, .1, .03)
            if (up.size < 2) return@Cell
            moves++
            val (a, b) = up[0] to up[1]
            if (deck[a] == deck[b]) {
                found.add(a); found.add(b); up.clear(); Sound.tone(700.0, .25, .05)
                if (found.size == 16) { val rec = record("pairs", moves.toDouble(), true); Sound.bell(528.0, 2.0); Store.logSession((System.currentTimeMillis() - t0) / 1000.0, "brain"); Nav.say(if (rec) "Нов рекорд: $moves хода" else "$moves хода") }
            } else { lock = true; scope.launch { delay(800); up.clear(); lock = false } }
        }) { if (shown) Icon(icons[deck[i]], null, tint = if (i in found) p.accent else p.ink, modifier = Modifier.size(28.dp)) }
    }
    if (found.size == 16) Btn("Пак", Modifier.fillMaxWidth()) { round++ }
}
