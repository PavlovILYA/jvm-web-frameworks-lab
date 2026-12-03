# Project instructions

- Build an educational JVM web framework laboratory, prioritizing readable Kotlin over enterprise patterns.
- Scope is 0.1.0: nine engines, REST, delayed REST, observability and Playground. Never implement later roadmap features without a separate task.
- All development goes through feature branches and Pull Requests to main. Never merge, enable auto-merge, tag or release without explicit authorization. Preserve user changes. Do not force-push without explicit agreement. The initial empty-repository README commit is the only direct main change.
- Keep framework implementations in their own core modules and executable engine modules thin. Share DTOs and metric conventions, never a universal framework abstraction.
- Use stable pinned versions, official BOMs, Java 25 and Gradle Wrapper. Do not force Spring dependency versions onto Ktor.
- Explain Kotlin syntax, suspend functions and coroutines from first principles; include equivalent Java/Kotlin examples where practical.
- Test real HTTP listeners and engine identity for all nine applications. Use JUnit 5. Keep tests deterministic and timing tolerances generous.
- Update English and Russian READMEs, module documentation, CHANGELOG and relevant docs with behavior changes.
- Never claim untested functionality works. Record exact checks, failures and environment limitations in the PR and final report.
- Keep metric labels bounded, Docker ports localhost-only by default, and compare metrics with the same semantics.
