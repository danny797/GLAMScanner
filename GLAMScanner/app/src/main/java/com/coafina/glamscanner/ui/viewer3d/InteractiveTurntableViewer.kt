package com.coafina.glamscanner.ui.viewer3d

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File

/**
 * Visor Interactivo 360° Turntable (Estándar de Museos Virtuales).
 * Permite girar la pieza con el dedo, hacer zoom en alta definición,
 * y activar giro automático continuo sin deformaciones ni artefactos 3D.
 */
@Composable
fun InteractiveTurntableViewer(
    imagePaths: List<String>,
    modifier: Modifier = Modifier
) {
    if (imagePaths.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No hay vistas fotográficas disponibles",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val totalImages = imagePaths.size
    val angleNames = listOf("Frente", "Perfil Derecho", "Espalda", "Perfil Izquierdo")

    var currentAngleDeg by remember { mutableFloatStateOf(0f) }
    var isAutoRotating by remember { mutableStateOf(false) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    // Auto-rotación en segundo plano
    LaunchedEffect(isAutoRotating, totalImages) {
        while (isAutoRotating) {
            delay(40)
            currentAngleDeg = (currentAngleDeg + 1.2f) % 360f
        }
    }

    // Calcular qué imagen mostrar de acuerdo al ángulo (0..359 grados)
    val normalizedDeg = ((currentAngleDeg % 360f) + 360f) % 360f
    val currentIndex = ((normalizedDeg / 360f) * totalImages).toInt().coerceIn(0, totalImages - 1)
    val currentImagePath = imagePaths[currentIndex]

    val stepAngle = 360f / totalImages
    val calculatedDeg = (currentIndex * stepAngle).toInt()

    val currentLabel = when {
        totalImages == 1 -> "Vista Frontal"
        calculatedDeg == 0 -> "Frente (0°)"
        calculatedDeg == 90 -> "Perfil Derecho (90°)"
        calculatedDeg == 180 -> "Espalda (180°)"
        calculatedDeg == 270 -> "Perfil Izquierdo (270°)"
        else -> "$calculatedDeg° (Vista ${currentIndex + 1}/$totalImages)"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF282B30), Color(0xFF18191B)),
                    radius = 900f
                )
            )
            .pointerInput(totalImages, scale) {
                if (scale <= 1.05f) {
                    if (totalImages > 1) {
                        // Si no tiene zoom y hay varias fotos, el arrastre horizontal gira la pieza en 360°
                        detectDragGestures(
                            onDragStart = { isAutoRotating = false },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                // Sensibilidad de giro suave
                                currentAngleDeg -= dragAmount.x * 0.45f
                            }
                        )
                    } else {
                        // Si es foto única, permitir zoom/pan táctil
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 4f)
                            offsetX += pan.x
                            offsetY += pan.y
                            if (scale <= 1.05f) {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                } else {
                    // Si tiene zoom, permitir desplazar el encuadre
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        offsetX += pan.x
                        offsetY += pan.y
                        if (scale <= 1.05f) {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
            }
    ) {
        // Pedestal visual del museo
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.7f)
                .height(48.dp)
                .offset(y = (-30).dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x33444955),
                            Color(0x001A1C22)
                        )
                    ),
                    shape = CircleShape
                )
        )

        val context = LocalContext.current
        val imageModel = remember(currentImagePath) {
            ImageRequest.Builder(context)
                .data(File(currentImagePath))
                .crossfade(false)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
        }

        // Imagen de la pieza con rotación interactiva y zoom
        AsyncImage(
            model = imageModel,
            contentDescription = "Vista $currentLabel",
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                ),
            contentScale = ContentScale.Fit
        )

        // Indicador del ángulo actual (Frente, Perfil, etc.)
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xBB000000),
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (totalImages > 1) "360°: $currentLabel (${normalizedDeg.toInt()}°)" else "Vista Fotográfica Frontal",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Barra de Controles Flotante (Girar Automático, Reset, Zoom)
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xDD1E2026),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Botón Auto-Giro (disponible si hay 2 o más fotos multivista)
                if (totalImages > 1) {
                    IconButton(
                        onClick = { isAutoRotating = !isAutoRotating },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isAutoRotating) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isAutoRotating) "Pausar Giro" else "Auto Giro 360°",
                            tint = if (isAutoRotating) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                }

                // Botón Reset Zoom y Ángulo
                IconButton(
                    onClick = {
                        scale = 1f
                        offsetX = 0f
                        offsetY = 0f
                        currentAngleDeg = 0f
                        isAutoRotating = false
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "Reiniciar",
                        tint = Color.White
                    )
                }
            }
        }

        // Guía de uso en la parte superior (debajo del indicador de ángulo)
        AnimatedVisibility(
            visible = scale <= 1.05f && !isAutoRotating,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0x88000000)
            ) {
                Text(
                    text = if (totalImages > 1) "👈 Desliza horizontalmente para rotar en 360° 👉" else "🔍 Pellizca con dos dedos para hacer zoom",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
