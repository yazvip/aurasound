package com.aurasound.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aurasound.app.data.Playlist
import com.aurasound.app.data.Track
import com.aurasound.app.player.PlayerUiState
import com.aurasound.app.ui.components.*
import com.aurasound.app.ui.theme.AuraColors

@Composable
fun HomeScreen(
    state: PlayerUiState,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRequestAddToPlaylist: (Track) -> Unit,
    onQuickSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    contentPadding: PaddingValues
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientTealSunsetBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp
            )
        ) {
            // Greeting Header (matches Screen 1)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your sound,\nyour world",
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(AuraColors.AquaGlow, AuraColors.SunsetCoral))
                            )
                            .border(1.5.dp, Color(0x55FFFFFF), CircleShape)
                            .clickable(onClick = onRefresh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = "Refresh",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Frosted Search Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x66163840))
                        .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(14.dp))
                        .clickable { onQuickSearch("") }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, null, tint = AuraColors.TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Search songs, artists, moods...", color = AuraColors.TextSecondary, fontSize = 13.sp)
                }
            }

            // Recommended Playlists — vibrant gradient tiles
            item {
                SectionRowHeader("Recommended playlists", "See All") { onQuickSearch("top music hits 2026") }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        PlaylistGradientTile("Music\nHits", Icons.Rounded.MusicNote, listOf(Color(0xFFE06C75), Color(0xFFB54354))) {
                            onQuickSearch("top music hits 2026 official audio")
                        }
                    }
                    item {
                        PlaylistGradientTile("Chill\nBeats", Icons.Rounded.GraphicEq, listOf(Color(0xFF289C98), Color(0xFF125A5F))) {
                            onQuickSearch("lofi chill beats ambient")
                        }
                    }
                    item {
                        PlaylistGradientTile("Acoustic\nLounge", Icons.Rounded.Audiotrack, listOf(Color(0xFF7B57C7), Color(0xFF47307A))) {
                            onQuickSearch("acoustic cover chill music")
                        }
                    }
                    item {
                        PlaylistGradientTile("Late\nRadio", Icons.Rounded.Radio, listOf(Color(0xFFDE7A48), Color(0xFF9B4323))) {
                            onQuickSearch("night drive synthwave playlist")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Audio Category Pills
            item {
                SectionRowHeader("Audio category", "See All") { onQuickSearch("lagu indonesia terbaru") }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        CategoryPillCard("Music", Icons.Rounded.MusicNote, listOf(Color(0xFF1F7A7D), Color(0xFF154E56))) {
                            onQuickSearch("lagu pop indonesia terbaru")
                        }
                    }
                    item {
                        CategoryPillCard("Podcasts", Icons.Rounded.Podcasts, listOf(Color(0xFF6B4EA8), Color(0xFF402B6D))) {
                            onQuickSearch("podcast indonesia santai")
                        }
                    }
                    item {
                        CategoryPillCard("Radio", Icons.Rounded.Radio, listOf(Color(0xFFC8643C), Color(0xFF8C3C22))) {
                            onQuickSearch("jazz lounge radio")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Mood-based audio discovery (circular glowing badges)
            item {
                SectionRowHeader("Mood-based discovery", "See All") { onQuickSearch("mood music playlist") }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MoodCircleItem("Trending\nTracks", Icons.Rounded.Equalizer, Color(0xFF282032), Color(0xFFED6D65)) {
                            onQuickSearch("trending viral music 2026")
                        }
                    }
                    item {
                        MoodCircleItem("Deep\nFocus", Icons.Rounded.Bolt, Color(0xFF1A2D34), Color(0xFFF09D4D)) {
                            onQuickSearch("deep focus instrumental study")
                        }
                    }
                    item {
                        MoodCircleItem("New\nReleases", Icons.Rounded.AutoAwesome, Color(0xFFE06D53), Color.White) {
                            onQuickSearch("new music release official audio")
                        }
                    }
                    item {
                        MoodCircleItem("Jazz\nNight", Icons.Rounded.Nightlight, Color(0xFF183A42), AuraColors.BrightAqua) {
                            onQuickSearch("late night jazz piano")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Loading / error
            if (state.isLoadingHome && state.homeFeed.featured.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AuraColors.BrightAqua, strokeWidth = 2.5.dp)
                    }
                }
            } else if (state.homeError != null && state.homeFeed.featured.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(AuraColors.GlassSurface)
                            .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(18.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Tidak dapat memuat feed", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(state.homeError, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = AuraColors.IcyMint)
                        ) {
                            Text("Coba Lagi", color = AuraColors.OnMint)
                        }
                    }
                }
            }

            // Featured Recommendations horizontal row
            if (state.homeFeed.featured.isNotEmpty()) {
                item {
                    SectionRowHeader("Artist & Track Picks", "See All") { onQuickSearch("official audio hits") }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.homeFeed.featured, key = { it.id }) { track ->
                            RecommendationCard(
                                track = track,
                                isCurrent = state.currentTrack?.id == track.id,
                                onClick = { onPlayTrack(track, state.homeFeed.featured) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Chill & Trending track rows
            if (state.homeFeed.chill.isNotEmpty()) {
                item { SectionRowHeader("Recently Curated", null) {} }
                items(state.homeFeed.chill.take(6), key = { "chill_${it.id}" }) { track ->
                    Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                        AuraTrackRow(
                            track = track,
                            isCurrent = state.currentTrack?.id == track.id,
                            isPlaying = state.isPlaying,
                            isFavorite = state.favorites.any { it.id == track.id },
                            onPlay = { onPlayTrack(track, state.homeFeed.chill) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onRequestAddToPlaylist(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    state: PlayerUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRequestAddToPlaylist: (Track) -> Unit,
    contentPadding: PaddingValues
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientTealSunsetBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding() + 14.dp,
                    bottom = contentPadding.calculateBottomPadding()
                )
        ) {
            Text(
                text = "Discover",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Cari lagu, artis, atau link YouTube...", color = AuraColors.TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = AuraColors.BrightAqua) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, null, tint = AuraColors.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AuraColors.BrightAqua,
                    unfocusedBorderColor = AuraColors.GlassBorder,
                    focusedContainerColor = AuraColors.GlassSurface,
                    unfocusedContainerColor = Color(0x6614343C),
                    focusedTextColor = AuraColors.TextPrimary,
                    unfocusedTextColor = AuraColors.TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.isSearching -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AuraColors.BrightAqua, strokeWidth = 2.5.dp)
                    }
                }
                state.searchError != null -> {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(state.searchError, color = AuraColors.SunsetCoral)
                    }
                }
                state.searchResults.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = Color(0x446CD4CF), modifier = Modifier.size(56.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Cari audio favoritmu dengan cepat & ringan", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                else -> {
                    LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        items(state.searchResults, key = { it.id }) { track ->
                            AuraTrackRow(
                                track = track,
                                isCurrent = state.currentTrack?.id == track.id,
                                isPlaying = state.isPlaying,
                                isFavorite = state.favorites.any { it.id == track.id },
                                onPlay = { onPlayTrack(track, state.searchResults) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { onRequestAddToPlaylist(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    state: PlayerUiState,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRequestAddToPlaylist: (Track) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    contentPadding: PaddingValues
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }

    val activePl = selectedPlaylist?.let { pl -> state.playlists.find { it.id == pl.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientTealSunsetBackdrop()

        if (activePl != null) {
            // Artist / Playlist Detail Experience (matches Screen 3 in photo!)
            PlaylistDetailView(
                playlist = activePl,
                state = state,
                contentPadding = contentPadding,
                onBack = { selectedPlaylist = null },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onAddToQueue = onAddToQueue,
                onRequestAddToPlaylist = onRequestAddToPlaylist
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = contentPadding.calculateTopPadding() + 14.dp,
                        bottom = contentPadding.calculateBottomPadding()
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Library", style = MaterialTheme.typography.headlineMedium)
                    if (selectedTab == 1) {
                        IconButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AuraColors.IcyMint)
                        ) {
                            Icon(Icons.Rounded.Add, "New Playlist", tint = AuraColors.OnMint)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("Favorit", "Playlist", "Riwayat").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) AuraColors.IcyMint else AuraColors.GlassSurface)
                                .border(0.8.dp, if (active) AuraColors.IcyMint else AuraColors.GlassBorder, RoundedCornerShape(50))
                                .clickable { selectedTab = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = if (active) AuraColors.OnMint else AuraColors.TextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> AuraTrackListOrEmpty(
                        tracks = state.favorites,
                        emptyText = "Belum ada lagu favorit",
                        state = state,
                        onPlayTrack = onPlayTrack,
                        onToggleFavorite = onToggleFavorite,
                        onAddToQueue = onAddToQueue,
                        onRequestAddToPlaylist = onRequestAddToPlaylist
                    )
                    1 -> {
                        if (state.playlists.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Ketuk + untuk membuat playlist", style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
                                items(state.playlists, key = { it.id }) { pl ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(AuraColors.GlassSurface)
                                            .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(16.dp))
                                            .clickable { selectedPlaylist = pl }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.linearGradient(listOf(AuraColors.AquaGlow, AuraColors.SunsetCoral))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = Color.White)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${pl.tracks.size} lagu", style = MaterialTheme.typography.bodyMedium)
                                        }
                                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, null, tint = AuraColors.TextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> AuraTrackListOrEmpty(
                        tracks = state.history,
                        emptyText = "Belum ada riwayat putar",
                        state = state,
                        onPlayTrack = onPlayTrack,
                        onToggleFavorite = onToggleFavorite,
                        onAddToQueue = onAddToQueue,
                        onRequestAddToPlaylist = onRequestAddToPlaylist
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = AuraColors.MidTeal,
            title = { Text("Playlist Baru", color = AuraColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nama playlist") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreatePlaylist(name)
                    showCreateDialog = false
                }) {
                    Text("Buat", color = AuraColors.BrightAqua)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Batal", color = AuraColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: Playlist,
    state: PlayerUiState,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRequestAddToPlaylist: (Track) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 20.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                val heroThumb = playlist.tracks.firstOrNull()?.thumbnailUrl
                if (!heroThumb.isNullOrBlank()) {
                    AsyncImage(
                        model = heroThumb,
                        contentDescription = playlist.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(AuraColors.AquaGlow, AuraColors.DeepTeal)))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x55061F25), Color(0x88061F25), AuraColors.DeepTeal)
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color(0x77061F25))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text(playlist.name, style = MaterialTheme.typography.headlineMedium)
                    Text("${playlist.tracks.size} tracks • AuraSound Collection", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Button(
                onClick = {
                    playlist.tracks.firstOrNull()?.let { onPlayTrack(it, playlist.tracks) }
                },
                enabled = playlist.tracks.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = AuraColors.IcyMint),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = AuraColors.OnMint)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play All", color = AuraColors.OnMint, fontWeight = FontWeight.Bold)
            }
        }

        itemsIndexed(playlist.tracks, key = { _, t -> t.id }) { idx, track ->
            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                AuraTrackRow(
                    track = track,
                    indexNumber = idx + 1,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = state.favorites.any { it.id == track.id },
                    onPlay = { onPlayTrack(track, playlist.tracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onRequestAddToPlaylist(track) }
                )
            }
        }
    }
}

@Composable
private fun AuraTrackListOrEmpty(
    tracks: List<Track>,
    emptyText: String,
    state: PlayerUiState,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onRequestAddToPlaylist: (Track) -> Unit
) {
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(emptyText, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                AuraTrackRow(
                    track = track,
                    indexNumber = idx + 1,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = state.favorites.any { it.id == track.id },
                    onPlay = { onPlayTrack(track, tracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onRequestAddToPlaylist(track) }
                )
            }
        }
    }
}

@Composable
private fun SectionRowHeader(title: String, actionLabel: String?, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, fontSize = 16.sp)
        if (!actionLabel.isNullOrBlank()) {
            Text(
                text = actionLabel,
                fontSize = 12.sp,
                color = AuraColors.TextSecondary,
                modifier = Modifier.clickable(onClick = onAction)
            )
        }
    }
}
