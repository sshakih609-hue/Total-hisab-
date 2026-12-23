package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.AppLang
import com.example.data.AppStrings
import com.example.data.HisabConstants
import com.example.data.UnitMode
import com.example.data.formatAmount
import java.io.File
import java.io.FileOutputStream

object ChartImageRenderer {

    fun renderFullChartBitmap(
        title: String,
        subtitle: String,
        map1: Map<String, Int>,
        map2: Map<String, Int>,
        map3: Map<String, Int>,
        totalVal: Int,
        loadingVal: Int,
        lang: AppLang,
        unit: UnitMode,
    ): Bitmap {
        val str = AppStrings.of(lang)
        val width = 900
        val pad = 24f
        val innerW = width - pad * 2
        val height = 104 + 24 + (34 + 2 * 46 + 18) + (34 + 10 * 40 + 20) + (34 + 10 * (28 + 2 * 40 + 12)) + 96

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val text = Paint(Paint.ANTI_ALIAS_FLAG)

        // Background
        fill.color = Color.parseColor("#F4F2EC")
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill)

        // Header banner
        fill.color = Color.parseColor("#0E3A2D")
        canvas.drawRect(0f, 0f, width.toFloat(), 104f, fill)

        text.color = Color.WHITE
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.textSize = 28f
        text.textAlign = Paint.Align.LEFT
        canvas.drawText(title, pad, 46f, text)

        text.color = Color.argb(215, 255, 255, 255)
        text.typeface = Typeface.DEFAULT
        text.textSize = 17f
        canvas.drawText(subtitle, pad, 78f, text)

        text.color = Color.WHITE
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.textSize = 22f
        text.textAlign = Paint.Align.RIGHT
        canvas.drawText("${str.total}: ${formatAmount(loadingVal, unit)}", width - pad, 58f, text)
        text.textAlign = Paint.Align.LEFT

        var y = 128f

        fun drawSectionHeader(label: String, value: Int) {
            text.color = Color.parseColor("#0E3A2D")
            text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            text.textSize = 19f
            text.textAlign = Paint.Align.LEFT
            canvas.drawText(label, pad, y + 21f, text)

            text.color = Color.parseColor("#0E5A40")
            text.textAlign = Paint.Align.RIGHT
            canvas.drawText(formatAmount(value, unit), width - pad, y + 21f, text)
            text.textAlign = Paint.Align.LEFT

            y += 30f
            fill.color = Color.parseColor("#D6D1C5")
            canvas.drawRect(pad, y, pad + innerW, y + 2f, fill)
            y += 6f
        }

        fun drawCell(x: Float, cy: Float, w: Float, h: Float, num: String, value: Int, big: Boolean) {
            val active = value > 0
            fill.color = if (active) Color.parseColor("#E9F2EE") else Color.WHITE
            canvas.drawRect(x, cy, x + w, cy + h, fill)

            stroke.color = if (active) Color.parseColor("#6FA991") else Color.parseColor("#E5E1D8")
            stroke.strokeWidth = if (active) 2f else 1f
            canvas.drawRect(x, cy, x + w, cy + h, stroke)

            text.textAlign = Paint.Align.CENTER
            text.color = Color.parseColor("#1B2420")
            text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            text.textSize = if (big) 18f else 14f
            canvas.drawText(num, x + w / 2f, cy + if (big) 20f else 15f, text)

            text.color = if (active) Color.parseColor("#0E3A2D") else Color.parseColor("#8A938E")
            text.typeface = Typeface.create(Typeface.DEFAULT, if (active) Typeface.BOLD else Typeface.NORMAL)
            text.textSize = if (big) 15f else if (active) 13f else 12f
            canvas.drawText(if (active) value.toString() else "-", x + w / 2f, cy + if (big) 36f else 31f, text)
            text.textAlign = Paint.Align.LEFT
        }

        // 1-Ank
        drawSectionHeader(str.chart1Tab, map1.values.sum())
        val g1w = (innerW - 8f * 4f) / 5f
        for (i in 0 until 10) {
            val digit = HisabConstants.ORD[i].toString()
            drawCell(
                pad + (i % 5) * (g1w + 8f),
                y + (i / 5) * 46f,
                g1w,
                40f,
                digit,
                map1[digit] ?: 0,
                big = true,
            )
        }
        y += 2 * 46f + 16f

        // Jodi
        drawSectionHeader(str.chart2Tab, map2.values.sum())
        val g2w = (innerW - 5f * 9f) / 10f
        for (r in 0 until 10) {
            for (c in 0 until 10) {
                val jodi = "$r${HisabConstants.END[c]}"
                drawCell(pad + c * (g2w + 5f), y + r * 40f, g2w, 36f, jodi, map2[jodi] ?: 0, big = false)
            }
        }
        y += 10 * 40f + 18f

        // Panna
        drawSectionHeader(str.chart3Tab, map3.values.sum())
        val g3w = (innerW - 5f * 10f) / 11f
        for (ank in HisabConstants.ORD) {
            val list = HisabConstants.SP[ank].orEmpty() +
                HisabConstants.DP[ank].orEmpty() +
                HisabConstants.TP[ank].orEmpty()
            val pSum = list.sumOf { map3[it] ?: 0 }

            text.color = Color.parseColor("#0E3A2D")
            text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            text.textSize = 15f
            text.textAlign = Paint.Align.LEFT
            canvas.drawText("${str.ank} $ank ${str.panel} (22)", pad, y + 18f, text)
            if (pSum > 0) {
                text.color = Color.parseColor("#0E5A40")
                text.textAlign = Paint.Align.RIGHT
                canvas.drawText(formatAmount(pSum, unit), width - pad, y + 18f, text)
                text.textAlign = Paint.Align.LEFT
            }
            y += 24f

            list.forEachIndexed { pi, panna ->
                drawCell(
                    pad + (pi % 11) * (g3w + 5f),
                    y + (pi / 11) * 40f,
                    g3w,
                    36f,
                    panna,
                    map3[panna] ?: 0,
                    big = false,
                )
            }
            y += 2 * 40f + 12f
        }

        // Footer total bar
        val footerH = if (totalVal != loadingVal) 68f else 52f
        fill.color = Color.parseColor("#0E3A2D")
        canvas.drawRect(pad, y + 4f, pad + innerW, y + 4f + footerH, fill)

        text.color = Color.WHITE
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.textSize = 20f
        text.textAlign = Paint.Align.LEFT
        val footerText = if (totalVal != loadingVal) {
            "${str.loading}: ${formatAmount(loadingVal, unit)}  |  ${str.total}: ${formatAmount(totalVal, unit)}"
        } else {
            "${str.short1}: ${formatAmount(map1.values.sum(), unit)}   •   " +
                "${str.short2}: ${formatAmount(map2.values.sum(), unit)}   •   " +
                "${str.short3}: ${formatAmount(map3.values.sum(), unit)}   •   " +
                "${str.total}: ${formatAmount(loadingVal, unit)}"
        }
        canvas.drawText(footerText, pad + 18f, y + if (totalVal != loadingVal) 44f else 36f, text)

        return bitmap
    }

    fun savePngToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        val safeName = sanitizeFileName(fileName)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TotalHisab")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "TotalHisab")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, safeName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun sharePng(context: Context, bitmap: Bitmap, fileName: String, caption: String): Boolean {
        return try {
            val cacheFolder = File(context.cacheDir, "charts")
            if (!cacheFolder.exists()) cacheFolder.mkdirs()
            val file = File(cacheFolder, sanitizeFileName(fileName))
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val baseIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(baseIntent, "Share Chart")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("""[^\w.\-]+"""), "_")
        return if (cleaned.endsWith(".png", ignoreCase = true)) cleaned else "$cleaned.png"
    }
}
