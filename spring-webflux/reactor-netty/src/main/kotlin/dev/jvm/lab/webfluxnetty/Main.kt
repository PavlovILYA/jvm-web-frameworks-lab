package dev.jvm.lab.webfluxnetty

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["dev.jvm.lab.webflux"])
class LabApplication

fun main(args: Array<String>) {
    runApplication<LabApplication>(*args)
}
