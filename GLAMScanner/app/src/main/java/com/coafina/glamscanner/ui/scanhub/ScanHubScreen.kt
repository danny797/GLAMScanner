package com.coafina.glamscanner.ui.scanhub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanHubScreen(
    onScan2DClick: () -> Unit,
    onScan3DClick: () -> Unit,
    onImportGalleryClick: () -> Unit,
    onScanQrClick: () -> Unit = {}
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Estudio de Digitalización",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Captura patrimonial local • Reto 6 CLISI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta principal 3D
            CaptureMethodCard(
                title = "Escultura / Objeto 3D (360°)",
                badge = "🔄 Giroscopio Asistido",
                description = "Captura guiada por nivel de horizonte y compás circular en tiempo real. Genera un visor 360° interactivo sin requerir internet ni créditos en la nube.",
                icon = Icons.Default.ViewInAr,
                buttonText = "Iniciar Captura 360°",
                isPrimary = true,
                onClick = onScan3DClick
            )

            // Tarjeta 2D Pinturas y Documentos
            CaptureMethodCard(
                title = "Pintura / Lienzo / Documento 2D",
                badge = "🖼️ Google ML Kit",
                description = "Escaneo inteligente con detección automática de esquinas, eliminación de sombras, corrección de perspectiva y nitidez optimizada.",
                icon = Icons.Default.DocumentScanner,
                buttonText = "Escanear Obra 2D",
                isPrimary = false,
                onClick = onScan2DClick
            )

            // Tarjeta Importar de Galería
            CaptureMethodCard(
                title = "Importar Foto Existente",
                badge = "📁 Almacenamiento",
                description = "¿Ya tienes fotos profesionales en alta resolución de la obra? Selecciónalas directamente para catalogar su ficha técnica y procedencia.",
                icon = Icons.Default.PhotoLibrary,
                buttonText = "Seleccionar de Galería",
                isPrimary = false,
                onClick = onImportGalleryClick
            )

            // Tarjeta Modo Visitante: Escanear QR en Sala
            CaptureMethodCard(
                title = "Escanear Cédula QR (Modo Visitante)",
                badge = "📱 Lector de Sala",
                description = "¿Estás visitando una sala de museo? Apunta la cámara a la cédula de la obra para abrir de inmediato su ficha técnica digital, visor 360° y enlaces abiertos.",
                icon = Icons.Default.QrCodeScanner,
                buttonText = "Escanear QR de Sala",
                isPrimary = false,
                onClick = onScanQrClick
            )

            // Consejos para museos
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Recomendaciones Museográficas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "1. Iluminación Difusa: Evita fuentes de luz directa que generen brillos fuertes en óleos o esculturas de bronce.\n" +
                               "2. Base Giratoria: Para piezas 3D, una base giratoria manual o tornamesa simplifica la captura manteniendo fija la distancia de cámara.\n" +
                               "3. Nivel de Horizonte: Sigue el horizonte verde y el dial de grados para lograr una rotación 360° fluida sin cabeceos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun CaptureMethodCard(
    title: String,
    badge: String,
    description: String,
    icon: ImageVector,
    buttonText: String,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPrimary) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isPrimary) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isPrimary) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = if (isPrimary) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(buttonText, fontWeight = FontWeight.Bold)
            }
        }
    }
}
