package cz.mommywarfarin.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cz.mommywarfarin.app.ui.components.SectionTitle
import cz.mommywarfarin.app.ui.components.WarmCard
import cz.mommywarfarin.app.ui.theme.AppColors

@Composable
fun MoreScreen(
    onOpenEmergencyCard: () -> Unit,
    onOpenSymptoms: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            SectionTitle("Více nástrojů", "Bezpečnost, potraviny a nastavení pro rodinu")
            Spacer(Modifier.height(4.dp))
        }

        item {
            MoreMenuItem(
                title = "SOS Zdravotní kartička",
                subtitle = "Umělá chlopeň, dávka warfarinu a rychlé volání (155, rodina, lékař)",
                icon = Icons.Filled.Emergency,
                iconBg = AppColors.DangerRedBg,
                iconTint = AppColors.DangerRed,
                onClick = onOpenEmergencyCard
            )
        }
        item {
            MoreMenuItem(
                title = "Zápis příznaků",
                subtitle = "Modřiny, krvácení z dásní, motání hlavy a další upozornění pro lékaře",
                icon = Icons.Filled.Healing,
                iconBg = AppColors.WarningAmberBg,
                iconTint = AppColors.WarningAmber,
                onClick = onOpenSymptoms
            )
        }
        item {
            MoreMenuItem(
                title = "Přehled potravin (offline)",
                subtitle = "České potraviny, vitamín K a interakce – funguje i bez internetu",
                icon = Icons.Filled.MenuBook,
                iconBg = AppColors.SafeGreenBg,
                iconTint = AppColors.SafeGreen,
                onClick = onOpenCatalog
            )
        }
        item {
            MoreMenuItem(
                title = "Nastavení a API klíč",
                subtitle = "Týdenní dávky warfarinu, cílové INR, připomínky, velké písmo a AI",
                icon = Icons.Filled.Settings,
                iconBg = AppColors.PrimarySoft,
                iconTint = AppColors.Primary,
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun MoreMenuItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    WarmCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(28.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = AppColors.OnSurfaceMuted
            )
        }
    }
}
