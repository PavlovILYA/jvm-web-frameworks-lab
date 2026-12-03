# Foundation implementation plan

**Goal:** Deliver the user's 0.1.0 specification as a reviewable PR.
**Architecture:** Common DTOs and application metric names; independent MVC, WebFlux and Ktor core implementations; nine thin executable modules. Browser Playground talks directly to local HTTP listeners.
**Tech stack:** Java 25, Kotlin, Gradle Kotlin DSL, Boot 4, Ktor 3, Micrometer, Prometheus, Grafana.
**Spec:** User-provided JVM Web Frameworks Lab — 0.1.0 Foundation, sections 1–17.

The user explicitly requests autonomous implementation following this short plan, in the repository root and named feature branch; no additional design approval or worktree is needed.

- [ ] Foundation: version catalog, wrapper, contracts, JUnit 5 contract checks, project instructions.
- [ ] Servers: three framework cores and nine engine entrypoints/configurations; run real-server tests sequentially. Validate delays, JSON, CORS, runtime identity and metrics.
- [ ] Infrastructure: reusable Docker builds, twelve-service Compose profiles, common limits, provisioned Prometheus/Grafana, smoke scripts.
- [ ] Playground: accessible native HTML/CSS/JS, availability, parallel comparison, curl and source links.
- [ ] Documentation: two READMEs, nine module guides, six educational guides, roadmap and changelog.
- [ ] Verification: Gradle build, runtime classpaths, Compose configs/build/up, smoke, targets, dashboard and UI; record limitations. Commit, push, open PR; never merge.

Review focus: malformed/duplicate delay values; cancellation and metric cleanup; actual HTTP server vs incidental classpath libraries; unselected Compose targets; browser CORS and unavailable servers. Tests cover each where executable; document remaining empirical limits.
