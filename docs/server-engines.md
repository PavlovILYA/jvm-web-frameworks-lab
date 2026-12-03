# HTTP engines and version selection

A framework determines application APIs; the engine provides HTTP transport. The same application contract runs on nine independent listeners. Never identify an HTTP server solely because its library occurs somewhere in dependency resolution: Netty can also be present as a client or utility dependency.

| Family | Selected artifacts / mechanism | Mode |
|---|---|---|
| MVC | webmvc starter with default Tomcat excluded; one Tomcat/Jetty starter in engine module | Servlet |
| WebFlux | webflux starter with default Reactor Netty excluded; one Reactor Netty/Tomcat/Jetty starter in engine module | explicit Reactive |
| Ktor | ktor-server-netty-jvm, ktor-server-cio-jvm, ktor-server-tomcat-jakarta-jvm, ktor-server-jetty-jakarta-jvm | explicit engine factory |

Boot 4's modular starter is `spring-boot-starter-webmvc`. Each Spring executable receives the Boot BOM through its framework core. Ktor receives the Ktor BOM and published transitive versions, with Micrometer Prometheus registry matching Ktor's metrics plugin. No global resolution rule aligns all Netty, Servlet, Jackson or Micrometer versions.

## Selected releases

Checked against official Maven Central metadata and published POMs on 2026-12-03:

| Component | Pin | Reason |
|---|---|---|
| Java toolchain | 25 | required LTS baseline |
| Gradle Wrapper | 9.9.3 | stable; Java 25 supported starting with 9.1 |
| Kotlin compiler / stdlib | 2.4.21 | stable Boot BOM baseline; avoids a speculative Kotlin 2.5 upgrade |
| Spring Boot | 4.2.0 | stable 4.x BOM |
| Ktor | 3.6.2 | stable 3.x, Jakarta engines published |
| Micrometer, Spring | 1.18.0 | Boot BOM |
| Micrometer, Ktor | 1.17.2 | matches published Ktor metrics plugin POM |
| JUnit | 5.14.5 | stable JUnit 5 as requested; JUnit 6 intentionally not used |
| Docker Java | Temurin 25.0.5.1+2, noble | pinned JDK build and JRE runtime, amd64/arm64 |
| Prometheus | 3.16.0 | stable pinned image |
| Grafana | 13.3.2 | stable pinned image |
| Nginx unprivileged | 1.30.6-alpine3.24 | pinned small static server |

Boot 4.2.0's published BOM declares Tomcat 11.0.27, Jetty 12.1.15 and Netty 4.2.20.Final. These are declarations, not proof of a server's runtime identity. See [verification](verification.md) for the resolved versions actually tested. Ktor Jetty uses the Jetty EE10 adapter (Jakarta); it need not use the same Servlet API level as Boot's EE11 support. Keep the executable classpaths isolated.

## Observed local runtime versions

The real-server integration run on Java 25.0.5.1 reported Spring Framework **7.1.0**, Spring Tomcat **11.0.27**, Reactor Netty **1.4.0**, Ktor **3.6.2**, Ktor Netty **4.2.20.Final**, Ktor Tomcat **10.1.61**, and Jetty **12.1.15** in both families. CIO reports its Ktor artifact version **3.6.2**. These values come from the loaded runtime libraries, independently of the declarations above.

Boot MVC Jetty creates `org.springframework.boot.jetty.servlet.JettyServletWebServer`; WebFlux Jetty creates `org.springframework.boot.jetty.JettyWebServer`. They are intentionally checked separately.

## Runtime evidence

Spring handles `WebServerInitializedEvent` and reads `event.webServer.javaClass.name`; startup fails if the actual server wrapper disagrees with configuration. `/api/info` maps this wrapper to the engine and looks up version metadata from the loaded implementation class.

Ktor passes the desired factory to `embeddedServer`, then records `server.engine.javaClass.name`. The info handler checks this against the expected Ktor engine implementation. Versions come from the loaded engine library (`ServerInfo`, Jetty `Server`, Reactor `HttpServer`, Netty `Channel`, CIO engine class). If manifest version metadata is missing, the loaded JAR filename provides it; failure to discover a version is an error, not `unknown` or a guessed constant.

CIO belongs to Ktor itself: the CIO artifact version is its engine version. Spring's frameworkVersion is the Spring Framework version, not the Boot version. The Boot release is a build-platform choice documented above. Application version is a source release constant; `versionSource` describes framework/engine library versions.

```sh
./gradlew :spring-mvc:jetty:dependencies --configuration runtimeClasspath
./gradlew :spring-webflux:tomcat:dependencies --configuration runtimeClasspath
./gradlew :ktor:jetty:dependencies --configuration runtimeClasspath
./gradlew :tests:integration:test
```

The real HTTP tests check the engine instance class returned by the running application, not just the dependency list. Startup logs provide additional engine/version evidence. A caller reading `/api/info` must receive data from its own service port; do not compare a cached response from another application.

## Tomcat and Jetty

Both are mature HTTP servers and Servlet containers. Both can host blocking MVC requests and adapt WebFlux's asynchronous processing. Their connectors, pools, lifecycle and implementation details differ; their names do not by themselves establish a performance ranking.

## Netty and Reactor Netty

Netty is an asynchronous networking toolkit organized around channels and event loops. Reactor Netty builds HTTP/TCP APIs on Netty with Reactor types and integration. WebFlux's default transport here is Reactor Netty; Ktor's Netty transport uses Ktor handlers over Netty. They are different integrations even if a resolved Netty version happens to match.

## CIO

Coroutine-based I/O is Ktor's own transport. Coroutine-based APIs do not imply one thread per connection. In this lab CIO is selected directly, not substituted for an unsupported Servlet engine.

Official sources: [Boot server switching](https://docs.spring.io/spring-boot/how-to/webserver.html), [Boot reactive applications](https://docs.spring.io/spring-boot/reference/web/reactive.html), [Ktor engines](https://ktor.io/docs/server-engines.html), [Gradle Java compatibility](https://docs.gradle.org/current/userguide/compatibility.html), [Kotlin releases](https://kotlinlang.org/docs/releases.html), [Maven Central](https://repo.maven.apache.org/maven2/).
