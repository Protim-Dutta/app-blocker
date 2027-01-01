package com.appblocker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appblocker.data.MonthlyStats
import com.appblocker.ui.theme.CharcoalBg
import com.appblocker.ui.theme.SurfaceBorder
import com.appblocker.ui.theme.SurfaceCard
import com.appblocker.ui.theme.TealAccent
import com.appblocker.ui.theme.TealBorder
import com.appblocker.ui.theme.TealContainer
import com.appblocker.ui.theme.TextPrimary
import com.appblocker.ui.theme.TextSecondary
import com.appblocker.ui.theme.WarningAmber
import com.appblocker.ui.theme.WarningBg
import com.appblocker.ui.theme.WarningBorder
import com.appblocker.util.GuiltMessages
import com.appblocker.util.TimeFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MonthlyReportScreen(
    stats: MonthlyStats,
    totalSavedMillis: Long,
    activeBlockedCount: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hoursSaved = (totalSavedMillis / 3_600_000L).toInt().coerceAtLeast(0)
    val monthLabel = formatMonthLabel(stats.monthKey)
    val reportMessage = GuiltMessages.monthlyReportMessage(hoursSaved)
    val unblockedEarly = stats.unblockCount > 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Top bar with Back arrow
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Column {
                Text(
                    text = "Monthly Report",
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = monthLabel,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Main guilt/perspective card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(TealContainer.copy(alpha = 0.6f))
                .border(1.dp, TealBorder, RoundedCornerShape(18.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = TealAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "TIME RECLAIMED",
                    color = TealAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }

            Text(
                text = reportMessage,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 23.sp
            )
        }

        // Early unblock warning banner (shown only if the user gave in this month)
        if (unblockedEarly) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(WarningBg)
                    .border(1.dp, WarningBorder, RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "SLIP-UP DETECTED",
                        color = WarningAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }

                Text(
                    text = GuiltMessages.EARLY_UNBLOCK_MONTH_MESSAGE,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp
                )

                val lastUnblock = stats.lastUnblockMillis
                if (lastUnblock != null) {
                    val dateStr = SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(lastUnblock))
                    Text(
                        text = "Unblocked ${stats.unblockCount}× this month • Last: $dateStr",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = Color(0xFF06201D)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Start again",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Stats grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                icon = Icons.Rounded.Timer,
                label = "Time blocked",
                value = TimeFormatter.formatHumanDuration(totalSavedMillis),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = Icons.Rounded.Lock,
                label = "Active blocks",
                value = activeBlockedCount.toString(),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                icon = Icons.Rounded.WarningAmber,
                label = "Early unblocks",
                value = stats.unblockCount.toString(),
                valueColor = if (unblockedEarly) WarningAmber else TealAccent,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = Icons.Rounded.BarChart,
                label = "Hours saved",
                value = "${hoursSaved}h",
                valueColor = TealAccent,
                modifier = Modifier.weight(1f)
            )
        }

        if (totalSavedMillis == 0L && stats.unblockCount == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceCard)
                    .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Block an app to start building this month's report.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(1.dp, SurfaceBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        Text(
            text = value,
            color = valueColor,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

private fun formatMonthLabel(monthKey: String): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val date = parser.parse(monthKey) ?: return monthKey
        SimpleDateFormat("MMMM yyyy", Locale.US).format(date)
    }.getOrDefault(monthKey)
}
