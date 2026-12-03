# mvc-jetty

**Framework:** Spring MVC. **Engine:** Jetty. **Local port:** 8082. **Docker port:** 8080.

## Execution model

Servlet request threads; Thread.sleep occupies the platform thread. Virtual threads are disabled.

## Source and configuration

- Application code: [`spring-mvc/core/src/main/kotlin/dev/jvm/lab/mvc/LabController.kt`](../../spring-mvc/core/src/main/kotlin/dev/jvm/lab/mvc/LabController.kt). Open the corresponding MVC, WebFlux and Ktor cores side by side to compare endpoint implementations.
- Entrypoint: `src/main/kotlin/dev/jvm/lab/mvcjetty/Main.kt`.
- Configuration: src/main/resources/application.properties sets service identity, port, explicit Servlet/Reactive mode, metrics tags and graceful shutdown. The core excludes the default server starter; this module adds only the selected engine starter.
- Each executable module contains only engine dependencies and startup/configuration. Runtime identity is checked against the actual created server instance.
- Versions: consult `/api/info` and [engine notes](../../docs/server-engines.md); Ktor dependencies are independent of Spring BOM.

## Run from repository root

```sh
./gradlew :spring-mvc:jetty:run
PORT=18080 ./gradlew :spring-mvc:jetty:run
./gradlew :spring-mvc:jetty:dependencies --configuration runtimeClasspath
./gradlew :tests:integration:test -Pservices=mvc-jetty
docker compose --profile mvc-jetty up --build -d
curl -i http://localhost:8082/api/info
curl -i 'http://localhost:8082/api/rest/delayed?delayMs=1000'
curl -fsS http://localhost:8082/actuator/prometheus
```

Health is `/health`, REST is `/api/rest`; delay is validated in 0–10000 ms. Docker healthcheck probes the real listener. Local Java 25 is required outside Docker.

## What differs

This application shares the HTTP contract and `Spring MVC` core with its sibling engines, but starts Jetty explicitly. Compared with the other families, the controller/routing and waiting model remain idiomatic to Spring MVC. Merely finding Netty in runtimeClasspath is not accepted as engine evidence; `/api/info.runtimeEngineClass` comes from the actual server object.

[Official engine documentation](https://docs.spring.io/spring-boot/how-to/webserver.html) · [Concurrency guide](../../docs/concurrency-models.md) · [Observability](../../docs/observability.md)
