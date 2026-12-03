package bg.tihapauza.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

/**
 * При срив записва грешката във файл, а при следващото отваряне я показва
 * на обикновен екран (без Compose), за да може да се изпрати като снимка.
 */
object CrashLog {
    private fun file(c: Context) = File(c.filesDir, "crash.txt")
    private fun steps(c: Context) = File(c.filesDir, "steps.txt")

    /** Отбелязва докъде е стигнало стартирането (за сривове, които не минават през Java, напр. в шрифт или звук). */
    fun step(c: Context, s: String) { runCatching { steps(c).appendText(s + "\n") } }
    /** Стартирането е минало успешно: изтрива отметките. */
    fun ok(c: Context) { runCatching { steps(c).delete() } }

    fun install(c: Context) {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                file(c).writeText("Тиха пауза ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}\nНишка: ${t.name}\n\n" + e.stackTraceToString().take(6000))
            }
            prev?.uncaughtException(t, e)
        }
    }

    /** Ако има записан срив, показва го и връща true. */
    fun showIfAny(a: Activity): Boolean {
        val f = file(a); val st = steps(a)
        val text = when {
            f.exists() -> f.readText().also { f.delete(); st.delete() }
            st.exists() -> ("Стартирането спря след стъпка:\n" + st.readText()).also { st.delete() }
            else -> return false
        }
        val pad = (16 * a.resources.displayMetrics.density).toInt()
        val tv = TextView(a).apply { setText(text); setTextColor(Color.WHITE); textSize = 12f; setTextIsSelectable(true); setPadding(pad, pad, pad, pad) }
        val title = TextView(a).apply { setText("Приложението се срина при последното отваряне.\nИзпрати снимка на този екран."); setTextColor(Color.rgb(240, 195, 138)); textSize = 16f; setPadding(pad, pad * 3, pad, 0) }
        val copy = Button(a).apply { setText("Копирай грешката"); setOnClickListener { (a.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("crash", text)) } }
        val go = Button(a).apply { setText("Продължи"); setOnClickListener { a.recreate() } }
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(20, 22, 24)); addView(title); addView(copy); addView(go); addView(tv) }
        a.setContentView(ScrollView(a).apply { addView(col) })
        return true
    }
}
