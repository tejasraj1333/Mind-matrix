package com.yatrimitra.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.yatrimitra.app.ui.Screen
import com.yatrimitra.app.ui.screens.HomeScreen
import com.yatrimitra.app.ui.screens.MapScreen
import com.yatrimitra.app.ui.theme.YatriMitraTheme
import com.yatrimitra.app.viewmodel.SimulationViewModel

/**
 * Main entry point of the Yatri-Mitra application.
 *
 * Responsibilities:
 * - Install splash screen
 * - Enable edge-to-edge display
 * - Set Compose content with app theme
 * - Host the navigation graph
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            YatriMitraTheme {
                YatriMitraApp()
            }
        }
    }
}

/**
 * Root composable with navigation.
 *
 * The ViewModel is created at this level so it's shared across
 * both Home and Map screens — the simulation state stays alive
 * when navigating between screens.
 */
@Composable
fun YatriMitraApp(vm: SimulationViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        // ── Home Screen ──────────────────────────────────────
        composable(Screen.Home.route) {
            HomeScreen(
                state = state,
                onToggle = { vm.toggleSimulation() },
                onRouteClick = { routeId ->
                    // Select the first vehicle on this route for ETA tracking
                    val vehicle = state.vehicles.firstOrNull { it.routeId == routeId }
                    vm.selectVehicle(vehicle?.id)
                    navController.navigate(Screen.Map.route)
                },
                onOpenMap = {
                    navController.navigate(Screen.Map.route)
                }
            )
        }

        // ── Map Screen ───────────────────────────────────────
        composable(Screen.Map.route) {
            MapScreen(
                state = state,
                onToggle = { vm.toggleSimulation() },
                onReset = { vm.resetSimulation() },
                onVehicleTap = { vehicleId ->
                    vm.selectVehicle(vehicleId)
                },
                onStopSelected = { stopId ->
                    vm.selectDestinationStop(stopId)
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
