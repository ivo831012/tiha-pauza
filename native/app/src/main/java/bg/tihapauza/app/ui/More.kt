package bg.tihapauza.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import bg.tihapauza.app.BuildConfig

private data class Row3(val key: String, val title: String, val sub: String, val icon: ImageVector)

@Composable
fun ColumnScope.MoreScreen() {
    val p = LocalPal.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Eyebrow("Още"); H1("Малки грижи") }
    val groups = listOf(
        "Ум" to listOf(Row3("brain", "Памет и внимание", "5 кратки игри: Шулте, N назад и др.", Ic.brain)),
        "Тяло и дъх" to listOf(
            Row3("stretch", "Разтягане на бюрото", "10 движения · 4½ минути", Ic.stretch),
            Row3("pmr", "Мускулна релаксация", "Стегни и отпусни · 5 мин", Ic.hand),
            Row3("cold", "Студен душ", "От 15 секунди до 2 минути", Ic.snow),
            Row3("bolt", "Тест за задържане на дъха", "Веднъж седмично", Ic.lungs)),
        "Ум и сетива" to listOf(
            Row3("ground", "Заземяване 5-4-3-2-1", "При тревожност", Ic.ground),
            Row3("walk", "Медитация при ходене", "5–15 минути навън", Ic.walk),
            Row3("sounds", "Фонови звуци", "Дъжд, море, вятър, с таймер", Ic.music)),
        "Ден и нощ" to listOf(
            Row3("program", "7 дни за начало", "По една практика на ден", Ic.calendar),
            Row3("focus", "Фокус с паузи", "25 минути работа, 5 пауза", Ic.timer),
            Row3("sleep", "Заспиване", "Дишане и отпускане преди сън", Ic.moon),
            Row3("journal", "Дневник", "Три добри неща и вечерен преглед", Ic.journal)),
        "Настройки" to listOf(
            Row3("routines", "Рутини", "Напомняния в избрани дни и час", Ic.bell),
            Row3("settings", "Настройки", "Цветове, глас, вибрация, обновления", Ic.gear)),
    )
    groups.forEach { (g, rows) ->
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Eyebrow(g)
            ListBox { rows.forEachIndexed { i, r -> if (i > 0) Divider(); RowBtn(r.icon, r.title, r.sub) { Nav.open(r.key) } } }
        }
    }
    Text("Тиха пауза ${BuildConfig.VERSION_NAME}${if (BuildConfig.PREVIEW) " β" else ""}\nРазработено от Ивайло Анастасов", color = p.muted, fontFamily = Body, fontSize = 12.sp, lineHeight = 18.sp,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}
