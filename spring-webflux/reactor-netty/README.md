# webflux-netty

**Framework:** Spring WebFlux. **Engine:** Reactor Netty. **Local port:** 8083. **Docker port:** 8080.

## Execution model

Reactive Streams; Mono.delay schedules a timer. Servlet adapters are used on Tomcat/Jetty; they do not turn the controller into MVC.

## Source and configuration

- Application code: [`spring-webflux/core/src/main/kotlin/dev/jvm/lab/webflux/LabController.kt`](../../spring-webflux/core/src/main/kotlin/dev/jvm/lab/webflux/LabController.kt). Open the corresponding MVC, WebFlux and Ktor cores side by side to compare endpoint implementations.
- Entrypoint: `src/main/kotlin/dev/jvm/lab/webfluxnetty/Main.kt`.
- Configuration: src/main/resources/application.properties sets service identity, port, explicit Servlet/Reactive mode, metrics tags and graceful shutdown. The core excludes the default server starter; this module adds only the selected engine starter.
- Each executable module contains only engine dependencies and startup/configuration. Runtime identity is checked against the actual created server instance.
- Versions: consult `/api/info` and [engine notes](../../docs/server-engines.md); Ktor dependencies are independent of Spring BOM.

## Run from repository root

```sh
./gradlew :spring-webflux:reactor-netty:run
PORT=18080 ./gradlew :spring-webflux:reactor-netty:run
./gradlew :spring-webflux:reactor-netty:dependencies --configuration runtimeClasspath
./gradlew :tests:integration:test -Pservices=webflux-netty
docker compose --profile webflux-netty up --build -d
curl -i http://localhost:8083/api/info
curl -i 'http://localhost:8083/api/rest/delayed?delayMs=1000'
curl -fsS http://localhost:8083/actuator/prometheus
```

Health is `/health`, REST is `/api/rest`; delay is validated in 0–10000 ms. Docker healthcheck probes the real listener. Local Java 25 is required outside Docker.

## What differs

This application shares the HTTP contract and `Spring WebFlux` core with its sibling engines, but starts Reactor Netty explicitly. Compared with the other families, the controller/routing and waiting model remain idiomatic to Spring WebFlux. Merely finding Netty in runtimeClasspath is not accepted as engine evidence; `/api/info.runtimeEngineClass` comes from the actual server object.

[Official engine documentation](https://docs.spring.io/spring-boot/how-to/webserver.html) · [Concurrency guide](../../docs/concurrency-models.md) · [Observability](../../docs/observability.md)
