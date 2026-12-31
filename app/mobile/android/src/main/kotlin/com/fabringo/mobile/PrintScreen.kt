package com.fabringo.mobile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.*

private val PrintShape = RoundedCornerShape(18.dp)
private val Mint = Color(0xFF80F5C6)
private fun sheet(n: Int) = if (n == 2) R.drawable.print_2 else R.drawable.print_4
private fun Context.message(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

@Composable
internal fun PrintScreen(back: () -> Unit) {
    val context = LocalContext.current
    val downloads = remember { PrintDownloads(context) }
    val scope = rememberCoroutineScope()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var catalog by remember { mutableStateOf(downloads.cached()) }
    var perPage by rememberSaveable { mutableIntStateOf(2) }
    var preview by rememberSaveable { mutableStateOf(false) }
    var completed by rememberSaveable { mutableStateOf<String?>(null) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var states by remember { mutableStateOf(emptyMap<String, PrintStatus>()) }
    var revision by remember { mutableIntStateOf(0) }
    val busy = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(Unit) { catalog = downloads.refresh() }
    LaunchedEffect(catalog, revision, lifecycleState) {
        do {
            val current = withContext(Dispatchers.IO) { catalog.associate { it.name to downloads.status(it) } }
            states = current
            if (completed == null && !preview) {
                completed = current.entries.firstOrNull { it.value.notify }?.key
            }
            delay(if (current.values.any { it.running }) 300L else 2000L)
        } while (isActive && lifecycleState.isAtLeast(Lifecycle.State.STARTED))
    }

    fun update(file: PrintFile, cancel: Boolean = false) {
        val state = states[file.name] ?: return
        if (busy[file.name] == true) return
        busy[file.name] = true
        scope.launch {
            try {
                val next = withContext(Dispatchers.IO) {
                    if (cancel) downloads.cancel(file, state.id)
                    else downloads.start(file)
                    downloads.status(file)
                }
                states = states + (file.name to next)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                context.message("No se pudo actualizar la descarga. Revisa el almacenamiento y los permisos.")
            } finally {
                revision++
                busy.remove(file.name)
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) catalog.find { it.name == pending }?.let { update(it) }
        else context.message("Se necesita permiso para guardar el PDF en Descargas.")
        pending = null
    }
    fun download(file: PrintFile) {
        if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            pending = file.name
            permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else update(file)
    }

    val lots = catalog.filter { it.perPage == perPage }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 690.dp
        Column(Modifier.widthIn(max = if (wide) 960.dp else 540.dp).fillMaxSize().padding(horizontal = 16.dp)) {
            ModeHeader("Cartillas Bingo", back, Modifier.fillMaxWidth())
            val formats: @Composable () -> Unit = {
                Text("${lots.size*100} cartillas únicas · Papel A4", color = Ice, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (n in listOf(2,4)) {
                        val active = perPage == n
                        Surface(onClick = { perPage = n },
                            modifier = Modifier.weight(1f).semantics { selected = active },
                            color = if (active) Color(0xFF263E7B) else Navy,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) Gold else BlueEdge),
                            shape = PrintShape) {
                            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Image(painterResource(sheet(n)), null, Modifier.fillMaxWidth().height(96.dp), contentScale = ContentScale.Fit)
                                Text(if (active) "✓ $n por hoja" else "$n por hoja", color = if (active) Gold else Color.White,
                                    fontWeight = FontWeight.Black, fontSize = 16.sp)
                                Text(if (n == 2) "A4 horizontal" else "A4 vertical", color = Ice, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { preview = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Vista previa · $perPage por hoja")
                }
                Text("Los dos tamaños contienen las mismas cartillas. Para jugar con las ${lots.size*100}, imprime cada lote una sola vez.",
                    color = Ice, style = MaterialTheme.typography.bodyMedium)
            }
            val files: @Composable () -> Unit = {
                lots.forEach { file ->
                    key(file.name) {
                        val state = states[file.name]
                        PrintRow(file, state, busy[file.name] == true,
                            start = { download(file) }, cancel = { update(file, true) },
                            options = { completed = file.name })
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (wide) Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { formats() }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { files() }
                } else {
                    formats()
                    files()
                }
            }
        }
    }
    if (preview) {
        Dialog(onDismissRequest = { preview = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.padding(10.dp).widthIn(max = 680.dp), shape = PrintShape, color = Navy) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Vista previa · $perPage por hoja", color = Gold, fontWeight = FontWeight.Bold)
                    Image(painterResource(sheet(perPage)), "Primera hoja del lote 1",
                        Modifier.weight(1f, fill = false).fillMaxWidth().padding(vertical = 10.dp), contentScale = ContentScale.Fit)
                    Text("Imprime en A4 al 100 %", color = Ice)
                    TextButton(onClick = { preview = false }) { Text("Cerrar") }
                }
            }
        }
        // Conserva cualquier aviso pendiente hasta cerrar la vista previa.
        return
    }
    val file = catalog.find { it.name == completed }
    val state = file?.let { states[it.name] }
    if (file != null && state?.uri != null) {
        fun dismiss() {
            downloads.acknowledge(file)
            completed = null
            revision++
        }
        fun launch(action: PdfAction) {
            try {
                context.startActivity(pdfIntent(state.uri, action))
            } catch (_: android.content.ActivityNotFoundException) {
                if (action == PdfAction.WHATSAPP) launch(PdfAction.SHARE)
                else context.message("No hay una aplicación compatible para este PDF.")
            } catch (_: SecurityException) {
                context.message("No se puede acceder al PDF. Vuelve a descargarlo.")
            }
        }
        Dialog(onDismissRequest = ::dismiss) {
            Surface(shape = PrintShape, color = Navy) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (state.notify) "✓ Descarga completada" else "✓ PDF descargado",
                        fontWeight = FontWeight.Black, color = Mint, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Text("Cartillas ${file.range} · ${file.perPage} por hoja", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Descargas/Fabringo/\n${state.filename}", color = Ice, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { launch(PdfAction.OPEN) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(painterResource(R.drawable.ic_open_pdf), null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir PDF")
                    }
                    Button(onClick = { launch(PdfAction.WHATSAPP) }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Navy)) {
                        Icon(painterResource(R.drawable.ic_whatsapp), null, Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Compartir por WhatsApp")
                    }
                    OutlinedButton(onClick = { launch(PdfAction.SHARE) }, modifier = Modifier.fillMaxWidth()) { Text("Otras aplicaciones") }
                    TextButton(onClick = ::dismiss) { Text("Cerrar") }
                }
            }
        }
    } else if (completed != null && states.isNotEmpty()) {
        LaunchedEffect(completed) { completed = null }
    }
}

@Composable
private fun PrintRow(file: PrintFile, state: PrintStatus?, busy: Boolean, start: () -> Unit,
                     cancel: () -> Unit, options: () -> Unit) {
    Surface(Modifier.fillMaxWidth().testTag(file.name), color = Color(0xFF192D61), shape = PrintShape,
        border = BorderStroke(1.dp, if (state?.uri != null) Mint else BlueEdge.copy(alpha = .6f))) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(painterResource(R.drawable.ic_print), null, Modifier.size(28.dp), tint = Gold)
                Column {
                    Text("Cartillas ${file.range}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text("${file.pages} hojas A4 · PDF · ${megabytes(file.bytes)}", color = Ice, style = MaterialTheme.typography.bodySmall)
                }
            }
            when {
                state?.running == true -> {
                    val fraction = (state.received.toFloat() / file.bytes).coerceIn(0f,1f)
                    val started = remember(state.id, state.wait) { SystemClock.elapsedRealtime() to state.received }
                    val elapsed = SystemClock.elapsedRealtime() - started.first
                    val delta = state.received - started.second
                    val remaining = (file.bytes - state.received).coerceAtLeast(0)
                    val eta = if (delta > 0 && elapsed > 1000 && remaining > 0)
                        " · ≈ ${(remaining * elapsed / delta / 1000).coerceAtLeast(1)} s" else ""
                    Text(state.wait ?: "Descargando… ${(fraction*100).toInt()} %", color = Gold, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                    Text("${megabytes(state.received)} · Faltan ${megabytes(remaining)}$eta", color = Ice, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = cancel, enabled = !busy) { Text("Cancelar descarga") }
                }
                state?.uri != null -> {
                    Text("✓ Descargado · Descargas/Fabringo/", color = Mint, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = options, modifier = Modifier.fillMaxWidth()) { Text("Abrir o compartir") }
                }
                else -> {
                    state?.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = start, enabled = state != null && !busy, modifier = Modifier.fillMaxWidth()) {
                        Icon(painterResource(R.drawable.ic_pdf), null, Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (state?.error != null) "Reintentar" else "Descargar PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
