package com.github.ljarka.toad.ui.ambience

import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.github.ljarka.toad.R
import com.github.ljarka.toad.data.forest.DailyForestCatalog
import com.github.ljarka.toad.data.forest.ForestSound
import com.github.ljarka.toad.ui.theme.ForestIconCircle
import com.github.ljarka.toad.ui.theme.ForestPillButton
import com.github.ljarka.toad.ui.theme.ToadColors
import com.github.ljarka.toad.ui.theme.forestGlassBlur
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Full-screen Calm-inspired forest sanctuary: plays a looping forest video (when hosted in
 * Supabase Storage) with a gentle breathing still-photo fallback, paired with offline ambient
 * nature sounds (forest wind, rain, stream, waterfall).
 */
@OptIn(UnstableApi::class)
@Composable
fun ForestAmbienceScreen(
    initialSceneId: String? = null,
    onClose: () -> Unit,
    onStartTrip: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedScene by remember(initialSceneId) {
        mutableStateOf(DailyForestCatalog.sceneById(initialSceneId))
    }
    var selectedSound by remember(initialSceneId) {
        mutableStateOf(DailyForestCatalog.sceneById(initialSceneId).defaultSound)
    }
    val hazeState = rememberHazeState()
    var soundEnabled by remember { mutableStateOf(true) }
    var useVideo by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    // One-time initial flag so the first frame fades in over the matching photo with zero black flash,
    // and never resets on scene switch (keepContentOnPlayerReset holds the previous video frame).
    var hasRenderedFirstFrame by remember { mutableStateOf(false) }
    val videoAlpha by animateFloatAsState(
        targetValue = if (hasRenderedFirstFrame) 1f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "video-alpha",
    )

    // Dedicated offline ambient audio player (looping Ogg/Opus from res/raw)
    val audioPlayer = remember {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 1.0f
            }
    }

    // Looping vertical forest video player (muted — audio comes from audioPlayer)
    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            addListener(
                object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        hasRenderedFirstFrame = true
                    }
                },
            )
        }
    }

    LaunchedEffect(selectedSound, soundEnabled) {
        val rawUri = Uri.parse("android.resource://${context.packageName}/${selectedSound.audioRes}")
        audioPlayer.setMediaItem(MediaItem.fromUri(rawUri))
        audioPlayer.prepare()
        audioPlayer.playWhenReady = soundEnabled
    }

    LaunchedEffect(selectedScene, useVideo) {
        if (useVideo) {
            val videoUri = Uri.parse("android.resource://${context.packageName}/${selectedScene.videoRes}")
            videoPlayer.setMediaItem(MediaItem.fromUri(videoUri))
            videoPlayer.prepare()
            videoPlayer.playWhenReady = true
        } else {
            videoPlayer.pause()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    audioPlayer.pause()
                    videoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (soundEnabled) audioPlayer.play()
                    if (useVideo) videoPlayer.play()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioPlayer.release()
            videoPlayer.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ToadColors.ForestDeep)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                showControls = !showControls
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
        ) {
            if (useVideo) {
                // Matching still photo underneath ONLY until the very first video frame renders
                if (!hasRenderedFirstFrame) {
                    Image(
                        painter = painterResource(selectedScene.imageRes),
                        contentDescription = selectedScene.titlePl,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // TextureView-backed PlayerView avoids SurfaceView black punch-hole & jump on transition
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.view_forest_player, null, false) as PlayerView).apply {
                            player = videoPlayer
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = videoAlpha },
                )
            } else {
                // Calm high-resolution still forest photo with smooth crossfade between scenes
                Crossfade(
                    targetState = selectedScene.imageRes,
                    label = "forest-photo-crossfade",
                    modifier = Modifier.fillMaxSize(),
                ) { imageRes ->
                    Image(
                        painter = painterResource(imageRes),
                        contentDescription = selectedScene.titlePl,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Gentle top & bottom gradients for legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(ToadColors.ForestDeep.copy(alpha = 0.68f), Color.Transparent),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ToadColors.ForestDeep.copy(alpha = 0.88f)),
                    ),
                ),
        )

        // Top bar: Close button + Scene title
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ForestIconCircle(onClick = onClose, hazeState = hazeState) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Zamknij",
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = selectedScene.titlePl,
                        style = MaterialTheme.typography.titleLarge,
                        color = ToadColors.SoftWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedScene.subtitlePl,
                        style = MaterialTheme.typography.bodySmall,
                        color = ToadColors.SoftWhite.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val modeShape = RoundedCornerShape(20.dp)
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(modeShape)
                        .forestGlassBlur(hazeState = hazeState, shape = modeShape, blurRadius = 18.dp)
                        .clickable { useVideo = !useVideo }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (useVideo) "Film" else "Zdjęcie",
                        style = MaterialTheme.typography.labelMedium,
                        color = ToadColors.SoftWhite,
                    )
                }
            }
        }

        // Bottom sanctuary controls: Sound pills + Scene picker + Primary CTA
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Mute/unmute speaker button + Sound & scene pills (Las / Deszcz / Strumień / Wodospad)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ForestIconCircle(
                        onClick = { soundEnabled = !soundEnabled },
                        size = 40.dp,
                        containerColor = if (soundEnabled) ToadColors.ForestGlass else ToadColors.ForestGlassStrong,
                        hazeState = hazeState,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (soundEnabled) R.drawable.ic_volume_on else R.drawable.ic_volume_off,
                            ),
                            contentDescription = if (soundEnabled) "Wycisz dźwięk" else "Włącz dźwięk",
                            tint = if (soundEnabled) ToadColors.SoftWhite else ToadColors.SageMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(ForestSound.entries) { sound ->
                            val active = selectedSound == sound
                            SoundPill(
                                label = sound.labelPl,
                                selected = active,
                                hazeState = hazeState,
                                onClick = {
                                    selectedSound = sound
                                    if (selectedScene.defaultSound != sound) {
                                        DailyForestCatalog.scenes
                                            .firstOrNull { it.defaultSound == sound }
                                            ?.let { selectedScene = it }
                                    }
                                },
                            )
                        }
                    }
                }

                if (onStartTrip != null) {
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                    ) {
                        ForestPillButton(
                            onClick = onStartTrip,
                            primary = true,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Rozpocznij spacer w lesie",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundPill(
    label: String,
    selected: Boolean,
    hazeState: HazeState,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(ToadColors.SoftWhite, shape)
                } else {
                    Modifier.forestGlassBlur(hazeState = hazeState, shape = shape, blurRadius = 18.dp)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ToadColors.ForestDeep else ToadColors.SoftWhite,
        )
    }
}
