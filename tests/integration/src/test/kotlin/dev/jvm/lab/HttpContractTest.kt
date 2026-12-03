package dev.jvm.lab

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.TimeUnit

class HttpContractTest {
    private val mapper = ObjectMapper()
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build()
    private val services = listOf(
        Server("mvc-tomcat", "spring-mvc/tomcat", "Tomcat", "TomcatWebServer"),
        Server("mvc-jetty", "spring-mvc/jetty", "Jetty", "JettyServletWebServer"),
        Server("webflux-netty", "spring-webflux/reactor-netty", "Reactor Netty", "NettyWebServer"),
        Server("webflux-tomcat", "spring-webflux/tomcat", "Tomcat", "TomcatWebServer"),
        Server("webflux-jetty", "spring-webflux/jetty", "Jetty", "JettyWebServer"),
        Server("ktor-netty", "ktor/netty", "Netty", "NettyApplicationEngine"),
        Server("ktor-cio", "ktor/cio", "CIO", "CIOApplicationEngine"),
        Server("ktor-tomcat", "ktor/tomcat", "Tomcat", "TomcatApplicationEngine"),
        Server("ktor-jetty", "ktor/jetty", "Jetty", "JettyApplicationEngine")
    )
    data class Server(val id: String, val module: String, val engine: String, val runtimeClass: String)

    @TestFactory fun `real HTTP contract for every engine`(): List<DynamicTest> {
        val selected = System.getProperty("lab.services", "all").split(",")
        require(selected == listOf("all") || selected.all { id -> services.any { it.id == id } })
        return services.filter { selected == listOf("all") || it.id in selected }.map { server ->
            DynamicTest.dynamicTest(server.id) { verify(server) }
        }
    }

    private fun verify(server: Server) {
        val root = Path.of(System.getProperty("lab.root"))
        val port = ServerSocket(0).use { it.localPort }
        val log = root.resolve("tests/integration/build/${server.id}.log")
        Files.createDirectories(log.parent)
        val moduleName = server.module.substringAfterLast('/')
        val command = root.resolve("${server.module}/build/install/$moduleName/bin/$moduleName")
        val process = ProcessBuilder(command.toString()).redirectErrorStream(true).redirectOutput(log.toFile())
            .apply {
                environment()["PORT"] = port.toString()
                environment()["JAVA_OPTS"] = "-Xms64m -Xmx256m -XX:ActiveProcessorCount=2"
                environment()["JAVA_HOME"] = System.getProperty("java.home")
            }.start()
        val base = "http://127.0.0.1:$port"
        try {
            val deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos()
            var ready = false
            while (process.isAlive && System.nanoTime() < deadline) {
                try { if (get(base, "/health").statusCode() == 200) { ready = true; break } }
                catch (_: java.io.IOException) { }
                Thread.sleep(200)
            }
            assertTrue(ready, "${server.id} failed to start: ${Files.readString(log)}")
            fun json(path: String, status: Int = 200): JsonNode {
                val response = get(base, path)
                assertEquals(status, response.statusCode(), "$path: ${response.body()}")
                assertTrue(response.headers().firstValue("content-type").orElse("").startsWith("application/json"))
                return mapper.readTree(response.body())
            }
            assertEquals(mapper.readTree("""{"status":"UP"}"""), json("/health"))
            val info = json("/api/info")
            assertEquals(server.id, info["serviceId"].asText())
            assertEquals(server.engine, info["engine"].asText())
            assertTrue(info["runtimeEngineClass"].asText().endsWith(server.runtimeClass), info.toString())
            for (field in listOf("frameworkVersion", "engineVersion", "javaVersion", "kotlinVersion", "concurrencyModel")) {
                assertFalse(info[field].asText().isBlank(), field)
                assertNotEquals("unknown", info[field].asText(), field)
            }
            assertTrue(info["javaVersion"].asText().startsWith("25"))
            val expected = mapper.readTree("""{"message":"Hello from JVM Web Frameworks Lab"}""")
            assertEquals(expected, json("/api/rest"))
            val start = System.nanoTime()
            assertEquals(expected, json("/api/rest/delayed?delayMs=150"))
            val elapsed = (System.nanoTime() - start) / 1_000_000
            assertTrue(elapsed >= 120 && elapsed < 10000, "delay elapsed: $elapsed ms")
            assertEquals(expected, json("/api/rest/delayed?delayMs=0"))
            assertEquals(expected, json("/api/rest/delayed"))
            assertEquals(expected, json("/api/rest/delayed?delayMs=0&DelayMs=bad"))
            for (bare in listOf("delayMs", "delayMs&delayMs=1")) {
                assertEquals(mapper.readTree("""{"error":"delayMs must be an integer between 0 and 10000"}"""),
                    json("/api/rest/delayed?$bare", 400))
            }
            for (bad in listOf("-1", "10001", "nope", "", "1.2", "999999999999999999999", "1&delayMs=2")) {
                assertEquals(mapper.readTree("""{"error":"delayMs must be an integer between 0 and 10000"}"""),
                    json("/api/rest/delayed?delayMs=$bad", 400))
            }
            val allowed = get(base, "/api/rest", "http://localhost:8090")
            assertEquals("http://localhost:8090", allowed.headers().firstValue("access-control-allow-origin").orElse(""))
            val denied = get(base, "/api/rest", "http://example.org")
            assertFalse(denied.headers().firstValue("access-control-allow-origin").isPresent)
            val metricsPath = if (server.id.startsWith("ktor")) "/metrics" else "/actuator/prometheus"
            fun activeRequests(): Double = get(base, metricsPath).body().lineSequence()
                .first { it.startsWith("lab_http_active_requests{") || it.startsWith("lab_http_active_requests ") }
                .substringAfterLast(' ').toDouble()
            val pending = client.sendAsync(HttpRequest.newBuilder(URI.create(base + "/api/rest/delayed?delayMs=1000"))
                .GET().build(), HttpResponse.BodyHandlers.ofString())
            val activeDeadline = System.nanoTime() + Duration.ofSeconds(5).toNanos()
            var observedActive = activeRequests()
            while (observedActive < 1 && System.nanoTime() < activeDeadline) {
                Thread.sleep(25)
                observedActive = activeRequests()
            }
            assertTrue(observedActive >= 1, "Delayed request was never observed as active")
            pending.cancel(true)
            val cleanupDeadline = System.nanoTime() + Duration.ofSeconds(8).toNanos()
            while (activeRequests() > 0 && System.nanoTime() < cleanupDeadline) Thread.sleep(50)
            assertEquals(0.0, activeRequests(), "Active gauge leaked after cancellation/completion")
            if (server.id.startsWith("ktor")) {
                for (method in listOf("LAB_METHOD_1", "LAB_METHOD_2")) {
                    client.send(HttpRequest.newBuilder(URI.create(base + "/api/rest")).method(method,
                        HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.discarding())
                }
            }
            val metrics = get(base, metricsPath)
            assertFalse(metrics.body().contains("LAB_METHOD_"), "Unbounded HTTP method label")
            assertEquals(200, metrics.statusCode())
            for (name in listOf("lab_http_requests_seconds_count", "lab_http_requests_seconds_bucket", "lab_http_errors_total", "lab_http_active_requests", "jvm_threads_live_threads", "jvm_memory_used_bytes", "process_cpu_usage", "jvm_gc_live_data_size_bytes", "process_uptime_seconds")) {
                assertTrue(metrics.body().contains(name), "Missing $name in ${server.id}")
            }
            assertTrue(metrics.body().contains("service=\"${server.id}\""))
            assertTrue(metrics.body().contains("outcome=\"error\""))
            assertTrue(metrics.body().contains("le=\"0.1\""))
            println("Verified ${server.id}: ${info["runtimeEngineClass"]} ${info["engineVersion"]}")
        } finally {
            process.destroy()
            if (!process.waitFor(15, TimeUnit.SECONDS)) { process.destroyForcibly(); process.waitFor(5, TimeUnit.SECONDS) }
        }
    }
    private fun get(base: String, path: String, origin: String? = null): HttpResponse<String> {
        val request = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(15)).GET()
        if (origin != null) request.header("Origin", origin)
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString())
    }
}
