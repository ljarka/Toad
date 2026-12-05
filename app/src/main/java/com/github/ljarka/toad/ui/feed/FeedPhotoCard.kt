package com.github.ljarka.toad.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import com.github.ljarka.toad.BuildConfig
import com.github.ljarka.toad.data.supabase.FeedPhotoDto
import com.github.ljarka.toad.ui.species.EdibilityBadge
import java.time.Instant
import java.time.temporal.ChronoUnit

@Composable
fun FeedPhotoCard(
    photo: FeedPhotoDto,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    photo.profiles?.username?.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Column {
                Text(
                    photo.profiles?.username ?: "Nieznany",
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    relativeTime(photo.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onDelete != null) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete) {
                    Text("Usuń")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(photoPublicUrl(photo.storagePath))
                    .build(),
                contentDescription = photo.caption ?: "Zdjęcie grzyba",
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.Crop,
                loading = { CircularProgressIndicator() },
                error = { Text("🍄", style = MaterialTheme.typography.displayLarge) },
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (photo.species != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!photo.species.namePl.isNullOrBlank()) {
                        Text(photo.species.namePl, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!photo.species.edibility.isNullOrBlank()) {
                        EdibilityBadge(photo.species.edibility)
                    }
                }
            }
            if (!photo.location.isNullOrBlank()) {
                Text(
                    "📍 ${photo.location}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!photo.caption.isNullOrBlank()) {
                Text(
                    photo.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider()
    }
}

private fun photoPublicUrl(storagePath: String): String =
    "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/public/mushroom-photos/" +
        storagePath.split('/').joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8") }

private fun relativeTime(createdAt: String?): String {
    if (createdAt.isNullOrBlank()) return ""
    return try {
        val instant = Instant.parse(createdAt)
        val now = Instant.now()
        val minutes = ChronoUnit.MINUTES.between(instant, now)
        val hours = ChronoUnit.HOURS.between(instant, now)
        val days = ChronoUnit.DAYS.between(instant, now)
        when {
            minutes < 1 -> "przed chwilą"
            hours < 1 -> "$minutes min temu"
            days < 1 -> "$hours godz. temu"
            else -> "$days dni temu"
        }
    } catch (_: Exception) {
        ""
    }
}
