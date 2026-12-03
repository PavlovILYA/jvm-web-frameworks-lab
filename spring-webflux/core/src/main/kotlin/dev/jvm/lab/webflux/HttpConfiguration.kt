package dev.jvm.lab.webflux

import dev.jvm.lab.metrics.HttpMetrics
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.reactive.CorsWebFilter
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource
import org.springframework.web.server.WebFilter
import reactor.core.publisher.SignalType
import reactor.core.publisher.Mono
import java.util.concurrent.atomic.AtomicInteger

@Configuration
class HttpConfiguration {
    @Bean fun metricsFilter(registry: MeterRegistry): WebFilter {
        val metrics = HttpMetrics(registry)
        return WebFilter { exchange, chain ->
            val route = exchange.request.path.value()
            if (exchange.request.method.name() != "GET" || route !in HttpMetrics.ROUTES) chain.filter(exchange)
            else reactor.core.publisher.Mono.defer {
                val start = metrics.begin()
                val status = AtomicInteger(200)
                // Servlet containers can recycle their response before doFinally runs.
                exchange.response.beforeCommit {
                    status.set(exchange.response.statusCode?.value() ?: 200)
                    Mono.empty<Void>()
                }
                Mono.defer { chain.filter(exchange) }
                    .doOnError { status.set(500) }
                    .doFinally { signal -> metrics.finish(start, route, status.get(), signal == SignalType.CANCEL) }
            }
        }
    }
    @Bean fun corsFilter(): CorsWebFilter {
        val config = CorsConfiguration().apply {
            allowedOrigins = listOf("http://localhost:8090", "http://127.0.0.1:8090")
            allowedMethods = listOf("GET", "OPTIONS")
            allowedHeaders = listOf("Accept", "Content-Type")
            exposedHeaders = listOf("Content-Type", "Content-Length", "Date", "Server")
        }
        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", config)
        return CorsWebFilter(source)
    }
}
