package com.github.ljarka.toad.ui.trip

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import com.github.ljarka.toad.data.supabase.MapPhotoDto
import com.github.ljarka.toad.ui.photo.photoPublicUrl
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Trip photo detail sheet (T-015): photo, species, GPS coordinates, timestamp. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TripPhotoSheet(
    photo: MapPhotoDto,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val storagePath = photo.storagePath
            if (storagePath != null) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(photoPublicUrl(storagePath))
                        .build(),
                    contentDescription = photo.caption ?: "Zdjęcie grzyba",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f),
                    contentScale = ContentScale.Crop,
                    loading = { CircularProgressIndicator() },
                    error = { Text("🍄", style = MaterialTheme.typography.displayLarge) },
                )
            } else {
                Text("🍄", style = MaterialTheme.typography.displayLarge)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                photo.speciesNamePl ?: "Nieznany gatunek",
                style = MaterialTheme.typography.titleMedium,
            )
            if (!photo.caption.isNullOrBlank()) {
                Text(
                    photo.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "📍 ${"%.5f".format(photo.lat)}, ${"%.5f".format(photo.lon)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                formatPhotoTime(photo.takenAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

internal fun formatPhotoTime(takenAt: String?): String =
    takenAt?.let {
        runCatching {
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                .withZone(ZoneId.systemDefault())
                .format(Instant.parse(it))
        }.getOrNull()
    } ?: ""
