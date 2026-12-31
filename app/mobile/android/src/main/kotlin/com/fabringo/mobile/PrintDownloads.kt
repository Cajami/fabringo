package com.fabringo.mobile

import android.app.DownloadManager
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.edit
import androidx.core.net.toUri
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private const val CatalogUrl = "https://github.com/Cajami/fabringo/releases/download/cartillas-v1"
private const val MimePdf = "application/pdf"

internal data class PrintFile(val first: Int, val perPage: Int, val bytes: Long) {
    val range = first.toString().padStart(3, '0') + "–" + (first + 99)
    val name = "Fabringo-${range.replace('–', '-')}-${perPage}xA4.pdf"
    val pages = 100 / perPage
    val url = "$CatalogUrl/$name"
}

internal val initialPrintFiles = listOf(
    PrintFile(1, 2, 7570315), PrintFile(1, 4, 7539898),
    PrintFile(101, 2, 7601641), PrintFile(101, 4, 7570812),
)

internal fun megabytes(bytes: Long) = String.format(Locale.forLanguageTag("es"), "%.2f MB", bytes / 1_000_000.0)

internal data class PrintStatus(
    val id: Long = -1,
    val received: Long = 0,
    val wait: String? = null,
    val error: String? = null,
    val uri: Uri? = null,
    val filename: String = "",
    val notify: Boolean = false,
) {
    val running get() = id >= 0 && uri == null && error == null
}

private fun parseCatalog(json: String): List<PrintFile> {
    val batches = JSONArray(json)
    require(batches.length() in 2..1000)
    return buildList {
        repeat(batches.length()) { i ->
            val batch = batches.getJSONObject(i)
            val first = 1 + 100*i
            require(batch.getInt("first") == first && batch.getInt("last") == first+99)
            for (n in listOf(2, 4)) {
                val size = batch.getLong("bytes$n")
                require(size in 1..100_000_000L)
                add(PrintFile(first, n, size))
            }
        }
    }
}

// Transfers outlive the screen, including rotation. Only publish a complete PDF.
private val transferScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private class Transfer {
    @Volatile var received = 0L
    @Volatile var job: Job? = null
}
private val transfers = ConcurrentHashMap<String, Transfer>()
internal class PrintDownloads(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("print_downloads", Context.MODE_PRIVATE)
    private val manager = app.getSystemService(DownloadManager::class.java)

    fun cached(): List<PrintFile> = runCatching {
        parseCatalog(prefs.getString("catalog", null)!!)
    }.getOrDefault(initialPrintFiles)

    suspend fun refresh() = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL("$CatalogUrl/index.json").openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 6000
                connection.readTimeout = 6000
                val json = connection.inputStream.bufferedReader().use { it.readText() }
                parseCatalog(json).also { prefs.edit { putString("catalog", json) } }
            } finally { connection.disconnect() }
        }.getOrElse { cached() }
    }

    fun start(file: PrintFile) {
        if (status(file).uri != null) return
        if (Build.VERSION.SDK_INT >= 29) {
            val task = Transfer()
            if (transfers.putIfAbsent(file.name, task) != null) return
            prefs.edit { putString("error_${file.name}", "Se interrumpió la descarga.") }
            task.job = transferScope.launch { stream(file, task) }.also { job ->
                job.invokeOnCompletion { transfers.remove(file.name, task) }
            }
            return
        }
        val request = DownloadManager.Request(file.url.toUri())
            .setTitle("Fabringo · ${file.range} · ${file.perPage} por hoja")
            .setMimeType(MimePdf)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Fabringo/${file.name}")
        val id = manager.enqueue(request)
        prefs.edit {
            putLong(file.name, id)
            putBoolean("notify_${file.name}", true)
        }
    }

    @RequiresApi(29)
    private suspend fun stream(file: PrintFile, transfer: Transfer) {
        val resolver = app.contentResolver
        var pending: Uri? = null
        var active: HttpURLConnection? = null
        try {
            val connection = URL(file.url).openConnection() as HttpURLConnection
            active = connection
            connection.connectTimeout = 12000
            connection.readTimeout = 15000
            connection.setRequestProperty("Accept-Encoding", "identity")
            check(connection.responseCode == 200)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, MimePdf)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Fabringo")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
            pending = uri
            connection.inputStream.buffered().use { input ->
                val magic = ByteArray(5)
                input.mark(6)
                java.io.DataInputStream(input).readFully(magic)
                check(magic.decodeToString() == "%PDF-")
                input.reset()
                requireNotNull(resolver.openOutputStream(uri)).use { output ->
                    val buffer = ByteArray(32768)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        check(transfer.received + n <= file.bytes)
                        output.write(buffer, 0, n)
                        transfer.received += n
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            check(transfer.received == file.bytes)
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) == 1)
            pending = null
            prefs.edit {
                putString("uri_${file.name}", uri.toString())
                putBoolean("notify_${file.name}", true)
                remove("error_${file.name}")
            }
        } catch (_: CancellationException) {
            prefs.edit { remove("error_${file.name}") }
        } catch (e: Exception) {
            val message = when {
                e is java.net.UnknownHostException -> "Sin conexión. Revisa tu red."
                e is java.net.SocketTimeoutException -> "La conexión tardó demasiado."
                e.message?.contains("ENOSPC") == true -> "Falta espacio de almacenamiento."
                else -> "No se completó la descarga. Revisa tu conexión."
            }
            prefs.edit { putString("error_${file.name}", message) }
        } finally {
            pending?.let { runCatching { resolver.delete(it, null, null) } }
            active?.disconnect()
        }
    }

    @RequiresApi(29)
    private fun localStatus(file: PrintFile): PrintStatus {
        transfers[file.name]?.let { return PrintStatus(id = 0, received = it.received) }
        val error = prefs.getString("error_${file.name}", null)
        val uri = prefs.getString("uri_${file.name}", null)?.toUri() ?: return PrintStatus(error = error)
        val resolver = app.contentResolver
        val name = runCatching {
            resolver.query(uri, arrayOf(MediaStore.Downloads.DISPLAY_NAME, MediaStore.Downloads.SIZE),
                null, null, null)?.use {
                if (it.moveToFirst() && it.getLong(1) == file.bytes) it.getString(0) else null
            }
        }.getOrNull() ?: return PrintStatus(error = error)
        return PrintStatus(received = file.bytes, uri = uri, filename = name,
            notify = prefs.getBoolean("notify_${file.name}", false))
    }

    fun acknowledge(file: PrintFile) {
        prefs.edit { remove("notify_${file.name}") }
    }

    fun cancel(file: PrintFile, id: Long) {
        if (Build.VERSION.SDK_INT >= 29) {
            transfers[file.name]?.job?.cancel()
            prefs.edit { remove("error_${file.name}") }
            return
        }
        if (prefs.getLong(file.name, -1) != id) return
        manager.remove(id)
        prefs.edit { remove(file.name); remove("notify_${file.name}") }
    }

    fun status(file: PrintFile): PrintStatus {
        if (Build.VERSION.SDK_INT >= 29) return localStatus(file)
        val id = prefs.getLong(file.name, -1)
        if (id < 0) return PrintStatus()
        return runCatching {
            manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                if (cursor == null || !cursor.moveToFirst()) return PrintStatus()
                fun number(key: String) = cursor.getLong(cursor.getColumnIndexOrThrow(key))
                val received = number(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR).coerceAtLeast(0)
                val reason = number(DownloadManager.COLUMN_REASON).toInt()
                when (number(DownloadManager.COLUMN_STATUS).toInt()) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        val uri = manager.getUriForDownloadedFile(id) ?: return PrintStatus()
                        val length = runCatching { manager.openDownloadedFile(id).use { it.statSize } }.getOrNull()
                            ?: return PrintStatus()
                        if (length != file.bytes) return PrintStatus(id, error = "Archivo incompleto. Inténtalo de nuevo.")
                        val local = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
                        val name = local?.let { it.toUri().lastPathSegment }?.takeIf { it.endsWith(".pdf") }
                            ?: file.name
                        PrintStatus(id, length, uri = uri, filename = name,
                            notify = prefs.getBoolean("notify_${file.name}", false))
                    }
                    DownloadManager.STATUS_FAILED -> PrintStatus(id, error = when (reason) {
                        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Falta espacio de almacenamiento."
                        DownloadManager.ERROR_FILE_ALREADY_EXISTS -> "Ya existe un archivo con ese nombre."
                        else -> "No se pudo descargar el PDF. Revisa tu conexión."
                    })
                    DownloadManager.STATUS_PAUSED -> PrintStatus(id, received, wait = when (reason) {
                        DownloadManager.PAUSED_WAITING_FOR_NETWORK -> "Esperando conexión…"
                        DownloadManager.PAUSED_QUEUED_FOR_WIFI -> "Esperando Wi-Fi…"
                        else -> "Android reintentará la descarga…"
                    })
                    else -> PrintStatus(id, received)
                }
            }
        }.getOrElse { PrintStatus(id, error = "No se pudo consultar la descarga.") }
    }
}

internal enum class PdfAction { OPEN, WHATSAPP, SHARE }

internal fun pdfIntent(uri: Uri, action: PdfAction): Intent {
    val intent = if (action == PdfAction.OPEN) {
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, MimePdf)
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = MimePdf
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Cartillas Fabringo", uri)
            if (action == PdfAction.WHATSAPP) setPackage("com.whatsapp")
        }
    }
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return if (action == PdfAction.SHARE) Intent.createChooser(intent, "Compartir PDF") else intent
}
