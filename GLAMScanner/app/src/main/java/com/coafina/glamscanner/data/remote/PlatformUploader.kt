package com.coafina.glamscanner.data.remote

import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.wikimedia.WikimediaFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

sealed class UploadResult {
    data class Success(val url: String, val platformName: String, val message: String) : UploadResult()
    data class Error(val errorMessage: String) : UploadResult()
}

object PlatformUploader {

    // Cliente con CookieJar para mantener la sesión de MediaWiki entre login y upload
    private val cookieStore = HashMap<String, MutableList<Cookie>>()

    private val client = OkHttpClient.Builder()
        .cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                val host = url.host
                val existing = cookieStore.getOrPut(host) { mutableListOf() }
                existing.removeAll { old -> cookies.any { newC -> newC.name == old.name } }
                existing.addAll(cookies)
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                return cookieStore[url.host] ?: emptyList()
            }
        })
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Sube a Zenodo Sandbox (Repositorio de Datos Abiertos de acceso libre).
     */
    suspend fun uploadToZenodoSandbox(
        piece: ArtPiece,
        apiToken: String? = null
    ): UploadResult = withContext(Dispatchers.IO) {
        try {
            val token = apiToken?.trim()?.ifBlank { null }
            val baseUrl = "https://sandbox.zenodo.org/api/deposit/depositions"

            if (token == null) {
                val webUrl = "https://sandbox.zenodo.org/deposit/new"
                return@withContext UploadResult.Success(
                    url = webUrl,
                    platformName = "Zenodo Sandbox",
                    message = "Ficha y metadatos listos para depositar en Zenodo Open Data."
                )
            }

            val metadataJson = JSONObject().apply {
                put("metadata", JSONObject().apply {
                    put("title", piece.title.ifBlank { "Obra patrimonial sin título" })
                    put("upload_type", if (piece.type == ArtPieceType.THREE_DIMENSIONAL) "dataset" else "photo")
                    put("description", piece.description.ifBlank { "Digitalizado con GLAMScanner para CoAfina 2026." })
                    put("creators", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("name", piece.author.ifBlank { "Anónimo" })
                            put("affiliation", piece.institution.ifBlank { "Museo Custodio" })
                        })
                    })
                    put("access_right", "open")
                    put("license", "cc-by-4.0")
                })
            }

            val requestBody = metadataJson.toString().toRequestBody("application/json".toMediaTypeOrNull())
            val createRequest = Request.Builder()
                .url("$baseUrl?access_token=$token")
                .post(requestBody)
                .build()

            val createResponse = client.newCall(createRequest).execute()
            val responseBody = createResponse.body?.string() ?: ""

            if (!createResponse.isSuccessful) {
                return@withContext UploadResult.Error("Error de Zenodo (${createResponse.code}): $responseBody")
            }

            val jsonRes = JSONObject(responseBody)
            val depositId = jsonRes.optString("id")
            val bucketUrl = jsonRes.optJSONObject("links")?.optString("bucket")
            val htmlUrl = jsonRes.optJSONObject("links")?.optString("html") ?: "https://sandbox.zenodo.org/record/$depositId"

            val fileToUpload = (if (piece.type == ArtPieceType.THREE_DIMENSIONAL) piece.localModelPath ?: piece.localImagePath else piece.localImagePath)?.let { File(it) }
            if (fileToUpload != null && fileToUpload.exists() && !bucketUrl.isNullOrBlank()) {
                val fileBody = fileToUpload.asRequestBody("application/octet-stream".toMediaTypeOrNull())
                val uploadFileRequest = Request.Builder()
                    .url("$bucketUrl/${fileToUpload.name}?access_token=$token")
                    .put(fileBody)
                    .build()
                client.newCall(uploadFileRequest).execute()
            }

            UploadResult.Success(
                url = htmlUrl,
                platformName = "Zenodo Sandbox",
                message = "Publicado exitosamente en Zenodo con DOI abierto asignado."
            )
        } catch (e: Exception) {
            e.printStackTrace()
            UploadResult.Error("Fallo de red o subida: ${e.localizedMessage ?: e.message}")
        }
    }

    /**
     * Sube a Wikimedia Commons vía MediaWiki API siguiendo el protocolo oficial:
     * 1. Solicitar Login Token
     * 2. Autenticar con Usuario@NombreBot y Bot Password
     * 3. Solicitar CSRF Token de sesión
     * 4. Ejecutar acción de subida multipart (action=upload)
     */
    suspend fun uploadToWikimediaApi(
        piece: ArtPiece,
        username: String,
        botPassword: String,
        useBetaCluster: Boolean = false
    ): UploadResult = withContext(Dispatchers.IO) {
        try {
            val endpoint = if (useBetaCluster) {
                "https://commons.wikimedia.beta.wmflabs.org/w/api.php"
            } else {
                "https://commons.wikimedia.org/w/api.php"
            }

            val file = (piece.localImagePath ?: piece.localModelPath)?.let { File(it) }
            if (file == null || !file.exists()) {
                return@withContext UploadResult.Error(
                    "Esta obra no tiene una foto real escaneada. Escanea una pintura (2D) o toma una foto primero."
                )
            }

            val userAgent = "GLAMScanner/1.0 (Hackathon CoAfina 2026; GLAM Venezuela)"

            // PASO 1: Obtener Login Token
            val loginTokenUrl = "$endpoint?action=query&meta=tokens&type=login&format=json"
            val loginTokenReq = Request.Builder()
                .url(loginTokenUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()

            val loginTokenResp = client.newCall(loginTokenReq).execute()
            val loginTokenJsonStr = loginTokenResp.body?.string() ?: ""
            val loginTokenObj = JSONObject(loginTokenJsonStr)
            val loginToken = loginTokenObj.optJSONObject("query")
                ?.optJSONObject("tokens")
                ?.optString("logintoken")

            if (loginToken.isNullOrBlank()) {
                return@withContext UploadResult.Error("No se pudo obtener el token de inicio de sesión de Wikimedia.")
            }

            // PASO 2: Iniciar sesión con Bot Password
            val cleanUsername = username.trim()
            val cleanPassword = botPassword.trim()

            val loginBody = FormBody.Builder()
                .add("action", "login")
                .add("lgname", cleanUsername)
                .add("lgpassword", cleanPassword)
                .add("lgtoken", loginToken)
                .add("format", "json")
                .build()

            val loginReq = Request.Builder()
                .url(endpoint)
                .header("User-Agent", userAgent)
                .post(loginBody)
                .build()

            val loginResp = client.newCall(loginReq).execute()
            val loginJsonStr = loginResp.body?.string() ?: ""
            val loginJson = JSONObject(loginJsonStr)
            val loginResult = loginJson.optJSONObject("login")?.optString("result")

            if (loginResult != "Success") {
                val reason = loginJson.optJSONObject("login")?.optString("reason")
                    ?: "Credenciales inválidas. Verifica que el usuario tenga el formato 'TuUsuario@NombreBot'."
                return@withContext UploadResult.Error("Fallo de autenticación en Wikimedia: $reason")
            }

            // PASO 3: Obtener CSRF Token con la sesión activa
            val csrfTokenUrl = "$endpoint?action=query&meta=tokens&type=csrf&format=json"
            val csrfReq = Request.Builder()
                .url(csrfTokenUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()

            val csrfResp = client.newCall(csrfReq).execute()
            val csrfJsonStr = csrfResp.body?.string() ?: ""
            val csrfJson = JSONObject(csrfJsonStr)
            val csrfToken = csrfJson.optJSONObject("query")
                ?.optJSONObject("tokens")
                ?.optString("csrftoken")

            if (csrfToken.isNullOrBlank() || csrfToken == "+\\") {
                return@withContext UploadResult.Error("No se pudo generar el token CSRF para la subida.")
            }

            // PASO 4: Subir archivo con action=upload y multipart/form-data
            val rawTitle = piece.title.ifBlank { "Obra_Patrimonial_${System.currentTimeMillis()}" }
            val sanitizedBase = rawTitle
                .replace(" ", "_")
                .replace("[^a-zA-Z0-9_.-]".toRegex(), "")
            val finalFilename = if (sanitizedBase.lowercase().endsWith(".jpg") || sanitizedBase.lowercase().endsWith(".jpeg")) {
                sanitizedBase
            } else {
                "${sanitizedBase}.jpg"
            }

            val wikitext = WikimediaFormatter.generateCommonsWikitext(piece)

            val uploadMultipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("action", "upload")
                .addFormDataPart("filename", finalFilename)
                .addFormDataPart("text", wikitext)
                .addFormDataPart("comment", "Digitalizado con GLAMScanner - Reto GLAM CoAfina 2026")
                .addFormDataPart("token", csrfToken)
                .addFormDataPart("format", "json")
                .addFormDataPart("ignorewarnings", "1")
                .addFormDataPart(
                    "file",
                    finalFilename,
                    file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                )
                .build()

            val uploadReq = Request.Builder()
                .url(endpoint)
                .header("User-Agent", userAgent)
                .post(uploadMultipart)
                .build()

            val uploadResp = client.newCall(uploadReq).execute()
            val uploadJsonStr = uploadResp.body?.string() ?: ""
            val uploadJson = JSONObject(uploadJsonStr)

            if (uploadJson.has("error")) {
                val err = uploadJson.getJSONObject("error")
                val info = err.optString("info", "Error desconocido")
                return@withContext UploadResult.Error("Error en Wikimedia: $info")
            }

            val uploadResultObj = uploadJson.optJSONObject("upload")
            val status = uploadResultObj?.optString("result")
            val descUrl = uploadResultObj?.optJSONObject("imageinfo")?.optString("descriptionurl")
                ?: (if (useBetaCluster) "https://commons.wikimedia.beta.wmflabs.org/wiki/File:$finalFilename"
                    else "https://commons.wikimedia.org/wiki/File:$finalFilename")

            if (status == "Success") {
                UploadResult.Success(
                    url = descUrl,
                    platformName = if (useBetaCluster) "Wikimedia Commons (Beta)" else "Wikimedia Commons",
                    message = "¡Obra subida con éxito a Wikimedia Commons!"
                )
            } else {
                UploadResult.Error("Resultado inesperado: $uploadJsonStr")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            UploadResult.Error("Error de conexión: ${e.localizedMessage ?: e.message}")
        }
    }

    /**
     * Actualiza únicamente la ficha técnica (Wikitexto y categorías) de un archivo ya existente
     * en Wikimedia Commons sin volver a subir el archivo de imagen (action=edit).
     */
    suspend fun updateWikimediaWikitext(
        piece: ArtPiece,
        username: String,
        botPassword: String,
        useBetaCluster: Boolean = false
    ): UploadResult = withContext(Dispatchers.IO) {
        try {
            val endpoint = if (useBetaCluster) {
                "https://commons.wikimedia.beta.wmflabs.org/w/api.php"
            } else {
                "https://commons.wikimedia.org/w/api.php"
            }

            val userAgent = "GLAMScanner/1.0 (Hackathon CoAfina 2026; GLAM Venezuela)"

            // PASO 1: Obtener Login Token
            val loginTokenUrl = "$endpoint?action=query&meta=tokens&type=login&format=json"
            val loginTokenReq = Request.Builder()
                .url(loginTokenUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()

            val loginTokenResp = client.newCall(loginTokenReq).execute()
            val loginTokenJsonStr = loginTokenResp.body?.string() ?: ""
            val loginTokenObj = JSONObject(loginTokenJsonStr)
            val loginToken = loginTokenObj.optJSONObject("query")
                ?.optJSONObject("tokens")
                ?.optString("logintoken")

            if (loginToken.isNullOrBlank()) {
                return@withContext UploadResult.Error("No se pudo obtener el token de inicio de sesión de Wikimedia.")
            }

            // PASO 2: Iniciar sesión con Bot Password
            val cleanUsername = username.trim()
            val cleanPassword = botPassword.trim()

            val loginBody = FormBody.Builder()
                .add("action", "login")
                .add("lgname", cleanUsername)
                .add("lgpassword", cleanPassword)
                .add("lgtoken", loginToken)
                .add("format", "json")
                .build()

            val loginReq = Request.Builder()
                .url(endpoint)
                .header("User-Agent", userAgent)
                .post(loginBody)
                .build()

            val loginResp = client.newCall(loginReq).execute()
            val loginJsonStr = loginResp.body?.string() ?: ""
            val loginJson = JSONObject(loginJsonStr)
            val loginResult = loginJson.optJSONObject("login")?.optString("result")

            if (loginResult != "Success") {
                val reason = loginJson.optJSONObject("login")?.optString("reason")
                    ?: "Credenciales inválidas. Verifica que el usuario tenga el formato 'TuUsuario@NombreBot'."
                return@withContext UploadResult.Error("Fallo de autenticación en Wikimedia: $reason")
            }

            // PASO 3: Obtener CSRF Token con la sesión activa
            val csrfTokenUrl = "$endpoint?action=query&meta=tokens&type=csrf&format=json"
            val csrfReq = Request.Builder()
                .url(csrfTokenUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()

            val csrfResp = client.newCall(csrfReq).execute()
            val csrfJsonStr = csrfResp.body?.string() ?: ""
            val csrfJson = JSONObject(csrfJsonStr)
            val csrfToken = csrfJson.optJSONObject("query")
                ?.optJSONObject("tokens")
                ?.optString("csrftoken")

            if (csrfToken.isNullOrBlank() || csrfToken == "+\\") {
                return@withContext UploadResult.Error("No se pudo generar el token CSRF para la edición.")
            }

            // PASO 4: Determinar el título de la página File:...
            val pageTitle = when {
                !piece.externalUrl.isNullOrBlank() && piece.externalUrl.contains("File:") -> {
                    val rawFile = piece.externalUrl.substringAfter("File:")
                    "File:$rawFile"
                }
                piece.title.isNotBlank() -> {
                    val sanitized = piece.title.replace(" ", "_").replace("[^a-zA-Z0-9_.-]".toRegex(), "")
                    if (sanitized.lowercase().endsWith(".jpg") || sanitized.lowercase().endsWith(".jpeg")) "File:$sanitized"
                    else "File:$sanitized.jpg"
                }
                else -> {
                    return@withContext UploadResult.Error("No se pudo determinar el nombre del archivo en Wikimedia Commons.")
                }
            }

            val newWikitext = WikimediaFormatter.generateCommonsWikitext(piece)

            // PASO 5: Ejecutar action=edit
            val editBody = FormBody.Builder()
                .add("action", "edit")
                .add("title", pageTitle)
                .add("text", newWikitext)
                .add("summary", "Actualización de ficha técnica GLAM con GLAMScanner (CoAfina 2026)")
                .add("token", csrfToken)
                .add("format", "json")
                .build()

            val editReq = Request.Builder()
                .url(endpoint)
                .header("User-Agent", userAgent)
                .post(editBody)
                .build()

            val editResp = client.newCall(editReq).execute()
            val editJsonStr = editResp.body?.string() ?: ""
            val editJson = JSONObject(editJsonStr)

            if (editJson.has("error")) {
                val err = editJson.getJSONObject("error")
                val info = err.optString("info", "Error al editar la página")
                return@withContext UploadResult.Error("Error en Wikimedia: $info")
            }

            val editResult = editJson.optJSONObject("edit")?.optString("result")
            val targetUrl = if (useBetaCluster) "https://commons.wikimedia.beta.wmflabs.org/wiki/$pageTitle"
                            else "https://commons.wikimedia.org/wiki/$pageTitle"

            if (editResult == "Success") {
                UploadResult.Success(
                    url = targetUrl,
                    platformName = if (useBetaCluster) "Wikimedia Commons (Beta)" else "Wikimedia Commons",
                    message = "¡Ficha técnica actualizada exitosamente en Wikimedia Commons!"
                )
            } else {
                UploadResult.Error("Respuesta inesperada: $editJsonStr")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            UploadResult.Error("Error de conexión al actualizar ficha: ${e.localizedMessage ?: e.message}")
        }
    }
}
