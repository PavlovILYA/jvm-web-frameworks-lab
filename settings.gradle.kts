pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }
dependencyResolutionManagement { repositories { mavenCentral() } }
rootProject.name = "jvm-web-frameworks-lab"
include("common:contracts")
include("common:metrics")
include("spring-mvc:core")
include("spring-webflux:core")
include("ktor:core")
include("tests:integration")
include("spring-mvc:tomcat")
include("spring-mvc:jetty")
include("spring-webflux:reactor-netty")
include("spring-webflux:tomcat")
include("spring-webflux:jetty")
include("ktor:netty")
include("ktor:cio")
include("ktor:tomcat")
include("ktor:jetty")
