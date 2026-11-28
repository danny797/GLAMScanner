package com.coafina.glamscanner.ui.dialogs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.print.PrintHelper
import com.coafina.glamscanner.data.model.ArtPiece
import com.coafina.glamscanner.utils.QRCodeGenerator

@Composable
fun MuseumLabelDialog(
    artPiece: ArtPiece,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var labelBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isGenerating by remember { mutableStateOf(true) }

    LaunchedEffect(artPiece) {
        labelBitmap = QRCodeGenerator.generateMuseumLabelBitmap(context, artPiece)
        isGenerating = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "🏛️ Cédula de Sala con QR",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Museografía y señalética física",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                HorizontalDivider()

                if (isGenerating || labelBitmap == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    // Previsualización de la cédula
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            bitmap = labelBitmap!!.asImageBitmap(),
                            contentDescription = "Cédula de museo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1000f / 650f),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // Acciones: Imprimir, Compartir, Copiar URL
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            labelBitmap?.let { bmp ->
                                val printHelper = PrintHelper(context).apply {
                                    scaleMode = PrintHelper.SCALE_MODE_FIT
                                }
                                val jobName = "Cedula_Museo_${artPiece.title.ifBlank { "Patrimonio" }}"
                                printHelper.printBitmap(jobName, bmp)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = labelBitmap != null
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Imprimir Cédula de Museo (o Guardar PDF)")
                    }

                    OutlinedButton(
                        onClick = {
                            labelBitmap?.let { bmp ->
                                val cachedFile = QRCodeGenerator.saveLabelToCache(context, bmp, artPiece.id)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    cachedFile
                                )
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_SUBJECT, "Cédula de Sala: ${artPiece.title}")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Compartir Cédula de Sala"))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = labelBitmap != null
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compartir Cédula (PNG)")
                    }

                    TextButton(
                        onClick = {
                            val url = QRCodeGenerator.getPublicUrlForPiece(artPiece)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("URL de la obra", url))
                            Toast.makeText(context, "Enlace QR copiado al portapapeles", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copiar enlace del QR")
                    }
                }
            }
        }
    }
}
