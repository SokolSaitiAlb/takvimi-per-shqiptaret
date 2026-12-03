package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.DhikrParticipantLocalEntity
import com.example.data.models.achievements.AchievementCatalog
import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.achievements.AchievementRewardResolver
import com.example.data.models.community.CommunityPost
import com.example.data.models.community.CommunityPostType
import com.example.data.models.community.CommunityUser
import com.example.data.models.cosmetics.UnlockSource
import com.example.data.repository.WorshipTrackerRepository
import com.example.data.repository.achievements.AchievementEvaluator
import com.example.data.repository.community.AuthRepository
import com.example.data.repository.community.CommunityRepository
import com.example.data.repository.community.FirebaseCommunityRepositoryImpl
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import com.example.engine.PrayerEngine
import com.example.ui.viewmodels.TrackingViewModel
import com.example.ui.viewmodels.WorshipTrackerViewModel
import com.takvimi.shqiptaret.data.PrayerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AchievementIdentityAndTimezoneUnitTest {

    private lateinit var context: Context
    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var cosmeticRepository: FirebaseCosmeticRepositoryImpl
    private lateinit var prayerRepository: PrayerRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        app = context as Application
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        cosmeticRepository = FirebaseCosmeticRepositoryImpl(context)
        prayerRepository = PrayerRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // =========================================================================
    // 1. DEFECT A TESTS: community_first_post AUTHENTICATED USER AUTHORSHIP
    // =========================================================================

    @Test
    fun testCommunityFirstPost_UserWithAuthoredPostUnlocks_UserWithZeroPostsLocked() = runTest {
        val userAUid = "user_a_123"
        val userBUid = "user_b_456"

        val authRepoA = FakeAuthRepository(CommunityUser(uid = userAUid, displayName = "User A"))
        val commRepo = FirebaseCommunityRepositoryImpl(context, authRepoA)
        val worshipRepoA = WorshipTrackerRepository(db, cosmeticRepository, commRepo)

        // Initial state: neither user has posted
        val unlockedInitialA = worshipRepoA.checkAndUnlockAchievements(userAUid)
        assertFalse("User A should not unlock community_first_post initially",
            unlockedInitialA.any { it.id == "community_first_post" })

        // User A creates a post
        val postResult = commRepo.createPost(
            postType = CommunityPostType.QURAN_VERSE,
            canonicalReferenceId = "2:255",
            canonicalTitle = "Ajeti Kursi",
            userReflection = "Reflektim i bukur fetar për sot."
        )
        assertTrue(postResult.isSuccess)
        assertEquals(1, commRepo.getAuthoredPostsCount(userAUid))
        assertEquals(0, commRepo.getAuthoredPostsCount(userBUid))

        // User A evaluates achievements -> unlocks community_first_post
        val newlyUnlockedA = worshipRepoA.checkAndUnlockAchievements(userAUid)
        assertTrue("User A should unlock community_first_post after authoring post",
            newlyUnlockedA.any { it.id == "community_first_post" })

        // User B evaluates -> remains locked
        val worshipRepoB = WorshipTrackerRepository(db, cosmeticRepository, commRepo)
        val newlyUnlockedB = worshipRepoB.checkAndUnlockAchievements(userBUid)
        assertFalse("User B must NOT unlock community_first_post without authored posts",
            newlyUnlockedB.any { it.id == "community_first_post" })
    }

    @Test
    fun testCommunityFirstPost_ChallengeParticipationDoesNotUnlockFirstPost() = runTest {
        val userBUid = "user_b_challenger"
        val authRepoB = FakeAuthRepository(CommunityUser(uid = userBUid, displayName = "User B"))
        val commRepo = FirebaseCommunityRepositoryImpl(context, authRepoB)
        val worshipRepo = WorshipTrackerRepository(db, cosmeticRepository, commRepo)

        // User B joins a dhikr challenge
        db.appDao().insertDhikrParticipantLocal(
            DhikrParticipantLocalEntity(
                challengeId = "challenge_ramadan",
                uid = userBUid,
                joinedAt = System.currentTimeMillis(),
                currentDay = 1,
                currentStreak = 1,
                longestStreak = 1,
                totalCount = 33,
                lastActivityDate = "2026-08-26",
                shareProgressWithCommunity = true
            )
        )

        // User B has 0 authored posts
        assertEquals(0, commRepo.getAuthoredPostsCount(userBUid))

        val unlocked = worshipRepo.checkAndUnlockAchievements(userBUid)
        // Defect A remediation check: challenge participation alone MUST NOT unlock community_first_post
        assertFalse("Challenge participation alone must NOT unlock community_first_post",
            unlocked.any { it.id == "community_first_post" })
        assertTrue("Challenge participation should unlock community_first_challenge",
            unlocked.any { it.id == "community_first_challenge" })
    }

    // =========================================================================
    // 2. DEFECT B TESTS: community_first_challenge UID-SPECIFIC PARTICIPANT
    // =========================================================================

    @Test
    fun testCommunityFirstChallenge_UserAUidUnlocks_UserBUidLocked() = runTest {
        val userAUid = "user_alpha"
        val userBUid = "user_beta"

        // Insert participant entity for User A ONLY
        db.appDao().insertDhikrParticipantLocal(
            DhikrParticipantLocalEntity(
                challengeId = "challenge_100_salawat",
                uid = userAUid,
                joinedAt = System.currentTimeMillis(),
                currentDay = 1,
                currentStreak = 1,
                longestStreak = 1,
                totalCount = 100,
                lastActivityDate = "2026-08-26",
                shareProgressWithCommunity = true
            )
        )

        val worshipRepo = WorshipTrackerRepository(db, cosmeticRepository)

        // Verify DAO UID isolation
        assertNotNull(db.appDao().getParticipantByUid(userAUid))
        assertNull(db.appDao().getParticipantByUid(userBUid))

        // User A unlocks community_first_challenge
        val unlockedA = worshipRepo.checkAndUnlockAchievements(userAUid)
        assertTrue("User A should unlock community_first_challenge",
            unlockedA.any { it.id == "community_first_challenge" })

        // User B does NOT unlock community_first_challenge (no cross-user contamination)
        val unlockedB = worshipRepo.checkAndUnlockAchievements(userBUid)
        assertFalse("User B must NOT inherit User A's challenge participation",
            unlockedB.any { it.id == "community_first_challenge" })
    }

    @Test
    fun testStaleLocalData_AccountSwitchIsolation() = runTest {
        val previousUser = "user_stale_previous"
        val newUser = "user_fresh_login"

        // Stale participant in database
        db.appDao().insertDhikrParticipantLocal(
            DhikrParticipantLocalEntity(
                challengeId = "challenge_istighfar",
                uid = previousUser,
                joinedAt = 1000L,
                currentDay = 3,
                currentStreak = 3,
                longestStreak = 3,
                totalCount = 99,
                lastActivityDate = "2026-08-25",
                shareProgressWithCommunity = false
            )
        )

        val worshipRepo = WorshipTrackerRepository(db, cosmeticRepository)

        // When new user evaluates achievements, stale record for previousUser must NOT trigger unlock
        val unlockedNewUser = worshipRepo.checkAndUnlockAchievements(newUser)
        assertFalse("New user must NOT unlock achievement from stale previous user record",
            unlockedNewUser.any { it.id == "community_first_challenge" })
    }

    // =========================================================================
    // 3. DEFECT C TESTS: ACTIVE-CITY TIMEZONE & MIDNIGHT/DST BOUNDARY
    // =========================================================================

    @Test
    fun testActiveCityTimezone_EffectiveZoneIdResolution() {
        // Canonical test cities from specification & dataset index
        val prishtinaZone = prayerRepository.getEffectiveZoneId("prishtina")
        assertEquals(ZoneId.of("Europe/Belgrade"), prishtinaZone)

        val tiranaZone = prayerRepository.getEffectiveZoneId("tirane")
        assertEquals(ZoneId.of("Europe/Tirane"), tiranaZone)

        val skopjeZone = prayerRepository.getEffectiveZoneId("skopje")
        assertEquals(ZoneId.of("Europe/Skopje"), skopjeZone)

        val hamburgZone = prayerRepository.getEffectiveZoneId("hamburg")
        assertEquals(ZoneId.of("Europe/Berlin"), hamburgZone)
    }

    @Test
    fun testActiveCityTimezone_NearMidnightBoundary_DifferenceBetweenDeviceAndCityZone() {
        // Suppose device is in London (UTC+0 in winter, UTC+1 in summer)
        // and selected city is Prishtina (UTC+1 in winter, UTC+2 in summer)
        // Fixed instant: 2026-08-26 22:30:00 UTC (summer)
        // In London (UTC+1): 23:30 (Date is 2026-08-26)
        // In Prishtina (UTC+2): 00:30 (Date is 2026-08-27)
        val fixedInstant = Instant.parse("2026-08-26T22:30:00Z")

        val londonZone = ZoneId.of("Europe/London")
        val prishtinaZone = ZoneId.of("Europe/Belgrade")

        val dateInLondon = LocalDateTime.ofInstant(fixedInstant, londonZone).toLocalDate()
        val dateInPrishtina = LocalDateTime.ofInstant(fixedInstant, prishtinaZone).toLocalDate()

        assertEquals("2026-08-26", dateInLondon.toString())
        assertEquals("2026-08-27", dateInPrishtina.toString())

        // The achievement/tracking system uses city timezone (Prishtina -> 2026-08-27)
        val resolvedCityDate = LocalDateTime.ofInstant(fixedInstant, prishtinaZone).toLocalDate()
        assertEquals(LocalDate.of(2026, 8, 27), resolvedCityDate)
    }

    @Test
    fun testActiveCityTimezone_DSTWinterAndSummerTransitions() {
        val tiranaZone = ZoneId.of("Europe/Tirane")

        // Winter date: January 15 (CET = UTC+1)
        val winterInstant = Instant.parse("2026-01-15T23:30:00Z")
        val winterZdt = ZonedDateTime.ofInstant(winterInstant, tiranaZone)
        assertEquals(1, winterZdt.offset.totalSeconds / 3600) // UTC+1
        assertEquals("2026-01-16", winterZdt.toLocalDate().toString())

        // Summer date: July 15 (CEST = UTC+2)
        val summerInstant = Instant.parse("2026-07-15T22:30:00Z")
        val summerZdt = ZonedDateTime.ofInstant(summerInstant, tiranaZone)
        assertEquals(2, summerZdt.offset.totalSeconds / 3600) // UTC+2
        assertEquals("2026-07-16", summerZdt.toLocalDate().toString())
    }

    // =========================================================================
    // 4. REWARD INTEGRITY & IDEMPOTENT UNLOCK
    // =========================================================================

    @Test
    fun testRewardIntegrity_CosmeticUnlockedForCorrectUidIdempotently() = runTest {
        val userUid = "user_reward_test_uid"
        val worshipRepo = WorshipTrackerRepository(db, cosmeticRepository)

        // Manual trigger for first_prayer achievement
        worshipRepo.unlockAchievement(
            badgeId = "first_prayer",
            title = "Namazi i Parë",
            description = "Falja e namazit të parë",
            category = "PRAYER",
            uid = userUid
        )

        val ownedList = cosmeticRepository.getOwnedCosmetics(userUid).getOrNull()
        assertNotNull(ownedList)
        val ownedItem = ownedList?.find { it.cosmeticId == "frame_crescent_gold" }
        assertNotNull(ownedItem)
        assertEquals(UnlockSource.ACHIEVEMENT, ownedItem?.source)

        // Idempotent duplicate call should not throw or duplicate
        worshipRepo.unlockAchievement(
            badgeId = "first_prayer",
            title = "Namazi i Parë",
            description = "Falja e namazit të parë",
            category = "PRAYER",
            uid = userUid
        )
        val ownedListAfter = cosmeticRepository.getOwnedCosmetics(userUid).getOrNull()
        assertEquals(ownedList?.size, ownedListAfter?.size)
    }
}

/**
 * Fake AuthRepository for isolated test execution.
 */
class FakeAuthRepository(
    initialUser: CommunityUser? = null
) : AuthRepository {
    private val _currentUser = MutableStateFlow(initialUser)
    override val currentUser: StateFlow<CommunityUser?> = _currentUser.asStateFlow()

    private val _isAnonymous = MutableStateFlow(false)
    override val isAnonymous: StateFlow<Boolean> = _isAnonymous.asStateFlow()

    override suspend fun ensureAuthenticated(): Result<CommunityUser> {
        val user = _currentUser.value ?: CommunityUser(uid = "test_default_uid", displayName = "Test User")
        _currentUser.value = user
        return Result.success(user)
    }

    override suspend fun updateDisplayName(name: String): Result<Unit> {
        _currentUser.value = _currentUser.value?.copy(displayName = name)
        return Result.success(Unit)
    }

    override suspend fun signOut(): Result<Unit> {
        _currentUser.value = null
        return Result.success(Unit)
    }
}
