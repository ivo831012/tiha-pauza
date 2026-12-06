package bg.tihapauza.app.sys

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import bg.tihapauza.app.MainActivity
import bg.tihapauza.app.R
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Store
import org.json.JSONArray
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Напомняния без интернет: ежедневно, „очи 20-20-20“ в работно време, рутини по дни и час,
 * и еднократно (края на фокус периода). Всяко известие при показване си насрочва следващото.
 */
object Reminders {
    private const val CH = "remind"
    const val DAILY = 1000; const val GARDEN = 2000; const val EYES = 3000; const val ROUT = 5000; const val FOCUS = 9001

    val KINDS = linkedMapOf(
        "breathe" to ("Дишане" to "Време е за няколко спокойни вдишвания."),
        "meditate" to ("Медитация" to "Време е за медитация. Седни удобно."),
        "both" to ("Дишане и медитация" to "Няколко вдишвания, после медитация."),
        "eyes" to ("Очи" to "Почивка за очите: 3½ минути."),
        "stretch" to ("Разтягане" to "Време е да раздвижиш врата и раменете."),
        "wimhof" to ("Wim Hof" to "Време е за дишане по метода на Wim Hof."),
        "pmr" to ("Мускулна релаксация" to "Време е да отпуснеш тялото."),
        "sleep" to ("Заспиване" to "Време е да се подготвиш за сън."))

    data class Item(val id: Int, val title: String, val body: String, val go: String, val h: Int, val m: Int, val weekday: Int = 0)

    /** Всички повтарящи се напомняния според настройките. */
    fun items(): List<Item> {
        val out = mutableListOf<Item>()
        if (Prefs.daily) { val (h, m) = hm(Prefs.dailyAt); out += Item(DAILY, "Тиха пауза", "Време е за няколко спокойни вдишвания.", "breathe", h, m) }
        if (Prefs.gardenRem) { val (h, m) = hm(Prefs.gardenAt); out += Item(GARDEN, "Градинката", "", "garden", h, m) }
        if (Prefs.eyesRem) {
            val from = Prefs.eyesFrom.toIntOrNull() ?: 9; val to = Prefs.eyesTo.toIntOrNull() ?: 18; var i = 0
            for (h in from until to) for (m in listOf(20, 40, 0)) {
                val hh = if (m == 0) h + 1 else h; if (hh > to) continue
                out += Item(EYES + i++, "Почивка за очите", "20-20-20: погледни нещо далеч за 20 секунди.", "eyes", hh, m)
            }
        }
        val r = Store.arr("tp.routines")
        for (ri in 0 until r.length()) {
            val o = r.optJSONObject(ri) ?: continue
            if (!o.optBoolean("on", true)) continue
            val k = KINDS[o.optString("kind")] ?: KINDS["breathe"]!!; val (h, m) = hm(o.optString("at", "07:30"))
            val days = o.optJSONArray("days") ?: JSONArray()
            for (j in 0 until days.length()) { val d = days.optInt(j); out += Item(ROUT + ri * 10 + d, "Тиха пауза · ${k.first}", k.second, o.optString("kind"), h, m, d) }
        }
        return out
    }

    private fun hm(s: String): Pair<Int, Int> = s.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: 8) to (it.getOrNull(1)?.toIntOrNull() ?: 0) }

    private fun nextTime(x: Item): Long {
        val now = LocalDateTime.now(); var d = LocalDate.now()
        repeat(8) {
            val t = LocalDateTime.of(d, LocalTime.of(x.h.coerceIn(0, 23), x.m))
            if (t.isAfter(now) && (x.weekday == 0 || d.dayOfWeek == DayOfWeek.of(x.weekday))) return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            d = d.plusDays(1)
        }
        return System.currentTimeMillis() + 86_400_000L
    }

    private fun pi(c: Context, id: Int, it: Item?): PendingIntent {
        val i = Intent(c, ReminderReceiver::class.java).setAction("tiha.remind.$id")
        if (it != null) i.putExtra("id", it.id).putExtra("title", it.title).putExtra("body", it.body).putExtra("go", it.go).putExtra("h", it.h).putExtra("m", it.m).putExtra("wd", it.weekday)
        return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun am(c: Context) = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(c: Context, it: Item, at: Long = nextTime(it)) = runCatching { am(c).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, it.id, it)) }

    /** Пренасрочва всичко наново (при промяна на настройките и след рестарт на телефона). */
    fun sync(c: Context) {
        val old = Store.str("rem.ids").split(',').mapNotNull { it.toIntOrNull() }
        old.forEach { runCatching { am(c).cancel(pi(c, it, null)) } }
        val list = items(); list.forEach { schedule(c, it) }
        Store.putStr("rem.ids", list.joinToString(",") { "${it.id}" })
    }

    /** Еднократно напомняне (фокус таймер). */
    fun once(c: Context, at: Long, title: String, body: String, go: String) = schedule(c, Item(FOCUS, title, body, go, -1, 0), at)
    fun cancelOnce(c: Context) = runCatching { am(c).cancel(pi(c, FOCUS, null)) }

    fun show(c: Context, id: Int, title: String, body: String, go: String) {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CH, "Напомняния", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, id, Intent(c, MainActivity::class.java).putExtra("go", go).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, CH).setSmallIcon(R.drawable.ic_stat_icon).setContentTitle(title).setContentText(body)
            .setContentIntent(open).setAutoCancel(true).build()
        runCatching { nm.notify(id, n) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Store.init(c)
        val id = i.getIntExtra("id", 0); val h = i.getIntExtra("h", -1)
        if (id == Reminders.GARDEN) {
            // градинката: текстът се решава сега и не се показва, ако цветето вече е цъфнало
            bg.tihapauza.app.data.Garden.reminderText()?.let { (t, b) -> Reminders.show(c, id, t, b, "garden") }
        } else Reminders.show(c, id, i.getStringExtra("title") ?: "Тиха пауза", i.getStringExtra("body") ?: "", i.getStringExtra("go") ?: "breathe")
        // повтарящите се си насрочват следващия път
        if (h >= 0) Reminders.schedule(c, Reminders.Item(id, i.getStringExtra("title") ?: "", i.getStringExtra("body") ?: "", i.getStringExtra("go") ?: "", h, i.getIntExtra("m", 0), i.getIntExtra("wd", 0)))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { Store.init(c); Reminders.sync(c) }
}
