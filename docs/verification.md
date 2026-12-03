# Foundation verification record

Verification was performed on 2026-12-03/04 in the repository checkout on macOS Intel. The host started with Java 23; checks use a downloaded Java 25.0.5.1 JDK selected through JAVA_HOME, without changing the system JDK. Docker Engine is 20.10.17, Compose is v2.10.2, and the Linux VM has approximately 4 GiB RAM. Unrelated existing Docker containers were preserved.

## Version and Wrapper evidence

Stable releases and published POMs were inspected through official Spring/Ktor/Gradle documentation, Maven Central metadata and Docker Hub image manifests. The version catalog pins direct versions and uses the Spring Boot and Ktor BOMs independently.

Gradle Wrapper JAR SHA-256 is `621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8` (official Gradle 9.9.3 Wrapper). The distribution SHA-256 is `4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b`, pinned in wrapper properties and checked against the downloaded archive. Downloads use the official downloads.gradle.org URL, a 60-second timeout and three retries.

## Problems found and corrected

- Intermediate Gradle grouping projects initially had no `build` task. The standard `base` plugin supplies their lifecycle tasks.
- Excluding engine starters from Spring cores also removed the Boot 4 web-server event API from their compile classpath. Explicit `spring-boot-web-server` dependencies restore the API while keeping engine selection in launchers.
- MVC Jetty creates `JettyServletWebServer`, while reactive Jetty creates `JettyWebServer`. Runtime detection and test expectations now distinguish the actual classes.
- Jetty may recycle a Servlet response before Reactor's `doFinally`. Reading the response there threw and leaked the active gauge. The filter now captures status before commit and finalizes using the captured value, including classification of unhandled errors.
- Framework query maps differ for bare parameters and case. A small raw-query contract helper preserves exact decoded names and occurrences; no-query defaults, bare/empty values, duplicates, encoded values and mixed-case unrelated parameters are tested.
- Ktor's built-in HTTP method tag accepted arbitrary method names. A registry filter normalizes nonstandard methods to `OTHER`; real requests with custom methods verify that their values are absent from labels.
- The initial GC assertion required an actual collection in a short-lived process. The contract test now checks a GC binder meter registered independently of pause events; pause series remain event-driven.
- The browser reproduced a hidden invalid delay input blocking ordinary requests. Endpoint changes now disable that input when it is hidden.
- The cancellation check retains its first successful active-request sample, avoiding a race with completion. Timer elapsed time is captured before meter registration overhead.
- Older Compose/BuildKit launched build stages concurrently. A locked shared Gradle cache serializes the compilation steps and permits reuse of task outputs.
- The first container Gradle download failed with TLS EOF. The official download URL, timeout and retry settings were adjusted; final outcomes are recorded below.

- Docker-only Ktor/Tomcat startup exposed its default writable-base-directory requirement. Its non-root image now uses `/tmp` as the working directory, keeping `/opt/lab` read-only.
- The old Docker Engine left a Grafana process as a zombie during recreation. Only the lab Grafana container was force-removed; its persistent volume and unrelated containers were preserved. Infrastructure services now use `init: true` as the servers already did.

## Review and scope

An independent read-only review inspected code, installed dependency bytecode and JUnit results. Findings about query parsing, error/cancellation metrics, label bounds and Playground form behavior were addressed. The reviewer did not execute builds or browsers; those checks belong to the execution results below.

Multi-architecture manifests are not proof of running on every platform. Apple Silicon and native Linux host execution were not available in this environment. No throughput benchmark, real database/network-I/O benchmark or production hardening claim is made. Browser timing is exploratory, and JVM heap is not container/process memory.

## Executed source checks

| Check | Result |
|---|---|
| `./gradlew build --no-daemon` with JAVA_HOME pointing to JDK 25 | PASS: 4 contract unit tests and 9 real-server HTTP integration tests, zero failures |
| Real-server vectors | health, JSON info/REST/delayed, default/invalid/bare/duplicate query values, exact parameter case, content type, CORS allow/deny, metrics, active-request cleanup and Ktor method-tag normalization |
| Runtime classpaths | inspected all nine installed distributions; MVC has spring-webmvc, reactive applications have spring-webflux; each selected engine is isolated |
| Wrapper checksums | match official Gradle 9.9.3 Wrapper and distribution checksums |
| `docker compose config --quiet` and `docker compose --profile all config --quiet` | PASS |
| Local Markdown links | PASS: no missing targets |
| `node --check playground/app.js` and Python smoke-script compilation | PASS |
| Real Chromium, all servers stopped | nine Offline states; ordinary REST request after invalid hidden delay now completes the UI flow; RED then GREEN |
| Live Grafana API | database healthy; Prometheus datasource URL correct; provisioned jvm-lab dashboard has 14 panels |

JUnit XML and per-server logs are generated under `common/contracts/build/test-results/test` and `tests/integration/build`. Logs are not committed; CI uploads its own reports. The source suite was run over real TCP listeners from installed distributions, rather than mock framework bindings.

## Final container and browser results

- Full `docker compose --profile all build` completed successfully for all nine servers and Playground. After discovering the non-root Tomcat issue, the corrected Ktor/Tomcat image was rebuilt and verified over HTTP.
- The exact default `docker compose --profile all up -d` was attempted and returned exit 1 because an unrelated existing container owns host port 8081. The repository's default port mapping remains unchanged.
- A temporary configuration outside the repository publishes MVC/Tomcat at **127.0.0.1:18081**. All other host ports and all internal listeners remain as specified. Existing containers were preserved. Do not interpret 8081 on this machine as the lab's MVC/Tomcat listener.
- With that one host-port override, all **12 project containers are running and healthy**, and all **nine real Prometheus targets are UP**. The partial-profile check previously observed the chosen target UP and all eight unselected targets DOWN.
- Docker HTTP smoke checks passed on all nine engines, including JSON metadata types/framework/version, exact health/REST bodies, delay validation, content type, local CORS and Prometheus/JVM metrics.
- Live Grafana provisioning passed: datasource UID `prometheus`, dashboard UID `jvm-lab`, 14 panels and the three expected variables. Prometheus stores actual scraped observations; no mock series or canned benchmark values are used.
- Chromium **158.0.8127.89** verified all nine info/REST responses, delayed/repeat requests across the three families, exposed response headers, native copy-curl, responsive layout without horizontal overflow, and absence of unhandled JavaScript errors. The desktop screenshot was visually inspected; the mobile viewport passed the horizontal-overflow assertion. Browser automation rerouted only MVC/Tomcat's requested 8081 URL to the real 18081 listener; all bodies came from actual servers. Normal Playground still uses the documented default port matrix.
- Actual limits were inspected on all nine server containers: **1 CPU, 512 MiB RAM**, with the common `-Xms64m -Xmx256m -XX:ActiveProcessorCount=1` JVM options and init enabled. This old Compose version's JSON round trip lost the numeric CPU limit in the temporary configuration; its CPU values were restored as decimal strings and equivalent runtime limits applied through `docker update`. The repository's YAML uses decimal strings.
- Exact image manifests were checked for amd64/arm64, including Temurin JDK/JRE, Prometheus, Grafana and unprivileged Nginx. Actual ARM execution remains unverified.

This 4 GiB Docker VM plus the busy 8 GiB host was insufficient for quick simultaneous cold compilation/startup: cold starts exceeded the smoke script's 120-second readiness window. Those attempts failed visibly; after build completion and server readiness the unchanged contract assertions passed. The root READMEs recommend at least 8 GiB for the full profile and family/individual profiles for smaller environments. This run is functional verification, not performance evidence.

With all specified host ports free, the commands in the root READMEs apply directly. For the temporary MVC/Tomcat listener the smoke command was `python3 tests/smoke.py --services mvc-tomcat --port 18081`. Infrastructure checks use `python3 tests/infrastructure.py --services all` in both cases because Prometheus scrapes the unchanged internal 8080 listeners.

All 14 provisioned panel expressions were also executed against the live Prometheus API with All filters: every query succeeded and returned real series (9 service series, or 54 JVM thread-state series). The final Docker smoke/infrastructure checks were repeated after applying the verified CPU limits and passed on all nine servers.
