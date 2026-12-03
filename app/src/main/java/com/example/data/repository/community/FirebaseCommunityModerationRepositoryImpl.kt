package com.example.data.repository.community

import android.content.Context
import com.example.data.models.community.ModerationReason
import com.example.data.models.community.ModerationReport
import com.example.data.models.community.ModerationTargetType
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseCommunityModerationRepositoryImpl(
    private val context: Context,
    private val authRepository: AuthRepository
) : CommunityModerationRepository {

    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    private val localBlockedUsers = mutableSetOf<String>()

    override suspend fun reportContent(
        targetType: ModerationTargetType,
        targetId: String,
        reason: ModerationReason,
        description: String
    ): Result<Unit> {
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))

        val report = ModerationReport(
            id = "report_${System.currentTimeMillis()}",
            reporterUid = user.uid,
            targetType = targetType,
            targetId = targetId,
            reason = reason,
            description = description.trim(),
            createdAt = System.currentTimeMillis(),
            status = "PENDING"
        )

        val fs = firestore ?: return Result.success(Unit)
        return try {
            val data = hashMapOf(
                "reporterUid" to report.reporterUid,
                "targetType" to report.targetType.name,
                "targetId" to report.targetId,
                "reason" to report.reason.name,
                "description" to report.description,
                "createdAt" to report.createdAt,
                "status" to report.status
            )
            fs.collection("moderationReports").add(data).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    override suspend fun blockUser(blockedUid: String): Result<Unit> {
        localBlockedUsers.add(blockedUid)
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return Result.success(Unit)

        val fs = firestore ?: return Result.success(Unit)
        return try {
            fs.collection("users")
                .document(user.uid)
                .collection("blocked")
                .document(blockedUid)
                .set(mapOf("blockedAt" to System.currentTimeMillis()))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    override suspend fun unblockUser(blockedUid: String): Result<Unit> {
        localBlockedUsers.remove(blockedUid)
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return Result.success(Unit)

        val fs = firestore ?: return Result.success(Unit)
        return try {
            fs.collection("users")
                .document(user.uid)
                .collection("blocked")
                .document(blockedUid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    override suspend fun getBlockedUserIds(): Result<Set<String>> {
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return Result.success(localBlockedUsers)

        val fs = firestore ?: return Result.success(localBlockedUsers)
        return try {
            val snapshot = fs.collection("users")
                .document(user.uid)
                .collection("blocked")
                .get()
                .await()

            val blocked = snapshot.documents.map { it.id }.toSet()
            localBlockedUsers.addAll(blocked)
            Result.success(localBlockedUsers)
        } catch (e: Exception) {
            Result.success(localBlockedUsers)
        }
    }
}
