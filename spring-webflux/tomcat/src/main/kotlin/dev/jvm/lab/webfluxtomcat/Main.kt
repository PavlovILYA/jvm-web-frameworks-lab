package dev.jvm.lab.webfluxtomcat

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["dev.jvm.lab.webflux"])
class LabApplication

fun main(args: Array<String>) {
    runApplication<LabApplication>(*args)
}
