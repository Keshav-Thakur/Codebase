# Spring Core & Dependency Injection — Deep Dive

> 40+ interview-ready Q&A covering IoC internals, bean lifecycle, injection strategies, AOP, circular dependencies, and real-world traps.

---

## Table of Contents

| # | Topic |
|---|-------|
| 1–5 | IoC Container Internals |
| 6–10 | BeanDefinition & BeanFactory |
| 11–15 | Bean Lifecycle (11 Steps) |
| 16–20 | @Autowired, @Primary, @Qualifier |
| 21–25 | @Scope, @Lazy, Circular Dependencies |
| 26–30 | @Conditional, Profiles, @Value/SpEL |
| 31–35 | Events, @EventListener, ObjectProvider |
| 36–40 | AOP — JDK vs CGLIB Proxies |
| 41+ | Real-World Traps & Scenarios |

---

## 1. What is Inversion of Control (IoC) and how does Spring implement it?

**Answer:**
IoC is a design principle where the control of object creation and dependency wiring is transferred from the application code to a framework/container. Spring implements IoC through the **IoC Container** (`ApplicationContext` or `BeanFactory`), which reads metadata (XML, annotations, Java config) to instantiate, configure, and assemble beans.

```
Traditional:        Service service = new Service(new Repository());
IoC (Spring):       @Autowired Service service;  // container injects
```

> **Follow-up trap:** "Is IoC the same as DI?"
> No. IoC is the *principle*; DI is one *technique* to achieve IoC. Service Locator is another.

---

## 2. What is the difference between `BeanFactory` and `ApplicationContext`?

**Answer:**

| Feature | BeanFactory | ApplicationContext |
|---------|-------------|--------------------|
| Bean instantiation | Lazy (on first `getBean()`) | Eager (at startup for singletons) |
| Event publishing | ❌ | ✅ (`ApplicationEventPublisher`) |
| AOP integration | Manual | Automatic |
| MessageSource (i18n) | ❌ | ✅ |
| `BeanPostProcessor` auto-registration | ❌ (must register manually) | ✅ |
| `Environment` abstraction | ❌ | ✅ |

`ApplicationContext` extends `BeanFactory` and adds enterprise features. In modern Spring Boot, you always use `ApplicationContext`.

```java
// BeanFactory (rarely used directly)
BeanFactory factory = new XmlBeanFactory(new ClassPathResource("beans.xml"));

// ApplicationContext (standard)
ApplicationContext ctx = new AnnotationConfigApplicationContext(AppConfig.class);
```

---

## 3. What are the main `ApplicationContext` implementations?

**Answer:**

| Implementation | Use Case |
|----------------|----------|
| `AnnotationConfigApplicationContext` | Standalone Java-config |
| `ClassPathXmlApplicationContext` | Classpath XML config |
| `FileSystemXmlApplicationContext` | Filesystem XML config |
| `GenericWebApplicationContext` | Servlet-based web apps |
| `AnnotationConfigServletWebServerApplicationContext` | Spring Boot web (default) |
| `AnnotationConfigReactiveWebServerApplicationContext` | Spring Boot reactive |

> **Trap:** "Which context does Spring Boot use by default?"
> It auto-detects: if `spring-web` is on classpath → Servlet context; if `spring-webflux` → Reactive context; otherwise → non-web `AnnotationConfigApplicationContext`.

---

## 4. What happens internally when `SpringApplication.run()` is called?

**Answer:**
High-level flow:

1. Create `SpringApplication` instance, infer application type (NONE, SERVLET, REACTIVE)
2. Load `spring.factories` — find `ApplicationContextInitializer`s, `ApplicationListener`s
3. Create `Environment`, bind properties/profiles
4. Create the `ApplicationContext` (chosen by application type)
5. Refresh context — **this triggers the full bean lifecycle**
6. Call `CommandLineRunner` / `ApplicationRunner` beans
7. Publish `ApplicationReadyEvent`

```java
@SpringBootApplication
public class App {
    public static void main(String[] args) {
        ConfigurableApplicationContext ctx = SpringApplication.run(App.class, args);
        // ctx is now fully refreshed
    }
}
```

---

## 5. What is `BeanDefinition` and why does it matter?

**Answer:**
`BeanDefinition` is a metadata descriptor that tells the container *how* to create a bean. It holds:

- Fully-qualified class name
- Scope (singleton, prototype, etc.)
- Lazy-init flag
- Depends-on list
- Constructor argument values
- Property values
- Init/destroy method names
- `BeanPostProcessor` applicability

```java
// Programmatic BeanDefinition registration
GenericBeanDefinition bd = new GenericBeanDefinition();
bd.setBeanClass(MyService.class);
bd.setScope("singleton");
bd.setLazyInit(true);
bd.getPropertyValues().add("timeout", 5000);

DefaultListableBeanFactory factory = (DefaultListableBeanFactory) ctx.getAutowireCapableBeanFactory();
factory.registerBeanDefinition("myService", bd);
```

> **Key insight:** Annotations like `@Component`, `@Bean`, `@Service` are just syntactic sugar that ultimately produce `BeanDefinition` objects during classpath scanning.

---

## 6. What is a `BeanFactoryPostProcessor`? When does it run?

**Answer:**
A `BeanFactoryPostProcessor` (BFPP) can **modify bean definitions** *before* any bean is instantiated. It operates on the raw `BeanDefinition` metadata.

```java
@Component
public class CustomBFPP implements BeanFactoryPostProcessor {
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory factory) {
        BeanDefinition bd = factory.getBeanDefinition("dataSource");
        bd.getPropertyValues().add("url", "jdbc:mysql://prod-db:3306/app");
        // Modify metadata BEFORE bean creation
    }
}
```

**Execution order:**
```
BeanDefinition loaded → BeanFactoryPostProcessor runs → Beans instantiated
```

> **Built-in example:** `PropertySourcesPlaceholderConfigurer` resolves `${...}` placeholders in bean definitions — it's a BFPP.

> **Trap:** "Can a BFPP inject other beans via @Autowired?"
> **No.** BFPP runs before bean instantiation. If it depends on other beans, those beans get instantiated *early*, bypassing `BeanPostProcessor`s (including AOP proxying). Spring logs a warning.

---

## 7. What is a `BeanPostProcessor`? How is it different from BFPP?

**Answer:**

| Aspect | BeanFactoryPostProcessor | BeanPostProcessor |
|--------|--------------------------|-------------------|
| Operates on | `BeanDefinition` (metadata) | Bean **instances** |
| When it runs | Before bean instantiation | After bean instantiation |
| Can modify | Bean metadata (scope, class, properties) | Bean instance (wrap in proxy, set fields) |
| Example | `PropertySourcesPlaceholderConfigurer` | `AutowiredAnnotationBeanPostProcessor` |

```java
@Component
public class CustomBPP implements BeanPostProcessor {

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        if (bean instanceof MyService) {
            System.out.println("Before init: " + beanName);
        }
        return bean;  // can return a different object (proxy)
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        // AOP proxies are created HERE
        return bean;
    }
}
```

---

## 8. What are the 11 steps of the Spring bean lifecycle?

**Answer:**

```
 ┌──────────────────────────────────────────────────────────────┐
 │                    SPRING BEAN LIFECYCLE                      │
 ├──────────────────────────────────────────────────────────────┤
 │  1. BeanDefinition loaded (from config/scan)                 │
 │  2. BeanFactoryPostProcessor modifies definitions            │
 │  3. Bean instantiated (constructor called)                   │
 │  4. Dependency injection (field/setter/@Autowired)           │
 │  5. BeanNameAware.setBeanName()                              │
 │  6. BeanFactoryAware.setBeanFactory()                        │
 │  7. ApplicationContextAware.setApplicationContext()          │
 │  8. BeanPostProcessor.postProcessBeforeInitialization()      │
 │  9. @PostConstruct / InitializingBean.afterPropertiesSet()   │
 │      / custom init-method                                    │
 │ 10. BeanPostProcessor.postProcessAfterInitialization()       │
 │      (AOP proxy created here)                                │
 │ 11. Bean is ready for use                                    │
 │                                                              │
 │  --- On context shutdown ---                                 │
 │ 12. @PreDestroy / DisposableBean.destroy()                   │
 │      / custom destroy-method                                 │
 └──────────────────────────────────────────────────────────────┘
```

> **Trap:** "Does `@PostConstruct` run before or after AOP proxying?"
> **Before.** `@PostConstruct` runs in step 9. AOP proxies are created in step 10. So inside `@PostConstruct`, `this` is the raw bean, not the proxy. Calling a `@Transactional` method on `this` inside `@PostConstruct` will **not** start a transaction.

---

## 9. Demonstrate the full lifecycle with code.

**Answer:**

```java
@Component
public class LifecycleBean implements BeanNameAware, BeanFactoryAware,
        ApplicationContextAware, InitializingBean, DisposableBean {

    private String beanName;

    @Autowired
    private SomeDependency dep;  // Step 4

    public LifecycleBean() {
        System.out.println("1. Constructor called");
    }

    @Override
    public void setBeanName(String name) {
        this.beanName = name;
        System.out.println("5. BeanNameAware: " + name);
    }

    @Override
    public void setBeanFactory(BeanFactory factory) {
        System.out.println("6. BeanFactoryAware");
    }

    @Override
    public void setApplicationContext(ApplicationContext ctx) {
        System.out.println("7. ApplicationContextAware");
    }

    @PostConstruct
    public void postConstruct() {
        System.out.println("9a. @PostConstruct");
    }

    @Override
    public void afterPropertiesSet() {
        System.out.println("9b. InitializingBean.afterPropertiesSet()");
    }

    @PreDestroy
    public void preDestroy() {
        System.out.println("12a. @PreDestroy");
    }

    @Override
    public void destroy() {
        System.out.println("12b. DisposableBean.destroy()");
    }
}
```

**Output order:**
```
1. Constructor called
5. BeanNameAware: lifecycleBean
6. BeanFactoryAware
7. ApplicationContextAware
9a. @PostConstruct
9b. InitializingBean.afterPropertiesSet()
--- on shutdown ---
12a. @PreDestroy
12b. DisposableBean.destroy()
```

---

## 10. What is `@PostConstruct` runs before dependency ready scenario?

**Answer:**
This is a classic trap when you depend on a bean that is `@Lazy` or has a complex init chain.

```java
@Component
public class ReportService {

    @Autowired
    private CacheService cacheService;  // suppose this has async init

    @PostConstruct
    public void init() {
        // DANGER: cacheService IS injected (not null),
        // but its internal cache may not be populated yet
        // if CacheService itself populates data in @PostConstruct
        // and this bean initializes first
        List<String> data = cacheService.getAll();  // may return empty!
    }
}
```

**Fix strategies:**
1. Use `@DependsOn("cacheService")` to force ordering
2. Use `ApplicationReadyEvent` instead of `@PostConstruct`
3. Use `SmartInitializingSingleton` (runs after *all* singletons are initialized)

```java
@Component
public class ReportService implements SmartInitializingSingleton {
    @Autowired
    private CacheService cacheService;

    @Override
    public void afterSingletonsInstantiated() {
        // ALL singletons are fully initialized at this point
        cacheService.getAll();  // safe
    }
}
```

---

## 11. How does `@Autowired` resolution work internally?

**Answer:**
`AutowiredAnnotationBeanPostProcessor` handles `@Autowired`. Resolution algorithm:

```
1. Find all candidate beans of the required TYPE
2. If 0 candidates → NoSuchBeanDefinitionException (unless @Autowired(required=false))
3. If 1 candidate → inject it
4. If >1 candidates → NARROW DOWN:
   a. Check @Primary
   b. Check @Qualifier
   c. Match by parameter/field NAME to bean name
   d. If still ambiguous → NoUniqueBeanDefinitionException
```

```java
public interface PaymentGateway { }

@Component("stripe")
public class StripeGateway implements PaymentGateway { }

@Component("paypal")
public class PaypalGateway implements PaymentGateway { }

@Component
public class OrderService {
    // Matches by field name "stripe" → bean name "stripe"
    @Autowired
    private PaymentGateway stripe;  // ✅ Works — name match

    @Autowired
    private PaymentGateway gateway;  // ❌ NoUniqueBeanDefinitionException
}
```

---

## 12. `@Primary` vs `@Qualifier` — when to use which?

**Answer:**

| Aspect | @Primary | @Qualifier |
|--------|----------|------------|
| Scope | Global default | Per injection point |
| Placement | On the bean class/method | On the injection point |
| Multiple | Only one @Primary per type | Multiple @Qualifiers possible |
| Precedence | Lower | Higher (overrides @Primary) |

```java
@Configuration
public class GatewayConfig {

    @Bean
    @Primary
    public PaymentGateway stripe() {
        return new StripeGateway();
    }

    @Bean
    public PaymentGateway paypal() {
        return new PaypalGateway();
    }
}

@Service
public class OrderService {
    @Autowired
    private PaymentGateway gateway;  // Gets Stripe (@Primary)

    @Autowired
    @Qualifier("paypal")
    private PaymentGateway refundGateway;  // Gets PayPal (@Qualifier overrides @Primary)
}
```

> **Trap:** "What if two beans are both @Primary?"
> Spring throws `NoUniqueBeanDefinitionException` at startup. Only one `@Primary` per type is allowed.

---

## 13. What is the "Two beans of same type" problem and all solutions?

**Answer:**

Error: `NoUniqueBeanDefinitionException: expected single matching bean but found 2`

**All 6 solutions:**

```java
// 1. @Primary — mark one as default
@Primary @Component
public class StripeGateway implements PaymentGateway { }

// 2. @Qualifier — specify at injection point
@Autowired @Qualifier("paypal")
private PaymentGateway gw;

// 3. Field name matching — name field same as bean name
@Autowired
private PaymentGateway stripeGateway;  // matches bean name

// 4. Custom qualifier annotation
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Qualifier
public @interface Stripe { }

@Stripe @Component
public class StripeGateway implements PaymentGateway { }

@Autowired @Stripe
private PaymentGateway gw;

// 5. Inject a List/Map of all beans
@Autowired
private List<PaymentGateway> allGateways;  // gets both

@Autowired
private Map<String, PaymentGateway> gatewayMap;  // key = bean name

// 6. ObjectProvider for lazy/optional resolution
@Autowired
private ObjectProvider<PaymentGateway> gatewayProvider;
```

---

## 14. Why is constructor injection preferred over field injection?

**Answer:**

| Aspect | Constructor Injection | Field Injection |
|--------|----------------------|-----------------|
| Immutability | ✅ Fields can be `final` | ❌ Cannot be `final` |
| Required deps | Enforced by compiler | Silent `null` at runtime |
| Testability | Easy — just pass in constructor | Needs reflection or `@InjectMocks` |
| Circular dep detection | Fails fast at startup | Silently resolved (or deferred) |
| Framework coupling | Works without Spring | Requires `@Autowired` |

```java
// ✅ PREFERRED — Constructor injection
@Service
public class OrderService {
    private final PaymentGateway gateway;
    private final InventoryService inventory;

    // @Autowired optional if single constructor
    public OrderService(PaymentGateway gateway, InventoryService inventory) {
        this.gateway = gateway;
        this.inventory = inventory;
    }
}

// ❌ AVOID — Field injection
@Service
public class OrderService {
    @Autowired private PaymentGateway gateway;
    @Autowired private InventoryService inventory;
}
```

> **Trap:** "Does Spring require @Autowired on constructors?"
> Since Spring 4.3, if a class has **only one constructor**, `@Autowired` is implied. With multiple constructors, you must annotate one.

---

## 15. Explain `@Scope("singleton")` vs `@Scope("prototype")`.

**Answer:**

| Aspect | Singleton (default) | Prototype |
|--------|--------------------|-----------| 
| Instances | One per container | New instance per injection/getBean() |
| Lifecycle | Full (init + destroy) | Only init (NO `@PreDestroy` called) |
| Thread safety | Your responsibility | Usually not an issue (not shared) |
| State | Should be stateless | Can hold state |

```java
@Component
@Scope("prototype")
public class ShoppingCart {
    private List<Item> items = new ArrayList<>();
    // New instance per request — state is safe
}

@Component  // default singleton
public class ProductService {
    // Shared across all threads — must be stateless
}
```

> **Trap:** "Injecting a prototype bean into a singleton — what happens?"

```java
@Component
public class OrderService {  // singleton
    @Autowired
    private ShoppingCart cart;  // prototype — BUT injected ONCE!

    // cart is effectively a singleton now!
}
```

**Fix — use `ObjectProvider` or `@Lookup`:**

```java
@Component
public class OrderService {

    @Autowired
    private ObjectProvider<ShoppingCart> cartProvider;

    public void placeOrder() {
        ShoppingCart cart = cartProvider.getObject();  // new instance each time
    }
}

// OR

@Component
public abstract class OrderService {
    @Lookup
    public abstract ShoppingCart getCart();  // Spring overrides this method
}
```

---

## 16. What is `@Lazy` and when should you use it?

**Answer:**
`@Lazy` defers bean creation from startup to first access. Use cases:

1. **Expensive initialization** — defer until actually needed
2. **Break circular dependencies** — lazy proxy injected first
3. **Conditional usage** — bean may never be used in some flows

```java
@Component
@Lazy
public class HeavyReportEngine {
    public HeavyReportEngine() {
        // Loads 500MB data — only init when first called
    }
}

@Service
public class ReportService {
    @Autowired
    @Lazy  // inject a proxy; real bean created on first method call
    private HeavyReportEngine engine;

    public void generateIfNeeded(boolean needed) {
        if (needed) {
            engine.generate();  // NOW the real bean is created
        }
    }
}
```

> **Trap:** `@Lazy` on the class delays creation. `@Lazy` on the injection point wraps it in a proxy. Both are valid but different.

---

## 17. How does Spring resolve circular dependencies? Explain the 3-level cache.

**Answer:**
Circular dependency: A → B → A. Spring resolves this for **singleton field/setter injection** using a 3-level cache:

```
Level 1: singletonObjects          — fully initialized beans
Level 2: earlySingletonObjects     — partially initialized (exposed early)
Level 3: singletonFactories        — ObjectFactory that can create early reference
```

**Resolution flow for A → B → A:**

```
1. Start creating A
2. A constructor called → A is partially created
3. Put A's ObjectFactory into Level 3 cache
4. Inject A's dependencies → needs B
5. Start creating B
6. B constructor called
7. Put B's ObjectFactory into Level 3 cache
8. Inject B's dependencies → needs A
9. A found in Level 3 cache → call ObjectFactory → get early reference
10. Move A to Level 2 cache
11. B injection complete → B fully initialized → move to Level 1
12. Back to A → injection complete → A fully initialized → move to Level 1
```

```java
@Component
public class A {
    @Autowired private B b;  // ✅ Works — field injection
}

@Component
public class B {
    @Autowired private A a;  // ✅ Works — early reference from cache
}
```

> **CRITICAL:** Constructor injection circular dependency **CANNOT** be resolved:

```java
@Component
public class A {
    public A(B b) { }  // ❌ BeanCurrentlyInCreationException
}

@Component
public class B {
    public B(A a) { }  // Spring can't put A in cache before constructor completes
}
```

**Fix:** Use `@Lazy` on one constructor parameter:

```java
@Component
public class A {
    public A(@Lazy B b) { }  // Proxy injected; real B created later
}
```

> **Spring Boot 2.6+ change:** Circular dependencies are **prohibited by default**. Must set `spring.main.allow-circular-references=true` to re-enable.

---

## 18. What is `@DependsOn` and when do you need it?

**Answer:**
`@DependsOn` forces a bean to be created **after** the specified bean(s), even if there is no direct dependency.

```java
@Component
@DependsOn("databaseMigrator")
public class DataLoader {
    // Flyway/Liquibase must run BEFORE data loading
    @PostConstruct
    public void loadReferenceData() {
        // DB schema is guaranteed to exist
    }
}

@Component("databaseMigrator")
public class FlywayMigrator {
    @PostConstruct
    public void migrate() {
        // Runs first
    }
}
```

> **Trap:** `@DependsOn` only guarantees **creation order**, not that `@PostConstruct` of the dependency has completed in all edge cases. For complex orchestration, prefer `SmartInitializingSingleton` or `ApplicationReadyEvent`.

---

## 19. How does `@Conditional` work? What built-in conditions does Spring Boot provide?

**Answer:**
`@Conditional` registers a bean **only if** a `Condition` implementation returns `true`.

```java
public class OnLinuxCondition implements Condition {
    @Override
    public boolean matches(ConditionContext ctx, AnnotatedTypeMetadata metadata) {
        return ctx.getEnvironment().getProperty("os.name").contains("Linux");
    }
}

@Configuration
public class AppConfig {
    @Bean
    @Conditional(OnLinuxCondition.class)
    public FileWatcher linuxWatcher() {
        return new InotifyFileWatcher();
    }
}
```

**Spring Boot built-in conditions:**

| Annotation | Condition |
|------------|-----------|
| `@ConditionalOnClass` | Class is on classpath |
| `@ConditionalOnMissingClass` | Class is NOT on classpath |
| `@ConditionalOnBean` | Bean exists in context |
| `@ConditionalOnMissingBean` | Bean does NOT exist |
| `@ConditionalOnProperty` | Property has specific value |
| `@ConditionalOnResource` | Resource exists on classpath |
| `@ConditionalOnWebApplication` | Running in web context |
| `@ConditionalOnExpression` | SpEL expression is true |
| `@ConditionalOnJava` | Java version matches |
| `@ConditionalOnCloudPlatform` | Running on specific cloud |

```java
@Bean
@ConditionalOnProperty(name = "cache.enabled", havingValue = "true", matchIfMissing = false)
public CacheManager redisCacheManager() {
    return new RedisCacheManager();
}

@Bean
@ConditionalOnMissingBean(CacheManager.class)
public CacheManager noOpCacheManager() {
    return new NoOpCacheManager();  // fallback
}
```

---

## 20. How do Spring Profiles work?

**Answer:**
Profiles allow conditional bean registration and configuration based on the active environment.

```java
@Configuration
@Profile("dev")
public class DevConfig {
    @Bean
    public DataSource dataSource() {
        return new EmbeddedDatabaseBuilder().setType(H2).build();
    }
}

@Configuration
@Profile("prod")
public class ProdConfig {
    @Bean
    public DataSource dataSource() {
        return DataSourceBuilder.create()
            .url("jdbc:postgresql://prod-db:5432/app")
            .build();
    }
}
```

**Activating profiles:**
```properties
# application.properties
spring.profiles.active=dev,metrics

# Command line
java -jar app.jar --spring.profiles.active=prod

# Programmatic
SpringApplication app = new SpringApplication(App.class);
app.setAdditionalProfiles("dev");
app.run(args);

# Test
@ActiveProfiles("test")
@SpringBootTest
class MyTest { }
```

**Profile expressions (Spring 5.1+):**
```java
@Profile("prod & !eu")       // prod AND not eu
@Profile("dev | staging")    // dev OR staging
```

> **Trap:** `@Profile("default")` activates when **no profile** is set. If you explicitly set any profile, the "default" profile deactivates.

---

## 21. How does `@Value` work? What is SpEL?

**Answer:**
`@Value` injects values from properties or Spring Expression Language (SpEL).

```java
@Component
public class AppSettings {

    // Simple property injection
    @Value("${server.port:8080}")       // default 8080 if missing
    private int serverPort;

    // SpEL — Spring Expression Language
    @Value("#{T(java.lang.Math).random() * 100}")
    private double randomValue;

    // SpEL — reference another bean's property
    @Value("#{appConfig.maxRetries}")
    private int maxRetries;

    // SpEL — conditional
    @Value("#{${feature.enabled:false} ? 'ON' : 'OFF'}")
    private String featureStatus;

    // Inject list from CSV property
    @Value("${allowed.origins:}")
    private List<String> allowedOrigins;

    // System environment variable
    @Value("${JAVA_HOME}")
    private String javaHome;
}
```

**SpEL cheat sheet:**

| Expression | Meaning |
|------------|---------|
| `#{bean.prop}` | Bean property reference |
| `#{T(Class).method()}` | Static method invocation |
| `#{1 + 2}` | Arithmetic |
| `#{list.?[age > 18]}` | Collection filtering |
| `#{list.![name]}` | Collection projection |
| `#{cond ? val1 : val2}` | Ternary |
| `#{systemProperties['user.dir']}` | System property |
| `#{@beanName}` | Bean reference by name |

> **Trap:** `@Value` does NOT work in `BeanFactoryPostProcessor` beans — they initialize too early for property resolution.

---

## 22. "Bean not found at runtime" — what are the common causes?

**Answer:**
`NoSuchBeanDefinitionException` causes and fixes:

| # | Cause | Fix |
|---|-------|-----|
| 1 | Class not annotated (`@Component` etc.) | Add stereotype annotation |
| 2 | Package not scanned | Ensure `@SpringBootApplication` covers the package |
| 3 | Wrong profile active | Check `@Profile` annotations |
| 4 | `@Conditional` evaluated to false | Check condition logic |
| 5 | `@ConditionalOnMissingBean` blocked it | Remove conflicting auto-config |
| 6 | Injecting by concrete type, but only interface registered | Inject the interface type |
| 7 | Test context missing config | Add `@ContextConfiguration` or `@SpringBootTest` |

```java
// Common mistake: scanning wrong package
@SpringBootApplication  // scans com.myapp and sub-packages
// but your service is in com.other.service — NOT SCANNED

// Fix:
@SpringBootApplication(scanBasePackages = "com.myapp, com.other")
```

```java
// Another common mistake:
@Component
public class UserService {
    @Autowired
    private UserRepository repo;  // repo is a Spring Data interface

    // Error: No qualifying bean of type 'UserRepository'
    // Cause: @EnableJpaRepositories not configured or wrong basePackages
}
```

---

## 23. What is `ObjectProvider` and when should you use it?

**Answer:**
`ObjectProvider<T>` is a variant of `Provider<T>` that supports optional, lazy, and ordered resolution.

```java
@Service
public class NotificationService {

    private final ObjectProvider<SmsSender> smsSenderProvider;

    public NotificationService(ObjectProvider<SmsSender> smsSenderProvider) {
        this.smsSenderProvider = smsSenderProvider;
    }

    public void notify(String message) {
        // Safe — returns null if no bean found (no exception)
        SmsSender sender = smsSenderProvider.getIfAvailable();
        if (sender != null) {
            sender.send(message);
        }

        // Or with default
        SmsSender senderOrDefault = smsSenderProvider.getIfAvailable(MockSmsSender::new);

        // Iterate all beans of this type (ordered)
        smsSenderProvider.orderedStream().forEach(s -> s.send(message));
    }
}
```

**Key methods:**

| Method | Behavior |
|--------|----------|
| `getObject()` | Returns bean, throws if missing/ambiguous |
| `getIfAvailable()` | Returns bean or `null` |
| `getIfAvailable(Supplier)` | Returns bean or default |
| `getIfUnique()` | Returns bean only if exactly one exists |
| `orderedStream()` | All beans, sorted by `@Order` / `Ordered` |

> Use `ObjectProvider` to inject **prototype** beans into singletons or handle optional dependencies cleanly.

---

## 24. Explain `ApplicationContext` events and `@EventListener`.

**Answer:**
Spring fires lifecycle events in this order:

```
ApplicationStartingEvent
ApplicationEnvironmentPreparedEvent
ApplicationContextInitializedEvent
ApplicationPreparedEvent
ContextRefreshedEvent               ← beans are ready
ApplicationStartedEvent
ApplicationReadyEvent               ← app fully ready
---
ContextClosedEvent                  ← on shutdown
```

**Custom events:**

```java
// 1. Define event
public class OrderPlacedEvent extends ApplicationEvent {
    private final String orderId;

    public OrderPlacedEvent(Object source, String orderId) {
        super(source);
        this.orderId = orderId;
    }

    public String getOrderId() { return orderId; }
}

// 2. Publish event
@Service
public class OrderService {
    @Autowired
    private ApplicationEventPublisher publisher;

    public void placeOrder(Order order) {
        // ... save order
        publisher.publishEvent(new OrderPlacedEvent(this, order.getId()));
    }
}

// 3. Listen for event
@Component
public class InventoryListener {

    @EventListener
    public void onOrderPlaced(OrderPlacedEvent event) {
        // Reduce inventory for order
        System.out.println("Reducing stock for: " + event.getOrderId());
    }
}
```

---

## 25. What are advanced `@EventListener` features?

**Answer:**

```java
@Component
public class EventHandlers {

    // Conditional listener — only fires if condition is true
    @EventListener(condition = "#event.orderId.startsWith('VIP')")
    public void onVipOrder(OrderPlacedEvent event) {
        // Only handles VIP orders
    }

    // Async listener — runs in separate thread
    @Async
    @EventListener
    public void sendEmail(OrderPlacedEvent event) {
        // Non-blocking
    }

    // Transactional — fires only after transaction commits
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterOrderCommitted(OrderPlacedEvent event) {
        // DB transaction committed — safe to send notification
    }

    // Return event to chain — publishing a new event
    @EventListener
    public InventoryUpdatedEvent onOrderPlaced(OrderPlacedEvent event) {
        // ... update inventory
        return new InventoryUpdatedEvent(this, event.getOrderId());
        // Spring auto-publishes the returned event
    }

    // Listen to multiple event types
    @EventListener({OrderPlacedEvent.class, OrderCancelledEvent.class})
    public void onOrderChange(ApplicationEvent event) {
        // handles both
    }

    // Listen for ApplicationReadyEvent — safe init
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        // Everything is initialized
    }
}
```

> **Trap:** `@TransactionalEventListener` default phase is `AFTER_COMMIT`. If the transaction **rolls back**, the listener **won't fire** unless you use `AFTER_ROLLBACK`.

---

## 26. What is AOP in Spring? When is it used?

**Answer:**
AOP (Aspect-Oriented Programming) separates cross-cutting concerns (logging, security, transactions) from business logic.

**Key terminology:**

| Term | Meaning |
|------|---------|
| **Aspect** | Class containing cross-cutting logic |
| **Advice** | Code to run (before, after, around) |
| **Pointcut** | Expression defining *where* advice applies |
| **JoinPoint** | Specific method execution point |
| **Weaving** | Process of applying aspects (Spring does runtime weaving) |

**Real-world uses:**
- `@Transactional` — declarative transactions
- `@Cacheable` — method result caching
- `@Secured` / `@PreAuthorize` — security checks
- `@Retryable` — retry failed operations
- `@Async` — asynchronous execution
- Custom logging, metrics, auditing

---

## 27. JDK Dynamic Proxy vs CGLIB Proxy — what's the difference?

**Answer:**

| Aspect | JDK Dynamic Proxy | CGLIB Proxy |
|--------|-------------------|-------------|
| Mechanism | Implements interfaces | Subclasses the target class |
| Requires interface? | ✅ Yes | ❌ No |
| Can proxy `final` class? | N/A | ❌ No |
| Can proxy `final` methods? | N/A | ❌ No (silently skipped) |
| Performance | Slightly faster creation | Slightly faster invocation |
| Default in Spring Boot | ❌ | ✅ (since Spring Boot 2.0) |

```java
// Interface-based → JDK proxy (if forced)
public interface UserService {
    User findById(Long id);
}

@Service
public class UserServiceImpl implements UserService {
    public User findById(Long id) { ... }
}

// The proxy implements UserService, NOT UserServiceImpl
// Injecting by concrete type fails with JDK proxy:
@Autowired
private UserServiceImpl service;  // ❌ Not a UserServiceImpl

@Autowired
private UserService service;     // ✅ Works
```

```java
// CGLIB proxy — subclasses the class directly
@Service
public class ProductService {  // no interface
    public Product findById(Long id) { ... }
}

// CGLIB creates: class ProductService$$EnhancerByCGLIB extends ProductService
@Autowired
private ProductService service;  // ✅ Works (it IS a ProductService subclass)
```

**Spring Boot 2.0+ default:** `spring.aop.proxy-target-class=true` → always CGLIB.

> **Trap:** "Why does my `@Transactional` not work on private methods?"
> CGLIB creates a subclass. Private methods cannot be overridden → cannot be intercepted by the proxy.

---

## 28. Write a complete `@Aspect` example with `@Before`, `@After`, `@Around`.

**Answer:**

```java
@Aspect
@Component
public class PerformanceAspect {

    // === POINTCUTS ===

    // Match all methods in service package
    @Pointcut("execution(* com.myapp.service.*.*(..))")
    public void serviceMethods() {}

    // Match methods annotated with @Monitored
    @Pointcut("@annotation(com.myapp.annotation.Monitored)")
    public void monitoredMethods() {}

    // === BEFORE ===
    @Before("serviceMethods()")
    public void logEntry(JoinPoint jp) {
        String method = jp.getSignature().toShortString();
        Object[] args = jp.getArgs();
        System.out.println("→ Entering " + method + " with args: " + Arrays.toString(args));
    }

    // === AFTER RETURNING ===
    @AfterReturning(pointcut = "serviceMethods()", returning = "result")
    public void logExit(JoinPoint jp, Object result) {
        System.out.println("← Exiting " + jp.getSignature().toShortString()
                         + " returned: " + result);
    }

    // === AFTER THROWING ===
    @AfterThrowing(pointcut = "serviceMethods()", throwing = "ex")
    public void logException(JoinPoint jp, Exception ex) {
        System.err.println("✗ Exception in " + jp.getSignature().toShortString()
                         + ": " + ex.getMessage());
    }

    // === AROUND (most powerful) ===
    @Around("monitoredMethods()")
    public Object measureTime(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        try {
            Object result = pjp.proceed();  // call the actual method
            return result;
        } finally {
            long elapsed = (System.nanoTime() - start) / 1_000_000;
            System.out.println("⏱ " + pjp.getSignature().toShortString()
                             + " took " + elapsed + "ms");
        }
    }
}

// Custom annotation
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Monitored { }

// Usage
@Service
public class OrderService {

    @Monitored
    public Order placeOrder(OrderRequest request) {
        // business logic
    }
}
```

---

## 29. What is the self-invocation problem in AOP?

**Answer:**
When a bean **calls its own method**, the call bypasses the proxy → AOP advice is NOT applied.

```java
@Service
public class PaymentService {

    @Transactional
    public void processPayment(Payment p) {
        // ... process
        sendReceipt(p);  // ❌ self-invocation — @Async is IGNORED
    }

    @Async
    public void sendReceipt(Payment p) {
        // This runs SYNCHRONOUSLY because it was called via `this`,
        // not through the proxy
    }
}
```

**Fixes:**

```java
// Fix 1: Inject self (the proxy)
@Service
public class PaymentService {

    @Autowired
    private PaymentService self;  // injects the PROXY

    @Transactional
    public void processPayment(Payment p) {
        self.sendReceipt(p);  // ✅ goes through proxy
    }

    @Async
    public void sendReceipt(Payment p) { ... }
}

// Fix 2: Use ApplicationContext
@Service
public class PaymentService {
    @Autowired
    private ApplicationContext ctx;

    public void processPayment(Payment p) {
        ctx.getBean(PaymentService.class).sendReceipt(p);  // ✅ proxy
    }
}

// Fix 3: Extract to separate bean (cleanest)
@Service
public class PaymentService {
    @Autowired
    private ReceiptService receiptService;

    @Transactional
    public void processPayment(Payment p) {
        receiptService.sendReceipt(p);  // ✅ different bean → through proxy
    }
}
```

---

## 30. Explain pointcut expression syntax with examples.

**Answer:**

**Syntax:** `execution(modifiers? return-type declaring-type? method-name(params) throws?)`

```java
// All public methods in any class
@Pointcut("execution(public * *(..))")

// All methods in service package
@Pointcut("execution(* com.myapp.service.*.*(..))")

// All methods in service package and sub-packages
@Pointcut("execution(* com.myapp.service..*.*(..))")

// Methods returning void
@Pointcut("execution(void *(..))")

// Methods with exactly one String parameter
@Pointcut("execution(* *(String))")

// Methods starting with "find"
@Pointcut("execution(* find*(..))")

// Combine pointcuts
@Pointcut("serviceMethods() && !monitoredMethods()")

// Within a specific type
@Pointcut("within(com.myapp.service.UserService)")

// Any bean with name ending in "Service"
@Pointcut("bean(*Service)")

// Methods annotated with @Transactional
@Pointcut("@annotation(org.springframework.transaction.annotation.Transactional)")

// Classes annotated with @RestController
@Pointcut("@within(org.springframework.web.bind.annotation.RestController)")

// Target object implements specific interface
@Pointcut("target(com.myapp.Auditable)")

// Arguments of specific type
@Pointcut("args(String, ..)")  // first arg is String
```

---

## 31. What happens when you put `@Transactional` on a private method?

**Answer:**

```java
@Service
public class OrderService {

    @Transactional  // ❌ SILENTLY IGNORED
    private void saveOrder(Order order) {
        // No transaction created!
    }

    @Transactional  // ✅ Works
    public void placeOrder(Order order) {
        saveOrder(order);  // Also no transaction for saveOrder (self-invocation)
    }
}
```

**Why?** Spring AOP uses proxies (CGLIB subclass or JDK interface). Private methods:
- Cannot be overridden in subclass (CGLIB)
- Not defined in interface (JDK proxy)
- Therefore the proxy cannot intercept the call

> **Trap:** The compiler won't warn you. The annotation is silently ignored at runtime. Spring Boot's `@EnableTransactionManagement` doesn't enforce this.

---

## 32. How does `@Configuration` differ from `@Component`?

**Answer:**
`@Configuration` classes are **CGLIB-proxied** to enforce singleton semantics for `@Bean` methods.

```java
@Configuration
public class AppConfig {

    @Bean
    public ServiceA serviceA() {
        return new ServiceA(commonDependency());  // calls commonDependency()
    }

    @Bean
    public ServiceB serviceB() {
        return new ServiceB(commonDependency());  // calls commonDependency() again
    }

    @Bean
    public CommonDep commonDependency() {
        return new CommonDep();  // called twice in code, but...
    }
}
// With @Configuration: commonDependency() returns SAME instance both times (proxied)
// With @Component ("lite mode"): commonDependency() returns DIFFERENT instances!
```

| Aspect | @Configuration | @Component |
|--------|---------------|------------|
| CGLIB proxy | ✅ Yes | ❌ No |
| @Bean inter-method calls | Singleton enforced | Creates new instance each call |
| `proxyBeanMethods` | `true` (default) | N/A |
| Full mode | Yes | Lite mode |

**Spring 5.2+ optimization:**
```java
@Configuration(proxyBeanMethods = false)  // Lite mode — no CGLIB proxy
public class AppConfig {
    // Faster startup, but @Bean methods are plain Java calls
}
```

---

## 33. What is `@Import` and `@ImportResource`?

**Answer:**

```java
// @Import — import other @Configuration classes
@Configuration
@Import({SecurityConfig.class, CacheConfig.class})
public class AppConfig { }

// @Import — import regular classes as beans
@Import(MyService.class)  // registers MyService as a bean

// @Import — import ImportSelector (dynamic)
public class FeatureImportSelector implements ImportSelector {
    @Override
    public String[] selectImports(AnnotationMetadata metadata) {
        if (someCondition) {
            return new String[]{"com.myapp.FeatureAConfig"};
        }
        return new String[]{"com.myapp.FeatureBConfig"};
    }
}

@Import(FeatureImportSelector.class)
@Configuration
public class AppConfig { }

// @ImportResource — import XML config (legacy migration)
@Configuration
@ImportResource("classpath:legacy-beans.xml")
public class AppConfig { }
```

> **Key insight:** Spring Boot's auto-configuration uses `ImportSelector` via `@EnableAutoConfiguration` → reads `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

---

## 34. What is `FactoryBean` and when is it useful?

**Answer:**
`FactoryBean<T>` is a special bean that **produces** another bean. The container calls `getObject()` to get the actual bean.

```java
@Component
public class HttpClientFactoryBean implements FactoryBean<HttpClient> {

    @Override
    public HttpClient getObject() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public Class<?> getObjectType() {
        return HttpClient.class;
    }

    @Override
    public boolean isSingleton() {
        return true;
    }
}

@Service
public class ApiClient {
    @Autowired
    private HttpClient httpClient;  // Gets the product of getObject()

    // To get the factory itself: prefix with &
    // ctx.getBean("&httpClientFactoryBean") → returns the FactoryBean
}
```

**Real-world examples:**
- `SqlSessionFactoryBean` (MyBatis)
- `LocalContainerEntityManagerFactoryBean` (JPA)
- `ProxyFactoryBean` (AOP)

---

## 35. How do you register beans programmatically at runtime?

**Answer:**

```java
@Component
public class DynamicBeanRegistrar implements BeanDefinitionRegistryPostProcessor {

    @Override
    public void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry) {
        for (String tenant : List.of("tenantA", "tenantB")) {
            GenericBeanDefinition bd = new GenericBeanDefinition();
            bd.setBeanClass(TenantDataSource.class);
            bd.getConstructorArgumentValues().addGenericArgumentValue(tenant);
            bd.setScope("singleton");
            registry.registerBeanDefinition(tenant + "DataSource", bd);
        }
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory factory) {
        // can also modify existing definitions here
    }
}

// Simpler: register at runtime via context
@Autowired
private GenericApplicationContext ctx;

public void addBean() {
    ctx.registerBean("myBean", MyService.class, () -> new MyService("config"));
}
```

---

## 36. What are stereotype annotations and their hierarchy?

**Answer:**

```
                @Component
               /    |     \
        @Service  @Repository  @Controller
                                    |
                              @RestController
```

| Annotation | Semantic | Extra Behavior |
|------------|----------|----------------|
| `@Component` | Generic bean | Base annotation |
| `@Service` | Business logic | None (documentation only) |
| `@Repository` | Data access | Exception translation (SQL → `DataAccessException`) |
| `@Controller` | Web MVC controller | View resolution |
| `@RestController` | REST API controller | `@Controller` + `@ResponseBody` |
| `@Configuration` | Configuration class | CGLIB proxied for @Bean singleton semantics |

> **Trap:** "Does @Service add any behavior?"
> No. It's purely semantic. `@Component` and `@Service` produce identical beans. But `@Repository` adds persistence exception translation.

---

## 37. What is the `Environment` abstraction?

**Answer:**
`Environment` represents the current running environment: **profiles** + **properties**.

```java
@Component
public class FeatureFlags {

    @Autowired
    private Environment env;

    public void check() {
        // Check active profiles
        boolean isProd = env.acceptsProfiles(Profiles.of("prod"));

        // Read properties (cascading resolution)
        String dbUrl = env.getProperty("spring.datasource.url");
        int port = env.getProperty("server.port", Integer.class, 8080);
        String required = env.getRequiredProperty("api.key");  // throws if missing
    }
}
```

**Property source order (highest → lowest):**

```
1. Command-line args (--key=value)
2. JNDI attributes
3. System properties (System.getProperties())
4. OS environment variables
5. application-{profile}.properties
6. application.properties
7. @PropertySource on @Configuration classes
8. Default properties (SpringApplication.setDefaultProperties)
```

---

## 38. Explain `@PropertySource` and custom property sources.

**Answer:**

```java
@Configuration
@PropertySource("classpath:custom.properties")
@PropertySource("classpath:overrides-${spring.profiles.active}.properties")
public class ExternalConfig {

    @Value("${custom.api.key}")
    private String apiKey;
}

// YAML not supported by @PropertySource directly — use factory:
@PropertySource(value = "classpath:custom.yml", factory = YamlPropertySourceFactory.class)
```

```java
// Custom PropertySource — e.g., read from Vault
public class VaultPropertySource extends PropertySource<VaultClient> {

    public VaultPropertySource(VaultClient client) {
        super("vault", client);
    }

    @Override
    public Object getProperty(String name) {
        if (name.startsWith("vault.")) {
            return getSource().readSecret(name.substring(6));
        }
        return null;
    }
}
```

---

## 39. What is `SmartInitializingSingleton` and when do you use it?

**Answer:**
`SmartInitializingSingleton.afterSingletonsInstantiated()` runs once **all** singleton beans have been fully initialized (including `@PostConstruct`). It's the safest point for cross-bean initialization.

```java
@Component
public class RouteRegistry implements SmartInitializingSingleton {

    @Autowired
    private List<RouteHandler> handlers;  // all route handlers

    @Override
    public void afterSingletonsInstantiated() {
        // ALL handlers are fully initialized at this point
        handlers.forEach(h -> register(h.getPath(), h));
        System.out.println("Registered " + handlers.size() + " routes");
    }
}
```

**Comparison of initialization callbacks:**

| Callback | When | Use Case |
|----------|------|----------|
| Constructor | Bean creation | Required dependencies |
| `@PostConstruct` | After DI on THIS bean | Self-initialization |
| `SmartInitializingSingleton` | After ALL singletons init | Cross-bean init |
| `ApplicationReadyEvent` | After full startup (runners done) | External integrations |
| `CommandLineRunner` | After context refresh | Startup tasks |

---

## 40. How does component scanning work?

**Answer:**
`@ComponentScan` (included in `@SpringBootApplication`) scans packages for classes with stereotype annotations.

```java
@SpringBootApplication
// Equivalent to:
// @Configuration
// @EnableAutoConfiguration
// @ComponentScan(basePackages = "com.myapp")  ← package of this class

// Customize scanning:
@ComponentScan(
    basePackages = "com.myapp",
    includeFilters = @Filter(type = FilterType.ANNOTATION, classes = MyCustomAnnotation.class),
    excludeFilters = @Filter(type = FilterType.REGEX, pattern = ".*Test.*"),
    useDefaultFilters = false  // disable @Component/@Service etc. scanning
)
```

**What `useDefaultFilters = true` (default) scans:**
- `@Component` and all derived annotations
- JSR-250 `@ManagedBean`
- JSR-330 `@Named`

> **Trap:** If your `@SpringBootApplication` is in `com.myapp`, only `com.myapp.*` is scanned. A bean in `com.other` is invisible unless you explicitly add `scanBasePackages`.

---

## 41. What are the differences between JSR-330 (`@Inject`) and Spring (`@Autowired`)?

**Answer:**

| Feature | `@Autowired` (Spring) | `@Inject` (JSR-330) |
|---------|-----------------------|---------------------|
| Package | `org.springframework.beans.factory.annotation` | `javax.inject` / `jakarta.inject` |
| Required flag | `@Autowired(required = false)` | No equivalent (use `Optional<T>` or `@Nullable`) |
| Qualifier | `@Qualifier("name")` | `@Named("name")` |
| Primary bean | `@Primary` | No equivalent |
| Lazy | `@Lazy` | No equivalent |
| Provider | `ObjectProvider<T>` | `Provider<T>` |

```java
// JSR-330 style
@Named
public class UserService {
    @Inject
    private UserRepository repo;

    @Inject
    public UserService(@Named("primary") DataSource ds) { }
}

// Spring style (preferred in Spring projects)
@Service
public class UserService {
    @Autowired
    private UserRepository repo;

    public UserService(@Qualifier("primary") DataSource ds) { }
}
```

---

## 42. How does `@Autowired` work with `Optional`, `Map`, and `List`?

**Answer:**

```java
@Service
public class PluginService {

    // Optional — no exception if bean missing
    @Autowired
    private Optional<CacheService> cacheService;

    // List — all beans of this type, ordered by @Order
    @Autowired
    private List<Plugin> plugins;

    // Map — key=bean name, value=bean instance
    @Autowired
    private Map<String, Plugin> pluginMap;

    public void init() {
        cacheService.ifPresent(CacheService::warmUp);

        plugins.forEach(Plugin::activate);  // [PluginA, PluginB, PluginC]

        Plugin specific = pluginMap.get("analyticsPlugin");
    }
}

@Component
@Order(1)
public class PluginA implements Plugin { }

@Component
@Order(2)
public class PluginB implements Plugin { }
```

---

## 43. What is `@Lookup` method injection?

**Answer:**
`@Lookup` lets Spring override a method to return a new bean from the container — useful for injecting prototype beans into singletons.

```java
@Component
public abstract class RequestProcessor {

    // Spring generates subclass overriding this method
    @Lookup
    protected abstract RequestContext createContext();

    public void process(Request req) {
        RequestContext ctx = createContext();  // NEW prototype each time
        ctx.handle(req);
    }
}

@Component
@Scope("prototype")
public class RequestContext {
    // stateful, per-request
}
```

**How it works:** Spring uses CGLIB to create a subclass of `RequestProcessor` that overrides `createContext()` to call `applicationContext.getBean(RequestContext.class)`.

> **Constraint:** The class must be non-final and the method must be non-private, non-final. Class can be abstract or concrete.

---

## 44. What is `@ConfigurationProperties` and how does it differ from `@Value`?

**Answer:**

| Aspect | `@Value` | `@ConfigurationProperties` |
|--------|----------|---------------------------|
| Binding | Single value | Entire prefix-based group |
| Type safety | Limited | Full (validated, typed) |
| SpEL support | ✅ | ❌ |
| Relaxed binding | ❌ | ✅ (`my-prop` = `myProp` = `MY_PROP`) |
| Validation | Manual | `@Validated` + JSR-303 |
| IDE support | Limited | Full auto-complete |

```java
// application.yml
// payment:
//   gateway:
//     url: https://api.stripe.com
//     timeout: 5000
//     retries: 3
//     enabled: true

@Component
@ConfigurationProperties(prefix = "payment.gateway")
@Validated
public class PaymentGatewayProperties {

    @NotBlank
    private String url;

    @Min(1000)
    private int timeout = 3000;  // default

    private int retries = 1;

    private boolean enabled = true;

    // getters and setters
}

// Usage
@Service
public class PaymentService {
    private final PaymentGatewayProperties props;

    public PaymentService(PaymentGatewayProperties props) {
        this.props = props;
        // props.getUrl() → "https://api.stripe.com"
    }
}
```

> Enable: `@EnableConfigurationProperties(PaymentGatewayProperties.class)` or just use `@Component` on the properties class.

---

## 45. What is the difference between `@Bean(initMethod)` and `@PostConstruct`?

**Answer:**

| Aspect | `@PostConstruct` | `@Bean(initMethod = "init")` |
|--------|-------------------|------------------------------|
| Where declared | On the method in the bean class | In `@Configuration` on `@Bean` |
| Standard | JSR-250 | Spring-specific |
| Access to bean internals | ✅ (same class) | ❌ (external config) |
| Use case | Self-managed beans (`@Component`) | Third-party classes you can't annotate |
| Multiple methods | One per class | One per `@Bean` |

```java
// @PostConstruct — for your own classes
@Component
public class CacheService {
    @PostConstruct
    public void warmUp() {
        // load cache data
    }
}

// @Bean(initMethod) — for third-party classes
@Configuration
public class AppConfig {
    @Bean(initMethod = "start", destroyMethod = "shutdown")
    public ThirdPartyClient client() {
        return new ThirdPartyClient();  // can't annotate this class
    }
}
```

**Execution order if both present:**
```
1. @PostConstruct
2. InitializingBean.afterPropertiesSet()
3. Custom init-method
```

---

## 46. How do you handle "Bean not found at runtime" when using `@ConditionalOnMissingBean`?

**Answer:**
This often happens when auto-configuration defines a bean conditionally, and your custom bean definition order conflicts.

```java
// Spring Boot auto-config (in spring-boot-autoconfigure)
@Configuration
@ConditionalOnClass(DataSource.class)
public class DataSourceAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public DataSource dataSource() {
        return createEmbeddedDataSource();  // H2 fallback
    }
}

// Your config — MUST be processed BEFORE auto-config
@Configuration
public class MyConfig {

    @Bean
    public DataSource dataSource() {
        return new HikariDataSource();  // your custom DS
    }
}
// If processed first → auto-config sees existing bean → skips its definition ✅
// If processed AFTER → auto-config creates its bean → yours fails as duplicate ❌
```

**Debugging:**
```properties
# Add to application.properties
debug=true
# Shows CONDITIONS EVALUATION REPORT at startup
```

```
============================
CONDITIONS EVALUATION REPORT
============================

Positive matches:
-----------------
   DataSourceAutoConfiguration matched:
      - @ConditionalOnClass found required class 'javax.sql.DataSource'

Negative matches:
-----------------
   DataSourceAutoConfiguration.Hikari:
      - @ConditionalOnMissingBean found existing bean 'dataSource'
```

---

## 47. Quick-fire: Common annotations cheat sheet

**Answer:**

| Annotation | Purpose |
|------------|---------|
| `@Component` | Generic bean |
| `@Service` | Service layer bean |
| `@Repository` | DAO + exception translation |
| `@Controller` | Web MVC controller |
| `@RestController` | `@Controller` + `@ResponseBody` |
| `@Configuration` | Java config (CGLIB proxied) |
| `@Bean` | Method-level bean definition |
| `@Autowired` | Dependency injection |
| `@Primary` | Default bean when multiple exist |
| `@Qualifier` | Bean disambiguation |
| `@Lazy` | Defer bean creation |
| `@Scope("prototype")` | New instance per injection |
| `@PostConstruct` | Init callback |
| `@PreDestroy` | Destroy callback |
| `@DependsOn` | Force creation order |
| `@Conditional` | Conditional registration |
| `@Profile` | Environment-specific bean |
| `@Value` | Property/SpEL injection |
| `@PropertySource` | Load external properties |
| `@ConfigurationProperties` | Type-safe config binding |
| `@Import` | Import config classes |
| `@ComponentScan` | Package scanning config |
| `@EventListener` | Handle application events |
| `@Async` | Async method execution |
| `@Scheduled` | Scheduled task |
| `@EnableCaching` | Enable cache abstraction |
| `@Cacheable` | Cache method result |
| `@Transactional` | Declarative transactions |
| `@Aspect` | AOP aspect class |
| `@Before/@After/@Around` | AOP advice types |

---

## 48. Scenario: "My `@Transactional` is not rolling back on exception"

**Answer:**

**Root causes & fixes:**

```java
// ❌ Cause 1: Checked exception (default only rolls back on RuntimeException)
@Transactional
public void process() throws IOException {
    throw new IOException("fail");  // NOT rolled back by default!
}

// ✅ Fix:
@Transactional(rollbackFor = Exception.class)
public void process() throws IOException { }

// ❌ Cause 2: Exception caught inside method
@Transactional
public void process() {
    try {
        riskyOperation();
    } catch (Exception e) {
        log.error("Error", e);  // swallowed → Spring sees no exception → no rollback
    }
}

// ✅ Fix: Re-throw or manually mark rollback
@Transactional
public void process() {
    try {
        riskyOperation();
    } catch (Exception e) {
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        throw new ServiceException(e);
    }
}

// ❌ Cause 3: Self-invocation
@Service
public class OrderService {
    public void outer() {
        inner();  // bypasses proxy → no transaction!
    }

    @Transactional
    public void inner() { }
}

// ❌ Cause 4: Private method (proxy can't intercept)
@Transactional
private void save() { }  // SILENTLY IGNORED
```

---

## 49. Scenario: Prototype bean `@PreDestroy` never called — why?

**Answer:**
Spring does **not** manage the full lifecycle of prototype beans. The container creates the bean and hands it off — after that, it's out of Spring's control.

```java
@Component
@Scope("prototype")
public class TempWorker {

    @PreDestroy
    public void cleanup() {
        // ❌ NEVER CALLED by Spring for prototype beans!
    }
}
```

**Why?** Spring doesn't track prototype instances after creation. There could be thousands of instances — tracking them would cause memory leaks.

**Workarounds:**
1. Implement `DisposableBean` and call `destroy()` manually
2. Use a custom `BeanPostProcessor` with destroy tracking
3. Use `@Scope(value = "prototype", proxyMode = ScopedProxyMode.TARGET_CLASS)` with request scope instead

---

## 50. Summary: Golden rules of Spring DI

**Answer:**

1. **Prefer constructor injection** — immutable, testable, fail-fast
2. **Program to interfaces** — decouple from implementations
3. **One @Primary per type** — provide a sensible default
4. **Use @Qualifier for specifics** — explicit beats implicit
5. **Never rely on field injection in libraries** — untestable
6. **Avoid circular dependencies** — redesign if you hit them
7. **Use ApplicationReadyEvent over @PostConstruct** — for cross-bean init
8. **Prototype in singleton? Use ObjectProvider/@Lookup** — avoid stale references
9. **Don't call @Transactional methods on `this`** — self-invocation trap
10. **Keep beans stateless (singletons)** — thread safety by design

```java
// Clean Spring service template
@Service
public class OrderService {

    private final OrderRepository orderRepo;
    private final PaymentGateway paymentGateway;
    private final ApplicationEventPublisher events;

    // Constructor injection, no @Autowired needed (single constructor)
    public OrderService(OrderRepository orderRepo,
                        PaymentGateway paymentGateway,
                        ApplicationEventPublisher events) {
        this.orderRepo = orderRepo;
        this.paymentGateway = paymentGateway;
        this.events = events;
    }

    @Transactional
    public Order placeOrder(OrderRequest request) {
        Order order = orderRepo.save(new Order(request));
        paymentGateway.charge(order.getTotal());
        events.publishEvent(new OrderPlacedEvent(order));
        return order;
    }
}
```

---

> **End of Spring Core & DI Deep Dive — 50 Q&A**
