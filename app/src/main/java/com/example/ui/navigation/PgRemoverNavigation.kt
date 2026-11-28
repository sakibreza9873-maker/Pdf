package com.example.ui.navigation

import androidx.navigation.NavHostController

/**
 * Unique Navigation Compose route IDs for the 5-screen PG Remover studio flow
 * (plus the intermediate Cutout/Dummy Result Preview handoff into the full Editor).
 */
object PgRemoverRoutes {
    const val ROUTE_PG_ONBOARDING = "pg_onboarding"
    const val ROUTE_PG_SELECTION = "pg_selection"
    const val ROUTE_PG_PROCESSING = "pg_processing"
    const val ROUTE_PG_RESULT_PREVIEW = "pg_result_preview"
    const val ROUTE_PG_EDITOR = "pg_editor"
    const val ROUTE_PG_EXPORT = "pg_export"
}

/**
 * Transitions from Screen 1 (Onboarding) to Screen 2 (Image Selection),
 * removing Onboarding from the backstack so Back exits PG Remover cleanly.
 */
fun NavHostController.navigateAfterPgOnboarding() {
    navigate(PgRemoverRoutes.ROUTE_PG_SELECTION) {
        popUpTo(PgRemoverRoutes.ROUTE_PG_ONBOARDING) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Transitions to Screen 3 (Processing) as a single-top destination.
 */
fun NavHostController.navigateToPgProcessing() {
    navigate(PgRemoverRoutes.ROUTE_PG_PROCESSING) {
        popUpTo(PgRemoverRoutes.ROUTE_PG_SELECTION) { inclusive = false }
        launchSingleTop = true
    }
}

/**
 * Transitions from Screen 3 (Processing) to the Result Preview handoff screen,
 * popping Processing so Back returns straight to Image Selection rather than re-processing.
 */
fun NavHostController.navigatePgProcessingToResultPreview() {
    navigate(PgRemoverRoutes.ROUTE_PG_RESULT_PREVIEW) {
        popUpTo(PgRemoverRoutes.ROUTE_PG_PROCESSING) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Transitions from Screen 3 (Processing) directly into Screen 4 (Full Editor Studio),
 * popping Processing so Back returns cleanly to Image Selection without re-processing.
 */
fun NavHostController.navigatePgProcessingToEditor() {
    navigate(PgRemoverRoutes.ROUTE_PG_EDITOR) {
        popUpTo(PgRemoverRoutes.ROUTE_PG_PROCESSING) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Transitions into Screen 4 (Full Editor Studio), replacing the Result Preview entry.
 */
fun NavHostController.navigateToPgEditor() {
    navigate(PgRemoverRoutes.ROUTE_PG_EDITOR) {
        popUpTo(PgRemoverRoutes.ROUTE_PG_SELECTION) { inclusive = false }
        launchSingleTop = true
    }
}

/**
 * Transitions from Screen 4 (Editor) to Screen 5 (Export), keeping Editor on the
 * backstack so pressing Back restores the live editing session intact.
 */
fun NavHostController.navigateToPgExport() {
    navigate(PgRemoverRoutes.ROUTE_PG_EXPORT) {
        launchSingleTop = true
    }
}

/**
 * Returns cleanly to Screen 2 (Image Selection), clearing Processing / Preview / Editor / Export
 * from the backstack when starting a new image or cancelling an operation.
 */
fun NavHostController.returnToPgSelectionClearingFlow() {
    val popped = popBackStack(PgRemoverRoutes.ROUTE_PG_SELECTION, inclusive = false)
    if (!popped) {
        navigate(PgRemoverRoutes.ROUTE_PG_SELECTION) {
            popUpTo(graph.startDestinationId) { inclusive = true }
            launchSingleTop = true
        }
    }
}
