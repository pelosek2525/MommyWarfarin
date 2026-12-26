package cz.mommywarfarin.app.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cz.mommywarfarin.app.data.ai.GeminiModels
import cz.mommywarfarin.app.data.local.UserSettings
import cz.mommywarfarin.app.domain.StabilityCalculator
import cz.mommywarfarin.app.ui.AppUiState
import cz.mommywarfarin.app.ui.components.InfoBanner
import cz.mommywarfarin.app.ui.components.WarmCard
import cz.mommywarfarin.app.ui.theme.AppColors

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    onSaveSettings: (UserSettings) -> Unit,
    onTestConnection: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val initial = uiState.settings
    var patientName by remember(initial) { mutableStateOf(initial.patientName) }
    var valveType by remember(initial) { mutableStateOf(initial.valveType) }
    var targetVitKMin by remember(initial) { mutableStateOf(initial.targetVitKMinMcg.toString()) }
    var targetVitKMax by remember(initial) { mutableStateOf(initial.targetVitKMaxMcg.toString()) }
    var targetInrMin by remember(initial) { mutableStateOf(initial.targetInrMin.toString()) }
    var targetInrMax by remember(initial) { mutableStateOf(initial.targetInrMax.toString()) }
    var tabletStrength by remember(initial) { mutableDoubleStateOf(initial.tabletStrengthMg) }
    val weeklyDoseTexts = remember(initial) {
        mutableStateListOf(*initial.weeklyScheduleMg.map {
            if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
        }.toTypedArray())
    }
    var reminderHour by remember(initial) { mutableStateOf(initial.reminderHour.toString()) }
    var reminderMinute by remember(initial) { mutableStateOf(initial.reminderMinute.toString().padStart(2, '0')) }
    var remindersEnabled by remember(initial) { mutableStateOf(initial.remindersEnabled) }
    var doctorName by remember(initial) { mutableStateOf(initial.doctorName) }
    var doctorPhone by remember(initial) { mutableStateOf(initial.doctorPhone) }
    var familyName by remember(initial) { mutableStateOf(initial.familyContactName) }
    var familyPhone by remember(initial) { mutableStateOf(initial.familyContactPhone) }
    var apiKey by remember(initial) { mutableStateOf(initial.geminiApiKey) }
    var showKey by remember { mutableStateOf(false) }
    var selectedModel by remember(initial) { mutableStateOf(initial.geminiModel) }
    var extraLargeFont by remember(initial) { mutableStateOf(initial.extraLargeFont) }
    var savedToast by remember { mutableStateOf(false) }

    val dayLabels = listOf("Pondělí", "Úterý", "Středa", "Čtvrtek", "Pátek", "Sobota", "Neděle")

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
            Text("Nastavení", style = MaterialTheme.typography.headlineMedium)
        }

        // Google AI Studio section
        WarmCard(containerColor = AppColors.PrimarySoft, borderColor = AppColors.Primary.copy(alpha = 0.35f)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Google AI Studio (zdarma)", style = MaterialTheme.typography.titleLarge, color = AppColors.PrimaryDark)
                Text(
                    "Pro rozpoznávání fotek jídla a AI kouče vložte klíč z aistudio.google.com/apikey. Vybraný model je zdarma.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it; savedToast = false },
                    label = { Text("API klíč") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Zobrazit/skrýt klíč"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Vyberte AI model:", style = MaterialTheme.typography.titleMedium)
                GeminiModels.options.forEach { opt ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedModel == opt.id,
                            onClick = { selectedModel = opt.id }
                        )
                        Column {
                            Text(opt.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(opt.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onTestConnection(apiKey, selectedModel) },
                    enabled = !uiState.connectionTestBusy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (uiState.connectionTestBusy) {
                        CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp))
                    } else {
                        Text("Otestovat připojení k AI")
                    }
                }
                uiState.connectionTestStatus?.let { status ->
                    Text(status, style = MaterialTheme.typography.bodyMedium, color = AppColors.OnSurface)
                }
            }
        }

        // Patient & targets
        WarmCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Osobní údaje a cílová pásma", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it },
                    label = { Text("Oslovení / jméno") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = valveType,
                    onValueChange = { valveType = it },
                    label = { Text("Typ chlopně / diagnóza") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetInrMin,
                        onValueChange = { targetInrMin = it },
                        label = { Text("INR min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetInrMax,
                        onValueChange = { targetInrMax = it },
                        label = { Text("INR max") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetVitKMin,
                        onValueChange = { targetVitKMin = it },
                        label = { Text("Vit. K min (µg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetVitKMax,
                        onValueChange = { targetVitKMax = it },
                        label = { Text("Vit. K max (µg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Warfarin tablets & weekly schedule
        WarmCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Dávkování Warfarinu", style = MaterialTheme.typography.titleLarge)
                Text("Jakou sílu tablet používáte?", style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tabletStrength == 5.0,
                        onClick = { tabletStrength = 5.0 },
                        label = { Text("5 mg (růžová)") }
                    )
                    FilterChip(
                        selected = tabletStrength == 3.0,
                        onClick = { tabletStrength = 3.0 },
                        label = { Text("3 mg (modrá)") }
                    )
                }
                Text("Týdenní rozpis dávek (v mg):", style = MaterialTheme.typography.titleMedium)
                dayLabels.forEachIndexed { idx, label ->
                    val parsed = weeklyDoseTexts[idx].replace(",", ".").toDoubleOrNull() ?: 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(label, modifier = Modifier.width(86.dp), style = MaterialTheme.typography.bodyLarge)
                        OutlinedTextField(
                            value = weeklyDoseTexts[idx],
                            onValueChange = { weeklyDoseTexts[idx] = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                        Text(
                            StabilityCalculator.formatTabletHelper(parsed, tabletStrength),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Notifications & Display
        WarmCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Připomínky a zobrazení", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Denní připomínka Warfarinu", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = remindersEnabled, onCheckedChange = { remindersEnabled = it })
                }
                if (remindersEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = reminderHour,
                            onValueChange = { reminderHour = it },
                            label = { Text("Hodina") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reminderMinute,
                            onValueChange = { reminderMinute = it },
                            label = { Text("Minuta") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Extra velké písmo", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = extraLargeFont, onCheckedChange = { extraLargeFont = it })
                }
            }
        }

        // Emergency contacts
        WarmCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kontakty pro SOS kartičku", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    label = { Text("Jméno rodinného kontaktu") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = familyPhone,
                    onValueChange = { familyPhone = it },
                    label = { Text("Telefon na rodinu") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text("Kardiolog / lékař") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doctorPhone,
                    onValueChange = { doctorPhone = it },
                    label = { Text("Telefon na lékaře") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (savedToast) {
            InfoBanner(
                text = "Nastavení bylo uloženo.",
                bgColor = AppColors.SafeGreenBg,
                contentColor = AppColors.SafeGreen
            )
        }

        Button(
            onClick = {
                val schedule = weeklyDoseTexts.map {
                    it.replace(",", ".").trim().toDoubleOrNull()?.coerceIn(0.0, 30.0) ?: 5.0
                }
                val updated = initial.copy(
                    patientName = patientName,
                    valveType = valveType,
                    targetVitKMinMcg = targetVitKMin.toIntOrNull() ?: 60,
                    targetVitKMaxMcg = targetVitKMax.toIntOrNull() ?: 120,
                    targetInrMin = targetInrMin.replace(",", ".").toDoubleOrNull() ?: 2.5,
                    targetInrMax = targetInrMax.replace(",", ".").toDoubleOrNull() ?: 3.5,
                    tabletStrengthMg = tabletStrength,
                    weeklyScheduleMg = schedule,
                    reminderHour = reminderHour.toIntOrNull()?.coerceIn(0, 23) ?: 18,
                    reminderMinute = reminderMinute.toIntOrNull()?.coerceIn(0, 59) ?: 0,
                    remindersEnabled = remindersEnabled,
                    doctorName = doctorName,
                    doctorPhone = doctorPhone,
                    familyContactName = familyName,
                    familyContactPhone = familyPhone,
                    geminiApiKey = apiKey.trim(),
                    geminiModel = selectedModel,
                    extraLargeFont = extraLargeFont
                )
                onSaveSettings(updated)
                savedToast = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Filled.Check, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("ULOŽIT NASTAVENÍ", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(Modifier.height(24.dp))
    }
}
