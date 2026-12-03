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
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        Store.init(this); Content.init(this); Haptic.init(this); Voice.init(this); Session.init(this)
        Migration.run(this) { }
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        setContent {
            TihaTheme {
                App()
                LaunchedEffect(Unit) {
                    if (Prefs.autoUpd) {
                        delay(2500); Updater.check(this@MainActivity)
                        if (Updater.state.value is Updater.St.Available) Nav.say("Има нова версия: Още → Настройки → Обнови")
                    }
                }
            }
        }
    }
}
