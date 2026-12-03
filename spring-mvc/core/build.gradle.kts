plugins { alias(libs.plugins.kotlin.jvm); alias(libs.plugins.kotlin.spring); `java-library` }
dependencies {
    api(platform(libs.spring.bom))
    api("org.springframework.boot:spring-boot-web-server")
    api(project(":common:contracts"))
    api(project(":common:metrics"))
    api("org.springframework.boot:spring-boot-starter-webmvc") {
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-tomcat")
    }
    api("org.springframework.boot:spring-boot-starter-actuator")
    api("io.micrometer:micrometer-registry-prometheus")
    implementation(kotlin("reflect"))
}

dependencies { compileOnly("jakarta.servlet:jakarta.servlet-api") }
