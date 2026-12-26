package com.dimitrimednov.launchertv.ui.cristal

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.dimitrimednov.launchertv.data.LauncherApp
import com.dimitrimednov.launchertv.data.NowPlaying

private const val STEP_X = 342
private const val STEP_Y = 204
private val CardShape = RoundedCornerShape(36.dp)

/** Cuánto sube la página para que se vea la fila enfocada (la primera fila no mueve nada). */
fun pageShift(row: Int): Int = if (row == 0) 0 else 528 + (row - 1) * STEP_Y

/** Título grande con la app enfocada: lo que se está viendo, o su nombre. */
@Composable
fun Hero(app: LauncherApp?, playing: NowPlaying?, buttonFocus: Int?, visible: Boolean) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(450), label = "título")
    Column(
        Modifier.offset(120.dp, 300.dp).width(1400.dp).graphicsLayer { this.alpha = alpha },
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (app == null) return@Column
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(tint(app, 1f))),
                contentAlignment = Alignment.Center,
            ) {
                Text(app.name.take(1), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = app.brand.foreground)
            }
            Text(app.name, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "· " + when {
                    playing == null -> "App"
                    playing.isPlaying -> "Reproduciendo"
                    else -> "Seguir viendo"
                },
                fontSize = 22.sp, color = White.copy(.8f),
            )
        }
        Text(
            playing?.title ?: app.name,
            fontSize = 96.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 100.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            playing?.let { listOfNotNull(it.artist, it.album).joinToString(" · ").ifEmpty { app.name } } ?: "Presiona OK para abrir",
            fontSize = 30.sp, color = White.copy(.9f), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (playing != null && playing.durationMs > 0) ProgressRail(playing.progress, Modifier.width(640.dp))
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            GlassPill(if (playing != null) "Reanudar" else "Abrir", buttonFocus == 0) {
                Icon(Icons.Rounded.PlayArrow, null, tint = it, modifier = Modifier.size(28.dp))
            }
            GlassPill("Más info", buttonFocus == 1) {
                Icon(Icons.Rounded.Info, null, tint = it, modifier = Modifier.size(28.dp))
            }
        }
    }
}

/** "Tus apps" y la cuadrícula de 5 columnas con su lente. */
@Composable
fun AppGrid(apps: List<LauncherApp>, focus: Int, gridFocused: Boolean, moving: Boolean) {
    Row(Modifier.offset(120.dp, 690.dp).width(1680.dp), verticalAlignment = Alignment.Bottom) {
        Text("Tus apps", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(if (apps.isEmpty()) "" else "  ${focus + 1} de ${apps.size}", fontSize = 21.sp, color = White.copy(.78f))
        Box(Modifier.weight(1f))
        Text(
            if (moving) "Flechas: mover · OK: guardar · Atrás: cancelar" else "OK: abrir · Mantén OK: opciones · Atrás: al principio",
            fontSize = 19.sp, color = White.copy(.75f),
        )
    }
    Box(Modifier.offset(120.dp, 748.dp)) {
        apps.forEachIndexed { i, app ->
            AppCard(app, i, focused = gridFocused && i == focus, lifted = moving && i == focus)
        }
        val col = focus % GRID_COLUMNS
        val row = focus / GRID_COLUMNS
        Lens(
            x = (col * STEP_X - 12).dp, y = (row * STEP_Y - 12).dp, width = 334.dp, height = 198.dp, radius = 46.dp,
            visible = gridFocused && apps.isNotEmpty(), lift = gridFocused,
        )
    }
}

/** Colores de la marca como cristal teñido (deja ver un poco la foto de fondo). */
private fun tint(app: LauncherApp, alpha: Float): List<Color> {
    val bg = app.brand.background
    val light = bg.first().luminance() > .7f
    val a = if (light) .9f else .78f
    val first = bg.first().copy(alpha = a * alpha)
    val last = (bg.getOrNull(1) ?: bg.first().darker()).copy(alpha = (a - .2f) * alpha)
    return listOf(first, last)
}

private fun Color.luminance() = .2126f * red + .7152f * green + .0722f * blue
private fun Color.darker() = Color(red * .7f, green * .7f, blue * .7f, alpha)

@Composable
private fun AppCard(app: LauncherApp, index: Int, focused: Boolean, lifted: Boolean) {
    val rise = remember { Animatable(50f) }
    LaunchedEffect(Unit) { rise.animateTo(0f, tween(700, delayMillis = index * 45)) }
    val scale by animateFloatAsState(if (focused) 1.03f else 1f, lensSpring(), label = "tarjeta")
    val y by animateDpAsState(if (focused) (-8).dp else 0.dp, lensSpring(), label = "tarjeta sube")
    val alpha by animateFloatAsState(if (focused) 1f else .86f, tween(350), label = "tarjeta brillo")
    val x by animateDpAsState((index % GRID_COLUMNS * STEP_X).dp, lensSpring(), label = "tarjeta x")
    val top by animateDpAsState((index / GRID_COLUMNS * STEP_Y).dp, lensSpring(), label = "tarjeta y")
    // Destello que cruza la tarjeta al recibir el foco.
    val sweep = remember { Animatable(-1.3f) }
    LaunchedEffect(focused) {
        if (focused) {
            sweep.snapTo(-1.3f)
            sweep.animateTo(1.3f, tween(1100, delayMillis = 150))
        }
    }
    Box(
        Modifier
            .offset { IntOffset(x.roundToPx(), (top + y).roundToPx()) }
            .size(310.dp, 174.dp)
            .graphicsLayer {
                translationY = rise.value * density
                scaleX = scale * if (lifted) 1.04f else 1f
                scaleY = scale * if (lifted) 1.04f else 1f
                this.alpha = alpha * (1f - rise.value / 50f)
            }
            .clip(CardShape)
            .background(Brush.linearGradient(tint(app, 1f)), CardShape)
            .border(1.5.dp, Brush.verticalGradient(listOf(White.copy(.55f), White.copy(.08f), White.copy(.22f))), CardShape)
            .drawWithContent {
                drawContent()
                if (focused && sweep.value > -1.2f && sweep.value < 1.2f) {
                    val cx = size.width * (.5f + sweep.value * .5f)
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, White.copy(.45f), Color.Transparent),
                            start = Offset(cx - 120f, 0f), end = Offset(cx + 120f, size.height),
                        ),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            app.name, modifier = Modifier.padding(horizontal = 18.dp),
            fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = app.brand.foreground,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Velo oscuro arriba cuando la página sube, para que las pestañas se lean sobre las tarjetas. */
@Composable
fun TopScrim(visible: Boolean) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(450), label = "velo arriba")
    Box(
        Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }
            .background(Brush.verticalGradient(0f to Color(0xD904060C), .2f to Color.Transparent)),
    )
}
