package com.coafina.glamscanner

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import coil.Coil
import coil.ImageLoader
import com.coafina.glamscanner.data.local.UserPreferences
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.model.LicenseType
import com.coafina.glamscanner.data.remote.OpenMuseumService
import com.coafina.glamscanner.data.repository.ArtRepository
import com.coafina.glamscanner.ui.capture3d.Capture3DScreen
import com.coafina.glamscanner.ui.catalog.CatalogScreen
import com.coafina.glamscanner.ui.dialogs.ArtPieceDetailDialog
import com.coafina.glamscanner.ui.dialogs.WikimediaExportDialog
import com.coafina.glamscanner.ui.explore.ExploreMuseumsScreen
import com.coafina.glamscanner.ui.export.ExportArchiveScreen
import com.coafina.glamscanner.ui.metadata.MetadataEditScreen
import com.coafina.glamscanner.ui.scanhub.ScanHubScreen
import com.coafina.glamscanner.ui.settings.SettingsScreen
import com.coafina.glamscanner.ui.theme.GLAMScannerTheme
import com.coafina.glamscanner.ui.tour.*
import com.coafina.glamscanner.ui.viewer3d.Model3DViewerScreen
import com.coafina.glamscanner.utils.FileUtils
import com.coafina.glamscanner.utils.MuseumQRScanner
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight

enum class MainNavTab(val label: String, val icon: ImageVector) {
    CATALOG("Catálogo", Icons.Default.Museum),
    EXPLORE("Explorar", Icons.Default.Public),
    SCAN("Digitalizar", Icons.Default.CameraAlt),
    EXPORT("Exportar", Icons.Default.Archive)
}

sealed interface Screen {
    data class Main(val tab: MainNavTab = MainNavTab.CATALOG) : Screen
    data class MetadataEdit(val piece: ArtPiece, val isNew: Boolean = false) : Screen
    data class View3D(val piece: ArtPiece) : Screen
    data object Capture3D : Screen
    data object Settings : Screen
}

class MainActivity : ComponentActivity() {

    private lateinit var repository: ArtRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = ArtRepository(applicationContext)

        // Configurar Coil con User-Agent institucional para permitir descargas de Wikimedia y The Met
        val imageLoader = ImageLoader.Builder(this)
            .okHttpClient {
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request().newBuilder()
                            .header("User-Agent", "GLAMScanner/1.0 (https://coafina.org; contact@coafina.org)")
                            .build()
                        chain.proceed(req)
                    }
                    .build()
            }
            .crossfade(true)
            .build()
        Coil.setImageLoader(imageLoader)

        setContent {
            GLAMScannerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GLAMApp(activity = this, repository = repository)
                }
            }
        }
    }
}

@Composable
fun GLAMApp(
    activity: Activity,
    repository: ArtRepository
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { UserPreferences(context) }
    val pieces by repository.artPieces.collectAsState()
    val categories by repository.categories.collectAsState()

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Main(MainNavTab.CATALOG)) }
    var selectedTab by remember { mutableStateOf(MainNavTab.CATALOG) }
    var pieceForWikitextFromViewer by remember { mutableStateOf<ArtPiece?>(null) }
    var qrScannedPiece by remember { mutableStateOf<ArtPiece?>(null) }

    // Controlador del Tour Interactivo (Spotlight guiado en pantalla)
    val tourState = rememberInteractiveTourState(initialActive = !prefs.hasCompletedOnboarding)

    LaunchedEffect(tourState.currentStepIndex, tourState.isTourActive) {
        if (tourState.isTourActive) {
            tourState.currentStep?.let { step ->
                if (currentScreen !is Screen.Main) {
                    currentScreen = Screen.Main(step.requiredTab)
                }
                if (selectedTab != step.requiredTab) {
                    selectedTab = step.requiredTab
                }
            }
        }
    }

    // Interceptar botón atrás físico para regresar al catálogo en lugar de salir de la aplicación
    BackHandler(enabled = currentScreen !is Screen.Main || selectedTab != MainNavTab.CATALOG) {
        if (currentScreen !is Screen.Main) {
            currentScreen = Screen.Main(selectedTab)
        } else if (selectedTab != MainNavTab.CATALOG) {
            selectedTab = MainNavTab.CATALOG
        }
    }

    // Escáner de Cédula QR para visitantes de sala
    val triggerQrScan = {
        MuseumQRScanner.startScan(
            context = context,
            onSuccess = { rawQr ->
                coroutineScope.launch {
                    Toast.makeText(context, "Consultando cédula...", Toast.LENGTH_SHORT).show()
                    val resolved = OpenMuseumService.resolveArtworkFromQr(rawQr, pieces)
                    if (resolved != null) {
                        qrScannedPiece = resolved
                    } else {
                        if (rawQr.startsWith("http://") || rawQr.startsWith("https://")) {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawQr))
                            context.startActivity(intent)
                        } else {
                            Toast.makeText(context, "Código QR: $rawQr", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        )
    }

    // Licencia abierta predeterminada desde ajustes
    val defaultLicense = remember(prefs.defaultLicenseCode) {
        LicenseType.entries.find { it.code == prefs.defaultLicenseCode } ?: LicenseType.CC_BY_SA
    }

    // Fallback Image Picker launcher (Gallery)
    val galleryFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val localPath = FileUtils.saveScanImageLocally(context, uri)
            val newPiece = ArtPiece(
                title = "",
                author = "",
                dateOrPeriod = "",
                category = "Pintura",
                originSite = prefs.defaultOriginSite,
                institution = prefs.defaultInstitution,
                license = defaultLicense,
                type = ArtPieceType.TWO_DIMENSIONAL,
                localImagePath = localPath,
                multiViewImages = if (localPath != null) listOf(localPath) else emptyList()
            )
            currentScreen = Screen.MetadataEdit(newPiece, isNew = true)
        }
    }

    // Google ML Kit Document Scanner setup
    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val imageUri = scanResult?.pages?.firstOrNull()?.imageUri
            if (imageUri != null) {
                val localPath = FileUtils.saveScanImageLocally(context, imageUri)
                val newPiece = ArtPiece(
                    title = "",
                    author = "",
                    dateOrPeriod = "",
                    category = "Pintura",
                    originSite = prefs.defaultOriginSite,
                    institution = prefs.defaultInstitution,
                    license = defaultLicense,
                    type = ArtPieceType.TWO_DIMENSIONAL,
                    localImagePath = localPath,
                    multiViewImages = if (localPath != null) listOf(localPath) else emptyList()
                )
                currentScreen = Screen.MetadataEdit(newPiece, isNew = true)
            } else {
                Toast.makeText(context, "No se capturó imagen", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val start2DScan = {
        try {
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(1)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()

            val scanner = GmsDocumentScanning.getClient(options)
            scanner.getStartScanIntent(activity)
                .addOnSuccessListener { intentSender ->
                    scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                }
                .addOnFailureListener {
                    Toast.makeText(context, "Abriendo selector de imágenes...", Toast.LENGTH_SHORT).show()
                    galleryFallbackLauncher.launch("image/*")
                }
        } catch (e: Exception) {
            galleryFallbackLauncher.launch("image/*")
        }
    }

    CompositionLocalProvider(LocalTourState provides tourState) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val screen = currentScreen) {
                is Screen.Main -> {
                    Scaffold(
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.background,
                                tonalElevation = 0.dp
                            ) {
                                // 1. Catálogo
                                NavigationBarItem(
                                    selected = selectedTab == MainNavTab.CATALOG,
                                    onClick = { selectedTab = MainNavTab.CATALOG },
                                    icon = { Icon(MainNavTab.CATALOG.icon, contentDescription = MainNavTab.CATALOG.label) },
                                    label = {
                                        Text(
                                            text = MainNavTab.CATALOG.label,
                                            fontWeight = if (selectedTab == MainNavTab.CATALOG) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                // 2. Explorar
                                NavigationBarItem(
                                    modifier = Modifier.tourTarget(TourTargets.NAV_EXPLORE),
                                    selected = selectedTab == MainNavTab.EXPLORE,
                                    onClick = { selectedTab = MainNavTab.EXPLORE },
                                    icon = { Icon(MainNavTab.EXPLORE.icon, contentDescription = MainNavTab.EXPLORE.label) },
                                    label = {
                                        Text(
                                            text = MainNavTab.EXPLORE.label,
                                            fontWeight = if (selectedTab == MainNavTab.EXPLORE) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                // 3. Botón Central Destacado: Escanear Cédula QR (Modo Visitante)
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        onClick = triggerQrScan,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .tourTarget(TourTargets.NAV_QR_SCANNER)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.QrCodeScanner,
                                                contentDescription = "Escanear Cédula QR",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }

                                // 4. Digitalizar
                                NavigationBarItem(
                                    modifier = Modifier.tourTarget(TourTargets.NAV_SCAN),
                                    selected = selectedTab == MainNavTab.SCAN,
                                    onClick = { selectedTab = MainNavTab.SCAN },
                                    icon = { Icon(MainNavTab.SCAN.icon, contentDescription = MainNavTab.SCAN.label) },
                                    label = {
                                        Text(
                                            text = MainNavTab.SCAN.label,
                                            fontWeight = if (selectedTab == MainNavTab.SCAN) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                // 5. Exportar
                                NavigationBarItem(
                                    modifier = Modifier.tourTarget(TourTargets.NAV_EXPORT),
                                    selected = selectedTab == MainNavTab.EXPORT,
                                    onClick = { selectedTab = MainNavTab.EXPORT },
                                    icon = { Icon(MainNavTab.EXPORT.icon, contentDescription = MainNavTab.EXPORT.label) },
                                    label = {
                                        Text(
                                            text = MainNavTab.EXPORT.label,
                                            fontWeight = if (selectedTab == MainNavTab.EXPORT) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    ) { padding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = padding.calculateBottomPadding())
                        ) {
                            when (selectedTab) {
                                MainNavTab.CATALOG -> {
                                    CatalogScreen(
                                        pieces = pieces,
                                        availableCategories = categories,
                                        onScan2DClick = { start2DScan() },
                                        onScan3DClick = { currentScreen = Screen.Capture3D },
                                        onSelectPiece = { piece ->
                                            currentScreen = Screen.MetadataEdit(piece, isNew = false)
                                        },
                                        onView3D = { piece ->
                                            currentScreen = Screen.View3D(piece)
                                        },
                                        onUpdatePiece = { updated ->
                                            repository.updatePiece(updated)
                                        },
                                        onDeletePiece = { id ->
                                            repository.deletePiece(id)
                                            Toast.makeText(context, "Obra eliminada", Toast.LENGTH_SHORT).show()
                                        },
                                        onScanQrClick = triggerQrScan,
                                        onSettingsClick = { currentScreen = Screen.Settings },
                                        onSaveArtwork = { p -> repository.addPiece(p) },
                                        onRestartTour = { tourState.startTour() }
                                    )
                                }

                                MainNavTab.EXPLORE -> {
                                    ExploreMuseumsScreen(
                                        existingPieces = pieces,
                                        onSaveToLocalCatalog = { newPiece ->
                                            repository.addPiece(newPiece)
                                        }
                                    )
                                }

                                MainNavTab.SCAN -> {
                                    ScanHubScreen(
                                        onScan2DClick = { start2DScan() },
                                        onScan3DClick = { currentScreen = Screen.Capture3D },
                                        onImportGalleryClick = { galleryFallbackLauncher.launch("image/*") },
                                        onScanQrClick = triggerQrScan
                                    )
                                }

                                MainNavTab.EXPORT -> {
                                    ExportArchiveScreen(
                                        pieces = pieces
                                    )
                                }
                            }
                        }
                    }
                }

                is Screen.Settings -> {
                    SettingsScreen(
                        onBack = { currentScreen = Screen.Main(selectedTab) },
                        onRestartTour = {
                            currentScreen = Screen.Main(MainNavTab.CATALOG)
                            tourState.startTour()
                        }
                    )
                }

                is Screen.MetadataEdit -> {
            MetadataEditScreen(
                initialPiece = screen.piece,
                availableCategories = categories,
                onAddCategory = { repository.addCategory(it) },
                onSave = { updated ->
                    if (screen.isNew) {
                        repository.addPiece(updated)
                        Toast.makeText(context, "Obra catalogada y guardada con éxito", Toast.LENGTH_SHORT).show()
                    } else {
                        repository.updatePiece(updated)
                        Toast.makeText(context, "Ficha actualizada", Toast.LENGTH_SHORT).show()
                    }
                    currentScreen = Screen.Main(MainNavTab.CATALOG)
                },
                onDelete = if (!screen.isNew) {
                    { id ->
                        repository.deletePiece(id)
                        Toast.makeText(context, "Obra eliminada", Toast.LENGTH_SHORT).show()
                        currentScreen = Screen.Main(MainNavTab.CATALOG)
                    }
                } else null,
                onBack = { currentScreen = Screen.Main(MainNavTab.CATALOG) }
            )
        }

        is Screen.View3D -> {
            Model3DViewerScreen(
                artPiece = screen.piece,
                onBack = { currentScreen = Screen.Main(MainNavTab.CATALOG) },
                onShowWikitext = { pieceForWikitextFromViewer = screen.piece },
                onEditPiece = { pieceToEdit ->
                    currentScreen = Screen.MetadataEdit(pieceToEdit, isNew = false)
                },
                onUpdatePiece = { updated -> repository.updatePiece(updated) }
            )
        }

        is Screen.Capture3D -> {
            Capture3DScreen(
                onModelReady = { newPiece3D ->
                    currentScreen = Screen.MetadataEdit(newPiece3D, isNew = true)
                },
                onBack = { currentScreen = Screen.Main(MainNavTab.CATALOG) }
            )
        }
    }

    pieceForWikitextFromViewer?.let { piece ->
        WikimediaExportDialog(
            artPiece = piece,
            onDismiss = { pieceForWikitextFromViewer = null }
        )
    }

            qrScannedPiece?.let { piece ->
                val isAlreadyInCatalog = pieces.any { it.id == piece.id }
                ArtPieceDetailDialog(
                    artPiece = piece,
                    onDismiss = { qrScannedPiece = null },
                    onEditClick = if (!piece.isExternalCollection) {
                        {
                            qrScannedPiece = null
                            currentScreen = Screen.MetadataEdit(piece, isNew = false)
                        }
                    } else null,
                    onViewImage = { _ -> },
                    onView3D = if (piece.type == ArtPieceType.THREE_DIMENSIONAL) {
                        {
                            qrScannedPiece = null
                            currentScreen = Screen.View3D(piece)
                        }
                    } else null,
                    onMuseumLabelClick = {},
                    onSaveToCatalog = if (!isAlreadyInCatalog) {
                        {
                            repository.addPiece(piece)
                            Toast.makeText(context, "Obra guardada en tu catálogo", Toast.LENGTH_SHORT).show()
                        }
                    } else null
                )
            }

            // Capa Spotlight interactiva del Tour
            if (tourState.isTourActive && currentScreen is Screen.Main) {
                SpotlightTourOverlay(
                    tourState = tourState,
                    onDismiss = {
                        prefs.hasCompletedOnboarding = true
                        selectedTab = MainNavTab.CATALOG
                    }
                )
            }
        }
    }
}
