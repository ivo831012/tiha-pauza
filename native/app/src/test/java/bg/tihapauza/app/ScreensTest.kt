package bg.tihapauza.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.robolectric.Shadows.shadowOf
import androidx.test.core.app.ApplicationProvider
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Store
import bg.tihapauza.app.ui.App
import bg.tihapauza.app.ui.BrainUi
import bg.tihapauza.app.ui.JournalUi
import bg.tihapauza.app.ui.CheckinUi
import bg.tihapauza.app.ui.DoneUi
import bg.tihapauza.app.ui.Nav
import bg.tihapauza.app.ui.TihaTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.ui.drawFigure
import bg.tihapauza.app.ui.lungsArt
import bg.tihapauza.app.ui.noseArt
import bg.tihapauza.app.ui.meditatorArt
import bg.tihapauza.app.ui.faceArt

/** Снимки на всички екрани (за проверка на подредбата в CI). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xxhdpi")
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun seed() {
        val c = ApplicationProvider.getApplicationContext<android.content.Context>()
        Store.init(c); Content.init(c)
        val log = JSONObject(); val moods = JSONArray(); val now = LocalDate.now()
        listOf(6 to 3, 5 to 2, 4 to 4, 3 to 1, 2 to 3, 1 to 4).forEach { (d, m) ->
            val day = now.minusDays(d.toLong()).toString()
            log.put(day, JSONObject().put("s", 300 + d * 60).put("n", 2))
            moods.put(JSONObject().put("t", System.currentTimeMillis() - d * 86_400_000L).put("d", day).put("m", m).put("n", if (d == 3) "Много срещи днес" else "").put("w", if (d == 2) "after" else "day").put("x", "Дишане 4-7-8"))
        }
        Store.putObj("tp.log", log); Store.putArr("tp.mood2", moods)
        Prefs.name = "Иво"
        // градинката: 6 дни назад с различни листенца
        val ev = JSONArray(); val kinds = listOf("breathe", "eyes", "medit", "stretch", "walk", "sleep")
        for (d in 6 downTo 1) for ((j, k) in kinds.take(if (d % 2 == 0) 3 else 2 + (d % 3)).withIndex()) {
            val t = System.currentTimeMillis() - d * 86_400_000L + j * 3_600_000L
            ev.put(JSONArray().put(t).put(k).put(240).put(1))
        }
        Store.putObj("tp.garden", JSONObject().put("ev", ev).put("drops", 262).put("badges", JSONObject().put("first", now.minusDays(6).toString()).put("bloom1", now.minusDays(4).toString()).put("early", now.minusDays(3).toString())))
    }

    private fun shot(name: String) {
        repeat(25) { rule.mainClock.advanceTimeBy(100); shadowOf(Looper.getMainLooper()).idle() }
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(android.graphics.Color.WHITE); v.draw(Canvas(bmp))
        val dir = File("build/shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Всички пози и илюстрации на листове за проверка. */
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    @Test fun art() {
        seed()
        rule.mainClock.autoAdvance = false
        var page by androidx.compose.runtime.mutableStateOf(0)
        val names = Content.poses.keys.toList()
        rule.setContent { TihaTheme {
            val pal = bg.tihapauza.app.ui.LocalPal.current
            androidx.compose.foundation.layout.FlowRow(androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color(0xFFF6EFE6))) {
                if (page < 2) names.drop(page * 36).take(36).forEachIndexed { i, n ->
                    androidx.compose.foundation.layout.Box {
                        androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(96.dp)) { val ps = Content.poses[n]!!; drawFigure(ps.v, ps.front, ps.props, bg.tihapauza.app.ui.figColors(i, false)) }
                        androidx.compose.material3.Text(n, fontSize = 9.sp)
                    }
                } else {
                    val st = listOf("in", "hold", "out", "outm")
                    st.forEachIndexed { i, ph -> androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(190.dp)) { lungsArt(pal, i / 3f, ph, .3f) } }
                    st.forEach { ph -> androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(190.dp)) { noseArt(pal, ph, .3f) } }
                    androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(190.dp)) { drawRect(androidx.compose.ui.graphics.Color(0xFF6E9C8E)); meditatorArt(.5f) }
                    androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(190.dp)) { faceArt(-1f, 0f, false, false, false) }
                    androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(190.dp)) { faceArt(0f, 0f, false, true, false, cross = 1f) }
                    androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(190.dp)) { faceArt(0f, 0f, true, true, true) }
                }
            }
        } }
        for (i in 0..2) { page = i; shot("21-art-$i") }
    }

    @Test fun screens() {
        seed()
        rule.mainClock.autoAdvance = false
        rule.setContent { TihaTheme { App() } }
        shot("01-nachalo")
        for (i in 0..4) { Nav.cat = i; Nav.go(1); shot("02-praktiki-$i") }
        Nav.go(2); shot("03-dnevnik")
        Nav.go(3); shot("04-profil")
        CheckinUi.mood = 1; Nav.open("checkin"); shot("05-kak-si-1")
        CheckinUi.mood = 4; shot("05-kak-si-4")
        Prefs.breathPat = "478"; Nav.open("breathe"); shot("06-dishane")
        Prefs.breathPat = "wimhof"; Nav.open("breathe"); shot("06-wimhof")
        Prefs.medType = "body"; Nav.open("meditate"); shot("07-meditacia")
        Nav.open("eyes"); shot("08-ochi")
        bg.tihapauza.app.ui.EyeUi.nb = true; Nav.open("eyes"); shot("17-ochi-norbekov"); bg.tihapauza.app.ui.EyeUi.nb = false
        for (r in listOf("desk", "back", "morning", "night")) { Prefs.stretchProg = r; Nav.open("stretch"); shot("19-razt-$r") }
        Prefs.breathPat = "sip"; Nav.open("breathe"); shot("20-dishane-glatki")
        Prefs.breathPat = "hum"; Nav.open("breathe"); shot("20-dishane-brumchene")
        Prefs.breathPat = "ladder"; Nav.open("breathe"); shot("20-dishane-stalba")
        Prefs.anim = "nose"; Prefs.breathPat = "478"; Nav.open("breathe"); shot("20-dishane-nos"); Prefs.anim = "lungs"
        for (m in listOf("space", "kind", "shuffle")) { Prefs.medType = m; Nav.open("meditate"); shot("18-med-$m") }
        bg.tihapauza.app.data.Garden.add("breathe", 300.0, true)
        DoneUi.set(300.0, "Дишане 4-7-8"); Nav.show("done"); shot("09-gotovo")
        Nav.open("garden"); shot("15-gradinka")
        for (lv in listOf(0, 1, 2, 3, 4, 5, 6, 7, 9, 10, 11)) { Store.putObj("tp.garden", Store.obj("tp.garden").put("drops", bg.tihapauza.app.data.Garden.LEVELS[lv].from)); bg.tihapauza.app.data.Stats.bump(); Nav.go(0); shot("16-nivo-%02d".format(lv)) }
        Nav.go(2); Nav.open("sleep"); shot("10-zaspivane")
        val subs = listOf("stretch", "pmr", "ground", "cold", "bolt", "walk", "sounds", "focus", "brain", "program", "journal", "routines")
        subs.forEachIndexed { i, s -> Nav.open(s); shot("12-${"%02d".format(i)}-$s") }
        listOf("schulte", "seq", "nback", "stroop", "pairs").forEach { g -> BrainUi.game = g; Nav.open("brain"); shot("13-igra-$g") }
        BrainUi.game = null
        JournalUi.mode = 1; Nav.open("journal"); shot("14-vecheren")
        Prefs.palette = "papernight"; Nav.go(0); shot("11-nachalo-noshtem")
        Nav.go(1); shot("11-praktiki-noshtem")
        Nav.open("breathe"); shot("11-dishane-noshtem")
    }
}
