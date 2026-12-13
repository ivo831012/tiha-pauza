package bg.tihapauza.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.tihapauza.app.data.Content
import kotlinx.coroutines.delay

/** Навигация, панели отдолу и съобщения за целия интерфейс. */
object Nav {
    var tab by mutableStateOf(0)
    /** избраната категория в „Практики“ */
    var cat by mutableStateOf(0)
    var sub by mutableStateOf<String?>(null)
    var sheet by mutableStateOf<(@Composable ColumnScope.() -> Unit)?>(null)
    var toast by mutableStateOf<Pair<String, Long>?>(null)
    /** Затъмняване на целия екран (заспиване, ходене); докосване го маха за малко. */
    var dim by mutableStateOf(0f)
    /** Затваря приложението (след заспиване). */
    var exitApp: () -> Unit = {}
    fun go(t: Int) { if (Session.active != null) Session.stop(); sub = null; tab = t }
    fun open(s: String) { Session.stop(); dim = 0f; sub = s }
    /** Отваря екран, без да спира практиката (напр. „Готово“ след края). */
    fun show(s: String) { sub = s }
    fun back() { Session.stop(); dim = 0f; sub = null }
    fun say(msg: String) { toast = msg to System.nanoTime() }
    fun info(key: String) { val x = Content.info[key] ?: return; sheet = { InfoSheet(x) } }
}

private data class Tab(val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String)
private val TABS = listOf(Tab(Fg.homeB, "Начало"), Tab(Fg.practicesB, "Практики"), Tab(Fg.bookB, "Дневник"), Tab(Fg.profileB, "Профил"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val p = LocalPal.current
    val view = LocalView.current
    view.keepScreenOn = Session.active != null && !Session.paused && !(Session.active == "sleep" && !SleepUi.keepScreen)
    BackHandler(enabled = Nav.sub != null || Nav.tab != 0 || Session.active != null) {
        when { Nav.sub != null -> Nav.back(); Session.active != null -> Session.stop(); else -> Nav.go(0) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to p.bgTop, .55f to p.bgMid, 1f to p.bgBottom))) {
        val key = Nav.sub ?: "tab${Nav.tab}"
        // меки размити сияния, както във Figma; местят се плавно според екрана
        val (a, b) = when (key) {
            "breathe" -> (46 to 220) to (160 to 420)
            "meditate" -> (-40 to 80) to (200 to 520)
            "done" -> (60 to 80) to (-60 to 520)
            else -> (180 to -60) to (-120 to 300)
        }
        Glow(p.glowA, a.first.dp, a.second.dp, 300.dp)
        Glow(p.glowB, b.first.dp, b.second.dp, 280.dp)
        AnimatedContent(key, transitionSpec = {
            if (targetState.startsWith("tab") && initialState.startsWith("tab")) (fadeIn(tween(260)) + slideInVertically { it / 18 }) togetherWith fadeOut(tween(160))
            else if (!targetState.startsWith("tab")) slideInHorizontally { it } togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
            else slideInHorizontally { -it / 4 } + fadeIn() togetherWith slideOutHorizontally { it }
        }, label = "screen") { k ->
            if (k == "checkin") CheckinScreen() else Screen(scroll = k !in setOf("breathe", "meditate", "done")) {
                when (k) {
                    "tab0" -> HomeScreen(); "tab1" -> HubScreen(); "tab2" -> ProgressScreen(); "tab3" -> SettingsScreen()
                    "breathe" -> BreatheScreen(); "meditate" -> MeditateScreen(); "eyes" -> EyesScreen(); "done" -> DoneScreen()
                    "stretch" -> StretchScreen(); "pmr" -> PmrScreen(); "ground" -> GroundScreen(); "cold" -> ColdScreen(); "bolt" -> BoltScreen()
                    "walk" -> WalkScreen(); "sleep" -> SleepScreen(); "sounds" -> SoundsScreen(); "focus" -> FocusScreen(); "brain" -> BrainScreen()
                    "program" -> ProgramScreen(); "journal" -> JournalScreen(); "routines" -> RoutinesScreen(); "garden" -> GardenScreen()
                    else -> SoonScreen(k)
                }
            }
        }
        AnimatedVisibility(Nav.sub == null, Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it * 2 } + fadeIn(), exit = slideOutVertically { it * 2 } + fadeOut()) { TabBar() }
        Toast(Modifier.align(Alignment.BottomCenter))
        // затъмняване: докосване показва екрана за 8 секунди
        val dimA by androidx.compose.animation.core.animateFloatAsState(Nav.dim, androidx.compose.animation.core.tween(3000), label = "dim")
        var peek by androidx.compose.runtime.remember { mutableStateOf(0L) }
        LaunchedEffect(peek) { if (peek != 0L) { delay(8000); peek = 0L } }
        if (Nav.dim > 0f && (Session.active == "sleep" || Session.active == "walk" || Session.active == null)) {
            val a = if (peek != 0L) 0f else dimA
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = a)).clickable(androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {
                if (Session.active == null) Nav.dim = 0f else peek = System.nanoTime()
            }, contentAlignment = Alignment.Center) {
                if (a > .5f) Text("Докосни, за да видиш екрана", color = Color.White.copy(alpha = .25f), fontFamily = Body, fontSize = 13.sp)
            }
        }
    }
    Nav.sheet?.let { content ->
        ModalBottomSheet(onDismissRequest = { Nav.sheet = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = p.bgTop) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
        }
    }
}

@Composable
private fun Glow(color: Color, x: Dp, y: Dp, size: Dp) {
    Box(Modifier.offset(x - size * .37f, y - size * .37f).size(size * 1.74f)
        .background(Brush.radialGradient(listOf(color.copy(alpha = .5f), color.copy(alpha = .18f), color.copy(alpha = 0f)))))
}

/** Общ контейнер на екран: отстъпи 20, превъртане, максимална ширина за таблет. */
@Composable
fun Screen(scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (scroll) Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp), content = content)
        // без превъртане: всичко се събира на екрана, а главният елемент заема останалото място
        else Column(Modifier.widthIn(max = 520.dp).fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

/** Горна лента на вътрешен екран: назад · заглавие · действие. */
@Composable
fun TopBar(title: String, sub: String, action: androidx.compose.ui.graphics.vector.ImageVector? = null, actionOn: Boolean = false, actionTint: Color? = null, onTitle: (() -> Unit)? = null, onAction: () -> Unit = {}) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Fg.back, desc = "Назад", size = 48.dp) { Nav.back() }
        Column(Modifier.weight(1f).let { if (onTitle != null) it.clip(RoundedCornerShape(14.dp)).press(RoundedCornerShape(14.dp), onClick = onTitle) else it }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = p.ink, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 24.sp)
            Text(sub, color = p.muted, fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp)
        }
        if (action != null) RoundIcon(action, actionOn, "", size = 48.dp, tint = actionTint, onClick = onAction) else Box(Modifier.size(48.dp))
    }
}

/** Старият бутон „Назад“ за екраните, които още не са в новия дизайн. */
@Composable
fun BackBtn(label: String = "Назад", onClick: () -> Unit = { Nav.back() }) {
    val p = LocalPal.current
    Row(Modifier.press(RoundedCornerShape(12.dp), onClick = onClick).padding(vertical = 6.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Fg.back, null, tint = p.muted, modifier = Modifier.size(22.dp)); B(label, color = p.muted, weight = 600)
    }
}

/** Долното меню: хартиена лента с линия отгоре; над активния раздел се плъзга къса черта. */
@Composable
private fun TabBar() {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().background(p.navBg.copy(alpha = .96f)).windowInsetsPadding(WindowInsets.navigationBars)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val w = maxWidth.coerceAtMost(520.dp); val cell = w / TABS.size
            val x by androidx.compose.animation.core.animateDpAsState(cell * Nav.tab + cell / 2 - 13.dp,
                androidx.compose.animation.core.spring(androidx.compose.animation.core.Spring.DampingRatioLowBouncy, androidx.compose.animation.core.Spring.StiffnessMediumLow), label = "ind")
            Row(Modifier.width(w).height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TABS.forEachIndexed { i, t ->
                    val on = Nav.tab == i
                    val col by androidx.compose.animation.animateColorAsState(if (on) p.ink else p.navFg, label = "tc")
                    Column(Modifier.weight(1f).fillMaxHeight().press(RoundedCornerShape(0.dp)) { Nav.go(i) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                        Icon(t.icon, t.label, tint = if (on) p.accent else col, modifier = Modifier.size(24.dp))
                        Text(t.label, color = col, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = Body, maxLines = 1, letterSpacing = .2.sp)
                    }
                }
            }
            Box(Modifier.width(w).align(Alignment.TopCenter)) { Box(Modifier.offset(x = x).width(26.dp).height(2.dp).clip(RoundedCornerShape(2.dp)).background(p.accent)) }
        }
    }
}

@Composable
private fun Toast(modifier: Modifier) {
    val p = LocalPal.current
    val t = Nav.toast
    LaunchedEffect(t) { if (t != null) { delay(3500); if (Nav.toast == t) Nav.toast = null } }
    AnimatedVisibility(t != null, modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 100.dp),
        enter = slideInVertically { it } + fadeIn(), exit = fadeOut()) {
        Box(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(p.ink).padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text(t?.first ?: "", color = p.bgTop, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun ColumnScope.InfoSheet(x: bg.tihapauza.app.data.Info) {
    val p = LocalPal.current
    Kicker("За какво помага"); H1(x.title, 30.sp, 32.sp); Lede(x.what)
    x.helps.forEach { h -> Row { Text("•  ", color = p.accent, fontFamily = Body, fontSize = 15.sp); Text(h, color = p.ink, fontFamily = Body, fontSize = 15.sp, lineHeight = 22.sp) } }
    x.tip?.let { Text("Съвет: $it", color = p.ink, fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp) }
    x.caution?.let { Note(it) }
    Btn("Разбрах", Modifier.fillMaxWidth()) { Nav.sheet = null }
}

/** Екраните от следващите етапи (засега само в старата версия). */
@Composable
fun ColumnScope.SoonScreen(key: String) {
    TopBar("Скоро", "Идва в следващата версия")
    Lede("Тази практика още се пренася в новото приложение. Дотогава я има в старата версия на „Тиха пауза“.")
    if (key.isEmpty()) Offset.Zero
}
