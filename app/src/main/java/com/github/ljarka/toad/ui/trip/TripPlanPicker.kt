package com.github.ljarka.toad.ui.trip

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.github.ljarka.toad.data.trip.PlannedRoute
import com.github.ljarka.toad.data.trip.TripRouteUtils
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Trip start screen: choose a saved plan to follow (or none), delete a plan, create a new one (T-017). */
@Composable
internal fun TripPlanPicker(
    plans: List<PlannedRoute>,
    selected: PlannedRoute?,
    isLoading: Boolean,
    onSelect: (PlannedRoute?) -> Unit,
    onDelete: (PlannedRoute) -> Unit,
    onNewPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<PlannedRoute?>(null) }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 8.dp).selectableGroup()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Plan trasy",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (isLoading) CircularProgressIndicator(modifier = Modifier.padding(8.dp), strokeWidth = 2.dp)
                TextButton(onClick = onNewPlan) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Nowy plan", modifier = Modifier.padding(start = 4.dp))
                }
            }
            PlanRow(label = "Bez planu", detail = null, isSelected = selected == null, onClick = { onSelect(null) })
            plans.forEach { plan ->
                PlanRow(
                    label = planLabel(plan),
                    detail = "${plan.points.size} pkt · ${TripRouteUtils.formatDistance(plan.lengthM)}",
                    isSelected = selected?.id == plan.id,
                    onClick = { onSelect(plan) },
                    onDelete = { pendingDelete = plan },
                )
            }
        }
    }

    pendingDelete?.let { plan ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Usunąć plan?") },
            text = { Text("„${planLabel(plan)}” zostanie usunięty. Zapisane wycieczki zostaną.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(plan)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Usuń") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Anuluj") } },
        )
    }
}

@Composable
private fun PlanRow(
    label: String,
    detail: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
            .padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null, modifier = Modifier.padding(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Usuń plan $label")
            }
        }
    }
}

private val PLAN_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d.MM HH:mm")

internal fun planLabel(plan: PlannedRoute): String =
    plan.title ?: plan.createdAt
        ?.let { runCatching { PLAN_DATE.format(OffsetDateTime.parse(it).atZoneSameInstant(ZoneId.systemDefault())) }.getOrNull() }
        ?.let { "Plan $it" }
    ?: "Nowy plan"
