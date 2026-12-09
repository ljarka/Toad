package com.github.ljarka.toad.ui.species

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.github.ljarka.toad.data.species.SpeciesEntity
import com.github.ljarka.toad.ui.theme.ForestAtmosphereBackground
import com.github.ljarka.toad.ui.theme.ToadColors
import com.github.ljarka.toad.ui.theme.forestGlassBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.util.Calendar

private enum class AtlasQuickFilter(val label: String) {
    ALL("Wszystkie"),
    EDIBLE("Jadalne"),
    IN_SEASON("W sezonie"),
    CONIFER("Iglaste"),
    DECIDUOUS("Liściaste"),
    TOXIC("Trujące"),
}

@Composable
fun SpeciesListScreen(
    viewModel: SpeciesViewModel = hiltViewModel(),
    onNavigateToDetail: (Int) -> Unit,
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val seasonFilter by viewModel.seasonFilter.collectAsState()
    val edibilityFilter by viewModel.edibilityFilter.collectAsState()
    val habitatFilter by viewModel.habitatFilter.collectAsState()
    val species by viewModel.species.collectAsState()

    val currentMonth = Calendar.getInstance().get(Calendar.MONTH) + 1
    val activeFilter = when {
        edibilityFilter == setOf("edible") -> AtlasQuickFilter.EDIBLE
        edibilityFilter == setOf("toxic", "deadly") -> AtlasQuickFilter.TOXIC
        seasonFilter != null -> AtlasQuickFilter.IN_SEASON
        habitatFilter == "conifer" -> AtlasQuickFilter.CONIFER
        habitatFilter == "deciduous" -> AtlasQuickFilter.DECIDUOUS
        else -> AtlasQuickFilter.ALL
    }

    fun selectQuickFilter(filter: AtlasQuickFilter) {
        viewModel.onSeasonFilterChange(null)
        viewModel.onEdibilityFilterChange(emptySet())
        viewModel.onHabitatFilterChange(null)
        when (filter) {
            AtlasQuickFilter.ALL -> Unit
            AtlasQuickFilter.EDIBLE -> viewModel.onEdibilityFilterChange(setOf("edible"))
            AtlasQuickFilter.IN_SEASON -> viewModel.onSeasonFilterChange(currentMonth)
            AtlasQuickFilter.CONIFER -> viewModel.onHabitatFilterChange("conifer")
            AtlasQuickFilter.DECIDUOUS -> viewModel.onHabitatFilterChange("deciduous")
            AtlasQuickFilter.TOXIC -> viewModel.onEdibilityFilterChange(setOf("toxic", "deadly"))
        }
    }

    val atlasBackdropHaze = rememberHazeState()

    Box(modifier = Modifier.fillMaxSize()) {
        ForestAtmosphereBackground(
            modifier = Modifier.hazeSource(state = atlasBackdropHaze),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 14.dp),
        ) {
            Text(
                text = "Atlas Lasu",
                style = MaterialTheme.typography.displaySmall,
                color = ToadColors.SoftWhite,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Spokojny przewodnik po grzybach i siedliskach.",
                style = MaterialTheme.typography.bodyMedium,
                color = ToadColors.SageMuted,
            )
        }

        // Subtle borderless frosted search pill with Haze blur
        val searchShape = RoundedCornerShape(24.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .forestGlassBlur(hazeState = atlasBackdropHaze, shape = searchShape, blurRadius = 20.dp),
            shape = searchShape,
            color = Color.Transparent,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = ToadColors.SageMuted,
                    modifier = Modifier.size(18.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Szukaj gatunku…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ToadColors.SageMuted,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ToadColors.SoftWhite),
                        cursorBrush = SolidColor(ToadColors.MossGlow),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Wyczyść",
                        tint = ToadColors.SageMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { viewModel.onSearchChange("") },
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Calm-style horizontal pill filter strip (white active pill, quiet text inactive)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(AtlasQuickFilter.entries) { filter ->
                val selected = activeFilter == filter
                Surface(
                    onClick = { selectQuickFilter(filter) },
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) ToadColors.SoftWhite else Color.Transparent,
                    contentColor = if (selected) ToadColors.ForestDeep else ToadColors.SageMuted,
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(species, key = { it.id }) { entity ->
                SpeciesCard(entity = entity, onClick = { onNavigateToDetail(entity.id) })
            }
        }
        }
    }
}

@Composable
internal fun SpeciesCard(entity: SpeciesEntity, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(speciesImageRes(entity.id)),
            contentDescription = entity.namePl,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp)),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            entity.namePl,
            style = MaterialTheme.typography.titleSmall,
            color = ToadColors.SoftWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(edibilityColor(entity.edibility), CircleShape),
            )
            Text(
                "${edibilityLabel(entity.edibility)} • ${seasonSpanLabel(entity.seasonStart, entity.seasonEnd)}",
                style = MaterialTheme.typography.bodySmall,
                color = ToadColors.SageMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun edibilityLabel(edibility: String): String = when (edibility) {
    "edible" -> "Jadalny"
    "inedible" -> "Niejadalny"
    "toxic" -> "Trujący"
    "deadly" -> "Śmiertelny"
    else -> edibility
}

internal fun edibilityColor(edibility: String): Color = when (edibility) {
    "edible" -> ToadColors.MossGlow
    "inedible" -> ToadColors.SageMuted
    "toxic" -> ToadColors.WarmBark
    "deadly" -> ToadColors.SoftError
    else -> ToadColors.SageMuted
}

@Composable
internal fun EdibilityBadge(edibility: String) {
    val label = edibilityLabel(edibility)
    val color = edibilityColor(edibility)
    Surface(
        color = color.copy(alpha = 0.20f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

internal fun habitatLabel(key: String): String = when (key) {
    "mixed" -> "Las mieszany"
    "conifer" -> "Las iglasty"
    "deciduous" -> "Las liściasty"
    "meadow" -> "Łąka"
    else -> key
}

private fun seasonSpanLabel(start: Int, end: Int): String {
    val roman = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
    val s = roman.getOrElse(start - 1) { "?" }
    val e = roman.getOrElse(end - 1) { "?" }
    return "$s–$e"
}

@Composable
internal fun SeasonBar(seasonStart: Int, seasonEnd: Int) {
    val monthAbbr = listOf("S", "L", "M", "K", "M", "C", "L", "S", "W", "P", "L", "G")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        monthAbbr.forEachIndexed { index, abbr ->
            val month = index + 1
            val isActive = if (seasonStart <= seasonEnd) {
                month in seasonStart..seasonEnd
            } else {
                month >= seasonStart || month <= seasonEnd
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .height(10.dp)
                        .fillMaxWidth()
                        .background(
                            if (isActive) ToadColors.MossGlow
                            else ToadColors.SoftWhite.copy(alpha = 0.12f),
                            RoundedCornerShape(3.dp),
                        ),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    abbr,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) ToadColors.SoftWhite else ToadColors.SageMuted,
                )
            }
        }
    }
}
