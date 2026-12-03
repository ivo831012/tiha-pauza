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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.audio.Haptic

/** Натискаем елемент: свива се леко с пружина, има вълна и леко потрепване. */
@Composable
fun Modifier.press(shape: Shape = RoundedCornerShape(20.dp), enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) .96f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "press")
    return this.scale(s).clip(shape).clickable(src, ripple(), enabled = enabled) { Haptic.tap(); onClick() }
}

@Composable fun Eyebrow(t: String, color: Color = LocalPal.current.muted) =
    Text(t.uppercase(), color = color, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.6.sp)

@Composable fun H1(t: String, size: TextUnit = 28.sp) =
    Text(t, color = LocalPal.current.ink, fontFamily = Display, fontWeight = FontWeight(300), fontSize = size, lineHeight = size * 1.2f)

@Composable fun H2(t: String) = Text(t, color = LocalPal.current.ink, fontFamily = Display, fontWeight = FontWeight(400), fontSize = 19.sp, lineHeight = 24.sp)

@Composable fun Lede(t: String, center: Boolean = false, size: TextUnit = 15.sp) =
    Text(t, color = LocalPal.current.muted, fontFamily = Body, fontSize = size, lineHeight = size * 1.5f, textAlign = if (center) TextAlign.Center else TextAlign.Start)

@Composable fun B(t: String, size: TextUnit = 15.sp, color: Color = LocalPal.current.ink, weight: Int = 700, modifier: Modifier = Modifier) =
    Text(t, modifier, color = color, fontFamily = Body, fontWeight = FontWeight(weight), fontSize = size, lineHeight = size * 1.35f)

@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, selected: Boolean = false, pad: Dp = 18.dp, content: @Composable () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(20.dp)
    val m = modifier.let { if (onClick != null) it.press(sh, onClick = onClick) else it.clip(sh) }
        .background(if (selected) p.accentSoft else p.surface)
        .border(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.line, sh)
        .padding(pad)
    Box(m) { content() }
}

@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(999.dp)
    Box(Modifier.press(sh, onClick = onClick).background(if (on) p.ink else p.surface).border(1.dp, if (on) p.ink else p.line, sh).padding(horizontal = 16.dp, vertical = 9.dp)) {
        Text(text, color = if (on) p.bg else p.muted, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun ChipRow(content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }

@Composable
fun Btn(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, soft: Boolean = false, ghost: Boolean = false, onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(999.dp)
    val bg = when { ghost -> Color.Transparent; soft -> p.accentSoft; else -> p.accent }
    val fg = if (ghost || soft) p.ink else p.accentInk
    Row(modifier.press(sh, onClick = onClick).background(bg).let { if (ghost) it.border(1.dp, p.line, sh) else it }.padding(horizontal = 22.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = fg, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

/** Голям кръгъл бутон, който се превръща от „старт“ в „стоп“ с въртене. */
@Composable
fun Fab(running: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    val rot by animateFloatAsState(if (running) 90f else 0f, spring(Spring.DampingRatioMediumBouncy), label = "rot")
    Box(Modifier.size(76.dp).press(CircleShape, onClick = onClick).background(if (running) p.surface2 else p.accent).border(if (running) 1.dp else 0.dp, p.line, CircleShape),
        contentAlignment = Alignment.Center) {
        AnimatedContent(running, transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "fab") { r ->
            Icon(if (r) Ic.stop else Ic.play, if (r) "Спри" else "Започни", tint = if (r) p.ink else p.accentInk, modifier = Modifier.size(28.dp).rotate(rot))
        }
    }
}

@Composable
fun RoundIcon(icon: ImageVector, on: Boolean, desc: String, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.size(48.dp).press(CircleShape, enabled = enabled, onClick = onClick).background(if (on) p.accentSoft else p.surface).border(if (on) 0.dp else 1.dp, p.line, CircleShape),
        contentAlignment = Alignment.Center) { Icon(icon, desc, tint = if (on) p.accent else p.muted, modifier = Modifier.size(20.dp)) }
}

@Composable
fun SwitchRow(title: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { B(title); if (sub != null) Text(sub, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp) }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.accentInk, uncheckedTrackColor = p.line, uncheckedBorderColor = p.line, uncheckedThumbColor = p.muted))
    }
}

/** Група редове в обща рамка. */
@Composable
fun ListBox(content: @Composable () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().clip(sh).background(p.surface).border(1.dp, p.line, sh)) { content() }
}

@Composable
fun RowBtn(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().press(RoundedCornerShape(0.dp), onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(p.accentSoft), contentAlignment = Alignment.Center) { Icon(icon, null, tint = p.accent, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { B(title); Text(sub, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp) }
        Icon(Ic.chev, null, tint = p.faint, modifier = Modifier.size(18.dp))
    }
}

@Composable fun Divider() { val p = LocalPal.current; Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).size(width = 1.dp, height = 1.dp).background(p.line)) }

@Composable
fun InfoLink(onClick: () -> Unit) {
    val p = LocalPal.current; val sh = RoundedCornerShape(999.dp)
    Row(Modifier.press(sh, onClick = onClick).background(p.accentSoft).padding(PaddingValues(start = 10.dp, end = 13.dp, top = 6.dp, bottom = 6.dp)), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.info, null, tint = p.accent, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
        Text("За какво помага", color = p.ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable fun Note(t: String) {
    val p = LocalPal.current
    Row { Box(Modifier.width(3.dp).size(3.dp, 40.dp).background(p.warm)); Spacer(Modifier.width(10.dp)); Text(t, color = p.muted, fontFamily = Body, fontSize = 13.sp, lineHeight = 19.sp) }
}

val numStyle = TextStyle(fontFeatureSettings = "tnum")
