package com.example.data.repository.community

import android.content.Context
import com.example.data.database.*
import com.example.data.models.community.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class FirebaseDhikrChallengeRepositoryImpl(
    private val context: Context,
    private val authRepository: AuthRepository
) : DhikrChallengeRepository {

    private val appDao: AppDao by lazy {
        AppDatabase.getDatabase(context).appDao()
    }

    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    private val defaultChallenges = listOf(
        DhikrChallenge(
            id = "challenge_istighfar_100",
            title = "Estagfirullah 100 Ditë",
            dhikr = "Estagfirullah",
            arabicText = "أَسْتَغْفِرُ اللَّهَ",
            transliteration = "Astaghfirullah",
            description = "Sfida e madhe e istigfarit për pastrimin e zemrës dhe shtimin e begative ditore.",
            dailyTarget = 10000,
            durationDays = 100,
            startDate = "2026-08-01",
            createdBy = "official",
            creatorName = "Takvimi Komuniteti",
            visibility = DhikrChallengeVisibility.COMMUNITY,
            status = DhikrChallengeStatus.ACTIVE,
            participantCount = 184,
            createdAt = System.currentTimeMillis() - 86400000L * 10
        ),
        DhikrChallenge(
            id = "challenge_salavat_40",
            title = "1000 Salavate për 40 Ditë",
            dhikr = "Allahumme sali ala Muhammed",
            arabicText = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
            transliteration = "Allahumma salli 'ala Muhammad",
            description = "Shtoni salavatet dhe dashurinë ndaj Pejgamberit ﷺ në përditshmërinë tuaj.",
            dailyTarget = 1000,
            durationDays = 40,
            startDate = "2026-08-10",
            createdBy = "official",
            creatorName = "Takvimi Komuniteti",
            visibility = DhikrChallengeVisibility.COMMUNITY,
            status = DhikrChallengeStatus.ACTIVE,
            participantCount = 96,
            createdAt = System.currentTimeMillis() - 86400000L * 5
        )
    )

    private fun getAppDate(): String {
        return LocalDate.now(ZoneId.systemDefault()).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    override suspend fun getChallenges(limit: Int, lastVisibleId: String?): Result<List<DhikrChallenge>> = withContext(Dispatchers.IO) {
        // 1. Fetch remote if available
        val fs = firestore
        if (fs != null) {
            try {
                var query: Query = fs.collection("dhikrChallenges")
                    .whereEqualTo("visibility", DhikrChallengeVisibility.COMMUNITY.name)
                    .whereEqualTo("status", DhikrChallengeStatus.ACTIVE.name)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(limit.toLong())

                if (lastVisibleId != null) {
                    val lastDoc = fs.collection("dhikrChallenges").document(lastVisibleId).get().await()
                    if (lastDoc.exists()) {
                        query = query.startAfter(lastDoc)
                    }
                }

                val snapshot = query.get().await()
                if (!snapshot.isEmpty) {
                    val remoteList = snapshot.documents.mapNotNull { doc ->
                        try {
                            DhikrChallenge(
                                id = doc.id,
                                title = doc.getString("title") ?: "",
                                dhikr = doc.getString("dhikr") ?: "",
                                arabicText = doc.getString("arabicText") ?: "",
                                transliteration = doc.getString("transliteration") ?: "",
                                description = doc.getString("description") ?: "",
                                dailyTarget = (doc.getLong("dailyTarget") ?: 1000L).toInt(),
                                durationDays = (doc.getLong("durationDays") ?: 30L).toInt(),
                                startDate = doc.getString("startDate") ?: "",
                                createdBy = doc.getString("createdBy") ?: "",
                                creatorName = doc.getString("creatorName") ?: "",
                                visibility = DhikrChallengeVisibility.valueOf(doc.getString("visibility") ?: "COMMUNITY"),
                                status = DhikrChallengeStatus.valueOf(doc.getString("status") ?: "ACTIVE"),
                                participantCount = (doc.getLong("participantCount") ?: 1L).toInt(),
                                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                                updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }

                    if (remoteList.isNotEmpty()) {
                        // Cache locally in Room
                        val localEntities = remoteList.map { it.toLocalEntity() }
                        appDao.insertDhikrChallengesLocal(localEntities)
                        return@withContext Result.success(remoteList)
                    }
                }
            } catch (e: Exception) {
                // Fallback to local
            }
        }

        // 2. Local Room fallback
        val localList = appDao.getAllDhikrChallengesLocalSync().map { it.toDomainModel() }
        if (localList.isNotEmpty()) {
            return@withContext Result.success(localList)
        }

        // 3. Default preset fallback
        val defaultEntities = defaultChallenges.map { it.toLocalEntity() }
        appDao.insertDhikrChallengesLocal(defaultEntities)
        Result.success(defaultChallenges)
    }

    override suspend fun getChallengeById(challengeId: String): Result<DhikrChallenge?> = withContext(Dispatchers.IO) {
        // 1. Try local cache first for instant response
        val cached = appDao.getDhikrChallengeLocal(challengeId)?.toDomainModel()

        val fs = firestore
        if (fs != null) {
            try {
                val doc = fs.collection("dhikrChallenges").document(challengeId).get().await()
                if (doc.exists()) {
                    val challenge = DhikrChallenge(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        dhikr = doc.getString("dhikr") ?: "",
                        arabicText = doc.getString("arabicText") ?: "",
                        transliteration = doc.getString("transliteration") ?: "",
                        description = doc.getString("description") ?: "",
                        dailyTarget = (doc.getLong("dailyTarget") ?: 1000L).toInt(),
                        durationDays = (doc.getLong("durationDays") ?: 30L).toInt(),
                        startDate = doc.getString("startDate") ?: "",
                        createdBy = doc.getString("createdBy") ?: "",
                        creatorName = doc.getString("creatorName") ?: "",
                        visibility = DhikrChallengeVisibility.valueOf(doc.getString("visibility") ?: "COMMUNITY"),
                        status = DhikrChallengeStatus.valueOf(doc.getString("status") ?: "ACTIVE"),
                        participantCount = (doc.getLong("participantCount") ?: 1L).toInt(),
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                        updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                    )
                    appDao.insertDhikrChallengeLocal(challenge.toLocalEntity())
                    return@withContext Result.success(challenge)
                }
            } catch (e: Exception) {
                // Fallback to local
            }
        }

        if (cached != null) {
            return@withContext Result.success(cached)
        }

        val fallback = defaultChallenges.find { it.id == challengeId }
        Result.success(fallback)
    }

    override suspend fun createChallenge(challenge: DhikrChallenge): Result<DhikrChallenge> = withContext(Dispatchers.IO) {
        // Validate challenge constraints
        if (challenge.title.isBlank() || challenge.title.length > 100) {
            return@withContext Result.failure(IllegalArgumentException("Titulli duhet të jetë ndërmjet 1 dhe 100 karaktere"))
        }
        if (challenge.dailyTarget <= 0 || challenge.dailyTarget > 100000) {
            return@withContext Result.failure(IllegalArgumentException("Synimi ditor duhet të jetë ndërmjet 1 dhe 100,000"))
        }
        if (challenge.durationDays <= 0 || challenge.durationDays > 365) {
            return@withContext Result.failure(IllegalArgumentException("Kohëzgjatja duhet të jetë ndërmjet 1 dhe 365 ditë"))
        }

        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return@withContext Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))

        val generatedId = if (challenge.id.isNotBlank()) challenge.id else "challenge_${System.currentTimeMillis()}"
        val today = getAppDate()
        val createdChallenge = challenge.copy(
            id = generatedId,
            startDate = challenge.startDate.ifBlank { today },
            createdBy = user.uid,
            creatorName = user.displayName.ifBlank { "Besimtar" },
            participantCount = 1,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        // Save locally to Room
        appDao.insertDhikrChallengeLocal(createdChallenge.toLocalEntity())

        // Save in Firestore if available
        val fs = firestore
        var finalId = generatedId
        if (fs != null) {
            try {
                val data = hashMapOf(
                    "title" to createdChallenge.title,
                    "dhikr" to createdChallenge.dhikr,
                    "arabicText" to createdChallenge.arabicText,
                    "transliteration" to createdChallenge.transliteration,
                    "description" to createdChallenge.description,
                    "dailyTarget" to createdChallenge.dailyTarget,
                    "durationDays" to createdChallenge.durationDays,
                    "startDate" to createdChallenge.startDate,
                    "createdBy" to createdChallenge.createdBy,
                    "creatorName" to createdChallenge.creatorName,
                    "visibility" to createdChallenge.visibility.name,
                    "status" to createdChallenge.status.name,
                    "participantCount" to 1,
                    "createdAt" to createdChallenge.createdAt,
                    "updatedAt" to createdChallenge.updatedAt
                )
                val docRef = fs.collection("dhikrChallenges").add(data).await()
                finalId = docRef.id

                val finalizedChallenge = createdChallenge.copy(id = finalId)
                appDao.insertDhikrChallengeLocal(finalizedChallenge.toLocalEntity())

                // If challenge is community-visible, publish canonical CommunityPost
                if (finalizedChallenge.visibility == DhikrChallengeVisibility.COMMUNITY) {
                    val totalTarget = finalizedChallenge.dailyTarget.toLong() * finalizedChallenge.durationDays.toLong()
                    val totalFormatted = java.text.NumberFormat.getIntegerInstance().format(totalTarget)
                    val postData = hashMapOf(
                        "authorId" to user.uid,
                        "authorName" to user.displayName.ifBlank { "Besimtar" },
                        "authorAvatar" to user.avatarUrl,
                        "postType" to CommunityPostType.DHIKR_CHALLENGE.name,
                        "canonicalReferenceId" to finalId,
                        "canonicalTitle" to finalizedChallenge.title,
                        "canonicalSnippet" to "${finalizedChallenge.dhikr} • ${finalizedChallenge.dailyTarget} në ditë për ${finalizedChallenge.durationDays} ditë (Totali: $totalFormatted)",
                        "userReflection" to finalizedChallenge.description.ifBlank { "Bashkohuni në këtë sfidë dhikri!" },
                        "likeCount" to 0,
                        "commentCount" to 0,
                        "reportCount" to 0,
                        "moderationStatus" to ModerationStatus.PUBLISHED.name,
                        "createdAt" to System.currentTimeMillis()
                    )
                    fs.collection("communityPosts").add(postData).await()
                }

                // Auto-join the creator
                joinChallenge(finalId, shareProgress = false)
                return@withContext Result.success(finalizedChallenge)
            } catch (e: Exception) {
                // Fallback to local
            }
        }

        // Auto-join creator locally
        joinChallenge(finalId, shareProgress = false)
        Result.success(createdChallenge)
    }

    override suspend fun joinChallenge(challengeId: String, shareProgress: Boolean): Result<DhikrChallengeParticipant> = withContext(Dispatchers.IO) {
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return@withContext Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))

        val today = getAppDate()
        val participant = DhikrChallengeParticipant(
            uid = user.uid,
            challengeId = challengeId,
            joinedAt = System.currentTimeMillis(),
            currentDay = 1,
            currentStreak = 0,
            longestStreak = 0,
            totalCount = 0L,
            lastActivityDate = today,
            shareProgressWithCommunity = shareProgress
        )

        // Save locally to Room
        appDao.insertDhikrParticipantLocal(participant.toLocalEntity())

        val fs = firestore
        if (fs != null) {
            try {
                val data = hashMapOf(
                    "uid" to participant.uid,
                    "challengeId" to participant.challengeId,
                    "joinedAt" to participant.joinedAt,
                    "currentDay" to participant.currentDay,
                    "currentStreak" to participant.currentStreak,
                    "longestStreak" to participant.longestStreak,
                    "totalCount" to participant.totalCount,
                    "lastActivityDate" to participant.lastActivityDate,
                    "shareProgressWithCommunity" to participant.shareProgressWithCommunity
                )

                fs.collection("dhikrChallenges")
                    .document(challengeId)
                    .collection("participants")
                    .document(user.uid)
                    .set(data)
                    .await()

                fs.collection("dhikrChallenges").document(challengeId)
                    .update("participantCount", FieldValue.increment(1)).await()
            } catch (e: Exception) {
                // Persisted locally
            }
        }

        Result.success(participant)
    }

    override suspend fun leaveChallenge(challengeId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return@withContext Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))

        // Delete from local Room
        appDao.deleteDhikrParticipantLocal(challengeId)

        val fs = firestore
        if (fs != null) {
            try {
                fs.collection("dhikrChallenges")
                    .document(challengeId)
                    .collection("participants")
                    .document(user.uid)
                    .delete()
                    .await()

                fs.collection("dhikrChallenges").document(challengeId)
                    .update("participantCount", FieldValue.increment(-1)).await()
            } catch (e: Exception) {
                // Deleted locally
            }
        }

        Result.success(Unit)
    }

    override suspend fun updateSharingPreference(challengeId: String, shareProgress: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return@withContext Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))

        val localPart = appDao.getDhikrParticipantLocal(challengeId)
        if (localPart != null) {
            appDao.insertDhikrParticipantLocal(localPart.copy(shareProgressWithCommunity = shareProgress))
        }

        val fs = firestore
        if (fs != null) {
            try {
                fs.collection("dhikrChallenges")
                    .document(challengeId)
                    .collection("participants")
                    .document(user.uid)
                    .update("shareProgressWithCommunity", shareProgress)
                    .await()
            } catch (e: Exception) {
                // Local updated
            }
        }

        Result.success(Unit)
    }

    override suspend fun getUserParticipantState(challengeId: String): Result<DhikrChallengeParticipant?> = withContext(Dispatchers.IO) {
        // Try local Room first
        val local = appDao.getDhikrParticipantLocal(challengeId)?.toDomainModel()

        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return@withContext Result.success(local)

        val fs = firestore
        if (fs != null) {
            try {
                val doc = fs.collection("dhikrChallenges")
                    .document(challengeId)
                    .collection("participants")
                    .document(user.uid)
                    .get()
                    .await()

                if (doc.exists()) {
                    val remoteParticipant = DhikrChallengeParticipant(
                        uid = doc.getString("uid") ?: user.uid,
                        challengeId = challengeId,
                        joinedAt = doc.getLong("joinedAt") ?: System.currentTimeMillis(),
                        currentDay = (doc.getLong("currentDay") ?: 1L).toInt(),
                        currentStreak = (doc.getLong("currentStreak") ?: 0L).toInt(),
                        longestStreak = (doc.getLong("longestStreak") ?: 0L).toInt(),
                        totalCount = doc.getLong("totalCount") ?: 0L,
                        lastActivityDate = doc.getString("lastActivityDate") ?: "",
                        shareProgressWithCommunity = doc.getBoolean("shareProgressWithCommunity") ?: false
                    )
                    // Update local cache
                    appDao.insertDhikrParticipantLocal(remoteParticipant.toLocalEntity())
                    return@withContext Result.success(remoteParticipant)
                }
            } catch (e: Exception) {
                // Return local
            }
        }

        Result.success(local)
    }

    override suspend fun recordProgress(
        challengeId: String,
        date: String,
        addedCount: Int
    ): Result<DhikrDailyProgress> = withContext(Dispatchers.IO) {
        if (addedCount <= 0) {
            val existing = getDailyProgress(challengeId, date).getOrNull()
            return@withContext Result.success(existing ?: DhikrDailyProgress(date = date))
        }

        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return@withContext Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))

        val challenge = getChallengeById(challengeId).getOrNull()
        val dailyTarget = challenge?.dailyTarget ?: 1000

        // 1. Update local Room database immediately (Offline-First)
        val currentLocalProgress = appDao.getDhikrDailyProgressLocal(challengeId, date)
        val currentCount = currentLocalProgress?.count ?: 0
        val currentPending = currentLocalProgress?.pendingSyncCount ?: 0
        val newTotalCount = currentCount + addedCount
        val isCompleted = newTotalCount >= dailyTarget

        val updatedLocalEntity = DhikrDailyProgressLocalEntity(
            challengeId = challengeId,
            date = date,
            count = newTotalCount,
            target = dailyTarget,
            completed = isCompleted,
            pendingSyncCount = currentPending + addedCount,
            lastUpdated = System.currentTimeMillis()
        )
        appDao.insertDhikrDailyProgressLocal(updatedLocalEntity)

        // 2. Recalculate streak & total from local history
        val allHistory = appDao.getDhikrDailyHistoryLocal(challengeId)
        val historyMap = allHistory.associate {
            it.date to DhikrDailyProgress(
                date = it.date,
                count = it.count,
                target = it.target,
                completed = it.completed
            )
        }

        val todayDate = try {
            LocalDate.parse(date)
        } catch (e: Exception) {
            LocalDate.now(ZoneId.systemDefault())
        }

        val streakResult = DhikrStreakCalculator.calculateStreak(
            dailyRecords = historyMap,
            dailyTarget = dailyTarget,
            referenceDate = todayDate
        )

        // Update local participant state
        val existingParticipant = appDao.getDhikrParticipantLocal(challengeId)
        val updatedParticipant = DhikrParticipantLocalEntity(
            challengeId = challengeId,
            uid = user.uid,
            joinedAt = existingParticipant?.joinedAt ?: System.currentTimeMillis(),
            currentDay = maxOf(1, allHistory.size),
            currentStreak = streakResult.currentStreak,
            longestStreak = streakResult.longestStreak,
            totalCount = streakResult.totalCount,
            lastActivityDate = date,
            shareProgressWithCommunity = existingParticipant?.shareProgressWithCommunity ?: false
        )
        appDao.insertDhikrParticipantLocal(updatedParticipant)

        val domainProgress = DhikrDailyProgress(
            date = date,
            count = newTotalCount,
            target = dailyTarget,
            completed = isCompleted,
            syncedAt = System.currentTimeMillis()
        )

        // 3. Batched Firestore Sync (Does NOT block or fail if offline)
        val fs = firestore
        if (fs != null) {
            try {
                val progressRef = fs.collection("dhikrChallenges")
                    .document(challengeId)
                    .collection("participants")
                    .document(user.uid)
                    .collection("daily")
                    .document(date)

                progressRef.set(
                    hashMapOf(
                        "date" to date,
                        "count" to newTotalCount,
                        "target" to dailyTarget,
                        "completed" to isCompleted,
                        "syncedAt" to System.currentTimeMillis()
                    )
                ).await()

                fs.collection("dhikrChallenges")
                    .document(challengeId)
                    .collection("participants")
                    .document(user.uid)
                    .update(
                        mapOf(
                            "totalCount" to streakResult.totalCount,
                            "currentStreak" to streakResult.currentStreak,
                            "longestStreak" to streakResult.longestStreak,
                            "lastActivityDate" to date
                        )
                    ).await()

                // Mark synchronized in Room
                appDao.clearPendingSyncCount(challengeId, date)
            } catch (e: Exception) {
                // Pending sync count remains for later background synchronization
            }
        }

        Result.success(domainProgress)
    }

    override suspend fun getDailyProgress(challengeId: String, date: String): Result<DhikrDailyProgress?> = withContext(Dispatchers.IO) {
        val local = appDao.getDhikrDailyProgressLocal(challengeId, date)?.let {
            DhikrDailyProgress(
                date = it.date,
                count = it.count,
                target = it.target,
                completed = it.completed,
                syncedAt = it.lastUpdated
            )
        }

        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return@withContext Result.success(local)

        val fs = firestore
        if (fs != null) {
            try {
                val doc = fs.collection("dhikrChallenges")
                    .document(challengeId)
                    .collection("participants")
                    .document(user.uid)
                    .collection("daily")
                    .document(date)
                    .get()
                    .await()

                if (doc.exists()) {
                    val remote = DhikrDailyProgress(
                        date = date,
                        count = (doc.getLong("count") ?: 0L).toInt(),
                        target = (doc.getLong("target") ?: 1000L).toInt(),
                        completed = doc.getBoolean("completed") ?: false,
                        syncedAt = doc.getLong("syncedAt") ?: System.currentTimeMillis()
                    )
                    // If local has pending additions, preserve them
                    val pending = local?.let { appDao.getDhikrDailyProgressLocal(challengeId, date)?.pendingSyncCount } ?: 0
                    val finalCount = if (pending > 0) remote.count + pending else remote.count

                    appDao.insertDhikrDailyProgressLocal(
                        DhikrDailyProgressLocalEntity(
                            challengeId = challengeId,
                            date = date,
                            count = finalCount,
                            target = remote.target,
                            completed = finalCount >= remote.target,
                            pendingSyncCount = pending,
                            lastUpdated = System.currentTimeMillis()
                        )
                    )

                    return@withContext Result.success(remote.copy(count = finalCount, completed = finalCount >= remote.target))
                }
            } catch (e: Exception) {
                // Return local
            }
        }

        Result.success(local)
    }

    override suspend fun syncPendingProgress(): Result<Unit> = withContext(Dispatchers.IO) {
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return@withContext Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))
        val fs = firestore ?: return@withContext Result.success(Unit)

        val pendingList: List<com.example.data.database.DhikrDailyProgressLocalEntity> = appDao.getPendingSyncDhikrProgress()
        if (pendingList.isEmpty()) return@withContext Result.success(Unit)

        for (item in pendingList) {
            try {
                fs.collection("dhikrChallenges")
                    .document(item.challengeId)
                    .collection("participants")
                    .document(user.uid)
                    .collection("daily")
                    .document(item.date)
                    .set(
                        hashMapOf(
                            "date" to item.date,
                            "count" to item.count,
                            "target" to item.target,
                            "completed" to item.completed,
                            "syncedAt" to System.currentTimeMillis()
                        )
                    ).await()

                appDao.clearPendingSyncCount(item.challengeId, item.date)
            } catch (e: Exception) {
                // Continue with next
            }
        }

        Result.success(Unit)
    }

    private fun DhikrChallenge.toLocalEntity() = DhikrChallengeLocalEntity(
        id = id,
        title = title,
        dhikr = dhikr,
        arabicText = arabicText,
        transliteration = transliteration,
        description = description,
        dailyTarget = dailyTarget,
        durationDays = durationDays,
        startDate = startDate,
        createdBy = createdBy,
        creatorName = creatorName,
        visibility = visibility.name,
        status = status.name,
        participantCount = participantCount,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun DhikrChallengeLocalEntity.toDomainModel() = DhikrChallenge(
        id = id,
        title = title,
        dhikr = dhikr,
        arabicText = arabicText,
        transliteration = transliteration,
        description = description,
        dailyTarget = dailyTarget,
        durationDays = durationDays,
        startDate = startDate,
        createdBy = createdBy,
        creatorName = creatorName,
        visibility = DhikrChallengeVisibility.valueOf(visibility),
        status = DhikrChallengeStatus.valueOf(status),
        participantCount = participantCount,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun DhikrChallengeParticipant.toLocalEntity() = DhikrParticipantLocalEntity(
        challengeId = challengeId,
        uid = uid,
        joinedAt = joinedAt,
        currentDay = currentDay,
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        totalCount = totalCount,
        lastActivityDate = lastActivityDate,
        shareProgressWithCommunity = shareProgressWithCommunity
    )

    private fun DhikrParticipantLocalEntity.toDomainModel() = DhikrChallengeParticipant(
        challengeId = challengeId,
        uid = uid,
        joinedAt = joinedAt,
        currentDay = currentDay,
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        totalCount = totalCount,
        lastActivityDate = lastActivityDate,
        shareProgressWithCommunity = shareProgressWithCommunity
    )
}
