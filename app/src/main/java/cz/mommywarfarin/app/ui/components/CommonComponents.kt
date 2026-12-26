package cz.mommywarfarin.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.mommywarfarin.app.ui.theme.AppColors

@Composable
fun WarmCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AppColors.Surface,
    borderColor: Color = AppColors.Outline,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(modifier = Modifier.padding(18.dp)) {
            content()
        }
    }
}

data class RiskBadgeStyle(
    val label: String,
    val textColor: Color,
    val bgColor: Color,
    val icon: ImageVector
)

fun riskStyleFor(riskLevel: String): RiskBadgeStyle = when (riskLevel.uppercase()) {
    "INTERACTION" -> RiskBadgeStyle(
        label = "Pozor – interakce!",
        textColor = AppColors.DangerRed,
        bgColor = AppColors.DangerRedBg,
        icon = Icons.Filled.Warning
    )
    "HIGH" -> RiskBadgeStyle(
        label = "Vysoký vit. K",
        textColor = AppColors.DangerRed,
        bgColor = AppColors.DangerRedBg,
        icon = Icons.Filled.Warning
    )
    "MEDIUM" -> RiskBadgeStyle(
        label = "Střední vit. K",
        textColor = AppColors.WarningAmber,
        bgColor = AppColors.WarningAmberBg,
        icon = Icons.Filled.Info
    )
    else -> RiskBadgeStyle(
        label = "Nízký vit. K",
        textColor = AppColors.SafeGreen,
        bgColor = AppColors.SafeGreenBg,
        icon = Icons.Filled.CheckCircle
    )
}

@Composable
fun RiskBadge(riskLevel: String, modifier: Modifier = Modifier) {
    val style = riskStyleFor(riskLevel)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(style.bgColor)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = style.textColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = style.label,
            style = MaterialTheme.typography.labelMedium,
            color = style.textColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TabletPillVisual(isBlue3Mg: Boolean) {
    val pillColor = if (isBlue3Mg) AppColors.BlueTablet else AppColors.PinkTablet
    val label = if (isBlue3Mg) "3 mg" else "5 mg"
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(pillColor.copy(alpha = 0.18f))
                .border(2.5.dp, pillColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(2.dp)
                    .background(pillColor)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (isBlue3Mg) "$label (modrá)" else "$label (růžová)",
            style = MaterialTheme.typography.bodyMedium,
            color = pillColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun InfoBanner(
    text: String,
    icon: ImageVector = Icons.Filled.Info,
    bgColor: Color = AppColors.InfoBlueBg,
    contentColor: Color = AppColors.InfoBlue,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .padding(top = 2.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor
        )
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.OnSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.OnSurfaceMuted
            )
        }
    }
}
