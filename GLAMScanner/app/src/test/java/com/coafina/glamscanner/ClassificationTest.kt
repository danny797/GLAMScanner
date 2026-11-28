package com.coafina.glamscanner

import com.coafina.glamscanner.data.remote.OpenMuseumService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class ClassificationTest {

    @Test
    fun testCeramicBirdSculptureFromMet() {
        // Met object 325064: Bird sculpture, ceramic, Ancient West Asian Art
        val result = OpenMuseumService.classifyMuseumArtwork(
            title = "Bird sculpture",
            objectName = "Sculpture",
            classification = "",
            department = "Ancient West Asian Art",
            medium = "Ceramic",
            dimensions = "6.57 x 10.08 in. (16.69 x 25.6 cm)"
        )

        assertTrue("Debe ser clasificada como 3D", result.isThreeDimensional)
        assertEquals("Debe pertenecer a Cerámica / Arqueología", "Cerámica / Arqueología", result.category)
        assertEquals("Técnica debe formatearse a Cerámica", "Cerámica", result.technique)
    }

    @Test
    fun testWikimediaOlmecBirdVessel() {
        val result = OpenMuseumService.classifyMuseumArtwork(
            title = "Bird Vessel MET DP23080.jpg",
            objectName = "Bird Vessel",
            categoriesStr = "Olmec ceramic sculpture|Olmec art|Pre-Columbian pottery",
            description = "Olmec; Vessel; Ceramics-Containers",
            medium = "Ceramic"
        )

        assertTrue("Debe ser 3D", result.isThreeDimensional)
        assertEquals("Debe ser Cerámica / Arqueología", "Cerámica / Arqueología", result.category)
        assertEquals("Cerámica", result.technique)
    }

    @Test
    fun testClassicPaintingOilOnCanvas() {
        val result = OpenMuseumService.classifyMuseumArtwork(
            title = "Miranda en La Carraca",
            medium = "Oil on canvas",
            classification = "Paintings",
            department = "European Paintings"
        )

        assertFalse("Una pintura sobre lienzo no es 3D", result.isThreeDimensional)
        assertEquals("Pintura", result.category)
        assertEquals("Óleo sobre lienzo", result.technique)
    }

    @Test
    fun testBronzeStatue() {
        val result = OpenMuseumService.classifyMuseumArtwork(
            title = "Estatua ecuestre del Libertador",
            objectName = "Statue",
            medium = "Bronze",
            classification = "Sculpture"
        )

        assertTrue("Una estatua de bronce es 3D", result.isThreeDimensional)
        assertEquals("Escultura", result.category)
        assertEquals("Bronce", result.technique)
    }

    @Test
    fun testHistoricalPhotography() {
        val result = OpenMuseumService.classifyMuseumArtwork(
            title = "Caracas colonial 1890",
            medium = "Albumen silver print",
            categoriesStr = "Photographs of Venezuela in the 19th century",
            classification = "Photographs"
        )

        assertFalse("Fotografía histórica no es 3D", result.isThreeDimensional)
        assertEquals("Fotografía Histórica", result.category)
    }

    @Test
    fun testPreColumbianGoldJewelry() {
        val result = OpenMuseumService.classifyMuseumArtwork(
            title = "Pectoral antropomorfo Calima",
            medium = "Gold",
            department = "Arts of the Americas",
            dimensions = "15 x 12 cm"
        )

        assertTrue("Orfebrería es 3D", result.isThreeDimensional)
        assertEquals("Orfebrería / Metalistería", result.category)
        assertEquals("Oro cincelado / Orfebrería", result.technique)
    }

    @Test
    fun testAncientStainedGlass() {
        val result = OpenMuseumService.classifyMuseumArtwork(
            title = "Panel de San Jerónimo",
            classification = "Stained Glass",
            medium = "Pot metal glass and vitreous paint"
        )

        assertFalse("Vitral es 2D", result.isThreeDimensional)
        assertEquals("Vitral", result.category)
    }

    @Test
    fun testHistoricalDocument() {
        val result = OpenMuseumService.classifyMuseumArtwork(
            title = "Acta de Independencia",
            classification = "Manuscripts",
            medium = "Ink on parchment"
        )

        assertFalse("Manuscrito es documento 2D", result.isThreeDimensional)
        assertEquals("Documento Histórico", result.category)
    }
}
