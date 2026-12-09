package com.github.ljarka.toad.ui.species

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.github.ljarka.toad.ui.theme.ForestGlassCard
import com.github.ljarka.toad.ui.theme.ForestIconCircle
import com.github.ljarka.toad.ui.theme.ToadColors
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun SpeciesDetailScreen(
    speciesId: Int,
    viewModel: SpeciesViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    LaunchedEffect(speciesId) {
        viewModel.loadSpeciesDetail(speciesId)
    }

    val entity by viewModel.detailSpecies.collectAsState()
    val lookalikes by viewModel.lookalikes.collectAsState()

    val current = entity
    if (current == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ToadColors.ForestCanvas),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ToadColors.MossGlow, strokeWidth = 2.dp)
        }
        return
    }

    val hazeState = rememberHazeState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ToadColors.ForestCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                ) {
                    Image(
                        painter = painterResource(speciesImageRes(current.id)),
                        contentDescription = current.namePl,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(ToadColors.ForestDeep.copy(alpha = 0.6f), Color.Transparent),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, ToadColors.ForestCanvas),
                                ),
                            ),
                    )
                }
            }

            if (current.edibility == "deadly" || current.edibility == "toxic") {
                val isDeadly = current.edibility == "deadly"
                val accent = if (isDeadly) ToadColors.SoftError else ToadColors.WarmBark
                item {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = accent)
                            Text(
                                text = if (isDeadly) {
                                    "UWAGA: Grzyb śmiertelnie trujący!"
                                } else {
                                    "Uwaga: Grzyb toksyczny!"
                                },
                                color = ToadColors.SoftWhite,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        current.namePl,
                        style = MaterialTheme.typography.headlineLarge,
                        color = ToadColors.SoftWhite,
                    )
                    Text(
                        current.nameLatin,
                        style = MaterialTheme.typography.titleMedium,
                        fontStyle = FontStyle.Italic,
                        color = ToadColors.SageMuted,
                    )
                    if (current.nameCommon.isNotBlank()) {
                        Text(
                            current.nameCommon,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ToadColors.SageMuted,
                        )
                    }
                    EdibilityBadge(current.edibility)

                    Spacer(Modifier.height(4.dp))
                    Text("Sezon", style = MaterialTheme.typography.labelLarge, color = ToadColors.SoftWhite)
                    SeasonBar(current.seasonStart, current.seasonEnd)

                    Spacer(Modifier.height(4.dp))
                    Text("Siedlisko", style = MaterialTheme.typography.labelLarge, color = ToadColors.SoftWhite)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        current.habitat.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { h ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ToadColors.ForestCard,
                                border = BorderStroke(1.dp, ToadColors.ForestGlassBorder),
                            ) {
                                Text(
                                    habitatLabel(h),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ToadColors.SoftWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Opis", style = MaterialTheme.typography.labelLarge, color = ToadColors.SoftWhite)
                    Text(
                        current.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ToadColors.SoftWhite.copy(alpha = 0.9f),
                    )
                }
            }

            if (lookalikes.isNotEmpty()) {
                item {
                    Text(
                        "Podobne gatunki",
                        style = MaterialTheme.typography.titleMedium,
                        color = ToadColors.SoftWhite,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
                items(lookalikes, key = { "lookalike_${it.id}" }) { lookalike ->
                    ForestGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(speciesImageRes(lookalike.id)),
                                contentDescription = lookalike.namePl,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    lookalike.namePl,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ToadColors.SoftWhite,
                                )
                                Text(
                                    lookalike.nameLatin,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = ToadColors.SageMuted,
                                )
                            }
                            EdibilityBadge(lookalike.edibility)
                        }
                    }
                }
            }
        }

        // Floating back circle over the top-left of the hero photograph
        ForestIconCircle(
            onClick = onBack,
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 20.dp, top = 12.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Wróć",
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
