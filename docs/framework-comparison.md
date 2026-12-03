# Spring MVC, Spring WebFlux and Ktor

A framework supplies routing, request binding, JSON integration and application lifecycle. An engine accepts TCP connections, parses HTTP and drives request processing. Replacing Tomcat with Jetty does not replace MVC with WebFlux.

| Concern | Spring MVC | Spring WebFlux | Ktor |
|---|---|---|---|
| Basic handler | annotated controller | annotated controller returning Mono | routing DSL and call.respond |
| Delayed endpoint | Thread.sleep | Mono.delay | kotlinx.coroutines.delay |
| Waiting in this lab | occupies platform thread | timer signals reactive pipeline | coroutine suspension |
| Transport choices here | Tomcat, Jetty | Reactor Netty, Tomcat, Jetty | Netty, CIO, Tomcat, Jetty |
| Main contract source | spring-mvc/core | spring-webflux/core | ktor/core |

Delay query validation reads the raw query in each native request API and delegates to a small common contract helper. This preserves duplicate/bare parameters and exact case: some framework query maps merge values or names. A missing `delayMs` defaults to 1000, a bare/empty/duplicate value is invalid, and `DelayMs` is an unrelated parameter. The common helper does not hide the three waiting implementations.

## Ordinary return value

An ordinary controller computes the value before returning it. Kotlin's type inference does not change execution behavior.

```kotlin
@GetMapping("/api/rest")
fun rest(): Message = Message("Hello")
```

```java
@GetMapping("/api/rest")
public Message rest() {
    return new Message("Hello");
}
```

## Mono

`Mono<T>` describes a Reactive Streams publisher that can emit zero or one value, then complete, or fail. It is not the value itself. `Mono.just(value)` already has a value; `Mono.delay(duration)` emits later through a scheduler. Spring subscribes to the returned publisher and writes the result. Calling `block()` on an event loop defeats this model; this lab does not do that.

```kotlin
@GetMapping("/api/rest")
fun rest(): Mono<Message> = Mono.just(Message("Hello"))
```

```java
@GetMapping("/api/rest")
public Mono<Message> rest() {
    return Mono.just(new Message("Hello"));
}
```

WebFlux on Tomcat/Jetty uses the Servlet asynchronous/non-blocking adapter; explicit `spring.main.web-application-type=reactive` and absence of the MVC starter keep the intended mode. The controller API remains reactive on those engines.

## Ktor routing

```kotlin
routing {
    get("/api/rest") {
        call.respond(Message("Hello"))
    }
}
```

`routing { ... }` takes a lambda (a block passed as a function argument). Kotlin allows a final lambda argument outside parentheses. The block has a receiver: routing functions can be called without repeatedly naming a router object. `call` is the current HTTP exchange. `respond` serializes and sends an object through installed content negotiation.

Ktor's handler is a suspending function. Java does not have direct equivalent syntax for Kotlin suspending lambdas: mechanically exposing their compiler-generated `Continuation` parameter is not a useful beginner example. An asynchronous Java `CompletionStage` illustrates deferred completion, but is a different API and cancellation model. See [concurrency](concurrency-models.md).

Neither reactive types nor coroutines make CPU work free or automatically convert JDBC/file operations into non-blocking operations. Those experiments belong to later versions.

Official references: [Spring MVC](https://docs.spring.io/spring-framework/reference/web/webmvc.html), [WebFlux](https://docs.spring.io/spring-framework/reference/web/webflux.html), [Ktor routing](https://ktor.io/docs/server-routing.html).
