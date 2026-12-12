package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.viewmodel.AiStudioViewModel
import com.example.ui.viewmodel.StudioHomeViewModel
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object TemplatesRoute

@Serializable
data object AiDirectorRoute

@Serializable
data class EditorRoute(val projectId: String)

private data class TopTabItem(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
fun AsyaNavGraph(
    homeViewModel: StudioHomeViewModel = viewModel(),
    aiStudioViewModel: AiStudioViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val isInEditor = currentDest?.hasRoute<EditorRoute>() == true

    val projects by homeViewModel.projects.collectAsStateWithLifecycle()
    val exportSettings by homeViewModel.exportSettings.collectAsStateWithLifecycle()
    val isOnline by homeViewModel.isOnline.collectAsStateWithLifecycle()
    val isCreating by homeViewModel.isCreating.collectAsStateWithLifecycle()
    val directorUiState by aiStudioViewModel.uiState.collectAsStateWithLifecycle()

    val topTabs = listOf(
        TopTabItem(
            route = HomeRoute,
            labelRes = R.string.nav_studio,
            selectedIcon = Icons.Filled.MovieCreation,
            unselectedIcon = Icons.Outlined.MovieCreation,
            tag = "nav_tab_studio"
        ),
        TopTabItem(
            route = TemplatesRoute,
            labelRes = R.string.nav_templates,
            selectedIcon = Icons.Filled.DashboardCustomize,
            unselectedIcon = Icons.Outlined.DashboardCustomize,
            tag = "nav_tab_templates"
        ),
        TopTabItem(
            route = AiDirectorRoute,
            labelRes = R.string.nav_ai,
            selectedIcon = Icons.Filled.AutoAwesome,
            unselectedIcon = Icons.Outlined.AutoAwesome,
            tag = "nav_tab_ai"
        )
    )

    fun navigateTopTab(route: Any) {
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
            containerColor = StudioBackground,
            contentWindowInsets = if (isInEditor) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            bottomBar = {
                if (!isInEditor && !useRail) {
                    NavigationBar(containerColor = StudioSurface) {
                        topTabs.forEach { tab ->
                            val selected = when (tab.route) {
                                HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                TemplatesRoute -> currentDest?.hasRoute<TemplatesRoute>() == true
                                AiDirectorRoute -> currentDest?.hasRoute<AiDirectorRoute>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = StudioTextSecondary,
                                    unselectedTextColor = StudioTextSecondary
                                ),
                                modifier = Modifier.testTag(tab.tag)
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
                if (!isInEditor && useRail) {
                    NavigationRail(containerColor = StudioSurface) {
                        topTabs.forEach { tab ->
                            val selected = when (tab.route) {
                                HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                TemplatesRoute -> currentDest?.hasRoute<TemplatesRoute>() == true
                                AiDirectorRoute -> currentDest?.hasRoute<AiDirectorRoute>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = StudioTextSecondary,
                                    unselectedTextColor = StudioTextSecondary
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute
                    ) {
                        composable<HomeRoute> {
                            StudioHomeScreen(
                                projects = projects,
                                exportSettings = exportSettings,
                                isOnline = isOnline,
                                isCreating = isCreating,
                                onCreateProject = { title, ratio, uri ->
                                    homeViewModel.createNewProject(title, ratio, uri) { newId ->
                                        navController.navigate(EditorRoute(newId))
                                    }
                                },
                                onOpenProject = { id ->
                                    navController.navigate(EditorRoute(id))
                                },
                                onDeleteProject = { id ->
                                    homeViewModel.deleteProject(id)
                                },
                                onSaveDefaultSettings = { res, fps, hevc ->
                                    homeViewModel.updateDefaultExportSettings(res, fps, hevc)
                                },
                                onGoToTemplates = {
                                    navigateTopTab(TemplatesRoute)
                                }
                            )
                        }

                        composable<TemplatesRoute> {
                            TemplatesScreen(
                                isCreating = isCreating,
                                onUseTemplate = { tpl ->
                                    homeViewModel.createProjectFromTemplate(tpl) { newId ->
                                        navController.navigate(EditorRoute(newId))
                                    }
                                }
                            )
                        }

                        composable<AiDirectorRoute> {
                            AiStudioScreen(
                                isOnline = isOnline,
                                projects = projects,
                                uiState = directorUiState,
                                onAskDirector = { prompt, project ->
                                    aiStudioViewModel.askDirector(prompt, project)
                                }
                            )
                        }

                        composable<EditorRoute> { entry ->
                            val route = entry.toRoute<EditorRoute>()
                            EditorScreen(
                                projectId = route.projectId,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
