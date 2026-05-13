---
name: spring-boot-testcontainers
description: "Wire Testcontainers into a Spring Boot 3 project with @ServiceConnection. Set up Postgres / Redis / Kafka containers, slice tests, and integration tests with no @DynamicPropertySource boilerplate."
---

# Wire Testcontainers into Spring Boot 3

## When to Use

When adding integration tests to a Boot 3 project, or replacing `H2` / mocked repositories with a real database in tests.

## Instructions

### Step 1: Add dependencies

`pom.xml`:

```xml
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>junit-jupiter</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>postgresql</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>com.redis</groupId>
    <artifactId>testcontainers-redis</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-testcontainers</artifactId>
    <scope>test</scope>
</dependency>
```

The `spring-boot-testcontainers` starter is what enables `@ServiceConnection`. Add containers for the services you need (Postgres, Redis, Kafka, etc).

### Step 2: Repository slice test

```java
@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class OrderRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired OrderRepository repo;
    @Autowired CustomerRepository customers;

    @Test
    void persists() {
        var c = customers.save(new Customer("Alice"));
        repo.save(new Order("SKU-1", 1, c));
        assertThat(repo.findAllByCustomerId(c.getId())).hasSize(1);
    }
}
```

`replace = NONE` keeps Boot from substituting an embedded database for the configured datasource.

### Step 3: Full-context integration test

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class OrderEndpointIT {

    @Container @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    // @ServiceConnection needs a typed container: RedisContainer from
    // org.testcontainers:redis, not a raw GenericContainer.
    @Container @ServiceConnection
    static RedisContainer redis = new RedisContainer("redis:7-alpine");

    @LocalServerPort int port;

    @Test
    void placesOrder() {
        var http = RestClient.create();
        var resp = http.post().uri("http://localhost:" + port + "/api/orders")
            .body(new OrderRequest("SKU-1", 1))
            .retrieve()
            .toBodilessEntity();
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }
}
```

### Step 4: Shared container across the suite

If repository slice tests share a container, declare it once in a parent class or `@TestConfiguration`:

```java
@TestConfiguration(proxyBeanMethods = false)
class TestContainersConfig {
    @Bean @ServiceConnection
    PostgreSQLContainer<?> pg() {
        return new PostgreSQLContainer<>("postgres:16-alpine");
    }
}

@SpringBootTest
@Import(TestContainersConfig.class)
// No @Testcontainers needed - Boot manages the container lifecycle via the @Bean.
class OrderEndpointIT { ... }
```

The container starts once for the test suite (Boot manages lifecycle).

### Step 5: Local dev compose (optional)

`compose.yaml` at the project root:

```yaml
services:
  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: app
      POSTGRES_USER: app
      POSTGRES_PASSWORD: app
    ports:
      - "5432:5432"
  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
```

With the `spring-boot-docker-compose` starter, Boot will start the compose stack when you run the app locally and inject connection details automatically. Same `@ServiceConnection` mechanism, no extra config.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-docker-compose</artifactId>
    <scope>provided</scope>  <!-- dev-only, exclude from production jar -->
</dependency>
```

## Anti-patterns to avoid

- `@DynamicPropertySource` to wire container properties manually - obsolete. Use `@ServiceConnection`.
- Sharing one container across all test classes without `proxyBeanMethods = false` - leads to context-cache misses.
- Using `H2` in tests when production uses Postgres - SQL dialect mismatches hide bugs.
- Running containers in CI without pulling images first - cold start adds 30+ seconds per run.
- Reusing the same Postgres image tag (`postgres`) without pinning a version - flaky upgrades.
