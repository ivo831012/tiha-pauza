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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Stats
import bg.tihapauza.app.data.Store
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val BG = Locale("bg", "BG")

@Composable
private fun RowCard(title: String, sub: String, onClick: () -> Unit) {
    val p = LocalPal.current
    Card(Modifier.fillMaxWidth(), onClick = onClick, pad = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp); Text(sub, color = p.muted, fontFamily = Body, fontSize = 13.sp) }
            androidx.compose.material3.Icon(Fg.arrow, null, tint = p.muted, modifier = Modifier.size(20.dp))
        }
    }
}

/** Раздел „Дневник“: настроение по дни, поредица, минути, мисъл за деня и последни записи. */
@Composable
fun ColumnScope.ProgressScreen() {
    val p = LocalPal.current
    Stats.version
    val now = LocalDate.now()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Дневник", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp)
            Text("Как се чувстваш тази седмица", color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
        Avatar(46.dp) { Nav.go(3) }
    }

    // настроение по дни
    Card(Modifier.fillMaxWidth(), pad = 16.dp) {
        val days = (6 downTo 0).map { now.minusDays(it.toLong()) }
        Row(Modifier.fillMaxWidth().height(176.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            days.forEachIndexed { i, d ->
                val m = Mood.on(d)
                val grow = remember { Animatable(0f) }
                LaunchedEffect(Unit) { kotlinx.coroutines.delay(i * 50L); grow.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow)) }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    if (m != null) {
                        val c = Mood.color(p, m)
                        Box(Modifier.width(34.dp).height((34 + 26 * m * grow.value.coerceAtLeast(0f)).dp).clip(RoundedCornerShape(17.dp)).background(c.copy(alpha = .38f)), contentAlignment = Alignment.TopCenter) {
                            Face(m, 32.dp, c, Modifier.padding(top = 1.dp))
                        }
                    } else Box(Modifier.width(34.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(p.line))
                    Spacer(Modifier.height(8.dp))
                    Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, BG).take(2).replaceFirstChar { it.uppercase() }, color = if (i == 6) p.ink else p.muted, fontFamily = Body,
                        fontWeight = if (i == 6) FontWeight.Bold else FontWeight.Medium, fontSize = 12.sp)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val s = Store.streak()
        StatTile(Modifier.weight(1f), "$s ${if (s == 1) "ден" else "дни"}", "подред", p.accent)
        StatTile(Modifier.weight(1f), "${weekMinutes()} мин", "тази седмица", p.warm)
        StatTile(Modifier.weight(1f), "${Store.totalSessions()}", "паузи общо", p.mint)
    }
    GardenCard()
    // дневник с благодарности и програмата
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile("Три добри неща", "Благодарности", p.tiles[3], "sit", Modifier.weight(1f), 130) { JournalUi.mode = 0; Nav.open("journal") }
        Tile("Вечерен преглед", "Преди сън", p.tiles[2], "moon", Modifier.weight(1f), 130) { JournalUi.mode = 1; Nav.open("journal") }
    }
    val pd = Program.done().length()
    if (pd < Content.program.size) RowCard("7 дни за начало", "$pd от ${Content.program.size} дни · ${Content.program.firstOrNull { !Program.done().has("${it.d}") }?.title ?: ""}") { Nav.open("program") }
    // мисъл за деня
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.tiles[1]).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Мисъл за деня", color = p.tileInk.copy(alpha = .65f), fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Text(quoteOfDay(), color = p.tileInk, fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp)
    }
    // последни записи
    val last = Mood.all().takeLast(8).reversed()
    if (last.isEmpty()) {
        Card(Modifier.fillMaxWidth(), onClick = { Nav.open("checkin") }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Face(3, 40.dp); Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) { B("Още няма записи"); Text("Докосни, за да запишеш как се чувстваш", color = p.muted, fontFamily = Body, fontSize = 13.sp) }
            }
        }
    } else {
        Text("Последни записи", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        ListBox {
            val fmt = DateTimeFormatter.ofPattern("d MMM, HH:mm", BG)
            last.forEachIndexed { i, e ->
                if (i > 0) Divider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Face(e.m, 36.dp); Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            B(Mood.name(e.m), modifier = Modifier.weight(1f))
                            Text(fmt.format(Instant.ofEpochMilli(e.t).atZone(ZoneId.systemDefault())), color = p.muted, fontFamily = Body, fontSize = 12.sp)
                        }
                        val sub = listOfNotNull(if (e.where == "after" && e.what.isNotBlank()) "след „${e.what}“" else null, e.note.ifBlank { null }).joinToString(" · ")
                        if (sub.isNotEmpty()) Text(sub, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
    }
    val wh = Store.best("wimhof")?.toInt()
    if (wh != null) Text("Най-дълга задръжка (Wim Hof): ${fmt(wh.toDouble())}", color = p.muted, fontFamily = Body, fontSize = 13.sp)
}
