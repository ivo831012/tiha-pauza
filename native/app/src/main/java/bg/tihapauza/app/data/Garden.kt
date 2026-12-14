package bg.tihapauza.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters

/**
 * Тефтерът с печати – тихата игра за навик. Всичко е само на телефона (ключ „tp.garden“ остава от градинката).
 *  · всеки ден получава печат; в него се отпечатват трите вида пауза: Дъх, Очи и тяло, Ум
 *  · ден с трите вида е „пълен ден“ – печатът получава двоен кант
 *  · точки за минутите практика → нива (от чист лист до година тишина)
 *  · поредица с един почивен ден на седмица
 *  · значки и седмично предизвикателство
 */
object Garden {
    const val BREATH = 0; const val BODY = 1; const val MIND = 2
    val PETALS = listOf("Дъх", "Очи и тяло", "Ум")
    /** Къде да отиде човек, за да отпечата съответния знак в печата за деня. */
    val PETAL_GO = listOf("breathe", "eyes", "meditate")

    fun petalOf(kind: String): Int? = when (kind) {
        "breathe", "wimhof", "sleep", "bolt" -> BREATH
        "eyes", "stretch", "pmr", "cold" -> BODY
        "medit", "meditate", "walk", "ground", "brain", "journal", "focus" -> MIND
        else -> null
    }

    data class Level(val name: String, val from: Int)
    val LEVELS = listOf(
        Level("Чист лист", 0), Level("Първи печат", 25), Level("Първа страница", 70), Level("Няколко страници", 140), Level("Седмица тишина", 240),
        Level("Тетрадка", 380), Level("Пълна тетрадка", 560), Level("Тефтер", 800), Level("Дебел тефтер", 1100),
        Level("Сезон", 1500), Level("Половин година", 2000), Level("Година тишина", 2700))

    data class Badge(val id: String, val name: String, val desc: String)
    val BADGES = listOf(
        Badge("first", "Първи печат", "Първото ти упражнение"),
        Badge("bloom1", "Пълен ден", "Трите вида пауза в един ден"),
        Badge("early", "Ранобудник", "Упражнение преди 8 сутринта"),
        Badge("owl", "Нощна птица", "Заспа с приложението"),
        Badge("eyes5", "Орлово око", "Почивка за очите 5 дни подред"),
        Badge("explorer", "Изследовател", "Пробва 8 различни практики"),
        Badge("min100", "100 минути", "100 минути спокойствие общо"),
        Badge("streak7", "Седмица подред", "7 дни поредица"),
        Badge("streak30", "Месец подред", "30 дни поредица"),
        Badge("blooms10", "Десет пълни дни", "10 дни с трите вида пауза"),
        Badge("wim3", "Леден дъх", "Wim Hof 3 пъти"),
        Badge("journal7", "Благодарно сърце", "7 записа в дневника"))

    data class Challenge(val id: String, val text: String, val target: Int)
    private val CHALLENGES = listOf(
        Challenge("eyes", "5 почивки за очите", 5),
        Challenge("wimhof", "3 пъти Wim Hof", 3),
        Challenge("medit", "4 медитации", 4),
        Challenge("bloom", "3 пълни дни", 3),
        Challenge("sleep", "2 вечери заспиване с приложението", 2),
        Challenge("breathmin", "30 минути дишане", 30),
        Challenge("days", "Практика в 6 различни дни", 6),
        Challenge("stretch", "3 пъти разтягане", 3))

    const val BLOOM_BONUS = 10; const val BADGE_BONUS = 15; const val CHALLENGE_BONUS = 30
    private const val DAY_CAP = 40

    /* ---------- съхранение ---------- */
    private fun g(): JSONObject = Store.obj("tp.garden")
    private fun save(o: JSONObject) { Store.putObj("tp.garden", o); Stats.bump() }

    data class Ev(val t: Long, val kind: String, val sec: Int, val done: Boolean) {
        val day: LocalDate get() = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()
        val hour: Int get() = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).hour
    }
    fun events(o: JSONObject = g()): List<Ev> {
        val a = o.optJSONArray("ev") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i -> a.optJSONArray(i)?.let { Ev(it.optLong(0), it.optString(1), it.optInt(2), it.optInt(3) == 1) } }
    }
    fun drops(): Int = g().optInt("drops")

    /** Резултатът от последната практика – за екрана „Готово“. */
    data class Gain(val drops: Int, val petal: Int?, val bloomed: Boolean, val levelUp: Level?, val badges: List<Badge>, val challenge: Challenge?)
    var last: Gain? = null
        private set
    fun clearLast() { last = null }

    /** Листенцето брои, ако упражнението е завършено или е траяло поне минута и половина. */
    private fun counts(e: Ev) = e.done || e.sec >= 90

    fun petalsOn(day: LocalDate, ev: List<Ev> = events()): Set<Int> =
        ev.filter { it.day == day && counts(it) }.mapNotNull { petalOf(it.kind) }.toSet()

    /** Записва практика. Вика се от Store.logSession. */
    fun add(kind: String, sec: Double, done: Boolean) {
        if (sec < 20 && !done) return
        val k = if (kind == "breathe" && Prefs.breathPat == "wimhof") "wimhof" else kind
        val o = g(); val before = events(o); val today = LocalDate.now()
        val petalsBefore = petalsOn(today, before); val levelBefore = level(o.optInt("drops"))
        val e = Ev(System.currentTimeMillis(), k, sec.toInt(), done)
        val a = o.optJSONArray("ev") ?: JSONArray()
        a.put(JSONArray().put(e.t).put(e.kind).put(e.sec).put(if (done) 1 else 0))
        while (a.length() > 3000) a.remove(0)
        o.put("ev", a)
        // капки: минутите (с дневен таван) + 3 за завършено
        val todayMin = o.optJSONObject("cap")?.takeIf { it.optString("d") == today.toString() }?.optInt("n") ?: 0
        val mins = maxOf(1, (sec / 60).toInt()).coerceAtMost(maxOf(0, DAY_CAP - todayMin))
        o.put("cap", JSONObject().put("d", today.toString()).put("n", todayMin + mins))
        var gain = mins + (if (done) 3 else 0)
        val all = before + e
        val petalsAfter = petalsOn(today, all)
        val bloomed = petalsBefore.size < 3 && petalsAfter.size == 3
        if (bloomed) gain += BLOOM_BONUS
        // значки
        val got = o.optJSONObject("badges") ?: JSONObject()
        val newBadges = BADGES.filter { !got.has(it.id) && earned(it.id, all) }
        newBadges.forEach { got.put(it.id, today.toString()); gain += BADGE_BONUS }
        o.put("badges", got)
        // седмичното предизвикателство
        val ch = challenge(); val wk = weekKey(today)
        val claimed = o.optJSONObject("chal") ?: JSONObject()
        val chDone = !claimed.has(wk) && progress(ch, all) >= ch.target
        if (chDone) { claimed.put(wk, ch.id); gain += CHALLENGE_BONUS }
        o.put("chal", claimed)
        val total = o.optInt("drops") + gain
        o.put("drops", total)
        save(o)
        val lv = level(total)
        last = Gain(gain, petalOf(k)?.takeIf { it !in petalsBefore && it in petalsAfter }, bloomed,
            lv.takeIf { it != levelBefore }, newBadges, ch.takeIf { chDone })
    }

    /* ---------- нива ---------- */
    fun level(d: Int = drops()): Level = LEVELS.last { d >= it.from }
    fun levelIndex(d: Int = drops()): Int = LEVELS.indexOf(level(d))
    /** 0..1 до следващото ниво. */
    fun levelProgress(d: Int = drops()): Float {
        val i = levelIndex(d); val next = LEVELS.getOrNull(i + 1) ?: return 1f
        return ((d - LEVELS[i].from).toFloat() / (next.from - LEVELS[i].from)).coerceIn(0f, 1f)
    }
    fun toNext(d: Int = drops()): Int? = LEVELS.getOrNull(levelIndex(d) + 1)?.let { it.from - d }

    /* ---------- настроение на растението ---------- */
    /** 0 = цъфнала днес, 1 = доволна, 2 = жадна (вчера), 3 = увехнала (2+ дни), -1 = още нищо */
    fun mood(ev: List<Ev> = events()): Int {
        if (ev.isEmpty()) return -1
        val today = LocalDate.now(); val p = petalsOn(today, ev)
        if (p.size == 3) return 0
        if (ev.any { it.day == today }) return 1
        val lastDay = ev.maxOf { it.day }
        return if (lastDay >= today.minusDays(1)) 2 else 3
    }

    /* ---------- поредица с почивен ден ---------- */
    data class Streak(val days: Int, val restUsedThisWeek: Boolean, val todayDone: Boolean)
    fun streak(ev: List<Ev> = events()): Streak {
        val days = ev.map { it.day }.toSet() + legacyDays()
        val today = LocalDate.now(); val todayDone = today in days
        var d = if (todayDone) today else today.minusDays(1)
        var n = 0; val restWeeks = mutableSetOf<String>(); var restThisWeek = false
        var guard = 0
        while (guard++ < 4000) {
            if (d in days) { n++; d = d.minusDays(1); continue }
            val wk = weekKey(d)
            // почивен ден: един на седмица, само ако преди него има практика
            if (wk !in restWeeks && d.minusDays(1) in days && n > 0) { restWeeks += wk; if (wk == weekKey(today)) restThisWeek = true; d = d.minusDays(1); continue }
            break
        }
        return Streak(n, restThisWeek, todayDone)
    }
    /** Дните от стария дневник (преди градинката), за да не се губи поредицата. */
    private fun legacyDays(): Set<LocalDate> {
        val log = Store.obj("tp.log"); val out = mutableSetOf<LocalDate>()
        log.keys().forEach { k -> runCatching { out += LocalDate.parse(k) } }
        return out
    }

    /* ---------- значки ---------- */
    fun badges(): Map<String, String> { val b = g().optJSONObject("badges") ?: return emptyMap(); return b.keys().asSequence().associateWith { b.optString(it) } }

    private fun earned(id: String, ev: List<Ev>): Boolean = when (id) {
        "first" -> ev.isNotEmpty()
        "bloom1" -> bloomDays(ev) >= 1
        "early" -> ev.any { it.hour < 8 && it.hour >= 4 }
        "owl" -> ev.any { it.kind == "sleep" && it.done }
        "eyes5" -> run5(ev.filter { it.kind == "eyes" && counts(it) }.map { it.day }.toSet())
        "explorer" -> ev.map { it.kind }.toSet().size >= 8
        "min100" -> ev.sumOf { it.sec } >= 6000
        "streak7" -> streak(ev).days >= 7
        "streak30" -> streak(ev).days >= 30
        "blooms10" -> bloomDays(ev) >= 10
        "wim3" -> ev.count { it.kind == "wimhof" && counts(it) } >= 3
        "journal7" -> ev.count { it.kind == "journal" } >= 7
        else -> false
    }
    private fun run5(days: Set<LocalDate>) = days.any { d -> (1..4).all { days.contains(d.plusDays(it.toLong())) } }
    fun bloomDays(ev: List<Ev> = events()): Int = ev.groupBy { it.day }.count { (_, l) -> l.filter { counts(it) }.mapNotNull { petalOf(it.kind) }.toSet().size == 3 }
    fun bloomed(day: LocalDate, ev: List<Ev> = events()) = petalsOn(day, ev).size == 3

    /* ---------- седмично предизвикателство ---------- */
    fun weekKey(d: LocalDate) = "${d.get(IsoFields.WEEK_BASED_YEAR)}-${d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"
    fun challenge(d: LocalDate = LocalDate.now()): Challenge = CHALLENGES[Math.floorMod(d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) + d.get(IsoFields.WEEK_BASED_YEAR), CHALLENGES.size)]
    fun challengeClaimed(): Boolean = g().optJSONObject("chal")?.has(weekKey(LocalDate.now())) == true
    fun progress(c: Challenge = challenge(), ev: List<Ev> = events()): Int {
        val mon = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val wk = ev.filter { !it.day.isBefore(mon) }
        return when (c.id) {
            "eyes" -> wk.count { it.kind == "eyes" && counts(it) }
            "wimhof" -> wk.count { it.kind == "wimhof" && counts(it) }
            "medit" -> wk.count { it.kind == "medit" && counts(it) }
            "bloom" -> wk.groupBy { it.day }.count { (_, l) -> l.filter { counts(it) }.mapNotNull { petalOf(it.kind) }.toSet().size == 3 }
            "sleep" -> wk.count { it.kind == "sleep" && it.done }
            "breathmin" -> wk.filter { petalOf(it.kind) == BREATH }.sumOf { it.sec } / 60
            "days" -> wk.map { it.day }.toSet().size
            "stretch" -> wk.count { it.kind == "stretch" && counts(it) }
            else -> 0
        }.coerceAtMost(c.target)
    }

    /* ---------- текст за вечерното напомняне ---------- */
    /** null = цветето вече е цъфнало, няма нужда от напомняне. */
    fun reminderText(): Pair<String, String>? {
        val ev = events(); val p = petalsOn(LocalDate.now(), ev)
        if (p.size == 3) return null
        val missing = (0..2).filter { it !in p }.map { PETALS[it] }
        return if (p.isEmpty()) "Печатът за днес още липсва" to "Една кратка пауза и денят остава в тефтера."
        else "Остава ти ${missing.joinToString(" и ")}" to "Няколко минути и денят става пълен."
    }
}
