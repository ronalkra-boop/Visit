package com.example.visits.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.visits.data.Visitor
import com.example.visits.ui.components.AppIcons
import com.example.visits.ui.components.EmptyStateCard
import com.example.visits.ui.components.PhotoZoomDialog
import com.example.visits.ui.components.SearchFieldBar
import com.example.visits.ui.components.StatusPill
import com.example.visits.ui.components.VisitorAvatar
import com.example.visits.ui.components.VisitsTopBar
import com.example.visits.ui.theme.AmberContainer
import com.example.visits.ui.theme.AmberHighlight
import com.example.visits.ui.theme.WhatsAppGreen
import com.example.visits.util.ContactHelper
import com.example.visits.util.DateUtils
import com.example.visits.util.ImageStorageHelper
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

@Composable
fun VisitorsScreen(
    visitors: List<Visitor>,
    churchName: String,
    countryCode: String,
    onAddVisitor: (Visitor) -> Unit,
    onDeleteVisitor: (Visitor) -> Unit,
    onUpdateVisitor: (Visitor) -> Unit,
    onVisitorClick: (Visitor) -> Unit,
    isMembersTab: Boolean,
    isAdmin: Boolean
) {
    val context = LocalContext.current
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var visitorToEdit by remember { mutableStateOf<Visitor?>(null) }
    var visitorToDelete by remember { mutableStateOf<Visitor?>(null) }
    var visitorToChangeType by remember { mutableStateOf<Visitor?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf("Todos") }
    var expandedPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filterOptions = remember(isMembersTab) {
        if (isMembersTab) {
            listOf("Todos", "Cumpleaños próximos", "Adultos", "Niños")
        } else {
            listOf("Todos", "Este mes", "Cristianos", "Niños")
        }
    }

    val filteredVisitors = remember(visitors, searchQuery, activeFilter) {
        val nowCal = Calendar.getInstance()
        visitors.filter { visitor ->
            val matchesFilter = when (activeFilter) {
                "Cumpleaños próximos" -> DateUtils.isBirthdayWithinDays(visitor.birthday, 30)
                "Este mes" -> {
                    val vCal = Calendar.getInstance().apply { timeInMillis = visitor.firstVisitDate }
                    vCal.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH) &&
                        vCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
                }
                "Cristianos" -> visitor.isChristian
                "Adultos" -> !visitor.isChild
                "Niños" -> visitor.isChild
                else -> true
            }
            val matchesSearch = searchQuery.isBlank() ||
                visitor.name.contains(searchQuery, ignoreCase = true) ||
                visitor.phoneNumber.contains(searchQuery) ||
                visitor.address.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        topBar = {
            VisitsTopBar(
                title = if (isMembersTab) "Directorio de Miembros" else "Personas Nuevas",
                subtitle = "${visitors.size} registrados en $churchName",
                showLogo = true
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (isMembersTab) "Nuevo Miembro" else "Nueva Visita") },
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
            item(key = "search_and_chips") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchFieldBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Buscar por nombre, teléfono o dirección..."
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filterOptions, key = { it }) { filter ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(filter) }
                            )
                        }
                    }
                }
            }

            if (filteredVisitors.isEmpty()) {
                item(key = "empty_directory") {
                    EmptyStateCard(
                        icon = if (isMembersTab) AppIcons.Groups else AppIcons.PersonAdd,
                        title = if (visitors.isEmpty()) {
                            if (isMembersTab) "Sin miembros registrados" else "Sin personas nuevas registradas"
                        } else {
                            "No se encontraron coincidencias"
                        },
                        subtitle = if (visitors.isEmpty()) {
                            if (isMembersTab) {
                                "Agrega a los miembros de la congregación para llevar su perfil, cumpleaños y cuidado pastoral."
                            } else {
                                "Registra a quienes visitan la iglesia por primera vez para brindarles seguimiento."
                            }
                        } else {
                            "Prueba cambiando el filtro o limpiando el cuadro de búsqueda."
                        }
                    )
                }
            } else {
                items(filteredVisitors, key = { it.id }) { visitor ->
                    VisitorCard(
                        visitor = visitor,
                        isAdmin = isAdmin,
                        isMembersTab = isMembersTab,
                        onDelete = { visitorToDelete = visitor },
                        onEdit = { visitorToEdit = visitor },
                        onClick = { onVisitorClick(visitor) },
                        onTypeAction = { visitorToChangeType = visitor },
                        onPhotoClick = { url -> expandedPhoto = url to visitor.name },
                        onCall = { ContactHelper.makePhoneCall(context, visitor.phoneNumber) },
                        onWhatsApp = {
                            val message = if (isMembersTab) {
                                "Hola ${visitor.name} 👋, te saludamos de $churchName. ¡Esperamos verte en nuestro próximo servicio! Bendiciones. 🙏"
                            } else {
                                "Hola ${visitor.name} 👋, gracias por visitarnos en $churchName. Fue una alegría contar contigo. ¡Esperamos verte pronto nuevamente! Bendiciones. ✨🙏"
                            }
                            ContactHelper.openWhatsApp(context, visitor.phoneNumber, message, countryCode)
                        }
                    )
                }
            }
        }

        if (showAddDialog) {
            VisitorDialog(
                title = if (isMembersTab) "Registrar Miembro" else "Registrar Nueva Visita",
                initialVisitor = null,
                defaultIsNuevo = !isMembersTab,
                defaultIsMiembro = isMembersTab,
                onDismiss = { showAddDialog = false },
                onConfirm = {
                    onAddVisitor(it)
                    showAddDialog = false
                }
            )
        }

        visitorToEdit?.let { editing ->
            VisitorDialog(
                title = "Editar Perfil",
                initialVisitor = editing,
                defaultIsNuevo = editing.esNuevo,
                defaultIsMiembro = editing.esMiembro,
                onDismiss = { visitorToEdit = null },
                onConfirm = {
                    onUpdateVisitor(it)
                    visitorToEdit = null
                }
            )
        }

        visitorToDelete?.let { visitor ->
            AlertDialog(
                onDismissRequest = { visitorToDelete = null },
                title = { Text("Eliminar registro") },
                text = { Text("¿Deseas eliminar a ${visitor.name} de forma permanente?") },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteVisitor(visitor)
                            visitorToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { visitorToDelete = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }

        visitorToChangeType?.let { visitor ->
            val movingToMembers = !visitor.esMiembro
            AlertDialog(
                onDismissRequest = { visitorToChangeType = null },
                title = { Text(if (movingToMembers) "Integrar como Miembro" else "Mover a Nuevas Visitas") },
                text = {
                    Text(
                        "¿Confirmas mover a ${visitor.name} al directorio de ${if (movingToMembers) "Miembros" else "Personas Nuevas"}?"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onUpdateVisitor(
                                visitor.copy(
                                    esMiembro = movingToMembers,
                                    esNuevo = !movingToMembers
                                )
                            )
                            visitorToChangeType = null
                        }
                    ) {
                        Text("Confirmar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { visitorToChangeType = null }) {
                        Text("Cancelar")
                    }
                }
            )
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
private fun VisitorCard(
    visitor: Visitor,
    isAdmin: Boolean,
    isMembersTab: Boolean,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onClick: () -> Unit,
    onTypeAction: () -> Unit,
    onPhotoClick: (String) -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    var expanded by rememberSaveable(visitor.id) { mutableStateOf(false) }
    val hasUpcomingBirthday = remember(visitor.birthday) {
        DateUtils.isBirthdayWithinDays(visitor.birthday, 14)
    }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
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
                        val subtitle = when {
                            visitor.phoneNumber.isNotBlank() -> visitor.phoneNumber
                            isMembersTab && visitor.birthday != null -> "Cumpleaños: ${DateUtils.formatBirthday(visitor.birthday)}"
                            !isMembersTab -> "Visita: ${DateUtils.formatShortDate(visitor.firstVisitDate)}"
                            else -> "Sin teléfono registrado"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasUpcomingBirthday) {
                        StatusPill(
                            text = "Cumpleaños",
                            containerColor = AmberContainer,
                            contentColor = AmberHighlight,
                            icon = AppIcons.Cake
                        )
                    } else if (visitor.isChild) {
                        StatusPill(
                            text = "Niño/a",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!isMembersTab) {
                                Text(
                                    text = "Primera visita: ${DateUtils.formatFriendlyDate(visitor.firstVisitDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            visitor.birthday?.let { bday ->
                                Text(
                                    text = "Cumpleaños: ${DateUtils.formatBirthday(bday)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (visitor.address.isNotBlank()) {
                                Text(
                                    text = "Dirección: ${visitor.address}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (visitor.previousChurch.isNotBlank()) {
                                Text(
                                    text = "Iglesia anterior: ${visitor.previousChurch}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (visitor.notes.isNotBlank()) {
                                Text(
                                    text = "Notas: ${visitor.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = onClick,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ver Perfil", style = MaterialTheme.typography.labelMedium)
                                }

                                if (visitor.phoneNumber.isNotBlank()) {
                                    Surface(
                                        onClick = onWhatsApp,
                                        shape = CircleShape,
                                        color = WhatsAppGreen,
                                        contentColor = Color.White,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.ChatBubble,
                                                contentDescription = "WhatsApp",
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = onCall,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Call,
                                                contentDescription = "Llamar",
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(onClick = onTypeAction) {
                                    Icon(
                                        imageVector = if (isMembersTab) Icons.Default.Refresh else Icons.Default.Star,
                                        contentDescription = if (isMembersTab) "Mover a visitas" else "Integrar como miembro",
                                        tint = if (isMembersTab) MaterialTheme.colorScheme.secondary else AmberHighlight
                                    )
                                }
                                IconButton(onClick = onEdit) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Editar",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (isAdmin) {
                                    IconButton(onClick = onDelete) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar",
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
fun VisitorDialog(
    title: String,
    initialVisitor: Visitor?,
    defaultIsNuevo: Boolean = false,
    defaultIsMiembro: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Visitor) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf(initialVisitor?.name ?: "") }
    var phone by rememberSaveable { mutableStateOf(initialVisitor?.phoneNumber ?: "") }
    var email by rememberSaveable { mutableStateOf(initialVisitor?.email ?: "") }
    var address by rememberSaveable { mutableStateOf(initialVisitor?.address ?: "") }
    var notes by rememberSaveable { mutableStateOf(initialVisitor?.notes ?: "") }
    var esNuevo by rememberSaveable { mutableStateOf(initialVisitor?.esNuevo ?: defaultIsNuevo) }
    var esMiembro by rememberSaveable { mutableStateOf(initialVisitor?.esMiembro ?: defaultIsMiembro) }
    var isChild by rememberSaveable { mutableStateOf(initialVisitor?.isChild ?: false) }
    var firstVisitDate by rememberSaveable {
        mutableLongStateOf(initialVisitor?.firstVisitDate ?: System.currentTimeMillis())
    }
    var birthday by rememberSaveable { mutableStateOf(initialVisitor?.birthday) }
    var isChristian by rememberSaveable {
        mutableStateOf(initialVisitor?.isChristian ?: defaultIsMiembro)
    }
    var previousChurch by rememberSaveable { mutableStateOf(initialVisitor?.previousChurch ?: "") }
    var photoUrl by rememberSaveable { mutableStateOf(initialVisitor?.photoUrl) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    var showPhotoOptions by rememberSaveable { mutableStateOf(false) }
    var showFirstVisitPicker by rememberSaveable { mutableStateOf(false) }
    var showBirthdayPicker by rememberSaveable { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = ImageStorageHelper.persistAvatarFromUri(context, uri)
                if (saved != null) {
                    photoUrl = saved
                } else {
                    Toast.makeText(context, "No se pudo guardar la imagen seleccionada", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uriStr = pendingCameraUriString
        if (success && !uriStr.isNullOrBlank()) {
            scope.launch {
                val saved = ImageStorageHelper.persistAvatarFromUri(context, Uri.parse(uriStr))
                if (saved != null) {
                    photoUrl = saved
                } else {
                    Toast.makeText(context, "No se pudo procesar la foto tomada", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showFirstVisitPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localMillisToUtcPickerMillis(firstVisitDate)
        )
        DatePickerDialog(
            onDismissRequest = { showFirstVisitPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utc ->
                            firstVisitDate = DateUtils.utcPickerMillisToLocalNoon(utc)
                        }
                        showFirstVisitPicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showFirstVisitPicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showBirthdayPicker) {
        val initialBday = birthday ?: System.currentTimeMillis()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localMillisToUtcPickerMillis(initialBday)
        )
        DatePickerDialog(
            onDismissRequest = { showBirthdayPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utc ->
                            birthday = DateUtils.utcPickerMillisToLocalNoon(utc)
                        }
                        showBirthdayPicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showBirthdayPicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { showPhotoOptions = true },
                            shape = CircleShape,
                            color = Color.Transparent
                        ) {
                            VisitorAvatar(
                                name = name.ifBlank { "+" },
                                photoUrl = photoUrl,
                                size = 84.dp
                            )
                        }
                        TextButton(onClick = { showPhotoOptions = true }) {
                            Text(if (photoUrl == null) "Añadir fotografía" else "Cambiar fotografía")
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre completo *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isChild,
                            onClick = { isChild = false },
                            label = { Text("Adulto / Joven") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = isChild,
                            onClick = { isChild = true },
                            label = { Text("Niño / Niña") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Teléfono / WhatsApp") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Correo electrónico (opcional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedCard(
                        onClick = { showBirthdayPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AppIcons.Cake,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = birthday?.let { "Cumpleaños: ${DateUtils.formatBirthday(it)}" }
                                        ?: "Registrar fecha de cumpleaños",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (birthday != null) {
                                TextButton(onClick = { birthday = null }) {
                                    Text("Quitar")
                                }
                            }
                        }
                    }
                }

                if (!esMiembro) {
                    item {
                        OutlinedCard(
                            onClick = { showFirstVisitPicker = true },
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
                                Text(
                                    text = "Primera visita: ${DateUtils.formatShortDate(firstVisitDate)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Dirección / Barrio") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isChristian = !isChristian }
                    ) {
                        Checkbox(checked = isChristian, onCheckedChange = { isChristian = it })
                        Text("¿Asistía antes a una iglesia cristiana?")
                    }
                }

                if (isChristian) {
                    item {
                        OutlinedTextField(
                            value = previousChurch,
                            onValueChange = { previousChurch = it },
                            label = { Text("Iglesia de procedencia") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notas o petición de oración") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().isNotBlank(),
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isNotBlank()) {
                        onConfirm(
                            Visitor(
                                id = initialVisitor?.id ?: UUID.randomUUID().toString(),
                                name = cleanName,
                                phoneNumber = phone.trim(),
                                email = email.trim(),
                                address = address.trim(),
                                notes = notes.trim(),
                                esNuevo = esNuevo,
                                esMiembro = esMiembro,
                                isChristian = isChristian,
                                previousChurch = if (isChristian) previousChurch.trim() else "",
                                photoUrl = photoUrl,
                                firstVisitDate = firstVisitDate,
                                birthday = birthday,
                                isChild = isChild
                            )
                        )
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )

    if (showPhotoOptions) {
        AlertDialog(
            onDismissRequest = { showPhotoOptions = false },
            title = { Text("Fotografía de perfil") },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text("Tomar foto con la cámara") },
                        leadingContent = { Icon(Icons.Default.Add, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showPhotoOptions = false
                            runCatching {
                                val (_, uri) = ImageStorageHelper.createTempCameraUri(context)
                                pendingCameraUriString = uri.toString()
                                cameraLauncher.launch(uri)
                            }.onFailure {
                                Toast.makeText(context, "No se pudo iniciar la cámara", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Elegir de la galería") },
                        leadingContent = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showPhotoOptions = false
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    if (photoUrl != null) {
                        ListItem(
                            headlineContent = {
                                Text("Quitar foto actual", color = MaterialTheme.colorScheme.error)
                            },
                            leadingContent = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            modifier = Modifier.clickable {
                                photoUrl = null
                                showPhotoOptions = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoOptions = false }) { Text("Cerrar") }
            }
        )
    }
}
