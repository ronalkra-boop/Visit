package com.example.visits.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.visits.data.MemberLastVisitRow
import com.example.visits.data.Visitor
import com.example.visits.ui.components.AppIcons
import com.example.visits.ui.components.EmptyStateCard
import com.example.visits.ui.components.PhotoZoomDialog
import com.example.visits.ui.components.SearchFieldBar
import com.example.visits.ui.components.StatusPill
import com.example.visits.ui.components.VisitorAvatar
import com.example.visits.ui.components.VisitsTopBar
import com.example.visits.ui.theme.WhatsAppGreen
import com.example.visits.util.ContactHelper
import com.example.visits.util.DateUtils
import com.example.visits.util.ReportExporter
import kotlinx.coroutines.launch

@Composable
fun AbsentMembersScreen(
    membersWithLastVisit: List<MemberLastVisitRow>,
    churchName: String,
    countryCode: String,
    onMemberClick: (Visitor) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedDays by rememberSaveable { mutableIntStateOf(14) }
    var onlyNeverAttended by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    val absentList = remember(membersWithLastVisit, selectedDays, onlyNeverAttended, searchQuery) {
        val cutoffMillis = System.currentTimeMillis() - (selectedDays.toLong() * 24L * 60L * 60L * 1_000L)
        membersWithLastVisit.filter { row ->
            val matchesAbsent = if (onlyNeverAttended) {
                row.lastVisitDate == null
            } else {
                row.lastVisitDate == null || row.lastVisitDate < cutoffMillis
            }
            val matchesQuery = searchQuery.isBlank() ||
                row.visitor.name.contains(searchQuery, ignoreCase = true) ||
                row.visitor.phoneNumber.contains(searchQuery)
            matchesAbsent && matchesQuery
        }
    }

    Scaffold(
        topBar = {
            VisitsTopBar(
                title = "Cuidado Pastoral",
                subtitle = "${absentList.size} miembros por contactar",
                onBack = onBack,
                actions = {
                    if (absentList.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    ReportExporter.exportAbsentMembersPdf(
                                        context = context,
                                        churchName = churchName,
                                        absentRows = absentList,
                                        daysThreshold = selectedDays
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.DocumentText,
                                contentDescription = "Exportar PDF pastoral"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchFieldBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Buscar miembro por nombre o teléfono..."
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = !onlyNeverAttended && selectedDays == 14,
                                onClick = {
                                    onlyNeverAttended = false
                                    selectedDays = 14
                                },
                                label = { Text("+14 días") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = !onlyNeverAttended && selectedDays == 30,
                                onClick = {
                                    onlyNeverAttended = false
                                    selectedDays = 30
                                },
                                label = { Text("+30 días") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = !onlyNeverAttended && selectedDays == 60,
                                onClick = {
                                    onlyNeverAttended = false
                                    selectedDays = 60
                                },
                                label = { Text("+60 días") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = onlyNeverAttended,
                                onClick = { onlyNeverAttended = true },
                                label = { Text("Sin asistencias") }
                            )
                        }
                    }
                }
            }

            if (absentList.isEmpty()) {
                item(key = "empty_absent") {
                    EmptyStateCard(
                        icon = Icons.Default.Favorite,
                        title = "¡Al día con el seguimiento!",
                        subtitle = "No hay miembros pendientes de contacto bajo el criterio seleccionado."
                    )
                }
            } else {
                items(absentList, key = { it.visitor.id }) { row ->
                    AbsentMemberCard(
                        visitor = row.visitor,
                        lastDate = row.lastVisitDate,
                        onCardClick = { onMemberClick(row.visitor) },
                        onPhotoClick = { url -> expandedPhoto = url to row.visitor.name },
                        onCall = { ContactHelper.makePhoneCall(context, row.visitor.phoneNumber) },
                        onWhatsApp = {
                            val msg = "Hola ${row.visitor.name} 👋, te saludamos con aprecio de $churchName. Te hemos extrañado en los últimos servicios y queríamos saber cómo estás. ¡Esperamos verte pronto! Bendiciones. 🙏✨"
                            ContactHelper.openWhatsApp(context, row.visitor.phoneNumber, msg, countryCode)
                        }
                    )
                }
            }
        }

        expandedPhoto?.let { (url, name) ->
            PhotoZoomDialog(
                photoUrl = url,
                title = name,
                onDismiss = { expandedPhoto = null }
            )
        }
    }
}

@Composable
private fun AbsentMemberCard(
    visitor: Visitor,
    lastDate: Long?,
    onCardClick: () -> Unit,
    onPhotoClick: (String) -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val statusBadge = remember(lastDate) {
        if (lastDate == null) {
            "Sin asistencias"
        } else {
            "Hace ${DateUtils.daysSince(lastDate)} días"
        }
    }
    val subtitle = remember(lastDate) {
        lastDate?.let { "Última vez: ${DateUtils.formatShortDate(it)}" } ?: "Aún sin pase de lista nominal"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                VisitorAvatar(
                    name = visitor.name,
                    photoUrl = visitor.photoUrl,
                    size = 46.dp,
                    onClick = { visitor.photoUrl?.let(onPhotoClick) }
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = visitor.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(
                        text = statusBadge,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            if (visitor.phoneNumber.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onCall,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Llamar", modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        onClick = onWhatsApp,
                        shape = CircleShape,
                        color = WhatsAppGreen,
                        contentColor = Color.White,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(AppIcons.ChatBubble, contentDescription = "WhatsApp", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
