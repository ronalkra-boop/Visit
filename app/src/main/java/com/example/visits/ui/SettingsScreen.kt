package com.example.visits.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.visits.data.MemberLastVisitRow
import com.example.visits.data.User
import com.example.visits.data.Visit
import com.example.visits.data.Visitor
import com.example.visits.ui.components.AppIcons
import com.example.visits.ui.components.StatusPill
import com.example.visits.ui.components.VisitsTopBar
import com.example.visits.util.DateUtils
import com.example.visits.util.ReportExporter
import com.example.visits.util.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    currentUser: User?,
    allUsers: List<User>,
    churchName: String,
    countryCode: String,
    themeMode: ThemeMode,
    absentCount: Int,
    visits: List<Visit>,
    visitors: List<Visitor>,
    membersWithLastVisit: List<MemberLastVisitRow>,
    isAdmin: Boolean,
    onUpdateChurchName: (String) -> Unit,
    onUpdateCountryCode: (String) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onNavigateToAbsent: () -> Unit,
    onRegisterNewUser: (String, String, Boolean) -> Unit,
    onDeleteUser: (User) -> Unit,
    onBackup: suspend () -> String,
    onRestore: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPreferencesDialog by rememberSaveable { mutableStateOf(false) }
    var showAddUserDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var userToDelete by remember { mutableStateOf<User?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onBackup()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (ok) "Copia de seguridad guardada correctamente" else "No se pudo guardar el archivo",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonContent = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (!jsonContent.isNullOrBlank()) {
                    onRestore(jsonContent)
                } else {
                    Toast.makeText(context, "No se pudo leer el archivo seleccionado", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            VisitsTopBar(
                title = "Ajustes y Reportes",
                subtitle = "$churchName  •  Versión 2.0",
                showLogo = true
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Cuidado Pastoral
            item(key = "pastoral_care_card") {
                SectionCard(
                    title = "Cuidado Pastoral",
                    subtitle = "Identifica y contacta a los miembros que no han asistido en los últimos 14 días."
                ) {
                    Button(
                        onClick = onNavigateToAbsent,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (absentCount > 0) {
                                "Ver Miembros Ausentes ($absentCount pendientes)"
                            } else {
                                "Ver Seguimiento Pastoral"
                            }
                        )
                    }
                }
            }

            // 2. Centro de Informes y Exportación
            item(key = "reports_card") {
                SectionCard(
                    title = "Informes y Documentos Oficiales",
                    subtitle = "Genera reportes multipágina en PDF con membrete o archivos compatibles con Excel."
                ) {
                    Text(
                        text = "DOCUMENTOS PDF",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    ReportExporter.exportVisitsPdf(context, churchName, visits)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(AppIcons.DocumentText, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Asistencia")
                        }
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    ReportExporter.exportDirectoryPdf(
                                        context = context,
                                        churchName = churchName,
                                        visitors = visitors.filter { it.esMiembro },
                                        title = "Directorio de Miembros",
                                        fileName = "Directorio_Miembros.pdf"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(AppIcons.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Miembros")
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                ReportExporter.exportDirectoryPdf(
                                    context = context,
                                    churchName = churchName,
                                    visitors = visitors.filter { !it.esMiembro },
                                    title = "Directorio de Nuevas Visitas",
                                    fileName = "Directorio_Nuevas_Visitas.pdf"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PDF Directorio de Nuevas Visitas")
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "HOJAS DE CÁLCULO (EXCEL / CSV)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch { ReportExporter.exportVisitsCsv(context, visits) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CSV Servicios")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch { ReportExporter.exportDirectoryCsv(context, visitors) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CSV Personas")
                        }
                    }
                }
            }

            // 3. Identidad y Apariencia
            item(key = "preferences_card") {
                SectionCard(
                    title = "Identidad y Apariencia",
                    subtitle = "Personaliza el nombre del ministerio en encabezados/reportes, el prefijo de WhatsApp y el tema."
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = churchName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Prefijo telefónico WhatsApp: $countryCode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { showPreferencesDialog = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Editar")
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "TEMA DE LA APLICACIÓN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = { onUpdateThemeMode(ThemeMode.LIGHT) },
                            label = { Text("Claro") }
                        )
                        FilterChip(
                            selected = themeMode == ThemeMode.DARK,
                            onClick = { onUpdateThemeMode(ThemeMode.DARK) },
                            label = { Text("Oscuro") }
                        )
                        FilterChip(
                            selected = themeMode == ThemeMode.SYSTEM,
                            onClick = { onUpdateThemeMode(ThemeMode.SYSTEM) },
                            label = { Text("Automático") }
                        )
                    }
                }
            }

            // 4. Administración de Usuarios y Copias de Seguridad
            if (isAdmin) {
                item(key = "team_management_card") {
                    SectionCard(
                        title = "Equipo y Control de Acceso",
                        subtitle = "Gestiona los usuarios autorizados para registrar asistencias o administrar el sistema."
                    ) {
                        allUsers.forEach { user ->
                            val isCurrent = user.username.equals(currentUser?.username, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (isCurrent) "${user.username} (Tú)" else user.username,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (user.isAdmin) "Administrador" else "Equipo / Registrador",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!isCurrent) {
                                    IconButton(onClick = { userToDelete = user }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar usuario",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else {
                                    StatusPill(text = "Activo")
                                }
                            }
                        }

                        Button(
                            onClick = { showAddUserDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Agregar Miembro del Equipo")
                        }
                    }
                }

                item(key = "backup_card") {
                    SectionCard(
                        title = "Copia de Seguridad (JSON)",
                        subtitle = "Exporta o restaura todos los servicios, miembros, visitas y pases de lista."
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val stamp = DateUtils.formatShortDate(System.currentTimeMillis()).replace("/", "-")
                                    createBackupLauncher.launch("visits_respaldo_$stamp.json")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Exportar Respaldo")
                            }
                            OutlinedButton(
                                onClick = { restoreBackupLauncher.launch("application/json") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Restaurar Archivo")
                            }
                        }
                    }
                }
            }

            // 5. Sesión activa
            item(key = "account_card") {
                SectionCard(
                    title = "Sesión Activa",
                    subtitle = "Conectado como ${currentUser?.username.orEmpty()} (${if (isAdmin) "Administrador" else "Equipo"})."
                ) {
                    OutlinedButton(
                        onClick = { showLogoutConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cerrar Sesión")
                    }
                }
            }
        }

        if (showPreferencesDialog) {
            PreferencesDialog(
                initialChurchName = churchName,
                initialCountryCode = countryCode,
                onDismiss = { showPreferencesDialog = false },
                onSave = { newName, newCode ->
                    onUpdateChurchName(newName)
                    onUpdateCountryCode(newCode)
                    showPreferencesDialog = false
                }
            )
        }

        if (showAddUserDialog) {
            AddUserDialog(
                onDismiss = { showAddUserDialog = false },
                onConfirm = { username, password, isUserAdmin ->
                    onRegisterNewUser(username, password, isUserAdmin)
                    showAddUserDialog = false
                }
            )
        }

        userToDelete?.let { target ->
            AlertDialog(
                onDismissRequest = { userToDelete = null },
                title = { Text("Eliminar cuenta de usuario") },
                text = { Text("¿Deseas revocar el acceso de \"${target.username}\"?") },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteUser(target)
                            userToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { userToDelete = null }) { Text("Cancelar") }
                }
            )
        }

        if (showLogoutConfirm) {
            AlertDialog(
                onDismissRequest = { showLogoutConfirm = false },
                title = { Text("Cerrar sesión") },
                text = { Text("¿Deseas salir de la cuenta actual?") },
                confirmButton = {
                    Button(
                        onClick = {
                            showLogoutConfirm = false
                            onLogout()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Cerrar sesión")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancelar") }
                }
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
private fun PreferencesDialog(
    initialChurchName: String,
    initialCountryCode: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialChurchName) }
    var code by rememberSaveable { mutableStateOf(initialCountryCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar Identidad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la iglesia o ministerio") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Prefijo telefónico (ej. +57, +52, +1)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, code) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun AddUserDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Boolean) -> Unit
) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var isAdmin by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Usuario del Equipo", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Nombre de usuario") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña (mínimo 4 caracteres)") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) AppIcons.VisibilityOff else AppIcons.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isAdmin, onCheckedChange = { isAdmin = it })
                    Column {
                        Text("Permisos de Administrador", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Puede eliminar registros, gestionar usuarios y restaurar copias.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = username.trim().isNotBlank() && password.length >= 4,
                onClick = { onConfirm(username.trim(), password, isAdmin) }
            ) {
                Text("Crear Usuario")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
