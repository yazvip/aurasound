package com.aurasound.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aurasound.app.data.Playlist
import com.aurasound.app.data.Track
import com.aurasound.app.player.PlayerUiState
import com.aurasound.app.ui.theme.AuraColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onSelectQueueTrack: (Track) -> Unit,
    onSelectEqPreset: (Int) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onAddToPlaylist: (String, Track) -> Unit
) {
    val track = state.currentTrack ?: return
    val isFav = state.favorites.any { it.id == track.id }

    var showQueueSheet by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }

    val durationMs = state.durationMs.coerceAtLeast(1L)
    var draggingPos by remember { mutableStateOf<Float?>(null) }
    val sliderValue = draggingPos ?: (state.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize().background(AuraColors.DeepTeal)) {
        // Dual-tone ambient glow (Teal left + Sunset Coral right) — super smooth Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x662FA8A3), Color(0x002FA8A3)),
                    center = Offset(size.width * 0.2f, size.height * 0.30f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.2f, size.height * 0.30f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66DC7A54), Color(0x00DC7A54)),
                    center = Offset(size.width * 0.85f, size.height * 0.34f),
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = Offset(size.width * 0.85f, size.height * 0.34f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = AuraColors.TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Now Playing",
                        style = MaterialTheme.typography.titleMedium,
                        color = AuraColors.TextPrimary
                    )
                    Text(
                        text = buildString {
                            append("Audio Only")
                            if (state.streamCodec.isNotBlank()) append(" • ${state.streamCodec}")
                            if (state.streamBitrateKbps > 0) append(" • ${state.streamBitrateKbps}k")
                        },
                        fontSize = 10.sp,
                        color = AuraColors.TextSecondary
                    )
                }

                IconButton(onClick = { showPlaylistSheet = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Playlist",
                        tint = AuraColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // Square rounded artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1f)
                    .shadow(28.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x66000000))
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(26.dp))
                    .background(AuraColors.MidTeal)
            ) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.weight(0.45f))

            // Title & artist + favorite heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(36.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 14.sp,
                        color = AuraColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onToggleFavorite(track) }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) AuraColors.SunsetCoral else AuraColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Animated Waveform Visualizer (like photo Screen 2)
            AudioWaveformVisualizer(
                isPlaying = state.isPlaying,
                progress = sliderValue,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Seekbar
            Slider(
                value = sliderValue,
                onValueChange = { draggingPos = it },
                onValueChangeFinished = {
                    val targetMs = ((draggingPos ?: sliderValue) * durationMs).toLong()
                    draggingPos = null
                    onSeek(targetMs)
                },
                colors = SliderDefaults.colors(
                    thumbColor = AuraColors.TextPrimary,
                    activeTrackColor = AuraColors.TextPrimary,
                    inactiveTrackColor = Color(0x33FFFFFF)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMillis(draggingPos?.let { (it * durationMs).toLong() } ?: state.positionMs),
                    fontSize = 11.sp,
                    color = AuraColors.TextSecondary
                )
                Text(
                    text = formatMillis(state.durationMs),
                    fontSize = 11.sp,
                    color = AuraColors.TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Transport controls (with Icy Mint Play/Pause pill)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (state.shuffleEnabled) AuraColors.BrightAqua else AuraColors.TextSecondary
                    )
                }

                IconButton(onClick = onPrevious, modifier = Modifier.size(50.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = AuraColors.TextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .shadow(16.dp, CircleShape, ambientColor = AuraColors.AquaGlow)
                        .clip(CircleShape)
                        .background(AuraColors.IcyMint)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isResolvingStream || state.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = AuraColors.OnMint,
                            strokeWidth = 2.6.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = AuraColors.OnMint,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                IconButton(onClick = onNext, modifier = Modifier.size(50.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = AuraColors.TextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = when (state.repeatMode) {
                            Player.REPEAT_MODE_ONE -> Icons.Rounded.RepeatOne
                            else -> Icons.Rounded.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) AuraColors.BrightAqua else AuraColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Bottom pill bar (like photo Screen 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(AuraColors.GlassElevated)
                        .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(50))
                        .clickable { showEqSheet = true }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Equalizer, null, tint = AuraColors.BrightAqua, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Equalizer", fontSize = 13.sp, color = AuraColors.TextPrimary, fontWeight = FontWeight.Medium)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x6614343C))
                        .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(50))
                        .clickable { showTimerSheet = true }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Bedtime,
                        null,
                        tint = if (state.sleepTimerRemainingSec != null) AuraColors.SunsetCoral else AuraColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = state.sleepTimerRemainingSec?.let { "${it / 60}m" } ?: "Timer",
                        fontSize = 13.sp,
                        color = AuraColors.TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }

                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0x6614343C))
                        .border(0.8.dp, AuraColors.GlassBorder, CircleShape)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Queue",
                        tint = AuraColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }, containerColor = AuraColors.MidTeal) {
            Text(
                text = "Audio Queue (${state.queue.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                itemsIndexed(state.queue) { idx, item ->
                    val active = idx == state.currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) AuraColors.GlassElevated else Color.Transparent)
                            .clickable {
                                onSelectQueueTrack(item)
                                showQueueSheet = false
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = if (active) AuraColors.BrightAqua else AuraColors.TextMuted,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (active) AuraColors.BrightAqua else AuraColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(item.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showTimerSheet) {
        ModalBottomSheet(onDismissRequest = { showTimerSheet = false }, containerColor = AuraColors.MidTeal) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Sleep Timer", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                listOf(null to "Matikan Timer", 15 to "15 Menit", 30 to "30 Menit", 45 to "45 Menit", 60 to "60 Menit").forEach { (mins, label) ->
                    ListItem(
                        headlineContent = { Text(label, color = AuraColors.TextPrimary) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSetSleepTimer(mins)
                                showTimerSheet = false
                            }
                    )
                }
            }
        }
    }

    if (showEqSheet) {
        ModalBottomSheet(onDismissRequest = { showEqSheet = false }, containerColor = AuraColors.MidTeal) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Audio Equalizer", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                val presets = state.eqPresets.ifEmpty { listOf("Normal", "Classical", "Dance", "Flat", "Jazz", "Pop", "Rock") }
                presets.forEachIndexed { idx, name ->
                    val selected = idx == state.selectedEqPreset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AuraColors.GlassElevated else Color.Transparent)
                            .clickable {
                                onSelectEqPreset(idx)
                                showEqSheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = name,
                            color = if (selected) AuraColors.BrightAqua else AuraColors.TextPrimary,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (selected) Icon(Icons.Rounded.Check, null, tint = AuraColors.BrightAqua)
                    }
                }
            }
        }
    }

    if (showPlaylistSheet) {
        AddToPlaylistSheet(
            playlists = state.playlists,
            onDismiss = { showPlaylistSheet = false },
            onSelectPlaylist = { plId ->
                onAddToPlaylist(plId, track)
                showPlaylistSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = AuraColors.MidTeal) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Simpan ke Playlist", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            if (playlists.isEmpty()) {
                Text(
                    text = "Belum ada playlist. Buat di tab Library.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            } else {
                playlists.forEach { pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPlaylist(pl.id) }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(pl.name, color = AuraColors.TextPrimary, fontWeight = FontWeight.Medium)
                        Text("${pl.tracks.size} lagu", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
