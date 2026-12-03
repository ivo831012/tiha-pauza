package bg.tihapauza.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import bg.tihapauza.app.audio.Voice
import bg.tihapauza.app.data.Store
import bg.tihapauza.app.service.SessionService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Текущата практика: само една наведнъж; продължава при смяна на екрана и при заключен телефон. */
object Session {
    var active by mutableStateOf<String?>(null)
        private set
    private var job: Job? = null
    private var gen = 0
    private lateinit var app: Context
    val scope: CoroutineScope = MainScope()
    private val labels = mapOf("breathe" to "Дишане", "medit" to "Медитация", "eyes" to "Упражнения за очите", "stretch" to "Разтягане",
        "pmr" to "Мускулна релаксация", "sleep" to "Заспиване", "cold" to "Студен душ", "walk" to "Медитация при ходене")

    fun init(c: Context) { app = c.applicationContext; SessionService.onStop = { stop() } }

    /**
     * Стартира практика. `block` връща true, ако е завършена докрай.
     * `onEnd(done, seconds)` се вика винаги накрая (и при спиране).
     */
    fun start(kind: String, onEnd: (Boolean, Double) -> Unit = { _, _ -> }, block: suspend CoroutineScope.() -> Boolean) {
        stop()
        val my = ++gen
        active = kind
        SessionService.start(app, "Тиха пауза · " + (labels[kind] ?: "практика"))
        val t0 = System.nanoTime()
        job = scope.launch {
            var done = false
            try { done = block() } catch (_: CancellationException) { } finally {
                val sec = (System.nanoTime() - t0) / 1e9
                Store.logSession(sec)
                onEnd(done, sec)
                if (gen == my && active == kind) { active = null; SessionService.stop(app) }
            }
        }
    }

    fun stop() {
        job?.cancel(); job = null; Voice.hush()
        if (active != null) { active = null; SessionService.stop(app) }
    }
}
