# Architecture

This lab isolates two choices: the web programming model and the HTTP engine. Nine executables reuse three framework-specific cores. Open `LabController.kt` in MVC and WebFlux and `LabModule.kt` in Ktor to compare one endpoint without following an abstract service layer.

```mermaid
flowchart TB
  Contracts[common/contracts: DTOs, delay validation, runtime version lookup]
  Metrics[common/metrics: bounded application metrics]
  MVC[spring-mvc/core: controller, blocking wait, Servlet filter]
  Flux[spring-webflux/core: Mono controller, reactive filter]
  Ktor[ktor/core: routing, suspending wait, application pipeline]
  MVC --> Contracts
  Flux --> Contracts
  Ktor --> Contracts
  MVC --> Metrics
  Flux --> Metrics
  Ktor --> Metrics
  MVC --> MT[Tomcat executable]
  MVC --> MJ[Jetty executable]
  Flux --> FN[Reactor Netty executable]
  Flux --> FT[Tomcat executable]
  Flux --> FJ[Jetty executable]
  Ktor --> KN[Netty executable]
  Ktor --> KC[CIO executable]
  Ktor --> KT[Tomcat executable]
  Ktor --> KJ[Jetty executable]
```

Each engine module owns dependencies, a `main` entrypoint, configuration, Dockerfile and guide. Spring settings live in `application.properties`; Ktor engine selection and identity live in its short entrypoint, with `PORT` as the external configuration. The core is not an executable application on its own.

Common DTOs are small Kotlin `data class` declarations. `data class Message(val message: String)` defines an immutable property, getter, constructor, value equality and useful `toString`. `val` means the property cannot be reassigned; `var` permits reassignment. A Java record is a useful equivalent:

```kotlin
data class Message(val message: String)
val greeting = Message("Hello")
```

```java
record Message(String message) {}
var greeting = new Message("Hello");
```

The Java local `var` infers the type but is not Kotlin's mutability marker. Kotlin `fun` declares a function. `fun rest() = Message()` is an expression-bodied function whose return type is inferred. A top-level function does not need a utility class; Kotlin compiles `Main.kt`'s top-level `main` to `MainKt` for Java launchers.

All executable distributions retain ordinary dependency JARs instead of flattening them. This preserves metadata for runtime version discovery and makes classpath inspection easy. Spring Boot auto-configuration is started through `runApplication`, without requiring the Boot packaging plugin: Gradle's built-in `application` plugin produces `installDist` and launch scripts for every family.

The repository intentionally does not introduce a universal controller interface, use-case/service/repository stack, database or reactive wrapper over all implementations. The common metric recorder is shared instrumentation, not a framework adapter.

Read [server engines](server-engines.md) for identity and compatibility checks, and [observability](observability.md) for the application boundary being timed.
