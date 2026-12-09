package com.github.ljarka.toad.ui.feed

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.github.ljarka.toad.data.forest.DailyForestCatalog
import com.github.ljarka.toad.data.forest.ForestScene
import com.github.ljarka.toad.data.supabase.FeedPhotoDto
import com.github.ljarka.toad.ui.theme.ForestAtmosphereBackground
import com.github.ljarka.toad.ui.theme.ForestIconCircle
import com.github.ljarka.toad.ui.theme.ToadColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onOpenProfile: () -> Unit,
    onNavigateToSpeciesDetail: (Int) -> Unit,
    onAddPhoto: () -> Unit = {},
    onOpenForestAmbience: (String) -> Unit = {},
    isAuthenticated: Boolean = false,
    currentUserId: String? = null,
    onSignIn: () -> Unit = {},
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    var photoToDelete by remember { mutableStateOf<FeedPhotoDto?>(null) }
    val today = LocalDate.now()
    val dailyScene = remember(today) { DailyForestCatalog.sceneForDate(today) }

    photoToDelete?.let { photo ->
        AlertDialog(
            onDismissRequest = { photoToDelete = null },
            containerColor = ToadColors.ForestCard,
            title = { Text("Usunąć zdjęcie?") },
            text = { Text("Zdjęcie zostanie usunięte z aplikacji i pamięci zdjęć.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        photoToDelete = null
                        viewModel.deletePhoto(photo)
                    },
                ) {
                    Text("Usuń", color = ToadColors.Terracotta)
                }
            },
            dismissButton = {
                TextButton(onClick = { photoToDelete = null }) {
                    Text("Anuluj", color = ToadColors.SageMuted)
                }
            },
        )
    }

    val shouldLoadMore by remember(state.photos.size, state.isRefreshing) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()
            state.photos.isNotEmpty() && !state.isRefreshing && total > 0 && lastVisible != null && lastVisible.index >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    val feedBackdropHaze = rememberHazeState()

    Box(modifier = Modifier.fillMaxSize()) {
        ForestAtmosphereBackground(
            modifier = Modifier.hazeSource(state = feedBackdropHaze),
        )
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 176.dp),
            ) {
                item(key = "hero") {
                    DailyForestHero(
                        scene = dailyScene,
                        isAuthenticated = isAuthenticated,
                        onProfileClick = if (isAuthenticated) onOpenProfile else onSignIn,
                        onOpenAmbience = { onOpenForestAmbience(dailyScene.id) },
                        probabilityContent = { hazeState ->
                            ProbabilityCard(result = state.probabilityResult, hazeState = hazeState)
                        },
                    )
                }
                item(key = "greeting") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 20.dp, bottom = 18.dp),
                    ) {
                        Text(
                            timeOfDayGreeting(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = ToadColors.SoftWhite,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${dailyScene.titlePl} • ${dailyScene.subtitlePl}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ToadColors.SageMuted,
                        )
                    }
                }
                item(key = "season") {
                    SeasonSection(
                        species = state.seasonSpecies,
                        onSpeciesClick = onNavigateToSpeciesDetail,
                    )
                }
                item(key = "community_header") {
                    Text(
                        "Wieści ze ściółki",
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .padding(top = 26.dp, bottom = 6.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = ToadColors.SoftWhite,
                    )
                }
                if (state.photos.isEmpty() && !state.isRefreshing) {
                    item(key = "empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "W lesie jest jeszcze cicho.\nPodziel się pierwszym znaleziskiem.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = ToadColors.SageMuted,
                            )
                        }
                    }
                } else {
                    items(state.photos, key = { "${it.id}_${it.createdAt}" }) { photo ->
                        FeedPhotoCard(
                            photo = photo,
                            hazeState = feedBackdropHaze,
                            onDelete = if (isAuthenticated && photo.userId == currentUserId) {
                                { photoToDelete = photo }
                            } else {
                                null
                            },
                        )
                    }
                }
                if (state.isLoading) {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = ToadColors.MossGlow,
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddPhoto,
            shape = CircleShape,
            containerColor = ToadColors.SoftWhite,
            contentColor = ToadColors.ForestDeep,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 96.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = "Dodaj zdjęcie")
        }
    }
}

@Composable
private fun DailyForestHero(
    scene: ForestScene,
    isAuthenticated: Boolean,
    onProfileClick: () -> Unit,
    onOpenAmbience: () -> Unit,
    probabilityContent: @Composable (HazeState) -> Unit,
) {
    val hazeState = rememberHazeState()

    Box(modifier = Modifier.fillMaxWidth()) {
        // Atmospheric daily forest photo fading seamlessly into ForestCanvas (Haze blur source)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .hazeSource(state = hazeState)
                .clickable(onClick = onOpenAmbience),
        ) {
            Image(
                painter = painterResource(scene.imageRes),
                contentDescription = scene.titlePl,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Top subtle scrim for status bar and wordmark legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ToadColors.ForestDeep.copy(alpha = 0.65f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            // Bottom seamless dissolve into deep forest canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                ToadColors.ForestCanvas.copy(alpha = 0.72f),
                                ToadColors.ForestCanvas,
                            ),
                        ),
                    ),
            )
        }

        // Top overlay bar: left profile, center "Toad" wordmark, right full-screen forest video/sound button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ForestIconCircle(onClick = onProfileClick, hazeState = hazeState) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = if (isAuthenticated) "Profil" else "Zaloguj się",
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = "Toad",
                style = MaterialTheme.typography.headlineLarge,
                color = ToadColors.SoftWhite,
            )
            ForestIconCircle(onClick = onOpenAmbience, hazeState = hazeState) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Film i dźwięki lasu",
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Translucent frosted-glass probability card nestled into the bottom fade of the hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 246.dp),
        ) {
            probabilityContent(hazeState)
        }
    }
}

private fun timeOfDayGreeting(now: LocalTime = LocalTime.now()): String = when (now.hour) {
    in 5..11 -> "Cichego poranka"
    in 12..17 -> "Spokojnego popołudnia"
    in 18..21 -> "Dobrego wieczoru"
    else -> "Spokojnej nocy"
}
