package com.yatrimitra.app.ui

/**
 * Navigation route definitions for the app.
 *
 * Using sealed class for type-safe navigation with Compose Navigation.
 */
sealed class Screen(val route: String) {
    /** Home dashboard with route list */
    data object Home : Screen("home")

    /** Full-screen map with live simulation */
    data object Map : Screen("map")
}
