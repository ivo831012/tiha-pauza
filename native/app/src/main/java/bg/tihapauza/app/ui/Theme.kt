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
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.R
import bg.tihapauza.app.data.Prefs

/** Палитрите са същите като в старата версия. */
data class Pal(
    val id: String, val name: String, val desc: String, val dark: Boolean,
    val bg: Color, val surface: Color, val surface2: Color, val ink: Color, val muted: Color, val faint: Color, val line: Color,
    val accent: Color, val accent2: Color, val accentInk: Color, val warm: Color, val night: Color,
) { val accentSoft get() = accent.copy(alpha = if (dark) .15f else .12f) }

private fun c(h: Long) = Color(h)
val HONEY = Pal("honey", "Нощ и мед", "Тъмно синьо-черно, кехлибар", true, c(0xFF0F121A), c(0xFF181D28), c(0xFF1F2533), c(0xFFEFE7DA), c(0xFF9C968B), c(0xFF5B5850), c(0x1AEFE7DA), c(0xFFE3A85E), c(0xFFF4D29A), c(0xFF1A1206), c(0xFF9FB8E6), c(0xFF07080C))
val INDIGO = Pal("indigo", "Индиго и лавандула", "Синьо-виолетово, лилав", true, c(0xFF13112A), c(0xFF1D1A3A), c(0xFF252146), c(0xFFECE8F8), c(0xFF9F99C0), c(0xFF5A5580), c(0x1AECE8F8), c(0xFFB9A8F4), c(0xFFE3DAFF), c(0xFF17123A), c(0xFFF2B8A0), c(0xFF08071A))
val SKY = Pal("sky", "Графит и небе", "Тъмно сиво, небесносиньо", true, c(0xFF141618), c(0xFF1D2023), c(0xFF25292D), c(0xFFECEFF1), c(0xFF959CA3), c(0xFF565C61), c(0x17ECEFF1), c(0xFF9DC8F1), c(0xFFD6EAFB), c(0xFF0E1C2A), c(0xFFF0C38A), c(0xFF08090A))
val PEACH = Pal("peach", "Светло и топло", "Светъл фон, праскова", false, c(0xFFF7F3EE), c(0xFFFFFFFF), c(0xFFFBF8F4), c(0xFF2B2522), c(0xFF857A70), c(0xFFC2B8AE), c(0x172B2522), c(0xFFD2845C), c(0xFFF2C3A6), c(0xFFFFF8F3), c(0xFF6C8FB0), c(0xFF2B2522))
val PALETTES = listOf(
    HONEY.copy(id = "auto", name = "Автоматично", desc = "Нощ и мед на тъмно, Светло и топло на светло"), HONEY, INDIGO, SKY, PEACH,
)

val LocalPal = staticCompositionLocalOf { HONEY }

@OptIn(ExperimentalTextApi::class)
private fun vf(res: Int, w: Int) = Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
val Display = FontFamily(vf(R.font.unbounded, 300), vf(R.font.unbounded, 400), vf(R.font.unbounded, 500))
val Body = FontFamily(vf(R.font.manrope, 400), vf(R.font.manrope, 500), vf(R.font.manrope, 600), vf(R.font.manrope, 700))

@Composable
fun currentPal(): Pal {
    val sys = isSystemInDarkTheme()
    return when (Prefs.palette) {
        "honey" -> HONEY; "indigo" -> INDIGO; "sky" -> SKY; "peach" -> PEACH
        else -> if (sys) HONEY else PEACH
    }
}

@Composable
fun TihaTheme(content: @Composable () -> Unit) {
    val p = currentPal()
    val scheme = if (p.dark) darkColorScheme(primary = p.accent, onPrimary = p.accentInk, background = p.bg, surface = p.surface, onSurface = p.ink, onBackground = p.ink, surfaceVariant = p.surface2, outline = p.line)
    else lightColorScheme(primary = p.accent, onPrimary = p.accentInk, background = p.bg, surface = p.surface, onSurface = p.ink, onBackground = p.ink, surfaceVariant = p.surface2, outline = p.line)
    val t = Typography(
        bodyLarge = TextStyle(fontFamily = Body, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    )
    CompositionLocalProvider(LocalPal provides p) { MaterialTheme(colorScheme = scheme, typography = t, content = content) }
}
