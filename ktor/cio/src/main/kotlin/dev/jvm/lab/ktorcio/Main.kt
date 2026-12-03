package dev.jvm.lab.ktorcio

import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import dev.jvm.lab.ktor.labModule
import dev.jvm.lab.contracts.ServerIdentity

fun main() {
    val server = embeddedServer(CIO, host = "0.0.0.0", port = System.getenv("PORT")?.toInt() ?: 8087) {
        labModule("ktor-cio", "CIO")
    }
    // Record the engine instance created by Ktor, before starting its listener.
    ServerIdentity.engineClass = server.engine.javaClass.name
    server.start(wait = true)
}
