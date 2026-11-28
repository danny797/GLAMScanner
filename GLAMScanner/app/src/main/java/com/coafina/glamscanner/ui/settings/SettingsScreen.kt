package com.coafina.glamscanner.ui.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coafina.glamscanner.data.local.UserPreferences
import com.coafina.glamscanner.data.model.LicenseType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val prefs = remember { UserPreferences(context) }

    var institution by remember { mutableStateOf(prefs.defaultInstitution) }
    var originSite by remember { mutableStateOf(prefs.defaultOriginSite) }
    var selectedLicenseCode by remember { mutableStateOf(prefs.defaultLicenseCode) }
    var licenseDropdownExpanded by remember { mutableStateOf(false) }

    var defaultSlots by remember { mutableIntStateOf(prefs.defaultSlotCount) }
    var autoRemoveBg by remember { mutableStateOf(prefs.autoRemoveBackground) }

    var wikiUser by remember { mutableStateOf(prefs.wikimediaUsername) }
    var csvDelimiter by remember { mutableStateOf(prefs.csvDelimiter) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Ajustes & Configuración",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Valores predeterminados de catalogación",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SECCIÓN 1: Institución y Curaduría
            SettingsSectionHeader(title = "INSTITUCIÓN & CURADURÍA POR DEFECTO", icon = Icons.Default.Museum)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Estos valores se rellenarán automáticamente al escanear una nueva obra 2D o 3D.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = institution,
                        onValueChange = { institution = it },
                        label = { Text("Institución o Museo Custodio") },
                        placeholder = { Text("Ej: Museo de Bellas Artes") },
                        leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = originSite,
                        onValueChange = { originSite = it },
                        label = { Text("Lugar / Procedencia Predeterminada") },
                        placeholder = { Text("Ej: Caracas, Venezuela") },
                        leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Selector de Licencia Abierta Predeterminada
                    Box {
                        OutlinedTextField(
                            value = selectedLicenseCode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Licencia Abierta por Defecto") },
                            leadingIcon = { Icon(Icons.Default.Copyright, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            trailingIcon = {
                                IconButton(onClick = { licenseDropdownExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Elegir Licencia")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { licenseDropdownExpanded = true },
                            shape = RoundedCornerShape(12.dp)
                        )

                        DropdownMenu(
                            expanded = licenseDropdownExpanded,
                            onDismissRequest = { licenseDropdownExpanded = false }
                        ) {
                            LicenseType.entries.forEach { lic ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(lic.code, fontWeight = FontWeight.Bold)
                                            Text(lic.title, style = MaterialTheme.typography.labelSmall)
                                        }
                                    },
                                    onClick = {
                                        selectedLicenseCode = lic.code
                                        licenseDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // SECCIÓN 2: Estudio 360° y Captura
            SettingsSectionHeader(title = "ESTUDIO 360° & FOTOGRAMETRÍA", icon = Icons.Default.ViewInAr)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Vistas angulares predeterminadas al iniciar una captura 3D:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = defaultSlots == 4,
                            onClick = { defaultSlots = 4 },
                            label = { Text("4 Vistas (90°)") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = defaultSlots == 8,
                            onClick = { defaultSlots = 8 },
                            label = { Text("8 Vistas (45°)") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = defaultSlots == 12,
                            onClick = { defaultSlots = 12 },
                            label = { Text("12 Vistas") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🧹 Limpieza de fondo con IA por defecto",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Segmenta el objeto automáticamente usando Google ML Kit local",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoRemoveBg,
                            onCheckedChange = { autoRemoveBg = it }
                        )
                    }
                }
            }

            // SECCIÓN 3: Datos Abiertos & Exportación
            SettingsSectionHeader(title = "DATOS ABIERTOS & ARCHIVO", icon = Icons.Default.CloudSync)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = wikiUser,
                        onValueChange = { wikiUser = it },
                        label = { Text("Usuario de Wikimedia Commons") },
                        placeholder = { Text("Ej: TuUsuarioWiki") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Delimitador para exportación CSV:",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Usa coma (,) para herramientas internacionales o punto y coma (;) para Microsoft Excel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = csvDelimiter == ",",
                                onClick = { csvDelimiter = "," },
                                label = { Text("Coma ( , )") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = csvDelimiter == ";",
                                onClick = { csvDelimiter = ";" },
                                label = { Text("Punto y coma ( ; )") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // BOTÓN GUARDAR
            Button(
                onClick = {
                    prefs.defaultInstitution = institution
                    prefs.defaultOriginSite = originSite
                    prefs.defaultLicenseCode = selectedLicenseCode
                    prefs.defaultSlotCount = defaultSlots
                    prefs.autoRemoveBackground = autoRemoveBg
                    prefs.wikimediaUsername = wikiUser
                    prefs.csvDelimiter = csvDelimiter
                    Toast.makeText(context, "Ajustes guardados correctamente", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar Preferencias", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 0.8.sp
        )
    }
}
