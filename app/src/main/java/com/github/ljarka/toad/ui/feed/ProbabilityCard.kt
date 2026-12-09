package com.github.ljarka.toad.ui.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.ljarka.toad.data.probability.FactorBreakdown
import com.github.ljarka.toad.data.probability.ProbabilityLabel
import com.github.ljarka.toad.data.probability.ProbabilityResult
import com.github.ljarka.toad.ui.theme.ForestGlassCard
import com.github.ljarka.toad.ui.theme.ToadColors
import dev.chrisbanes.haze.HazeState

private fun ProbabilityLabel.displayName(): String = when (this) {
    ProbabilityLabel.LOW -> "Spokojny dzień w lesie"
    ProbabilityLabel.MODERATE -> "Umiarkowane warunki"
    ProbabilityLabel.GOOD -> "Dobre warunki w lesie"
    ProbabilityLabel.EXCELLENT -> "Doskonałe warunki na grzyby"
}

private val ProbabilityLabel.gaugeColor: Color
    get() = when (this) {
        ProbabilityLabel.LOW -> ToadColors.Terracotta
        ProbabilityLabel.MODERATE -> ToadColors.WarmBark
        ProbabilityLabel.GOOD -> ToadColors.MossGlow
        ProbabilityLabel.EXCELLENT -> Color(0xFF8CE0B3)
    }

@Composable
fun ProbabilityCard(
    result: ProbabilityResult?,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
) {
    var expanded by remember { mutableStateOf(false) }

    ForestGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        hazeState = hazeState,
        onClick = if (result != null) {
            { expanded = !expanded }
        } else {
            null
        },
    ) {
        if (result == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ProbabilityGauge(score = 0, color = ToadColors.SageMuted, size = 46.dp)
                Column {
                    Text(
                        "Sprawdzam warunki w lesie…",
                        style = MaterialTheme.typography.titleSmall,
                        color = ToadColors.SoftWhite,
                    )
                    Text(
                        "Wilgotność ściółki, opady i temperatura",
                        style = MaterialTheme.typography.bodySmall,
                        color = ToadColors.SageMuted,
                    )
                }
            }
            return@ForestGlassCard
        }

        val color = result.label.gaugeColor
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProbabilityGauge(score = result.score, color = color, size = 48.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        result.label.displayName(),
                        style = MaterialTheme.typography.titleSmall,
                        color = ToadColors.SoftWhite,
                    )
                    Text(
                        "Opady ${(result.factors.precipitation * 100).toInt()}% • Ściółka ${(result.factors.soilProxy * 100).toInt()}% • Sezon ${(result.factors.season * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = ToadColors.SageMuted,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Ukryj szczegóły" else "Pokaż szczegóły",
                    tint = ToadColors.SageMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            AnimatedVisibility(visible = expanded) {
                FactorBreakdownTable(factors = result.factors, accentColor = color)
            }
        }
    }
}

@Composable
private fun FactorBreakdownTable(factors: FactorBreakdown, accentColor: Color) {
    val rows = listOf(
        "Opady" to factors.precipitation,
        "Temperatura" to factors.temperature,
        "Sezon" to factors.season,
        "Wilgotność gleby" to factors.soilProxy,
        "Brak suszy" to factors.drought,
    )
    Column(
        modifier = Modifier.padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { (name, value) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    style = MaterialTheme.typography.bodySmall,
                    color = ToadColors.SageMuted,
                    modifier = Modifier.width(120.dp),
                )
                LinearProgressIndicator(
                    progress = { value.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accentColor,
                    trackColor = ToadColors.SoftWhite.copy(alpha = 0.12f),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "${(value * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = ToadColors.SoftWhite,
                    modifier = Modifier.width(34.dp),
                )
            }
        }
    }
}
