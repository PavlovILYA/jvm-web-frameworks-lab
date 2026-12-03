# ktor-netty

**Framework:** Ktor. **Engine:** Netty. **Local port:** 8086. **Docker port:** 8080.

## Execution model

Kotlin coroutines; delay suspends the coroutine. The engine provides HTTP transport; suspend does not turn arbitrary blocking calls into non-blocking operations.

## Source and configuration

- Application code: [`ktor/core/src/main/kotlin/dev/jvm/lab/ktor/LabModule.kt`](../../ktor/core/src/main/kotlin/dev/jvm/lab/ktor/LabModule.kt). Open the corresponding MVC, WebFlux and Ktor cores side by side to compare endpoint implementations.
- Entrypoint: `src/main/kotlin/dev/jvm/lab/ktornetty/Main.kt`.
- Configuration: explicit embeddedServer factory, PORT environment variable and labModule(serviceId, engine). Jakarta engine artifact is used for Servlet engines.
- Each executable module contains only engine dependencies and startup/configuration. Runtime identity is checked against the actual created server instance.
- Versions: consult `/api/info` and [engine notes](../../docs/server-engines.md); Ktor dependencies are independent of Spring BOM.

## Run from repository root

```sh
./gradlew :ktor:netty:run
PORT=18080 ./gradlew :ktor:netty:run
./gradlew :ktor:netty:dependencies --configuration runtimeClasspath
./gradlew :tests:integration:test -Pservices=ktor-netty
docker compose --profile ktor-netty up --build -d
curl -i http://localhost:8086/api/info
curl -i 'http://localhost:8086/api/rest/delayed?delayMs=1000'
curl -fsS http://localhost:8086/metrics
```

Health is `/health`, REST is `/api/rest`; delay is validated in 0–10000 ms. Docker healthcheck probes the real listener. Local Java 25 is required outside Docker.

## What differs

This application shares the HTTP contract and `Ktor` core with its sibling engines, but starts Netty explicitly. Compared with the other families, the controller/routing and waiting model remain idiomatic to Ktor. Merely finding Netty in runtimeClasspath is not accepted as engine evidence; `/api/info.runtimeEngineClass` comes from the actual server object.

[Official engine documentation](https://ktor.io/docs/server-engines.html) · [Concurrency guide](../../docs/concurrency-models.md) · [Observability](../../docs/observability.md)
