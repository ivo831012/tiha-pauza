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

/** Начало: как си, препоръка за сега и четири входа към практиките. */
@Composable
fun ColumnScope.HomeScreen() {
    val p = LocalPal.current
    Stats.version
    val h = LocalTime.now().hour
    val hello = when { h < 5 -> "Лека нощ"; h < 11 -> "Добро утро"; h < 18 -> "Добър ден"; else -> "Добър вечер" }
    val s = Store.streak()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (Prefs.name.isNotBlank()) "Здравей, ${Prefs.name}!" else "Здравей!", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, maxLines = 1)
            Text(if (s > 0) "$hello · $s ${if (s == 1) "ден" else "дни"} подред" else hello, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
        RoundIcon(Fg.moon, desc = if (p.dark) "Светла тема" else "Тъмна тема", size = 46.dp) {
            if (p.dark) { Prefs.lastDark = Prefs.palette; Prefs.palette = Prefs.lastLight } else { Prefs.lastLight = Prefs.palette; Prefs.palette = Prefs.lastDark }
        }
        Avatar(46.dp) { Nav.go(3) }
    }

    // градинката
    GardenCard()

    // как си днес
    val today = Mood.today()
    Row(Modifier.fillMaxWidth().softShadow(RoundedCornerShape(24.dp), p).clip(RoundedCornerShape(24.dp)).background(p.surface).padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Как си днес?", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(if (today != null) Mood.name(today) else "Докосни лице", color = p.muted, fontFamily = Body, fontSize = 12.sp)
        }
        FaceRow(today, 32.dp, 5.dp) { m -> CheckinUi.mood = m; Nav.open("checkin") }
    }

    // препоръка за сега
    val rec = recommend()
    Appear(0) {
        Row(Modifier.fillMaxWidth().press(RoundedCornerShape(26.dp)) { rec.start() }.background(p.navBg).padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(rec.title, color = if (p.dark) p.ink else Color.White, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 22.sp)
                Text(rec.why, color = (if (p.dark) p.ink else Color.White).copy(alpha = .65f), fontFamily = Body, fontSize = 12.sp)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rec.tags.forEach { t ->
                        Text(t, color = if (p.dark) p.ink else Color.White, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 11.sp,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background((if (p.dark) p.ink else Color.White).copy(alpha = .14f)).padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
            Box(Modifier.size(50.dp).clip(CircleShape).background(p.tiles[1]), contentAlignment = Alignment.Center) {
                Icon(Fg.play, "Започни", tint = p.tileInk, modifier = Modifier.size(22.dp))
            }
        }
    }

    // четирите входа
    val tiles = listOf(
        Triple("Дишане", "${bg.tihapauza.app.data.Content.patterns.size} техники", "lungs"),
        Triple("Медитация", "${bg.tihapauza.app.data.Content.meditations.size} водени", "sit"),
        Triple("Сън", "Заспи по-леко", "moon"),
        Triple("Очи и тяло", "Почивка от екрана", "eye"))
    tiles.chunked(2).forEachIndexed { r, row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEachIndexed { c, (t, sub, il) ->
                val i = r * 2 + c
                Appear(i + 1, Modifier.weight(1f)) { Tile(t, sub, p.tiles[i], il, Modifier.fillMaxWidth()) { Nav.cat = i; Nav.go(1) } }
            }
        }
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
