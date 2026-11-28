package com.coafina.glamscanner.ui.dialogs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.coafina.glamscanner.data.local.UserPreferences
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.data.model.ArtPieceType
import com.coafina.glamscanner.data.remote.PlatformUploader
import com.coafina.glamscanner.data.remote.UploadResult
import com.coafina.glamscanner.data.wikimedia.WikimediaFormatter
import com.coafina.glamscanner.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PlatformUploadDialog(
    artPiece: ArtPiece,
    onSuccess: (updatedPiece: ArtPiece) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPrefs = remember { UserPreferences(context) }

    var username by remember { mutableStateOf(userPrefs.wikimediaUsername) }
    var token by remember { mutableStateOf(userPrefs.wikimediaBotPassword) }
    var useBetaCluster by remember { mutableStateOf(userPrefs.useBetaCluster) }
    var rememberCredentials by remember { mutableStateOf(userPrefs.rememberCredentials) }
    var updateMetadataOnly by remember { mutableStateOf(artPiece.isSyncedWithWikimedia) }
    var passwordVisible by remember { mutableStateOf(false) }
    var showTutorialDialog by remember { mutableStateOf(false) }
    var isUploading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = PiedraCaliza, // Fondo principal curatorial
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Institucional
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AzulPrusiaContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = AzulPrusia,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Publicar en Wikimedia Commons",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TintaFerrogalica
                        )
                        Text(
                            text = "Acervo Abierto Global • Reto 6 CLISI",
                            style = MaterialTheme.typography.bodySmall,
                            color = GrafitoSuave
                        )
                    }
                }

                HorizontalDivider(color = LinoCrudoBorde)

                // 1. Tarjeta Resumen de la Obra (Lino Crudo)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = LinoCrudo),
                    border = BorderStroke(1.dp, LinoCrudoBorde),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val imageModel = artPiece.localImagePath?.let { File(it) }
                        if (imageModel != null && imageModel.exists()) {
                            AsyncImage(
                                model = imageModel,
                                contentDescription = artPiece.title,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artPiece.title.ifBlank { "Sin título registrado" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = TintaFerrogalica,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = artPiece.author.ifBlank { "Autor no identificado" },
                                style = MaterialTheme.typography.bodySmall,
                                color = GrafitoSuave,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = AzulPrusiaContainer
                                ) {
                                    Text(
                                        text = if (artPiece.type == ArtPieceType.THREE_DIMENSIONAL) "🔄 360°" else "🖼️ 2D",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnAzulPrusiaContainer,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = OcreTostadoContainer
                                ) {
                                    Text(
                                        text = artPiece.license.code,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = OnOcreTostadoContainer,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Si ya está sincronizada: Cuadro de actualización (Verde Patrimonial)
                if (artPiece.isSyncedWithWikimedia) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = VerdePatrimonialContainer),
                        border = BorderStroke(1.dp, VerdePatrimonial.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = VerdePatrimonial,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Obra sincronizada en Wikimedia Commons",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VerdePatrimonial
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { updateMetadataOnly = true }
                            ) {
                                RadioButton(
                                    selected = updateMetadataOnly,
                                    onClick = { updateMetadataOnly = true },
                                    colors = RadioButtonDefaults.colors(selectedColor = VerdePatrimonial)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "Actualizar solo ficha técnica (Rápido)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TintaFerrogalica
                                    )
                                    Text(
                                        text = "Modifica metadatos en Wikidata/Commons sin resubir la imagen.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GrafitoSuave
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { updateMetadataOnly = false }
                            ) {
                                RadioButton(
                                    selected = !updateMetadataOnly,
                                    onClick = { updateMetadataOnly = false },
                                    colors = RadioButtonDefaults.colors(selectedColor = VerdePatrimonial)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "Reemplazar archivo de imagen y ficha",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TintaFerrogalica
                                    )
                                    Text(
                                        text = "Sube una nueva versión del archivo visual conservando el enlace.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GrafitoSuave
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Guía de Bot Password (Ocre Tostado)
                Surface(
                    onClick = { showTutorialDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    color = OcreTostadoContainer,
                    border = BorderStroke(1.dp, OcreTostado.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = null,
                            tint = OcreTostado,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "¿Cómo obtener tu Bot Password?",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = OnOcreTostadoContainer
                            )
                            Text(
                                text = "Toma 1 minuto en tu cuenta de Wikimedia. Toca aquí para ver el tutorial paso a paso.",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnOcreTostadoContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // 4. Tarjeta de Credenciales (Lino Crudo)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = LinoCrudo),
                    border = BorderStroke(1.dp, LinoCrudoBorde),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Credenciales API de Wikimedia",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AzulPrusia
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Usuario Bot (Ej: MiMuseo@BotGLAM)") },
                            placeholder = { Text("TuCuenta@NombreBot", color = GrafitoSuave.copy(alpha = 0.5f)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AzulPrusia,
                                focusedLabelColor = AzulPrusia,
                                unfocusedBorderColor = GrafitoSuave.copy(alpha = 0.5f),
                                unfocusedLabelColor = GrafitoSuave,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedTextColor = TintaFerrogalica,
                                unfocusedTextColor = TintaFerrogalica
                            )
                        )

                        OutlinedTextField(
                            value = token,
                            onValueChange = { token = it },
                            label = { Text("Contraseña de Bot (Bot Password)") },
                            placeholder = { Text("ej. 32 caracteres alfanuméricos", color = GrafitoSuave.copy(alpha = 0.5f)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (passwordVisible) "Ocultar" else "Mostrar",
                                        tint = GrafitoSuave
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AzulPrusia,
                                focusedLabelColor = AzulPrusia,
                                unfocusedBorderColor = GrafitoSuave.copy(alpha = 0.5f),
                                unfocusedLabelColor = GrafitoSuave,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedTextColor = TintaFerrogalica,
                                unfocusedTextColor = TintaFerrogalica
                            )
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = rememberCredentials,
                                onCheckedChange = { rememberCredentials = it },
                                colors = CheckboxDefaults.colors(checkedColor = AzulPrusia)
                            )
                            Text(
                                text = "Recordar credenciales en este teléfono",
                                style = MaterialTheme.typography.bodySmall,
                                color = TintaFerrogalica
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = useBetaCluster,
                                onCheckedChange = { useBetaCluster = it },
                                colors = CheckboxDefaults.colors(checkedColor = AzulPrusia)
                            )
                            Text(
                                text = "Usar servidor de pruebas (Wikimedia Beta Cluster)",
                                style = MaterialTheme.typography.bodySmall,
                                color = GrafitoSuave
                            )
                        }
                    }
                }

                // 5. Botón auxiliar: Copiar Wikitext
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val wikitext = WikimediaFormatter.generateCommonsWikitext(artPiece)
                        clipboard.setPrimaryClip(ClipData.newPlainText("Wikimedia Wikitext", wikitext))
                        Toast.makeText(context, "Ficha {{Artwork}} copiada al portapapeles", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LinoCrudoBorde)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = GrafitoSuave)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar plantilla {{Artwork}} en Wikitext", style = MaterialTheme.typography.bodySmall, color = GrafitoSuave)
                }

                // Estado de Error / Feedback
                if (statusMessage != null) {
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) RojoPatrimonial else VerdePatrimonial,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Acciones Inferiores
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LinoCrudoBorde)
                    ) {
                        Text("Cancelar", color = GrafitoSuave)
                    }

                    Button(
                        onClick = {
                            if (username.isBlank() || token.isBlank()) {
                                isError = true
                                statusMessage = "Por favor ingresa tu Usuario y Contraseña de Bot."
                            } else {
                                isUploading = true
                                isError = false
                                statusMessage = if (artPiece.isSyncedWithWikimedia && updateMetadataOnly) {
                                    "Actualizando ficha técnica en Wikimedia..."
                                } else {
                                    "Conectando y subiendo archivo a Wikimedia API..."
                                }
                                scope.launch {
                                    val res = if (artPiece.isSyncedWithWikimedia && updateMetadataOnly) {
                                        PlatformUploader.updateWikimediaWikitext(
                                            piece = artPiece,
                                            username = username,
                                            botPassword = token,
                                            useBetaCluster = useBetaCluster
                                        )
                                    } else {
                                        PlatformUploader.uploadToWikimediaApi(
                                            piece = artPiece,
                                            username = username,
                                            botPassword = token,
                                            useBetaCluster = useBetaCluster
                                        )
                                    }
                                    isUploading = false
                                    when (res) {
                                        is UploadResult.Success -> {
                                            if (rememberCredentials) {
                                                userPrefs.wikimediaUsername = username
                                                userPrefs.wikimediaBotPassword = token
                                                userPrefs.useBetaCluster = useBetaCluster
                                                userPrefs.rememberCredentials = true
                                            } else {
                                                userPrefs.clearCredentials()
                                                userPrefs.rememberCredentials = false
                                            }

                                            val updated = artPiece.copy(
                                                isSyncedWithWikimedia = true,
                                                externalUrl = res.url
                                            )
                                            onSuccess(updated)
                                        }
                                        is UploadResult.Error -> {
                                            isError = true
                                            statusMessage = res.errorMessage
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !isUploading,
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AzulPrusia,
                            contentColor = Color.White
                        )
                    ) {
                        if (isUploading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            val label = if (artPiece.isSyncedWithWikimedia && updateMetadataOnly) {
                                "Actualizar Ficha"
                            } else {
                                "Publicar en Commons"
                            }
                            Text(label, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showTutorialDialog) {
        WikimediaBotTutorialDialog(
            useBetaCluster = useBetaCluster,
            onDismiss = { showTutorialDialog = false }
        )
    }
}
