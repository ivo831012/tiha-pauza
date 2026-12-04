package bg.tihapauza.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Ambient
import bg.tihapauza.app.audio.Sound
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Meditation
import bg.tihapauza.app.data.Prefs
import kotlinx.coroutines.launch

object MedUi {
    var progress by mutableStateOf(0f)
    var elapsed by mutableStateOf(0.0)
    var prompt by mutableStateOf("")
    var rewind = 0L
}

private fun med() = Content.meditations.firstOrNull { it.id == Prefs.medType } ?: Content.meditations.first()
private val TAGS = mapOf("breaths" to "за фокус", "body" to "за сън", "metta" to "за доброта", "silence" to "в тишина")
/** Височините на лентите от дизайна (46 ленти). */
private val BARS = intArrayOf(10, 24, 29, 23, 14, 11, 12, 22, 35, 41, 36, 19, 22, 40, 46, 40, 26, 12, 16, 14, 13, 20, 19, 12, 29, 44, 48, 40, 22, 19, 33, 36, 29, 18, 11, 11, 20, 30, 34, 27, 10, 31, 46, 49, 30, 22)

private fun promptAt(m: Meditation, el: Double, total: Double): String = when (m.id) {
    "body" -> m.seq[minOf(m.seq.size - 1, (el / (total / m.seq.size)).toInt())]
    "metta" -> { val g = m.groups[minOf(3, (el / (total / 4)).toInt())]; g[1 + ((el / 15).toInt() % 4)] }
    "silence" -> if (el < 20) m.prompts.first() else ""
    else -> { val k = (el / 45).toInt(); if (el.toInt() % 45 < 25) m.prompts[k % m.prompts.size] else "" }
}

private fun voiceLine(): String {
    if (!Prefs.voiceOn) return "Без глас · само камбанки"
    val en = Voice.english(); val r = Prefs.voiceRate.toFloatOrNull() ?: 1f
    val pace = if (r < .95f) "бавно темпо" else if (r > 1.02f) "по-бързо темпо" else "нормално темпо"
    return (if (en) "Английски глас" else "Български глас") + " · " + pace
}

/** 03 · Медитация – по дизайна във Figma. */
@Composable
fun ColumnScope.MeditateScreen() {
    val p = LocalPal.current
    val m = med()
    val running = Session.active == "medit"
    val total = (Prefs.medDur.toIntOrNull() ?: 5) * 60.0
    val fav = Prefs.favs.split(',').contains("m:${m.id}")
    TopBar("Медитация", "Гласово водене", action = Fg.heart, actionOn = fav, actionTint = p.warm, onTitle = { if (!running) Nav.sheet = { MedSheet() } }) {
        Prefs.favs = (Prefs.favs.split(',').filter { it.isNotBlank() && it != "m:${m.id}" } + if (fav) emptyList() else listOf("m:${m.id}")).joinToString(",")
        Nav.say(if (fav) "Махнато от любими" else "Добавено в любими")
    }
    Cover(m, total, running)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(m.name, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Fg.headphones, null, tint = p.muted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(8.dp))
            Text(voiceLine(), color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
    }
    // звукова вълна: оцветена до мястото, докъдето е стигнала медитацията
    val prog = if (running) MedUi.progress else 0f
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BARS.forEachIndexed { i, h ->
                val on = (i + .5f) / BARS.size <= prog
                Box(Modifier.width(4.dp).height(h.dp).clip(RoundedCornerShape(2.dp)).background(if (on) Brush.verticalGradient(listOf(p.btnFrom, p.btnTo)) else Brush.verticalGradient(listOf(p.ink.copy(alpha = .14f), p.ink.copy(alpha = .14f)))))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(fmt(if (running) MedUi.elapsed else 0.0), color = p.ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, style = numStyle, modifier = Modifier.weight(1f))
            Text(fmt(total), color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 13.sp, style = numStyle)
        }
    }
    if (running && Prefs.medText && MedUi.prompt.isNotEmpty()) {
        AnimatedContent(MedUi.prompt, transitionSpec = { fadeIn(tween(800)) togetherWith fadeOut(tween(600)) }, label = "prompt") { t ->
            Text(t, color = p.ink, fontFamily = Display, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontSize = 17.sp, lineHeight = 25.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(30.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Fg.replay, desc = "15 секунди назад", enabled = running) { MedUi.rewind += 15_000_000_000L }
        Fab(running, Session.paused) { if (!running) startMed(m, total) else Session.togglePause() }
        RoundIcon(Fg.sound, !Prefs.voiceOn, "Глас") { Prefs.voiceOn = !Prefs.voiceOn; if (!Prefs.voiceOn) Voice.hush(); Nav.say(if (Prefs.voiceOn) "Гласът е включен" else "Гласът е изключен") }
    }
    // следва
    val next = Content.meditations[(Content.meditations.indexOf(m) + 1) % Content.meditations.size]
    NextCard(next.name, "${Prefs.medDur} мин") { if (!running) { Prefs.medType = next.id; MedUi.prompt = "" } else Nav.say("Първо спри текущата медитация") }
    if (!running) InfoLink { Nav.info(m.id) }
}

@Composable
private fun NextCard(name: String, dur: String, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(22.dp)
    Row(Modifier.fillMaxWidth().clip(sh).background(p.surface).press(sh, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(p.mint.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Icon(Fg.leaf, null, tint = p.accent, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Следва", color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp)
            Text(name, color = p.ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Text(dur, color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

/** Обложката: градиент 150° #4E7A6E → #E3C6A8, луна със сияние, звезди и етикет. */
@Composable
private fun Cover(m: Meditation, total: Double, running: Boolean) {
    val p = LocalPal.current
    val pulse = rememberInfiniteTransition(label = "moon").animateFloat(.96f, 1.04f, infiniteRepeatable(tween(5000), RepeatMode.Reverse), label = "m")
    val sh = RoundedCornerShape(32.dp)
    val from = if (p.id == "mist") Color(0xFF4E7A6E) else p.orbLo; val to = if (p.id == "mist") Color(0xFFE3C6A8) else p.warm
    Box(Modifier.fillMaxWidth().height(280.dp).clip(sh).press(sh) { if (!running) Nav.sheet = { MedSheet() } }) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 372f
            drawRect(Brush.linearGradient(.14f to from, .86f to to, start = Offset(size.width * .18f, 0f), end = Offset(size.width * .82f, size.height)))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFF6E3CC).copy(alpha = .55f), Color.Transparent), Offset(320 * u, 250 * u), 190 * u), 190 * u, Offset(320 * u, 250 * u))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF6E9C8E).copy(alpha = .5f), Color.Transparent), Offset(60 * u, 40 * u), 170 * u), 170 * u, Offset(60 * u, 40 * u))
            val mc = Offset(186 * u, 129 * u); val r = 59 * u * (if (running) pulse.value else 1f)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .45f), Color.Transparent), mc, r * 1.9f), r * 1.9f, mc)
            drawCircle(Brush.radialGradient(0f to Color.White, .6f to Color(0xFFF3EEE4), 1f to Color(0xFFCFE3DB), center = Offset(mc.x - r * .15f, mc.y - r * .2f), radius = r * 1.1f), r, mc)
            listOf(Triple(42f, 42f, 2f), Triple(81.5f, 97.5f, 1.5f), Triple(302.5f, 54.5f, 2.5f), Triple(331.5f, 121.5f, 1.5f), Triple(261.5f, 31.5f, 1.5f), Triple(61.5f, 201.5f, 1.5f)).forEach { (x, y, rr) ->
                drawCircle(Color.White.copy(alpha = .85f), rr * u, Offset(x * u, y * u))
            }
        }
        Row(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 16.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .75f)).padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Fg.moon, null, tint = Color(0xFF2E3A36), modifier = Modifier.size(14.dp)); Spacer(Modifier.width(6.dp))
            Text("${(total / 60).toInt()} мин · ${TAGS[m.id] ?: ""}", color = Color(0xFF2E3A36), fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ColumnScope.MedSheet() {
    val p = LocalPal.current
    Eyebrow("Вид")
    Content.meditations.forEach { x ->
        Card(Modifier.fillMaxWidth(), onClick = { Prefs.medType = x.id; MedUi.prompt = "" }, selected = x.id == Prefs.medType, pad = 14.dp) {
            Column { Text(x.name, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp); Text(x.desc, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp) }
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
    Session.start("medit", onEnd = { done, sec ->
        if (Ambient.playing.value == Prefs.medBg && Prefs.medBg.isNotEmpty()) Ambient.fadeOut(8.0)
        MedUi.progress = 0f; MedUi.elapsed = 0.0; MedUi.prompt = ""
        if (done) {
            Sound.bell(432.0, 4.0, .25)
            Session.scope.launch { kotlinx.coroutines.delay(2200); Sound.bell(432.0, 4.0, .2); kotlinx.coroutines.delay(2200); Sound.bell(432.0, 5.0, .15) }
            Session.scope.launch { kotlinx.coroutines.delay(1500); Voice.say(Content.medOutro) }
            DoneUi.set(sec, m.name); Nav.show("done")
        }
    }) {
        MedUi.progress = 0f; MedUi.rewind = 0L; Sound.bell(432.0, 4.0, .25)
        val first = promptAt(m, 0.0, total); var spoken = first; var lastG = 0; var lastBell = 0
        launch { Session.sleepFor(1500); Voice.say(if (m.id == "silence") listOf(m.intro) else listOf(m.intro, first)) }
        val t0 = Session.clock()
        while (true) {
            val el = ((Session.clock() - t0 - MedUi.rewind) / 1e9).coerceAtLeast(0.0)
            if (MedUi.rewind > Session.clock() - t0) MedUi.rewind = Session.clock() - t0
            if (el >= total) return@start true
            MedUi.elapsed = el; MedUi.progress = (el / total).toFloat()
            val bIdx = (el / 300).toInt(); if (Prefs.medInterval && bIdx > lastBell && total - el > 30) { lastBell = bIdx; Sound.bell(432.0, 3.0, .15) }
            val pr = promptAt(m, el, total); val gi = minOf(3, (el / (total / 4)).toInt())
            MedUi.prompt = if (m.id == "metta" && pr.isNotEmpty()) "Пожелание ${m.groups[gi][0]}:\n$pr" else pr
            if (pr.isNotEmpty() && pr != spoken && el > 14) {
                spoken = pr
                if (m.id == "metta" && gi != lastG) { lastG = gi; launch { Voice.say(listOf(Content.mettaSay[gi], pr)) } }
                else if (m.id != "silence") launch { Voice.say(pr) }
            }
            Session.gate(); Session.sleepFor(250)
        }
        @Suppress("UNREACHABLE_CODE") true
    }
}
