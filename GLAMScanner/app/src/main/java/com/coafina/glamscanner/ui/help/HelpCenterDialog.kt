package com.coafina.glamscanner.ui.help

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Elemento de pregunta frecuente o guía rápida.
 */
data class FaqItem(
    val category: String,
    val question: String,
    val answer: String,
    val icon: ImageVector,
    val highlightTip: String? = null
)

/**
 * Biblioteca de Ayuda Interna y FAQ de GLAMScanner.
 * Resuelve dudas operativas sobre digitalización 2D, 3D, ángulos de captura,
 * borrado de obras de muestra y publicación en Wikimedia Commons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpCenterDialog(
    onDismiss: () -> Unit,
    onRestartTour: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var expandedItemIndex by remember { mutableIntStateOf(0) } // El primer item abierto por defecto

    val faqList = remember {
        listOf(
            FaqItem(
                category = "Inicio Rápido",
                question = "¿Cómo eliminar las obras de muestra precargadas?",
                answer = "GLAMScanner incluye dos obras de ejemplo («Miranda en La Carraca» y la «Estatua del Atleta Victorioso») para que explores las funciones de la app.\n\nPara eliminarlas y dejar tu catálogo limpio para las obras reales de tu museo:\n1. Ve a la pestaña «Catálogo».\n2. Toca la tarjeta de la obra para abrir su ficha técnica de detalle.\n3. Desplázate hasta el final y presiona el botón rojo «Eliminar Obra del Catálogo».\n4. Confirma la eliminación y listo.\n\nTambién puedes pulsar el ícono de papelera directamente en las opciones de la tarjeta.",
                icon = Icons.Default.DeleteSweep,
                highlightTip = "💡 Tip: Puedes escanear nuevas obras antes o después de borrar los ejemplos; el catálogo se actualiza al instante."
            ),
            FaqItem(
                category = "Escaneo 3D",
                question = "¿Cómo funciona la Regla de los 45° en el escaneo 3D y 360°?",
                answer = "Al digitalizar esculturas, vasijas o cerámicas, el error más común es tomar fotos puramente a nivel horizontal (a 0°), lo que oculta los detalles superiores de la pieza.\n\nLa Regla de los 45° consiste en:\n• Inclinar la cámara hacia abajo en un ángulo de aproximadamente 45° respecto al objeto.\n• Mantener siempre la misma distancia e inclinación.\n• Tomar 8 fotos secuenciales cada 45° de rotación (Frente, 4 diagonales, 2 perfiles laterales y Espalda).\n\nSi cuentas con una base o tornamesa giratoria, gira la base 45° en cada toma sin mover el teléfono.",
                icon = Icons.Default.ViewInAr,
                highlightTip = "🎯 Resultado: Con estas 8 tomas, el visor interactivo de GLAMScanner genera una experiencia 360° fluida sin necesidad de cámaras profesionales."
            ),
            FaqItem(
                category = "Escaneo 2D",
                question = "¿Cómo lograr la mejor captura de pinturas y grabados?",
                answer = "Para cuadros, lienzos y documentos planos:\n• Encuadre frontal: Coloca el lente perpendicular y paralelo a la superficie de la obra. Ayúdate con la cuadrícula de la cámara para que los bordes no queden en trapecio.\n• Iluminación difusa: Ilumina la obra desde los dos laterales a 45° para evitar sombras molestas y nunca apuntes el flash del teléfono al barniz.\n• Metadatos automáticos: Al capturar, la IA integrada lee la cédula o texto cercano para completar título, autor, técnica y año de forma automática.",
                icon = Icons.Default.CropFree,
                highlightTip = "🖼️ Tip: Deja un margen de 2 a 3 cm alrededor del marco; luego puedes usar el recorte para ajustar la pieza."
            ),
            FaqItem(
                category = "Exhibición & Salas",
                question = "¿Cómo generar Cédulas de Sala con código QR?",
                answer = "En cada ficha del catálogo encontrarás el botón «Cédula con QR» (ícono de código QR).\n\nAl pulsarlo, la app genera una etiqueta formal de museo lista para imprimir o compartir, que incluye:\n• Título de la obra, autor, fecha y técnica.\n• Logotipo del museo e institución.\n• Código QR con enlace a la versión digital abierta (o ficha Wikimedia).\n• Licencia de uso.",
                icon = Icons.Default.QrCode2,
                highlightTip = "🏛️ Ideal para exposiciones temporales, museos comunitarios y proyectos educativos en salas."
            ),
            FaqItem(
                category = "Wikimedia & Wikidata",
                question = "¿Qué es una Contraseña de Bot y por qué la pide la app?",
                answer = "Para proteger la seguridad de tu cuenta en Wikimedia Commons, la Fundación Wikimedia exige el uso de «Contraseñas de Bot» (Bot Passwords) en aplicaciones móviles y externas.\n\nEn lugar de introducir tu contraseña personal:\n1. Inicia sesión en Wikimedia Commons desde un navegador web.\n2. Ve a Preferencias → Contraseñas de Bot (Special:BotPasswords).\n3. Crea una contraseña con permisos de subida («Subir archivos nuevos»).\n4. Cópiala y pégala en los Ajustes de GLAMScanner.",
                icon = Icons.Default.Key,
                highlightTip = "🔒 Tu contraseña de bot se guarda de forma segura únicamente en tu dispositivo."
            ),
            FaqItem(
                category = "Licencias",
                question = "¿Qué licencia abierta debo seleccionar?",
                answer = "• Dominio Público (PD-Old-70): Para obras cuyo autor falleció hace más de 70 u 80 años (arte clásico, colonial o arqueología prehispánica).\n• CC-BY-SA 4.0: Permite compartir y adaptar la obra siempre que se cite la autoría y se comparta bajo la misma licencia (ideal para fotos de monumentos).\n• CC0 (Dedicación Pública): Renuncia completa a derechos, máxima apertura para investigación abierta.",
                icon = Icons.Default.Gavel,
                highlightTip = "⚖️ Los proyectos Wikimedia y Open GLAM promueven el uso de licencias libres para garantizar el acceso al conocimiento."
            ),
            FaqItem(
                category = "Preservación",
                question = "¿Cómo exportar el acervo para respaldo del museo?",
                answer = "En la pestaña «Exportar» de la barra inferior, pulsa «Generar Archivo ZIP GLAM».\n\nEl sistema empaquetará:\n• Todas las imágenes originales en alta resolución.\n• Archivos de fotogrametría 360° y modelos 3D.\n• Catálogo estructurado en JSON y CSV.\n• Fichas técnicas en formato Wikitexto (.txt) listas para Wikidata y Wikipedia.",
                icon = Icons.Default.FolderZip,
                highlightTip = "💾 El archivo ZIP generado cumple con los estándares internacionales de preservación digital GLAM."
            )
        )
    }

    val filteredList = remember(searchQuery, faqList) {
        if (searchQuery.isBlank()) {
            faqList
        } else {
            faqList.filter {
                it.question.contains(searchQuery, ignoreCase = true) ||
                it.answer.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Cabecera del Centro de Ayuda
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Biblioteca de Ayuda",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Guía rápida y preguntas frecuentes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Campo de Búsqueda Instantánea
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar duda (ej. 45°, borrar, 3D, bot)...", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Lista de FAQs / Acordeón interactivo
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredList) { item ->
                        val index = faqList.indexOf(item)
                        val isExpanded = expandedItemIndex == index

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedItemIndex = if (isExpanded) -1 else index
                                },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isExpanded)
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                else
                                    MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = item.category.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = item.question,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (isExpanded) "Colapsar" else "Expandir",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(modifier = Modifier.padding(top = 10.dp)) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )
                                        Text(
                                            text = item.answer,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 20.sp
                                        )

                                        item.highlightTip?.let { tip ->
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                            ) {
                                                Text(
                                                    text = tip,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredList.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No se encontraron respuestas para «$searchQuery»",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Pie del Diálogo: Botón para relanzar el Tour Guiado
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "¿Prefieres el tutorial visual?",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )

                        Button(
                            onClick = {
                                onDismiss()
                                onRestartTour()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("Ver Tour", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
