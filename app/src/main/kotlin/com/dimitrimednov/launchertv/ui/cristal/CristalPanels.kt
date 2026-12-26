package com.dimitrimednov.launchertv.ui.cristal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.dimitrimednov.launchertv.data.LauncherApp
import com.dimitrimednov.launchertv.data.TvInput
import com.dimitrimednov.launchertv.data.Weather
import com.dimitrimednov.launchertv.ui.home.SpanishMx
import com.dimitrimednov.launchertv.ui.icons.InputIcon
import java.time.format.TextStyle

private val SheetShape = RoundedCornerShape(48.dp)
private val RowShape = RoundedCornerShape(28.dp)

/** Fila o tarjeta de un panel: cristal tenue, o blanca con texto oscuro cuando tiene el foco. */
@Composable
private fun PanelItem(focused: Boolean, modifier: Modifier = Modifier, content: @Composable (Color, Color) -> Unit) {
    val scale by animateFloatAsState(if (focused) 1.02f else 1f, lensSpring(), label = "fila")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RowShape)
            .background(if (focused) White.copy(.94f) else White.copy(.08f)),
    ) {
        content(if (focused) Ink else White, if (focused) InkMuted else White.copy(.74f))
    }
}

/** Hoja de cristal que baja desde la barra de pestañas. */
@Composable
fun PanelSheet(visible: Boolean, width: Int, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(top = 148.dp, end = 40.dp, bottom = 40.dp), contentAlignment = Alignment.TopEnd) {
        AnimatedVisibility(
            visible,
            enter = fadeIn(tween(300)) + slideInVertically(lensSpring()) { -30 } + scaleIn(lensSpring(), .96f),
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -20 },
        ) {
            Column(
                Modifier.width(width.dp).fillMaxSize().sheet(SheetShape).padding(horizontal = 40.dp, vertical = 44.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) { content() }
        }
    }
}

@Composable
fun InputsPanel(inputs: List<TvInput>?, focus: Int) {
    Text("Entradas", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
    Text("Elige qué ver en la pantalla", fontSize = 22.sp, color = White.copy(.75f), modifier = Modifier.padding(bottom = 14.dp))
    when {
        inputs == null -> repeat(3) { Box(Modifier.fillMaxWidth().height(96.dp).clip(RowShape).background(White.copy(.06f))) }
        inputs.isEmpty() -> Text("La tele no reporta entradas HDMI.", fontSize = 24.sp, color = White.copy(.8f))
        else -> inputs.forEachIndexed { i, input ->
            PanelItem(i == focus, Modifier.fillMaxWidth()) { fg, muted ->
                Row(Modifier.padding(horizontal = 24.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.dp).clip(RoundedCornerShape(20.dp)).background(fg.copy(.12f)), contentAlignment = Alignment.Center) {
                        InputIcon(input.kind, 34.dp, fg, input.port)
                    }
                    Column(Modifier.weight(1f).padding(start = 20.dp)) {
                        Text("HDMI ${input.port}", fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = fg)
                        Text(if (input.name.startsWith("HDMI")) input.kind.label else input.name, fontSize = 21.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SignalDot(input.hasSignal)
                    Text(if (input.hasSignal) "  Con señal" else "  Sin señal", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = muted)
                }
            }
        }
    }
}

data class SettingsModel(
    val focus: Int,
    val wifi: String,
    val timerMinutes: Int,
    val timerLeft: String?,
    val hidden: List<LauncherApp>,
    val weather: Weather?,
)

@Composable
fun SettingsPanel(m: SettingsModel) {
    Text("Ajustes rápidos", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 8.dp))
    QuickTile.entries.chunked(3).forEachIndexed { r, row ->
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            row.forEachIndexed { c, tile ->
                PanelItem(m.focus == r * 3 + c, Modifier.weight(1f)) { fg, muted ->
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            when (tile) {
                                QuickTile.Wifi -> Icons.Rounded.Wifi
                                QuickTile.Picture -> Icons.Rounded.Image
                                QuickTile.Sound -> Icons.Rounded.VolumeUp
                                QuickTile.Timer -> Icons.Rounded.Timer
                                QuickTile.Saver -> Icons.Rounded.Wallpaper
                                QuickTile.Android -> Icons.Rounded.Settings
                            },
                            null, tint = fg, modifier = Modifier.size(36.dp),
                        )
                        Text(tile.label, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1, softWrap = false)
                        Text(
                            when (tile) {
                                QuickTile.Wifi -> m.wifi
                                QuickTile.Picture, QuickTile.Sound -> "De la tele"
                                QuickTile.Timer -> m.timerLeft?.let { "${m.timerMinutes} min · quedan $it" } ?: "Apagado · OK cambia"
                                QuickTile.Saver -> "Verlo ahora"
                                QuickTile.Android -> "De Android"
                            },
                            fontSize = 19.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
    if (m.hidden.isNotEmpty()) {
        Text("Apps ocultas · OK la muestra", fontSize = 21.sp, color = White.copy(.75f), modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            m.hidden.take(3).forEachIndexed { i, app ->
                PanelItem(m.focus == QuickTile.entries.size + i) { fg, _ ->
                    Text(app.name, Modifier.padding(horizontal = 22.dp, vertical = 14.dp), fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
                }
            }
        }
    }
    m.weather?.let { Forecast(it) }
}

/** Gráfica de la máxima de los próximos 3 días (como en el prototipo). */
@Composable
private fun Forecast(weather: Weather) {
    val days = weather.days.take(3)
    if (days.size < 2) return
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(32.dp)).background(White.copy(.08f)).padding(horizontal = 28.dp, vertical = 18.dp),
    ) {
        Row {
            Text("Progreso, Yucatán", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Próximos ${days.size} días", fontSize = 20.sp, color = White.copy(.75f))
        }
        val maxT = days.maxOf { it.max }
        val minT = days.minOf { it.max }
        val labels = days.map { "${it.max}°" }
        Canvas(Modifier.fillMaxWidth().height(84.dp).padding(vertical = 10.dp)) {
            val span = (maxT - minT).coerceAtLeast(1)
            val pts = days.mapIndexed { i, d ->
                Offset(size.width * (.06f + .88f * i / (days.size - 1)), size.height * (.85f - .6f * (d.max - minT) / span))
            }
            val line = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val a = pts[i - 1]
                    val b = pts[i]
                    cubicTo((a.x + b.x) / 2, a.y, (a.x + b.x) / 2, b.y, b.x, b.y)
                }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(pts.last().x, size.height)
                lineTo(pts.first().x, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(Color(0x8CFFD23F), Color.Transparent)))
            drawPath(line, Color(0xFFFFD23F), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            pts.forEach { drawCircle(White, 7.dp.toPx(), it) }
        }
        Row {
            days.forEachIndexed { i, d ->
                val name = if (i == 0) "Hoy" else d.date.dayOfWeek.getDisplayName(TextStyle.FULL, SpanishMx).replaceFirstChar { it.uppercase() }
                Text("$name · ${labels[i]}", fontSize = 21.sp, color = White.copy(.85f), modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Menú de la app al mantener OK: Abrir, Mover, Ocultar, Información. */
@Composable
fun AppMenu(app: LauncherApp?, focus: Int?) {
    AnimatedVisibility(focus != null && app != null, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        Box(Modifier.fillMaxSize().background(Color(0x5904060C)), contentAlignment = Alignment.Center) {
            Column(
                Modifier.width(560.dp).sheet(SheetShape).padding(36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(app?.name.orEmpty(), fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 14.dp))
                MenuOption.entries.forEachIndexed { i, option ->
                    PanelItem(focus == i, Modifier.fillMaxWidth()) { fg, _ ->
                        Text(option.label, Modifier.padding(horizontal = 26.dp, vertical = 16.dp), fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = fg)
                    }
                }
            }
        }
    }
}
