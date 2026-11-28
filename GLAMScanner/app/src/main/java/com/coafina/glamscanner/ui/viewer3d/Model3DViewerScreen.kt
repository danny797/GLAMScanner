package com.coafina.glamscanner.ui.viewer3d

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.*
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import kotlinx.coroutines.delay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.ui.dialogs.ImageViewerDialog
import com.coafina.glamscanner.ui.dialogs.PlatformUploadDialog
import java.io.File
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Model3DViewerScreen(
    artPiece: ArtPiece,
    onBack: () -> Unit,
    onShowWikitext: () -> Unit,
    onEditPiece: (ArtPiece) -> Unit,
    onUpdatePiece: (ArtPiece) -> Unit
) {
    val context = LocalContext.current

    val hasGlbModel = remember(artPiece) {
        (!artPiece.localModelPath.isNullOrBlank() && File(artPiece.localModelPath).exists()) ||
        (!artPiece.remoteModelUrl.isNullOrBlank() && 
            (artPiece.remoteModelUrl.endsWith(".glb", ignoreCase = true) || artPiece.remoteModelUrl.endsWith(".gltf", ignoreCase = true)))
    }

    val modelUrl = remember(artPiece, hasGlbModel) {
        if (!hasGlbModel) {
            null
        } else if (!artPiece.localModelPath.isNullOrBlank()) {
            val file = File(artPiece.localModelPath)
            if (file.exists()) {
                "https://appassets.androidplatform.net/storage/models/${file.name}"
            } else null
        } else if (!artPiece.remoteModelUrl.isNullOrBlank()) {
            artPiece.remoteModelUrl
        } else null
    }

    val encodedModelUrl = remember(modelUrl) {
        modelUrl?.let { URLEncoder.encode(it, StandardCharsets.UTF_8.toString()) }
    }

    var isPageLoading by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var is3dRotating by remember { mutableStateOf(true) }
    var showUploadDialog by remember { mutableStateOf(false) }
    var showImageViewer by remember { mutableStateOf(false) }
    var isCardExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(isPageLoading) {
        if (isPageLoading) {
            delay(1500)
            isPageLoading = false
        }
    }

    val assetLoader = remember {
        WebViewAssetLoader.Builder()
            .setDomain("appassets.androidplatform.net")
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .addPathHandler("/storage/", WebViewAssetLoader.InternalStoragePathHandler(context, context.filesDir))
            .build()
    }

    val isDemo = remember(artPiece.technique) {
        artPiece.technique.contains("Muestra", ignoreCase = true) || 
        artPiece.technique.contains("Demostración", ignoreCase = true)
    }

    val has360Images = artPiece.allImages.size >= 2
    val isTurntableTechnique = artPiece.technique.contains("360", ignoreCase = true) ||
                              artPiece.technique.contains("Turntable", ignoreCase = true)

    var currentViewMode by remember(artPiece, hasGlbModel) {
        mutableStateOf(if (hasGlbModel && !isTurntableTechnique) "3D" else "360")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (artPiece.title.isBlank()) "Escultura 3D" else artPiece.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (currentViewMode == "360" || !hasGlbModel) {
                                if (artPiece.allImages.size > 1) "Visor 360° • Registro Multivista" else "Visor de Detalle • Fotografía"
                            } else if (isDemo) {
                                "Visor 3D • Malla Patrimonial"
                            } else {
                                "Visor 3D • Malla Volumétrica GLB"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                actions = {
                    if (artPiece.allImages.isNotEmpty()) {
                        IconButton(onClick = { showImageViewer = true }) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = "Ver Fotos de Captura"
                            )
                        }
                    }
                    if (!artPiece.isExternalCollection) {
                        IconButton(onClick = { onEditPiece(artPiece) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar Ficha Técnica"
                            )
                        }
                    }
                    IconButton(onClick = { showUploadDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Subir Modelo 3D"
                        )
                    }
                    IconButton(onClick = onShowWikitext) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = "Ficha Wikimedia"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFF18191B))
        ) {
            if (currentViewMode == "360" || !hasGlbModel) {
                // Modo 1: Visor Interactivo 360° Turntable (Museo)
                if (artPiece.allImages.isNotEmpty()) {
                    InteractiveTurntableViewer(
                        imagePaths = artPiece.allImages,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No hay fotografías disponibles para esta obra",
                            color = Color.LightGray,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else if (encodedModelUrl != null) {
                // Modo 2: Malla 3D Volumétrica .GLB con Model-Viewer
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = true
                                allowContentAccess = true
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                useWideViewPort = true
                                loadWithOverviewMode = true
                            }
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val url = request?.url ?: return null
                                    val response = assetLoader.shouldInterceptRequest(url)
                                    if (response != null && url.path?.endsWith(".glb", ignoreCase = true) == true) {
                                        response.mimeType = "model/gltf-binary"
                                    } else if (response != null && url.path?.endsWith(".js", ignoreCase = true) == true) {
                                        response.mimeType = "application/javascript"
                                    }
                                    return response
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isPageLoading = true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isPageLoading = false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    isPageLoading = false
                                }
                            }
                            loadUrl("https://appassets.androidplatform.net/assets/model_viewer.html?model=$encodedModelUrl")
                            webViewRef = this
                        }
                    },
                    update = { wv ->
                        webViewRef = wv
                    }
                )

                // Controles flotantes en modo Malla 3D (Auto-rotar y Centrar cámara)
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
                        IconButton(
                            onClick = {
                                is3dRotating = !is3dRotating
                                webViewRef?.evaluateJavascript("toggleAutoRotate()", null)
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (is3dRotating) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (is3dRotating) "Pausar Giro" else "Auto Giro 3D",
                                tint = if (is3dRotating) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }

                        IconButton(
                            onClick = {
                                webViewRef?.evaluateJavascript("resetCamera()", null)
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = "Centrar Cámara",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Selector flotante para alternar entre Malla 3D y Visor 360° (si ambos están disponibles)
            if (hasGlbModel && has360Images) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xDD1B1D22),
                    tonalElevation = 6.dp,
                    border = BorderStroke(1.dp, Color(0x33FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = currentViewMode == "3D",
                            onClick = { currentViewMode = "3D" },
                            label = { Text("🏛️ Malla 3D") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                        FilterChip(
                            selected = currentViewMode == "360",
                            onClick = { currentViewMode = "360" },
                            label = { Text("🔄 Visor 360°") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // Tarjeta de información compacta / colapsable
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .animateContentSize(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                if (!isCardExpanded) {
                    // Modo colapsado: Barra delgada y elegante que no estorba
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isCardExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (artPiece.title.isBlank()) "Pieza Patrimonial 3D" else artPiece.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (currentViewMode == "360" || !hasGlbModel) {
                                    if (artPiece.allImages.size > 1) "360° Museo" else "Foto Frontal"
                                } else if (isDemo) "Muestra" else "Malla 3D",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showUploadDialog = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = "Subir",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { isCardExpanded = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Expandir",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    // Modo expandido: Ficha técnica completa y organizada
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Cabecera: Título + Badge + Botón Minimizar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (artPiece.title.isBlank()) "Pieza Patrimonial 3D" else artPiece.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (artPiece.author.isBlank()) "Autor: Desconocido" else "Autor: ${artPiece.author}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = if (currentViewMode == "360" || !hasGlbModel) {
                                            if (artPiece.allImages.size > 1) "360° Museo" else "Foto Frontal"
                                        } else if (isDemo) "Muestra" else "Malla 3D",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { isCardExpanded = false },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Minimizar",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            thickness = 0.8.dp
                        )

                        // Cuadrícula de metadatos ordenados
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (artPiece.dateOrPeriod.isNotBlank()) {
                                MetadataMiniRow(label = "Datación", value = artPiece.dateOrPeriod)
                            }
                            if (artPiece.originSite.isNotBlank()) {
                                MetadataMiniRow(label = "Procedencia", value = artPiece.originSite)
                            }
                            if (artPiece.technique.isNotBlank()) {
                                MetadataMiniRow(label = "Técnica", value = artPiece.technique)
                            }
                            if (artPiece.dimensions.isNotBlank()) {
                                MetadataMiniRow(label = "Dimensiones", value = artPiece.dimensions)
                            }
                            if (artPiece.institution.isNotBlank()) {
                                MetadataMiniRow(label = "Institución", value = artPiece.institution)
                            }
                            MetadataMiniRow(label = "Licencia", value = artPiece.license.title)
                        }

                        if (artPiece.description.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = artPiece.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                    lineHeight = 18.sp
                                )
                            }
                        }

                        if (artPiece.allImages.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showImageViewer = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ver Fotos de Captura (${artPiece.allImages.size})")
                            }
                        }

                        // Botones de acción inferiores
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!artPiece.isExternalCollection) {
                                OutlinedButton(
                                    onClick = { onEditPiece(artPiece) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Editar", maxLines = 1)
                                }
                            }

                            Button(
                                onClick = { showUploadDialog = true },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Publicar", maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = onShowWikitext,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wiki")
                            }
                        }
                    }
                }
            }

            if (isPageLoading && currentViewMode == "3D" && hasGlbModel) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (showUploadDialog) {
        PlatformUploadDialog(
            artPiece = artPiece,
            onSuccess = { updated ->
                onUpdatePiece(updated)
                showUploadDialog = false
                Toast.makeText(context, "Modelo 3D registrado para publicación abierta", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showUploadDialog = false }
        )
    }

    if (showImageViewer) {
        ImageViewerDialog(
            artPiece = artPiece,
            onDismiss = { showImageViewer = false },
            onEditPiece = onEditPiece
        )
    }
}

@Composable
private fun MetadataMiniRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
