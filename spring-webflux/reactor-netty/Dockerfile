FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.gradle,sharing=locked ./gradlew :spring-webflux:reactor-netty:installDist --no-daemon

FROM eclipse-temurin:25.0.5.1_2-jre-noble
WORKDIR /opt/lab
COPY --from=build /workspace/spring-webflux/reactor-netty/build/install/reactor-netty/ ./
COPY --chmod=755 infrastructure/healthcheck.sh /opt/lab/healthcheck.sh
ENV PORT=8080
EXPOSE 8080
USER 10001:10001
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=5 CMD ["/opt/lab/healthcheck.sh"]
ENTRYPOINT ["java", "-cp", "/opt/lab/lib/*", "dev.jvm.lab.webfluxnetty.MainKt"]
