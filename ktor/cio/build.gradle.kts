plugins { alias(libs.plugins.kotlin.jvm); application }
dependencies {
    implementation(project(":ktor:core"))
    implementation("io.ktor:ktor-server-cio-jvm")
}
application { mainClass.set("dev.jvm.lab.ktorcio.MainKt") }
