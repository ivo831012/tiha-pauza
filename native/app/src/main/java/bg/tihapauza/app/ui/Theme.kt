package bg.tihapauza.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.R
import bg.tihapauza.app.data.Prefs

/**
 * Палитри. Основната е „Утринна мъгла“ от дизайна във Figma;
 * останалите са от предишната версия и могат да се изберат в Профил.
 */
data class Pal(
    val id: String, val name: String, val desc: String, val dark: Boolean,
    val bg: Color, val surface: Color, val surface2: Color, val ink: Color, val muted: Color, val faint: Color, val line: Color,
    val accent: Color, val accent2: Color, val accentInk: Color, val warm: Color, val night: Color,
    /** градиент на фона (горе, среда, долу) и двете меки сияния */
    val bgTop: Color = bg, val bgMid: Color = bg, val bgBottom: Color = bg, val glowA: Color = accent, val glowB: Color = warm,
    /** градиент на основния бутон и сферата */
    val btnFrom: Color = accent2, val btnTo: Color = accent,
    val orbHi: Color = accent2, val orbMid: Color = accent, val orbLo: Color = accent,
    val mint: Color = accent2,
) {
    val accentSoft get() = accent.copy(alpha = if (dark) .15f else .16f)
    /** Цвят на текст и икони върху сферата и градиентните бутони. */
    val onOrb get() = if (dark) accentInk else Color.White
}

private fun c(h: Long) = Color(h)

/** „Утринна мъгла“ – точно по Figma. */
val MIST = Pal(
    "mist", "Утринна мъгла", "Светла, градински чай и пясък", false,
    bg = c(0xFFF2ECE3), surface = Color.White.copy(alpha = .78f), surface2 = Color.White.copy(alpha = .92f),
    ink = c(0xFF2E3A36), muted = c(0xFF6B7672), faint = c(0xFFA9B2AE), line = c(0xFF2E3A36).copy(alpha = .08f),
    accent = c(0xFF5E8B7E), accent2 = c(0xFF7FA99B), accentInk = Color.White, warm = c(0xFFA87A55), night = c(0xFF2E3A36),
    bgTop = c(0xFFF8F4EE), bgMid = c(0xFFF2ECE3), bgBottom = c(0xFFECE4D8), glowA = c(0xFFA9CBBE), glowB = c(0xFFEED8C2),
    btnFrom = c(0xFF7FA99B), btnTo = c(0xFF5E8B7E), orbHi = c(0xFF9CC2B5), orbMid = c(0xFF729F92), orbLo = c(0xFF5E8B7E), mint = c(0xFF7FA99B),
)
val HONEY = Pal("honey", "Нощ и мед", "Тъмно синьо-черно, кехлибар", true, c(0xFF0F121A), c(0xFF181D28), c(0xFF1F2533), c(0xFFEFE7DA), c(0xFF9C968B), c(0xFF5B5850), c(0x1AEFE7DA), c(0xFFE3A85E), c(0xFFF4D29A), c(0xFF1A1206), c(0xFF9FB8E6), c(0xFF07080C),
    bgTop = c(0xFF151A26), bgMid = c(0xFF0F121A), bgBottom = c(0xFF0B0E14), glowA = c(0xFFE3A85E), glowB = c(0xFF9FB8E6), orbHi = c(0xFFF4D29A), orbMid = c(0xFFE3A85E), orbLo = c(0xFFB07A3A))
val INDIGO = Pal("indigo", "Индиго и лавандула", "Синьо-виолетово, лилав", true, c(0xFF13112A), c(0xFF1D1A3A), c(0xFF252146), c(0xFFECE8F8), c(0xFF9F99C0), c(0xFF5A5580), c(0x1AECE8F8), c(0xFFB9A8F4), c(0xFFE3DAFF), c(0xFF17123A), c(0xFFF2B8A0), c(0xFF08071A),
    bgTop = c(0xFF1A1736), bgMid = c(0xFF13112A), bgBottom = c(0xFF0E0C20), orbHi = c(0xFFE3DAFF), orbMid = c(0xFFB9A8F4), orbLo = c(0xFF8B78D8))
val SKY = Pal("sky", "Графит и небе", "Тъмно сиво, небесносиньо", true, c(0xFF141618), c(0xFF1D2023), c(0xFF25292D), c(0xFFECEFF1), c(0xFF959CA3), c(0xFF565C61), c(0x17ECEFF1), c(0xFF9DC8F1), c(0xFFD6EAFB), c(0xFF0E1C2A), c(0xFFF0C38A), c(0xFF08090A),
    bgTop = c(0xFF1A1D20), bgMid = c(0xFF141618), bgBottom = c(0xFF101213), orbHi = c(0xFFD6EAFB), orbMid = c(0xFF9DC8F1), orbLo = c(0xFF6A9CCB))
val PEACH = Pal("peach", "Светло и топло", "Светъл фон, праскова", false, c(0xFFF7F3EE), c(0xFFFFFFFF), c(0xFFFBF8F4), c(0xFF2B2522), c(0xFF857A70), c(0xFFC2B8AE), c(0x172B2522), c(0xFFD2845C), c(0xFFF2C3A6), c(0xFFFFF8F3), c(0xFF6C8FB0), c(0xFF2B2522),
    orbHi = c(0xFFF2C3A6), orbMid = c(0xFFD2845C), orbLo = c(0xFFB0653F))
val PALETTES = listOf(MIST, HONEY, INDIGO, SKY, PEACH)

val LocalPal = staticCompositionLocalOf { MIST }

@OptIn(ExperimentalTextApi::class)
private fun vf(res: Int, w: Int, style: FontStyle = FontStyle.Normal) =
    Font(res, FontWeight(w), style, variationSettings = FontVariation.Settings(FontVariation.weight(w)))

/** Шрифтове за заглавията; избират се в Профил. По подразбиране Lora (по дизайна). */
val HEAD_FONTS = listOf("lora" to ("Lora" to "Класически, с овални засечки"), "manrope" to ("Manrope" to "Чист, без засечки"),
    "nunito" to ("Nunito" to "Мек и закръглен"), "comfortaa" to ("Comfortaa" to "Заоблен и лек"), "unbounded" to ("Unbounded" to "Модерен, широк"))
private val LoraF by lazy { FontFamily(vf(R.font.lora, 400), vf(R.font.lora, 500), vf(R.font.lora, 600), vf(R.font.lora, 700),
    vf(R.font.lora_italic, 400, FontStyle.Italic), vf(R.font.lora_italic, 600, FontStyle.Italic)) }
private val NunitoF by lazy { FontFamily(vf(R.font.nunito, 400), vf(R.font.nunito, 500), vf(R.font.nunito, 600), vf(R.font.nunito, 700)) }
private val ComfortaaF by lazy { FontFamily(vf(R.font.comfortaa, 400), vf(R.font.comfortaa, 500), vf(R.font.comfortaa, 600), vf(R.font.comfortaa, 700)) }
private val UnboundedF by lazy { FontFamily(vf(R.font.unbounded, 300), vf(R.font.unbounded, 400), vf(R.font.unbounded, 500), vf(R.font.unbounded, 600)) }
fun headFamily(id: String): FontFamily = when (id) { "manrope" -> Body; "nunito" -> NunitoF; "comfortaa" -> ComfortaaF; "unbounded" -> UnboundedF; else -> LoraF }
/** Текущият шрифт за заглавия (следва избора в Профил). */
val Display: FontFamily get() = headFamily(Prefs.headFont)
/** Текст: Manrope, от ExtraLight (голямото число) до Bold. */
val Body = FontFamily(vf(R.font.manrope, 200), vf(R.font.manrope, 300), vf(R.font.manrope, 400), vf(R.font.manrope, 500), vf(R.font.manrope, 600), vf(R.font.manrope, 700))

@Composable
fun currentPal(): Pal {
    val sys = isSystemInDarkTheme()
    return when (Prefs.palette) {
        "honey" -> HONEY; "indigo" -> INDIGO; "sky" -> SKY; "peach" -> PEACH; "auto" -> if (sys) HONEY else MIST
        else -> MIST
    }
}

@Composable
fun TihaTheme(content: @Composable () -> Unit) {
    val p = currentPal()
    val scheme = if (p.dark) darkColorScheme(primary = p.accent, onPrimary = p.accentInk, background = p.bg, surface = p.bgMid, onSurface = p.ink, onBackground = p.ink, surfaceVariant = p.surface2, outline = p.line)
    else lightColorScheme(primary = p.accent, onPrimary = p.accentInk, background = p.bg, surface = p.bgMid, onSurface = p.ink, onBackground = p.ink, surfaceVariant = p.surface2, outline = p.line)
    val t = Typography(
        bodyLarge = TextStyle(fontFamily = Body, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    )
    CompositionLocalProvider(LocalPal provides p) { MaterialTheme(colorScheme = scheme, typography = t, content = content) }
}
