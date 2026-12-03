package dev.jvm.lab.mvcjetty

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["dev.jvm.lab.mvc"])
class LabApplication

fun main(args: Array<String>) {
    runApplication<LabApplication>(*args)
}
