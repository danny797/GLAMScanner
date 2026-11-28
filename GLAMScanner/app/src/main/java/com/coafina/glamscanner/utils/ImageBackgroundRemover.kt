package com.coafina.glamscanner.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

object ImageBackgroundRemover {

    /**
     * Utiliza Google ML Kit Subject Segmentation directamente en el dispositivo
     * para extraer el objeto patrimonial y eliminar el fondo (mesa, paredes, piso).
     * Retorna un archivo temporal PNG con fondo transparente / limpio.
     */
    suspend fun removeBackground(context: Context, imageUri: Uri): File? = suspendCancellableCoroutine { continuation ->
        try {
            val inputStream = context.contentResolver.openInputStream(imageUri)
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (originalBitmap == null) {
                continuation.resume(null)
                return@suspendCancellableCoroutine
            }

            // Escalar si excede 1200px para acelerar el procesamiento en el dispositivo
            val maxDim = 1200
            val scaledBitmap = if (originalBitmap.width > maxDim || originalBitmap.height > maxDim) {
                val ratio = originalBitmap.width.toFloat() / originalBitmap.height.toFloat()
                val targetW: Int
                val targetH: Int
                if (ratio > 1) {
                    targetW = maxDim
                    targetH = (maxDim / ratio).toInt()
                } else {
                    targetH = maxDim
                    targetW = (maxDim * ratio).toInt()
                }
                Bitmap.createScaledBitmap(originalBitmap, targetW, targetH, true)
            } else {
                originalBitmap
            }

            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundBitmap()
                .build()
            val segmenter = SubjectSegmentation.getClient(options)
            val inputImage = InputImage.fromBitmap(scaledBitmap, 0)

            segmenter.process(inputImage)
                .addOnSuccessListener { result ->
                    val foregroundBitmap = result.foregroundBitmap
                    val finalBitmap = foregroundBitmap ?: scaledBitmap

                    try {
                        val outputFile = File.createTempFile("cleaned_3d_", ".png", context.cacheDir)
                        val out = FileOutputStream(outputFile)
                        finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        out.flush()
                        out.close()
                        continuation.resume(outputFile)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        continuation.resume(null)
                    }
                }
                .addOnFailureListener { e ->
                    e.printStackTrace()
                    // Si falla el modelo ML Kit local, guardar la imagen original optimizada
                    try {
                        val outputFile = File.createTempFile("fallback_3d_", ".jpg", context.cacheDir)
                        val out = FileOutputStream(outputFile)
                        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                        out.flush()
                        out.close()
                        continuation.resume(outputFile)
                    } catch (ex: Exception) {
                        continuation.resume(null)
                    }
                }
        } catch (e: Exception) {
            e.printStackTrace()
            continuation.resume(null)
        }
    }
}
