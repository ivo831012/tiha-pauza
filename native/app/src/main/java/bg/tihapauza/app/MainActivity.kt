package bg.tihapauza.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import bg.tihapauza.app.audio.Haptic
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Store
import bg.tihapauza.app.sys.Migration
import bg.tihapauza.app.sys.Updater
import bg.tihapauza.app.ui.App
import bg.tihapauza.app.ui.Nav
import bg.tihapauza.app.ui.Session
import bg.tihapauza.app.ui.TihaTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (CrashLog.showIfAny(this)) return
        CrashLog.install(this)
        CrashLog.step(this, "1 начало")
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        Store.init(this); CrashLog.step(this, "2 данни")
        Content.init(this); CrashLog.step(this, "3 съдържание")
        Haptic.init(this); CrashLog.step(this, "4 вибрация")
        Voice.init(this); CrashLog.step(this, "5 глас")
        Session.init(this); CrashLog.step(this, "6 сесия")
        Migration.run(this) { }
        runCatching { bg.tihapauza.app.sys.Reminders.sync(this) }
        Nav.exitApp = { runCatching { finishAndRemoveTask() } }
        Session.onDone = { bg.tihapauza.app.ui.Program.complete(it) }
        handleGo(intent)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        CrashLog.step(this, "7 интерфейс")
        setContent {
            TihaTheme {
                App()
                LaunchedEffect(Unit) { delay(4000); CrashLog.ok(this@MainActivity) }
                LaunchedEffect(Unit) {
                    if (Prefs.autoUpd) {
                        delay(2500); Updater.check(this@MainActivity)
                        if (Updater.state.value is Updater.St.Available) Nav.say("Има нова версия. Обнови я от Профил")
                    }
                }
            }
        }
    }

    /** Практиките не текат при заключен екран или скрито приложение (без заспиването и разходката). */
    private var pausedByStop = false
    override fun onStop() {
        super.onStop()
        val a = bg.tihapauza.app.ui.Session.active
        if (a != null && a !in setOf("sleep", "walk") && !bg.tihapauza.app.ui.Session.paused) { bg.tihapauza.app.ui.Session.togglePause(); pausedByStop = true }
    }
    override fun onStart() {
        super.onStart()
        if (pausedByStop) { pausedByStop = false; if (bg.tihapauza.app.ui.Session.paused) bg.tihapauza.app.ui.Nav.say("Практиката е на пауза. Натисни ▶, за да продължиш") }
    }

    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); handleGo(intent) }

    /** Отваря практиката от докоснато напомняне. */
    private fun handleGo(i: android.content.Intent?) {
        val go = i?.getStringExtra("go") ?: return
        i.removeExtra("go")
        when (go) {
            "both", "breathe" -> Nav.open("breathe")
            "wimhof" -> { Prefs.breathPat = "wimhof"; Nav.open("breathe") }
            "meditate" -> Nav.open("meditate")
            else -> Nav.open(go)
        }
    }
}
