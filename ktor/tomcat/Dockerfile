FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.gradle,sharing=locked ./gradlew :ktor:tomcat:installDist --no-daemon

FROM eclipse-temurin:25.0.5.1_2-jre-noble
WORKDIR /opt/lab
COPY --from=build /workspace/ktor/tomcat/build/install/tomcat/ ./
COPY --chmod=755 infrastructure/healthcheck.sh /opt/lab/healthcheck.sh
ENV PORT=8080
EXPOSE 8080
# Embedded Tomcat creates its base directory in the working directory.
WORKDIR /tmp
USER 10001:10001
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=5 CMD ["/opt/lab/healthcheck.sh"]
ENTRYPOINT ["java", "-cp", "/opt/lab/lib/*", "dev.jvm.lab.ktortomcat.MainKt"]
