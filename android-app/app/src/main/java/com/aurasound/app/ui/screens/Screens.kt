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
import java.util.Calendar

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
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..18 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    val moodsIndonesia = remember {
        listOf(
            "Pop Indonesia" to "lagu pop indonesia terbaru 2026",
            "Indie Lokal" to "musik indie indonesia terbaik",
            "Akustik Santai" to "akustik santai indonesia official audio",
            "Galau Malam" to "lagu galau indonesia terpopuler",
            "Nostalgia 2000an" to "lagu indonesia 2000an terbaik"
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientSatinBackdrop()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            )
        ) {
            // Greeting Header (Screen 1)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Indonesia Audio Lounge",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AuraColors.TextSecondary
                        )
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AuraColors.CardSurface)
                            .border(0.8.dp, AuraColors.GlassBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = AuraColors.ChampagneMint,
                            modifier = Modifier.size(20.dp)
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
                        .clip(RoundedCornerShape(50))
                        .background(AuraColors.CardSurface)
                        .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(50))
                        .clickable { onQuickSearch("") }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, null, tint = AuraColors.TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Cari lagu, artis, atau mood...", color = AuraColors.TextSecondary, fontSize = 13.sp)
                }
            }

            // Loading / Error state
            if (state.isLoadingHome && state.homeFeed.featured.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AuraColors.ChampagneMint, strokeWidth = 2.5.dp)
                    }
                }
            } else if (state.homeError != null && state.homeFeed.featured.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(AuraColors.CardSurface)
                            .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(18.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Tidak dapat memuat playlist Indonesia", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(state.homeError, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = AuraColors.ChampagneMint)
                        ) {
                            Text("Coba Lagi", color = AuraColors.OnMint)
                        }
                    }
                }
            }

            // Curated For You (Indonesia)
            if (state.homeFeed.featured.isNotEmpty()) {
                item {
                    SectionHeader("Curated For You • ID", "Lihat Semua") {
                        onQuickSearch("lagu pop indonesia terbaru 2026")
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.homeFeed.featured, key = { it.id }) { track ->
                            CuratedSquareCard(
                                track = track,
                                isCurrent = state.currentTrack?.id == track.id,
                                onClick = { onPlayTrack(track, state.homeFeed.featured) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Quick Moods (Indonesia)
            item {
                SectionHeader("Quick Moods", null) {}
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(moodsIndonesia) { (label, query) ->
                        QuickMoodPill(label = label) { onQuickSearch(query) }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Recently Played or Indonesian Chill/Trending
            val recentOrChill = if (state.history.isNotEmpty()) state.history.take(6) else state.homeFeed.chill.take(8)
            val recentTitle = if (state.history.isNotEmpty()) "Recently Played" else "Santai & Akustik Indonesia"
            if (recentOrChill.isNotEmpty()) {
                item { SectionHeader(recentTitle, null) {} }
                items(recentOrChill, key = { "rec_${it.id}" }) { track ->
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                        CleanTrackRow(
                            track = track,
                            isCurrent = state.currentTrack?.id == track.id,
                            isPlaying = state.isPlaying,
                            isFavorite = state.favorites.any { it.id == track.id },
                            onPlay = { onPlayTrack(track, recentOrChill) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onAddToPlaylist = { onRequestAddToPlaylist(track) }
                        )
                    }
                }
            }

            if (state.homeFeed.trending.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader("Trending Indonesia", null) {}
                }
                items(state.homeFeed.trending.take(6), key = { "id_trend_${it.id}" }) { track ->
                    Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                        CleanTrackRow(
                            track = track,
                            isCurrent = state.currentTrack?.id == track.id,
                            isPlaying = state.isPlaying,
                            isFavorite = state.favorites.any { it.id == track.id },
                            onPlay = { onPlayTrack(track, state.homeFeed.trending) },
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
        AmbientSatinBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding() + 14.dp,
                    bottom = contentPadding.calculateBottomPadding()
                )
        ) {
            Text(
                text = "Explore",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Cari lagu, artis, atau link YouTube...", color = AuraColors.TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = AuraColors.ChampagneMint) },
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
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AuraColors.ChampagneMint,
                    unfocusedBorderColor = AuraColors.GlassBorder,
                    focusedContainerColor = AuraColors.CardSurface,
                    unfocusedContainerColor = AuraColors.CardSurface,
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
                        CircularProgressIndicator(color = AuraColors.ChampagneMint, strokeWidth = 2.5.dp)
                    }
                }
                state.searchError != null -> {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(state.searchError, color = AuraColors.WarmCoral)
                    }
                }
                state.searchResults.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = Color(0x44D6ECE9), modifier = Modifier.size(52.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Temukan lagu favoritmu untuk diputar di latar belakang", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                else -> {
                    LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        items(state.searchResults, key = { it.id }) { track ->
                            CleanTrackRow(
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
    var selectedTab by remember { mutableIntStateOf(1) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }

    val activePl = selectedPlaylist?.let { pl -> state.playlists.find { it.id == pl.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientSatinBackdrop()

        if (activePl != null) {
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
                    Text("Your Library", style = MaterialTheme.typography.headlineMedium)
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AuraColors.CardSurface)
                            .border(0.8.dp, AuraColors.GlassBorder, CircleShape)
                    ) {
                        Icon(Icons.Rounded.Add, "New Playlist", tint = AuraColors.ChampagneMint, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Clean underline tabs (matches Screen 3 of mockup)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    listOf("Favorites", "Playlists", "History").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Column(
                            modifier = Modifier.clickable { selectedTab = idx },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 14.sp,
                                color = if (active) AuraColors.TextPrimary else AuraColors.TextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(48.dp)
                                    .height(2.dp)
                                    .background(if (active) AuraColors.ChampagneMint else Color.Transparent)
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color(0x18FFFFFF), thickness = 0.7.dp)

                Spacer(modifier = Modifier.height(10.dp))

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
                            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)) {
                                items(state.playlists, key = { it.id }) { pl ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(AuraColors.CardSurface)
                                            .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(16.dp))
                                            .clickable { selectedPlaylist = pl }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val cover = pl.tracks.firstOrNull()?.thumbnailUrl
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.linearGradient(listOf(AuraColors.AquaAccent, AuraColors.WarmCoral))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!cover.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = cover,
                                                    contentDescription = pl.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = Color.White)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text("${pl.tracks.size} lagu • AuraSound", style = MaterialTheme.typography.bodyMedium)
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
            containerColor = AuraColors.SatinTeal,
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
                    Text("Buat", color = AuraColors.ChampagneMint)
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
                    .height(240.dp)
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
                            .background(Brush.linearGradient(listOf(AuraColors.AquaAccent, AuraColors.DeepObsidian)))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x44071B20), Color(0x88071B20), AuraColors.DeepObsidian)
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color(0x77071B20))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text(playlist.name, style = MaterialTheme.typography.headlineMedium)
                    Text("${playlist.tracks.size} lagu • Koleksi Pribadi", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Button(
                onClick = { playlist.tracks.firstOrNull()?.let { onPlayTrack(it, playlist.tracks) } },
                enabled = playlist.tracks.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = AuraColors.ChampagneMint),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = AuraColors.OnMint)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play All", color = AuraColors.OnMint, fontWeight = FontWeight.Bold)
            }
        }

        itemsIndexed(playlist.tracks, key = { _, t -> t.id }) { idx, track ->
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                CleanTrackRow(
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
        LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                CleanTrackRow(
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
private fun SectionHeader(title: String, actionLabel: String?, onAction: () -> Unit) {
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
