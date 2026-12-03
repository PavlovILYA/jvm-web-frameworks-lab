package dev.jvm.lab.ktorjetty

import io.ktor.server.jetty.jakarta.Jetty
import io.ktor.server.engine.embeddedServer
import dev.jvm.lab.ktor.labModule
import dev.jvm.lab.contracts.ServerIdentity

fun main() {
    val server = embeddedServer(Jetty, host = "0.0.0.0", port = System.getenv("PORT")?.toInt() ?: 8089) {
        labModule("ktor-jetty", "Jetty")
    }
    // Record the engine instance created by Ktor, before starting its listener.
    ServerIdentity.engineClass = server.engine.javaClass.name
    server.start(wait = true)
}
