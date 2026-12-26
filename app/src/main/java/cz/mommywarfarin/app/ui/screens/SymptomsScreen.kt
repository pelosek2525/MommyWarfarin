package cz.mommywarfarin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cz.mommywarfarin.app.data.local.SymptomLog
import cz.mommywarfarin.app.domain.StabilityCalculator
import cz.mommywarfarin.app.ui.AppUiState
import cz.mommywarfarin.app.ui.components.InfoBanner
import cz.mommywarfarin.app.ui.components.WarmCard
import cz.mommywarfarin.app.ui.theme.AppColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymptomsScreen(
    uiState: AppUiState,
    onAddSymptom: (String, String, String) -> Unit,
    onDeleteSymptom: (SymptomLog) -> Unit,
    onBack: () -> Unit
) {
    val types = listOf(
        "Modřiny bez příčiny",
        "Krvácení z nosu",
        "Krvácení z dásní",
        "Motání hlavy / slabost",
        "Krev v moči / stolici",
        "Jiný příznak"
    )
    var selectedType by remember { mutableStateOf(types.first()) }
    var severity by remember { mutableStateOf("Mírné") }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zpět")
                }
                Text("Zápis příznaků", style = MaterialTheme.typography.headlineMedium)
            }
        }

        item {
            InfoBanner(
                text = "Pozor: Při silném krvácení, krvi v moči/stolici, černé stolici, náhlé silné bolesti hlavy nebo poruše řeči ihned volejte 155!",
                icon = Icons.Filled.Warning,
                bgColor = AppColors.DangerRedBg,
                contentColor = AppColors.DangerRed
            )
        }

        item {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Co jste si všimla?", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        types.forEach { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = { selectedType = t },
                                label = { Text(t) }
                            )
                        }
                    }
                    Text("Závažnost:", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Mírné", "Střední", "Závažné").forEach { sev ->
                            FilterChip(
                                selected = severity == sev,
                                onClick = { severity = sev },
                                label = { Text(sev) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Poznámka (nepovinné)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onAddSymptom(selectedType, severity, note)
                            note = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Uložit příznak", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            Text("Historie příznaků (${uiState.symptoms.size})", style = MaterialTheme.typography.titleLarge)
        }

        if (uiState.symptoms.isEmpty()) {
            item {
                WarmCard(containerColor = AppColors.SurfaceWarm) {
                    Text("Zatím nejsou zaznamenány žádné příznaky. To je dobrá zpráva!", style = MaterialTheme.typography.bodyLarge)
                }
            }
        } else {
            items(uiState.symptoms, key = { it.id }) { log ->
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.symptomType, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${StabilityCalculator.formatDateCz(log.dateEpochDay)} • ${log.severity}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (log.severity == "Závažné") AppColors.DangerRed else AppColors.OnSurfaceMuted
                            )
                            if (log.note.isNotBlank()) {
                                Text(log.note, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        IconButton(onClick = { onDeleteSymptom(log) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Smazat", tint = AppColors.OnSurfaceMuted)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}
