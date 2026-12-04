package bg.tihapauza.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Haptic

/* ---------- основни мерки от дизайна ---------- */
val R_CARD = 26.dp; val R_BTN = 29.dp; val R_ROUND = 30.dp

/** Натискаем елемент: свива се леко с пружина, има вълна и леко потрепване. */
@Composable
fun Modifier.press(shape: Shape = RoundedCornerShape(20.dp), enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) .96f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "press")
    return this.scale(s).clip(shape).clickable(src, ripple(), enabled = enabled) { Haptic.tap(); onClick() }
}

/** Мека сянка като в дизайна: 0 8 12, текст 6%. */
fun Modifier.softShadow(shape: Shape, p: Pal, elev: Dp = 12.dp, tint: Color = p.ink, alpha: Float = .06f) =
    this.shadow(elev, shape, clip = false, ambientColor = tint.copy(alpha = alpha), spotColor = tint.copy(alpha = alpha * 2))

/** Стъклена повърхност: бяло 78–92%, рамка 8–10% и лека сянка. */
@Composable
fun Modifier.glass(shape: Shape, strong: Boolean = false, shadow: Boolean = true): Modifier {
    val p = LocalPal.current
    return (if (shadow) this.softShadow(shape, p) else this).clip(shape)
        .background(if (strong) p.surface2 else p.surface)
        .border(1.dp, p.ink.copy(alpha = if (strong) .10f else .08f), shape)
}

@Composable fun Eyebrow(t: String, color: Color = LocalPal.current.muted) =
    Text(t.uppercase(), color = color, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.4.sp)

/** Заглавие Lora SemiBold. */
@Composable fun H1(t: String, size: TextUnit = 31.sp, lh: TextUnit = 38.sp, center: Boolean = false) =
    Text(t, color = LocalPal.current.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = size, lineHeight = lh, textAlign = if (center) TextAlign.Center else TextAlign.Start)

@Composable fun H2(t: String, size: TextUnit = 20.sp) = Text(t, color = LocalPal.current.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = size)

@Composable fun Lede(t: String, center: Boolean = false, size: TextUnit = 15.sp, weight: Int = 500) =
    Text(t, color = LocalPal.current.muted, fontFamily = Body, fontWeight = FontWeight(weight), fontSize = size, lineHeight = size * 1.5f, textAlign = if (center) TextAlign.Center else TextAlign.Start)

@Composable fun B(t: String, size: TextUnit = 15.sp, color: Color = LocalPal.current.ink, weight: Int = 700, modifier: Modifier = Modifier) =
    Text(t, modifier, color = color, fontFamily = Body, fontWeight = FontWeight(weight), fontSize = size, lineHeight = size * 1.35f)

@Composable fun Italic(t: String, size: TextUnit = 20.sp, color: Color = LocalPal.current.onOrb) =
    Text(t, color = color, fontFamily = Display, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Normal, fontSize = size)

/** Заглавие на секция: „Бърз избор … Виж всички“. */
@Composable
fun SectionHead(title: String, link: String? = null, onLink: () -> Unit = {}) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
        if (link != null) Text(link, color = p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onLink() }.padding(4.dp))
    }
}

/** Карта (ъгли 26). */
@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, selected: Boolean = false, pad: Dp = 18.dp, content: @Composable () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(R_CARD)
    var m = modifier.softShadow(sh, p)
    if (onClick != null) m = m.press(sh, onClick = onClick)
    m = m.clip(sh).background(if (selected) p.accentSoft else p.surface).border(if (selected) 1.5.dp else 1.dp, if (selected) p.accent else p.ink.copy(alpha = .08f), sh).padding(pad)
    Box(m) { content() }
}

/** Чип за избор (фаза, продължителност). Активният е в пясък, като в дизайна. */
@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(18.dp)
    Box(Modifier.press(sh, onClick = onClick).background(if (on) p.warm.copy(alpha = .16f) else p.surface).border(1.dp, if (on) p.warm.copy(alpha = .5f) else p.ink.copy(alpha = .08f), sh).padding(horizontal = 14.dp, vertical = 9.dp)) {
        Text(text, color = if (on) p.warm else p.muted, fontFamily = Body, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp)
    }
}

/** Чип за настроение: активният е в мента. */
@Composable
fun MoodChip(text: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(20.dp)
    Box(modifier.press(sh, onClick = onClick).background(if (on) p.mint.copy(alpha = .16f) else p.surface).border(1.dp, if (on) p.mint else p.ink.copy(alpha = .08f), sh).padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = if (on) p.mint else p.muted, fontFamily = Body, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp, maxLines = 1, softWrap = false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun ChipRow(content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }

/** Основен бутон: височина 58, ъгли 29, градиент мента → градински чай. */
@Composable
fun Btn(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, soft: Boolean = false, ghost: Boolean = false, small: Boolean = false, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(if (small) 22.dp else R_BTN)
    val fg = if (ghost || soft) p.ink else p.accentInk
    var m = modifier
    if (!ghost && !soft && !small) m = m.shadow(14.dp, sh, clip = false, ambientColor = p.accent.copy(alpha = .3f), spotColor = p.accent.copy(alpha = .3f))
    m = m.press(sh, onClick = onClick)
    m = when { ghost -> m.border(1.dp, p.ink.copy(alpha = .1f), sh); soft -> m.background(p.accentSoft); else -> m.background(Brush.horizontalGradient(listOf(p.btnFrom, p.btnTo))) }
    m = if (small) m.padding(horizontal = 16.dp, vertical = 10.dp) else m.height(58.dp).padding(horizontal = 28.dp)
    Row(m, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(if (small) 16.dp else 20.dp)); Spacer(Modifier.width(if (small) 6.dp else 10.dp)) }
        Text(text, color = fg, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = if (small) 14.sp else 17.sp)
    }
}

/** Голям кръгъл бутон 84 с градиент: пусни ↔ пауза. */
@Composable
fun Fab(running: Boolean, paused: Boolean = false, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.size(84.dp).shadow(30.dp, CircleShape, clip = false, ambientColor = p.accent.copy(alpha = .3f), spotColor = p.accent.copy(alpha = .3f))
        .press(CircleShape, onClick = onClick).background(Brush.horizontalGradient(listOf(p.btnFrom, p.btnTo))), contentAlignment = Alignment.Center) {
        val showPause = running && !paused
        AnimatedContent(showPause, transitionSpec = { (scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "fab") { pz ->
            Icon(if (pz) Fg.pause else Fg.play, if (pz) "Пауза" else "Започни", tint = p.onOrb, modifier = Modifier.size(28.dp))
        }
    }
}

/** Кръгъл бутон: 60 (или 48), ъгли 30, бяло 92%, рамка 10%. */
@Composable
fun RoundIcon(icon: ImageVector, on: Boolean = false, desc: String, size: Dp = 60.dp, tint: Color? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.size(size).softShadow(CircleShape, p).press(CircleShape, enabled = enabled, onClick = onClick)
        .background(if (on) p.accentSoft else p.surface2).border(1.dp, p.ink.copy(alpha = .10f), CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = (tint ?: if (on) p.accent else p.ink).copy(alpha = if (enabled) 1f else .35f), modifier = Modifier.size(24.dp))
    }
}

@Composable
fun SwitchRow(title: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { B(title); if (sub != null) Text(sub, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp) }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = Color.White, uncheckedTrackColor = p.ink.copy(alpha = .08f), uncheckedBorderColor = p.ink.copy(alpha = .1f), uncheckedThumbColor = p.muted))
    }
}

/** Група редове в обща стъклена рамка. */
@Composable
fun ListBox(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp))) { content() }
}

/** Ред със значка (като „Следва“ в медитацията). */
@Composable
fun RowBtn(icon: ImageVector, title: String, sub: String, trailing: String? = null, tint: Color? = null, onClick: () -> Unit) {
    val p = LocalPal.current; val t = tint ?: p.accent
    Row(Modifier.fillMaxWidth().press(RoundedCornerShape(0.dp), onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(t.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = t, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { B(title); Text(sub, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp) }
        if (trailing != null) Text(trailing, color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        else Icon(Ic.chev, null, tint = p.faint, modifier = Modifier.size(18.dp))
    }
}

@Composable fun Divider() { val p = LocalPal.current; Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(p.ink.copy(alpha = .06f))) }

@Composable
fun InfoLink(onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(18.dp)
    Row(Modifier.press(sh, onClick = onClick).background(p.accent.copy(alpha = .12f)).padding(PaddingValues(start = 10.dp, end = 13.dp, top = 7.dp, bottom = 7.dp)), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.info, null, tint = p.accent, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
        Text("За какво помага", color = p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable fun Note(t: String) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.warm.copy(alpha = .10f)).padding(14.dp)) {
        Text(t, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

val numStyle = TextStyle(fontFeatureSettings = "tnum")
