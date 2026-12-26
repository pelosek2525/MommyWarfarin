package cz.mommywarfarin.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cz.mommywarfarin.app.data.local.CoachMessage
import cz.mommywarfarin.app.ui.AppUiState
import cz.mommywarfarin.app.ui.components.InfoBanner
import cz.mommywarfarin.app.ui.components.WarmCard
import cz.mommywarfarin.app.ui.theme.AppColors
import java.util.Locale

@Composable
fun CoachScreen(
    uiState: AppUiState,
    onAskCoach: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var question by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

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

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                question = spoken
            }
        }
    }

    LaunchedEffect(uiState.coachMessages.size) {
        if (uiState.coachMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.coachMessages.size - 1)
        }
    }

    val quickPrompts = listOf(
        "Zhodnoť prosím můj dnešní den",
        "Můžu si dát malou misku kysaného zelí?",
        "Jaký čaj je bezpečný s warfarinem?",
        "Co mám dělat, když sním víc brokolice?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI Kouč", style = MaterialTheme.typography.headlineLarge)
                Text("Poradí česky podle Vašich dnešních záznamů", style = MaterialTheme.typography.bodyMedium)
            }
            if (uiState.coachMessages.isNotEmpty()) {
                IconButton(onClick = onClearHistory) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Smazat chat", tint = AppColors.OnSurfaceMuted)
                }
            }
        }

        InfoBanner(
            text = "Rady jsou informační a nenahrazují lékaře. Dávku warfarinu nikdy neměňte bez pokynu kardiologa.",
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))

        if (!uiState.settings.hasApiKey()) {
            WarmCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                containerColor = AppColors.WarningAmberBg,
                borderColor = AppColors.WarningAmber
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Pro AI kouče je potřeba vložit klíč Google AI Studio v Nastavení.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    TextButton(onClick = onOpenSettings) {
                        Text("Otevřít nastavení", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Quick question chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                AssistChip(
                    onClick = { onAskCoach(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.bodyMedium) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.coachMessages.isEmpty()) {
                item {
                    WarmCard(containerColor = AppColors.PrimarySoft, borderColor = AppColors.Primary.copy(alpha = 0.25f)) {
                        Text(
                            "Dobrý den! Klidně se mě na cokoli zeptejte – můžete napsat zprávu nebo stisknout mikrofon a otázku namluvit.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppColors.PrimaryDark
                        )
                    }
                }
            }

            items(uiState.coachMessages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onReadAloud = {
                        tts?.speak(msg.text, TextToSpeech.QUEUE_FLUSH, null, "coach_${msg.id}")
                    }
                )
            }

            if (uiState.coachLoading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = AppColors.Primary)
                        Text("Přemýšlím…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            uiState.coachError?.let { err ->
                item {
                    InfoBanner(
                        text = err,
                        icon = Icons.Filled.Warning,
                        bgColor = AppColors.DangerRedBg,
                        contentColor = AppColors.DangerRed
                    )
                }
            }
            item { Spacer(Modifier.height(6.dp)) }
        }

        // Input bar
        Surface(
            color = AppColors.Surface,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "cs-CZ")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Na co se chcete zeptat?")
                        }
                        try {
                            voiceLauncher.launch(intent)
                        } catch (_: Exception) {
                        }
                    }
                ) {
                    Icon(
                        Icons.Filled.Mic,
                        contentDescription = "Namluvit otázku",
                        tint = AppColors.Primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Napište otázku…") },
                    maxLines = 3
                )
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        if (question.isNotBlank()) {
                            onAskCoach(question)
                            question = ""
                        }
                    },
                    enabled = question.isNotBlank() && !uiState.coachLoading
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Odeslat",
                        tint = if (question.isNotBlank()) AppColors.Primary else AppColors.Outline,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: CoachMessage, onReadAloud: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (message.isFromUser) AppColors.Primary else AppColors.Surface,
            tonalElevation = 1.dp,
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (message.isFromUser) Color.White else AppColors.OnSurface
                )
                if (!message.isFromUser) {
                    TextButton(
                        onClick = onReadAloud,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Přečíst nahlas")
                    }
                }
            }
        }
    }
}
