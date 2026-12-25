package com.aurasound.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aurasound.app.data.Track
import com.aurasound.app.ui.theme.AuraColors
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AmbientSatinBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = AuraColors.DeepObsidian)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x304FB8B3), Color(0x004FB8B3)),
                center = Offset(size.width * 0.15f, size.height * 0.08f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.15f, size.height * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x28E0805C), Color(0x00E0805C)),
                center = Offset(size.width * 0.92f, size.height * 0.14f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.92f, size.height * 0.14f)
        )
    }
}

/**
 * Unified interactive waveform scrubber (replaces separate slider + visualizer).
 * Supports both tap-to-seek and horizontal drag-to-scrub smoothly.
 */
@Composable
fun InteractiveWaveformScrubber(
    isPlaying: Boolean,
    progress: Float,
    onSeekStart: (Float) -> Unit,
    onSeekChange: (Float) -> Unit,
    onSeekEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val barCount = 44
    var widthPx by remember { mutableFloatStateOf(1f) }
    val clampedProgress = progress.coerceIn(0f, 1f)

    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                    onSeekStart(frac)
                    onSeekEnd(frac)
                }
            }
            .pointerInput(Unit) {
                var currentFrac = 0f
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        currentFrac = (offset.x / widthPx).coerceIn(0f, 1f)
                        onSeekStart(currentFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentFrac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onSeekChange(currentFrac)
                    },
                    onDragEnd = { onSeekEnd(currentFrac) },
                    onDragCancel = { onSeekEnd(currentFrac) }
                )
            }
    ) {
        val totalW = size.width
        val step = totalW / barCount
        val barW = step * 0.52f
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val frac = i.toFloat() / (barCount - 1).toFloat()
            val envelope = sin(frac * PI).toFloat().coerceAtLeast(0.22f)
            val dynamic = if (isPlaying) {
                0.55f + 0.45f * sin(phase + i * 0.45f)
            } else {
                0.45f + 0.25f * sin(i * 0.7f)
            }
            val barH = (size.height * 0.78f * envelope * dynamic).coerceAtLeast(5f)
            val active = frac <= clampedProgress
            val color = if (active) {
                lerp(AuraColors.ChampagneMint, AuraColors.WarmCoral, frac)
            } else {
                Color(0x36FFFFFF)
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(i * step + (step - barW) / 2f, midY - barH / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }

        // Playhead glow dot
        val headX = (totalW * clampedProgress).coerceIn(6f, totalW - 6f)
        drawCircle(
            color = Color(0x44FFFFFF),
            radius = 11.dp.toPx(),
            center = Offset(headX, midY)
        )
        drawCircle(
            color = Color.White,
            radius = 5.5.dp.toPx(),
            center = Offset(headX, midY)
        )
    }
}

@Composable
fun AnimatedEqualizerBars(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eq")
    val h1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(
            if (isPlaying) h1 else 0.35f,
            if (isPlaying) h2 else 0.6f,
            if (isPlaying) h3 else 0.4f
        ).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.8.dp)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AuraColors.ChampagneMint)
            )
        }
    }
}

@Composable
fun CuratedSquareCard(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(136.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(AuraColors.CardSurface)
            .border(
                width = if (isCurrent) 1.5.dp else 0.8.dp,
                color = if (isCurrent) AuraColors.ChampagneMint else AuraColors.GlassBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = track.thumbnailUrl,
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x11071B20), Color(0x66071B20), Color(0xE8071B20))
                    )
                )
        )
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA071B20)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedEqualizerBars(isPlaying = true)
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = track.title,
                color = AuraColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun QuickMoodPill(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AuraColors.CardSurface)
            .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = AuraColors.TextPrimary
        )
    }
}

@Composable
fun CleanTrackRow(
    track: Track,
    indexNumber: Int? = null,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isCurrent) AuraColors.ElevatedGlass else Color.Transparent)
            .then(
                if (isCurrent) Modifier.border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(16.dp))
                else Modifier
            )
            .clickable(onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (indexNumber != null) {
            Text(
                text = "$indexNumber",
                color = if (isCurrent) AuraColors.ChampagneMint else AuraColors.TextMuted,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.width(24.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AuraColors.CardSurface)
        ) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99071B20)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqualizerBars(isPlaying = isPlaying)
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) AuraColors.ChampagneMint else AuraColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = track.durationText,
            fontSize = 11.sp,
            color = AuraColors.TextMuted,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = AuraColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = AuraColors.SatinTeal
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isFavorite) "Hapus dari Favorit" else "Tambah ke Favorit",
                            color = AuraColors.TextPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            null,
                            tint = AuraColors.WarmCoral
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Putar Berikutnya", color = AuraColors.TextPrimary) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = AuraColors.AquaAccent)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Simpan ke Playlist", color = AuraColors.TextPrimary) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = AuraColors.ChampagneMint)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToPlaylist()
                    }
                )
            }
        }
    }
}

@Composable
fun FrostedMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    isLoading: Boolean,
    progressFraction: Float,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(AuraColors.ElevatedGlass)
            .border(0.8.dp, AuraColors.GlassBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenNowPlaying)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AuraColors.SatinTeal)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isLoading) "Menyiapkan audio..." else track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isLoading) AuraColors.AquaAccent else AuraColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .size(20.dp),
                    color = AuraColors.ChampagneMint,
                    strokeWidth = 2.dp
                )
            } else {
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = AuraColors.ChampagneMint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = AuraColors.TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        LinearProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
            color = AuraColors.ChampagneMint,
            trackColor = Color(0x1FFFFFFF)
        )
    }
}

fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}
