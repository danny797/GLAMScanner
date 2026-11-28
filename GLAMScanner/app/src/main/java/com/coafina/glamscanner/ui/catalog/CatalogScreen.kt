package com.coafina.glamscanner.ui.catalog

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.coafina.glamscanner.BuildConfig
import com.coafina.glamscanner.R
import com.coafina.glamscanner.data.local.UserPreferences
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.remote.AppUpdateInfo
import com.coafina.glamscanner.data.remote.UpdateChecker
import com.coafina.glamscanner.data.wikimedia.WikimediaFormatter
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.coafina.glamscanner.ui.tour.TourTargets
import com.coafina.glamscanner.ui.tour.tourTarget
import com.coafina.glamscanner.ui.dialogs.ArtPieceDetailDialog
import com.coafina.glamscanner.ui.dialogs.ImageViewerDialog
import com.coafina.glamscanner.ui.dialogs.UpdateAvailableDialog
import com.coafina.glamscanner.ui.dialogs.MuseumLabelDialog
import com.coafina.glamscanner.ui.dialogs.OnboardingTourDialog
import com.coafina.glamscanner.ui.dialogs.PlatformUploadDialog
import com.coafina.glamscanner.ui.dialogs.WikimediaExportDialog
import com.coafina.glamscanner.ui.help.HelpCenterDialog
import java.io.File

enum class CatalogTab(val title: String, val icon: ImageVector) {
    LOCAL_SCANS("Escaneos", Icons.Default.CameraAlt),
    DOWNLOADED("Descargas", Icons.Default.Public),
    ALL("Todas", Icons.Default.Museum)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    pieces: List<ArtPiece>,
    availableCategories: List<String>,
    onScan2DClick: () -> Unit,
    onScan3DClick: () -> Unit,
    onSelectPiece: (ArtPiece) -> Unit,
    onView3D: (ArtPiece) -> Unit,
    onUpdatePiece: (ArtPiece) -> Unit,
    onDeletePiece: (String) -> Unit,
    onScanQrClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onSaveArtwork: (ArtPiece) -> Unit = {},
    onRestartTour: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { UserPreferences(context) }
    var selectedCatalogTab by remember { mutableStateOf(CatalogTab.LOCAL_SCANS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    var pieceForWikitext by remember { mutableStateOf<ArtPiece?>(null) }
    var pieceForUpload by remember { mutableStateOf<ArtPiece?>(null) }
    var pieceForImageViewer by remember { mutableStateOf<Pair<ArtPiece, Int>?>(null) }
    var pieceForMuseumLabel by remember { mutableStateOf<ArtPiece?>(null) }
    var pieceForDetail by remember { mutableStateOf<ArtPiece?>(null) }
    var pieceToDelete by remember { mutableStateOf<ArtPiece?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var updateInfoForDialog by remember { mutableStateOf<AppUpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        val result = UpdateChecker.check()
        if (result.isSuccess) {
            val info = result.getOrNull()
            if (info?.hasUpdate == true) {
                updateInfoForDialog = info
            }
        }
    }

    val localCount = remember(pieces) { pieces.count { !it.isExternalCollection } }
    val downloadedCount = remember(pieces) { pieces.count { it.isExternalCollection } }
    val totalCount = remember(pieces) { pieces.size }

    // Categorías disponibles
    val displayedCategories = remember(pieces, availableCategories) {
        val existingInPieces = pieces.map { it.category.trim() }.filter { it.isNotBlank() }
        (existingInPieces + availableCategories).distinct()
    }

    val filteredPieces = remember(pieces, selectedCatalogTab, selectedCategoryFilter, searchQuery) {
        val query = searchQuery.trim().lowercase()
        pieces.filter { piece ->
            val matchesTab = when (selectedCatalogTab) {
                CatalogTab.LOCAL_SCANS -> !piece.isExternalCollection
                CatalogTab.DOWNLOADED -> piece.isExternalCollection
                CatalogTab.ALL -> true
            }
            val matchesCat = selectedCategoryFilter == null ||
                piece.category.equals(selectedCategoryFilter, ignoreCase = true)
            val matchesQuery = query.isEmpty() ||
                piece.title.lowercase().contains(query) ||
                piece.author.lowercase().contains(query) ||
                piece.originSite.lowercase().contains(query) ||
                piece.institution.lowercase().contains(query) ||
                piece.technique.lowercase().contains(query)
            matchesTab && matchesCat && matchesQuery
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = "Logo GLAMScanner",
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Text(
                                text = "GLAMScanner",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "CLISI",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Preservación Patrimonial • CoAfina 2026",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    // Biblioteca de Ayuda y FAQ
                    IconButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier.tourTarget(TourTargets.TOP_HELP)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Guía & FAQ",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Ajustes de la App
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.tourTarget(TourTargets.TOP_SETTINGS)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Acerca de / Información Institucional
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Información CoAfina 2026",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
        ) {
            // Selector de Colección Compacto (Escaneos vs Descargas vs Todas)
            TabRow(
                selectedTabIndex = selectedCatalogTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {}
            ) {
                CatalogTab.values().forEach { tab ->
                    val isSelected = selectedCatalogTab == tab
                    val count = when (tab) {
                        CatalogTab.LOCAL_SCANS -> localCount
                        CatalogTab.DOWNLOADED -> downloadedCount
                        CatalogTab.ALL -> totalCount
                    }
                    Tab(
                        selected = isSelected,
                        onClick = { selectedCatalogTab = tab },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // Barra de Búsqueda en Tiempo Real
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                placeholder = { Text("Buscar por título, autor, sitio...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            )

            // Menú Desplegable de Categorías
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { categoryDropdownExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Filtrar por Categoría",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (selectedCategoryFilter == null) {
                                        "Todas las categorías (${pieces.size})"
                                    } else {
                                        val count = pieces.count { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
                                        "$selectedCategoryFilter ($count)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedCategoryFilter == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedCategoryFilter != null) {
                                IconButton(
                                    onClick = { selectedCategoryFilter = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpiar filtro",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (categoryDropdownExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                contentDescription = "Desplegar menú de categorías",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Todas las categorías",
                                        fontWeight = if (selectedCategoryFilter == null) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedCategoryFilter == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "${pieces.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                selectedCategoryFilter = null
                                categoryDropdownExpanded = false
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    tint = if (selectedCategoryFilter == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                        )

                        HorizontalDivider()

                        displayedCategories.forEach { cat ->
                            val count = pieces.count { it.category.equals(cat, ignoreCase = true) }
                            val isSelected = selectedCategoryFilter.equals(cat, ignoreCase = true)

                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cat,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (count > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    selectedCategoryFilter = cat
                                    categoryDropdownExpanded = false
                                },
                                trailingIcon = {
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = "Seleccionado", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (filteredPieces.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (selectedCatalogTab) {
                                        CatalogTab.LOCAL_SCANS -> Icons.Default.CameraAlt
                                        CatalogTab.DOWNLOADED -> Icons.Default.Public
                                        CatalogTab.ALL -> Icons.Default.Museum
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "Sin resultados para \"$searchQuery\""
                                selectedCategoryFilter != null -> "No hay obras en '$selectedCategoryFilter'"
                                selectedCatalogTab == CatalogTab.LOCAL_SCANS -> "Sin digitalizaciones locales"
                                selectedCatalogTab == CatalogTab.DOWNLOADED -> "Sin obras descargadas"
                                else -> "Catálogo vacío"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when {
                                searchQuery.isNotBlank() || selectedCategoryFilter != null ->
                                    "Prueba cambiando el término de búsqueda o seleccionando otra categoría."
                                selectedCatalogTab == CatalogTab.LOCAL_SCANS ->
                                    "Digitaliza pinturas 2D o piezas 3D/360° con sensor de nivel usando la pestaña 'Digitalizar'."
                                selectedCatalogTab == CatalogTab.DOWNLOADED ->
                                    "Explora y descarga obras de acceso abierto de The Met y Wikimedia desde la pestaña 'Explorar'."
                                else ->
                                    "Empieza a capturar patrimonio o descarga obras abiertas para tus investigaciones."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(filteredPieces, key = { _, piece -> piece.id }) { index, piece ->
                        ArtPieceCard(
                            piece = piece,
                            isFirstCard = index == 0,
                            onClick = { pieceForDetail = piece },
                            onDetailClick = { pieceForDetail = piece },
                            onViewImageClick = { pieceForImageViewer = Pair(piece, 0) },
                            onEditClick = if (!piece.isExternalCollection) { { onSelectPiece(piece) } } else null,
                            onUploadClick = { pieceForUpload = piece },
                            onWikitextClick = { pieceForWikitext = piece },
                            onMuseumLabelClick = { pieceForMuseumLabel = piece },
                            onView3DClick = { onView3D(piece) },
                            onDeleteClick = { pieceToDelete = piece }
                        )
                    }
                }
            }
        }
    }

    pieceForDetail?.let { piece ->
        val isAlreadyInCatalog = pieces.any { it.id == piece.id }
        ArtPieceDetailDialog(
            artPiece = piece,
            onDismiss = { pieceForDetail = null },
            onEditClick = if (!piece.isExternalCollection) {
                {
                    pieceForDetail = null
                    onSelectPiece(piece)
                }
            } else null,
            onViewImage = { idx ->
                pieceForImageViewer = Pair(piece, idx)
            },
            onView3D = if (piece.type == ArtPieceType.THREE_DIMENSIONAL) {
                {
                    pieceForDetail = null
                    onView3D(piece)
                }
            } else null,
            onMuseumLabelClick = {
                pieceForMuseumLabel = piece
            },
            onUploadClick = if (!piece.isExternalCollection) {
                {
                    pieceForUpload = piece
                }
            } else null,
            onDeleteClick = if (!piece.isExternalCollection) {
                {
                    val toDelete = piece
                    pieceForDetail = null
                    pieceToDelete = toDelete
                }
            } else null,
            onSaveToCatalog = if (!isAlreadyInCatalog) {
                {
                    onSaveArtwork(piece)
                    Toast.makeText(context, "Obra guardada en tu catálogo", Toast.LENGTH_SHORT).show()
                }
            } else null
        )
    }

    pieceForUpload?.let { piece ->
        PlatformUploadDialog(
            artPiece = piece,
            onSuccess = { updated ->
                onUpdatePiece(updated)
                pieceForUpload = null
                Toast.makeText(context, "Estado de publicación actualizado", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { pieceForUpload = null }
        )
    }

    pieceForWikitext?.let { piece ->
        WikimediaExportDialog(
            artPiece = piece,
            onDismiss = { pieceForWikitext = null }
        )
    }

    pieceForImageViewer?.let { (piece, index) ->
        ImageViewerDialog(
            artPiece = piece,
            initialImageIndex = index,
            onDismiss = { pieceForImageViewer = null },
            onEditPiece = { p ->
                pieceForImageViewer = null
                onSelectPiece(p)
            },
            onView3D = { p ->
                pieceForImageViewer = null
                onView3D(p)
            }
        )
    }

    pieceForMuseumLabel?.let { piece ->
        MuseumLabelDialog(
            artPiece = piece,
            onDismiss = { pieceForMuseumLabel = null }
        )
    }

    pieceToDelete?.let { piece ->
        AlertDialog(
            onDismissRequest = { pieceToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Confirmar eliminación",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "¿Eliminar obra del catálogo?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Estás a punto de borrar del catálogo la obra:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "«${if (piece.title.isBlank()) "(Sin título)" else piece.title}»",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "⚠️ Por seguridad patrimonial, esta acción no se puede deshacer y eliminará tanto la ficha técnica como sus archivos locales asociados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = piece.id
                        pieceToDelete = null
                        onDeletePiece(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Sí, eliminar", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pieceToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showInfoDialog) {
        Dialog(onDismissRequest = { showInfoDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header con logo e institución
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = "Logo GLAMScanner",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column {
                            Text(
                                text = "GLAMScanner",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Hackathon CoAfina 2026 • v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Contexto del Reto 6 y CLISI
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "🏛️ Reto 6: «Del cajón del museo a los datos abiertos»",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Promovido por CLISI (Centro de Licenciamiento e Innovación Social). Digitalización patrimonial accesible de bienes culturales para su preservación y difusión abierta.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Sección Equipo de Desarrollo
                    Text(
                        text = "EQUIPO DE DESARROLLO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TeamMemberRow(name = "Daniel Rodríguez")
                        TeamMemberRow(name = "Patricia Rosales")
                        TeamMemberRow(name = "Yariana Orozco")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Capacidades del Sistema
                    Text(
                        text = "✨ CAPACIDADES CLAVE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    Text(
                        text = "• Digitalización 2D con auto-corte y rectificación geométrica (Google ML Kit).\n" +
                               "• Visor 360° interactivo asistido por Giroscopio y Nivel de Horizonte físico.\n" +
                               "• 100% Funcional sin créditos ni APIs de pago en la nube.\n" +
                               "• Exportación de metadatos abiertos (Wikimedia Commons, Zenodo, Wikidata).\n" +
                               "• Gestión de licencias abiertas Creative Commons y Dominio Público.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { showInfoDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cerrar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    updateInfoForDialog?.let { updateInfo ->
        UpdateAvailableDialog(
            updateInfo = updateInfo,
            onDismiss = { updateInfoForDialog = null }
        )
    }

    if (showHelpDialog) {
        HelpCenterDialog(
            onDismiss = { showHelpDialog = false },
            onRestartTour = {
                showHelpDialog = false
                onRestartTour()
            }
        )
    }
}

@Composable
private fun TeamMemberRow(name: String, role: String? = null) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!role.isNullOrBlank()) {
                    Text(
                        text = role,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ArtPieceCard(
    piece: ArtPiece,
    isFirstCard: Boolean = false,
    onClick: () -> Unit,
    onDetailClick: () -> Unit,
    onViewImageClick: () -> Unit,
    onEditClick: (() -> Unit)?,
    onUploadClick: () -> Unit,
    onWikitextClick: () -> Unit,
    onMuseumLabelClick: () -> Unit,
    onView3DClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            // Media Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(135.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable {
                        if (piece.type == ArtPieceType.THREE_DIMENSIONAL) {
                            onView3DClick()
                        } else {
                            onViewImageClick()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (!piece.localImagePath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(piece.localImagePath),
                        contentDescription = piece.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (piece.type == ArtPieceType.THREE_DIMENSIONAL) Icons.Default.ViewInAr else Icons.Default.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (piece.type == ArtPieceType.THREE_DIMENSIONAL) "3D / 360°" else "2D Escaneo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Fila de Badges Superiores con Espaciado Garantizado (Sin Solapamiento)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tipo técnico compacto: 🖼️ 2D vs 🔄 360°
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (piece.type == ArtPieceType.THREE_DIMENSIONAL) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = if (piece.type == ArtPieceType.THREE_DIMENSIONAL) {
                                if (piece.allImages.size > 1) "🔄 360°" else "🏛️ 3D"
                            } else {
                                "🖼️ 2D"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (piece.type == ArtPieceType.THREE_DIMENSIONAL) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Procedencia / Estado: 📸 Local vs ✓ En Línea vs 🏛️ The Met vs 🌐 Wikimedia
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            piece.isExternalCollection -> MaterialTheme.colorScheme.secondary
                            piece.isSyncedWithWikimedia -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                        },
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        Text(
                            text = when {
                                piece.isExternalCollection -> {
                                    if (piece.institution.contains("Met", ignoreCase = true)) "🏛️ The Met"
                                    else "🌐 Wikimedia"
                                }
                                piece.isSyncedWithWikimedia -> "✓ En Línea"
                                else -> "📸 Local"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                piece.isExternalCollection -> MaterialTheme.colorScheme.onSecondary
                                piece.isSyncedWithWikimedia -> MaterialTheme.colorScheme.onTertiary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Text Info
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = if (piece.title.isBlank()) "(Sin título)" else piece.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (piece.title.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (piece.author.isBlank()) "(Autor no especificado)" else piece.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (piece.category.isNotBlank()) {
                    Text(
                        text = "🏷️ ${piece.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (piece.originSite.isNotBlank()) {
                    Text(
                        text = "📍 ${piece.originSite}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (piece.dateOrPeriod.isNotBlank()) {
                    Text(
                        text = "🗓️ ${piece.dateOrPeriod}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = piece.license.code,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Fila de botones de acción
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDetailClick,
                        modifier = Modifier
                            .size(32.dp)
                            .then(if (isFirstCard) Modifier.tourTarget(TourTargets.CATALOG_CARD) else Modifier)
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = "Ver Ficha Técnica",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = if (isFirstCard) Modifier.tourTarget(TourTargets.CATALOG_CARD_ACTIONS) else Modifier
                    ) {
                        IconButton(onClick = onMuseumLabelClick, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.QrCode2,
                                contentDescription = "Cédula de Sala con QR",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(onClick = onUploadClick, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.CloudUpload,
                                contentDescription = "Subir a Wikimedia",
                                tint = if (piece.isSyncedWithWikimedia) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(onClick = onDeleteClick, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Eliminar del catálogo",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
