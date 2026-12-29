package com.example.data.kmsh

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Client for the Supabase Edge Function `kmsh-prayer-times`.
 *
 * The KMSH API key stays server-side. The client only sends the public anon key.
 *
 * Retry policy (bounded):
 *  - 429: retry once after Retry-After (capped at 30s), or 5s if missing/invalid.
 *  - 5xx / timeout / network failure: up to 2 retries with exponential backoff + jitter (1s, 2s).
 *  - 4xx (except 429): no retry.
 *  - Coroutine cancellation propagates immediately (no retry).
 */
open class KmshApiClient(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
) {
    companion object {
        const val SUPABASE_URL = "https://wlqfyzhmrgccaqxzxqqo.supabase.co"
        const val FUNCTION_PATH = "/functions/v1/kmsh-prayer-times"
        // Publishable anon key (public, not a secret).
        const val ANON_KEY =
            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6IndscWZ5emhtcmdjY2FxeHp4cXFvIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTgzNDg1MjUsImV4cCI6MjExMzkyNDUyNX0.SoOyZGgeDvqWSE99MHKY4GFLT0-TjR8F8bif8VJUN94"

        private const val MAX_RETRIES = 2
        private const val MAX_RETRY_AFTER_MS = 30_000L
        private const val DEFAULT_RETRY_AFTER_MS = 5_000L
    }

    private fun buildUrl(params: Map<String, String>): String {
        val builder = (SUPABASE_URL + FUNCTION_PATH).toHttpUrl().newBuilder()
        params.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    private fun newRequest(url: String): Request =
        Request.Builder()
            .url(url)
            .header("apikey", ANON_KEY)
            .header("Authorization", "Bearer $ANON_KEY")
            .get()
            .build()

    private fun parseRetryAfter(resp: Response): Long {
        val header = resp.header("Retry-After") ?: return DEFAULT_RETRY_AFTER_MS
        // delta-seconds
        header.toLongOrNull()?.let { secs ->
            return (secs * 1000L).coerceIn(0L, MAX_RETRY_AFTER_MS)
        }
        // HTTP-date (RFC 7231) — best effort via SimpleDateFormat
        return try {
            val sdf = java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", java.util.Locale.US)
            val date = sdf.parse(header)
            val waitMs = date.time - System.currentTimeMillis()
            waitMs.coerceIn(0L, MAX_RETRY_AFTER_MS).coerceAtLeast(1000L)
        } catch (e: Exception) {
            DEFAULT_RETRY_AFTER_MS
        }
    }

    /**
     * Executes a GET with bounded retry. Returns the successful Response (caller must close).
     * Throws IOException on final failure.
     */
    /**
     * Injectable HTTP transport (protected for testing). Override in tests to return controlled responses.
     */
    protected open suspend fun doHttpCall(request: Request): Response = okHttpClient.newCall(request).execute()

    private suspend fun executeWithRetry(url: String): Response {
        var attempt = 0
        while (true) {
            val resp = try {
                doHttpCall(newRequest(url))
            } catch (e: IOException) {
                // Network failure / timeout
                if (attempt >= MAX_RETRIES) throw e
                attempt++
                delay(backoffMs(attempt))
                continue
            }
            if (resp.isSuccessful) return resp
            val code = resp.code
            // 429: retry once after Retry-After
            if (code == 429 && attempt == 0) {
                val wait = parseRetryAfter(resp)
                resp.close()
                attempt++
                delay(wait)
                continue
            }
            // 5xx: bounded retry with backoff
            if (code in 500..599 && attempt < MAX_RETRIES) {
                resp.close()
                attempt++
                delay(backoffMs(attempt))
                continue
            }
            // 4xx (except 429 handled) and other: no retry
            return resp
        }
    }

    private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }

    private fun backoffMs(attempt: Int): Long {
        val base = (1000L * (1L shl (attempt - 1))).coerceAtMost(4000L)
        val jitter = Random.nextLong(0, 500)
        return base + jitter
    }

    open suspend fun fetchTodayAll(): Result<KmshTodayAllResponse> =        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val params = mapOf("action" to "today-all")
                val resp = executeWithRetry(buildUrl(params))
                resp.use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    val body = r.body?.string() ?: throw IOException("empty body")
                    json.decodeFromString<KmshTodayAllResponse>(body)
                }
            }
        }

    open suspend fun fetchCities(country: String? = null): Result<KmshCitiesResponse> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val params = mutableMapOf("action" to "cities")
                if (!country.isNullOrBlank()) params["country"] = country
                val resp = executeWithRetry(buildUrl(params))
                resp.use { r ->
                    if (!r.isSuccessful) {
                        val category = KmshFailureClassifier.classify(r.code, null)
                        android.util.Log.w("KMSH_NETWORK_DIAGNOSTICS", "event=cities_fetch stage=http status=${r.code} category=$category")
                        throw IOException("HTTP ${r.code}")
                    }
                    val body = r.body?.string() ?: throw IOException("empty body")
                    try {
                        json.decodeFromString<KmshCitiesResponse>(body)
                    } catch (e: Exception) {
                        val category = KmshFailureClassifier.classify(null, e)
                        android.util.Log.w("KMSH_NETWORK_DIAGNOSTICS", "event=cities_fetch stage=parse status=${r.code} category=$category exception=${e::class.simpleName}")
                        throw e
                    }
                }
            }.onFailure { e ->
                if (e is kotlinx.coroutines.CancellationException) throw e
                val category = KmshFailureClassifier.classify(null, e)
                android.util.Log.w("KMSH_NETWORK_DIAGNOSTICS", "event=cities_fetch stage=connection category=$category exception=${e::class.simpleName} rootCause=${e.cause?.let { it::class.simpleName } ?: "none"}")
            }
        }

    open suspend fun fetchToday(country: String, city: String): Result<KmshPrayerTimes> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val params = mapOf(
                    "action" to "today",
                    "country" to country,
                    "city" to city
                )
                val resp = executeWithRetry(buildUrl(params))
                resp.use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    val body = r.body?.string() ?: throw IOException("empty body")
                    val raw = json.decodeFromString<KmshTodayResponse>(body)
                    raw.toPrayerTimes(country, city)
                }
            }
        }

    open suspend fun fetchTimes(country: String, city: String, date: String): Result<KmshPrayerTimes> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val params = mapOf(
                    "action" to "times",
                    "country" to country,
                    "city" to city,
                    "date" to date
                )
                val resp = executeWithRetry(buildUrl(params))
                resp.use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    val body = r.body?.string() ?: throw IOException("empty body")
                    val raw = json.decodeFromString<KmshTimesResponse>(body)
                    val tz = KmshCitySelection.defaultTimezone(country)
                    val cityName = city
                    raw.toPrayerTimes(country, city, cityName, tz, date)
                }
            }
        }

    open suspend fun fetchMonthly(country: String, city: String, month: String): Result<List<KmshPrayerTimes>> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val params = mapOf(
                    "action" to "monthly",
                    "country" to country,
                    "city" to city,
                    "month" to month
                )
                val resp = executeWithRetry(buildUrl(params))
                resp.use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    val body = r.body?.string() ?: throw IOException("empty body")
                    val raw = json.decodeFromString<KmshMonthlyResponse>(body)
                    val tz = KmshCitySelection.defaultTimezone(country)
                    raw.days.map { day ->
                        KmshPrayerTimes(
                            date = day.toDateKey(),
                            countryCode = country,
                            cityKey = city,
                            cityName = city,
                            timezone = tz,
                            fajr = day.timeOf("fajr"),
                            sunrise = day.timeOf("sunrise"),
                            dhuhr = day.timeOf("dhuhr"),
                            asr = day.timeOf("asr"),
                            maghrib = day.timeOf("maghrib"),
                            isha = day.timeOf("isha")
                        )
                    }
                }
            }
        }

    open suspend fun fetchYearly(country: String, city: String, year: String): Result<List<KmshPrayerTimes>> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val params = mapOf(
                    "action" to "yearly",
                    "country" to country,
                    "city" to city,
                    "year" to year
                )
                val resp = executeWithRetry(buildUrl(params))
                resp.use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    val body = r.body?.string() ?: throw IOException("empty body")
                    val raw = json.decodeFromString<KmshMonthlyResponse>(body)
                    val tz = KmshCitySelection.defaultTimezone(country)
                    raw.days.map { day ->
                        KmshPrayerTimes(
                            date = day.toDateKey(),
                            countryCode = country,
                            cityKey = city,
                            cityName = city,
                            timezone = tz,
                            fajr = day.timeOf("fajr"),
                            sunrise = day.timeOf("sunrise"),
                            dhuhr = day.timeOf("dhuhr"),
                            asr = day.timeOf("asr"),
                            maghrib = day.timeOf("maghrib"),
                            isha = day.timeOf("isha")
                        )
                    }
                }
            }
        }
}