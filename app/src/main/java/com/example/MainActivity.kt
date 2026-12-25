package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.di.AppContainer
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.RadifGuideScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.LapisNight
import com.example.ui.theme.NavayarTheme
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.viewmodel.NavayarViewModel

private const val ROUTE_STUDIO = "studio"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_RADIF = "radif"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NavayarTheme {
                val vm: NavayarViewModel = viewModel(
                    factory = NavayarViewModel.factory(
                        repository = appContainer.repository,
                        audioPlayer = appContainer.audioPlayer,
                        wavExportManager = appContainer.wavExportManager
                    )
                )
                NavayarRootScreen(vm = vm, appContainer = appContainer)
            }
        }
    }
}

@Composable
private fun NavayarRootScreen(
    vm: NavayarViewModel,
    appContainer: AppContainer
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val playback by vm.playbackState.collectAsStateWithLifecycle()
    val filteredPieces by vm.filteredPieces.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_STUDIO

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeSnackbar()
        }
    }

    LaunchedEffect(uiState.pendingShareFile) {
        val shareData = uiState.pendingShareFile
        if (shareData != null) {
            val intent = appContainer.wavExportManager.buildShareIntent(shareData.first, shareData.second)
            context.startActivity(intent)
            vm.consumeShareEvent()
        }
    }

    val destinations = remember {
        listOf(
            NavDestination(
                route = ROUTE_STUDIO,
                labelRes = R.string.nav_studio,
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                testTag = "nav_tab_studio"
            ),
            NavDestination(
                route = ROUTE_LIBRARY,
                labelRes = R.string.nav_library,
                selectedIcon = Icons.Filled.LibraryMusic,
                unselectedIcon = Icons.Outlined.LibraryMusic,
                testTag = "nav_tab_library"
            ),
            NavDestination(
                route = ROUTE_RADIF,
                labelRes = R.string.nav_radif,
                selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
                unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
                testTag = "nav_tab_radif"
            )
        )
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = LapisNight,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = IndigoSurface,
                        contentColor = ParchmentText
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = LapisNight,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = TurquoisePrimary,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                ),
                                modifier = Modifier.testTag(dest.testTag)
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
                    NavigationRail(
                        containerColor = IndigoSurface,
                        contentColor = ParchmentText
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = LapisNight,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = TurquoisePrimary,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_STUDIO,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_STUDIO) {
                        StudioScreen(
                            uiState = uiState,
                            playback = playback,
                            onSelectDastgah = vm::selectDastgah,
                            onSelectMood = vm::selectMood,
                            onSelectRhythm = vm::selectRhythm,
                            onSelectLeadInstrument = vm::selectLeadInstrument,
                            onSelectDroneInstrument = vm::selectDroneInstrument,
                            onToggleTombak = vm::setTombakEnabled,
                            onChangeBpm = vm::setBpm,
                            onCustomTitleChange = vm::setCustomTitle,
                            onPoetryTextChange = vm::setPoetryText,
                            onCompose = vm::composeWithOfflineAi,
                            onTogglePlayPause = vm::togglePlayPauseCurrent,
                            onSeek = vm::seekTo,
                            onSwitchActiveInstrument = vm::switchActiveInstrument,
                            onSaveActive = vm::saveActivePiece,
                            onExportWav = {
                                uiState.activePiece?.let { vm.exportAndShareWav(it) }
                            }
                        )
                    }

                    composable(ROUTE_LIBRARY) {
                        LibraryScreen(
                            pieces = filteredPieces,
                            searchQuery = uiState.searchQuery,
                            filterDastgah = uiState.filterDastgah,
                            playback = playback,
                            onSearchChange = vm::setSearchQuery,
                            onFilterDastgahChange = vm::setFilterDastgah,
                            onPlayPiece = vm::playSavedPiece,
                            onToggleFavorite = vm::toggleFavorite,
                            onUpdateTitleAndText = vm::updateSavedPieceText,
                            onExportWav = vm::exportAndShareWav,
                            onDeletePiece = vm::deletePiece,
                            onGoToStudio = { navigateTo(ROUTE_STUDIO) }
                        )
                    }

                    composable(ROUTE_RADIF) {
                        RadifGuideScreen(
                            selectedInstrument = uiState.radifPreviewInstrument,
                            onSelectInstrument = vm::setRadifPreviewInstrument,
                            onPreviewScale = vm::previewDastgahScale
                        )
                    }
                }
            }
        }
    }
}
