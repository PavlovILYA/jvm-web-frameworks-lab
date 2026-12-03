# Waiting, threads and coroutines

A platform thread is an OS-backed Java thread. An event loop repeatedly processes ready I/O events/tasks on a small set of threads. Blocking an event-loop thread delays unrelated work assigned to it. Non-blocking I/O returns control while an operation is pending; a completion callback or continuation resumes work when ready. CPU-bound work still occupies a processor.

## The same delay, three implementations

MVC deliberately holds a platform request thread:

```kotlin
try {
    Thread.sleep(delayMs)
} catch (interrupted: InterruptedException) {
    Thread.currentThread().interrupt()
    throw interrupted
}
return Message()
```

```java
try {
    Thread.sleep(delayMs);
} catch (InterruptedException interrupted) {
    Thread.currentThread().interrupt();
    throw interrupted;
}
return new Message();
```

The production MVC controller translates interruption to HTTP 503 where a response can still be sent. Restoring the flag preserves cancellation information for surrounding Java code. Browser disconnection alone does not reliably interrupt a sleeping Servlet request: work may continue until the bounded delay finishes. Virtual threads are disabled in this baseline.

WebFlux returns a publisher describing future completion:

```kotlin
return Mono.delay(Duration.ofMillis(delayMs)).map { Message() }
```

```java
return Mono.delay(Duration.ofMillis(delayMs)).map(ignored -> new Message());
```

`map { ... }` transforms the emitted timer value into the response DTO. Spring subscribes; the request thread is not held during timer waiting. Cancelling the subscription disposes the pending timer. `Mono` is not a thread or a guarantee that every operator runs on an event loop: schedulers and transport adapters determine actual execution.

Ktor suspends the handler's coroutine:

```kotlin
suspend fun waitForMessage(delayMs: Long): Message {
    delay(delayMs)
    return Message()
}
```

A coroutine is a resumable computation. `suspend` allows a function to suspend and later resume without holding its executing thread during a cooperative suspension point. The compiler preserves local state in a continuation. `delay` schedules resumption; `Thread.sleep` inside a suspend function would still block a thread.

Coroutines run on dispatchers/engine execution contexts. Suspension is not a new OS thread, and resumption need not occur on the same thread. A suspending function can call other suspending functions. Cancellation is cooperative: `delay` reacts to it by throwing `CancellationException`. The production routing does not swallow this exception; instrumentation decrements active requests in `finally` and rethrows cancellation.

Java's asynchronous style is conceptually related but does not have the same suspension syntax or structured cancellation semantics:

```java
CompletableFuture<Message> waitForMessage(long delayMs) {
    return CompletableFuture.supplyAsync(
        Message::new,
        CompletableFuture.delayedExecutor(delayMs, TimeUnit.MILLISECONDS));
}
```

This Java example schedules work without sleeping a request thread; it is not a drop-in Java implementation of Ktor's suspending handler. A coroutine's generated `Continuation` parameter is an implementation mechanism, not the API beginners should manually write.

## What the experiment means

Send overlapping delayed requests, observe active requests, platform thread counts and CPU in Grafana. MVC may occupy more waiting request threads. WebFlux/Ktor can keep many timers pending without one platform thread per timer. Do not conclude that a few browser requests establish throughput or latency rankings.

Artificial delay performs no real database/network work. It does not model connection pools, drivers, remote queues, transaction time, serialization costs or backpressure. Event-loop versus platform-thread behavior also depends on the selected engine. Real I/O comparisons, JDBC/R2DBC and Virtual Threads are future versions.

Official references: [Kotlin coroutine basics](https://kotlinlang.org/docs/coroutines-basics.html), [cancellation](https://kotlinlang.org/docs/cancellation-and-timeouts.html), [Reactor Mono](https://projectreactor.io/docs/core/release/api/reactor/core/publisher/Mono.html), [WebFlux concurrency](https://docs.spring.io/spring-framework/reference/web/webflux/new-framework.html).
