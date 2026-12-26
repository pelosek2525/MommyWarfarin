package cz.mommywarfarin.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.mommywarfarin.app.domain.StabilityCalculator
import cz.mommywarfarin.app.ui.AppUiState
import cz.mommywarfarin.app.ui.components.WarmCard
import cz.mommywarfarin.app.ui.theme.AppColors
import java.time.LocalDate

@Composable
fun EmergencyCardScreen(
    uiState: AppUiState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val todayDose = settings.doseForDate(LocalDate.now())
    val tabletGuide = StabilityCalculator.formatTabletHelper(todayDose, settings.tabletStrengthMg)

    fun dial(phone: String) {
        if (phone.isNotBlank()) {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
            context.startActivity(intent)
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
            Text("SOS Zdravotní kartička", style = MaterialTheme.typography.headlineMedium)
        }

        WarmCard(
            containerColor = AppColors.DangerRedBg,
            borderColor = AppColors.DangerRed
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = AppColors.DangerRed, modifier = Modifier.size(30.dp))
                    Text(
                        "UŽÍVÁM WARFARIN",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AppColors.DangerRed
                    )
                }
                Text(
                    "Jméno: ${settings.patientName}",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "Diagnóza: ${settings.valveType}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Dnešní dávka: ${StabilityCalculator.formatMg(todayDose)} ($tabletGuide)",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Cílové INR: ${settings.targetInrMin} – ${settings.targetInrMax}",
                    style = MaterialTheme.typography.bodyLarge
                )
                uiState.latestInr?.let { last ->
                    Text(
                        "Poslední INR: ${last.value} (${StabilityCalculator.formatDateCz(last.dateEpochDay)})",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                Text(
                    "Zvýšené riziko krvácení – při úrazu, operaci nebo před novým lékem informujte lékaře!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.DangerRed,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 1-tap dial 155
        Button(
            onClick = { dial("155") },
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.DangerRed,
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Filled.LocalHospital, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text("ZAVOLAT ZÁCHRANKU (155)", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }

        if (settings.familyContactPhone.isNotBlank()) {
            Button(
                onClick = { dial(settings.familyContactPhone) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Zavolat: ${settings.familyContactName.ifBlank { "Rodina" }}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        if (settings.doctorPhone.isNotBlank()) {
            OutlinedButton(
                onClick = { dial(settings.doctorPhone) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Lékař: ${settings.doctorName.ifBlank { settings.doctorPhone }}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        if (settings.familyContactPhone.isBlank() && settings.doctorPhone.isBlank()) {
            WarmCard(containerColor = AppColors.SurfaceWarm) {
                Text(
                    "Telefon na rodinu a kardiologa můžete doplnit v nabídce Více → Nastavení.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}
