package bg.tihapauza.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import bg.tihapauza.app.data.Pattern
import bg.tihapauza.app.data.Phase
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Store
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Видимото състояние на дишането (запазва се при смяна на екрана). */
object BreathUi {
    val breath = BreathState()
    var phase by mutableStateOf("Готов ли си?")
    var count by mutableStateOf("")
    var progress by mutableStateOf(0f)
    var left by mutableStateOf("")
    var tap: CompletableDeferred<Unit>? = null
    var waitingTap by mutableStateOf(false)
    fun reset(done: Boolean, msg: String = "") {
        breath.running = false; count = ""; waitingTap = false; tap = null
        phase = if (done) "Браво" else "Готов ли си?"; left = if (done) msg.ifEmpty { "Забележи как се чувстваш сега." } else ""
        if (!done) progress = 0f
    }
}

private val DURS = listOf("1" to "1 мин", "c4" to "4 цикъла", "3" to "3 мин", "5" to "5 мин", "10" to "10 мин")
fun fmt(sec: Double): String { val s = ceil(sec.coerceAtLeast(0.0)).toInt(); return "%02d:%02d".format(s / 60, s % 60) }

private fun pattern() = Content.patterns.firstOrNull { it.id == Prefs.breathPat } ?: Content.patterns.first()
private fun durLabel(p: Pattern) = if (p.special) "${Prefs.whRounds} рунда × ${Prefs.whBreaths}" else DURS.firstOrNull { it.first == Prefs.breathDur }?.second ?: "3 мин"

@Composable
fun ColumnScope.BreatheScreen() {
    val pl = LocalPal.current
    val p = pattern()
    val running = Session.active == "breathe"
    if (!running && BreathUi.breath.phases != p.phases) BreathUi.breath.phases = p.phases
    AnimatedVisibility(!running, enter = fadeIn(), exit = fadeOut()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Eyebrow("Дишане"); H1(p.tag)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.press(RoundedCornerShape(999.dp)) { Nav.sheet = { BreathSheet() } }.background(pl.surface).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    B("${p.name} · ${durLabel(p)}"); Spacer(Modifier.width(8.dp)); Icon(Ic.down, null, tint = pl.muted, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(10.dp)); InfoLink { Nav.info(p.id) }
            }
        }
    }
    Column(Modifier.fillMaxWidth().let { m -> if (BreathUi.waitingTap) m.clickable(remember { MutableInteractionSource() }, null) { BreathUi.tap?.complete(Unit) } else m },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BreathCanvas(Prefs.anim, BreathUi.breath, Modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.height(78.dp)) {
            Text(BreathUi.phase, color = pl.ink, fontFamily = Display, fontWeight = FontWeight(300), fontSize = 21.sp, textAlign = TextAlign.Center)
            Text(BreathUi.count, color = pl.accent, fontFamily = Display, fontWeight = FontWeight(300), fontSize = 36.sp, style = numStyle)
        }
        val prog by animateFloatAsState(BreathUi.progress, label = "prog")
        Box(Modifier.widthIn(max = 280.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp)).background(pl.line)) {
            Box(Modifier.fillMaxWidth(prog).fillMaxHeight().background(pl.accent))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            RoundIcon(Ic.voice, Prefs.voiceOn, "Глас") { Prefs.voiceOn = !Prefs.voiceOn; if (!Prefs.voiceOn) Voice.hush(); Nav.say(if (Prefs.voiceOn) "Гласът е включен" else "Гласът е изключен") }
            Fab(running) { if (running) Session.stop() else if (p.special) startWimHof() else startBreath(p) }
            RoundIcon(Ic.vib, Prefs.vib, "Вибрация") { Prefs.vib = !Prefs.vib; if (Prefs.vib) Haptic.breath("in"); Nav.say(if (Prefs.vib) "Вибрацията е включена" else "Вибрацията е изключена") }
        }
        Text(BreathUi.left, color = pl.muted, fontFamily = Body, fontSize = 13.sp, style = numStyle, textAlign = TextAlign.Center)
        if (!running) Lede(p.desc, center = true, size = 13.sp)
    }
    if (!running) Note("Ако ти се завие свят, върни се към нормално дишане. При бременност, високо кръвно или сърдечни проблеми избягвай дългите задържания.")
}

@Composable
private fun ColumnScope.BreathSheet() {
    val pl = LocalPal.current
    Eyebrow("Техника")
    Content.patterns.forEach { x ->
        Card(Modifier.fillMaxWidth(), onClick = { Prefs.breathPat = x.id; if (Prefs.breathDur == "c4" && x.id != "478") Prefs.breathDur = "3" }, selected = x.id == Prefs.breathPat, pad = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { B(x.name); Text(x.tag, color = pl.muted, fontFamily = Body, fontSize = 13.sp) }
                Text(x.phases.joinToString(" · ") { (if (it.sec % 1.0 == 0.0) it.sec.toInt().toString() else it.sec.toString().replace('.', ',')) }, color = pl.accent, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
    Btn("Готово", Modifier.fillMaxWidth()) { Nav.sheet = null }
}

private fun phaseName(k: String) = Content.phaseName[k] ?: k

private fun startBreath(p: Pattern) {
    val cl = p.phases.sumOf { it.sec }
    val total = if (Prefs.breathDur == "c4") cl * 4 else maxOf(cl, ((Prefs.breathDur.toDoubleOrNull() ?: 3.0) * 60 / cl).roundToInt() * cl)
    val hasIn2 = p.phases.any { it.kind == "in2" }
    val b = BreathUi.breath; b.phases = p.phases
    Session.start("breathe", onEnd = { done, _ -> BreathUi.reset(done); if (done) { Sound.bell(528.0, 3.5); Session.scope.launch { Voice.say(Content.say["breathDone"] ?: "") } } }) {
        BreathUi.progress = 0f; BreathUi.phase = "Издишай всичко"; BreathUi.count = ""
        Sound.bell(528.0, 2.5, .15); launch { Voice.say(Content.say["breathStart"] ?: "") }
        b.set(0.0, 2.4, 0); delay(2600)
        val t0 = System.nanoTime(); var cyc = 0
        fun el() = (System.nanoTime() - t0) / 1e9
        while (true) {
            for ((idx, ph) in p.phases.withIndex()) {
                if (idx == 0) { if (el() >= total - .2) return@start true; cyc++ }
                val target = when (ph.kind) { "in" -> if (hasIn2) .82 else 1.0; "in2" -> 1.0; "hold" -> b.value(System.nanoTime()).first; else -> 0.0 }
                b.set(target, ph.sec, idx); BreathUi.phase = phaseName(ph.kind)
                Sound.tone(if (ph.kind.startsWith("in")) 440.0 else if (ph.kind == "hold") 392.0 else 330.0, .6, .05)
                Haptic.breath(if (ph.kind == "in") "in" else if (ph.kind.startsWith("out")) "out" else "hold")
                if (cyc <= 3 && ph.sec >= 2.5) launch { Voice.say(phaseName(ph.kind) + ".") }
                val end = System.nanoTime() + (ph.sec * 1e9).toLong()
                while (System.nanoTime() < end) {
                    BreathUi.count = ceil((end - System.nanoTime()) / 1e9).toInt().coerceAtLeast(1).toString()
                    BreathUi.progress = (el() / total).toFloat().coerceIn(0f, 1f); BreathUi.left = "остават " + fmt(total - el())
                    delay(100)
                }
            }
        }
        @Suppress("UNREACHABLE_CODE") true
    }
}

private fun startWimHof() {
    if (!Store.bool("whok", false)) {
        Nav.sheet = {
            Eyebrow("Преди да започнеш"); H2("Дишане по метода на Wim Hof"); Lede(Content.wh["warn"] ?: "")
            Btn("Разбирам", Modifier.fillMaxWidth()) { Store.putBool("whok", true); Nav.sheet = null; startWimHof() }
        }
        return
    }
    val rounds = Prefs.whRounds.toIntOrNull() ?: 3; val breaths = Prefs.whBreaths.toIntOrNull() ?: 30
    val b = BreathUi.breath; b.phases = listOf(Phase("in", 1.6), Phase("out", 1.4))
    val results = mutableListOf<Int>()
    Session.start("breathe", onEnd = { done, _ ->
        if (done) {
            val best = maxOf(Store.best("wimhof")?.toInt() ?: 0, results.maxOrNull() ?: 0); Store.setBest("wimhof", best.toDouble())
            BreathUi.reset(true, "Задръжки: " + results.joinToString(" · ") { fmt(it.toDouble()) } + " · най-добро " + fmt(best.toDouble()))
            Sound.bell(528.0, 3.5); Session.scope.launch { Voice.say(Content.wh["done"] ?: "") }
        } else BreathUi.reset(false)
    }) {
        BreathUi.phase = "Подготви се"; launch { Voice.say(Content.wh["intro"] ?: "") }; delay(5000)
        for (r in 1..rounds) {
            if (r > 1) { launch { Voice.say(Content.wh["next"] ?: "") }; delay(2500) }
            BreathUi.left = "Рунд $r от $rounds"; BreathUi.progress = (r - 1f) / rounds
            for (i in 1..breaths) {
                BreathUi.phase = "Вдишай"; BreathUi.count = "$i"; b.set(1.0, 1.6, 0); Haptic.breath("hold"); Sound.tone(440.0, .4, .04)
                if (i <= 2) launch { Voice.say("Вдишай.") }
                delay(1600)
                BreathUi.phase = "Издишай"; b.set(.15, 1.4, 1); Sound.tone(330.0, .4, .03); delay(1400)
            }
            launch { Voice.say(Content.wh["last"] ?: "") }; BreathUi.phase = "Издишай и задръж"; b.set(0.0, 2.0, 1); delay(2500)
            Haptic.breath("out"); BreathUi.phase = "Задръж"; BreathUi.left = "Докосни екрана, когато имаш нужда от въздух"
            val t0 = System.nanoTime(); val sig = CompletableDeferred<Unit>(); BreathUi.tap = sig; BreathUi.waitingTap = true
            val ticker = launch { while (true) { BreathUi.count = fmt((System.nanoTime() - t0) / 1e9); delay(200) } }
            sig.await(); ticker.cancel(); BreathUi.waitingTap = false
            results.add(((System.nanoTime() - t0) / 1e9).roundToInt())
            launch { Voice.say(Content.wh["recover"] ?: "") }; BreathUi.phase = "Вдишай и задръж"; b.set(1.0, 2.0, 0); Haptic.breath("in")
            for (s in 15 downTo 1) { BreathUi.count = "$s"; delay(1000) }
            launch { Voice.say(Content.wh["release"] ?: "") }; BreathUi.phase = "Издишай"; b.set(.2, 2.5, 1); delay(3000)
        }
        BreathUi.progress = 1f
        true
    }
}
