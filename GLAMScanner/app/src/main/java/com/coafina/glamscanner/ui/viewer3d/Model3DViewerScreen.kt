package com.coafina.glamscanner.ui.viewer3d

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.*
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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

    val modelUrl = remember(artPiece) {
        if (!artPiece.localModelPath.isNullOrBlank()) {
            val file = File(artPiece.localModelPath)
            if (file.exists()) {
                "https://appassets.androidplatform.net/storage/models/${file.name}"
            } else {
                "https://appassets.androidplatform.net/assets/models/heritage_belvedere.glb"
            }
        } else if (!artPiece.remoteModelUrl.isNullOrBlank()) {
            artPiece.remoteModelUrl
        } else {
            "https://appassets.androidplatform.net/assets/models/heritage_belvedere.glb"
        }
    }

    val encodedModelUrl = remember(modelUrl) {
        URLEncoder.encode(modelUrl, StandardCharsets.UTF_8.toString())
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

    val hasGlbModel = !artPiece.localModelPath.isNullOrBlank() || !artPiece.remoteModelUrl.isNullOrBlank()
    val has360Images = artPiece.allImages.size >= 2
    val isTurntableTechnique = artPiece.technique.contains("360", ignoreCase = true) ||
                              artPiece.technique.contains("Turntable", ignoreCase = true)

    var currentViewMode by remember(artPiece) {
        mutableStateOf(if (isTurntableTechnique && has360Images) "360" else if (hasGlbModel) "3D" else "360")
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
                            text = if (currentViewMode == "360") "Visor 360° • Registro Multivista" else if (isDemo) "Visor 3D • Muestra Patrimonial" else "Visor 3D • Reconstrucción IA",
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
                    IconButton(onClick = { onEditPiece(artPiece) }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar Ficha Técnica"
                        )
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
            if (currentViewMode == "360" && has360Images) {
                // Modo 1: Visor Interactivo 360° Turntable (Museo)
                InteractiveTurntableViewer(
                    imagePaths = artPiece.allImages,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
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
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 80.dp),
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
                                    text = if (currentViewMode == "360") "360° Museo" else if (isDemo) "Muestra" else "3D IA",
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
                    // Modo expandido: Ficha técnica completa con botón para colapsar
                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (artPiece.author.isBlank()) "(Autor por catalogar)" else artPiece.author,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (isDemo) Icons.Default.Info else Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(11.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = if (isDemo) "Muestra Patrimonial" else "Modelo 3D IA",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                val dateInfo = if (artPiece.dateOrPeriod.isNotBlank()) " • ${artPiece.dateOrPeriod}" else ""
                                val originInfo = if (artPiece.originSite.isNotBlank()) " • 📍 ${artPiece.originSite}" else ""
                                Text(
                                    text = "${artPiece.technique.ifBlank { artPiece.category.ifBlank { "Escultura 3D" } }}$dateInfo$originInfo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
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

                        if (artPiece.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = artPiece.description,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (artPiece.allImages.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showImageViewer = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ver Fotos de Captura Originales (${artPiece.allImages.size})")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onEditPiece(artPiece) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Editar Ficha")
                            }

                            Button(
                                onClick = { showUploadDialog = true },
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Publicar")
                            }

                            OutlinedButton(onClick = onShowWikitext) {
                                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wiki")
                            }
                        }
                    }
                }
            }

            if (isPageLoading && currentViewMode == "3D") {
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
