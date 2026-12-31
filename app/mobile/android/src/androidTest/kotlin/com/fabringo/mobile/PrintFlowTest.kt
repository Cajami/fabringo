package com.fabringo.mobile

import android.content.Intent
import android.graphics.pdf.PdfRenderer
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PrintFlowTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    private fun openPrint() {
        val app = ui.activity.application
        val tv = TvLink(app) {}
        ui.setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Gold, onPrimary = Navy)) {
                androidx.compose.material3.Surface(color = Navy) {
                    Fabringo(null, true, false, tv, HostSettings(), {}, {}, { _,_ -> }, {}, {}, {})
                }
            }
        }
        val header = ui.onNodeWithText("Cartillas Bingo").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val logo = ui.onNodeWithContentDescription("Fabringo").fetchSemanticsNode().boundsInRoot
        assertTrue(header.bottom <= logo.top || header.left >= logo.right)
        ui.onNodeWithText("Cartillas Bingo").performClick()
    }

    @Test fun githubPrintDownload() {
        openPrint()
        val repo = PrintDownloads(ui.activity)
        ui.onNodeWithText("4 por hoja").performScrollTo().performClick()
        val file = initialPrintFiles.single { it.perPage == 4 && it.first == 101 }
        assertTrue(file.url.startsWith("https://github.com/Cajami/fabringo/releases/download/"))
        val existing = repo.status(file)
        if (existing.uri == null && !existing.running) {
            val download = ui.onNode((hasText("Descargar PDF") or hasText("Reintentar")) and hasAnyAncestor(hasTestTag(file.name)))
            ui.waitUntil(6000) { runCatching { download.assertIsEnabled() }.isSuccess }
            download.performScrollTo().performClick()
        }
        ui.waitUntil(60000) { repo.status(file).uri != null }
        val uri = requireNotNull(repo.status(file).uri)
        val fd = requireNotNull(ui.activity.contentResolver.openFileDescriptor(uri, "r"))
        PdfRenderer(fd).use { assertEquals(file.pages, it.pageCount) }
        if (repo.status(file).notify) {
            ui.waitUntil(6000) { ui.onAllNodesWithText("✓ Descarga completada").fetchSemanticsNodes().isNotEmpty() }
            ui.onNodeWithText("Cerrar").performScrollTo().performClick()
        }
    }

    @Test fun printHeaderAndSavedFileActions() {
        openPrint()
        ui.onNodeWithText("✓ 2 por hoja").assertIsSelected()
        ui.onNodeWithText("Cartillas Bingo").assertIsDisplayed()
        ui.onNodeWithText("4 por hoja").performScrollTo().performClick()
        val file = initialPrintFiles.first { it.perPage == 4 }
        if (PrintDownloads(ui.activity).status(file).uri != null) {
            val saved = hasText("Abrir o compartir") and hasAnyAncestor(hasTestTag(file.name))
            ui.waitUntil(6000) { ui.onAllNodes(saved).fetchSemanticsNodes().isNotEmpty() }
            ui.onNode(saved).performScrollTo().performClick()
            ui.onNodeWithText("Abrir PDF").assertExists()
            ui.onNodeWithText("Compartir por WhatsApp").assertExists()
            ui.onNodeWithText("Descargar otra copia").assertDoesNotExist()
        }
    }

    @Test fun previewDownloadReopenAndShare() {
        openPrint()
        ui.onNodeWithText("✓ 2 por hoja").assertIsSelected()
        ui.onNodeWithText("Cartillas 101–200").performScrollTo().assertIsDisplayed()

        ui.onNodeWithText("✓ 2 por hoja").assertIsSelected()
        ui.onNodeWithText("Vista previa · 2 por hoja").performScrollTo().performClick()
        ui.onNodeWithContentDescription("Primera hoja del lote 1").assertIsDisplayed()
        ui.onNodeWithText("Cerrar").performClick()
        ui.onNodeWithContentDescription("Volver").performClick()
        ui.onNodeWithText("Cartillas Bingo").performClick()
        ui.onNodeWithText("4 por hoja").performScrollTo().performClick()
        verifyDownloadAndOptions()
        ui.onNodeWithContentDescription("Volver").performClick()
        ui.onNodeWithText("Cartillas Bingo").performClick()
        ui.onNodeWithText("4 por hoja").performScrollTo().performClick()
        verifyDownloadAndOptions()
    }

    private fun verifyDownloadAndOptions() {
        val repo = PrintDownloads(ui.activity)
        val file = initialPrintFiles.first { it.perPage == 4 }

        val existing = repo.status(file)
        if (existing.uri == null && !existing.running) {
            val download = ui.onNode((hasText("Descargar PDF") or hasText("Reintentar")) and hasAnyAncestor(hasTestTag(file.name)))
            ui.waitUntil(5000) { runCatching { download.assertIsEnabled() }.isSuccess }
            download.performScrollTo().performClick()
            ui.waitUntil(5000) { repo.status(file).let { it.running || it.uri != null || it.error != existing.error } }
        }
        ui.waitUntil(60000) { val item = repo.status(file); item.uri != null || item.error != null && !item.running }
        assertNull(repo.status(file).error)
        val status = repo.status(file)
        val uri = requireNotNull(status.uri)
        val fd = requireNotNull(ui.activity.contentResolver.openFileDescriptor(uri,"r"))
        PdfRenderer(fd).use { assertEquals(25, it.pageCount) }
        val whatsapp = pdfIntent(uri, PdfAction.WHATSAPP)
        assertEquals("com.whatsapp", whatsapp.`package`)
        assertEquals(uri, whatsapp.clipData!!.getItemAt(0).uri)
        assertEquals(Intent.ACTION_CHOOSER, pdfIntent(uri, PdfAction.SHARE).action)
        assertEquals(Intent.ACTION_VIEW, pdfIntent(uri, PdfAction.OPEN).action)
        if (!status.notify) {
            val saved = hasText("Abrir o compartir") and hasAnyAncestor(hasTestTag(file.name))
            ui.waitUntil(6000) { ui.onAllNodes(saved).fetchSemanticsNodes().isNotEmpty() }
            ui.onNode(saved).performScrollTo().performClick()
        }
        ui.waitUntil(6000) { ui.onAllNodesWithText("Abrir PDF").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Compartir por WhatsApp").assertExists()
        ui.onNodeWithText("Otras aplicaciones").assertExists()
        ui.onNodeWithText("Cerrar").performScrollTo().performClick()
        ui.onNode(hasText("Abrir o compartir") and hasAnyAncestor(hasTestTag(file.name))).assertExists()
    }
}
