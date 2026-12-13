package bg.tihapauza.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Ambient
import bg.tihapauza.app.audio.Haptic
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

/* ---------- таймер за фоновите звуци ---------- */

object AmbTimer {
    var endAt by mutableLongStateOf(0L)
        private set
    private var job: Job? = null
    /** Заглушава звука след `min` минути (0 = без таймер), после вика `then`. */
    fun set(min: Int, then: () -> Unit = {}) {
        job?.cancel(); endAt = 0L
        if (min <= 0) return
        endAt = System.currentTimeMillis() + min * 60_000L
        job = Session.scope.launch {
            delay(min * 60_000L)
            Ambient.fadeOut(15.0) { Session.scope.launch { endAt = 0L; Session.keepAlive(false); then() } }
        }
    }
    fun cancel() { job?.cancel(); endAt = 0L }
}

fun playAmbient(id: String, vol: Float = Prefs.sndVol.toFloatOrNull() ?: .6f) { Ambient.setVolume(vol); Ambient.play(id); Session.keepAlive(true) }
fun stopAmbient() { AmbTimer.cancel(); Ambient.stop(); Session.keepAlive(false) }

private val TIMERS = listOf("0" to "Без", "10" to "10 мин", "20" to "20 мин", "30" to "30 мин", "60" to "1 час")

/** Фонови звуци с таймер. */
@Composable
fun ColumnScope.SoundsScreen() {
    val p = LocalPal.current
    val playing = Ambient.playing.value
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    TopBar("Фонови звуци", "Създават се в телефона, без интернет", action = Ic.info) { Nav.info("sounds") }
    Ambient.sounds.chunked(2).forEachIndexed { r, row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEachIndexed { c, (id, name) ->
                val on = playing == id; val col = p.tiles[(r * 2 + c + 1) % p.tiles.size]
                Box(Modifier.weight(1f).height(120.dp).press(RoundedCornerShape(24.dp)) {
                    if (on) stopAmbient() else { playAmbient(id); AmbTimer.set(Prefs.sndTimer.toIntOrNull() ?: 0) }
                }.background(if (on) col else col.copy(alpha = .35f))) {
                    Column(Modifier.padding(16.dp)) {
                        Text(name, color = p.tileInk, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text(if (on) "свири" else "докосни", color = p.tileInk.copy(alpha = .65f), fontFamily = Body, fontSize = 12.sp)
                    }
                    Box(Modifier.align(Alignment.BottomEnd).padding(14.dp).size(40.dp).clip(CircleShape).background(p.tileInk), contentAlignment = Alignment.Center) {
                        Icon(if (on) Fg.pause else Fg.play, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
    Eyebrow("Сила")
    val vol = Prefs.sndVol.toFloatOrNull() ?: .6f
    Slider(vol, { Prefs.sndVol = ((it * 20).roundToInt() / 20f).toString(); Ambient.setVolume(it) }, valueRange = .05f..1f,
        colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line))
    Eyebrow("Изключи след")
    ChipRow { TIMERS.forEach { (m, l) -> Chip(l, Prefs.sndTimer == m) { Prefs.sndTimer = m; if (playing != null) AmbTimer.set(m.toInt()) } } }
    if (playing != null && AmbTimer.endAt > 0) Text("спира след ${fmt((AmbTimer.endAt - now) / 1000.0)}", color = p.muted, fontFamily = Body, fontSize = 13.sp, style = numStyle)
}

/* ---------- заспиване ---------- */

object SleepUi {
    val breath = BreathState()
    var phase by mutableStateOf("")
    var count by mutableStateOf("")
    /** Екранът свети само в първите два цикъла; после може да изгасне. */
    var keepScreen by mutableStateOf(true)
}
private val SLEEP_PATS = listOf("478", "ext", "coh", "box")
private val SLEEP_LENS = listOf("c4" to "4 цикъла", "3" to "3 мин", "5" to "5 мин", "10" to "10 мин")

@Composable
fun ColumnScope.SleepScreen() {
    val p = LocalPal.current
    val running = Session.active == "sleep"
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { now = it } }
    TopBar("Заспиване", "Лека нощ", action = Ic.info) { Nav.info("sleep") }
    if (!running) {
        Lede("Легни, натисни бутона и остави телефона. Дишаш, после гласът отпуска тялото, екранът изгасва сам, звукът затихва и приложението се затваря.", size = 14.sp)
        Eyebrow("Дишане")
        ChipRow { SLEEP_PATS.forEach { id -> val x = Content.patterns.firstOrNull { it.id == id } ?: return@forEach; Chip(x.name, Prefs.sleepPat == id) { Prefs.sleepPat = id } } }
        ChipRow { SLEEP_LENS.forEach { (k, l) -> Chip(l, Prefs.sleepLen == k) { Prefs.sleepLen = k } } }
        ListBox { SwitchRow("Отпускане на тялото след дишането", "Около 3 минути, с все по-тих глас", Prefs.sleepScan) { Prefs.sleepScan = it } }
        Eyebrow("Фонов звук")
        ChipRow { (listOf("" to "Без") + Ambient.sounds).forEach { (id, n) -> Chip(n, Prefs.sleepSnd == id) { Prefs.sleepSnd = id } } }
        if (Prefs.sleepSnd.isNotEmpty()) {
            Eyebrow("Звукът спира след")
            ChipRow { listOf("10", "20", "30", "45").forEach { m -> Chip("$m мин", Prefs.sleepMin == m) { Prefs.sleepMin = m } } }
        }
    }
    val b = SleepUi.breath.value(if (now == 0L) System.nanoTime() else Session.clock()).first.toFloat()
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val s = minOf(maxWidth, if (running) 340.dp else 220.dp)
        BreathSphere(b, 0f, SleepUi.count, SleepUi.phase.ifEmpty { if (running) "почивай" else "готов?" }, Modifier.size(s))
    }
    Text(SleepUi.phase.ifEmpty { " " }, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Fab(running) { if (running) { Session.stop(); Nav.dim = 0f; stopAmbient() } else startSleep(false) }
    }
}

/** Заспиване; `skipBreath` – направо към отпускането (след дишане от раздела „Дишане“). */
fun startSleep(skipBreath: Boolean) {
    val pat = Content.patterns.firstOrNull { it.id == Prefs.sleepPat } ?: Content.patterns.first()
    if (Prefs.sleepSnd.isNotEmpty()) playAmbient(Prefs.sleepSnd, .45f)
    SleepUi.keepScreen = true
    Session.start("sleep", onEnd = { done, _ ->
        SleepUi.phase = ""; SleepUi.count = ""
        if (!done) { Nav.dim = 0f; stopAmbient() }
        else {
            // звукът затихва след избраното време, после приложението се затваря
            if (Ambient.playing.value != null) AmbTimer.set(Prefs.sleepMin.toIntOrNull() ?: 20) { Nav.exitApp() }
            else Session.scope.launch { delay(20_000); if (Session.active == null) Nav.exitApp() }
        }
    }) {
        val st = SleepUi.breath; st.phases = pat.phases
        if (!skipBreath) {
            val cl = pat.phases.sumOf { it.sec }
            val cycles = if (Prefs.sleepLen == "c4") 4 else maxOf(1, ((Prefs.sleepLen.toDoubleOrNull() ?: 3.0) * 60 / cl).roundToInt())
            launch { Voice.say("Лягаш удобно и оставяш телефона до себе си.") }; Session.sleepFor(4000)
            for (c in 0 until cycles) {
                for ((j, ph) in pat.phases.withIndex()) {
                    SleepUi.phase = Content.phaseName[ph.kind] ?: ""
                    st.set(when { ph.kind.startsWith("in") -> 1.0; ph.kind == "hold" -> st.value(Session.clock()).first; else -> 0.0 }, ph.sec, j, Session.clock())
                    if (c < 2 && ph.sec >= 2.5) launch { Voice.say(SleepUi.phase + ".", if (c > 0) .7f else 1f) }
                    Haptic.breath(if (ph.kind.startsWith("in")) "in" else if (ph.kind == "hold") "hold" else "out")
                    bg.tihapauza.app.audio.Sound.chime(ph.kind, soft = true)
                    val end = Session.clock() + (ph.sec * 1e9).toLong()
                    while (Session.clock() < end) { SleepUi.count = ceil((end - Session.clock()) / 1e9).toInt().coerceAtLeast(1).toString(); Session.sleepFor(100) }
                }
                if (c == 1) SleepUi.keepScreen = false
            }
        }
        SleepUi.keepScreen = false
        SleepUi.phase = ""; SleepUi.count = ""; st.set(.2, 3.0, 0, Session.clock()); Nav.dim = .7f
        if (Prefs.sleepScan) for ((i, t) in Content.sleepScan.withIndex()) {
            launch { Voice.say(t, maxOf(.3f, .9f - i * .12f)) }; Nav.dim = minOf(.97f, .7f + i * .05f); Session.sleepFor(30_000)
        }
        launch { Voice.say(Content.sleepEnd, .3f) }; Nav.dim = .97f; Session.sleepFor(4000)
        true
    }
}
