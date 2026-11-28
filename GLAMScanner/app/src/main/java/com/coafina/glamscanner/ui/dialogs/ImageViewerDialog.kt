package com.coafina.glamscanner.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageViewerDialog(
    artPiece: ArtPiece,
    initialImageIndex: Int = 0,
    onDismiss: () -> Unit,
    onEditPiece: ((ArtPiece) -> Unit)? = null,
    onView3D: ((ArtPiece) -> Unit)? = null
) {
    val images = remember(artPiece) { artPiece.allImages }
    var selectedImageIndex by remember(images, initialImageIndex) {
        mutableIntStateOf(if (initialImageIndex in images.indices) initialImageIndex else 0)
    }

    val angleLabels = remember { listOf("Frente", "Derecha", "Espalda", "Izquierda") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0C0D10)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(Color(0xFF14151B))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Column {
                            Text(
                                text = if (artPiece.title.isBlank()) "(Sin título)" else artPiece.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            val subtitle = if (artPiece.type == ArtPieceType.THREE_DIMENSIONAL) {
                                val angleName = angleLabels.getOrNull(selectedImageIndex) ?: "Vista ${selectedImageIndex + 1}"
                                "3D Multivista • $angleName (${selectedImageIndex + 1}/${images.size})"
                            } else {
                                "Escaneo 2D • Imagen en Alta Resolución"
                            }

                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (artPiece.type == ArtPieceType.THREE_DIMENSIONAL && onView3D != null) {
                            IconButton(onClick = {
                                onDismiss()
                                onView3D(artPiece)
                            }) {
                                Icon(
                                    imageVector = Icons.Default.ViewInAr,
                                    contentDescription = "Ver Modelo 3D",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (!artPiece.isExternalCollection && onEditPiece != null) {
                            IconButton(onClick = {
                                onDismiss()
                                onEditPiece(artPiece)
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editar Ficha",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                // Image Viewer Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF08090C)),
                    contentAlignment = Alignment.Center
                ) {
                    if (images.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No se encontraron archivos de imagen locales para esta obra.",
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        val currentImagePath = images.getOrNull(selectedImageIndex) ?: images[0]

                        // Zoom & Pan state
                        var scale by remember(selectedImageIndex) { mutableFloatStateOf(1f) }
                        var offset by remember(selectedImageIndex) { mutableStateOf(Offset.Zero) }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(selectedImageIndex) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (scale > 1.2f) {
                                                scale = 1f
                                                offset = Offset.Zero
                                            } else {
                                                scale = 2.5f
                                                offset = Offset.Zero
                                            }
                                        }
                                    )
                                }
                                .pointerInput(selectedImageIndex) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        scale = (scale * zoom).coerceIn(1f, 5f)
                                        if (scale > 1f) {
                                            offset += pan
                                        } else {
                                            offset = Offset.Zero
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = File(currentImagePath),
                                contentDescription = "Fotografía de la obra",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offset.x,
                                        translationY = offset.y
                                    ),
                                contentScale = ContentScale.Fit
                            )

                            // Reset Zoom Pill
                            if (scale > 1.05f) {
                                Surface(
                                    onClick = {
                                        scale = 1f
                                        offset = Offset.Zero
                                    },
                                    shape = CircleShape,
                                    color = Color(0x99000000),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestartAlt,
                                            contentDescription = "Restablecer zoom",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${String.format("%.1f", scale)}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Gesture Hint (disappears when zoomed)
                            if (scale <= 1.05f) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0x66000000),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 12.dp)
                                ) {
                                    Text(
                                        text = "🔍 Pellizca o toca 2 veces para ampliar detalles",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Angle Selector & Metadata Footer
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    color = Color(0xFF14151B)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Multi-view thumbnails if more than 1 image
                        if (images.size > 1) {
                            Text(
                                text = "Vistas capturadas (${images.size} fotos para IA):",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                fontWeight = FontWeight.SemiBold
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(images) { idx, path ->
                                    val isSelected = idx == selectedImageIndex
                                    val label = angleLabels.getOrNull(idx) ?: "Vista ${idx + 1}"

                                    Surface(
                                        modifier = Modifier
                                            .clickable { selectedImageIndex = idx }
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(10.dp)
                                            ),
                                        color = Color(0xFF1E2028),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = File(path),
                                                contentDescription = label,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(modifier = Modifier.padding(end = 6.dp)) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White
                                                )
                                                Text(
                                                    text = "Ángulo $idx",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.5f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Compact Quick Info Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (artPiece.author.isNotBlank()) {
                                    Text(
                                        text = "Autor: ${artPiece.author}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val extraInfo = listOfNotNull(
                                    artPiece.dateOrPeriod.takeIf { it.isNotBlank() },
                                    artPiece.originSite.takeIf { it.isNotBlank() }?.let { "📍 $it" },
                                    artPiece.license.code
                                ).joinToString(" • ")

                                if (extraInfo.isNotBlank()) {
                                    Text(
                                        text = extraInfo,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.6f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (!artPiece.isExternalCollection && onEditPiece != null) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onEditPiece(artPiece)
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Editar Ficha")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
