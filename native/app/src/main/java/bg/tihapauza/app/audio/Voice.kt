package bg.tihapauza.app.audio

import android.content.Context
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

    fun init(c: Context) {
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
        bg.forEach { v -> voices.add(VoiceItem(v.name, "bg", "BG", v.isNetworkConnectionRequired,
            if (v.isNetworkConnectionRequired) "Онлайн глас" else "Офлайн глас",
            if (v.isNetworkConnectionRequired) "Най-естествен, нужен е интернет" else "Работи и без интернет")) }
        en.filter { it.name in keep }.forEach { v -> voices.add(VoiceItem(v.name, "en", v.locale.country, v.isNetworkConnectionRequired,
            if (v.locale.country == "GB") "Британски английски" else "Американски английски",
            if (v.isNetworkConnectionRequired) "Онлайн глас" else "Работи и без интернет")) }
    }

    private fun selected(): VoiceItem? = voices.firstOrNull { it.name == Prefs.ttsVoice }
    fun english() = selected()?.lang == "en"

    /** Казва изреченията едно след друго; ново извикване прекъсва старото. */
    suspend fun say(texts: List<String>, volume: Float = 1f, force: Boolean = false) {
        if (!Prefs.voiceOn && !force) return
        val t = tts ?: return
        if (!ready.value) return
        hush(); val my = ++token
        val en = english()
        for (raw in texts) {
            if (my != token) return
            val text = if (en) Content.en[raw.trim()] ?: continue else raw
            speakOne(t, text, volume, en, my)
        }
    }
    suspend fun say(text: String, volume: Float = 1f, force: Boolean = false) = say(listOf(text), volume, force)

    private suspend fun speakOne(t: TextToSpeech, text: String, volume: Float, en: Boolean, my: Int) {
        if (my != token) return
        t.language = if (en) Locale.US else BG
        selected()?.let { s -> t.voices?.firstOrNull { it.name == s.name }?.let { t.voice = it } }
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
        val w = waiting.values.toList(); waiting.clear(); w.forEach { it() }
    }
}
