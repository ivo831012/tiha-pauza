package bg.tihapauza.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs

private val CATS = listOf("Дишане", "Медитация", "Сън", "Очи и тяло", "Ум и ден")

private data class Item(val icon: ImageVector, val title: String, val sub: String, val soon: Boolean = false, val go: () -> Unit)

private fun breath(id: String, dur: String? = null) = { Prefs.breathPat = id; if (dur != null) Prefs.breathDur = dur; Nav.open("breathe") }
private fun med(id: String, dur: String? = null) = { Prefs.medType = id; if (dur != null) Prefs.medDur = dur; Nav.open("meditate") }
private fun soon(key: String) = { Nav.open(key) }  // всички вече са пренесени

private fun items(cat: Int): List<Item> = when (cat) {
    0 -> Content.patterns.map { x ->
        val name = LONG[x.name] ?: x.name.let { if (it.first().isDigit()) "Дишане $it" else it }
        val ph = x.phases.joinToString("-") { s -> if (s.sec % 1.0 == 0.0) s.sec.toInt().toString() else s.sec.toString().replace('.', ',') }
        Item(if (x.special) Fg.flame else Fg.wind, name, if (x.special) x.tag else "${x.tag} · $ph", go = breath(x.id))
    } + Item(Ic.lungs, "Тест за задържане на дъха", "BOLT · веднъж седмично", go = soon("bolt"))
    1 -> Content.meditations.map { m -> Item(if (m.id == "silence") Fg.moon else Fg.headphones, m.name, m.desc.substringBefore('.'), go = med(m.id)) }
    2 -> listOf(
        Item(Fg.wind, "Дишане 4-7-8", "Успокоява за сън · 5 мин", go = breath("478", "5")),
        Item(Fg.wind, "Дълго издишване", "Забавя пулса · 5 мин", go = breath("ext", "5")),
        Item(Fg.headphones, "Сканиране на тялото", "Отпусни се част по част · 10 мин", go = med("body", "10")),
        Item(Fg.moon, "Заспиване", "Дишане, отпускане и сам изгасва", go = soon("sleep")),
        Item(Ic.music, "Фонови звуци", "Дъжд, море, вятър, с таймер", go = soon("sounds")))
    3 -> listOf(
        Item(Fg.eye, "Упражнения за очите", "С глас и вибрация · 3½ мин", go = { Nav.open("eyes") }),
        Item(Ic.stretch, "Разтягане на бюрото", "10 движения · 4½ мин", go = soon("stretch")),
        Item(Ic.hand, "Мускулна релаксация", "Стегни и отпусни · 5 мин", go = soon("pmr")),
        Item(Ic.ground, "Заземяване 5-4-3-2-1", "При тревожност", go = soon("ground")),
        Item(Ic.walk, "Медитация при ходене", "5–15 минути навън", go = soon("walk")),
        Item(Ic.snow, "Студен душ", "От 15 секунди до 2 минути", go = soon("cold")))
    else -> listOf(
        Item(Ic.brain, "Памет и внимание", "5 кратки игри", go = soon("brain")),
        Item(Ic.timer, "Фокус с паузи", "25 минути работа, 5 пауза", go = soon("focus")),
        Item(Ic.calendar, "7 дни за начало", "По една практика на ден", go = soon("program")),
        Item(Ic.journal, "Три добри неща", "И кратък вечерен преглед", go = soon("journal")),
        Item(Ic.bell, "Рутини и напомняния", "В избрани дни и час", go = soon("routines")))
}

private val LONG = mapOf("Квадратно" to "Квадратно дишане", "Кохерентно" to "Кохерентно дишане", "Будно" to "Будно дишане", "Въздишка" to "Физиологична въздишка")

/** Раздел „Практики“: всичко по категории. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.HubScreen() {
    val p = LocalPal.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Практики", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp)
        Text("Избери как да спреш за малко", color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
    androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CATS.forEachIndexed { i, c ->
            val on = Nav.cat == i
            Text(c, color = if (on) p.bg else p.ink, fontFamily = Body, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp,
                modifier = Modifier.press(RoundedCornerShape(20.dp)) { Nav.cat = i }.background(if (on) p.ink else p.surface).padding(horizontal = 16.dp, vertical = 10.dp))
        }
    }
    AnimatedContent(Nav.cat, transitionSpec = { (fadeIn() + slideInHorizontally { if (targetState > initialState) it / 6 else -it / 6 }) togetherWith fadeOut() }, label = "cat") { cat ->
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(cat).forEachIndexed { i, it -> Appear(i) { PracticeRow(it, p.tiles[(i + cat) % p.tiles.size]) } }
        }
    }
}

@Composable
private fun PracticeRow(x: Item, tint: Color) {
    val p = LocalPal.current; val sh = RoundedCornerShape(22.dp)
    Row(Modifier.fillMaxWidth().softShadow(sh, p).press(sh, onClick = x.go).background(p.surface).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(tint), contentAlignment = Alignment.Center) {
            Icon(x.icon, null, tint = p.tileInk, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(x.title, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp)
            Text(x.sub, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2)
        }
        Spacer(Modifier.width(10.dp))
        if (x.soon) Text("скоро", color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(p.line).padding(horizontal = 8.dp, vertical = 4.dp))
        else Box(Modifier.size(36.dp).clip(CircleShape).background(p.ink), contentAlignment = Alignment.Center) {
            Icon(Fg.play, "Започни", tint = p.bg, modifier = Modifier.size(16.dp))
        }
    }
}
