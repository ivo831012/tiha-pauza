package bg.tihapauza.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import bg.tihapauza.app.audio.Ambient
import bg.tihapauza.app.audio.Sound
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Meditation
import bg.tihapauza.app.data.Prefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object MedUi {
    var progress by mutableStateOf(0f)
    var time by mutableStateOf("")
    var state by mutableStateOf("минути")
    var prompt by mutableStateOf("")
}

private fun med() = Content.meditations.firstOrNull { it.id == Prefs.medType } ?: Content.meditations.first()

private fun promptAt(m: Meditation, el: Double, total: Double): String = when (m.id) {
    "body" -> m.seq[minOf(m.seq.size - 1, (el / (total / m.seq.size)).toInt())]
    "metta" -> { val g = m.groups[minOf(3, (el / (total / 4)).toInt())]; g[1 + ((el / 15).toInt() % 4)] }
    "silence" -> if (el < 20) m.prompts.first() else ""
    else -> { val k = (el / 45).toInt(); if (el.toInt() % 45 < 25) m.prompts[k % m.prompts.size] else "" }
}

@Composable
fun ColumnScope.MeditateScreen() {
    val p = LocalPal.current
    val m = med()
    val running = Session.active == "medit"
    val total = (Prefs.medDur.toIntOrNull() ?: 5) * 60.0
    if (!running && MedUi.time.isEmpty()) { MedUi.time = fmt(total) }
    AnimatedVisibility(!running, enter = fadeIn(), exit = fadeOut()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Eyebrow("Медитация"); H1("Седни удобно")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.press(RoundedCornerShape(999.dp)) { Nav.sheet = { MedSheet() } }.background(p.surface).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    B("${m.name} · ${Prefs.medDur} мин"); Spacer(Modifier.width(8.dp)); Icon(Ic.down, null, tint = p.muted, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(10.dp)); InfoLink { Nav.info(m.id) }
            }
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        val prog by animateFloatAsState(if (running) MedUi.progress else 0f, tween(500), label = "ring")
        val breathe = rememberInfiniteTransition(label = "b").animateFloat(.85f, 1.15f, infiniteRepeatable(tween(5000), RepeatMode.Reverse), label = "s")
        Box(Modifier.widthIn(max = 280.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2 - 8.dp.toPx()
                if (running) drawCircle(Brush.radialGradient(listOf(p.accentSoft, p.accentSoft.copy(alpha = 0f))), r * .6f * breathe.value)
                drawCircle(p.line, r, style = Stroke(3.dp.toPx()))
                drawArc(p.accent, -90f, 360f * prog, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (running) MedUi.time else fmt(total), color = p.ink, fontFamily = Display, fontWeight = FontWeight(300), fontSize = 40.sp, style = numStyle)
                Text(if (running) MedUi.state else "минути", color = p.muted, fontFamily = Body, fontSize = 13.sp)
            }
        }
        AnimatedContent(if (running || MedUi.prompt.isNotEmpty()) MedUi.prompt else m.desc, transitionSpec = { fadeIn(tween(800)) togetherWith fadeOut(tween(600)) }, label = "prompt") { t ->
            Text(t, color = p.ink, fontFamily = Body, fontSize = 17.sp, lineHeight = 26.sp, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 340.dp).heightIn(min = 84.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            RoundIcon(Ic.voice, Prefs.voiceOn, "Глас") { Prefs.voiceOn = !Prefs.voiceOn; if (!Prefs.voiceOn) Voice.hush() }
            Fab(running) { if (running) Session.stop() else startMed(m, total) }
            RoundIcon(Ic.bell, Prefs.sound, "Камбанки") { Prefs.sound = !Prefs.sound }
        }
    }
}

@Composable
private fun ColumnScope.MedSheet() {
    val p = LocalPal.current
    Eyebrow("Вид")
    Content.meditations.forEach { x ->
        Card(Modifier.fillMaxWidth(), onClick = { Prefs.medType = x.id; MedUi.prompt = "" }, selected = x.id == Prefs.medType, pad = 14.dp) {
            Column { B(x.name); Text(x.desc, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp) }
        }
    }
    Eyebrow("Минути"); ChipRow { listOf("3", "5", "10", "15", "20").forEach { d -> Chip(d, Prefs.medDur == d) { Prefs.medDur = d } } }
    Eyebrow("Фонов звук"); ChipRow { (listOf("" to "Без") + Ambient.sounds).forEach { (id, n) -> Chip(n, Prefs.medBg == id) { Prefs.medBg = id } } }
    ListBox {
        SwitchRow("Камбанка на всеки 5 минути", checked = Prefs.medInterval) { Prefs.medInterval = it }
        SwitchRow("Напътствия на екрана", checked = Prefs.medText) { Prefs.medText = it }
    }
    Btn("Готово", Modifier.fillMaxWidth()) { Nav.sheet = null }
}

private fun startMed(m: Meditation, total: Double) {
    if (Prefs.medBg.isNotEmpty()) { Ambient.setVolume(.4f); Ambient.play(Prefs.medBg) }
    Session.start("medit", onEnd = { done, _ ->
        if (Ambient.playing.value == Prefs.medBg && Prefs.medBg.isNotEmpty()) Ambient.fadeOut(8.0)
        if (done) {
            MedUi.progress = 1f; MedUi.time = "00:00"; MedUi.state = "приключи"
            MedUi.prompt = "Отвори бавно очи. Раздвижи пръстите. Не бързай да ставаш."
            Sound.bell(432.0, 4.0, .25)
            Session.scope.launch { delay(2200); Sound.bell(432.0, 4.0, .2); delay(2200); Sound.bell(432.0, 5.0, .15) }
            Session.scope.launch { delay(1500); Voice.say(Content.medOutro) }
        } else { MedUi.progress = 0f; MedUi.prompt = "" }
    }) {
        MedUi.state = "остават"; MedUi.progress = 0f; Sound.bell(432.0, 4.0, .25)
        val first = promptAt(m, 0.0, total); var spoken = first; var lastG = 0; var lastBell = 0
        launch { delay(1500); Voice.say(if (m.id == "silence") listOf(m.intro) else listOf(m.intro, first)) }
        val t0 = System.nanoTime()
        while (true) {
            val el = (System.nanoTime() - t0) / 1e9
            if (el >= total) return@start true
            MedUi.time = fmt(total - el); MedUi.progress = (el / total).toFloat()
            val bIdx = (el / 300).toInt(); if (Prefs.medInterval && bIdx > lastBell && total - el > 30) { lastBell = bIdx; Sound.bell(432.0, 3.0, .15) }
            val pr = promptAt(m, el, total); val gi = minOf(3, (el / (total / 4)).toInt())
            MedUi.prompt = if (!Prefs.medText) "" else if (m.id == "metta" && pr.isNotEmpty()) "Пожелание ${m.groups[gi][0]}:\n$pr" else pr
            if (pr.isNotEmpty() && pr != spoken && el > 14) {
                spoken = pr
                if (m.id == "metta" && gi != lastG) { lastG = gi; launch { Voice.say(listOf(Content.mettaSay[gi], pr)) } }
                else if (m.id != "silence") launch { Voice.say(pr) }
            }
            delay(250)
        }
        @Suppress("UNREACHABLE_CODE") true
    }
}
