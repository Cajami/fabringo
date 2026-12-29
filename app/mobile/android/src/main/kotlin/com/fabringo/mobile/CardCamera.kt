package com.fabringo.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.os.SystemClock
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
internal fun PlayerScanHeader(title: String, count: Int, action: String, onFinish: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Gold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
            Button(onClick = onFinish) { Text(action) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(count.toString(), color = Gold, fontWeight = FontWeight.Black, fontSize = 46.sp, lineHeight = 50.sp)
                Text(" / $MaxCards", color = Ice, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Text("Cartillas", color = Ice, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun CardCamera(count: Int, wide: Boolean, onBack: () -> Unit, tv: Boolean = false,
    mode: ScanMode = ScanMode.QR, playerAction: String? = null, notice: String? = null, paused: Boolean = false,
    onModeChange: ((ScanMode) -> Unit)? = null, onResult: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    fun hasPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED
    val hasCamera = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    var granted by remember { mutableStateOf(hasPermission()) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    DisposableEffect(lifecycle, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) granted = hasPermission()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(hasCamera) {
        if (hasCamera && !granted && !asked) {
            asked = true
            requestPermission.launch(Manifest.permission.CAMERA)
        }
    }

    val continuous = playerAction != null
    val full = continuous && count >= MaxCards
    val canScan = hasCamera && granted && !full
    val instructions: @Composable () -> Unit = {
        val title = if (tv) "Vincular pantalla" else "Escanear cartillas"
        if (playerAction != null) {
            PlayerScanHeader(title, count, playerAction, onBack)
        } else {
            TextButton(onClick = onBack) { Text(if (tv) "Volver" else "Volver al sorteo") }
            if (tv) Text(title, color = Gold, fontWeight = FontWeight.Black,
                style = if (wide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium)
        }
        if (!full && onModeChange != null) ScanSelector(mode, !paused, onModeChange)
        notice?.let {
            Text(it, color = Gold, fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        when {
            full -> Unit
            !hasCamera -> Text("Este dispositivo no tiene una cámara disponible.", color = Ice)
            !granted -> {
                Text("Permite usar la cámara para escanear.", color = Ice)
                Button(onClick = { requestPermission.launch(Manifest.permission.CAMERA) }) { Text("Permitir cámara") }
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                }) { Text("Abrir ajustes") }
            }
            else -> Text(if (tv) "Apunta al QR de la otra pantalla." else if (mode == ScanMode.PAPER) "Centra las 5 filas de números dentro del marco y mantén el móvil quieto." else "Coloca el QR de la cartilla dentro del recuadro.", color = Ice)
        }
    }
    if (wide && canScan) {
        Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(.75f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                instructions()
            }
            CameraPreview(mode, continuous, paused, onResult, Modifier.weight(1.25f).fillMaxSize())
        }
    } else {
        val layout = Modifier.fillMaxSize().padding(16.dp)
        Column(if (canScan) layout else layout.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            instructions()
            if (canScan) CameraPreview(mode, continuous, paused, onResult, Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun CameraPreview(mode: ScanMode, continuous: Boolean, paused: Boolean, onResult: (String) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val publish by rememberUpdatedState(onResult)
    val suspended by rememberUpdatedState(paused)
    val currentMode by rememberUpdatedState(mode)
    var matched by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var waitingForNext by remember { mutableStateOf(false) }
    LaunchedEffect(mode) {
        matched = 0
        waitingForNext = false
    }
    var problem by remember { mutableStateOf(false) }
    val view = remember(context) {
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }

    DisposableEffect(view, owner, continuous) {
        val main = ContextCompat.getMainExecutor(context)
        val background = Executors.newSingleThreadExecutor()
        val finished = AtomicBoolean(false)
        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setResolutionSelector(
                ResolutionSelector.Builder().setResolutionStrategy(
                    ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                ).build(),
            )
            .build()
        val decoder = MultiFormatReader().apply {
            setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE), DecodeHintType.TRY_HARDER to true))
        }
        // Keep the same preview and camera binding while swapping readers.
        var scanner: BingoCardScanner? = null
        var publishedMode: ScanMode? = null
        var lastCode: String? = null
        var emptySince = 0L
        var disposed = false
        var lastFrame = 0L
        analysis.setAnalyzer(background) { image ->
            try {
                val now = SystemClock.elapsedRealtime()
                if (!finished.get() && !suspended && now - lastFrame >= 120) {
                    lastFrame = now
                    val frameMode = currentMode
                    val text = if (frameMode == ScanMode.PAPER) {
                        val reader = scanner ?: BingoCardScanner().also { scanner = it }
                        reader.read(image)
                    } else {
                        scanner?.close()
                        scanner = null
                        decodeFrame(image, decoder)
                    }
                    val progress = scanner?.matched ?: 0
                    main.execute {
                        if (disposed || suspended || finished.get() || frameMode != currentMode) return@execute
                        if (publishedMode != frameMode) {
                            publishedMode = frameMode
                            lastCode = null
                            emptySince = 0L
                        }
                        if (text == null && progress == 0) {
                            if (emptySince == 0L) emptySince = now
                            if (now - emptySince >= 500) {
                                lastCode = null
                                waitingForNext = false
                            }
                        } else emptySince = 0L
                        matched = progress
                        if (text != null && text != lastCode) {
                            lastCode = text
                            waitingForNext = continuous
                            if (!continuous) finished.set(true)
                            publish(text)
                        }
                    }
                }
            } finally {
                image.close()
            }
        }

        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            if (!disposed) {
                try {
                    val ready = future.get()
                    provider = ready
                    val lens = if (ready.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    ready.bindToLifecycle(owner, lens, preview, analysis)
                } catch (_: Exception) {
                    problem = true
                }
            }
        }, main)
        onDispose {
            disposed = true
            finished.set(true)
            analysis.clearAnalyzer()
            provider?.unbind(preview, analysis)
            background.execute { scanner?.close() }
            background.shutdown()
        }
    }

    val panel = RoundedCornerShape(18.dp)
    BoxWithConstraints(modifier.clip(panel).background(Color.Black).border(1.dp, BlueEdge, panel), contentAlignment = Alignment.Center) {
        if (problem) {
            Text("No se pudo abrir la cámara. Vuelve a intentarlo.", color = Ice, modifier = Modifier.padding(18.dp))
        } else {
            AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
            val side = if (mode == ScanMode.PAPER) minOf(maxWidth, maxHeight) * .92f else minOf(maxWidth * .67f, maxHeight * .75f)
            Box(Modifier.size(side).border(2.dp, if (paused) Color.Green else Gold, RoundedCornerShape(14.dp)))
            if (mode == ScanMode.PAPER && !waitingForNext) {
                Text(when (matched) {
                    0 -> "Buscando cartilla…"
                    24 -> "Verificando números…"
                    else -> "$matched de 24 números"
                },
                    color = Color.White, modifier = Modifier.align(Alignment.TopCenter).padding(6.dp)
                        .background(Color.Black.copy(alpha = .78f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
    }
}

private fun decodeFrame(image: ImageProxy, reader: MultiFormatReader): String? {
    val plane = image.planes.firstOrNull() ?: return null
    val width = image.width
    val height = image.height
    val buffer = plane.buffer.duplicate()
    val start = buffer.position()
    if (width < 1 || height < 1 ||
        start + (height - 1) * plane.rowStride + (width - 1) * plane.pixelStride >= buffer.limit()
    ) return null
    val luminance = ByteArray(width * height)
    for (row in 0 until height) {
        val offset = start + row * plane.rowStride
        if (plane.pixelStride == 1) {
            buffer.position(offset)
            buffer.get(luminance, row * width, width)
        } else {
            for (column in 0 until width) {
                luminance[row * width + column] = buffer.get(offset + column * plane.pixelStride)
            }
        }
    }
    val source = PlanarYUVLuminanceSource(luminance, width, height, 0, 0, width, height, false)
    return try {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
    } catch (_: ReaderException) {
        null
    } finally {
        reader.reset()
    }
}
