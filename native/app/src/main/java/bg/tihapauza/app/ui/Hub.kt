package bg.tihapauza.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs

/** Раздел „Медитации“: всички практики в стила на дизайна. */
@Composable
fun ColumnScope.HubScreen() {
    val p = LocalPal.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Lede("Избери как да спреш за малко"); H1("Медитации") }

    SectionHead("Дишане")
    Content.patterns.chunked(2).forEachIndexed { row, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEachIndexed { col, x ->
                ExerciseCard(Modifier.weight(1f), row * 2 + col, if (x.special) Fg.flame else Fg.wind, if (x.special) p.warm else p.accent,
                    x.name.let { if (it.first().isDigit()) "Дишане $it" else it }, x.tag, x.phases.joinToString("·") { s -> if (s.sec % 1.0 == 0.0) s.sec.toInt().toString() else s.sec.toString().replace('.', ',') }, height = 170) {
                    Prefs.breathPat = x.id; Nav.open("breathe")
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    SectionHead("Медитация")
    Content.meditations.chunked(2).forEachIndexed { row, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEachIndexed { col, m ->
                ExerciseCard(Modifier.weight(1f), row * 2 + col, if (m.id == "silence") Fg.moon else Fg.headphones, p.warm, m.name, m.desc.substringBefore('.') + ".", "${Prefs.medDur} мин", height = 190) {
                    Prefs.medType = m.id; Nav.open("meditate")
                }
            }
        }
    }

    SectionHead("Тяло и сетива")
    ListBox {
        Item(Ic.eyes, "Упражнения за очите", "3½ мин · с глас и вибрация", "eyes"); Divider()
        Item(Ic.stretch, "Разтягане на бюрото", "10 движения · 4½ мин", "stretch"); Divider()
        Item(Ic.hand, "Мускулна релаксация", "Стегни и отпусни · 5 мин", "pmr"); Divider()
        Item(Ic.ground, "Заземяване 5-4-3-2-1", "При тревожност", "ground"); Divider()
        Item(Ic.walk, "Медитация при ходене", "5–15 минути навън", "walk"); Divider()
        Item(Ic.snow, "Студен душ", "От 15 секунди до 2 минути", "cold")
    }
    SectionHead("Ден и нощ")
    ListBox {
        Item(Fg.moon, "Заспиване", "Дишане и отпускане преди сън", "sleep"); Divider()
        Item(Ic.music, "Фонови звуци", "Дъжд, море, вятър, с таймер", "sounds"); Divider()
        Item(Ic.timer, "Фокус с паузи", "25 минути работа, 5 пауза", "focus"); Divider()
        Item(Ic.brain, "Памет и внимание", "5 кратки игри", "brain"); Divider()
        Item(Ic.journal, "Дневник", "Три добри неща и вечерен преглед", "journal")
    }
}

@Composable
private fun Item(icon: ImageVector, title: String, sub: String, key: String) = RowBtn(icon, title, sub) { Nav.open(key) }
