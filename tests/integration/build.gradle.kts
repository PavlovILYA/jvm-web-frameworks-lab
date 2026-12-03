plugins { alias(libs.plugins.kotlin.jvm) }
dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
    testImplementation(libs.jackson.databind)
}
val servers = listOf(
    "spring-mvc:tomcat",
    "spring-mvc:jetty",
    "spring-webflux:reactor-netty",
    "spring-webflux:tomcat",
    "spring-webflux:jetty",
    "ktor:netty",
    "ktor:cio",
    "ktor:tomcat",
    "ktor:jetty"
)
tasks.test {
    dependsOn(servers.map { ":$it:installDist" })
    systemProperty("lab.root", rootDir.absolutePath)
    systemProperty("lab.services", providers.gradleProperty("services").getOrElse("all"))
    outputs.upToDateWhen { false }
    maxHeapSize = "256m"
    testLogging { events("passed", "failed", "skipped"); showStandardStreams = true }
}
