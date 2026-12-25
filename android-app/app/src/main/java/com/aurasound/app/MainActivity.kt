package com.aurasound.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurasound.app.data.Track
import com.aurasound.app.player.PlayerViewModel
import com.aurasound.app.ui.components.AddToPlaylistSheet
import com.aurasound.app.ui.components.FrostedMiniPlayer
import com.aurasound.app.ui.components.NowPlayingScreen
import com.aurasound.app.ui.screens.HomeScreen
import com.aurasound.app.ui.screens.LibraryScreen
import com.aurasound.app.ui.screens.SearchScreen
import com.aurasound.app.ui.theme.AuraColors
import com.aurasound.app.ui.theme.AuraSoundTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        handleIntent(intent)

        setContent {
            AuraSoundTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                AuraSoundRoot(viewModel = viewModel, state = state)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
            viewModel.handleSharedLink(shared)
        }
    }
}

@Composable
private fun AuraSoundRoot(
    viewModel: PlayerViewModel,
    state: com.aurasound.app.player.PlayerUiState
) {
    var currentTab by remember { mutableIntStateOf(0) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusBanner) {
        state.statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(AuraColors.DeepObsidian)) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = AuraColors.ElevatedGlass,
                        contentColor = AuraColors.TextPrimary
                    )
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .navigationBarsPadding()
                ) {
                    state.currentTrack?.let { track ->
                        val dur = state.durationMs.coerceAtLeast(1L)
                        FrostedMiniPlayer(
                            track = track,
                            isPlaying = state.isPlaying,
                            isLoading = state.isResolvingStream || state.isBuffering,
                            progressFraction = state.positionMs.toFloat() / dur.toFloat(),
                            onOpenNowPlaying = { showNowPlaying = true },
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::playNext
                        )
                    }

                    NavigationBar(
                        containerColor = Color(0xEB0A2026),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(22.dp))
                    ) {
                        val items = listOf(
                            Triple(0, "Home", Icons.Rounded.Home),
                            Triple(1, "Explore", Icons.Rounded.Explore),
                            Triple(2, "Library", Icons.Rounded.LibraryMusic)
                        )
                        items.forEach { (idx, label, icon) ->
                            val selected = currentTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AuraColors.OnMint,
                                    selectedTextColor = AuraColors.ChampagneMint,
                                    indicatorColor = AuraColors.ChampagneMint,
                                    unselectedIconColor = AuraColors.TextSecondary,
                                    unselectedTextColor = AuraColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            when (currentTab) {
                0 -> HomeScreen(
                    state = state,
                    onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToQueue = viewModel::addToQueue,
                    onRequestAddToPlaylist = { trackForPlaylist = it },
                    onQuickSearch = { q ->
                        if (q.isNotBlank()) {
                            viewModel.updateSearchQuery(q)
                            viewModel.performSearch(q)
                        }
                        currentTab = 1
                    },
                    onRefresh = viewModel::refreshHomeFeed,
                    contentPadding = padding
                )
                1 -> SearchScreen(
                    state = state,
                    onQueryChange = viewModel::updateSearchQuery,
                    onSearch = { viewModel.performSearch() },
                    onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToQueue = viewModel::addToQueue,
                    onRequestAddToPlaylist = { trackForPlaylist = it },
                    contentPadding = padding
                )
                else -> LibraryScreen(
                    state = state,
                    onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToQueue = viewModel::addToQueue,
                    onRequestAddToPlaylist = { trackForPlaylist = it },
                    onCreatePlaylist = viewModel::createPlaylist,
                    onDeletePlaylist = viewModel::deletePlaylist,
                    contentPadding = padding
                )
            }
        }

        AnimatedVisibility(
            visible = showNowPlaying && state.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            NowPlayingScreen(
                state = state,
                onDismiss = { showNowPlaying = false },
                onTogglePlayPause = viewModel::togglePlayPause,
                onNext = viewModel::playNext,
                onPrevious = viewModel::playPrevious,
                onSeek = viewModel::seekTo,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleFavorite = viewModel::toggleFavorite,
                onSelectQueueTrack = { t -> viewModel.playTrack(t, state.queue) },
                onSelectEqPreset = viewModel::selectEqPreset,
                onSetSleepTimer = viewModel::setSleepTimer,
                onAddToPlaylist = viewModel::addToPlaylist
            )
        }

        trackForPlaylist?.let { track ->
            AddToPlaylistSheet(
                playlists = state.playlists,
                onDismiss = { trackForPlaylist = null },
                onSelectPlaylist = { plId ->
                    viewModel.addToPlaylist(plId, track)
                    trackForPlaylist = null
                }
            )
        }
    }
}
