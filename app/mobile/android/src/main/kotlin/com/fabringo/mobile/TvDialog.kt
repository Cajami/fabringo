package com.fabringo.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal val TvCodeGroups = VisualTransformation { text ->
    val grouped = text.text.chunked(4).joinToString(" ")
    TransformedText(AnnotatedString(grouped), object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = if (offset > 4) offset + 1 else offset
        override fun transformedToOriginal(offset: Int) = if (offset > 4) offset - 1 else offset
    })
}

@Composable
internal fun TvDialog(tv: TvLink, dismiss: () -> Unit) {
    val managing = rememberSaveable { tv.connected }
    var scan by rememberSaveable { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val close = {
        if (tv.pending) tv.close()
        dismiss()
    }
    if (scan) {
        Dialog(onDismissRequest = { scan = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                BoxWithConstraints {
                    CardCamera(0, hasRoomForPlayerColumns, { scan = false }, tv = true) {
                        scan = false
                        tv.connect(it)
                    }
                }
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (tv.connected) "TV vinculada" else "Vincular TV") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    tv.connected && tv.casting -> Text("Transmitiendo el tablero y el sonido por Chromecast.")
                    tv.connected -> Text("El tablero está en la TV. Si aparece el aviso de sonido, pulsa OK en el mando.")
                    tv.pending -> {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text("Esperando a la pantalla…")
                    }
                    else -> {
                        Text("Abre esta dirección en el navegador de tu TV. El QR aparecerá automáticamente.")
                        Text(TvUrl, color = Gold)
                        Button(onClick = { scan = true }, modifier = Modifier.fillMaxWidth()) { Text("Escanear QR de TV") }
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it.uppercase().filter(Char::isLetterOrDigit).take(8) },
                            visualTransformation = TvCodeGroups,
                            placeholder = { Text("ABCD 2345") },
                            label = { Text("O escribe el código") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        )
                        tv.error?.let { Text(it, color = Gold) }
                        Text("Solo comparte el sorteo por Firebase. No se envían cartillas ni imágenes.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (tv.connected && managing) TextButton(onClick = { tv.close(); dismiss() }) { Text("Desvincular") }
            else if (!tv.connected && !tv.pending) Button(onClick = { tv.connect(input) }, enabled = tvCode(input) != null) { Text("Vincular") }
        },
        dismissButton = { TextButton(onClick = close) { Text(if (tv.connected) "Cerrar" else "Cancelar") } },
    )
}
