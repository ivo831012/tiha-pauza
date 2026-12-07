package bg.tihapauza.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Haptic
import bg.tihapauza.app.audio.Sound
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Stats
import bg.tihapauza.app.data.Store
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.ceil

/* ---------- общи части ---------- */

/** Състояние на практика „стъпка по стъпка“ (разтягане, релаксация, студен душ, ходене). */
object StepUi {
    var kind by mutableStateOf("")
    var eyebrow by mutableStateOf("")
    var name by mutableStateOf("")
    var how by mutableStateOf("")
    var clock by mutableStateOf("")
    var progress by mutableStateOf(0f)
    var step by mutableIntStateOf(-1)
    var skip: CompletableDeferred<Unit>? = null
    fun reset() { eyebrow = ""; name = ""; how = ""; clock = ""; progress = 0f; step = -1; skip = null }
}

/** Отброява `sec` секунди по часовника на практиката (с пауза), обновява часовника и лентата. Връща true при пропускане. */
suspend fun countdown(sec: Double, showClock: Boolean = true): Boolean {
    val t0 = Session.clock(); val total = (sec * 1e9).toLong()
    val skip = CompletableDeferred<Unit>(); StepUi.skip = skip
    while (true) {
        val el = Session.clock() - t0
        if (skip.isCompleted) return true
        if (el >= total) break
        if (showClock) StepUi.clock = ceil((total - el) / 1e9).toInt().toString()
        StepUi.progress = (el.toFloat() / total).coerceIn(0f, 1f)
        Session.sleepFor(100)
    }
    StepUi.progress = 1f
    return false
}

/** Голямата карта: номер на стъпката, име, обяснение, часовник и лента. */
@Composable
fun StepCard(idleName: String, idleHow: String, running: Boolean, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Column(modifier.fillMaxWidth().glass(RoundedCornerShape(R_CARD), strong = true).padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (StepUi.eyebrow.isNotEmpty() && running) Eyebrow(StepUi.eyebrow, p.accent)
        AnimatedContent(if (running) StepUi.name to StepUi.how else idleName to idleHow, transitionSpec = { (fadeIn() + slideInVertically { it / 5 }) togetherWith fadeOut() }, label = "step") { (n, h) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(n, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp)
                Text(h, color = p.muted, fontFamily = Body, fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(if (running) StepUi.clock.ifEmpty { "·" } else "—", color = p.ink, fontFamily = Body, fontWeight = FontWeight.ExtraLight, fontSize = 56.sp, style = numStyle, modifier = Modifier.weight(1f))
        }
        val pr by animateFloatAsState(if (running) StepUi.progress else 0f, label = "pr")
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(p.line)) {
            Box(Modifier.fillMaxWidth(pr).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(p.accent))
        }
    }
}

/** Ред с бутони: спри · пусни/пауза · следващо. */
@Composable
fun Controls(kind: String, skip: Boolean = true, onStart: () -> Unit) {
    val running = Session.active == kind
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Fg.stop, desc = "Спри", enabled = running) { Session.stop() }
        Fab(running, Session.paused) { if (!running) onStart() else Session.togglePause() }
        if (skip) RoundIcon(Ic.skip, desc = "Следващо", enabled = running) { StepUi.skip?.complete(Unit) }
        else RoundIcon(Fg.sound, !Prefs.voiceOn, "Глас") { Prefs.voiceOn = !Prefs.voiceOn; if (!Prefs.voiceOn) Voice.hush(); Nav.say(if (Prefs.voiceOn) "Гласът е включен" else "Гласът е изключен") }
    }
}

private fun sayAsync(vararg t: String) { Session.scope.launch { Voice.say(t.toList()) } }
private fun finish(done: Boolean, sec: Double, title: String, line: String) {
    StepUi.reset()
    if (done) { Sound.bell(528.0, 3.0); sayAsync(line); DoneUi.set(sec, title); Nav.show("done") }
}

/* ---------- разтягане ---------- */

private fun routine() = Content.routines.firstOrNull { it.id == Prefs.stretchProg } ?: Content.routines.first()
private fun minsOf(r: bg.tihapauza.app.data.Routine): String { val m = (r.items.sumOf { it.dur } + r.items.size * 4) / 60.0; val w = m.toInt(); return if (m - w >= .25 && m - w < .75) "${w}½" else "${Math.round(m)}" }

/** Голямата анимирана картина с пръстен за напредъка на стъпката. */
@Composable
fun PoseStage(poses: List<String>, colors: FigColors, progress: Float, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    val pr by animateFloatAsState(progress, label = "ring")
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val st = 5.dp.toPx(); val inset = st / 2
            drawArc(p.line, 0f, 360f, false, androidx.compose.ui.geometry.Offset(inset, inset), androidx.compose.ui.geometry.Size(size.width - st, size.height - st), style = androidx.compose.ui.graphics.drawscope.Stroke(st))
            drawArc(p.accent, -90f, 360f * pr, false, androidx.compose.ui.geometry.Offset(inset, inset), androidx.compose.ui.geometry.Size(size.width - st, size.height - st), style = androidx.compose.ui.graphics.drawscope.Stroke(st, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        PoseArt(poses, colors, Modifier.fillMaxSize().padding(14.dp))
    }
}

/** Голям таймер с шрифта за заглавия. */
@Composable
fun BigTimer(text: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.TextUnit = 76.sp) {
    val p = LocalPal.current
    Text(text, color = p.ink, fontFamily = Display, fontWeight = FontWeight.Light, fontSize = size, lineHeight = size, style = numStyle, textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.StretchScreen() {
    val p = LocalPal.current
    val running = Session.active == "stretch"
    val r = routine()
    val col = figColors(r.bg, p.dark)
    TopBar("Разтягане", "${r.items.size} движения · около ${minsOf(r)} мин", action = Ic.info) { Nav.info(if (r.id == "desk") "stretch" else r.id) }
    if (running) {
        val it = r.items.getOrNull(StepUi.step)
        PoseStage(it?.poses ?: listOf("stand"), col, StepUi.progress, Modifier.widthIn(max = 320.dp).fillMaxWidth(.82f).align(Alignment.CenterHorizontally))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Eyebrow(StepUi.eyebrow, p.accent)
            Text(StepUi.name, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp, textAlign = TextAlign.Center)
            BigTimer(StepUi.clock.ifEmpty { " " })
            Text(StepUi.how, color = p.muted, fontFamily = Body, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
        }
        Controls("stretch") { startStretch() }
    } else {
        Content.routines.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { x -> RoutineCard(x, x.id == r.id, Modifier.weight(1f)) { Prefs.stretchProg = x.id } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text(r.desc, color = p.muted, fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Controls("stretch") { startStretch() }
        ListBox {
            r.items.forEachIndexed { i, s ->
                if (i > 0) Divider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PoseArt(s.poses.ifEmpty { listOf("stand") }, col, Modifier.size(46.dp), animate = false)
                    Spacer(Modifier.width(12.dp))
                    Text(s.name, color = p.ink, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text("${s.dur} с", color = p.muted, fontFamily = Body, fontSize = 13.sp, style = numStyle)
                }
            }
        }
    }
}

@Composable
private fun RoutineCard(r: bg.tihapauza.app.data.Routine, sel: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(24.dp)
    Column(modifier.clip(sh).background(p.surface).border(if (sel) 2.dp else 1.dp, if (sel) p.accent else p.line, sh).press(sh, onClick = onClick).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val first = r.items.firstOrNull()?.poses ?: emptyList()
        PoseArt(first.ifEmpty { listOf("stand") }, figColors(r.bg, p.dark), Modifier.size(64.dp), animate = false)
        Text(r.name, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp, maxLines = 2)
        Text("${minsOf(r)} МИН".uppercase(), color = p.muted, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
    }
}

private fun startStretch() {
    val r = routine(); val list = r.items
    Session.start("stretch", onEnd = { done, sec -> finish(done, sec, "Разтягане · ${r.name}", Content.say["stretchDone"] ?: "") }) {
        for ((i, s) in list.withIndex()) {
            StepUi.step = i; StepUi.eyebrow = "${i + 1} от ${list.size}"; StepUi.name = s.name; StepUi.how = s.how
            if (i > 0) Sound.bell(660.0, 1.2, if (Prefs.voiceOn) .1 else .26)
            Haptic.cue(); launch { Voice.say(listOf(s.name + ".", s.how)) }
            countdown(s.dur.toDouble())
        }
        true
    }
}

/* ---------- мускулна релаксация ---------- */

@Composable
fun ColumnScope.PmrScreen() {
    val running = Session.active == "pmr"
    TopBar("Мускулна релаксация", "${Content.pmr.size} групи мускули · около 5 мин", action = Ic.info) { Nav.info("pmr") }
    StepCard("Стегни и отпусни", "Стягаш група мускули за 5 секунди и после я отпускаш. Разликата учи тялото как се отпуска. Стягай силно, но без болка.", running)
    Controls("pmr", skip = false) { startPmr() }
    if (!running) Lede("Седни или легни удобно. Гласът ще те води през ръцете, лицето, тялото и краката.", center = true, size = 14.sp)
}

private fun startPmr() {
    val list = Content.pmr
    Session.start("pmr", onEnd = { done, sec -> finish(done, sec, "Мускулна релаксация", Content.pmrDone) }) {
        StepUi.eyebrow = "Начало"; StepUi.name = "Настани се удобно"; StepUi.how = Content.pmrIntro
        // въведението се изговаря докрай, преди първата група
        val intro = launch { Voice.say(Content.pmrIntro) }; countdown(7.0, showClock = false); intro.join(); Session.sleepFor(600)
        for ((i, g) in list.withIndex()) {
            val (name, how) = g
            StepUi.eyebrow = "Група ${i + 1} от ${list.size}"; StepUi.name = "$name: стегни"; StepUi.how = how
            val say = launch { Voice.say(listOf("$name.", how)) }; Haptic.cue()
            Session.sleepFor(2600); say.join(); countdown(5.0)
            StepUi.name = "$name: отпусни"; StepUi.how = Content.pmrRelax
            launch { Voice.say(Content.pmrRelax) }; Haptic.breath("out"); Sound.bell(392.0, 1.5, if (Prefs.voiceOn) .08 else .22)
            countdown(10.0)
        }
        true
    }
}

/* ---------- заземяване 5-4-3-2-1 ---------- */

object GroundUi { var step by mutableIntStateOf(0); var hits by mutableStateOf(setOf<Int>()); var t0 = 0L }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.GroundScreen() {
    val p = LocalPal.current
    LaunchedEffect(Unit) { GroundUi.step = 0; GroundUi.hits = emptySet(); GroundUi.t0 = 0L }
    TopBar("Заземяване 5-4-3-2-1", "При тревожност", action = Ic.info) { Nav.info("ground") }
    val g = Content.ground
    val st = GroundUi.step
    fun next() {
        if (GroundUi.t0 == 0L) GroundUi.t0 = System.currentTimeMillis()
        GroundUi.hits = emptySet(); GroundUi.step++
        if (GroundUi.step < g.size) sayAsync(Content.groundSay[GroundUi.step], g[GroundUi.step].third)
        else { Store.logSession((System.currentTimeMillis() - GroundUi.t0) / 1000.0, "ground"); Stats.bump(); Sound.bell(528.0, 3.0); sayAsync(Content.say["groundDone"] ?: "") }
    }
    AnimatedContent(st, transitionSpec = { (fadeIn() + slideInVertically { it / 6 }) togetherWith fadeOut() }, label = "g") { s ->
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (s < g.size) {
                val (n, what, hint) = g[s]
                Eyebrow("Стъпка ${s + 1} от ${g.size}", p.accent)
                Text("$n", color = p.accent, fontFamily = Body, fontWeight = FontWeight.ExtraLight, fontSize = 96.sp, lineHeight = 100.sp)
                Text(what.replaceFirstChar { it.uppercase() }, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, textAlign = TextAlign.Center)
                Lede(hint, center = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    (1..n).forEach { k ->
                        val on = k in GroundUi.hits
                        Box(Modifier.size(56.dp).press(CircleShape) {
                            if (GroundUi.t0 == 0L) GroundUi.t0 = System.currentTimeMillis()
                            GroundUi.hits = if (on) GroundUi.hits - k else GroundUi.hits + k
                            Sound.tone(520.0 + s * 60, .4, .05)
                            if (GroundUi.hits.size == n) Session.scope.launch { delay(450); if (GroundUi.step == s) next() }
                        }.background(if (on) p.accent else p.surface2), contentAlignment = Alignment.Center) {
                            Text("$k", color = if (on) p.accentInk else p.ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Btn(if (s < g.size - 1) "Напред" else "Готово", Modifier.fillMaxWidth()) { next() }
            } else {
                Face(4, 96.dp)
                H1("Тук си.", center = true)
                Lede("Направи още едно бавно издишване. Ако тревогата е още силна, опитай физиологичната въздишка.", center = true)
                Btn("Към дишането", Modifier.fillMaxWidth(), icon = Fg.wind) { Prefs.breathPat = "sigh"; Prefs.breathDur = "1"; Nav.open("breathe") }
                Btn("Отначало", Modifier.fillMaxWidth(), ghost = true) { GroundUi.step = 0; GroundUi.hits = emptySet(); GroundUi.t0 = 0L }
            }
        }
    }
}

/* ---------- студен душ ---------- */

private fun coldState(): Pair<Int, String> { val o = Store.obj("tp.cold"); return o.optInt("lvl", 0) to o.optString("last", "") }

@Composable
fun ColumnScope.ColdScreen() {
    val p = LocalPal.current
    Stats.version
    val (lvl, last) = coldState(); val target = minOf(120, 15 + lvl * 15)
    val running = Session.active == "cold"
    TopBar("Студен душ", "Ниво ${lvl + 1} · $target секунди", action = Ic.info) { Nav.info("cold") }
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(R_CARD), strong = true).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (running) StepUi.clock.ifEmpty { "$target" } else "$target", color = p.ink, fontFamily = Body, fontWeight = FontWeight.ExtraLight, fontSize = 88.sp, style = numStyle)
        Text("секунди студ", color = p.muted, fontFamily = Body, fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))
        Text(if (last == LocalDate.now().toString()) "Днес вече го направи. Браво!" else "Натисни, когато пуснеш студената вода.", color = p.muted, fontFamily = Body, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
    Controls("cold", skip = false) { startCold(target) }
    Lede("Започни с топла вода, после пусни студената. Дишай бавно, с дълго издишване. Всеки ден, в който завършиш, добавя 15 секунди, до 2 минути.", size = 14.sp)
    Note("Не е подходящо при сърдечни проблеми и високо кръвно. Не стой под студена вода, ако ти се завие свят.")
}

private fun startCold(target: Int) {
    Session.start("cold", onEnd = { done, _ ->
        if (done) {
            val (lvl, last) = coldState(); val today = LocalDate.now().toString()
            if (last != today) Store.putObj("tp.cold", JSONObject().put("lvl", minOf(7, lvl + 1)).put("last", today))
        }
        finish(done, target.toDouble(), "Студен душ", Content.cold["done"] ?: "")
    }) {
        launch { Voice.say(Content.cold["start"] ?: "") }
        var saidMid = false; var saidLast = false
        val t0 = Session.clock()
        while (true) {
            val left = target - ((Session.clock() - t0) / 1e9).toInt()
            StepUi.clock = "$left"
            if (!saidMid && left <= target / 2) { saidMid = true; launch { Voice.say(Content.cold["mid"] ?: "") } }
            if (!saidLast && left <= 5) { saidLast = true; launch { Voice.say(Content.cold["last"] ?: "") } }
            if (left <= 0) break
            Session.sleepFor(200)
        }
        true
    }
}

/* ---------- BOLT ---------- */

@Composable
fun ColumnScope.BoltScreen() {
    val p = LocalPal.current
    Stats.version
    var t0 by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(t0) { while (t0 != 0L) { now = System.currentTimeMillis(); delay(100) } }
    val log = Store.arr("tp.bolt").let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { it.optInt("s") } }
    fun level(s: Int) = Content.boltLevels.first { s < it.first }.second
    TopBar("Тест BOLT", "Колко спокойно дишаш", action = Ic.info) { Nav.info("bolt") }
    Lede("Седни спокойно за минута. Вдишай нормално през носа, издишай нормално и запуши носа. Натисни „Старт“. Натисни „Спрях“ при първото желание за въздух, не когато вече не издържаш.", size = 14.sp)
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(R_CARD), strong = true).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (t0 != 0L) "${((now - t0) / 1000).coerceAtLeast(0)}" else "${log.lastOrNull() ?: 0}", color = p.ink, fontFamily = Body, fontWeight = FontWeight.ExtraLight, fontSize = 88.sp, style = numStyle)
        Text("секунди", color = p.muted, fontFamily = Body, fontSize = 14.sp)
        Btn(if (t0 == 0L) "Старт" else "Спрях", Modifier.fillMaxWidth()) {
            if (t0 == 0L) { t0 = System.currentTimeMillis(); now = t0; Haptic.cue() }
            else {
                val s = ((System.currentTimeMillis() - t0) / 1000.0).toInt(); t0 = 0L
                val a = Store.arr("tp.bolt"); a.put(JSONObject().put("t", System.currentTimeMillis()).put("s", s)); while (a.length() > 52) a.remove(0); Store.putArr("tp.bolt", a)
                Stats.bump(); Nav.say("$s секунди · ${level(s).substringBefore('.')}")
            }
        }
        Text(if (log.isNotEmpty()) "Последно: ${log.last()} с. ${level(log.last())}" else "Прави теста сутрин, веднъж седмично.", color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
    }
    if (log.isNotEmpty()) {
        Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("История", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                val last7 = log.takeLast(7); val mx = maxOf(40, last7.max())
                Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    last7.forEach { s ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height((6 + 70f * s / mx).dp).clip(RoundedCornerShape(8.dp)).background(p.accent))
                            Text("$s", color = p.muted, fontFamily = Body, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
    Note("Не е медицински тест. Под 10 секунди: ниско. 20–30: обичайно. Над 40: отлично.")
}

/* ---------- ходене ---------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.WalkScreen() {
    val p = LocalPal.current
    val running = Session.active == "walk"
    TopBar("Медитация при ходене", "Стъпка по стъпка", action = Ic.info) { Nav.info("walk") }
    Lede("Гласът те води по време на разходка. Сложи слушалки или дръж телефона в ръка. Може да заключиш телефона, гласът продължава.", size = 14.sp)
    if (!running) ChipRow { listOf("5", "10", "15").forEach { m -> Chip("$m мин", Prefs.walkMin == m) { Prefs.walkMin = m } } }
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(R_CARD), strong = true).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (running) StepUi.clock else fmt(Prefs.walkMin.toDouble() * 60), color = p.ink, fontFamily = Body, fontWeight = FontWeight.ExtraLight, fontSize = 64.sp, style = numStyle)
        Text(if (running) StepUi.how else Content.walkIntro, color = p.ink, fontFamily = Display, fontSize = 18.sp, lineHeight = 26.sp, textAlign = TextAlign.Center)
    }
    Controls("walk", skip = false) { startWalk() }
}

private fun startWalk() {
    val total = (Prefs.walkMin.toIntOrNull() ?: 10) * 60.0
    Session.start("walk", onEnd = { done, sec -> Nav.dim = 0f; finish(done, sec, "Медитация при ходене", Content.walkEnd) }) {
        StepUi.how = Content.walkIntro; launch { Voice.say(Content.walkIntro) }
        val t0 = Session.clock(); var next = 25.0; var k = 0; var dimmed = false
        while (true) {
            val el = (Session.clock() - t0) / 1e9
            StepUi.clock = fmt(total - el)
            if (!dimmed && el > 15) { dimmed = true; Nav.dim = .92f }
            if (el >= total) break
            if (el >= next && total - el > 20) { val pr = Content.walkPrompts[k++ % Content.walkPrompts.size]; StepUi.how = pr; launch { Voice.say(pr) }; next += 50 }
            Session.sleepFor(250)
        }
        true
    }
}
