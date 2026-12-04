package com.example.data.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupporterEntitlementVerifierResponseTest {

    private val now = 1_800_000_000_000L
    private val validResponse = mapOf<String, Any>(
        "verified" to true,
        "status" to "ACTIVE_SUPPORTER",
        "productId" to BillingProductValidator.PRODUCT_MONTHLY,
        "expiryTimeMillis" to (now + 86_400_000L),
        "autoRenewing" to true,
        "orderId" to "GPA.test-order"
    )

    @Test
    fun validServerResponseIsAccepted() {
        val result = parseAuthoritativeVerificationResponse(
            validResponse,
            BillingProductValidator.PRODUCT_MONTHLY,
            now
        )

        assertTrue(result is VerificationResult.Verified)
        val verified = result as VerificationResult.Verified
        assertEquals(now + 86_400_000L, verified.expiryTimeMillis)
        assertTrue(verified.autoRenewing)
        assertEquals("GPA.test-order", verified.orderId)
    }

    @Test
    fun serverRejectionNeverGrantsEntitlement() {
        val result = parseAuthoritativeVerificationResponse(
            mapOf("verified" to false, "status" to "VERIFICATION_FAILED", "reason" to "Please try again later"),
            BillingProductValidator.PRODUCT_MONTHLY,
            now
        )

        assertTrue(result is VerificationResult.Failed)
        assertTrue((result as VerificationResult.Failed).isTransient)
    }

    @Test
    fun productMismatchIsRejected() {
        val response = validResponse + ("productId" to BillingProductValidator.PRODUCT_YEARLY)
        val result = parseAuthoritativeVerificationResponse(
            response,
            BillingProductValidator.PRODUCT_MONTHLY,
            now
        )

        assertTrue(result is VerificationResult.Failed)
    }

    @Test
    fun expiredEntitlementIsRejected() {
        val response = validResponse + ("expiryTimeMillis" to now)
        val result = parseAuthoritativeVerificationResponse(
            response,
            BillingProductValidator.PRODUCT_MONTHLY,
            now
        )

        assertTrue(result is VerificationResult.Failed)
    }

    @Test
    fun missingAuthoritativeFieldsAreRejected() {
        val response = mapOf(
            "verified" to true,
            "status" to "ACTIVE_SUPPORTER",
            "productId" to BillingProductValidator.PRODUCT_MONTHLY
        )
        val result = parseAuthoritativeVerificationResponse(
            response,
            BillingProductValidator.PRODUCT_MONTHLY,
            now
        )

        assertFalse(result is VerificationResult.Verified)
        assertTrue(result is VerificationResult.Failed)
    }
}
