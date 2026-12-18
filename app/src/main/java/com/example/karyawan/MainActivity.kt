package com.example.karyawan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Approval
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.karyawan.data.local.Session
import com.example.karyawan.data.local.SessionState
import com.example.karyawan.ui.screens.*
import com.example.karyawan.ui.theme.KaryawanTheme
import com.example.karyawan.viewmodel.*
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable
    data object Absensi : AppRoute

    @Serializable
    data object Cuti : AppRoute

    @Serializable
    data object Patroli : AppRoute

    @Serializable
    data object SlipGaji : AppRoute

    @Serializable
    data object Approval : AppRoute
}

data class NavTab(
    val route: AppRoute,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as KaryawanApp).container
        setContent {
            KaryawanTheme {
                KaryawanRoot(container)
            }
        }
    }
}

@Composable
fun KaryawanRoot(container: AppContainer) {
    val sessionState by container.session.sessionState.collectAsStateWithLifecycle(
        initialValue = SessionState.Loading
    )

    when (val state = sessionState) {
        SessionState.Loading -> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.loading_session),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        SessionState.Unauthenticated -> {
            val vm: AuthViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { AuthViewModel(container.repository) }
                }
            )
            LoginScreen(vm)
        }

        is SessionState.Authenticated -> {
            MainScaffold(container, state.session)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(container: AppContainer, session: Session) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    val isSupervisor = session.role.equals("SUPERVISOR", ignoreCase = true) ||
        session.role.equals("ADMIN", ignoreCase = true)

    val tabs = remember(isSupervisor) {
        buildList {
            add(NavTab(AppRoute.Absensi, R.string.tab_absensi, Icons.Filled.Fingerprint, Icons.Outlined.Fingerprint, "nav_absensi"))
            add(NavTab(AppRoute.Cuti, R.string.tab_cuti, Icons.Filled.EventNote, Icons.Outlined.EventNote, "nav_cuti"))
            add(NavTab(AppRoute.Patroli, R.string.tab_patroli, Icons.Filled.Shield, Icons.Outlined.Shield, "nav_patroli"))
            add(NavTab(AppRoute.SlipGaji, R.string.tab_slip, Icons.Filled.Payments, Icons.Outlined.Payments, "nav_slip"))
            if (isSupervisor) {
                add(NavTab(AppRoute.Approval, R.string.tab_approval, Icons.Filled.Approval, Icons.Outlined.Approval, "nav_approval"))
            }
        }
    }

    val entry by navController.currentBackStackEntryAsState()
    val currentDestination = entry?.destination

    fun navigateTo(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = session.name.ifBlank { session.nip },
                                style = MaterialTheme.typography.titleMedium
                            )
                            val subtitle = listOfNotNull(
                                session.nip.takeIf { it.isNotBlank() },
                                session.role.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { scope.launch { container.repository.logout() } },
                            modifier = Modifier.testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_logout))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Absensi,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<AppRoute.Absensi> {
                        val vm: AttendanceViewModel = viewModel(
                            factory = viewModelFactory {
                                initializer {
                                    AttendanceViewModel(container.repository, container.location, appContext)
                                }
                            }
                        )
                        AbsensiScreen(vm, session.sites)
                    }
                    composable<AppRoute.Cuti> {
                        val vm: LeaveViewModel = viewModel(
                            factory = viewModelFactory {
                                initializer { LeaveViewModel(container.repository, appContext) }
                            }
                        )
                        CutiScreen(vm, session.sites)
                    }
                    composable<AppRoute.Patroli> {
                        val vm: PatrolViewModel = viewModel(
                            factory = viewModelFactory {
                                initializer {
                                    PatrolViewModel(container.repository, container.location, appContext)
                                }
                            }
                        )
                        PatroliScreen(vm, session.sites)
                    }
                    composable<AppRoute.SlipGaji> {
                        val vm: PayslipViewModel = viewModel(
                            factory = viewModelFactory {
                                initializer { PayslipViewModel(container.repository) }
                            }
                        )
                        SlipGajiScreen(vm)
                    }
                    if (isSupervisor) {
                        composable<AppRoute.Approval> {
                            val vm: ApprovalViewModel = viewModel(
                                factory = viewModelFactory {
                                    initializer { ApprovalViewModel(container.repository) }
                                }
                            )
                            ApprovalScreen(vm)
                        }
                    }
                }
            }
        }
    }
}
