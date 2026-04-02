# Spring Boot Internals & Auto-Configuration — Deep Dive

---

## Q1. What does `@SpringBootApplication` actually do under the hood?

**Answer:**  
`@SpringBootApplication` is a composed (meta) annotation that combines three annotations:

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootConfiguration   // → @Configuration (marks class as a bean definition source)
@EnableAutoConfiguration    // → triggers auto-configuration mechanism
@ComponentScan              // → scans the package of the annotated class + sub-packages
public @interface SpringBootApplication { }
```

| Annotation | Purpose |
|---|---|
| `@SpringBootConfiguration` | Wraps `@Configuration`; marks this as the primary config class |
| `@EnableAutoConfiguration` | Imports `AutoConfigurationImportSelector`, which loads auto-configuration classes |
| `@ComponentScan` | Scans current package and sub-packages for `@Component`, `@Service`, `@Repository`, `@Controller` |

> **Follow-up trap:** "Can you put your main class in the root package `com`?"  
> Technically yes, but `@ComponentScan` would scan the entire classpath — extremely slow and likely to pick up third-party beans. Always use a specific package like `com.example.myapp`.

---

## Q2. What happens if you place `@SpringBootApplication` in a sub-package and your beans are in a sibling package?

**Answer:**  
`@ComponentScan` scans the package of the annotated class **and below**. Sibling packages are **not scanned**. Beans in sibling packages won't be detected.

```
com.example
├── config/          ← @SpringBootApplication here
│   └── MyApp.java
├── service/         ← NOT scanned (sibling, not child)
│   └── UserService.java
```

Fix: move the main class to `com.example`, or explicitly add:
```java
@SpringBootApplication(scanBasePackages = "com.example")
```

---

## Q3. How does Spring Boot's auto-configuration mechanism work internally?

**Answer:**  
The full chain:

1. `@EnableAutoConfiguration` imports `AutoConfigurationImportSelector`.
2. The selector calls `SpringFactoriesLoader.loadFactoryNames()` (Spring Boot 2.x) or reads `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` (Spring Boot 3.x).
3. Each listed class is a `@Configuration` class guarded by `@Conditional*` annotations.
4. Spring evaluates the conditions — only classes whose conditions are **all met** get applied.
5. Beans defined in those configuration classes are registered in the application context.

```
# META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration
org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration
org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration
```

> **Spring Boot 2 → 3 migration trap:** In Boot 2, auto-configs were listed in `META-INF/spring.factories` under the key `EnableAutoConfiguration`. Boot 3 moved to the `.imports` file. Both may coexist during migration, but `spring.factories` for auto-config is deprecated in 3.x.

---

## Q4. What are the key `@Conditional` annotations used by auto-configuration?

**Answer:**

| Annotation | Condition |
|---|---|
| `@ConditionalOnClass` | Class is on the classpath |
| `@ConditionalOnMissingClass` | Class is NOT on the classpath |
| `@ConditionalOnBean` | A bean of that type already exists |
| `@ConditionalOnMissingBean` | No bean of that type exists yet |
| `@ConditionalOnProperty` | A specific property has a specific value |
| `@ConditionalOnResource` | A specific resource (file) exists on classpath |
| `@ConditionalOnWebApplication` | App is a web application |
| `@ConditionalOnNotWebApplication` | App is NOT a web application |
| `@ConditionalOnExpression` | A SpEL expression evaluates to true |
| `@ConditionalOnJava` | Running on a specific Java version range |
| `@ConditionalOnSingleCandidate` | Only one candidate bean of the type exists |

Example from `DataSourceAutoConfiguration`:
```java
@AutoConfiguration(before = SqlInitializationAutoConfiguration.class)
@ConditionalOnClass({ DataSource.class, EmbeddedDatabaseType.class })
@ConditionalOnMissingBean(type = "io.r2dbc.spi.ConnectionFactory")
@EnableConfigurationProperties(DataSourceProperties.class)
public class DataSourceAutoConfiguration { }
```

---

## Q5. Scenario: Auto-configuration creates an unwanted `DataSource` bean — how do you stop it?

**Answer:**  
Three approaches:

**1. Exclude in annotation:**
```java
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
```

**2. Exclude in properties:**
```properties
spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration
```

**3. Remove the dependency** that brings `DataSource.class` onto the classpath (e.g., remove `spring-boot-starter-data-jpa`).

> **Follow-up trap:** "What if you exclude `DataSourceAutoConfiguration` but keep `spring-boot-starter-data-jpa`?"  
> JPA auto-configuration (`HibernateJpaAutoConfiguration`) depends on a `DataSource` bean. It will fail at startup with `NoSuchBeanDefinitionException` for `DataSource`. You'd need to either provide your own `DataSource` bean or also exclude `HibernateJpaAutoConfiguration`.

---

## Q6. What is the purpose of Spring Boot starters?

**Answer:**  
Starters are **dependency descriptors** — they are POMs (no code) that pull in a curated, compatible set of transitive dependencies.

```xml
<!-- This single starter brings in: spring-web, spring-webmvc, jackson, 
     embedded Tomcat, spring-boot-autoconfigure, logging, etc. -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
```

| Starter | What it brings |
|---|---|
| `spring-boot-starter-web` | Embedded Tomcat, Spring MVC, Jackson |
| `spring-boot-starter-data-jpa` | Hibernate, Spring Data JPA, HikariCP |
| `spring-boot-starter-security` | Spring Security, auto-config for filters |
| `spring-boot-starter-test` | JUnit 5, Mockito, AssertJ, Spring Test |
| `spring-boot-starter-actuator` | Health, metrics, info endpoints |
| `spring-boot-starter-validation` | Hibernate Validator (Bean Validation) |

The naming convention for **custom** starters:  
- Official: `spring-boot-starter-{name}`  
- Custom/third-party: `{name}-spring-boot-starter`

---

## Q7. Walk through what happens when `SpringApplication.run()` is called.

**Answer:**  
Startup sequence in order:

```java
public static void main(String[] args) {
    SpringApplication.run(MyApp.class, args);
}
```

| Step | What happens |
|---|---|
| 1 | `SpringApplication` instance created; web application type inferred (`SERVLET`, `REACTIVE`, `NONE`) |
| 2 | `SpringApplicationRunListeners` loaded and `starting()` event fired |
| 3 | `ApplicationArguments` parsed from `args` |
| 4 | `Environment` prepared (system props → env vars → application.properties → profiles) |
| 5 | Banner printed |
| 6 | `ApplicationContext` created (type depends on web type: `AnnotationConfigServletWebServerApplicationContext` for servlet) |
| 7 | Context **prepared**: bean definitions loaded, `ApplicationContextInitializers` called |
| 8 | Context **refreshed**: bean factory processes all bean definitions, auto-configs evaluated, beans created |
| 9 | Embedded server started (Tomcat/Jetty/Undertow) |
| 10 | `CommandLineRunner` and `ApplicationRunner` beans called |
| 11 | `ApplicationReadyEvent` published |

```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.3.0)

2025-01-15 INFO  Starting MyApp using Java 21
2025-01-15 INFO  Tomcat started on port 8080
2025-01-15 INFO  Started MyApp in 2.345 seconds
```

---

## Q8. What is the difference between `CommandLineRunner` and `ApplicationRunner`?

**Answer:**

| Feature | `CommandLineRunner` | `ApplicationRunner` |
|---|---|---|
| Parameter type | `String... args` (raw) | `ApplicationArguments` (parsed) |
| Access to option args | Manual parsing | `args.getOptionValues("name")` |
| Ordering | `@Order` supported | `@Order` supported |

```java
@Component
@Order(1)
public class DataLoader implements CommandLineRunner {
    @Override
    public void run(String... args) {
        // raw args: ["--server.port=9090", "debug"]
    }
}

@Component
@Order(2)
public class CacheWarmer implements ApplicationRunner {
    @Override
    public void run(ApplicationArguments args) {
        boolean debug = args.getNonOptionArgs().contains("debug");
        List<String> ports = args.getOptionValues("server.port"); // ["9090"]
    }
}
```

---

## Q9. How does Spring Boot decide which embedded server to use?

**Answer:**  
Spring Boot checks which server dependency is on the classpath:

| Dependency on classpath | Server used |
|---|---|
| `spring-boot-starter-web` (default) | **Tomcat** |
| Exclude Tomcat + add `spring-boot-starter-jetty` | **Jetty** |
| Exclude Tomcat + add `spring-boot-starter-undertow` | **Undertow** |
| `spring-boot-starter-webflux` (alone) | **Netty** |

To switch to Jetty:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
    <exclusions>
        <exclusion>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-tomcat</artifactId>
        </exclusion>
    </exclusions>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jetty</artifactId>
</dependency>
```

Auto-configuration class `ServletWebServerFactoryAutoConfiguration` uses `@ConditionalOnClass` to pick the right factory.

---

## Q10. What is the property source precedence order in Spring Boot (externalized configuration)?

**Answer:**  
Spring Boot supports **17 property sources** in descending priority (higher wins):

| Priority | Source |
|---|---|
| 1 | `SpringApplication.setDefaultProperties()` **(lowest)** |
| 2 | `@PropertySource` on `@Configuration` classes |
| 3 | Config data files (`application.properties` / `application.yml`) |
| 4 | Profile-specific config files (`application-{profile}.properties`) |
| 5 | Config files from `config/` subdirectory |
| 6 | Config files from current directory |
| 7 | Config files from classpath `/config` package |
| 8 | Config files from classpath root |
| 9 | `RandomValuePropertySource` (for `random.*`) |
| 10 | OS environment variables |
| 11 | Java system properties (`-Dkey=value`) |
| 12 | JNDI attributes |
| 13 | `ServletConfig` init parameters |
| 14 | `ServletContext` init parameters |
| 15 | `SPRING_APPLICATION_JSON` (inline JSON in env var) |
| 16 | Command-line arguments (`--key=value`) |
| 17 | `@TestPropertySource` / `@DynamicPropertySource` **(highest, test only)** |

> **Key rule:** Command-line args override properties files. Profile-specific properties override default ones. External config (outside JAR) overrides packaged config.

---

## Q11. `application.properties` vs `application.yml` — what are the differences?

**Answer:**

| Feature | `.properties` | `.yml` |
|---|---|---|
| Format | Key-value pairs | YAML (hierarchical) |
| Hierarchy | Flat, dot-separated keys | Nested indentation |
| Multi-profile in one file | Not supported | Supported with `---` separator |
| Lists | `list[0]=a`, `list[1]=b` | `- a`, `- b` |
| Type safety | All strings | Strings, numbers, booleans natively |
| Comments | `#` or `!` | `#` only |

```properties
# application.properties
server.port=8080
spring.datasource.url=jdbc:mysql://localhost/db
spring.datasource.username=root
```

```yaml
# application.yml
server:
  port: 8080
spring:
  datasource:
    url: jdbc:mysql://localhost/db
    username: root
---
spring:
  config:
    activate:
      on-profile: dev
server:
  port: 9090
```

> **Trap:** If both `application.properties` and `application.yml` exist in the same location, **`.properties` takes precedence** over `.yml`.

---

## Q12. How does `@ConfigurationProperties` work and why use `@Validated`?

**Answer:**  
`@ConfigurationProperties` binds a group of related properties to a POJO in a type-safe way.

```java
@Configuration
@ConfigurationProperties(prefix = "app.mail")
@Validated
public class MailProperties {

    @NotBlank
    private String host;

    @Min(1) @Max(65535)
    private int port = 587;

    @NotNull
    private String username;

    private Duration timeout = Duration.ofSeconds(30);

    private Map<String, String> headers = new HashMap<>();

    // getters and setters
}
```

```yaml
app:
  mail:
    host: smtp.example.com
    port: 465
    username: noreply@example.com
    timeout: 10s
    headers:
      X-Priority: "1"
      X-Mailer: "SpringBootApp"
```

Using `@Validated` triggers **JSR-380 Bean Validation** at startup. If `host` is blank, the app **fails to start** with a clear error message — fail-fast behavior.

You must add `spring-boot-starter-validation` for this to work:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

> **Follow-up trap:** "Can you use constructor binding?"  
> Yes. Use `@ConstructorBinding` (Boot 2.x explicitly, Boot 3.x if multiple constructors) for immutable config:
```java
@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(
    @NotBlank String host,
    @Min(1) @Max(65535) int port,
    @NotNull String username
) {}
```

---

## Q13. What is the fat JAR structure in Spring Boot?

**Answer:**  
Spring Boot packages applications as "fat" (uber) JARs using a custom layout:

```
my-app.jar
├── META-INF/
│   └── MANIFEST.MF          ← Main-Class: JarLauncher
├── BOOT-INF/
│   ├── classes/              ← Your compiled classes
│   │   └── com/example/...
│   ├── lib/                  ← All dependency JARs (nested)
│   │   ├── spring-web-6.1.0.jar
│   │   ├── tomcat-embed-core-10.1.jar
│   │   └── ...
│   └── classpath.idx         ← Classpath ordering file
└── org/springframework/boot/loader/
    └── JarLauncher.class     ← Custom classloader that reads nested JARs
```

**MANIFEST.MF:**
```
Main-Class: org.springframework.boot.loader.JarLauncher
Start-Class: com.example.MyApp
Spring-Boot-Lib: BOOT-INF/lib/
Spring-Boot-Classes: BOOT-INF/classes/
```

> **Key insight:** `JarLauncher` uses a custom `LaunchedURLClassLoader` to load nested JARs directly (no unpacking). Standard Java can't read JARs-within-JARs — that's why Spring Boot needs its own launcher.

---

## Q14. How do you run a Spring Boot fat JAR?

**Answer:**

```bash
# Standard run
java -jar my-app.jar

# With arguments
java -jar my-app.jar --server.port=9090 --spring.profiles.active=prod

# With JVM options
java -Xmx512m -Xms256m -jar my-app.jar

# As a system service (make executable)
chmod +x my-app.jar
./my-app.jar     # Uses embedded launch script
```

To make the JAR directly executable (Linux/macOS):
```xml
<plugin>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-maven-plugin</artifactId>
    <configuration>
        <executable>true</executable>
    </configuration>
</plugin>
```

---

## Q15. What is Spring Boot Actuator and what endpoints does it expose?

**Answer:**  
Actuator provides **production-ready features** for monitoring and managing your application.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

| Endpoint | Purpose | Exposed by default (HTTP) |
|---|---|---|
| `/actuator/health` | Application health status | Yes |
| `/actuator/info` | Application info (from properties/git) | Yes |
| `/actuator/metrics` | Micrometer metrics | No |
| `/actuator/env` | Environment properties | No |
| `/actuator/beans` | All beans in context | No |
| `/actuator/mappings` | All `@RequestMapping` paths | No |
| `/actuator/configprops` | `@ConfigurationProperties` bindings | No |
| `/actuator/loggers` | View/change log levels at runtime | No |
| `/actuator/threaddump` | Thread dump | No |
| `/actuator/heapdump` | Heap dump (binary) | No |
| `/actuator/shutdown` | Graceful shutdown (disabled by default) | No |
| `/actuator/caches` | Cache manager info | No |
| `/actuator/scheduledtasks` | Scheduled tasks | No |

Expose additional endpoints:
```properties
management.endpoints.web.exposure.include=health,info,metrics,env,beans
# Or expose all:
management.endpoints.web.exposure.include=*
```

---

## Q16. How do you secure Actuator endpoints?

**Answer:**

```java
@Configuration
public class ActuatorSecurityConfig {

    @Bean
    public SecurityFilterChain actuatorSecurity(HttpSecurity http) throws Exception {
        http
            .securityMatcher(EndpointRequest.toAnyEndpoint())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(EndpointRequest.to("health", "info")).permitAll()
                .anyRequest().hasRole("ADMIN")
            )
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }
}
```

Best practices:
- **Never** expose `/actuator/env`, `/actuator/heapdump`, or `/actuator/shutdown` publicly — they leak secrets or can shut down the app.
- Run actuator on a separate port:
```properties
management.server.port=8081
management.server.address=127.0.0.1
```
- Use `management.endpoints.web.exposure.include` conservatively.

---

## Q17. How do you create a custom health indicator?

**Answer:**

```java
@Component
public class DatabaseHealthIndicator implements HealthIndicator {

    private final DataSource dataSource;

    public DatabaseHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Health health() {
        try (Connection conn = dataSource.getConnection()) {
            if (conn.isValid(2)) {
                return Health.up()
                    .withDetail("database", "PostgreSQL")
                    .withDetail("maxPoolSize", 10)
                    .build();
            }
        } catch (SQLException e) {
            return Health.down()
                .withDetail("error", e.getMessage())
                .build();
        }
        return Health.down().build();
    }
}
```

Response at `/actuator/health`:
```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP", "details": { "database": "PostgreSQL" } },
    "diskSpace": { "status": "UP" },
    "customDatabase": { "status": "UP", "details": { "maxPoolSize": 10 } }
  }
}
```

Show details: `management.endpoint.health.show-details=always`

---

## Q18. How do you create a custom Actuator endpoint?

**Answer:**

```java
@Component
@Endpoint(id = "features")
public class FeaturesEndpoint {

    private final Map<String, Boolean> featureFlags = new ConcurrentHashMap<>();

    @ReadOperation
    public Map<String, Boolean> features() {
        return featureFlags;
    }

    @ReadOperation
    public Boolean feature(@Selector String name) {
        return featureFlags.getOrDefault(name, false);
    }

    @WriteOperation
    public void configureFeature(@Selector String name, boolean enabled) {
        featureFlags.put(name, enabled);
    }

    @DeleteOperation
    public void deleteFeature(@Selector String name) {
        featureFlags.remove(name);
    }
}
```

```
GET  /actuator/features          → all feature flags
GET  /actuator/features/darkMode → specific flag
POST /actuator/features/darkMode → set flag (body: {"enabled": true})
```

---

## Q19. What is Spring Boot DevTools and what features does it provide?

**Answer:**

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <scope>runtime</scope>
    <optional>true</optional>
</dependency>
```

| Feature | Description |
|---|---|
| **Automatic restart** | Restarts app when classpath files change (uses two classloaders) |
| **LiveReload** | Triggers browser refresh on resource/template changes |
| **Property defaults** | Sets dev-friendly defaults (e.g., `spring.thymeleaf.cache=false`) |
| **Remote debugging** | Optional remote update/restart support |
| **H2 Console** | Auto-enables H2 web console in dev |

> **Key detail:** DevTools uses **two classloaders**: a "base" classloader for third-party JARs (doesn't restart) and a "restart" classloader for your code (recreated on change). This makes restart much faster than a cold start.

> **Trap:** DevTools is **automatically disabled** when running a packaged application (`java -jar`). It only works during development.

---

## Q20. What are test slices in Spring Boot and why do they matter?

**Answer:**  
Test slices load only a **subset** of the application context, making tests faster and more focused.

| Annotation | What it loads | Use case |
|---|---|---|
| `@SpringBootTest` | Full application context | Integration tests |
| `@WebMvcTest` | Web layer only (controllers, filters) | REST controller tests |
| `@DataJpaTest` | JPA layer (entities, repositories, embedded DB) | Repository tests |
| `@DataMongoTest` | MongoDB layer | MongoDB repository tests |
| `@WebFluxTest` | WebFlux controllers | Reactive endpoint tests |
| `@JsonTest` | JSON serialization/deserialization | Jackson mapping tests |
| `@RestClientTest` | REST client (`RestTemplate`/`WebClient`) | External API call tests |

```java
// Full context — SLOW for unit testing
@SpringBootTest
class OrderIntegrationTest { }

// Only web layer — FAST
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean     // Mocks the service bean
    private OrderService orderService;

    @Test
    void shouldReturnOrder() throws Exception {
        when(orderService.findById(1L)).thenReturn(new Order(1L, "Widget"));

        mockMvc.perform(get("/api/orders/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Widget"));
    }
}
```

---

## Q21. Scenario: Test is slow because `@SpringBootTest` loads everything. How do you fix it?

**Answer:**  
Several strategies, from best to acceptable:

**1. Use test slices** (best option):
```java
@WebMvcTest(UserController.class)    // Only loads web layer
@DataJpaTest                          // Only loads JPA layer
```

**2. Limit the context with specific classes:**
```java
@SpringBootTest(classes = {UserService.class, UserRepository.class})
```

**3. Use `@MockBean` to prevent heavy beans from loading:**
```java
@SpringBootTest
class LightweightTest {
    @MockBean
    private ExternalPaymentGateway gateway;  // Don't connect to real gateway
}
```

**4. Use lazy initialization in tests:**
```properties
# test/resources/application-test.properties
spring.main.lazy-initialization=true
```

**5. Share context with `@DirtiesContext` usage discipline:**  
Spring caches the application context between tests. Using `@DirtiesContext` forces re-creation. Avoid it unless absolutely necessary.

**6. Use `@ActiveProfiles("test")` with minimal test config:**
```java
@SpringBootTest
@ActiveProfiles("test")    // Loads application-test.yml with lighter config
class FastTest { }
```

---

## Q22. What is the difference between `@MockBean` and `@Mock`?

**Answer:**

| Feature | `@MockBean` (Spring Boot) | `@Mock` (Mockito) |
|---|---|---|
| Scope | Spring application context | Unit test only |
| Replaces real bean | Yes, replaces/adds bean in context | No, pure Mockito mock |
| Context reload | May trigger context reload | No |
| Use with | `@SpringBootTest`, `@WebMvcTest` | `@ExtendWith(MockitoExtension.class)` |
| Performance | Slower (context manipulation) | Faster (no Spring involved) |

```java
// With @Mock — pure unit test, no Spring context
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldFindUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User(1L)));
        assertNotNull(userService.getUser(1L));
    }
}

// With @MockBean — replaces bean in Spring context
@WebMvcTest(UserController.class)
class UserControllerTest {
    @MockBean
    private UserService userService;  // Replaces real UserService in context
}
```

> **Rule of thumb:** Prefer `@Mock` for service/logic tests. Use `@MockBean` only when you need the Spring context (e.g., testing controllers with `MockMvc`).

---

## Q23. How does `@DataJpaTest` work internally?

**Answer:**

`@DataJpaTest`:
1. Scans for `@Entity` classes.
2. Configures Spring Data JPA repositories.
3. Configures an **embedded in-memory database** (H2/HSQL/Derby) replacing your real `DataSource`.
4. Configures `TestEntityManager` (a wrapper around `EntityManager`).
5. Each test is **`@Transactional`** and rolls back after execution.
6. Does **NOT** load `@Component`, `@Service`, `@Controller` beans.

```java
@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldFindByEmail() {
        User user = new User("john@example.com", "John");
        entityManager.persistAndFlush(user);

        Optional<User> found = userRepository.findByEmail("john@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("John");
    }
}
```

To use your **real database** instead of embedded:
```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryRealDbTest { }
```

---

## Q24. Scenario: Application fails with "multiple beans of type X found." How do you resolve it?

**Answer:**  
This error means Spring found multiple candidates for injection and can't decide which one.

```
NoUniqueBeanDefinitionException: No qualifying bean of type 
'com.example.NotificationService': expected single matching bean 
but found 2: emailNotificationService, smsNotificationService
```

**Solutions:**

**1. `@Primary`** — mark the default:
```java
@Service
@Primary
public class EmailNotificationService implements NotificationService { }
```

**2. `@Qualifier`** — specify at injection point:
```java
@Service
public class OrderService {
    public OrderService(@Qualifier("smsNotificationService") NotificationService ns) { }
}
```

**3. `@ConditionalOnProperty`** — profile/property based:
```java
@Service
@ConditionalOnProperty(name = "notification.type", havingValue = "email")
public class EmailNotificationService implements NotificationService { }

@Service
@ConditionalOnProperty(name = "notification.type", havingValue = "sms")
public class SmsNotificationService implements NotificationService { }
```

**4. Collection injection** — inject all:
```java
@Service
public class NotificationRouter {
    private final List<NotificationService> services; // Gets all implementations
}
```

---

## Q25. How does graceful shutdown work in Spring Boot?

**Answer:**

Enable graceful shutdown:
```properties
server.shutdown=graceful
spring.lifecycle.timeout-per-shutdown-phase=30s
```

Behavior:
1. Server stops accepting **new** requests.
2. Existing in-flight requests are allowed to complete (up to `timeout-per-shutdown-phase`).
3. After timeout, remaining requests are forcefully terminated.
4. Application context closes, beans destroyed.

```java
// Custom shutdown behavior
@Component
public class GracefulShutdownHandler implements DisposableBean {

    @Override
    public void destroy() {
        // Flush buffers, close connections, deregister from service registry
        log.info("Cleaning up resources before shutdown...");
    }
}

// Or using @PreDestroy
@Service
public class CacheService {

    @PreDestroy
    public void flushCache() {
        // Persist cache to disk
    }
}
```

> **K8s integration:** In Kubernetes, set `terminationGracePeriodSeconds` > `timeout-per-shutdown-phase` to avoid the pod being killed before Spring finishes draining.

---

## Q26. How do you create a custom Spring Boot auto-configuration?

**Answer:**

Step 1: Create configuration class:
```java
@AutoConfiguration
@ConditionalOnClass(NotificationClient.class)
@EnableConfigurationProperties(NotificationProperties.class)
public class NotificationAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public NotificationClient notificationClient(NotificationProperties props) {
        return new NotificationClient(props.getApiKey(), props.getEndpoint());
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "notification", name = "async", havingValue = "true")
    public AsyncNotificationDecorator asyncDecorator(NotificationClient client) {
        return new AsyncNotificationDecorator(client);
    }
}
```

Step 2: Register it:
```
# src/main/resources/META-INF/spring/
# org.springframework.boot.autoconfigure.AutoConfiguration.imports
com.example.notification.NotificationAutoConfiguration
```

Step 3: Properties class:
```java
@ConfigurationProperties(prefix = "notification")
public class NotificationProperties {
    private String apiKey;
    private String endpoint = "https://api.notify.example.com";
    private boolean async = false;
    // getters/setters
}
```

---

## Q27. How do you create a custom Spring Boot starter?

**Answer:**

A custom starter consists of **two modules**:

```
my-notification-spring-boot/
├── my-notification-spring-boot-autoconfigure/
│   ├── src/main/java/.../NotificationAutoConfiguration.java
│   ├── src/main/java/.../NotificationProperties.java
│   ├── src/main/resources/META-INF/spring/
│   │   └── org.springframework.boot.autoconfigure.AutoConfiguration.imports
│   └── pom.xml    ← depends on spring-boot-autoconfigure
│
└── my-notification-spring-boot-starter/
    └── pom.xml    ← depends on autoconfigure module + required deps (NO code)
```

**Starter POM** (no code, just dependencies):
```xml
<project>
    <artifactId>my-notification-spring-boot-starter</artifactId>
    <dependencies>
        <dependency>
            <groupId>com.example</groupId>
            <artifactId>my-notification-spring-boot-autoconfigure</artifactId>
        </dependency>
        <dependency>
            <groupId>com.example</groupId>
            <artifactId>notification-client-sdk</artifactId>
        </dependency>
    </dependencies>
</project>
```

Users just add:
```xml
<dependency>
    <groupId>com.example</groupId>
    <artifactId>my-notification-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

---

## Q28. How do you customize the Spring Boot banner?

**Answer:**

Place a `banner.txt` in `src/main/resources/`:
```
╔═══════════════════════════════════════╗
║       MY APPLICATION v${application.version}        ║
║       Spring Boot ${spring-boot.version}            ║
║       Java ${java.version}                          ║
╚═══════════════════════════════════════╝
```

Available variables: `${application.version}`, `${spring-boot.version}`, `${java.version}`, `${application.title}`, ANSI color codes.

Programmatic banner:
```java
SpringApplication app = new SpringApplication(MyApp.class);
app.setBanner((env, sourceClass, out) -> out.println("=== Custom Banner ==="));
app.run(args);
```

Disable banner:
```properties
spring.main.banner-mode=off
```

Or:
```java
app.setBannerMode(Banner.Mode.OFF);
```

You can also use a `banner.gif`, `banner.jpg`, or `banner.png` — Spring Boot converts it to ASCII art.

---

## Q29. What are Failure Analyzers in Spring Boot?

**Answer:**  
Failure Analyzers convert exceptions during startup into **human-readable error messages** with actionable guidance.

Example output when port 8080 is already in use:
```
***************************
APPLICATION FAILED TO START
***************************

Description:
Web server failed to start. Port 8080 was already in use.

Action:
Identify and stop the process that's listening on port 8080 or
configure this application to listen on another port.
```

Custom Failure Analyzer:
```java
public class ApiKeyMissingFailureAnalyzer 
        extends AbstractFailureAnalyzer<ApiKeyMissingException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, ApiKeyMissingException cause) {
        return new FailureAnalysis(
            "The API key for the Notification service is missing.",
            "Set 'notification.api-key' in application.properties or as an environment variable.",
            cause
        );
    }
}
```

Register in `META-INF/spring.factories`:
```
org.springframework.boot.diagnostics.FailureAnalyzer=\
  com.example.ApiKeyMissingFailureAnalyzer
```

---

## Q30. What is the auto-configuration report and how do you use it?

**Answer:**  
The auto-configuration report tells you which auto-configs were applied and which were skipped, and why.

Enable it:
```bash
java -jar app.jar --debug
# or
java -Ddebug -jar app.jar
# or in properties:
debug=true
```

Output includes:
```
============================
CONDITIONS EVALUATION REPORT
============================

Positive matches:
-----------------
DataSourceAutoConfiguration matched:
  - @ConditionalOnClass found required classes 'javax.sql.DataSource', 
    'org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType'

Negative matches:
-----------------
ActiveMQAutoConfiguration:
  Did not match:
    - @ConditionalOnClass did not find required class 
      'javax.jms.ConnectionFactory'
```

This is **essential** for debugging auto-configuration issues. Always check this first when a bean is unexpectedly present or missing.

---

## Q31. How does profile-specific configuration work?

**Answer:**

```yaml
# application.yml — default (always loaded)
spring:
  datasource:
    url: jdbc:h2:mem:testdb

---
# application-dev.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost/devdb
  jpa:
    show-sql: true

---
# application-prod.yml
spring:
  datasource:
    url: jdbc:postgresql://prod-db.internal/proddb
    hikari:
      maximum-pool-size: 20
  jpa:
    show-sql: false
```

Activate profiles:
```bash
# Command line
java -jar app.jar --spring.profiles.active=prod

# Environment variable
export SPRING_PROFILES_ACTIVE=prod

# In application.properties
spring.profiles.active=dev

# Programmatically
SpringApplication app = new SpringApplication(MyApp.class);
app.setAdditionalProfiles("dev");
app.run(args);
```

Multiple profiles: `spring.profiles.active=dev,metrics`  
Profile-specific properties **override** default properties but **not** command-line args.

---

## Q32. How does property binding with relaxed binding work?

**Answer:**  
Spring Boot supports **relaxed binding** — properties can be written in different formats:

| Format | Example | Works for |
|---|---|---|
| Kebab case | `my-app.api-key` | `.properties`, `.yml` (recommended) |
| Camel case | `myApp.apiKey` | `.properties`, `.yml` |
| Underscore | `my_app.api_key` | `.properties`, `.yml` |
| Upper case | `MY_APP_API_KEY` | Environment variables |

All of the above bind to:
```java
@ConfigurationProperties(prefix = "my-app")
public class AppProperties {
    private String apiKey;
}
```

> **Important:** The prefix in `@ConfigurationProperties` must be in **kebab case** (`my-app`, not `myApp`).  
> Environment variables use **upper case with underscores** replacing dots and hyphens.

---

## Q33. Explain `@SpringBootTest` and its `webEnvironment` options.

**Answer:**

| Option | What it does |
|---|---|
| `MOCK` (default) | Loads full context with mock servlet environment; use with `MockMvc` |
| `RANDOM_PORT` | Starts real server on random port; use with `TestRestTemplate` / `WebTestClient` |
| `DEFINED_PORT` | Starts real server on `server.port` (risky for CI parallel tests) |
| `NONE` | No web environment at all |

```java
// Mock environment — no real server
@SpringBootTest(webEnvironment = WebEnvironment.MOCK)
@AutoConfigureMockMvc
class MockTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void test() throws Exception {
        mockMvc.perform(get("/api/users"))
            .andExpect(status().isOk());
    }
}

// Real server on random port
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class IntegrationTest {
    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort
    private int port;

    @Test
    void test() {
        String body = restTemplate.getForObject("/api/users", String.class);
        assertNotNull(body);
    }
}
```

---

## Q34. What is `@TestConfiguration` and when do you use it?

**Answer:**  
`@TestConfiguration` defines additional beans **only for tests**, without being picked up by component scanning of the main application.

```java
@TestConfiguration
public class TestSecurityConfig {

    @Bean
    public SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a.anyRequest().permitAll());
        return http.build();
    }
}

@SpringBootTest
@Import(TestSecurityConfig.class)    // Must explicitly import
class SecureEndpointTest { }
```

Key differences from `@Configuration`:
- Not picked up by `@ComponentScan` when declared as a **static inner class** of a test.
- Must be explicitly `@Import`-ed when declared as a **top-level class**.

---

## Q35. How does Spring Boot handle logging?

**Answer:**  
Spring Boot uses **SLF4J** as the logging facade and **Logback** as the default implementation.

```properties
# Set root log level
logging.level.root=WARN

# Set package-specific levels
logging.level.com.example=DEBUG
logging.level.org.springframework.web=INFO
logging.level.org.hibernate.SQL=DEBUG

# Log to file
logging.file.name=app.log
logging.file.path=/var/log/myapp

# Log pattern
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n
```

Switch to Log4j2:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
    <exclusions>
        <exclusion>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-logging</artifactId>
        </exclusion>
    </exclusions>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-log4j2</artifactId>
</dependency>
```

> **Runtime log level change** via Actuator:
```bash
curl -X POST http://localhost:8080/actuator/loggers/com.example \
     -H "Content-Type: application/json" \
     -d '{"configuredLevel": "DEBUG"}'
```

---

## Q36. What is the difference between `spring.config.import` and `@PropertySource`?

**Answer:**

| Feature | `spring.config.import` (Boot 2.4+) | `@PropertySource` |
|---|---|---|
| Timing | Processed during **Environment** preparation | Processed during **context** refresh |
| Profile support | Full profile support | No profile variants |
| Config server | Supports `configserver:`, `vault:` | Does not |
| Failure handling | `optional:` prefix for graceful skip | Throws exception if file missing |
| Format | `.properties` and `.yml` | `.properties` only (`.yml` not supported) |

```properties
# application.properties
spring.config.import=optional:file:./config/external.properties,vault://secret/myapp
```

```java
@Configuration
@PropertySource("classpath:extra.properties")  // Only .properties files
public class ExtraConfig { }
```

> **Trap:** `@PropertySource` does NOT support YAML files. This is a common mistake. Use `spring.config.import` for YAML.

---

## Q37. How does Spring Boot's embedded server configuration work?

**Answer:**

Common configurations:
```properties
# Port
server.port=8080
server.port=0           # Random available port

# Context path
server.servlet.context-path=/api

# SSL
server.ssl.key-store=classpath:keystore.p12
server.ssl.key-store-password=changeit
server.ssl.key-store-type=PKCS12

# Compression
server.compression.enabled=true
server.compression.mime-types=text/html,application/json
server.compression.min-response-size=2048

# Connection
server.tomcat.max-connections=10000
server.tomcat.accept-count=200
server.tomcat.threads.max=200
server.tomcat.threads.min-spare=20
server.tomcat.connection-timeout=10s

# Access log
server.tomcat.accesslog.enabled=true
server.tomcat.accesslog.pattern=%h %l %u %t "%r" %s %b %D
```

Programmatic customization:
```java
@Bean
public WebServerFactoryCustomizer<TomcatServletWebServerFactory> tomcatCustomizer() {
    return factory -> {
        factory.setPort(9090);
        factory.addConnectorCustomizers(connector -> {
            connector.setMaxPostSize(10 * 1024 * 1024); // 10MB
        });
    };
}
```

---

## Q38. How does Spring Boot resolve bean ordering / dependency during startup?

**Answer:**

Spring Boot uses several mechanisms for bean ordering:

| Mechanism | Purpose |
|---|---|
| `@DependsOn("beanName")` | Ensures specified bean is created first |
| `@Order(1)` / `@Priority(1)` | Orders beans in collections (lower = first) |
| `@AutoConfigureOrder` | Orders auto-configuration classes |
| `@AutoConfigureBefore` | Ensures this auto-config runs before another |
| `@AutoConfigureAfter` | Ensures this auto-config runs after another |
| Constructor injection | Implicit dependency — Spring resolves constructor params first |

```java
@AutoConfiguration
@AutoConfigureAfter(DataSourceAutoConfiguration.class)
@ConditionalOnBean(DataSource.class)
public class MyAutoConfiguration {
    // Guaranteed to run after DataSource is configured
}
```

> **Trap:** `@Order` does NOT affect bean creation order in general. It only affects:
> - `List<T>` injection ordering
> - `@EventListener` method ordering
> - Filter/Interceptor ordering

---

## Q39. How do you use `@Conditional` to create a custom condition?

**Answer:**

```java
public class OnLinuxCondition implements Condition {

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String os = context.getEnvironment().getProperty("os.name", "").toLowerCase();
        return os.contains("linux");
    }
}

@Configuration
public class PlatformConfig {

    @Bean
    @Conditional(OnLinuxCondition.class)
    public FileWatcher linuxFileWatcher() {
        return new InotifyFileWatcher();
    }

    @Bean
    @ConditionalOnProperty(name = "os.name", havingValue = "Windows")
    public FileWatcher windowsFileWatcher() {
        return new WinApiFileWatcher();
    }
}
```

Spring Boot's `SpringBootCondition` base class provides richer logging:
```java
public class OnFeatureFlagCondition extends SpringBootCondition {

    @Override
    public ConditionOutcome getMatchOutcome(ConditionContext context,
            AnnotatedTypeMetadata metadata) {
        String flag = context.getEnvironment().getProperty("feature.new-ui");
        if ("true".equals(flag)) {
            return ConditionOutcome.match("Feature flag 'new-ui' is enabled");
        }
        return ConditionOutcome.noMatch("Feature flag 'new-ui' is disabled");
    }
}
```

---

## Q40. What is the `SPRING_APPLICATION_JSON` property source?

**Answer:**  
You can pass a block of JSON as an environment variable or system property, and Spring Boot will parse it into individual properties.

```bash
# As environment variable
export SPRING_APPLICATION_JSON='{"server":{"port":9090},"spring":{"datasource":{"url":"jdbc:h2:mem:test"}}}'

# As system property
java -Dspring.application.json='{"server":{"port":9090}}' -jar app.jar

# As command-line argument
java -jar app.jar --spring.application.json='{"server":{"port":9090}}'
```

This is useful in containerized environments (Docker/K8s) where you want to pass structured config without multiple env vars.

Priority: higher than `application.properties` but lower than command-line arguments.

---

## Q41. How does `@ConditionalOnMissingBean` enable user overrides of auto-configured beans?

**Answer:**  
Auto-configuration classes use `@ConditionalOnMissingBean` to back off when the user defines their own bean:

```java
// Inside DataSourceAutoConfiguration (simplified)
@Bean
@ConditionalOnMissingBean(DataSource.class)
public DataSource dataSource(DataSourceProperties properties) {
    return properties.initializeDataSourceBuilder().build();
}
```

This means if you define your own `DataSource`, the auto-configured one is **not created**:

```java
@Configuration
public class MyDataSourceConfig {

    @Bean
    public DataSource dataSource() {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl("jdbc:postgresql://custom-host/mydb");
        ds.setUsername("admin");
        ds.setMaximumPoolSize(50);
        return ds;
    }
}
```

> **This is the core design philosophy of auto-configuration:** provide sensible defaults that automatically step aside when users provide their own.

---

## Q42. How does Spring Boot support Micrometer metrics?

**Answer:**  
Spring Boot Actuator integrates **Micrometer** for application metrics with support for multiple monitoring systems.

```properties
management.endpoints.web.exposure.include=metrics,prometheus
management.metrics.tags.application=my-app
management.metrics.tags.environment=prod
```

Auto-configured metrics include:
- JVM metrics (memory, GC, threads)
- HTTP server request metrics (`http.server.requests`)
- DataSource pool metrics (HikariCP)
- Cache metrics
- Logger metrics

Custom metrics:
```java
@Service
public class OrderService {

    private final Counter orderCounter;
    private final Timer orderTimer;

    public OrderService(MeterRegistry registry) {
        this.orderCounter = Counter.builder("orders.created")
            .description("Number of orders created")
            .tag("type", "all")
            .register(registry);

        this.orderTimer = Timer.builder("orders.processing.time")
            .description("Time to process an order")
            .register(registry);
    }

    public Order createOrder(OrderRequest request) {
        return orderTimer.record(() -> {
            Order order = processOrder(request);
            orderCounter.increment();
            return order;
        });
    }
}
```

Export to Prometheus:
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

Then scrape `/actuator/prometheus`.

---

## Q43. What is Spring Boot's `ApplicationEvent` lifecycle and how do you use custom events?

**Answer:**

Built-in events in order:
```
ApplicationStartingEvent
ApplicationEnvironmentPreparedEvent
ApplicationContextInitializedEvent
ApplicationPreparedEvent
ContextRefreshedEvent                 ← Context is ready
ServletWebServerInitializedEvent      ← Server is started
ApplicationStartedEvent
ApplicationReadyEvent                 ← Fully ready, runners called
```

Custom events:
```java
// Define event
public class OrderCreatedEvent extends ApplicationEvent {
    private final Order order;

    public OrderCreatedEvent(Object source, Order order) {
        super(source);
        this.order = order;
    }

    public Order getOrder() { return order; }
}

// Publish event
@Service
@RequiredArgsConstructor
public class OrderService {
    private final ApplicationEventPublisher publisher;

    public Order create(OrderRequest req) {
        Order order = orderRepository.save(map(req));
        publisher.publishEvent(new OrderCreatedEvent(this, order));
        return order;
    }
}

// Listen to event
@Component
public class InventoryListener {

    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        // Synchronous by default
        updateInventory(event.getOrder());
    }

    @Async
    @EventListener
    public void sendNotification(OrderCreatedEvent event) {
        // Async — runs in separate thread
        emailService.sendConfirmation(event.getOrder());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterOrderCommitted(OrderCreatedEvent event) {
        // Only runs after the transaction commits
        auditLog.record(event.getOrder());
    }
}
```

---

## Q44. How do you enable and use Spring Boot's lazy initialization?

**Answer:**

```properties
spring.main.lazy-initialization=true
```

| Feature | Eager (default) | Lazy |
|---|---|---|
| Startup time | Slower | Faster |
| First request | Fast | Slower (beans created on demand) |
| Failure detection | At startup | At first use (dangerous in prod) |
| Memory | All beans loaded | Only used beans in memory |

Selective lazy/eager:
```java
@Service
@Lazy(false)    // Force eager even when global lazy is enabled
public class CriticalService { }

@Service
@Lazy           // Force lazy even when global is eager
public class RarelyUsedService { }
```

> **Warning:** Global lazy initialization hides configuration errors until runtime. **Never use in production** unless you have comprehensive integration tests.

---

## Q45. How do you configure Spring Boot for Testcontainers?

**Answer:**

```java
@SpringBootTest
@Testcontainers
class OrderRepositoryIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
        .withDatabaseName("testdb")
        .withUsername("test")
        .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void shouldSaveOrder() {
        Order order = new Order("Widget", BigDecimal.TEN);
        Order saved = orderRepository.save(order);
        assertNotNull(saved.getId());
    }
}
```

Spring Boot 3.1+ with `@ServiceConnection` (simplified):
```java
@SpringBootTest
@Testcontainers
class OrderRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    // No @DynamicPropertySource needed — Spring Boot auto-discovers connection details
}
```

---

## Q46. What are Spring Boot's configuration file loading locations and order?

**Answer:**

Spring Boot loads config files from these locations (later overrides earlier):

```
1. classpath:/
2. classpath:/config/
3. file:./
4. file:./config/
5. file:./config/*/          ← subdirectories under config/
```

You can customize:
```bash
java -jar app.jar --spring.config.location=file:/etc/myapp/

# Additional locations (don't override defaults):
java -jar app.jar --spring.config.additional-location=file:/etc/myapp/
```

Profile-specific files override matching keys in default files:
```
application.properties           ← loaded first
application-dev.properties       ← overrides matching keys when profile is active
application-prod.properties      ← overrides matching keys when profile is active
```

---

## Q47. Explain the `@Import` and `@ImportAutoConfiguration` difference.

**Answer:**

| Feature | `@Import` | `@ImportAutoConfiguration` |
|---|---|---|
| Purpose | Import any `@Configuration` class | Import auto-configuration classes |
| Condition evaluation | No (imported config always applies) | Yes (respects `@Conditional*`) |
| Use case | Explicitly pull in config | Test slices use this internally |
| Ordering | No auto-config ordering | Respects `@AutoConfigureOrder/Before/After` |

```java
// @Import — always loads, ignores conditions
@Import(SecurityConfig.class)
class MyConfig { }

// @ImportAutoConfiguration — respects conditions
@ImportAutoConfiguration(DataSourceAutoConfiguration.class)
class MyTestConfig { }
```

> Test slices like `@DataJpaTest` use `@ImportAutoConfiguration` internally to load only JPA-related auto-configurations with proper condition evaluation.

---

## Q48. How do you implement a `@RestControllerAdvice` for global error handling in Spring Boot?

**Answer:**

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleNotFound(ResourceNotFoundException ex) {
        return new ErrorResponse(
            HttpStatus.NOT_FOUND.value(),
            ex.getMessage(),
            LocalDateTime.now()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult()
            .getFieldErrors().stream()
            .collect(Collectors.toMap(
                FieldError::getField,
                FieldError::getDefaultMessage,
                (a, b) -> a
            ));

        return new ErrorResponse(400, "Validation failed", LocalDateTime.now(), errors);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleGeneral(Exception ex) {
        // Log the full stack trace but don't expose internals to client
        log.error("Unexpected error", ex);
        return new ErrorResponse(500, "Internal server error", LocalDateTime.now());
    }
}

public record ErrorResponse(
    int status,
    String message,
    LocalDateTime timestamp,
    Map<String, String> fieldErrors
) {
    public ErrorResponse(int status, String message, LocalDateTime timestamp) {
        this(status, message, timestamp, null);
    }
}
```

Spring Boot 3.x also supports RFC 7807 `ProblemDetail`:
```java
@ExceptionHandler(ResourceNotFoundException.class)
public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    pd.setTitle("Resource Not Found");
    pd.setProperty("resourceId", ex.getResourceId());
    return pd;
}
```

---

## Q49. What is the `spring-boot-starter-parent` POM and what does it provide?

**Answer:**

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.3.0</version>
</parent>
```

It provides:

| Feature | Details |
|---|---|
| Dependency management | Curated versions for hundreds of libraries (no version conflicts) |
| Plugin management | Pre-configured `maven-compiler-plugin`, `spring-boot-maven-plugin` |
| Java version | Default Java 17 (override with `<java.version>21</java.version>`) |
| Encoding | UTF-8 for source and reporting |
| Resource filtering | Replaces `@..@` placeholders in `application.properties` |
| Profile activation | Recognizes `application-{profile}.properties` |

If you can't use parent POM (corporate parent), use BOM instead:
```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-dependencies</artifactId>
            <version>3.3.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

---

## Q50. Quick Reference: Spring Boot Annotations Cheat Sheet

**Answer:**

| Category | Annotation | Purpose |
|---|---|---|
| **Core** | `@SpringBootApplication` | Entry point (combines 3 annotations) |
| | `@EnableAutoConfiguration` | Triggers auto-configuration |
| | `@SpringBootConfiguration` | Marks as configuration source |
| **Config** | `@ConfigurationProperties` | Type-safe properties binding |
| | `@Value("${key}")` | Single property injection |
| | `@PropertySource` | Load custom `.properties` file |
| **Conditional** | `@ConditionalOnClass` | Bean exists if class on classpath |
| | `@ConditionalOnMissingBean` | Bean exists if no other bean of type |
| | `@ConditionalOnProperty` | Bean exists if property matches |
| **Testing** | `@SpringBootTest` | Full integration test |
| | `@WebMvcTest` | Web layer slice test |
| | `@DataJpaTest` | JPA slice test |
| | `@MockBean` | Replace bean with mock in context |
| | `@TestPropertySource` | Override properties for test |
| **Actuator** | `@Endpoint` | Custom actuator endpoint |
| | `@ReadOperation` | GET endpoint operation |
| | `@WriteOperation` | POST endpoint operation |
| **Auto-config** | `@AutoConfiguration` | Declares auto-configuration class |
| | `@AutoConfigureBefore` | Ordering hint |
| | `@AutoConfigureAfter` | Ordering hint |

---

## Q51. What happens if `spring.main.allow-bean-definition-overriding` is `false` (default in Boot 2.1+)?

**Answer:**  
If two beans with the same name are defined, the application **fails to start** with:

```
BeanDefinitionOverrideException: Invalid bean definition with name 'myService'
defined in class path resource [com/example/ConfigA.class]:
Cannot register bean definition [...] for bean 'myService':
There is already [...] bound.
```

To allow overriding (not recommended):
```properties
spring.main.allow-bean-definition-overriding=true
```

Better fixes:
- Rename one of the beans
- Use `@Primary` or `@Qualifier`
- Remove the duplicate definition

> **Design philosophy:** Boot 2.1 made this `false` by default to catch accidental overrides which silently replaced beans and caused hard-to-debug issues.

---

## Q52. How does Spring Boot handle static resources?

**Answer:**

Static files are served from these classpath locations by default:

```
/META-INF/resources/
/resources/
/static/               ← most commonly used
/public/
```

```
src/main/resources/static/
├── css/
│   └── style.css       → GET /css/style.css
├── js/
│   └── app.js          → GET /js/app.js
└── index.html          → GET / (welcome page)
```

Customization:
```properties
# Change location
spring.web.resources.static-locations=classpath:/custom-static/

# Caching
spring.web.resources.cache.cachecontrol.max-age=365d
spring.web.resources.cache.cachecontrol.no-cache=false

# Versioning (cache-busting)
spring.web.resources.chain.strategy.content.enabled=true
spring.web.resources.chain.strategy.content.paths=/**
```

> **Trap:** If you define a `@Controller` mapping for `/`, it takes precedence over `index.html`. Your welcome page silently stops working.

---

*End of Spring Boot Internals Deep Dive — 52 Q&A covering auto-configuration, startup internals, testing, actuator, deployment, and common real-world scenarios.*
