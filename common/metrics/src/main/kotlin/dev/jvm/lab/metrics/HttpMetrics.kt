package dev.jvm.lab.metrics

import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer
import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Same boundary everywhere: application pipeline entry through response completion/cancellation.
 * Only four known GET routes are measured; OPTIONS and scraping are excluded.
 */
class HttpMetrics(private val registry: MeterRegistry) {
    private val active = AtomicInteger()
    init { registry.gauge("lab.http.active.requests", active) }

    fun begin(): Long { active.incrementAndGet(); return System.nanoTime() }

    fun finish(start: Long, route: String, status: Int, cancelled: Boolean = false) {
        val elapsed = System.nanoTime() - start
        active.decrementAndGet()
        val outcome = when { cancelled -> "cancelled"; status >= 400 -> "error"; else -> "success" }
        Timer.builder("lab.http.requests")
            .tags("route", route, "outcome", outcome)
            .serviceLevelObjectives(*BUCKETS.map { Duration.ofMillis(it) }.toTypedArray())
            .register(registry).record(elapsed, TimeUnit.NANOSECONDS)
        // Pre-create zero-valued error series for observed routes as well.
        registry.counter("lab.http.errors", "route", route).increment(if (status >= 400 && !cancelled) 1.0 else 0.0)
    }

    companion object {
        val BUCKETS = listOf(5L, 10L, 25L, 50L, 100L, 250L, 500L, 1000L, 2500L, 5000L, 10000L, 15000L)
        val ROUTES = setOf("/health", "/api/info", "/api/rest", "/api/rest/delayed")
    }
}
