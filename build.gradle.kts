plugins {
    base
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
}
allprojects { group = "dev.jvm.lab"; version = "0.1.0" }
subprojects {
    apply(plugin = "base")
    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
            jvmToolchain(25)
            compilerOptions { freeCompilerArgs.add("-Xjsr305=strict") }
        }
        tasks.withType<Test>().configureEach { useJUnitPlatform(); maxParallelForks = 1 }
    }
}
tasks.named("build") { dependsOn(subprojects.map { "${it.path}:build" }) }
