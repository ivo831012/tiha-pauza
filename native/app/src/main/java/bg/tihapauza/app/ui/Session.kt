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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Текущата практика: само една наведнъж; продължава при смяна на екрана и при заключен телефон.
 * Може да се спре временно (пауза): часовникът `clock()` замръзва, докато е на пауза.
 */
object Session {
    var active by mutableStateOf<String?>(null)
        private set
    var paused by mutableStateOf(false)
        private set
    private var job: Job? = null
    private var gen = 0
    private var pausedAt = 0L
    private var pausedTotal = 0L
    private lateinit var app: Context
    val scope: CoroutineScope = MainScope()
    private val labels = mapOf("breathe" to "Дишане", "medit" to "Медитация", "eyes" to "Упражнения за очите", "stretch" to "Разтягане",
        "pmr" to "Мускулна релаксация", "sleep" to "Заспиване", "cold" to "Студен душ", "walk" to "Медитация при ходене", "focus" to "Фокус")

    /** Фоновите звуци държат приложението живо и без практика. */
    var ambientAlive = false
        private set
    fun keepAlive(on: Boolean, title: String = "Тиха пауза · Фонови звуци") {
        ambientAlive = on
        if (on) { if (active == null) SessionService.start(app, title, "Звукът продължава и при заключен екран") }
        else if (active == null) SessionService.stop(app)
    }
    /** Вика се при завършена практика (за програмата „7 дни“). */
    var onDone: ((String) -> Unit)? = null

    fun init(c: Context) { app = c.applicationContext; SessionService.onStop = { stop() } }

    /** Време на практиката в наносекунди; спира да тече по време на пауза. */
    fun clock(): Long { val n = System.nanoTime(); return n - pausedTotal - (if (paused) n - pausedAt else 0L) }

    /** Изчаква, докато практиката е на пауза. */
    suspend fun gate() { while (paused) delay(100) }

    /** Пауза до отиване до определен момент от часовника (с изчакване при пауза). */
    suspend fun sleepUntil(target: Long) { while (clock() < target) { gate(); delay(minOf(100L, maxOf(1L, (target - clock()) / 1_000_000))) } }
    suspend fun sleepFor(ms: Long) = sleepUntil(clock() + ms * 1_000_000)

    fun togglePause() {
        if (active == null) return
        if (!paused) { pausedAt = System.nanoTime(); paused = true; Voice.hush() }
        else { pausedTotal += System.nanoTime() - pausedAt; paused = false }
    }

    /**
     * Стартира практика. `block` връща true, ако е завършена докрай.
     * `onEnd(done, seconds)` се вика винаги накрая (и при спиране).
     */
    fun start(kind: String, onEnd: (Boolean, Double) -> Unit = { _, _ -> }, block: suspend CoroutineScope.() -> Boolean) {
        stop()
        val my = ++gen
        paused = false; pausedTotal = 0L
        active = kind
        SessionService.start(app, "Тиха пауза · " + (labels[kind] ?: "практика"))
        val t0 = clock()
        job = scope.launch {
            var done = false
            try { done = block() } catch (_: CancellationException) { } finally {
                val sec = (clock() - t0) / 1e9
                Store.logSession(sec, kind, done)
                if (done) onDone?.invoke(kind)
                onEnd(done, sec)
                if (gen == my && active == kind) { active = null; paused = false; if (!ambientAlive) SessionService.stop(app) }
            }
        }
    }

    fun stop() {
        job?.cancel(); job = null; Voice.hush()
        if (active != null) { active = null; paused = false; if (!ambientAlive) SessionService.stop(app) }
    }
}
