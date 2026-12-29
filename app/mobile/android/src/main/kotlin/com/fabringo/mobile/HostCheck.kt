package com.fabringo.mobile

import androidx.activity.compose.BackHandler

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

internal fun CardCheck.reviewClip(pool: List<Int>): String = when {
    won -> "winner"
    missing.any { it !in pool } -> "more"
    missing.size == 1 -> "one"
    missing.size == 2 -> "two"
    missing.size == 3 -> "three"
    else -> "more"
}

@Composable
internal fun HostCheck(
    session: Session.Host,
    mode: ScanMode,
    onModeChange: (ScanMode) -> Unit,
    reducedMotion: Boolean,
    foreground: Boolean,
    tv: TvLink,
    onReviewAudio: (String?) -> Unit,
    close: () -> Unit,
) {
    // Keep only validated card data. An empty value represents an unreadable card.
    var scanned by rememberSaveable { mutableStateOf<String?>(null) }
    var played by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(scanned, foreground, tv.connected) {
        if (foreground && tv.connected) {
            when (scanned) {
                null -> tv.send("check")
                "" -> tv.send("sync")
                else -> Unit
            }
        }
    }
    fun clearReview() {
        if (played && !tv.connected) onReviewAudio(null)
        played = false
        scanned = null
    }
    BackHandler {
        clearReview()
        close()
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val wide = hasRoomForPlayerColumns
        val text = scanned
        if (text == null) {
            CardCamera(0, wide, close, mode = mode, onModeChange = onModeChange) { scanned = decodeCardQr(it)?.qrText.orEmpty() }
            return@BoxWithConstraints
        }
        val result = remember(session, text) { session.checkCard(text) }
        LaunchedEffect(text, foreground) {
            if (result != null && foreground && !played) {
                played = true
                val clip = result.reviewClip(session.pool)
                if (tv.connected) tv.send(clip, result.card) else onReviewAudio(clip)
            }
        }
        val won = result?.won == true
        val progress = remember { Animatable(if (won && !reducedMotion) 0f else 1f) }
        LaunchedEffect(won) {
            if (won && !reducedMotion) progress.animateTo(1f, tween(1900, easing = LinearEasing))
        }
        val details: @Composable (Modifier) -> Unit = { layout ->
            Column(layout, horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when {
                        result == null -> "QR no válido"
                        won -> "¡BINGO!"
                        else -> "Faltan números"
                    },
                    color = if (won) Gold else Color.White,
                    fontSize = if (won) 36.sp else 24.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        .graphicsLayer {
                            val pulse = (progress.value * 3f).coerceAtMost(1f)
                            scaleX = 1f + .15f * sin(PI * pulse).toFloat()
                            scaleY = scaleX
                        },
                )
                Text("${session.pattern.label} · ${session.called.size} bolas cantadas", color = Ice)
                when {
                    result == null -> Text("Escanea el QR de una cartilla de 75 bolas.", color = Ice)
                    won -> Text("Cartilla ganadora", color = Gold, fontWeight = FontWeight.Bold)
                    else -> {
                        Text(result.missing.joinToString("  ") { "${ballLetter(it)}$it" },
                            color = Gold, fontWeight = FontWeight.Bold)
                        if (result.missing.any { it !in session.pool }) {
                            Text("El número del centro no participa en este sorteo.", color = Ice)
                        }
                    }
                }
                if (session.interval != null) Text("Sorteo en pausa", color = Ice)
                Button(onClick = { clearReview() }) { Text("Escanear otra") }
                OutlinedButton(onClick = {
                    clearReview()
                    close()
                }) { Text("Volver al sorteo") }
            }
        }
        val layout = Modifier.fillMaxSize().padding(12.dp)
        if (wide && result != null) {
            Row(layout, horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Ticket(result.card, 1, Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    compact = true, minCellHeight = 32.dp, checkPattern = session.pattern)
                details(Modifier.weight(1f).verticalScroll(rememberScrollState()))
            }
        } else {
            Column(layout.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                if (result != null) Ticket(result.card, 1, Modifier.widthIn(max = 430.dp), checkPattern = session.pattern)
                details(Modifier.fillMaxWidth())
            }
        }
        if (won && !reducedMotion) WinnerConfetti { progress.value }
    }
}

@Composable
private fun WinnerConfetti(progress: () -> Float) {
    val colors = listOf(Gold, Color.White, Color(0xFF68E9DB), Color(0xFFFF7299))
    Canvas(Modifier.fillMaxSize()) {
        val t = progress()
        if (t >= 1f) return@Canvas
        repeat(72) { i ->
            val phase = (t * 1.25f - i % 9 * .028f).coerceIn(0f, 1f)
            val x = size.width * ((i * 37 % 73) / 73f) + 22.dp.toPx() * sin(phase * 8f + i)
            val y = size.height * (1.3f * phase * phase - .05f)
            val point = Offset(x, y)
            rotate(i * 31f + phase * 540f, point) {
                drawRect(colors[i % 4].copy(alpha = 1f - phase * phase), point,
                    Size(5.dp.toPx(), 10.dp.toPx()))
            }
        }
    }
}
