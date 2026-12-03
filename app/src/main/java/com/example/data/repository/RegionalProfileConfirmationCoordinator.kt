package com.example.data.repository

import com.example.data.preferences.RegionalProfileConfirmationManager
import com.example.data.preferences.RegionalProfileDecision
import com.example.engine.profiles.RegionalPrayerConfigurationResolver
import com.example.engine.profiles.RegionalPrayerProfile
import com.example.engine.profiles.RegionalProfileProposal
import com.example.engine.profiles.RegionalProfileVerificationStatus
import kotlinx.coroutines.flow.first

/**
 * Phase 3.21 — integrates the Phase 3.17 [RegionalPrayerConfigurationResolver] into the
 * application flow without activating any calculation parameter.
 *
 * Contract:
 * - Detection only reads a validated Ready location snapshot; Loading/Unavailable never
 *   produces a proposal (Phase 3.20 readiness is never bypassed).
 * - A proposal is surfaced only for an eligible region change that has not already been
 *   presented or decided. Restarting in the same region never re-proposes.
 * - Accepting is only possible for an explicitly VERIFIED profile and only records the
 *   confirmed selection. The Phase 3.17 resolver ships no verified profiles and no
 *   calculation parameters, and this phase does not authorize activating new parameters,
 *   so acceptance never writes prayer preferences, angles, Asr, Imsak, corrections, or the
 *   location mode. UNVERIFIED profiles can never be accepted or become verified.
 * - Reject/defer record state and leave every existing preference untouched.
 */
class RegionalProfileConfirmationCoordinator(
    private val locationRepository: LocationRepository,
    private val confirmationManager: RegionalProfileConfirmationManager
) {

    /**
     * Returns the proposal that should currently be displayed, or `null`.
     * [existingPending] is the proposal already on screen (kept until the user decides).
     */
    suspend fun evaluate(
        existingPending: RegionalProfileProposal? = null
    ): RegionalProfileProposal? {
        if (!locationRepository.isReady) return null
        val settings = locationRepository.currentSnapshot?.settings ?: return null

        val proposal = RegionalPrayerConfigurationResolver.propose(
            countryCode = settings.country,
            locality = settings.locality ?: settings.city,
            municipality = settings.municipality,
            latitude = settings.latitude,
            longitude = settings.longitude,
            currentProfileId = settings.selectedProfileId
        )
        if (!proposal.requiresConfirmation) return null

        val key = regionKey(proposal.detectedProfile)
        val state = confirmationManager.stateFlow.first()
        if (key in state.decidedRegionKeys) {
            android.util.Log.d("RegionalProfileConfirm", "evaluate: suppressed (decided) $key")
            return null
        }
        if (existingPending != null && regionKey(existingPending.detectedProfile) == key) {
            return existingPending
        }
        if (key == state.presentedRegionKey) {
            android.util.Log.d("RegionalProfileConfirm", "evaluate: suppressed (presented) $key")
            return null
        }
        android.util.Log.d("RegionalProfileConfirm", "evaluate: proposing $key")
        return proposal
    }

    suspend fun markPresented(proposal: RegionalProfileProposal) {
        confirmationManager.markPresented(regionKey(proposal.detectedProfile))
    }

    /**
     * Explicit acceptance. Only an explicitly VERIFIED profile is eligible; the decision and
     * accepted profile id are recorded. No calculation parameter is activated by this phase.
     * Returns false (and records nothing) for any non-VERIFIED profile.
     */
    suspend fun accept(proposal: RegionalProfileProposal): Boolean {
        if (proposal.detectedProfile.verificationStatus != RegionalProfileVerificationStatus.VERIFIED) {
            return false
        }
        confirmationManager.recordDecision(
            regionKey(proposal.detectedProfile),
            RegionalProfileDecision.ACCEPTED,
            proposal.detectedProfile.id
        )
        return true
    }

    suspend fun reject(proposal: RegionalProfileProposal) {
        confirmationManager.recordDecision(
            regionKey(proposal.detectedProfile),
            RegionalProfileDecision.REJECTED
        )
    }

    suspend fun defer(proposal: RegionalProfileProposal) {
        confirmationManager.recordDecision(
            regionKey(proposal.detectedProfile),
            RegionalProfileDecision.DEFERRED
        )
    }

    companion object {
        /** Stable identity of a detected region, per the resolver's classification. */
        fun regionKey(profile: RegionalPrayerProfile): String =
            "${profile.id}|${profile.countryCode}"
    }
}