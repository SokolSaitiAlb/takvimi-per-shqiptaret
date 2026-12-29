package com.example

import com.example.data.kmsh.KmshFailureClassifier
import org.junit.Assert.assertEquals
import org.junit.Test

class KmshFailureClassifierTest {

    @Test
    fun http401_isAuthFailure() {
        assertEquals(KmshFailureClassifier.HTTP_AUTH_FAILURE, KmshFailureClassifier.classify(401, null))
    }

    @Test
    fun http403_isAuthFailure() {
        assertEquals(KmshFailureClassifier.HTTP_AUTH_FAILURE, KmshFailureClassifier.classify(403, null))
    }

    @Test
    fun http429_isRateLimit() {
        assertEquals(KmshFailureClassifier.HTTP_RATE_LIMIT, KmshFailureClassifier.classify(429, null))
    }

    @Test
    fun http400_isClientError() {
        assertEquals(KmshFailureClassifier.HTTP_CLIENT_ERROR, KmshFailureClassifier.classify(400, null))
    }

    @Test
    fun http404_isClientError() {
        assertEquals(KmshFailureClassifier.HTTP_CLIENT_ERROR, KmshFailureClassifier.classify(404, null))
    }

    @Test
    fun http500_isServerError() {
        assertEquals(KmshFailureClassifier.HTTP_SERVER_ERROR, KmshFailureClassifier.classify(500, null))
    }

    @Test
    fun http503_isServerError() {
        assertEquals(KmshFailureClassifier.HTTP_SERVER_ERROR, KmshFailureClassifier.classify(503, null))
    }

    @Test
    fun unknownHost_isDnsFailure() {
        val ex = java.net.UnknownHostException("unable to resolve")
        assertEquals(KmshFailureClassifier.DNS_FAILURE, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun connectException_isConnectionFailure() {
        val ex = java.net.ConnectException("connection refused")
        assertEquals(KmshFailureClassifier.CONNECTION_FAILURE, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun socketTimeout_isTimeout() {
        val ex = java.net.SocketTimeoutException("timeout")
        assertEquals(KmshFailureClassifier.TIMEOUT, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun sslHandshake_isTlsFailure() {
        val ex = javax.net.ssl.SSLHandshakeException("handshake failed")
        assertEquals(KmshFailureClassifier.TLS_HANDSHAKE_FAILURE, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun certificateException_isCertValidationFailure() {
        val ex = java.security.cert.CertificateException("bad cert")
        assertEquals(KmshFailureClassifier.CERTIFICATE_VALIDATION_FAILURE, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun certPathValidator_isCertValidationFailure() {
        val ex = java.security.cert.CertPathValidatorException("path invalid")
        assertEquals(KmshFailureClassifier.CERTIFICATE_VALIDATION_FAILURE, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun jsonException_isJsonParseFailure() {
        val ex = Exception("JSON parse error")
        assertEquals(KmshFailureClassifier.JSON_PARSE_FAILURE, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun cancellation_isCancellation() {
        val ex = kotlinx.coroutines.CancellationException("cancelled")
        assertEquals(KmshFailureClassifier.COROUTINE_CANCELLATION, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun unknownException_isUnknown() {
        val ex = RuntimeException("something")
        assertEquals(KmshFailureClassifier.UNKNOWN_FAILURE, KmshFailureClassifier.classify(null, ex))
    }

    @Test
    fun exceptionTakesPrecedenceOverHttpCode() {
        // When both are present, exception (network/timeout/parse) takes precedence
        val ex = java.net.SocketTimeoutException("timeout")
        assertEquals(KmshFailureClassifier.TIMEOUT, KmshFailureClassifier.classify(429, ex))
    }
}