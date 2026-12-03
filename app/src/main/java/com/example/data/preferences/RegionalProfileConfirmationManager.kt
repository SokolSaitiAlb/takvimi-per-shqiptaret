package com.example.data.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Phase 3.21 — additive persistence for regional-profile proposal decisions.
 *
 * This is a NEW, separate preferences store. It does not rename, remove, reinterpret or
 * migrate any existing key, and it does not touch the frozen `location_settings` or the
 * existing `prayer_settings` schemas. It only records enough state to distinguish a
 * presented-but-undecided (pending) proposal from accepted / rejected / deferred ones, so
 * process death and restart never re-show a resolved proposal nor silently activate one.
 */
private const val TAG = "RegionalProfileConfirm"

/**
 * Corruption handler: if the confirmation store file is unreadable, log the corruption and recreate
 * an EMPTY store. This makes recovery observable (it is logged) but it CANNOT reconstruct lost
 * decisions — a corrupted/recovered store starts with no decided regions. This is a defensive
 * observability measure, not a fix for the Phase 3.26 D1 loss (whose root cause is not established).
 */
private val regionalConfirmationCorruptionHandler = ReplaceFileCorruptionHandler<Preferences> { ex ->
    Log.e(TAG, "regional_profile_confirmation corrupted; recreating empty store (decisions lost)", ex)
    emptyPreferences()
}

val Context.regionalProfileConfirmationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "regional_profile_confirmation",
    corruptionHandler = regionalConfirmationCorruptionHandler
)

/** The explicit user decision recorded for a regional proposal. */
enum class RegionalProfileDecision { ACCEPTED, REJECTED, DEFERRED }

data class RegionalProfileConfirmationState(
    /** Region key of the proposal most recently presented to the user (pending if undecided). */
    val presentedRegionKey: String? = null,
    /** Region keys the user has already decided; never auto-proposed again. */
    val decidedRegionKeys: Set<String> = emptySet(),
    val lastDecision: RegionalProfileDecision? = null,
    val acceptedProfileId: String? = null,
    val decidedAtMillis: Long = 0L
)

class RegionalProfileConfirmationManager(private val context: Context) {
    companion object {
        val PRESENTED_REGION_KEY = stringPreferencesKey("presentedRegionKey")
        val DECIDED_REGION_KEYS = stringSetPreferencesKey("decidedRegionKeys")
        val LAST_DECISION = stringPreferencesKey("lastDecision")
        val ACCEPTED_PROFILE_ID = stringPreferencesKey("acceptedProfileId")
        val DECIDED_AT_MILLIS = longPreferencesKey("decidedAtMillis")
    }

    val stateFlow: Flow<RegionalProfileConfirmationState> =
        context.regionalProfileConfirmationDataStore.data.map { preferences ->
            RegionalProfileConfirmationState(
                presentedRegionKey = preferences[PRESENTED_REGION_KEY],
                decidedRegionKeys = preferences[DECIDED_REGION_KEYS] ?: emptySet(),
                lastDecision = preferences[LAST_DECISION]?.let {
                    runCatching { RegionalProfileDecision.valueOf(it) }.getOrNull()
                },
                acceptedProfileId = preferences[ACCEPTED_PROFILE_ID],
                decidedAtMillis = preferences[DECIDED_AT_MILLIS] ?: 0L
            )
        }

    /** Records that a proposal for [regionKey] was shown, without implying any decision. */
    suspend fun markPresented(regionKey: String) {
        Log.d(TAG, "markPresented start: $regionKey")
        context.regionalProfileConfirmationDataStore.edit { preferences ->
            preferences[PRESENTED_REGION_KEY] = regionKey
        }
        Log.d(TAG, "markPresented complete: $regionKey")
    }

    /**
     * Records an explicit decision. Only an ACCEPTED decision stores an accepted profile id;
     * rejection/deferral never fabricate or activate a profile.
     */
    suspend fun recordDecision(
        regionKey: String,
        decision: RegionalProfileDecision,
        acceptedProfileId: String? = null
    ) {
        Log.d(TAG, "recordDecision start: $regionKey -> $decision")
        context.regionalProfileConfirmationDataStore.edit { preferences ->
            preferences[DECIDED_REGION_KEYS] =
                (preferences[DECIDED_REGION_KEYS] ?: emptySet()) + regionKey
            preferences[LAST_DECISION] = decision.name
            preferences[DECIDED_AT_MILLIS] = System.currentTimeMillis()
            if (decision == RegionalProfileDecision.ACCEPTED && acceptedProfileId != null) {
                preferences[ACCEPTED_PROFILE_ID] = acceptedProfileId
            }
        }
        val decided = context.regionalProfileConfirmationDataStore.data.map { it[DECIDED_REGION_KEYS] ?: emptySet() }.first()
        Log.d(TAG, "recordDecision complete: $regionKey -> $decision; decidedKeys=$decided")
    }
}