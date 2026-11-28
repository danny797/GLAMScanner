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
                    _artPieces.value = list
                    // Include categories from existing pieces if any are custom
                    val pieceCategories = list.map { it.category.trim() }.filter { it.isNotBlank() }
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

    private fun createSampleData(): List<ArtPiece> {
        return listOf(
            ArtPiece(
                title = "Miranda en La Carraca (Boceto)",
                author = "Arturo Michelena",
                dateOrPeriod = "1896",
                category = "Pintura",
                originSite = "Caracas, Venezuela",
                technique = "Óleo sobre lienzo",
                dimensions = "196 x 245 cm",
                institution = "Galería de Arte Nacional (Caracas)",
                description = "Retrato histórico del prócer venezolano Francisco de Miranda en su prisión en San Fernando, España.",
                license = LicenseType.PUBLIC_DOMAIN,
                type = ArtPieceType.TWO_DIMENSIONAL,
                wikidataId = "Q3329486",
                localImagePath = null
            ),
            ArtPiece(
                title = "Busto Arqueológico Precolombino",
                author = "Cultura Timoto-Cuica (Mérida)",
                dateOrPeriod = "Siglo XV (Época Precolombina)",
                category = "Cerámica / Arqueología",
                originSite = "Cordillera de Mérida, Venezuela",
                technique = "Cerámica y terracota policromada",
                dimensions = "32 x 20 x 18 cm",
                institution = "Museo Arqueológico Gonzalo Rincón Gutiérrez",
                description = "Pieza funeraria antropomorfa representativa de los pueblos andinos originarios de Venezuela.",
                license = LicenseType.PUBLIC_DOMAIN,
                type = ArtPieceType.THREE_DIMENSIONAL,
                wikidataId = "Q1123589",
                remoteModelUrl = "https://modelviewer.dev/shared-assets/models/NeilArmstrong.glb"
            )
        )
    }
}
