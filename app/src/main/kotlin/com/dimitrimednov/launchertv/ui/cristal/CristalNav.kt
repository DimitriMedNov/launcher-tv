package com.dimitrimednov.launchertv.ui.cristal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dimitrimednov.launchertv.ui.home.Dir

/** Columnas de la cuadrícula de apps (diseño "Cristal 2"). */
const val GRID_COLUMNS = 5

/** Dónde está el foco en el inicio: pestañas de arriba, botones del título o cuadrícula. */
enum class Zone { Tabs, Buttons, Grid }

enum class Tab(val label: String) { Home("Inicio"), Inputs("Entradas"), Settings("Ajustes") }

enum class MenuOption(val label: String) { Open("Abrir"), Move("Mover"), Hide("Ocultar"), Info("Información") }

enum class QuickTile(val label: String) {
    Wifi("Wifi"), Picture("Imagen"), Sound("Sonido"), Timer("Temporizador"), Saver("Protector"), Android("Ajustes")
}

/** Minutos del temporizador para dormir; 0 = apagado. OK en la tarjeta pasa al siguiente. */
val TimerSteps = listOf(0, 15, 30, 60, 90)

data class CristalState(
    val zone: Zone = Zone.Grid,
    val tab: Int = 0,
    val button: Int = 0,
    val grid: Int = 0,
    /** Panel de cristal abierto a la derecha (Entradas o Ajustes); null si no hay. */
    val panel: Tab? = null,
    val panelIndex: Int = 0,
    /** Opción enfocada del menú de la app; null si el menú está cerrado. */
    val menu: Int? = null,
    /** Orden provisional mientras se mueve una app; null si no se está moviendo. */
    val moveOrder: List<String>? = null,
    val saver: Boolean = false,
) {
    val moving: Boolean get() = moveOrder != null
}

/** Lo que la navegación necesita saber de los datos. */
data class CristalData(val apps: List<String> = emptyList(), val hidden: List<String> = emptyList(), val inputs: Int = 0)

/** Lo que la navegación le pide al ViewModel. */
interface CristalActions {
    fun openApp(packageName: String)
    fun appInfo(packageName: String)
    fun hideApp(packageName: String)
    fun showApp(packageName: String)
    fun saveOrder(packages: List<String>)
    fun openInput(index: Int)
    fun quick(tile: QuickTile)
    fun toast(message: String)
}

/** Reglas de las flechas, OK y Atrás. Sin Compose: solo estado. */
class CristalNavigator(private val actions: CristalActions) {
    var state by mutableStateOf(CristalState())
        private set
    var data = CristalData()

    private val order: List<String> get() = state.moveOrder ?: data.apps
    val focusedApp: String? get() = order.getOrNull(state.grid)

    fun reset() {
        state = CristalState()
    }

    fun clamp() {
        val last = (order.size - 1).coerceAtLeast(0)
        if (state.grid > last) state = state.copy(grid = last)
    }

    fun openSaver() {
        if (!state.saver) state = state.copy(saver = true, menu = null)
    }

    fun closeSaver() {
        state = state.copy(saver = false)
    }

    fun onHold() {
        val s = state
        if (s.panel == null && s.menu == null && !s.moving && s.zone == Zone.Grid && focusedApp != null) {
            state = s.copy(menu = 0)
        }
    }

    fun onDirection(dir: Dir) {
        val s = state
        when {
            s.menu != null -> {
                val m = s.menu
                state = s.copy(
                    menu = when (dir) {
                        Dir.Up -> (m - 1).coerceAtLeast(0)
                        Dir.Down -> (m + 1).coerceAtMost(MenuOption.entries.size - 1)
                        else -> m
                    },
                )
            }
            s.moving -> move(dir)
            s.panel != null -> panelDirection(dir)
            s.zone == Zone.Tabs -> when (dir) {
                Dir.Left -> state = s.copy(tab = (s.tab - 1).coerceAtLeast(0))
                Dir.Right -> state = s.copy(tab = (s.tab + 1).coerceAtMost(Tab.entries.size - 1))
                Dir.Down -> state = s.copy(zone = Zone.Buttons, button = 0, tab = 0)
                Dir.Up -> Unit
            }
            s.zone == Zone.Buttons -> when (dir) {
                Dir.Left -> state = s.copy(button = 0)
                Dir.Right -> state = s.copy(button = 1)
                Dir.Up -> state = s.copy(zone = Zone.Tabs, tab = 0)
                Dir.Down -> state = s.copy(zone = Zone.Grid)
            }
            else -> gridDirection(dir)
        }
    }

    private fun gridDirection(dir: Dir) {
        val s = state
        val n = order.size
        val col = s.grid % GRID_COLUMNS
        val row = s.grid / GRID_COLUMNS
        when (dir) {
            Dir.Left -> if (col > 0) state = s.copy(grid = s.grid - 1)
            Dir.Right -> if (col < GRID_COLUMNS - 1 && s.grid + 1 < n) state = s.copy(grid = s.grid + 1)
            Dir.Up -> state = if (row == 0) s.copy(zone = Zone.Buttons, button = 0) else s.copy(grid = s.grid - GRID_COLUMNS)
            Dir.Down -> if (row < (n - 1) / GRID_COLUMNS) state = s.copy(grid = (s.grid + GRID_COLUMNS).coerceAtMost(n - 1))
        }
    }

    /** Ajustes: 6 tarjetas en 3 columnas y debajo, en una fila, las apps ocultas. */
    private fun panelDirection(dir: Dir) {
        val s = state
        val i = s.panelIndex
        if (s.panel == Tab.Inputs) {
            when (dir) {
                Dir.Up -> state = if (i == 0) s.copy(panel = null, zone = Zone.Tabs, tab = Tab.Inputs.ordinal) else s.copy(panelIndex = i - 1)
                Dir.Down -> state = s.copy(panelIndex = (i + 1).coerceAtMost((data.inputs - 1).coerceAtLeast(0)))
                else -> Unit
            }
            return
        }
        val tiles = QuickTile.entries.size
        val hidden = data.hidden.size.coerceAtMost(3)
        if (i < tiles) {
            when (dir) {
                Dir.Left -> if (i % 3 > 0) state = s.copy(panelIndex = i - 1)
                Dir.Right -> if (i % 3 < 2) state = s.copy(panelIndex = i + 1)
                Dir.Up -> state = if (i < 3) s.copy(panel = null, zone = Zone.Tabs, tab = Tab.Settings.ordinal) else s.copy(panelIndex = i - 3)
                Dir.Down -> state = if (i < 3) s.copy(panelIndex = i + 3) else if (hidden > 0) s.copy(panelIndex = tiles) else s
            }
        } else {
            when (dir) {
                Dir.Left -> if (i > tiles) state = s.copy(panelIndex = i - 1)
                Dir.Right -> if (i < tiles + hidden - 1) state = s.copy(panelIndex = i + 1)
                Dir.Up -> state = s.copy(panelIndex = 3)
                Dir.Down -> Unit
            }
        }
    }

    private fun move(dir: Dir) {
        val s = state
        val list = s.moveOrder?.toMutableList() ?: return
        val target = when (dir) {
            Dir.Left -> if (s.grid % GRID_COLUMNS > 0) s.grid - 1 else return
            Dir.Right -> if (s.grid % GRID_COLUMNS < GRID_COLUMNS - 1 && s.grid + 1 < list.size) s.grid + 1 else return
            Dir.Up -> if (s.grid >= GRID_COLUMNS) s.grid - GRID_COLUMNS else return
            Dir.Down -> if (s.grid + GRID_COLUMNS < list.size) s.grid + GRID_COLUMNS else return
        }
        val app = list.removeAt(s.grid)
        list.add(target, app)
        state = s.copy(moveOrder = list, grid = target)
    }

    fun onOk() {
        val s = state
        when {
            s.menu != null -> menuChoice(MenuOption.entries[s.menu])
            s.moving -> {
                actions.saveOrder(s.moveOrder.orEmpty())
                state = s.copy(moveOrder = null)
                actions.toast("Listo, quedó en su nuevo lugar")
            }
            s.panel == Tab.Inputs -> actions.openInput(s.panelIndex)
            s.panel == Tab.Settings -> {
                val tiles = QuickTile.entries
                if (s.panelIndex < tiles.size) {
                    val tile = tiles[s.panelIndex]
                    if (tile == QuickTile.Saver) state = s.copy(panel = null, saver = true)
                    actions.quick(tile)
                } else {
                    data.hidden.getOrNull(s.panelIndex - tiles.size)?.let(actions::showApp)
                    val left = data.hidden.size - 1
                    if (s.panelIndex - tiles.size >= left) state = s.copy(panelIndex = if (left > 0) tiles.size + left - 1 else 3)
                }
            }
            s.zone == Zone.Tabs -> pickTab(Tab.entries[s.tab])
            s.zone == Zone.Buttons -> if (s.button == 0) focusedApp?.let(actions::openApp) else state = s.copy(menu = 0, zone = Zone.Grid)
            else -> focusedApp?.let(actions::openApp)
        }
    }

    fun pickTab(tab: Tab) {
        state = when (tab) {
            Tab.Home -> state.copy(panel = null, zone = Zone.Grid, tab = 0)
            else -> state.copy(panel = tab, panelIndex = 0, zone = Zone.Tabs, tab = tab.ordinal)
        }
    }

    private fun menuChoice(option: MenuOption) {
        val pkg = focusedApp ?: return
        state = state.copy(menu = null)
        when (option) {
            MenuOption.Open -> actions.openApp(pkg)
            MenuOption.Move -> {
                state = state.copy(moveOrder = data.apps, zone = Zone.Grid)
                actions.toast("Usa las flechas para moverla · OK guarda · Atrás cancela")
            }
            MenuOption.Hide -> actions.hideApp(pkg)
            MenuOption.Info -> actions.appInfo(pkg)
        }
    }

    fun onBack() {
        val s = state
        state = when {
            s.menu != null -> s.copy(menu = null)
            s.moving -> s.copy(moveOrder = null, grid = data.apps.indexOf(focusedApp).coerceAtLeast(0))
            s.panel != null -> s.copy(panel = null, zone = Zone.Tabs)
            s.zone != Zone.Grid -> s.copy(zone = Zone.Grid, tab = 0)
            else -> s.copy(grid = 0)
        }
    }
}
