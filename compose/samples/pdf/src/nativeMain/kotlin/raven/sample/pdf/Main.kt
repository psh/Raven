package raven.sample.pdf

import raven.compose.foundation.PrintResult
import raven.compose.foundation.layout.fillMaxHeight
import raven.compose.foundation.TreeView
import raven.compose.foundation.PdfOutlineItem
import raven.compose.foundation.layout.width
import raven.compose.foundation.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.launch
import platform.posix.SEEK_END
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import platform.posix.fwrite
import platform.posix.rewind
import raven.compose.foundation.Button
import raven.compose.foundation.ComboBox
import raven.compose.foundation.FileFilter
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.PdfFit
import raven.compose.foundation.PdfFont
import raven.compose.foundation.PdfPageScope
import raven.compose.foundation.PdfSource
import raven.compose.foundation.PdfStatus
import raven.compose.foundation.PdfView
import raven.compose.foundation.Text
import raven.compose.foundation.VerticalDivider
import raven.compose.foundation.buildPdf
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.padding
import raven.compose.foundation.messageBox
import raven.compose.foundation.openFileDialog
import raven.compose.foundation.printPdf
import raven.compose.foundation.rememberPdfViewState
import raven.compose.foundation.saveFileDialog
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.graphics.Color
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.text.TextAlign
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

// A port of Raven's examples/pdf: a PDF viewer, a PdfView under a bar of tools (open, save, print,
// pages, zoom, fit). It shows the file given on the command line, or an invoice of three pages it
// writes itself with buildPdf.
//
//   buildPdf(title, author) { page { ... } }   the invoice, its bytes
//   PdfView(PdfSource.Bytes(bytes), state)     shown; PdfViewState.print prints it
//
// The pages are drawn by PDFium, opened at run time: set RAVEN_PDFIUM to its library, or put it
// next to the program (builds at https://github.com/bblanchon/pdfium-binaries). Without it the view
// says that it can't show the pages; the invoice can still be saved, and printed on macOS and Linux.

fun main(args: Array<String>) = application {
    // The file given, else the invoice (written once Raven runs).
    val document = remember { args.firstOrNull()?.let(::readFile) }
    PdfApp(::exitApplication, document)
}

/** The application: its window, showing [document]. */
@Composable
fun PdfApp(onCloseRequest: () -> Unit, document: ByteArray? = null) {
    Window(onCloseRequest = onCloseRequest, state = rememberWindowState(size = DpSize(980.dp, 760.dp)), title = "Raven PDF viewer") {
        PdfSample(document ?: remember { invoice() })
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun readFile(path: String): ByteArray? {
    val file = fopen(path, "rb") ?: return null
    try {
        fseek(file, 0, SEEK_END)
        val size = ftell(file).toInt()
        rewind(file)
        val bytes = ByteArray(size)
        val read = if (size > 0) bytes.usePinned { fread(it.addressOf(0), 1.convert(), size.convert(), file).toInt() } else 0
        return if (read == size) bytes else null
    } finally {
        fclose(file)
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun writeFile(path: String, bytes: ByteArray): Boolean {
    val file = fopen(path, "wb") ?: return false
    try {
        if (bytes.isEmpty()) return true
        return bytes.usePinned { fwrite(it.addressOf(0), 1.convert(), bytes.size.convert(), file).toInt() } == bytes.size
    } finally {
        fclose(file)
    }
}

/** This number with [decimals] places, as printf's `%.Nf` writes it. */
internal fun Float.fixed(decimals: Int): String {
    val scale = 10.0.pow(decimals)
    val rounded = round(abs(this) * scale).toLong()
    val sign = if (this < 0 && rounded != 0L) "-" else ""
    val unit = scale.toLong()
    return if (decimals == 0) "$sign$rounded" else "$sign${rounded / unit}.${(rounded % unit).toString().padStart(decimals, '0')}"
}

// ---- the invoice, written with buildPdf: points from the top left corner ----

private const val PageW = 595.28f
private const val PageH = 841.89f
private val Ink = Color(0.1f, 0.1f, 0.12f)
private val Blue = Color(0.17f, 0.36f, 0.85f)
private val Grey = Color(0.45f, 0.46f, 0.5f)

private fun PdfPageScope.rightText(right: Float, y: Float, text: String) {
    text(right - measureText(text), y, text)
}

private fun PdfPageScope.invoicePage() {
    val lines = listOf(
        Triple("Design of the user interface", 24, 85f),
        Triple("Raven widgets: tables and plots", 16, 92f),
        Triple("PDF preview, printing and export of the reports", 8, 92f),
        Triple("Accessibility review", 6, 78f),
        Triple("Support (November)", 1, 450f),
    )
    // the band at the top
    fillColor = Blue
    rect(0f, 0f, PageW, 100f)
    fillColor = Color.White
    font(size = 28f, bold = true)
    text(50f, 26f, "INVOICE")
    font(size = 11f)
    text(50f, 64f, "Northwind Software  ·  12 Harbour Street, Lisbon")

    fillColor = Ink
    font(size = 11f, bold = true)
    text(50f, 130f, "Billed to")
    text(380f, 130f, "Invoice")
    text(380f, 146f, "Date")
    text(380f, 162f, "Due")
    font(size = 11f)
    text(50f, 146f, "Contoso Analytics\n400 Market Avenue, Porto")
    text(450f, 130f, "2026-0117")
    text(450f, 146f, "13 November 2026")
    text(450f, 162f, "13 December 2026")

    // the table
    fillColor = Color(0.93f, 0.94f, 0.97f)
    rect(50f, 226f, 495f, 26f, radius = 4f)
    fillColor = Ink
    font(size = 10f, bold = true)
    text(60f, 233f, "Description")
    rightText(360f, 233f, "Hours")
    rightText(440f, 233f, "Rate")
    rightText(535f, 233f, "Amount")
    font(size = 10f)
    strokeColor = Color(0.85f, 0.86f, 0.9f)
    lineWidth = 0.5f
    var y = 268f
    var total = 0f
    for ((item, quantity, price) in lines) {
        val amount = quantity * price
        total += amount
        paragraph(60f, y, 240f, item)
        rightText(360f, y, "$quantity")
        rightText(440f, y, price.fixed(2))
        rightText(535f, y, amount.fixed(2))
        line(50f, y + 19, 545f, y + 19)
        y += 28f
    }
    y += 6f
    text(380f, y, "Subtotal")
    rightText(535f, y, total.fixed(2))
    text(380f, y + 18, "VAT 23%")
    rightText(535f, y + 18, (total * 0.23f).fixed(2))
    fillColor = Blue
    rect(370f, y + 42, 175f, 30f, radius = 6f)
    fillColor = Color.White
    font(size = 12f, bold = true)
    text(380f, y + 50, "Total")
    rightText(535f, y + 50, "€ ${(total * 1.23f).fixed(2)}")

    fillColor = Grey
    font(size = 9f)
    paragraph(50f, PageH - 70, 495f, "Paid by bank transfer to PT50 0000 0000 0000 0000 0000 0 — thank you for your business.", TextAlign.Center)
}

private fun PdfPageScope.chartPage() {
    val values = floatArrayOf(12.5f, 14.0f, 13.2f, 16.8f, 18.1f, 17.4f, 20.6f, 22.9f, 21.7f, 24.3f, 26.0f, 27.5f)
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val base = 422f
    fillColor = Ink
    font(size = 20f, bold = true)
    text(50f, 50f, "Revenue in 2026")
    font(size = 11f, italic = true)
    text(50f, 78f, "Thousands of euros per month")
    strokeColor = Color(0.8f, 0.81f, 0.85f)
    lineWidth = 0.5f
    font(size = 8f)
    for (i in 0..6) {
        val y = base - i * 50f
        line(60f, y, 545f, y)
        fillColor = Grey
        rightText(52f, y - 5, "${i * 5}")
    }
    for (i in 0 until 12) {
        val x = 72f + i * 39f
        val h = values[i] * 10f
        fillColor = Color(0.17f + 0.02f * i, 0.36f, 0.85f - 0.02f * i)
        rect(x, base - h, 26f, h, radius = 3f)
        fillColor = Color(0.3f, 0.3f, 0.34f)
        text(x + 13 - measureText(months[i]) / 2, base + 6, months[i])
    }
    fillColor = Ink
    font(size = 11f)
    paragraph(
        50f, 470f, 495f,
        "Revenue grew in every quarter; November is the best month so far. The figures come from the " +
            "ledger of the company and are rounded to the nearest hundred euros.",
    )
}

private fun PdfPageScope.termsPage() {
    val terms = listOf(
        "Payment is due within 30 days of the date of the invoice.",
        "Late payments bear interest at the legal rate.",
        "The work stays the property of Northwind Software until it is paid.",
        "Questions about this invoice: billing@northwind.example",
    )
    fillColor = Ink
    font(size = 20f, bold = true)
    text(50f, 50f, "Terms")
    font(size = 11f)
    var y = 96f
    terms.forEachIndexed { i, term ->
        text(50f, y, "${i + 1}.")
        y = paragraph(70f, y, 475f, term) + 8f
    }
    font(PdfFont.Mono, 9f)
    fillColor = Grey
    text(50f, y + 20, "Reference: NW-2026-0117 / CONTOSO")
}

/** The C example's invoice of three pages: the bill, a chart of the year, the terms. */
internal fun invoice(): ByteArray = buildPdf(title = "Invoice 2026-0117", author = "Northwind Software") {
    page(PageW, PageH) { invoicePage() }
    page(PageW, PageH) { chartPage() }
    page(PageW, PageH) { termsPage() }
}

// ---- the viewer ----

private val Fits = listOf("Fit width", "Fit page", "Zoom")

/** The status beside Previous and Next: "Page 2 of 3", nothing without pages. */
internal fun pageText(label: String, count: Int): String = if (count > 0) "Page $label of $count" else ""

/** What the sample says of a print. */
internal fun printText(result: PrintResult): String = when (result) {
    PrintResult.Sent -> "Sent to the printer"
    PrintResult.Cancelled -> "Printing cancelled"
    is PrintResult.Failed -> "Couldn't print: ${result.message}"
}

/** The zoom between - and +: "125 %", nothing without pages. */
internal fun zoomText(zoom: Float, count: Int): String = if (count > 0) "${(zoom * 100f).fixed(0)} %" else ""

/** The window's content: the bar of tools over the view of [initial], the document shown at the start. */
@Composable
fun PdfSample(initial: ByteArray) {
    val state = rememberPdfViewState()
    val scope = rememberCoroutineScope()
    var document by remember { mutableStateOf(initial) }
    val source = remember(document) { PdfSource.Bytes(document) }
    val pdfFilter = FileFilter("PDF documents", "*.pdf")
    // How the last print ended, shown under the toolbar.
    var printed by remember { mutableStateOf<PrintResult?>(null) }
    LaunchedEffect(state.status) {
        if (state.status == PdfStatus.NeedsPassword) messageBox("PDF", "This document is protected by a password.")
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            // The invoice the sample writes, or the bundled manual (an outline, links, labels).
            ComboBox(
                Documents, when { document === ManualPdf -> 1; document === initial -> 0; else -> -1 },
                { document = if (it == 1) ManualPdf else initial }, Modifier.testTag("document"),
            )
            Button({
                scope.launch {
                    val path = openFileDialog(listOf(pdfFilter, FileFilter("All files", "*")), title = "Open a PDF").firstOrNull()
                    path?.let(::readFile)?.let { document = it }
                }
            }, Modifier.testTag("open")) { Text("Open...") }
            OutlinedButton({
                scope.launch {
                    val path = saveFileDialog(listOf(pdfFilter), title = "Save the PDF", fileName = "document.pdf", defaultExtension = "pdf")
                    if (path != null && !writeFile(path, document)) messageBox("PDF", "The document could not be saved there.")
                }
            }, Modifier.testTag("save")) { Text("Save...") }
            OutlinedButton({
                scope.launch {
                    // Without PDFium, the print system of macOS and CUPS still print the document.
                    printed = if (state.status == PdfStatus.Loaded) state.print() else printPdf(source, title = "Document")
                }
            }, Modifier.testTag("print")) { Text("Print...") }
            Text(state.title, Modifier.weight(1f).alpha(0.7f).testTag("title"))
            OutlinedButton({ scope.launch { state.scrollToPage(state.currentPage - 1) } }, Modifier.testTag("previous")) { Text("Previous") }
            Text(pageText(state.pageLabel(state.currentPage), state.pageCount), Modifier.testTag("page"))
            OutlinedButton({ scope.launch { state.scrollToPage(state.currentPage + 1) } }, Modifier.testTag("next")) { Text("Next") }
            VerticalDivider(Modifier.height(24.dp))
            OutlinedButton({ state.zoom = state.zoom / 1.25f }, Modifier.testTag("out")) { Text("-") }
            Text(zoomText(state.zoom, state.pageCount), Modifier.testTag("zoom"))
            OutlinedButton({ state.zoom = state.zoom * 1.25f }, Modifier.testTag("in")) { Text("+") }
            ComboBox(Fits, state.fit.ordinal, { index ->
                when (index) {
                    0 -> state.fit = PdfFit.Width
                    1 -> state.fit = PdfFit.Page
                    else -> state.zoom = state.zoom
                }
            }, Modifier.testTag("fit"))
        }
        // Find: every match highlighted as it is typed, the current one stepped through.
        var query by remember { mutableStateOf("") }
        LaunchedEffect(query, state.status, source) { state.find(query) }
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(query, { query = it }, Modifier.width(260.dp).testTag("find"), placeholder = "Find in the document")
            Text(matchText(state.currentMatch, state.matchCount, query), Modifier.alpha(0.7f).testTag("matches"))
            OutlinedButton({ scope.launch { state.previousMatch() } }, Modifier.testTag("match.previous"), enabled = state.matchCount > 0) { Text("Previous match") }
            OutlinedButton({ scope.launch { state.nextMatch() } }, Modifier.testTag("match.next"), enabled = state.matchCount > 0) { Text("Next match") }
            printed?.let { Text(printText(it), Modifier.alpha(0.7f).testTag("printed")) }
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            // The outline, when the document has one: an item chosen goes to its place.
            if (state.outline.isNotEmpty()) {
                val outline = state.outline
                var expanded by remember(outline) { mutableStateOf(everyKey(outline)) }
                var selected by remember(outline) { mutableStateOf(emptySet<Any>()) }
                TreeView(
                    outline, PdfOutlineItem::children, PdfOutlineItem::title, { it },
                    selected, { chosen ->
                        selected = chosen
                        (chosen.firstOrNull() as? PdfOutlineItem)?.let { scope.launch { state.scrollTo(it) } }
                    },
                    expanded, { expanded = it },
                    modifier = Modifier.width(220.dp).fillMaxHeight().testTag("outline"),
                )
            }
            // A web link opens in the browser (LocalUriHandler); one inside goes to its place.
            PdfView(source, Modifier.weight(1f).fillMaxHeight().testTag("pdf"), state)
        }
    }
}

private val Documents = listOf("Invoice", "Manual")

/** Every item of [outline], for a tree shown open. */
private fun everyKey(outline: List<PdfOutlineItem>): Set<Any> = outline.flatMap { listOf(it) + everyKey(it.children) }.toSet()

/** "2 of 5 matches", "No match", or nothing before a query. */
internal fun matchText(current: Int, count: Int, query: String): String = when {
    query.isEmpty() -> ""
    count == 0 -> "No match"
    else -> "${current + 1} of $count ${if (count == 1) "match" else "matches"}"
}
