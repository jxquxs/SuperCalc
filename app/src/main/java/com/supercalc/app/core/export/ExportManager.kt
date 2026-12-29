package com.supercalc.app.core.export

import com.supercalc.app.ui.components.plainMath
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ExportManager {

    private fun exportDir(context: Context): File = File(context.cacheDir, "exports").apply { mkdirs() }

    fun shareTextFile(context: Context, fileName: String, content: String, mime: String) {
        val file = File(exportDir(context), fileName)
        file.writeText(content, Charsets.UTF_8)
        shareFile(context, file, mime)
    }

    fun sharePdfReport(context: Context, fileName: String, title: String, lines: List<String>) {
        @Suppress("NAME_SHADOWING") val lines = lines.map(::plainMath)
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 12f
            isAntiAlias = true
        }
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 60f
        canvas.drawText(title, 40f, y, titlePaint)
        y += 32f
        for (line in lines) {
            if (y > pageHeight - 50f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 52f
            }
            val safe = if (line.length > 92) line.take(89) + "..." else line
            canvas.drawText(safe, 40f, y, bodyPaint)
            y += 18f
        }
        doc.finishPage(page)
        val file = File(exportDir(context), fileName)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf")
    }

    fun shareBitmapPng(context: Context, fileName: String, bitmap: Bitmap) {
        val file = File(exportDir(context), fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        shareFile(context, file, "image/png")
    }

    fun renderLinesToBitmap(title: String, lines: List<String>): Bitmap {
        @Suppress("NAME_SHADOWING") val lines = lines.map(::plainMath)
        val bmp = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#0D0D0F"))
        val t = Paint().apply {
            color = Color.parseColor("#FF9F0A")
            textSize = 42f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val b = Paint().apply {
            color = Color.WHITE
            textSize = 28f
            isAntiAlias = true
        }
        c.drawText(title, 60f, 100f, t)
        var y = 170f
        lines.take(20).forEach {
            c.drawText(it.take(64), 60f, y, b)
            y += 42f
        }
        return bmp
    }

    private fun shareFile(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
