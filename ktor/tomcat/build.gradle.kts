plugins { alias(libs.plugins.kotlin.jvm); application }
dependencies {
    implementation(project(":ktor:core"))
    implementation("io.ktor:ktor-server-tomcat-jakarta-jvm")
}
application { mainClass.set("dev.jvm.lab.ktortomcat.MainKt") }
