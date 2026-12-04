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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Stats
import bg.tihapauza.app.data.Store
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** Раздел „Напредък“: поредица, минути, седмица, рекорди. */
@Composable
fun ColumnScope.ProgressScreen() {
    val p = LocalPal.current
    Stats.version
    val now = LocalDate.now()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Lede("Малките паузи се натрупват"); H1("Напредък") }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(Modifier.weight(1f), "${Store.minutesOn(now).roundToInt()} мин", "днес", p.warm)
        val s = Store.streak()
        StatTile(Modifier.weight(1f), "$s ${if (s == 1) "ден" else "дни"}", "подред", p.accent)
        StatTile(Modifier.weight(1f), "${weekMinutes()} мин", "тази седмица", p.mint)
    }
    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row { Text("Последните 7 дни", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.weight(1f)); Text("минути", color = p.muted, fontFamily = Body, fontSize = 13.sp) }
            val days = (6 downTo 0).map { now.minusDays(it.toLong()) }
            val mins = days.map { Store.minutesOn(it) }; val max = maxOf(10.0, mins.maxOrNull() ?: 0.0)
            Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                days.forEachIndexed { i, d ->
                    val grow = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { kotlinx.coroutines.delay(i * 50L); grow.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow)) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        if (mins[i] > 0) Text("${mins[i].roundToInt()}", color = p.muted, fontFamily = Body, fontSize = 10.sp)
                        Box(Modifier.width(22.dp).height((4 + (mins[i] / max * 70).toFloat() * grow.value.coerceAtLeast(0f)).dp).clip(RoundedCornerShape(8.dp))
                            .background(if (mins[i] > 0) Brush.verticalGradient(listOf(p.btnFrom, p.btnTo)) else Brush.verticalGradient(listOf(p.line, p.line))))
                        Spacer(Modifier.height(6.dp))
                        Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("bg", "BG")), color = if (i == 6) p.accent else p.muted, fontFamily = Body, fontWeight = if (i == 6) FontWeight.Bold else FontWeight.Medium, fontSize = 11.sp)
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(Modifier.weight(1f), "${Store.totalSessions()}", "практики общо", p.accent)
        val wh = Store.best("wimhof")?.toInt()
        StatTile(Modifier.weight(1f), if (wh != null) fmt(wh.toDouble()) else "—", "най-дълга задръжка", p.warm)
    }
    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Eyebrow("Идея за деня", p.warm)
            Text(Content.tips[now.dayOfYear % Content.tips.size], color = p.ink, fontFamily = Body, fontSize = 15.sp, lineHeight = 22.sp)
        }
    }
}
