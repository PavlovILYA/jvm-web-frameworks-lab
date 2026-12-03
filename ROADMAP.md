# Roadmap

Only 0.1.0 belongs to the foundation PR. Later versions are plans, not implemented endpoints or guarantees.

## 0.1.0 — Foundation

Nine independent server applications; REST and delayed REST; Docker Compose profiles; Micrometer, Prometheus and provisioned Grafana; native Web Playground; educational documentation; real-server HTTP contract tests and PR CI.

## 0.2.0 — Polling and SSE

Implement equivalent short polling, long polling and Server-Sent Events scenarios:

- Spring MVC: DeferredResult and SseEmitter.
- Spring WebFlux: Mono, Flux and ServerSentEvent.
- Ktor: suspend functions and SSE plugin.

Explore SSE framing, HTTP response lifecycle, cancellation and reconnection.

## 0.3.0 — WebSocket and Streaming

WebSocket, webhook, NDJSON, bidirectional communication and streaming HTTP responses. Compare WebSocket/SSE, extend Playground, add active-connection metrics.

## 0.4.0 — Database I/O

Optional PostgreSQL through Compose, with comparable SQL, data and connection limits:

- Spring MVC + JDBC.
- Spring MVC + R2DBC with asynchronous adaptation.
- Spring WebFlux + JDBC + boundedElastic.
- Spring WebFlux + R2DBC.
- Ktor + JDBC + Dispatchers.IO.
- Ktor + R2DBC adapted to coroutines.

Keep experiments runnable without a database. Do not automatically multiply every network protocol by every database access mode; isolate the factor under study.

## 0.5.0 — Performance Lab

Choose k6 or another justified load generator. Add ordinary and long-lived HTTP scenarios, SSE/WebSocket load tests, latency/throughput/CPU/memory/thread analysis, blocking/non-blocking I/O comparisons and reproducible methodology, warmup and resource controls.

## 0.6.0 — Advanced Implementations

Spring MVC + Virtual Threads; Spring WebFlux + Kotlin Coroutines; Kotlin Flow; reactive backpressure; alternative implementations of existing scenarios.

## 0.7.0 — Network Internals

Netty without Spring/Ktor, Reactor Netty without Spring, low-level network experiments and event-loop exploration.
