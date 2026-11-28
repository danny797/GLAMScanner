package com.coafina.glamscanner.ui.dialogs

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Datos de cada diapositiva del Tour de Bienvenida.
 */
data class TourSlide(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconColor: Color,
    val badge: String,
    val bulletPoints: List<Pair<String, String>>, // Título del punto -> Explicación
    val highlightNote: String
)

/**
 * Tour interactivo al abrir la app por primera vez (con opción de saltar).
 * Explica de forma sencilla conceptos técnicos (ángulos de captura, regla de los 45° en 3D),
 * y guía cómo borrar las obras de muestra para dejar el catálogo listo para el museo.
 */
@Composable
fun OnboardingTourDialog(
    onDismiss: () -> Unit
) {
    var currentSlideIndex by remember { mutableIntStateOf(0) }

    val slides = remember {
        listOf(
            TourSlide(
                title = "Bienvenido a GLAMScanner",
                subtitle = "Digitalización patrimonial abierta y sencilla",
                icon = Icons.Default.Museum,
                iconColor = Color(0xFFC07A2B),
                badge = "Reto 6 CoAfina 2026",
                bulletPoints = listOf(
                    "Del cajón al mundo" to "Convierte el acervo de tu museo, archivo o galería en datos abiertos accesibles para investigadores y público.",
                    "Sin equipos costosos" to "Usa la cámara de tu teléfono para capturar obras 2D (lienzos, bocetos) y esculturas 3D en 360°.",
                    "Estándares GLAM" to "Fichas técnicas con licencias Creative Commons, Wikidata y exportación compatible con Wikimedia Commons."
                ),
                highlightNote = "💡 Diseñado para curadores, educadores y entusiastas del patrimonio cultural sin experiencia técnica previa."
            ),
            TourSlide(
                title = "Digitalización 2D (Pinturas)",
                subtitle = "Encuadre frontal, iluminación y registro de ficha",
                icon = Icons.Default.CropFree,
                iconColor = Color(0xFF2E7D32),
                badge = "Pinturas, Grabados y Documentos",
                bulletPoints = listOf(
                    "Cámara paralela" to "Coloca el teléfono de frente a la obra, asegurando que los cuatro bordes queden alineados con la cuadrícula en pantalla.",
                    "Luz difusa y pareja" to "Evita usar flash directo para no generar reflejos o destellos sobre el barniz o el vidrio del marco.",
                    "Extracción Inteligente" to "El visor de escaneo lee las cédulas o fichas cercanas para sugerir título, autor, técnica y año automáticamente."
                ),
                highlightNote = "📐 Consejo: Mantén una distancia de 1 a 2 metros y deja un pequeño margen alrededor del marco antes de tomar la captura."
            ),
            TourSlide(
                title = "Escaneo 3D y la Regla de los 45°",
                subtitle = "Cómo capturar esculturas y piezas de cerámica",
                icon = Icons.Default.ViewInAr,
                iconColor = Color(0xFF1976D2),
                badge = "Registro 360° Multivista",
                bulletPoints = listOf(
                    "¿Por qué 45° de inclinación?" to "Si tomas fotos completamente de frente, la parte superior de la escultura se pierde. Al inclinar la cámara ~45° hacia abajo, capturas relieve, profundidad y contorno en una sola toma.",
                    "8 ángulos ortogonales" to "Gira la pieza sobre una base (o camina en círculo) tomando una foto cada 45°: Frente (0°), diagonales, perfiles laterales (90°/270°) y espalda (180°).",
                    "Visor interactivo fluido" to "GLAMScanner combina las tomas en un visor 360° que rota con tu dedo o con auto-giro automático a 60 fps."
                ),
                highlightNote = "🔄 Regla de Oro: Mantén el teléfono a la misma altura e inclinación de 45° durante toda la rotación para un giro perfecto."
            ),
            TourSlide(
                title = "¿Cómo borrar las obras de muestra?",
                subtitle = "Deja el catálogo listo para las piezas de tu institución",
                icon = Icons.Default.DeleteSweep,
                iconColor = Color(0xFFD32F2F),
                badge = "Gestión del Catálogo",
                bulletPoints = listOf(
                    "Obras precargadas" to "La app incluye 2 ejemplos reales de Wikimedia Commons: «Miranda en La Carraca» (2D) y la «Estatua del Atleta Victorioso» (360°).",
                    "Cómo eliminarlas" to "Toca la tarjeta de la obra para abrir su ficha completa y pulsa el botón rojo «Eliminar Obra» en la parte inferior, o pulsa el ícono de papelera en la tarjeta.",
                    "Confirmación segura" to "La app te pedirá confirmación para evitar borrados accidentales de tus registros patrimoniales."
                ),
                highlightNote = "🗑️ Puedes explorar las dos obras de ejemplo para familiarizarte con los visores antes de eliminarlas o reemplazarlas con tus escaneos."
            ),
            TourSlide(
                title = "Cédulas QR y Wikimedia",
                subtitle = "Conecta tu museo con los visitantes y la nube",
                icon = Icons.Default.Public,
                iconColor = Color(0xFF7B1FA2),
                badge = "Difusión y Acceso Abierto",
                bulletPoints = listOf(
                    "Cédula de Sala con QR" to "Genera e imprime etiquetas para exhibición en salas de museo. Los visitantes escanean el QR y abren la ficha educativa en su móvil.",
                    "Contraseña de Bot Wikimedia" to "Configura tu Bot Password en Ajustes para subir fotos y modelos a Wikimedia Commons con tu autoría.",
                    "Exportación Universal ZIP" to "En la pestaña Exportar, descarga un paquete ZIP con imágenes limpias, metadatos JSON y fichas Wikitexto formateadas."
                ),
                highlightNote = "🚀 ¡Todo listo! Pulsa el botón de abajo para comenzar a digitalizar tu primer tesoro patrimonial."
            )
        )
    }

    val currentSlide = slides[currentSlideIndex]
    val isLastSlide = currentSlideIndex == slides.size - 1

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Barra superior: Indicador de paso + Botón Saltar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = currentSlide.iconColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "Paso ${currentSlideIndex + 1} de ${slides.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = currentSlide.iconColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    TextButton(onClick = onDismiss) {
                        Text(
                            text = if (isLastSlide) "Cerrar" else "Saltar Tour",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Contenido dinámico con Scroll
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Ícono representativo con círculo destacado
                    Surface(
                        modifier = Modifier.size(76.dp),
                        shape = CircleShape,
                        color = currentSlide.iconColor.copy(alpha = 0.15f),
                        border = BorderStroke(2.dp, currentSlide.iconColor.copy(alpha = 0.4f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = currentSlide.icon,
                                contentDescription = null,
                                tint = currentSlide.iconColor,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Título y Subtítulo
                    Text(
                        text = currentSlide.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = currentSlide.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Tarjetas de Puntos Clave
                    currentSlide.bulletPoints.forEach { (pointTitle, pointDesc) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = currentSlide.iconColor,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(top = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = pointTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = pointDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Nota de Consejo / Alerta amigable
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = currentSlide.iconColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, currentSlide.iconColor.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = currentSlide.highlightNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                            lineHeight = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Barra inferior: Indicadores de Puntos + Botones Anterior / Siguiente
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Puntos indicadores de slide
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        slides.indices.forEach { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (index == currentSlideIndex) 20.dp else 8.dp, 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index == currentSlideIndex) currentSlide.iconColor
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                            )
                        }
                    }

                    // Botones de navegación
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (currentSlideIndex > 0) {
                            OutlinedButton(
                                onClick = { currentSlideIndex-- },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Anterior",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Atrás")
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastSlide) {
                                    onDismiss()
                                } else {
                                    currentSlideIndex++
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLastSlide) currentSlide.iconColor else MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isLastSlide) "¡Comenzar a Usar!" else "Siguiente",
                                fontWeight = FontWeight.Bold
                            )
                            if (!isLastSlide) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Siguiente",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
