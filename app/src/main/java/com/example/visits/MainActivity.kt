package com.example.visits

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.visits.ui.AbsentMembersScreen
import com.example.visits.ui.AttendanceScreen
import com.example.visits.ui.LoginScreen
import com.example.visits.ui.ServicesScreen
import com.example.visits.ui.SettingsScreen
import com.example.visits.ui.StatsScreen
import com.example.visits.ui.VisitorHistoryScreen
import com.example.visits.ui.VisitorsScreen
import com.example.visits.ui.VisitsViewModel
import com.example.visits.ui.components.AppIcons
import com.example.visits.ui.navigation.AbsentMembersRoute
import com.example.visits.ui.navigation.AttendanceRoute
import com.example.visits.ui.navigation.MembersRoute
import com.example.visits.ui.navigation.NewVisitorsRoute
import com.example.visits.ui.navigation.ServicesRoute
import com.example.visits.ui.navigation.SettingsRoute
import com.example.visits.ui.navigation.StatsRoute
import com.example.visits.ui.navigation.VisitorProfileRoute
import com.example.visits.ui.theme.VisitsTheme

class MainActivity : ComponentActivity() {
    private val viewModel: VisitsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val isInitializing by viewModel.isInitializing.collectAsState()
            val currentUser by viewModel.currentUser.collectAsState()
            val isRegistered by viewModel.isUserRegistered.collectAsState()
            val churchName by viewModel.churchName.collectAsState()

            VisitsTheme(themeMode = themeMode) {
                when {
                    isInitializing -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    currentUser == null -> {
                        LoginScreen(
                            churchName = churchName,
                            isRegistered = isRegistered,
                            onLogin = { username, password, onDone ->
                                viewModel.loginUser(username, password, onDone)
                            },
                            onInitialAdminRegister = { username, password, onDone ->
                                viewModel.registerUser(username, password, isAdmin = true, onDone)
                            }
                        )
                    }
                    else -> {
                        AppMainContent(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

private data class BottomTabItem<T : Any>(
    val route: T,
    val label: String,
    val icon: ImageVector,
    val isSelected: (androidx.navigation.NavDestination?) -> Boolean
)

@Composable
fun AppMainContent(viewModel: VisitsViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()

    val visits by viewModel.allVisits.collectAsState()
    val visitors by viewModel.allVisitors.collectAsState()
    val membersWithLastVisit by viewModel.membersWithLastVisit.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val churchName by viewModel.churchName.collectAsState()
    val countryCode by viewModel.countryCode.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()

    val isAdmin = currentUser?.isAdmin == true
    val username = currentUser?.username ?: ""

    val absentFourteenDaysCount = remember(membersWithLastVisit) {
        val cutoff = System.currentTimeMillis() - (14L * 24L * 60L * 60L * 1_000L)
        membersWithLastVisit.count { row ->
            row.lastVisitDate == null || row.lastVisitDate < cutoff
        }
    }

    val tabs = remember {
        listOf(
            BottomTabItem(
                route = ServicesRoute,
                label = "Servicios",
                icon = AppIcons.Church,
                isSelected = { it?.hasRoute<ServicesRoute>() == true }
            ),
            BottomTabItem(
                route = NewVisitorsRoute,
                label = "Nuevos",
                icon = AppIcons.PersonAdd,
                isSelected = { it?.hasRoute<NewVisitorsRoute>() == true }
            ),
            BottomTabItem(
                route = MembersRoute,
                label = "Miembros",
                icon = AppIcons.Groups,
                isSelected = { it?.hasRoute<MembersRoute>() == true }
            ),
            BottomTabItem(
                route = StatsRoute,
                label = "Análisis",
                icon = AppIcons.Analytics,
                isSelected = { it?.hasRoute<StatsRoute>() == true }
            ),
            BottomTabItem(
                route = SettingsRoute,
                label = "Ajustes",
                icon = Icons.Default.Settings,
                isSelected = { it?.hasRoute<SettingsRoute>() == true }
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = tabs.any { it.isSelected(currentDestination) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab.isSelected(currentDestination)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(imageVector = tab.icon, contentDescription = tab.label)
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ServicesRoute,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<ServicesRoute> {
                ServicesScreen(
                    visits = visits,
                    churchName = churchName,
                    username = username,
                    isAdmin = isAdmin,
                    absentMembersCount = absentFourteenDaysCount,
                    onSaveVisit = { viewModel.saveVisit(it) },
                    onDeleteVisit = { viewModel.deleteVisit(it) },
                    onOpenAttendance = { visit ->
                        navController.navigate(AttendanceRoute(visitId = visit.id))
                    },
                    onOpenAbsentMembers = {
                        navController.navigate(AbsentMembersRoute)
                    }
                )
            }

            composable<NewVisitorsRoute> {
                val newVisitorsOnly = remember(visitors) {
                    visitors.filter { it.esNuevo && !it.esMiembro }
                }
                VisitorsScreen(
                    visitors = newVisitorsOnly,
                    churchName = churchName,
                    countryCode = countryCode,
                    onAddVisitor = { viewModel.addVisitor(it.copy(esNuevo = true, esMiembro = false)) },
                    onDeleteVisitor = { viewModel.deleteVisitor(it) },
                    onUpdateVisitor = { viewModel.updateVisitor(it) },
                    onVisitorClick = { visitor ->
                        navController.navigate(VisitorProfileRoute(visitorId = visitor.id))
                    },
                    isMembersTab = false,
                    isAdmin = isAdmin
                )
            }

            composable<MembersRoute> {
                val membersOnly = remember(visitors) {
                    visitors.filter { it.esMiembro }
                }
                VisitorsScreen(
                    visitors = membersOnly,
                    churchName = churchName,
                    countryCode = countryCode,
                    onAddVisitor = { viewModel.addVisitor(it.copy(esNuevo = false, esMiembro = true)) },
                    onDeleteVisitor = { viewModel.deleteVisitor(it) },
                    onUpdateVisitor = { viewModel.updateVisitor(it) },
                    onVisitorClick = { visitor ->
                        navController.navigate(VisitorProfileRoute(visitorId = visitor.id))
                    },
                    isMembersTab = true,
                    isAdmin = isAdmin
                )
            }

            composable<StatsRoute> {
                StatsScreen(
                    visits = visits,
                    churchName = churchName
                )
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    currentUser = currentUser,
                    allUsers = allUsers,
                    churchName = churchName,
                    countryCode = countryCode,
                    themeMode = themeMode,
                    absentCount = absentFourteenDaysCount,
                    visits = visits,
                    visitors = visitors,
                    membersWithLastVisit = membersWithLastVisit,
                    isAdmin = isAdmin,
                    onUpdateChurchName = { viewModel.updateChurchName(it) },
                    onUpdateCountryCode = { viewModel.updateCountryCode(it) },
                    onUpdateThemeMode = { viewModel.updateThemeMode(it) },
                    onNavigateToAbsent = { navController.navigate(AbsentMembersRoute) },
                    onRegisterNewUser = { newU, newP, newIsAdmin ->
                        viewModel.registerUser(newU, newP, newIsAdmin) { ok ->
                            val msg = if (ok) {
                                "Usuario \"$newU\" creado correctamente"
                            } else {
                                "El nombre de usuario ya existe o no es válido"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDeleteUser = { viewModel.deleteUserAccount(it) },
                    onBackup = { viewModel.createBackupJson() },
                    onRestore = { jsonText ->
                        viewModel.restoreFromJson(jsonText) { result ->
                            result.onSuccess { backup ->
                                Toast.makeText(
                                    context,
                                    "Respaldo restaurado: ${backup.visits.size} servicios y ${backup.visitors.size} personas",
                                    Toast.LENGTH_LONG
                                ).show()
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "El archivo seleccionado no es un respaldo válido",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    onLogout = { viewModel.logout() }
                )
            }

            composable<AbsentMembersRoute> {
                AbsentMembersScreen(
                    membersWithLastVisit = membersWithLastVisit,
                    churchName = churchName,
                    countryCode = countryCode,
                    onMemberClick = { visitor ->
                        navController.navigate(VisitorProfileRoute(visitorId = visitor.id))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<AttendanceRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<AttendanceRoute>()
                val presentVisitors by viewModel.getVisitorsForVisit(route.visitId)
                    .collectAsState(initial = emptyList())
                val currentVisit = visits.find { it.id == route.visitId }

                AttendanceScreen(
                    currentVisit = currentVisit,
                    allVisitors = visitors,
                    presentVisitorIds = presentVisitors.map { it.id },
                    onUpdateCounts = { mAd, mCh, vAd, vCh ->
                        viewModel.updateVisitCounts(route.visitId, mAd, mCh, vAd, vCh)
                    },
                    onSyncCountsFromRollCall = {
                        viewModel.syncVisitCountsFromRollCall(route.visitId)
                    },
                    onToggleAttendance = { visitorId, isPresent ->
                        viewModel.toggleAttendance(route.visitId, visitorId, isPresent)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<VisitorProfileRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<VisitorProfileRoute>()
                val history by viewModel.getVisitsForVisitor(route.visitorId)
                    .collectAsState(initial = emptyList())
                val person = visitors.find { it.id == route.visitorId }

                VisitorHistoryScreen(
                    visitor = person,
                    history = history,
                    churchName = churchName,
                    countryCode = countryCode,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
