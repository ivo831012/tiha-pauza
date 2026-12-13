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
 * Палитри. Основната е „Хартия и мъгла“ (светла и нощна);
 * останалите са от предишните версии и могат да се изберат в Профил.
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
    /** цветните плочки (теракота, горчица, лавандула, мента, небе, роза) и текстът върху тях */
    val tiles: List<Color> = listOf(c(0xFFE2704F), c(0xFFF4C75A), c(0xFFB9A7F0), c(0xFF9FD3B8), c(0xFF9CC8EF), c(0xFFF6A6A0)),
    val tileInk: Color = c(0xFF231D19),
    /** долната лента: тъмно хапче */
    val navBg: Color = if (dark) surface2 else ink, val navFg: Color = if (dark) muted else Color.White.copy(alpha = .55f),
) {
    val accentSoft get() = accent.copy(alpha = if (dark) .15f else .16f)
    /** Цвят на текст и икони върху сферата и градиентните бутони. */
    val onOrb get() = if (dark) accentInk else Color.White
}

private fun c(h: Long) = Color(h)

/**
 * „Хартия и мъгла“ – редакторска визия: кремава хартия, серифни заглавия, линии вместо карти.
 * Хартия + мастило задават настроението, градински чай е единственият акцент,
 * пясъкът отбелязва „днес“, задържане и цитати. Плочките са приглушени земни тонове.
 */
val PAPER = Pal(
    "paper", "Хартия и мъгла", "Кремава хартия, градински чай, пясък", false,
    bg = c(0xFFF2EDE3), surface = c(0xFFFAF7F0), surface2 = c(0xFFFDFBF6), ink = c(0xFF22261F), muted = c(0xFF5F6457), faint = c(0xFFA9A898), line = c(0x1F22261F),
    accent = c(0xFF4F6B54), accent2 = c(0xFF8FAE92), accentInk = c(0xFFFAF7F0), warm = c(0xFFB8925A), night = c(0xFF22261F),
    bgTop = c(0xFFF5F1E8), bgMid = c(0xFFF2EDE3), bgBottom = c(0xFFEEE7DA), glowA = c(0xFFDCE4D3), glowB = c(0xFFEEDDBF),
    btnFrom = c(0xFF4F6B54), btnTo = c(0xFF4F6B54), orbHi = c(0xFFC9D8C3), orbMid = c(0xFF7E9C82), orbLo = c(0xFF4F6B54), mint = c(0xFF4F6B54),
    tiles = listOf(c(0xFFD6A68C), c(0xFFE0C795), c(0xFFC4BCD6), c(0xFFB5C7AC), c(0xFFB3C5CB), c(0xFFDCB4A8)),
    tileInk = c(0xFF22261F), navBg = c(0xFFF2EDE3), navFg = c(0xFF7C7F72),
)
/** Същата книга на тъмно – за вечерта и заспиването. */
val PAPER_NIGHT = Pal(
    "papernight", "Нощна хартия", "Тъмна хартия, същите тонове", true,
    bg = c(0xFF191B17), surface = c(0xFF22251F), surface2 = c(0xFF282B24), ink = c(0xFFECE6D8), muted = c(0xFFA3A596), faint = c(0xFF5E6157), line = c(0x1FECE6D8),
    accent = c(0xFF9DB59F), accent2 = c(0xFFC9DAC8), accentInk = c(0xFF161A15), warm = c(0xFFD4B47C), night = c(0xFF0E0F0C),
    bgTop = c(0xFF1C1E19), bgMid = c(0xFF191B17), bgBottom = c(0xFF151713), glowA = c(0xFF2C3A2D), glowB = c(0xFF3A3122),
    btnFrom = c(0xFF9DB59F), btnTo = c(0xFF9DB59F), orbHi = c(0xFFDCE7D9), orbMid = c(0xFF9DB59F), orbLo = c(0xFF6D8A70), mint = c(0xFF9DB59F),
    tiles = listOf(c(0xFFC49A84), c(0xFFCDB582), c(0xFFA9A1C0), c(0xFF9DB197), c(0xFF9CB0B6), c(0xFFC6A096)),
    tileInk = c(0xFF1B1D18), navBg = c(0xFF191B17), navFg = c(0xFF8E9083),
)

/** „Топло и цветно“ – предишната визия (одобрения макет). */
val WARM = Pal(
    "warm", "Топло и цветно", "Крем, теракота, цветни плочки", false,
    bg = c(0xFFFBF3EC), surface = Color.White, surface2 = Color.White, ink = c(0xFF231D19), muted = c(0xFF8A7B70), faint = c(0xFFC4B6AA), line = c(0x14231D19),
    accent = c(0xFFE2704F), accent2 = c(0xFFF0A585), accentInk = Color.White, warm = c(0xFFC9862B), night = c(0xFF151210),
    bgTop = c(0xFFFBF3EC), bgMid = c(0xFFF7ECE2), bgBottom = c(0xFFF3E4D8), glowA = c(0xFFF6C9B2), glowB = c(0xFFF9E3B0),
    btnFrom = c(0xFF231D19), btnTo = c(0xFF231D19), orbHi = c(0xFFF6B193), orbMid = c(0xFFE2704F), orbLo = c(0xFFC4553A), mint = c(0xFF5FA886),
    navBg = c(0xFF151210),
)
/** Същата визия нощем. */
val WARM_NIGHT = Pal(
    "warmnight", "Топло нощем", "Тъмно кафяво, същите цветове", true,
    bg = c(0xFF1C1815), surface = c(0xFF28221E), surface2 = c(0xFF2F2823), ink = c(0xFFF3EBE4), muted = c(0xFFB3A59A), faint = c(0xFF6E6259), line = c(0x1AF3EBE4),
    accent = c(0xFFEE8A6A), accent2 = c(0xFFF6B193), accentInk = c(0xFF231D19), warm = c(0xFFF4C75A), night = c(0xFF0E0B09),
    bgTop = c(0xFF221D19), bgMid = c(0xFF1C1815), bgBottom = c(0xFF171310), glowA = c(0xFF7A3E2A), glowB = c(0xFF5E4A22),
    btnFrom = c(0xFFF3EBE4), btnTo = c(0xFFF3EBE4), orbHi = c(0xFFF6B193), orbMid = c(0xFFE2704F), orbLo = c(0xFFC4553A), mint = c(0xFF9FD3B8),
    tiles = listOf(c(0xFFE2704F), c(0xFFE9BC52), c(0xFFA996E6), c(0xFF8CC6A9), c(0xFF8AB9E3), c(0xFFEA958F)),
    navBg = c(0xFF0E0B09), navFg = c(0xFF8F8279),
)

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
val PALETTES = listOf(PAPER, PAPER_NIGHT, WARM, WARM_NIGHT, MIST, HONEY, INDIGO, SKY, PEACH)

val LocalPal = staticCompositionLocalOf { PAPER }

@OptIn(ExperimentalTextApi::class)
private fun vf(res: Int, w: Int, style: FontStyle = FontStyle.Normal) =
    Font(res, FontWeight(w), style, variationSettings = FontVariation.Settings(FontVariation.weight(w)))

/** Шрифтове за заглавията; избират се в Профил. По подразбиране Lora (по дизайна). */
val HEAD_FONTS = listOf("cormorant" to ("Cormorant" to "Книжен, с фини засечки"), "rubik" to ("Rubik" to "Заоблен и приятелски"), "lora" to ("Lora" to "Класически, с овални засечки"), "manrope" to ("Manrope" to "Чист, без засечки"),
    "nunito" to ("Nunito" to "Мек и закръглен"), "comfortaa" to ("Comfortaa" to "Заоблен и лек"), "unbounded" to ("Unbounded" to "Модерен, широк"))
private val LoraF by lazy { FontFamily(vf(R.font.lora, 400), vf(R.font.lora, 500), vf(R.font.lora, 600), vf(R.font.lora, 700),
    vf(R.font.lora_italic, 400, FontStyle.Italic), vf(R.font.lora_italic, 600, FontStyle.Italic)) }
private val CormorantF by lazy { FontFamily(vf(R.font.cormorant, 500), vf(R.font.cormorant, 600), vf(R.font.cormorant, 700),
    vf(R.font.cormorant_italic, 500, FontStyle.Italic), vf(R.font.cormorant_italic, 600, FontStyle.Italic)) }
private val RubikF by lazy { FontFamily(vf(R.font.rubik, 400), vf(R.font.rubik, 500), vf(R.font.rubik, 600), vf(R.font.rubik, 700)) }
private val NunitoF by lazy { FontFamily(vf(R.font.nunito, 400), vf(R.font.nunito, 500), vf(R.font.nunito, 600), vf(R.font.nunito, 700)) }
private val ComfortaaF by lazy { FontFamily(vf(R.font.comfortaa, 400), vf(R.font.comfortaa, 500), vf(R.font.comfortaa, 600), vf(R.font.comfortaa, 700)) }
private val UnboundedF by lazy { FontFamily(vf(R.font.unbounded, 300), vf(R.font.unbounded, 400), vf(R.font.unbounded, 500), vf(R.font.unbounded, 600)) }
fun headFamily(id: String): FontFamily = when (id) { "manrope" -> Body; "nunito" -> NunitoF; "comfortaa" -> ComfortaaF; "unbounded" -> UnboundedF; "lora" -> LoraF; "rubik" -> RubikF; else -> CormorantF }
/** Текущият шрифт за заглавия (следва избора в Профил). */
val Display: FontFamily get() = headFamily(Prefs.headFont)
/** Текст: Manrope, от ExtraLight (голямото число) до Bold. */
val Body = FontFamily(vf(R.font.manrope, 200), vf(R.font.manrope, 300), vf(R.font.manrope, 400), vf(R.font.manrope, 500), vf(R.font.manrope, 600), vf(R.font.manrope, 700))

@Composable
fun currentPal(): Pal {
    val sys = isSystemInDarkTheme()
    return when (Prefs.palette) {
        "warm" -> WARM; "papernight" -> PAPER_NIGHT; "mist" -> MIST; "warmnight" -> WARM_NIGHT; "honey" -> HONEY; "indigo" -> INDIGO; "sky" -> SKY; "peach" -> PEACH; "auto" -> if (sys) PAPER_NIGHT else PAPER
        else -> PAPER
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
