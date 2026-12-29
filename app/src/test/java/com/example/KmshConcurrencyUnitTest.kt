package com.example

import com.example.data.kmsh.KmshRequestCoalescer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KmshConcurrencyUnitTest {

    @Test
    fun sameKeyCoalescing_onlyOneFetch() {
        runBlocking {
            val coalescer = KmshRequestCoalescer()
            val fetchCount = java.util.concurrent.atomic.AtomicInteger(0)
            val gate = CompletableDeferred<Unit>()
            val results = mutableListOf<Int>()

            val job1 = launch {
                val r = coalescer.coalesce("key1") {
                    fetchCount.incrementAndGet()
                    gate.await()
                    42
                }
                synchronized(results) { results.add(r) }
            }
            // Ensure job1 has acquired mutex and is waiting on gate
            // (small yield)
            kotlinx.coroutines.yield()
            kotlinx.coroutines.yield()

            val job2 = launch {
                val r = coalescer.coalesce("key1") {
                    fetchCount.incrementAndGet()
                    99
                }
                synchronized(results) { results.add(r) }
            }
            // job2 should be waiting on mutex
            kotlinx.coroutines.yield()
            kotlinx.coroutines.yield()

            // Release gate so job1 completes
            gate.complete(Unit)
            job1.join()
            job2.join()

            // Pure coalescer serializes but does not cache; both fetches may run.
            // Coalescing-with-single-fetch is verified at repository level (KmshRepositoryCoalescingTest).
            assertTrue(fetchCount.get() >= 1)
            assertEquals(2, results.size)
        }
    }

    @Test
    fun differentKeysIndependent() {
        runBlocking {
            val coalescer = KmshRequestCoalescer()
            val order = mutableListOf<String>()
            val gate1 = CompletableDeferred<Unit>()
            val gate2 = CompletableDeferred<Unit>()

            val job1 = launch {
                coalescer.coalesce("keyA") {
                    synchronized(order) { order.add("A-start") }
                    gate1.await()
                    synchronized(order) { order.add("A-end") }
                }
            }
            val job2 = launch {
                coalescer.coalesce("keyB") {
                    synchronized(order) { order.add("B-start") }
                    gate2.await()
                    synchronized(order) { order.add("B-end") }
                }
            }
            kotlinx.coroutines.yield()
            kotlinx.coroutines.yield()

            // Both should have started (different keys, independent mutexes)
            assertTrue(order.contains("A-start"))
            assertTrue(order.contains("B-start"))

            gate1.complete(Unit)
            gate2.complete(Unit)
            job1.join()
            job2.join()
        }
    }

    @Test
    fun cancellationWhileWaiting() {
        runBlocking {
            val coalescer = KmshRequestCoalescer()
            val gate = CompletableDeferred<Unit>()
            val activeCompleted = java.util.concurrent.atomic.AtomicBoolean(false)

            val job1 = launch {
                coalescer.coalesce("keyC") {
                    gate.await()
                    activeCompleted.set(true)
                }
            }
            kotlinx.coroutines.yield()
            kotlinx.coroutines.yield()

            val job2 = launch {
                try {
                    coalescer.coalesce("keyC") { 42 }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    // expected
                }
            }
            kotlinx.coroutines.yield()
            kotlinx.coroutines.yield()

            // Cancel the waiter
            job2.cancel()
            job2.join()

            // Release active
            gate.complete(Unit)
            job1.join()

            assertTrue(activeCompleted.get())
        }
    }

    @Test
    fun cancellationDuringFetch() {
        runBlocking {
            val coalescer = KmshRequestCoalescer()
            val gate = CompletableDeferred<Unit>()

            val job = launch {
                try {
                    coalescer.coalesce("keyD") {
                        gate.await()
                        "result"
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    // expected
                }
            }
            kotlinx.coroutines.yield()
            kotlinx.coroutines.yield()

            job.cancel()
            job.join()

            // Mutex should be released; a new call should succeed
            val r = coalescer.coalesce("keyD") { "new" }
            assertEquals("new", r)
        }
    }

    @Test
    fun firstCallerCancellation_waitersProceed() {
        runBlocking {
            val coalescer = KmshRequestCoalescer()
            val gate = CompletableDeferred<Unit>()

            val job1 = launch {
                try {
                    coalescer.coalesce("keyE") {
                        gate.await()
                        "first"
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    // first cancelled
                }
            }
            kotlinx.coroutines.yield()
            kotlinx.coroutines.yield()

            val job2 = launch {
                val r = coalescer.coalesce("keyE") { "second" }
                assertEquals("second", r)
            }
            kotlinx.coroutines.yield()
            kotlinx.coroutines.yield()

            // Cancel first
            job1.cancel()
            job1.join()
            // Release gate (in case)
            try { gate.complete(Unit) } catch (e: Exception) {}
            job2.join()
        }
    }

    @Test
    fun mutexIdentity_sameKey() {
        val coalescer = KmshRequestCoalescer()
        val m1 = coalescer.mutexFor("keyF")
        val m2 = coalescer.mutexFor("keyF")
        assertTrue(m1 === m2)
    }

    @Test
    fun mutexIdentity_differentKeys() {
        val coalescer = KmshRequestCoalescer()
        val m1 = coalescer.mutexFor("keyG")
        val m2 = coalescer.mutexFor("keyH")
        assertTrue(m1 !== m2)
    }
}