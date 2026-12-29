package bg.tihapauza.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.mutableStateOf
import bg.tihapauza.app.data.Prefs
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Камбанки и тонове, синтезирани в паметта (без звукови файлове). */
object Sound {
    private const val RATE = 22050
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()

    private fun play(samples: ShortArray) {
        if (!Prefs.sound) return
        Thread {
            runCatching {
                val tr = AudioTrack.Builder().setAudioAttributes(attrs)
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(samples.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
                tr.write(samples, 0, samples.size); tr.play()
                Thread.sleep(samples.size * 1000L / RATE + 200); tr.release()
            }
        }.start()
    }

    /** Камбанка: основен тон с два обертона и плавно затихване. */
    fun bell(freq: Double = 528.0, dur: Double = 3.0, vol: Double = 0.22) {
        val n = (RATE * dur).toInt(); val s = ShortArray(n)
        val parts = listOf(1.0 to 1.0, 2.76 to 0.35, 5.4 to 0.12)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE; var v = 0.0
            parts.forEachIndexed { k, (m, a) -> v += a * sin(2 * PI * freq * m * t) * exp(-t * (k + 1) * 2.2 / dur) }
            val attack = (t / 0.008).coerceAtMost(1.0)
            s[i] = (v * vol * attack * 32767 * 0.8).toInt().coerceIn(-32767, 32767).toShort()
        }
        play(s)
    }
    /**
     * Нежен звън при смяна на фазата на дъха: мек удар с обертон и дълго затихване.
     * Вдишване – по-висок, задържане – среден, издишване – по-нисък. Честотите са над 500 Hz,
     * за да се чуват и от малкия високоговорител на телефона. Без глас е по-силен.
     */
    fun chime(kind: String, soft: Boolean = false, loud: Boolean = false) {
        val f = when (kind) { "in" -> 880.0; "in2" -> 988.0; "in3" -> 1109.0; "in4" -> 988.0; "hold" -> 740.0; else -> 587.0 }
        val base = if (bg.tihapauza.app.data.Prefs.voiceOn && !loud) .07 else .14
        val vol = if (soft) base * .6 else base
        val dur = 1.4; val n = (RATE * dur).toInt(); val s = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            val env = (t / 0.012).coerceAtMost(1.0) * exp(-t * 3.2)
            val v = sin(2 * PI * f * t) + .28 * sin(2 * PI * f * 2.01 * t) * exp(-t * 4.0) + .1 * sin(2 * PI * f * 3.0 * t) * exp(-t * 7.0)
            s[i] = (v * env * vol * 32767 * .75).toInt().coerceIn(-32767, 32767).toShort()
        }
        play(s)
    }
    /**
     * Мек звук, който води дъха без глас: при вдишване тонът плавно се изкачва и усилва,
     * при издишване се спуска и затихва. Продължава цялата фаза.
     */
    fun swell(kind: String, dur: Double) {
        val up = kind.startsWith("in")
        val n = (RATE * dur).toInt(); val s = ShortArray(n)
        val f0 = if (up) 330.0 else 494.0; val f1 = if (up) 494.0 else 330.0
        var ph = 0.0; var ph2 = 0.0
        for (i in 0 until n) {
            val u = i.toDouble() / n
            val f = f0 + (f1 - f0) * (u * u * (3 - 2 * u))
            ph += 2 * PI * f / RATE; ph2 += 2 * PI * f * 1.5 / RATE
            val env = sin(PI * u).let { if (up) it * (.5 + .5 * u) else it * (1 - .5 * u) }
            val v = sin(ph) + .25 * sin(ph2)
            s[i] = (v * env * .05 * 32767).toInt().coerceIn(-32767, 32767).toShort()
        }
        play(s)
    }
    /** Тон при смяна на фазата. Без глас е по-силен, за да се чува ясно. */
    fun tone(freq: Double, dur: Double = 0.5, vol0: Double = 0.06) {
        val vol = if (bg.tihapauza.app.data.Prefs.voiceOn) vol0 else (vol0 * 3.2).coerceAtMost(.2)
        val n = (RATE * dur).toInt(); val s = ShortArray(n)
        for (i in 0 until n) { val t = i.toDouble() / RATE; val env = (t / 0.05).coerceAtMost(1.0) * exp(-t * 5 / dur)
            s[i] = (sin(2 * PI * freq * t) * env * vol * 32767).toInt().toShort() }
        play(s)
    }
}

/** Вибрации: дълга при вдишване, двойна при издишване, лека при задържане и докосване. */
object Haptic {
    private var vib: Vibrator? = null
    fun init(c: Context) {
        vib = if (Build.VERSION.SDK_INT >= 31) (c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        else @Suppress("DEPRECATION") (c.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
    }
    private fun fx(e: VibrationEffect) = runCatching { vib?.vibrate(e) }
    fun tap() { if (Prefs.tap) fx(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)) }
    fun cue() { if (Prefs.vib) fx(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)) }
    fun breath(kind: String) {
        if (!Prefs.vib) return
        when (kind) {
            "in" -> fx(VibrationEffect.createOneShot(260, 255))
            "out" -> fx(VibrationEffect.createWaveform(longArrayOf(0, 90, 90, 90), intArrayOf(0, 255, 0, 255), -1))
            else -> fx(VibrationEffect.createOneShot(70, 230))
        }
    }
}

/** Фонови звуци, генерирани в реално време: дъжд, море, вятър, кафяв шум. */
object Ambient {
    val sounds = listOf("rain" to "Дъжд", "sea" to "Море", "wind" to "Вятър", "brown" to "Кафяв шум")
    val playing = mutableStateOf<String?>(null)
    @Volatile private var target = 0.6f
    @Volatile private var gain = 0f
    @Volatile private var running = false
    private var thread: Thread? = null

    @Volatile private var gen = 0
    fun play(id: String) {
        stop(true); val g = ++gen; running = true; playing.value = id; gain = 0f; target = vol0
        thread = Thread { loop(id, g) }.also { it.start() }
    }
    private var vol0 = 0.6f
    fun setVolume(v: Float) { vol0 = v; target = v }
    fun stop(now: Boolean = false) {
        if (!running) { playing.value = null; return }
        if (now) { running = false; gen++; thread?.join(300); playing.value = null } else fadeOut(2.0)
    }
    /** Плавно заглушаване за `sec` секунди, после спиране. */
    fun fadeOut(sec: Double, then: () -> Unit = {}) {
        val g = gen; val start = target
        Thread {
            val steps = (sec * 10).toInt().coerceAtLeast(1)
            for (i in 1..steps) { if (g != gen) return@Thread; target = start * (1f - i.toFloat() / steps); Thread.sleep(100) }
            if (g == gen) { running = false; playing.value = null; then() }
        }.start()
    }

    private fun loop(id: String, g: Int) {
        val rate = 22050; val buf = ShortArray(1024)
        val tr = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(8192).setTransferMode(AudioTrack.MODE_STREAM).build()
        tr.play()
        var brown = 0.0; var b0 = 0.0; var b1 = 0.0; var b2 = 0.0; var lp = 0.0; var lp2 = 0.0; var bp = 0.0; var t = 0.0
        val rnd = Random(System.nanoTime())
        while (running && g == gen) {
            for (i in buf.indices) {
                val w = rnd.nextDouble() * 2 - 1; t += 1.0 / rate
                brown = (brown + 0.02 * w) / 1.02
                b0 = 0.99765 * b0 + w * 0.099046; b1 = 0.963 * b1 + w * 0.2965164; b2 = 0.57 * b2 + w * 1.0526913
                val pink = (b0 + b1 + b2 + w * 0.1848) * 0.11
                val v = when (id) {
                    "brown" -> { lp += (brown * 3.5 - lp) * 0.25; lp }
                    "rain" -> { lp += (pink - lp) * 0.7; val hi = pink - lp2; lp2 += (pink - lp2) * 0.12; hi * 1.2 + brown * 1.2 }
                    "sea" -> { val swell = 0.55 + 0.45 * sin(2 * PI * 0.09 * t); lp += (brown * 3.5 - lp) * (0.05 + 0.1 * swell); lp * swell }
                    else -> { val f = 0.02 + 0.03 * (0.5 + 0.5 * sin(2 * PI * 0.05 * t)); bp += (pink - bp) * f; lp += (bp - lp) * 0.5; (bp - lp * 0.6) * (0.65 + 0.35 * sin(2 * PI * 0.07 * t)) * 3 }
                }
                gain += (target - gain) * 0.0002f
                buf[i] = (v * gain * 32767 * 0.5).toInt().coerceIn(-32767, 32767).toShort()
            }
            tr.write(buf, 0, buf.size)
        }
        runCatching { tr.stop(); tr.release() }
    }
}
