package com.example

import com.example.data.kmsh.KmshApiClient
import com.example.data.kmsh.KmshPrayerTimes
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

class KmshApiClientContractTest {

    private fun fakeResponse(code: Int, body: String = "", headers: Map<String, String> = emptyMap()): Response {
        val builder = Response.Builder()
            .request(Request.Builder().url("https://example.com").build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("msg")
            .body(body.toResponseBody("application/json".toMediaTypeOrNull()))
        headers.forEach { (k, v) -> builder.header(k, v) }
        return builder.build()
    }

    private fun validTodayBody(): String =
        """{"city":"Tirane","country":"albania","date":"2026-12-28","timezone":"Europe/Tirane","times":{"fajr":"05:26","sunrise":"06:59","dhuhr":"11:47","asr":"14:05","maghrib":"16:25","isha":"17:52"}}"""

    // 1. HTTP 200 with valid response
    @Test
    fun http200_validResponse() = runBlocking {
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, validTodayBody())
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isSuccess)
        assertEquals("05:26", res.getOrThrow().fajr)
    }

    // 2. HTTP 400
    @Test
    fun http400_noRetry() = runBlocking {
        val calls = AtomicInteger(0)
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                calls.incrementAndGet()
                return fakeResponse(400)
            }
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isFailure)
        assertEquals(1, calls.get())
    }

    // 3. HTTP 401
    @Test
    fun http401_noRetry() = runBlocking {
        val calls = AtomicInteger(0)
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                calls.incrementAndGet()
                return fakeResponse(401)
            }
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isFailure)
        assertEquals(1, calls.get())
    }

    // 4. HTTP 403
    @Test
    fun http403_noRetry() = runBlocking {
        val calls = AtomicInteger(0)
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                calls.incrementAndGet()
                return fakeResponse(403)
            }
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isFailure)
        assertEquals(1, calls.get())
    }

    // 5. HTTP 404
    @Test
    fun http404_noRetry() = runBlocking {
        val calls = AtomicInteger(0)
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                calls.incrementAndGet()
                return fakeResponse(404)
            }
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isFailure)
        assertEquals(1, calls.get())
    }

    // 6. HTTP 429 with Retry-After delta-seconds
    @Test
    fun http429_deltaSeconds_retriesOnce() = runBlocking {
        val calls = AtomicInteger(0)
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                val n = calls.incrementAndGet()
                return if (n == 1) fakeResponse(429, headers = mapOf("Retry-After" to "1")) else fakeResponse(200, validTodayBody())
            }
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isSuccess)
        assertEquals(2, calls.get())
    }

    // 7. HTTP 429 with Retry-After HTTP-date
    @Test
    fun http429_httpDate_retries() = runBlocking {
        val calls = AtomicInteger(0)
        val futureDate = java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", java.util.Locale.US).format(java.util.Date(System.currentTimeMillis() + 1000))
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                val n = calls.incrementAndGet()
                return if (n == 1) fakeResponse(429, headers = mapOf("Retry-After" to futureDate)) else fakeResponse(200, validTodayBody())
            }
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isSuccess)
        assertEquals(2, calls.get())
    }

    // 8. Retry-After maximum cap (30s)
    @Test
    fun retryAfter_maxCap() = runBlocking {
        val calls = AtomicInteger(0)
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                val n = calls.incrementAndGet()
                return if (n == 1) fakeResponse(429, headers = mapOf("Retry-After" to "9999")) else fakeResponse(200, validTodayBody())
            }
        }
        val start = System.currentTimeMillis()
        val res = client.fetchToday("al", "al-654-tirane-11203")
        val elapsed = System.currentTimeMillis() - start
        assertTrue(res.isSuccess)
        // Capped at 30s but we can't wait 30s; just verify it retried (cap logic tested in parseRetryAfter indirectly)
        assertEquals(2, calls.get())
        assertTrue(elapsed < 35_000)
    }

    // 9. HTTP 5xx retry limit
    @Test
    fun http5xx_retryLimit() = runBlocking {
        val calls = AtomicInteger(0)
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                calls.incrementAndGet()
                return fakeResponse(500)
            }
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isFailure)
        // initial + 2 retries = 3
        assertEquals(3, calls.get())
    }

    // 10. Network exception
    @Test
    fun networkException_retries() = runBlocking {
        val calls = AtomicInteger(0)
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                calls.incrementAndGet()
                throw IOException("network down")
            }
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isFailure)
        assertEquals(3, calls.get())
    }

    // 11. Client timeout — not testable without real delay; documented as unverified
    // (OkHttp readTimeout is 30s; cannot simulate in unit test without blocking.)

    // 12. Empty response body
    @Test
    fun emptyBody() = runBlocking {
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, "")
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isFailure)
    }

    // 13. Malformed JSON
    @Test
    fun malformedJson() = runBlocking {
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, "{not json")
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isFailure)
    }

    // 14. Missing optional fields
    @Test
    fun missingOptionalFields() = runBlocking {
        val body = """{"city":"Tirane","date":"2026-12-28","timezone":"Europe/Tirane","times":{"fajr":"05:26","sunrise":"06:59","dhuhr":"11:47","asr":"14:05","maghrib":"16:25","isha":"17:52"}}"""
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, body)
        }
        val res = client.fetchToday("al", "al-654-tirane-11203")
        assertTrue(res.isSuccess)
    }

    // 15. Cancellation during request
    @Test
    fun cancellationDuringRequest() = runBlocking {
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response {
                throw CancellationException("cancelled")
            }
        }
        try {
            client.fetchToday("al", "al-654-tirane-11203")
            fail("Expected CancellationException")
        } catch (e: CancellationException) {
            // expected
        }
    }

    // 17. No retry for non-retryable errors (400 already tested above)

    // 16. fetchCities with country filter
    @Test
    fun fetchCities_withCountry() = runBlocking {
        val body = """{"count":1,"cities":[],"cityList":[{"name":"Tirane","country":"albania","key":"al-654-tirane-11203","countryCode":"al","lat":null,"lng":null}]}"""
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, body)
        }
        val res = client.fetchCities("al")
        assertTrue(res.isSuccess)
        assertEquals(1, res.getOrThrow().authoritativeCities().size)
    }

    // 17. fetchTodayAll parsing
    @Test
    fun fetchTodayAll_parsing() = runBlocking {
        val body = """{"count":1,"cities":[{"key":"al-654-tirane-11203","countryCode":"al","country":"albania","name":"Tirane","lat":null,"lng":null,"timezone":"Europe/Tirane","date":"2026-12-28","times":{"fajr":"05:26","sunrise":"06:59","dhuhr":"11:47","asr":"14:05","maghrib":"16:25","isha":"17:52"}}]}"""
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, body)
        }
        val res = client.fetchTodayAll()
        assertTrue(res.isSuccess)
        assertEquals(1, res.getOrThrow().cities.size)
        assertEquals("05:26", res.getOrThrow().cities[0].times.fajr)
    }

    // 18. fetchTimes (times action) parsing
    @Test
    fun fetchTimes_parsing() = runBlocking {
        val body = """{"country":"al","city":"al-654-tirane-11203","date":"2026-12-28","day":{"prayerDate":"2026-12-28T00:00:00Z","fajr":"1970-01-01T05:26:00Z","sunrise":"1970-01-01T06:59:00Z","dhuhr":"1970-01-01T11:47:00Z","asr":"1970-01-01T14:05:00Z","maghrib":"1970-01-01T16:25:00Z","isha":"1970-01-01T17:52:00Z"}}"""
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, body)
        }
        val res = client.fetchTimes("al", "al-654-tirane-11203", "2026-12-28")
        assertTrue(res.isSuccess)
        assertEquals("05:26", res.getOrThrow().fajr)
    }

    // 19. fetchMonthly parsing
    @Test
    fun fetchMonthly_parsing() = runBlocking {
        val body = """{"country":"al","city":"al-654-tirane-11203","month":"2026-12","count":1,"days":[{"prayerDate":"2026-12-28T00:00:00Z","fajr":"1970-01-01T05:26:00Z","sunrise":"1970-01-01T06:59:00Z","dhuhr":"1970-01-01T11:47:00Z","asr":"1970-01-01T14:05:00Z","maghrib":"1970-01-01T16:25:00Z","isha":"1970-01-01T17:52:00Z"}]}"""
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, body)
        }
        val res = client.fetchMonthly("al", "al-654-tirane-11203", "2026-12")
        assertTrue(res.isSuccess)
        assertEquals(1, res.getOrThrow().size)
        assertEquals("05:26", res.getOrThrow()[0].fajr)
    }

    // 20. fetchYearly parsing
    @Test
    fun fetchYearly_parsing() = runBlocking {
        val body = """{"country":"al","city":"al-654-tirane-11203","month":"2026","count":1,"days":[{"prayerDate":"2026-12-28T00:00:00Z","fajr":"1970-01-01T05:26:00Z","sunrise":"1970-01-01T06:59:00Z","dhuhr":"1970-01-01T11:47:00Z","asr":"1970-01-01T14:05:00Z","maghrib":"1970-01-01T16:25:00Z","isha":"1970-01-01T17:52:00Z"}]}"""
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, body)
        }
        val res = client.fetchYearly("al", "al-654-tirane-11203", "2026")
        assertTrue(res.isSuccess)
        assertEquals(1, res.getOrThrow().size)
    }

    // 21. Cancellation during retry delay
    @Test
    fun cancellationDuringRetryDelay() = runBlocking {
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(500)
        }
        val job = launch {
            try {
                client.fetchToday("al", "al-654-tirane-11203")
            } catch (e: kotlinx.coroutines.CancellationException) {
                // expected
            }
        }
        kotlinx.coroutines.delay(100)
        job.cancel()
        job.join()
        // If we reach here without hanging, cancellation propagated
        assertTrue(true)
    }

    // 22. cities response with non-standard 'cities' array (different field names) still deserializes
    @Test
    fun citiesResponse_withNonStandardCitiesArray_deserializes() = runBlocking {
        val body = """{"count":1,"cities":[{"countryCode":"al","countryNameAl":"Shqiperi","citySlug":"al-654-tirane-11203","cityNameAl":"Tirane","diyanetCityName":"TIRAN","lat":null,"lng":null}],"cityList":[{"name":"Tirane","country":"albania","key":"al-654-tirane-11203","countryCode":"al","lat":null,"lng":null}]}"""
        val client = object : KmshApiClient() {
            override suspend fun doHttpCall(request: okhttp3.Request): Response = fakeResponse(200, body)
        }
        val res = client.fetchCities("al")
        assertTrue(res.isSuccess)
        assertEquals(1, res.getOrThrow().authoritativeCities().size)
        assertEquals("al-654-tirane-11203", res.getOrThrow().authoritativeCities()[0].key)
    }
}