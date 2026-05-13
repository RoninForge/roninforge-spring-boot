---
name: spring-boot-validate
description: "Scan a Spring Boot codebase for Boot 2 leftover patterns and anti-patterns: javax.* imports, WebSecurityConfigurerAdapter, antMatchers, field injection, RestTemplate, @Transactional on private methods, ddl-auto=update, secrets in application.properties, @MockBean, @Data on @Entity."
---

# Validate Spring Boot 3 Codebase

## When to Use

When auditing AI-generated Spring Boot, reviewing a Boot 2 -> 3 migration, or preparing for production. Output is a list of locations and suggested fixes.

## Instructions

Run each grep against the project root. Each hit is a candidate; review case by case.

### Boot 2 leftovers (will not compile or behave correctly)

```bash
# javax.* imports
grep -rnE '^import javax\.(persistence|servlet|validation|annotation\.PostConstruct|annotation\.PreDestroy)' --include='*.java' .

# Removed Spring Security 6 APIs
grep -rn 'WebSecurityConfigurerAdapter' --include='*.java' .
grep -rnE '\b(antMatchers|mvcMatchers|regexMatchers)\s*\(' --include='*.java' .

# Deprecated annotations
grep -rn '@EnableGlobalMethodSecurity' --include='*.java' .
grep -rn '@MockBean\|@SpyBean' --include='*.java' .

# Deprecated client
grep -rn 'new RestTemplate(\|RestTemplateBuilder' --include='*.java' .
```

### Bean wiring / injection issues

```bash
# Field injection
grep -rnE '@Autowired\b' --include='*.java' . | grep -v 'constructor\|setter'

# @Transactional on private methods (visual triage required)
grep -rnE '@Transactional[^\n]*\n\s*private' -U --include='*.java' .
```

### Controller / API surface

```bash
# @RequestMapping with method= (use @GetMapping etc)
grep -rnE '@RequestMapping\([^)]*method\s*=' --include='*.java' .

# Catch-all exception handlers
grep -rnE '@ExceptionHandler\((Throwable|Exception)\.class\)' --include='*.java' .

# findAll without Pageable on controllers
grep -rnB 2 'findAll\(\s*\)' --include='*.java' .
```

### JPA / data layer

```bash
# Lombok @Data on @Entity
grep -rnB1 '@Data' --include='*.java' . | grep -B1 '@Entity'

# Eager fetch (default for @ManyToOne / @OneToOne is EAGER).
# Portable two-step: list all matches, filter out the LAZY ones.
grep -rnE '@(ManyToOne|OneToOne)' --include='*.java' . | grep -v 'LAZY'

# ddl-auto in prod profiles
grep -rnE 'spring\.jpa\.hibernate\.ddl-auto\s*[:=]\s*(create|create-drop|update)' --include='*.yml' --include='*.yaml' --include='*.properties' .
```

### Secrets in config

```bash
grep -rnE -i '(password|secret|api[_-]?key|token)\s*[:=]\s*[^$\s{][^\s]+' --include='*.yml' --include='*.yaml' --include='*.properties' .
```

Any match where the value is NOT `${SOMETHING}` (env var placeholder) is a leak.

### Mixed stacks

```bash
# Web and WebFlux in the same module
grep -rn 'spring-boot-starter-web\|spring-boot-starter-webflux' --include='pom.xml' --include='build.gradle*' .
```

If both are present, one is silently winning the autoconfiguration race.

### @ConfigurationProperties not registered

```bash
# Find @ConfigurationProperties classes
grep -rln '@ConfigurationProperties' --include='*.java' .
# Then verify the main @SpringBootApplication uses @EnableConfigurationProperties or @ConfigurationPropertiesScan
grep -rln '@EnableConfigurationProperties\|@ConfigurationPropertiesScan' --include='*.java' .
```

## Output Format

```
=== Critical ===
src/main/java/.../UserEntity.java:5 - javax.persistence import - replace with jakarta.persistence
src/main/java/.../SecurityConfig.java:10 - extends WebSecurityConfigurerAdapter - rewrite as SecurityFilterChain bean
src/main/resources/application.yml:12 - spring.jpa.hibernate.ddl-auto: update - change to validate, add Flyway

=== Warnings ===
src/main/java/.../OrderController.java:24 - returns Order entity - introduce OrderResponse record
src/test/java/.../OrderControllerTest.java:18 - @MockBean - replace with @MockitoBean
...

=== Suggestions ===
...
```
