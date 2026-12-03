package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.models.PrayerStatus
import com.example.ui.theme.PersonalTrackerColors

@Composable
fun PrayerStatusDialog(
    onStatusSelected: (PrayerStatus) -> Unit,
    onDismissRequest: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .wrapContentHeight()
                .border(1.dp, PersonalTrackerColors.CardBorder, RoundedCornerShape(20.dp))
                .testTag("prayer_status_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = PersonalTrackerColors.CardBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Choose Prayer Status",
                    color = PersonalTrackerColors.PrimaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // 1. Prayed On-Time Button (Green)
                StatusOptionButton(
                    text = "Prayed On-Time",
                    backgroundColor = PersonalTrackerColors.OnTimeBg,
                    borderColor = PersonalTrackerColors.OnTimeBorder,
                    textColor = PersonalTrackerColors.OnTimeText,
                    onClick = { onStatusSelected(PrayerStatus.PRAYED_ON_TIME) },
                    testTag = "status_prayed_ontime_button"
                )

                // 2. Prayed Late Button (Gold / Brown)
                StatusOptionButton(
                    text = "Prayed Late",
                    backgroundColor = PersonalTrackerColors.LateBg,
                    borderColor = PersonalTrackerColors.LateBorder,
                    textColor = PersonalTrackerColors.LateText,
                    onClick = { onStatusSelected(PrayerStatus.PRAYED_LATE) },
                    testTag = "status_prayed_late_button"
                )

                // 3. Missed Button (Dark Red)
                StatusOptionButton(
                    text = "Missed",
                    backgroundColor = PersonalTrackerColors.MissedBg,
                    borderColor = PersonalTrackerColors.MissedBorder,
                    textColor = PersonalTrackerColors.MissedText,
                    onClick = { onStatusSelected(PrayerStatus.MISSED) },
                    testTag = "status_missed_button"
                )
            }
        }
    }
}

@Composable
private fun StatusOptionButton(
    text: String,
    backgroundColor: Color,
    borderColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = textColor
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
