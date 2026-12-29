package bg.tihapauza.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.drawText
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Haptic
import bg.tihapauza.app.audio.Sound
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Pattern
import bg.tihapauza.app.data.Phase
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Store
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Видимото състояние на дишането (запазва се при смяна на екрана). */
object BreathUi {
    val breath = BreathState()
    var phase by mutableStateOf("")
    var phaseSub by mutableStateOf("")
    var phaseIdx by mutableStateOf(-1)
    var count by mutableStateOf("")
    var progress by mutableStateOf(0f)
    var left by mutableStateOf("")
    var cycle by mutableStateOf("")
    var tap: CompletableDeferred<Unit>? = null
    var waitingTap by mutableStateOf(false)
    var autoStart = false
    fun reset() { breath.running = false; count = ""; waitingTap = false; tap = null; phase = ""; phaseSub = ""; phaseIdx = -1; progress = 0f; left = ""; cycle = "" }
}

private val DURS = listOf("1" to "1 мин", "c4" to "4 цикъла", "3" to "3 мин", "5" to "5 мин", "10" to "10 мин")
fun fmt(sec: Double): String { val s = ceil(sec.coerceAtLeast(0.0)).toInt(); return "%02d:%02d".format(s / 60, s % 60) }

private fun pattern() = Content.patterns.firstOrNull { it.id == Prefs.breathPat } ?: Content.patterns.first()
private fun durLabel(p: Pattern) = if (p.id == "ladder") "6 нива" else if (p.special) "${Prefs.whRounds} рунда × ${Prefs.whBreaths}" else DURS.firstOrNull { it.first == Prefs.breathDur }?.second ?: "3 мин"
private val PHASE_SUB = mapOf("in" to "бавно, през носа", "in2" to "още малко, отгоре", "in3" to "и последна глътка", "in4" to "кратка глътка през носа", "hum" to "устните са затворени, бръмчиш при издишване", "hold" to "спокойно, без напрежение", "out" to "бавно и докрай", "outm" to "през устата, с леко „шшш“")
private fun phaseName(k: String) = Content.phaseName[k] ?: k
private fun secs(x: Double) = if (x % 1.0 == 0.0) x.toInt().toString() else x.toString().replace('.', ',')

/** 02 · Дишане – по дизайна във Figma; събира се на екрана без превъртане. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.BreatheScreen() {
    val pl = LocalPal.current
    val p = pattern()
    val running = Session.active == "breathe"
    if (!running && BreathUi.breath.phases != p.phases) BreathUi.breath.phases = if (p.special) listOf(Phase("in", 1.6), Phase("out", 1.4)) else p.phases
    LaunchedEffect(Unit) { if (BreathUi.autoStart) { BreathUi.autoStart = false; if (!running) start(p) } }
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { now = it } }

    TopBar(if (p.special) "Wim Hof" else p.name.let { if (Regex("^[0-9]+-[0-9]").containsMatchIn(it)) "Дишане $it" else it },
        if (running) BreathUi.cycle else "${durLabel(p)} · смени",
        action = Fg.sound, actionOn = !Prefs.voiceOn, onTitle = { if (!running) Nav.sheet = { BreathSheet() } }) {
        Prefs.voiceOn = !Prefs.voiceOn; if (!Prefs.voiceOn) Voice.hush(); Nav.say(if (Prefs.voiceOn) "Гласът е включен" else "Гласът е изключен")
    }
    // фаза
    AnimatedContent(BreathUi.phase.ifEmpty { p.tag } to BreathUi.phaseSub.ifEmpty { if (running) " " else "натисни бутона, когато си готов" },
        transitionSpec = { (fadeIn(tween(400)) + slideInVertically { it / 6 }) togetherWith fadeOut(tween(250)) }, label = "ph",
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { (t, s) ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(t, color = pl.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 42.sp, textAlign = TextAlign.Center, maxLines = 1)
            Text(s, color = pl.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
    // карта на цикъла: линия на дъха с точка, която върви по нея
    val bs = BreathUi.breath
    val (_, ff) = bs.value(if (now == 0L) System.nanoTime() else Session.clock())
    BreathMap(if (p.id == "ladder" && running) bs.phases else if (p.special) listOf(Phase("in", 1.6), Phase("out", 1.4)) else p.phases, if (running && BreathUi.phaseIdx >= 0) BreathUi.phaseIdx else -1, ff.toFloat(), Modifier.fillMaxWidth().height(58.dp))
    // сфера с прогрес по реалното време: заема цялото свободно място
    val b = BreathUi.breath.value(if (now == 0L) System.nanoTime() else Session.clock()).first.toFloat()
    val tapMod = if (BreathUi.waitingTap) Modifier.clickable(remember { MutableInteractionSource() }, null) { BreathUi.tap?.complete(Unit) } else Modifier
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().then(tapMod), contentAlignment = Alignment.Center) {
        val s = minOf(maxWidth, maxHeight, 372.dp); val mh = maxHeight
        if (Prefs.anim == "sphere") BreathSphere(b, BreathUi.progress, BreathUi.count.ifEmpty { secs(p.phases.first().sec) }, if (BreathUi.waitingTap) "докосни" else "секунди", Modifier.size(s))
        else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // картината и под нея голям таймер
            val big = minOf(mh * .24f, 96.dp)
            BreathCanvas(Prefs.anim, BreathUi.breath, Modifier.size(minOf(s, mh - big)))
            BigTimer(BreathUi.count.ifEmpty { ceil(p.phases.first().sec).toInt().toString() }, size = (big.value * .78f).sp)
        }
    }
    if (running) Text(BreathUi.left, color = pl.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 14.sp, style = numStyle,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    else {
        // колко да трае – винаги се вижда, преди да започнеш
        if (p.id == "ladder") Text("6 нива по 5 дишания · около 3½ мин", color = pl.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        else Text(if (p.special) "Колко рунда" else "Колко време", color = pl.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        if (p.id == "ladder") Unit
        else if (p.special) {
            val r = listOf("2", "3", "4")
            Segments(r.map { "$it рунда" }, r.indexOf(Prefs.whRounds)) { Prefs.whRounds = r[it] }
        } else {
            val d = DURS.filter { it.first != "c4" || Prefs.breathPat == "478" }
            Segments(d.map { it.second }, d.indexOfFirst { it.first == Prefs.breathDur }) { Prefs.breathDur = d[it].first }
        }
    }
    // управление
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Fg.stop, desc = "Спри", enabled = running) { Session.stop() }
        Fab(running, Session.paused) { if (!running) start(p) else Session.togglePause() }
        val fav = Prefs.favs.split(',').contains("b:${p.id}")
        RoundIcon(Fg.heart, fav, "Любимо", tint = if (fav) pl.warm else null) {
            Prefs.favs = (Prefs.favs.split(',').filter { it.isNotBlank() && it != "b:${p.id}" } + if (fav) emptyList() else listOf("b:${p.id}")).joinToString(",")
            Nav.say(if (fav) "Махнато от любими" else "Добавено в любими")
        }
    }
}

@Composable
private fun ColumnScope.BreathSheet() {
    val pl = LocalPal.current
    Eyebrow("Техника")
    Content.patterns.forEach { x ->
        Card(Modifier.fillMaxWidth(), onClick = { Prefs.breathPat = x.id; if (Prefs.breathDur == "c4" && x.id != "478") Prefs.breathDur = "3" }, selected = x.id == Prefs.breathPat, pad = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(x.name, color = pl.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp); Text(x.tag, color = pl.muted, fontFamily = Body, fontSize = 13.sp) }
                Text(x.phases.joinToString(" · ") { secs(it.sec) }, color = pl.warm, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
    if (pattern().special) {
        Eyebrow("Рундове"); ChipRow { listOf("2", "3", "4").forEach { r -> Chip(r, Prefs.whRounds == r) { Prefs.whRounds = r } } }
        Eyebrow("Вдишвания в рунд"); ChipRow { listOf("20", "30", "40").forEach { r -> Chip(r, Prefs.whBreaths == r) { Prefs.whBreaths = r } } }
    } else {
        Eyebrow("Продължителност")
        ChipRow { DURS.filter { it.first != "c4" || Prefs.breathPat == "478" }.forEach { (k, l) -> Chip(l, Prefs.breathDur == k) { Prefs.breathDur = k } } }
    }
    Eyebrow("Картина")
    ChipRow { ANIMS.forEach { (id, nd) -> Chip(nd.first, Prefs.anim == id) { Prefs.anim = id } } }
    if (!pattern().special) ListBox { SwitchRow("Заспиване след дишането", "Гласът отпуска тялото, екранът изгасва сам", Prefs.sleepAfter) { Prefs.sleepAfter = it } }
    InfoLink { Nav.info(pattern().id) }
    Note("Ако ти се завие свят, върни се към нормално дишане. При бременност, високо кръвно или сърдечни проблеми избягвай дългите задържания.")
    Btn("Готово", Modifier.fillMaxWidth()) { Nav.sheet = null }
}

private fun start(p: Pattern) = if (p.special) startWimHof() else if (p.id == "ladder") startLadder() else startBreath(p)

private fun finishTo(done: Boolean, sec: Double, title: String) {
    BreathUi.reset()
    if (done) { DoneUi.set(sec, title); Nav.show("done") }
}

private fun startBreath(p: Pattern) {
    val cl = p.phases.sumOf { it.sec }
    val total = if (Prefs.breathDur == "c4") cl * 4 else maxOf(cl, ((Prefs.breathDur.toDoubleOrNull() ?: 3.0) * 60 / cl).roundToInt() * cl)
    val cycles = (total / cl).roundToInt()
    // при няколко вдишвания подред дробовете се пълнят на стъпала
    val ins = p.phases.count { it.kind.startsWith("in") }
    val steps = when (ins) { 1 -> listOf(1.0); 2 -> listOf(.82, 1.0); 3 -> listOf(.45, .75, 1.0); else -> List(ins) { (it + 1.0) / ins } }
    val b = BreathUi.breath; b.phases = p.phases
    Session.start("breathe", onEnd = { done, sec ->
        if (done && Prefs.sleepAfter) { BreathUi.reset(); Sound.bell(528.0, 3.5); Nav.show("sleep"); startSleep(true) }
        else { finishTo(done, sec, "Дишане ${p.name}"); if (done) { Sound.bell(528.0, 3.5); Session.scope.launch { Voice.say(Content.say["breathDone"] ?: "") } } }
    }) {
        BreathUi.progress = 0f; BreathUi.phase = "Издишай всичко"; BreathUi.phaseSub = "отпусни раменете"; BreathUi.count = ""
        Sound.bell(528.0, 2.5, .15); val intro = launch { Voice.say(Content.say["breathStart"] ?: "") }
        b.set(0.0, 2.4, 0, Session.clock()); Session.sleepFor(2600); intro.join(); Session.sleepFor(300)
        val t0 = Session.clock(); var cyc = 0
        fun el() = (Session.clock() - t0) / 1e9
        while (true) {
            for ((idx, ph) in p.phases.withIndex()) {
                if (idx == 0) { if (el() >= total - .2) return@start true; cyc++; BreathUi.cycle = "Цикъл $cyc от $cycles" }
                val target = when {
                    ph.kind.startsWith("in") -> steps.getOrElse(p.phases.take(idx + 1).count { it.kind.startsWith("in") } - 1) { 1.0 }
                    ph.kind == "hold" -> b.value(Session.clock()).first
                    else -> 0.0
                }
                b.set(target, ph.sec, idx, Session.clock()); BreathUi.phase = phaseName(ph.kind); BreathUi.phaseSub = PHASE_SUB[ph.kind] ?: ""; BreathUi.phaseIdx = idx
                // първите 3 цикъла води гласът; после звуците поемат и стават по-ясни
                val guided = cyc <= 3 && Prefs.voiceOn
                Sound.chime(ph.kind, loud = !guided)
                if (!guided && ph.sec >= 2.5 && ph.kind != "hold") Sound.swell(ph.kind, ph.sec)
                Haptic.breath(if (ph.kind.startsWith("in")) "in" else if (ph.kind.startsWith("out") || ph.kind == "hum") "out" else "hold")
                if (cyc <= 3 && ph.sec >= 2.5) launch { Voice.say(phaseName(ph.kind) + ".") }
                val end = Session.clock() + (ph.sec * 1e9).toLong()
                while (Session.clock() < end) {
                    BreathUi.count = ceil((end - Session.clock()) / 1e9).toInt().coerceAtLeast(1).toString()
                    BreathUi.progress = (el() / total).toFloat().coerceIn(0f, 1f); BreathUi.left = fmt(total - el()) + " остават"
                    Session.gate(); Session.sleepFor(100)
                }
            }
        }
        @Suppress("UNREACHABLE_CODE") true
    }
}

private fun startWimHof() {
    if (!Store.bool("whok", false)) {
        Nav.sheet = {
            Eyebrow("Преди да започнеш"); H2("Дишане по метода на Wim Hof", 24.sp); Lede(Content.wh["warn"] ?: "")
            Btn("Разбирам", Modifier.fillMaxWidth()) { Store.putBool("whok", true); Nav.sheet = null; startWimHof() }
        }
        return
    }
    val rounds = Prefs.whRounds.toIntOrNull() ?: 3; val breaths = Prefs.whBreaths.toIntOrNull() ?: 30
    val b = BreathUi.breath; b.phases = listOf(Phase("in", 1.6), Phase("out", 1.4))
    val results = mutableListOf<Int>()
    Session.start("breathe", onEnd = { done, sec ->
        if (done) {
            val best = maxOf(Store.best("wimhof")?.toInt() ?: 0, results.maxOrNull() ?: 0); Store.setBest("wimhof", best.toDouble())
            DoneUi.extra = "Задръжки: " + results.joinToString(" · ") { fmt(it.toDouble()) } + " · най-добро " + fmt(best.toDouble())
            Sound.bell(528.0, 3.5); Session.scope.launch { Voice.say(Content.wh["done"] ?: "") }
        }
        finishTo(done, sec, "Wim Hof")
    }) {
        BreathUi.phase = "Подготви се"; BreathUi.phaseSub = "седнал или легнал"; val intro = launch { Voice.say(Content.wh["intro"] ?: "") }; Session.sleepFor(3000); intro.join(); Session.sleepFor(500)
        for (r in 1..rounds) {
            if (r > 1) { launch { Voice.say(Content.wh["next"] ?: "") }; Session.sleepFor(2500) }
            BreathUi.cycle = "Рунд $r от $rounds"; BreathUi.progress = (r - 1f) / rounds
            for (i in 1..breaths) {
                BreathUi.phase = "Вдишай"; BreathUi.phaseSub = "дълбоко, докрай"; BreathUi.phaseIdx = 0; BreathUi.count = "$i"; b.set(1.0, 1.6, 0, Session.clock()); Haptic.breath("hold"); Sound.tone(440.0, .4, .04)
                if (i <= 2) launch { Voice.say("Вдишай.") }
                Session.sleepFor(1600)
                BreathUi.phase = "Издишай"; BreathUi.phaseSub = "свободно, без усилие"; BreathUi.phaseIdx = 1; b.set(.15, 1.4, 1, Session.clock()); Sound.tone(330.0, .4, .03); Session.sleepFor(1400)
                BreathUi.progress = ((r - 1) + i / breaths.toFloat() * .6f) / rounds
            }
            launch { Voice.say(Content.wh["last"] ?: "") }; BreathUi.phase = "Издишай и задръж"; BreathUi.phaseSub = ""; b.set(0.0, 2.0, 1, Session.clock()); Session.sleepFor(2500)
            Haptic.breath("out"); BreathUi.phase = "Задръж"; BreathUi.phaseSub = "докосни сферата, когато имаш нужда от въздух"
            val t0 = Session.clock(); val sig = CompletableDeferred<Unit>(); BreathUi.tap = sig; BreathUi.waitingTap = true
            val ticker = launch { while (true) { BreathUi.count = fmt((Session.clock() - t0) / 1e9); BreathUi.left = "задържане"; Session.sleepFor(200) } }
            sig.await(); ticker.cancel(); BreathUi.waitingTap = false
            results.add(((Session.clock() - t0) / 1e9).roundToInt())
            launch { Voice.say(Content.wh["recover"] ?: "") }; BreathUi.phase = "Вдишай и задръж"; BreathUi.phaseSub = "15 секунди"; b.set(1.0, 2.0, 0, Session.clock()); Haptic.breath("in")
            for (s in 15 downTo 1) { BreathUi.count = "$s"; Session.sleepFor(1000) }
            launch { Voice.say(Content.wh["release"] ?: "") }; BreathUi.phase = "Издишай"; BreathUi.phaseSub = ""; b.set(.2, 2.5, 1, Session.clock()); Session.sleepFor(3000)
            BreathUi.progress = r / rounds.toFloat()
        }
        true
    }
}

/** Линията на един цикъл: стъпала при вдишване, плато при задържане, спад при издишване; точката показва къде си. */
@Composable
private fun BreathMap(phases: List<Phase>, idx: Int, f: Float, modifier: Modifier) {
    val pl = LocalPal.current
    val tm = androidx.compose.ui.text.rememberTextMeasurer()
    val ins = phases.count { it.kind.startsWith("in") }
    val steps = when (ins) { 1 -> listOf(1f); 2 -> listOf(.82f, 1f); 3 -> listOf(.45f, .75f, 1f); else -> List(ins) { (it + 1f) / ins } }
    androidx.compose.foundation.Canvas(modifier) {
        val total = phases.sumOf { it.sec }.toFloat(); val top = 18.dp.toPx(); val bot = size.height - 4.dp.toPx()
        fun y(v: Float) = bot - (bot - top) * v
        // всяка фаза: x0, x1, от, до; при глътки първо изкачване, после кратко плато (стъпало)
        val segs = ArrayList<FloatArray>(); var lv = 0f; var acc = 0f; var k = 0
        phases.forEach { ph ->
            val to = when { ph.kind.startsWith("in") -> steps.getOrElse(k++) { 1f }; ph.kind == "hold" -> lv; else -> 0f }
            val x0 = size.width * acc / total; acc += ph.sec.toFloat(); val x1 = size.width * acc / total
            segs += floatArrayOf(x0, x1, lv, to, if (ins > 1 && ph.kind.startsWith("in")) 1f else 0f); lv = to
        }
        fun at(i: Int, f: Float): androidx.compose.ui.geometry.Offset {
            val g = segs[i]; val x = g[0] + (g[1] - g[0]) * f
            val u = if (g[4] > 0f) (f / .6f).coerceAtMost(1f) else f
            return androidx.compose.ui.geometry.Offset(x, y(g[2] + (g[3] - g[2]) * ease(u.toDouble()).toFloat()))
        }
        val pts = ArrayList<androidx.compose.ui.geometry.Offset>()
        segs.indices.forEach { i -> val n = if (segs[i][4] > 0f) 12 else 16; for (j in (if (i == 0) 0 else 1)..n) pts += at(i, j / n.toFloat()) }
        val path = androidx.compose.ui.graphics.Path().apply { pts.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
        drawPath(path, pl.ink.copy(alpha = .22f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        // надписи
        phases.forEachIndexed { i, ph ->
            val x0 = segs[i][0]; val x1 = segs[i][1]
            if (x1 - x0 > 26.dp.toPx()) {
                val label = if (ins > 1 && ph.kind.startsWith("in")) "глътка" else if (ph.kind == "hum") "бръмчене" else (Content.phaseName[ph.kind] ?: ph.kind).substringBefore(' ').lowercase()
                val r = tm.measure(label, androidx.compose.ui.text.TextStyle(color = if (i == idx) pl.accent else pl.muted, fontSize = 11.sp, fontFamily = Body))
                drawText(r, topLeft = androidx.compose.ui.geometry.Offset((x0 + x1) / 2 - r.size.width / 2, y(maxOf(segs[i][2], segs[i][3])) - r.size.height - 2.dp.toPx()))
            }
        }
        // точката
        val dotAt = if (idx < 0) at(0, 0f) else at(idx, f)
        val px = dotAt.x; val py = dotAt.y
        if (idx >= 0) {
            val done = androidx.compose.ui.graphics.Path(); var first = true
            for (i in 0..idx) { val n = 16; for (j in 0..n) { val q = at(i, if (i == idx) f * j / n else j / n.toFloat()); if (first) { done.moveTo(q.x, q.y); first = false } else done.lineTo(q.x, q.y) } }
            drawPath(done, pl.accent, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        drawCircle(pl.accent.copy(alpha = .25f), 9.dp.toPx(), androidx.compose.ui.geometry.Offset(px.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx()), py))
        drawCircle(pl.accent, 5.dp.toPx(), androidx.compose.ui.geometry.Offset(px.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx()), py))
    }
}

/** Стълба: вдишване и издишване по 1…6 секунди, по 5 дишания на ниво. */
private fun startLadder() {
    val reps = 5; val total = (1..6).sumOf { it * 2.0 * reps }
    val b = BreathUi.breath
    Session.start("breathe", onEnd = { done, sec ->
        finishTo(done, sec, "Стълба"); if (done) { Sound.bell(528.0, 3.5); Session.scope.launch { Voice.say(Content.say["breathDone"] ?: "") } }
    }) {
        BreathUi.progress = 0f; BreathUi.phase = "Издишай всичко"; BreathUi.phaseSub = "отпусни раменете"; BreathUi.count = ""
        Sound.bell(528.0, 2.5, .15); val intro = launch { Voice.say(Content.say["breathStart"] ?: "") }
        b.set(0.0, 2.4, 0, Session.clock()); Session.sleepFor(2600); intro.join(); Session.sleepFor(300)
        val t0 = Session.clock(); fun el() = (Session.clock() - t0) / 1e9
        for (lv in 1..6) {
            val phases = listOf(Phase("in", lv.toDouble()), Phase("out", lv.toDouble())); b.phases = phases
            launch { Voice.say(Content.say["lad$lv"] ?: "") }; Sound.bell(660.0, 1.6, .12)
            for (r in 1..reps) {
                BreathUi.cycle = "Ниво $lv · $r от $reps"
                for ((idx, ph) in phases.withIndex()) {
                    b.set(if (idx == 0) 1.0 else 0.0, ph.sec, idx, Session.clock())
                    BreathUi.phase = phaseName(ph.kind); BreathUi.phaseSub = "$lv с"; BreathUi.phaseIdx = idx
                    Sound.chime(ph.kind, loud = lv > 1 || !Prefs.voiceOn)
                    if (ph.sec >= 2.5) Sound.swell(ph.kind, ph.sec)
                    Haptic.breath(if (idx == 0) "in" else "out")
                    val end = Session.clock() + (ph.sec * 1e9).toLong()
                    while (Session.clock() < end) {
                        BreathUi.count = ceil((end - Session.clock()) / 1e9).toInt().coerceAtLeast(1).toString()
                        BreathUi.progress = (el() / total).toFloat().coerceIn(0f, 1f); BreathUi.left = fmt(total - el()) + " остават"
                        Session.gate(); Session.sleepFor(100)
                    }
                }
            }
        }
        true
    }
}
