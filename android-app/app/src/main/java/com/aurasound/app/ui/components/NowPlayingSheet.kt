package com.aurasound.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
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
    val progressFraction = draggingPos ?: (state.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    // Consume all touch events on the overlay root so taps NEVER pass through to screens underneath!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuraColors.DeepObsidian)
            .pointerInput(Unit) {}
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        // Subtle dual-tone studio glow behind artwork
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x524FB8B3), Color(0x004FB8B3)),
                    center = Offset(size.width * 0.24f, size.height * 0.30f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.24f, size.height * 0.30f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x48E0805C), Color(0x00E0805C)),
                    center = Offset(size.width * 0.82f, size.height * 0.34f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.82f, size.height * 0.34f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(AuraColors.CardSurface)
                        .border(0.8.dp, AuraColors.GlassBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = AuraColors.TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuraColors.TextSecondary
                    )
                    if (state.streamCodec.isNotBlank()) {
                        Text(
                            text = buildString {
                                append(state.streamCodec)
                                if (state.streamBitrateKbps > 0) append(" • ${state.streamBitrateKbps} kbps")
                            },
                            fontSize = 10.sp,
                            color = AuraColors.TextMuted
                        )
                    }
                }

                IconButton(
                    onClick = { showPlaylistSheet = true },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(AuraColors.CardSurface)
                        .border(0.8.dp, AuraColors.GlassBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Save to Playlist",
                        tint = AuraColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // Large Centered Album Artwork (no accidental tap action)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .shadow(28.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x88000000))
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(26.dp))
                    .background(AuraColors.SatinTeal)
            ) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.weight(0.45f))

            // Clean Left-Aligned Title & Artist + Favorite Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 21.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 14.sp,
                        color = AuraColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                IconButton(onClick = { onToggleFavorite(track) }) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) AuraColors.WarmCoral else AuraColors.TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Unified Interactive Waveform Scrubber
            InteractiveWaveformScrubber(
                isPlaying = state.isPlaying,
                progress = progressFraction,
                onSeekStart = { draggingPos = it },
                onSeekChange = { draggingPos = it },
                onSeekEnd = { frac ->
                    draggingPos = null
                    onSeek((frac * durationMs).toLong())
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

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

            Spacer(modifier = Modifier.height(20.dp))

            // Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (state.shuffleEnabled) AuraColors.AquaAccent else AuraColors.TextSecondary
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
                        .shadow(16.dp, CircleShape, ambientColor = AuraColors.ChampagneMint)
                        .clip(CircleShape)
                        .background(AuraColors.ChampagneMint)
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
                        tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) AuraColors.AquaAccent else AuraColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3 Bottom Action Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerActionPill(
                    icon = Icons.Rounded.Equalizer,
                    label = "Equalizer",
                    active = false,
                    onClick = { showEqSheet = true },
                    modifier = Modifier.weight(1f)
                )
                PlayerActionPill(
                    icon = Icons.Rounded.Bedtime,
                    label = state.sleepTimerRemainingSec?.let { "${it / 60}m" } ?: "Sleep Timer",
                    active = state.sleepTimerRemainingSec != null,
                    onClick = { showTimerSheet = true },
                    modifier = Modifier.weight(1f)
                )
                PlayerActionPill(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    label = "Queue",
                    active = false,
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }, containerColor = AuraColors.SatinTeal) {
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
                            .background(if (active) AuraColors.ElevatedGlass else Color.Transparent)
                            .clickable {
                                onSelectQueueTrack(item)
                                showQueueSheet = false
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = if (active) AuraColors.ChampagneMint else AuraColors.TextMuted,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (active) AuraColors.ChampagneMint else AuraColors.TextPrimary,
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
        ModalBottomSheet(onDismissRequest = { showTimerSheet = false }, containerColor = AuraColors.SatinTeal) {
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
        ModalBottomSheet(onDismissRequest = { showEqSheet = false }, containerColor = AuraColors.SatinTeal) {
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
                            .background(if (selected) AuraColors.ElevatedGlass else Color.Transparent)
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
                            color = if (selected) AuraColors.ChampagneMint else AuraColors.TextPrimary,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (selected) Icon(Icons.Rounded.Check, null, tint = AuraColors.ChampagneMint)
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

@Composable
private fun PlayerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(AuraColors.CardSurface)
            .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) AuraColors.WarmCoral else AuraColors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) AuraColors.WarmCoral else AuraColors.TextPrimary,
            maxLines = 1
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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = AuraColors.SatinTeal) {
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
