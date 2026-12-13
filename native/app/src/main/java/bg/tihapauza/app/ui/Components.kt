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
import androidx.compose.foundation.layout.fillMaxHeight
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
/* „Хартия и мъгла“: малки ъгли като на лист, хапчета само за бутоните */
val R_CARD = 14.dp; val R_BTN = 29.dp; val R_ROUND = 30.dp

/** Натискаем елемент: свива се леко с пружина, има вълна и леко потрепване. */
@Composable
fun Modifier.press(shape: Shape = RoundedCornerShape(20.dp), enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) .96f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "press")
    return this.scale(s).clip(shape).clickable(src, ripple(), enabled = enabled) { Haptic.tap(); onClick() }
}

/** Мека сянка като в дизайна: 0 8 12, текст 6%. */
fun Modifier.softShadow(shape: Shape, p: Pal, elev: Dp = 8.dp, tint: Color = p.ink, alpha: Float = .04f) =
    this.shadow(elev, shape, clip = false, ambientColor = tint.copy(alpha = alpha), spotColor = tint.copy(alpha = alpha * 2))

/** Стъклена повърхност: бяло 78–92%, рамка 8–10% и лека сянка. */
@Composable
fun Modifier.glass(shape: Shape, strong: Boolean = false, shadow: Boolean = true): Modifier {
    val p = LocalPal.current
    return (if (shadow) this.softShadow(shape, p) else this).clip(shape)
        .background(if (strong) p.surface2 else p.surface)
        .border(1.dp, p.line, shape)
}

@Composable fun Eyebrow(t: String, color: Color = LocalPal.current.muted) =
    Text(t.uppercase(), color = color, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 1.8.sp)

/** Надзаглавие с къса пясъчна черта отпред – над заглавията на екраните. */
@Composable fun Kicker(t: String) {
    val p = LocalPal.current
    Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.width(18.dp).height(1.dp).background(p.warm)); Spacer(Modifier.width(10.dp)); Eyebrow(t) }
}

/** Тънка линия през цялата ширина (между редовете в списъците). */
@Composable fun Rule(strong: Boolean = false) { val p = LocalPal.current; Box(Modifier.fillMaxWidth().height(1.dp).background(if (strong) p.ink.copy(alpha = .22f) else p.line)) }

/** Заглавие: серифно (Cormorant), едро и сбито. */
@Composable fun H1(t: String, size: TextUnit = 38.sp, lh: TextUnit = 40.sp, center: Boolean = false) =
    Text(t, color = LocalPal.current.ink, fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = size, lineHeight = lh, letterSpacing = (-.3).sp, textAlign = if (center) TextAlign.Center else TextAlign.Start)

@Composable fun H2(t: String, size: TextUnit = 24.sp) = Text(t, color = LocalPal.current.ink, fontFamily = Display, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = size, lineHeight = size * 1.15f)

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
        Text(title, color = p.ink, fontFamily = Display, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 24.sp, modifier = Modifier.weight(1f))
        if (link != null) Text(link, color = p.accent, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onLink() }.padding(4.dp))
    }
}

/** Карта (ъгли 26). */
@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, selected: Boolean = false, pad: Dp = 18.dp, content: @Composable () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(R_CARD)
    var m = modifier.softShadow(sh, p)
    if (onClick != null) m = m.press(sh, onClick = onClick)
    m = m.clip(sh).background(if (selected) p.accentSoft else p.surface).border(if (selected) 1.5.dp else 1.dp, if (selected) p.accent else p.line, sh).padding(pad)
    Box(m) { content() }
}

/** Чип за избор (фаза, продължителност): тънък контур; избраният е запълнен с мастило. */
@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(18.dp)
    val bgc by androidx.compose.animation.animateColorAsState(if (on) p.ink else Color.Transparent, label = "chip")
    Box(Modifier.press(sh, onClick = onClick).background(bgc).border(1.dp, if (on) p.ink else p.ink.copy(alpha = .22f), sh).padding(horizontal = 14.dp, vertical = 9.dp)) {
        Text(text, color = if (on) p.bg else p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

/** Чип за настроение: активният е в мента. */
@Composable
fun MoodChip(text: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(20.dp)
    Box(modifier.press(sh, onClick = onClick).background(if (on) p.accentSoft else Color.Transparent).border(1.dp, if (on) p.accent else p.ink.copy(alpha = .22f), sh).padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = if (on) p.accent else p.muted, fontFamily = Body, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp, maxLines = 1, softWrap = false)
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
    if (!ghost && !soft && !small) m = m.shadow(10.dp, sh, clip = false, ambientColor = p.accent.copy(alpha = .25f), spotColor = p.accent.copy(alpha = .25f))
    m = m.press(sh, onClick = onClick)
    m = when { ghost -> m.border(1.dp, p.ink.copy(alpha = .22f), sh); soft -> m.background(p.accentSoft); else -> m.background(Brush.horizontalGradient(listOf(p.btnFrom, p.btnTo))) }
    m = if (small) m.padding(horizontal = 16.dp, vertical = 10.dp) else m.height(58.dp).padding(horizontal = 28.dp)
    Row(m, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(if (small) 16.dp else 20.dp)); Spacer(Modifier.width(if (small) 6.dp else 10.dp)) }
        Text(text, color = fg, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = if (small) 14.sp else 17.sp)
    }
}

/** Голям кръгъл бутон пусни ↔ пауза – „печат“ с двоен кант. */
@Composable
fun Fab(running: Boolean, paused: Boolean = false, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.size(100.dp).border(1.dp, p.ink.copy(alpha = .22f), CircleShape), contentAlignment = Alignment.Center) {
    Box(Modifier.size(82.dp).shadow(16.dp, CircleShape, clip = false, ambientColor = p.accent.copy(alpha = .3f), spotColor = p.accent.copy(alpha = .3f))
        .press(CircleShape, onClick = onClick).background(Brush.horizontalGradient(listOf(p.btnFrom, p.btnTo))), contentAlignment = Alignment.Center) {
        val showPause = running && !paused
        AnimatedContent(showPause, transitionSpec = { (scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "fab") { pz ->
            Icon(if (pz) Fg.pause else Fg.play, if (pz) "Пауза" else "Започни", tint = p.accentInk, modifier = Modifier.size(28.dp))
        }
    }
    }
}

/** Кръгъл бутон: само тънък контур върху хартията, без сянка. */
@Composable
fun RoundIcon(icon: ImageVector, on: Boolean = false, desc: String, size: Dp = 60.dp, tint: Color? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.size(size).press(CircleShape, enabled = enabled, onClick = onClick)
        .background(if (on) p.accentSoft else Color.Transparent).border(1.dp, if (on) p.accent.copy(alpha = .5f) else p.ink.copy(alpha = .22f), CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = (tint ?: if (on) p.accent else p.ink).copy(alpha = if (enabled) 1f else .35f), modifier = Modifier.size(24.dp))
    }
}

@Composable
fun SwitchRow(title: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 2.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { B(title); if (sub != null) Text(sub, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp) }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.accentInk, uncheckedTrackColor = Color.Transparent, uncheckedBorderColor = p.ink.copy(alpha = .25f), uncheckedThumbColor = p.muted))
    }
}

/** Група редове: линия отгоре и отдолу, без кутия – като списък в книга. */
@Composable
fun ListBox(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) { Rule(strong = true); content(); Rule() }
}

/** Ред със значка (като „Следва“ в медитацията). */
@Composable
fun RowBtn(icon: ImageVector, title: String, sub: String, trailing: String? = null, tint: Color? = null, onClick: () -> Unit) {
    val p = LocalPal.current; val t = tint ?: p.accent
    Row(Modifier.fillMaxWidth().press(RoundedCornerShape(0.dp), onClick = onClick).padding(horizontal = 2.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { Icon(icon, null, tint = t, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { Text(title, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 22.sp); Text(sub, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp) }
        if (trailing != null) Text(trailing, color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        else Icon(Ic.chev, null, tint = p.faint, modifier = Modifier.size(18.dp))
    }
}

@Composable fun Divider() { val p = LocalPal.current; Box(Modifier.fillMaxWidth().height(1.dp).background(p.line)) }

@Composable
fun InfoLink(onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(18.dp)
    Row(Modifier.press(sh, onClick = onClick).padding(PaddingValues(start = 0.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.info, null, tint = p.accent, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(7.dp))
        Text("За какво помага", color = p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)
    }
}

@Composable fun Note(t: String) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
        Box(Modifier.width(1.dp).fillMaxHeight().background(p.warm)); Spacer(Modifier.width(12.dp))
        Text(t, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(vertical = 2.dp))
    }
}

val numStyle = TextStyle(fontFeatureSettings = "tnum")
