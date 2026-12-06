package com.raremind.tools.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.raremind.tools.data.local.LocalCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

data class NativePdfResult(
    val outputFile: File? = null,
    val mimeType: String = "application/pdf",
    val summary: String,
    val detailText: String = "",
    val copyText: String = ""
)

class NativePdfEngine(
    private val context: Context,
    private val cacheManager: LocalCacheManager
) {
    suspend fun processPdfOp(
        uris: List<Uri>,
        op: String,
        paramA: String = "",
        paramB: String = ""
    ): Result<NativePdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            when (op) {
                "images_to_pdf" -> imagesToPdf(uris)
                "merge_pdfs" -> mergePdfs(uris)
                "text_to_pdf" -> textToPdf(paramA.ifBlank { "Untitled Document" }, paramB.ifBlank { "Created locally with Rare Tools." })
                else -> {
                    val uri = uris.firstOrNull() ?: error("Select a PDF file first")
                    singlePdfOp(uri, op, paramA, paramB)
                }
            }
        }
    }

    private suspend fun singlePdfOp(
        uri: Uri,
        op: String,
        paramA: String,
        paramB: String
    ): NativePdfResult {
        val localPdf = cacheManager.copyUriToTempFile(uri, "pdf")
            ?: error("Unable to read PDF file. Please pick a local PDF document.")
        return try {
            val pfd = ParcelFileDescriptor.open(localPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            try {
                val pageCount = renderer.pageCount
                if (pageCount <= 0) error("PDF has 0 pages")

                if (op == "inspect_pdf") {
                    val info = buildString {
                        appendLine("Total Pages: $pageCount")
                        appendLine("File Size: ${FormatUtils.formatBytes(localPdf.length())}")
                        for (i in 0 until min(pageCount, 10)) {
                            renderer.openPage(i).use { p ->
                                appendLine("Page ${i + 1}: ${p.width} x ${p.height} pt")
                            }
                        }
                        if (pageCount > 10) appendLine("…and ${pageCount - 10} more pages")
                    }.trim()
                    return NativePdfResult(
                        summary = "$pageCount pages · ${FormatUtils.formatBytes(localPdf.length())}",
                        detailText = info,
                        copyText = info
                    )
                }

                if (op == "pdf_to_png") {
                    val pageIdx = ((paramA.toIntOrNull() ?: 1) - 1).coerceIn(0, pageCount - 1)
                    val outPng = cacheManager.createStudioTempFile("pdf_page_${pageIdx + 1}", "png")
                    renderer.openPage(pageIdx).use { page ->
                        val scale = 2
                        val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        outPng.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                        bmp.recycle()
                    }
                    cacheManager.refreshStats()
                    return NativePdfResult(
                        outputFile = outPng,
                        mimeType = "image/png",
                        summary = "Exported Page ${pageIdx + 1}/$pageCount as PNG",
                        detailText = "Size: ${FormatUtils.formatBytes(outPng.length())}"
                    )
                }

                // Rewrite PDF pages with selected operation
                val doc = PdfDocument()
                val indices: List<Int> = when (op) {
                    "split_range" -> {
                        val start = ((paramA.toIntOrNull() ?: 1) - 1).coerceIn(0, pageCount - 1)
                        val end = ((paramB.toIntOrNull() ?: pageCount) - 1).coerceIn(start, pageCount - 1)
                        (start..end).toList()
                    }
                    "reverse_pages" -> (pageCount - 1 downTo 0).toList()
                    "delete_page" -> {
                        val skip = ((paramA.toIntOrNull() ?: 1) - 1).coerceIn(0, pageCount - 1)
                        (0 until pageCount).filter { it != skip }.ifEmpty { listOf(0) }
                    }
                    else -> (0 until pageCount).toList()
                }

                val watermarkText = paramA.ifBlank { "CONFIDENTIAL" }
                val rotateDeg = when (op) {
                    "rotate_90" -> 90f
                    "rotate_180" -> 180f
                    "rotate_270" -> 270f
                    else -> 0f
                }
                val renderScale = if (op == "compress_pdf") 1 else 2

                indices.forEachIndexed { outIdx, srcIdx ->
                    renderer.openPage(srcIdx).use { srcPage ->
                        val bmpW = (srcPage.width * renderScale).coerceAtLeast(1)
                        val bmpH = (srcPage.height * renderScale).coerceAtLeast(1)
                        var bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        if (rotateDeg != 0f) {
                            val m = Matrix().apply { postRotate(rotateDeg) }
                            val rot = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                            bmp.recycle()
                            bmp = rot
                        }

                        val pageW = if (rotateDeg == 90f || rotateDeg == 270f) srcPage.height else srcPage.width
                        val pageH = if (rotateDeg == 90f || rotateDeg == 270f) srcPage.width else srcPage.height
                        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, outIdx + 1).create()
                        val outPage = doc.startPage(pageInfo)
                        val canvas = outPage.canvas
                        canvas.drawBitmap(bmp, null, Rect(0, 0, pageW, pageH), null)
                        bmp.recycle()

                        if (op == "watermark_pdf") {
                            drawWatermark(canvas, pageW, pageH, watermarkText)
                        } else if (op == "page_numbers") {
                            drawPageNumber(canvas, pageW, pageH, outIdx + 1, indices.size)
                        }
                        doc.finishPage(outPage)
                    }
                }

                val outPdf = cacheManager.createStudioTempFile("pdf_$op", "pdf")
                outPdf.outputStream().use { doc.writeTo(it) }
                doc.close()
                cacheManager.refreshStats()

                NativePdfResult(
                    outputFile = outPdf,
                    mimeType = "application/pdf",
                    summary = "${indices.size} page(s) · ${FormatUtils.formatBytes(outPdf.length())}",
                    detailText = "Original: ${FormatUtils.formatBytes(localPdf.length())} -> New: ${FormatUtils.formatBytes(outPdf.length())}"
                )
            } finally {
                renderer.close()
                pfd.close()
            }
        } finally {
            localPdf.delete()
        }
    }

    private suspend fun mergePdfs(uris: List<Uri>): NativePdfResult {
        if (uris.size < 2) error("Select at least 2 PDF files to merge")
        val doc = PdfDocument()
        var outPageNum = 1
        uris.forEach { uri ->
            val tmp = cacheManager.copyUriToTempFile(uri, "pdf") ?: return@forEach
            try {
                ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { p ->
                                val bmp = Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val info = PdfDocument.PageInfo.Builder(p.width, p.height, outPageNum++).create()
                                val outPage = doc.startPage(info)
                                outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, p.width, p.height), null)
                                bmp.recycle()
                                doc.finishPage(outPage)
                            }
                        }
                    }
                }
            } finally {
                tmp.delete()
            }
        }
        val outFile = cacheManager.createStudioTempFile("merged_pdf", "pdf")
        outFile.outputStream().use { doc.writeTo(it) }
        doc.close()
        cacheManager.refreshStats()
        return NativePdfResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            summary = "Merged ${uris.size} PDFs (${outPageNum - 1} pages)",
            detailText = "Size: ${FormatUtils.formatBytes(outFile.length())}"
        )
    }

    private suspend fun imagesToPdf(uris: List<Uri>): NativePdfResult {
        if (uris.isEmpty()) error("Select one or more photos")
        val doc = PdfDocument()
        val a4W = 595
        val a4H = 842
        var pageNum = 1
        uris.forEach { uri ->
            val tmp = cacheManager.copyUriToTempFile(uri, "img") ?: return@forEach
            try {
                val bmp = BitmapFactory.decodeFile(tmp.absolutePath) ?: return@forEach
                val info = PdfDocument.PageInfo.Builder(a4W, a4H, pageNum++).create()
                val page = doc.startPage(info)
                val c = page.canvas
                c.drawColor(Color.WHITE)
                val margin = 24f
                val availW = a4W - margin * 2
                val availH = a4H - margin * 2
                val scale = min(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                val drawW = (bmp.width * scale).toInt()
                val drawH = (bmp.height * scale).toInt()
                val left = ((a4W - drawW) / 2)
                val top = ((a4H - drawH) / 2)
                c.drawBitmap(bmp, null, Rect(left, top, left + drawW, top + drawH), null)
                bmp.recycle()
                doc.finishPage(page)
            } finally {
                tmp.delete()
            }
        }
        val outFile = cacheManager.createStudioTempFile("images_to_pdf", "pdf")
        outFile.outputStream().use { doc.writeTo(it) }
        doc.close()
        cacheManager.refreshStats()
        return NativePdfResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            summary = "Created PDF with ${pageNum - 1} image page(s)",
            detailText = "Size: ${FormatUtils.formatBytes(outFile.length())}"
        )
    }

    private suspend fun textToPdf(title: String, body: String): NativePdfResult {
        val doc = PdfDocument()
        val a4W = 595
        val a4H = 842
        val margin = 42f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 18f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 11.5f
        }
        val lines = wrapTextLines(body, bodyPaint, a4W - margin * 2)
        var pageNum = 1
        var lineIdx = 0
        while (lineIdx < lines.size || pageNum == 1) {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(a4W, a4H, pageNum).create())
            val c = page.canvas
            c.drawColor(Color.WHITE)
            var y = margin + 16f
            if (pageNum == 1) {
                c.drawText(title, margin, y, titlePaint)
                y += 28f
            }
            while (lineIdx < lines.size && y < a4H - margin) {
                c.drawText(lines[lineIdx], margin, y, bodyPaint)
                y += 16f
                lineIdx++
            }
            doc.finishPage(page)
            pageNum++
            if (lineIdx >= lines.size) break
        }
        val outFile = cacheManager.createStudioTempFile("doc_pdf", "pdf")
        outFile.outputStream().use { doc.writeTo(it) }
        doc.close()
        cacheManager.refreshStats()
        return NativePdfResult(
            outputFile = outFile,
            mimeType = "application/pdf",
            summary = "Generated ${pageNum - 1}-page PDF (${FormatUtils.formatBytes(outFile.length())})",
            detailText = "Saved locally as ${outFile.name}"
        )
    }

    private fun wrapTextLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        text.replace("\r\n", "\n").split("\n").forEach { para ->
            if (para.isBlank()) {
                out.add("")
                return@forEach
            }
            val words = para.split(" ")
            var line = StringBuilder()
            words.forEach { w ->
                val candidate = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(candidate) <= maxWidth) {
                    line = StringBuilder(candidate)
                } else {
                    if (line.isNotEmpty()) out.add(line.toString())
                    line = StringBuilder(w)
                }
            }
            if (line.isNotEmpty()) out.add(line.toString())
        }
        return out
    }

    private fun drawWatermark(canvas: Canvas, pageW: Int, pageH: Int, text: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 180, 30, 30)
            textSize = (pageW * 0.09f).coerceIn(24f, 64f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.save()
        canvas.rotate(-35f, pageW / 2f, pageH / 2f)
        canvas.drawText(text, pageW / 2f, pageH / 2f, paint)
        canvas.restore()
    }

    private fun drawPageNumber(canvas: Canvas, pageW: Int, pageH: Int, current: Int, total: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GRAY
            textSize = 11f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Page $current of $total", pageW / 2f, pageH - 18f, paint)
    }
}
