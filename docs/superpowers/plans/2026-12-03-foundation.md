# Foundation implementation plan

**Goal:** Deliver the user's 0.1.0 specification as a reviewable PR.
**Architecture:** Common DTOs and application metric names; independent MVC, WebFlux and Ktor core implementations; nine thin executable modules. Browser Playground talks directly to local HTTP listeners.
**Tech stack:** Java 25, Kotlin, Gradle Kotlin DSL, Boot 4, Ktor 3, Micrometer, Prometheus, Grafana.
**Spec:** User-provided JVM Web Frameworks Lab — 0.1.0 Foundation, sections 1–17.

The user explicitly requests autonomous implementation following this short plan, in the repository root and named feature branch; no additional design approval or worktree is needed.

- [x] Foundation: version catalog, wrapper, contracts, JUnit 5 contract checks, project instructions.
- [x] Servers: three framework cores and nine engine entrypoints/configurations; run real-server tests sequentially. Validate delays, JSON, CORS, runtime identity and metrics.
- [x] Infrastructure: reusable Docker builds, twelve-service Compose profiles, common limits, provisioned Prometheus/Grafana, smoke scripts.
- [x] Playground: accessible native HTML/CSS/JS, availability, parallel comparison, curl and source links.
- [x] Documentation: two READMEs, nine module guides, six educational guides, roadmap and changelog.
- [x] Verification: Gradle build, runtime classpaths, Compose configs/build/up, smoke, targets, dashboard and UI; record limitations. Record evidence and prepare delivery; never merge.

Review focus: malformed/duplicate delay values; cancellation and metric cleanup; actual HTTP server vs incidental classpath libraries; unselected Compose targets; browser CORS and unavailable servers. Tests cover each where executable; document remaining empirical limits.

Delivery: push the named feature branch and open the user-requested manual-review PR. The PR URL is returned in the final report; no release or merge is part of this plan.
