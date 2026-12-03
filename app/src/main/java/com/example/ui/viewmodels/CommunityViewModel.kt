package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.community.*
import com.example.data.repository.community.*
import com.example.data.repository.cosmetics.CosmeticRepository
import com.example.data.repository.cosmetics.FirebaseCosmeticRepositoryImpl
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed interface CommunityFeedUiState {
    object Loading : CommunityFeedUiState
    data class Success(val posts: List<CommunityPost>) : CommunityFeedUiState
    data class Error(val message: String) : CommunityFeedUiState
}

class CommunityViewModel(application: Application) : AndroidViewModel(application) {

    val authRepository: AuthRepository = FirebaseAuthRepositoryImpl(application)
    val communityRepository: CommunityRepository = FirebaseCommunityRepositoryImpl(application, authRepository)
    val challengeRepository: DhikrChallengeRepository = FirebaseDhikrChallengeRepositoryImpl(application, authRepository)
    val moderationRepository: CommunityModerationRepository = FirebaseCommunityModerationRepositoryImpl(application, authRepository)
    val cosmeticRepository: CosmeticRepository = FirebaseCosmeticRepositoryImpl(application)
    val userPreferencesRepository = com.example.data.repository.UserPreferencesRepository(application)
    val leaderboardRepository: CommunityLeaderboardRepository = FirebaseCommunityLeaderboardRepositoryImpl(
        context = application,
        authRepository = authRepository,
        userPreferencesRepository = userPreferencesRepository,
        cosmeticRepository = cosmeticRepository
    )

    val currentUser: StateFlow<CommunityUser?> = authRepository.currentUser
    val isAnonymous: StateFlow<Boolean> = authRepository.isAnonymous

    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex: StateFlow<Int> = _selectedTabIndex.asStateFlow()

    // Community Leaderboard & Milestones States
    private val _selectedLeaderboardPeriod = MutableStateFlow(LeaderboardPeriod.ALL_TIME)
    val selectedLeaderboardPeriod: StateFlow<LeaderboardPeriod> = _selectedLeaderboardPeriod.asStateFlow()

    private val _selectedLeaderboardCategory = MutableStateFlow(LeaderboardCategory.OVERALL_KHAIR)
    val selectedLeaderboardCategory: StateFlow<LeaderboardCategory> = _selectedLeaderboardCategory.asStateFlow()

    private val _leaderboardEntries = MutableStateFlow<List<CommunityLeaderboardEntry>>(emptyList())
    val leaderboardEntries: StateFlow<List<CommunityLeaderboardEntry>> = _leaderboardEntries.asStateFlow()

    private val _userContribution = MutableStateFlow<CommunityLeaderboardEntry?>(null)
    val userContribution: StateFlow<CommunityLeaderboardEntry?> = _userContribution.asStateFlow()

    private val _globalMilestones = MutableStateFlow<List<CommunityMilestone>>(emptyList())
    val globalMilestones: StateFlow<List<CommunityMilestone>> = _globalMilestones.asStateFlow()

    private val _privacySettings = MutableStateFlow(CommunityPrivacySettings())
    val privacySettings: StateFlow<CommunityPrivacySettings> = _privacySettings.asStateFlow()

    private val _isLoadingLeaderboard = MutableStateFlow(false)
    val isLoadingLeaderboard: StateFlow<Boolean> = _isLoadingLeaderboard.asStateFlow()

    private val _feedState = MutableStateFlow<CommunityFeedUiState>(CommunityFeedUiState.Loading)
    val feedState: StateFlow<CommunityFeedUiState> = _feedState.asStateFlow()

    private val _feedPosts = MutableStateFlow<List<CommunityPost>>(emptyList())
    val feedPosts: StateFlow<List<CommunityPost>> = _feedPosts.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _hasMorePosts = MutableStateFlow(true)
    val hasMorePosts: StateFlow<Boolean> = _hasMorePosts.asStateFlow()

    private val _challenges = MutableStateFlow<List<DhikrChallenge>>(emptyList())
    val challenges: StateFlow<List<DhikrChallenge>> = _challenges.asStateFlow()

    private val _events = MutableStateFlow<List<CommunityEvent>>(emptyList())
    val events: StateFlow<List<CommunityEvent>> = _events.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _currentPostDetail = MutableStateFlow<CommunityPost?>(null)
    val currentPostDetail: StateFlow<CommunityPost?> = _currentPostDetail.asStateFlow()

    private val _postComments = MutableStateFlow<List<CommunityComment>>(emptyList())
    val postComments: StateFlow<List<CommunityComment>> = _postComments.asStateFlow()

    private val _isSubmittingComment = MutableStateFlow(false)
    val isSubmittingComment: StateFlow<Boolean> = _isSubmittingComment.asStateFlow()

    private val _currentChallengeDetail = MutableStateFlow<DhikrChallenge?>(null)
    val currentChallengeDetail: StateFlow<DhikrChallenge?> = _currentChallengeDetail.asStateFlow()

    private val _currentParticipantState = MutableStateFlow<DhikrChallengeParticipant?>(null)
    val currentParticipantState: StateFlow<DhikrChallengeParticipant?> = _currentParticipantState.asStateFlow()

    private val _todayProgress = MutableStateFlow<DhikrDailyProgress?>(null)
    val todayProgress: StateFlow<DhikrDailyProgress?> = _todayProgress.asStateFlow()

    private val _currentEventDetail = MutableStateFlow<CommunityEvent?>(null)
    val currentEventDetail: StateFlow<CommunityEvent?> = _currentEventDetail.asStateFlow()

    private val _eventPosts = MutableStateFlow<List<CommunityPost>>(emptyList())
    val eventPosts: StateFlow<List<CommunityPost>> = _eventPosts.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.ensureAuthenticated()
            loadFeedForCurrentTab()
            observePrivacySettings()
            observeGlobalMilestones()
            loadLeaderboardData()
        }
    }

    fun selectTab(index: Int) {
        _selectedTabIndex.value = index
        loadFeedForCurrentTab()
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            loadFeedForCurrentTab()
            if (_selectedTabIndex.value == 5) {
                loadLeaderboardData()
            }
            _isRefreshing.value = false
        }
    }

    private fun getCurrentTabFilter(): CommunityPostType? {
        return when (_selectedTabIndex.value) {
            2 -> CommunityPostType.QURAN_VERSE
            3 -> CommunityPostType.HADITH
            4 -> CommunityPostType.ISLAMIC_EVENT
            else -> null
        }
    }

    private fun loadFeedForCurrentTab() {
        if (_selectedTabIndex.value == 1) {
            loadChallenges()
            return
        }
        if (_selectedTabIndex.value == 4) {
            loadOfficialEvents()
            _feedPosts.value = emptyList()
            _feedState.value = CommunityFeedUiState.Success(emptyList())
            _hasMorePosts.value = false
            return
        }
        if (_selectedTabIndex.value == 5) {
            loadLeaderboardData()
            return
        }
        loadFeed(getCurrentTabFilter())
    }

    private fun observePrivacySettings() {
        viewModelScope.launch {
            leaderboardRepository.observePrivacySettings().collect { settings ->
                _privacySettings.value = settings
                loadLeaderboardData()
            }
        }
    }

    private fun observeGlobalMilestones() {
        viewModelScope.launch {
            leaderboardRepository.observeGlobalMilestones().collect { milestones ->
                _globalMilestones.value = milestones
            }
        }
    }

    fun selectLeaderboardPeriod(period: LeaderboardPeriod) {
        _selectedLeaderboardPeriod.value = period
        loadLeaderboardData()
    }

    fun selectLeaderboardCategory(category: LeaderboardCategory) {
        _selectedLeaderboardCategory.value = category
        loadLeaderboardData()
    }

    fun loadLeaderboardData() {
        viewModelScope.launch {
            _isLoadingLeaderboard.value = true
            val period = _selectedLeaderboardPeriod.value
            val category = _selectedLeaderboardCategory.value

            val myContributionResult = leaderboardRepository.getMyContribution(period, category)
            _userContribution.value = myContributionResult.getOrNull()

            val leaderboardResult = leaderboardRepository.getLeaderboard(period, category)
            leaderboardResult.onSuccess { entries ->
                _leaderboardEntries.value = entries
            }

            val milestonesResult = leaderboardRepository.getGlobalMilestones()
            milestonesResult.onSuccess { milestones ->
                _globalMilestones.value = milestones
            }

            _isLoadingLeaderboard.value = false
        }
    }

    fun toggleLeaderboardOptIn() {
        viewModelScope.launch {
            val current = _privacySettings.value
            val updated = current.copy(optInLeaderboard = !current.optInLeaderboard)
            leaderboardRepository.updatePrivacySettings(updated)
            _privacySettings.value = updated
            loadLeaderboardData()
        }
    }

    fun updatePrivacySettings(settings: CommunityPrivacySettings) {
        viewModelScope.launch {
            leaderboardRepository.updatePrivacySettings(settings)
            _privacySettings.value = settings
            loadLeaderboardData()
        }
    }

    fun loadOfficialEvents() {
        viewModelScope.launch {
            val result = communityRepository.getOfficialEvents()
            result.onSuccess { officialList ->
                _events.value = officialList
            }
        }
    }

    fun loadFeed(filterType: CommunityPostType? = null) {
        viewModelScope.launch {
            _feedState.value = CommunityFeedUiState.Loading
            _hasMorePosts.value = true
            val blockedResult = moderationRepository.getBlockedUserIds()
            val blockedUsers = blockedResult.getOrDefault(emptySet())

            val pageSize = 15
            val result = communityRepository.getFeed(limit = pageSize, filterType = filterType)
            result.onSuccess { posts ->
                val visiblePosts = posts.filter { it.authorId !in blockedUsers }
                _feedPosts.value = visiblePosts
                _hasMorePosts.value = posts.size >= pageSize
                _feedState.value = CommunityFeedUiState.Success(visiblePosts)
            }.onFailure { error ->
                _feedState.value = CommunityFeedUiState.Error(error.localizedMessage ?: "Gabim gjatë ngarkimit të postimeve")
            }
        }
    }

    fun loadMorePosts() {
        if (_isLoadingMore.value || !_hasMorePosts.value || _selectedTabIndex.value == 3) return
        val currentPosts = _feedPosts.value
        val lastPostId = currentPosts.lastOrNull()?.id ?: return

        viewModelScope.launch {
            _isLoadingMore.value = true
            val blockedResult = moderationRepository.getBlockedUserIds()
            val blockedUsers = blockedResult.getOrDefault(emptySet())

            val pageSize = 15
            val filterType = getCurrentTabFilter()
            val result = communityRepository.getFeed(
                limit = pageSize,
                lastVisiblePostId = lastPostId,
                filterType = filterType
            )

            result.onSuccess { newPosts ->
                val visibleNewPosts = newPosts.filter { it.authorId !in blockedUsers }
                val updatedList = (currentPosts + visibleNewPosts).distinctBy { it.id }
                _feedPosts.value = updatedList
                _hasMorePosts.value = newPosts.size >= pageSize
                _feedState.value = CommunityFeedUiState.Success(updatedList)
            }
            _isLoadingMore.value = false
        }
    }

    private fun loadChallenges() {
        viewModelScope.launch {
            val result = challengeRepository.getChallenges()
            result.onSuccess { list ->
                _challenges.value = list
            }
        }
    }

    private fun loadEvents() {
        viewModelScope.launch {
            val result = communityRepository.getOfficialEvents()
            result.onSuccess { list ->
                _events.value = list
            }
        }
    }

    fun toggleLike(postId: String) {
        viewModelScope.launch {
            val currentState = _feedState.value
            if (currentState is CommunityFeedUiState.Success) {
                val updatedPosts = currentState.posts.map { post ->
                    if (post.id == postId) {
                        val newLiked = !post.isLikedByCurrentUser
                        val delta = if (newLiked) 1 else -1
                        post.copy(
                            isLikedByCurrentUser = newLiked,
                            likeCount = (post.likeCount + delta).coerceAtLeast(0)
                        )
                    } else post
                }
                _feedState.value = CommunityFeedUiState.Success(updatedPosts)
            }
            communityRepository.toggleLike(postId)
        }
    }

    fun createPost(
        postType: CommunityPostType,
        canonicalReferenceId: String,
        canonicalTitle: String,
        canonicalSnippet: String = "",
        userReflection: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = communityRepository.createPost(
                postType = postType,
                canonicalReferenceId = canonicalReferenceId,
                canonicalTitle = canonicalTitle,
                canonicalSnippet = canonicalSnippet,
                userReflection = userReflection
            )
            result.onSuccess {
                loadFeedForCurrentTab()
                onSuccess()
            }.onFailure { error ->
                onError(error.localizedMessage ?: "Ndodhi një gabim gjatë krijimit të postimit")
            }
        }
    }

    fun createChallenge(
        challenge: DhikrChallenge,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = challengeRepository.createChallenge(challenge)
            result.onSuccess {
                loadChallenges()
                onSuccess()
            }
        }
    }

    fun joinChallenge(challengeId: String, shareProgress: Boolean = false, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = challengeRepository.joinChallenge(challengeId, shareProgress)
            result.onSuccess {
                loadChallenges()
                loadChallengeDetail(challengeId)
                onSuccess()
            }
        }
    }

    fun leaveChallenge(challengeId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = challengeRepository.leaveChallenge(challengeId)
            result.onSuccess {
                loadChallenges()
                loadChallengeDetail(challengeId)
                onSuccess()
            }
        }
    }

    fun updateSharingPreference(challengeId: String, shareProgress: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = challengeRepository.updateSharingPreference(challengeId, shareProgress)
            result.onSuccess {
                loadChallengeDetail(challengeId)
                onSuccess()
            }
        }
    }

    fun reportContent(
        targetType: ModerationTargetType,
        targetId: String,
        reason: ModerationReason,
        description: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = moderationRepository.reportContent(targetType, targetId, reason, description)
            result.onSuccess {
                onSuccess()
            }
        }
    }

    fun blockUser(blockedUid: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = moderationRepository.blockUser(blockedUid)
            result.onSuccess {
                loadFeedForCurrentTab()
                onSuccess()
            }
        }
    }

    fun loadPostDetail(postId: String) {
        viewModelScope.launch {
            val postResult = communityRepository.getPostById(postId)
            _currentPostDetail.value = postResult.getOrNull()
            loadComments(postId)
        }
    }

    fun loadComments(postId: String) {
        viewModelScope.launch {
            val blockedResult = moderationRepository.getBlockedUserIds()
            val blockedUsers = blockedResult.getOrDefault(emptySet())
            val commentsResult = communityRepository.getComments(postId)
            commentsResult.onSuccess { list ->
                _postComments.value = list.filter { it.authorId !in blockedUsers }
            }
        }
    }

    private val _selectedUserProfile = MutableStateFlow<CommunityUser?>(null)
    val selectedUserProfile: StateFlow<CommunityUser?> = _selectedUserProfile.asStateFlow()

    fun showUserProfile(user: CommunityUser) {
        _selectedUserProfile.value = user
    }

    fun showUserProfileById(uid: String, displayName: String, avatarUrl: String = "") {
        val currentUid = authRepository.currentUser.value?.uid
        val isSelf = uid == currentUid || (currentUid == null && uid == "local_anonymous_user")
        val selfEquipped = if (isSelf) cosmeticRepository.equippedCosmeticsFlow.value else null

        _selectedUserProfile.value = CommunityUser(
            uid = uid,
            displayName = displayName,
            avatarUrl = avatarUrl,
            isAnonymous = false,
            activeAvatarFrameId = selfEquipped?.activeAvatarFrameId,
            activeProfileBackgroundId = selfEquipped?.activeProfileBackgroundId,
            activeBadgeId = selfEquipped?.activeBadgeId
        )

        // If not self, fetch public active cosmetic pointers from user document
        if (!isSelf && uid.isNotBlank() && uid != "local_anonymous_user") {
            viewModelScope.launch {
                try {
                    val db = FirebaseFirestore.getInstance()
                    val doc = db.collection("users").document(uid).get().await()
                    if (doc.exists() && _selectedUserProfile.value?.uid == uid) {
                        _selectedUserProfile.value = _selectedUserProfile.value?.copy(
                            activeAvatarFrameId = doc.getString("activeAvatarFrameId"),
                            activeProfileBackgroundId = doc.getString("activeProfileBackgroundId"),
                            activeBadgeId = doc.getString("activeBadgeId")
                        )
                    }
                } catch (e: Exception) {
                    // Graceful fallback to initial state
                }
            }
        }
    }

    fun clearUserProfile() {
        _selectedUserProfile.value = null
    }

    fun addComment(postId: String, text: String, onSuccess: () -> Unit = {}) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _isSubmittingComment.value = true
            val result = communityRepository.addComment(postId, text)
            result.onSuccess { comment ->
                _postComments.value = _postComments.value + comment
                _currentPostDetail.value = _currentPostDetail.value?.let {
                    it.copy(commentCount = it.commentCount + 1)
                }
                onSuccess()
            }
            _isSubmittingComment.value = false
        }
    }

    fun deleteComment(postId: String, commentId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = communityRepository.deleteComment(postId, commentId)
            result.onSuccess {
                _postComments.value = _postComments.value.filter { it.id != commentId }
                _currentPostDetail.value = _currentPostDetail.value?.let {
                    it.copy(commentCount = (it.commentCount - 1).coerceAtLeast(0))
                }
                onSuccess()
            }
        }
    }

    fun unblockUser(blockedUid: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = moderationRepository.unblockUser(blockedUid)
            result.onSuccess {
                loadFeedForCurrentTab()
                onSuccess()
            }
        }
    }

    fun loadChallengeDetail(challengeId: String) {
        viewModelScope.launch {
            val challengeResult = challengeRepository.getChallengeById(challengeId)
            _currentChallengeDetail.value = challengeResult.getOrNull()

            val participantResult = challengeRepository.getUserParticipantState(challengeId)
            _currentParticipantState.value = participantResult.getOrNull()

            val today = java.time.LocalDate.now(java.time.ZoneId.systemDefault()).toString()
            val progressResult = challengeRepository.getDailyProgress(challengeId, today)
            _todayProgress.value = progressResult.getOrNull()
        }
    }

    fun recordProgress(challengeId: String, addedCount: Int, onSuccess: () -> Unit = {}) {
        if (addedCount <= 0) return
        viewModelScope.launch {
            val today = java.time.LocalDate.now(java.time.ZoneId.systemDefault()).toString()
            val result = challengeRepository.recordProgress(challengeId, today, addedCount)
            result.onSuccess { progress ->
                _todayProgress.value = progress
                loadChallengeDetail(challengeId)
                onSuccess()
            }
        }
    }

    fun syncPendingDhikrProgress() {
        viewModelScope.launch {
            challengeRepository.syncPendingProgress()
        }
    }

    fun loadEventDetail(eventId: String) {
        viewModelScope.launch {
            val eventsResult = communityRepository.getOfficialEvents()
            val event = eventsResult.getOrDefault(emptyList()).find { it.id == eventId }
            _currentEventDetail.value = event
            val postsResult = communityRepository.getFeed(limit = 30, filterType = CommunityPostType.ISLAMIC_EVENT)
            postsResult.onSuccess { posts ->
                _eventPosts.value = posts.filter { it.canonicalReferenceId == eventId }
            }
        }
    }

    fun updateDisplayName(name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.updateDisplayName(name)
            onSuccess()
        }
    }
}
