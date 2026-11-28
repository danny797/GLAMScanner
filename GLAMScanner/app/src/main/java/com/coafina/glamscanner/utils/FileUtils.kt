package com.coafina.glamscanner.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object FileUtils {

    /**
     * Copies a content URI (e.g. from ML Kit scanner or gallery) into app internal storage.
     * Returns the absolute path of the saved file.
     */
    fun saveScanImageLocally(context: Context, sourceUri: Uri): String? {
        return try {
            val scansDir = File(context.filesDir, "scans")
            if (!scansDir.exists()) {
                scansDir.mkdirs()
            }
            val targetFile = File(scansDir, "scan_${UUID.randomUUID()}.jpg")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Copies a bundled heritage 3D model asset to internal storage.
     */
    fun copyAssetModelToInternal(context: Context, assetName: String = "models/heritage_horse.glb"): String? {
        return try {
            val modelsDir = File(context.filesDir, "models")
            if (!modelsDir.exists()) {
                modelsDir.mkdirs()
            }
            val targetFile = File(modelsDir, "heritage_model_${UUID.randomUUID()}.glb")
            context.assets.open(assetName).use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Returns a heritage sample 3D model (rotates between horse and helmet).
     */
    fun getHeritageSampleModel(context: Context, preferredModel: String? = null): String? {
        val asset = when (preferredModel?.lowercase()) {
            "helmet", "casco", "armadura", "arqueologia" -> "models/heritage_helmet.glb"
            "horse", "caballo", "escultura" -> "models/heritage_horse.glb"
            else -> {
                if (System.currentTimeMillis() % 2 == 0L) {
                    "models/heritage_helmet.glb"
                } else {
                    "models/heritage_horse.glb"
                }
            }
        }
        return copyAssetModelToInternal(context, asset)
    }

    /**
     * Saves an input stream directly into a .glb file in the models directory.
     */
    fun saveModelStreamLocally(context: Context, input: java.io.InputStream, fileName: String = "ai_model_${UUID.randomUUID()}.glb"): String? {
        return try {
            val modelsDir = File(context.filesDir, "models")
            if (!modelsDir.exists()) {
                modelsDir.mkdirs()
            }
            val targetFile = File(modelsDir, fileName)
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
            targetFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
