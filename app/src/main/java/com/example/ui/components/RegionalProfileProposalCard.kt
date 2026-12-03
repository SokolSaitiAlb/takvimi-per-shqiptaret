package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.profiles.RegionalProfileProposal
import com.example.engine.profiles.RegionalProfileVerificationStatus

/**
 * Phase 3.21 — regional-profile proposal surface, integrated into the existing
 * calculation-method / settings experience (no new onboarding flow).
 *
 * Clearly separates the ACTIVE calculation method from the PROPOSED regional profile and
 * its verification status. An UNVERIFIED profile is labelled as unverified, explains that
 * it cannot be activated as an official regional profile, and offers NO acceptance action.
 * Accept / reject / defer are always explicit user actions.
 */
@Composable
fun RegionalProfileProposalCard(
    proposal: RegionalProfileProposal,
    activeMethodName: String,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onDefer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = proposal.detectedProfile
    val isVerified = profile.verificationStatus == RegionalProfileVerificationStatus.VERIFIED

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("regional_profile_proposal_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.regional_proposal_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.regional_proposal_reason, profile.regionName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            // Proposed profile + verification status (distinct from the active method).
            Text(
                text = stringResource(R.string.regional_proposal_detected),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = profile.displayName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("regional_proposal_detected_name")
            )
            Text(
                text = if (isVerified) {
                    stringResource(R.string.regional_proposal_status_verified)
                } else {
                    stringResource(R.string.regional_proposal_status_unverified)
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("regional_proposal_status")
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isVerified) {
                    stringResource(R.string.regional_proposal_verified_note)
                } else {
                    stringResource(R.string.regional_proposal_unverified_note)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("regional_proposal_verification_note")
            )

            Spacer(Modifier.height(12.dp))
            // The currently active calculation method is shown separately and is never
            // replaced by detection alone.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.regional_proposal_active_method),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = activeMethodName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("regional_proposal_active_method_value")
                )
            }

            Spacer(Modifier.height(14.dp))
            // Explicit decisions. Acceptance is offered ONLY for a verified profile.
            if (isVerified) {
                Button(
                    onClick = onAccept,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("regional_proposal_accept"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(stringResource(R.string.regional_proposal_accept))
                }
                Spacer(Modifier.height(8.dp))
            }
            OutlinedButton(
                onClick = onReject,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regional_proposal_reject")
            ) {
                Text(stringResource(R.string.regional_proposal_reject))
            }
            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = onDefer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regional_proposal_defer")
            ) {
                Text(stringResource(R.string.regional_proposal_defer))
            }
        }
    }
}