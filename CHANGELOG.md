# Changelog

## [1.0.0] - 2026-05-13

### Added

- 5 rule files: `spring-boot-core` (always-on, Boot 3 fundamentals), `spring-boot-anti-patterns` (always-on, 20 Boot 2-era regressions), `spring-boot-data` (`.java`), `spring-boot-security` (security configs), `spring-boot-testing` (agent-requested)
- `/spring-boot-new-rest-endpoint` skill: scaffold controller + DTO records + service + ProblemDetail + MockMvc slice test
- `/spring-boot-migrate-to-3` skill: Boot 2 -> 3 migration in 10 ordered steps
- `/spring-boot-validate` skill: grep audit for the 20 tracked anti-patterns
- `/spring-boot-testcontainers` skill: wire `@ServiceConnection` for Postgres/Redis/Kafka in slice and integration tests
- `spring-boot-reviewer` subagent: severity-grouped review
- Test fixtures: deliberately broken Boot 2 sample and idiomatic Boot 3 sample
- Plugin validation script and CI workflow
