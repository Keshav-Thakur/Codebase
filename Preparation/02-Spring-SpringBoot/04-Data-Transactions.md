# Spring Data, JPA, Hibernate & Transactions — Deep Dive

---

## 1. Spring Data JPA Repository Hierarchy

### Q1: What is the repository hierarchy in Spring Data JPA? Which one should you use?

**Answer:**

| Interface | Extends | Key Methods Added |
|---|---|---|
| `Repository<T, ID>` | — | Marker interface, no methods |
| `CrudRepository<T, ID>` | `Repository` | `save()`, `findById()`, `findAll()`, `deleteById()`, `count()`, `existsById()` |
| `PagingAndSortingRepository<T, ID>` | `CrudRepository` | `findAll(Sort)`, `findAll(Pageable)` |
| `JpaRepository<T, ID>` | `PagingAndSortingRepository` | `flush()`, `saveAndFlush()`, `deleteInBatch()`, `getById()` |

- Use `JpaRepository` in most Spring Boot apps — it gives you everything.
- Use `CrudRepository` if you want a minimal interface (e.g., no flush or batch deletes).

```java
public interface UserRepository extends JpaRepository<User, Long> {
}
```

> **Follow-up trap:** "Does `JpaRepository.findAll()` return `List` or `Iterable`?"
> `JpaRepository` overrides to return `List<T>`. `CrudRepository.findAll()` returns `Iterable<T>`.

---

### Q2: What does `@Repository` annotation do? Is it required on Spring Data interfaces?

**Answer:** `@Repository` is a stereotype annotation that:
1. Marks the class as a DAO component for component scanning.
2. Enables **persistence exception translation** — vendor-specific exceptions (e.g., Hibernate's `ConstraintViolationException`) get translated to Spring's `DataAccessException` hierarchy.

For Spring Data JPA interfaces — **no, it's not required**. Spring Data's infrastructure automatically creates proxy beans for interfaces extending `Repository` or its sub-interfaces. The `@EnableJpaRepositories` (auto-configured in Spring Boot) handles this.

> **Trap:** If you use a **custom DAO class** (not an interface), you still need `@Repository` for exception translation.

---

## 2. Derived Query Methods & @Query

### Q3: How do derived query methods work? What are their naming conventions?

**Answer:** Spring Data parses the method name and generates JPQL automatically.

```java
public interface UserRepository extends JpaRepository<User, Long> {
    // SELECT u FROM User u WHERE u.email = ?1
    User findByEmail(String email);

    // SELECT u FROM User u WHERE u.firstName = ?1 AND u.lastName = ?2
    List<User> findByFirstNameAndLastName(String firstName, String lastName);

    // SELECT u FROM User u WHERE u.age > ?1 ORDER BY u.lastName ASC
    List<User> findByAgeGreaterThanOrderByLastNameAsc(int age);

    // SELECT u FROM User u WHERE u.active = true
    List<User> findByActiveTrue();

    // EXISTS query
    boolean existsByEmail(String email);

    // COUNT query
    long countByRole(String role);

    // DELETE query
    void deleteByEmail(String email);

    // DISTINCT
    List<User> findDistinctByLastName(String lastName);

    // TOP / FIRST
    List<User> findTop5ByOrderBySalaryDesc();
}
```

| Keyword | Example | JPQL Snippet |
|---|---|---|
| `And` | `findByFirstNameAndLastName` | `WHERE x.firstName = ?1 AND x.lastName = ?2` |
| `Or` | `findByFirstNameOrLastName` | `WHERE x.firstName = ?1 OR x.lastName = ?2` |
| `Between` | `findByAgeBetween` | `WHERE x.age BETWEEN ?1 AND ?2` |
| `LessThan` | `findByAgeLessThan` | `WHERE x.age < ?1` |
| `In` | `findByRoleIn(Collection)` | `WHERE x.role IN ?1` |
| `Like` | `findByNameLike` | `WHERE x.name LIKE ?1` |
| `Containing` | `findByNameContaining` | `WHERE x.name LIKE %?1%` |
| `IsNull` | `findByEmailIsNull` | `WHERE x.email IS NULL` |
| `OrderBy` | `findByRoleOrderByNameAsc` | `ORDER BY x.name ASC` |

---

### Q4: What is the difference between `@Query` with JPQL and native SQL?

**Answer:**

```java
// JPQL — entity-based, database-agnostic
@Query("SELECT u FROM User u WHERE u.email = :email")
User findByEmailJpql(@Param("email") String email);

// Native SQL — table-based, database-specific
@Query(value = "SELECT * FROM users WHERE email = :email", nativeQuery = true)
User findByEmailNative(@Param("email") String email);
```

| Feature | JPQL | Native Query |
|---|---|---|
| Uses entity names | Yes (`User`) | No (table name `users`) |
| DB-agnostic | Yes | No |
| Supports pagination | Yes (automatic) | Yes, but needs `countQuery` |
| Supports projections | Yes | Yes |
| Complex joins/functions | Limited | Full SQL power |

Native query with pagination requires explicit count:
```java
@Query(value = "SELECT * FROM users WHERE role = :role",
       countQuery = "SELECT count(*) FROM users WHERE role = :role",
       nativeQuery = true)
Page<User> findByRoleNative(@Param("role") String role, Pageable pageable);
```

---

## 3. Entity Lifecycle

### Q5: What are the four JPA entity lifecycle states?

**Answer:**

```
   new()           persist()          remove()
     |                |                  |
  TRANSIENT -----> MANAGED ---------> REMOVED
                    |    ^               |
            detach()|    | merge()       | flush/commit
                    v    |               v
                 DETACHED           DELETED (DB)
```

| State | In Persistence Context? | Has DB Row? | Changes Tracked? |
|---|---|---|---|
| **Transient** | No | No | No |
| **Managed** | Yes | Yes (after flush) | Yes — dirty checking |
| **Detached** | No | Yes | No |
| **Removed** | Yes (marked for delete) | Yes (until flush) | N/A |

```java
User user = new User("Alice");         // TRANSIENT
entityManager.persist(user);            // MANAGED
entityManager.detach(user);             // DETACHED
User merged = entityManager.merge(user);// merged is MANAGED, original still DETACHED
entityManager.remove(merged);           // REMOVED
```

> **Trap:** After `merge()`, the **returned** object is managed, NOT the original one you passed in.

---

### Q6: What is the persistence context and first-level cache?

**Answer:** The persistence context is the **set of all managed entities** associated with a particular `EntityManager`. It acts as a first-level cache:

1. **Identity guarantee:** Calling `em.find(User.class, 1L)` twice returns the **same object reference** — no second SQL.
2. **Dirty checking:** At flush time, Hibernate compares current field values against a **snapshot** taken when the entity became managed. Changed fields generate UPDATE SQL automatically.
3. **Write-behind:** SQL is not executed immediately — it's batched and flushed at commit or when explicitly requested.

```java
@Transactional
public void example() {
    User u1 = repo.findById(1L).get();  // SQL SELECT executed
    User u2 = repo.findById(1L).get();  // NO SQL — returned from first-level cache
    System.out.println(u1 == u2);        // true — same reference

    u1.setName("Updated");
    // NO explicit save() needed — dirty checking fires UPDATE at flush
}
```

---

### Q7: What are the JPA flush modes? When does flushing happen?

**Answer:**

| FlushMode | When Flush Happens |
|---|---|
| `AUTO` (default) | Before queries that might be affected, and at commit |
| `COMMIT` | Only at transaction commit |

Flush triggers in `AUTO` mode:
1. Before any JPQL/HQL query that touches the same entity type.
2. Before transaction commit.
3. Explicit `entityManager.flush()` or `repository.flush()`.

```java
@Transactional
public void flushDemo() {
    User user = new User("test");
    em.persist(user);               // No INSERT yet

    // Hibernate flushes before this query because it queries User table
    List<User> users = em.createQuery("SELECT u FROM User u").getResultList();
    // INSERT was fired before the SELECT to maintain consistency
}
```

> **Trap:** Native SQL queries do NOT trigger auto-flush — Hibernate can't parse them to know which tables they touch.

---

## 4. EntityManager Operations

### Q8: What is the difference between `persist()` and `merge()`?

**Answer:**

| Aspect | `persist()` | `merge()` |
|---|---|---|
| Entity state | Must be **transient** | Can be **detached** or transient |
| Returns | `void` (original becomes managed) | Returns **new managed copy** |
| ID generation | Always generates new ID | If ID exists, loads and copies state |
| Duplicate ID | Throws `EntityExistsException` | Updates existing row |

```java
// persist — for NEW entities
User newUser = new User("Alice");
em.persist(newUser);  // newUser is now managed

// merge — for DETACHED entities
user.setName("Updated");
User managedUser = em.merge(user);  
// 'user' is still detached; 'managedUser' is the managed copy
```

> **Critical trap:** `persist()` with a detached entity (one that already has an ID from a previous session) throws an exception. Use `merge()` instead. Spring Data's `save()` method handles this internally — it calls `persist()` if `isNew()` is true, otherwise `merge()`.

---

### Q9: What does Spring Data JPA's `save()` actually do under the hood?

**Answer:**

```java
// SimpleJpaRepository source (simplified)
@Transactional
public <S extends T> S save(S entity) {
    if (entityInformation.isNew(entity)) {
        em.persist(entity);
        return entity;
    } else {
        return em.merge(entity);
    }
}
```

`isNew()` check:
- If `@Id` is a **wrapper type** (`Long`): new if `id == null`
- If `@Id` is a **primitive** (`long`): new if `id == 0`
- If entity implements `Persistable<ID>`: uses `isNew()` method
- If `@Version` field exists: new if version is null

> **Scenario trap: "save() not persisting"**
> If you assign an ID manually to a new entity with a wrapper `Long` id, `isNew()` returns `false`, and `merge()` fires a SELECT first. If no row is found, it inserts — but this is inefficient. Fix: implement `Persistable` or use `@GeneratedValue`.

---

## 5. @Transactional Deep Dive

### Q10: How does Spring's `@Transactional` work internally?

**Answer:** Spring uses **AOP proxies** (JDK dynamic proxies or CGLIB subclass proxies) to intercept method calls:

```
Caller → Proxy → TransactionInterceptor → begin TX → Target Method → commit/rollback TX
```

1. Spring creates a proxy around the bean.
2. When a `@Transactional` method is called **from outside the bean**, the proxy intercepts it.
3. The interceptor starts a transaction, invokes the real method, and commits on success or rolls back on exception.

```java
@Service
public class OrderService {

    @Transactional
    public void placeOrder(Order order) {  // Proxy intercepts THIS call
        orderRepo.save(order);
        paymentService.charge(order);       // Another bean — proxy works here too
    }
}
```

---

### Q11: What is the self-invocation problem with @Transactional?

**Answer:** When a method in the same bean calls another `@Transactional` method, the proxy is **bypassed** because `this.method()` is a direct call, not through the proxy.

```java
@Service
public class UserService {

    public void registerUser(User user) {
        // This is this.saveUser() — BYPASSES proxy!
        // @Transactional on saveUser() has NO EFFECT
        saveUser(user);
    }

    @Transactional
    public void saveUser(User user) {
        userRepo.save(user);
    }
}
```

**Fixes:**
1. Move `@Transactional` to the public entry method.
2. Inject the bean into itself (`@Lazy private UserService self;`) and call `self.saveUser()`.
3. Extract the transactional method into a **separate bean**.
4. Use `AopContext.currentProxy()` (requires `exposeProxy = true`).

---

### Q12: What are the rollback rules for @Transactional?

**Answer:**

| Rule | Default Behavior |
|---|---|
| **Unchecked exception** (`RuntimeException`, `Error`) | **Rolls back** |
| **Checked exception** (`Exception`) | **Does NOT roll back** |

```java
// Default — rolls back on RuntimeException
@Transactional
public void transfer() {
    throw new RuntimeException("boom");  // TX rolled back
}

// Checked exception — NO rollback by default!
@Transactional
public void process() throws IOException {
    throw new IOException("file error");  // TX COMMITTED (surprise!)
}

// Fix: explicitly declare rollback for checked exceptions
@Transactional(rollbackFor = Exception.class)
public void processSafe() throws IOException {
    throw new IOException("file error");  // TX rolled back
}

// Exclude specific runtime exceptions from rollback
@Transactional(noRollbackFor = ItemNotFoundException.class)
public void findItem() {
    throw new ItemNotFoundException();  // TX committed despite RuntimeException
}
```

> **Scenario: "@Transactional not rolling back"**
> Most common causes:
> 1. Throwing a **checked exception** without `rollbackFor`.
> 2. **Self-invocation** — proxy bypassed.
> 3. Method is **not public** — Spring AOP only proxies public methods (CGLIB can proxy protected/package-private but it's unreliable).
> 4. Exception is **caught and swallowed** inside the method.

---

## 6. Transaction Propagation

### Q13: Explain all 7 transaction propagation types with examples.

**Answer:**

| Propagation | Existing TX? → Behavior | No Existing TX? → Behavior |
|---|---|---|
| `REQUIRED` (default) | Join existing TX | Create new TX |
| `REQUIRES_NEW` | Suspend existing, create new TX | Create new TX |
| `NESTED` | Create savepoint within existing TX | Create new TX |
| `MANDATORY` | Join existing TX | Throw exception |
| `SUPPORTS` | Join existing TX | Run non-transactionally |
| `NOT_SUPPORTED` | Suspend existing TX, run non-transactionally | Run non-transactionally |
| `NEVER` | Throw exception | Run non-transactionally |

```java
// REQUIRED (default) — most common
@Transactional(propagation = Propagation.REQUIRED)
public void placeOrder(Order order) {
    orderRepo.save(order);
    inventoryService.deduct(order);  // joins the same TX
    // If inventoryService fails, entire TX rolls back
}

// REQUIRES_NEW — independent transaction (audit logs)
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void logAuditEvent(String event) {
    auditRepo.save(new AuditLog(event));
    // Even if the calling TX rolls back, this audit log STAYS
}

// NESTED — savepoint (partial rollback)
@Transactional(propagation = Propagation.NESTED)
public void processItem(Item item) {
    itemRepo.save(item);
    // If this fails, only THIS savepoint rolls back
    // The outer TX can catch the exception and continue
}

// MANDATORY — must be called within a TX
@Transactional(propagation = Propagation.MANDATORY)
public void deductInventory(Item item) {
    // Throws IllegalTransactionStateException if no TX exists
    itemRepo.updateStock(item);
}

// SUPPORTS — TX optional
@Transactional(propagation = Propagation.SUPPORTS)
public User getUser(Long id) {
    return userRepo.findById(id).orElse(null);
    // Works with or without TX
}

// NOT_SUPPORTED — always non-transactional
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public void generateReport() {
    // Long-running read — don't hold a TX open
    // Existing TX is suspended
}

// NEVER — must NOT be called within a TX
@Transactional(propagation = Propagation.NEVER)
public void sendNotification() {
    // Throws exception if a TX is active
    emailService.send();
}
```

> **Trap:** `NESTED` requires JDBC savepoint support. Not all JPA providers support it. Hibernate + most RDBMS support it, but it won't work with JTA transactions.

---

### Q14: What happens if an inner method with `REQUIRES_NEW` throws an exception?

**Answer:** 

```java
@Service
public class OrderService {
    @Autowired private PaymentService paymentService;

    @Transactional  // REQUIRED
    public void placeOrder(Order order) {
        orderRepo.save(order);
        try {
            paymentService.charge(order);  // REQUIRES_NEW
        } catch (PaymentException e) {
            // Inner TX already rolled back
            // Outer TX can still commit if we handle the exception here
            order.setStatus("PAYMENT_FAILED");
        }
    }
}

@Service
public class PaymentService {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void charge(Order order) {
        // Runs in a NEW, independent transaction
        // If this throws, only THIS TX rolls back
        // The outer TX is suspended and unaffected
        throw new PaymentException("Card declined");
    }
}
```

The inner TX rolls back independently. If the outer method catches the exception, the outer TX can still commit.

---

## 7. Transaction Isolation Levels

### Q15: Explain the four isolation levels and which anomalies each prevents.

**Answer:**

| Isolation Level | Dirty Read | Non-Repeatable Read | Phantom Read |
|---|---|---|---|
| `READ_UNCOMMITTED` | Possible | Possible | Possible |
| `READ_COMMITTED` | Prevented | Possible | Possible |
| `REPEATABLE_READ` | Prevented | Prevented | Possible |
| `SERIALIZABLE` | Prevented | Prevented | Prevented |

**Anomaly definitions:**
- **Dirty Read:** TX1 reads uncommitted data from TX2. If TX2 rolls back, TX1 has garbage data.
- **Non-Repeatable Read:** TX1 reads a row, TX2 updates and commits that row, TX1 reads again and gets different values.
- **Phantom Read:** TX1 reads a set of rows matching a condition, TX2 inserts a new matching row, TX1 re-reads and gets an extra row.

```java
@Transactional(isolation = Isolation.READ_COMMITTED)
public BigDecimal getAccountBalance(Long accountId) {
    return accountRepo.findById(accountId).get().getBalance();
}

@Transactional(isolation = Isolation.SERIALIZABLE)
public void transferMoney(Long from, Long to, BigDecimal amount) {
    // Strictest isolation — no anomalies but lowest concurrency
    Account sender = accountRepo.findById(from).get();
    Account receiver = accountRepo.findById(to).get();
    sender.debit(amount);
    receiver.credit(amount);
}
```

> **Trap:** Most databases default to `READ_COMMITTED` (PostgreSQL, Oracle, SQL Server). MySQL InnoDB defaults to `REPEATABLE_READ`. Setting a higher isolation level in `@Transactional` only works if the DB supports it.

---

### Q16: What is the default isolation level in Spring and when would you change it?

**Answer:** Spring's default is `Isolation.DEFAULT`, which delegates to the underlying database's default.

Change isolation when:
- **Financial operations** → `SERIALIZABLE` or `REPEATABLE_READ` to prevent lost updates.
- **Reporting/read-heavy** → `READ_COMMITTED` is usually sufficient.
- **Never use** `READ_UNCOMMITTED` in production unless you have a very specific use case (e.g., dirty analytics on non-critical data).

---

## 8. Lazy vs Eager Fetching

### Q17: What are the default fetch types for JPA associations?

**Answer:**

| Annotation | Default FetchType | Reason |
|---|---|---|
| `@OneToOne` | `EAGER` | Single related entity — cheap |
| `@ManyToOne` | `EAGER` | Single related entity — cheap |
| `@OneToMany` | `LAZY` | Collection — could be huge |
| `@ManyToMany` | `LAZY` | Collection — could be huge |

```java
@Entity
public class Order {
    @ManyToOne  // EAGER by default — Customer loaded with every Order query
    private Customer customer;

    @OneToMany(mappedBy = "order")  // LAZY by default — items NOT loaded until accessed
    private List<OrderItem> items;
}
```

> **Best practice:** Always set `@ManyToOne(fetch = FetchType.LAZY)` explicitly. The default EAGER can cause performance disasters with deep graphs.

---

### Q18: What is LazyInitializationException and how do you fix it?

**Answer:** Thrown when you access a lazy-loaded collection **outside** an active persistence context (Hibernate session).

```java
@Transactional
public Order getOrder(Long id) {
    return orderRepo.findById(id).get();
}

// In controller — NO transaction, session is closed
public void displayOrder() {
    Order order = orderService.getOrder(1L);
    order.getItems().size();  // LazyInitializationException!
}
```

**Fixes (best to worst):**
1. **Fetch in the service layer** — use `JOIN FETCH` or `@EntityGraph` to load eagerly in the query.
2. **DTO projection** — return only the data you need, not entities.
3. **`@Transactional` on the caller** — extend the session scope (leaky, but works).
4. **Open Session in View** (default in Spring Boot) — keeps session open during HTTP request.
5. **`Hibernate.initialize()`** — force loading within the session.

```java
// Fix 1: JOIN FETCH
@Query("SELECT o FROM Order o JOIN FETCH o.items WHERE o.id = :id")
Order findByIdWithItems(@Param("id") Long id);
```

---

## 9. N+1 Query Problem

### Q19: What is the N+1 query problem?

**Answer:** When loading N parent entities, Hibernate issues **1 query** for the parents and **N additional queries** to load a lazy association for each parent.

```java
List<Order> orders = orderRepo.findAll();  // 1 query: SELECT * FROM orders
for (Order order : orders) {
    order.getItems().size();  // N queries: SELECT * FROM order_items WHERE order_id = ?
}
// Total: 1 + N queries (if 100 orders → 101 queries!)
```

---

### Q20: What are the 5 solutions to the N+1 problem?

**Answer:**

**1. JOIN FETCH (JPQL)**
```java
@Query("SELECT o FROM Order o JOIN FETCH o.items")
List<Order> findAllWithItems();
// 1 single query with JOIN
```

**2. @EntityGraph**
```java
@EntityGraph(attributePaths = {"items", "customer"})
List<Order> findAll();
// Spring Data generates LEFT JOIN FETCH
```

**3. @BatchSize (Hibernate-specific)**
```java
@OneToMany(mappedBy = "order")
@BatchSize(size = 25)
private List<OrderItem> items;
// Instead of N queries, fires ceil(N/25) queries using IN clause
// SELECT * FROM order_items WHERE order_id IN (?, ?, ?, ... 25 ids)
```

**4. DTO Projection**
```java
@Query("SELECT new com.app.dto.OrderSummary(o.id, o.total, c.name) " +
       "FROM Order o JOIN o.customer c")
List<OrderSummary> findOrderSummaries();
// No entities, no lazy loading, no N+1
```

**5. Subselect Fetching (Hibernate-specific)**
```java
@OneToMany(mappedBy = "order")
@Fetch(FetchMode.SUBSELECT)
private List<OrderItem> items;
// 1 query for orders, 1 subselect query for ALL items:
// SELECT * FROM order_items WHERE order_id IN (SELECT id FROM orders)
```

> **How to detect:** Enable SQL logging (`spring.jpa.show-sql=true` or `logging.level.org.hibernate.SQL=DEBUG`) and look for repetitive queries. Use tools like **p6spy** or **datasource-proxy** for production monitoring.

---

## 10. Open Session in View

### Q21: What is Open Session in View (OSIV) and why is it controversial?

**Answer:** OSIV keeps the Hibernate `Session` (persistence context) open for the **entire HTTP request**, including the view rendering phase.

```
Request → Filter opens Session → Controller → Service (@Transactional) → Service returns 
→ Session still open → View renders (can trigger lazy loading) → Filter closes Session
```

Spring Boot **enables OSIV by default** (`spring.jpa.open-in-view=true`).

**Pros:**
- No `LazyInitializationException` in views/controllers.
- Convenient for simple apps.

**Cons:**
- **Database connection held open** for the entire request — including slow view rendering, serialization, etc.
- **Lazy loading in the view** causes N+1 queries that are hard to detect.
- **Mixes concerns** — data access happens outside the service layer.
- Connection pool exhaustion under load.

```properties
# Recommended: disable it
spring.jpa.open-in-view=false
```

> **Best practice:** Disable OSIV and fetch all needed data in the service layer using JOIN FETCH, `@EntityGraph`, or DTO projections.

---

## 11. Second-Level Cache

### Q22: What is the difference between first-level and second-level cache?

**Answer:**

| Feature | First-Level Cache | Second-Level Cache |
|---|---|---|
| Scope | Per `EntityManager` / Session | Shared across all sessions (SessionFactory-scoped) |
| Enabled by default | Yes, always | No, must configure |
| Eviction | When session closes | Manual or TTL-based |
| Thread safety | Not needed (session-per-thread) | Must be thread-safe |
| Provider | Built into JPA | Ehcache, Hazelcast, Infinispan, Caffeine |

```java
// Enable second-level cache
@Entity
@Cacheable
@org.hibernate.annotations.Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Product {
    @Id
    private Long id;
    private String name;
}
```

```properties
# application.properties
spring.jpa.properties.hibernate.cache.use_second_level_cache=true
spring.jpa.properties.hibernate.cache.region.factory_class=org.hibernate.cache.jcache.JCacheRegionFactory
spring.cache.jcache.config=classpath:ehcache.xml
```

**Cache strategies:**

| Strategy | Use Case |
|---|---|
| `READ_ONLY` | Reference data that never changes |
| `READ_WRITE` | Data that is read often, updated occasionally |
| `NONSTRICT_READ_WRITE` | Slight staleness acceptable |
| `TRANSACTIONAL` | Full transactional cache (JTA required) |

---

## 12. Optimistic vs Pessimistic Locking

### Q23: How does optimistic locking work with @Version?

**Answer:** Optimistic locking assumes conflicts are rare. It uses a `@Version` field to detect concurrent modifications.

```java
@Entity
public class Product {
    @Id
    private Long id;

    @Version
    private Integer version;  // auto-managed by JPA

    private int stock;
}
```

Hibernate generates:
```sql
UPDATE products SET stock = ?, version = 2 WHERE id = ? AND version = 1
```

If another transaction already updated (version is no longer 1), the UPDATE affects 0 rows → Hibernate throws `OptimisticLockException`.

```java
@Transactional
public void updateStock(Long productId, int quantity) {
    Product product = productRepo.findById(productId).get();
    product.setStock(product.getStock() - quantity);
    // On flush, if version mismatch → OptimisticLockException
}
```

---

### Q24: How does pessimistic locking work with @Lock?

**Answer:** Pessimistic locking uses database-level locks (SELECT ... FOR UPDATE).

```java
public interface ProductRepository extends JpaRepository<Product, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Product findByIdForUpdate(@Param("id") Long id);
}
```

| Lock Mode | SQL Generated | Use Case |
|---|---|---|
| `PESSIMISTIC_READ` | `SELECT ... FOR SHARE` | Allow concurrent reads, block writes |
| `PESSIMISTIC_WRITE` | `SELECT ... FOR UPDATE` | Block both reads and writes |
| `PESSIMISTIC_FORCE_INCREMENT` | `SELECT ... FOR UPDATE` + version++ | Lock + increment version |

```java
@Transactional
public void purchaseItem(Long productId) {
    Product product = productRepo.findByIdForUpdate(productId);  // Row locked
    if (product.getStock() > 0) {
        product.setStock(product.getStock() - 1);
    }
    // Lock released at commit
}
```

> **Trap:** Pessimistic locks can cause **deadlocks**. Always acquire locks in a consistent order.

---

### Q25: When to use optimistic vs pessimistic locking?

**Answer:**

| Scenario | Recommendation |
|---|---|
| Low contention, web apps | **Optimistic** — retry on conflict |
| High contention, critical data | **Pessimistic** — prevent conflicts |
| Read-heavy, rare writes | **Optimistic** |
| Financial transactions | **Pessimistic** (or optimistic with retry logic) |
| Short-lived transactions | Either works |
| Long-lived transactions | **Optimistic** — pessimistic would hold locks too long |

> **Scenario: "Optimistic lock exception in high concurrency"**
> Solution: Implement retry logic with `@Retryable` (Spring Retry):
> ```java
> @Retryable(value = OptimisticLockException.class, maxAttempts = 3)
> @Transactional
> public void updateStock(Long id, int qty) {
>     Product p = productRepo.findById(id).orElseThrow();
>     p.setStock(p.getStock() - qty);
> }
> ```

---

## 13. Auditing

### Q26: How do you set up JPA auditing in Spring Boot?

**Answer:**

```java
// 1. Enable auditing
@Configuration
@EnableJpaAuditing
public class JpaConfig {
    @Bean
    public AuditorAware<String> auditorProvider() {
        return () -> Optional.ofNullable(SecurityContextHolder.getContext())
                .map(SecurityContext::getAuthentication)
                .map(Authentication::getName);
    }
}

// 2. Create a base entity
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    @CreatedBy
    @Column(updatable = false)
    private String createdBy;

    @LastModifiedBy
    private String updatedBy;
}

// 3. Extend it
@Entity
public class Order extends BaseEntity {
    @Id @GeneratedValue
    private Long id;
    private BigDecimal total;
}
```

Fields are automatically populated on persist and update.

---

## 14. Flyway / Liquibase

### Q27: What is database migration and how does Flyway work?

**Answer:** Database migration tools version-control your schema changes, ensuring consistent database state across environments.

**Flyway:**
```
src/main/resources/db/migration/
  V1__Create_users_table.sql
  V2__Add_email_column.sql
  V3__Create_orders_table.sql
```

Naming convention: `V{version}__{description}.sql`

```sql
-- V1__Create_users_table.sql
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL
);
```

```properties
# application.properties
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
```

**Flyway vs Liquibase:**

| Feature | Flyway | Liquibase |
|---|---|---|
| Format | Plain SQL | XML, YAML, JSON, SQL |
| Rollback (free) | No (Pro only) | Yes |
| Learning curve | Lower | Higher |
| DB-agnostic migrations | No (write SQL per DB) | Yes (abstract changesets) |

---

## 15. Projections

### Q28: What are the types of projections in Spring Data JPA?

**Answer:**

**1. Interface-based (closed projection):**
```java
public interface UserNameOnly {
    String getFirstName();
    String getLastName();

    // SpEL expression
    @Value("#{target.firstName + ' ' + target.lastName}")
    String getFullName();
}

List<UserNameOnly> findByRole(String role);
// SELECT first_name, last_name FROM users WHERE role = ?
```

**2. Class-based (DTO projection):**
```java
public record UserDto(String firstName, String email) {}

@Query("SELECT new com.app.dto.UserDto(u.firstName, u.email) FROM User u WHERE u.role = :role")
List<UserDto> findUserDtosByRole(@Param("role") String role);
```

**3. Dynamic projection:**
```java
<T> List<T> findByRole(String role, Class<T> type);

// Usage:
List<UserNameOnly> names = userRepo.findByRole("ADMIN", UserNameOnly.class);
List<UserDto> dtos = userRepo.findByRole("ADMIN", UserDto.class);
```

> **Performance tip:** Projections that select fewer columns generate more efficient SQL. Always prefer projections over full entity loading for read-only use cases.

---

## 16. Specifications

### Q29: How do you build dynamic queries with JpaSpecificationExecutor?

**Answer:**

```java
public interface UserRepository extends JpaRepository<User, Long>,
                                        JpaSpecificationExecutor<User> {
}
```

```java
public class UserSpecs {

    public static Specification<User> hasRole(String role) {
        return (root, query, cb) -> cb.equal(root.get("role"), role);
    }

    public static Specification<User> nameLike(String name) {
        return (root, query, cb) -> cb.like(root.get("name"), "%" + name + "%");
    }

    public static Specification<User> ageGreaterThan(int age) {
        return (root, query, cb) -> cb.greaterThan(root.get("age"), age);
    }
}

// Usage — combine with AND/OR
Specification<User> spec = Specification
    .where(UserSpecs.hasRole("ADMIN"))
    .and(UserSpecs.nameLike("John"))
    .or(UserSpecs.ageGreaterThan(30));

List<User> users = userRepo.findAll(spec);
Page<User> page = userRepo.findAll(spec, PageRequest.of(0, 20));
```

Ideal for **search/filter** endpoints with optional parameters.

---

## 17. @Modifying Queries

### Q30: How do bulk updates work with @Modifying?

**Answer:**

```java
@Modifying
@Transactional
@Query("UPDATE User u SET u.active = false WHERE u.lastLogin < :date")
int deactivateInactiveUsers(@Param("date") LocalDateTime date);
```

**Critical point:** `@Modifying` queries bypass the persistence context — they execute **directly against the database**. Managed entities in the current session are now **stale**.

```java
@Modifying(clearAutomatically = true)  // clears persistence context after execution
@Query("UPDATE User u SET u.active = false WHERE u.id = :id")
void deactivateUser(@Param("id") Long id);
```

| Attribute | Effect |
|---|---|
| `clearAutomatically = true` | Calls `em.clear()` after the query — evicts all managed entities |
| `flushAutomatically = true` | Calls `em.flush()` before the query — ensures pending changes are written |

> **Trap:** If you don't set `clearAutomatically = true`, subsequent `findById()` calls may return **stale cached data** from the first-level cache.

---

## 18. Scenario-Based Questions

### Q31: Scenario — "save() is not persisting my entity to the database."

**Answer:** Debugging checklist:

1. **Is there a `@Transactional` on the service method?** Without a transaction, changes won't commit.
2. **Is the entity using a manually assigned ID?** `save()` calls `merge()` for non-new entities. If the ID doesn't exist in DB, it still works but less efficiently.
3. **Is the method public?** Spring AOP proxies only work on public methods.
4. **Is it a self-invocation?** Calling from within the same bean bypasses the proxy.
5. **Is the entity's `isNew()` returning unexpected value?** Check ID strategy — wrapper type (`Long`) with null = new; primitive (`long`) with 0 = new.
6. **Is an exception being silently caught?** Transaction might be rolling back inside a try-catch.

```java
// Common mistake
@Service
public class UserService {
    @Transactional
    private void saveUser(User user) {  // PRIVATE — proxy can't intercept!
        userRepo.save(user);
    }
}
```

---

### Q32: Scenario — "@Transactional not rolling back on exception."

**Answer:**

```java
// Problem 1: Checked exception
@Transactional
public void importData() throws IOException {
    repo.save(entity);
    throw new IOException("fail");  // NOT rolled back! Checked exception.
}
// Fix: @Transactional(rollbackFor = Exception.class)

// Problem 2: Exception caught internally
@Transactional
public void processOrder() {
    try {
        paymentService.charge();
    } catch (Exception e) {
        log.error("Payment failed", e);
        // Transaction will COMMIT because exception didn't propagate
    }
}
// Fix: rethrow or call TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()

// Problem 3: Self-invocation
public void outer() {
    this.inner();  // proxy bypassed, @Transactional ignored
}
@Transactional
public void inner() { ... }
```

---

### Q33: Scenario — "LazyInitializationException — could not initialize proxy — no Session."

**Answer:** The entity's lazy association is accessed **after the Hibernate session is closed**.

```java
// Problem:
@Transactional
public Order getOrder(Long id) {
    return orderRepo.findById(id).get();
}
// Session closes when @Transactional method returns

// In controller:
Order order = orderService.getOrder(1L);
order.getItems().size();  // BOOM — session closed

// Fix 1: Eager fetch in query
@Query("SELECT o FROM Order o JOIN FETCH o.items WHERE o.id = :id")
Optional<Order> findByIdWithItems(Long id);

// Fix 2: @EntityGraph
@EntityGraph(attributePaths = {"items"})
Optional<Order> findById(Long id);

// Fix 3: DTO projection — avoid entity graph entirely
@Query("SELECT new com.app.dto.OrderDto(o.id, o.total) FROM Order o WHERE o.id = :id")
OrderDto findOrderDto(Long id);

// Fix 4 (anti-pattern): Hibernate.initialize()
@Transactional
public Order getOrderWithItems(Long id) {
    Order order = orderRepo.findById(id).get();
    Hibernate.initialize(order.getItems());
    return order;
}
```

---

### Q34: Scenario — "N+1 queries are destroying our API performance."

**Answer:**

**Detection:**
```properties
# Enable SQL logging
logging.level.org.hibernate.SQL=DEBUG
logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE
# Or use spring.jpa.show-sql=true (less control)
```

Look for patterns like:
```sql
SELECT * FROM orders                           -- 1 query
SELECT * FROM order_items WHERE order_id = 1   -- } 
SELECT * FROM order_items WHERE order_id = 2   -- } N queries
SELECT * FROM order_items WHERE order_id = 3   -- }
...
```

**Fix — choose based on context:**

```java
// Option 1: JOIN FETCH (best for single association)
@Query("SELECT o FROM Order o JOIN FETCH o.items")
List<Order> findAllWithItems();

// Option 2: @EntityGraph (declarative, supports multiple paths)
@EntityGraph(attributePaths = {"items", "customer"})
List<Order> findAll();

// Option 3: @BatchSize (global optimization, no query changes)
@BatchSize(size = 50)
@OneToMany(mappedBy = "order")
private List<OrderItem> items;
// Fires: SELECT * FROM order_items WHERE order_id IN (?, ?, ... 50)

// Option 4: DTO projection (no entities = no N+1)
@Query("SELECT new com.app.dto.OrderSummary(o.id, o.total, COUNT(i)) " +
       "FROM Order o LEFT JOIN o.items i GROUP BY o.id, o.total")
List<OrderSummary> findSummaries();
```

> **Trap with JOIN FETCH:** Cannot use `JOIN FETCH` with `Pageable` for collections (`@OneToMany`). Hibernate fetches ALL data and paginates **in memory** (with a warning). Use `@BatchSize` or DTO projection for paginated collection fetching.

---

### Q35: Scenario — "Detached entity passed to persist."

**Answer:** You're calling `persist()` on an entity that already has an ID (detached state).

```java
// Problem:
User user = userRepo.findById(1L).get();
entityManager.detach(user);
user.setName("Updated");
entityManager.persist(user);  // ERROR: detached entity passed to persist

// Fix: use merge() for detached entities
User managed = entityManager.merge(user);

// Or with Spring Data:
userRepo.save(user);  // save() internally calls merge() when isNew() is false
```

Common cause: Serializing an entity (e.g., storing in HTTP session or Redis), then trying to persist it in a new transaction.

---

### Q36: Scenario — "OptimisticLockException in high-concurrency checkout."

**Answer:** Multiple users updating the same product stock simultaneously.

```java
@Entity
public class Product {
    @Id private Long id;
    @Version private Integer version;
    private int stock;
}

// Two concurrent requests both read stock = 10, version = 1
// TX1: UPDATE stock=9, version=2 WHERE id=1 AND version=1 → SUCCESS
// TX2: UPDATE stock=9, version=2 WHERE id=1 AND version=1 → 0 rows updated → EXCEPTION
```

**Solutions:**
```java
// Solution 1: Retry with @Retryable
@Retryable(retryFor = OptimisticLockException.class,
           maxAttempts = 3,
           backoff = @Backoff(delay = 100))
@Transactional
public void decrementStock(Long productId) {
    Product p = productRepo.findById(productId).orElseThrow();
    p.setStock(p.getStock() - 1);
}

// Solution 2: Pessimistic lock for hot resources
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM Product p WHERE p.id = :id")
Product findByIdWithLock(@Param("id") Long id);

// Solution 3: Atomic DB update (bypass JPA entirely)
@Modifying
@Query("UPDATE Product p SET p.stock = p.stock - 1 WHERE p.id = :id AND p.stock > 0")
int decrementStock(@Param("id") Long id);
// Returns 1 if successful, 0 if out of stock
```

---

## 19. Advanced Topics

### Q37: What is the difference between `getOne()` / `getReferenceById()` and `findById()`?

**Answer:**

| Method | SQL Executed | Returns | On Not Found |
|---|---|---|---|
| `findById(id)` | Immediately | `Optional<T>` (real entity) | `Optional.empty()` |
| `getReferenceById(id)` | **Deferred** (proxy) | Proxy object | `EntityNotFoundException` on access |

```java
// findById — immediate SELECT
Optional<User> user = userRepo.findById(1L);  // SQL fires NOW

// getReferenceById — returns proxy, no SQL until a field is accessed
User ref = userRepo.getReferenceById(1L);  // No SQL yet
ref.getName();  // SQL fires HERE (or EntityNotFoundException if not found)
```

`getReferenceById()` is useful when you only need the entity reference for setting a relationship:
```java
Order order = new Order();
order.setCustomer(customerRepo.getReferenceById(customerId));
// Only needs the proxy with ID — no need to load Customer from DB
orderRepo.save(order);
```

---

### Q38: What is `@Transactional(readOnly = true)` and does it improve performance?

**Answer:** Yes, it can improve performance in several ways:

1. **Hibernate skips dirty checking** — no snapshot comparison at flush time.
2. **No flush at end of transaction** — saves time.
3. **JDBC driver optimizations** — some drivers (e.g., MySQL) route read-only to replicas.
4. **Connection pool hints** — connection can be flagged for read replica routing.

```java
@Service
public class ReportService {

    @Transactional(readOnly = true)
    public List<OrderSummary> generateReport() {
        return orderRepo.findAllSummaries();  // No dirty checking overhead
    }
}
```

> **Trap:** `readOnly = true` does NOT prevent writes. If you call `save()`, it will still persist. It's an **optimization hint**, not a constraint.

---

### Q39: How does Spring Data handle custom repository implementations?

**Answer:**

```java
// 1. Define custom interface
public interface UserRepositoryCustom {
    List<User> findUsersWithComplexCriteria(SearchFilter filter);
}

// 2. Implement it (name MUST end with "Impl" by default)
public class UserRepositoryCustomImpl implements UserRepositoryCustom {
    @PersistenceContext
    private EntityManager em;

    @Override
    public List<User> findUsersWithComplexCriteria(SearchFilter filter) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<User> query = cb.createQuery(User.class);
        Root<User> root = query.from(User.class);
        // ... complex criteria logic
        return em.createQuery(query).getResultList();
    }
}

// 3. Extend both interfaces
public interface UserRepository extends JpaRepository<User, Long>,
                                        UserRepositoryCustom {
    // derived methods + custom methods
}
```

---

### Q40: What are the common `spring.jpa.hibernate.ddl-auto` values and when to use them?

**Answer:**

| Value | Behavior | Use In |
|---|---|---|
| `none` | Do nothing | **Production** (use Flyway/Liquibase) |
| `validate` | Validate schema matches entities, no changes | **Production** |
| `update` | Add new columns/tables, never drops | **Development** (risky in prod) |
| `create` | Drop and recreate on startup | **Testing** |
| `create-drop` | Create on startup, drop on shutdown | **Unit tests** |

```properties
# Dev
spring.jpa.hibernate.ddl-auto=update

# Production — NEVER use update/create
spring.jpa.hibernate.ddl-auto=validate
spring.flyway.enabled=true
```

> **Trap:** `update` does NOT drop columns or modify column types. It only adds. Schema drift will accumulate over time. Always use Flyway/Liquibase in production.

---

### Q41: How do you handle bidirectional relationships correctly?

**Answer:** In bidirectional relationships, one side is the **owner** (has the foreign key) and the other is the **inverse** (`mappedBy`).

```java
@Entity
public class Order {
    @Id @GeneratedValue
    private Long id;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    // Convenience methods to keep both sides in sync
    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    public void removeItem(OrderItem item) {
        items.remove(item);
        item.setOrder(null);
    }
}

@Entity
public class OrderItem {
    @Id @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")  // This side OWNS the relationship
    private Order order;
}
```

> **Trap:** Only changes on the **owning side** are persisted. Setting `order.getItems().add(item)` without `item.setOrder(order)` means the foreign key column won't be updated. Always maintain both sides.

---

### Q42: What cascade types are available and when should you use each?

**Answer:**

| Cascade Type | Effect |
|---|---|
| `PERSIST` | `em.persist(parent)` cascades to child |
| `MERGE` | `em.merge(parent)` cascades to child |
| `REMOVE` | `em.remove(parent)` cascades to child |
| `REFRESH` | `em.refresh(parent)` cascades to child |
| `DETACH` | `em.detach(parent)` cascades to child |
| `ALL` | All of the above |

```java
// Common setup for parent-child
@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
private List<OrderItem> items;
```

- `orphanRemoval = true`: Removing an item from the collection deletes it from DB.
- **Never use `CascadeType.ALL` on `@ManyToOne`** — deleting a child should NOT delete the parent.

```java
// DANGEROUS — deleting an OrderItem deletes the entire Order!
@ManyToOne(cascade = CascadeType.ALL)
private Order order;  // DON'T DO THIS
```

---

### Q43: How do you configure connection pooling with HikariCP in Spring Boot?

**Answer:** Spring Boot uses HikariCP by default.

```properties
# Pool sizing
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5

# Timeout settings
spring.datasource.hikari.connection-timeout=30000    # 30s — wait for connection from pool
spring.datasource.hikari.idle-timeout=600000          # 10min — idle connection lifetime
spring.datasource.hikari.max-lifetime=1800000         # 30min — total connection lifetime

# Leak detection
spring.datasource.hikari.leak-detection-threshold=60000  # 60s — log warning if connection not returned
```

> **Sizing rule of thumb:** `pool_size = (core_count * 2) + effective_spindle_count`. For most web apps with SSDs, 10-20 connections handles hundreds of concurrent users.

> **Trap:** Setting pool size too high causes MORE contention at the database level (lock contention, context switching). A common mistake is setting `maximum-pool-size=100`.

---

### Q44: What is the difference between JPQL, Criteria API, and QueryDSL?

**Answer:**

| Approach | Type Safety | Dynamic? | Readability |
|---|---|---|---|
| JPQL (`@Query`) | No (strings) | No (static) | High |
| Criteria API | Yes (metamodel) | Yes | Low (verbose) |
| QueryDSL | Yes (Q-classes) | Yes | High |

```java
// JPQL
@Query("SELECT u FROM User u WHERE u.age > :age AND u.role = :role")
List<User> findUsers(@Param("age") int age, @Param("role") String role);

// Criteria API
CriteriaBuilder cb = em.getCriteriaBuilder();
CriteriaQuery<User> cq = cb.createQuery(User.class);
Root<User> root = cq.from(User.class);
cq.select(root).where(
    cb.and(
        cb.greaterThan(root.get("age"), age),
        cb.equal(root.get("role"), role)
    )
);

// QueryDSL
QUser user = QUser.user;
List<User> result = queryFactory
    .selectFrom(user)
    .where(user.age.gt(age).and(user.role.eq(role)))
    .fetch();
```

> **Recommendation:** Use JPQL for static queries, Specifications for simple dynamic filters, QueryDSL for complex dynamic queries.

---

### Q45: How do you test repositories with @DataJpaTest?

**Answer:**

```java
@DataJpaTest  // Configures in-memory DB, scans @Entity and repositories ONLY
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;  // Wrapper around EntityManager

    @Test
    void findByEmail_shouldReturnUser() {
        // Given
        User user = new User("Alice", "alice@example.com");
        entityManager.persistAndFlush(user);

        // When
        Optional<User> found = userRepository.findByEmail("alice@example.com");

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Alice");
    }

    @Test
    void findByEmail_shouldReturnEmpty_whenNotFound() {
        Optional<User> found = userRepository.findByEmail("nonexistent@example.com");
        assertThat(found).isEmpty();
    }
}
```

`@DataJpaTest`:
- Auto-configures an embedded database (H2, HSQL, Derby).
- Scans for `@Entity` classes and Spring Data repositories.
- Each test is `@Transactional` and rolls back after completion.
- Does **not** load `@Service`, `@Controller`, or other beans.

---

### Q46: What are named entity graphs and how do they differ from ad-hoc entity graphs?

**Answer:**

```java
// Named entity graph — defined on the entity
@Entity
@NamedEntityGraph(
    name = "Order.withItemsAndCustomer",
    attributeNodes = {
        @NamedAttributeNode("items"),
        @NamedAttributeNode("customer")
    }
)
public class Order {
    @OneToMany(mappedBy = "order") private List<OrderItem> items;
    @ManyToOne private Customer customer;
}

// Usage in repository
@EntityGraph("Order.withItemsAndCustomer")
List<Order> findAll();

// Ad-hoc entity graph — defined at query level
@EntityGraph(attributePaths = {"items", "customer"})
List<Order> findByStatus(String status);
```

| Type | Defined At | Reusable | Flexibility |
|---|---|---|---|
| Named (`@NamedEntityGraph`) | Entity class | Yes | Low (fixed at compile time) |
| Ad-hoc (`attributePaths`) | Repository method | No | High (per-query) |

---

### Q47: What does `spring.jpa.properties.hibernate.default_batch_fetch_size` do?

**Answer:** It's a **global** equivalent of `@BatchSize` — applies to ALL lazy associations.

```properties
spring.jpa.properties.hibernate.default_batch_fetch_size=25
```

Instead of N+1 queries for lazy associations, Hibernate batches the proxy initialization:
```sql
-- Without batch fetching: N queries
SELECT * FROM order_items WHERE order_id = 1;
SELECT * FROM order_items WHERE order_id = 2;
...

-- With batch_fetch_size=25: ceil(N/25) queries
SELECT * FROM order_items WHERE order_id IN (1, 2, 3, ..., 25);
```

> **This is the easiest N+1 fix** — a single property, no code changes. Set it to 25-50 as a project-wide default.

---

### Q48: What is the difference between `@GeneratedValue` strategies?

**Answer:**

| Strategy | Mechanism | When ID Assigned | Batch Insert Support |
|---|---|---|---|
| `IDENTITY` | DB auto-increment (`SERIAL`, `AUTO_INCREMENT`) | After INSERT | No (breaks batching) |
| `SEQUENCE` | DB sequence object | Before INSERT | Yes |
| `TABLE` | Separate table for IDs | Before INSERT | Yes (but slow) |
| `AUTO` | Provider chooses | Depends on chosen strategy | Depends |

```java
// Best for PostgreSQL / Oracle — supports batch inserts
@Id
@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_seq")
@SequenceGenerator(name = "user_seq", sequenceName = "user_sequence", allocationSize = 50)
private Long id;

// Common for MySQL — but prevents Hibernate batch inserts
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;
```

> **Trap:** `IDENTITY` forces Hibernate to execute INSERT immediately (to get the generated ID), disabling JDBC batch inserts. Use `SEQUENCE` with large `allocationSize` for high-throughput systems.

---

### Q49: How does `@Transactional` interact with Spring's exception hierarchy?

**Answer:** Spring translates vendor exceptions into a consistent hierarchy:

```
DataAccessException (abstract)
├── NonTransientDataAccessException
│   ├── DataIntegrityViolationException  ← unique constraint, FK violation
│   ├── EmptyResultDataAccessException   ← deleteById with nonexistent ID
│   └── IncorrectResultSizeDataAccessException
├── TransientDataAccessException
│   ├── ConcurrencyFailureException      ← optimistic lock
│   └── QueryTimeoutException
└── RecoverableDataAccessException
```

This translation requires `@Repository` on custom DAO classes (auto-applied for Spring Data interfaces via `PersistenceExceptionTranslationPostProcessor`).

```java
@Transactional
public void safeCreate(User user) {
    try {
        userRepo.save(user);
    } catch (DataIntegrityViolationException ex) {
        // Unique constraint violation — handle gracefully
        throw new DuplicateEmailException(user.getEmail());
    }
}
```

---

### Q50: Summary — JPA/Hibernate configuration cheat sheet for production.

**Answer:**

```properties
# ---- DataSource & Pool ----
spring.datasource.url=jdbc:postgresql://localhost:5432/mydb
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.leak-detection-threshold=60000

# ---- JPA / Hibernate ----
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.default_batch_fetch_size=25
spring.jpa.properties.hibernate.jdbc.batch_size=25
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true
spring.jpa.properties.hibernate.generate_statistics=false

# ---- Second-level Cache ----
spring.jpa.properties.hibernate.cache.use_second_level_cache=true
spring.jpa.properties.hibernate.cache.use_query_cache=true

# ---- Schema Migration ----
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration

# ---- SQL Logging (dev only) ----
# logging.level.org.hibernate.SQL=DEBUG
# logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE
```

**Checklist for production readiness:**
- [ ] `ddl-auto=validate` or `none`
- [ ] `open-in-view=false`
- [ ] `default_batch_fetch_size` set (25-50)
- [ ] Schema managed by Flyway or Liquibase
- [ ] Connection pool properly sized
- [ ] Leak detection enabled
- [ ] SQL logging OFF in production
- [ ] `@Transactional(readOnly = true)` on read methods
- [ ] All `@ManyToOne` set to `FetchType.LAZY`
- [ ] No N+1 queries (verified with integration tests)
