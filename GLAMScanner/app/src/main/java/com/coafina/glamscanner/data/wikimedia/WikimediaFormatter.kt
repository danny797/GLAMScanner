package com.coafina.glamscanner.data.wikimedia

import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType

object WikimediaFormatter {

    /**
     * Generates standard Wikimedia Commons {{Artwork}} wikitext.
     * Ready to be pasted into Wikimedia Commons upload or API.
     */
    fun generateCommonsWikitext(artPiece: ArtPiece): String {
        val wikidataLine = if (!artPiece.wikidataId.isNullOrBlank()) {
            "\n |wikidata            = ${artPiece.wikidataId.trim()}"
        } else ""

        val placeOfCreationLine = if (artPiece.originSite.isNotBlank()) {
            "\n |place of creation   = {{es|${artPiece.originSite.trim()}}}"
        } else ""

        val categoriesList = mutableListOf<String>()

        // Type & category specific tags
        when (artPiece.category.trim().lowercase()) {
            "pintura" -> categoriesList.add("[[Category:Paintings in Venezuela]]")
            "escultura" -> categoriesList.add("[[Category:Sculptures in Venezuela]]")
            "vitral" -> categoriesList.add("[[Category:Stained glass in Venezuela]]")
            "dibujo / grabado", "dibujo", "grabado" -> categoriesList.add("[[Category:Drawings in Venezuela]]")
            "fotografía histórica", "fotografía" -> categoriesList.add("[[Category:Photographs in Venezuela]]")
            "cerámica / arqueología", "cerámica", "arqueología" -> categoriesList.add("[[Category:Archaeological objects in Venezuela]]")
            "textil / indumentaria", "textil" -> categoriesList.add("[[Category:Textiles in Venezuela]]")
            "orfebrería / metalistería", "orfebrería" -> categoriesList.add("[[Category:Metalwork in Venezuela]]")
            "talla en madera / mobiliario", "madera" -> categoriesList.add("[[Category:Woodcarving in Venezuela]]")
            "arte sacro" -> categoriesList.add("[[Category:Religious art in Venezuela]]")
            else -> {
                if (artPiece.category.isNotBlank()) {
                    categoriesList.add("[[Category:${artPiece.category} in Venezuela]]")
                } else if (artPiece.type == ArtPieceType.THREE_DIMENSIONAL) {
                    categoriesList.add("[[Category:Sculptures in Venezuela]]")
                } else {
                    categoriesList.add("[[Category:Paintings in Venezuela]]")
                }
            }
        }

        if (artPiece.type == ArtPieceType.THREE_DIMENSIONAL) {
            categoriesList.add("[[Category:3D models of cultural heritage]]")
        }

        if (artPiece.originSite.isNotBlank()) {
            categoriesList.add("[[Category:Culture of ${artPiece.originSite.trim()}]]")
        }

        categoriesList.add("[[Category:GLAM/Venezuela]]")
        categoriesList.add("[[Category:CoAfina 2026]]")

        val categoriesString = categoriesList.distinct().joinToString("\n")

        return """
== {{int:filedesc}} ==
{{Artwork
 |artist              = ${artPiece.author.ifBlank { "{{anonymous}}" }}
 |title               = {{es|${artPiece.title.ifBlank { "Sin título" }}}}
 |description         = {{es|${artPiece.description.ifBlank { artPiece.title }}}}
 |date                = ${artPiece.dateOrPeriod.ifBlank { "{{other date|unknown}}" }}$placeOfCreationLine
 |medium              = ${artPiece.technique.ifBlank { "N/A" }}
 |dimensions          = ${artPiece.dimensions.ifBlank { "N/A" }}
 |institution         = {{es|${artPiece.institution.ifBlank { "Colección Particular / Museo" }}}}
 |source              = {{own}} - Digitalizado con GLAMScanner (Reto GLAM CoAfina 2026 / CLISI)
 |permission          = ${artPiece.license.commonsTag}$wikidataLine
}}

== {{int:license-header}} ==
${artPiece.license.commonsTag}

$categoriesString
        """.trimIndent()
    }

    /**
     * Exports a catalog list to standard CSV format.
     */
    fun exportToCsv(pieces: List<ArtPiece>): String {
        val header = "ID,Título,Autor,Fecha_Epoca,Categoría,Sitio_Origen,Técnica,Dimensiones,Institución,Tipo,Licencia,WikidataID\n"
        val rows = pieces.joinToString("\n") { p ->
            "\"${p.id}\",\"${p.title.replace("\"", "\"\"")}\",\"${p.author.replace("\"", "\"\"")}\",\"${p.dateOrPeriod.replace("\"", "\"\"")}\",\"${p.category}\",\"${p.originSite.replace("\"", "\"\"")}\",\"${p.technique}\",\"${p.dimensions}\",\"${p.institution}\",\"${p.type.name}\",\"${p.license.code}\",\"${p.wikidataId ?: ""}\""
        }
        return header + rows
    }
}
