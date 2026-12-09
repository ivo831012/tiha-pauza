package bg.tihapauza.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.BuildConfig
import bg.tihapauza.app.audio.Haptic
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.sys.Updater
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ColumnScope.SettingsScreen() {
    val p = LocalPal.current
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Профил", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp)
            Text("Настрой приложението за себе си", color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
        Avatar(46.dp) {}
    }
    Eyebrow("Как да те наричам")
    androidx.compose.material3.OutlinedTextField(Prefs.name, { Prefs.name = it.take(24) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp), placeholder = { Text("Име", fontFamily = Body) },
        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Body, fontSize = 16.sp, color = p.ink),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedBorderColor = p.accent, unfocusedBorderColor = p.ink.copy(alpha = .1f), focusedContainerColor = p.surface2, unfocusedContainerColor = p.surface))

    Eyebrow("Цветове")
    PALETTES.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { pal ->
                val sel = Prefs.palette == pal.id
                val sh = RoundedCornerShape(18.dp)
                Column(Modifier.weight(1f).press(sh) { Prefs.palette = pal.id; if (pal.dark) Prefs.lastDark = pal.id else Prefs.lastLight = pal.id }.background(p.surface).border(if (sel) 2.dp else 1.dp, if (sel) p.accent else p.line, sh)) {
                    val top = if (pal.id == "auto") listOf(HONEY.bg, PEACH.bg) else listOf(pal.bg, pal.surface)
                    Row(Modifier.fillMaxWidth().height(60.dp).background(Brush.linearGradient(top)).padding(10.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (if (pal.id == "auto") listOf(HONEY.accent, PEACH.accent, PEACH.accent2) else listOf(pal.accent, pal.accent2, pal.warm)).forEach { c ->
                            Box(Modifier.size(18.dp).clip(CircleShape).background(c))
                        }
                    }
                    Column(Modifier.padding(12.dp)) { B(pal.name, 14.sp); Text(pal.desc, color = p.muted, fontFamily = Body, fontSize = 11.sp, lineHeight = 15.sp) }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    Eyebrow("Шрифт на заглавията")
    HEAD_FONTS.forEach { (id, nd) ->
        Card(Modifier.fillMaxWidth(), onClick = { Prefs.headFont = id }, selected = Prefs.headFont == id, pad = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Отдели си минута тишина", color = p.ink, fontFamily = headFamily(id), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 22.sp, maxLines = 1)
                Text("${nd.first} · ${nd.second}", color = p.muted, fontFamily = Body, fontSize = 12.sp)
            }
        }
    }
    Eyebrow("Анимация за дишане")
    ANIMS.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { (id, nd) ->
                val sel = Prefs.anim == id; val sh = RoundedCornerShape(18.dp)
                Column(Modifier.weight(1f).press(sh) { Prefs.anim = id }.background(p.surface).border(if (sel) 2.dp else 1.dp, if (sel) p.accent else p.line, sh)) {
                    BreathCanvas(id, null, Modifier.fillMaxWidth().aspectRatio(1.4f).background(p.bg), demo = true)
                    Column(Modifier.padding(12.dp)) { B(nd.first, 14.sp); Text(nd.second, color = p.muted, fontFamily = Body, fontSize = 11.sp, lineHeight = 15.sp) }
                }
            }
        }
    }

    Eyebrow("Глас")
    ListBox { SwitchRow("Гласово водене", "Глас при дишане, медитация и очи", Prefs.voiceOn) { Prefs.voiceOn = it; if (!it) Voice.hush() } }
    val bg = Voice.voices.filter { it.lang == "bg" }; val en = Voice.voices.filter { it.lang == "en" }
    if (!Voice.google) Note("Синтезът на Google не е намерен. Инсталирай „Speech Recognition and Synthesis from Google“ от Google Play.")
    if (bg.isNotEmpty()) { Eyebrow("Български"); bg.forEachIndexed { i, v -> VoiceRow(v.name, v.label, v.sub, if (Prefs.ttsVoice.isEmpty()) i == 0 else Prefs.ttsVoice == v.name) } }
    if (en.isNotEmpty()) { Eyebrow("English"); Lede("Гласът води на английски. Текстът на екрана остава на български.", size = 13.sp); en.forEach { v -> VoiceRow(v.name, v.label, v.sub, Prefs.ttsVoice == v.name) } }
    ListBox {
        Column(Modifier.padding(18.dp)) {
            val rate = Prefs.voiceRate.toFloatOrNull() ?: 1f
            Row { B("Скорост на гласа", modifier = Modifier.weight(1f)); Text("${(rate * 100).roundToInt()}%", color = p.muted, fontFamily = Body, fontSize = 14.sp, style = numStyle) }
            Slider(rate, { Prefs.voiceRate = ((it * 20).roundToInt() / 20f).toString() }, valueRange = .8f..1.1f, steps = 5,
                onValueChangeFinished = { Session.scope.launch { Voice.say(Content.say["test"] ?: "", force = true) } },
                colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.line))
        }
    }

    Eyebrow("Напомняния")
    ListBox {
        Row(Modifier.fillMaxWidth().clickable { Nav.open("routines") }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.bell, null, tint = p.accent, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Рутини и напомняния", color = p.ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text("В избрани дни и час", color = p.muted, fontFamily = Body, fontSize = 13.sp)
            }
            Text("›", color = p.muted, fontFamily = Body, fontSize = 22.sp)
        }
    }

    Eyebrow("Звук и вибрация")
    ListBox {
        SwitchRow("Камбанки и тонове", "В началото, в края и при смяна на фазата", Prefs.sound) { Prefs.sound = it }; Divider()
        SwitchRow("Вибрация", "При дишане и при всяка смяна в упражненията за очите", Prefs.vib) { Prefs.vib = it; if (it) Haptic.breath("in") }; Divider()
        SwitchRow("Леко потрепване при докосване", checked = Prefs.tap) { Prefs.tap = it }
    }

    Eyebrow("Обновления")
    ListBox {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    B("Версия ${BuildConfig.VERSION_NAME}${if (BuildConfig.PREVIEW) " β" else ""}")
                    Text(when (val s = Updater.state.value) {
                        is Updater.St.Checking -> "Проверявам…"; is Updater.St.Latest -> "Имаш най-новата версия"
                        is Updater.St.Available -> "Има нова версия ${s.name}"; is Updater.St.Downloading -> "Свалям… ${s.pct}%"
                        is Updater.St.Error -> s.msg; else -> "Натисни „Провери“"
                    }, color = p.muted, fontFamily = Body, fontSize = 13.sp)
                }
                val st = Updater.state.value
                Btn(if (st is Updater.St.Available) "Обнови" else "Провери", icon = Ic.update) {
                    Session.scope.launch { if (st is Updater.St.Available) Updater.downloadAndInstall(ctx) else Updater.check(ctx) }
                }
            }
        }
        Divider()
        SwitchRow("Проверявай автоматично", "При всяко отваряне", Prefs.autoUpd) { Prefs.autoUpd = it }
    }
    Text("Разработено от Ивайло Анастасов", color = p.muted, fontFamily = Body, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
}

@Composable
private fun VoiceRow(name: String, label: String, sub: String, on: Boolean) {
    val p = LocalPal.current
    Card(Modifier.fillMaxWidth(), onClick = { Prefs.ttsVoice = name }, selected = on, pad = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(20.dp).clip(CircleShape).border(if (on) 6.dp else 2.dp, if (on) p.accent else p.line, CircleShape))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { B(label); Text(sub, color = p.muted, fontFamily = Body, fontSize = 13.sp) }
            Btn("Чуй", soft = true, icon = Ic.voice) { Prefs.ttsVoice = name; Session.scope.launch { Voice.say(Content.say["test"] ?: "", force = true) } }
        }
    }
}
