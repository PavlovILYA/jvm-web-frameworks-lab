plugins { alias(libs.plugins.kotlin.jvm); application; alias(libs.plugins.kotlin.spring) }
dependencies {
    implementation(project(":spring-mvc:core"))
    implementation("org.springframework.boot:spring-boot-starter-tomcat")
}
application { mainClass.set("dev.jvm.lab.mvctomcat.MainKt") }
