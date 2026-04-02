# Chapter 18: Spring & Hibernate Introduction — IoC, DI & ORM Basics

---

## Part 1: Theory Q&A (25 Questions)

---

### Q1. What is Inversion of Control (IoC)?

**Answer:**
IoC is a design principle where the control of object creation and dependency management is transferred from the application code to a framework/container.

Without IoC (tight coupling):
```java
public class OrderService {
    private PaymentService paymentService = new PaymentService(); // YOU create it
}
```

With IoC (Spring manages it):
```java
public class OrderService {
    private final PaymentService paymentService;

    public OrderService(PaymentService paymentService) { // CONTAINER injects it
        this.paymentService = paymentService;
    }
}
```

| Aspect            | Without IoC             | With IoC                    |
|--------------------|-------------------------|-----------------------------|
| Object creation    | Developer               | Container                   |
| Coupling           | Tight                   | Loose                       |
| Testability        | Hard (need real objects) | Easy (inject mocks)         |
| Flexibility        | Low                     | High (swap implementations) |

> **Trap:** IoC is the *principle*; DI is one *implementation* of IoC. They are not synonyms.

---

### Q2. What are the three types of Dependency Injection? Which does Spring recommend?

**Answer:**

| Type               | Mechanism                     | Spring Recommendation |
|--------------------|-------------------------------|-----------------------|
| Constructor        | Via constructor parameters    | **Recommended**       |
| Setter             | Via setter methods            | For optional deps     |
| Field              | Via `@Autowired` on field     | **Discouraged**       |

```java
// Constructor Injection (recommended)
@Service
public class OrderService {
    private final PaymentService paymentService;

    public OrderService(PaymentService paymentService) { // @Autowired optional if single constructor
        this.paymentService = paymentService;
    }
}

// Setter Injection
@Service
public class OrderService {
    private PaymentService paymentService;

    @Autowired
    public void setPaymentService(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
}

// Field Injection (discouraged)
@Service
public class OrderService {
    @Autowired
    private PaymentService paymentService;
}
```

Why constructor injection is preferred:
- Fields can be `final` → immutable, thread-safe
- Dependencies are explicit — no hidden surprises
- Enables easy unit testing without a Spring context
- Fails fast at startup if a dependency is missing

> **Trap:** Field injection compiles and works fine but makes it impossible to instantiate the class without reflection, breaking plain unit tests.

---

### Q3. What is the difference between BeanFactory and ApplicationContext?

**Answer:**

| Feature                    | BeanFactory                    | ApplicationContext                      |
|----------------------------|--------------------------------|-----------------------------------------|
| Bean instantiation         | Lazy (on first `getBean()`)    | Eager (at startup by default)           |
| Event publishing           | No                             | Yes (`ApplicationEvent`)                |
| AOP support                | Basic                          | Full                                    |
| Internationalization (i18n)| No                             | Yes (`MessageSource`)                   |
| Environment/Profiles       | No                             | Yes                                     |
| Annotation support         | Limited                        | Full (`@Autowired`, `@Value`, etc.)     |

`ApplicationContext` extends `BeanFactory` and is what you use 99% of the time.

Common implementations:
- `AnnotationConfigApplicationContext` — Java config classes
- `ClassPathXmlApplicationContext` — XML config
- `GenericWebApplicationContext` — Spring MVC / Boot web apps

> **Trap:** "BeanFactory is lightweight so use it in production" — wrong. `ApplicationContext` is the standard. BeanFactory is mainly for constrained environments or framework internals.

---

### Q4. What are the bean scopes in Spring?

**Answer:**

| Scope         | Description                                        | Default? |
|---------------|----------------------------------------------------|----------|
| `singleton`   | One instance per Spring IoC container               | **Yes**  |
| `prototype`   | New instance every time the bean is requested       | No       |
| `request`     | One instance per HTTP request (web only)            | No       |
| `session`     | One instance per HTTP session (web only)            | No       |
| `application` | One instance per `ServletContext` (web only)        | No       |

```java
@Component
@Scope("prototype")
public class ShoppingCart {
    private List<Item> items = new ArrayList<>();
}
```

> **Trap:** Singleton is **per container**, not per JVM. Two `ApplicationContext` instances = two singleton instances.

> **Trap:** Injecting a prototype-scoped bean into a singleton gives you effectively one instance. The prototype is resolved once at singleton creation time. (See Scenario S2.)

---

### Q5. Describe the Spring bean lifecycle.

**Answer:**

```
Container starts
    ↓
Bean instantiated (constructor)
    ↓
Dependencies injected (setter / field)
    ↓
BeanNameAware.setBeanName()
    ↓
BeanFactoryAware.setBeanFactory()
    ↓
ApplicationContextAware.setApplicationContext()
    ↓
BeanPostProcessor.postProcessBeforeInitialization()
    ↓
@PostConstruct / InitializingBean.afterPropertiesSet() / init-method
    ↓
BeanPostProcessor.postProcessAfterInitialization()
    ↓
Bean ready for use
    ↓
@PreDestroy / DisposableBean.destroy() / destroy-method
    ↓
Container shuts down
```

```java
@Component
public class CacheManager {

    @PostConstruct
    public void init() {
        System.out.println("Cache warmed up");
    }

    @PreDestroy
    public void cleanup() {
        System.out.println("Cache cleared");
    }
}
```

> **Trap:** `@PreDestroy` is NOT called for prototype-scoped beans. Spring doesn't manage the full lifecycle of prototypes — it creates and hands them off. (See Scenario S3.)

---

### Q6. How does auto-wiring work in Spring?

**Answer:**

Spring resolves dependencies automatically using these strategies:

| Mode        | Description                                        |
|-------------|-----------------------------------------------------|
| `byType`    | Match by bean type (default for `@Autowired`)       |
| `byName`    | Match by bean name (use `@Qualifier`)               |
| `constructor`| Match constructor args by type                     |
| `no`        | Disabled (explicit wiring only)                     |

```java
public interface NotificationService { void send(String msg); }

@Service
public class EmailNotification implements NotificationService { ... }

@Service
public class SmsNotification implements NotificationService { ... }

@Service
public class AlertService {
    private final NotificationService notificationService;

    // Ambiguous! Two beans of type NotificationService exist.
    // Fix: use @Qualifier
    public AlertService(@Qualifier("emailNotification") NotificationService ns) {
        this.notificationService = ns;
    }
}
```

Resolution order when multiple candidates exist:
1. `@Primary` annotated bean wins
2. `@Qualifier("name")` narrows selection
3. Parameter name matching (if enabled)

> **Trap:** If you have two implementations and no `@Qualifier` or `@Primary`, you get `NoUniqueBeanDefinitionException` at startup, not at runtime.

---

### Q7. What are @Component, @Service, @Repository, and @Controller?

**Answer:**

All four are **stereotype annotations** that mark a class as a Spring-managed bean. They are all specializations of `@Component`.

| Annotation    | Layer            | Extra Behavior                                           |
|---------------|------------------|----------------------------------------------------------|
| `@Component`  | Generic          | Base annotation; detected by component scanning          |
| `@Service`    | Business/Service | Semantic only — no extra behavior (documentation intent) |
| `@Repository` | DAO/Persistence  | Translates persistence exceptions to `DataAccessException` |
| `@Controller` | Web/Presentation | Marks class as Spring MVC controller; enables `@RequestMapping` |

```java
@Repository
public class UserDao {
    // PersistenceExceptionTranslationPostProcessor converts
    // JPA/Hibernate exceptions → Spring DataAccessException
}
```

> **Trap:** `@Service` does NOT add transactional behavior. You still need `@Transactional` explicitly.

---

### Q8. What is the difference between @Configuration/@Bean and @Component?

**Answer:**

| Feature          | `@Component`                        | `@Configuration` + `@Bean`                 |
|------------------|--------------------------------------|---------------------------------------------|
| Discovery        | Component scanning                   | Explicit method-level declaration           |
| Use case         | Your own classes                     | Third-party classes you can't annotate      |
| Inter-bean refs  | N/A                                  | Full CGLIB proxying ensures singleton scope |

```java
@Configuration
public class AppConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }
}
```

> **Trap:** If you use `@Bean` inside a plain `@Component` class instead of `@Configuration`, inter-bean method calls create new instances each time (no CGLIB proxy). This is called "lite" mode.

```java
@Configuration
public class Config {
    @Bean
    public A a() { return new A(b()); }

    @Bean
    public B b() { return new B(); }
    // b() is called once — CGLIB proxy intercepts the second call and returns the singleton
}
```

---

### Q9. What are Spring Profiles and when do you use them?

**Answer:**

Profiles let you register beans conditionally based on the active environment.

```java
@Configuration
@Profile("dev")
public class DevDataSourceConfig {
    @Bean
    public DataSource dataSource() {
        return new EmbeddedDatabaseBuilder()
            .setType(EmbeddedDatabaseType.H2)
            .build();
    }
}

@Configuration
@Profile("prod")
public class ProdDataSourceConfig {
    @Bean
    public DataSource dataSource() {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl("jdbc:postgresql://prod-db:5432/myapp");
        return ds;
    }
}
```

Activating profiles:
```properties
# application.properties
spring.profiles.active=dev

# or JVM arg
-Dspring.profiles.active=prod

# or environment variable
SPRING_PROFILES_ACTIVE=prod
```

> **Trap:** A bean with NO `@Profile` annotation is active in ALL profiles. It's not "no profile = default profile."

---

### Q10. What is ORM and why do we need it?

**Answer:**

ORM (Object-Relational Mapping) bridges the gap between object-oriented Java classes and relational database tables.

| Without ORM (raw JDBC)                        | With ORM (JPA/Hibernate)              |
|-----------------------------------------------|---------------------------------------|
| Write SQL manually                            | Map objects to tables via annotations |
| Manual `ResultSet` → object conversion        | Automatic mapping                     |
| Connection/transaction management by hand     | Managed by framework                  |
| Database-specific SQL                         | Database-agnostic JPQL/HQL            |

```java
// Without ORM
String sql = "SELECT id, name, email FROM users WHERE id = ?";
PreparedStatement ps = conn.prepareStatement(sql);
ps.setLong(1, userId);
ResultSet rs = ps.executeQuery();
User user = new User(rs.getLong("id"), rs.getString("name"), rs.getString("email"));

// With JPA
User user = entityManager.find(User.class, userId);
```

> **Trap:** ORM is not a silver bullet. Complex reporting queries, bulk operations, and high-performance batch jobs often still need native SQL.

---

### Q11. What is the difference between JPA and Hibernate?

**Answer:**

| Aspect    | JPA                                  | Hibernate                                   |
|-----------|--------------------------------------|----------------------------------------------|
| Type      | Specification (interface)            | Implementation (library)                     |
| Package   | `javax.persistence` / `jakarta.persistence` | `org.hibernate`                       |
| Defines   | Annotations, EntityManager API       | Session, Criteria, caching, custom types     |
| Portable  | Yes (switch to EclipseLink, etc.)    | Vendor-locked (Hibernate-specific features)  |

Think of JPA as JDBC for ORM: an API contract. Hibernate is like MySQL Connector — a concrete implementation.

```java
// JPA (portable)
@PersistenceContext
private EntityManager entityManager;

// Hibernate (vendor-specific)
Session session = entityManager.unwrap(Session.class);
```

> **Trap:** Spring Boot uses Hibernate as the default JPA provider. You're almost always using Hibernate underneath, even if you code to the JPA API.

---

### Q12. What are the four JPA entity states?

**Answer:**

```
        new()          persist()         detach()/close()
  [NEW] ----→ [TRANSIENT] ----→ [PERSISTENT] ----→ [DETACHED]
                                      ↓ remove()
                                 [REMOVED]
```

| State       | In persistence context? | Has DB row? | Changes tracked? |
|-------------|-------------------------|-------------|------------------|
| Transient   | No                      | No          | No               |
| Persistent  | Yes                     | Yes (or pending) | Yes (dirty checking) |
| Detached    | No                      | Yes         | No               |
| Removed     | Yes                     | Pending DELETE | N/A            |

```java
User user = new User("Alice");        // TRANSIENT
entityManager.persist(user);           // PERSISTENT — INSERT scheduled
user.setEmail("alice@example.com");    // Dirty checking — UPDATE scheduled automatically
entityManager.detach(user);            // DETACHED — changes no longer tracked
user.setName("Bob");                   // NOT tracked — won't reach DB
entityManager.merge(user);             // Re-attaches — changes synced
entityManager.remove(user);            // REMOVED — DELETE scheduled
```

> **Trap:** `merge()` returns a NEW managed entity. The original object remains detached.

```java
User detached = ...;
User managed = entityManager.merge(detached);
// detached != managed  — use `managed` going forward!
```

---

### Q13. What is the difference between Session (Hibernate) and EntityManager (JPA)?

**Answer:**

| Feature               | Session (Hibernate)                   | EntityManager (JPA)         |
|------------------------|----------------------------------------|-----------------------------|
| API                   | `org.hibernate.Session`                | `jakarta.persistence.EntityManager` |
| Save                  | `save()`, `saveOrUpdate()`, `persist()`| `persist()`, `merge()`      |
| Query                 | HQL, Criteria (legacy + JPA)           | JPQL, Criteria API          |
| Get by ID             | `get()` (eager), `load()` (lazy proxy) | `find()` (eager), `getReference()` (lazy) |
| Flush modes           | AUTO, ALWAYS, COMMIT, MANUAL           | AUTO, COMMIT                |

```java
// JPA
User user = entityManager.find(User.class, 1L);

// Hibernate
Session session = entityManager.unwrap(Session.class);
User user = session.get(User.class, 1L);
```

> **Trap:** `Session.load()` / `EntityManager.getReference()` returns a proxy. Accessing it after session close throws `LazyInitializationException`.

---

### Q14. What is the difference between Lazy and Eager loading?

**Answer:**

| Strategy   | When data is fetched       | Annotation default               |
|------------|----------------------------|----------------------------------|
| `LAZY`     | On first access of property| `@OneToMany`, `@ManyToMany`      |
| `EAGER`    | Immediately with parent    | `@ManyToOne`, `@OneToOne`        |

```java
@Entity
public class Department {
    @OneToMany(mappedBy = "department", fetch = FetchType.LAZY) // default anyway
    private List<Employee> employees;
}

// employees NOT loaded when department is fetched
Department dept = entityManager.find(Department.class, 1L);

// employees loaded HERE (triggers a separate SQL query)
dept.getEmployees().size();
```

> **Trap:** Lazy loading only works within an open persistence context (Session/EntityManager). Access outside → `LazyInitializationException`. (See Scenario S7.)

> **Trap:** `FetchType.EAGER` on `@OneToMany` is almost always a mistake. It causes N+1 queries and loads entire object graphs.

---

### Q15. What is the N+1 query problem?

**Answer:**

When loading N parent entities, each parent's lazy collection triggers 1 additional query = **N+1 total queries**.

```java
// 1 query: SELECT * FROM department
List<Department> depts = entityManager.createQuery("FROM Department", Department.class).getResultList();

// N queries: SELECT * FROM employee WHERE dept_id = ?  (for each dept)
for (Department d : depts) {
    System.out.println(d.getEmployees().size());
}
```

**Solutions:**

```java
// 1. JOIN FETCH (JPQL)
"SELECT d FROM Department d JOIN FETCH d.employees"

// 2. @EntityGraph
@EntityGraph(attributePaths = {"employees"})
List<Department> findAll();

// 3. @BatchSize (Hibernate)
@OneToMany
@BatchSize(size = 20)
private List<Employee> employees;
// Fetches employees in batches of 20 instead of one-by-one
```

> **Trap:** `JOIN FETCH` with pagination (`setMaxResults`) doesn't limit in SQL — Hibernate fetches ALL rows and paginates in memory with a warning: "HHH90003004: firstResult/maxResults specified with collection fetch."

---

### Q16. What is the Hibernate first-level and second-level cache?

**Answer:**

| Feature         | First-Level Cache (L1)             | Second-Level Cache (L2)                |
|-----------------|-------------------------------------|----------------------------------------|
| Scope           | Session / EntityManager             | SessionFactory / across sessions       |
| Enabled         | Always (cannot disable)             | Opt-in (needs config + provider)       |
| Lifetime        | Until session closes                | Configurable TTL                       |
| Shared          | No (per session)                    | Yes (across sessions)                  |
| Provider        | Built-in                            | EhCache, Infinispan, Hazelcast, etc.   |

```java
// L1 cache: second find() hits cache, not DB
User u1 = session.find(User.class, 1L); // SQL fired
User u2 = session.find(User.class, 1L); // NO SQL — L1 cache hit
assert u1 == u2; // same reference

// L2 cache setup
@Entity
@Cacheable
@org.hibernate.annotations.Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Country { ... }
```

> **Trap:** L1 cache is identity-scoped. If you run a JPQL/HQL query, it bypasses L1 cache and hits the DB (unless query cache is enabled separately).

---

### Q17. What are HQL, JPQL, and the Criteria API?

**Answer:**

| Query Type    | Standard     | Entity-based? | Type-safe? |
|---------------|-------------|---------------|------------|
| HQL           | Hibernate   | Yes           | No         |
| JPQL          | JPA         | Yes           | No         |
| Criteria API  | JPA 2.0+    | Yes           | Yes (with metamodel) |

```java
// JPQL
List<User> users = entityManager
    .createQuery("SELECT u FROM User u WHERE u.email LIKE :pattern", User.class)
    .setParameter("pattern", "%@gmail.com")
    .getResultList();

// Criteria API (type-safe)
CriteriaBuilder cb = entityManager.getCriteriaBuilder();
CriteriaQuery<User> cq = cb.createQuery(User.class);
Root<User> root = cq.from(User.class);
cq.where(cb.like(root.get("email"), "%@gmail.com"));
List<User> users = entityManager.createQuery(cq).getResultList();
```

> **Trap:** JPQL/HQL operate on **entities and fields**, not tables and columns. `SELECT u FROM User u`, not `SELECT * FROM users`.

---

### Q18. What are the key JPA entity annotations?

**Answer:**

```java
@Entity                          // Marks class as JPA entity
@Table(name = "users")           // Maps to specific table name
public class User {

    @Id                           // Primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Auto-increment
    private Long id;

    @Column(name = "user_name", nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)  // Store enum as string, not ordinal
    private Role role;

    @Temporal(TemporalType.TIMESTAMP) // For java.util.Date
    private Date createdAt;

    @Transient                    // NOT persisted to DB
    private String tempToken;

    @Lob                          // Large object (CLOB/BLOB)
    private String biography;
}
```

> **Trap:** `@GeneratedValue(strategy = GenerationType.AUTO)` may use TABLE strategy on some databases, which is slow. Prefer `IDENTITY` (MySQL/Postgres auto-increment) or `SEQUENCE` (Oracle/Postgres).

> **Trap:** `@Enumerated` defaults to `EnumType.ORDINAL`. If you reorder enum constants, existing DB data becomes incorrect. Always use `EnumType.STRING`.

---

### Q19. Explain JPA relationship annotations.

**Answer:**

| Annotation     | Cardinality | Example                         |
|----------------|-------------|----------------------------------|
| `@OneToOne`    | 1:1         | User ↔ Profile                  |
| `@OneToMany`   | 1:N         | Department → List\<Employee>    |
| `@ManyToOne`   | N:1         | Employee → Department           |
| `@ManyToMany`  | M:N         | Student ↔ Course                |

```java
@Entity
public class Department {
    @OneToMany(mappedBy = "department", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Employee> employees = new ArrayList<>();
}

@Entity
public class Employee {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
}
```

**Bidirectional relationship setup:**
```java
// Always sync both sides
public void addEmployee(Employee emp) {
    employees.add(emp);
    emp.setDepartment(this);
}
```

> **Trap:** `mappedBy` goes on the **non-owning** side (the side that does NOT have the foreign key column). If you put `@JoinColumn` on both sides, you get duplicate foreign keys.

> **Trap:** `@ManyToOne` defaults to `FetchType.EAGER`. Always override to `LAZY` to avoid unnecessary joins.

---

### Q20. What are JPA cascade types?

**Answer:**

| Cascade Type     | Effect                                              |
|------------------|------------------------------------------------------|
| `PERSIST`        | `persist()` parent → also persists children          |
| `MERGE`          | `merge()` parent → also merges children              |
| `REMOVE`         | `remove()` parent → also removes children            |
| `REFRESH`        | `refresh()` parent → also refreshes children         |
| `DETACH`         | `detach()` parent → also detaches children           |
| `ALL`            | All of the above                                     |

```java
@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
private List<OrderItem> items;
```

`orphanRemoval = true`: if you remove an item from the `items` list, JPA deletes the row from DB.

```java
order.getItems().remove(0); // Triggers DELETE in DB
```

> **Trap:** `CascadeType.REMOVE` on `@ManyToMany` is dangerous. Removing one Student could delete shared Course entities that other students reference. Use `PERSIST` and `MERGE` only for `@ManyToMany`.

---

### Q21. What does @Transactional do?

**Answer:**

`@Transactional` wraps the annotated method in a database transaction. Spring creates a proxy that:
1. Opens a transaction before the method
2. Commits on successful return
3. Rolls back on `RuntimeException` (unchecked) by default

```java
@Service
public class TransferService {

    @Transactional
    public void transfer(Long fromId, Long toId, BigDecimal amount) {
        Account from = accountRepo.findById(fromId).orElseThrow();
        Account to = accountRepo.findById(toId).orElseThrow();
        from.debit(amount);
        to.credit(amount);
        // If any exception here → both changes rolled back
    }
}
```

Key attributes:
```java
@Transactional(
    propagation = Propagation.REQUIRED,       // default: join existing or create new
    isolation = Isolation.READ_COMMITTED,      // default: DB default
    readOnly = false,                          // hint for optimization
    rollbackFor = Exception.class,             // rollback on checked exceptions too
    timeout = 30                               // seconds
)
```

> **Trap:** `@Transactional` on a **private** method does nothing. Spring's proxy cannot intercept private methods. (See Scenario S6.)

> **Trap:** Calling a `@Transactional` method from **within the same class** bypasses the proxy — no transaction is created. This is the "self-invocation" problem.

---

### Q22. What is Spring Data JPA and what are its repository types?

**Answer:**

Spring Data JPA eliminates boilerplate DAO code by generating implementations from interfaces.

```
Repository (marker)
  └── CrudRepository (CRUD ops)
       └── ListCrudRepository
       └── PagingAndSortingRepository (+ pagination, sorting)
            └── JpaRepository (+ flush, batch, example queries)
```

```java
public interface UserRepository extends JpaRepository<User, Long> {

    // Derived query — Spring generates SQL from method name
    List<User> findByEmailContaining(String fragment);

    // Custom JPQL
    @Query("SELECT u FROM User u WHERE u.role = :role AND u.active = true")
    List<User> findActiveByRole(@Param("role") Role role);

    // Native SQL
    @Query(value = "SELECT * FROM users WHERE created_at > :since", nativeQuery = true)
    List<User> findRecentUsers(@Param("since") LocalDate since);
}
```

> **Trap:** Spring Data method names are parsed literally. `findByNameOrEmail(String name, String email)` works; `findByNameOrEmail(String value)` does NOT — it expects two parameters.

---

### Q23. What are Spring bean auto-detection and component scanning?

**Answer:**

`@ComponentScan` tells Spring which packages to scan for `@Component` (and its specializations).

```java
@SpringBootApplication // includes @ComponentScan on same package + sub-packages
public class MyApp { ... }
```

```java
// Explicit scan
@Configuration
@ComponentScan(basePackages = {"com.myapp.service", "com.myapp.repository"})
public class AppConfig { }
```

> **Trap:** If your `@Service` or `@Repository` class is in a package OUTSIDE the base package of `@SpringBootApplication`, it won't be detected. You'll get `NoSuchBeanDefinitionException`.

---

### Q24. How does @Value work for injecting properties?

**Answer:**

```java
@Component
public class MailService {

    @Value("${mail.smtp.host}")           // from application.properties
    private String smtpHost;

    @Value("${mail.smtp.port:587}")       // with default value
    private int smtpPort;

    @Value("#{2 * T(Math).PI}")           // SpEL expression
    private double twoPi;
}
```

```properties
# application.properties
mail.smtp.host=smtp.gmail.com
mail.smtp.port=465
```

> **Trap:** `@Value` is resolved at bean creation time. If you use it on a prototype bean, the value is fixed at creation — it doesn't re-read properties.

> **Trap:** Missing property without a default causes `BeanCreationException`. Always provide defaults for optional properties: `${key:default}`.

---

### Q25. What is the difference between `save()` and `persist()` in JPA/Hibernate?

**Answer:**

| Method             | API       | Returns           | Transient entity | Detached entity      |
|--------------------|-----------|-------------------|------------------|----------------------|
| `persist()`        | JPA       | `void`            | Makes persistent  | Throws exception     |
| `save()` (Hibernate)| Hibernate| Generated ID      | Makes persistent  | Throws exception     |
| `merge()`          | JPA       | Managed copy      | Inserts new row   | Re-attaches (copy)   |
| `saveOrUpdate()`   | Hibernate | `void`            | Persists          | Re-attaches (same obj)|

Spring Data JPA's `repository.save()`:
```java
// Under the hood:
public <S extends T> S save(S entity) {
    if (entityInformation.isNew(entity)) {
        entityManager.persist(entity);
        return entity;
    } else {
        return entityManager.merge(entity);
    }
}
```

> **Trap:** `merge()` returns a **new** managed instance. The original object is still detached. If you continue modifying the original, changes are lost.

---

## Part 2: Scenario-Based Q&A (20 Scenarios)

---

### S1. NullPointerException with @Autowired

**Scenario:** A developer creates a service and uses `@Autowired` but gets NPE.

```java
@Service
public class OrderService {
    @Autowired
    private PaymentService paymentService;
}

// In a controller:
public class OrderController {
    public void processOrder() {
        OrderService service = new OrderService(); // ← BUG
        service.process(); // NPE! paymentService is null
    }
}
```

**Answer:**
The developer created `OrderService` with `new` instead of letting Spring inject it. When you use `new`, Spring has no involvement — `@Autowired` fields remain `null`.

**Fix:**
```java
@RestController
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) { // Spring injects it
        this.orderService = orderService;
    }

    public void processOrder() {
        orderService.process(); // Works — paymentService is injected
    }
}
```

> **Follow-up Trap:** "Can I use `@Autowired` on a class that's not a Spring bean?" — No. The class must be managed by Spring (`@Component`, `@Service`, etc.) for injection to work.

> **Follow-up Trap:** "What if I need to create an object with `new` but still want injection?" — Use `ObjectFactory<T>`, `Provider<T>`, or `ApplicationContext.getBean()`.

---

### S2. Singleton Bean Holding a Prototype Bean

**Scenario:** A singleton service injects a prototype-scoped bean, but every request gets the same instance.

```java
@Component
@Scope("prototype")
public class ShoppingCart {
    private List<String> items = new ArrayList<>();
    public void addItem(String item) { items.add(item); }
    public List<String> getItems() { return items; }
}

@Service // singleton by default
public class ShoppingService {
    @Autowired
    private ShoppingCart cart; // injected ONCE at singleton creation

    public void addToCart(String item) {
        cart.addItem(item); // same cart for ALL users!
    }
}
```

**Answer:**
The prototype bean is resolved once when the singleton is created. After that, the singleton holds one fixed reference.

**Fix — Use `ObjectProvider` (recommended):**
```java
@Service
public class ShoppingService {
    private final ObjectProvider<ShoppingCart> cartProvider;

    public ShoppingService(ObjectProvider<ShoppingCart> cartProvider) {
        this.cartProvider = cartProvider;
    }

    public void addToCart(String item) {
        ShoppingCart cart = cartProvider.getObject(); // new instance each time
        cart.addItem(item);
    }
}
```

**Alternative — `@Lookup` method injection:**
```java
@Service
public abstract class ShoppingService {
    @Lookup
    public abstract ShoppingCart getCart(); // Spring overrides this to return new prototype

    public void addToCart(String item) {
        getCart().addItem(item);
    }
}
```

> **Follow-up Trap:** "Does `@Scope(proxyMode = ScopedProxyMode.TARGET_CLASS)` also fix this?" — Yes, it creates a CGLIB proxy that delegates to a new prototype on each method call. But it's less explicit than `ObjectProvider`.

---

### S3. @PreDestroy Not Called on Prototype Bean

**Scenario:** A prototype bean has a `@PreDestroy` cleanup method, but it's never invoked.

```java
@Component
@Scope("prototype")
public class TempFileHandler {
    private File tempFile;

    @PostConstruct
    public void init() {
        tempFile = File.createTempFile("app", ".tmp");
        System.out.println("Temp file created: " + tempFile.getName());
    }

    @PreDestroy
    public void cleanup() {
        tempFile.delete(); // NEVER CALLED!
        System.out.println("Temp file deleted");
    }
}
```

**Answer:**
Spring does NOT manage the complete lifecycle of prototype beans. It creates them and hands them off — it doesn't track them for destruction. `@PreDestroy` is never called.

**Fix — Manual cleanup with `DisposableBean` and a custom `BeanPostProcessor`, or handle cleanup in application code:**
```java
@Service
public class TempFileService {
    @Autowired
    private ObjectProvider<TempFileHandler> handlerProvider;

    public void process() {
        TempFileHandler handler = handlerProvider.getObject();
        try {
            handler.doWork();
        } finally {
            handler.cleanup(); // call cleanup manually
        }
    }
}
```

> **Follow-up Trap:** "What about `@PostConstruct` on prototype beans?" — That IS called, because it happens during creation. Only destruction callbacks are skipped.

---

### S4. N+1 Queries with @OneToMany Default Fetch

**Scenario:** The app is slow. SQL logging reveals hundreds of queries for a simple list page.

```java
@Entity
public class Author {
    @Id @GeneratedValue
    private Long id;
    private String name;

    @OneToMany(mappedBy = "author") // default: LAZY
    private List<Book> books;
}

@Service
public class AuthorService {
    public List<AuthorDto> getAllAuthors() {
        List<Author> authors = authorRepo.findAll(); // 1 query
        return authors.stream()
            .map(a -> new AuthorDto(a.getName(), a.getBooks().size())) // N queries!
            .collect(Collectors.toList());
    }
}
```

**SQL generated:**
```sql
SELECT * FROM author;                    -- 1 query
SELECT * FROM book WHERE author_id = 1;  -- query 2
SELECT * FROM book WHERE author_id = 2;  -- query 3
...                                       -- N queries
```

**Answer:**
Each `a.getBooks()` triggers a lazy load — one query per author. For 100 authors = 101 queries.

**Fix — JOIN FETCH:**
```java
public interface AuthorRepository extends JpaRepository<Author, Long> {
    @Query("SELECT a FROM Author a JOIN FETCH a.books")
    List<Author> findAllWithBooks();
}
```

Now: 1 query with a JOIN.

> **Follow-up Trap:** "Why not just set `FetchType.EAGER`?" — That fetches books ALWAYS, even when you don't need them. JOIN FETCH is opt-in per query — much more flexible.

> **Follow-up Trap:** "What happens with JOIN FETCH + pagination?" — Hibernate loads everything into memory and paginates there (performance disaster). Use `@BatchSize` or a DTO projection with a subquery instead.

---

### S5. save() Not Writing to Database

**Scenario:** Entity changes are not reflected in the database after calling `save()`.

```java
@Service
public class UserService {
    @Autowired
    private UserRepository userRepo;

    // Missing @Transactional
    public void updateEmail(Long userId, String newEmail) {
        User user = userRepo.findById(userId).orElseThrow();
        user.setEmail(newEmail);
        // no explicit save() — relying on dirty checking
    }
}
```

**Answer:**
Without `@Transactional`, there's no open transaction for dirty checking to work. JPA's dirty checking automatically flushes changes at transaction commit — but there's no transaction here.

Two issues:
1. No `@Transactional` → no transaction → no automatic flush
2. Even if called `userRepo.save(user)`, without a transaction, auto-commit behavior depends on the underlying connection settings

**Fix:**
```java
@Transactional
public void updateEmail(Long userId, String newEmail) {
    User user = userRepo.findById(userId).orElseThrow();
    user.setEmail(newEmail);
    // No save() needed! Dirty checking handles it at commit.
}
```

> **Follow-up Trap:** "Do I always need to call `save()` on an already-managed entity?" — No. Within a `@Transactional` method, changes to managed entities are automatically detected and flushed. `save()` is only needed for new (transient) entities.

---

### S6. @Transactional on a Private Method

**Scenario:** A developer puts `@Transactional` on a private method; the transaction never starts.

```java
@Service
public class PaymentService {

    public void processPayment(Order order) {
        validateOrder(order);
        executePayment(order); // calls private method — no proxy interception
    }

    @Transactional // DOES NOTHING on private method
    private void executePayment(Order order) {
        paymentRepo.save(new Payment(order.getId(), order.getTotal()));
        ledgerRepo.save(new LedgerEntry(order.getId()));
    }
}
```

**Answer:**
Spring uses proxies (JDK dynamic or CGLIB) for `@Transactional`. Proxies cannot intercept:
1. **Private methods** — not visible to the proxy
2. **Self-invocations** — `this.method()` bypasses the proxy entirely

**Fix:**
```java
@Service
public class PaymentService {

    @Transactional // move to public method
    public void processPayment(Order order) {
        validateOrder(order);
        paymentRepo.save(new Payment(order.getId(), order.getTotal()));
        ledgerRepo.save(new LedgerEntry(order.getId()));
    }
}
```

> **Follow-up Trap:** "What about `protected` methods?" — CGLIB proxies CAN intercept protected methods, but it's not guaranteed by the spec and is bad practice. Stick to public.

> **Follow-up Trap:** "What about self-invocation? If `methodA()` calls `this.methodB()` and `methodB()` has `@Transactional`?" — Same problem. The call goes through `this`, not the proxy. Solutions: inject `self` via `@Lazy`, use `AopContext.currentProxy()`, or restructure into separate beans.

---

### S7. LazyInitializationException

**Scenario:** Accessing a lazy-loaded collection outside of a transaction throws an exception.

```java
@Service
public class DepartmentService {

    @Transactional
    public Department getDepartment(Long id) {
        return departmentRepo.findById(id).orElseThrow();
    }
}

@RestController
public class DepartmentController {

    @GetMapping("/dept/{id}")
    public ResponseEntity<DepartmentDto> getDept(@PathVariable Long id) {
        Department dept = departmentService.getDepartment(id);
        // Session is closed — @Transactional scope ended in service method
        int size = dept.getEmployees().size(); // LazyInitializationException!
        return ResponseEntity.ok(new DepartmentDto(dept.getName(), size));
    }
}
```

**Answer:**
The persistence context (Session) closes when `@Transactional` method returns. The `employees` collection is a lazy proxy. Accessing it after session close triggers `LazyInitializationException`.

**Fix 1 — Fetch in the transactional boundary:**
```java
@Transactional
public DepartmentDto getDepartmentDto(Long id) {
    Department dept = departmentRepo.findById(id).orElseThrow();
    // Access collection while session is open
    return new DepartmentDto(dept.getName(), dept.getEmployees().size());
}
```

**Fix 2 — Use JOIN FETCH:**
```java
@Query("SELECT d FROM Department d JOIN FETCH d.employees WHERE d.id = :id")
Optional<Department> findByIdWithEmployees(@Param("id") Long id);
```

**Fix 3 — `@EntityGraph`:**
```java
@EntityGraph(attributePaths = {"employees"})
Optional<Department> findById(Long id);
```

> **Follow-up Trap:** "Can I just set `spring.jpa.open-in-view=true`?" — That keeps the session open through the entire HTTP request (Open Session in View pattern). It works but is considered an anti-pattern — it leaks persistence concerns into the controller layer and can cause N+1 issues.

---

### S8. Circular Dependency

**Scenario:** Two beans depend on each other via constructor injection.

```java
@Service
public class ServiceA {
    private final ServiceB serviceB;
    public ServiceA(ServiceB serviceB) { this.serviceB = serviceB; }
}

@Service
public class ServiceB {
    private final ServiceA serviceA;
    public ServiceB(ServiceA serviceA) { this.serviceA = serviceA; }
}
```

**Error:**
```
The dependencies of some of the beans in the application context form a cycle:
   serviceA → serviceB → serviceA
```

**Answer:**
With constructor injection, Spring cannot resolve circular dependencies because both beans need each other to be constructed.

**Fix 1 — Redesign (best):** Extract shared logic into a third service that both depend on.

**Fix 2 — Use `@Lazy` on one dependency:**
```java
@Service
public class ServiceA {
    private final ServiceB serviceB;
    public ServiceA(@Lazy ServiceB serviceB) { // proxy injected; resolved later
        this.serviceB = serviceB;
    }
}
```

**Fix 3 — Switch one to setter injection** (Spring can break the cycle with setter/field injection by injecting partially initialized beans):
```java
@Service
public class ServiceA {
    private ServiceB serviceB;

    @Autowired
    public void setServiceB(ServiceB serviceB) {
        this.serviceB = serviceB;
    }
}
```

> **Follow-up Trap:** "Spring Boot 2.6+ disallows circular dependencies by default. Setting `spring.main.allow-circular-references=true` is a workaround, not a fix."

> **Follow-up Trap:** "Circular dependencies often indicate a design problem. The real fix is usually to break the cycle — not to work around it."

---

### S9. UnsatisfiedDependencyException with Multiple Implementations

**Scenario:** Spring can't decide which implementation to inject.

```java
public interface MessageSender {
    void send(String message);
}

@Service
public class EmailSender implements MessageSender {
    public void send(String message) { /* email logic */ }
}

@Service
public class SmsSender implements MessageSender {
    public void send(String message) { /* SMS logic */ }
}

@Service
public class NotificationService {
    private final MessageSender sender;
    public NotificationService(MessageSender sender) { // which one?
        this.sender = sender;
    }
}
```

**Error:**
```
No qualifying bean of type 'MessageSender': expected single matching bean
but found 2: emailSender, smsSender
```

**Answer:**
Spring finds two beans of type `MessageSender` and can't choose.

**Fix 1 — `@Primary`:**
```java
@Service
@Primary
public class EmailSender implements MessageSender { ... }
// EmailSender is now the default when no qualifier is specified
```

**Fix 2 — `@Qualifier`:**
```java
public NotificationService(@Qualifier("smsSender") MessageSender sender) {
    this.sender = sender;
}
```

**Fix 3 — Inject all implementations:**
```java
@Service
public class NotificationService {
    private final List<MessageSender> senders; // Spring injects ALL implementations

    public NotificationService(List<MessageSender> senders) {
        this.senders = senders;
    }

    public void broadcast(String message) {
        senders.forEach(s -> s.send(message));
    }
}
```

> **Follow-up Trap:** `@Primary` wins over parameter name matching. `@Qualifier` wins over `@Primary`. Precedence: `@Qualifier` > `@Primary` > parameter name.

---

### S10. Field Injection vs Constructor Injection Debate

**Scenario:** During a code review, a developer argues field injection is cleaner.

```java
// Developer's preference: field injection
@Service
public class ReportService {
    @Autowired private UserRepository userRepo;
    @Autowired private TemplateEngine templateEngine;
    @Autowired private EmailService emailService;
    @Autowired private AuditLogger auditLogger;
}
```

**Reviewer's recommendation: constructor injection**
```java
@Service
public class ReportService {
    private final UserRepository userRepo;
    private final TemplateEngine templateEngine;
    private final EmailService emailService;
    private final AuditLogger auditLogger;

    public ReportService(UserRepository userRepo, TemplateEngine templateEngine,
                         EmailService emailService, AuditLogger auditLogger) {
        this.userRepo = userRepo;
        this.templateEngine = templateEngine;
        this.emailService = emailService;
        this.auditLogger = auditLogger;
    }
}
```

**Answer:**
The reviewer is right. Constructor injection is preferred for these reasons:

| Criteria                     | Field Injection     | Constructor Injection |
|------------------------------|---------------------|-----------------------|
| Immutability                 | No (`final` impossible) | Yes (`final` fields)   |
| Required deps visible        | No (hidden)         | Yes (in constructor)  |
| Unit testing without Spring  | Needs reflection    | Just `new Service(mock1, mock2)` |
| Circular dep detection       | Hidden at startup   | Fails fast at startup |
| Null safety                  | Possible NPE later  | NPE at construction   |

With Lombok, the boilerplate argument disappears:
```java
@Service
@RequiredArgsConstructor
public class ReportService {
    private final UserRepository userRepo;
    private final TemplateEngine templateEngine;
    private final EmailService emailService;
    private final AuditLogger auditLogger;
}
```

> **Follow-up Trap:** "If my constructor has too many parameters, does that mean I should switch to field injection?" — No. Too many constructor parameters is a code smell indicating the class has too many responsibilities. Split it into smaller services.

---

### S11. @Transactional Read-Only Optimization Gone Wrong

**Scenario:** Developer marks a write operation as read-only.

```java
@Transactional(readOnly = true) // oops!
public void deactivateUser(Long userId) {
    User user = userRepo.findById(userId).orElseThrow();
    user.setActive(false); // change is silently ignored on some databases
}
```

**Answer:**
`readOnly = true` hints to the persistence provider and JDBC driver that no writes will occur. Hibernate skips dirty checking for read-only transactions. The change to `active` is never flushed.

On some databases/drivers, an actual write attempt throws an exception. On others (like H2), it's silently ignored — a very subtle bug.

**Fix:**
```java
@Transactional // readOnly defaults to false
public void deactivateUser(Long userId) {
    User user = userRepo.findById(userId).orElseThrow();
    user.setActive(false);
}
```

> **Follow-up Trap:** Use `readOnly = true` on genuinely read-only methods — it enables optimizations like skipping dirty checking and can use read replicas in some setups.

---

### S12. Entity Equality Problem in Sets

**Scenario:** Duplicate entities appear in a `Set` after merging.

```java
@Entity
public class Tag {
    @Id @GeneratedValue
    private Long id;
    private String name;
    // no equals() / hashCode() override
}

Set<Tag> tags = new HashSet<>();
Tag t1 = tagRepo.findById(1L).get();
entityManager.detach(t1);
Tag t2 = tagRepo.findById(1L).get();
tags.add(t1);
tags.add(t2);
System.out.println(tags.size()); // 2! Same logical entity, different object references
```

**Answer:**
Without `equals()`/`hashCode()`, `HashSet` uses object identity (`==`). After detach and re-fetch, you get a different object reference for the same DB row.

**Fix — Override `equals()` / `hashCode()` using business key or ID:**
```java
@Override
public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Tag)) return false;
    Tag tag = (Tag) o;
    return id != null && id.equals(tag.id);
}

@Override
public int hashCode() {
    return getClass().hashCode(); // constant — safe for new (unsaved) entities
}
```

> **Follow-up Trap:** Don't use `@GeneratedValue` ID in `hashCode()` — it's null before persist, which changes the hash after saving, breaking Set contracts. Use a constant or business key.

---

### S13. Cascade Delete Removing Shared Entities

**Scenario:** Removing a student also deletes courses that other students are enrolled in.

```java
@Entity
public class Student {
    @ManyToMany(cascade = CascadeType.ALL) // dangerous!
    @JoinTable(name = "student_course")
    private Set<Course> courses;
}

studentRepo.delete(student); // also deletes courses shared with other students!
```

**Answer:**
`CascadeType.ALL` includes `REMOVE`. For `@ManyToMany`, removing one side cascades the delete to the other side — even if other entities reference it.

**Fix:**
```java
@ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
private Set<Course> courses;
```

> **Follow-up Trap:** Before deleting, remove the student from the join table relationship:
```java
student.getCourses().clear(); // clears join table entries
studentRepo.delete(student);  // safe — courses untouched
```

---

### S14. Using @Transactional in Tests — Data Not Rolling Back

**Scenario:** Integration tests pollute the database across test methods.

```java
@SpringBootTest
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Test
    void testCreateUser() {
        userService.createUser("Alice"); // inserts into real DB
        // data persists for next test — test pollution!
    }
}
```

**Answer:**
By default, `@SpringBootTest` does not roll back transactions. Test data persists.

**Fix — Add `@Transactional` on the test class:**
```java
@SpringBootTest
@Transactional // Spring rolls back after each test method automatically
class UserServiceTest {

    @Test
    void testCreateUser() {
        userService.createUser("Alice"); // rolled back after test
    }
}
```

> **Follow-up Trap:** If `createUser()` spawns a NEW transaction (`Propagation.REQUIRES_NEW`), the inner transaction commits independently and is NOT rolled back by the test's outer transaction.

---

### S15. Spring Profile Misconfiguration

**Scenario:** Production beans load in dev environment.

```java
@Configuration
@Profile("!prod") // meant to exclude prod, but...
public class DevConfig {
    @Bean
    public DataSource dataSource() { /* H2 in-memory */ }
}

@Configuration
@Profile("prod")
public class ProdConfig {
    @Bean
    public DataSource dataSource() { /* PostgreSQL */ }
}
```

```properties
# application.properties — no active profile set
# spring.profiles.active=???
```

**Answer:**
When no profile is active, the `default` profile is used. `@Profile("!prod")` means "active when prod is NOT active" — so `DevConfig` loads. But if someone sets `spring.profiles.active=staging`, BOTH `DevConfig` (because staging is not prod) AND no `ProdConfig` load. This works here but can cause confusion with multiple profile conditions.

**Fix — Be explicit:**
```java
@Configuration
@Profile("dev")
public class DevConfig { ... }

@Configuration
@Profile("prod")
public class ProdConfig { ... }
```

```properties
spring.profiles.active=dev
```

> **Follow-up Trap:** `@Profile("default")` activates ONLY when no other profile is explicitly set.

---

### S16. Repository Method Returns Empty Despite Data Existing

**Scenario:** A custom query returns nothing even though the DB has matching rows.

```java
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByCategory(String category);
}

// Call:
List<Product> products = productRepo.findByCategory("electronics");
// Returns empty! DB has rows with category = 'Electronics' (capital E)
```

**Answer:**
JPQL string comparison is case-sensitive by default. `"electronics"` ≠ `"Electronics"`.

**Fix:**
```java
@Query("SELECT p FROM Product p WHERE LOWER(p.category) = LOWER(:category)")
List<Product> findByCategoryIgnoreCase(@Param("category") String category);

// Or use Spring Data naming convention:
List<Product> findByCategoryIgnoreCase(String category);
```

> **Follow-up Trap:** Database collation settings may override this. MySQL with `utf8_general_ci` is case-insensitive by default; PostgreSQL is case-sensitive.

---

### S17. Detached Entity Passed to persist()

**Scenario:** Saving an entity with an existing ID throws an exception.

```java
@Transactional
public void updateUser(UserDto dto) {
    User user = new User();
    user.setId(dto.getId());   // setting ID manually
    user.setName(dto.getName());
    entityManager.persist(user); // PersistenceException: detached entity passed to persist
}
```

**Answer:**
`persist()` is for new (transient) entities. If the entity has an ID that matches an existing row, JPA considers it detached. `persist()` refuses detached entities.

**Fix — Use `merge()` for updates:**
```java
entityManager.merge(user); // handles both insert (no existing row) and update
```

Or with Spring Data:
```java
userRepo.save(user); // internally calls merge() when isNew() returns false
```

> **Follow-up Trap:** `isNew()` checks if the ID is null (for wrapper types) or 0 (for primitives). If you use `long id` (primitive) and it defaults to 0, Spring Data calls `persist()`. Use `Long id` (wrapper) so null means "new."

---

### S18. Transaction Propagation Surprise

**Scenario:** Inner method failure doesn't roll back outer transaction as expected.

```java
@Service
public class OrderService {
    @Autowired private PaymentService paymentService;

    @Transactional
    public void placeOrder(Order order) {
        orderRepo.save(order);
        try {
            paymentService.charge(order); // throws RuntimeException
        } catch (Exception e) {
            log.warn("Payment failed, continuing..."); // caught the exception
        }
    }
}

@Service
public class PaymentService {
    @Transactional // default: REQUIRED — joins outer transaction
    public void charge(Order order) {
        // ... throws RuntimeException
    }
}
```

**Result:** `Transaction silently marked as rollback-only` → `UnexpectedRollbackException` when outer method tries to commit.

**Answer:**
Since `charge()` runs in the SAME transaction (REQUIRED propagation), the RuntimeException marks the entire transaction as rollback-only. Catching the exception in the outer method doesn't undo this mark.

**Fix — Use `REQUIRES_NEW` for independent failure:**
```java
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void charge(Order order) {
    // runs in its own transaction — failure doesn't affect outer
}
```

> **Follow-up Trap:** `REQUIRES_NEW` suspends the outer transaction. If the inner transaction commits but outer rolls back, the inner changes still persist — partial commit scenario.

---

### S19. Open Session in View — Silent Performance Killer

**Scenario:** App works in dev but is slow in production with many users.

Spring Boot sets `spring.jpa.open-in-view=true` by default. This keeps the Hibernate Session open for the entire HTTP request, including view rendering.

```java
@RestController
public class UserController {
    @GetMapping("/users")
    public List<UserDto> getUsers() {
        List<User> users = userService.findAll(); // @Transactional ends here
        return users.stream()
            .map(u -> new UserDto(u.getName(), u.getOrders().size())) // lazy load outside tx
            .collect(Collectors.toList());
        // Works because OSIV keeps session open — but triggers N+1 queries
    }
}
```

**Answer:**
OSIV masks design problems: lazy loading works everywhere, so developers don't bother with JOIN FETCH or DTOs. In production, this causes:
- Long-held database connections (connection pool starvation)
- N+1 queries hidden in the view layer
- Unpredictable query patterns

**Fix:**
```properties
spring.jpa.open-in-view=false
```

Then fix `LazyInitializationException` errors by properly fetching data in the service/repository layer.

> **Follow-up Trap:** Spring Boot logs a warning at startup: "spring.jpa.open-in-view is enabled by default. Therefore, database queries may be performed during view rendering." Treat this as a TODO, not informational noise.

---

### S20. map vs flatMap in Entity Relationships with Streams

**Scenario:** Developer tries to get all books from all authors but gets `List<List<Book>>`.

```java
List<Author> authors = authorRepo.findAllWithBooks();

// Wrong — nested lists
List<List<Book>> nested = authors.stream()
    .map(Author::getBooks)
    .collect(Collectors.toList());

// Correct — flattened
List<Book> allBooks = authors.stream()
    .flatMap(a -> a.getBooks().stream())
    .collect(Collectors.toList());
```

**Answer:**
`map()` transforms each element 1:1. When each Author has a `List<Book>`, map gives `Stream<List<Book>>`. `flatMap()` flattens one level: each Author's `List<Book>` is streamed individually and merged into a single `Stream<Book>`.

> **Follow-up Trap:** Ensure books are already fetched (JOIN FETCH or EAGER) before streaming. Otherwise each `getBooks()` call triggers a lazy-load query — combined with `flatMap`, this is an N+1 problem hidden in functional syntax.

---

## Quick Reference Table

| Concept                         | Key Takeaway                                                           |
|----------------------------------|------------------------------------------------------------------------|
| IoC vs DI                       | IoC = principle; DI = implementation mechanism                          |
| Constructor injection            | Preferred: immutable, testable, fail-fast                              |
| Singleton scope trap             | Injecting prototype into singleton → single instance                   |
| `@PreDestroy` + prototype        | Not called — Spring doesn't manage prototype destruction               |
| N+1 problem                     | Use JOIN FETCH, @EntityGraph, or @BatchSize                           |
| `@Transactional` on private      | Does nothing — proxy can't intercept                                   |
| `LazyInitializationException`    | Access lazy collection within open session/transaction                 |
| `merge()` returns new object     | Original remains detached — use the returned instance                  |
| `CascadeType.ALL` + @ManyToMany  | Dangerous — can delete shared entities                                 |
| OSIV (`open-in-view`)           | Disable in production; fetch properly in service layer                 |

---

*End of Chapter 18*
