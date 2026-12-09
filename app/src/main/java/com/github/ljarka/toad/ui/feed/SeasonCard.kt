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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.ljarka.toad.data.species.SpeciesEntity
import com.github.ljarka.toad.ui.species.edibilityColor
import com.github.ljarka.toad.ui.species.edibilityLabel
import com.github.ljarka.toad.ui.species.habitatLabel
import com.github.ljarka.toad.ui.species.speciesImageRes
import com.github.ljarka.toad.ui.theme.ToadColors
import java.util.Calendar

@Composable
fun SeasonSection(
    species: List<SpeciesEntity>,
    onSpeciesClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "W sezonie • ${currentMonthLabel()}",
                style = MaterialTheme.typography.titleMedium,
                color = ToadColors.SoftWhite,
            )
        }
        Spacer(Modifier.height(12.dp))
        if (species.isEmpty()) {
            Text(
                "Las odpoczywa — brak gatunków w tym miesiącu",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = ToadColors.SageMuted,
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(species, key = { it.id }) { entity ->
                    SeasonSpeciesCard(entity = entity, onClick = { onSpeciesClick(entity.id) })
                }
            }
        }
    }
}

@Composable
private fun SeasonSpeciesCard(entity: SpeciesEntity, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(speciesImageRes(entity.id)),
            contentDescription = entity.namePl,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(18.dp)),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            entity.namePl,
            style = MaterialTheme.typography.titleSmall,
            color = ToadColors.SoftWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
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
                "${edibilityLabel(entity.edibility)} • ${habitatLabel(entity.habitat)}",
                style = MaterialTheme.typography.bodySmall,
                color = ToadColors.SageMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun currentMonthLabel(): String {
    val idx = Calendar.getInstance().get(Calendar.MONTH)
    val names = listOf(
        "Styczeń", "Luty", "Marzec", "Kwiecień",
        "Maj", "Czerwiec", "Lipiec", "Sierpień",
        "Wrzesień", "Październik", "Listopad", "Grudzień",
    )
    return names.getOrElse(idx) { "Ten miesiąc" }
}
