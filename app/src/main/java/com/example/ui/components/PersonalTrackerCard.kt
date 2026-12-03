package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.models.DailyPrayerState
import com.example.data.models.PrayerStatus
import com.example.data.models.PrayerType
import com.example.ui.theme.PersonalTrackerColors

@Composable
fun PersonalTrackerCard(
    dailyPrayerState: DailyPrayerState,
    onPrayerNodeClick: (PrayerType) -> Unit,
    onViewTrackerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("personal_tracker_section")
    ) {
        // Section Header Title
        Text(
            text = "Personal Tracker",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = PersonalTrackerColors.PrimaryText,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Main Card Container
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PersonalTrackerColors.CardBorder, RoundedCornerShape(16.dp))
                .testTag("personal_tracker_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PersonalTrackerColors.CardBackground)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp, horizontal = 16.dp)
            ) {
                // 5 Connected Prayer Nodes with Active Silhouette Indicator
                PrayerNodesRow(
                    prayers = dailyPrayerState.prayers,
                    activePrayer = dailyPrayerState.activePrayer,
                    onPrayerNodeClick = onPrayerNodeClick,
                    onViewTrackerClick = onViewTrackerClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Divider Line
                HorizontalDivider(
                    thickness = 1.dp,
                    color = PersonalTrackerColors.DividerLine
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Row: Right-aligned View Tracker Button with Calendar Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onViewTrackerClick() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("personal_tracker_view_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF2A2A30),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Calendar",
                                    tint = PersonalTrackerColors.PrimaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "View Tracker",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = PersonalTrackerColors.PrimaryText,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerNodesRow(
    prayers: Map<PrayerType, PrayerStatus>,
    activePrayer: PrayerType,
    onPrayerNodeClick: (PrayerType) -> Unit,
    onViewTrackerClick: () -> Unit
) {
    val prayerTypes = PrayerType.values()

    Column(modifier = Modifier.fillMaxWidth()) {
        // Nodes Container with Horizontal Connecting Line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            contentAlignment = Alignment.Center
        ) {
            // Horizontal Line Connector
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(2.dp)
                    .background(PersonalTrackerColors.ConnectorLine)
            )

            // 5 Nodes Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                prayerTypes.forEach { prayerType ->
                    val status = prayers[prayerType] ?: PrayerStatus.UNMARKED
                    PrayerNodeCircle(
                        status = status,
                        onClick = { onPrayerNodeClick(prayerType) },
                        testTag = "prayer_node_${prayerType.name.lowercase()}"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Labels & Active Indicator Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            prayerTypes.forEach { prayerType ->
                val isActive = prayerType == activePrayer
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onViewTrackerClick() }
                        .testTag("personal_tracker_${prayerType.name.lowercase()}")
                ) {
                    // Active Mosque/Praying Silhouette Indicator (Floating above label if active)
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isActive) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_praying_silhouette),
                                contentDescription = "Active Prayer Indicator",
                                colorFilter = ColorFilter.tint(PersonalTrackerColors.ActiveIndicator),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Text(
                        text = prayerType.displayName,
                        fontSize = 14.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) PersonalTrackerColors.PrimaryText else PersonalTrackerColors.SecondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerNodeCircle(
    status: PrayerStatus,
    onClick: () -> Unit,
    testTag: String
) {
    val (bgColor, borderColor, icon, iconColor) = when (status) {
        PrayerStatus.UNMARKED -> Quadruple(
            PersonalTrackerColors.UnmarkedBg,
            PersonalTrackerColors.UnmarkedBorder,
            Icons.Default.Check,
            PersonalTrackerColors.UnmarkedIcon
        )
        PrayerStatus.PRAYED_ON_TIME -> Quadruple(
            PersonalTrackerColors.OnTimeBg,
            PersonalTrackerColors.OnTimeBorder,
            Icons.Default.Check,
            Color.White
        )
        PrayerStatus.PRAYED_LATE -> Quadruple(
            PersonalTrackerColors.LateBg,
            PersonalTrackerColors.LateBorder,
            Icons.Default.Schedule,
            Color.White
        )
        PrayerStatus.MISSED -> Quadruple(
            PersonalTrackerColors.MissedBg,
            PersonalTrackerColors.MissedBorder,
            Icons.Default.Close,
            Color.White
        )
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = status.name,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

// ==========================================
// PREVIEW FUNCTIONS FOR ALL VISUAL STATES
// ==========================================

@Preview(name = "Personal Tracker - All Unmarked")
@Composable
fun PreviewPersonalTrackerCardUnmarked() {
    Surface(color = Color(0xFF0D0D0F), modifier = Modifier.padding(16.dp)) {
        PersonalTrackerCard(
            dailyPrayerState = DailyPrayerState(
                activePrayer = PrayerType.FAJR
            ),
            onPrayerNodeClick = {},
            onViewTrackerClick = {}
        )
    }
}

@Preview(name = "Personal Tracker - Mixed Statuses")
@Composable
fun PreviewPersonalTrackerCardMixed() {
    Surface(color = Color(0xFF0D0D0F), modifier = Modifier.padding(16.dp)) {
        PersonalTrackerCard(
            dailyPrayerState = DailyPrayerState(
                prayers = mapOf(
                    PrayerType.FAJR to PrayerStatus.PRAYED_ON_TIME,
                    PrayerType.DHUHR to PrayerStatus.PRAYED_ON_TIME,
                    PrayerType.ASR to PrayerStatus.PRAYED_LATE,
                    PrayerType.MAGHRIB to PrayerStatus.MISSED,
                    PrayerType.ISHA to PrayerStatus.UNMARKED
                ),
                activePrayer = PrayerType.ISHA
            ),
            onPrayerNodeClick = {},
            onViewTrackerClick = {}
        )
    }
}

@Preview(name = "Choose Prayer Status Dialog")
@Composable
fun PreviewPrayerStatusDialog() {
    Surface(color = Color(0xFF0D0D0F), modifier = Modifier.fillMaxSize()) {
        PrayerStatusDialog(
            onStatusSelected = {},
            onDismissRequest = {}
        )
    }
}
