package com.coafina.glamscanner.data.repository

import android.content.Context
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.model.LicenseType
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class ArtRepository(private val context: Context) {

    private val gson = Gson()
    private val catalogFile: File
        get() = File(context.filesDir, "glam_catalog.json")

    private val categoriesFile: File
        get() = File(context.filesDir, "glam_categories.json")

    private val defaultCategories = listOf(
        "Pintura",
        "Escultura",
        "Vitral",
        "Dibujo / Grabado",
        "Fotografía Histórica",
        "Cerámica / Arqueología",
        "Textil / Indumentaria",
        "Orfebrería / Metalistería",
        "Documento Histórico",
        "Talla en Madera / Mobiliario",
        "Arte Sacro",
        "Muralismo / Mosaico"
    )

    private val _artPieces = MutableStateFlow<List<ArtPiece>>(emptyList())
    val artPieces: StateFlow<List<ArtPiece>> = _artPieces.asStateFlow()

    private val _categories = MutableStateFlow<List<String>>(defaultCategories)
    val categories: StateFlow<List<String>> = _categories.asStateFlow()

    init {
        loadCategories()
        loadCatalog()
    }

    private fun loadCategories() {
        try {
            val list = if (categoriesFile.exists()) {
                val json = categoriesFile.readText()
                val type = object : TypeToken<List<String>>() {}.type
                val saved: List<String> = gson.fromJson(json, type) ?: emptyList()
                (defaultCategories + saved).distinct()
            } else {
                defaultCategories
            }
            _categories.value = list
        } catch (e: Exception) {
            e.printStackTrace()
            _categories.value = defaultCategories
        }
    }

    private fun saveCategories(list: List<String>) {
        try {
            val customOnly = list.filterNot { defaultCategories.contains(it) }
            categoriesFile.writeText(gson.toJson(customOnly))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addCategory(categoryName: String) {
        val trimmed = categoryName.trim()
        if (trimmed.isNotBlank() && !_categories.value.any { it.equals(trimmed, ignoreCase = true) }) {
            val updated = _categories.value + trimmed
            _categories.value = updated
            saveCategories(updated)
        }
    }

    private fun loadCatalog() {
        if (!catalogFile.exists()) {
            val sampleData = createSampleData()
            saveCatalog(sampleData)
            _artPieces.value = sampleData
        } else {
            try {
                val json = catalogFile.readText()
                val type = object : TypeToken<List<ArtPiece>>() {}.type
                val list: List<ArtPiece> = gson.fromJson(json, type) ?: emptyList()
                if (list.isEmpty()) {
                    val sampleData = createSampleData()
                    saveCatalog(sampleData)
                    _artPieces.value = sampleData
                } else {
                    val (path2d, paths360) = ensureSampleAssets()
                    var wasUpdated = false
                    val sanitized = list.map { piece ->
                        if (piece.title.contains("Miranda", ignoreCase = true) && (piece.localImagePath == null || !File(piece.localImagePath).exists())) {
                            wasUpdated = true
                            piece.copy(
                                localImagePath = path2d,
                                externalUrl = "https://commons.wikimedia.org/wiki/File:Miranda_en_la_Carraca,_Arturo_Michelena.jpg"
                            )
                        } else if (piece.remoteModelUrl?.contains("NeilArmstrong", ignoreCase = true) == true ||
                                   piece.title.contains("Busto Arqueológico", ignoreCase = true) ||
                                   piece.title.contains("Estatuilla", ignoreCase = true) ||
                                   piece.title.contains("Belvedere", ignoreCase = true) ||
                                   piece.title.contains("Victorioso", ignoreCase = true) ||
                                   piece.title.contains("Atleta", ignoreCase = true)) {
                            wasUpdated = true
                            piece.copy(
                                title = "Estatua del Atleta Victorioso",
                                author = "Atribuido a Lisipo",
                                dateOrPeriod = "ca. 300 – 100 a.C. (Época Helenística)",
                                category = "Escultura / Bronce",
                                originSite = "Mar Adriático (Fano) / Antigua Grecia",
                                technique = "Fotografía 360° Multivista (8 ángulos)",
                                dimensions = "151.5 cm (alto)",
                                institution = "Museo J. Paul Getty (Villa Getty)",
                                description = "Célebre bronce griego del período helenístico hallado en el mar Adriático en 1964. Representa a un joven atleta coronándose con la diadema del triunfo olímpico. Digitalizado en fotogrametría 360° en 8 ángulos ortogonales continuos.",
                                remoteModelUrl = null,
                                localModelPath = null,
                                localImagePath = paths360.firstOrNull(),
                                multiViewImages = paths360,
                                wikidataId = "Q1544426",
                                externalUrl = "https://commons.wikimedia.org/wiki/Category:Statue_of_a_Victorious_Youth_(Getty_Museum,_77.AB.30)",
                                isSyncedWithWikimedia = true
                            )
                        } else if (!piece.localModelPath.isNullOrBlank() && 
                                   (piece.localModelPath.contains("heritage_model", ignoreCase = true) ||
                                    piece.localModelPath.contains("belvedere", ignoreCase = true))) {
                            wasUpdated = true
                            piece.copy(localModelPath = null)
                        } else {
                            piece
                        }
                    }

                    val hasSample3d = sanitized.any {
                        it.type == ArtPieceType.THREE_DIMENSIONAL ||
                        it.title.contains("Victorioso", ignoreCase = true)
                    }

                    val finalList = if (!hasSample3d) {
                        val sample3d = createSampleData().firstOrNull { it.type == ArtPieceType.THREE_DIMENSIONAL }
                        if (sample3d != null) {
                            wasUpdated = true
                            sanitized + sample3d
                        } else sanitized
                    } else sanitized

                    if (wasUpdated) {
                        saveCatalog(finalList)
                    }

                    _artPieces.value = finalList
                    // Include categories from existing pieces if any are custom
                    val pieceCategories = finalList.map { it.category.trim() }.filter { it.isNotBlank() }
                    val all = (_categories.value + pieceCategories).distinct()
                    if (all.size != _categories.value.size) {
                        _categories.value = all
                        saveCategories(all)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _artPieces.value = createSampleData()
            }
        }
    }

    private fun saveCatalog(list: List<ArtPiece>) {
        try {
            val json = gson.toJson(list)
            catalogFile.writeText(json)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addPiece(piece: ArtPiece) {
        val current = _artPieces.value.toMutableList()
        current.add(0, piece)
        _artPieces.value = current
        saveCatalog(current)

        if (piece.category.isNotBlank()) {
            addCategory(piece.category)
        }
    }

    fun updatePiece(updatedPiece: ArtPiece) {
        val current = _artPieces.value.map {
            if (it.id == updatedPiece.id) updatedPiece else it
        }
        _artPieces.value = current
        saveCatalog(current)

        if (updatedPiece.category.isNotBlank()) {
            addCategory(updatedPiece.category)
        }
    }

    fun deletePiece(id: String) {
        val current = _artPieces.value.filterNot { it.id == id }
        _artPieces.value = current
        saveCatalog(current)
    }

    fun getPieceById(id: String): ArtPiece? {
        return _artPieces.value.firstOrNull { it.id == id }
    }

    private fun ensureSampleAssets(): Pair<String?, List<String>> {
        val scansDir = File(context.filesDir, "scans").apply { mkdirs() }

        // 1. Muestra 2D: Miranda en La Carraca (Arturo Michelena, 1896)
        val sample2dFile = File(scansDir, "sample_miranda.jpg")
        if (!sample2dFile.exists() || sample2dFile.length() == 0L) {
            try {
                context.assets.open("sample_scans/sample_2d_miranda.jpg").use { input ->
                    sample2dFile.outputStream().use { output -> input.copyTo(output) }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 2. Muestra 3D Fotografía 360° Multivista: Estatua del Atleta Victorioso (8 ángulos)
        val paths360 = mutableListOf<String>()
        for (i in 0 until 8) {
            val assetName = "sample_scans/sample_360_youth_$i.jpg"
            val targetFile = File(scansDir, "sample_360_youth_$i.jpg")
            if (!targetFile.exists() || targetFile.length() == 0L) {
                try {
                    context.assets.open(assetName).use { input ->
                        targetFile.outputStream().use { output -> input.copyTo(output) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            if (targetFile.exists()) {
                paths360.add(targetFile.absolutePath)
            }
        }

        val path2d = if (sample2dFile.exists()) sample2dFile.absolutePath else null
        return Pair(path2d, paths360)
    }

    private fun createSampleData(): List<ArtPiece> {
        val (path2d, paths360) = ensureSampleAssets()

        return listOf(
            ArtPiece(
                title = "Miranda en La Carraca",
                author = "Arturo Michelena",
                dateOrPeriod = "1896",
                category = "Pintura",
                originSite = "Caracas, Venezuela",
                technique = "Óleo sobre lienzo",
                dimensions = "196 x 245 cm",
                institution = "Galería de Arte Nacional (Caracas)",
                description = "Obra cumbre de la plástica venezolana del siglo XIX. Representa al prócer Francisco de Miranda en su celda del penal de Las Cuatro Torres en La Carraca (Cádiz, España).",
                license = LicenseType.PUBLIC_DOMAIN,
                type = ArtPieceType.TWO_DIMENSIONAL,
                wikidataId = "Q6018086",
                localImagePath = path2d,
                externalUrl = "https://commons.wikimedia.org/wiki/File:Miranda_en_la_Carraca,_Arturo_Michelena.jpg",
                isSyncedWithWikimedia = true
            ),
            ArtPiece(
                title = "Estatua del Atleta Victorioso",
                author = "Atribuido a Lisipo",
                dateOrPeriod = "ca. 300 – 100 a.C. (Época Helenística)",
                category = "Escultura / Bronce",
                originSite = "Mar Adriático (Fano) / Antigua Grecia",
                technique = "Fotografía 360° Multivista (8 ángulos)",
                dimensions = "151.5 cm (alto)",
                institution = "Museo J. Paul Getty (Villa Getty)",
                description = "Célebre bronce griego del período helenístico hallado en el mar Adriático en 1964. Representa a un joven atleta coronándose con la diadema del triunfo olímpico. Digitalizado en fotogrametría 360° en 8 ángulos ortogonales continuos.",
                license = LicenseType.PUBLIC_DOMAIN,
                type = ArtPieceType.THREE_DIMENSIONAL,
                wikidataId = "Q1544426",
                localImagePath = paths360.firstOrNull(),
                multiViewImages = paths360,
                externalUrl = "https://commons.wikimedia.org/wiki/Category:Statue_of_a_Victorious_Youth_(Getty_Museum,_77.AB.30)",
                isSyncedWithWikimedia = true
            )
        )
    }
}
