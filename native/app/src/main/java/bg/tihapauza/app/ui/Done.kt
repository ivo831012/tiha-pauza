package bg.tihapauza.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Store
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.roundToInt

object DoneUi {
    var minutes by mutableStateOf(0)
    var title = ""
    var extra by mutableStateOf("")
    var mood by mutableStateOf<Int?>(null)
    var from: String? = null
    fun set(sec: Double, t: String) { minutes = maxOf(1, (sec / 60).roundToInt()); title = t; mood = null; from = Nav.sub }
}


private fun minutesWord(n: Int) = if (n == 1) "1 минута" else "$n минути"

/** 04 · Готово – по дизайна във Figma. */
@Composable
fun ColumnScope.DoneScreen() {
    val p = LocalPal.current
    val pop = remember { Animatable(.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
    val sz = minOf(170.dp, maxHeight)
    Box(Modifier.size(sz).scale(pop.value), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            drawCircle(Brush.radialGradient(listOf(p.mint.copy(alpha = .22f), Color.Transparent), c, size.minDimension / 2), size.minDimension / 2, c)
            drawCircle(p.mint.copy(alpha = .35f), size.minDimension / 2 - 2.dp.toPx(), c, style = Stroke(1.dp.toPx()))
            val r = 46.dp.toPx()
            drawCircle(Brush.radialGradient(0f to p.orbHi, .55f to p.orbMid, 1f to p.orbLo, center = Offset(c.x - r * .2f, c.y - r * .25f), radius = r * 1.2f), r, c)
        }
        Icon(Fg.check, null, tint = p.onOrb, modifier = Modifier.size(40.dp))
    }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        H1(if (Prefs.name.isNotBlank()) "Браво, ${Prefs.name}" else "Браво", 32.sp, 40.sp, center = true)
        Text("${minutesWord(DoneUi.minutes)} само за теб.\nТялото ти благодари.", color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 23.sp, textAlign = TextAlign.Center)
        if (DoneUi.extra.isNotEmpty()) Text(DoneUi.extra, color = p.warm, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
    GardenGain()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(Modifier.weight(1f), "${Store.minutesOn(LocalDate.now()).roundToInt()} мин", "днес", p.warm)
        val s = Store.streak()
        StatTile(Modifier.weight(1f), "$s ${if (s == 1) "ден" else "дни"}", "подред", p.accent)
        StatTile(Modifier.weight(1f), "${weekMinutes()} мин", "тази седмица", p.mint)
    }
    Text("Как се чувстваш сега?", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        FaceRow(DoneUi.mood, 46.dp, 14.dp) { m -> if (DoneUi.mood == null) Mood.log(m, where = "after", what = DoneUi.title) else Mood.relog(m); DoneUi.mood = m }
    }
    DoneUi.mood?.let { Text(Mood.name(it), color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally)) }
    Spacer(Modifier.height(4.dp))
    Btn("Към началото", Modifier.fillMaxWidth(), icon = Fg.home) { Nav.go(0) }
    Text("Още една пауза", color = p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
        modifier = Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(10.dp)).clickable { val f = DoneUi.from; if (f != null && f != "done") Nav.show(f) else Nav.go(0) }.padding(8.dp))
}

/** Плочка със статистика (ъгли 22). */
@Composable
fun StatTile(modifier: Modifier, value: String, label: String, color: Color) {
    val p = LocalPal.current
    // клетка от „регистъра“: голямо серифно число и тих надпис, без кутия
    Column(modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, color = p.ink, fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 32.sp, style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "lnum, tnum"))
        Text(label, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    }
}
