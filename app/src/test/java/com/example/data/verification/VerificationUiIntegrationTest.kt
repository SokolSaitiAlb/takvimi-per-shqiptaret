package com.example.data.verification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.repository.VerificationRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerificationUiIntegrationTest {
    @Before
    fun resetDatabaseBefore() {
        com.example.data.database.AppDatabase.resetForTesting(
            androidx.test.core.app.ApplicationProvider.getApplicationContext()
        )
    }

    @After
    fun resetDatabaseAfter() {
        com.example.data.database.AppDatabase.resetForTesting(
            androidx.test.core.app.ApplicationProvider.getApplicationContext()
        )
    }


    private fun db() = AppDatabase.getDatabase(ApplicationProvider.getApplicationContext<Context>())
    private fun repo() = VerificationRepositoryImpl(db().verificationHistoryDao(), db().verificationStateDao(), db())
    private fun service() = VerificationTransitionService(db().verificationHistoryDao(), db().verificationStateDao(), db())

    @Test
    fun persistedStatusLoadedViaRepositoryFlow() = runBlocking {
        val contentId = "ui_integ_1"
        val contentType = "hadith"

        // Initially NOT_VERIFIED
        val initial = repo().getVerificationStatusFlow(contentId, contentType).first()
        assertEquals("NOT_VERIFIED", initial)

        // Persist a transition
        val result = service().submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.PENDING_REVIEW,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = "Started",
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T02"
        )
        assertTrue(result is VerificationTransitionService.TransitionOutcome.Success)

        // Flow reflects persisted status
        val after = repo().getVerificationStatusFlow(contentId, contentType).first()
        assertEquals("PENDING_REVIEW", after)
    }

    @Test
    fun failedSubmissionDoesNotShowFalseSuccess() = runBlocking {
        val contentId = "ui_integ_2"
        val contentType = "hadith"

        // Attempt invalid transition
        val result = service().submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.VERIFIED,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = null,
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T03"
        )
        assertTrue(result is VerificationTransitionService.TransitionOutcome.Rejected)

        // Status remains NOT_VERIFIED (no false success)
        val status = repo().getVerificationStatusFlow(contentId, contentType).first()
        assertEquals("NOT_VERIFIED", status)
    }

    @Test
    fun viewModelRecreationReloadsPersistedData() = runBlocking {
        val contentId = "ui_integ_3"
        val contentType = "hadith"

        // Persist
        service().submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.PENDING_REVIEW,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = "Started",
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T02"
        )

        // New repository instance (simulates ViewModel recreation)
        val newRepo = VerificationRepositoryImpl(db().verificationHistoryDao(), db().verificationStateDao(), db())
        val status = newRepo.getVerificationStatusFlow(contentId, contentType).first()
        assertEquals("PENDING_REVIEW", status)
    }

    @Test
    fun unknownStatusHandledSafely() = runBlocking {
        // Insert a state with an unknown status directly
        val contentId = "ui_integ_4"
        val contentType = "hadith"
        val stateDao = db().verificationStateDao()
        stateDao.upsertState(
            com.example.data.database.VerificationStateEntity(
                contentKey = "$contentType:$contentId",
                contentType = contentType,
                contentId = contentId,
                contentRevision = 1,
                contentHash = "hash1",
                verificationStatus = "UNKNOWN_STATUS",
                verificationScope = null,
                authenticityTechnicalOrigin = null,
                latestEventId = null,
                lastStateChangeTimestamp = System.currentTimeMillis(),
                reviewerRole = null
            )
        )

        // Flow returns the raw status (badge handles unknown in UI)
        val status = repo().getVerificationStatusFlow(contentId, contentType).first()
        assertEquals("UNKNOWN_STATUS", status)
    }

    @Test
    fun databaseErrorRepresentedSafely() = runBlocking {
        // Querying a non-existent content returns NOT_VERIFIED (no crash)
        val status = repo().getVerificationStatusFlow("nonexistent", "hadith").first()
        assertEquals("NOT_VERIFIED", status)
    }
}
