package com.example.karyawan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.compose.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.karyawan.data.local.Session
import com.example.karyawan.ui.*
import com.example.karyawan.viewmodel.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as KaryawanApp).container
        setContent {
            MaterialTheme { KaryawanRoot(container) }
        }
    }
}

enum class Tab(val route: String, val label: String) {
    ABSENSI("absensi", "Absensi"),
    CUTI("cuti", "Cuti"),
    PATROLI("patroli", "Patroli"),
    SLIP("slip", "Slip Gaji"),
    APPROVAL("approval", "Approval")
}

@Composable
fun KaryawanRoot(container: AppContainer) {
    // TODO: tampilkan splash saat sesi masih dimuat, supaya layar login tidak berkedip.
    val session by container.session.session.collectAsStateWithLifecycle(initialValue = null)
    val current = session
    if (current == null) {
        val vm: AuthViewModel = viewModel(factory = viewModelFactory {
            initializer { AuthViewModel(container.repository) }
        })
        LoginScreen(vm)
    } else {
        MainScaffold(container, current)
    }
}

@Composable
fun MainScaffold(container: AppContainer, session: Session) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    val isSupervisor = session.role == "SUPERVISOR" || session.role == "ADMIN"
    val tabs = Tab.entries.filter { it != Tab.APPROVAL || isSupervisor }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(session.name) },
                actions = {
                    TextButton(onClick = { scope.launch { container.repository.logout() } }) { Text("Keluar") }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = route == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(tab.label.first().toString()) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { inner ->
        NavHost(nav, startDestination = Tab.ABSENSI.route, modifier = Modifier.padding(inner)) {
            composable(Tab.ABSENSI.route) {
                val vm: AttendanceViewModel = viewModel(factory = viewModelFactory {
                    initializer { AttendanceViewModel(container.repository, container.location, appContext) }
                })
                AbsensiScreen(vm, session.sites)
            }
            composable(Tab.CUTI.route) {
                val vm: LeaveViewModel = viewModel(factory = viewModelFactory {
                    initializer { LeaveViewModel(container.repository, appContext) }
                })
                CutiScreen(vm, session.sites)
            }
            composable(Tab.PATROLI.route) {
                val vm: PatrolViewModel = viewModel(factory = viewModelFactory {
                    initializer { PatrolViewModel(container.repository, container.location, appContext) }
                })
                PatroliScreen(vm, session.sites)
            }
            composable(Tab.SLIP.route) {
                val vm: PayslipViewModel = viewModel(factory = viewModelFactory {
                    initializer { PayslipViewModel(container.repository) }
                })
                SlipGajiScreen(vm)
            }
            if (isSupervisor) {
                composable(Tab.APPROVAL.route) {
                    val vm: ApprovalViewModel = viewModel(factory = viewModelFactory {
                        initializer { ApprovalViewModel(container.repository) }
                    })
                    ApprovalScreen(vm)
                }
            }
        }
    }
}
