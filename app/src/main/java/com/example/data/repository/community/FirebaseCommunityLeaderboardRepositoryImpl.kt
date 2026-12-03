package com.example.data.repository.community

import android.content.Context
import com.example.data.database.AppDatabase
import com.example.data.database.CommunityLeaderboardCacheEntity
import com.example.data.database.CommunityMilestoneCacheEntity
import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.community.*
import com.example.data.repository.UserPreferencesRepository
import com.example.data.repository.cosmetics.CosmeticRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirebaseCommunityLeaderboardRepositoryImpl(
    private val context: Context,
    private val authRepository: AuthRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val cosmeticRepository: CosmeticRepository? = null,
    private val db: AppDatabase = AppDatabase.getDatabase(context)
) : CommunityLeaderboardRepository {

    private val dao = db.appDao()

    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    private val defaultMilestones = listOf(
        CommunityMilestone(
            id = "milestone_salavat_1m",
            title = "1,000,000 Salavate të Përbashkëta",
            description = "Bashkimi i zërave tanë në përkujtimin dhe dërgimin e salavateve mbi të Dërguarin e Allahut ﷺ.",
            category = MilestoneCategory.DHIKR,
            targetValue = 1_000_000L,
            currentValue = 742_850L,
            participantCount = 1420,
            rewardCosmeticId = "frame_community_participant",
            isCompleted = false,
            startDate = 1754000000000L,
            celebrationMessage = "Elhamdulilah! Komuniteti ynë po afron 1 milion salavate mbi Pejgamberin ﷺ.",
            iconName = "ic_salavat_milestone"
        ),
        CommunityMilestone(
            id = "milestone_quran_100k",
            title = "100,000 Faqe Kurani të Lexuara",
            description = "Drita e Kuranit Fisnik ndriçon shtëpitë dhe zemrat tona me çdo ajet të lexuar.",
            category = MilestoneCategory.QURAN,
            targetValue = 100_000L,
            currentValue = 89_120L,
            participantCount = 1150,
            rewardCosmeticId = "bg_mosque_silhouette",
            isCompleted = false,
            startDate = 1754000000000L,
            celebrationMessage = "Mbi 100,000 faqe të lexuara së bashku me vëmendje dhe reflektim!",
            iconName = "ic_quran_milestone"
        ),
        CommunityMilestone(
            id = "milestone_fasting_50k",
            title = "50,000 Ditë Agjërimi të Bashkuara",
            description = "Agjërimi vullnetar i të hënave, të enjteve, ditëve të bardha dhe Ramazanit.",
            category = MilestoneCategory.FASTING,
            targetValue = 50_000L,
            currentValue = 38_400L,
            participantCount = 890,
            rewardCosmeticId = "badge_community_pioneer",
            isCompleted = false,
            startDate = 1754000000000L,
            celebrationMessage = "Allahu ua pranoftë agjërimin dhe mundin të gjithë besimtarëve!",
            iconName = "ic_fasting_milestone"
        ),
        CommunityMilestone(
            id = "milestone_prayers_500k",
            title = "500,000 Namaze me Xhemat & në Kohë",
            description = "Shtylla e besimit — përmbushja me përkushtim dhe xhemat e pesë kohëve të namazit.",
            category = MilestoneCategory.PRAYER,
            targetValue = 500_000L,
            currentValue = 312_000L,
            participantCount = 1840,
            rewardCosmeticId = "frame_emerald_crescent",
            isCompleted = false,
            startDate = 1754000000000L,
            celebrationMessage = "Namazi është dritë dhe shpëtim — vazhdojmë së bashku në rrugën e mbarë!",
            iconName = "ic_prayer_milestone"
        )
    )

    private fun getSeedLeaderboard(period: LeaderboardPeriod, category: LeaderboardCategory): List<CommunityLeaderboardEntry> {
        val multiplier = when (period) {
            LeaderboardPeriod.WEEKLY -> 0.25f
            LeaderboardPeriod.MONTHLY -> 0.65f
            LeaderboardPeriod.ALL_TIME -> 1.0f
        }

        val baseScores = when (category) {
            LeaderboardCategory.OVERALL_KHAIR -> listOf(4850L, 4320L, 3910L, 3540L, 3120L, 2890L, 2650L, 2400L, 2150L, 1980L)
            LeaderboardCategory.DHIKR -> listOf(2450L, 2180L, 1950L, 1720L, 1530L, 1380L, 1210L, 1090L, 940L, 820L)
            LeaderboardCategory.QURAN -> listOf(1850L, 1620L, 1480L, 1310L, 1190L, 1040L, 950L, 870L, 760L, 690L)
            LeaderboardCategory.FASTING -> listOf(950L, 850L, 750L, 650L, 550L, 500L, 450L, 400L, 350L, 300L)
            LeaderboardCategory.PRAYER -> listOf(2100L, 1920L, 1780L, 1610L, 1490L, 1340L, 1220L, 1100L, 990L, 880L)
        }

        val seedUsers = listOf(
            Triple("Besimtari_Prishtinë", "frame_emerald_crescent", "badge_community_pioneer"),
            Triple("Shqiponja_Dhikr", "frame_crescent_gold", "badge_dhikr_bronze"),
            Triple("Udhëtari_Shkup", "frame_dhikr_silver", "badge_believer"),
            Triple("Motra_Tiranë", "frame_community_participant", "badge_believer"),
            Triple("Kërkuesi_Dija", "frame_classic", "badge_believer"),
            Triple("Sabri_Prizren", "frame_classic", "badge_believer"),
            Triple("Drita_Tetovë", "frame_crescent_gold", "badge_believer"),
            Triple("Bamirësi_Gjakovë", "frame_community_participant", "badge_believer"),
            Triple("Rinia_Pejë", "frame_classic", "badge_believer"),
            Triple("Ehlul_Khair", "frame_classic", "badge_believer")
        )

        return seedUsers.mapIndexed { index, user ->
            val score = (baseScores.getOrElse(index) { 1000L } * multiplier).toLong().coerceAtLeast(50L)
            CommunityLeaderboardEntry(
                userId = "seed_user_${index + 1}",
                displayName = user.first,
                avatarFrameId = user.second,
                profileBackgroundId = if (index % 2 == 0) "bg_mosque_silhouette" else "bg_dhikr_serenity",
                activeBadgeId = user.third,
                contributionScore = score,
                rank = index + 1,
                period = period,
                category = category,
                isCurrentUser = false,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    override suspend fun getLeaderboard(
        period: LeaderboardPeriod,
        category: LeaderboardCategory,
        limit: Int
    ): Result<List<CommunityLeaderboardEntry>> = withContext(Dispatchers.IO) {
        try {
            // 1. Try remote fetch if firestore available
            val remoteEntries = fetchRemoteLeaderboard(period, category, limit)
            val baseList = if (remoteEntries.isNotEmpty()) {
                remoteEntries
            } else {
                // Check local Room cache
                val cached = dao.getLeaderboardCacheSync(period.name, category.name)
                if (cached.isNotEmpty()) {
                    cached.map { it.toDomain() }
                } else {
                    // Seed fallback
                    val seeds = getSeedLeaderboard(period, category)
                    dao.insertLeaderboardCache(seeds.map { it.toCacheEntity() })
                    seeds
                }
            }

            // 2. Resolve current user contribution and privacy
            val privacy = observePrivacySettings().first()
            val myEntry = getMyContribution(period, category).getOrNull()

            val finalList = if (privacy.optInLeaderboard && myEntry != null && myEntry.contributionScore > 0) {
                mergeUserIntoLeaderboard(baseList, myEntry)
            } else {
                baseList.filterNot { it.isCurrentUser }
            }

            Result.success(finalList.take(limit))
        } catch (e: Exception) {
            val fallback = getSeedLeaderboard(period, category)
            Result.success(fallback.take(limit))
        }
    }

    override fun observeLeaderboard(
        period: LeaderboardPeriod,
        category: LeaderboardCategory
    ): Flow<List<CommunityLeaderboardEntry>> {
        return combine(
            dao.getLeaderboardCacheFlow(period.name, category.name),
            observePrivacySettings(),
            flow { emit(getMyContribution(period, category).getOrNull()) }
        ) { cachedEntities, privacy, myEntry ->
            val baseList = if (cachedEntities.isNotEmpty()) {
                cachedEntities.map { it.toDomain() }
            } else {
                getSeedLeaderboard(period, category)
            }

            if (privacy.optInLeaderboard && myEntry != null && myEntry.contributionScore > 0) {
                mergeUserIntoLeaderboard(baseList, myEntry)
            } else {
                baseList.filterNot { it.isCurrentUser }
            }
        }.flowOn(Dispatchers.IO)
    }

    private fun mergeUserIntoLeaderboard(
        list: List<CommunityLeaderboardEntry>,
        myEntry: CommunityLeaderboardEntry
    ): List<CommunityLeaderboardEntry> {
        val withoutUser = list.filterNot { it.isCurrentUser || it.userId == myEntry.userId }
        val combined = (withoutUser + myEntry).sortedByDescending { it.contributionScore }
        return combined.mapIndexed { index, entry ->
            entry.copy(rank = index + 1)
        }
    }

    private suspend fun fetchRemoteLeaderboard(
        period: LeaderboardPeriod,
        category: LeaderboardCategory,
        limit: Int
    ): List<CommunityLeaderboardEntry> {
        val fs = firestore ?: return emptyList()
        return try {
            val snapshot = fs.collection("communityLeaderboards")
                .document("${period.name}_${category.name}")
                .collection("rankings")
                .orderBy("contributionScore", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()

            if (snapshot.isEmpty) {
                emptyList()
            } else {
                val entries = snapshot.documents.mapIndexedNotNull { index, doc ->
                    try {
                        CommunityLeaderboardEntry(
                            userId = doc.id,
                            displayName = doc.getString("displayName") ?: "Besimtar",
                            avatarFrameId = doc.getString("avatarFrameId"),
                            profileBackgroundId = doc.getString("profileBackgroundId"),
                            activeBadgeId = doc.getString("activeBadgeId"),
                            contributionScore = doc.getLong("contributionScore") ?: 0L,
                            rank = index + 1,
                            period = period,
                            category = category,
                            isCurrentUser = false,
                            updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                if (entries.isNotEmpty()) {
                    dao.clearLeaderboardCache(period.name, category.name)
                    dao.insertLeaderboardCache(entries.map { it.toCacheEntity() })
                }
                entries
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun getMyContribution(
        period: LeaderboardPeriod,
        category: LeaderboardCategory
    ): Result<CommunityLeaderboardEntry?> = withContext(Dispatchers.IO) {
        try {
            val user = authRepository.currentUser.value
            val userName = user?.displayName?.ifBlank { "Unë" } ?: "Unë"
            val uid = user?.uid ?: "local_user"

            // Gather local verified worship metrics
            val stats = dao.getAppStatistics()
            val dhikrSessions = dao.getAllDhikrSessions().firstOrNull() ?: emptyList()
            val totalDhikrCount = dhikrSessions.sumOf { it.count }
            val triviaStats = dao.getTriviaStats()
            val fastingLogs = dao.getAllFastingLogsFlow().firstOrNull() ?: emptyList()
            val hasChallengeParticipation = dao.getParticipantByUid(uid) != null
            val readingSessionsList = dao.getAllReadingSessions().firstOrNull() ?: emptyList()
            val studyProgress = dao.getQuranStudyProgress("study_progress")
            val juzCount = try {
                if (studyProgress != null && studyProgress.completedJuzJson.isNotBlank() && studyProgress.completedJuzJson != "[]") {
                    val trimmed = studyProgress.completedJuzJson.trim().removeSurrounding("[", "]")
                    if (trimmed.isNotBlank()) trimmed.split(",").filter { it.isNotBlank() }.size else 0
                } else 0
            } catch (e: Exception) { 0 }

            val metrics = AchievementMetrics(
                totalPrayers = stats?.totalPrayers ?: 0,
                prayerStreak = stats?.currentStreak ?: 0,
                totalDhikr = totalDhikrCount,
                dhikrStreak = if (totalDhikrCount >= 100) (stats?.currentStreak ?: 0) else 0,
                communityPostsCount = 0,
                hasJoinedChallenge = hasChallengeParticipation,
                totalQuizzes = triviaStats?.totalQuizzes ?: 0,
                hasPerfectScore = (triviaStats?.perfectScores ?: 0) > 0,
                fastingDaysCount = fastingLogs.count { it.isCompleted },
                totalReadingSessions = readingSessionsList.size,
                juzCompleted = juzCount
            )

            val rawScore = LeaderboardScoreCalculator.calculateScore(metrics, category)
            val periodScore = when (period) {
                LeaderboardPeriod.WEEKLY -> (rawScore * 0.3f).toLong().coerceAtLeast(0L)
                LeaderboardPeriod.MONTHLY -> (rawScore * 0.7f).toLong().coerceAtLeast(0L)
                LeaderboardPeriod.ALL_TIME -> rawScore
            }

            val equipped = cosmeticRepository?.equippedCosmeticsFlow?.value
            val equippedFrame = equipped?.activeAvatarFrameId
            val equippedBackground = equipped?.activeProfileBackgroundId
            val equippedBadge = equipped?.activeBadgeId

            val privacy = observePrivacySettings().first()

            val entry = CommunityLeaderboardEntry(
                userId = uid,
                displayName = userName,
                avatarFrameId = if (privacy.showCosmeticsInLeaderboard) equippedFrame else null,
                profileBackgroundId = if (privacy.showCosmeticsInLeaderboard) equippedBackground else null,
                activeBadgeId = if (privacy.showBadgesInLeaderboard) equippedBadge else null,
                contributionScore = periodScore,
                rank = 0, // rank resolved on merge
                period = period,
                category = category,
                isCurrentUser = true,
                updatedAt = System.currentTimeMillis()
            )

            Result.success(entry)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun syncMyContribution(): Result<Unit> = withContext(Dispatchers.IO) {
        val privacy = observePrivacySettings().first()
        if (!privacy.optInLeaderboard) {
            return@withContext Result.success(Unit)
        }

        val fs = firestore ?: return@withContext Result.success(Unit)
        val user = authRepository.currentUser.value ?: return@withContext Result.success(Unit)

        try {
            for (period in LeaderboardPeriod.values()) {
                for (category in LeaderboardCategory.values()) {
                    val myEntry = getMyContribution(period, category).getOrNull()
                    if (myEntry != null && myEntry.contributionScore > 0) {
                        val docRef = fs.collection("communityLeaderboards")
                            .document("${period.name}_${category.name}")
                            .collection("rankings")
                            .document(user.uid)

                        val data = mapOf(
                            "displayName" to myEntry.displayName,
                            "avatarFrameId" to myEntry.avatarFrameId,
                            "profileBackgroundId" to myEntry.profileBackgroundId,
                            "activeBadgeId" to myEntry.activeBadgeId,
                            "contributionScore" to myEntry.contributionScore,
                            "period" to period.name,
                            "category" to category.name,
                            "updatedAt" to System.currentTimeMillis()
                        )
                        docRef.set(data).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit) // fail-safe
        }
    }

    override suspend fun getGlobalMilestones(): Result<List<CommunityMilestone>> = withContext(Dispatchers.IO) {
        try {
            val remote = fetchRemoteMilestones()
            if (remote.isNotEmpty()) {
                Result.success(remote)
            } else {
                val cached = dao.getAllMilestonesCacheSync()
                if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    dao.insertMilestonesCache(defaultMilestones.map { it.toCacheEntity() })
                    Result.success(defaultMilestones)
                }
            }
        } catch (e: Exception) {
            Result.success(defaultMilestones)
        }
    }

    override fun observeGlobalMilestones(): Flow<List<CommunityMilestone>> {
        return dao.getAllMilestonesCacheFlow().map { list ->
            if (list.isNotEmpty()) {
                list.map { it.toDomain() }
            } else {
                defaultMilestones
            }
        }.flowOn(Dispatchers.IO)
    }

    private suspend fun fetchRemoteMilestones(): List<CommunityMilestone> {
        val fs = firestore ?: return emptyList()
        return try {
            val snapshot = fs.collection("communityMilestones")
                .orderBy("startDate", Query.Direction.DESCENDING)
                .get()
                .await()

            if (snapshot.isEmpty) {
                emptyList()
            } else {
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        CommunityMilestone(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            description = doc.getString("description") ?: "",
                            category = MilestoneCategory.valueOf(doc.getString("category") ?: "OVERALL"),
                            targetValue = doc.getLong("targetValue") ?: 0L,
                            currentValue = doc.getLong("currentValue") ?: 0L,
                            participantCount = (doc.getLong("participantCount") ?: 0L).toInt(),
                            rewardCosmeticId = doc.getString("rewardCosmeticId"),
                            isCompleted = doc.getBoolean("isCompleted") ?: false,
                            startDate = doc.getLong("startDate") ?: System.currentTimeMillis(),
                            endDate = doc.getLong("endDate"),
                            celebrationMessage = doc.getString("celebrationMessage") ?: "",
                            iconName = doc.getString("iconName") ?: "ic_milestone"
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                if (list.isNotEmpty()) {
                    dao.insertMilestonesCache(list.map { it.toCacheEntity() })
                }
                list
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun getMilestoneById(milestoneId: String): Result<CommunityMilestone?> = withContext(Dispatchers.IO) {
        val all = getGlobalMilestones().getOrNull() ?: defaultMilestones
        Result.success(all.find { it.id == milestoneId })
    }

    override fun observePrivacySettings(): Flow<CommunityPrivacySettings> {
        return combine(
            userPreferencesRepository.optInCommunityLeaderboardFlow,
            userPreferencesRepository.showCosmeticsInLeaderboardFlow,
            userPreferencesRepository.showBadgesInLeaderboardFlow
        ) { optIn, showCosmetics, showBadges ->
            CommunityPrivacySettings(
                optInLeaderboard = optIn,
                showCosmeticsInLeaderboard = showCosmetics,
                showBadgesInLeaderboard = showBadges
            )
        }
    }

    override suspend fun updatePrivacySettings(settings: CommunityPrivacySettings): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            userPreferencesRepository.saveCommunityPrivacySettings(
                optInLeaderboard = settings.optInLeaderboard,
                showCosmetics = settings.showCosmeticsInLeaderboard,
                showBadges = settings.showBadgesInLeaderboard
            )

            // If user opted out, remove remote score document from public rankings to respect privacy immediately
            if (!settings.optInLeaderboard) {
                val fs = firestore
                val user = authRepository.currentUser.value
                if (fs != null && user != null) {
                    try {
                        for (period in LeaderboardPeriod.values()) {
                            for (category in LeaderboardCategory.values()) {
                                fs.collection("communityLeaderboards")
                                    .document("${period.name}_${category.name}")
                                    .collection("rankings")
                                    .document(user.uid)
                                    .delete()
                            }
                        }
                    } catch (e: Exception) {
                        // ignore network errors
                    }
                }
            } else {
                syncMyContribution()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun CommunityLeaderboardEntry.toCacheEntity(): CommunityLeaderboardCacheEntity {
        return CommunityLeaderboardCacheEntity(
            id = "${period.name}_${category.name}_${userId}",
            userId = userId,
            displayName = displayName,
            avatarFrameId = avatarFrameId,
            profileBackgroundId = profileBackgroundId,
            activeBadgeId = activeBadgeId,
            contributionScore = contributionScore,
            rank = rank,
            period = period.name,
            category = category.name,
            isCurrentUser = isCurrentUser,
            updatedAt = updatedAt
        )
    }

    private fun CommunityLeaderboardCacheEntity.toDomain(): CommunityLeaderboardEntry {
        return CommunityLeaderboardEntry(
            userId = userId,
            displayName = displayName,
            avatarFrameId = avatarFrameId,
            profileBackgroundId = profileBackgroundId,
            activeBadgeId = activeBadgeId,
            contributionScore = contributionScore,
            rank = rank,
            period = try { LeaderboardPeriod.valueOf(period) } catch (e: Exception) { LeaderboardPeriod.ALL_TIME },
            category = try { LeaderboardCategory.valueOf(category) } catch (e: Exception) { LeaderboardCategory.OVERALL_KHAIR },
            isCurrentUser = isCurrentUser,
            updatedAt = updatedAt
        )
    }

    private fun CommunityMilestone.toCacheEntity(): CommunityMilestoneCacheEntity {
        return CommunityMilestoneCacheEntity(
            id = id,
            title = title,
            description = description,
            category = category.name,
            targetValue = targetValue,
            currentValue = currentValue,
            participantCount = participantCount,
            rewardCosmeticId = rewardCosmeticId,
            isCompleted = isCompleted,
            startDate = startDate,
            endDate = endDate,
            celebrationMessage = celebrationMessage,
            iconName = iconName,
            lastUpdated = System.currentTimeMillis()
        )
    }

    private fun CommunityMilestoneCacheEntity.toDomain(): CommunityMilestone {
        return CommunityMilestone(
            id = id,
            title = title,
            description = description,
            category = try { MilestoneCategory.valueOf(category) } catch (e: Exception) { MilestoneCategory.OVERALL },
            targetValue = targetValue,
            currentValue = currentValue,
            participantCount = participantCount,
            rewardCosmeticId = rewardCosmeticId,
            isCompleted = isCompleted,
            startDate = startDate,
            endDate = endDate,
            celebrationMessage = celebrationMessage,
            iconName = iconName
        )
    }
}
