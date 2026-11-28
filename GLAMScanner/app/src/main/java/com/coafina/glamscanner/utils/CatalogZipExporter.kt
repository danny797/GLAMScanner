package com.coafina.glamscanner.utils

import android.content.Context
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.wikimedia.WikimediaFormatter
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object CatalogZipExporter {

    data class ZipExportProgress(
        val currentStage: String,
        val progressFraction: Float
    )

    /**
     * Empaqueta el catálogo completo (metadatos CSV, JSON, imágenes 2D, capturas 360° y modelos 3D)
     * en un archivo .zip para archivo patrimonial o subida a Zenodo / CLISI.
     */
    suspend fun createCatalogZip(
        context: Context,
        pieces: List<ArtPiece>,
        onProgress: (ZipExportProgress) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        val timestamp = dateFormat.format(Date())
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val zipFile = File(exportDir, "GLAMScanner_Catalogo_$timestamp.zip")

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            // 1. Agregar metadata.csv
            onProgress(ZipExportProgress("Generando metadata.csv...", 0.10f))
            val csvContent = WikimediaFormatter.exportToCsv(pieces)
            addStringToZip(zos, "metadata.csv", csvContent)

            // 2. Agregar catalog.json
            onProgress(ZipExportProgress("Generando catalog.json...", 0.20f))
            val gson = GsonBuilder().setPrettyPrinting().create()
            val jsonContent = gson.toJson(pieces)
            addStringToZip(zos, "catalog.json", jsonContent)

            // 3. Agregar LEEME.txt
            onProgress(ZipExportProgress("Generando LEEME.txt...", 0.25f))
            val readmeContent = buildReadme(pieces)
            addStringToZip(zos, "LEEME_ARCHIVO_PATRIMONIAL.txt", readmeContent)

            // 4. Agregar imágenes y recursos de cada obra
            val total = pieces.size.coerceAtLeast(1)
            for ((index, piece) in pieces.withIndex()) {
                val pieceProgress = 0.30f + ((index.toFloat() / total.toFloat()) * 0.68f)
                val sanitizedTitle = sanitizeFilename(piece.title.ifBlank { "obra_${index + 1}" })

                onProgress(
                    ZipExportProgress(
                        "Comprimiendo recursos de: ${piece.title.ifBlank { "Obra #${index + 1}" }}",
                        pieceProgress
                    )
                )

                if (piece.type == ArtPieceType.THREE_DIMENSIONAL) {
                    val folderName = "obras_3d/${index + 1}_$sanitizedTitle"

                    // Multi-view images 360°
                    piece.allImages.forEachIndexed { vIdx, imgPath ->
                        val srcFile = File(imgPath)
                        if (srcFile.exists()) {
                            val entryName = "$folderName/vistas_360/vista_${String.format(Locale.US, "%02d", vIdx + 1)}.jpg"
                            addFileToZip(zos, entryName, srcFile)
                        }
                    }

                    // Modelo 3D .glb si existe
                    if (!piece.localModelPath.isNullOrBlank()) {
                        val glbFile = File(piece.localModelPath)
                        if (glbFile.exists()) {
                            addFileToZip(zos, "$folderName/modelo_3d_${glbFile.name}", glbFile)
                        }
                    }
                } else {
                    // Obra 2D (Pintura / Documento)
                    val folderName = "obras_2d"
                    piece.localImagePath?.let { imgPath ->
                        val srcFile = File(imgPath)
                        if (srcFile.exists()) {
                            val entryName = "$folderName/${index + 1}_${sanitizedTitle}.jpg"
                            addFileToZip(zos, entryName, srcFile)
                        }
                    }
                }
            }
        }

        onProgress(ZipExportProgress("¡Catálogo ZIP creado exitosamente!", 1.0f))
        zipFile
    }

    private fun addStringToZip(zos: ZipOutputStream, entryName: String, content: String) {
        val entry = ZipEntry(entryName)
        zos.putNextEntry(entry)
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun addFileToZip(zos: ZipOutputStream, entryName: String, file: File) {
        val entry = ZipEntry(entryName)
        zos.putNextEntry(entry)
        FileInputStream(file).use { fis ->
            fis.copyTo(zos)
        }
        zos.closeEntry()
    }

    private fun sanitizeFilename(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(30)
    }

    private fun buildReadme(pieces: List<ArtPiece>): String {
        return """
            ========================================================================
            GLAMScanner • PAQUETE DE PRESERVACIÓN Y DATOS ABIERTOS
            Hackathon CoAfina 2026 • Reto 6: "Del cajón del museo a los datos abiertos"
            Promovido por: CLISI (Centro de Licenciamiento e Innovación Social)
            ========================================================================

            Equipo de Desarrollo y Digitalización:
            - Daniel Rodriguez (Desarrollo & Arquitectura)
            - Patricia Rosales (Diseño GLAM & Estándares de Metadatos)
            - Yariana Orozco (Digitalización & Curaduría Patrimonial)

            Total de bienes patrimoniales digitalizados: ${pieces.size}
            - Obras bidimensionales (Pinturas / Documentos): ${pieces.count { it.type == ArtPieceType.TWO_DIMENSIONAL }}
            - Obras tridimensionales (Esculturas / Fotografía 360°): ${pieces.count { it.type == ArtPieceType.THREE_DIMENSIONAL }}

            ESTRUCTURA DEL PAQUETE:
            - metadata.csv: Tabla de metadatos compatible con Wikimedia Commons y OpenRefine.
            - catalog.json: Estructura de datos completa en JSON para APIs y Zenodo.
            - obras_2d/: Fotografías y escaneos de lienzos con corrección geométrica.
            - obras_3d/: Carpetas por pieza con las series de tomas angulares en 360° 
                         capturadas con horizonte y giroscopio calibrado.

            LICENCIA Y DERECHOS:
            Todas las fichas contienen su respectiva licencia abierta (Creative Commons /
            Dominio Público) declarada por la institución custodio.
            ========================================================================
        """.trimIndent()
    }
}
