plugins { alias(libs.plugins.kotlin.jvm); application }
dependencies {
    implementation(project(":ktor:core"))
    implementation("io.ktor:ktor-server-jetty-jakarta-jvm")
}
application { mainClass.set("dev.jvm.lab.ktorjetty.MainKt") }
