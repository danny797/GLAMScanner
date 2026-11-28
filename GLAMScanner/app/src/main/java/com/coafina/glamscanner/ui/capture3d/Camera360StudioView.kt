package com.coafina.glamscanner.ui.capture3d

import android.net.Uri
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.coafina.glamscanner.utils.CameraLevelState
import com.coafina.glamscanner.utils.OrientationSensorHelper
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cámara de Estudio 360° con Guía de Giro Relativo y Nivel de Horizonte en Tiempo Real.
 * Calibra el Frente (0°) con la primera foto y rastrea el giro angular exacto (45°, 90°, etc.)
 * para que el usuario se posicione en el ángulo matemático exacto alrededor del objeto.
 */
@Composable
fun Camera360StudioDialog(
    totalSlots: Int,
    initialSlotIndex: Int = 0,
    alreadyCapturedSlots: Map<Int, Uri>,
    sensorHelper: OrientationSensorHelper,
    onPhotoCaptured: (slotIndex: Int, uri: Uri) -> Unit,
    onFinish: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val levelState by sensorHelper.levelState

    var currentSlot by remember { mutableIntStateOf(initialSlotIndex) }
    var isCapturingPhoto by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }

    // Vista previa de CameraX
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setFlashMode(flashMode)
            .build()
    }

    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    LaunchedEffect(Unit) {
        val cameraProvider = cameraProviderFuture.get()
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageCapture
            )
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error iniciando cámara: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val stepAngle = 360f / totalSlots
    val targetAngle = currentSlot * stepAngle

    fun getSlotName(index: Int): String {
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

    // 1. CÁLCULO DEL GIRO RELATIVO MEDIDO RESPECTO A LA PRIMERA FOTO
    val currentRelHeading = levelState.relativeHeading
    val hasReference = levelState.hasReferenceHeading

    // Diferencia angular en rango (-180° a +180°)
    val angleDifference = remember(currentRelHeading, targetAngle, hasReference) {
        if (!hasReference || currentSlot == 0) 0f
        else {
            val diff = ((currentRelHeading - targetAngle + 540f) % 360f) - 180f
            diff
        }
    }

    // El ángulo está perfectamente alineado si está dentro de +- 4.5 grados
    val isAngleAligned = remember(angleDifference, hasReference, currentSlot) {
        if (!hasReference || currentSlot == 0) true
        else abs(angleDifference) <= 4.5f
    }

    // 2. NIVEL HORIZONTAL Y VERTICAL
    val isLevel = levelState.isHorizontallyLevel
    val rollDeg = levelState.rollAngle
    val currentPitch = levelState.pitchAngle

    // Color interactivo según alineación de giro y nivel
    val isFullyAligned = isAngleAligned && isLevel
    val statusColor by animateColorAsState(
        targetValue = when {
            isFullyAligned -> Color(0xFF00E676) // Verde Neón Perfecto
            isAngleAligned -> Color(0xFF00B0FF) // Azul (Ángulo correcto, nivelar mano)
            else -> Color(0xFFFFB300)          // Amarillo/Ámbar (girar más)
        },
        label = "statusColor"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // VISOR DE CÁMARA (CameraX Preview)
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { previewView }
            )

            // BRÚJULA DE GIRO 360° Y NIVEL DE HORIZONTE SUPERPUESTO (AR OVERLAY)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(30.dp),
                contentAlignment = Alignment.Center
            ) {
                // Brújula circular con puntos de ángulo y aguja de giro relativo
                Canvas(
                    modifier = Modifier.size(190.dp)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.width / 2f - 10f

                    // Anillo exterior transparente
                    drawCircle(
                        color = Color(0x44FFFFFF),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 3f)
                    )

                    // Dibujar marcas de los 8 ángulos alrededor del círculo
                    for (i in 0 until totalSlots) {
                        val angleDeg = i * stepAngle
                        val angleRad = Math.toRadians((angleDeg - 90).toDouble())
                        val markX = center.x + (radius * cos(angleRad)).toFloat()
                        val markY = center.y + (radius * sin(angleRad)).toFloat()

                        val isTargetSlot = i == currentSlot
                        val isSlotTaken = alreadyCapturedSlots.containsKey(i)

                        drawCircle(
                            color = when {
                                isTargetSlot -> statusColor
                                isSlotTaken -> Color(0xFF00E676)
                                else -> Color(0x88FFFFFF)
                            },
                            radius = if (isTargetSlot) 9f else 5f,
                            center = Offset(markX, markY)
                        )
                    }

                    // Aguja / Marcador de la posición actual del usuario (giro relativo en tiempo real)
                    if (hasReference && currentSlot != 0) {
                        val userHeadingRad = Math.toRadians((currentRelHeading - 90).toDouble())
                        val needleX = center.x + ((radius - 16f) * cos(userHeadingRad)).toFloat()
                        val needleY = center.y + ((radius - 16f) * sin(userHeadingRad)).toFloat()

                        // Línea que apunta al ángulo actual
                        drawLine(
                            color = statusColor,
                            start = center,
                            end = Offset(needleX, needleY),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )

                        // Punto indicador en la punta de la aguja
                        drawCircle(
                            color = statusColor,
                            radius = 7f,
                            center = Offset(needleX, needleY)
                        )
                    }
                }

                // Línea de horizonte central que rota con la mano (Roll level)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(60.dp)
                        .rotate(rollDeg)
                ) {
                    val w = size.width
                    val h = size.height
                    val cy = h / 2f

                    drawLine(
                        color = statusColor,
                        start = Offset(0f, cy),
                        end = Offset(w * 0.36f, cy),
                        strokeWidth = if (isLevel) 4f else 2.5f
                    )
                    drawCircle(
                        color = statusColor,
                        radius = if (isLevel) 10f else 8f,
                        center = Offset(w / 2f, cy)
                    )
                    drawLine(
                        color = statusColor,
                        start = Offset(w * 0.64f, cy),
                        end = Offset(w, cy),
                        strokeWidth = if (isLevel) 4f else 2.5f
                    )
                }

                // PANEL DE INSTRUCCIÓN EN TIEMPO REAL (Indica exactamente hacia dónde girar)
                Surface(
                    modifier = Modifier
                        .offset(y = 120.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xCC0F1014),
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Mensaje de giro
                        val guidanceText = when {
                            !hasReference || currentSlot == 0 -> "📸 Foto de Frente (fijará el 0° de referencia)"
                            isAngleAligned && isLevel -> "🎯 ¡ÁNGULO EXACTO! (${targetAngle.toInt()}°)"
                            isAngleAligned -> "✓ Ángulo listo • Endereza la cámara (${rollDeg.toInt()}°)"
                            angleDifference < 0 -> "➡️ Gira ${abs(angleDifference).toInt()}° a la derecha"
                            else -> "⬅️ Gira ${abs(angleDifference).toInt()}° a la izquierda"
                        }

                        Text(
                            text = guidanceText,
                            style = MaterialTheme.typography.titleSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = if (hasReference && currentSlot != 0) {
                                "Giro actual: ${currentRelHeading.toInt()}° • Objetivo: ${targetAngle.toInt()}° • Inclinación: ${currentPitch.toInt()}°"
                            } else {
                                "Inclinación cámara: ${currentPitch.toInt()}°"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.LightGray
                        )
                    }
                }
            }

            // BARRA SUPERIOR (Ranura actual, calibrar 0° y flash)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                color = Color(0xAA000000)
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
                        }

                        // Indicador de ranura
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Toma ${currentSlot + 1} de $totalSlots",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.LightGray
                            )
                            Text(
                                text = getSlotName(currentSlot),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        // Botón Calibrar 0° de nuevo si se necesita
                        IconButton(
                            onClick = {
                                sensorHelper.calibrateCurrentAsHeadingZero()
                                Toast.makeText(context, "Frente (0°) recalibrado en posición actual", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.CompassCalibration, contentDescription = "Recalibrar Frente", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Indicadores de las ranuras (puntos)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        for (i in 0 until totalSlots) {
                            val isCaptured = alreadyCapturedSlots.containsKey(i)
                            val isCurrent = i == currentSlot

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (isCurrent) 14.dp else 10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> MaterialTheme.colorScheme.primary
                                            isCaptured -> Color(0xFF00E676)
                                            else -> Color(0x66FFFFFF)
                                        }
                                    )
                                    .clickable {
                                        currentSlot = i
                                    }
                            )
                        }
                    }
                }
            }

            // BARRA INFERIOR (Disparador 📸, Anterior y Terminar)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                color = Color(0xAA000000)
            ) {
                Row(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Botón saltar a la ranura anterior
                    IconButton(
                        onClick = {
                            currentSlot = (currentSlot - 1 + totalSlots) % totalSlots
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", tint = Color.White)
                    }

                    // BOTÓN DISPARADOR 📸
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(if (isFullyAligned) Color(0xFF00E676) else Color.White)
                            .clickable(enabled = !isCapturingPhoto) {
                                isCapturingPhoto = true

                                // Si es la primera toma (Frente), fijar automáticamente este ángulo como 0° de referencia
                                if (!hasReference || currentSlot == 0) {
                                    sensorHelper.calibrateCurrentAsHeadingZero()
                                    sensorHelper.setReferencePitch(levelState.pitchAngle)
                                }

                                val photoFile = File(
                                    context.cacheDir,
                                    "studio360_slot_${currentSlot}_${System.currentTimeMillis()}.jpg"
                                )
                                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                                imageCapture.takePicture(
                                    outputOptions,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                            isCapturingPhoto = false
                                            val uri = Uri.fromFile(photoFile)
                                            onPhotoCaptured(currentSlot, uri)

                                            val capturedCount = alreadyCapturedSlots.size + 1
                                            if (capturedCount >= totalSlots) {
                                                Toast.makeText(context, "✨ ¡Todas las vistas 360° completadas!", Toast.LENGTH_SHORT).show()
                                                onFinish()
                                            } else {
                                                // Avanzar a la siguiente toma en orden
                                                currentSlot = (currentSlot + 1) % totalSlots
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            isCapturingPhoto = false
                                            Toast.makeText(context, "Error: ${exception.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCapturingPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, Color.Black, CircleShape)
                                    .background(if (isFullyAligned) Color(0xFF00E676) else Color.White)
                            )
                        }
                    }

                    // Botón "Finalizar y Ver" si ya tiene fotos tomadas
                    if (alreadyCapturedSlots.isNotEmpty()) {
                        Button(
                            onClick = onFinish,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Listo (${alreadyCapturedSlots.size})", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                currentSlot = (currentSlot + 1) % totalSlots
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Siguiente", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
