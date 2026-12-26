package com.example.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Displays the technical verification workflow status for religious content.
 *
 * IMPORTANT: This badge shows the TECHNICAL workflow status of the content
 * review process. It does NOT indicate religious authenticity, scholarly
 * approval, or publication authorization. A "VERIFIED" status means that
 * the content's applicable dimensions have been reviewed by a qualified
 * reviewer — it does NOT mean the content is religiously true or endorsed.
 *
 * Terminology is deliberately neutral to avoid implying religious approval.
 */
@Composable
fun VerificationStatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val (label, color, icon, description) = when (status) {
        "NOT_VERIFIED" -> StatusInfo(
            "Not verified",
            Color(0xFF757575), // Gray
            Icons.Default.Info,
            "Technical verification status: not yet reviewed"
        )
        "PENDING_REVIEW" -> StatusInfo(
            "Under review",
            Color(0xFF1976D2), // Blue
            Icons.Default.Info,
            "Technical verification status: review in progress"
        )
        "VERIFIED" -> StatusInfo(
            "Technically verified",
            Color(0xFF388E3C), // Green
            Icons.Default.CheckCircle,
            "Technical verification status: all applicable dimensions reviewed"
        )
        "DISPUTED" -> StatusInfo(
            "Disputed",
            Color(0xFFF57C00), // Orange
            Icons.Default.Warning,
            "Technical verification status: disputed — conflicting evidence"
        )
        "REJECTED" -> StatusInfo(
            "Review failed",
            Color(0xFFD32F2F), // Red
            Icons.Default.Warning,
            "Technical verification status: review failed"
        )
        "DEFERRED" -> StatusInfo(
            "Review deferred",
            Color(0xFF757575), // Gray
            Icons.Default.Info,
            "Technical verification status: review deferred"
        )
        else -> StatusInfo(
            "Unknown status",
            Color(0xFF757575), // Gray
            Icons.Default.Info,
            "Technical verification status: unknown"
        )
    }

    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.15f),
        modifier = modifier.semantics {
            contentDescription = description
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = color
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = color
            )
        }
    }
}

private data class StatusInfo<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)