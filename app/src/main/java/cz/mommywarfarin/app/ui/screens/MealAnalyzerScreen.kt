package cz.mommywarfarin.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import cz.mommywarfarin.app.data.ai.ImageUtils
import cz.mommywarfarin.app.data.ai.MealAnalysisResult
import cz.mommywarfarin.app.domain.StabilityCalculator
import cz.mommywarfarin.app.ui.AnalyzerState
import cz.mommywarfarin.app.ui.components.InfoBanner
import cz.mommywarfarin.app.ui.components.RiskBadge
import cz.mommywarfarin.app.ui.components.WarmCard
import cz.mommywarfarin.app.ui.theme.AppColors
import java.io.File
import java.util.Locale

@Composable
fun MealAnalyzerScreen(
    analyzerState: AnalyzerState,
    hasApiKey: Boolean,
    onAnalyzePhoto: (Uri, String) -> Unit,
    onAnalyzeText: (String) -> Unit,
    onSaveMeal: (MealAnalysisResult, String, Double, String?) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var descriptionText by remember { mutableStateOf(analyzerState.originalDescription) }
    var selectedMealType by remember { mutableStateOf(guessMealTypeByHour()) }
    var portionMultiplier by remember { mutableDoubleStateOf(1.0) }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale("cs", "CZ")
            }
        }
        tts = instance
        onDispose { instance.shutdown() }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onAnalyzePhoto(uri, descriptionText)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onAnalyzePhoto(uri, descriptionText)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                descriptionText = spoken
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zpět")
            }
            Text("Rozbor jídla s AI", style = MaterialTheme.typography.headlineMedium)
        }

        if (!hasApiKey) {
            WarmCard(containerColor = AppColors.WarningAmberBg, borderColor = AppColors.WarningAmber) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Nejdříve je potřeba vložit bezplatný klíč Google AI Studio.",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.WarningAmber
                    )
                    Text(
                        "Poproste syna nebo dceru, ať ho vloží v nastavení. Mezitím můžete používat přehled potravin offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.OnSurface
                    )
                    Button(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Otevřít nastavení", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Photo buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val uri = ImageUtils.createTempCameraUri(context)
                    pendingCameraUri = uri
                    takePictureLauncher.launch(uri)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("Vyfotit", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { galleryLauncher.launch("image/*") },
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("Z galerie", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Text or Voice description
        WarmCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Nebo napište / nadiktujte, co jíte", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Např.: Kuřecí řízek, vařené brambory a malý okurkový salát") },
                    minLines = 2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "cs-CZ")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Řekněte, co jste jedla…")
                            }
                            try {
                                voiceLauncher.launch(intent)
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Diktovat")
                    }
                    Button(
                        onClick = { onAnalyzeText(descriptionText) },
                        enabled = descriptionText.isNotBlank() && !analyzerState.isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Odhadnout")
                    }
                }
            }
        }

        // Photo preview if taken
        if (!analyzerState.photoPath.isNullOrBlank() && File(analyzerState.photoPath).exists()) {
            AsyncImage(
                model = File(analyzerState.photoPath),
                contentDescription = "Fotografie jídla",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.Crop
            )
        }

        if (analyzerState.isLoading) {
            WarmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(color = AppColors.Primary)
                    Column {
                        Text("Odhaduji suroviny a vitamín K…", style = MaterialTheme.typography.titleMedium)
                        Text("Chvilku strpení, kontroluji také interakce s warfarinem.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        analyzerState.errorMessage?.let { msg ->
            InfoBanner(
                text = msg,
                icon = Icons.Filled.Warning,
                bgColor = AppColors.DangerRedBg,
                contentColor = AppColors.DangerRed
            )
        }

        analyzerState.result?.let { result ->
            val scaledVitK = result.totalVitaminKMcg * portionMultiplier

            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(result.mealName, style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(4.dp))
                            RiskBadge(riskLevel = result.riskLevel)
                        }
                        Text(
                            text = "~${StabilityCalculator.formatMcg(scaledVitK)}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = AppColors.PrimaryDark
                        )
                    }

                    if (result.interactionWarnings.isNotEmpty()) {
                        InfoBanner(
                            text = result.interactionWarnings.joinToString("\n"),
                            icon = Icons.Filled.Warning,
                            bgColor = AppColors.DangerRedBg,
                            contentColor = AppColors.DangerRed
                        )
                    }

                    if (result.friendlyAdvice.isNotBlank()) {
                        Text(result.friendlyAdvice, style = MaterialTheme.typography.bodyLarge)
                        OutlinedButton(
                            onClick = {
                                val speechText = buildString {
                                    append("${result.mealName}. ")
                                    append("Odhad vitamínu K je asi ${scaledVitK.toInt()} mikrogramů. ")
                                    if (result.interactionWarnings.isNotEmpty()) {
                                        append("Pozor na upozornění: ${result.interactionWarnings.joinToString(". ")}. ")
                                    }
                                    append(result.friendlyAdvice)
                                }
                                tts?.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "meal_tts")
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Přečíst nahlas")
                        }
                    }

                    HorizontalDivider()
                    Text("Velikost snědené porce:", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.5 to "½ porce", 1.0 to "Celá porce", 1.5 to "1½ porce").forEach { (mult, label) ->
                            FilterChip(
                                selected = portionMultiplier == mult,
                                onClick = { portionMultiplier = mult },
                                label = { Text(label, style = MaterialTheme.typography.bodyMedium) }
                            )
                        }
                    }

                    Text("Které je to jídlo?", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Snídaně", "Oběd", "Večeře", "Svačina").forEach { type ->
                            FilterChip(
                                selected = selectedMealType == type,
                                onClick = { selectedMealType = type },
                                label = { Text(type, maxLines = 1) }
                            )
                        }
                    }

                    if (result.ingredients.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Odhadnuté suroviny:", style = MaterialTheme.typography.titleMedium)
                        result.ingredients.forEach { ing ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "• ${ing.name} (${(ing.estimatedGrams * portionMultiplier).toInt()} g)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AppColors.OnSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    StabilityCalculator.formatMcg(ing.vitaminKMcg * portionMultiplier),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (result.confidenceNote.isNotBlank()) {
                        Text(
                            result.confidenceNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.OnSurfaceMuted
                        )
                    }
                    analyzerState.usedModel?.let { model ->
                        Text(
                            "Odhad vytvořil model: $model (orientační hodnota)",
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.OnSurfaceMuted
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onSaveMeal(result, selectedMealType, portionMultiplier, analyzerState.photoPath)
                            onBack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.SafeGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ULOŽIT JÍDLO", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

private fun guessMealTypeByHour(): String {
    val hour = java.time.LocalTime.now().hour
    return when {
        hour < 10 -> "Snídaně"
        hour < 14 -> "Oběd"
        hour < 17 -> "Svačina"
        else -> "Večeře"
    }
}
