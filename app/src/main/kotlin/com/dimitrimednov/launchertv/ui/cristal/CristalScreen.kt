package com.dimitrimednov.launchertv.ui.cristal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.dimitrimednov.launchertv.ui.home.Dir
import com.dimitrimednov.launchertv.ui.home.HomeBackground
import com.dimitrimednov.launchertv.ui.home.WeatherState
import com.dimitrimednov.launchertv.ui.home.formatClock
import com.dimitrimednov.launchertv.ui.home.formatLongDate
import com.dimitrimednov.launchertv.ui.home.rememberNow
import com.dimitrimednov.launchertv.ui.theme.DesignCanvas
import kotlinx.coroutines.delay

private const val IDLE_SAVER_MS = 120_000L
private const val HOLD_MS = 500L

/** Launcher "Cristal 2" (prototipo en el lienzo "Mi TV · Cristal"): pestañas arriba y cuadrícula de 5. */
@Composable
fun CristalApp(vm: CristalViewModel) {
    val nav = vm.navigator
    val s = nav.state
    val apps by vm.apps.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val inputs by vm.inputs.collectAsStateWithLifecycle()
    val nowPlaying by vm.nowPlaying.collectAsStateWithLifecycle()
    val online by vm.online.collectAsStateWithLifecycle()
    val timer by vm.timer.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val bg by vm.background.current.collectAsStateWithLifecycle()
    val loop by vm.background.loopVideo.collectAsStateWithLifecycle()
    val now = rememberNow()
    val nowMs = rememberSecondsWhile(timer != null)

    val focus = remember { FocusRequester() }
    var lastKeyAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(lastKeyAt, s.saver) {
        vm.background.setSaver(s.saver)
        if (s.saver) return@LaunchedEffect
        delay(IDLE_SAVER_MS)
        nav.openSaver()
    }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val visible = apps?.visible.orEmpty()
    val shown = s.moveOrder?.mapNotNull { pkg -> visible.firstOrNull { it.packageName == pkg } } ?: visible
    val focusedApp = shown.getOrNull(s.grid)
    val row = s.grid / GRID_COLUMNS
    val gridFocused = s.zone == Zone.Grid && s.panel == null && s.menu == null
    val shift by animateDpAsState(if (gridFocused) pageShift(row).dp else 0.dp, tween(650), label = "página")
    val timerLeft = timer?.let { mmss((it.endAt - nowMs).coerceAtLeast(0)) }
    val tabFocused = s.zone == Zone.Tabs && s.panel == null && s.menu == null
    val activeTab = s.panel?.ordinal ?: if (tabFocused) s.tab else 0

    DesignCanvas {
        Box(Modifier.fillMaxSize().cristalKeys(nav) { lastKeyAt = System.currentTimeMillis() }.focusRequester(focus).focusable()) {
            HomeBackground(
                item = bg, loop = loop, onVideoEnded = vm.background::videoEnded,
                dimmed = s.panel != null || s.menu != null, faded = false, saver = s.saver, gridColumn = s.grid % GRID_COLUMNS,
            )
            AnimatedVisibility(!s.saver, enter = fadeIn(tween(600)), exit = fadeOut(tween(500))) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().graphicsLayer { translationY = -shift.toPx() }) {
                        Hero(focusedApp, focusedApp?.let { nowPlaying[it.packageName] }, if (s.zone == Zone.Buttons && s.menu == null) s.button else null, shift == 0.dp)
                        when {
                            apps == null -> Text("Cargando tus apps…", Modifier.offset(120.dp, 760.dp), fontSize = 26.sp)
                            shown.isEmpty() -> Text("No hay apps visibles · Ajustes › Apps ocultas", Modifier.offset(120.dp, 760.dp), fontSize = 26.sp)
                            else -> AppGrid(shown, s.grid, gridFocused, s.moving)
                        }
                    }
                    TopScrim(shift > 0.dp)
                    Greeting(now.hour, formatLongDate(now).replace(",", ""), Modifier.offset(96.dp, 54.dp))
                    TabBar(activeTab, if (tabFocused) s.tab else null, Modifier.offset(654.dp, 44.dp))
                    ClockCapsule(weather, formatClock(now), timerLeft, Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 96.dp))
                    if (!online) {
                        Text("Sin internet", Modifier.align(Alignment.TopEnd).padding(top = 140.dp, end = 110.dp), fontSize = 20.sp, color = White.copy(.85f))
                    }
                    PanelSheet(s.panel == Tab.Inputs, 620) { InputsPanel(inputs, s.panelIndex) }
                    PanelSheet(s.panel == Tab.Settings, 680) {
                        SettingsPanel(
                            SettingsModel(
                                focus = s.panelIndex, wifi = if (online) "Conectado" else "Sin conexión",
                                timerMinutes = timer?.minutes ?: 0, timerLeft = timerLeft,
                                hidden = apps?.hidden.orEmpty(), weather = (weather as? WeatherState.Ready)?.weather,
                            ),
                        )
                    }
                    AppMenu(focusedApp, s.menu)
                }
            }
            AnimatedVisibility(s.saver, enter = fadeIn(tween(800)), exit = fadeOut(tween(500))) {
                CristalSaver(formatClock(now), formatLongDate(now).replace(",", ""), weather, bg.name)
            }
            CristalToast(toast, Modifier.align(Alignment.TopCenter).padding(top = 148.dp))
        }
    }
}

/** Protector: hora gigante abajo a la izquierda y una cápsula con fecha, clima y nombre del fondo. */
@Composable
fun CristalSaver(clock: String, date: String, weather: WeatherState, bgName: String) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.align(Alignment.BottomStart).padding(start = 120.dp, bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text(clock.substringBefore(' '), fontSize = 220.sp, fontWeight = FontWeight.Bold, lineHeight = 200.sp)
            Row(Modifier.glass(Pill).padding(horizontal = 28.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                Text(date, fontSize = 28.sp, fontWeight = FontWeight.Medium)
                (weather as? WeatherState.Ready)?.weather?.current?.let {
                    Text("${it.temperature}° ${it.label}", fontSize = 28.sp, fontWeight = FontWeight.Medium)
                }
                Text(bgName, fontSize = 28.sp, color = White.copy(.75f))
            }
        }
    }
}

private fun mmss(ms: Long): String {
    val t = (ms + 999) / 1000
    return "${t / 60}:${"%02d".format(t % 60)}"
}

@Composable
private fun rememberSecondsWhile(active: Boolean): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(active) {
        now = System.currentTimeMillis()
        while (active) {
            delay(1_000L - System.currentTimeMillis() % 1_000L)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** OK corto = activar; OK mantenido 500 ms = menú de la app. Atrás nunca cierra el launcher. */
@Composable
private fun Modifier.cristalKeys(nav: CristalNavigator, onAnyKey: () -> Unit): Modifier {
    val ok = remember { OkPress() }
    return onPreviewKeyEvent { event ->
        val down = event.type == KeyEventType.KeyDown
        val up = event.type == KeyEventType.KeyUp
        val native = event.nativeKeyEvent
        if (down) onAnyKey()
        if (nav.state.saver && down && native.repeatCount == 0) {
            nav.closeSaver()
            ok.swallow = true
            return@onPreviewKeyEvent true
        }
        if (ok.swallow) {
            if (up) ok.swallow = false
            return@onPreviewKeyEvent true
        }
        when (event.key) {
            Key.DirectionUp -> { if (down) nav.onDirection(Dir.Up); true }
            Key.DirectionDown -> { if (down) nav.onDirection(Dir.Down); true }
            Key.DirectionLeft -> { if (down) nav.onDirection(Dir.Left); true }
            Key.DirectionRight -> { if (down) nav.onDirection(Dir.Right); true }
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                when {
                    down && native.repeatCount == 0 -> { ok.downAt = native.eventTime; ok.held = false }
                    down && ok.downAt >= 0 && !ok.held && (native.isLongPress || native.eventTime - ok.downAt >= HOLD_MS) -> {
                        ok.held = true
                        nav.onHold()
                    }
                    up -> {
                        if (!ok.held && ok.downAt >= 0) nav.onOk()
                        ok.downAt = -1L
                        ok.held = false
                    }
                }
                true
            }
            Key.Back, Key.Escape -> { if (up) nav.onBack(); true }
            else -> false
        }
    }
}

private class OkPress {
    var downAt = -1L
    var held = false
    var swallow = false
}
