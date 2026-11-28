package com.coafina.glamscanner.ui.metadata

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.model.LicenseType
import com.coafina.glamscanner.ui.dialogs.ImageViewerDialog
import com.coafina.glamscanner.ui.dialogs.PlatformUploadDialog
import com.coafina.glamscanner.ui.dialogs.WikimediaExportDialog
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetadataEditScreen(
    initialPiece: ArtPiece,
    availableCategories: List<String>,
    onAddCategory: (String) -> Unit,
    onSave: (ArtPiece) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // Empty by default if blank, no forced text
    var title by remember { mutableStateOf(initialPiece.title) }
    var author by remember { mutableStateOf(initialPiece.author) }
    var dateOrPeriod by remember { mutableStateOf(initialPiece.dateOrPeriod) }
    var category by remember { mutableStateOf(initialPiece.category.ifBlank { if (initialPiece.type == ArtPieceType.THREE_DIMENSIONAL) "Escultura" else "Pintura" }) }
    var originSite by remember { mutableStateOf(initialPiece.originSite) }
    var technique by remember { mutableStateOf(initialPiece.technique) }
    var dimensions by remember { mutableStateOf(initialPiece.dimensions) }
    var institution by remember { mutableStateOf(initialPiece.institution) }
    var description by remember { mutableStateOf(initialPiece.description) }
    var wikidataId by remember { mutableStateOf(initialPiece.wikidataId ?: "") }
    var selectedLicense by remember { mutableStateOf(initialPiece.license) }

    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }

    var showWikitextDialog by remember { mutableStateOf(false) }
    var showUploadDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showImageViewer by remember { mutableStateOf(false) }
    var selectedViewerIndex by remember { mutableIntStateOf(0) }

    val currentPiece = remember(
        title, author, dateOrPeriod, category, originSite, technique, dimensions, institution, description, wikidataId, selectedLicense,
        initialPiece.isSyncedWithWikimedia, initialPiece.externalUrl
    ) {
        initialPiece.copy(
            title = title.trim(),
            author = author.trim(),
            dateOrPeriod = dateOrPeriod.trim(),
            category = category.trim(),
            originSite = originSite.trim(),
            technique = technique.trim(),
            dimensions = dimensions.trim(),
            institution = institution.trim(),
            description = description.trim(),
            wikidataId = wikidataId.trim().ifBlank { null },
            license = selectedLicense
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ficha Técnica GLAM",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    onDelete?.let {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Eliminar Obra",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(onClick = { showUploadDialog = true }) {
                        Icon(Icons.Default.CloudUpload, contentDescription = "Subir a Plataforma")
                    }
                    IconButton(onClick = { showWikitextDialog = true }) {
                        Icon(Icons.Default.Code, contentDescription = "Previsualizar Wikimedia")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showUploadDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Subir")
                    }

                    Button(
                        onClick = {
                            if (category.isNotBlank()) {
                                onAddCategory(category)
                            }
                            onSave(currentPiece)
                        },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar")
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Preview Image / Badge
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(85.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (currentPiece.allImages.isNotEmpty()) {
                                    selectedViewerIndex = 0
                                    showImageViewer = true
                                }
                            }
                    ) {
                        if (!initialPiece.localImagePath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(initialPiece.localImagePath),
                                contentDescription = "Escaneo de la obra",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0x99000000),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ZoomIn,
                                    contentDescription = "Ampliar imagen",
                                    tint = Color.White,
                                    modifier = Modifier.padding(3.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (initialPiece.type == ArtPieceType.THREE_DIMENSIONAL) "🗿 3D" else "🎨 2D",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SuggestionChip(
                                onClick = {},
                                label = { Text(category.ifBlank { initialPiece.type.label }) }
                            )
                            if (initialPiece.isSyncedWithWikimedia) {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text("✓ En Línea", color = MaterialTheme.colorScheme.primary) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (title.isBlank()) "(Sin título)" else title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (title.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = if (originSite.isBlank()) (if (institution.isBlank()) "Sin procedencia registrada" else institution) else originSite,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            maxLines = 1
                        )

                        if (currentPiece.allImages.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "🔍 Toca la foto para ampliar en HD",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Carrusel de Fotos de Captura IA si hay más de 1 imagen (e.g. Escultura 3D)
            if (currentPiece.allImages.size > 1) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📸 Fotos de Captura Multivista (${currentPiece.allImages.size} vistas):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    selectedViewerIndex = 0
                                    showImageViewer = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ver Todas", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        val angleLabels = listOf("Frente", "Derecha", "Espalda", "Izquierda")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(currentPiece.allImages) { idx, path ->
                                val label = angleLabels.getOrNull(idx) ?: "Vista ${idx + 1}"
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.clickable {
                                        selectedViewerIndex = idx
                                        showImageViewer = true
                                    }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(4.dp)
                                    ) {
                                        AsyncImage(
                                            model = File(path),
                                            contentDescription = label,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val placeholderAlpha = 0.45f

            // 1. Título de la Obra
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título de la Obra") },
                placeholder = {
                    Text(
                        "Ej. Retrato de Bolívar, Paisaje de Mérida, La Pata Daisy...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 2. Categoría de la Obra (Con selector y opción de añadir nueva)
            ExposedDropdownMenuBox(
                expanded = categoryDropdownExpanded,
                onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoría Patrimonial") },
                    placeholder = {
                        Text(
                            "Selecciona o escribe (Pintura, Escultura, Vitral...)",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = categoryDropdownExpanded,
                    onDismissRequest = { categoryDropdownExpanded = false }
                ) {
                    availableCategories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                categoryDropdownExpanded = false
                            }
                        )
                    }
                    Divider()
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("➕ Crear nueva categoría...", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        },
                        onClick = {
                            categoryDropdownExpanded = false
                            showNewCategoryDialog = true
                        }
                    )
                }
            }

            // 3. Autor y Fecha / Época / Siglo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Autor / Artista") },
                    placeholder = {
                        Text(
                            "Ej. Arturo Michelena, Tito Salas, Anónimo...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                        )
                    },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )

                OutlinedTextField(
                    value = dateOrPeriod,
                    onValueChange = { dateOrPeriod = it },
                    label = { Text("Fecha / Época / Siglo") },
                    placeholder = {
                        Text(
                            "Ej. 1896, Siglo XIX, Época Colonial, c. 1920...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                        )
                    },
                    modifier = Modifier.weight(1.1f),
                    singleLine = true
                )
            }

            // 4. Sitio de origen / Procedencia
            OutlinedTextField(
                value = originSite,
                onValueChange = { originSite = it },
                label = { Text("Sitio de Origen / Procedencia") },
                placeholder = {
                    Text(
                        "Ej. Mérida, Parroquia San Juan, Caracas, Coro, Valle del Mocotíes...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 5. Técnica y Dimensiones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = technique,
                    onValueChange = { technique = it },
                    label = { Text("Técnica / Material") },
                    placeholder = {
                        Text(
                            "Ej. Óleo sobre lienzo, Bronce fundido, Vitral emplomado...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                OutlinedTextField(
                    value = dimensions,
                    onValueChange = { dimensions = it },
                    label = { Text("Dimensiones") },
                    placeholder = {
                        Text(
                            "Ej. 120 x 85 cm, Alto: 30 cm...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            // 6. Institución Custodia
            OutlinedTextField(
                value = institution,
                onValueChange = { institution = it },
                label = { Text("Institución Custodia (Museo)") },
                placeholder = {
                    Text(
                        "Ej. Galería de Arte Nacional, Museo de Ciencias...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 7. Identificador Wikidata
            OutlinedTextField(
                value = wikidataId,
                onValueChange = { wikidataId = it },
                label = { Text("Identificador Wikidata (Opcional)") },
                placeholder = {
                    Text(
                        "Ej. Q3329486 (identificador del museo, autor u objeto)...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 8. Descripción / Contexto Histórico
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción / Contexto Histórico") },
                placeholder = {
                    Text(
                        "Detalles sobre el tema, procedencia histórica o estado de conservación...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = placeholderAlpha)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )

            // 9. Creative Commons Wizard Section
            Text(
                text = "Licenciamiento Abierto (Creative Commons)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = "Selecciona la licencia adecuada para que la obra pueda preservarse y difundirse en Wikimedia Commons.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LicenseType.values().forEach { license ->
                val isSelected = selectedLicense == license
                val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedLicense = license }
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedLicense = license }
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = license.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = license.shortDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AssistChip(
                            onClick = {},
                            label = { Text(license.code, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    if (showNewCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("Nueva Categoría del Museo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ingresa el nombre de la nueva categoría (ej. Vitral, Armería, Máscaras, Orfebrería):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newCategoryInput,
                        onValueChange = { newCategoryInput = it },
                        placeholder = { Text("Nombre de la categoría") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCategoryInput.trim()
                        if (trimmed.isNotBlank()) {
                            onAddCategory(trimmed)
                            category = trimmed
                            newCategoryInput = ""
                            showNewCategoryDialog = false
                            Toast.makeText(context, "Categoría '$trimmed' añadida", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Añadir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showWikitextDialog) {
        WikimediaExportDialog(
            artPiece = currentPiece,
            onDismiss = { showWikitextDialog = false }
        )
    }

    if (showUploadDialog) {
        PlatformUploadDialog(
            artPiece = currentPiece,
            onSuccess = { updated ->
                onSave(updated)
                showUploadDialog = false
                Toast.makeText(context, "Estado de subida actualizado", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showUploadDialog = false }
        )
    }

    if (showDeleteDialog && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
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
                    text = "¿Eliminar obra patrimonial?",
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
                        text = "«${if (title.isBlank()) "(Sin título)" else title}»",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "⚠️ Por seguridad patrimonial, esta acción no se puede deshacer y eliminará su registro y archivos locales asociados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(initialPiece.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Sí, eliminar", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showImageViewer) {
        ImageViewerDialog(
            artPiece = currentPiece,
            initialImageIndex = selectedViewerIndex,
            onDismiss = { showImageViewer = false }
        )
    }
}
