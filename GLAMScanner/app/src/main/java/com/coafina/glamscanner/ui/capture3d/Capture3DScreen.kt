package com.coafina.glamscanner.ui.capture3d

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.coafina.glamscanner.data.local.UserPreferences
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.model.LicenseType
import com.coafina.glamscanner.utils.FileUtils
import com.coafina.glamscanner.utils.ImageBackgroundRemover
import com.coafina.glamscanner.utils.rememberOrientationSensor
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

enum class CaptureSlotPreset(val count: Int, val label: String, val description: String) {
    SLOTS_4(4, "4 Vistas", "Básico (cada 90°)"),
    SLOTS_8(8, "8 Vistas", "Recomendado (cada 45°)"),
    SLOTS_12(12, "12 Vistas", "Ultra Fluido (cada 30°)")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Capture3DScreen(
    onModelReady: (ArtPiece) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Sensor de orientación física y nivel de cámara (Gravedad / Acelerómetro)
    val sensorHelper = rememberOrientationSensor(context)
    val levelState by sensorHelper.levelState

    val prefs = remember { UserPreferences(context) }

    // Configuración de número de vistas (4, 8, 12) inicializada según Ajustes
    var selectedPreset by remember {
        mutableStateOf(
            when (prefs.defaultSlotCount) {
                4 -> CaptureSlotPreset.SLOTS_4
                12 -> CaptureSlotPreset.SLOTS_12
                else -> CaptureSlotPreset.SLOTS_8
            }
        )
    }
    var capturedUris by remember { mutableStateOf(mapOf<Int, Uri>()) }
    var currentSlotToCapture by remember { mutableStateOf(0) }
    var enableBackgroundRemoval by remember { mutableStateOf(prefs.autoRemoveBackground) }

    // Inclinación de referencia
    var referencePitch by remember { mutableStateOf<Float?>(null) }

    // Estado de procesamiento
    var isGenerating by remember { mutableStateOf(false) }
    var progressStage by remember { mutableStateOf("Preparando visor 360°...") }
    var progressFraction by remember { mutableStateOf(0.1f) }

    // Diálogo de cámara de estudio 360° integrada con nivel en vivo
    var showStudioCameraDialog by remember { mutableStateOf(false) }
    var showSourceChoiceDialog by remember { mutableStateOf(false) }

    // Launcher de galería
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val updated = capturedUris.toMutableMap()
            updated[currentSlotToCapture] = uri
            capturedUris = updated
            val nextSlot = (0 until selectedPreset.count).firstOrNull { !updated.containsKey(it) }
            if (nextSlot != null) {
                currentSlotToCapture = nextSlot
            }
        }
    }

    // Launcher de permiso de cámara
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            showStudioCameraDialog = true
        } else {
            Toast.makeText(context, "Se necesita permiso de cámara para tomar fotos", Toast.LENGTH_SHORT).show()
        }
    }

    fun openStudioCamera(slotIdx: Int) {
        currentSlotToCapture = slotIdx
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            showStudioCameraDialog = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val totalSlots = selectedPreset.count
    val stepAngle = 360f / totalSlots

    fun getSlotLabel(index: Int): String {
        val deg = (index * stepAngle).toInt()
        return when {
            deg == 0 -> "Frente (0°)"
            deg == 45 -> "Diagonal Der. (45°)"
            deg == 90 -> "Perfil Der. (90°)"
            deg == 135 -> "Trasera Der. (135°)"
            deg == 180 -> "Espalda (180°)"
            deg == 225 -> "Trasera Izq. (225°)"
            deg == 270 -> "Perfil Izq. (270°)"
            deg == 315 -> "Diagonal Izq. (315°)"
            else -> "Ángulo $deg°"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Visor 360° Interactivo",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Giro continuo fotográfico de museo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = {
                            isGenerating = true
                            coroutineScope.launch {
                                progressStage = "Optimizando vistas fotográficas 360°..."
                                progressFraction = 0.25f

                                val orderedUris = mutableListOf<Uri>()
                                for (i in 0 until totalSlots) {
                                    capturedUris[i]?.let { orderedUris.add(it) }
                                }

                                if (orderedUris.isEmpty()) {
                                    isGenerating = false
                                    Toast.makeText(context, "Toma al menos una foto antes de continuar", Toast.LENGTH_SHORT).show()
                                    return@launch
                                }

                                val savedImages = mutableListOf<String>()
                                for ((idx, uri) in orderedUris.withIndex()) {
                                    progressStage = "Procesando vista ${idx + 1} de ${orderedUris.size}..."
                                    progressFraction = 0.25f + ((idx + 1).toFloat() / orderedUris.size.toFloat() * 0.70f)

                                    val cleanedFile = if (enableBackgroundRemoval) {
                                        ImageBackgroundRemover.removeBackground(context, uri)
                                    } else null

                                    val path = if (cleanedFile != null && cleanedFile.exists()) {
                                        cleanedFile.absolutePath
                                    } else {
                                        FileUtils.saveScanImageLocally(context, uri)
                                    }

                                    if (path != null) {
                                        savedImages.add(path)
                                    }
                                }

                                isGenerating = false

                                if (savedImages.isNotEmpty()) {
                                    val defLic = LicenseType.entries.find { it.code == prefs.defaultLicenseCode } ?: LicenseType.PUBLIC_DOMAIN
                                    val piece = ArtPiece(
                                        title = "",
                                        author = "",
                                        dateOrPeriod = "",
                                        category = "Escultura / Objeto 3D",
                                        originSite = prefs.defaultOriginSite,
                                        technique = "Fotografía 360° Interactiva (Turntable Museo)",
                                        dimensions = "",
                                        institution = prefs.defaultInstitution,
                                        description = "Digitalización patrimonial interactiva en 360° compuesta por ${savedImages.size} vistas para el reto CoAfina 2026.",
                                        license = defLic,
                                        type = ArtPieceType.THREE_DIMENSIONAL,
                                        localImagePath = savedImages.firstOrNull(),
                                        localModelPath = null,
                                        multiViewImages = savedImages
                                    )
                                    Toast.makeText(context, "✨ ¡Visor 360° listo!", Toast.LENGTH_SHORT).show()
                                    onModelReady(piece)
                                } else {
                                    Toast.makeText(context, "Error procesando imágenes", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        enabled = capturedUris.isNotEmpty() && !isGenerating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(progressStage)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Abrir en Visor 360° (${capturedUris.size}/$totalSlots)")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // SELECTOR DE CANTIDAD DE VISTAS (4, 8, 12)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CaptureSlotPreset.values().forEach { preset ->
                    val isSelected = selectedPreset == preset
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (selectedPreset != preset) {
                                selectedPreset = preset
                                currentSlotToCapture = 0
                            }
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // TARJETA PRINCIPAL: INICIAR CÁMARA 360° CON NIVEL SUPERPUESTO
            val nextSlotIdx = (0 until totalSlots).firstOrNull { !capturedUris.containsKey(it) } ?: currentSlotToCapture
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Estudio de Cámara 360°",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Abre la cámara con el nivel de horizonte y altura superpuesto directamente sobre el objeto para capturar todos los ángulos con perfecta alineación.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            openStudioCamera(nextSlotIdx)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (capturedUris.isEmpty())
                                "📸 Abrir Cámara con Nivel en Vivo"
                            else
                                "📸 Continuar Captura 360° (${capturedUris.size}/$totalSlots)"
                        )
                    }
                }
            }

            // RESUMEN DE TODAS LAS RANURAS DE ÁNGULO (Parrilla de Vistas)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vistas del Objeto (${capturedUris.size}/$totalSlots)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (capturedUris.isNotEmpty()) {
                    TextButton(onClick = {
                        capturedUris = emptyMap()
                        referencePitch = null
                        currentSlotToCapture = 0
                    }) {
                        Text("Reiniciar", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // PARRILLA DE SLOTS (2 columnas)
            for (i in 0 until totalSlots step 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (j in i..minOf(i + 1, totalSlots - 1)) {
                        val slotLabel = getSlotLabel(j)
                        val uri = capturedUris[j]
                        val isTarget = j == nextSlotIdx

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(140.dp)
                                .clickable {
                                    currentSlotToCapture = j
                                    showSourceChoiceDialog = true
                                }
                                .border(
                                    width = if (isTarget && uri == null) 2.dp else 1.dp,
                                    color = when {
                                        uri != null -> MaterialTheme.colorScheme.primary
                                        isTarget -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (uri != null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (uri != null) {
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = slotLabel,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Listo",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier
                                                .padding(3.dp)
                                                .size(14.dp)
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xCC000000)
                                    ) {
                                        Text(
                                            text = slotLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.AddAPhoto,
                                            contentDescription = null,
                                            tint = if (isTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = slotLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = if (isTarget) "Siguiente" else "Tocar para añadir",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Switch Limpiar Fondo con Google ML Kit
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🧹 Segmentar y limpiar fondo (ML Kit)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Remueve la mesa o pared automáticamente para un fondo de museo limpio",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = enableBackgroundRemoval,
                        onCheckedChange = { enableBackgroundRemoval = it }
                    )
                }
            }
        }
    }

    // Modal de progreso
    if (isGenerating) {
        AlertDialog(
            onDismissRequest = { },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Creando Visor 360°", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = progressStage,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {}
        )
    }

    // Diálogo para elegir cámara vs galería al tocar una ranura específica
    if (showSourceChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceChoiceDialog = false },
            title = {
                Text(
                    text = "Añadir Foto • ${getSlotLabel(currentSlotToCapture)}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("¿Cómo deseas capturar esta vista del objeto?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSourceChoiceDialog = false
                        openStudioCamera(currentSlotToCapture)
                    }
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cámara con Nivel")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showSourceChoiceDialog = false
                        galleryLauncher.launch("image/*")
                    }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Galería")
                }
            }
        )
    }

    // CÁMARA DE ESTUDIO 360° INTEGRADA (Nivel de horizonte y giro relativo en vivo)
    if (showStudioCameraDialog) {
        Camera360StudioDialog(
            totalSlots = totalSlots,
            initialSlotIndex = currentSlotToCapture,
            alreadyCapturedSlots = capturedUris,
            sensorHelper = sensorHelper,
            onPhotoCaptured = { slotIdx, uri ->
                val updated = capturedUris.toMutableMap()
                updated[slotIdx] = uri
                capturedUris = updated
            },
            onFinish = {
                showStudioCameraDialog = false
            },
            onDismiss = {
                showStudioCameraDialog = false
            }
        )
    }
}
