package com.coafina.glamscanner.data.remote

import android.content.Context
import android.net.Uri
import com.coafina.glamscanner.data.local.UserPreferences
import com.coafina.glamscanner.utils.FileUtils
import com.coafina.glamscanner.utils.ImageBackgroundRemover
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

data class Tripo3DResult(
    val success: Boolean,
    val localModelPath: String?,
    val message: String
)

object Tripo3DService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private const val BASE_URL = "https://api.tripo3d.ai/v2/openapi"

    suspend fun generate3D(
        context: Context,
        capturedSlots: Map<Int, Uri>,
        primaryIndex: Int = 0,
        enableBackgroundRemoval: Boolean = true,
        onProgress: (stage: String, progressFraction: Float) -> Unit
    ): Tripo3DResult = withContext(Dispatchers.IO) {
        val userPrefs = UserPreferences(context)
        val apiKey = userPrefs.tripoApiKey.trim()

        if (apiKey.isBlank()) {
            return@withContext Tripo3DResult(
                success = false,
                localModelPath = null,
                message = "Falta ingresar la API Key de Tripo3D. Obtén tu clave gratuita en platform.tripo3d.ai e ingrésala en la pantalla."
            )
        }

        try {
            onProgress("Paso 1/4: Preparando y optimizando imágenes...", 0.10f)

            // Obtener imágenes en orden
            val orderedUris = mutableListOf<Uri>()
            capturedSlots[primaryIndex]?.let { orderedUris.add(it) }
            for (slot in 0..3) {
                if (slot != primaryIndex) {
                    capturedSlots[slot]?.let { orderedUris.add(it) }
                }
            }

            if (orderedUris.isEmpty()) {
                return@withContext Tripo3DResult(
                    success = false,
                    localModelPath = null,
                    message = "No se ha seleccionado ninguna imagen para procesar."
                )
            }

            // Procesar y subir imágenes a Tripo3D
            val uploadedTokens = mutableListOf<String>()
            for ((idx, uri) in orderedUris.withIndex()) {
                val stepFrac = 0.10f + ((idx + 1).toFloat() / orderedUris.size.toFloat() * 0.35f)
                onProgress("Paso 2/4: Limpiando y subiendo vista ${idx + 1} de ${orderedUris.size} a Tripo3D...", stepFrac)

                val cleanedFile = if (enableBackgroundRemoval) {
                    ImageBackgroundRemover.removeBackground(context, uri)
                } else null

                val fileToUpload = if (cleanedFile != null && cleanedFile.exists()) {
                    cleanedFile
                } else {
                    val savedPath = FileUtils.saveScanImageLocally(context, uri)
                    if (savedPath != null) File(savedPath) else null
                }

                if (fileToUpload != null && fileToUpload.exists()) {
                    val token = uploadFileToTripo(fileToUpload, apiKey)
                    if (token != null) {
                        uploadedTokens.add(token)
                    }
                }
            }

            if (uploadedTokens.isEmpty()) {
                return@withContext Tripo3DResult(
                    success = false,
                    localModelPath = null,
                    message = "Error al subir las imágenes al servidor de Tripo3D. Verifica tu conexión y tu API Key."
                )
            }

            onProgress("Paso 3/4: Creando tarea de reconstrucción 3D con IA...", 0.50f)
            val isMultiview = uploadedTokens.size >= 2

            val taskPayload = JSONObject().apply {
                if (isMultiview) {
                    put("type", "multiview_to_model")
                    val filesArr = JSONArray()
                    for (t in uploadedTokens) {
                        filesArr.put(JSONObject().apply {
                            put("type", "png")
                            put("file_token", t)
                        })
                    }
                    put("files", filesArr)
                } else {
                    put("type", "image_to_model")
                    put("file", JSONObject().apply {
                        put("type", "png")
                        put("file_token", uploadedTokens[0])
                    })
                }
            }

            val taskReq = Request.Builder()
                .url("$BASE_URL/task")
                .addHeader("Authorization", "Bearer $apiKey")
                .post(taskPayload.toString().toRequestBody("application/json".toMediaTypeOrNull()))
                .build()

            val taskRes = client.newCall(taskReq).execute()
            val taskBody = taskRes.body?.string() ?: ""

            if (!taskRes.isSuccessful) {
                val errMsg = try {
                    JSONObject(taskBody).optString("message", "Error de servidor (${taskRes.code})")
                } catch (e: Exception) {
                    "Error al iniciar tarea en Tripo3D (${taskRes.code})"
                }
                return@withContext Tripo3DResult(
                    success = false,
                    localModelPath = null,
                    message = "Tripo3D: $errMsg. Verifica tus créditos en platform.tripo3d.ai."
                )
            }

            val taskJson = JSONObject(taskBody)
            val taskId = taskJson.optJSONObject("data")?.optString("task_id")
            if (taskId.isNullOrBlank()) {
                val msg = taskJson.optString("message", "No se recibió task_id")
                return@withContext Tripo3DResult(
                    success = false,
                    localModelPath = null,
                    message = "Tripo3D: $msg"
                )
            }

            // Polling de la tarea
            var glbDownloadUrl: String? = null
            val maxAttempts = 60 // hasta ~3 minutos
            for (attempt in 0 until maxAttempts) {
                delay(3000)
                val pollReq = Request.Builder()
                    .url("$BASE_URL/task/$taskId")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .get()
                    .build()

                val pollRes = client.newCall(pollReq).execute()
                if (pollRes.isSuccessful) {
                    val pollData = JSONObject(pollRes.body?.string() ?: "").optJSONObject("data")
                    val status = pollData?.optString("status")
                    val progress = pollData?.optInt("progress", 30) ?: 30
                    onProgress("Paso 3/4: Generando malla 3D de alta definición ($progress%)...", 0.50f + (progress * 0.004f))

                    if (status == "success") {
                        val output = pollData.optJSONObject("output")
                        glbDownloadUrl = output?.optString("pbr_model")?.ifBlank { null }
                            ?: output?.optString("model")?.ifBlank { null }
                        break
                    } else if (status == "failed" || status == "cancelled") {
                        return@withContext Tripo3DResult(
                            success = false,
                            localModelPath = null,
                            message = "Tripo3D: La generación falló en el servidor."
                        )
                    }
                }
            }

            if (glbDownloadUrl.isNullOrBlank()) {
                return@withContext Tripo3DResult(
                    success = false,
                    localModelPath = null,
                    message = "Tripo3D: Tiempo de espera agotado al generar el modelo."
                )
            }

            onProgress("Paso 4/4: Descargando modelo 3D (.GLB)...", 0.95f)
            val downloadRes = client.newCall(Request.Builder().url(glbDownloadUrl).build()).execute()
            if (!downloadRes.isSuccessful || downloadRes.body == null) {
                return@withContext Tripo3DResult(
                    success = false,
                    localModelPath = null,
                    message = "Error descargando el archivo 3D de Tripo3D."
                )
            }

            val savedPath = FileUtils.saveModelStreamLocally(
                context,
                downloadRes.body!!.byteStream(),
                "tripo_ai_${UUID.randomUUID()}.glb"
            )

            onProgress("¡Modelo 3D completado con éxito!", 1.0f)
            Tripo3DResult(
                success = true,
                localModelPath = savedPath,
                message = if (isMultiview) "Modelo 3D multivista (${uploadedTokens.size} vistas) generado con Tripo3D." else "Modelo 3D generado con Tripo3D AI."
            )

        } catch (e: Exception) {
            e.printStackTrace()
            Tripo3DResult(
                success = false,
                localModelPath = null,
                message = "Error de comunicación con Tripo3D: ${e.localizedMessage ?: e.message}"
            )
        }
    }

    private fun uploadFileToTripo(file: File, apiKey: String): String? {
        return try {
            val uploadUrl = "$BASE_URL/upload"
            val mediaType = if (file.name.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
            val fileBody = file.asRequestBody(mediaType.toMediaTypeOrNull())
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", file.name, fileBody)
                .build()

            val uploadReq = Request.Builder()
                .url(uploadUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .post(multipart)
                .build()

            val uploadRes = client.newCall(uploadReq).execute()
            if (uploadRes.isSuccessful) {
                val respJson = JSONObject(uploadRes.body?.string() ?: "")
                val data = respJson.optJSONObject("data")
                data?.optString("image_token")?.ifBlank { null }
                    ?: data?.optString("file_token")?.ifBlank { null }
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
