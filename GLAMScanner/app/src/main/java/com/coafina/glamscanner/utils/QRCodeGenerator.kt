package com.coafina.glamscanner.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.coafina.glamscanner.data.model.ArtPiece
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

object QRCodeGenerator {

    /**
     * Genera un Bitmap con el código QR para el contenido dado.
     */
    fun generateQRCode(content: String, sizePx: Int = 400): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(
                        x,
                        y,
                        if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                    )
                }
            }
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * URL o enlace de datos abiertos representativo para la obra.
     * Incluye fragmento #glamid=ID para que la app reconozca la obra al instante
     * mientras que cualquier navegador abre normalmente el enlace web oficial.
     */
    fun getPublicUrlForPiece(piece: ArtPiece): String {
        return when {
            !piece.externalUrl.isNullOrBlank() -> "${piece.externalUrl}#glamid=${piece.id}"
            !piece.wikidataId.isNullOrBlank() -> "https://www.wikidata.org/wiki/${piece.wikidataId}#glamid=${piece.id}"
            else -> "https://commons.wikimedia.org/wiki/Special:Search?search=${piece.title.replace(" ", "+")}#glamid=${piece.id}"
        }
    }

    /**
     * Genera una Cédula de Sala museográfica completa en alta resolución (para imprimir o compartir).
     * Incluye borde de marco, tipografía institucional, datos técnicos, licencia CC y código QR.
     */
    fun generateMuseumLabelBitmap(context: Context, piece: ArtPiece): Bitmap {
        val width = 1000
        val height = 650
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Fondo Piedra Caliza
        val bgPaint = Paint().apply {
            color = Color.parseColor("#F7F5F0")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Marco doble institucional Azul Prusia
        val borderPaint = Paint().apply {
            color = Color.parseColor("#1B4965")
            style = Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(24f, 24f, width - 24f, height - 24f), 16f, 16f, borderPaint)

        val innerBorderPaint = Paint().apply {
            color = Color.parseColor("#E2DDD4")
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(34f, 34f, width - 34f, height - 34f), 10f, 10f, innerBorderPaint)

        // Encabezado institucional
        val headerPaint = Paint().apply {
            color = Color.parseColor("#1B4965")
            textSize = 22f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
            letterSpacing = 0.15f
        }
        val instText = piece.institution.ifBlank { "COAFINA 2026 • RETO 6 CLISI" }.uppercase()
        canvas.drawText(instText, 60f, 75f, headerPaint)

        // Línea divisoria elegante Ocre Tostado
        val linePaint = Paint().apply {
            color = Color.parseColor("#B5651D")
            strokeWidth = 3f
        }
        canvas.drawLine(60f, 90f, 650f, 90f, linePaint)

        // Título de la obra (Tinta Ferrogálica)
        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E2022")
            textSize = 38f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val displayTitle = if (piece.title.isBlank()) "Sin título" else piece.title
        canvas.drawText(displayTitle.take(34), 60f, 145f, titlePaint)

        // Autor (Tinta Ferrogálica)
        val authorPaint = Paint().apply {
            color = Color.parseColor("#1E2022")
            textSize = 28f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val displayAuthor = if (piece.author.isBlank()) "Autor anónimo / no especificado" else piece.author
        canvas.drawText(displayAuthor.take(38), 60f, 195f, authorPaint)

        // Fecha / Época y Procedencia (Grafito Suave)
        val subPaint = Paint().apply {
            color = Color.parseColor("#5C6166")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        var curY = 240f
        if (piece.dateOrPeriod.isNotBlank()) {
            canvas.drawText("Época / Año: ${piece.dateOrPeriod}", 60f, curY, subPaint)
            curY += 35f
        }
        if (piece.originSite.isNotBlank()) {
            canvas.drawText("Procedencia: ${piece.originSite}", 60f, curY, subPaint)
            curY += 35f
        }
        if (piece.technique.isNotBlank()) {
            canvas.drawText("Técnica: ${piece.technique}", 60f, curY, subPaint)
            curY += 35f
        }
        if (piece.dimensions.isNotBlank()) {
            canvas.drawText("Dimensiones: ${piece.dimensions}", 60f, curY, subPaint)
            curY += 35f
        }

        // Licencia abierta y datos abiertos (Lino Crudo)
        val licenseBoxPaint = Paint().apply {
            color = Color.parseColor("#EFECE6")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(60f, 480f, 580f, 545f), 10f, 10f, licenseBoxPaint)

        val licenseTextPaint = Paint().apply {
            color = Color.parseColor("#B5651D")
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("Licencia Abierta: ${piece.license.code}", 75f, 515f, licenseTextPaint)

        val licenseSubPaint = Paint().apply {
            color = Color.parseColor("#5C6166")
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText(piece.license.title.take(45), 75f, 537f, licenseSubPaint)

        // Pie de página institucional (Grafito Suave)
        val footerPaint = Paint().apply {
            color = Color.parseColor("#5C6166")
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            isAntiAlias = true
        }
        canvas.drawText("GLAMScanner • Reto 6 CLISI • Del cajón del museo a los datos abiertos", 60f, 600f, footerPaint)

        // Código QR en el cuadrante derecho
        val qrUrl = getPublicUrlForPiece(piece)
        val qrBitmap = generateQRCode(qrUrl, 260)
        if (qrBitmap != null) {
            val qrX = 680f
            val qrY = 120f
            // Fondo blanco detrás del QR
            val qrBgPaint = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(qrX - 10f, qrY - 10f, qrX + 270f, qrY + 270f), 12f, 12f, qrBgPaint)
            canvas.drawRoundRect(RectF(qrX - 10f, qrY - 10f, qrX + 270f, qrY + 270f), 12f, 12f, innerBorderPaint)
            canvas.drawBitmap(qrBitmap, qrX, qrY, null)

            // Texto instructivo bajo el QR (Azul Prusia)
            val qrTextPaint = Paint().apply {
                color = Color.parseColor("#1B4965")
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("ESCANEA CON TU CELULAR", qrX + 130f, qrY + 300f, qrTextPaint)

            val qrSubPaint = Paint().apply {
                color = Color.parseColor("#5C6166")
                textSize = 15f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("Para acceder a la ficha digital y 360°", qrX + 130f, qrY + 325f, qrSubPaint)
        }

        return bitmap
    }

    /**
     * Guarda el Bitmap de la cédula en cache para compartirlo mediante Intent.
     */
    fun saveLabelToCache(context: Context, bitmap: Bitmap, pieceId: String): File {
        val file = File(context.cacheDir, "cedula_museo_${pieceId.take(8)}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }
}
