package com.example.turnipcrossing.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.turnipcrossing.R
import com.example.turnipcrossing.TurnipApplication
import com.example.turnipcrossing.ui.guide.GuideManageScreen
import com.example.turnipcrossing.ui.guide.GuideScreen
import com.example.turnipcrossing.ui.home.HomeScreen
import com.example.turnipcrossing.ui.notes.NoteEditScreen
import com.example.turnipcrossing.ui.notes.NoteListScreen
import com.example.turnipcrossing.ui.records.RecordDetailScreen
import com.example.turnipcrossing.ui.records.RecordEditScreen
import com.example.turnipcrossing.ui.records.RecordListScreen
import com.example.turnipcrossing.ui.settings.SettingsScreen
import com.example.turnipcrossing.ui.user.UserEditScreen
import com.example.turnipcrossing.ui.visits.VisitDetailScreen
import com.example.turnipcrossing.ui.visits.VisitEditScreen
import com.example.turnipcrossing.ui.visits.VisitListScreen

object Routes {
    const val HOME = "home"
    const val RECORDS = "records"
    const val RECORD_EDIT = "records/edit/{id}"
    const val RECORD_DETAIL = "records/detail/{id}"
    const val VISITS = "visits"
    const val VISIT_EDIT = "visits/edit/{id}"
    const val VISIT_DETAIL = "visits/detail/{id}"
    const val GUIDE = "guide"
    const val GUIDE_MANAGE = "guide/manage"
    const val SETTINGS = "settings"
    const val NOTES = "notes"
    const val NOTE_EDIT = "notes/edit/{id}"
    const val USER_EDIT = "user/edit/{id}"

    fun recordEdit(id: Long) = "records/edit/$id"
    fun recordDetail(id: Long) = "records/detail/$id"
    fun visitEdit(id: Long) = "visits/edit/$id"
    fun visitDetail(id: Long) = "visits/detail/$id"
    fun userEdit(id: Long) = "user/edit/$id"
    fun noteEdit(id: Long) = "notes/edit/$id"
}

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val context = LocalContext.current
    val settings by (context.applicationContext as TurnipApplication).container.settings.flow.collectAsState()
    val topLevel = listOfNotNull(
        Routes.HOME,
        Routes.RECORDS,
        Routes.VISITS.takeIf { settings.showVisits },
        Routes.GUIDE.takeIf { settings.showGuide },
        Routes.SETTINGS,
    )

    LaunchedEffect(settings.showVisits, settings.showGuide, route) {
        if (!settings.showVisits && route?.startsWith("visits") == true) {
            nav.popBackStack(Routes.HOME, inclusive = false)
        }
        if (!settings.showGuide && (route == Routes.GUIDE || route == Routes.GUIDE_MANAGE)) {
            nav.popBackStack(Routes.HOME, inclusive = false)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        ),
        bottomBar = {
            if (route in topLevel) {
                NavigationBar(
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                ) {
                    topLevel.forEach { destination ->
                        NavigationBarItem(
                            selected = route == destination,
                            onClick = {
                                nav.navigate(destination) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(iconFor(destination), contentDescription = labelFor(destination))
                            },
                            label = { Text(labelFor(destination)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .fillMaxSize(),
            enterTransition = { fadeIn(tween(120)) },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(120)) },
            popExitTransition = { fadeOut(tween(120)) },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onRegister = { nav.navigate(Routes.userEdit(0)) },
                    onEditUser = { nav.navigate(Routes.userEdit(it)) },
                    onOpenRecord = { nav.navigate(Routes.recordDetail(it)) },
                    onOpenRecords = { nav.navigate(Routes.RECORDS) },
                    onOpenNotes = { nav.navigate(Routes.NOTES) },
                )
            }
            composable(Routes.RECORDS) {
                RecordListScreen(
                    onAdd = { nav.navigate(Routes.recordEdit(0)) },
                    onOpen = { nav.navigate(Routes.recordDetail(it)) },
                    onNeedUser = { nav.navigate(Routes.userEdit(0)) },
                )
            }
            composable(
                Routes.RECORD_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { back ->
                RecordDetailScreen(
                    recordId = back.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate(Routes.recordEdit(it)) },
                )
            }
            composable(
                Routes.RECORD_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { back ->
                RecordEditScreen(
                    recordId = back.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(Routes.VISITS) {
                VisitListScreen(
                    onAdd = { nav.navigate(Routes.visitEdit(0)) },
                    onOpen = { nav.navigate(Routes.visitDetail(it)) },
                    onNeedUser = { nav.navigate(Routes.userEdit(0)) },
                )
            }
            composable(
                Routes.VISIT_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { back ->
                VisitDetailScreen(
                    visitId = back.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate(Routes.visitEdit(it)) },
                )
            }
            composable(
                Routes.VISIT_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { back ->
                VisitEditScreen(
                    visitId = back.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(Routes.GUIDE) {
                GuideScreen(onManage = { nav.navigate(Routes.GUIDE_MANAGE) })
            }
            composable(Routes.GUIDE_MANAGE) {
                GuideManageScreen(onBack = { nav.popBackStack() })
            }
            composable(Routes.NOTES) {
                NoteListScreen(
                    onAdd = { nav.navigate(Routes.noteEdit(0)) },
                    onOpen = { nav.navigate(Routes.noteEdit(it)) },
                    onNeedUser = { nav.navigate(Routes.userEdit(0)) },
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                Routes.NOTE_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { back ->
                NoteEditScreen(
                    noteId = back.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onManageGuide = { nav.navigate(Routes.GUIDE_MANAGE) },
                    onDataReset = { nav.popBackStack(Routes.HOME, inclusive = false) },
                )
            }
            composable(
                Routes.USER_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { back ->
                UserEditScreen(
                    userId = back.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun labelFor(route: String): String = when (route) {
    Routes.HOME -> stringResource(R.string.nav_home)
    Routes.RECORDS -> stringResource(R.string.nav_records)
    Routes.VISITS -> stringResource(R.string.nav_visits)
    Routes.GUIDE -> stringResource(R.string.nav_guide)
    else -> stringResource(R.string.settings)
}

private fun iconFor(route: String) = when (route) {
    Routes.HOME -> Icons.Filled.Home
    Routes.RECORDS -> Icons.AutoMirrored.Filled.ShowChart
    Routes.VISITS -> Icons.Filled.Place
    Routes.GUIDE -> Icons.AutoMirrored.Filled.MenuBook
    else -> Icons.Filled.Settings
}
