plugins { alias(libs.plugins.kotlin.jvm); application }
dependencies {
    implementation(project(":ktor:core"))
    implementation("io.ktor:ktor-server-netty-jvm")
}
application { mainClass.set("dev.jvm.lab.ktornetty.MainKt") }
