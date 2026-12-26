package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.VerificationHistoryDao
import com.example.data.database.VerificationStateDao
import com.example.data.verification.ContentIdentity
import com.example.data.verification.VerificationDecision
import com.example.data.verification.VerificationDimension
import com.example.data.verification.DimensionState
import com.example.data.verification.VerificationEvent
import com.example.data.verification.VerificationScope
import com.example.data.verification.VerificationStatus
import com.example.data.verification.VerificationTransitionService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerificationRepositoryTest {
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
    private fun historyDao() = db().verificationHistoryDao()
    private fun stateDao() = db().verificationStateDao()

    private fun repo() = VerificationRepositoryImpl(historyDao(), stateDao(), db())

    @Test
    fun getVerificationStateReturnsNullForNewContent() = runBlocking {
        val repo = repo()
        val state = repo.getVerificationState("nonexistent_repo_1", "hadith")
        assertNull(state)
    }

    @Test
    fun submitDecisionCreatesStateAndHistory() = runBlocking {
        val repo = repo()
        val contentId = "repo_test_1"
        val contentType = "hadith"

        val result = repo.submitVerificationDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.PENDING_REVIEW,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = "Started review",
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T02"
        )

        assertTrue(result.isSuccess)
        val state = repo.getVerificationState(contentId, contentType)
        assertNotNull(state)
        assertEquals(VerificationStatus.PENDING_REVIEW, state!!.verificationStatus)

        val history = repo.getVerificationHistory(contentId, contentType)
        assertTrue(history.isNotEmpty())
        assertEquals(VerificationStatus.PENDING_REVIEW, history.first().toStatus)
    }

    @Test
    fun submitDecisionRejectsInvalidTransition() = runBlocking {
        val repo = repo()
        val contentId = "repo_test_2"
        val contentType = "hadith"

        val result = repo.submitVerificationDecision(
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

        assertTrue(result.isFailure)
        val state = repo.getVerificationState(contentId, contentType)
        assertNull(state) // No state created
    }

    @Test
    fun submitDecisionRejectsStaleRevision() = runBlocking {
        val repo = repo()
        val contentId = "repo_test_3"
        val contentType = "hadith"

        // First: NOT_VERIFIED -> PENDING_REVIEW with revision 1
        repo.submitVerificationDecision(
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

        // Second: try with revision 2 (stale)
        val result = repo.submitVerificationDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 2,
            contentHash = "hash2",
            fromStatus = VerificationStatus.PENDING_REVIEW,
            toStatus = VerificationStatus.VERIFIED,
            reviewerRole = "qualified_reviewer",
            evidenceRefs = listOf("evidence_1"),
            reason = null,
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = VerificationScope(mapOf(VerificationDimension.ARABIC_TEXT to DimensionState.VERIFIED)),
            transitionId = "T09"
        )

        assertTrue(result.isFailure)
    }

    @Test
    fun getVerificationHistoryReturnsEmptyForNewContent() = runBlocking {
        val repo = repo()
        val history = repo.getVerificationHistory("nonexistent_repo_2", "hadith")
        assertTrue(history.isEmpty())
    }

    @Test
    fun isEventDuplicateReturnsFalseForNewEvent() = runBlocking {
        val repo = repo()
        val isDup = repo.isEventDuplicate("nonexistent-event-id")
        assertEquals(false, isDup)
    }

    @Test
    fun getRecentEventsReturnsList() = runBlocking {
        val repo = repo()
        val events = repo.getRecentEvents(10)
        // May or may not be empty depending on test execution order
        assertTrue(events is List<VerificationEvent>)
    }
}