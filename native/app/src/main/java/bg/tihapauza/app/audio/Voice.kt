package bg.tihapauza.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import bg.tihapauza.app.data.Content
import bg.tihapauza.app.data.Prefs
import bg.tihapauza.app.data.Store
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

data class VoiceItem(val name: String, val lang: String, val country: String, val network: Boolean, val label: String, val sub: String)

/**
 * Гласово водене със синтеза на реч на Google (български глас, като в кухненския дисплей),
 * дори ако телефонът (напр. Xiaomi) има друг синтез по подразбиране.
 * При английски глас напътствията се казват на английски (Content.en).
 */
object Voice {
    private const val GOOGLE = "com.google.android.tts"
    private val BG = Locale("bg", "BG")
    private var tts: TextToSpeech? = null
    val ready = mutableStateOf(false)
    var google = false; private set
    val voices = mutableStateListOf<VoiceItem>()
    private val waiting = ConcurrentHashMap<String, () -> Unit>()
    @Volatile private var token = 0

    /** Записаните изречения на Калина (Azure), в assets/voices/kalina. */
    const val KALINA = "kalina"
    private var app: Context? = null
    private var clips: Set<String> = emptySet()
    @Volatile private var player: MediaPlayer? = null

    /** Ключът на изречението – същият като в scripts/native-voices.mjs (FNV-1a). */
    fun key(text: String): String {
        var h = 0x811c9dc5L
        val t = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFC).trim()
        var i = 0
        while (i < t.length) { val cp = t.codePointAt(i); h = h xor cp.toLong(); h = (h * 0x01000193L) and 0xffffffffL; i += Character.charCount(cp) }
        return h.toString(16).padStart(8, '0')
    }

    fun init(c: Context) {
        app = c.applicationContext
        clips = runCatching {
            val a = org.json.JSONArray(c.assets.open("voices/kalina/index.json").bufferedReader().readText())
            (0 until a.length()).map { a.getString(it) }.toSet()
        }.getOrDefault(emptySet())
        if (clips.isNotEmpty()) voices.add(kalinaItem)
        google = runCatching { c.packageManager.getPackageInfo(GOOGLE, 0); true }.getOrDefault(false)
        val listener = TextToSpeech.OnInitListener { st ->
            ready.value = st == TextToSpeech.SUCCESS
            if (ready.value) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { id?.let { waiting.remove(it)?.invoke() } }
                    @Deprecated("Deprecated in Java") override fun onError(id: String?) { id?.let { waiting.remove(it)?.invoke() } }
                    override fun onStop(id: String?, interrupted: Boolean) { id?.let { waiting.remove(it)?.invoke() } }
                })
                loadVoices()
            }
        }
        tts = if (google) TextToSpeech(c.applicationContext, listener, GOOGLE) else TextToSpeech(c.applicationContext, listener)
    }

    private fun loadVoices() {
        val all = runCatching { tts?.voices?.toList() }.getOrNull() ?: emptyList()
        val bg = all.filter { it.locale?.language == "bg" && !it.name.endsWith("-language") }
            .distinctBy { it.isNetworkConnectionRequired.toString() + it.name.replace(Regex("-(local|network)$"), "") }
            .sortedBy { if (it.isNetworkConnectionRequired) 0 else 1 }
        val en = all.filter { it.locale?.language == "en" && (it.locale?.country == "US" || it.locale?.country == "GB") && !it.name.endsWith("-language") }
            .sortedBy { if (it.isNetworkConnectionRequired) 1 else 0 }
            .distinctBy { it.name.replace(Regex("-(local|network)$"), "") }
            .sortedBy { (it.locale?.country ?: "") + it.name }
        // Остават само избраните английски: американски № 6 и британски № 5 (запомнят се по име).
        var keep = Store.str("p.enKeep").split('|').filter { it.isNotBlank() }
        if (keep.isEmpty()) {
            val us = en.filter { it.locale?.country == "US" }; val gb = en.filter { it.locale?.country == "GB" }
            keep = listOfNotNull(us.getOrNull(5)?.name, gb.getOrNull(4)?.name)
            if (keep.isNotEmpty()) Store.putStr("p.enKeep", keep.joinToString("|"))
        }
        voices.clear()
        // Остават само два гласа: Калина (записан български) и американският английски.
        if (clips.isNotEmpty()) voices.add(kalinaItem)
        else bg.take(1).forEach { v -> voices.add(VoiceItem(v.name, "bg", "BG", v.isNetworkConnectionRequired, "Български глас", "Гласът на телефона")) }
        en.filter { it.name in keep && it.locale?.country == "US" }.forEach { v -> voices.add(VoiceItem(v.name, "en", v.locale.country, v.isNetworkConnectionRequired,
            if (v.locale.country == "GB") "Британски английски" else "Американски английски",
            if (v.isNetworkConnectionRequired) "Онлайн глас" else "Работи и без интернет")) }
        // избран глас, който вече го няма (стар български или британски) → обратно на Калина
        if (voices.isNotEmpty() && Prefs.ttsVoice.isNotEmpty() && voices.none { it.name == Prefs.ttsVoice }) Prefs.ttsVoice = ""
    }

    private val kalinaItem = VoiceItem(KALINA, "bg", "BG", false, "Калина", "Записан естествен глас, работи и без интернет")
    private fun selected(): VoiceItem? = voices.firstOrNull { it.name == Prefs.ttsVoice } ?: voices.firstOrNull { it.name == KALINA && Prefs.ttsVoice.isEmpty() }
    private fun kalina() = clips.isNotEmpty() && (Prefs.ttsVoice == KALINA || Prefs.ttsVoice.isEmpty())
    fun english() = selected()?.lang == "en"

    /** Казва изреченията едно след друго; ново извикване прекъсва старото. */
    suspend fun say(texts: List<String>, volume: Float = 1f, force: Boolean = false) {
        if (!Prefs.voiceOn && !force) return
        hush(); val my = ++token
        val en = english(); val rec = !en && kalina()
        for (raw in texts) {
            if (my != token) return
            if (raw.isBlank()) continue
            if (rec && key(raw) in clips) { playClip(key(raw), volume, my); continue }
            val t = tts ?: continue
            if (!ready.value) continue
            val text = if (en) Content.en[raw.trim()] ?: continue else raw
            speakOne(t, text, volume, en, my, keepVoice = !rec)
        }
    }
    suspend fun say(text: String, volume: Float = 1f, force: Boolean = false) = say(listOf(text), volume, force)

    /** Пуска записа; връща се, когато изречението свърши (или е прекъснато). */
    private suspend fun playClip(k: String, volume: Float, my: Int) {
        val c = app ?: return
        if (my != token) return
        suspendCancellableCoroutine { cont ->
            val done = { if (cont.isActive) cont.resume(Unit) }
            runCatching {
                val mp = MediaPlayer()
                c.assets.openFd("voices/kalina/$k.mp3").use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                mp.setVolume(volume, volume)
                mp.setOnCompletionListener { it.release(); if (player === it) player = null; done() }
                mp.setOnErrorListener { m, _, _ -> m.release(); if (player === m) player = null; done(); true }
                mp.prepare()
                val r = Prefs.voiceRate.toFloatOrNull() ?: 1f
                if (r != 1f) runCatching { mp.playbackParams = mp.playbackParams.setSpeed(r) }
                player = mp; waiting["clip"] = done; mp.start()
            }.onFailure { done() }
            cont.invokeOnCancellation { waiting.remove("clip") }
        }
    }

    private suspend fun speakOne(t: TextToSpeech, text: String, volume: Float, en: Boolean, my: Int, keepVoice: Boolean = true) {
        if (my != token) return
        t.language = if (en) Locale.US else BG
        if (keepVoice) selected()?.let { s -> t.voices?.firstOrNull { it.name == s.name }?.let { t.voice = it } }
        t.setSpeechRate(Prefs.voiceRate.toFloatOrNull() ?: 1f)
        val id = UUID.randomUUID().toString()
        suspendCancellableCoroutine { cont ->
            waiting[id] = { if (cont.isActive) cont.resume(Unit) }
            cont.invokeOnCancellation { waiting.remove(id) }
            val p = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume) }
            if (t.speak(text, TextToSpeech.QUEUE_FLUSH, p, id) == TextToSpeech.ERROR) { waiting.remove(id); if (cont.isActive) cont.resume(Unit) }
        }
    }

    fun hush() {
        token++
        tts?.stop()
        player?.let { p -> player = null; runCatching { p.stop() }; runCatching { p.release() } }
        val w = waiting.values.toList(); waiting.clear(); w.forEach { it() }
    }
}
