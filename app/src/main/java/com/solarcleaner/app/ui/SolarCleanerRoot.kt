package com.solarcleaner.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.solarcleaner.app.domain.Command
import com.solarcleaner.app.ui.components.ControlDock
import com.solarcleaner.app.ui.components.FeedbackBanner
import com.solarcleaner.app.ui.components.StopFab
import com.solarcleaner.app.ui.components.buildMachineView
import com.solarcleaner.app.ui.screens.ConnectionScreen
import com.solarcleaner.app.ui.screens.ControlScreen
import com.solarcleaner.app.ui.screens.DashboardScreen
import com.solarcleaner.app.ui.screens.HistoryScreen
import com.solarcleaner.app.ui.screens.SettingsScreen
import com.solarcleaner.app.ui.screens.SplashScreen
import com.solarcleaner.app.ui.theme.SolarColors
import com.solarcleaner.app.ui.theme.Spacing
import com.solarcleaner.app.ui.viewmodel.AppViewModelFactory
import com.solarcleaner.app.ui.viewmodel.HistoryViewModel
import com.solarcleaner.app.ui.viewmodel.MachineViewModel

private enum class Route(val path: String, val label: String, val icon: ImageVector?) {
    DASHBOARD("dashboard", "Dashboard", Icons.Filled.Dashboard),
    CONTROL("control", "Control", Icons.Filled.SettingsRemote),
    HISTORY("history", "History", Icons.Filled.History),
    SETTINGS("settings", "Settings", Icons.Filled.Settings),
    CONNECTION("connection", "Connection", null),
}

private val bottomRoutes = listOf(Route.DASHBOARD, Route.CONTROL, Route.HISTORY, Route.SETTINGS)

/** Screens that show the pinned Start/Stop dock. Every other screen gets a floating Stop instead. */
private val dockRoutes = setOf(Route.DASHBOARD.path, Route.CONTROL.path)

@Composable
fun SolarCleanerRoot(factory: AppViewModelFactory) {
    var splashDone by rememberSaveable { mutableStateOf(false) }
    Crossfade(targetState = splashDone, label = "splash") { done ->
        if (!done) SplashScreen(onFinished = { splashDone = true }) else MainScaffold(factory)
    }
}

@Composable
private fun MainScaffold(factory: AppViewModelFactory) {
    val machineVm: MachineViewModel = viewModel(factory = factory)
    val historyVm: HistoryViewModel = viewModel(factory = factory)
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showDock = current == null || current in dockRoutes

    fun go(route: Route) {
        nav.navigate(route.path) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = { if (!showDock) FabHost(machineVm) },
        bottomBar = {
            Column {
                if (showDock) DockHost(machineVm) else FeedbackHost(machineVm)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    bottomRoutes.forEach { r ->
                        NavigationBarItem(
                            selected = current == r.path,
                            onClick = { go(r) },
                            icon = { Icon(r.icon!!, contentDescription = r.label) },
                            label = { Text(r.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        // Content is centred with a maximum width so tablets and landscape stay tidy.
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            NavHost(nav, startDestination = Route.DASHBOARD.path, modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                composable(Route.DASHBOARD.path) {
                    DashboardScreen(
                        vm = machineVm,
                        onOpenSettings = { go(Route.SETTINGS) },
                        onOpenConnection = { nav.navigate(Route.CONNECTION.path) { launchSingleTop = true } },
                        onOpenHistory = { go(Route.HISTORY) },
                    )
                }
                composable(Route.CONTROL.path) { ControlScreen(machineVm) }
                composable(Route.HISTORY.path) { HistoryScreen(historyVm) }
                composable(Route.SETTINGS.path) {
                    SettingsScreen(machineVm, onOpenConnection = { nav.navigate(Route.CONNECTION.path) { launchSingleTop = true } })
                }
                composable(Route.CONNECTION.path) { ConnectionScreen(machineVm, onBack = { nav.popBackStack() }) }
            }
        }
    }
}

/** Pinned Start/Stop plus the result of the last command (Dashboard and Control). */
@Composable
private fun DockHost(vm: MachineViewModel) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val view = buildMachineView(snap, now, settings.refreshIntervalMs)
    ControlDock(
        snapshot = snap,
        canStart = view.canIssueCommands,
        onSend = { vm.send(it) },
        onDismissFeedback = { vm.dismissFeedback() },
    )
}

/** Floating Stop for History, Connection and Settings. */
@Composable
private fun FabHost(vm: MachineViewModel) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    StopFab(
        onClick = { vm.send(Command.MOTOR_STOP) },
        pending = Command.MOTOR_STOP in snap.pending,
    )
}

/** Shows the result of a command issued from the floating Stop, since there is no dock here. */
@Composable
private fun FeedbackHost(vm: MachineViewModel) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val fb = snap.feedback ?: return
    Surface(color = MaterialTheme.colorScheme.surface) {
        FeedbackBanner(
            fb,
            onDismiss = { vm.dismissFeedback() },
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        )
    }
}
