package com.fabringo.mobile

import android.animation.ValueAnimator
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import kotlin.math.roundToInt
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private val Panel = RoundedCornerShape(20.dp)
private const val MixDurationMillis = 1350L
internal val LetterColors = listOf(
    Color(0xFFAD2648), Color(0xFF9D4D12), Color(0xFF1C56AE), Color(0xFF327139), Color(0xFF7231A5),
)

@Composable
private fun SetupSection(title: String, detail: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(Panel).background(Color(0xFF192F68))
            .border(1.dp, BlueEdge.copy(alpha = .38f), Panel).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (detail != null) Text(detail, color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

@Composable
internal fun PatternPicker(selected: Pattern, onSelect: (Pattern) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 420.dp -> 4
            maxWidth >= 280.dp -> 3
            else -> 2
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pattern.entries.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { option ->
                        val active = option == selected
                        val shape = RoundedCornerShape(12.dp)
                        Column(
                            Modifier.weight(1f).heightIn(min = 78.dp).clip(shape)
                                .background(if (active) Color(0xFF344E91) else Navy)
                                .border(if (active) 2.dp else 1.dp, if (active) Gold else BlueEdge.copy(alpha = .4f), shape)
                                .selectable(active, role = Role.RadioButton) { onSelect(option) }
                                .padding(horizontal = 3.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                        ) {
                            PatternGrid(option, Modifier.size(31.dp))
                            Text(option.label, color = if (active) Gold else Ice, fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center, fontSize = 12.sp, lineHeight = 14.sp, minLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun HostSetup(
    onBack: () -> Unit,
    announcing: Boolean,
    onVoiceSample: (Voice) -> Unit,
    settings: HostSettings,
    onSettings: (HostSettings) -> Unit,
    tv: TvLink,
    onStart: () -> Unit,
) {
    val (pattern, filtered, interval, voice, limitStreaks) = settings
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically) {
            ModeHeader("Anfitrión", onBack)
            Button(onClick = onStart, enabled = !announcing, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                Text("Comenzar el bingo", fontWeight = FontWeight.Bold)
            }
        }
        if (tv.connected) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Pantalla vinculada", Modifier.weight(1f), color = Gold)
                OutlinedButton(onClick = { tv.close() }) { Text("Desvincular") }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val sections = Arrangement.spacedBy(14.dp)
            val rules: @Composable () -> Unit = {
                SetupSection("Patrón ganador", pattern.label) {
                    PatternPicker(pattern) { onSettings(settings.copy(pattern = it)) }
                }
                SetupSection("Bolas del sorteo", "${pattern.ballPool(filtered).size} bolas") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(!filtered, { onSettings(settings.copy(filtered = false)) }, { Text("Todas (75)") })
                        FilterChip(filtered, { onSettings(settings.copy(filtered = true)) }, { Text("Solo letras del patrón") })
                    }
                    if (filtered && pattern in listOf(Pattern.H, Pattern.X)) {
                        Text("Si hay un número en el centro, elige Todas (75).", color = Gold, fontSize = 13.sp)
                    }
                    if (!filtered || pattern.requiredColumns.size > 1) {
                        HorizontalDivider(color = BlueEdge.copy(alpha = .4f))
                        Row(Modifier.fillMaxWidth().toggleable(limitStreaks, role = Role.Switch) {
                            onSettings(settings.copy(limitStreaks = it))
                        }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Limitar rachas", color = Color.White, fontWeight = FontWeight.Bold)
                                Text(if (limitStreaks) "Máximo dos de la misma letra si quedan otras."
                                    else "Todas las bolas restantes tienen la misma probabilidad.",
                                    color = Ice, fontSize = 13.sp, lineHeight = 17.sp)
                            }
                            Switch(checked = limitStreaks, onCheckedChange = null)
                        }
                    }
                }
            }
            val controls: @Composable () -> Unit = {
                SetupSection("Ritmo del sorteo") {
                    DrawOptions(interval) { onSettings(settings.copy(interval = it)) }
                }
                AudioControls(settings, onSettings)
                VoiceSection(voice, announcing, onVoiceSample) { onSettings(settings.copy(voice = it)) }
            }
            if (hasRoomForPlayerColumns) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                        verticalArrangement = sections) { rules() }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                        verticalArrangement = sections) { controls() }
                }
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                    verticalArrangement = sections) {
                    rules()
                    controls()
                }
            }
        }
    }
}

@Composable
private fun AudioControls(settings: HostSettings, onSettings: (HostSettings) -> Unit) {
    SetupSection("Música y efectos") {
        AudioSwitch("Música navideña", settings.musicEnabled) {
            onSettings(settings.copy(musicEnabled = it))
        }
        Text("Volumen de música · ${settings.musicVolume} %", color = Ice, fontSize = 14.sp)
        Slider(
            value = settings.musicVolume.toFloat(),
            onValueChange = { onSettings(settings.copy(musicVolume = it.roundToInt())) },
            enabled = settings.musicEnabled,
            valueRange = 1f..100f,
            modifier = Modifier.semantics { contentDescription = "Volumen de música navideña" },
        )
        HorizontalDivider(color = BlueEdge.copy(alpha = .4f))
        AudioSwitch("Sonido del ánfora", settings.urnSound) {
            onSettings(settings.copy(urnSound = it))
        }
    }
}

@Composable
private fun AudioSwitch(label: String, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold)
        Switch(checked = enabled, onCheckedChange = null)
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun VoiceOptions(selected: Voice, onSelect: (Voice) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Voice.entries.forEach { voice ->
            FilterChip(selected == voice, { onSelect(voice) }, { Text(voice.label) })
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun DrawOptions(selected: Int?, onSelect: (Int?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        (listOf(null) + DrawIntervals).forEach { interval ->
            FilterChip(
                selected == interval,
                { onSelect(interval) },
                { Text(interval?.let { "$it s" } ?: "Manual") },
            )
        }
    }
}

@Composable
internal fun PatternGrid(pattern: Pattern, modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "Patrón ${pattern.label}" }) {
        val margin = size.width / 65f
        val step = size.width / 5
        for (position in 0..24) {
            drawRoundRect(
                if (position in pattern.cells) Gold else Color(0xFF405583),
                Offset(position % 5 * step, position / 5 * step),
                Size(step - margin, step - margin),
                CornerRadius(margin),
            )
        }
    }
}

@Composable
internal fun HostGame(
    session: Session.Host,
    foreground: Boolean,
    announcing: Boolean,
    onEnd: () -> Unit,
    onSession: (Session.Host) -> Unit,
    onVoiceSample: (Voice) -> Unit,
    onReviewAudio: (String?) -> Unit,
    settings: HostSettings,
    onSettings: (HostSettings) -> Unit,
    tv: TvLink,
) {
    val pool = remember(session.pattern, session.filtered) { session.pool.toSet() }
    val called = remember(session.called) { session.called.toSet() }
    val finished = called.size == pool.size
    val interval = session.interval
    var paused by rememberSaveable { mutableStateOf(session.called.isNotEmpty() && interval != null) }
    var mixing by rememberSaveable { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var scanMode by rememberSaveable { mutableStateOf<ScanMode?>(null) }
    var checking by rememberSaveable { mutableStateOf(false) }
    var tvDialog by rememberSaveable { mutableStateOf(false) }
    val activity = androidx.activity.compose.LocalActivity.current as? MainActivity
    LaunchedEffect(tv.error) {
        if (!tvDialog && tv.error != null) android.widget.Toast.makeText(activity, tv.error, android.widget.Toast.LENGTH_LONG).show()
    }
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }
    val reducedMotion = Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()
    val mixDuration = if (reducedMotion) 0L else MixDurationMillis
    val audioInProgress = rememberUpdatedState(announcing)
    val mixProgress = remember(mixing) { Animatable(0f) }
    val context = LocalContext.current
    val sounds = remember {
        SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    }
    val mixSound = remember(sounds) { sounds.load(context, R.raw.urn_mix, 1) }
    DisposableEffect(sounds) {
        onDispose { sounds.release() }
    }

    LaunchedEffect(foreground) {
        if (!foreground) {
            if (mixing && tv.connected) tv.send("paused")
            mixing = false
            paused = interval != null
        }
    }
    if (checking && scanMode == null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { checking = false },
            title = { Text("Verificar cartilla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Elige cómo quieres leer la cartilla.")
                    ScanOptions { scanMode = it }
                }
            },
            confirmButton = { OutlinedButton(onClick = { checking = false }) { Text("Cancelar") } },
        )
    } else if (checking) {
        val close = {
            scanMode = null
            checking = false
            if (tv.connected) tv.send("sync")
        }
        HostCheck(session, requireNotNull(scanMode), { scanMode = it }, reducedMotion, foreground, tv, onReviewAudio, close)
        return
    }
    if (tvDialog) {
        TvDialog(tv) { tvDialog = false }
    }

    LaunchedEffect(interval, paused, foreground, mixing, called.size, showSettings, mixDuration, tvDialog) {
        countdown = 0
        if (called.isNotEmpty() && interval != null && !paused && foreground && !mixing && !finished && !showSettings && !tvDialog) {
            val deadline = SystemClock.elapsedRealtime() + interval * 1000L
            var remaining = deadline - SystemClock.elapsedRealtime()
            while (remaining > mixDuration) {
                countdown = ((remaining + 999) / 1000).toInt()
                delay(minOf(remaining - mixDuration, ((remaining - 1) % 1000) + 1))
                remaining = deadline - SystemClock.elapsedRealtime()
            }
            countdown = 0
            snapshotFlow { audioInProgress.value }.first { !it }
            mixing = true
        }
    }
    LaunchedEffect(mixing, foreground, mixDuration) {
        if (mixing && foreground) {
            if (!reducedMotion) {
                if (tv.connected) tv.send("mix")
                val castMix = tv.castMixPending
                if (castMix) {
                    // Align with the receiver's first playing event. Older receivers only send the final ack.
                    withTimeoutOrNull(1800L) {
                        snapshotFlow { tv.castMixStarted || !tv.castMixPending }.first { it }
                    }
                }
                val stream = if (settings.urnSound && !tv.connected) sounds.play(mixSound, 0.75f, 0.75f, 1, 0, 1f) else 0
                try {
                    if (!castMix || tv.castMixPending || !tv.connected) {
                        mixProgress.animateTo(1f, tween(mixDuration.toInt(), easing = LinearEasing))
                    }
                } finally {
                    if (stream != 0) sounds.stop(stream)
                }
                // A slower Cast receiver must finish mixing before we replace the board.
                if (tv.castMixPending) snapshotFlow { tv.castMixPending }.first { !it }
            }
            val next = session.nextBall()
            if (next != null) onSession(session.copy(called = session.called + next))
            mixing = false
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        val wide = hasRoomForPlayerColumns
        val stageHeight = minOf(maxWidth * .58f, maxHeight * .27f, 245.dp)
        val boardHeight = maxOf(368.dp, maxHeight - stageHeight - 160.dp)
        val tools: @Composable (Modifier) -> Unit = { layout ->
            Row(layout, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                @Composable
                fun tool(label: String, icon: Int, width: Float, enabled: Boolean, active: Boolean = false,
                         busy: Boolean = false, action: () -> Unit) {
                    OutlinedButton(
                        onClick = action, enabled = enabled,
                        modifier = Modifier.weight(width).heightIn(min = 54.dp),
                        shape = RoundedCornerShape(15.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp),
                    ) {
                        val tint = if (active) Gold else LocalContentColor.current
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = tint, strokeWidth = 2.dp)
                            else Icon(painterResource(icon), null, Modifier.size(22.dp), tint = tint)
                            Text(label, fontSize = 12.sp, lineHeight = 14.sp, textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold, color = tint)
                        }
                    }
                }
                tool(if (tv.connected && !tv.casting) "TV ✓" else "TV",
                    R.drawable.ic_host_tv, .70f, !tv.casting && !mixing && (!announcing || tv.connected),
                    active = tv.connected && !tv.casting) { tvDialog = true }
                tool(when {
                    tv.casting && tv.pending -> "Conectando…"
                    tv.casting -> "Cast ✓"
                    else -> "Chromecast"
                }, R.drawable.ic_host_cast, 1.16f, activity != null && !mixing && (tv.casting || (!announcing && !tv.connected)),
                    active = tv.casting, busy = tv.casting && tv.pending) {
                    if (tv.casting) tvDialog = true else activity?.let { tv.chooseCast(it) }
                }
                tool("Ajustes", R.drawable.ic_host_settings, .88f, !mixing) { showSettings = true }
                tool("Verificar", R.drawable.ic_host_scan, 1.16f, !mixing) {
                    paused = interval != null
                    checking = true
                }
            }
        }
        val stage: @Composable (Modifier) -> Unit = { layout ->
            HostStage(session.called.lastOrNull(), mixing, { mixProgress.value }, reducedMotion, layout)
        }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PatternGrid(session.pattern, Modifier.size(30.dp))
                Column(Modifier.weight(1f)) {
                    Text(session.pattern.label, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(if (session.filtered) "Solo letras del patrón" else "Todas las bolas",
                        color = Ice, fontSize = 12.sp, lineHeight = 15.sp)
                }
                Text("${called.size} de ${pool.size}", color = Gold, fontWeight = FontWeight.Bold)
                TextButton(onClick = onEnd) { Text("Terminar") }
            }
            if (wide) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    stage(Modifier.weight(.38f).fillMaxHeight())
                    Board(pool, called, session.called.lastOrNull(), true, Modifier.weight(.62f).fillMaxHeight())
                }
            } else {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    stage(Modifier.height(stageHeight))
                    Board(pool, called, session.called.lastOrNull(), false,
                        Modifier.height(boardHeight))
                }
                tools(Modifier.fillMaxWidth())
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (wide) tools(Modifier.fillMaxWidth(.58f))
                when {
                    finished -> Text("Salieron todas las bolas de este sorteo.", color = Gold)
                    interval == null || called.isEmpty() -> Button(
                        onClick = { paused = false; mixing = true },
                        enabled = !mixing && !announcing && foreground,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(when {
                            mixing -> "Mezclando…"
                            announcing -> "Cantando…"
                            called.isEmpty() -> "Comenzar"
                            else -> "Bola siguiente"
                        }, fontWeight = FontWeight.Bold)
                    }
                    else -> {
                        Text(when {
                            paused -> "Sorteo en pausa"
                            mixing -> "Mezclando…"
                            announcing && countdown == 0 -> "Cantando…"
                            else -> "Siguiente en $countdown s"
                        }, Modifier.weight(1f), color = Gold, fontWeight = FontWeight.Bold)
                        Button(onClick = {
                            paused = !paused
                            if (paused) mixing = false
                            if (tv.connected && !tv.speaking) tv.send(if (paused) "paused" else "sync")
                        }) { Text(if (paused) "Reanudar" else "Pausar") }
                    }
                }
            }
        }
    }

    if (showSettings) {
        HostSettingsDialog(
            close = { showSettings = false },
            draw = {
                if (!finished) {
                    SetupSection("Ritmo del sorteo") {
                        DrawOptions(interval) { choice ->
                            if (choice != interval) {
                                paused = false
                                onSession(session.copy(interval = choice))
                            }
                        }
                    }
                }
            },
            audio = { AudioControls(settings, onSettings) },
            voice = {
                VoiceSection(session.voice, announcing, onVoiceSample) { onSession(session.copy(voice = it)) }
            },
        )
    }
}

@Composable
private fun VoiceSection(voice: Voice, announcing: Boolean, sample: (Voice) -> Unit, select: (Voice) -> Unit) {
    SetupSection("Voz del sorteo") {
        VoiceOptions(voice, select)
        OutlinedButton(onClick = { sample(voice) }, enabled = !announcing, modifier = Modifier.fillMaxWidth()) {
            Text(if (announcing) "Reproduciendo…" else "Escuchar B5")
        }
    }
}

@Composable
private fun HostSettingsDialog(
    close: () -> Unit,
    draw: @Composable () -> Unit,
    audio: @Composable () -> Unit,
    voice: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(12.dp).widthIn(max = 740.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Navy,
        ) {
            val spacing = Arrangement.spacedBy(12.dp)
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = spacing) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = spacing) {
                    Icon(painterResource(R.drawable.ic_host_settings), null, Modifier.size(24.dp), tint = Gold)
                    Text("Ajustes", Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                    TextButton(onClick = close) { Text("Cerrar", color = Gold) }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    if (maxWidth >= 560.dp) {
                        Row(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalArrangement = spacing) {
                            Column(Modifier.weight(1f), verticalArrangement = spacing) {
                                draw()
                                voice()
                            }
                            Column(Modifier.weight(1f)) { audio() }
                        }
                    } else {
                        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = spacing) {
                            draw()
                            audio()
                            voice()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HostStage(
    number: Int?,
    mixing: Boolean,
    motion: () -> Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    // A restored result is already on the board. Only animate a fresh draw.
    val initial = remember { number }
    val reveal = remember(number) { Animatable(if (number == initial || reducedMotion) 1f else 0f) }
    LaunchedEffect(number, reducedMotion) {
        if (reducedMotion) reveal.snapTo(1f)
        else if (reveal.value < 1f) reveal.animateTo(1f, tween(880, easing = LinearEasing))
    }
    Row(
        modifier.fillMaxWidth().clip(Panel)
            .background(Brush.radialGradient(listOf(Color(0xFF365DC5), Color(0xFF202866), Color(0xFF141D53))))
            .border(1.dp, BlueEdge, Panel).padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Urn(motion, Modifier.weight(1f))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f)
                    .drawBehind {
                        val burst = ((reveal.value - .23f) / .77f).coerceIn(0f, 1f)
                        if (burst > 0f && burst < 1f) {
                            val radius = size.minDimension / 2f
                            val glow = sin(PI * burst).toFloat()
                            drawCircle(
                                Gold.copy(alpha = glow * .7f), radius * (.82f + .56f * burst),
                                style = Stroke(2.dp.toPx() * (1f - burst)),
                            )
                            repeat(16) { index ->
                                val angle = index * PI / 8
                                val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                                val distance = radius * (.9f + burst * (.4f + index % 3 * .14f))
                                val point = center + direction * distance
                                val ray = (if (index % 2 == 0) 5.dp else 3.dp).toPx() * glow
                                val light = Color(0xFFFFF4BA).copy(alpha = glow)
                                drawLine(light, point - Offset(ray, 0f), point + Offset(ray, 0f), 1.5.dp.toPx())
                                drawLine(light, point - Offset(0f, ray), point + Offset(0f, ray), 1.5.dp.toPx())
                            }
                        }
                    }
                    .graphicsLayer {
                        val t = reveal.value
                        val flight = (t / .42f).coerceAtMost(1f)
                        val settle = ((t - .42f) / .32f).coerceIn(0f, 1f)
                        val hide = if (mixing) (motion() * 5f).coerceAtMost(1f) else 0f
                        val scale = (.14f + .86f * flight + .09f * sin(PI * settle).toFloat()) * (1f - hide)
                        scaleX = scale
                        scaleY = scale
                        translationX = -(size.width + 8.dp.toPx()) * (1f - flight)
                        translationY = -size.height * .26f * sin(PI * flight).toFloat()
                        alpha = (flight * 4f).coerceAtMost(1f) * (1f - hide)
                    }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFFFF6D9), Gold, Color(0xFFC9731F))))
                    .border(2.dp, Color(0xFFFFE6A5), CircleShape)
                    .drawWithContent {
                        drawContent()
                        val sweep = (reveal.value - .45f) / .48f
                        if (sweep in 0f..1f) {
                            val x = size.width * (sweep * 2f - .5f)
                            drawRect(Brush.linearGradient(
                                listOf(Color.Transparent, Color(0x66FFFFFF), Color.Transparent),
                                Offset(x - size.width * .16f, 0f), Offset(x + size.width * .16f, size.height * .1f),
                            ))
                        }
                    }
                    .semantics { liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        val entry = ((reveal.value - .17f) / .25f).coerceIn(0f, 1f)
                        alpha = entry
                        scaleX = .6f + entry * .4f
                        scaleY = scaleX
                    },
                ) {
                    if (number != null) Text(ballLetter(number).toString(), color = BallInk, fontSize = 23.sp, fontWeight = FontWeight.Black, lineHeight = 24.sp)
                    Text(number?.toString() ?: "—", color = BallInk, fontSize = 39.sp, fontWeight = FontWeight.Black, lineHeight = 41.sp)
                }
            }
            Text(if (mixing) "Mezclando…" else if (number == null) "Por salir" else "Última bola", color = Ice, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Board(pool: Set<Int>, called: Set<Int>, latest: Int?, wide: Boolean, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().clip(Panel).background(Color(0xFF0B1843)).border(1.dp, Color(0xFF456DBD), Panel).padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(if (wide) 5 else 16) { row ->
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(if (wide) 16 else 5) tile@{ cell ->
                    val column = if (wide) row else cell
                    val offset = if (wide) cell else row
                    val letter = BingoLetters[column]
                    if (offset == 0) {
                        Box(
                            Modifier.weight(if (wide) 1.15f else 1f).fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp)).background(LetterColors[column]),
                            contentAlignment = Alignment.Center,
                        ) { Text(letter.toString(), color = Color.White, fontWeight = FontWeight.Black,
                            fontSize = 16.sp, lineHeight = 17.sp) }
                        return@tile
                    }
                    val number = column * 15 + offset
                    val isOutside = number !in pool
                    val isCalled = number in called
                    val isLatest = number == latest
                    val shape = RoundedCornerShape(5.dp)
                    val tile = Modifier.weight(1f).fillMaxHeight().clip(shape).background(
                        if (isOutside || isCalled) Color(0xFF131F48) else Color(0xFF203873),
                    )
                    Box(
                        if (isLatest) tile.border(1.dp, Gold, shape) else tile,
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            number.toString(),
                            color = when {
                                isOutside -> Color(0xFF64749A)
                                isCalled -> Color(0xFF8497BC)
                                else -> Color(0xFFF4FAFF)
                            },
                            fontSize = 14.sp,
                            lineHeight = 16.sp,
                            fontWeight = if (isCalled || isOutside) FontWeight.Normal else FontWeight.SemiBold,
                            modifier = Modifier.semantics {
                                contentDescription = when {
                                    isOutside -> "$letter $number, fuera del sorteo"
                                    isCalled -> "$letter $number, cantada"
                                    else -> "$letter $number, pendiente"
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
