package bg.tihapauza.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Stats
import bg.tihapauza.app.data.Store
import java.time.LocalDate
import java.time.LocalTime

fun weekMinutes(): Int = (0..6).sumOf { Store.minutesOn(LocalDate.now().minusDays(it.toLong())) }.toInt()

/** 01 · Начало – по дизайна във Figma. */
@Composable
fun ColumnScope.HomeScreen() {
    val p = LocalPal.current
    Stats.version
    val h = LocalTime.now().hour
    val hello = when { h < 5 -> "Лека нощ"; h < 11 -> "Добро утро"; h < 18 -> "Добър ден"; else -> "Добър вечер" }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (Prefs.name.isNotBlank()) "$hello, ${Prefs.name}" else hello, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            H1("Отдели си\nминута тишина")
        }
        RoundIcon(Fg.moon, desc = "Нощен режим", size = 48.dp, tint = p.warm) {
            if (p.dark) { Prefs.lastDark = Prefs.palette; Prefs.palette = Prefs.lastLight } else { Prefs.lastLight = Prefs.palette; Prefs.palette = Prefs.lastDark }
        }
    }
    // поредица
    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(p.warm.copy(alpha = .12f)).padding(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Fg.flame, null, tint = p.warm, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
        val s = Store.streak()
        Text("$s ${if (s == 1) "ден" else "дни"} подред · ${weekMinutes()} мин тази седмица", color = p.warm, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
    val (b, label) = idleBreath()
    HomeSphere(label, b, Modifier.fillMaxWidth().height(236.dp))
    Btn("Започни пауза", Modifier.fillMaxWidth(), icon = Fg.play) { BreathUi.autoStart = true; Nav.open("breathe") }
    SectionHead("Бърз избор", "Виж всички") { Nav.go(1) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ExerciseCard(Modifier.weight(1f), 0, Fg.wind, p.accent, "Дишане 4-7-8", "Успокоява за сън", "5 мин") {
            Prefs.breathPat = "478"; Prefs.breathDur = "5"; Nav.open("breathe")
        }
        ExerciseCard(Modifier.weight(1f), 1, Fg.headphones, p.warm, "Медитация с глас", "Спокоен женски глас", "10 мин") {
            Prefs.medType = "body"; Prefs.medDur = "10"; Nav.open("meditate")
        }
    }
}

/** Карта/Упражнение: 190 висока, ъгли 26, значка 44 с ъгли 14. */
@Composable
fun ExerciseCard(modifier: Modifier, i: Int, icon: ImageVector, tint: Color, title: String, sub: String, dur: String, height: Int = 190, onClick: () -> Unit) {
    val p = LocalPal.current
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(i * 60L); a.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    Card(modifier.height(height.dp).graphicsLayer { translationY = (1 - a.value) * 16.dp.toPx(); alpha = a.value.coerceIn(0f, 1f) }, onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(title, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp)
            Text(sub, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp)
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(p.surface2).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text(dur, color = p.ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }
    }
}
