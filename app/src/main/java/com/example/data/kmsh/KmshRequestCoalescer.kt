package com.example.data.kmsh

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * Per-key request coalescer.
 *
 * - Identical concurrent requests for the same key are serialized: the first performs
 *   the fetch, subsequent callers wait and then observe the result (via shared cache).
 * - Different keys use independent Mutexes, so unrelated requests do not block each other.
 * - Mutexes are never evicted (safe: no race where two Mutex instances exist for one key).
 *   Growth is bounded by the number of distinct keys used (practical: few cities/dates).
 *   Each Mutex is lightweight; ~thousands of distinct keys ≈ few MB.
 * - If a hard memory bound is required, replace with a single global Mutex (trades
 *   concurrency for bounded memory). Current design favors concurrency.
 * - Cancellation propagates: a cancelled caller releases the mutex; waiting callers
 *   are unaffected and proceed independently.
 */
class KmshRequestCoalescer {
    private val mutexes = ConcurrentHashMap<String, Mutex>()

    fun mutexFor(key: String): Mutex = mutexes.computeIfAbsent(key) { Mutex() }

    suspend fun <T> coalesce(key: String, block: suspend () -> T): T = mutexFor(key).withLock { block() }

    /** Number of distinct mutexes created (for testing/monitoring). */
    fun size(): Int = mutexes.size
}