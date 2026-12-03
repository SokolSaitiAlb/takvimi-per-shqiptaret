package com.example.data.repository.community

import android.content.Context
import com.example.data.datastore.OnboardingDataStore
import com.example.data.models.community.CommunityUser
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepositoryImpl(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : AuthRepository {

    private val onboardingDataStore = OnboardingDataStore(context)

    private val auth: FirebaseAuth? by lazy {
        try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    private val _currentUser = MutableStateFlow<CommunityUser?>(null)
    override val currentUser: StateFlow<CommunityUser?> = _currentUser.asStateFlow()

    private val _isAnonymous = MutableStateFlow(true)
    override val isAnonymous: StateFlow<Boolean> = _isAnonymous.asStateFlow()

    init {
        scope.launch {
            listenAuthState()
        }
    }

    private suspend fun listenAuthState() {
        val authInstance = auth
        if (authInstance != null) {
            authInstance.addAuthStateListener { fbAuth ->
                val fbUser = fbAuth.currentUser
                if (fbUser != null) {
                    mapFirebaseUserToCommunityUser(fbUser)
                } else {
                    _currentUser.value = null
                    _isAnonymous.value = true
                }
            }
            authInstance.currentUser?.let { mapFirebaseUserToCommunityUser(it) }
        } else {
            // Local fallback user for offline / test environments
            val fallbackName = onboardingDataStore.userNameFlow.first()
            _currentUser.value = CommunityUser(
                uid = "local_anonymous_user",
                displayName = fallbackName.ifBlank { "Besimtar" },
                isAnonymous = true
            )
            _isAnonymous.value = true
        }
    }

    private fun mapFirebaseUserToCommunityUser(fbUser: FirebaseUser) {
        val name = fbUser.displayName ?: ""
        _isAnonymous.value = fbUser.isAnonymous
        _currentUser.value = CommunityUser(
            uid = fbUser.uid,
            displayName = if (name.isNotBlank()) name else (if (fbUser.isAnonymous) "Besimtar" else "Përdorues"),
            avatarUrl = fbUser.photoUrl?.toString() ?: "",
            isAnonymous = fbUser.isAnonymous,
            createdAt = fbUser.metadata?.creationTimestamp ?: System.currentTimeMillis()
        )
    }

    override suspend fun ensureAuthenticated(): Result<CommunityUser> {
        val current = _currentUser.value
        if (current != null && current.uid.isNotBlank()) {
            return Result.success(current)
        }

        val authInstance = auth
        if (authInstance != null) {
            return try {
                val existingUser = authInstance.currentUser
                if (existingUser != null) {
                    mapFirebaseUserToCommunityUser(existingUser)
                    Result.success(_currentUser.value ?: CommunityUser(uid = existingUser.uid, displayName = "Besimtar"))
                } else {
                    val authResult = authInstance.signInAnonymously().await()
                    val user = authResult.user
                    if (user != null) {
                        mapFirebaseUserToCommunityUser(user)
                        Result.success(_currentUser.value ?: CommunityUser(uid = user.uid, displayName = "Besimtar"))
                    } else {
                        Result.failure(IllegalStateException("Firebase user was null after sign in"))
                    }
                }
            } catch (e: Exception) {
                // Fallback for offline / emulator without Google Play Services
                val fallbackName = onboardingDataStore.userNameFlow.first()
                val fallbackUser = CommunityUser(
                    uid = "local_anon_${System.currentTimeMillis()}",
                    displayName = fallbackName.ifBlank { "Besimtar" },
                    isAnonymous = true
                )
                _currentUser.value = fallbackUser
                Result.success(fallbackUser)
            }
        } else {
            val fallbackName = onboardingDataStore.userNameFlow.first()
            val fallbackUser = CommunityUser(
                uid = "local_anon_${System.currentTimeMillis()}",
                displayName = fallbackName.ifBlank { "Besimtar" },
                isAnonymous = true
            )
            _currentUser.value = fallbackUser
            return Result.success(fallbackUser)
        }
    }

    override suspend fun updateDisplayName(name: String): Result<Unit> {
        return try {
            val current = _currentUser.value
            if (current != null) {
                _currentUser.value = current.copy(displayName = name)
            }
            onboardingDataStore.saveUserProfile(name, "", "")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return try {
            auth?.signOut()
            _currentUser.value = null
            _isAnonymous.value = true
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
