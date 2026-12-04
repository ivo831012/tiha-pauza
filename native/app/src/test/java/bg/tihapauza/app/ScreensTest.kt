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
    }

    private fun shot(name: String) {
        repeat(25) { rule.mainClock.advanceTimeBy(100); shadowOf(Looper.getMainLooper()).idle() }
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(android.graphics.Color.WHITE); v.draw(Canvas(bmp))
        val dir = File("build/shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
        DoneUi.set(300.0, "Дишане 4-7-8"); Nav.show("done"); shot("09-gotovo")
        Nav.go(2); Nav.open("sleep"); shot("10-zaspivane")
        val subs = listOf("stretch", "pmr", "ground", "cold", "bolt", "walk", "sounds", "focus", "brain", "program", "journal", "routines")
        subs.forEachIndexed { i, s -> Nav.open(s); shot("12-${"%02d".format(i)}-$s") }
        listOf("schulte", "seq", "nback", "stroop", "pairs").forEach { g -> BrainUi.game = g; Nav.open("brain"); shot("13-igra-$g") }
        BrainUi.game = null
        JournalUi.mode = 1; Nav.open("journal"); shot("14-vecheren")
        Prefs.palette = "warmnight"; Nav.go(0); shot("11-nachalo-noshtem")
        Nav.go(1); shot("11-praktiki-noshtem")
        Nav.open("breathe"); shot("11-dishane-noshtem")
    }
}
