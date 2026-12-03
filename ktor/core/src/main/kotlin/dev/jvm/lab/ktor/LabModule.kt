package dev.jvm.lab.ktor

import dev.jvm.lab.contracts.*
import dev.jvm.lab.metrics.HttpMetrics
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.metrics.micrometer.*
import io.ktor.serialization.jackson.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import io.micrometer.core.instrument.binder.jvm.*
import io.micrometer.core.instrument.binder.system.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

fun Application.labModule(serviceId: String, expectedEngine: String) {
    val registry = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
    registry.config().commonTags("service", serviceId, "framework", "Ktor", "engine", expectedEngine)
    registry.config().meterFilter(io.micrometer.core.instrument.config.MeterFilter.replaceTagValues("method", {
        if (it in setOf("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "TRACE", "CONNECT")) it else "OTHER"
    }))
    install(MicrometerMetrics) {
        this.registry = registry
        meterBinders = listOf(JvmMemoryMetrics(), JvmGcMetrics(), JvmThreadMetrics(),
            ClassLoaderMetrics(), ProcessorMetrics(), UptimeMetrics())
    }
    monitor.subscribe(ApplicationStopped) { registry.close() }
    install(ContentNegotiation) { jackson() }
    install(CORS) {
        allowHost("localhost:8090", schemes = listOf("http"))
        allowHost("127.0.0.1:8090", schemes = listOf("http"))
        allowMethod(HttpMethod.Get)
        allowHeader(HttpHeaders.Accept)
        allowHeader(HttpHeaders.ContentType)
        listOf(HttpHeaders.ContentType, HttpHeaders.ContentLength, HttpHeaders.Date, HttpHeaders.Server)
            .forEach { exposeHeader(it) }
    }
    install(StatusPages) {
        exception<IllegalArgumentException> { call, _ -> call.respond(HttpStatusCode.BadRequest, ApiError(DELAY_ERROR)) }
    }
    val metrics = HttpMetrics(registry)
    intercept(ApplicationCallPipeline.Monitoring) {
        val route = call.request.path()
        if (call.request.httpMethod != HttpMethod.Get || route !in HttpMetrics.ROUTES) { proceed(); return@intercept }
        val start = metrics.begin()
        var cancelled = false
        var failed = false
        try { proceed() }
        catch (cancellation: CancellationException) { cancelled = true; throw cancellation }
        catch (failure: Throwable) { failed = true; throw failure }
        finally { metrics.finish(start, route, if (failed) 500 else call.response.status()?.value ?: 200, cancelled) }
    }
    routing {
        get("/health") { call.respond(Health()) }
        get("/api/info") {
            val actualClass = ServerIdentity.engineClass
            check(actualClass.substringAfterLast('.').startsWith(expectedEngine + "ApplicationEngine")) {
                "Expected $expectedEngine, created $actualClass"
            }
            call.respond(ServerInfo(
                serviceId = serviceId, framework = "Ktor",
                frameworkVersion = runtimeVersion("io.ktor.server.application.Application"),
                engine = expectedEngine, engineVersion = engineVersion(expectedEngine),
                concurrencyModel = "Kotlin coroutines; suspending timer", runtimeEngineClass = actualClass,
            ))
        }
        get("/api/rest") { call.respond(Message()) }
        get("/api/rest/delayed") {
            val delayMs = parseDelayQuery(call.request.queryString())
            // Suspends this coroutine; cancellation propagates without blocking the engine thread.
            delay(delayMs)
            call.respond(Message())
        }
        get("/metrics") { call.respondText(registry.scrape(), ContentType.parse("text/plain; version=0.0.4; charset=utf-8")) }
    }
}
