package com.example.data.kmsh

import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateException

/**
 * Pure JVM classifier for KMSH network failures.
 * Returns a redacted category string. Never includes messages, URLs, or credentials.
 */
object KmshFailureClassifier {

    const val DNS_FAILURE = "DNS_FAILURE"
    const val CONNECTION_FAILURE = "CONNECTION_FAILURE"
    const val TLS_HANDSHAKE_FAILURE = "TLS_HANDSHAKE_FAILURE"
    const val CERTIFICATE_VALIDATION_FAILURE = "CERTIFICATE_VALIDATION_FAILURE"
    const val TIMEOUT = "TIMEOUT"
    const val HTTP_AUTH_FAILURE = "HTTP_AUTH_FAILURE"
    const val HTTP_CLIENT_ERROR = "HTTP_CLIENT_ERROR"
    const val HTTP_RATE_LIMIT = "HTTP_RATE_LIMIT"
    const val HTTP_SERVER_ERROR = "HTTP_SERVER_ERROR"
    const val JSON_PARSE_FAILURE = "JSON_PARSE_FAILURE"
    const val COROUTINE_CANCELLATION = "COROUTINE_CANCELLATION"
    const val UNKNOWN_FAILURE = "UNKNOWN_FAILURE"

    fun classify(httpCode: Int?, exception: Throwable?): String {
        // Cancellation check first (must not be swallowed)
        if (exception is kotlinx.coroutines.CancellationException) return COROUTINE_CANCELLATION

        // Exception-based classification
        if (exception != null) {
            // Unwrap cause chain
            val chain = exceptionChain(exception)
            for (e in chain) {
                when (e) {
                    is UnknownHostException -> return DNS_FAILURE
                    is SocketTimeoutException -> return TIMEOUT
                    is java.net.ConnectException -> return CONNECTION_FAILURE
                    is java.net.SocketException -> return CONNECTION_FAILURE
                    is CertPathValidatorException -> return CERTIFICATE_VALIDATION_FAILURE
                    is CertificateException -> return CERTIFICATE_VALIDATION_FAILURE
                    is SSLHandshakeException -> return TLS_HANDSHAKE_FAILURE
                    is SSLException -> return TLS_HANDSHAKE_FAILURE
                }
            }
            // JSON parsing
            val msg = exception.toString().lowercase()
            if (msg.contains("json") || msg.contains("serialization")) return JSON_PARSE_FAILURE
        }

        // HTTP status code classification
        if (httpCode != null) {
            return when {
                httpCode == 401 || httpCode == 403 -> HTTP_AUTH_FAILURE
                httpCode == 429 -> HTTP_RATE_LIMIT
                httpCode in 400..499 -> HTTP_CLIENT_ERROR
                httpCode in 500..599 -> HTTP_SERVER_ERROR
                else -> UNKNOWN_FAILURE
            }
        }

        return if (exception != null) UNKNOWN_FAILURE else UNKNOWN_FAILURE
    }

    private fun exceptionChain(e: Throwable): List<Throwable> {
        val chain = mutableListOf<Throwable>()
        var current: Throwable? = e
        while (current != null && !chain.contains(current)) {
            chain.add(current)
            current = current.cause
        }
        return chain
    }
}