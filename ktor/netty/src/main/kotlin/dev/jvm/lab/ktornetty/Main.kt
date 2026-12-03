package dev.jvm.lab.ktornetty

import io.ktor.server.netty.Netty
import io.ktor.server.engine.embeddedServer
import dev.jvm.lab.ktor.labModule
import dev.jvm.lab.contracts.ServerIdentity

fun main() {
    val server = embeddedServer(Netty, host = "0.0.0.0", port = System.getenv("PORT")?.toInt() ?: 8086) {
        labModule("ktor-netty", "Netty")
    }
    // Record the engine instance created by Ktor, before starting its listener.
    ServerIdentity.engineClass = server.engine.javaClass.name
    server.start(wait = true)
}
