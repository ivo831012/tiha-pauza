package bg.tihapauza.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Haptic
import bg.tihapauza.app.audio.Sound
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.cos
import kotlin.math.sin

object EyeUi {
    var dir by mutableStateOf("")
    var cue by mutableStateOf("")
    var text by mutableStateOf("")
    var step by mutableStateOf(-1)
    /** true = гимнастика по Норбеков. */
    var nb by mutableStateOf(false)
    val list get() = if (nb) Content.eyesNb else Content.eyes
    var skip: CompletableDeferred<Unit>? = null
}
private val ANIM = setOf("cw", "ccw", "blink", "inf", "infr")
private val DIRS = mapOf("l" to (-74f to 0f), "r" to (74f to 0f), "u" to (0f to -36f), "d" to (0f to 36f), "ul" to (-62f to -30f), "ur" to (62f to -30f), "dl" to (-62f to 30f), "dr" to (62f to 30f))

@Composable
fun ColumnScope.EyesScreen() {
    val p = LocalPal.current
    val running = Session.active == "eyes"
    val mins = (EyeUi.list.sumOf { it.dur } + EyeUi.list.size * 6) / 60
    TopBar("Упражнения за очите", "около ${if (mins < 4) "3½" else "${mins.toInt()}"} минути", action = Fg.sound, actionOn = !Prefs.voiceOn) { Prefs.voiceOn = !Prefs.voiceOn; if (!Prefs.voiceOn) Voice.hush() }
    AnimatedVisibility(!running, enter = fadeIn(), exit = fadeOut()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Segments(listOf("Класически", "По Норбеков"), if (EyeUi.nb) 1 else 0) { EyeUi.nb = it == 1; EyeUi.text = ""; EyeUi.cue = "" }
            H1("Гледай в стаята, не в екрана", 26.sp, 32.sp)
            Lede(if (EyeUi.nb) "Гърбът е изправен, на лицето има лека усмивка. Гласът казва накъде да гледаш. Накрая повтаряш движенията със затворени очи."
                else "Гласът казва накъде да гледаш, а телефонът потрепва при всяка смяна. Главата остава неподвижна, движенията са възможно най-широки.")
            InfoLink { Nav.info(if (EyeUi.nb) "eyesnb" else "eyes") }
        }
    }
    EyeArt(EyeUi.dir, Modifier.widthIn(max = 380.dp).fillMaxWidth().aspectRatio(1.5f).align(Alignment.CenterHorizontally))
    Text(EyeUi.cue.ifEmpty { " " }, color = p.ink, fontFamily = Display, fontWeight = FontWeight(300), fontSize = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text(if (running || EyeUi.text.isNotEmpty()) EyeUi.text else if (EyeUi.nb) "${EyeUi.list.size} стъпки: посоки, диагонали, циферблат, осморка, пеперуда, затворени очи и палминг."
        else "${Content.eyes.size} упражнения: мигане, посоки, кръгове, близо–далеч, поглед надалеч и палминг.",
        color = p.muted, fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp))
    Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        EyeUi.list.indices.forEach { i ->
            val on = i == EyeUi.step; val s by animateFloatAsState(if (on) 1.4f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "d")
            Box(Modifier.size(8.dp).scale(s).clip(CircleShape).background(if (on || i < EyeUi.step) p.accent.copy(alpha = if (on) 1f else .5f) else p.line))
        }
    }
    Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        RoundIcon(Ic.voice, Prefs.voiceOn, "Глас") { Prefs.voiceOn = !Prefs.voiceOn; if (!Prefs.voiceOn) Voice.hush() }
        Fab(running) { if (running) Session.stop() else startEyes() }
        RoundIcon(Ic.skip, false, "Следващо", enabled = running) { EyeUi.skip?.complete(Unit) }
    }
}

@Composable
private fun EyeArt(dir: String, modifier: Modifier) {
    val p = LocalPal.current
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(dir) { if (dir in ANIM) { val t0 = System.nanoTime(); while (true) withFrameNanos { now = it - t0 } } }
    val target = DIRS[dir]?.let { Offset(it.first, it.second) } ?: Offset.Zero
    val off by animateOffsetAsState(target, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessVeryLow), label = "iris")
    val scale by animateFloatAsState(if (dir == "near") 1.18f else if (dir == "far") .86f else 1f, label = "sc")
    val closed = dir == "closed"
    Canvas(modifier) {
        val k = size.width / 300f
        fun o(x: Float, y: Float) = Offset(x * k, y * k)
        val eye = Path().apply { moveTo(24 * k, 100 * k); quadraticTo(150 * k, 6 * k, 276 * k, 100 * k); quadraticTo(150 * k, 194 * k, 24 * k, 100 * k); close() }
        if (closed) {
            val lid = Path().apply { moveTo(24 * k, 100 * k); quadraticTo(150 * k, 158 * k, 276 * k, 100 * k) }
            drawPath(lid, p.muted, style = Stroke(2.5f * k, cap = StrokeCap.Round))
            listOf(o(80f, 128f) to o(70f, 144f), o(150f, 140f) to o(150f, 158f), o(220f, 128f) to o(230f, 144f)).forEach { (a, b) -> drawLine(p.muted, a, b, 2.5f * k, StrokeCap.Round) }
            return@Canvas
        }
        val t = now / 1e9
        val blink = dir == "blink" && (t % 1.4) > 1.26
        if (blink) { drawLine(p.muted, o(24f, 100f), o(276f, 100f), 3f * k, StrokeCap.Round); return@Canvas }
        drawPath(eye, p.surface); drawPath(eye, p.muted, style = Stroke(2f * k))
        if (dir == "inf" || dir == "infr") {
            val trail = Path(); for (i in 0..64) { val a = i * 2 * Math.PI / 64; val pt = o(150f + (sin(a) * 70).toFloat(), 100f + (sin(2 * a) * 26).toFloat()); if (i == 0) trail.moveTo(pt.x, pt.y) else trail.lineTo(pt.x, pt.y) }
            drawPath(trail, p.accent.copy(alpha = .25f), style = Stroke(2f * k, cap = StrokeCap.Round))
        }
        val c = when (dir) {
            "cw", "ccw" -> { val a = -Math.PI / 2 + (if (dir == "cw") 1 else -1) * t * 2 * Math.PI / 5; Offset((cos(a) * 64).toFloat(), (sin(a) * 32).toFloat()) }
            // легнала осморка (лемниската), една обиколка за 6 секунди
            "inf", "infr" -> { val a = (if (dir == "inf") 1 else -1) * t * 2 * Math.PI / 6; Offset((sin(a) * 70).toFloat(), (sin(2 * a) * 26).toFloat()) }
            else -> off
        }
        clipPath(eye) {
            val ctr = o(150f + c.x, 100f + c.y)
            drawCircle(p.accent, 44 * k * scale, ctr); drawCircle(p.bg, 19 * k * scale, ctr)
            drawCircle(p.accent2, 6 * k, Offset(ctr.x - 13 * k, ctr.y - 13 * k))
        }
        if (dir == "far") { val r = (70 + 40 * ((t % 2.6) / 2.6)).toFloat(); drawCircle(p.accent.copy(alpha = (.6f * (1 - ((t % 2.6) / 2.6))).toFloat()), r * k, o(150f, 100f), style = Stroke(1.5f * k)) }
    }
    if (dir == "far") LaunchedEffect(Unit) { val t0 = System.nanoTime(); while (true) withFrameNanos { now = it - t0 } }
}

private fun startEyes() {
    Session.start("eyes", onEnd = { done, _ ->
        EyeUi.dir = ""; EyeUi.step = -1; EyeUi.skip = null
        EyeUi.cue = if (done) "Готово" else ""; EyeUi.text = if (done) "Премигай няколко пъти и се върни към работа." else ""
        if (done) { Sound.bell(528.0, 3.0); Session.scope.launch { Voice.say(Content.say["eyesDone"] ?: "") } }
    }) {
        for ((i, s) in EyeUi.list.withIndex()) {
            EyeUi.step = i; EyeUi.dir = ""; EyeUi.cue = s.name; EyeUi.text = s.say
            if (i > 0) Sound.bell(660.0, 1.4, if (Prefs.voiceOn) .12 else .3)
            val skip = CompletableDeferred<Unit>(); EyeUi.skip = skip
            val intro = launch { if (Prefs.voiceOn) { Voice.say(listOf(s.name + ".", s.say)); delay(300) } else delay(4500) }
            val skipped = withTimeoutOrNull(60_000) { kotlinx.coroutines.selects.select<Boolean> { intro.onJoin { false }; skip.onAwait { true } } } ?: false
            intro.cancel()
            if (!skipped) {
                val c0 = s.cues.first().at
                val cues = launch {
                    var last = c0
                    for (c in s.cues) {
                        delay(((c.at - last) * 1000).toLong()); last = c.at
                        EyeUi.dir = c.dir; Haptic.cue()
                        c.say?.let { EyeUi.cue = it; launch { Voice.say(it) } }
                    }
                }
                withTimeoutOrNull(((s.dur - c0) * 1000).toLong()) { skip.await() }
                cues.cancel()
            }
            Voice.hush()
        }
        true
    }
}
