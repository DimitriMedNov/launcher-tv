package com.dimitrimednov.launchertv.ui.cristal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.dimitrimednov.launchertv.data.WeatherKind
import com.dimitrimednov.launchertv.ui.home.WeatherState
import com.dimitrimednov.launchertv.ui.icons.WeatherIcon

val Ink = Color(0xFF0B1020)
val InkMuted = Color(0xFF3A4152)
val White = Color.White
val Signal = Color(0xFF34D399)
val Pill = RoundedCornerShape(percent = 50)

/** Resorte con rebote de la lente (el `cubic-bezier(.3,1.45,.45,1)` del prototipo). */
fun <T> lensSpring() = spring<T>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)

/**
 * Cristal sin desenfoque: la tele del cuarto tiene Android 11, que no desenfoca lo que hay detrás.
 * Se imita con un velo oscuro, un degradado blanco y un filo de luz arriba y abajo.
 */
fun Modifier.glass(shape: Shape, dark: Float = .28f): Modifier = this
    .clip(shape)
    .background(Color(0xFF0A0F1A).copy(alpha = dark), shape)
    .background(Brush.verticalGradient(listOf(White.copy(.20f), White.copy(.07f), White.copy(.13f))), shape)
    .border(1.5.dp, Brush.verticalGradient(listOf(White.copy(.62f), White.copy(.10f), White.copy(.30f))), shape)

/** Hoja de cristal grande (paneles y menú): más opaca para que se lea sobre cualquier foto. */
fun Modifier.sheet(shape: Shape): Modifier = this
    .clip(shape)
    .background(Brush.linearGradient(listOf(Color(0xE6141824), Color(0xCC141824))), shape)
    .border(1.5.dp, Brush.verticalGradient(listOf(White.copy(.55f), White.copy(.08f), White.copy(.25f))), shape)

/**
 * Lente de cristal que se desliza al elemento enfocado: filo blanco arriba y abajo, borde de
 * prisma (azul a la izquierda, naranja a la derecha) y un brillo suave por dentro.
 */
@Composable
fun Lens(x: Dp, y: Dp, width: Dp, height: Dp, radius: Dp, visible: Boolean, lift: Boolean = false) {
    val ax by animateDpAsState(x, lensSpring(), label = "lente x")
    val ay by animateDpAsState(y, lensSpring(), label = "lente y")
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(260), label = "lente")
    val scale by animateFloatAsState(if (lift) 1.03f else 1f, lensSpring(), label = "lente escala")
    val liftY by animateDpAsState(if (lift) (-8).dp else 0.dp, lensSpring(), label = "lente sube")
    Box(
        Modifier
            .offset { IntOffset(ax.roundToPx(), (ay + liftY).roundToPx()) }
            .size(width, height)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                val r = CornerRadius(radius.toPx())
                drawRoundRect(
                    Brush.radialGradient(listOf(Color.Transparent, White.copy(.10f), White.copy(.24f)), radius = size.maxDimension * .62f),
                    cornerRadius = r,
                )
                drawRoundRect(
                    Brush.horizontalGradient(
                        0f to Color(0xCC38BDF8), .22f to Color.Transparent, .78f to Color.Transparent, 1f to Color(0xB3FB923C),
                    ),
                    cornerRadius = r, style = Stroke(6.dp.toPx()),
                )
                drawRoundRect(
                    Brush.verticalGradient(listOf(White, White.copy(.3f), White.copy(.92f))),
                    cornerRadius = r, style = Stroke(3.dp.toPx()),
                )
            },
    )
}

/** Barra de pestañas de cristal centrada arriba: Inicio · Entradas · Ajustes. */
@Composable
fun TabBar(active: Int, focused: Int?, modifier: Modifier = Modifier) {
    Box(modifier.size(612.dp, 80.dp).glass(Pill).padding(6.dp)) {
        Lens(x = (active * 200).dp, y = 0.dp, width = 200.dp, height = 68.dp, radius = 34.dp, visible = true, lift = focused != null)
        Row {
            Tab.entries.forEachIndexed { i, tab ->
                val on = i == active
                val scale by animateFloatAsState(if (focused == i) 1.06f else 1f, lensSpring(), label = "pestaña")
                Row(
                    Modifier.size(200.dp, 68.dp).graphicsLayer { scaleX = scale; scaleY = scale },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        when (tab) {
                            Tab.Home -> Icons.Rounded.Home
                            Tab.Inputs -> Icons.Rounded.Input
                            Tab.Settings -> Icons.Rounded.Tune
                        },
                        contentDescription = null, tint = White.copy(if (on) 1f else .82f), modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(tab.label, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = White.copy(if (on) 1f else .82f))
                }
            }
        }
    }
}

/** Saludo según la hora y la fecha, arriba a la izquierda. */
@Composable
fun Greeting(hour: Int, date: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            when {
                hour < 12 -> "Buenos días"
                hour < 19 -> "Buenas tardes"
                else -> "Buenas noches"
            },
            fontSize = 34.sp, fontWeight = FontWeight.Bold,
        )
        Text("$date · Progreso, Yucatán", fontSize = 20.sp, color = White.copy(.85f))
    }
}

/** Cápsula del clima y la hora, arriba a la derecha. */
@Composable
fun ClockCapsule(weather: WeatherState, clock: String, timerLeft: String?, modifier: Modifier = Modifier) {
    Row(
        modifier.glass(Pill).padding(horizontal = 26.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (timerLeft != null) {
            Text("⏾ $timerLeft", fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFFD23F))
            Divider()
        }
        val ready = weather as? WeatherState.Ready
        WeatherIcon(ready?.weather?.current?.kind ?: WeatherKind.Partly, 32.dp, animate = false)
        Text(ready?.let { "${it.weather.current.temperature}°" } ?: "—", fontSize = 25.sp, fontWeight = FontWeight.Medium)
        Divider()
        Text(clock, fontSize = 29.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Divider() = Box(Modifier.size(1.dp, 26.dp).background(White.copy(.35f)))

/** Botón redondo de cristal; blanco con texto oscuro cuando tiene el foco. */
@Composable
fun GlassPill(label: String, focused: Boolean, icon: @Composable (Color) -> Unit) {
    val scale by animateFloatAsState(if (focused) 1.07f else 1f, lensSpring(), label = "botón")
    val color = if (focused) Ink else White
    Row(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(72.dp)
            .then(if (focused) Modifier.clip(Pill).background(White.copy(.95f)) else Modifier.glass(Pill))
            .padding(horizontal = 34.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon(color)
        Text(label, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

/** Aviso corto de cristal arriba al centro. */
@Composable
fun CristalToast(message: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(message != null, modifier, enter = fadeIn(tween(200)) + scaleIn(lensSpring(), .9f), exit = fadeOut(tween(250))) {
        Text(
            message.orEmpty(),
            Modifier.width(720.dp).glass(Pill, dark = .55f).padding(vertical = 18.dp, horizontal = 28.dp),
            fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
    }
}

/** Línea fina de progreso dentro de un riel de cristal. */
@Composable
fun ProgressRail(progress: Float, modifier: Modifier = Modifier) {
    Box(
        modifier.height(10.dp).clip(Pill).background(White.copy(.22f)).drawBehind {
            drawRoundRect(White, size = size.copy(width = size.width * progress), cornerRadius = CornerRadius(size.height / 2))
        },
    )
}

/** Punto verde (con señal) o gris (sin señal). */
@Composable
fun SignalDot(on: Boolean, size: Dp = 12.dp) =
    Box(Modifier.size(size).clip(Pill).background(if (on) Signal else White.copy(.35f)))

