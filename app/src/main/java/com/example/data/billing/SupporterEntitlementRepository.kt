package com.example.data.billing

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages verified supporter entitlements with strict UID isolation, offline caching,
 * and server-authoritative synchronization.
 */
class SupporterEntitlementRepository(
    private val context: Context,
    private val verifier: SupporterEntitlementVerifier = DefaultSupporterEntitlementVerifier(),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) {

    companion object {
        private const val TAG = "SupporterEntitlementRepo"
        private const val PREFS_NAME = "takvimi_supporter_entitlement_prefs"
        private const val KEY_PREFIX_IS_ACTIVE = "entitlement_active_"
        private const val KEY_PREFIX_PRODUCT_ID = "entitlement_product_"
        private const val KEY_PREFIX_EXPIRY = "entitlement_expiry_"
        private const val KEY_PREFIX_STATUS = "entitlement_status_"
        private const val KEY_PREFIX_VERIFIED = "entitlement_verified_"
        private const val KEY_PREFIX_TOKEN_HASH = "entitlement_token_hash_"
        private const val KEY_PREFIX_AUTO_RENEWING = "entitlement_auto_renewing_"
        private const val KEY_LAST_SYNCED_UID = "last_synced_uid"

        // Cache policy: Grace period of 3 days offline if verified
        const val OFFLINE_GRACE_PERIOD_MILLIS = 3L * 24 * 60 * 60 * 1000
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Current active UID tracking
    private var currentActiveUid: String? = null

    // StateFlow for current active user's entitlement
    private val _entitlementFlow = MutableStateFlow(SupporterEntitlement())
    val entitlementFlow: StateFlow<SupporterEntitlement> = _entitlementFlow.asStateFlow()

    // Deduplication registry of processed purchase token hashes (thread-safe)
    private val processedTokenHashes = ConcurrentHashMap.newKeySet<String>()

    init {
        val lastUid = prefs.getString(KEY_LAST_SYNCED_UID, null)
        onUserAuthenticated(lastUid)
    }

    /**
     * Account switching & UID isolation handler.
     * When user switches accounts (User A -> User B), immediately clears stale StateFlow
     * and loads user-specific cached verified entitlement for User B.
     */
    @Synchronized
    fun onUserAuthenticated(newUid: String?) {
        val sanitizedUid = newUid?.trim()?.ifEmpty { null }
        if (currentActiveUid == sanitizedUid && _entitlementFlow.value.userId == sanitizedUid) {
            return
        }

        Log.d(TAG, "User authentication context changed: ${currentActiveUid ?: "GUEST"} -> ${sanitizedUid ?: "GUEST"}")
        currentActiveUid = sanitizedUid
        prefs.edit().putString(KEY_LAST_SYNCED_UID, sanitizedUid).apply()

        if (sanitizedUid == null) {
            // Unauthenticated guest user
            _entitlementFlow.value = SupporterEntitlement(
                isActive = false,
                status = EntitlementStatus.NOT_SUPPORTER,
                source = EntitlementSource.NONE,
                userId = null
            )
            return
        }

        // Load UID-isolated cached entitlement
        val cached = loadCachedEntitlement(sanitizedUid)
        _entitlementFlow.value = cached

        // Trigger remote sync in background if online
        scope.launch {
            syncRemoteEntitlement(sanitizedUid)
        }
    }

    /**
     * Loads UID-isolated cached entitlement from persistent preferences.
     */
    private fun loadCachedEntitlement(uid: String): SupporterEntitlement {
        val isActive = prefs.getBoolean(KEY_PREFIX_IS_ACTIVE + uid, false)
        val productId = prefs.getString(KEY_PREFIX_PRODUCT_ID + uid, null)
        val expiryTime = prefs.getLong(KEY_PREFIX_EXPIRY + uid, 0L)
        val isVerified = prefs.getBoolean(KEY_PREFIX_VERIFIED + uid, false)
        val tokenHash = prefs.getString(KEY_PREFIX_TOKEN_HASH + uid, null)
        val autoRenewing = prefs.getBoolean(KEY_PREFIX_AUTO_RENEWING + uid, true)
        val statusName = prefs.getString(KEY_PREFIX_STATUS + uid, EntitlementStatus.NOT_SUPPORTER.name)
        val status = try {
            EntitlementStatus.valueOf(statusName ?: EntitlementStatus.NOT_SUPPORTER.name)
        } catch (_: Exception) {
            EntitlementStatus.NOT_SUPPORTER
        }

        val now = System.currentTimeMillis()
        val isExpired = expiryTime > 0L && (now > (expiryTime + OFFLINE_GRACE_PERIOD_MILLIS))

        return if (isActive && isVerified && !isExpired && productId != null) {
            val resolvedStatus = when {
                !autoRenewing && expiryTime > now -> EntitlementStatus.CANCELLED_BUT_ACTIVE
                expiryTime in 1..now -> EntitlementStatus.CANCELLED_BUT_ACTIVE
                else -> EntitlementStatus.ACTIVE_SUPPORTER
            }
            SupporterEntitlement(
                isActive = true,
                productId = productId,
                purchaseTokenHash = tokenHash,
                expiryTimeMillis = expiryTime,
                autoRenewing = autoRenewing,
                isVerified = true,
                status = resolvedStatus,
                source = EntitlementSource.CACHED_VERIFIED,
                userId = uid
            )
        } else if (isExpired && isActive) {
            SupporterEntitlement(
                isActive = false,
                productId = productId,
                purchaseTokenHash = tokenHash,
                expiryTimeMillis = expiryTime,
                autoRenewing = false,
                isVerified = isVerified,
                status = EntitlementStatus.EXPIRED_SUPPORTER,
                source = EntitlementSource.NONE,
                userId = uid
            )
        } else {
            SupporterEntitlement(
                isActive = false,
                status = status,
                source = EntitlementSource.NONE,
                userId = uid
            )
        }
    }

    /**
     * Persists UID-isolated cached entitlement.
     */
    private fun persistCachedEntitlement(uid: String, entitlement: SupporterEntitlement) {
        prefs.edit()
            .putBoolean(KEY_PREFIX_IS_ACTIVE + uid, entitlement.isActive)
            .putString(KEY_PREFIX_PRODUCT_ID + uid, entitlement.productId)
            .putLong(KEY_PREFIX_EXPIRY + uid, entitlement.expiryTimeMillis ?: 0L)
            .putBoolean(KEY_PREFIX_VERIFIED + uid, entitlement.isVerified)
            .putString(KEY_PREFIX_TOKEN_HASH + uid, entitlement.purchaseTokenHash)
            .putBoolean(KEY_PREFIX_AUTO_RENEWING + uid, entitlement.autoRenewing)
            .putString(KEY_PREFIX_STATUS + uid, entitlement.status.name)
            .apply()
    }

    /**
     * Processes a Google Play purchase through the verification boundary in an idempotent manner.
     */
    suspend fun processPurchase(
        purchaseToken: String,
        productId: String,
        targetUid: String? = currentActiveUid,
        isAutoRenewing: Boolean = true
    ): VerificationResult = withContext(Dispatchers.IO) {
        val tokenHash = BillingTokenSanitizer.hashToken(purchaseToken)
        val redactedToken = BillingTokenSanitizer.redactToken(purchaseToken)

        // Idempotency: check if already processed in this runtime session
        val isFirstTime = processedTokenHashes.add(tokenHash)
        Log.d(TAG, "Processing purchase: product=$productId, token=$redactedToken, isNewSessionToken=$isFirstTime, autoRenewing=$isAutoRenewing")

        // Execute verification boundary
        val result = if (!BillingProductValidator.isValidSupporterProduct(productId)) {
            Log.w(TAG, "Purchase processing rejected: Invalid product $productId")
            VerificationResult.Failed("Produkt i pavlefshëm", isTransient = false)
        } else {
            verifier.verifyPurchase(purchaseToken, productId, targetUid, isAutoRenewing)
        }

        when (result) {
            is VerificationResult.Verified -> {
                val now = System.currentTimeMillis()
                val expiry = result.expiryTimeMillis ?: (now + 30L * 24 * 60 * 60 * 1000)
                val isExpired = now > expiry
                val resolvedStatus = when {
                    isExpired -> EntitlementStatus.EXPIRED_SUPPORTER
                    !result.autoRenewing -> EntitlementStatus.CANCELLED_BUT_ACTIVE
                    else -> EntitlementStatus.ACTIVE_SUPPORTER
                }

                val entitlement = SupporterEntitlement(
                    isActive = !isExpired,
                    productId = productId,
                    purchaseTokenHash = tokenHash,
                    orderId = result.orderId,
                    expiryTimeMillis = expiry,
                    autoRenewing = result.autoRenewing,
                    isVerified = true,
                    status = resolvedStatus,
                    source = EntitlementSource.GOOGLE_PLAY_VERIFIED,
                    lastVerifiedTimestamp = now,
                    userId = targetUid
                )

                _entitlementFlow.value = entitlement
                if (targetUid != null) {
                    persistCachedEntitlement(targetUid, entitlement)
                    syncToFirestore(targetUid, entitlement)
                }
            }
            is VerificationResult.Pending -> {
                val entitlement = SupporterEntitlement(
                    isActive = false,
                    productId = productId,
                    purchaseTokenHash = tokenHash,
                    isVerified = false,
                    status = EntitlementStatus.VERIFICATION_PENDING,
                    source = EntitlementSource.PENDING,
                    userId = targetUid
                )
                _entitlementFlow.value = entitlement
                if (targetUid != null) {
                    persistCachedEntitlement(targetUid, entitlement)
                }
            }
            is VerificationResult.Failed -> {
                val entitlement = SupporterEntitlement(
                    isActive = false,
                    productId = productId,
                    isVerified = false,
                    status = EntitlementStatus.VERIFICATION_FAILED,
                    source = EntitlementSource.NONE,
                    userId = targetUid
                )
                _entitlementFlow.value = entitlement
                if (targetUid != null) {
                    persistCachedEntitlement(targetUid, entitlement)
                }
            }
        }

        result
    }

    /**
     * Sets unverified pending state when purchase is in PENDING state.
     */
    fun setPendingPurchase(productId: String?, purchaseToken: String?, targetUid: String? = currentActiveUid) {
        val tokenHash = BillingTokenSanitizer.hashToken(purchaseToken)
        val entitlement = SupporterEntitlement(
            isActive = false,
            productId = productId,
            purchaseTokenHash = tokenHash,
            isVerified = false,
            status = EntitlementStatus.PURCHASE_PENDING,
            source = EntitlementSource.PENDING,
            userId = targetUid
        )
        _entitlementFlow.value = entitlement
        if (targetUid != null) {
            persistCachedEntitlement(targetUid, entitlement)
        }
    }

    /**
     * Clears entitlement when subscription is cancelled or no purchases exist.
     */
    fun setNoEntitlement(targetUid: String? = currentActiveUid) {
        val entitlement = SupporterEntitlement(
            isActive = false,
            status = EntitlementStatus.NOT_SUPPORTER,
            source = EntitlementSource.NONE,
            userId = targetUid
        )
        _entitlementFlow.value = entitlement
        if (targetUid != null) {
            persistCachedEntitlement(targetUid, entitlement)
            scope.launch {
                try {
                    val db = FirebaseFirestore.getInstance()
                    db.collection("users").document(targetUid)
                        .collection("entitlements").document("supporter")
                        .set(mapOf(
                            "isActive" to false,
                            "status" to EntitlementStatus.NOT_SUPPORTER.name,
                            "updatedAt" to System.currentTimeMillis()
                        ), SetOptions.merge()).await()
                } catch (_: Exception) {}
            }
        }
    }

    /**
     * Verifies if the specified UID holds an active verified supporter entitlement.
     * Prevents cosmetic reward forgery.
     */
    fun hasActiveSupporterEntitlement(uid: String?): Boolean {
        if (uid.isNullOrBlank()) return false
        if (uid != currentActiveUid) {
            val cached = loadCachedEntitlement(uid)
            return cached.hasSupporterPrivileges
        }
        val current = _entitlementFlow.value
        return current.userId == uid && current.hasSupporterPrivileges
    }

    /**
     * Synchronizes pending/unverified entitlement with Firestore user document.
     * In zero-trust architecture, verified entitlements and supporter cosmetics are written exclusively
     * by the authoritative backend (Cloud Functions Admin SDK).
     */
    private suspend fun syncToFirestore(uid: String, entitlement: SupporterEntitlement) {
        // Zero-trust boundary: Authoritative verification and cosmetic unlocks are handled by the backend.
        if (entitlement.isVerified) {
            return
        }

        try {
            val db = FirebaseFirestore.getInstance()
            val statusStr = when (entitlement.status) {
                EntitlementStatus.PURCHASE_PENDING,
                EntitlementStatus.VERIFICATION_PENDING,
                EntitlementStatus.VERIFICATION_FAILED -> entitlement.status.name
                else -> EntitlementStatus.NOT_SUPPORTER.name
            }
            val sourceStr = if (entitlement.source == EntitlementSource.PENDING) "PENDING" else "NONE"

            val entitlementData = hashMapOf(
                "isActive" to false,
                "productId" to (entitlement.productId ?: ""),
                "purchaseTokenHash" to (entitlement.purchaseTokenHash ?: ""),
                "orderId" to (entitlement.orderId ?: ""),
                "expiryTimeMillis" to 0L,
                "isVerified" to false,
                "status" to statusStr,
                "source" to sourceStr,
                "updatedAt" to System.currentTimeMillis()
            )

            db.collection("users")
                .document(uid)
                .collection("entitlements")
                .document("supporter")
                .set(entitlementData, SetOptions.merge())
                .await()
        } catch (e: Exception) {
            Log.w(TAG, "Unverified entitlement sync notice: ${e.message}")
        }
    }

    /**
     * Fetches remote entitlement from Firestore.
     */
    private suspend fun syncRemoteEntitlement(uid: String) {
        try {
            val db = FirebaseFirestore.getInstance()
            val doc = db.collection("users")
                .document(uid)
                .collection("entitlements")
                .document("supporter")
                .get()
                .await()

            if (doc.exists()) {
                val isVerified = doc.getBoolean("isVerified") ?: false
                val isActive = doc.getBoolean("isActive") ?: false
                val productId = doc.getString("productId")
                val tokenHash = doc.getString("purchaseTokenHash")
                val expiry = doc.getLong("expiryTimeMillis") ?: 0L
                val statusStr = doc.getString("status") ?: EntitlementStatus.NOT_SUPPORTER.name
                val status = try {
                    EntitlementStatus.valueOf(statusStr)
                } catch (_: Exception) {
                    EntitlementStatus.NOT_SUPPORTER
                }

                if (isActive && isVerified && BillingProductValidator.isValidSupporterProduct(productId)) {
                    val remoteEntitlement = SupporterEntitlement(
                        isActive = true,
                        productId = productId,
                        purchaseTokenHash = tokenHash,
                        expiryTimeMillis = expiry,
                        isVerified = true,
                        status = status,
                        source = EntitlementSource.GOOGLE_PLAY_VERIFIED,
                        userId = uid
                    )
                    _entitlementFlow.value = remoteEntitlement
                    persistCachedEntitlement(uid, remoteEntitlement)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Remote entitlement sync error (offline or unreachable): ${e.message}")
        }
    }
}
