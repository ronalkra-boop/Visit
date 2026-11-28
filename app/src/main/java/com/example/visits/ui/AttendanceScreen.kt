package com.example.visits.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.visits.data.Visit
import com.example.visits.data.Visitor
import com.example.visits.ui.components.AppIcons
import com.example.visits.ui.components.EmptyStateCard
import com.example.visits.ui.components.PhotoZoomDialog
import com.example.visits.ui.components.SearchFieldBar
import com.example.visits.ui.components.StatusPill
import com.example.visits.ui.components.VisitorAvatar
import com.example.visits.ui.components.VisitsTopBar
import com.example.visits.util.DateUtils

@Composable
fun AttendanceScreen(
    currentVisit: Visit?,
    allVisitors: List<Visitor>,
    presentVisitorIds: List<String>,
    onUpdateCounts: (mAd: Int, mCh: Int, vAd: Int, vCh: Int) -> Unit,
    onSyncCountsFromRollCall: () -> Unit,
    onToggleAttendance: (visitorId: String, isPresent: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var mAdults by remember(currentVisit?.memberAdultCount) {
        mutableIntStateOf(currentVisit?.memberAdultCount ?: 0)
    }
    var mChildren by remember(currentVisit?.memberChildCount) {
        mutableIntStateOf(currentVisit?.memberChildCount ?: 0)
    }
    var vAdults by remember(currentVisit?.newVisitorAdultCount) {
        mutableIntStateOf(currentVisit?.newVisitorAdultCount ?: 0)
    }
    var vChildren by remember(currentVisit?.newVisitorChildCount) {
        mutableIntStateOf(currentVisit?.newVisitorChildCount ?: 0)
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("Todos") }
    var expandedPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingCounterLabel by remember { mutableStateOf<String?>(null) }
    var editingCounterValue by remember { mutableStateOf("") }
    var editingCounterCallback by remember { mutableStateOf<((Int) -> Unit)?>(null) }

    val presentSet = remember(presentVisitorIds) { presentVisitorIds.toHashSet() }

    val filteredVisitors = remember(allVisitors, searchQuery, selectedFilter, presentSet) {
        allVisitors.filter { visitor ->
            val matchesFilter = when (selectedFilter) {
                "Miembros" -> visitor.esMiembro
                "Nuevos" -> !visitor.esMiembro
                "Presentes" -> presentSet.contains(visitor.id)
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                visitor.name.contains(searchQuery, ignoreCase = true) ||
                visitor.phoneNumber.contains(searchQuery)
            matchesFilter && matchesQuery
        }
    }

    val totalCount = mAdults + mChildren + vAdults + vChildren
    val serviceTitle = currentVisit?.serviceName ?: "Servicio"
    val serviceDateStr = currentVisit?.let { DateUtils.formatFriendlyDate(it.date) } ?: ""

    Scaffold(
        topBar = {
            VisitsTopBar(
                title = serviceTitle,
                subtitle = serviceDateStr,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "live_summary_banner") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Asistencia Total",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "$totalCount personas",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = "Miembros: ${mAdults + mChildren}",
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                            StatusPill(
                                text = "Nuevos: ${vAdults + vChildren}",
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            item(key = "quick_counters_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Conteos Rápidos",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Toca el número para escribir una cifra exacta",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (presentVisitorIds.isNotEmpty()) {
                                FilledTonalButton(
                                    onClick = {
                                        onSyncCountsFromRollCall()
                                        Toast.makeText(
                                            context,
                                            "Conteos actualizados con las ${presentVisitorIds.size} personas marcadas",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Usar lista (${presentVisitorIds.size})", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "MIEMBROS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        CounterRow(
                            label = "Adultos",
                            count = mAdults,
                            onDelta = { delta ->
                                mAdults = (mAdults + delta).coerceAtLeast(0)
                                onUpdateCounts(mAdults, mChildren, vAdults, vChildren)
                            },
                            onDirectEdit = {
                                editingCounterLabel = "Miembros Adultos"
                                editingCounterValue = mAdults.toString()
                                editingCounterCallback = { value ->
                                    mAdults = value
                                    onUpdateCounts(mAdults, mChildren, vAdults, vChildren)
                                }
                            }
                        )
                        CounterRow(
                            label = "Niños",
                            count = mChildren,
                            onDelta = { delta ->
                                mChildren = (mChildren + delta).coerceAtLeast(0)
                                onUpdateCounts(mAdults, mChildren, vAdults, vChildren)
                            },
                            onDirectEdit = {
                                editingCounterLabel = "Miembros Niños"
                                editingCounterValue = mChildren.toString()
                                editingCounterCallback = { value ->
                                    mChildren = value
                                    onUpdateCounts(mAdults, mChildren, vAdults, vChildren)
                                }
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        Text(
                            text = "PERSONAS NUEVAS / VISITAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        CounterRow(
                            label = "Adultos",
                            count = vAdults,
                            onDelta = { delta ->
                                vAdults = (vAdults + delta).coerceAtLeast(0)
                                onUpdateCounts(mAdults, mChildren, vAdults, vChildren)
                            },
                            onDirectEdit = {
                                editingCounterLabel = "Nuevos Adultos"
                                editingCounterValue = vAdults.toString()
                                editingCounterCallback = { value ->
                                    vAdults = value
                                    onUpdateCounts(mAdults, mChildren, vAdults, vChildren)
                                }
                            }
                        )
                        CounterRow(
                            label = "Niños",
                            count = vChildren,
                            onDelta = { delta ->
                                vChildren = (vChildren + delta).coerceAtLeast(0)
                                onUpdateCounts(mAdults, mChildren, vAdults, vChildren)
                            },
                            onDirectEdit = {
                                editingCounterLabel = "Nuevos Niños"
                                editingCounterValue = vChildren.toString()
                                editingCounterCallback = { value ->
                                    vChildren = value
                                    onUpdateCounts(mAdults, mChildren, vAdults, vChildren)
                                }
                            }
                        )
                    }
                }
            }

            item(key = "roll_call_header") {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pase de Lista Individual",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = "${presentVisitorIds.size} presentes",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    SearchFieldBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Buscar miembro o visitante..."
                    )

                    val tabs = listOf("Todos", "Miembros", "Nuevos", "Presentes")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tabs, key = { it }) { tab ->
                            FilterChip(
                                selected = selectedFilter == tab,
                                onClick = { selectedFilter = tab },
                                label = {
                                    Text(
                                        if (tab == "Presentes") "Presentes (${presentVisitorIds.size})" else tab
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (filteredVisitors.isEmpty()) {
                item(key = "empty_visitors") {
                    EmptyStateCard(
                        icon = AppIcons.Groups,
                        title = "No se encontraron personas",
                        subtitle = if (allVisitors.isEmpty()) {
                            "Agrega personas en las pestañas de Nuevos o Miembros para pasar lista nominal."
                        } else {
                            "Cambia el filtro seleccionado o el texto de búsqueda."
                        }
                    )
                }
            } else {
                items(filteredVisitors, key = { it.id }) { visitor ->
                    val isPresent = presentSet.contains(visitor.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAttendance(visitor.id, !isPresent) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPresent) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isPresent) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    size = 42.dp,
                                    onClick = {
                                        visitor.photoUrl?.let { url ->
                                            expandedPhoto = url to visitor.name
                                        }
                                    }
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = visitor.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (visitor.esMiembro) "Miembro" else "Nueva visita",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (visitor.esMiembro) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.tertiary
                                            }
                                        )
                                        if (visitor.isChild) {
                                            Text(
                                                text = "• Niño/a",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Switch(
                                checked = isPresent,
                                onCheckedChange = { onToggleAttendance(visitor.id, it) }
                            )
                        }
                    }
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

        if (editingCounterLabel != null) {
            AlertDialog(
                onDismissRequest = { editingCounterLabel = null },
                title = { Text("Editar $editingCounterLabel") },
                text = {
                    OutlinedTextField(
                        value = editingCounterValue,
                        onValueChange = { if (it.all(Char::isDigit)) editingCounterValue = it },
                        label = { Text("Cantidad") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val number = editingCounterValue.toIntOrNull() ?: 0
                            editingCounterCallback?.invoke(number.coerceAtLeast(0))
                            editingCounterLabel = null
                        }
                    ) {
                        Text("Aplicar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingCounterLabel = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun CounterRow(
    label: String,
    count: Int,
    onDelta: (Int) -> Unit,
    onDirectEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = { onDelta(-1) },
                enabled = count > 0,
                modifier = Modifier.size(36.dp)
            ) {
                Text("-", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .width(64.dp)
                    .clickable(onClick = onDirectEdit)
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            FilledTonalIconButton(
                onClick = { onDelta(1) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Sumar", modifier = Modifier.size(18.dp))
            }
        }
    }
}
