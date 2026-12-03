package bg.tihapauza.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Stats
import bg.tihapauza.app.data.Store
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val BG = Locale("bg", "BG")
private data class Quick(val title: String, val sub: String, val icon: ImageVector, val go: () -> Unit)

@Composable
fun ColumnScope.TodayScreen() {
    val p = LocalPal.current
    Stats.version // прерисува се след нова практика
    val now = LocalDate.now(); val h = LocalTime.now().hour
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", BG)))
        H1(when { h < 5 -> "Лека нощ"; h < 11 -> "Добро утро"; h < 18 -> "Добър ден"; else -> "Добър вечер" })
        Lede("Как се чувстваш точно сега?")
    }
    val quick = listOf(
        Quick("Напрегнат съм", "1 мин · дишане", Ic.wave) { Prefs.breathPat = "sigh"; Prefs.breathDur = "1"; Nav.go(1) },
        Quick("Цял ден на екран", "3½ мин · очи", Ic.monitor) { Nav.go(3) },
        Quick("Схванат врат", "4 мин · тяло", Ic.stretch) { Nav.open("stretch") },
        Quick("Много мисли", "5 мин · ум", Ic.meditate) { Prefs.medType = "breaths"; Prefs.medDur = "5"; Nav.go(2) },
        Quick("Тревожно ми е", "2 мин · сетива", Ic.ground) { Nav.open("ground") },
        Quick("Не мога да заспя", "2 мин · 4-7-8", Ic.moon) { Prefs.breathPat = "478"; Prefs.breathDur = "c4"; Nav.go(1) },
    )
    quick.chunked(2).forEachIndexed { row, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEachIndexed { col, q -> QuickCard(q, row * 2 + col, Modifier.weight(1f)) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Stat(Modifier.weight(1f), "%.0f".format(Store.minutesOn(now)), "мин днес")
        Stat(Modifier.weight(1f), Store.streak().toString(), "поредни дни")
        Stat(Modifier.weight(1f), Store.totalSessions().toString(), "сесии общо")
    }
    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row { Text("Последните 7 дни", color = p.ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f)); Text("минути", color = p.muted, fontFamily = Body, fontSize = 13.sp) }
            val days = (6 downTo 0).map { now.minusDays(it.toLong()) }
            val mins = days.map { Store.minutesOn(it) }; val max = maxOf(10.0, mins.maxOrNull() ?: 0.0)
            Row(Modifier.fillMaxWidth().height(86.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                days.forEachIndexed { i, d ->
                    val grow = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { grow.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow)) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Box(Modifier.width(24.dp).height((4 + (mins[i] / max * 56).toFloat() * grow.value.coerceAtLeast(0f)).dp).clip(RoundedCornerShape(8.dp)).background(if (mins[i] > 0) p.accent else p.line))
                        Spacer(Modifier.height(6.dp))
                        Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, BG), color = p.muted, fontFamily = Body, fontSize = 11.sp)
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.warm.copy(alpha = .14f)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow("Идея за деня", p.warm)
        Text(Content.tips[now.dayOfYear % Content.tips.size], color = p.ink, fontFamily = Body, fontSize = 15.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun QuickCard(q: Quick, i: Int, modifier: Modifier) {
    val p = LocalPal.current
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(i * 55L); a.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    Card(modifier.heightIn(min = 132.dp).graphicsLayer { translationY = (1 - a.value) * 14.dp.toPx(); alpha = a.value.coerceIn(0f, 1f) }, onClick = q.go) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(p.accentSoft), contentAlignment = Alignment.Center) { Icon(q.icon, null, tint = p.accent, modifier = Modifier.size(20.dp)) }
            Column { B(q.title); Text(q.sub, color = p.muted, fontFamily = Body, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun Stat(modifier: Modifier, v: String, l: String) {
    val p = LocalPal.current; val sh = RoundedCornerShape(18.dp)
    Column(modifier.clip(sh).background(p.surface).border(1.dp, p.line, sh).padding(14.dp)) {
        Text(v, color = p.ink, fontFamily = Display, fontWeight = FontWeight(300), fontSize = 26.sp, style = numStyle)
        Text(l, color = p.muted, fontFamily = Body, fontSize = 12.sp)
    }
}
