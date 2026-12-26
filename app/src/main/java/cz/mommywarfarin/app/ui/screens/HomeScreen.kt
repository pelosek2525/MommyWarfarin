package cz.mommywarfarin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import cz.mommywarfarin.app.data.ai.GeminiClient
import cz.mommywarfarin.app.data.ai.AnalyzedIngredient
import cz.mommywarfarin.app.data.local.MealEntry
import cz.mommywarfarin.app.domain.StabilityCalculator
import cz.mommywarfarin.app.domain.VitKStatus
import cz.mommywarfarin.app.ui.AppUiState
import cz.mommywarfarin.app.ui.components.InfoBanner
import cz.mommywarfarin.app.ui.components.RiskBadge
import cz.mommywarfarin.app.ui.components.TabletPillVisual
import cz.mommywarfarin.app.ui.components.WarmCard
import cz.mommywarfarin.app.ui.theme.AppColors
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun HomeScreen(
    uiState: AppUiState,
    onToggleWarfarin: () -> Unit,
    onOpenCameraAnalyzer: () -> Unit,
    onOpenTextAnalyzer: () -> Unit,
    onOpenCatalog: () -> Unit,
    onDeleteMeal: (MealEntry) -> Unit
) {
    val today = LocalDate.now()
    val dateFormatted = remember(today) {
        val raw = today.format(DateTimeFormatter.ofPattern("EEEE d. MMMM yyyy", Locale("cs", "CZ")))
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("cs", "CZ")) else it.toString() }
    }

    val doseToday = uiState.settings.doseForDate(today)
    val tabletGuide = StabilityCalculator.formatTabletHelper(doseToday, uiState.settings.tabletStrengthMg)
    val isBluePill = abs(uiState.settings.tabletStrengthMg - 3.0) < 0.01
    val taken = uiState.todayWarfarin?.taken == true

    val vitKEval = StabilityCalculator.evaluateDailyVitK(
        totalMcg = uiState.todayTotalVitK,
        minTarget = uiState.settings.targetVitKMinMcg,
        maxTarget = uiState.settings.targetVitKMaxMcg
    )

    var selectedMeal by remember { mutableStateOf<MealEntry?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Dobrý den, ${uiState.settings.patientName}",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = dateFormatted,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Upcoming INR banner
        val nextInr = uiState.settings.nextInrEpochDay
        if (nextInr != null) {
            val daysUntil = nextInr - today.toEpochDay()
            if (daysUntil in 0..7) {
                item {
                    val text = when (daysUntil) {
                        0L -> "Dnes máte kontrolu krve (INR) – ${StabilityCalculator.formatDateCz(nextInr)}."
                        1L -> "Zítra máte kontrolu krve (INR) – ${StabilityCalculator.formatDateCz(nextInr)}."
                        else -> "Příští kontrola krve (INR) za $daysUntil dní (${StabilityCalculator.formatDateCz(nextInr)})."
                    }
                    InfoBanner(
                        text = text,
                        icon = Icons.Filled.Event,
                        bgColor = if (daysUntil <= 1) AppColors.WarningAmberBg else AppColors.InfoBlueBg,
                        contentColor = if (daysUntil <= 1) AppColors.WarningAmber else AppColors.InfoBlue
                    )
                }
            }
        }

        // Daily Warfarin Card
        item {
            WarmCard(
                containerColor = if (taken) AppColors.SafeGreenBg else AppColors.Surface,
                borderColor = if (taken) AppColors.SafeGreen.copy(alpha = 0.45f) else AppColors.Outline
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (taken) AppColors.SafeGreen else AppColors.PrimarySoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (taken) Icons.Filled.CheckCircle else Icons.Filled.Medication,
                                    contentDescription = null,
                                    tint = if (taken) Color.White else AppColors.Primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Dnešní Warfarin",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${StabilityCalculator.formatMg(doseToday)} • $tabletGuide",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (taken) AppColors.SafeGreen else AppColors.PrimaryDark
                                )
                            }
                        }
                    }

                    TabletPillVisual(isBlue3Mg = isBluePill)

                    Button(
                        onClick = onToggleWarfarin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (taken) AppColors.SafeGreen else AppColors.Primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (taken) Icons.Filled.CheckCircle else Icons.Filled.Medication,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (taken) "WARFARIN VZAT ✓ (zrušit)" else "VZALA JSEM WARFARIN",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Daily Vitamin K Gauge Card
        item {
            val statusColor = when (vitKEval.status) {
                VitKStatus.LOW -> AppColors.InfoBlue
                VitKStatus.STABLE -> AppColors.SafeGreen
                VitKStatus.ELEVATED -> AppColors.WarningAmber
                VitKStatus.HIGH -> AppColors.DangerRed
            }
            val statusBg = when (vitKEval.status) {
                VitKStatus.LOW -> AppColors.InfoBlueBg
                VitKStatus.STABLE -> AppColors.SafeGreenBg
                VitKStatus.ELEVATED -> AppColors.WarningAmberBg
                VitKStatus.HIGH -> AppColors.DangerRedBg
            }

            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Dnešní vitamín K",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Běžný cíl: ${uiState.settings.targetVitKMinMcg}–${uiState.settings.targetVitKMaxMcg} µg",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Text(
                            text = StabilityCalculator.formatMcg(uiState.todayTotalVitK),
                            style = MaterialTheme.typography.headlineLarge,
                            color = statusColor
                        )
                    }

                    // Traffic-light stability bar with green target zone
                    VitKStabilityBar(
                        currentMcg = uiState.todayTotalVitK,
                        targetMin = uiState.settings.targetVitKMinMcg,
                        targetMax = uiState.settings.targetVitKMaxMcg,
                        indicatorColor = statusColor
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusBg)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (vitKEval.status == VitKStatus.HIGH) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${vitKEval.label}: ${vitKEval.explanation}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = statusColor
                        )
                    }
                }
            }
        }

        // Giant Camera CTA + quick secondary actions
        item {
            Button(
                onClick = onOpenCameraAnalyzer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Primary,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "VYFOTIT JÍDLO",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenTextAnalyzer,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Popsat jídlo", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenCatalog,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Potraviny", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Today's Meals Header
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Dnešní zapsaná jídla (${uiState.todayMeals.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (uiState.todayMeals.isEmpty()) {
            item {
                WarmCard(containerColor = AppColors.SurfaceWarm) {
                    Text(
                        text = "Zatím dnes nemáte zapsané žádné jídlo. Stačí klepnout na velké tlačítko VYFOTIT JÍDLO.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppColors.OnSurfaceMuted
                    )
                }
            }
        } else {
            items(uiState.todayMeals, key = { it.id }) { meal ->
                MealRowCard(meal = meal, onClick = { selectedMeal = meal })
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }

    selectedMeal?.let { meal ->
        MealDetailDialog(
            meal = meal,
            onDismiss = { selectedMeal = null },
            onDelete = {
                onDeleteMeal(meal)
                selectedMeal = null
            }
        )
    }
}

@Composable
private fun VitKStabilityBar(
    currentMcg: Double,
    targetMin: Int,
    targetMax: Int,
    indicatorColor: Color
) {
    val maxScale = (targetMax * 1.8).coerceAtLeast(180.0).toFloat()
    val minFrac = (targetMin / maxScale).coerceIn(0f, 1f)
    val maxFrac = (targetMax / maxScale).coerceIn(minFrac, 1f)
    val curFrac = (currentMcg.toFloat() / maxScale).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(AppColors.SurfaceWarm)
            .border(1.dp, AppColors.Outline, RoundedCornerShape(11.dp))
    ) {
        // Green target corridor
        Row(modifier = Modifier.fillMaxSize()) {
            if (minFrac > 0f) Spacer(Modifier.weight(minFrac))
            Box(
                modifier = Modifier
                    .weight((maxFrac - minFrac).coerceAtLeast(0.05f))
                    .fillMaxSize()
                    .background(AppColors.SafeGreen.copy(alpha = 0.25f))
            )
            if (1f - maxFrac > 0f) Spacer(Modifier.weight(1f - maxFrac))
        }
        // Current fill bar
        if (curFrac > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(curFrac)
                    .height(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(indicatorColor)
            )
        }
    }
}

@Composable
private fun MealRowCard(meal: MealEntry, onClick: () -> Unit) {
    WarmCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!meal.photoPath.isNullOrBlank() && File(meal.photoPath).exists()) {
                AsyncImage(
                    model = File(meal.photoPath),
                    contentDescription = meal.name,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppColors.PrimarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = meal.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${meal.mealType} • ~${StabilityCalculator.formatMcg(meal.vitaminKMcg)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.PrimaryDark
                )
                RiskBadge(riskLevel = meal.riskLevel)
            }
        }
    }
}

@Composable
private fun MealDetailDialog(
    meal: MealEntry,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val ingredients = remember(meal.ingredientsJson) {
        try {
            GeminiClient.json.decodeFromString<List<AnalyzedIngredient>>(meal.ingredientsJson)
        } catch (_: Exception) {
            emptyList()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(meal.name, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${meal.mealType} • Odhad: ~${StabilityCalculator.formatMcg(meal.vitaminKMcg)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                RiskBadge(riskLevel = meal.riskLevel)
                if (meal.warnings.isNotBlank()) {
                    InfoBanner(
                        text = meal.warnings,
                        icon = Icons.Filled.Warning,
                        bgColor = AppColors.DangerRedBg,
                        contentColor = AppColors.DangerRed
                    )
                }
                if (meal.aiNote.isNotBlank()) {
                    Text(meal.aiNote, style = MaterialTheme.typography.bodyMedium, color = AppColors.OnSurface)
                }
                if (ingredients.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Suroviny:", style = MaterialTheme.typography.titleMedium)
                    ingredients.forEach { ing ->
                        Text(
                            "• ${ing.name} (${ing.estimatedGrams} g) — ${StabilityCalculator.formatMcg(ing.vitaminKMcg)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Zavřít", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Smazat", tint = AppColors.DangerRed)
            }
        }
    )
}
