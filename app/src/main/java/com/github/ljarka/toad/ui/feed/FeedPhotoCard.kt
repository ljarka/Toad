package com.github.ljarka.toad.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import com.github.ljarka.toad.data.supabase.FeedPhotoDto
import com.github.ljarka.toad.ui.photo.photoPublicUrl
import com.github.ljarka.toad.ui.species.edibilityColor
import com.github.ljarka.toad.ui.species.edibilityLabel
import com.github.ljarka.toad.ui.theme.ForestGlassCard
import com.github.ljarka.toad.ui.theme.ToadColors
import dev.chrisbanes.haze.HazeState
import java.time.Instant
import java.time.temporal.ChronoUnit

@Composable
fun FeedPhotoCard(
    photo: FeedPhotoDto,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onDelete: (() -> Unit)? = null,
) {
    ForestGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        shape = RoundedCornerShape(22.dp),
        containerColor = ToadColors.ForestGlass,
        hazeState = hazeState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(ToadColors.MossContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    photo.profiles?.username?.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    style = MaterialTheme.typography.labelMedium,
                    color = ToadColors.SoftWhite,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    photo.profiles?.username ?: "Leśny wędrowiec",
                    style = MaterialTheme.typography.labelLarge,
                    color = ToadColors.SoftWhite,
                )
                val meta = listOfNotNull(
                    relativeTime(photo.createdAt).takeIf { it.isNotBlank() },
                    formatDisplayLocation(photo.location),
                ).joinToString(" • ")
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = ToadColors.SageMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onDelete != null) {
                TextButton(onClick = onDelete) {
                    Text("Usuń", color = ToadColors.SageMuted)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp))
                .background(ToadColors.ForestCard),
            contentAlignment = Alignment.Center,
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(photoPublicUrl(photo.storagePath))
                    .build(),
                contentDescription = photo.caption ?: "Zdjęcie grzyba",
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.Crop,
                loading = {
                    CircularProgressIndicator(
                        color = ToadColors.MossGlow,
                        strokeWidth = 2.dp,
                    )
                },
                error = {
                    Text(
                        "Brak podglądu",
                        style = MaterialTheme.typography.bodySmall,
                        color = ToadColors.SageMuted,
                    )
                },
            )
        }

        val speciesName = photo.species?.namePl?.takeIf { it.isNotBlank() }
        val edibility = photo.species?.edibility?.takeIf { it.isNotBlank() }
        if (speciesName != null || !photo.caption.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            if (speciesName != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (edibility != null) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(edibilityColor(edibility), CircleShape),
                        )
                    }
                    Text(
                        speciesName,
                        style = MaterialTheme.typography.titleSmall,
                        color = ToadColors.SoftWhite,
                    )
                    if (edibility != null) {
                        Text(
                            "• ${edibilityLabel(edibility)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ToadColors.SageMuted,
                        )
                    }
                }
            }
            if (!photo.caption.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    photo.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ToadColors.SoftWhite.copy(alpha = 0.88f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        }
    }
}

private val EWKB_HEX_REGEX = Regex("^[0-9a-fA-F]{16,}$")

private fun formatDisplayLocation(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty() || EWKB_HEX_REGEX.matches(trimmed)) return null
    return trimmed
}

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
