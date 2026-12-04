package com.example.data.repository.community

import android.content.Context
import com.example.data.models.community.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class FirebaseCommunityRepositoryImpl(
    private val context: Context,
    private val authRepository: AuthRepository
) : CommunityRepository {

    private val firestore: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    // Local authored post ID cache per UID for instant offline & test validation
    private val localAuthoredPostsByUid: MutableMap<String, MutableSet<String>> = java.util.concurrent.ConcurrentHashMap()

    // Curated official Islamic Events stored locally or synced
    private val defaultOfficialEvents = listOf(
        CommunityEvent(
            id = "jumuah_weekly",
            title = "Dita e Xhuma",
            arabicTitle = "يوم الجمعة",
            description = "Dita më e bekuar e javës. Lexoni suren El-Kehf dhe shtoni salavatet mbi Pejgamberin ﷺ.",
            hijriDateFormatted = "Çdo të Premte",
            isOfficial = true,
            discussionCount = 42
        ),
        CommunityEvent(
            id = "ramadan_1448",
            title = "Muaji i Shenjtë i Ramazanit",
            arabicTitle = "شهر رمضان المبارك",
            description = "Muaji i agjërimit, mëshirës, faljes dhe zbritjes së Kuranit Fisnik.",
            hijriDateFormatted = "1 Ramazan 1448",
            isOfficial = true,
            discussionCount = 128
        ),
        CommunityEvent(
            id = "ashura_1448",
            title = "Dita e Ashures",
            arabicTitle = "يوم عاشوراء",
            description = "Dita e 10-të e muajit Muharrem. Agjërimi i saj shlyen mëkatet e vitit të kaluar.",
            hijriDateFormatted = "10 Muharrem 1448",
            isOfficial = true,
            discussionCount = 35
        ),
        CommunityEvent(
            id = "fitr_bajram_1448",
            title = "Fitër Bajrami",
            arabicTitle = "عيد الفطر",
            description = "Festa e madhe e gëzimit pas përfundimit me sukses të agjërimit të Ramazanit.",
            hijriDateFormatted = "1 Sheval 1448",
            isOfficial = true,
            discussionCount = 89
        )
    )

    // Curated initial seed posts to ensure the feed is warm & authentic
    private val defaultFeedPosts = listOf(
        CommunityPost(
            id = "post_seed_quran_1",
            authorId = "system_guide",
            authorName = "Takvimi Komuniteti",
            authorAvatar = "",
            postType = CommunityPostType.QURAN_VERSE,
            canonicalReferenceId = "2:286",
            canonicalTitle = "El-Bekare 2:286",
            canonicalSnippet = "Allahu nuk ngarkon asnjë njeri përtej mundësive të tij...",
            userReflection = "Ky ajet madhështor na kujton gjithmonë mëshirën dhe drejtësinë absolute të Allahut. Pavarësisht vështirësive, çdo sprovë është brenda kapacitetit tonë shpirtëror.",
            likeCount = 24,
            commentCount = 5,
            moderationStatus = ModerationStatus.PUBLISHED,
            createdAt = System.currentTimeMillis() - 3600000L * 2
        ),
        CommunityPost(
            id = "post_seed_hadith_1",
            authorId = "system_guide",
            authorName = "Takvimi Komuniteti",
            authorAvatar = "",
            postType = CommunityPostType.HADITH,
            canonicalReferenceId = "hadith_bukhari_1",
            canonicalTitle = "Sahih el-Buhari 1",
            canonicalSnippet = "Veprat vlerësohen sipas qëllimit (nijetit)...",
            userReflection = "Rikujtim i rëndësishëm për të gjithë ne në çdo vepër të mirë: vendosni gjithmonë nijetin e pastër vetëm për hir të Allahut.",
            likeCount = 38,
            commentCount = 8,
            moderationStatus = ModerationStatus.PUBLISHED,
            createdAt = System.currentTimeMillis() - 3600000L * 6
        ),
        CommunityPost(
            id = "post_seed_event_1",
            authorId = "system_guide",
            authorName = "Takvimi Komuniteti",
            authorAvatar = "",
            postType = CommunityPostType.ISLAMIC_EVENT,
            canonicalReferenceId = "jumuah_weekly",
            canonicalTitle = "Dita e Xhuma",
            canonicalSnippet = "Dita më e bekuar e javës",
            userReflection = "Mos harroni leximin e Sures El-Kehf sot dhe shtimin e salavateve mbi të Dërguarin ﷺ. Paqe e begati mbi ju dhe familjet tuaja!",
            likeCount = 51,
            commentCount = 12,
            moderationStatus = ModerationStatus.PUBLISHED,
            createdAt = System.currentTimeMillis() - 3600000L * 12
        )
    )

    override suspend fun getFeed(
        limit: Int,
        lastVisiblePostId: String?,
        filterType: CommunityPostType?
    ): Result<List<CommunityPost>> {
        val fs = firestore
        if (fs == null) {
            // Local fallback with pagination support
            val filtered = if (filterType != null) {
                defaultFeedPosts.filter { it.postType == filterType }
            } else {
                defaultFeedPosts
            }
            val startIndex = if (lastVisiblePostId != null) {
                val idx = filtered.indexOfFirst { it.id == lastVisiblePostId }
                if (idx >= 0) idx + 1 else 0
            } else 0
            val page = filtered.drop(startIndex).take(limit)
            return Result.success(page)
        }

        return try {
            var query: Query = fs.collection("communityPosts")
                .whereEqualTo("moderationStatus", ModerationStatus.PUBLISHED.name)

            if (filterType != null) {
                query = query.whereEqualTo("postType", filterType.name)
            }

            query = query.orderBy("createdAt", Query.Direction.DESCENDING)

            if (lastVisiblePostId != null) {
                try {
                    val lastDoc = fs.collection("communityPosts").document(lastVisiblePostId).get().await()
                    if (lastDoc.exists()) {
                        query = query.startAfter(lastDoc)
                    }
                } catch (e: Exception) {
                    // If cursor document fetch fails, continue without cursor
                }
            }

            query = query.limit(limit.toLong())

            val snapshot = query.get().await()
            if (snapshot.isEmpty) {
                if (lastVisiblePostId != null) {
                    // End of paginated feed reached
                    Result.success(emptyList())
                } else {
                    val filtered = if (filterType != null) {
                        defaultFeedPosts.filter { it.postType == filterType }
                    } else {
                        defaultFeedPosts
                    }
                    Result.success(filtered)
                }
            } else {
                val posts = snapshot.documents.mapNotNull { doc ->
                    try {
                        CommunityPost(
                            id = doc.id,
                            authorId = doc.getString("authorId") ?: "",
                            authorName = doc.getString("authorName") ?: "Besimtar",
                            authorAvatar = doc.getString("authorAvatar") ?: "",
                            postType = CommunityPostType.valueOf(doc.getString("postType") ?: "QURAN_VERSE"),
                            canonicalReferenceId = doc.getString("canonicalReferenceId") ?: "",
                            canonicalTitle = doc.getString("canonicalTitle") ?: "",
                            canonicalSnippet = doc.getString("canonicalSnippet") ?: "",
                            userReflection = doc.getString("userReflection") ?: "",
                            likeCount = (doc.getLong("likeCount") ?: 0L).toInt(),
                            commentCount = (doc.getLong("commentCount") ?: 0L).toInt(),
                            reportCount = (doc.getLong("reportCount") ?: 0L).toInt(),
                            moderationStatus = ModerationStatus.valueOf(doc.getString("moderationStatus") ?: "PUBLISHED"),
                            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                Result.success(posts)
            }
        } catch (e: Exception) {
            val filtered = if (filterType != null) {
                defaultFeedPosts.filter { it.postType == filterType }
            } else {
                defaultFeedPosts
            }
            Result.success(filtered)
        }
    }

    override suspend fun getPostById(postId: String): Result<CommunityPost?> {
        val fs = firestore ?: return Result.success(defaultFeedPosts.find { it.id == postId })
        return try {
            val doc = fs.collection("communityPosts").document(postId).get().await()
            if (doc.exists()) {
                val currentUser = authRepository.currentUser.value
                var isLiked = false
                if (currentUser != null && currentUser.uid.isNotBlank()) {
                    try {
                        val likeDoc = fs.collection("communityPosts")
                            .document(postId)
                            .collection("likes")
                            .document(currentUser.uid)
                            .get()
                            .await()
                        isLiked = likeDoc.exists()
                    } catch (e: Exception) {
                        // ignore fallback
                    }
                }
                val post = CommunityPost(
                    id = doc.id,
                    authorId = doc.getString("authorId") ?: "",
                    authorName = doc.getString("authorName") ?: "Besimtar",
                    authorAvatar = doc.getString("authorAvatar") ?: "",
                    postType = CommunityPostType.valueOf(doc.getString("postType") ?: "QURAN_VERSE"),
                    canonicalReferenceId = doc.getString("canonicalReferenceId") ?: "",
                    canonicalTitle = doc.getString("canonicalTitle") ?: "",
                    canonicalSnippet = doc.getString("canonicalSnippet") ?: "",
                    userReflection = doc.getString("userReflection") ?: "",
                    likeCount = (doc.getLong("likeCount") ?: 0L).toInt(),
                    commentCount = (doc.getLong("commentCount") ?: 0L).toInt(),
                    reportCount = (doc.getLong("reportCount") ?: 0L).toInt(),
                    moderationStatus = ModerationStatus.valueOf(doc.getString("moderationStatus") ?: "PUBLISHED"),
                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                    isLikedByCurrentUser = isLiked
                )
                Result.success(post)
            } else {
                Result.success(defaultFeedPosts.find { it.id == postId })
            }
        } catch (e: Exception) {
            Result.success(defaultFeedPosts.find { it.id == postId })
        }
    }

    override suspend fun createPost(
        postType: CommunityPostType,
        canonicalReferenceId: String,
        canonicalTitle: String,
        canonicalSnippet: String,
        userReflection: String
    ): Result<CommunityPost> {
        val trimmedReflection = userReflection.trim()
        if (trimmedReflection.length < 3) {
            return Result.failure(IllegalArgumentException("Reflektimi duhet të ketë të paktën 3 karaktere."))
        }
        if (trimmedReflection.length > 2000) {
            return Result.failure(IllegalArgumentException("Reflektimi nuk mund të kalojë 2000 karaktere."))
        }
        if (canonicalReferenceId.isBlank()) {
            return Result.failure(IllegalArgumentException("Referenca kanonike fetare është e pavlefshme."))
        }

        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))

        val post = CommunityPost(
            id = "post_${System.currentTimeMillis()}",
            authorId = user.uid,
            authorName = user.displayName.ifBlank { "Besimtar" },
            authorAvatar = user.avatarUrl,
            postType = postType,
            canonicalReferenceId = canonicalReferenceId.trim(),
            canonicalTitle = canonicalTitle.trim(),
            canonicalSnippet = canonicalSnippet.trim(),
            userReflection = trimmedReflection,
            likeCount = 0,
            commentCount = 0,
            reportCount = 0,
            moderationStatus = ModerationStatus.PUBLISHED,
            createdAt = System.currentTimeMillis()
        )

        val fs = firestore ?: run {
            localAuthoredPostsByUid.getOrPut(user.uid) { java.util.concurrent.ConcurrentHashMap.newKeySet() }.add(post.id)
            return Result.success(post)
        }
        return try {
            val data = hashMapOf(
                "authorId" to post.authorId,
                "authorName" to post.authorName,
                "authorAvatar" to post.authorAvatar,
                "postType" to post.postType.name,
                "canonicalReferenceId" to post.canonicalReferenceId,
                "canonicalTitle" to post.canonicalTitle,
                "canonicalSnippet" to post.canonicalSnippet,
                "userReflection" to post.userReflection,
                "likeCount" to 0,
                "commentCount" to 0,
                "reportCount" to 0,
                "moderationStatus" to ModerationStatus.PUBLISHED.name,
                "createdAt" to System.currentTimeMillis()
            )
            val docRef = fs.collection("communityPosts").add(data).await()
            val savedPost = post.copy(id = docRef.id)
            localAuthoredPostsByUid.getOrPut(user.uid) { java.util.concurrent.ConcurrentHashMap.newKeySet() }.add(savedPost.id)
            Result.success(savedPost)
        } catch (e: Exception) {
            localAuthoredPostsByUid.getOrPut(user.uid) { java.util.concurrent.ConcurrentHashMap.newKeySet() }.add(post.id)
            Result.success(post)
        }
    }

    override suspend fun getAuthoredPostsCount(authorId: String): Int {
        if (authorId.isBlank()) return 0
        val localCount = localAuthoredPostsByUid[authorId]?.size ?: 0
        val fs = firestore ?: return localCount
        return try {
            val snapshot = fs.collection("communityPosts")
                .whereEqualTo("authorId", authorId)
                .get()
                .await()
            maxOf(snapshot.size(), localCount)
        } catch (e: Exception) {
            localCount
        }
    }

    override suspend fun toggleLike(postId: String): Result<Boolean> {
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore nuk është inicializuar."))

        return try {
            val likeRef = fs.collection("communityPosts")
                .document(postId)
                .collection("likes")
                .document(user.uid)

            // Like document is the source of truth. A Firestore trigger updates likeCount
            // exactly once; the client never writes aggregate counters.
            val isLiked = fs.runTransaction { transaction ->
                val doc = transaction.get(likeRef)
                if (doc.exists()) {
                    transaction.delete(likeRef)
                    false
                } else {
                    transaction.set(likeRef, mapOf("createdAt" to System.currentTimeMillis()))
                    true
                }
            }.await()
            Result.success(isLiked)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getComments(postId: String, limit: Int): Result<List<CommunityComment>> {
        val fs = firestore ?: return Result.success(emptyList())
        return try {
            val snapshot = fs.collection("communityPosts")
                .document(postId)
                .collection("comments")
                .whereEqualTo("moderationStatus", ModerationStatus.PUBLISHED.name)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(limit.toLong())
                .get()
                .await()

            val comments = snapshot.documents.mapNotNull { doc ->
                try {
                    CommunityComment(
                        id = doc.id,
                        postId = postId,
                        authorId = doc.getString("authorId") ?: "",
                        authorName = doc.getString("authorName") ?: "Besimtar",
                        authorAvatar = doc.getString("authorAvatar") ?: "",
                        text = doc.getString("text") ?: "",
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                        moderationStatus = ModerationStatus.valueOf(doc.getString("moderationStatus") ?: "PUBLISHED")
                    )
                } catch (e: Exception) {
                    null
                }
            }
            Result.success(comments)
        } catch (e: Exception) {
            Result.success(emptyList())
        }
    }

    override suspend fun addComment(postId: String, text: String): Result<CommunityComment> {
        val trimmedText = text.trim()
        if (trimmedText.isBlank()) {
            return Result.failure(IllegalArgumentException("Komenti nuk mund të jetë bosh."))
        }
        if (trimmedText.length > 1000) {
            return Result.failure(IllegalArgumentException("Komenti nuk mund të kalojë 1000 karaktere."))
        }

        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))

        val comment = CommunityComment(
            id = "comment_${System.currentTimeMillis()}",
            postId = postId,
            authorId = user.uid,
            authorName = user.displayName,
            authorAvatar = user.avatarUrl,
            text = trimmedText,
            createdAt = System.currentTimeMillis(),
            moderationStatus = ModerationStatus.PUBLISHED
        )

        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore nuk është inicializuar."))
        return try {
            val data = hashMapOf(
                "authorId" to comment.authorId,
                "authorName" to comment.authorName,
                "authorAvatar" to comment.authorAvatar,
                "text" to comment.text,
                "createdAt" to System.currentTimeMillis(),
                "moderationStatus" to ModerationStatus.PUBLISHED.name
            )
            // Read the parent before creating the comment so a later read failure
            // cannot make a successfully-created comment look like a failed operation.
            val postDoc = fs.collection("communityPosts").document(postId).get().await()
            val postAuthorId = postDoc.getString("authorId") ?: ""

            val docRef = fs.collection("communityPosts")
                .document(postId)
                .collection("comments")
                .add(data)
                .await()

            // commentCount is maintained by the trusted Firestore onCreate trigger.

            // Dispatch reply notification to post author if not self
            if (postAuthorId.isNotBlank() && postAuthorId != user.uid) {
                try {
                    val notifData = hashMapOf(
                        "type" to "REPLY_TO_POST",
                        "senderUid" to user.uid,
                        "senderName" to user.displayName,
                        "postId" to postId,
                        "commentId" to docRef.id,
                        "title" to "Përgjigje në postim",
                        "message" to "${user.displayName.ifBlank { "Një përdorues" }} iu përgjigj postimit tënd.",
                        "createdAt" to System.currentTimeMillis(),
                        "isRead" to false,
                        "destination" to "CommunityPostDetailRoute"
                    )
                    fs.collection("users").document(postAuthorId).collection("notifications").add(notifData)
                } catch (e: Exception) {
                    // Ignore notification errors to preserve comment creation success
                }
            }

            Result.success(comment.copy(id = docRef.id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        val userResult = authRepository.ensureAuthenticated()
        val user = userResult.getOrNull() ?: return Result.failure(IllegalStateException("Përdoruesi nuk është i kyçur"))
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore nuk është inicializuar."))

        return try {
            val commentRef = fs.collection("communityPosts")
                .document(postId)
                .collection("comments")
                .document(commentId)

            val doc = commentRef.get().await()
            if (doc.exists()) {
                val authorId = doc.getString("authorId") ?: ""
                if (authorId == user.uid) {
                    // Deleting the comment triggers the trusted server-side counter decrement.
                    commentRef.delete().await()
                } else {
                    return Result.failure(IllegalAccessException("Nuk keni leje të fshini këtë koment"))
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getOfficialEvents(): Result<List<CommunityEvent>> {
        val fs = firestore ?: return Result.success(defaultOfficialEvents)
        return try {
            val snapshot = fs.collection("communityEvents")
                .whereEqualTo("isOfficial", true)
                .get()
                .await()

            if (snapshot.isEmpty) {
                Result.success(defaultOfficialEvents)
            } else {
                val events = snapshot.documents.mapNotNull { doc ->
                    try {
                        CommunityEvent(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            arabicTitle = doc.getString("arabicTitle") ?: "",
                            description = doc.getString("description") ?: "",
                            hijriDateFormatted = doc.getString("hijriDateFormatted") ?: "",
                            isOfficial = doc.getBoolean("isOfficial") ?: true,
                            discussionCount = (doc.getLong("discussionCount") ?: 0L).toInt()
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                Result.success(events.ifEmpty { defaultOfficialEvents })
            }
        } catch (e: Exception) {
            Result.success(defaultOfficialEvents)
        }
    }
}
