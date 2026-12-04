package com.example.data.billing

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

sealed class VerificationResult {
    data class Verified(
        val expiryTimeMillis: Long?,
        val autoRenewing: Boolean,
        val orderId: String?,
        val signature: String? = null
    ) : VerificationResult()

    data class Pending(val message: String) : VerificationResult()
    data class Failed(val reason: String, val isTransient: Boolean = false) : VerificationResult()
}

interface SupporterEntitlementVerifier {
    suspend fun verifyPurchase(
        purchaseToken: String,
        productId: String,
        userId: String?,
        isAutoRenewing: Boolean = true
    ): VerificationResult
}

/**
 * Production verifier. A purchase is accepted only after the authenticated callable
 * confirms its state with the Google Play Developer API and writes the entitlement.
 */
class DefaultSupporterEntitlementVerifier : SupporterEntitlementVerifier {

    companion object {
        private const val TAG = "EntitlementVerifier"
        private const val TIMEOUT_MILLIS = 15_000L
        private const val FUNCTION_NAME = "verifySupporterPurchase"
        private val ACTIVE_STATUSES = setOf("ACTIVE_SUPPORTER", "CANCELLED_BUT_ACTIVE")
        private val TRANSIENT_FUNCTION_CODES = setOf(
            "UNAVAILABLE", "DEADLINE_EXCEEDED", "INTERNAL", "RESOURCE_EXHAUSTED", "UNKNOWN"
        )
    }

    override suspend fun verifyPurchase(
        purchaseToken: String,
        productId: String,
        userId: String?,
        isAutoRenewing: Boolean
    ): VerificationResult {
        if (!BillingProductValidator.isValidSupporterProduct(productId)) {
            Log.w(TAG, "Rejected verification: invalid product identifier")
            return VerificationResult.Failed("ID e produktit është e pavlefshme")
        }
        if (purchaseToken.isBlank() || purchaseToken.length < 8) {
            Log.w(TAG, "Rejected verification: malformed purchase token")
            return VerificationResult.Failed("Token i blerjes është i pavlefshëm")
        }

        val authenticatedUid = FirebaseAuth.getInstance().currentUser?.uid
        if (authenticatedUid.isNullOrBlank() || userId.isNullOrBlank() || authenticatedUid != userId) {
            Log.w(TAG, "Rejected verification: authenticated user context mismatch")
            return VerificationResult.Failed("Duhet të kyçeni me llogarinë që zotëron blerjen.")
        }

        return try {
            val callableResult = withTimeoutOrNull(TIMEOUT_MILLIS) {
                FirebaseFunctions.getInstance()
                    .getHttpsCallable(FUNCTION_NAME)
                    .call(mapOf("productId" to productId.trim(), "purchaseToken" to purchaseToken))
                    .await()
            } ?: return VerificationResult.Failed(
                "Verifikimi në server mori shumë kohë. Provoni përsëri.",
                isTransient = true
            )

            val response = callableResult.data as? Map<*, *>
                ?: return VerificationResult.Failed("Përgjigje e pavlefshme nga serveri.")
            val verified = response["verified"] as? Boolean ?: false
            val verifiedProductId = response["productId"] as? String
            val status = response["status"] as? String
            val expiryTimeMillis = (response["expiryTimeMillis"] as? Number)?.toLong()
            val autoRenewing = response["autoRenewing"] as? Boolean
            val orderId = response["orderId"] as? String

            if (!verified) {
                val reason = response["reason"] as? String
                return VerificationResult.Failed(
                    reason ?: "Google Play nuk e konfirmoi abonimin.",
                    isTransient = status == "VERIFICATION_FAILED"
                )
            }

            if (
                verifiedProductId != productId.trim() ||
                status !in ACTIVE_STATUSES ||
                expiryTimeMillis == null ||
                expiryTimeMillis <= System.currentTimeMillis() ||
                autoRenewing == null
            ) {
                Log.e(TAG, "Rejected malformed or inconsistent authoritative verification response")
                return VerificationResult.Failed(
                    "Serveri ktheu të dhëna të paplota ose jokonsistente për abonimin."
                )
            }

            VerificationResult.Verified(
                expiryTimeMillis = expiryTimeMillis,
                autoRenewing = autoRenewing,
                orderId = orderId
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val transient = when (error) {
                is FirebaseFunctionsException -> error.code.name in TRANSIENT_FUNCTION_CODES
                is IOException -> true
                else -> false
            }
            Log.w(TAG, "Server purchase verification failed (${error.javaClass.simpleName})")
            VerificationResult.Failed(
                if (transient) "Serveri nuk është i disponueshëm. Provoni përsëri."
                else "Verifikimi i blerjes dështoi.",
                isTransient = transient
            )
        }
    }
}
