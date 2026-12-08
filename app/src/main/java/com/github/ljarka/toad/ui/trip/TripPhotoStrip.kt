package com.github.ljarka.toad.ui.trip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import com.github.ljarka.toad.data.supabase.MapPhotoDto
import com.github.ljarka.toad.ui.photo.photoPublicUrl

/** Horizontal scrollable strip of trip photos below the route map (T-015), sorted by taken_at. */
@Composable
internal fun TripPhotoStrip(
    photos: List<MapPhotoDto>,
    onPhotoClick: (MapPhotoDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        items(photos, key = { it.id }) { photo ->
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .clickable { onPhotoClick(photo) },
            ) {
                val storagePath = photo.storagePath
                if (storagePath != null) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(photoPublicUrl(storagePath))
                            .build(),
                        contentDescription = photo.caption ?: "Zdjęcie grzyba",
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                        loading = { CircularProgressIndicator() },
                        error = { Text("🍄", style = MaterialTheme.typography.headlineMedium) },
                    )
                } else {
                    Text("🍄", style = MaterialTheme.typography.headlineMedium)
                }
                Text(
                    photo.speciesNamePl ?: "Nieznany",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatPhotoTime(photo.takenAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
