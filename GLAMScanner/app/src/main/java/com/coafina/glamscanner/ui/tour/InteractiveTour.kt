package com.coafina.glamscanner.ui.tour

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coafina.glamscanner.MainNavTab

object TourTargets {
    const val CATALOG_CARD = "catalog_card"
    const val CATALOG_CARD_ACTIONS = "catalog_card_actions"
    const val TOP_SETTINGS = "top_settings"
    const val NAV_EXPLORE = "nav_explore"
    const val NAV_QR_SCANNER = "nav_qr_scanner"
    const val NAV_SCAN = "nav_scan"
    const val NAV_EXPORT = "nav_export"
    const val TOP_HELP = "top_help"
}

data class TourStep(
    val id: String,
    val requiredTab: MainNavTab,
    val targetKey: String,
    val title: String,
    val description: String,
    val badge: String,
    val icon: ImageVector,
    val iconColor: Color,
    val tip: String? = null
)

class InteractiveTourState(initialActive: Boolean = false) {
    var isTourActive by mutableStateOf(initialActive)
    var currentStepIndex by mutableIntStateOf(0)
    val targetBounds = mutableStateMapOf<String, Rect>()

    val steps = listOf(
        TourStep(
            id = "catalog_card",
            requiredTab = MainNavTab.CATALOG,
            targetKey = TourTargets.CATALOG_CARD,
            title = "Obras y Fichas Técnicas",
            description = "Aquí se listan las obras patrimoniales catalogadas. Pulsa la tarjeta o el botón de ficha para ver sus datos técnicos, fotos HD o rotar esculturas 3D en 360°.",
            badge = "Paso 1 de 8 • Catálogo",
            icon = Icons.Default.Museum,
            iconColor = Color(0xFFC07A2B),
            tip = "Toca el botón o pulsa Siguiente para continuar"
        ),
        TourStep(
            id = "catalog_card_actions",
            requiredTab = MainNavTab.CATALOG,
            targetKey = TourTargets.CATALOG_CARD_ACTIONS,
            title = "Cédulas QR y Gestión de Obras",
            description = "Toca el ícono QR para generar e imprimir etiquetas para tu museo. Con el ícono de papelera puedes eliminar las 2 obras de muestra para registrar las de tu institución.",
            badge = "Paso 2 de 8 • Acciones",
            icon = Icons.Default.QrCode2,
            iconColor = Color(0xFF2E7D32),
            tip = "Genera etiquetas de sala listas para imprimir"
        ),
        TourStep(
            id = "top_settings",
            requiredTab = MainNavTab.CATALOG,
            targetKey = TourTargets.TOP_SETTINGS,
            title = "Ajustes y Cuenta Wikimedia",
            description = "Configura aquí tu Bot Password de Wikimedia Commons para publicar en la nube, personaliza el nombre de tu institución y busca actualizaciones de la app.",
            badge = "Paso 3 de 8 • Ajustes",
            icon = Icons.Default.Settings,
            iconColor = Color(0xFF5C6BC0),
            tip = "Vincula tu bot Wikimedia en un solo paso"
        ),
        TourStep(
            id = "nav_explore",
            requiredTab = MainNavTab.EXPLORE,
            targetKey = TourTargets.NAV_EXPLORE,
            title = "Explorar Colecciones Abiertas",
            description = "Busca e importa obras de dominio público de museos internacionales como The Met y acervos abiertos para investigarlas o agregarlas a tu catálogo.",
            badge = "Paso 4 de 8 • Explorar",
            icon = Icons.Default.Public,
            iconColor = Color(0xFF00897B),
            tip = "Importa piezas de museos aliados sin salir de la app"
        ),
        TourStep(
            id = "nav_qr_scanner",
            requiredTab = MainNavTab.EXPLORE,
            targetKey = TourTargets.NAV_QR_SCANNER,
            title = "Escáner QR para Salas",
            description = "Permite a visitantes y curadores apuntar la cámara a cualquier cédula QR impresa en el museo para abrir la ficha educativa e interactiva al instante.",
            badge = "Paso 5 de 8 • Modo Visitante",
            icon = Icons.Default.QrCodeScanner,
            iconColor = Color(0xFFD81B60),
            tip = "Lectura instantánea de cédulas QR de sala"
        ),
        TourStep(
            id = "nav_scan",
            requiredTab = MainNavTab.SCAN,
            targetKey = TourTargets.NAV_SCAN,
            title = "Digitalización 2D y 3D",
            description = "¡El corazón de GLAMScanner! Escanea pinturas 2D con encuadre automático o registra esculturas 360° aplicando la regla de los 45° de inclinación.",
            badge = "Paso 6 de 8 • Digitalizar",
            icon = Icons.Default.CameraAlt,
            iconColor = Color(0xFFE65100),
            tip = "Recuerda la regla de los 45° para escaneo 3D"
        ),
        TourStep(
            id = "nav_export",
            requiredTab = MainNavTab.EXPORT,
            targetKey = TourTargets.NAV_EXPORT,
            title = "Exportación Abierta Universal",
            description = "Descarga paquetes ZIP de archivo con imágenes de alta resolución, metadatos JSON estándar y fichas en Wikitexto listas para Wikipedia y Wikimedia Commons.",
            badge = "Paso 7 de 8 • Exportar",
            icon = Icons.Default.Archive,
            iconColor = Color(0xFF6D4C41),
            tip = "Exporta en formatos abiertos sin ataduras"
        ),
        TourStep(
            id = "top_help",
            requiredTab = MainNavTab.CATALOG,
            targetKey = TourTargets.TOP_HELP,
            title = "Biblioteca de Ayuda y FAQ",
            description = "¿Dudas sobre iluminación, captura a 45° o Wikimedia? Pulsa aquí para abrir la biblioteca completa o volver a iniciar este tour en cualquier momento.",
            badge = "Paso 8 de 8 • Ayuda & FAQ",
            icon = Icons.AutoMirrored.Filled.HelpOutline,
            iconColor = Color(0xFF0288D1),
            tip = "¡Listo para digitalizar tu primer tesoro patrimonial!"
        )
    )

    val currentStep: TourStep?
        get() = if (isTourActive && currentStepIndex in steps.indices) steps[currentStepIndex] else null

    fun registerTarget(key: String, bounds: Rect) {
        targetBounds[key] = bounds
    }

    fun startTour() {
        currentStepIndex = 0
        isTourActive = true
    }

    fun nextStep(onFinished: () -> Unit) {
        if (currentStepIndex < steps.size - 1) {
            currentStepIndex++
        } else {
            isTourActive = false
            onFinished()
        }
    }

    fun previousStep() {
        if (currentStepIndex > 0) {
            currentStepIndex--
        }
    }

    fun skipTour(onFinished: () -> Unit) {
        isTourActive = false
        onFinished()
    }
}

val LocalTourState = staticCompositionLocalOf<InteractiveTourState?> { null }

@Composable
fun rememberInteractiveTourState(initialActive: Boolean): InteractiveTourState {
    return remember { InteractiveTourState(initialActive) }
}

@Composable
fun Modifier.tourTarget(targetKey: String): Modifier {
    val tourState = LocalTourState.current ?: return this
    if (!tourState.isTourActive) return this

    return this.onGloballyPositioned { coordinates ->
        if (coordinates.isAttached) {
            val bounds = coordinates.boundsInRoot()
            if (bounds.width > 0 && bounds.height > 0) {
                tourState.registerTarget(targetKey, bounds)
            }
        }
    }
}

@Composable
fun SpotlightTourOverlay(
    tourState: InteractiveTourState,
    onDismiss: () -> Unit
) {
    if (!tourState.isTourActive) return
    val currentStep = tourState.currentStep ?: return

    val targetBounds = tourState.targetBounds[currentStep.targetKey]
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    // Animación de pulso para el borde iluminado
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_tour")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(targetBounds) {
                detectTapGestures { offset ->
                    if (targetBounds != null) {
                        val inflatedTarget = targetBounds.inflate(12.dp.toPx())
                        if (inflatedTarget.contains(offset)) {
                            // Si toca directamente el botón resaltado, avanza al siguiente paso
                            tourState.nextStep(onDismiss)
                        }
                    }
                }
            }
    ) {
        // Scrim semitransparente con recorte spotlight
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            // Fondo oscuro semitransparente
            drawRect(color = Color.Black.copy(alpha = 0.78f))

            targetBounds?.let { bounds ->
                val padPx = 8.dp.toPx()
                val cornerPx = 16.dp.toPx()
                val spotlightRect = bounds.inflate(padPx)

                // Recorte limpio transparente sobre el elemento
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = spotlightRect.topLeft,
                    size = spotlightRect.size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )

                // Halo / borde iluminado pulsante
                drawRoundRect(
                    color = currentStep.iconColor.copy(alpha = pulseAlpha),
                    topLeft = spotlightRect.topLeft,
                    size = spotlightRect.size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        // Posicionamiento inteligente de la tarjeta flotante para no tapar el objetivo
        val isTargetInBottomHalf = targetBounds != null && targetBounds.center.y > (screenHeightPx / 2f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentAlignment = if (isTargetInBottomHalf) Alignment.TopCenter else Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .padding(
                        top = if (isTargetInBottomHalf) 68.dp else 0.dp,
                        bottom = if (!isTargetInBottomHalf) 92.dp else 0.dp
                    )
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, currentStep.iconColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, shape = RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Cabecera: Badge + Contador
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = currentStep.iconColor.copy(alpha = 0.15f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = currentStep.icon,
                                        contentDescription = null,
                                        tint = currentStep.iconColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = currentStep.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = currentStep.iconColor
                                    )
                                }
                            }

                            Text(
                                text = "${tourState.currentStepIndex + 1} de ${tourState.steps.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Título
                        Text(
                            text = currentStep.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Descripción
                        Text(
                            text = currentStep.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )

                        // Consejo de interacción
                        currentStep.tip?.let { tipText ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TouchApp,
                                        contentDescription = null,
                                        tint = currentStep.iconColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tipText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Botones de acción: Saltar | Atrás | Siguiente
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { tourState.skipTour(onDismiss) }
                            ) {
                                Text(
                                    text = "Saltar",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (tourState.currentStepIndex > 0) {
                                    OutlinedButton(
                                        onClick = { tourState.previousStep() },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Anterior",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Atrás")
                                    }
                                }

                                val isLast = tourState.currentStepIndex == tourState.steps.size - 1

                                Button(
                                    onClick = { tourState.nextStep(onDismiss) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Text(if (isLast) "¡Listo!" else "Siguiente")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        if (isLast) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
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
}
