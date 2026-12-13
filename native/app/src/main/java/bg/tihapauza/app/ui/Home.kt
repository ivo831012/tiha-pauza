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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.offset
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

/**
 * Начало, подредено по реалния поток: дата и поздрав → как си → една препоръка (главното действие)
 * → четирите входа като списък → градинката. Една-единствена повдигната карта – препоръката.
 */
@Composable
fun ColumnScope.HomeScreen() {
    val p = LocalPal.current
    Stats.version
    val h = LocalTime.now().hour
    val hello = when { h < 5 -> "Лека нощ"; h < 11 -> "Добро утро"; h < 18 -> "Добър ден"; else -> "Добър вечер" }
    val s = Store.streak()
    val date = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM", java.util.Locale("bg")))
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Kicker(date)
            H1(if (Prefs.name.isNotBlank()) "$hello,\n${Prefs.name}" else hello, 42.sp, 42.sp)
            if (s > 0) Text("$s ${if (s == 1) "ден" else "дни"} подред", color = p.muted, fontFamily = Display, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 20.sp)
        }
        RoundIcon(Fg.moon, desc = if (p.dark) "Светла тема" else "Тъмна тема", size = 42.dp) {
            if (p.dark) { Prefs.lastDark = Prefs.palette; Prefs.palette = Prefs.lastLight } else { Prefs.lastLight = Prefs.palette; Prefs.palette = Prefs.lastDark }
        }
        Avatar(42.dp) { Nav.go(3) }
    }

    // как си днес – ред между две линии, без кутия
    val today = Mood.today()
    Column {
        Rule(strong = true)
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Как си днес?", color = p.ink, fontFamily = Display, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 23.sp)
                Text(if (today != null) Mood.name(today) else "Докосни лице", color = p.muted, fontFamily = Body, fontSize = 12.sp)
            }
            FaceRow(today, 32.dp, 6.dp) { m -> CheckinUi.mood = m; Nav.open("checkin") }
        }
        Rule()
    }

    // препоръка за сега – главното действие и единствената повдигната карта
    val rec = recommend()
    Appear(0) {
        val sh = RoundedCornerShape(R_CARD)
        Column(Modifier.fillMaxWidth().softShadow(sh, p, elev = 14.dp, alpha = .07f).press(sh) { rec.start() }.background(p.surface).border(1.dp, p.line, sh)
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Eyebrow("Препоръчано за теб сега", p.accent)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(rec.title, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 29.sp)
                    Text(rec.why, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp)
                    Text(rec.tags.joinToString("  ·  "), color = p.ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(56.dp).clip(CircleShape).background(p.accent), contentAlignment = Alignment.Center) {
                    Icon(Fg.play, "Започни", tint = p.accentInk, modifier = Modifier.size(22.dp))
                }
            }
        }
    }

    // четирите входа – списък с линии
    val entries = listOf(
        Triple("Дишане", "${bg.tihapauza.app.data.Content.patterns.size} техники", "lungs"),
        Triple("Медитация", "${bg.tihapauza.app.data.Content.meditations.size} водени", "sit"),
        Triple("Сън", "Заспи по-леко", "moon"),
        Triple("Очи и тяло", "Почивка от екрана", "eye"))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHead("Практики", "Всички") { Nav.cat = 0; Nav.go(1) }
        Column {
            Rule(strong = true)
            entries.forEachIndexed { i, (t, sub, il) ->
                Appear(i + 1) { EntryRow(t, sub, p.tiles[i], il) { Nav.cat = i; Nav.go(1) } }
                Rule()
            }
        }
    }

    // градинката
    GardenCard()
}

/** Ред-вход: малка илюстрация в приглушен тон, серифно заглавие, кратко описание и стрелка. */
@Composable
fun EntryRow(title: String, sub: String, color: Color, illus: String, onClick: () -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().press(RoundedCornerShape(0.dp), onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(color)) {
            Illus(illus, color, Modifier.size(46.dp).align(Alignment.BottomEnd).offset(6.dp, 6.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 25.sp, lineHeight = 26.sp)
            Text(sub, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp)
        }
        Icon(Ic.chev, null, tint = p.faint, modifier = Modifier.size(18.dp))
    }
}

/** Кръгче с първата буква на името. */
@Composable
fun Avatar(size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.size(size).press(CircleShape, onClick = onClick).background(p.tiles[1]), contentAlignment = Alignment.Center) {
        Text(Prefs.name.trim().take(1).uppercase().ifEmpty { "Т" }, color = p.tileInk, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
    }
}

/** Голяма цветна плочка с илюстрация и стрелка. */
@Composable
fun Tile(title: String, sub: String, color: Color, illus: String, modifier: Modifier = Modifier, height: Int = 158, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(26.dp)
    Box(modifier.height(height.dp).press(sh, onClick = onClick).background(color)) {
        Illus(illus, color, Modifier.size(92.dp).align(Alignment.BottomEnd).offset(10.dp, 10.dp))
        Column(Modifier.padding(start = 16.dp, top = 15.dp, end = 12.dp)) {
            Text(title, color = p.tileInk, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 20.sp)
            Text(sub, color = p.tileInk.copy(alpha = .7f), fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp)
        }
        Box(Modifier.padding(14.dp).size(32.dp).align(Alignment.BottomStart).clip(CircleShape).background(p.tileInk), contentAlignment = Alignment.Center) {
            Icon(Fg.arrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

/** Плавна поява отдолу с малко закъснение (i × 60 мс). */
@Composable
fun Appear(i: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(i * 60L); a.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow)) }
    Box(modifier.graphicsLayer { translationY = (1 - a.value) * 18.dp.toPx(); alpha = a.value.coerceIn(0f, 1f) }) { content() }
}
