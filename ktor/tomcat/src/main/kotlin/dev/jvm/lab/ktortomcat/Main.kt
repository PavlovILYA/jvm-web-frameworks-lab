package dev.jvm.lab.ktortomcat

import io.ktor.server.tomcat.jakarta.Tomcat
import io.ktor.server.engine.embeddedServer
import dev.jvm.lab.ktor.labModule
import dev.jvm.lab.contracts.ServerIdentity

fun main() {
    val server = embeddedServer(Tomcat, host = "0.0.0.0", port = System.getenv("PORT")?.toInt() ?: 8088) {
        labModule("ktor-tomcat", "Tomcat")
    }
    // Record the engine instance created by Ktor, before starting its listener.
    ServerIdentity.engineClass = server.engine.javaClass.name
    server.start(wait = true)
}
