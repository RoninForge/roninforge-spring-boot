---
name: spring-boot-migrate-to-3
description: "Migrate a Spring Boot 2 project to Boot 3: javax to jakarta, WebSecurityConfigurerAdapter to SecurityFilterChain, antMatchers to requestMatchers, RestTemplate to RestClient, deprecated @MockBean to @MockitoBean, Java 17/21 minimum."
---

# Migrate Spring Boot 2 -> 3

## When to Use

When inheriting a Spring Boot 2.7.x project and bringing it forward, or when an AI-generated codebase mixes Boot 2 and 3 patterns.

## Instructions

Apply in order. Build after each step.

### Step 1: Java 17 minimum (21 preferred)

In `pom.xml`:

```xml
<properties>
    <java.version>21</java.version>
    <maven.compiler.source>21</maven.compiler.source>
    <maven.compiler.target>21</maven.compiler.target>
</properties>
```

In `build.gradle.kts`:

```kotlin
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}
```

### Step 2: Bump Spring Boot

> Note: Steps 2 and 3 are a unit. After bumping the parent POM the build will fail on every `javax.*` import until Step 3 completes the rename. Do not try to build between them.

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.5.1</version>
</parent>
```

For Gradle, update the plugin version:

```kotlin
plugins {
    id("org.springframework.boot") version "3.5.1"
}
```

Use the latest Boot 3.x patch version your project can adopt. As of May 2026: 3.4.x or 3.5.x.

### Step 3: javax -> jakarta

This is mechanical. Every:

- `javax.persistence.*` -> `jakarta.persistence.*`
- `javax.servlet.*` -> `jakarta.servlet.*`
- `javax.validation.*` -> `jakarta.validation.*`
- `javax.annotation.PostConstruct` -> `jakarta.annotation.PostConstruct`
- `javax.annotation.PreDestroy` -> `jakarta.annotation.PreDestroy`

Bulk replace:

```bash
find . -name '*.java' -print0 | xargs -0 sed -i.bak 's/javax\.persistence/jakarta.persistence/g; s/javax\.servlet/jakarta.servlet/g; s/javax\.validation/jakarta.validation/g; s/javax\.annotation\.PostConstruct/jakarta.annotation.PostConstruct/g; s/javax\.annotation\.PreDestroy/jakarta.annotation.PreDestroy/g'
find . -name '*.java.bak' -delete
```

Verify by attempting to build. Anything still using `javax.*` will fail to compile.

### Step 4: WebSecurityConfigurerAdapter -> SecurityFilterChain

For each class extending `WebSecurityConfigurerAdapter`:

```java
// BEFORE
public class SecurityConfig extends WebSecurityConfigurerAdapter {
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.authorizeRequests()
            .antMatchers("/public/**").permitAll()
            .anyRequest().authenticated()
            .and().formLogin();
    }
}

// AFTER
@Configuration
@EnableWebSecurity
class SecurityConfig {
    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(a -> a
                .requestMatchers("/public/**").permitAll()
                .anyRequest().authenticated())
            .formLogin(Customizer.withDefaults())
            .build();
    }
}
```

Note the rename from `authorizeRequests` to `authorizeHttpRequests` and from `antMatchers` to `requestMatchers`.

### Step 5: RestTemplate -> RestClient (optional but recommended)

`RestTemplate` still works in Boot 3 but is in maintenance mode. Migrate new code paths:

```java
// BEFORE
RestTemplate rt = new RestTemplate();
User u = rt.getForObject("https://api.example.com/users/1", User.class);

// AFTER
RestClient http = RestClient.create();
User u = http.get().uri("https://api.example.com/users/1").retrieve().body(User.class);
```

For test stubbing, swap `MockRestServiceServer.createServer(restTemplate)` for `RestClient.Builder` injected and configured with the mock.

### Step 6: @MockBean -> @MockitoBean (Boot 3.4+)

The annotation rename also requires an import rewrite (the new annotation lives in a different package).

```bash
find . -name '*.java' -print0 | xargs -0 sed -i.bak \
    -e 's/@MockBean\b/@MockitoBean/g' \
    -e 's/@SpyBean\b/@MockitoSpyBean/g' \
    -e 's|org\.springframework\.boot\.test\.mock\.mockito\.MockBean\b|org.springframework.test.context.bean.override.mockito.MockitoBean|g' \
    -e 's|org\.springframework\.boot\.test\.mock\.mockito\.SpyBean\b|org.springframework.test.context.bean.override.mockito.MockitoSpyBean|g'
find . -name '*.java.bak' -delete
```

The new packages:

```java
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
```

### Step 7: @EnableGlobalMethodSecurity -> @EnableMethodSecurity

```java
// BEFORE
@EnableGlobalMethodSecurity(prePostEnabled = true)

// AFTER
@EnableMethodSecurity  // prePostEnabled defaults to true in the new annotation
```

### Step 8: Remove ddl-auto=update

```yaml
# BEFORE
spring.jpa.hibernate.ddl-auto: update

# AFTER
spring.jpa.hibernate.ddl-auto: validate
```

Add Flyway:

```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
```

Generate the initial migration from the current schema (`SHOW CREATE TABLE` per table, save as `V1__initial.sql`).

### Step 9: Enable virtual threads (Java 21 only)

```yaml
spring:
  threads:
    virtual:
      enabled: true
```

### Step 10: Verify

```bash
./mvnw clean verify
# or
./gradlew clean build
```

Run the full test suite. Investigate every test that broke - usually a `@Transactional` method that was relying on self-invocation, or a Jackson serialization issue from now-lazy entity associations.
