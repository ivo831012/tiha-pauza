package bg.tihapauza.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Sound
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.ProgDay
import bg.tihapauza.app.data.Stats
import bg.tihapauza.app.data.Store
import bg.tihapauza.app.sys.Reminders
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BG = Locale("bg", "BG")

/** Поле за текст в стила на приложението. */
@Composable
fun Field(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, lines: Int = 1) {
    val p = LocalPal.current
    OutlinedTextField(value, onChange, modifier.fillMaxWidth().let { if (lines > 1) it.heightIn(min = 96.dp) else it }, singleLine = lines == 1, shape = RoundedCornerShape(18.dp),
        placeholder = { Text(placeholder, fontFamily = Body, fontSize = 15.sp, color = p.faint) },
        textStyle = TextStyle(fontFamily = Body, fontSize = 16.sp, color = p.ink),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.accent, unfocusedBorderColor = p.ink.copy(alpha = .1f), focusedContainerColor = p.surface2, unfocusedContainerColor = p.surface))
}

/** Сегментиран избор (две или три опции). */
@Composable
fun Segments(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surface).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Box(Modifier.weight(1f).press(RoundedCornerShape(18.dp)) { onPick(i) }.background(if (on) p.ink else androidx.compose.ui.graphics.Color.Transparent).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(o, color = if (on) p.bg else p.muted, fontFamily = Body, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
            }
        }
    }
}

/* ---------- фокус с паузи ---------- */

object Focus {
    val MODES = listOf(25 to 5, 50 to 10, 15 to 3)
    var phase by mutableStateOf<String?>(null)
        private set
    var endAt by mutableLongStateOf(0L)
        private set
    var cycles by mutableIntStateOf(0)
    private var job: Job? = null

    fun start(c: android.content.Context, ph: String) {
        val (w, b) = MODES[(Prefs.focusMode.toIntOrNull() ?: 0).coerceIn(0, 2)]
        val min = if (ph == "work") w else b
        phase = ph; endAt = System.currentTimeMillis() + min * 60_000L
        Reminders.once(c, endAt, if (ph == "work") "Време за пауза" else "Обратно към работа", if (ph == "work") "$b минути тиха пауза. Стани от екрана." else "Паузата свърши.", "focus")
        job?.cancel()
        job = Session.scope.launch {
            while (System.currentTimeMillis() < endAt) delay(500)
            if (ph == "work") { cycles++; Store.logSession(w * 60.0, "focus"); Sound.bell(528.0, 3.0); launch { Voice.say(Content.focus["breakStart"] ?: "") }; start(c, "break") }
            else { Sound.bell(660.0, 2.0); launch { Voice.say(Content.focus["workStart"] ?: "") }; start(c, "work") }
        }
    }
    fun stop(c: android.content.Context) { job?.cancel(); phase = null; Reminders.cancelOnce(c) }
}

@Composable
fun ColumnScope.FocusScreen() {
    val p = LocalPal.current; val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(500) } }
    val mode = (Prefs.focusMode.toIntOrNull() ?: 0).coerceIn(0, 2); val (w, b) = Focus.MODES[mode]
    TopBar("Фокус с паузи", "$w минути работа, $b пауза", action = Ic.info) { Nav.info("focus") }
    Lede("Работиш спокойно, а когато дойде паузата, телефонът ще те извика, дори ако приложението е затворено.", size = 14.sp)
    if (Focus.phase == null) Segments(Focus.MODES.map { "${it.first} / ${it.second}" }, mode) { Prefs.focusMode = "$it" }
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(R_CARD), strong = true).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(when (Focus.phase) { "work" -> "Работа"; "break" -> "Пауза"; else -> "Готов ли си?" }, if (Focus.phase == "break") p.mint else p.accent)
        Text(if (Focus.phase != null) fmt((Focus.endAt - now) / 1000.0) else fmt(w * 60.0), color = p.ink, fontFamily = Body, fontWeight = FontWeight.ExtraLight, fontSize = 72.sp, style = numStyle)
        Text("Завършени цикли: ${Focus.cycles}", color = p.muted, fontFamily = Body, fontSize = 13.sp)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Fab(Focus.phase != null) { if (Focus.phase != null) Focus.stop(ctx) else Focus.start(ctx, "work") }
    }
    if (Focus.phase == "break") {
        Eyebrow("Какво да правиш в паузата")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("Дишане", "1 минута", p.tiles[0], "lungs", Modifier.weight(1f), 120) { Prefs.breathPat = "sigh"; Prefs.breathDur = "1"; Nav.open("breathe") }
            Tile("Очи", "3½ мин", p.tiles[3], "eye", Modifier.weight(1f), 120) { Nav.open("eyes") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("Разтягане", "4½ мин", p.tiles[1], "sit", Modifier.weight(1f), 120) { Nav.open("stretch") }
            Tile("Разходка", "5 мин", p.tiles[2], "brain", Modifier.weight(1f), 120) { Prefs.walkMin = "5"; Nav.open("walk") }
        }
    }
}

/* ---------- 7 дни за начало ---------- */

object Program {
    var pending: ProgDay? = null
    fun done(): JSONObject = Store.obj("tp.prog")
    fun start(d: ProgDay) {
        pending = d
        when {
            d.sub2.isNotEmpty() -> Nav.open(d.sub2)
            d.tab == "breathe" -> { Prefs.breathPat = d.pat; if (d.dur.isNotEmpty()) Prefs.breathDur = d.dur; Nav.open("breathe") }
            d.tab == "meditate" -> { Prefs.medType = d.type; if (d.dur.isNotEmpty()) Prefs.medDur = d.dur; Nav.open("meditate") }
            else -> Nav.open(d.tab)
        }
    }
    /** Отбелязва деня, когато е завършена съответната практика. */
    fun complete(kind: String) {
        val p = pending ?: return
        if (p.kind != kind) return
        val o = done(); o.put("${p.d}", System.currentTimeMillis()); Store.putObj("tp.prog", o); pending = null; Stats.bump()
        Nav.say("Ден ${p.d} от програмата е готов")
    }
}

@Composable
fun ColumnScope.ProgramScreen() {
    val p = LocalPal.current
    Stats.version
    val done = Program.done(); val next = Content.program.firstOrNull { !done.has("${it.d}") }
    var sure by remember { mutableStateOf(false) }
    TopBar("7 дни за начало", "${done.length()} от ${Content.program.size} дни")
    Lede("Всеки ден е кратък и различен. Отметката се слага сама, когато завършиш практиката от тук.", size = 14.sp)
    Content.program.forEachIndexed { i, d ->
        val ok = done.has("${d.d}")
        Appear(i) {
            Row(Modifier.fillMaxWidth().softShadow(RoundedCornerShape(22.dp), p).press(RoundedCornerShape(22.dp)) { Program.start(d) }.background(p.surface).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(if (ok) p.accent else p.tiles[i % p.tiles.size].copy(alpha = .5f)), contentAlignment = Alignment.Center) {
                    if (ok) Icon(Fg.check, null, tint = p.accentInk, modifier = Modifier.size(22.dp))
                    else Text("${d.d}", color = p.tileInk, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text("Ден ${d.d}: ${d.title}", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(d.sub + if (next?.d == d.d) " · днес" else "", color = if (next?.d == d.d) p.accent else p.muted, fontFamily = Body, fontSize = 12.sp)
                }
                Icon(Fg.arrow, null, tint = p.muted, modifier = Modifier.size(20.dp))
            }
        }
    }
    if (done.length() > 0) Text(if (sure) "Натисни пак, за да изтриеш отметките" else "Започни програмата отначало", color = p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        modifier = Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(10.dp)).clickable { if (sure) { Store.putObj("tp.prog", JSONObject()); Stats.bump(); sure = false } else sure = true }.padding(8.dp))
}

/* ---------- три добри неща и вечерен преглед ---------- */

object JournalUi { var mode by mutableIntStateOf(0) }

@Composable
fun ColumnScope.JournalScreen() {
    val p = LocalPal.current
    Stats.version
    TopBar(if (JournalUi.mode == 0) "Три добри неща" else "Вечерен преглед", "Записите остават само на този телефон", action = Ic.info) { Nav.info("journal") }
    Segments(listOf("Три добри неща", "Вечерен преглед"), JournalUi.mode) { JournalUi.mode = it }
    if (JournalUi.mode == 0) {
        var mood by remember { mutableStateOf<Int?>(null) }
        val g = remember { mutableStateListOf("", "", "") }
        var k by remember { mutableStateOf("") }
        Eyebrow("Как се чувстваш?")
        ChipRow { Content.oldMoods.forEachIndexed { i, m -> Chip(m, mood == i) { mood = if (mood == i) null else i } } }
        Eyebrow("Благодарен съм за…")
        listOf("разходката по обяд", "разговор с приятел", "топлия чай").forEachIndexed { i, ph -> Field(g[i], { g[i] = it.take(200) }, ph) }
        Eyebrow("Едно мило нещо за себе си утре")
        Field(k, { k = it.take(300) }, "ще си легна до 23:00", lines = 3)
        Btn("Запази", Modifier.fillMaxWidth(), icon = Fg.check) {
            val gs = g.map { it.trim() }.filter { it.isNotEmpty() }
            if (gs.isEmpty() && k.isBlank() && mood == null) { Nav.say("Напиши поне едно нещо или избери настроение"); return@Btn }
            val l = Store.arr("tp.journal"); val n = JSONArray().put(JSONObject().put("t", System.currentTimeMillis()).put("m", mood ?: JSONObject.NULL).put("g", JSONArray(gs)).put("k", k.trim()))
            for (i in 0 until minOf(l.length(), 500)) n.put(l.get(i))
            Store.putArr("tp.journal", n); Store.logSession(60.0, "journal"); Stats.bump()
            g[0] = ""; g[1] = ""; g[2] = ""; k = ""; mood = null; Nav.say("Записано")
        }
    } else {
        val r = remember { mutableStateListOf("", "", "") }
        Lede("Три кратки въпроса преди сън. Пиши колкото искаш, дори само една дума.", size = 14.sp)
        Content.reviewQ.forEachIndexed { i, q -> Text(q, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp); Field(r[i], { r[i] = it.take(500) }, "", lines = 3) }
        Btn("Запази", Modifier.fillMaxWidth(), icon = Fg.moon) {
            if (r.all { it.isBlank() }) { Nav.say("Напиши поне един отговор"); return@Btn }
            val l = Store.arr("tp.journal"); val n = JSONArray().put(JSONObject().put("t", System.currentTimeMillis()).put("m", JSONObject.NULL).put("g", JSONArray()).put("k", "").put("r", JSONArray(r.map { it.trim() })))
            for (i in 0 until minOf(l.length(), 500)) n.put(l.get(i))
            Store.putArr("tp.journal", n); Store.logSession(60.0, "journal"); Stats.bump()
            r[0] = ""; r[1] = ""; r[2] = ""; JournalUi.mode = 0; Nav.say("Записано. Лека нощ.")
        }
    }
    JournalList()
}

/** Предишните записи от дневника (и пренесените от старата версия). */
@Composable
fun JournalList(limit: Int = 30) {
    val p = LocalPal.current
    Stats.version
    val l = Store.arr("tp.journal")
    if (l.length() == 0) { Text("Тук ще се появят записите ти.", color = p.muted, fontFamily = Body, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()); return }
    Text("Предишни записи", color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
    val fmt = DateTimeFormatter.ofPattern("EEE, d MMMM", BG)
    var sure by remember { mutableIntStateOf(-1) }
    for (i in 0 until minOf(l.length(), limit)) {
        val e = l.optJSONObject(i) ?: continue
        Card(Modifier.fillMaxWidth(), pad = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val m = if (e.isNull("m")) null else e.optInt("m", -1).takeIf { it >= 0 }
                    Text(fmt.format(Instant.ofEpochMilli(e.optLong("t")).atZone(ZoneId.systemDefault())) + (m?.let { " · " + Content.oldMoods.getOrNull(it) } ?: ""),
                        color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(if (sure == i) "Натисни пак" else "Изтрий", color = p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                            if (sure == i) { val a = Store.arr("tp.journal"); a.remove(i); Store.putArr("tp.journal", a); sure = -1; Stats.bump() } else sure = i
                        }.padding(4.dp))
                }
                e.optJSONArray("g")?.let { g -> for (j in 0 until g.length()) Text("•  " + g.optString(j), color = p.ink, fontFamily = Body, fontSize = 15.sp, lineHeight = 21.sp) }
                e.optString("k").takeIf { it.isNotBlank() }?.let { Text("Утре: $it", color = p.muted, fontFamily = Body, fontSize = 14.sp) }
                e.optJSONArray("r")?.let { r -> for (j in 0 until r.length()) r.optString(j).takeIf { it.isNotBlank() }?.let { a ->
                    Text(Content.reviewQ.getOrElse(j) { "" }, color = p.muted, fontFamily = Body, fontSize = 13.sp); Text(a, color = p.ink, fontFamily = Body, fontSize = 15.sp, lineHeight = 21.sp) } }
            }
        }
    }
}

/* ---------- рутини и напомняния ---------- */

private val WD = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        B(label, modifier = Modifier.weight(1f))
        RoundIcon(Ic.back, desc = "По-рано", size = 40.dp, onClick = onMinus)
        Text(value, color = p.ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp, style = numStyle, modifier = Modifier.width(76.dp), textAlign = TextAlign.Center)
        RoundIcon(Ic.chev, desc = "По-късно", size = 40.dp, onClick = onPlus)
    }
}
private fun shift(t: String, minutes: Int): String {
    val (h, m) = t.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: 8) to (it.getOrNull(1)?.toIntOrNull() ?: 0) }
    val x = ((h * 60 + m + minutes) % 1440 + 1440) % 1440
    return "%02d:%02d".format(x / 60, x % 60)
}

@Composable
fun ColumnScope.RoutinesScreen() {
    val p = LocalPal.current; val ctx = LocalContext.current
    Stats.version
    fun sync() { Reminders.sync(ctx); Stats.bump() }
    TopBar("Рутини и напомняния", "Кога да спреш за малко")
    Eyebrow("Всеки ден")
    ListBox {
        SwitchRow("Дневно напомняне", "Няколко спокойни вдишвания", Prefs.daily) { Prefs.daily = it; sync() }
        if (Prefs.daily) { Divider(); Stepper("Час", Prefs.dailyAt, { Prefs.dailyAt = shift(Prefs.dailyAt, -15); sync() }, { Prefs.dailyAt = shift(Prefs.dailyAt, 15); sync() }) }
        Divider()
        SwitchRow("Очи 20-20-20", "На всеки 20 минути в работно време", Prefs.eyesRem) { Prefs.eyesRem = it; sync() }
        if (Prefs.eyesRem) {
            Divider()
            val f = Prefs.eyesFrom.toIntOrNull() ?: 9; val t = Prefs.eyesTo.toIntOrNull() ?: 18
            Stepper("От", "$f:00", { if (f > 5) { Prefs.eyesFrom = "${f - 1}"; sync() } }, { if (f < t - 1) { Prefs.eyesFrom = "${f + 1}"; sync() } })
            Stepper("До", "$t:00", { if (t > f + 1) { Prefs.eyesTo = "${t - 1}"; sync() } }, { if (t < 23) { Prefs.eyesTo = "${t + 1}"; sync() } })
        }
    }
    Eyebrow("Моите рутини")
    val list = Store.arr("tp.routines")
    var sure by remember { mutableIntStateOf(-1) }
    ListBox {
        if (list.length() == 0) Text("Още нямаш рутини. Добави първата отдолу.", color = p.muted, fontFamily = Body, fontSize = 14.sp, modifier = Modifier.padding(18.dp))
        for (i in 0 until list.length()) {
            val r = list.optJSONObject(i) ?: continue
            if (i > 0) Divider()
            val days = r.optJSONArray("days")?.let { a -> (0 until a.length()).map { a.optInt(it) } } ?: emptyList()
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    B("${Reminders.KINDS[r.optString("kind")]?.first ?: "Дишане"} · ${r.optString("at")}")
                    Text(if (days.size == 7) "всеки ден" else days.joinToString(", ") { WD[(it - 1).coerceIn(0, 6)] }, color = p.muted, fontFamily = Body, fontSize = 13.sp)
                }
                Text(if (sure == i) "Сигурен ли си?" else "Изтрий", color = p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { if (sure == i) { val a = Store.arr("tp.routines"); a.remove(i); Store.putArr("tp.routines", a); sure = -1; sync() } else sure = i }.padding(6.dp))
                androidx.compose.material3.Switch(r.optBoolean("on", true), { on -> val a = Store.arr("tp.routines"); a.optJSONObject(i)?.put("on", on); Store.putArr("tp.routines", a); sync() },
                    colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = p.accent))
            }
        }
    }
    Eyebrow("Нова рутина")
    var kind by remember { mutableStateOf("both") }
    val days = remember { mutableStateListOf(1, 2, 3, 4, 5) }
    var at by remember { mutableStateOf("07:30") }
    ChipRow { Reminders.KINDS.forEach { (k, v) -> Chip(v.first, kind == k) { kind = k } } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        WD.forEachIndexed { i, d ->
            val on = (i + 1) in days
            Box(Modifier.weight(1f).press(RoundedCornerShape(14.dp)) { if (on) days.remove(i + 1) else days.add(i + 1) }.background(if (on) p.ink else p.surface).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(d, color = if (on) p.bg else p.muted, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
    ListBox { Stepper("Час", at, { at = shift(at, -15) }, { at = shift(at, 15) }) }
    Btn("Добави рутина", Modifier.fillMaxWidth(), icon = Ic.bell) {
        if (days.isEmpty()) { Nav.say("Избери поне един ден"); return@Btn }
        val a = Store.arr("tp.routines"); a.put(JSONObject().put("kind", kind).put("days", JSONArray(days.sorted())).put("at", at).put("on", true)); Store.putArr("tp.routines", a)
        sync(); Nav.say("Рутината е добавена")
    }
    Spacer(Modifier.height(4.dp))
    Text("Напомнянията идват като известия. Ако не идват, разреши известията за приложението в настройките на телефона.", color = p.muted, fontFamily = Body, fontSize = 12.sp, lineHeight = 17.sp)
}
