# JVM Web Frameworks Lab

An educational, open-source laboratory for reading and comparing real Kotlin implementations of JVM web frameworks, HTTP engines and waiting models. Version **0.1.0** implements REST, delayed REST, observable application metrics and a small browser console. It is not a benchmark suite or an enterprise sample application.

[Русская документация](README.ru.md) · [Roadmap](ROADMAP.md) · [Changelog](CHANGELOG.md)

```mermaid
flowchart LR
  Browser[Browser Playground :8090] --> MVC[MVC core → Tomcat / Jetty]
  Browser --> Flux[WebFlux core → Reactor Netty / Tomcat / Jetty]
  Browser --> Ktor[Ktor core → Netty / CIO / Tomcat / Jetty]
  MVC --> Common[Common contracts + metric conventions]
  Flux --> Common
  Ktor --> Common
  Prometheus[Prometheus :9090] -->|scrape| MVC
  Prometheus -->|scrape| Flux
  Prometheus -->|scrape| Ktor
  Grafana[Grafana :3000] -->|PromQL| Prometheus
```

## Framework and engine matrix

| Service | Framework | Engine | Host port | Gradle module |
|---|---|---|---:|---|
| mvc-tomcat | Spring MVC | Tomcat | 8081 | `:spring-mvc:tomcat` |
| mvc-jetty | Spring MVC | Jetty | 8082 | `:spring-mvc:jetty` |
| webflux-netty | Spring WebFlux | Reactor Netty | 8083 | `:spring-webflux:reactor-netty` |
| webflux-tomcat | Spring WebFlux | Tomcat | 8084 | `:spring-webflux:tomcat` |
| webflux-jetty | Spring WebFlux | Jetty | 8085 | `:spring-webflux:jetty` |
| ktor-netty | Ktor | Netty | 8086 | `:ktor:netty` |
| ktor-cio | Ktor | CIO | 8087 | `:ktor:cio` |
| ktor-tomcat | Ktor | Tomcat | 8088 | `:ktor:tomcat` |
| ktor-jetty | Ktor | Jetty | 8089 | `:ktor:jetty` |

All nine combinations are separate executable applications. MVC uses Servlet request handling; WebFlux stays reactive even on Servlet engines. Ktor explicitly selects its engine factory. Ktor Tomcat and Jetty use Jakarta artifacts. No virtual threads are enabled.

Spring's BOM controls Spring engine versions; Ktor's own published dependencies control its engines. Libraries are not forcibly aligned between frameworks. `/api/info` reports the runtime server class and loaded library versions. See [version selection](docs/server-engines.md) and [verification record](docs/verification.md) for empirical results and limitations.

## Requirements

- JDK **25** (set `JAVA_HOME`; no system JDK installation is changed by the project).
- Gradle Wrapper **9.9.3**; no global Gradle required. First build needs internet access.
- Docker with Compose v2 and BuildKit for containers; Linux, macOS Intel and Apple Silicon. Base images support amd64/arm64; no platform is forced.
- Python 3 for smoke checks. A modern browser for Playground (Fetch, Clipboard API, AbortSignal.timeout).
- A full run reserves up to 9 × 512 MiB for servers plus infrastructure. Allocate **8 GiB or more** to Docker for a full experiment; use family/individual profiles on smaller machines.

Pinned stack: Kotlin **2.4.21**, Spring Boot **4.2.0**, Ktor **3.6.2**, JUnit **5.14.5**. Spring and Ktor may use different Micrometer/engine versions; the actual resolved versions matter more than a single marketing version.

## Local development

```sh
export JAVA_HOME=/path/to/jdk-25
./gradlew build
./gradlew :spring-mvc:tomcat:run
# Other examples, in separate terminals:
./gradlew :spring-webflux:reactor-netty:run
./gradlew :ktor:netty:run
# Run one real-server integration test:
./gradlew :tests:integration:test -Pservices=ktor-jetty
# Inspect actual runtime dependencies:
./gradlew :ktor:jetty:dependencies --configuration runtimeClasspath
```

The ports in the table must be free; existing services can prevent Docker from publishing a port. Playground uses the published matrix ports. To check a single listener moved to another host port, use `python3 tests/smoke.py --services mvc-tomcat --port 18081`.

Each application defaults to its host port in the table; set `PORT` to override. All servers use 8080 inside Docker. `build` includes unit tests and real HTTP integration tests for all nine servers, started and stopped sequentially. See each engine module's README for its exact command.

## Docker Compose

```sh
# Optional overrides (local development credentials only):
cp .env.example .env

docker compose --profile all up --build -d
# Or choose ONE family/individual profile:
docker compose --profile mvc up --build -d
docker compose --profile webflux up --build -d
docker compose --profile ktor up --build -d
docker compose --profile ktor-cio up --build -d

docker compose --profile all ps
python3 tests/smoke.py --services all
# For partial runs, specify only the selected applications:
python3 tests/smoke.py --services mvc-tomcat,mvc-jetty

docker compose down
```

Prometheus, Grafana and Playground have no profile and accompany every selected profile. A full run contains **12 containers**. Profiles select what to start, but do not stop applications already started under another profile: run `docker compose down` before switching experiments. Data volumes survive `down`; `down -v` deliberately deletes metrics and Grafana state.

Docker builds run only the target module's `installDist` and dependencies, with a reusable Gradle cache mount. Images use a JDK builder and a JRE runtime, non-root processes, exec-form Java entrypoints, identical JVM options and health checks. CPU/RAM limits are configured equally through `.env.example`. The default JVM heap cap is 256 MiB; container memory is 512 MiB, which also includes native memory. Never interpret heap usage as container/process memory usage.

All published ports bind to **127.0.0.1**:

| Tool | Address | Access |
|---|---|---|
| Playground | http://localhost:8090 | No login |
| Grafana | http://localhost:3000/d/jvm-lab | `admin` / `lab-local-only` by default |
| Prometheus | http://localhost:9090 | No login |

Grafana datasource and the comparison dashboard are provisioned automatically. Variables filter service, framework and engine. Stopped targets are expected to show `up=0`. With no traffic, histogram quantiles can be absent; no measurements are fabricated.

## HTTP contract

```sh
curl -i http://localhost:8081/health
curl -i http://localhost:8081/api/info
curl -i http://localhost:8081/api/rest
curl -i 'http://localhost:8081/api/rest/delayed?delayMs=1000'
curl -i 'http://localhost:8081/api/rest/delayed?delayMs=-1'
curl -fsS http://localhost:8081/actuator/prometheus
curl -fsS http://localhost:8086/metrics
```

Success responses are `200 application/json`. Health is `{"status":"UP"}`; both REST routes return `{"message":"Hello from JVM Web Frameworks Lab"}`. The default delay is 1000 ms, range **0–10000**, one integer parameter only. Invalid values return `400 application/json` with `{"error":"delayMs must be an integer between 0 and 10000"}`. Extra unrelated query parameters are ignored.

MVC blocks a platform thread using `Thread.sleep`, WebFlux schedules `Mono.delay`, Ktor suspends with `delay`. Artificial waiting illustrates waiting behavior; it is not real network/database I/O. MVC restores interruption status. Reactor cancellation disposes the timer; coroutine cancellation propagates. A client disconnect does not guarantee every Servlet engine immediately interrupts blocking work.

`/api/info` includes service/application/framework/engine versions, Java/Kotlin versions, concurrency model, `runtimeEngineClass`, and `versionSource`. The server instance supplies identity; version metadata comes from a loaded library manifest or JAR filename, never an invented fallback. Application version is the release source constant. CIO's engine version is the Ktor CIO artifact version; its implementation is part of Ktor.

## Metrics and verification

- Spring: `/actuator/prometheus`; Ktor: `/metrics`.
- [Prometheus targets](http://localhost:9090/targets) shows selected servers UP and intentionally unselected servers DOWN.
- Query `lab_http_requests_seconds_count`, `lab_http_active_requests`, `jvm_threads_live_threads` and `up` in Prometheus.
- Custom application metrics share bounded route/outcome labels and identical latency bucket boundaries. JVM metrics come from Micrometer binders. Exact semantics and PromQL are in [observability](docs/observability.md).
- Playground supports concurrent manual requests, JSON, HTTP status, exposed headers, timings, repeat and copy-curl. Only localhost:8090 and 127.0.0.1:8090 are allowed CORS origins. Health polling itself produces application requests.
- PR CI validates the Wrapper, builds/tests every engine using real HTTP sockets, checks Compose, builds engine Docker images and smoke-tests them in matrix jobs. Infrastructure provisioning has its own check.

## Learning guide

[Architecture](docs/architecture.md) · [Framework comparison](docs/framework-comparison.md) · [Server engines](docs/server-engines.md) · [Concurrency models](docs/concurrency-models.md) · [Communication patterns](docs/communication-patterns.md) · [Observability](docs/observability.md)

The guides explain Kotlin from basic syntax and include Java equivalents where practical. The three framework cores intentionally expose their differences directly.

## Roadmap and limits

0.1 REST foundation → 0.2 polling/SSE → 0.3 WebSocket/streaming → 0.4 database I/O → 0.5 performance methodology → 0.6 advanced implementations → 0.7 network internals. See [ROADMAP.md](ROADMAP.md) for the full plan.

There is no database, authentication, message broker, Kubernetes, load benchmark, virtual-thread variant, SSE or WebSocket in 0.1.0. Framework-level built-in metrics differ in scope: compare only the documented common application metrics. Socket flushing, client disconnect detection and scheduling differ by engine; request timings are comparable application-pipeline observations, not wire-level latency. This local lab is not hardened for public deployment.

Exact checks performed for this PR, known failures and platform coverage are recorded in [docs/verification.md](docs/verification.md). Dependency resolution and image availability require network access. No cross-platform validation is implied merely by multi-architecture images.
