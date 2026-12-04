package bg.tihapauza.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Prefs

object CheckinUi {
    var mood by mutableStateOf(3)
    var note by mutableStateOf("")
}

private val ADVICE = mapOf(
    1 to "Опитай физиологичната въздишка в Началото.",
    2 to "Кратко будно дишане ще помогне.",
    3 to "Чудесно. Запази това спокойствие.",
    4 to "Радвам се! Сподели усмивката.")

/** „Как се чувстваш сега?“: голямо лице, 4 настроения и кратка бележка. */
@Composable
fun CheckinScreen() {
    val p = LocalPal.current
    val m = CheckinUi.mood
    val bg by animateColorAsState(Mood.color(p, m), tween(450), label = "hero")
    Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)).background(bg)
            .windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 20.dp).padding(top = 10.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.press(RoundedCornerShape(20.dp)) { Nav.back() }.padding(8.dp)) { Icon(Fg.back, "Назад", tint = p.tileInk, modifier = Modifier.padding(2.dp)) }
            }
            Text(if (Prefs.name.isNotBlank()) "${Prefs.name}, как се чувстваш сега?" else "Как се чувстваш сега?", color = p.tileInk, fontFamily = Display, fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp, lineHeight = 32.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp))
            BigFace(m, Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp))
            Text(Mood.name(m), color = p.tileInk, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
        }
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..4).forEach { i ->
                    val on = i == m
                    Box(Modifier.weight(1f).press(RoundedCornerShape(20.dp)) { CheckinUi.mood = i }.background(if (on) Mood.color(p, i) else p.surface).padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(Mood.name(i), color = if (on) p.tileInk else p.muted, fontFamily = Body, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
            OutlinedTextField(CheckinUi.note, { CheckinUi.note = it.take(300) }, Modifier.fillMaxWidth().height(96.dp), shape = RoundedCornerShape(20.dp),
                placeholder = { Text("Чувствам се така, защото… (по желание)", fontFamily = Body, fontSize = 14.sp, color = p.muted) },
                textStyle = TextStyle(fontFamily = Body, fontSize = 15.sp, color = p.ink),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.ink.copy(alpha = .3f), unfocusedBorderColor = p.ink.copy(alpha = .1f), focusedContainerColor = p.surface, unfocusedContainerColor = p.surface))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Пропусни", color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { CheckinUi.note = ""; Nav.back() }.padding(10.dp))
                Btn("Запази", Modifier.weight(1f), icon = Fg.check) {
                    Mood.log(m, CheckinUi.note); CheckinUi.note = ""
                    Nav.say(ADVICE[m] ?: "Записах"); Nav.back()
                }
            }
        }
    }
}
