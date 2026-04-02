# Database & Caching for Java Backend Engineers — Complete Interview Guide

> Covering SQL optimization & indexing, transactions & isolation levels, Hibernate/JPA performance tuning, Redis caching, cache invalidation strategies, database migrations (Flyway/Liquibase), Elasticsearch basics, and connection pooling — with 50+ interview Q&A and real-world scenarios.

---

## Table of Contents

- [Part 1 — Theory & Concept Questions](#part-1--theory--concept-questions)
  - [Section A: SQL Fundamentals & Indexing](#section-a-sql-fundamentals--indexing)
  - [Section B: Transactions & Isolation Levels](#section-b-transactions--isolation-levels)
  - [Section C: Hibernate / JPA Performance](#section-c-hibernate--jpa-performance)
  - [Section D: Connection Pooling](#section-d-connection-pooling)
  - [Section E: Caching Fundamentals & Redis](#section-e-caching-fundamentals--redis)
  - [Section F: Cache Patterns & Invalidation](#section-f-cache-patterns--invalidation)
  - [Section G: Database Migrations](#section-g-database-migrations)
  - [Section H: Elasticsearch Basics](#section-h-elasticsearch-basics)
- [Part 2 — Scenario-Based Questions](#part-2--scenario-based-questions)

---

## Part 1 — Theory & Concept Questions

### Section A: SQL Fundamentals & Indexing

---

**Q1. Explain the different types of database indexes and when to use each.**

**Answer:**

| Index Type | Structure | Best For | Example |
|---|---|---|---|
| **B-Tree** (default) | Balanced tree | Equality, range queries, sorting | `WHERE age > 25`, `ORDER BY name` |
| **Hash** | Hash table | Exact equality only | `WHERE id = 123` (rare in practice) |
| **GIN** (Generalized Inverted) | Inverted index | Full-text search, JSONB, arrays | `WHERE tags @> '{java}'` |
| **GiST** (Generalized Search Tree) | R-tree | Geospatial, range types | `WHERE location <-> point(40.7, -74.0)` |
| **BRIN** (Block Range) | Min/max per block | Large tables with natural ordering | `WHERE created_at > '2026-01-01'` (append-only) |
| **Composite** | Multi-column B-Tree | Multi-column queries | `WHERE status = 'ACTIVE' AND type = 'PREMIUM'` |
| **Partial** | Filtered index | Queries on subset of rows | `WHERE status = 'PENDING'` (if most rows are COMPLETED) |
| **Covering** | Includes extra columns | Avoid table lookup | `INCLUDE (name, email)` for index-only scans |

**Composite index column ordering matters:**

```sql
-- Index: (status, created_at, customer_id)

-- ✅ Uses index (left-to-right prefix)
WHERE status = 'ACTIVE'
WHERE status = 'ACTIVE' AND created_at > '2026-01-01'
WHERE status = 'ACTIVE' AND created_at > '2026-01-01' AND customer_id = 42

-- ❌ Cannot use index (skips 'status')
WHERE created_at > '2026-01-01'
WHERE customer_id = 42
```

**Rule of thumb for column order:** Equality columns first → Range columns last → Most selective first within equals.

---

**Q2. How do you analyze and optimize a slow SQL query?**

**Answer:**

**Step 1 — Use EXPLAIN ANALYZE:**
```sql
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT o.id, o.total, c.name
FROM orders o
JOIN customers c ON o.customer_id = c.id
WHERE o.status = 'PENDING'
  AND o.created_at > '2026-01-01'
ORDER BY o.created_at DESC
LIMIT 20;
```

**Step 2 — Read the execution plan:**
```
Limit  (cost=1523.45..1523.50 rows=20 width=64) (actual time=245.123..245.156 rows=20 loops=1)
  -> Sort  (cost=1523.45..1534.67 rows=4489 width=64) (actual time=245.120..245.140 rows=20 loops=1)
        Sort Key: o.created_at DESC
        Sort Method: top-N heapsort  Memory: 28kB
        ->  Nested Loop  (cost=0.87..1401.23 rows=4489 width=64) (actual time=0.045..230.456 rows=4489 loops=1)
              ->  Seq Scan on orders o  (cost=0.00..1145.00 rows=4489 width=48) (actual time=0.032..215.789 rows=4489 loops=1)
                    Filter: (status = 'PENDING' AND created_at > '2026-01-01')
                    Rows Removed by Filter: 95511
              ->  Index Scan using customers_pkey on customers c  (cost=0.29..0.31 rows=1 width=20) (actual time=0.002..0.002 rows=1 loops=4489)
```

**Red flags to look for:**

| Red Flag | Meaning | Fix |
|---|---|---|
| `Seq Scan` on large table | Full table scan — no index used | Add appropriate index |
| `Rows Removed by Filter: 95511` | Scanned 100K rows, kept 4.5K | Index on filter columns |
| `Sort Method: external merge` | Data too large for memory sort | Add index with sort order |
| `Nested Loop` with high `loops` | Repeated for every row | Consider Hash Join, add index |
| cost/actual time mismatch | Stale statistics | `ANALYZE orders;` |

**Step 3 — Add index:**
```sql
CREATE INDEX idx_orders_status_created ON orders (status, created_at DESC)
  WHERE status = 'PENDING';  -- Partial index: only index PENDING rows
```

**After optimization:**
```
Limit → Index Scan using idx_orders_status_created
  actual time=0.045..0.123 rows=20
```
Query drops from 245ms to 0.1ms.

---

**Q3. What is the difference between clustered and non-clustered indexes?**

**Answer:**

| Aspect | Clustered Index | Non-Clustered Index |
|---|---|---|
| Data storage | Data physically sorted by index key | Separate structure pointing to data |
| Per table | **One** only (usually primary key) | Multiple allowed |
| Lookup | Direct — data is in the index leaf | Indirect — index → pointer → table row |
| Range queries | Very fast (data is contiguous) | Slower (may need random I/O) |

**PostgreSQL note:** PostgreSQL doesn't have true clustered indexes. The `CLUSTER` command physically reorders data once but doesn't maintain order. Use `BRIN` indexes for similar benefit on naturally ordered data.

**MySQL (InnoDB):**
- Primary key IS the clustered index (data stored in PK B-tree)
- Secondary indexes store the PK value, requiring a double lookup

```
Non-clustered index lookup:
  Index B-tree → finds PK value → PK B-tree → finds data row
  (called "bookmark lookup" or "index seek + key lookup")
```

---

**Q4. What are common SQL anti-patterns that Java developers write?**

**Answer:**

| Anti-Pattern | Problem | Fix |
|---|---|---|
| `SELECT *` | Fetches unnecessary columns, prevents covering index | Select only needed columns |
| `WHERE function(column)` | Prevents index usage | Rewrite: `WHERE column > ?` |
| `LIKE '%search%'` | Leading wildcard = full scan | Full-text search (GIN index) or Elasticsearch |
| `IN (SELECT ...)` correlated subquery | N+1 at SQL level | Rewrite as JOIN |
| `ORDER BY RAND()` | Sorts entire table | Pre-compute random selection |
| Missing pagination | Returns millions of rows | `LIMIT/OFFSET` or keyset pagination |
| Implicit type conversion | `WHERE varchar_col = 123` | Match types explicitly |

**Keyset pagination (better than OFFSET):**
```sql
-- BAD: OFFSET skips rows one by one (O(n) for page 1000)
SELECT * FROM orders ORDER BY id LIMIT 20 OFFSET 20000;

-- GOOD: Keyset pagination (O(1) for any page)
SELECT * FROM orders WHERE id > :last_seen_id ORDER BY id LIMIT 20;
```

---

**Q5. Explain database normalization levels and when to denormalize.**

**Answer:**

| Normal Form | Rule | Example Violation |
|---|---|---|
| **1NF** | No repeating groups, atomic values | `tags = "java,spring,docker"` in one column |
| **2NF** | No partial dependencies (all columns depend on full PK) | In (order_id, product_id, product_name): product_name depends only on product_id |
| **3NF** | No transitive dependencies | customer_city depends on customer_id, not on order_id |
| **BCNF** | Every determinant is a candidate key | Rare edge cases in 3NF |

**When to denormalize:**

| Scenario | Denormalization | Benefit |
|---|---|---|
| Dashboard queries joining 7 tables | Materialized view | Single table scan, fast reads |
| Product name shown on every order | Store product_name_snapshot in orders | No JOIN needed, historical accuracy |
| User profile with address | Embed address in users table | Simpler queries |
| Analytics / reporting | Star schema (fact + dimension tables) | Optimized for OLAP queries |
| High-read, low-write workload | Computed/cached columns | Read performance |

**Rule of thumb:** Normalize for writes (transactional systems), denormalize for reads (analytics, caching, read-heavy APIs).

---

### Section B: Transactions & Isolation Levels

---

**Q6. Explain database isolation levels and the anomalies each prevents.**

**Answer:**

| Isolation Level | Dirty Read | Non-Repeatable Read | Phantom Read | Performance |
|---|---|---|---|---|
| **READ UNCOMMITTED** | ❌ Possible | ❌ Possible | ❌ Possible | Fastest |
| **READ COMMITTED** | ✅ Prevented | ❌ Possible | ❌ Possible | Fast (PostgreSQL default) |
| **REPEATABLE READ** | ✅ Prevented | ✅ Prevented | ❌ Possible* | Medium (MySQL default) |
| **SERIALIZABLE** | ✅ Prevented | ✅ Prevented | ✅ Prevented | Slowest |

*PostgreSQL's REPEATABLE READ also prevents phantom reads (uses MVCC snapshots).

**Anomaly definitions:**

```
Dirty Read:           Transaction A reads uncommitted data from Transaction B.
                      If B rolls back, A has read "ghost" data.

Non-Repeatable Read:  Transaction A reads row X. Transaction B updates row X and commits.
                      Transaction A re-reads row X and gets a DIFFERENT value.

Phantom Read:         Transaction A queries "WHERE status = 'ACTIVE'" → 10 rows.
                      Transaction B inserts a new ACTIVE row and commits.
                      Transaction A re-queries → 11 rows (phantom row appeared).
```

**Spring Boot configuration:**
```java
@Transactional(isolation = Isolation.READ_COMMITTED)  // Default for most use cases
public void transferMoney(Long fromId, Long toId, BigDecimal amount) {
    // ...
}

@Transactional(isolation = Isolation.SERIALIZABLE)  // For critical financial operations
public void reconcileAccounts() {
    // ...
}
```

---

**Q7. How does PostgreSQL's MVCC (Multi-Version Concurrency Control) work?**

**Answer:**

MVCC allows readers and writers to work without blocking each other.

```
Transaction 100 inserts row: {id=1, name="Alice", xmin=100, xmax=∞}

Transaction 200 updates row: 
  Old version: {id=1, name="Alice",   xmin=100, xmax=200}  ← marked as expired
  New version: {id=1, name="Alicia",  xmin=200, xmax=∞}    ← new tuple

Transaction 150 (started before 200) still sees "Alice" 
  because 150 < 200, so the new version is "in the future"
```

| Concept | Description |
|---|---|
| `xmin` | Transaction ID that created this row version |
| `xmax` | Transaction ID that deleted/updated this row version (∞ if current) |
| Snapshot | Each transaction sees a frozen view of which transactions were committed |
| VACUUM | Cleans up old row versions that no transaction can see anymore |

**Why this matters for Java engineers:**
- **No read locks** — SELECT never blocks UPDATE, UPDATE never blocks SELECT
- **VACUUM is essential** — without it, table bloat grows unboundedly
- **Long-running transactions are dangerous** — they prevent VACUUM from cleaning old versions y

```sql
-- Find long-running transactions that block VACUUM
SELECT pid, now() - xact_start AS duration, state, query
FROM pg_stat_activity
WHERE state != 'idle'
ORDER BY duration DESC;
```

---

**Q8. What is the difference between optimistic and pessimistic locking? When do you use each?**

**Answer:**

| Aspect | Optimistic Locking | Pessimistic Locking |
|---|---|---|
| Mechanism | Version column check at commit time | Database row lock (SELECT FOR UPDATE) |
| Blocking | No locks held — concurrent reads OK | Blocks other transactions |
| Conflict handling | Throws exception on version mismatch | No conflicts — waits for lock |
| Best for | Low contention (most updates succeed) | High contention (conflicts likely) |
| Performance | Better under low contention | Better under high contention |
| Deadlock risk | None | Possible |

**Optimistic locking with JPA:**
```java
@Entity
public class Product {
    @Id
    private Long id;
    
    @Version   // JPA manages this automatically
    private Long version;
    
    private int stock;
}

// In service:
@Transactional
public void reduceStock(Long productId) {
    Product product = productRepository.findById(productId)
            .orElseThrow();
    product.setStock(product.getStock() - 1);
    productRepository.save(product);
    // If version changed since read → throws OptimisticLockException
}
```

Generated SQL:
```sql
UPDATE product SET stock = 9, version = 2 WHERE id = 1 AND version = 1;
-- If 0 rows updated → version changed → OptimisticLockException
```

**Pessimistic locking with JPA:**
```java
@Query("SELECT p FROM Product p WHERE p.id = :id")
@Lock(LockModeType.PESSIMISTIC_WRITE)
Optional<Product> findByIdForUpdate(@Param("id") Long id);

// Generated SQL:
// SELECT * FROM product WHERE id = 1 FOR UPDATE;
// Other transactions block until this one commits
```

**Decision guide:**
```
Is the resource updated by many concurrent users? 
  → Yes: Pessimistic (seat booking, inventory decrement)
  → No:  Optimistic (user profile update, content editing)
```

---

**Q9. Explain the `@Transactional` annotation internals in Spring Boot.**

**Answer:**

```
Method call flow:

Caller → Spring Proxy → Transaction Interceptor → Actual Method → Commit/Rollback

1. Proxy intercepts the call
2. TransactionInterceptor checks @Transactional attributes
3. PlatformTransactionManager.getTransaction() → creates/joins transaction
4. Actual method executes
5a. Success → commit()
5b. RuntimeException → rollback()
5c. Checked exception → commit() (default behavior!)
```

**Critical behaviors:**

| Setting | Default | Gotcha |
|---|---|---|
| `propagation` | `REQUIRED` | Joins existing transaction if one exists |
| `rollbackFor` | RuntimeException only | Checked exceptions DO NOT trigger rollback! |
| `readOnly` | false | Set true for read-only → Hibernate optimizations |
| `timeout` | -1 (none) | No timeout by default — queries can hang forever |
| `isolation` | DEFAULT (DB default) | Usually READ_COMMITTED |

**Common pitfall — self-invocation:**
```java
@Service
public class OrderService {
    
    public void processOrder(Order order) {
        saveOrder(order);    // ⚠️ @Transactional is IGNORED!
    }
    
    @Transactional
    public void saveOrder(Order order) {
        // This runs WITHOUT a transaction when called from processOrder()
        // because the call bypasses the Spring proxy
    }
}
```

**Fix options:**
1. Call from another bean (inject OrderService elsewhere)
2. Use `@Transactional` on the outer method
3. Self-inject: `@Autowired private OrderService self;` then `self.saveOrder(order);`

**Propagation levels:**

| Level | Behavior |
|---|---|
| `REQUIRED` | Join existing or create new (default) |
| `REQUIRES_NEW` | Always create new (suspends existing) |
| `NESTED` | Create savepoint within existing |
| `MANDATORY` | Must have existing — throws if none |
| `SUPPORTS` | Use if exists, else non-transactional |
| `NOT_SUPPORTED` | Suspend existing, run non-transactional |
| `NEVER` | Throw if transaction exists |

---

**Q10. How do you handle distributed transactions across microservices?**

**Answer:**

**Two-Phase Commit (2PC)** — Traditional, but avoid in microservices:
```
Coordinator: "Prepare to commit?"
  Service A: "Ready"
  Service B: "Ready"
Coordinator: "Commit!"
  Service A: commits
  Service B: commits
```
Problem: Blocking, single point of failure, doesn't scale.

**Saga Pattern** — Preferred for microservices:

```
Order Saga (Choreography):

  Order Service          Payment Service       Inventory Service
       │                       │                       │
  Create Order ──────────►     │                       │
       │              Process Payment ────────────►    │
       │                       │              Reserve Inventory
       │                       │                       │
  If any step fails:           │                       │
       │              ◄──── Refund Payment ◄──── Release Inventory
  Cancel Order                 │                       │
```

**Implementation in Spring Boot:**

```java
// Orchestration-based Saga
@Service
public class OrderSagaOrchestrator {
    
    @Transactional
    public OrderResult createOrder(CreateOrderRequest request) {
        // Step 1: Create order (local transaction)
        Order order = orderService.createPendingOrder(request);
        
        try {
            // Step 2: Reserve inventory (HTTP call to inventory-service)
            inventoryClient.reserve(order.getItems());
            
            // Step 3: Process payment (HTTP call to payment-service)
            paymentClient.charge(order.getCustomerId(), order.getTotal());
            
            // Step 4: Confirm order
            order.setStatus(CONFIRMED);
            return OrderResult.success(order);
            
        } catch (InventoryException e) {
            order.setStatus(CANCELLED);
            return OrderResult.failure("Out of stock");
            
        } catch (PaymentException e) {
            // Compensating transaction: release inventory
            inventoryClient.release(order.getItems());
            order.setStatus(CANCELLED);
            return OrderResult.failure("Payment failed");
        }
    }
}
```

**Saga via events (Choreography):**
```java
// Order Service
@TransactionalEventListener
public void onOrderCreated(OrderCreatedEvent event) {
    kafkaTemplate.send("order-events", event);
}

// Payment Service
@KafkaListener(topics = "order-events")
public void handleOrderCreated(OrderCreatedEvent event) {
    try {
        paymentService.processPayment(event.getOrderId(), event.getAmount());
        kafkaTemplate.send("payment-events", new PaymentCompletedEvent(event.getOrderId()));
    } catch (Exception e) {
        kafkaTemplate.send("payment-events", new PaymentFailedEvent(event.getOrderId()));
    }
}
```

---

### Section C: Hibernate / JPA Performance

---

**Q11. What is the N+1 query problem and how do you fix it?**

**Answer:**

```java
// Entity
@Entity
public class Order {
    @OneToMany(mappedBy = "order", fetch = FetchType.LAZY)
    private List<OrderItem> items;
}

// N+1 Problem:
List<Order> orders = orderRepository.findAll();  // 1 query: SELECT * FROM orders
for (Order order : orders) {
    order.getItems().size();  // N queries: SELECT * FROM order_items WHERE order_id = ?
}
// Total: 1 + N queries (if 100 orders → 101 queries!)
```

**Fix 1 — JOIN FETCH (JPQL):**
```java
@Query("SELECT o FROM Order o JOIN FETCH o.items WHERE o.status = :status")
List<Order> findByStatusWithItems(@Param("status") String status);
// Single query: SELECT o.*, oi.* FROM orders o JOIN order_items oi ON o.id = oi.order_id
```

**Fix 2 — @EntityGraph:**
```java
@EntityGraph(attributePaths = {"items"})
List<Order> findByStatus(String status);
// Spring Data generates JOIN FETCH automatically
```

**Fix 3 — @BatchSize (for Lazy loading):**
```java
@OneToMany(mappedBy = "order")
@BatchSize(size = 20)  // Loads items for 20 orders at once
private List<OrderItem> items;
// Instead of N queries → ceil(N/20) queries
```

**Fix 4 — DTO Projection (best for read-only):**
```java
@Query("SELECT new com.app.dto.OrderSummary(o.id, o.total, SIZE(o.items)) " +
       "FROM Order o WHERE o.status = :status")
List<OrderSummary> findOrderSummaries(@Param("status") String status);
// Single query, no entity management overhead
```

| Approach | When to Use |
|---|---|
| JOIN FETCH | Always need the association, limited result set |
| @EntityGraph | Spring Data methods, flexible |
| @BatchSize | Lazy loading acceptable, reduce N+1 to N/batch |
| DTO Projection | Read-only, API responses, reporting |

---

**Q12. Explain Hibernate's first-level and second-level cache.**

**Answer:**

```
┌─────────────────────────────────────────────────────┐
│                  Application                         │
│                                                      │
│  Session 1        Session 2        Session 3         │
│  ┌──────────┐    ┌──────────┐    ┌──────────┐       │
│  │ L1 Cache │    │ L1 Cache │    │ L1 Cache │       │
│  │ (per     │    │ (per     │    │ (per     │       │
│  │  session)│    │  session)│    │  session)│       │
│  └────┬─────┘    └────┬─────┘    └────┬─────┘       │
│       └───────────────┼───────────────┘              │
│                  ┌────▼─────┐                        │
│                  │ L2 Cache │  (shared, optional)     │
│                  │ (Ehcache │                        │
│                  │  Caffeine│                        │
│                  │  Redis)  │                        │
│                  └────┬─────┘                        │
│                       │                              │
│                  ┌────▼─────┐                        │
│                  │ Database │                        │
│                  └──────────┘                        │
└─────────────────────────────────────────────────────┘
```

| Aspect | L1 Cache | L2 Cache |
|---|---|---|
| Scope | Per `EntityManager` (request) | Shared across all sessions (JVM-wide) |
| Lifecycle | Cleared when session closes | Configurable TTL, survives sessions |
| Enabled | Always (can't disable) | Must explicitly enable |
| Storage | HashMap in session | External provider (Ehcache, Caffeine, Redis) |
| Invalidation | Automatic on flush/close | Must configure |
| Best for | Repeated reads within same request | Reference data (countries, categories) |

**L2 Cache setup:**
```yaml
spring:
  jpa:
    properties:
      hibernate:
        cache:
          use_second_level_cache: true
          region.factory_class: org.hibernate.cache.jcache.JCacheRegionFactory
        javax:
          cache:
            provider: org.ehcache.jsr107.EhcacheCachingProvider
```

```java
@Entity
@Cacheable
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class Country {
    @Id
    private Long id;
    private String name;
    private String code;
}
```

**Cache strategies:**

| Strategy | Use Case | Concurrent Behavior |
|---|---|---|
| `READ_ONLY` | Reference data, enums | No writes expected |
| `READ_WRITE` | Entities with moderate updates | Soft locks, eventual consistency |
| `NONSTRICT_READ_WRITE` | Stale data acceptable | No locks, possible stale reads |
| `TRANSACTIONAL` | Full transactional consistency | JTA required, highest overhead |

---

**Q13. What are Hibernate performance tuning best practices?**

**Answer:**

| Practice | Impact | Implementation |
|---|---|---|
| Use LAZY loading by default | Prevents unnecessary JOINs | `@OneToMany(fetch = FetchType.LAZY)` |
| DTO projections for read-only | No dirty checking overhead | JPQL constructor expressions |
| Batch inserts/updates | Reduce DB roundtrips | `hibernate.jdbc.batch_size=50` |
| Avoid `EAGER` on `@ManyToOne` | Cascading JOINs | `@ManyToOne(fetch = FetchType.LAZY)` |
| Use `@ReadOnly` transactions | Skip dirty checking | `@Transactional(readOnly = true)` |
| StatelessSession for bulk ops | No L1 cache, no dirty check | Batch imports, ETL |
| Index foreign keys | Prevent full scans on JOINs | `@Index` annotation |

**Batch insert optimization:**
```yaml
spring:
  jpa:
    properties:
      hibernate:
        jdbc:
          batch_size: 50
        order_inserts: true
        order_updates: true
```

```java
@Transactional
public void importProducts(List<ProductDTO> dtos) {
    for (int i = 0; i < dtos.size(); i++) {
        entityManager.persist(toEntity(dtos.get(i)));
        if (i % 50 == 0) {    // Flush batch every 50
            entityManager.flush();
            entityManager.clear();  // Clear L1 cache to prevent OOM
        }
    }
}
```

**Stat monitoring:**
```yaml
spring:
  jpa:
    properties:
      hibernate:
        generate_statistics: true  # Enable in staging/dev only
```

Log output shows query counts, cache hit ratios, and slowest queries.

---

**Q14. How do you handle pagination efficiently with Spring Data JPA?**

**Answer:**

**Standard pagination (OFFSET-based):**
```java
Page<Order> orders = orderRepository.findByStatus("ACTIVE", PageRequest.of(0, 20));
// SQL: SELECT * FROM orders WHERE status = 'ACTIVE' LIMIT 20 OFFSET 0
```

**Problem with large offsets:**
```sql
-- Page 1000: OFFSET = 20,000
-- Database must scan and discard 20,000 rows before returning 20 → SLOW
SELECT * FROM orders WHERE status = 'ACTIVE' LIMIT 20 OFFSET 20000;
```

**Solution 1 — Keyset pagination (cursor-based):**
```java
@Query("SELECT o FROM Order o WHERE o.status = :status AND o.id > :lastId ORDER BY o.id")
List<Order> findNextPage(@Param("status") String status, @Param("lastId") Long lastId, Pageable pageable);
```
Always O(1) regardless of page number. Used by Twitter, Slack, etc.

**Solution 2 — Slice instead of Page:**
```java
Slice<Order> orders = orderRepository.findByStatus("ACTIVE", PageRequest.of(0, 20));
// Slice doesn't run COUNT(*) query — faster for "Load More" UIs
```

**Solution 3 — COUNT optimization:**
```java
// Don't use Page<> when you don't need total count
// Page runs TWO queries:
//   1. SELECT * FROM orders ... LIMIT 20 OFFSET 0
//   2. SELECT COUNT(*) FROM orders ...   ← This can be VERY slow on large tables

// Use Slice<> or List<> when possible
```

---

### Section D: Connection Pooling

---

**Q15. How does HikariCP work and how do you tune it for production?**

**Answer:**

HikariCP is the default connection pool in Spring Boot — the fastest Java connection pool.

```
┌─── Application ───────────────────────────────────────┐
│                                                        │
│  Thread 1 ──→ getConnection() ──→ ┌────────────────┐  │
│  Thread 2 ──→ getConnection() ──→ │  HikariCP Pool │  │
│  Thread 3 ──→ getConnection() ──→ │                │  │
│  Thread 4 ──→ wait...          ── │  [conn1] busy  │  │
│                                   │  [conn2] busy  │  │
│                                   │  [conn3] busy  │  │
│                                   │  [conn4] idle  │  │
│                                   │  [conn5] idle  │  │
│                                   └───────┬────────┘  │
│                                           │           │
│                                    ┌──────▼──────┐    │
│                                    │  PostgreSQL  │    │
│                                    └─────────────┘    │
└────────────────────────────────────────────────────────┘
```

**Production configuration:**
```yaml
spring:
  datasource:
    hikari:
      # Pool sizing
      maximum-pool-size: 20          # Max connections
      minimum-idle: 5                # Min idle connections
      
      # Timeouts
      connection-timeout: 5000       # Max wait for connection (5s)
      idle-timeout: 300000           # Close idle connections after 5 min
      max-lifetime: 1800000          # Recycle connections every 30 min
      
      # Validation
      validation-timeout: 3000       # Health check timeout
      keepalive-time: 60000          # Send keepalive every 60s
      
      # Leak detection
      leak-detection-threshold: 30000  # Warn if connection held > 30s
      
      # Metrics
      register-mbeans: true
      pool-name: UserServicePool
```

**Pool sizing formula:**
```
Optimal pool size = (CPU cores × 2) + effective_spindle_count

Example: 4-core server with SSD
  → Pool size = (4 × 2) + 1 = 9-10 connections

Most applications: 10-20 connections is sufficient.
More connections ≠ better performance (context switching, DB overhead).
```

**Common mistake:**
```yaml
# BAD: 100 connections per instance × 5 instances = 500 connections
maximum-pool-size: 100

# PostgreSQL default max_connections: 100
# Result: Connection refused errors!

# GOOD: Size pool based on DB limits / number of instances
# 100 max_connections / 5 instances = 20 per instance
maximum-pool-size: 20
```

**Monitoring HikariCP with Micrometer:**
```java
// Auto-exposed via Spring Boot Actuator:
// hikaricp_connections_active      — busy connections
// hikaricp_connections_idle        — available connections
// hikaricp_connections_pending     — threads waiting for connection
// hikaricp_connections_timeout_total — connection timeout count
```

If `hikaricp_connections_pending > 0` consistently → pool is too small or queries too slow.

---

### Section E: Caching Fundamentals & Redis

---

**Q16. When should you use caching? What data is a good candidate?**

**Answer:**

**Cache when:**
| Criteria | Example |
|---|---|
| Read-heavy, write-light | Product catalog (1000:1 read/write ratio) |
| Expensive to compute | ML model predictions, report aggregations |
| Slow database queries | Complex JOINs, analytics queries |
| External API calls | Third-party service responses |
| Stable data | Configuration, country lists, exchange rates |

**Don't cache:**
| Criteria | Example |
|---|---|
| Highly dynamic data | Real-time stock prices, live scores |
| User-specific, rarely reused | Search results with unique filters |
| Write-heavy | Chat messages, audit logs |
| Security-sensitive with stale risk | Permission checks (cache can grant revoked access) |
| Large, diverse data | Full database tables |

---

**Q17. Compare Spring Boot caching options: local vs distributed.**

**Answer:**

| Aspect | Local Cache (Caffeine) | Distributed Cache (Redis) |
|---|---|---|
| Speed | Sub-microsecond (in-process) | ~1ms (network hop) |
| Consistency | Per-instance (not shared) | Shared across all instances |
| Memory | JVM heap (limited) | Separate process (GBs) |
| Eviction | Size/time-based | Size/time-based + LRU policies |
| Failure impact | None (cache miss = DB hit) | Potential cascading failure |
| Best for | Hot data, reference data | Sessions, shared state, large datasets |
| Multi-instance | Each instance has own copy | Single source of truth |

**Spring Boot @Cacheable with Caffeine:**
```java
@Configuration
@EnableCaching
public class CacheConfig {
    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterWrite(Duration.ofMinutes(10))
                .recordStats());
        return manager;
    }
}

@Service
public class ProductService {
    
    @Cacheable(value = "products", key = "#id")
    public Product findById(Long id) {
        return productRepository.findById(id).orElseThrow();
    }
    
    @CacheEvict(value = "products", key = "#product.id")
    public Product update(Product product) {
        return productRepository.save(product);
    }
    
    @CacheEvict(value = "products", allEntries = true)
    public void clearCache() {
        // Clears entire product cache
    }
}
```

**Spring Boot @Cacheable with Redis:**
```yaml
spring:
  data:
    redis:
      host: redis-cluster.example.com
      port: 6379
  cache:
    type: redis
    redis:
      time-to-live: 600000      # 10 minutes
      cache-null-values: false   # Don't cache null results
      key-prefix: "myapp:"
```

---

**Q18. Explain Redis data structures and their Java backend use cases.**

**Answer:**

| Data Structure | Redis Type | Java Use Case | Example |
|---|---|---|---|
| **String** | `SET/GET` | Cache values, counters, sessions | `SET user:123 "{json}"` |
| **Hash** | `HSET/HGET` | Object fields, user profiles | `HSET user:123 name "Alice" age 30` |
| **List** | `LPUSH/RPOP` | Message queues, activity feeds | `LPUSH notifications:123 "New order"` |
| **Set** | `SADD/SMEMBERS` | Tags, unique visitors, permissions | `SADD user:123:roles "ADMIN" "USER"` |
| **Sorted Set** | `ZADD/ZRANGE` | Leaderboards, rate limiting, scheduling | `ZADD leaderboard 9500 "player1"` |
| **Stream** | `XADD/XREAD` | Event streaming, audit logs | `XADD orders * action "created" id "ORD-1"` |

**Spring Data Redis examples:**
```java
@Service
public class RedisExamples {
    private final StringRedisTemplate redis;
    
    // Rate limiter using sorted set
    public boolean isRateLimited(String userId, int maxRequests, Duration window) {
        String key = "ratelimit:" + userId;
        long now = System.currentTimeMillis();
        long windowStart = now - window.toMillis();
        
        redis.opsForZSet().removeRangeByScore(key, 0, windowStart);
        Long count = redis.opsForZSet().size(key);
        
        if (count != null && count >= maxRequests) {
            return true;  // Rate limited
        }
        
        redis.opsForZSet().add(key, String.valueOf(now), now);
        redis.expire(key, window);
        return false;
    }
    
    // Distributed lock
    public boolean acquireLock(String lockKey, Duration timeout) {
        return Boolean.TRUE.equals(
            redis.opsForValue().setIfAbsent(lockKey, "locked", timeout)
        );
    }
    
    // Leaderboard
    public void updateScore(String player, double score) {
        redis.opsForZSet().add("leaderboard", player, score);
    }
    
    public Set<ZSetOperations.TypedTuple<String>> getTopPlayers(int count) {
        return redis.opsForZSet().reverseRangeWithScores("leaderboard", 0, count - 1);
    }
}
```

---

**Q19. What is Redis Cluster vs Redis Sentinel? When do you use each?**

**Answer:**

| Aspect | Redis Sentinel | Redis Cluster |
|---|---|---|
| Purpose | HA (failover) | HA + Horizontal scaling |
| Data distribution | All data on one master | Data sharded across masters |
| Max data size | Limited by single node memory | Sum of all node memories |
| Failover | Automatic master election | Automatic within each shard |
| Use case | <100GB data, HA needed | >100GB data, high throughput |
| Complexity | Low-Medium | Medium-High |

**Redis Sentinel (High Availability):**
```
┌──────────┐    ┌──────────┐    ┌──────────┐
│ Sentinel │    │ Sentinel │    │ Sentinel │
│    1     │    │    2     │    │    3     │
└────┬─────┘    └────┬─────┘    └────┬─────┘
     │               │               │
     └───────────────┼───────────────┘
                     │ monitors
              ┌──────▼──────┐
              │   Master    │ ←──── Write
              └──────┬──────┘
                     │ replicates
         ┌───────────┼───────────┐
    ┌────▼────┐ ┌────▼────┐ ┌───▼─────┐
    │Replica 1│ │Replica 2│ │Replica 3│ ←── Read
    └─────────┘ └─────────┘ └─────────┘
```

**Redis Cluster (Sharding):**
```
┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
│  Shard 1        │  │  Shard 2        │  │  Shard 3        │
│  Slots: 0-5460  │  │  Slots: 5461-   │  │  Slots: 10923-  │
│                 │  │         10922   │  │         16383   │
│  Master + 1     │  │  Master + 1     │  │  Master + 1     │
│  Replica        │  │  Replica        │  │  Replica        │
└─────────────────┘  └─────────────────┘  └─────────────────┘

Key "user:123" → HASH → Slot 7842 → routes to Shard 2
```

**Spring Boot Lettuce config for Sentinel:**
```yaml
spring:
  data:
    redis:
      sentinel:
        master: mymaster
        nodes:
          - sentinel-1:26379
          - sentinel-2:26379
          - sentinel-3:26379
```

---

### Section F: Cache Patterns & Invalidation

---

**Q20. Explain the main caching patterns. Which does Spring Boot use by default?**

**Answer:**

**1. Cache-Aside (Lazy Loading) — Spring Boot default:**
```
Read:
  1. Check cache → if HIT, return
  2. If MISS → query DB
  3. Store result in cache
  4. Return to caller

Write:
  1. Update DB
  2. Invalidate (evict) cache
```

```java
@Cacheable("products")        // Step 1-4 automated
public Product findById(Long id) { return repo.findById(id).orElseThrow(); }

@CacheEvict("products")      // Invalidate on write
public void update(Product p) { repo.save(p); }
```

**2. Write-Through:**
```
Write:
  1. Write to cache AND DB synchronously
  2. Reads always hit cache (warm)

Pros: Cache always fresh
Cons: Write latency (must update both)
```

**3. Write-Behind (Write-Back):**
```
Write:
  1. Write to cache immediately
  2. Asynchronously flush to DB (batched)

Pros: Fast writes
Cons: Data loss risk if cache crashes before flush
```

**4. Read-Through:**
```
Read:
  1. Application reads from cache only
  2. Cache itself fetches from DB on miss

Like Cache-Aside but the cache library handles DB interaction.
```

**5. Refresh-Ahead:**
```
  Cache proactively refreshes entries BEFORE they expire.
  
  Pros: Never serves stale data, no cache miss latency
  Cons: Refreshes data that might not be requested
```

| Pattern | Best For | Spring Boot Support |
|---|---|---|
| Cache-Aside | General purpose (default) | `@Cacheable` + `@CacheEvict` |
| Write-Through | Write-heavy + must be consistent | Custom `CacheWriter` |
| Write-Behind | High write throughput | Custom async writer |
| Read-Through | Delegated cache management | `CacheLoader` (Caffeine/Ehcache) |

---

**Q21. What is cache stampede (thundering herd) and how do you prevent it?**

**Answer:**

**The problem:**
```
Cache entry for "popular-product:123" expires at T=10:00:00

T=10:00:00  Cache EXPIRES
T=10:00:01  Request 1 → MISS → queries DB
T=10:00:01  Request 2 → MISS → queries DB  (cache not yet populated)
T=10:00:01  Request 3 → MISS → queries DB
...
T=10:00:01  Request 500 → MISS → queries DB ← DB overwhelmed!
```

**Solutions:**

**1. Distributed lock (Redis `SETNX`):**
```java
public Product findById(Long id) {
    Product cached = cacheGet("product:" + id);
    if (cached != null) return cached;
    
    // Only one thread refreshes cache
    String lockKey = "lock:product:" + id;
    boolean acquired = redis.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(10));
    
    if (acquired) {
        try {
            Product product = repository.findById(id).orElseThrow();
            cacheSet("product:" + id, product, Duration.ofMinutes(10));
            return product;
        } finally {
            redis.delete(lockKey);
        }
    } else {
        // Wait and retry (other thread is populating cache)
        Thread.sleep(100);
        return findById(id);  // Retry — cache should be populated now
    }
}
```

**2. Early expiration (probabilistic):**
```java
// Refresh cache before it expires (with some randomness)
@Cacheable(value = "products", key = "#id")
@CacheRefresh(beforeExpiry = Duration.ofMinutes(1))  // Custom annotation
public Product findById(Long id) { ... }
```

**3. Caffeine's `refreshAfterWrite`:**
```java
Caffeine.newBuilder()
    .maximumSize(10_000)
    .expireAfterWrite(Duration.ofMinutes(10))
    .refreshAfterWrite(Duration.ofMinutes(8))  // Refresh 2 min early, async
    .build(key -> loadFromDB(key));             // Only one thread loads
```

**4. Cache warming on startup:**
```java
@EventListener(ApplicationReadyEvent.class)
public void warmCache() {
    productRepository.findPopularProducts()
        .forEach(p -> cacheManager.getCache("products").put(p.getId(), p));
}
```

---

**Q22. How do you handle cache invalidation in a microservices architecture?**

**Answer:**

```
Order Service                    Product Service
┌──────────┐                    ┌──────────┐
│ Updates  │                    │ Has cache │
│ product  │ ──── Kafka ─────▶ │ of product│
│ price    │    event           │ data      │
└──────────┘                    └──────────┘
```

**Pattern 1 — Event-driven invalidation (recommended):**
```java
// Producer (Product Service)
@Transactional
public Product updatePrice(Long id, BigDecimal newPrice) {
    Product product = repository.findById(id).orElseThrow();
    product.setPrice(newPrice);
    Product saved = repository.save(product);
    
    kafkaTemplate.send("product-events", 
        new ProductUpdatedEvent(id, "PRICE_CHANGED"));
    return saved;
}

// Consumer (Order Service, Search Service, etc.)
@KafkaListener(topics = "product-events")
public void onProductUpdated(ProductUpdatedEvent event) {
    cacheManager.getCache("products").evict(event.getProductId());
    log.info("Cache invalidated for product: {}", event.getProductId());
}
```

**Pattern 2 — TTL-based (good enough for many cases):**
```yaml
spring:
  cache:
    redis:
      time-to-live: 300000  # 5 minutes — accept staleness up to 5 min
```

**Pattern 3 — Two-tier caching:**
```
Request → L1 (Caffeine, 1 min TTL) → L2 (Redis, 10 min TTL) → Database

L1: Ultra-fast, per-instance, short TTL (some staleness OK)
L2: Shared across instances, longer TTL, evicted via events
```

---

### Section G: Database Migrations

---

**Q23. Compare Flyway and Liquibase. When do you use each?**

**Answer:**

| Aspect | Flyway | Liquibase |
|---|---|---|
| Migration format | Raw SQL files | XML, YAML, JSON, SQL |
| Learning curve | Low (just write SQL) | Medium (proprietary format) |
| Rollback | Manual (write undo migration) | Automatic rollback support |
| DB-agnostic | Write SQL per dialect | Changesets generate SQL for any DB |
| Best for | Teams comfortable with SQL | Multi-database support needed |
| Spring Boot | First-class support | First-class support |
| Community | Larger | Smaller but solid |

**Flyway example:**
```
src/main/resources/db/migration/
├── V1__create_users.sql
├── V2__add_email_index.sql
├── V3__create_orders.sql
└── V3.1__add_order_status.sql  (minor version)
```

```sql
-- V1__create_users.sql
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT NOW()
);
```

**Liquibase example:**
```yaml
# db/changelog/db.changelog-master.yaml
databaseChangeLog:
  - changeSet:
      id: 1
      author: dev
      changes:
        - createTable:
            tableName: users
            columns:
              - column: { name: id, type: BIGINT, autoIncrement: true, constraints: { primaryKey: true } }
              - column: { name: username, type: VARCHAR(100), constraints: { nullable: false, unique: true } }
              - column: { name: email, type: VARCHAR(255), constraints: { nullable: false } }
      rollback:
        - dropTable: { tableName: users }
```

**Spring Boot auto-config:**
```yaml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
```

---

**Q24. How do you handle zero-downtime database migrations?**

**Answer:**

The challenge: During a rolling deployment, both old code (v1) and new code (v2) run simultaneously. Migrations must be backward-compatible.

**The Expand-Contract Pattern:**

```
Phase 1 — EXPAND (deploy new schema + old code):
  Migration: ALTER TABLE users ADD COLUMN display_name VARCHAR(255);
  Code v1: Still uses 'username' column. New column ignored.

Phase 2 — MIGRATE (deploy new code):
  Code v2: Writes to BOTH 'username' and 'display_name'
  Backfill: UPDATE users SET display_name = username WHERE display_name IS NULL;

Phase 3 — CONTRACT (remove old column):
  Migration: ALTER TABLE users DROP COLUMN username;
  Code v3: Only uses 'display_name'
```

**Rules for zero-downtime migrations:**

| Safe | Unsafe |
|---|---|
| Add nullable column | Add NOT NULL column without default |
| Add index CONCURRENTLY | Add index (locks table) |
| Add new table | Rename table |
| Add column with DEFAULT | Drop column used by running code |
| Create view | Rename column |

**PostgreSQL concurrent index creation:**
```sql
-- V5__add_index_concurrently.sql
-- Flyway must be configured to allow out-of-transaction migration:
-- flyway.postgresql.transactional.lock = false

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_orders_customer_id 
ON orders (customer_id);
```

---

### Section H: Elasticsearch Basics

---

**Q25. When should a Java backend use Elasticsearch instead of PostgreSQL?**

**Answer:**

| Use Elasticsearch When | Stick with PostgreSQL When |
|---|---|
| Full-text search with relevance scoring | Simple LIKE queries, exact matches |
| Search across millions of documents | < 100K searchable records |
| Faceted search (filters + counts) | Standard WHERE clause filtering |
| Fuzzy matching, autocomplete, synonyms | Exact string matching |
| Log/event analytics | Transactional, ACID-required operations |
| Geo-spatial search at scale | Simple geo queries with PostGIS |

**Architecture pattern:**
```
Write Path:
  API → PostgreSQL (source of truth) → Kafka → Elasticsearch (search index)

Read Path:
  Search queries → Elasticsearch (fast, full-text)
  CRUD operations → PostgreSQL (transactional)
```

**Spring Boot + Elasticsearch:**
```java
@Document(indexName = "products")
public class ProductDocument {
    @Id
    private String id;
    
    @Field(type = FieldType.Text, analyzer = "standard")
    private String name;
    
    @Field(type = FieldType.Text, analyzer = "english")
    private String description;
    
    @Field(type = FieldType.Double)
    private double price;
    
    @Field(type = FieldType.Keyword)
    private String category;
}

@Repository
public interface ProductSearchRepository extends ElasticsearchRepository<ProductDocument, String> {
    List<ProductDocument> findByNameContaining(String name);
}

// Advanced search with NativeQuery
@Service
public class ProductSearchService {
    private final ElasticsearchOperations operations;
    
    public SearchHits<ProductDocument> search(String query, String category, double maxPrice) {
        var criteria = new CriteriaQuery(
            Criteria.where("name").matches(query)
                .and("category").is(category)
                .and("price").lessThanEqual(maxPrice)
        );
        return operations.search(criteria, ProductDocument.class);
    }
}
```

---

**Q26. How do you keep Elasticsearch in sync with your database?**

**Answer:**

**Pattern 1 — Event-driven sync (recommended):**
```java
@Service
public class ProductService {
    
    @Transactional
    public Product create(Product product) {
        Product saved = productRepository.save(product);
        
        // Publish event for async indexing
        applicationEventPublisher.publishEvent(
            new ProductCreatedEvent(saved.getId()));
        return saved;
    }
}

@Component
public class ProductIndexer {
    
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void index(ProductCreatedEvent event) {
        Product product = productRepository.findById(event.getProductId()).orElseThrow();
        ProductDocument doc = mapper.toDocument(product);
        elasticsearchRepository.save(doc);
    }
}
```

**Pattern 2 — Change Data Capture (CDC) with Debezium:**
```
PostgreSQL WAL → Debezium → Kafka → Elasticsearch Sink Connector

Pros: No application code changes, captures all DB changes
Cons: Infrastructure complexity, eventual consistency
```

**Pattern 3 — Scheduled full reindex:**
```java
@Scheduled(cron = "0 0 2 * * *")  // 2 AM daily
public void fullReindex() {
    try (Stream<Product> products = productRepository.streamAll()) {
        products.map(mapper::toDocument)
                .forEach(elasticsearchRepository::save);
    }
}
```

---

## Part 2 — Scenario-Based Questions

---

**Scenario 1: Your Spring Boot API response time increases from 50ms to 2 seconds after deploying a new feature. The new feature adds a simple `findAll()` call to an existing entity with a `@OneToMany` relationship. Diagnose and fix.**

**Answer:**

**Diagnosis: N+1 query problem.**

```java
// The new code:
List<Order> orders = orderRepository.findAll();
return orders.stream()
    .map(order -> new OrderDTO(order.getId(), order.getItems().size()))  // ← triggers lazy load
    .toList();
```

**Proof — Enable query logging:**
```yaml
logging:
  level:
    org.hibernate.SQL: DEBUG
    org.hibernate.orm.jdbc.bind: TRACE
```

Output:
```sql
SELECT * FROM orders;                                    -- 1 query
SELECT * FROM order_items WHERE order_id = 1;            -- +100 queries
SELECT * FROM order_items WHERE order_id = 2;
...
```

**Fix — Use JOIN FETCH or DTO projection:**
```java
// Option 1: JOIN FETCH
@Query("SELECT o FROM Order o JOIN FETCH o.items")
List<Order> findAllWithItems();

// Option 2: DTO Projection (better for API responses)
@Query("SELECT new com.app.dto.OrderDTO(o.id, SIZE(o.items)) FROM Order o")
List<OrderDTO> findAllOrderSummaries();
```

Result: 101 queries → 1 query. Response time: 2s → 50ms.

---

**Scenario 2: Your Redis cache keeps running out of memory, causing evictions of important data. How do you fix it?**

**Answer:**

**Diagnosis:**
```bash
redis-cli INFO memory
# used_memory: 8GB
# maxmemory: 8GB
# evicted_keys: 145,623  ← Data being evicted!

redis-cli INFO keyspace
# db0:keys=12,500,000

# Check biggest keys
redis-cli --bigkeys
```

**Root causes & fixes:**

| Cause | Fix |
|---|---|
| No TTL on keys | Add TTL to all cache entries |
| Large objects serialized | Compress values, reduce fields |
| Too many unique cache keys | Reduce key cardinality |
| No eviction policy | Configure `maxmemory-policy` |
| Cache everything mentality | Only cache hot/expensive data |

**1. Set appropriate TTL:**
```java
@Cacheable(value = "products", key = "#id")
@CacheTTL(duration = 10, unit = TimeUnit.MINUTES)  // Custom annotation or configure globally
public Product findById(Long id) { ... }
```

**2. Configure eviction policy:**
```
# Redis config
maxmemory 4gb
maxmemory-policy allkeys-lru    # Evict least recently used keys
```

| Policy | Behavior |
|---|---|
| `noeviction` | Return errors when full (DON'T use for cache) |
| `allkeys-lru` | Evict least recently used across all keys |
| `volatile-lru` | Evict LRU only from keys with TTL set |
| `allkeys-lfu` | Evict least frequently used (Redis 4.0+) |
| `volatile-ttl` | Evict keys closest to expiration |

**3. Monitor and right-size:**
```yaml
# Prometheus alerts
- alert: RedisMemoryHigh
  expr: redis_memory_used_bytes / redis_memory_max_bytes > 0.85
  for: 5m
```

---

**Scenario 3: Your application needs to display a leaderboard showing top 100 players in real-time. The player scores update frequently. How do you design this?**

**Answer:**

**Use Redis Sorted Set — designed exactly for this:**

```java
@Service
public class LeaderboardService {
    private final StringRedisTemplate redis;
    private static final String LEADERBOARD_KEY = "leaderboard:global";
    
    // O(log N) — update score
    public void updateScore(String playerId, double score) {
        redis.opsForZSet().add(LEADERBOARD_KEY, playerId, score);
    }
    
    // O(log N + M) — get top 100
    public List<LeaderboardEntry> getTop100() {
        Set<ZSetOperations.TypedTuple<String>> results = 
            redis.opsForZSet().reverseRangeWithScores(LEADERBOARD_KEY, 0, 99);
        
        int rank = 1;
        List<LeaderboardEntry> entries = new ArrayList<>();
        for (var tuple : results) {
            entries.add(new LeaderboardEntry(rank++, tuple.getValue(), tuple.getScore()));
        }
        return entries;
    }
    
    // O(log N) — get player's rank
    public Long getPlayerRank(String playerId) {
        Long rank = redis.opsForZSet().reverseRank(LEADERBOARD_KEY, playerId);
        return rank != null ? rank + 1 : null;  // 0-indexed → 1-indexed
    }
    
    // O(log N) — increment score atomically
    public void addPoints(String playerId, double points) {
        redis.opsForZSet().incrementScore(LEADERBOARD_KEY, playerId, points);
    }
}
```

**Why Redis Sorted Set and not SQL?**
```sql
-- SQL approach (SLOW at scale):
SELECT player_id, score, RANK() OVER (ORDER BY score DESC) as rank
FROM player_scores ORDER BY score DESC LIMIT 100;
-- With 10M players: ~500ms, locks table during read

-- Redis Sorted Set: O(log N + 100) ≈ < 1ms with 10M players
```

---

**Scenario 4: During a Saturday deploy, a Flyway migration fails halfway through on production. The migration was adding an index to a 50M row table and it locked the table for 15 minutes. How do you handle this and prevent it?**

**Answer:**

**Immediate response:**
```sql
-- 1. Kill the stuck migration
SELECT pg_cancel_backend(pid) 
FROM pg_stat_activity 
WHERE query LIKE '%CREATE INDEX%' AND state = 'active';

-- 2. Manually clean up Flyway schema history
-- Mark the failed migration as failed (Flyway won't retry automatically)
DELETE FROM flyway_schema_history WHERE success = false;
```

**Prevention — Use CONCURRENTLY:**
```sql
-- V15__add_order_index.sql
-- This does NOT lock the table
CREATE INDEX CONCURRENTLY idx_orders_customer_date 
ON orders (customer_id, created_at);
```

**Flyway configuration for concurrent operations:**
```java
@Bean
public FlywayMigrationStrategy flywayStrategy() {
    return flyway -> {
        // Allow out-of-transaction migrations (required for CONCURRENTLY)
        flyway.migrate();
    };
}
```

```yaml
spring:
  flyway:
    postgresql:
      transactional:
        lock: false    # Required for CREATE INDEX CONCURRENTLY
```

**Best practices for large table migrations:**
| Practice | Why |
|---|---|
| Run in off-peak hours | Less impact on users |
| Use `CONCURRENTLY` for indexes | No table lock |
| Test on production-size dataset | 1M rows vs 50M rows behave very differently |
| Set statement timeout | `SET statement_timeout = '5min'` — fail fast |
| Have rollback SQL ready | Test rollback before running migration |
| Monitor lock wait times | `pg_stat_activity` for blocked queries |

---

**Scenario 5: Your microservice handles 10K requests/second. Each request queries PostgreSQL. You want to add caching but the data changes every 30 seconds. How do you design the caching layer?**

**Answer:**

**Two-tier cache with short TTL:**

```
Request → L1 Cache (Caffeine, 5s TTL) → L2 Cache (Redis, 30s TTL) → PostgreSQL
         [in-process, sub-μs]           [network, ~1ms]              [network, ~5ms]
```

```java
@Configuration
@EnableCaching
public class TwoTierCacheConfig {
    
    @Bean
    @Primary
    public CacheManager cacheManager(RedisConnectionFactory redisFactory) {
        // L1: Caffeine (local, 5 second TTL)
        CaffeineCacheManager l1 = new CaffeineCacheManager();
        l1.setCaffeine(Caffeine.newBuilder()
                .maximumSize(5000)
                .expireAfterWrite(Duration.ofSeconds(5)));
        
        // L2: Redis (distributed, 30 second TTL)
        RedisCacheManager l2 = RedisCacheManager.builder(redisFactory)
                .cacheDefaults(RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofSeconds(30)))
                .build();
        
        return new TwoTierCacheManager(l1, l2);
    }
}
```

**Traffic pattern:**
```
10,000 req/s × 5s TTL = most requests hit L1 (Caffeine)
  → ~99% L1 hit rate (in-process, sub-microsecond)
  → ~0.9% L2 hit rate (Redis, <1ms)
  → ~0.1% DB hit rate (~10 queries/s instead of 10,000)
```

**Cache invalidation on write:**
```java
@Transactional
public void updateProduct(Product product) {
    productRepository.save(product);
    
    // Invalidate L2 (Redis) — L1 expires in 5s naturally
    cacheManager.getCache("products").evict(product.getId());
    
    // For multi-instance L1 invalidation, publish Redis pub/sub event
    redisTemplate.convertAndSend("cache-invalidation", 
        new CacheInvalidationMessage("products", product.getId()));
}

// Listener on each instance
@Component
public class CacheInvalidationListener {
    @Autowired CacheManager localCacheManager;
    
    public void onMessage(CacheInvalidationMessage msg) {
        localCacheManager.getCache(msg.getCacheName()).evict(msg.getKey());
    }
}
```

---

**Scenario 6: You need to implement a distributed lock to prevent duplicate payment processing. How?**

**Answer:**

```java
@Service
public class PaymentService {
    private final StringRedisTemplate redis;
    
    public PaymentResult processPayment(String orderId, BigDecimal amount) {
        String lockKey = "lock:payment:" + orderId;
        String lockValue = UUID.randomUUID().toString();
        
        // Acquire lock with timeout
        Boolean acquired = redis.opsForValue()
                .setIfAbsent(lockKey, lockValue, Duration.ofSeconds(30));
        
        if (!Boolean.TRUE.equals(acquired)) {
            return PaymentResult.alreadyProcessing();
        }
        
        try {
            // Check idempotency
            if (paymentRepository.existsByOrderId(orderId)) {
                return PaymentResult.alreadyCompleted();
            }
            
            // Process payment
            PaymentResult result = paymentGateway.charge(orderId, amount);
            paymentRepository.save(new Payment(orderId, amount, result.getStatus()));
            return result;
            
        } finally {
            // Release lock — only if we still own it (Lua script for atomicity)
            String script = 
                "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                "  return redis.call('del', KEYS[1]) " +
                "else return 0 end";
            redis.execute(new DefaultRedisScript<>(script, Long.class),
                    List.of(lockKey), lockValue);
        }
    }
}
```

**Why the Lua script for release?**
Without it, Thread A might release Thread B's lock:
```
Thread A: acquires lock (value = "A")
Thread A: takes too long → lock expires
Thread B: acquires lock (value = "B")
Thread A: finishes → deletes lock → deletes B's lock!

With Lua: Thread A checks value == "A" → it's "B" → doesn't delete
```

**For production, use Redisson:**
```java
@Service
public class PaymentService {
    private final RedissonClient redisson;
    
    public PaymentResult processPayment(String orderId, BigDecimal amount) {
        RLock lock = redisson.getLock("payment:" + orderId);
        
        try {
            if (lock.tryLock(5, 30, TimeUnit.SECONDS)) {
                try {
                    return doProcessPayment(orderId, amount);
                } finally {
                    lock.unlock();
                }
            }
            return PaymentResult.alreadyProcessing();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Lock interrupted", e);
        }
    }
}
```

---

**Scenario 7: Your PostgreSQL database is experiencing high CPU and slow queries. All indexes seem correct. What else could be wrong?**

**Answer:**

**Checklist beyond indexes:**

| Check | Command | Issue |
|---|---|---|
| **Stale statistics** | `ANALYZE tablename;` | Planner makes bad decisions with old stats |
| **Table bloat** | `SELECT pg_size_pretty(pg_table_size('orders'))` | VACUUM not running, dead tuples accumulating |
| **Lock contention** | `SELECT * FROM pg_locks WHERE NOT granted;` | Long transactions blocking others |
| **Connection exhaustion** | `SELECT count(*) FROM pg_stat_activity;` | Too many connections → context switching |
| **Sequential scans** | `SELECT * FROM pg_stat_user_tables WHERE seq_scan > 0;` | Missing indexes on frequently queried columns |
| **Slow queries** | `SELECT * FROM pg_stat_statements ORDER BY total_exec_time DESC LIMIT 20;` | Identify top time-consuming queries |
| **WAL pressure** | `SELECT * FROM pg_stat_bgwriter;` | Too many checkpoints |
| **Memory** | `SHOW shared_buffers; SHOW work_mem;` | Undersized buffers → excessive disk I/O |

**Quick wins:**
```sql
-- 1. Update statistics
ANALYZE;

-- 2. Run vacuum
VACUUM ANALYZE orders;

-- 3. Kill long-running queries
SELECT pg_terminate_backend(pid) 
FROM pg_stat_activity 
WHERE state = 'active' 
  AND now() - query_start > interval '5 minutes'
  AND query NOT LIKE '%pg_stat%';

-- 4. Tune settings
ALTER SYSTEM SET shared_buffers = '4GB';          -- 25% of RAM
ALTER SYSTEM SET effective_cache_size = '12GB';    -- 75% of RAM
ALTER SYSTEM SET work_mem = '64MB';                -- Per-query sort memory
ALTER SYSTEM SET maintenance_work_mem = '1GB';     -- For VACUUM, CREATE INDEX
SELECT pg_reload_conf();
```

---

**Scenario 8: You're building a product search feature. Users expect autocomplete, fuzzy matching, and faceted filters. PostgreSQL or Elasticsearch?**

**Answer:**

**Elasticsearch** — this is exactly what it's designed for.

```java
// Search service with autocomplete + fuzzy + facets
@Service
public class ProductSearchService {
    
    public SearchResult search(String query, Map<String, String> filters, int page, int size) {
        NativeQuery searchQuery = NativeQuery.builder()
            .withQuery(q -> q
                .bool(b -> {
                    // Full-text search with fuzzy matching
                    b.must(m -> m.multiMatch(mm -> mm
                        .query(query)
                        .fields("name^3", "description", "brand^2")  // Boost name and brand
                        .fuzziness("AUTO")
                        .type(TextQueryType.BEST_FIELDS)
                    ));
                    
                    // Apply filters
                    if (filters.containsKey("category")) {
                        b.filter(f -> f.term(t -> t.field("category").value(filters.get("category"))));
                    }
                    if (filters.containsKey("maxPrice")) {
                        b.filter(f -> f.range(r -> r.field("price")
                            .lte(JsonData.of(Double.parseDouble(filters.get("maxPrice"))))));
                    }
                    return b;
                })
            )
            .withAggregation("categories", a -> a.terms(t -> t.field("category").size(20)))
            .withAggregation("price_ranges", a -> a.range(r -> r.field("price")
                .ranges(
                    rr -> rr.to("25"),
                    rr -> rr.from("25").to("100"),
                    rr -> rr.from("100").to("500"),
                    rr -> rr.from("500")
                )))
            .withPageable(PageRequest.of(page, size))
            .build();
        
        return operations.search(searchQuery, ProductDocument.class);
    }
    
    // Autocomplete with completion suggester
    public List<String> autocomplete(String prefix) {
        // Uses edge n-gram analyzer for "typ" → "typewriter", "typescript"
        NativeQuery query = NativeQuery.builder()
            .withQuery(q -> q.match(m -> m
                .field("name.autocomplete")
                .query(prefix)))
            .withPageable(PageRequest.of(0, 10))
            .build();
        
        return operations.search(query, ProductDocument.class)
            .stream()
            .map(hit -> hit.getContent().getName())
            .toList();
    }
}
```

**Index mapping for autocomplete:**
```json
{
  "mappings": {
    "properties": {
      "name": {
        "type": "text",
        "analyzer": "standard",
        "fields": {
          "autocomplete": {
            "type": "text",
            "analyzer": "edge_ngram_analyzer"
          },
          "keyword": {
            "type": "keyword"
          }
        }
      }
    }
  },
  "settings": {
    "analysis": {
      "analyzer": {
        "edge_ngram_analyzer": {
          "type": "custom",
          "tokenizer": "edge_ngram_tokenizer",
          "filter": ["lowercase"]
        }
      },
      "tokenizer": {
        "edge_ngram_tokenizer": {
          "type": "edge_ngram",
          "min_gram": 2,
          "max_gram": 15
        }
      }
    }
  }
}
```

---

**Scenario 9: Your team stores session data in the database. The sessions table has 50M rows and every request queries it. How do you improve this?**

**Answer:**

**Move sessions to Redis:**

```xml
<dependency>
    <groupId>org.springframework.session</groupId>
    <artifactId>spring-session-data-redis</artifactId>
</dependency>
```

```yaml
spring:
  session:
    store-type: redis
    redis:
      namespace: myapp:sessions
    timeout: 30m
```

**That's it.** Spring Session transparently stores sessions in Redis instead of the database.

**Benefits:**
| Aspect | Database Sessions | Redis Sessions |
|---|---|---|
| Read latency | 5-10ms (disk I/O) | < 1ms (in-memory) |
| Write load | Constant DB writes | Offloaded from DB |
| Scaling | DB becomes bottleneck | Redis scales independently |
| Expiration | Need scheduled cleanup job | TTL built-in, auto-eviction |
| Shared across instances | ✅ (if same DB) | ✅ (all instances read same Redis) |

**For stateless APIs (recommended):** Replace sessions entirely with JWT tokens. No server-side storage needed.

---

**Scenario 10: You need to migrate 100M rows from an old schema to a new one with zero downtime. How?**

**Answer:**

**Phased approach (dual-write pattern):**

```
Phase 1 — EXPAND (Week 1):
  ┌──────────────────┐
  │ Add new columns   │  ALTER TABLE users ADD COLUMN email_v2 VARCHAR(255);
  │ (nullable)        │  -- No data moved yet
  └──────────────────┘

Phase 2 — DUAL WRITE (Week 2):
  ┌──────────────────┐
  │ App writes to     │  Code writes to BOTH old AND new columns
  │ both old & new    │  Old code still reads from old column
  └──────────────────┘

Phase 3 — BACKFILL (Week 2-3):
  ┌──────────────────┐
  │ Migrate existing  │  UPDATE users SET email_v2 = email 
  │ data in batches   │  WHERE email_v2 IS NULL LIMIT 10000;
  └──────────────────┘
  
  // Java batch migration
  @Scheduled(fixedRate = 5000)
  public void migrateChunk() {
      int updated = jdbcTemplate.update(
          "UPDATE users SET email_v2 = email WHERE email_v2 IS NULL LIMIT 10000"
      );
      if (updated == 0) {
          log.info("Migration complete!");
      }
  }

Phase 4 — CUT OVER (Week 3):
  ┌──────────────────┐
  │ App reads from    │  Switch reads to new column
  │ new column        │  Verify data integrity
  └──────────────────┘

Phase 5 — CONTRACT (Week 4):
  ┌──────────────────┐
  │ Drop old column   │  ALTER TABLE users DROP COLUMN email;
  │                   │  Rename: ALTER TABLE users RENAME COLUMN email_v2 TO email;
  └──────────────────┘
```

**Batch processing tips for 100M rows:**
- Process in batches of 10K-50K rows
- Add `pg_sleep(0.1)` between batches to avoid overwhelming the DB
- Run during off-peak hours
- Monitor replication lag (if using read replicas)
- Track progress: `SELECT COUNT(*) FROM users WHERE email_v2 IS NOT NULL` / total

---

> **Key Takeaways for Database & Caching Interviews:**
> 1. Index strategy: Composite indexes follow leftmost prefix rule — understand column ordering
> 2. Always use `EXPLAIN ANALYZE` before and after optimization — measure, don't guess
> 3. N+1 is the #1 Hibernate performance killer — use JOIN FETCH, @EntityGraph, or DTO projections
> 4. `@Transactional` doesn't work on self-invocation — know the proxy trap
> 5. HikariCP pool size: (CPU cores × 2) + spindles — more isn't better
> 6. Redis Sorted Sets for leaderboards, Distributed locks with Lua scripts for safety
> 7. Cache invalidation: Event-driven (Kafka) for multi-service, TTL-based for simplicity
> 8. Database migrations: Expand-Contract pattern, `CREATE INDEX CONCURRENTLY`, never lock prod tables
> 9. Elasticsearch for search, PostgreSQL for transactions — use both, sync via events
> 10. Two-tier caching (Caffeine L1 + Redis L2) for high-throughput read-heavy APIs

---

*End of Database & Caching for Java Backend Engineers — Complete Interview Guide*
