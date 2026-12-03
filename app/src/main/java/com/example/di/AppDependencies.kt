package com.example.di

import android.content.Context
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.repository.DatasetResolver
import com.example.data.repository.LocationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * P3.6E — application-level dependency graph.
 *
 * [LocationRepository] owns the single long-lived DataStore collector for the persisted
 * location settings. It is therefore a process singleton: ViewModels, the prayer engine,
 * widgets and notification components must consume this instance instead of constructing
 * their own repository. The application scope is the explicit owner of the collector and
 * lives for the whole process.
 *
 * The graph is initialized lazily and with double-checked locking, so concurrent first
 * access cannot create two repositories or two collectors.
 */
object AppDependencies {

    class Graph internal constructor(
        val applicationScope: CoroutineScope,
        val locationRepository: LocationRepository
    )

    @Volatile
    private var graph: Graph? = null

    fun graph(context: Context): Graph {
        graph?.let { return it }
        return synchronized(this) {
            graph ?: createGraph(context.applicationContext).also { graph = it }
        }
    }

    fun locationRepository(context: Context): LocationRepository =
        graph(context).locationRepository

    private fun createGraph(appContext: Context): Graph {
        val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val locationRepository = LocationRepository(
            context = appContext,
            preferencesManager = LocationPreferencesManager(appContext),
            datasetResolver = DatasetResolver(appContext),
            scope = applicationScope
        )
        return Graph(applicationScope, locationRepository)
    }

    /**
     * Test-only reset. Production code never calls this: the graph is intentionally
     * process-lifetime. Tests use it to exercise first-initialization races in isolation.
     */
    internal fun resetForTests() {
        synchronized(this) {
            graph?.applicationScope?.cancel()
            graph = null
        }
    }
}
