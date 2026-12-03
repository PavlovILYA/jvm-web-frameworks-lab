package dev.jvm.lab.webflux

import dev.jvm.lab.contracts.*
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono
import java.time.Duration

@RestController
class LabController(private val identity: RuntimeInfo) {
    @GetMapping("/health", produces = ["application/json"])
    fun health() = Health()

    @GetMapping("/api/info", produces = ["application/json"])
    fun info() = identity.info()

    @GetMapping("/api/rest", produces = ["application/json"])
    fun rest() = Mono.just(Message())

    @GetMapping("/api/rest/delayed", produces = ["application/json"])
    fun delayed(request: org.springframework.http.server.reactive.ServerHttpRequest): Mono<Message> {
        val delayMs = parseDelayQuery(request.uri.rawQuery)
        // Mono.delay schedules a timer. Cancellation disposes the pending subscription.
        return Mono.delay(Duration.ofMillis(delayMs)).map { Message() }
    }
}

@org.springframework.web.bind.annotation.RestControllerAdvice
class DelayErrors {
    @org.springframework.web.bind.annotation.ExceptionHandler(IllegalArgumentException::class)
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
    fun invalidDelay() = ApiError(DELAY_ERROR)
}
