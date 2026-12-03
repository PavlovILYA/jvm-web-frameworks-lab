plugins { alias(libs.plugins.kotlin.jvm); `java-library` }
dependencies {
    api(platform(libs.ktor.bom))
    api(project(":common:contracts"))
    api(project(":common:metrics"))
    api("io.ktor:ktor-server-core-jvm")
    implementation("io.ktor:ktor-server-content-negotiation-jvm")
    implementation("io.ktor:ktor-serialization-jackson-jvm")
    implementation("io.ktor:ktor-server-cors-jvm")
    implementation("io.ktor:ktor-server-status-pages-jvm")
    implementation("io.ktor:ktor-server-metrics-micrometer-jvm")
    implementation(libs.prometheus)
    runtimeOnly(libs.slf4j.simple)
}
