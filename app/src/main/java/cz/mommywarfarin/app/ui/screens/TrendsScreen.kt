package cz.mommywarfarin.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cz.mommywarfarin.app.data.local.InrRecord
import cz.mommywarfarin.app.domain.StabilityCalculator
import cz.mommywarfarin.app.ui.AppUiState
import cz.mommywarfarin.app.ui.components.SectionTitle
import cz.mommywarfarin.app.ui.components.WarmCard
import cz.mommywarfarin.app.ui.theme.AppColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TrendsScreen(
    uiState: AppUiState,
    dailyTotalsProvider: (Int) -> List<Pair<Long, Double>>,
    onAddInr: (Double, Long, Long?, String) -> Unit,
    onDeleteInr: (InrRecord) -> Unit,
    onSharePdf: (Int) -> Unit,
    buildShareText: (Int) -> String
) {
    val context = LocalContext.current
    var selectedDays by remember { mutableIntStateOf(7) }
    var showInrDialog by remember { mutableStateOf(false) }

    val dailyTotals = remember(selectedDays, uiState.last30Meals) {
        dailyTotalsProvider(selectedDays)
    }
    val fromEpoch = LocalDate.now().toEpochDay() - (selectedDays - 1)
    val filteredWarfarin = remember(selectedDays, uiState.last30Warfarin) {
        uiState.last30Warfarin.filter { it.dateEpochDay >= fromEpoch }
    }
    val stats = remember(dailyTotals, filteredWarfarin, uiState.settings) {
        StabilityCalculator.calculatePeriodStats(
            dailyTotals = dailyTotals,
            warfarinLogs = filteredWarfarin,
            expectedDays = selectedDays,
            targetMin = uiState.settings.targetVitKMinMcg,
            targetMax = uiState.settings.targetVitKMaxMcg
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            SectionTitle("Trendy a přehled", "Sledujte stabilitu vitamínu K a výsledky INR")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7 to "7 dní", 14 to "14 dní", 30 to "30 dní").forEach { (d, label) ->
                    FilterChip(
                        selected = selectedDays == d,
                        onClick = { selectedDays = d },
                        label = { Text(label, style = MaterialTheme.typography.bodyMedium) }
                    )
                }
            }
        }

        // Summary KPIs
        item {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Stabilita vit. K", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${stats.stabilityScore} %",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (stats.stabilityScore >= 70) AppColors.SafeGreen else AppColors.WarningAmber
                            )
                            Text(
                                "Průměr: ${StabilityCalculator.formatMcg(stats.averageMcg)}/den",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Užití Warfarinu", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${stats.warfarinAdherencePct} %",
                                style = MaterialTheme.typography.headlineLarge,
                                color = AppColors.Primary
                            )
                            Text(
                                "${stats.takenCount} z ${stats.expectedDays} dní",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Text(stats.insight, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        // Vitamin K Bar Chart with green target corridor
        item {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Denní vitamín K (µg)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Zelený pruh ukazuje Vaše ideální pásmo (${uiState.settings.targetVitKMinMcg}–${uiState.settings.targetVitKMaxMcg} µg).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    VitKBarChart(
                        dailyTotals = dailyTotals,
                        targetMin = uiState.settings.targetVitKMinMcg,
                        targetMax = uiState.settings.targetVitKMaxMcg
                    )
                }
            }
        }

        // Export buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onSharePdf(selectedDays) },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("PDF pro lékaře", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = {
                        val text = buildShareText(selectedDays)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, "Sdílet přehled rodině"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sdílet textem", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // INR Section
        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hodnoty INR", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Cíl: ${uiState.settings.targetInrMin} – ${uiState.settings.targetInrMax}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Button(
                    onClick = { showInrDialog = true },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Zapsat INR")
                }
            }
        }

        if (uiState.inrRecords.size >= 2) {
            item {
                WarmCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Vývoj INR", style = MaterialTheme.typography.titleMedium)
                        InrLineChart(
                            records = uiState.inrRecords.take(10).reversed(),
                            targetMin = uiState.settings.targetInrMin,
                            targetMax = uiState.settings.targetInrMax
                        )
                    }
                }
            }
        }

        if (uiState.inrRecords.isEmpty()) {
            item {
                WarmCard(containerColor = AppColors.SurfaceWarm) {
                    Text(
                        "Zatím nemáte zapsanou žádnou hodnotu INR. Po odběru krve ji snadno doplníte tlačítkem „Zapsat INR“.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppColors.OnSurfaceMuted
                    )
                }
            }
        } else {
            items(uiState.inrRecords, key = { it.id }) { record ->
                val inRange = record.value >= uiState.settings.targetInrMin &&
                    record.value <= uiState.settings.targetInrMax
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "INR ${record.value}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (inRange) AppColors.SafeGreen else AppColors.DangerRed
                            )
                            Text(
                                StabilityCalculator.formatDateCz(record.dateEpochDay) +
                                    if (inRange) " • V cílovém pásmu ✓" else " • Mimo cílové pásmo",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (record.note.isNotBlank()) {
                                Text(record.note, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        IconButton(onClick = { onDeleteInr(record) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Smazat", tint = AppColors.OnSurfaceMuted)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }

    if (showInrDialog) {
        AddInrDialog(
            onDismiss = { showInrDialog = false },
            onSave = { value, epochDay, nextEpochDay, note ->
                onAddInr(value, epochDay, nextEpochDay, note)
                showInrDialog = false
            }
        )
    }
}

@Composable
private fun VitKBarChart(
    dailyTotals: List<Pair<Long, Double>>,
    targetMin: Int,
    targetMax: Int
) {
    val maxVal = (maxOf(dailyTotals.maxOfOrNull { it.second } ?: 0.0, targetMax * 1.4, 150.0)).toFloat()

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .padding(top = 8.dp)
    ) {
        val h = size.height
        val w = size.width

        // Draw green target band
        val bandTop = h * (1f - (targetMax / maxVal).coerceIn(0f, 1f))
        val bandBottom = h * (1f - (targetMin / maxVal).coerceIn(0f, 1f))
        drawRect(
            color = AppColors.SafeGreen.copy(alpha = 0.16f),
            topLeft = Offset(0f, bandTop),
            size = Size(w, (bandBottom - bandTop).coerceAtLeast(4f))
        )

        val count = dailyTotals.size.coerceAtLeast(1)
        val slotW = w / count
        val barW = (slotW * 0.62f).coerceIn(4f, 34f)

        dailyTotals.forEachIndexed { index, (_, value) ->
            val v = value.toFloat()
            val color = when {
                v <= 0f -> AppColors.Outline
                v < targetMin -> AppColors.InfoBlue
                v <= targetMax -> AppColors.SafeGreen
                v <= targetMax * 1.4f -> AppColors.WarningAmber
                else -> AppColors.DangerRed
            }
            val barH = if (v <= 0f) 6f else (h * (v / maxVal).coerceIn(0.03f, 1f))
            val left = index * slotW + (slotW - barW) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(left, h - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            dailyTotals.firstOrNull()?.let { StabilityCalculator.formatShortDateCz(it.first) }.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = AppColors.OnSurfaceMuted
        )
        Text(
            dailyTotals.lastOrNull()?.let { StabilityCalculator.formatShortDateCz(it.first) }.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = AppColors.OnSurfaceMuted
        )
    }
}

@Composable
private fun InrLineChart(
    records: List<InrRecord>,
    targetMin: Double,
    targetMax: Double
) {
    val maxVal = maxOf(records.maxOf { it.value }, targetMax + 0.8, 4.0).toFloat()
    val minVal = minOf(records.minOf { it.value }, targetMin - 0.8, 1.0).toFloat()
    val range = (maxVal - minVal).coerceAtLeast(1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .padding(vertical = 6.dp)
    ) {
        val h = size.height
        val w = size.width

        val topY = h * (1f - ((targetMax.toFloat() - minVal) / range).coerceIn(0f, 1f))
        val botY = h * (1f - ((targetMin.toFloat() - minVal) / range).coerceIn(0f, 1f))
        drawRect(
            color = AppColors.SafeGreen.copy(alpha = 0.16f),
            topLeft = Offset(0f, topY),
            size = Size(w, (botY - topY).coerceAtLeast(4f))
        )

        val stepX = if (records.size <= 1) 0f else w / (records.size - 1)
        val path = Path()
        records.forEachIndexed { i, rec ->
            val x = i * stepX
            val y = h * (1f - ((rec.value.toFloat() - minVal) / range).coerceIn(0f, 1f))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = AppColors.Primary, style = Stroke(width = 6f))
        records.forEachIndexed { i, rec ->
            val x = i * stepX
            val y = h * (1f - ((rec.value.toFloat() - minVal) / range).coerceIn(0f, 1f))
            val ok = rec.value in targetMin..targetMax
            drawCircle(
                color = if (ok) AppColors.SafeGreen else AppColors.DangerRed,
                radius = 10f,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun AddInrDialog(
    onDismiss: () -> Unit,
    onSave: (Double, Long, Long?, String) -> Unit
) {
    var valueStr by remember { mutableStateOf("") }
    var nextDaysStr by remember { mutableStateOf("14") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zapsat výsledek INR", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = valueStr,
                    onValueChange = { valueStr = it; error = null },
                    label = { Text("Hodnota INR (např. 2,8)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextDaysStr,
                    onValueChange = { nextDaysStr = it },
                    label = { Text("Příští kontrola za kolik dní? (nepovinné)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Poznámka (např. pokyn lékaře)") },
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = valueStr.replace(",", ".").trim().toDoubleOrNull()
                if (parsed == null || parsed < 0.5 || parsed > 12.0) {
                    error = "Zadejte prosím platnou hodnotu INR (např. 2,8)."
                } else {
                    val today = LocalDate.now().toEpochDay()
                    val nextDays = nextDaysStr.trim().toLongOrNull()?.takeIf { it > 0 }
                    onSave(parsed, today, nextDays?.let { today + it }, note)
                }
            }) {
                Text("Uložit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Zrušit") }
        }
    )
}
