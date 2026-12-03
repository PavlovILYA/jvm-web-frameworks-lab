package dev.jvm.lab.contracts

const val GREETING = "Hello from JVM Web Frameworks Lab"
const val DELAY_ERROR = "delayMs must be an integer between 0 and 10000"
data class Message(val message: String = GREETING)
data class Health(val status: String = "UP")
data class ApiError(val error: String)

fun parseDelay(value: String?): Long {
    if (value == null) return 1000
    return value.toLongOrNull()?.takeIf { it in 0..10000 }
        ?: throw IllegalArgumentException(DELAY_ERROR)
}

data class ServerInfo(
    val serviceId: String,
    val applicationVersion: String = "0.1.0",
    val framework: String,
    val frameworkVersion: String,
    val engine: String,
    val engineVersion: String,
    val javaVersion: String = System.getProperty("java.version"),
    val kotlinVersion: String = KotlinVersion.CURRENT.toString(),
    val concurrencyModel: String,
    val runtimeEngineClass: String,
    val versionSource: String = "runtime library manifest or loaded JAR filename",
)

// Identity is filled from the server instance, never inferred merely from classpath presence.
object ServerIdentity {
    @Volatile var engineClass: String = "not-started"
}

fun runtimeVersion(className: String): String {
    val type = Class.forName(className)
    type.`package`.implementationVersion?.let { return it }
    val jarName = type.protectionDomain.codeSource.location.path.substringAfterLast('/')
    return Regex("-(\\d[^/]*)\\.jar$").find(jarName)?.groupValues?.get(1)
        ?: error("Cannot discover runtime version of $className from $jarName")
}

fun engineVersion(engine: String): String = runtimeVersion(when (engine) {
    "Tomcat" -> "org.apache.catalina.util.ServerInfo"
    "Jetty" -> "org.eclipse.jetty.server.Server"
    "Reactor Netty" -> "reactor.netty.http.server.HttpServer"
    "Netty" -> "io.netty.channel.Channel"
    "CIO" -> "io.ktor.server.cio.CIOApplicationEngine"
    else -> error("Unsupported engine: $engine")
})

/** Preserve bare/duplicate parameters and case before framework-specific query normalization. */
fun parseDelayQuery(rawQuery: String?): Long {
    val pairs = rawQuery.orEmpty().split('&').filter {
        java.net.URLDecoder.decode(it.substringBefore('='), java.nio.charset.StandardCharsets.UTF_8) == "delayMs"
    }
    if (pairs.isEmpty()) return parseDelay(null)
    require(pairs.size == 1 && '=' in pairs.single()) { DELAY_ERROR }
    val value = java.net.URLDecoder.decode(pairs.single().substringAfter('='), java.nio.charset.StandardCharsets.UTF_8)
    return parseDelay(value)
}
