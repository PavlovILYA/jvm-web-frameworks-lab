package dev.jvm.lab.mvc

import dev.jvm.lab.contracts.*
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.web.server.context.WebServerInitializedEvent
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import org.springframework.core.SpringVersion

@Component
class RuntimeInfo(
    @Value("\${lab.service-id}") private val serviceId: String,
    @Value("\${lab.engine}") private val expectedEngine: String,
) {
    private var serverClass = "not-started"
    private var detectedEngine = "not-started"

    @EventListener
    fun started(event: WebServerInitializedEvent) {
        serverClass = event.webServer.javaClass.name
        detectedEngine = when {
            serverClass.endsWith("TomcatWebServer") -> "Tomcat"
            serverClass.endsWith("JettyServletWebServer") -> "Jetty"
            serverClass.endsWith("NettyWebServer") -> "Reactor Netty"
            else -> error("Unrecognized HTTP server: $serverClass")
        }
        check(detectedEngine == expectedEngine) { "Expected $expectedEngine, started $serverClass" }
    }

    fun info() = ServerInfo(
        serviceId = serviceId, framework = "Spring MVC",
        frameworkVersion = SpringVersion.getVersion() ?: error("Missing Spring version"),
        engine = detectedEngine, engineVersion = engineVersion(detectedEngine),
        concurrencyModel = "Servlet; blocking platform request threads",
        runtimeEngineClass = serverClass,
    )
}
