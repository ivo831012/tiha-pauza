package bg.tihapauza.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Content
import kotlinx.coroutines.delay

/** Навигация, панели отдолу и съобщения за целия интерфейс. */
object Nav {
    var tab by mutableStateOf(0)
    var sub by mutableStateOf<String?>(null)
    var sheet by mutableStateOf<(@Composable ColumnScope.() -> Unit)?>(null)
    var toast by mutableStateOf<Pair<String, Long>?>(null)
    fun go(t: Int) { if (Session.active != null) Session.stop(); sub = null; tab = t }
    fun open(s: String) { Session.stop(); sub = s }
    fun back() { Session.stop(); sub = null }
    fun say(msg: String) { toast = msg to System.nanoTime() }
    fun info(key: String) { val x = Content.info[key] ?: return; sheet = { InfoSheet(x) } }
}

private val TABS = listOf(Ic.today to "Днес", Ic.breathe to "Дишане", Ic.meditate to "Медитация", Ic.eyes to "Очи", Ic.more to "Още")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val p = LocalPal.current
    val view = LocalView.current
    view.keepScreenOn = Session.active != null
    BackHandler(enabled = Nav.sub != null || Nav.tab != 0 || Session.active != null) {
        when { Session.active != null -> Session.stop(); Nav.sub != null -> Nav.back(); else -> Nav.go(0) }
    }
    Box(Modifier.fillMaxSize().background(p.bg)) {
        // меко сияние в горната част
        Box(Modifier.size(420.dp).offset((-120).dp, (-260).dp).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.accent.copy(alpha = .18f), p.accent.copy(alpha = 0f)))))
        AnimatedContent(Nav.sub ?: "tab${Nav.tab}", transitionSpec = {
            if (targetState.startsWith("tab") && initialState.startsWith("tab")) (fadeIn(tween(260)) + slideInVertically { it / 18 }) togetherWith fadeOut(tween(160))
            else if (!targetState.startsWith("tab")) slideInHorizontally { it } togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
            else slideInHorizontally { -it / 4 } + fadeIn() togetherWith slideOutHorizontally { it }
        }, label = "screen") { key ->
            Screen {
                when (key) {
                    "tab0" -> TodayScreen(); "tab1" -> BreatheScreen(); "tab2" -> MeditateScreen(); "tab3" -> EyesScreen(); "tab4" -> MoreScreen()
                    "settings" -> SettingsScreen()
                    else -> SoonScreen(key)
                }
            }
        }
        // долна лента: скрива се по време на практика и в подекраните
        AnimatedVisibility(Nav.sub == null && Session.active == null, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it * 2 } + fadeIn(), exit = slideOutVertically { it * 2 } + fadeOut()) { TabBar() }
        Toast(Modifier.align(Alignment.BottomCenter))
    }
    Nav.sheet?.let { content ->
        ModalBottomSheet(onDismissRequest = { Nav.sheet = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = p.bg) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
        }
    }
}

/** Общ контейнер на екран: отстъпи, превъртане, максимална ширина за таблет. */
@Composable
fun Screen(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 20.dp).padding(top = 22.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp), content = content)
    }
}

@Composable
fun BackBtn(label: String = "Назад", onClick: () -> Unit = { Nav.back() }) {
    val p = LocalPal.current
    Row(Modifier.press(RoundedCornerShape(12.dp), onClick = onClick).padding(vertical = 6.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.back, null, tint = p.muted, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(6.dp)); B(label, color = p.muted, weight = 600)
    }
}

@Composable
private fun TabBar() {
    val p = LocalPal.current
    BoxWithConstraints(Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp).widthIn(max = 520.dp).fillMaxWidth().height(68.dp)
        .shadow(18.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp)).background(p.surface).border(1.dp, p.line, RoundedCornerShape(24.dp)).padding(6.dp)) {
        val w = maxWidth / TABS.size
        val x by animateDpAsState(w * Nav.tab, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "ind")
        Box(Modifier.offset(x = x).width(w).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(p.accentSoft))
        Row(Modifier.fillMaxSize()) {
            TABS.forEachIndexed { i, (icon, label) ->
                val on = Nav.tab == i
                Column(Modifier.weight(1f).fillMaxSize().press(RoundedCornerShape(18.dp)) { Nav.go(i) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(icon, label, tint = if (on) p.accent else p.muted, modifier = Modifier.size(if (on) 24.dp else 22.dp))
                    Text(label, color = if (on) p.ink else p.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = Body)
                }
            }
        }
    }
}

@Composable
private fun Toast(modifier: Modifier) {
    val p = LocalPal.current
    val t = Nav.toast
    LaunchedEffect(t) { if (t != null) { delay(3500); if (Nav.toast == t) Nav.toast = null } }
    AnimatedVisibility(t != null, modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 96.dp),
        enter = slideInVertically { it } + fadeIn(), exit = fadeOut()) {
        Box(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp)).background(p.ink).padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text(t?.first ?: "", color = p.bg, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun ColumnScope.InfoSheet(x: bg.tihapauza.app.data.Info) {
    val p = LocalPal.current
    Eyebrow("За какво помага"); H2(x.title); Lede(x.what)
    x.helps.forEach { h -> Row { Text("•  ", color = p.accent, fontFamily = Body, fontSize = 15.sp); Text(h, color = p.ink, fontFamily = Body, fontSize = 15.sp, lineHeight = 22.sp) } }
    x.tip?.let { Text("Съвет: $it", color = p.ink, fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp) }
    x.caution?.let { Note(it) }
    Btn("Разбрах", Modifier.fillMaxWidth()) { Nav.sheet = null }
}

/** Екраните от следващите етапи (засега само в старата версия). */
@Composable
fun ColumnScope.SoonScreen(key: String) {
    BackBtn()
    Eyebrow("Скоро"); H1("Идва в следващата версия")
    Lede("Тази практика още се пренася в новото приложение. Дотогава я има в старата версия на „Тиха пауза“.")
}
