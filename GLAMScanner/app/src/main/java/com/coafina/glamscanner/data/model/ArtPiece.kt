package com.coafina.glamscanner.data.model

import com.google.gson.annotations.SerializedName
import java.util.UUID

enum class ArtPieceType(val label: String) {
    TWO_DIMENSIONAL("2D (Plano)"),
    THREE_DIMENSIONAL("3D (Volumen)")
}

enum class LicenseType(
    val code: String,
    val title: String,
    val shortDescription: String,
    val commonsTag: String
) {
    PUBLIC_DOMAIN(
        code = "PD-Old-70",
        title = "Dominio Público",
        shortDescription = "El autor falleció hace más de 70 años.",
        commonsTag = "{{PD-old-70}}"
    ),
    CC0(
        code = "CC0-1.0",
        title = "CC0 (Dedicación Pública)",
        shortDescription = "Cualquiera puede usarla libremente sin restricciones.",
        commonsTag = "{{CC-zero}}"
    ),
    CC_BY(
        code = "CC-BY-4.0",
        title = "CC BY 4.0 (Atribución)",
        shortDescription = "Permite reutilizar dando crédito al autor/museo.",
        commonsTag = "{{Cc-by-4.0}}"
    ),
    CC_BY_SA(
        code = "CC-BY-SA-4.0",
        title = "CC BY-SA 4.0 (Compartir Igual)",
        shortDescription = "Licencia estándar de Wikipedia y Wikimedia Commons.",
        commonsTag = "{{Cc-by-sa-4.0}}"
    )
}

data class ArtPiece(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val author: String = "",
    @SerializedName("dateOrPeriod", alternate = ["year"])
    val dateOrPeriod: String = "",
    val category: String = "",
    val originSite: String = "",
    val technique: String = "",
    val dimensions: String = "",
    val institution: String = "",
    val description: String = "",
    val license: LicenseType = LicenseType.PUBLIC_DOMAIN,
    val type: ArtPieceType = ArtPieceType.TWO_DIMENSIONAL,
    val localImagePath: String? = null,
    val localModelPath: String? = null,
    val remoteModelUrl: String? = null,
    val multiViewImages: List<String> = emptyList(),
    val wikidataId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isSyncedWithWikimedia: Boolean = false,
    val isDownloaded: Boolean = false,
    val externalUrl: String? = null
) {
    /**
     * Identifica si la obra proviene de un acervo externo descargado (The Met / Wikimedia)
     * o si fue fotografiada / digitalizada localmente por el museo o usuario.
     * Si una obra local se sube a Wikimedia, su isDownloaded sigue siendo falso.
     */
    val isExternalCollection: Boolean
        get() = isDownloaded || id.startsWith("themet_") || id.startsWith("wiki_")

    val allImages: List<String>
        get() = if (multiViewImages.isNotEmpty()) {
            multiViewImages
        } else if (!localImagePath.isNullOrBlank()) {
            listOf(localImagePath)
        } else {
            emptyList()
        }
}
