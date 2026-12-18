package com.pocketwatch.app.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pocketwatch.app.core.designsystem.components.icon
import com.pocketwatch.app.domain.model.MediaCategory
import com.pocketwatch.app.feature.add.ExternalSearchScreen
import com.pocketwatch.app.feature.add.LogMediaScreen
import com.pocketwatch.app.feature.collections.CollectionDetailScreen
import com.pocketwatch.app.feature.details.MediaDetailScreen
import com.pocketwatch.app.feature.home.HomeScreen
import com.pocketwatch.app.feature.insights.InsightsScreen
import com.pocketwatch.app.feature.library.LibraryScreen
import com.pocketwatch.app.feature.profile.ProfileScreen
import com.pocketwatch.app.feature.profile.SettingsScreen
import com.pocketwatch.app.feature.search.GlobalSearchScreen

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val INSIGHTS = "insights"
    const val PROFILE = "profile"
    const val GLOBAL_SEARCH = "global_search"
    const val SETTINGS = "settings"
    const val EXTERNAL_SEARCH = "external_search/{category}"
    const val LOG_MEDIA = "log_media/{category}?externalId={externalId}&manual={manual}"
    const val MEDIA_DETAIL = "media_detail/{mediaId}"
    const val COLLECTION_DETAIL = "collection_detail/{collectionId}"

    fun externalSearch(category: MediaCategory) = "external_search/${category.name}"
    fun logMedia(category: MediaCategory, externalId: String?, manual: Boolean = false): String {
        val encodedId = Uri.encode(externalId.orEmpty())
        return "log_media/${category.name}?externalId=$encodedId&manual=$manual"
    }
    fun mediaDetail(mediaId: Long) = "media_detail/$mediaId"
    fun collectionDetail(collectionId: Long) = "collection_detail/$collectionId"
}

private enum class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(Routes.HOME, "Home", Icons.Outlined.Home),
    LIBRARY(Routes.LIBRARY, "Library", Icons.Outlined.VideoLibrary),
    INSIGHTS(Routes.INSIGHTS, "Insights", Icons.Outlined.Insights),
    PROFILE(Routes.PROFILE, "Profile", Icons.Outlined.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketwatchAppScaffold() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute in setOf(
        Routes.HOME,
        Routes.LIBRARY,
        Routes.INSIGHTS,
        Routes.PROFILE
    )

    var showCategorySheet by remember { mutableStateOf(false) }

    if (showCategorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCategorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            CategorySelectorSheetContent(
                onSelectCategory = { category ->
                    showCategorySheet = false
                    navController.navigate(Routes.externalSearch(category))
                }
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                PocketwatchBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAddClick = { showCategorySheet = true }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        PocketwatchNavHost(
            navController = navController,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        )
    }
}

@Composable
private fun PocketwatchBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                destination = BottomNavDestination.HOME,
                selected = currentRoute == Routes.HOME,
                onClick = { onNavigate(Routes.HOME) }
            )
            BottomNavItem(
                destination = BottomNavDestination.LIBRARY,
                selected = currentRoute == Routes.LIBRARY,
                onClick = { onNavigate(Routes.LIBRARY) }
            )

            // Visually distinguishable central Add button
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onAddClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add media",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            BottomNavItem(
                destination = BottomNavDestination.INSIGHTS,
                selected = currentRoute == Routes.INSIGHTS,
                onClick = { onNavigate(Routes.INSIGHTS) }
            )
            BottomNavItem(
                destination = BottomNavDestination.PROFILE,
                selected = currentRoute == Routes.PROFILE,
                onClick = { onNavigate(Routes.PROFILE) }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    destination: BottomNavDestination,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = destination.label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = destination.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}

@Composable
private fun CategorySelectorSheetContent(
    onSelectCategory: (MediaCategory) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Log to Pocketwatch",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Choose a media category to search or log manually.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        MediaCategory.entries.forEach { category ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onSelectCategory(category) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = category.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = category.singularName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PocketwatchNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
        enterTransition = {
            fadeIn(animationSpec = tween(180)) +
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(180)) { it / 16 }
        },
        exitTransition = { fadeOut(animationSpec = tween(140)) },
        popEnterTransition = { fadeIn(animationSpec = tween(160)) },
        popExitTransition = {
            fadeOut(animationSpec = tween(140)) +
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(140)) { it / 16 }
        }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenSearch = { navController.navigate(Routes.GLOBAL_SEARCH) },
                onOpenProfile = {
                    navController.navigate(Routes.PROFILE) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onOpenMediaDetail = { id -> navController.navigate(Routes.mediaDetail(id)) },
                onOpenCollectionDetail = { id -> navController.navigate(Routes.collectionDetail(id)) },
                onQuickLogCategory = { cat -> navController.navigate(Routes.externalSearch(cat)) },
                onOpenLibrary = {
                    navController.navigate(Routes.LIBRARY) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        composable(Routes.LIBRARY) {
            LibraryScreen(
                onOpenMediaDetail = { id -> navController.navigate(Routes.mediaDetail(id)) },
                onAddCategory = { cat -> navController.navigate(Routes.externalSearch(cat)) }
            )
        }

        composable(Routes.INSIGHTS) {
            InsightsScreen(
                onOpenMediaDetail = { id -> navController.navigate(Routes.mediaDetail(id)) }
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenMediaDetail = { id -> navController.navigate(Routes.mediaDetail(id)) },
                onOpenCollectionDetail = { id -> navController.navigate(Routes.collectionDetail(id)) }
            )
        }

        composable(Routes.GLOBAL_SEARCH) {
            GlobalSearchScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenMediaDetail = { id -> navController.navigate(Routes.mediaDetail(id)) },
                onOpenCollectionDetail = { id -> navController.navigate(Routes.collectionDetail(id)) },
                onSelectExternalResult = { result ->
                    navController.navigate(Routes.logMedia(result.category, result.externalId, manual = false))
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.EXTERNAL_SEARCH,
            arguments = listOf(navArgument("category") { type = NavType.StringType })
        ) { backStack ->
            val catName = backStack.arguments?.getString("category") ?: MediaCategory.MOVIE.name
            val category = MediaCategory.valueOf(catName)
            ExternalSearchScreen(
                category = category,
                onNavigateBack = { navController.popBackStack() },
                onSelectResult = { result ->
                    navController.navigate(Routes.logMedia(category, result.externalId, manual = false))
                },
                onCreateManualEntry = {
                    navController.navigate(Routes.logMedia(category, null, manual = true))
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(
            route = Routes.LOG_MEDIA,
            arguments = listOf(
                navArgument("category") { type = NavType.StringType },
                navArgument("externalId") { type = NavType.StringType; defaultValue = "" },
                navArgument("manual") { type = NavType.BoolType; defaultValue = false }
            )
        ) { backStack ->
            val catName = backStack.arguments?.getString("category") ?: MediaCategory.MOVIE.name
            val category = MediaCategory.valueOf(catName)
            val externalId = backStack.arguments?.getString("externalId")?.takeIf { it.isNotBlank() }
            val isManual = backStack.arguments?.getBoolean("manual") ?: false

            LogMediaScreen(
                category = category,
                externalId = externalId,
                isManual = isManual,
                onNavigateBack = { navController.popBackStack() },
                onSaved = { mediaId ->
                    navController.navigate(Routes.mediaDetail(mediaId)) {
                        popUpTo(Routes.HOME) { inclusive = false }
                    }
                }
            )
        }

        composable(
            route = Routes.MEDIA_DETAIL,
            arguments = listOf(navArgument("mediaId") { type = NavType.LongType })
        ) {
            MediaDetailScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenCollection = { colId -> navController.navigate(Routes.collectionDetail(colId)) }
            )
        }

        composable(
            route = Routes.COLLECTION_DETAIL,
            arguments = listOf(navArgument("collectionId") { type = NavType.LongType })
        ) {
            CollectionDetailScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenMediaDetail = { id -> navController.navigate(Routes.mediaDetail(id)) }
            )
        }
    }
}
