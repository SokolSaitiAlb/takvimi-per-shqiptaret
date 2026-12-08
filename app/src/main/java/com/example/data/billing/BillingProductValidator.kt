package com.example.data.billing

import java.security.MessageDigest

/**
 * Validates Google Play product IDs against allowed Takvimi supporter products.
 */
object BillingProductValidator {

    const val PRODUCT_MONTHLY = "supporter_monthly"
    const val PRODUCT_YEARLY = "supporter_yearly"

    val ALLOWED_PRODUCT_IDS: Set<String> = setOf(
        PRODUCT_MONTHLY,
        PRODUCT_YEARLY,
        "takvimi_supporter_monthly_1",
        "takvimi_supporter_monthly_2",
        "takvimi_supporter_monthly_3"
    )

    fun isValidSupporterProduct(productId: String?): Boolean {
        if (productId.isNullOrBlank()) return false
        return ALLOWED_PRODUCT_IDS.contains(productId.trim())
    }

    fun isMonthlyProduct(productId: String?): Boolean {
        if (productId.isNullOrBlank()) return false
        return productId == PRODUCT_MONTHLY || productId.contains("monthly")
    }

    fun isYearlyProduct(productId: String?): Boolean {
        if (productId.isNullOrBlank()) return false
        return productId == PRODUCT_YEARLY || productId.contains("yearly")
    }
}

/**
 * Utilities for hashing and redacting sensitive purchase tokens for privacy and diagnostics.
 */
object BillingTokenSanitizer {

    fun hashToken(purchaseToken: String?): String {
        if (purchaseToken.isNullOrBlank()) return ""
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(purchaseToken.toByteArray(Charsets.UTF_8))
            hashBytes.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            "token_hash_${purchaseToken.hashCode()}"
        }
    }

    fun redactToken(purchaseToken: String?): String {
        if (purchaseToken.isNullOrBlank()) return "[EMPTY_TOKEN]"
        val len = purchaseToken.length
        return if (len <= 8) {
            "***"
        } else {
            "${purchaseToken.take(4)}...${purchaseToken.takeLast(4)}"
        }
    }
}
