package dev.jvm.lab.mvc

import dev.jvm.lab.metrics.HttpMetrics
import io.micrometer.core.instrument.MeterRegistry
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class HttpConfiguration : WebMvcConfigurer {
    override fun addCorsMappings(registry: CorsRegistry) {
        registry.addMapping("/**")
            .allowedOrigins("http://localhost:8090", "http://127.0.0.1:8090")
            .allowedMethods("GET", "OPTIONS")
            .allowedHeaders("Accept", "Content-Type")
            .exposedHeaders("Content-Type", "Content-Length", "Date", "Server")
    }
    @Bean fun metricsFilter(registry: MeterRegistry): OncePerRequestFilter {
        val metrics = HttpMetrics(registry)
        return object : OncePerRequestFilter() {
            override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
                val route = request.requestURI
                if (request.method != "GET" || route !in HttpMetrics.ROUTES) {
                    chain.doFilter(request, response)
                    return
                }
                val start = metrics.begin()
                var failed = false
                try { chain.doFilter(request, response) }
                catch (failure: Exception) { failed = true; throw failure }
                finally { metrics.finish(start, route, if (failed) 500 else response.status) }
            }
        }
    }
}
