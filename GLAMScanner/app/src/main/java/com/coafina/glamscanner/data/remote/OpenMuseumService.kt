package com.coafina.glamscanner.data.remote

import android.content.Context
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.model.LicenseType
import com.coafina.glamscanner.utils.FileUtils
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class MuseumProvider(val displayName: String, val badge: String) {
    THE_MET("The Met (Open Access)", "🏛️ Museo Metropolitano de Arte"),
    WIKIMEDIA("Wikimedia Commons", "🌐 Acervo Global Libre")
}

data class MuseumClassification(
    val category: String,
    val isThreeDimensional: Boolean,
    val technique: String
)

data class OpenMuseumArtwork(
    val id: String,
    val title: String,
    val artist: String,
    val dateOrPeriod: String,
    val category: String,
    val originSite: String,
    val technique: String,
    val dimensions: String,
    val institution: String,
    val description: String,
    val imageUrl: String,
    val thumbnailUrl: String,
    val additionalImageUrls: List<String> = emptyList(),
    val provider: MuseumProvider,
    val license: LicenseType = LicenseType.PUBLIC_DOMAIN,
    val isThreeDimensional: Boolean = false,
    val externalUrl: String? = null
)

object OpenMuseumService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val metSemaphore = Semaphore(3)
    private val metDetailsCache = ConcurrentHashMap<Int, OpenMuseumArtwork>()

    /**
     * Búsqueda en repositorios abiertos (The Met o Wikimedia Commons).
     */
    suspend fun searchArtworks(
        query: String,
        provider: MuseumProvider,
        limit: Int = 14
    ): List<OpenMuseumArtwork> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().ifBlank { "sculpture art" }
        when (provider) {
            MuseumProvider.THE_MET -> searchTheMet(cleanQuery, limit)
            MuseumProvider.WIKIMEDIA -> searchWikimediaCommons(cleanQuery, limit)
        }
    }

    /**
     * The Metropolitan Museum of Art Open Access API v1.1.
     */
    private suspend fun searchTheMet(query: String, limit: Int): List<OpenMuseumArtwork> = withContext(Dispatchers.IO) {
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val searchUrl = "https://collectionapi.metmuseum.org/public/collection/v1.1/search?hasImages=true&q=$encodedQuery"
            val req = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile; GLAMScanner) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0 Mobile Safari/537.36")
                .header("Accept", "application/json")
                .build()

            val response = client.newCall(req).execute()
            if (!response.isSuccessful) return@withContext emptyList()

            val body = response.body?.string() ?: return@withContext emptyList()
            val json = gson.fromJson(body, JsonObject::class.java)

            val objectIdsArray = json.getAsJsonArray("objectIDs") ?: return@withContext emptyList()
            val totalIds = objectIdsArray.size()
            if (totalIds == 0) return@withContext emptyList()

            val targetIds = mutableListOf<Int>()
            // Muestrear hasta 16 candidatos para no saturar el rate-limit / WAF de The Met
            for (i in 0 until minOf(totalIds, 16)) {
                targetIds.add(objectIdsArray[i].asInt)
            }

            // Descargar detalles con concurrencia controlada (Semaphore 3) y caché en memoria
            val deferredList = targetIds.map { objId ->
                async {
                    metDetailsCache[objId] ?: metSemaphore.withPermit {
                        metDetailsCache[objId] ?: fetchMetObjectDetails(objId)?.also {
                            metDetailsCache[objId] = it
                        }
                    }
                }
            }

            deferredList.awaitAll().filterNotNull().take(limit)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun fetchMetObjectDetails(objectId: Int): OpenMuseumArtwork? {
        return try {
            val url = "https://collectionapi.metmuseum.org/public/collection/v1/objects/$objectId"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile; GLAMScanner) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0 Mobile Safari/537.36")
                .header("Accept", "application/json")
                .build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return null

            val body = resp.body?.string() ?: return null
            val obj = gson.fromJson(body, JsonObject::class.java)

            val primaryImage = obj.get("primaryImage")?.asString ?: ""
            val primaryImageSmall = obj.get("primaryImageSmall")?.asString ?: ""
            if (primaryImage.isBlank() && primaryImageSmall.isBlank()) return null

            val title = obj.get("title")?.asString?.trim()?.ifBlank { "Sin título" } ?: "Sin título"
            val artist = obj.get("artistDisplayName")?.asString?.trim()?.ifBlank {
                obj.get("culture")?.asString?.trim()?.ifBlank { "Cultura no especificada" } ?: "Autor no especificado"
            } ?: "Autor no especificado"

            val date = obj.get("objectDate")?.asString ?: obj.get("period")?.asString ?: ""
            val classification = obj.get("classification")?.asString?.trim().orEmpty()
            val department = obj.get("department")?.asString?.trim().orEmpty()
            val objectName = obj.get("objectName")?.asString?.trim().orEmpty()
            val culture = obj.get("culture")?.asString?.trim().orEmpty()
            val country = obj.get("country")?.asString?.trim().orEmpty()
            val originSite = listOf(culture, country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "The Met Collection" }

            val medium = obj.get("medium")?.asString?.trim().orEmpty()
            val dimensions = obj.get("dimensions")?.asString?.trim().orEmpty()
            val repositoryName = obj.get("repository")?.asString ?: "The Metropolitan Museum of Art"

            val classificationResult = classifyMuseumArtwork(
                title = title,
                objectName = objectName,
                classification = classification,
                department = department,
                medium = medium,
                dimensions = dimensions
            )

            val additionalList = mutableListOf<String>()
            obj.getAsJsonArray("additionalImages")?.forEach {
                val img = it.asString
                if (img.isNotBlank()) additionalList.add(img)
            }

            OpenMuseumArtwork(
                id = "themet_$objectId",
                title = title,
                artist = artist,
                dateOrPeriod = date,
                category = classificationResult.category,
                originSite = originSite,
                technique = classificationResult.technique,
                dimensions = dimensions,
                institution = repositoryName,
                description = "Obra de acceso abierto de The Metropolitan Museum of Art (The Met). ID de colección: $objectId.",
                imageUrl = if (primaryImage.isNotBlank()) primaryImage else primaryImageSmall,
                thumbnailUrl = if (primaryImageSmall.isNotBlank()) primaryImageSmall else primaryImage,
                additionalImageUrls = additionalList,
                provider = MuseumProvider.THE_MET,
                license = LicenseType.PUBLIC_DOMAIN,
                isThreeDimensional = classificationResult.isThreeDimensional,
                externalUrl = obj.get("objectURL")?.asString
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Wikimedia Commons Search API.
     */
    private suspend fun searchWikimediaCommons(query: String, limit: Int): List<OpenMuseumArtwork> = withContext(Dispatchers.IO) {
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val url = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search&gsrnamespace=6&gsrsearch=$encodedQuery&prop=imageinfo&iiprop=url%7Csize%7Cextmetadata&iiurlwidth=1280&gsrlimit=$limit"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "GLAMScanner/1.0 (https://coafina.org; contact@coafina.org)")
                .build()

            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext emptyList()

            val body = resp.body?.string() ?: return@withContext emptyList()
            val root = gson.fromJson(body, JsonObject::class.java)
            val queryObj = root.getAsJsonObject("query") ?: return@withContext emptyList()
            val pagesObj = queryObj.getAsJsonObject("pages") ?: return@withContext emptyList()

            val list = mutableListOf<OpenMuseumArtwork>()
            for (key in pagesObj.keySet()) {
                val page = pagesObj.getAsJsonObject(key)
                val rawTitle = page.get("title")?.asString?.removePrefix("File:")?.replace("_", " ") ?: "Obra Wikimedia"
                val imageInfoArray = page.getAsJsonArray("imageinfo") ?: continue
                if (imageInfoArray.size() == 0) continue

                val info = imageInfoArray[0].asJsonObject
                val imgUrl = info.get("url")?.asString ?: continue
                val thumbUrl = info.get("thumburl")?.asString ?: imgUrl

                // Validar extensión del archivo eliminando query params (?utm_source=...)
                val cleanUrl = imgUrl.substringBefore("?")
                val isImage = cleanUrl.endsWith(".jpg", ignoreCase = true) ||
                        cleanUrl.endsWith(".jpeg", ignoreCase = true) ||
                        cleanUrl.endsWith(".png", ignoreCase = true) ||
                        cleanUrl.endsWith(".webp", ignoreCase = true) ||
                        cleanUrl.endsWith(".tif", ignoreCase = true) ||
                        cleanUrl.endsWith(".tiff", ignoreCase = true)
                if (!isImage) {
                    continue
                }

                val ext = info.getAsJsonObject("extmetadata")
                val artist = ext?.getAsJsonObject("Artist")?.get("value")?.asString
                    ?.replace(Regex("<.*?>"), "")?.trim()?.ifBlank { "Autor en Wikimedia" } ?: "Autor en Wikimedia"
                val date = ext?.getAsJsonObject("DateTimeOriginal")?.get("value")?.asString ?: ""
                val licenseShort = ext?.getAsJsonObject("LicenseShortName")?.get("value")?.asString ?: "CC"
                val rawDescription = ext?.getAsJsonObject("ImageDescription")?.get("value")?.asString
                    ?.replace(Regex("<.*?>"), "")?.trim() ?: ""
                val description = rawDescription.take(180).ifBlank { "Acervo de datos abiertos en Wikimedia Commons." }

                val categoriesStr = ext?.getAsJsonObject("Categories")?.get("value")?.asString ?: ""
                val objectNameStr = ext?.getAsJsonObject("ObjectName")?.get("value")?.asString
                    ?.replace(Regex("<.*?>"), "")?.trim() ?: ""
                val mediumStr = ext?.getAsJsonObject("Medium")?.get("value")?.asString
                    ?.replace(Regex("<.*?>"), "")?.trim() ?: ""
                val dimensionsStr = ext?.getAsJsonObject("Dimensions")?.get("value")?.asString
                    ?.replace(Regex("<.*?>"), "")?.trim() ?: ""

                val classificationResult = classifyMuseumArtwork(
                    title = rawTitle,
                    objectName = objectNameStr,
                    medium = mediumStr,
                    categoriesStr = categoriesStr,
                    description = rawDescription,
                    dimensions = dimensionsStr
                )

                val licenseType = when {
                    licenseShort.contains("PD", ignoreCase = true) || licenseShort.contains("Public", ignoreCase = true) -> LicenseType.PUBLIC_DOMAIN
                    licenseShort.contains("zero", ignoreCase = true) || licenseShort.contains("CC0", ignoreCase = true) -> LicenseType.CC0
                    licenseShort.contains("by-sa", ignoreCase = true) -> LicenseType.CC_BY_SA
                    else -> LicenseType.CC_BY
                }

                list.add(
                    OpenMuseumArtwork(
                        id = "wiki_$key",
                        title = rawTitle.take(60),
                        artist = artist.take(45),
                        dateOrPeriod = date.take(25),
                        category = classificationResult.category,
                        originSite = "Wikimedia Commons",
                        technique = classificationResult.technique,
                        dimensions = dimensionsStr,
                        institution = "Wikimedia Commons / Dominio Público",
                        description = description,
                        imageUrl = thumbUrl,
                        thumbnailUrl = thumbUrl,
                        provider = MuseumProvider.WIKIMEDIA,
                        license = licenseType,
                        isThreeDimensional = classificationResult.isThreeDimensional,
                        externalUrl = "https://commons.wikimedia.org/wiki/File:${URLEncoder.encode(rawTitle.replace(" ", "_"), "UTF-8")}"
                    )
                )
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Descarga la obra a la memoria interna y crea una instancia de ArtPiece para el catálogo local.
     */
    suspend fun downloadArtworkToCatalog(context: Context, artwork: OpenMuseumArtwork): ArtPiece = withContext(Dispatchers.IO) {
        val scansDir = File(context.filesDir, "scans").apply { mkdirs() }
        val cleanUrl = artwork.imageUrl.substringBefore("?")
        val ext = if (cleanUrl.endsWith(".png", ignoreCase = true)) "png" else "jpg"
        val targetFile = File(scansDir, "museum_${UUID.randomUUID()}.$ext")

        // Descargar imagen principal
        val req = Request.Builder()
            .url(artwork.imageUrl)
            .header("User-Agent", "GLAMScanner/1.0 (https://coafina.org; contact@coafina.org)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) {
                resp.body?.byteStream()?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }

        // Si tiene imágenes adicionales (vistas 360), descargarlas también
        val savedMultiView = mutableListOf<String>()
        if (targetFile.exists()) {
            savedMultiView.add(targetFile.absolutePath)
        }

        for (addUrl in artwork.additionalImageUrls.take(7)) {
            val addFile = File(scansDir, "museum_view_${UUID.randomUUID()}.$ext")
            try {
                val addReq = Request.Builder()
                    .url(addUrl)
                    .header("User-Agent", "GLAMScanner/1.0 (https://coafina.org; contact@coafina.org)")
                    .build()
                client.newCall(addReq).execute().use { addResp ->
                    if (addResp.isSuccessful) {
                        addResp.body?.byteStream()?.use { input ->
                            FileOutputStream(addFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                        if (addFile.exists()) {
                            savedMultiView.add(addFile.absolutePath)
                        }
                    }
                }
            } catch (e: Exception) {
                // ignorar vistas que fallen
            }
        }

        // Si es tridimensional y no tiene vistas adicionales, adjuntar modelo 3D de muestra
        val localModelPath = if (artwork.isThreeDimensional && savedMultiView.size <= 1) {
            FileUtils.copyAssetModelToInternal(context, "models/heritage_belvedere.glb")
        } else null

        ArtPiece(
            title = artwork.title,
            author = artwork.artist,
            dateOrPeriod = artwork.dateOrPeriod,
            category = artwork.category,
            originSite = artwork.originSite,
            technique = artwork.technique,
            dimensions = artwork.dimensions,
            institution = artwork.institution,
            description = artwork.description,
            license = artwork.license,
            type = if (artwork.isThreeDimensional || savedMultiView.size > 1) ArtPieceType.THREE_DIMENSIONAL else ArtPieceType.TWO_DIMENSIONAL,
            localImagePath = if (targetFile.exists()) targetFile.absolutePath else null,
            localModelPath = localModelPath,
            multiViewImages = savedMultiView,
            isDownloaded = true,
            externalUrl = artwork.externalUrl,
            isSyncedWithWikimedia = (artwork.provider == MuseumProvider.WIKIMEDIA)
        )
    }

    /**
     * Resuelve una obra a partir de un código QR escaneado en sala de museo.
     * Busca primero coincidencias en el catálogo local. Si no existe,
     * consulta la API de Wikimedia Commons o The Met para recuperar la ficha en vivo.
     */
    suspend fun resolveArtworkFromQr(rawQr: String, localPieces: List<ArtPiece>): ArtPiece? = withContext(Dispatchers.IO) {
        val clean = rawQr.trim()

        // 1. Coincidencia directa en el catálogo local
        localPieces.find { piece ->
            piece.id.equals(clean, ignoreCase = true) ||
            (!piece.externalUrl.isNullOrBlank() && clean.contains(piece.externalUrl.orEmpty(), ignoreCase = true)) ||
            (clean.contains("glamid=", ignoreCase = true) && clean.contains(piece.id, ignoreCase = true)) ||
            (clean.contains("id=", ignoreCase = true) && clean.contains(piece.id, ignoreCase = true)) ||
            (piece.title.isNotBlank() && clean.contains(piece.title.replace(" ", "_"), ignoreCase = true))
        }?.let { return@withContext it }

        // 2. Si es URL de The Met (ej. https://www.metmuseum.org/art/collection/search/436535)
        if (clean.contains("metmuseum.org", ignoreCase = true)) {
            val idMatch = Regex(".*/search/(\\d+)").find(clean)?.groupValues?.get(1)
                ?: Regex("(\\d{4,8})").find(clean)?.groupValues?.get(1)
            val objectId = idMatch?.toIntOrNull()
            if (objectId != null) {
                val artwork = fetchMetObjectDetails(objectId)
                if (artwork != null) {
                    return@withContext ArtPiece(
                        id = artwork.id,
                        title = artwork.title,
                        author = artwork.artist,
                        dateOrPeriod = artwork.dateOrPeriod,
                        category = artwork.category,
                        originSite = artwork.originSite,
                        technique = artwork.technique,
                        dimensions = artwork.dimensions,
                        institution = artwork.institution,
                        description = artwork.description,
                        license = artwork.license,
                        type = if (artwork.isThreeDimensional) ArtPieceType.THREE_DIMENSIONAL else ArtPieceType.TWO_DIMENSIONAL,
                        localImagePath = artwork.imageUrl,
                        isDownloaded = true,
                        externalUrl = artwork.externalUrl
                    )
                }
            }
        }

        // 3. Si es URL de Wikimedia Commons (ej. https://commons.wikimedia.org/wiki/File:...)
        if (clean.contains("commons.wikimedia.org", ignoreCase = true) || clean.contains("File:", ignoreCase = true)) {
            val fileTitle = clean.substringAfter("File:")
                .substringBefore("?")
                .substringBefore("#")
                .replace("_", " ")
                .let {
                    try {
                        java.net.URLDecoder.decode(it, "UTF-8")
                    } catch (e: Exception) {
                        it
                    }
                }
            if (fileTitle.isNotBlank()) {
                val results = searchWikimediaCommons(fileTitle, limit = 1)
                if (results.isNotEmpty()) {
                    val artwork = results[0]
                    return@withContext ArtPiece(
                        id = artwork.id,
                        title = artwork.title,
                        author = artwork.artist,
                        dateOrPeriod = artwork.dateOrPeriod,
                        category = artwork.category,
                        originSite = artwork.originSite,
                        technique = artwork.technique,
                        dimensions = artwork.dimensions,
                        institution = artwork.institution,
                        description = artwork.description,
                        license = artwork.license,
                        type = if (artwork.isThreeDimensional) ArtPieceType.THREE_DIMENSIONAL else ArtPieceType.TWO_DIMENSIONAL,
                        localImagePath = artwork.imageUrl,
                        isDownloaded = true,
                        externalUrl = artwork.externalUrl,
                        isSyncedWithWikimedia = true
                    )
                }
            }
        }

        null
    }

    /**
     * Clasificación heurística inteligente para piezas de museos y repositorios abiertos.
     * Mapea metadatos heterogéneos (títulos, nombres de objeto, clasificaciones, departamentos,
     * materiales y categorías) a las categorías estandarizadas de GLAMScanner.
     */
    fun classifyMuseumArtwork(
        title: String,
        objectName: String = "",
        classification: String = "",
        department: String = "",
        medium: String = "",
        categoriesStr: String = "",
        description: String = "",
        dimensions: String = ""
    ): MuseumClassification {
        val fullText = "$title $objectName $classification $department $medium $categoriesStr $description".lowercase()

        // 1. Detección de Cerámica / Arqueología / Alfarería
        val isCeramic = fullText.contains("ceramic") || fullText.contains("cerámica") ||
                fullText.contains("ceramica") || fullText.contains("pottery") ||
                fullText.contains("terracotta") || fullText.contains("terracota") ||
                fullText.contains("earthenware") || fullText.contains("stoneware") ||
                fullText.contains("porcelain") || fullText.contains("porcelana") ||
                fullText.contains("faience") || fullText.contains("loza") ||
                fullText.contains("clay") || fullText.contains("arcilla") ||
                fullText.contains("barro")

        val isVesselOrArchaeology = fullText.contains("vessel") || fullText.contains("vasija") ||
                fullText.contains("jar") || fullText.contains("jug") || fullText.contains("amphora") ||
                fullText.contains("ánfora") || fullText.contains("anfora") || fullText.contains("urn") ||
                fullText.contains("urna") || fullText.contains("bowl") || fullText.contains("cuenco") ||
                fullText.contains("crater") || fullText.contains("hydria") || fullText.contains("kylix") ||
                fullText.contains("lekythos") || fullText.contains("pre-columbian") ||
                fullText.contains("precolombino") || fullText.contains("arqueología") ||
                fullText.contains("arqueologia") || fullText.contains("archaeological") ||
                fullText.contains("archeology") || fullText.contains("ancient near east") ||
                fullText.contains("ancient west asian") || fullText.contains("cuneiform")

        // 2. Detección de Escultura / Estatua / Relieve
        val isSculpture = fullText.contains("sculpture") || fullText.contains("escultura") ||
                fullText.contains("statue") || fullText.contains("estatua") ||
                fullText.contains("bust") || fullText.contains("busto") ||
                fullText.contains("figurine") || fullText.contains("figurilla") ||
                fullText.contains("statuette") || fullText.contains("estatuilla") ||
                fullText.contains("relief") || fullText.contains("relieve") ||
                fullText.contains("bas-relief") || fullText.contains("high-relief") ||
                fullText.contains("carving") || fullText.contains("tallado") ||
                fullText.contains("marble") || fullText.contains("mármol") ||
                fullText.contains("alabaster") || fullText.contains("limestone")

        // 7. Detección de Fotografía Histórica
        val isPhotography = fullText.contains("photograph") || fullText.contains("photography") ||
                fullText.contains("fotografía") || fullText.contains("fotografia") ||
                fullText.contains("photo") || fullText.contains("daguerreotype") ||
                fullText.contains("daguerrotipo") || fullText.contains("albumen") ||
                fullText.contains("gelatin silver") || fullText.contains("cyanotype") ||
                fullText.contains("calotype") || fullText.contains("negative")

        // 3. Detección de Orfebrería / Metalistería (excluyendo menciones de sales de plata en fotos o tintas)
        val isMetalwork = !isPhotography && (fullText.contains("metalwork") || fullText.contains("metalistería") ||
                fullText.contains("orfebrería") || fullText.contains("jewelry") ||
                fullText.contains("joyería") || fullText.contains("gold") ||
                fullText.contains("oro") || (fullText.contains("silver") && !fullText.contains("print")) ||
                (fullText.contains("plata") && !fullText.contains("gelatina")) || fullText.contains("bronze") ||
                fullText.contains("bronce") || fullText.contains("copper") ||
                fullText.contains("cobre") || fullText.contains("brass") ||
                fullText.contains("armor") || fullText.contains("armadura") ||
                fullText.contains("sword") || fullText.contains("espada") ||
                fullText.contains("dagger") || fullText.contains("coin") ||
                fullText.contains("moneda") || fullText.contains("chalice") ||
                fullText.contains("cáliz"))

        // 4. Detección de Textil / Indumentaria
        val isTextile = fullText.contains("textile") || fullText.contains("textil") ||
                fullText.contains("tapestry") || fullText.contains("tapiz") ||
                fullText.contains("embroidery") || fullText.contains("bordado") ||
                fullText.contains("silk") || fullText.contains("seda") ||
                fullText.contains("wool") || fullText.contains("lana") ||
                fullText.contains("cotton") || fullText.contains("costume") ||
                fullText.contains("indumentaria") || fullText.contains("carpet") ||
                fullText.contains("rug") || fullText.contains("alfombra")

        // 5. Detección de Vitral / Vidrio
        val isStainedGlass = fullText.contains("stained glass") || fullText.contains("vitral") ||
                fullText.contains("vitrales") || fullText.contains("glass window")

        val isGlassware = !isStainedGlass && (fullText.contains("glass") || fullText.contains("vidrio") ||
                fullText.contains("cristalería"))

        // 6. Detección de Dibujo / Grabado
        val isDrawingOrPrint = fullText.contains("drawing") || fullText.contains("dibujo") ||
                fullText.contains("print") || fullText.contains("grabado") ||
                fullText.contains("etching") || fullText.contains("aguafuerte") ||
                fullText.contains("engraving") || fullText.contains("lithograph") ||
                fullText.contains("litografía") || fullText.contains("woodcut") ||
                fullText.contains("xilografía") || fullText.contains("sketch") ||
                fullText.contains("boceto") || fullText.contains("ink on paper") ||
                fullText.contains("tinta sobre papel") || fullText.contains("charcoal") ||
                fullText.contains("carboncillo") || fullText.contains("watercolor") ||
                fullText.contains("acuarela") || fullText.contains("gouache")

        // 8. Detección de Documento Histórico
        val isHistoricalDocument = fullText.contains("manuscript") || fullText.contains("manuscrito") ||
                fullText.contains("codex") || fullText.contains("códice") ||
                fullText.contains("document") || fullText.contains("letter") ||
                fullText.contains("carta") || fullText.contains("map") ||
                fullText.contains("mapa") || fullText.contains("parchment") ||
                fullText.contains("pergamino") || fullText.contains("papyrus")

        // 9. Detección de Pintura
        val isPainting = fullText.contains("painting") || fullText.contains("paintings") ||
                fullText.contains("pintura") || fullText.contains("oil on canvas") ||
                fullText.contains("óleo sobre lienzo") || fullText.contains("oil on panel") ||
                fullText.contains("oil on wood") || fullText.contains("tempera") ||
                fullText.contains("témpera") || fullText.contains("fresco") ||
                fullText.contains("acrylic") || fullText.contains("acrílico")

        // 10. Detección de Talla en Madera / Mobiliario
        val isWoodwork = fullText.contains("wood carving") || fullText.contains("talla en madera") ||
                fullText.contains("furniture") || fullText.contains("mobiliario") ||
                fullText.contains("wooden") || fullText.contains("ebanistería")

        // Dimensiones tridimensionales (H x W x D o profundidad indicada)
        val has3DDimensions = dimensions.contains(" x ") && dimensions.count { it == 'x' } >= 2 ||
                dimensions.contains("depth", ignoreCase = true) ||
                dimensions.contains("diam.", ignoreCase = true)

        // Asignación de Categoría con jerarquía de especificidad
        val category = when {
            // Vasijas, urnas, alfarería, cuencos, recipientes y piezas arqueológicas
            isVesselOrArchaeology -> "Cerámica / Arqueología"
            // Esculturas y estatuas: si son cerámicas/arcilla pequeñas o arqueológicas, Cerámica / Arqueología; si no, Escultura
            isSculpture -> if (isCeramic && !fullText.contains("statue") && !fullText.contains("monument")) {
                "Cerámica / Arqueología"
            } else {
                "Escultura"
            }
            // Cerámica general (piezas de arcilla, terracota, porcelana, loza)
            isCeramic -> "Cerámica / Arqueología"
            // Orfebrería y metalistería
            isMetalwork -> "Orfebrería / Metalistería"
            // Talla en madera y mobiliario
            isWoodwork -> "Talla en Madera / Mobiliario"
            // Vitrales
            isStainedGlass -> "Vitral"
            // Vidrio tridimensional
            isGlassware -> "Cerámica / Arqueología"
            // Textil e indumentaria
            isTextile -> "Textil / Indumentaria"
            // Fotografía histórica
            isPhotography -> "Fotografía Histórica"
            // Dibujos y grabados
            isDrawingOrPrint -> "Dibujo / Grabado"
            // Documentos
            isHistoricalDocument -> "Documento Histórico"
            // Pinturas
            isPainting -> "Pintura"
            // Fallback según tridimensionalidad
            has3DDimensions -> "Escultura"
            else -> "Pintura"
        }

        val is2DMedia = isPainting || isDrawingOrPrint || isPhotography || isHistoricalDocument || isStainedGlass
        val is3D = if (is2DMedia && !isSculpture && !isCeramic && !isVesselOrArchaeology) {
            false
        } else {
            isCeramic || isVesselOrArchaeology || isSculpture ||
                    isMetalwork || isWoodwork || isGlassware || has3DDimensions
        }

        val formattedTech = formatTechnique(medium, category)

        return MuseumClassification(
            category = category,
            isThreeDimensional = is3D,
            technique = formattedTech
        )
    }

    /**
     * Da formato y traduce técnicas artísticas comunes a un español museográfico claro.
     */
    fun formatTechnique(rawMedium: String, defaultCategory: String): String {
        val clean = rawMedium.trim()
        if (clean.isBlank()) {
            return when (defaultCategory) {
                "Escultura" -> "Escultura tridimensional"
                "Cerámica / Arqueología" -> "Cerámica / Terracota modelada"
                "Pintura" -> "Óleo sobre lienzo"
                "Dibujo / Grabado" -> "Grabado / Tinta sobre papel"
                "Fotografía Histórica" -> "Fotografía patrimonial"
                "Orfebrería / Metalistería" -> "Orfebrería / Fundición metálica"
                "Textil / Indumentaria" -> "Tejido textil tradicional"
                else -> "Digitalización de patrimonio abierto"
            }
        }
        val lower = clean.lowercase()
        return when {
            lower == "ceramic" -> "Cerámica"
            lower == "terracotta" -> "Terracota"
            lower == "bronze" -> "Bronce"
            lower == "marble" -> "Mármol"
            lower == "clay" -> "Arcilla / Barro cocido"
            lower == "earthenware" -> "Loza / Cerámica"
            lower == "porcelain" -> "Porcelana"
            lower == "oil on canvas" -> "Óleo sobre lienzo"
            lower == "oil on wood" || lower == "oil on panel" -> "Óleo sobre tabla"
            lower.contains("watercolor") -> "Acuarela"
            lower.contains("etching") -> "Grabado al aguafuerte"
            lower.contains("lithograph") -> "Litografía"
            lower.contains("woodcut") -> "Xilografía"
            lower.contains("tempera") -> "Témpera"
            lower.contains("fresco") -> "Fresco"
            lower.contains("gold") -> "Oro cincelado / Orfebrería"
            lower.contains("silver") -> "Plata cincelada"
            else -> clean
        }
    }
}
