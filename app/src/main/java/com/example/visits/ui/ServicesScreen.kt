package com.example.visits.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.visits.data.Visit
import com.example.visits.ui.components.AppIcons
import com.example.visits.ui.components.EmptyStateCard
import com.example.visits.ui.components.KpiSummaryCard
import com.example.visits.ui.components.SearchFieldBar
import com.example.visits.ui.components.StatusPill
import com.example.visits.ui.components.VisitsTopBar
import com.example.visits.util.DateUtils
import java.util.UUID

private val DefaultServiceCategories = listOf(
    "Escuela Dominical",
    "Reunión de Jóvenes",
    "Estudio Bíblico",
    "Reunión de oración"
)

@Composable
fun ServicesScreen(
    visits: List<Visit>,
    churchName: String,
    username: String,
    isAdmin: Boolean,
    absentMembersCount: Int,
    onSaveVisit: (Visit) -> Unit,
    onDeleteVisit: (Visit) -> Unit,
    onOpenAttendance: (Visit) -> Unit,
    onOpenAbsentMembers: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Todos") }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var visitToEdit by remember { mutableStateOf<Visit?>(null) }
    var visitToDelete by remember { mutableStateOf<Visit?>(null) }

    val filterOptions = remember { listOf("Todos") + DefaultServiceCategories + listOf("Otros") }

    val filteredVisits = remember(visits, searchQuery, selectedCategory) {
        visits.filter { visit ->
            val matchesCategory = when (selectedCategory) {
                "Todos" -> true
                "Otros" -> DefaultServiceCategories.none { it.equals(visit.serviceName, ignoreCase = true) }
                else -> visit.serviceName.equals(selectedCategory, ignoreCase = true)
            }
            val matchesQuery = searchQuery.isBlank() ||
                visit.serviceName.contains(searchQuery, ignoreCase = true) ||
                visit.notes.contains(searchQuery, ignoreCase = true) ||
                DateUtils.formatShortDate(visit.date).contains(searchQuery)
            matchesCategory && matchesQuery
        }
    }

    val recentAverage = remember(visits) {
        val sample = visits.take(8)
        if (sample.isEmpty()) 0 else sample.sumOf { it.totalAttendance } / sample.size
    }
    val latestAttendance = visits.firstOrNull()?.totalAttendance ?: 0

    Scaffold(
        topBar = {
            VisitsTopBar(
                title = churchName,
                subtitle = "Hola, $username • ${if (isAdmin) "Administrador" else "Equipo"}",
                showLogo = true,
                actions = {
                    IconButton(onClick = onOpenAbsentMembers) {
                        if (absentMembersCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge { Text("$absentMembersCount") }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = "Cuidado Pastoral",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Cuidado Pastoral"
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nuevo Servicio") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (visits.isNotEmpty()) {
                item(key = "summary_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiSummaryCard(
                            label = "Último servicio",
                            value = "$latestAttendance",
                            subtitle = visits.firstOrNull()?.serviceName ?: "",
                            icon = AppIcons.Church,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            label = "Promedio reciente",
                            value = "$recentAverage",
                            subtitle = "${visits.size} servicios registrados",
                            icon = AppIcons.Analytics,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchFieldBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Buscar por servicio, fecha o nota..."
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filterOptions, key = { it }) { option ->
                            FilterChip(
                                selected = selectedCategory == option,
                                onClick = { selectedCategory = option },
                                label = { Text(option) }
                            )
                        }
                    }
                }
            }

            if (filteredVisits.isEmpty()) {
                item(key = "empty_state") {
                    EmptyStateCard(
                        icon = AppIcons.Church,
                        title = if (visits.isEmpty()) "Aún no hay servicios registrados" else "Sin resultados para tu búsqueda",
                        subtitle = if (visits.isEmpty()) {
                            "Registra tu primer culto o reunión para llevar el control de asistencia y visitas nuevas."
                        } else {
                            "Prueba cambiando el filtro o limpiando el texto de búsqueda."
                        },
                        action = if (visits.isEmpty()) {
                            {
                                Button(onClick = { showCreateDialog = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Registrar primer servicio")
                                }
                            }
                        } else null
                    )
                }
            } else {
                items(filteredVisits, key = { it.id }) { visit ->
                    ServiceCard(
                        visit = visit,
                        isAdmin = isAdmin,
                        onOpenAttendance = { onOpenAttendance(visit) },
                        onEdit = { visitToEdit = visit },
                        onDelete = { visitToDelete = visit }
                    )
                }
            }
        }

        if (showCreateDialog) {
            ServiceFormDialog(
                initialVisit = null,
                onDismiss = { showCreateDialog = false },
                onConfirm = { created ->
                    onSaveVisit(created)
                    showCreateDialog = false
                }
            )
        }

        visitToEdit?.let { editing ->
            ServiceFormDialog(
                initialVisit = editing,
                onDismiss = { visitToEdit = null },
                onConfirm = { updated ->
                    onSaveVisit(updated)
                    visitToEdit = null
                }
            )
        }

        visitToDelete?.let { target ->
            AlertDialog(
                onDismissRequest = { visitToDelete = null },
                title = { Text("Eliminar servicio") },
                text = {
                    Text(
                        "¿Deseas eliminar \"${target.serviceName}\" del ${DateUtils.formatShortDate(target.date)}? También se borrará su pase de lista asociado."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteVisit(target)
                            visitToDelete = null
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { visitToDelete = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun ServiceCard(
    visit: Visit,
    isAdmin: Boolean,
    onOpenAttendance: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by rememberSaveable(visit.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .width(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = DateUtils.formatDayNumber(visit.date),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = DateUtils.formatMonthAbbrev(visit.date),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = visit.serviceName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = DateUtils.formatFriendlyDate(visit.date),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (visit.notes.isNotBlank() && !expanded) {
                            Text(
                                text = visit.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = "${visit.totalAttendance} asist.",
                        containerColor = if (visit.totalNewVisitors > 0) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (visit.totalNewVisitors > 0) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Miembros (${visit.totalMembers})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Adultos: ${visit.memberAdultCount} • Niños: ${visit.memberChildCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Nuevos (${visit.totalNewVisitors})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Adultos: ${visit.newVisitorAdultCount} • Niños: ${visit.newVisitorChildCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (visit.notes.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Notas: ${visit.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onOpenAttendance,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Pasar Asistencia")
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = onEdit) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Editar servicio",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (isAdmin) {
                                    IconButton(onClick = onDelete) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar servicio",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceFormDialog(
    initialVisit: Visit?,
    onDismiss: () -> Unit,
    onConfirm: (Visit) -> Unit
) {
    val services = remember { DefaultServiceCategories + listOf("Otro") }
    val initialIsCustom = initialVisit != null &&
        DefaultServiceCategories.none { it.equals(initialVisit.serviceName, ignoreCase = true) }

    var expanded by remember { mutableStateOf(false) }
    var selectedService by rememberSaveable {
        mutableStateOf(
            when {
                initialVisit == null -> services.first()
                initialIsCustom -> "Otro"
                else -> DefaultServiceCategories.first {
                    it.equals(initialVisit.serviceName, ignoreCase = true)
                }
            }
        )
    }
    var customService by rememberSaveable {
        mutableStateOf(if (initialIsCustom) initialVisit?.serviceName.orEmpty() else "")
    }
    var mAdultCount by rememberSaveable {
        mutableStateOf(initialVisit?.memberAdultCount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var mChildCount by rememberSaveable {
        mutableStateOf(initialVisit?.memberChildCount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var vAdultCount by rememberSaveable {
        mutableStateOf(initialVisit?.newVisitorAdultCount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var vChildCount by rememberSaveable {
        mutableStateOf(initialVisit?.newVisitorChildCount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var notes by rememberSaveable { mutableStateOf(initialVisit?.notes ?: "") }
    var selectedDate by rememberSaveable {
        mutableLongStateOf(initialVisit?.date ?: System.currentTimeMillis())
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localMillisToUtcPickerMillis(selectedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDate = DateUtils.utcPickerMillisToLocalNoon(utcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialVisit == null) "Nuevo Servicio" else "Editar Servicio",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedService,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tipo de servicio") },
                            trailingIcon = {
                                IconButton(onClick = { expanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            services.forEach { service ->
                                DropdownMenuItem(
                                    text = { Text(service) },
                                    onClick = {
                                        selectedService = service
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (selectedService == "Otro") {
                    item {
                        OutlinedTextField(
                            value = customService,
                            onValueChange = { customService = it },
                            label = { Text("Nombre del servicio o evento") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    OutlinedCard(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Fecha del servicio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateUtils.formatFriendlyDate(selectedDate),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Conteo inicial (opcional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = mAdultCount,
                            onValueChange = { if (it.all(Char::isDigit)) mAdultCount = it },
                            label = { Text("Miembros Ad.") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mChildCount,
                            onValueChange = { if (it.all(Char::isDigit)) mChildCount = it },
                            label = { Text("Miembros Niños") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vAdultCount,
                            onValueChange = { if (it.all(Char::isDigit)) vAdultCount = it },
                            label = { Text("Nuevos Ad.") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = vChildCount,
                            onValueChange = { if (it.all(Char::isDigit)) vChildCount = it },
                            label = { Text("Nuevos Niños") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Predicador / Notas (opcional)") },
                        shape = RoundedCornerShape(12.dp),
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val resolvedName = if (selectedService == "Otro") customService.trim() else selectedService
            Button(
                enabled = resolvedName.isNotBlank(),
                onClick = {
                    if (resolvedName.isNotBlank()) {
                        onConfirm(
                            Visit(
                                id = initialVisit?.id ?: UUID.randomUUID().toString(),
                                date = selectedDate,
                                serviceName = resolvedName,
                                memberAdultCount = mAdultCount.toIntOrNull() ?: 0,
                                memberChildCount = mChildCount.toIntOrNull() ?: 0,
                                newVisitorAdultCount = vAdultCount.toIntOrNull() ?: 0,
                                newVisitorChildCount = vChildCount.toIntOrNull() ?: 0,
                                notes = notes.trim()
                            )
                        )
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
