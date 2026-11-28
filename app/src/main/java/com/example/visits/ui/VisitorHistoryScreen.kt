package com.example.visits.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.visits.data.Visit
import com.example.visits.data.Visitor
import com.example.visits.ui.components.AppIcons
import com.example.visits.ui.components.EmptyStateCard
import com.example.visits.ui.components.KpiSummaryCard
import com.example.visits.ui.components.PhotoZoomDialog
import com.example.visits.ui.components.StatusPill
import com.example.visits.ui.components.VisitorAvatar
import com.example.visits.ui.components.VisitsTopBar
import com.example.visits.ui.theme.WhatsAppGreen
import com.example.visits.util.ContactHelper
import com.example.visits.util.DateUtils

@Composable
fun VisitorHistoryScreen(
    visitor: Visitor?,
    history: List<Visit>,
    churchName: String,
    countryCode: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showZoomPhoto by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            VisitsTopBar(
                title = if (visitor?.esMiembro == true) "Perfil del Miembro" else "Perfil de Visita",
                subtitle = visitor?.name,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (visitor == null) {
            EmptyStateCard(
                icon = AppIcons.Groups,
                title = "Registro no encontrado",
                subtitle = "Es posible que esta persona haya sido eliminada.",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "profile_hero") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        VisitorAvatar(
                            name = visitor.name,
                            photoUrl = visitor.photoUrl,
                            size = 88.dp,
                            onClick = { if (visitor.photoUrl != null) showZoomPhoto = true }
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = visitor.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = if (visitor.esMiembro) "Miembro activo" else "Nueva visita",
                                containerColor = if (visitor.esMiembro) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                contentColor = if (visitor.esMiembro) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                }
                            )
                            StatusPill(
                                text = if (visitor.isChild) "Niño/a" else "Adulto",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (visitor.isChristian) {
                                StatusPill(
                                    text = "Cristiano",
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (visitor.phoneNumber.isNotBlank() || visitor.email.isNotBlank()) {
                            Spacer(Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (visitor.phoneNumber.isNotBlank()) {
                                    Button(
                                        onClick = { ContactHelper.makePhoneCall(context, visitor.phoneNumber) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Llamar")
                                    }
                                    Button(
                                        onClick = {
                                            val msg = "Hola ${visitor.name} 👋, te saludamos de $churchName. ¡Esperamos que tengas una excelente semana! Bendiciones. 🙏✨"
                                            ContactHelper.openWhatsApp(context, visitor.phoneNumber, msg, countryCode)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WhatsAppGreen,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(AppIcons.ChatBubble, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("WhatsApp")
                                    }
                                }
                                if (visitor.email.isNotBlank()) {
                                    FilledTonalButton(
                                        onClick = {
                                            ContactHelper.sendEmail(
                                                context,
                                                visitor.email,
                                                "Saludo de $churchName"
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Email, contentDescription = "Correo", modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "attendance_kpis") {
                val lastAttended = history.firstOrNull()?.let { DateUtils.formatShortDate(it.date) } ?: "Sin registro"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiSummaryCard(
                        label = "Asistencias",
                        value = "${history.size}",
                        subtitle = "Servicios registrados",
                        icon = AppIcons.Church,
                        modifier = Modifier.weight(1f)
                    )
                    KpiSummaryCard(
                        label = "Última asistencia",
                        value = lastAttended,
                        subtitle = history.firstOrNull()?.serviceName ?: "Aún sin pase de lista",
                        icon = Icons.Default.DateRange,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "personal_details_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Información Personal y Seguimiento",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        DetailItemRow(
                            icon = Icons.Default.DateRange,
                            label = "Fecha de primera visita",
                            value = DateUtils.formatFriendlyDate(visitor.firstVisitDate)
                        )
                        visitor.birthday?.let { bday ->
                            DetailItemRow(
                                icon = AppIcons.Cake,
                                label = "Cumpleaños",
                                value = DateUtils.formatBirthday(bday)
                            )
                        }
                        if (visitor.phoneNumber.isNotBlank()) {
                            DetailItemRow(
                                icon = Icons.Default.Call,
                                label = "Teléfono",
                                value = visitor.phoneNumber
                            )
                        }
                        if (visitor.email.isNotBlank()) {
                            DetailItemRow(
                                icon = Icons.Default.Email,
                                label = "Correo electrónico",
                                value = visitor.email
                            )
                        }
                        if (visitor.address.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BoxWithDetail(
                                    icon = Icons.Default.LocationOn,
                                    label = "Dirección",
                                    value = visitor.address,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = { ContactHelper.openMaps(context, visitor.address) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Mapa", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (visitor.previousChurch.isNotBlank()) {
                            DetailItemRow(
                                icon = AppIcons.Church,
                                label = "Iglesia de procedencia",
                                value = visitor.previousChurch
                            )
                        }
                        if (visitor.notes.isNotBlank()) {
                            DetailItemRow(
                                icon = AppIcons.DocumentText,
                                label = "Notas / Seguimiento",
                                value = visitor.notes
                            )
                        }
                    }
                }
            }

            item(key = "history_section_header") {
                Text(
                    text = "Historial de Servicios (${history.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (history.isEmpty()) {
                item(key = "empty_history") {
                    EmptyStateCard(
                        icon = Icons.Default.DateRange,
                        title = "Sin asistencias nominales aún",
                        subtitle = "Cuando marques a ${visitor.name} en el Pase de Lista Individual de un servicio, aparecerá aquí."
                    )
                }
            } else {
                items(history, key = { it.id }) { visit ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = visit.serviceName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = DateUtils.formatFriendlyDate(visit.date),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showZoomPhoto) {
            PhotoZoomDialog(
                photoUrl = visitor.photoUrl,
                title = visitor.name,
                onDismiss = { showZoomPhoto = false }
            )
        }
    }
}

@Composable
private fun DetailItemRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    BoxWithDetail(icon = icon, label = label, value = value, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun BoxWithDetail(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
