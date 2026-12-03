package dev.jvm.lab.mvc

import dev.jvm.lab.contracts.*
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class LabController(private val identity: RuntimeInfo) {
    @GetMapping("/health", produces = ["application/json"])
    fun health() = Health()

    @GetMapping("/api/info", produces = ["application/json"])
    fun info() = identity.info()

    @GetMapping("/api/rest", produces = ["application/json"])
    fun rest() = Message()

    @GetMapping("/api/rest/delayed", produces = ["application/json"])
    fun delayed(request: jakarta.servlet.http.HttpServletRequest): Message {
        val delayMs = parseDelayQuery(request.queryString)
        try {
            // Deliberately occupies a platform request thread for the entire wait.
            Thread.sleep(delayMs)
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "Request interrupted", interrupted)
        }
        return Message()
    }
}

@org.springframework.web.bind.annotation.RestControllerAdvice
class DelayErrors {
    @org.springframework.web.bind.annotation.ExceptionHandler(IllegalArgumentException::class)
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
    fun invalidDelay() = ApiError(DELAY_ERROR)
}
