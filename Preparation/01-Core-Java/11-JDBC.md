# Chapter 11: JDBC — Java Database Connectivity

> *"Every backend engineer will face JDBC questions — even if you use JPA/Hibernate daily. Interviewers use JDBC to test your understanding of what happens beneath the ORM layer."*

---

## Part 1: Theory Q&A

---

### Q1. Explain the JDBC architecture. What are the core components?

**Answer:**
JDBC follows a two-tier architecture:

1. **JDBC API** — the application-facing layer (`java.sql` and `javax.sql` packages)
2. **JDBC Driver API** — the driver-facing layer that driver vendors implement

The core components in a typical JDBC workflow:

| Component | Role |
|---|---|
| `DriverManager` | Factory that produces `Connection` objects by matching a JDBC URL to a registered driver |
| `DataSource` | Preferred alternative to `DriverManager`; supports connection pooling and distributed transactions |
| `Connection` | Represents a session with the database; manages transactions |
| `Statement` | Executes static SQL |
| `PreparedStatement` | Executes parameterized SQL (precompiled) |
| `CallableStatement` | Executes stored procedures |
| `ResultSet` | Cursor over query results |

```java
// Typical JDBC flow
Connection conn = DriverManager.getConnection(url, user, pass);
PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE id = ?");
ps.setInt(1, userId);
ResultSet rs = ps.executeQuery();
while (rs.next()) {
    String name = rs.getString("name");
}
rs.close();
ps.close();
conn.close();
```

**Follow-up trap:** *"Why do we close resources in reverse order?"*
Because a `ResultSet` depends on its `Statement`, which depends on its `Connection`. Closing in reverse order ensures dependent resources are freed before their parents. In modern Java, use try-with-resources which handles this automatically.

---

### Q2. What are the four types of JDBC drivers? Which one is used today?

**Answer:**

| Type | Name | Mechanism | Still Used? |
|---|---|---|---|
| Type 1 | JDBC-ODBC Bridge | Delegates to ODBC driver | **Removed in Java 8** |
| Type 2 | Native-API | JNI calls to native DB client library | Rare (Oracle OCI) |
| Type 3 | Network Protocol | Middleware translates JDBC to DB protocol | Rare |
| Type 4 | Thin/Pure Java | Pure Java, speaks DB wire protocol directly | **Industry standard** |

Type 4 is what you use 99% of the time — PostgreSQL's `org.postgresql.Driver`, MySQL's `com.mysql.cj.jdbc.Driver`, etc.

**Follow-up trap:** *"Why was the JDBC-ODBC bridge removed?"*
It was never production-grade — it was single-threaded, leaked memory, and required a native ODBC driver on every machine. Sun included it only as a bootstrapping mechanism.

---

### Q3. Statement vs PreparedStatement vs CallableStatement — when do you use each?

**Answer:**

| Feature | Statement | PreparedStatement | CallableStatement |
|---|---|---|---|
| SQL Type | Static/ad-hoc | Parameterized | Stored procedures |
| Precompiled | No | **Yes** | Yes |
| SQL Injection Safe | **No** | **Yes** (via bind variables) | Yes |
| Performance (repeated) | Worst | **Best** (plan cache) | Good |
| Use Case | DDL, one-off admin queries | **All application queries** | Calling stored procs |

```java
// NEVER do this — SQL injection risk
Statement stmt = conn.createStatement();
stmt.executeQuery("SELECT * FROM users WHERE name = '" + userInput + "'");

// ALWAYS do this
PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE name = ?");
ps.setString(1, userInput);
ResultSet rs = ps.executeQuery();
```

**Follow-up trap:** *"Can PreparedStatement prevent all SQL injection?"*
It prevents injection in *value positions*. It does NOT protect against injection in table names, column names, or ORDER BY clauses — those require whitelist validation.

```java
// PreparedStatement CANNOT parameterize this:
String sql = "SELECT * FROM " + tableName + " ORDER BY " + sortColumn;
// You must whitelist tableName and sortColumn manually
```

---

### Q4. How does connection pooling work? Why is it critical?

**Answer:**
Creating a database connection involves TCP handshake, SSL negotiation, authentication, and server-side resource allocation — typically 20-100ms. Connection pooling maintains a cache of pre-established connections for reuse.

**How it works:**
1. On startup, the pool creates `minimumIdle` connections
2. When code calls `dataSource.getConnection()`, the pool hands out an idle connection
3. When `connection.close()` is called, the pool *reclaims* the connection (doesn't actually close it)
4. Background threads validate idle connections, evict stale ones, and create new ones as needed

**Key pool parameters (HikariCP):**

```properties
maximumPoolSize=10          # Max connections (start small!)
minimumIdle=5               # Min idle connections
connectionTimeout=30000     # Max wait for a connection (ms)
idleTimeout=600000          # How long idle connections live (ms)
maxLifetime=1800000         # Max connection lifetime (ms)
leakDetectionThreshold=60000 # Log warning if connection not returned in 60s
```

**Follow-up trap:** *"What's the optimal pool size?"*
The PostgreSQL wiki has a famous formula: `connections = (core_count * 2) + spinning_disks`. For a 4-core server with SSD, that's ~10. Most applications **massively oversize** their pools. A pool of 10 connections can handle thousands of requests/second if queries are fast.

---

### Q5. Explain ResultSet types and concurrency modes.

**Answer:**

**ResultSet Types:**

| Type | Scrollable? | Sees DB Changes? |
|---|---|---|
| `TYPE_FORWARD_ONLY` | No — `next()` only | No |
| `TYPE_SCROLL_INSENSITIVE` | Yes — `first()`, `last()`, `absolute()` | **No** — snapshot at query time |
| `TYPE_SCROLL_SENSITIVE` | Yes | **Yes** — reflects concurrent updates |

**Concurrency Modes:**

| Mode | Updatable? |
|---|---|
| `CONCUR_READ_ONLY` | No (default) |
| `CONCUR_UPDATABLE` | Yes — can call `updateString()`, `updateRow()` |

```java
PreparedStatement ps = conn.prepareStatement(
    "SELECT id, name FROM users",
    ResultSet.TYPE_SCROLL_INSENSITIVE,
    ResultSet.CONCUR_READ_ONLY
);
ResultSet rs = ps.executeQuery();
rs.last();
int rowCount = rs.getRow(); // total rows
rs.beforeFirst(); // reset cursor
```

**Follow-up trap:** *"Why don't you always use SCROLL_SENSITIVE?"*
Performance. The driver must re-query the database to detect changes. Forward-only cursors are memory-efficient (can stream rows) and much faster. Use them unless you genuinely need scrolling.

---

### Q6. When and how do you use batch processing in JDBC?

**Answer:**
Batch processing groups multiple SQL statements and sends them to the database in one network round-trip.

```java
conn.setAutoCommit(false);
PreparedStatement ps = conn.prepareStatement(
    "INSERT INTO orders (product_id, quantity) VALUES (?, ?)"
);

for (Order order : orders) {
    ps.setInt(1, order.getProductId());
    ps.setInt(2, order.getQuantity());
    ps.addBatch();

    if (++count % BATCH_SIZE == 0) {
        ps.executeBatch();
        ps.clearBatch();
    }
}
ps.executeBatch(); // remaining
conn.commit();
```

**When to use it:**
- Bulk inserts (ETL jobs, data migrations)
- Bulk updates (batch status changes)
- Any scenario with >100 identical operations

**Key optimization:** Set `rewriteBatchedStatements=true` in MySQL JDBC URL — this rewrites individual INSERTs into multi-row INSERTs, giving 10-50x speedup.

```
jdbc:mysql://host:3306/db?rewriteBatchedStatements=true
```

**Follow-up trap:** *"What's the optimal batch size?"*
It depends on row size and database. Common sweet spot: **500-5000 rows per batch**. Too small = too many round-trips. Too large = excessive memory and long transaction locks. Benchmark with your data.

---

### Q7. Explain JDBC transaction management.

**Answer:**
By default, JDBC runs in **auto-commit mode** — every statement is its own transaction. For multi-statement transactions:

```java
Connection conn = dataSource.getConnection();
try {
    conn.setAutoCommit(false);

    // Debit account A
    PreparedStatement debit = conn.prepareStatement(
        "UPDATE accounts SET balance = balance - ? WHERE id = ?"
    );
    debit.setBigDecimal(1, amount);
    debit.setLong(2, fromAccountId);
    debit.executeUpdate();

    // Credit account B
    PreparedStatement credit = conn.prepareStatement(
        "UPDATE accounts SET balance = balance + ? WHERE id = ?"
    );
    credit.setBigDecimal(1, amount);
    credit.setLong(2, toAccountId);
    credit.executeUpdate();

    conn.commit();
} catch (SQLException e) {
    conn.rollback();
    throw e;
} finally {
    conn.setAutoCommit(true);
    conn.close();
}
```

**Savepoints** allow partial rollbacks:

```java
Savepoint sp = conn.setSavepoint("beforeRiskyOp");
try {
    // risky operation
} catch (SQLException e) {
    conn.rollback(sp);
    // continue with rest of transaction
}
conn.commit();
```

---

### Q8. Explain the ACID properties from a JDBC perspective.

**Answer:**

| Property | JDBC Relevance |
|---|---|
| **Atomicity** | Controlled by `commit()`/`rollback()` — all statements in a transaction succeed or all fail |
| **Consistency** | DB constraints (FK, CHECK) enforced; JDBC surfaces violations as `SQLException` |
| **Isolation** | Set via `conn.setTransactionIsolation(level)` |
| **Durability** | Once `commit()` returns successfully, data survives crashes (DB guarantee, not JDBC) |

**Transaction isolation levels (weakest to strongest):**

| Level | Dirty Read | Non-Repeatable Read | Phantom Read |
|---|---|---|---|
| `READ_UNCOMMITTED` | Yes | Yes | Yes |
| `READ_COMMITTED` | **No** | Yes | Yes |
| `REPEATABLE_READ` | No | **No** | Yes |
| `SERIALIZABLE` | No | No | **No** |

```java
conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
```

**Follow-up trap:** *"What isolation level does PostgreSQL use by default?"*
`READ_COMMITTED`. MySQL InnoDB uses `REPEATABLE_READ`. Most production systems run on `READ_COMMITTED` because `SERIALIZABLE` causes excessive locking.

---

### Q9. DataSource vs DriverManager — which should you use and why?

**Answer:**

| Feature | DriverManager | DataSource |
|---|---|---|
| Connection pooling | No | **Yes** (with pool implementations) |
| Distributed transactions | No | **Yes** (via `XADataSource`) |
| JNDI lookup | No | **Yes** |
| Configuration | Hardcoded URL | Externalized, container-managed |
| Production use | **Never** | **Always** |

```java
// DriverManager — only for scripts/prototypes
Connection conn = DriverManager.getConnection(
    "jdbc:postgresql://localhost:5432/mydb", "user", "pass"
);

// DataSource — production use
@Bean
public DataSource dataSource() {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl("jdbc:postgresql://localhost:5432/mydb");
    config.setUsername("user");
    config.setPassword("pass");
    config.setMaximumPoolSize(10);
    return new HikariDataSource(config);
}
```

**Follow-up trap:** *"Does DriverManager create a new connection every time?"*
Yes. There is **zero pooling** in `DriverManager`. Every call to `getConnection()` opens a fresh TCP connection to the database.

---

### Q10. How does JDBC prevent SQL injection?

**Answer:**
`PreparedStatement` uses **bind variables**. The SQL structure is sent to the database first (parsing + planning), then values are sent separately. The database *never interprets bound values as SQL*.

```java
// Vulnerable — string concatenation
String sql = "SELECT * FROM users WHERE email = '" + email + "'";
// email = "' OR '1'='1" → returns ALL users

// Safe — parameterized query
PreparedStatement ps = conn.prepareStatement(
    "SELECT * FROM users WHERE email = ?"
);
ps.setString(1, email);
// email = "' OR '1'='1" → looks for literal string "' OR '1'='1"
```

**What PreparedStatement does NOT protect:**
- Dynamic table names: `"SELECT * FROM " + tableName`
- Dynamic column names: `"ORDER BY " + columnName`
- Dynamic SQL fragments: `"WHERE " + filterClause`

**For dynamic identifiers, use whitelisting:**

```java
private static final Set<String> VALID_COLUMNS = Set.of("name", "email", "created_at");

public ResultSet query(String sortColumn) {
    if (!VALID_COLUMNS.contains(sortColumn)) {
        throw new IllegalArgumentException("Invalid sort column: " + sortColumn);
    }
    return conn.prepareStatement("SELECT * FROM users ORDER BY " + sortColumn)
               .executeQuery();
}
```

---

### Q11. How do you call stored procedures via JDBC?

**Answer:**

```java
// Stored procedure: get_user_orders(user_id IN, total OUT)
CallableStatement cs = conn.prepareCall("{call get_user_orders(?, ?)}");
cs.setInt(1, userId);                          // IN parameter
cs.registerOutParameter(2, Types.INTEGER);     // OUT parameter
cs.execute();
int totalOrders = cs.getInt(2);                // Read OUT parameter

// Stored procedure returning a ResultSet
CallableStatement cs = conn.prepareCall("{call search_users(?)}");
cs.setString(1, searchTerm);
ResultSet rs = cs.executeQuery();
```

**Syntax variations:**

```java
// No parameters
"{call my_procedure()}"

// Function (returns a value)
"{? = call my_function(?, ?)}"

// With schema
"{call schema_name.procedure_name(?)}"
```

**Follow-up trap:** *"Should business logic live in stored procedures or Java?"*
In modern architectures, keep logic in Java — it's testable, version-controlled, and portable across databases. Use stored procedures only for performance-critical batch operations where network round-trips are the bottleneck.

---

### Q12. How do you calculate optimal connection pool size?

**Answer:**
The widely-cited formula from the PostgreSQL wiki:

```
pool_size = (core_count * 2) + effective_spindle_count
```

For a modern 4-core server with SSDs: `(4 * 2) + 1 = 9 ≈ 10`

**Key insight:** Most applications need **far fewer connections** than you think. A pool of 10 can serve 10,000 concurrent users if each query takes 5ms (10 connections × 200 queries/sec = 2,000 queries/sec).

**When you need more connections, ask:**
1. Are queries slow? Fix the queries, don't add connections.
2. Are you holding connections during non-DB work? Release earlier.
3. Are you doing CPU-bound work in DB transactions? Separate the concerns.

```java
// HikariCP — start small and tune
HikariConfig config = new HikariConfig();
config.setMaximumPoolSize(10);       // Start here
config.setMinimumIdle(5);
config.setConnectionTimeout(30000);  // 30s max wait
config.setMetricRegistry(metricRegistry); // Monitor!
```

**Follow-up trap:** *"What happens if pool size equals the thread pool size?"*
If every thread holds a connection, you have zero headroom. A spike causes immediate `ConnectionTimeoutException`. Size the connection pool 20-30% smaller than the thread pool, and ensure connections are released quickly.

---

### Q13. What is JDBC metadata and when do you use it?

**Answer:**

**`DatabaseMetaData`** — information about the database itself:

```java
DatabaseMetaData meta = conn.getMetaData();
System.out.println("DB: " + meta.getDatabaseProductName());    // PostgreSQL
System.out.println("Version: " + meta.getDatabaseProductVersion());
System.out.println("Max connections: " + meta.getMaxConnections());

// List all tables
ResultSet tables = meta.getTables(null, "public", "%", new String[]{"TABLE"});
while (tables.next()) {
    System.out.println(tables.getString("TABLE_NAME"));
}
```

**`ResultSetMetaData`** — information about query results:

```java
ResultSet rs = ps.executeQuery();
ResultSetMetaData rsMeta = rs.getMetaData();
int columnCount = rsMeta.getColumnCount();
for (int i = 1; i <= columnCount; i++) {
    System.out.println(rsMeta.getColumnName(i) + " : " + rsMeta.getColumnTypeName(i));
}
```

**Use cases:** Schema migration tools (Flyway, Liquibase), ORM frameworks, admin dashboards, generic query builders.

---

### Q14. How do you handle BLOBs and CLOBs in JDBC?

**Answer:**

```java
// Writing a BLOB (binary — images, files)
PreparedStatement ps = conn.prepareStatement(
    "INSERT INTO documents (name, content) VALUES (?, ?)"
);
ps.setString(1, "report.pdf");
try (InputStream is = new FileInputStream("report.pdf")) {
    ps.setBinaryStream(2, is);
}
ps.executeUpdate();

// Reading a BLOB
ResultSet rs = ps.executeQuery();
if (rs.next()) {
    try (InputStream is = rs.getBinaryStream("content")) {
        Files.copy(is, Path.of("output.pdf"));
    }
}

// CLOB (character — large text)
ps.setCharacterStream(2, new StringReader(largeText));
// Reading:
String text = rs.getString("content"); // works for moderate CLOBs
// For very large CLOBs:
Reader reader = rs.getCharacterStream("content");
```

**Follow-up trap:** *"Should you store files in the database?"*
Generally no. Store files in object storage (S3, Azure Blob) and keep only a reference (URL/key) in the database. Exceptions: small files (<1MB) where transactional consistency with other data is critical.

---

### Q15. Explain auto-commit mode and its implications.

**Answer:**
By default, `auto-commit = true`. Every SQL statement is wrapped in its own transaction and committed immediately.

**Implications:**
1. **No rollback across statements** — if statement 2 of 3 fails, statement 1 is already committed
2. **Performance overhead** — each statement triggers a separate commit (disk sync)
3. **No transaction isolation** — another session can see partial writes between statements

```java
// Auto-commit ON (default) — DANGEROUS for multi-statement operations
conn.setAutoCommit(true);
stmt.executeUpdate("UPDATE accounts SET balance = balance - 100 WHERE id = 1"); // committed
stmt.executeUpdate("UPDATE accounts SET balance = balance + 100 WHERE id = 2"); // if this fails, $100 is gone

// Auto-commit OFF — safe
conn.setAutoCommit(false);
try {
    stmt.executeUpdate("UPDATE accounts SET balance = balance - 100 WHERE id = 1");
    stmt.executeUpdate("UPDATE accounts SET balance = balance + 100 WHERE id = 2");
    conn.commit(); // both succeed atomically
} catch (SQLException e) {
    conn.rollback(); // both undone
}
```

**Follow-up trap:** *"Does HikariCP reset auto-commit when returning a connection to the pool?"*
Yes. HikariCP resets auto-commit to its default value (true) when the connection is returned. This is part of the connection "reset" process. If a connection is returned without a commit, **uncommitted changes are rolled back**.

---

### Q16. How does JDBC handle different data types across databases?

**Answer:**
JDBC defines standard SQL types in `java.sql.Types`, and each driver maps them to native database types.

| Java Type | JDBC Method | SQL Type |
|---|---|---|
| `String` | `setString()` / `getString()` | VARCHAR, TEXT |
| `int` | `setInt()` / `getInt()` | INTEGER |
| `long` | `setLong()` / `getLong()` | BIGINT |
| `BigDecimal` | `setBigDecimal()` / `getBigDecimal()` | DECIMAL, NUMERIC |
| `LocalDate` | `setObject()` / `getObject()` | DATE |
| `LocalDateTime` | `setObject()` / `getObject()` | TIMESTAMP |
| `boolean` | `setBoolean()` / `getBoolean()` | BOOLEAN, BIT |

```java
// Java 8+ date/time types (JDBC 4.2)
ps.setObject(1, LocalDate.now());
ps.setObject(2, LocalDateTime.now());
ps.setObject(3, OffsetDateTime.now());

LocalDate date = rs.getObject("birth_date", LocalDate.class);
```

**Follow-up trap:** *"What happens if you call getInt() on a NULL column?"*
It returns `0`, not `null`. Use `rs.wasNull()` after the getter to check for SQL NULL values. This is a classic bug source.

```java
int age = rs.getInt("age");
if (rs.wasNull()) {
    // age is actually NULL in the database
}
```

---

### Q17. What is the `RowSet` interface and how does it differ from `ResultSet`?

**Answer:**
`RowSet` extends `ResultSet` but adds JavaBeans-style features:

| Feature | ResultSet | RowSet |
|---|---|---|
| Connection | Must be connected | Can be disconnected (`CachedRowSet`) |
| Serializable | No | **Yes** |
| Scrollable | Depends on type | Always |
| Event model | No | **Yes** (listeners) |
| JavaBeans | No | **Yes** (properties) |

```java
// CachedRowSet — disconnected, serializable
CachedRowSet crs = RowSetProvider.newFactory().createCachedRowSet();
crs.setUrl("jdbc:postgresql://localhost/mydb");
crs.setCommand("SELECT * FROM users WHERE city = ?");
crs.setString(1, "Mumbai");
crs.execute(); // fetches data and disconnects

// Can be sent across network, used offline
while (crs.next()) {
    System.out.println(crs.getString("name"));
}

// Sync changes back to DB
crs.acceptChanges();
```

---

### Q18. How does connection validation work in connection pools?

**Answer:**
Pools validate connections to avoid handing out dead connections (e.g., after a network partition or DB restart).

**Validation strategies:**

| Strategy | How | Performance Impact |
|---|---|---|
| Test on borrow | Run validation query before giving connection | High — adds latency to every `getConnection()` |
| Test on return | Run validation query when connection is returned | Medium |
| Test while idle | Background thread validates idle connections | **Low — preferred** |
| JDBC4 `isValid()` | Uses driver-level ping (no SQL needed) | **Lowest** |

```java
// HikariCP uses JDBC4 isValid() by default — no validation query needed
HikariConfig config = new HikariConfig();
config.setConnectionTestQuery("SELECT 1"); // Only if your driver doesn't support isValid()
config.setValidationTimeout(5000); // 5 seconds
```

**Follow-up trap:** *"What's the HikariCP default validation approach?"*
HikariCP calls `Connection.isValid()` method (JDBC 4.0+), which uses a driver-specific lightweight ping — no SQL query needed. Only set `connectionTestQuery` for pre-JDBC 4.0 drivers.

---

### Q19. What happens when you use JDBC with a microservices architecture?

**Answer:**
Each microservice owns its database (Database-per-Service pattern), so JDBC considerations change:

1. **No cross-service joins** — services communicate via APIs, not shared databases
2. **Distributed transactions** — avoid 2PC/XA; use Saga pattern instead
3. **Connection pool per service** — each service manages its own pool
4. **Connection pool per replica** — read replicas need separate DataSource instances

```java
@Configuration
public class DataSourceConfig {
    @Bean
    @Primary
    public DataSource writeDataSource() {
        return createPool("jdbc:postgresql://primary:5432/orders", 10);
    }

    @Bean
    public DataSource readDataSource() {
        return createPool("jdbc:postgresql://replica:5432/orders", 15);
    }
}
```

**Follow-up trap:** *"Can you use @Transactional across two microservices?"*
No. `@Transactional` is bound to a single JDBC connection. For cross-service consistency, use the Saga pattern (choreography or orchestration) or eventual consistency.

---

### Q20. Explain the `fetch size` in JDBC and its performance impact.

**Answer:**
Fetch size controls how many rows the JDBC driver retrieves from the database per network round-trip.

```java
ps.setFetchSize(100); // Fetch 100 rows at a time
ResultSet rs = ps.executeQuery();
```

| Fetch Size | Effect |
|---|---|
| Small (10-50) | Low memory, many round-trips |
| Medium (100-500) | **Balanced** — good default |
| Large (1000+) | High memory, few round-trips |
| `Integer.MIN_VALUE` (MySQL) | Stream row-by-row (avoids OOM) |

**Critical for large result sets:**

```java
// PostgreSQL — must disable auto-commit for cursor-based fetching
conn.setAutoCommit(false);
PreparedStatement ps = conn.prepareStatement("SELECT * FROM big_table");
ps.setFetchSize(500); // Uses a server-side cursor
ResultSet rs = ps.executeQuery();
```

**Follow-up trap:** *"What's the default fetch size?"*
Driver-specific. PostgreSQL: fetches **all rows** at once by default (dangerous for large tables). MySQL: also fetches all. Oracle: 10 rows. Always set fetch size explicitly for large queries.

---

### Q21. How do you handle database schema migrations with JDBC?

**Answer:**
Raw JDBC doesn't have migration support. Use dedicated tools:

| Tool | Approach | Format |
|---|---|---|
| **Flyway** | Versioned SQL scripts | `V1__create_users.sql`, `V2__add_email.sql` |
| **Liquibase** | Changelog (XML/YAML/SQL) | Declarative changesets |

```sql
-- V1__create_users_table.sql (Flyway)
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- V2__add_phone_column.sql
ALTER TABLE users ADD COLUMN phone VARCHAR(20);
```

**Follow-up trap:** *"Can you run migrations in production with zero downtime?"*
Yes, but it requires discipline: never rename/drop columns in a single step. Use expand-and-contract pattern — add the new column, deploy code that writes to both, migrate data, deploy code that reads from new, drop old column.

---

### Q22. What is `RETURN_GENERATED_KEYS` and when do you use it?

**Answer:**
When inserting rows with auto-generated primary keys, you need the generated ID back:

```java
PreparedStatement ps = conn.prepareStatement(
    "INSERT INTO users (name, email) VALUES (?, ?)",
    Statement.RETURN_GENERATED_KEYS
);
ps.setString(1, "Alice");
ps.setString(2, "alice@example.com");
ps.executeUpdate();

ResultSet keys = ps.getGeneratedKeys();
if (keys.next()) {
    long generatedId = keys.getLong(1);
    System.out.println("Created user with ID: " + generatedId);
}
```

**Follow-up trap:** *"What if the table uses a UUID primary key instead of auto-increment?"*
Some databases (PostgreSQL) return UUIDs via `getGeneratedKeys()`. Others don't support it. In that case, generate the UUID in Java before inserting.

---

### Q23. How do you handle connection timeouts and query timeouts?

**Answer:**

```java
// Connection timeout — how long to wait for a connection from the pool
config.setConnectionTimeout(30000); // 30 seconds (HikariCP)

// Socket timeout — how long to wait for a response from the DB
// Set in JDBC URL:
// PostgreSQL: ?socketTimeout=30
// MySQL: ?socketTimeout=30000

// Statement/query timeout — max execution time for a single query
PreparedStatement ps = conn.prepareStatement("SELECT * FROM big_table");
ps.setQueryTimeout(10); // 10 seconds — throws SQLException on timeout

// Transaction timeout (Spring)
@Transactional(timeout = 30)
public void processOrder(Order order) { ... }
```

**Follow-up trap:** *"What happens to the database query when `setQueryTimeout` fires?"*
The JDBC driver sends a cancel signal to the database (e.g., `pg_cancel_backend()` in PostgreSQL). The query is aborted server-side, and the connection remains usable.

---

### Q24. What are `XA` transactions and when do you need them?

**Answer:**
XA (eXtended Architecture) transactions coordinate commits across **multiple resources** (e.g., two databases, or a database and a message queue) using the Two-Phase Commit (2PC) protocol.

```java
// XA Transaction across two databases
XADataSource xaDs1 = new PGXADataSource();
XADataSource xaDs2 = new MysqlXADataSource();

XAConnection xaConn1 = xaDs1.getXAConnection();
XAConnection xaConn2 = xaDs2.getXAConnection();

XAResource xaRes1 = xaConn1.getXAResource();
XAResource xaRes2 = xaConn2.getXAResource();

// Phase 1: Prepare
xaRes1.prepare(xid);
xaRes2.prepare(xid);

// Phase 2: Commit (only if both prepared successfully)
xaRes1.commit(xid, false);
xaRes2.commit(xid, false);
```

**Follow-up trap:** *"Why are XA transactions discouraged in microservices?"*
They create tight coupling between services, reduce throughput (lock held during 2PC), and are fragile (coordinator failure can leave resources locked). Use the Saga pattern instead.

---

### Q25. What are the common JDBC exceptions and how do you handle them?

**Answer:**

| Exception | Cause |
|---|---|
| `SQLSyntaxErrorException` | Malformed SQL |
| `SQLIntegrityConstraintViolationException` | Unique/FK/check constraint violated |
| `SQLTimeoutException` | Query or connection timeout |
| `SQLTransientConnectionException` | Temporary connection failure (retryable) |
| `SQLNonTransientConnectionException` | Permanent connection issue (DB down) |
| `SQLDataException` | Data conversion error |

```java
try {
    ps.executeUpdate();
} catch (SQLIntegrityConstraintViolationException e) {
    // Duplicate key — can handle gracefully
    if (e.getSQLState().equals("23505")) { // PostgreSQL unique violation
        throw new DuplicateEntityException("User already exists");
    }
} catch (SQLTransientConnectionException e) {
    // Retry — connection issue is temporary
    retryOperation();
} catch (SQLException e) {
    // Check SQL state for vendor-specific handling
    log.error("SQL State: {}, Error Code: {}", e.getSQLState(), e.getErrorCode());
    throw new DataAccessException("Database error", e);
}
```

**Follow-up trap:** *"What's the difference between SQL state and error code?"*
SQL state is standardized (ISO/ANSI SQL) — e.g., `23505` means unique violation across databases. Error code is vendor-specific (PostgreSQL, MySQL, Oracle use different codes). Always prefer SQL state for portable error handling.

---

### Q26. How does JDBC handle connection failover with read replicas?

**Answer:**

Most JDBC drivers support multiple hosts in the URL:

```properties
# PostgreSQL — automatic failover
jdbc:postgresql://primary:5432,standby1:5432,standby2:5432/mydb?targetServerType=primary

# MySQL — failover + load balancing
jdbc:mysql://primary:3306,standby1:3306/mydb?autoReconnect=true&failOverReadOnly=true

# MySQL — load-balanced reads
jdbc:mysql:loadbalance://replica1:3306,replica2:3306/mydb
```

For read/write splitting in Spring:

```java
public class RoutingDataSource extends AbstractRoutingDataSource {
    @Override
    protected Object determineCurrentLookupKey() {
        return TransactionSynchronizationManager.isCurrentTransactionReadOnly()
            ? "read" : "write";
    }
}
```

---

### Q27. What is `unwrap()` in JDBC and when do you need it?

**Answer:**
When using connection pools or JDBC wrappers, you sometimes need access to the underlying driver-specific object:

```java
// The pool gives you a HikariProxyConnection, not the raw PGConnection
Connection conn = dataSource.getConnection();

// To use PostgreSQL-specific features (COPY, LISTEN/NOTIFY):
if (conn.isWrapperFor(PGConnection.class)) {
    PGConnection pgConn = conn.unwrap(PGConnection.class);
    CopyManager copyManager = pgConn.getCopyAPI();
    copyManager.copyIn("COPY users FROM STDIN CSV", inputStream);
}
```

---

## Part 2: Scenario-Based Questions

---

### S1. "What happens if you don't close a JDBC connection?"

**Answer:**
**Immediate impact:**
- The connection remains open, consuming a slot in the connection pool
- The database keeps a server-side process/thread alive for that connection
- Any locks held by the connection are not released

**Over time:**
- Connection pool exhaustion — new requests get `ConnectionTimeoutException`
- Database reaches `max_connections` limit — entire application hangs
- Memory leak on both client and server side

**How to prevent:**

```java
// ALWAYS use try-with-resources (Java 7+)
try (Connection conn = dataSource.getConnection();
     PreparedStatement ps = conn.prepareStatement("SELECT * FROM users");
     ResultSet rs = ps.executeQuery()) {
    while (rs.next()) {
        // process results
    }
} // All three auto-closed here, in reverse order

// HikariCP leak detection
config.setLeakDetectionThreshold(60000); // Warn if connection not returned in 60s
```

**Follow-up:** *"What if you forget to close but GC eventually collects the Connection object?"*
The `finalize()` method *may* close it, but finalization is unreliable — it may never run or run too late. Never rely on GC for resource cleanup.

---

### S2. "Your connection pool is exhausted — how do you debug?"

**Answer:**

**Step 1: Confirm the symptom**
```
HikariPool-1 - Connection is not available, request timed out after 30000ms
```

**Step 2: Check pool metrics**
```java
HikariPoolMXBean poolProxy = ((HikariDataSource) ds).getHikariPoolMXBean();
log.info("Active: {}", poolProxy.getActiveConnections());
log.info("Idle: {}", poolProxy.getIdleConnections());
log.info("Waiting: {}", poolProxy.getThreadsAwaitingConnection());
log.info("Total: {}", poolProxy.getTotalConnections());
```

**Step 3: Enable leak detection**
```properties
spring.datasource.hikari.leak-detection-threshold=60000
```

**Step 4: Common root causes**

| Cause | Fix |
|---|---|
| Connection leak (not closing) | Fix code, use try-with-resources |
| Slow queries holding connections | Optimize queries, add indexes |
| `@Transactional` on long-running methods | Narrow transaction scope |
| External API calls inside transactions | Move HTTP calls outside transaction |
| Pool too small for load | Increase `maximumPoolSize` (last resort) |

**Step 5: Check database side**
```sql
-- PostgreSQL: see active connections
SELECT * FROM pg_stat_activity WHERE datname = 'mydb';

-- MySQL: see active connections  
SHOW PROCESSLIST;
```

---

### S3. "How do you handle database failover in JDBC?"

**Answer:**

**Level 1: Driver-level failover**
```properties
# PostgreSQL multiple hosts
jdbc:postgresql://primary:5432,standby:5432/mydb?targetServerType=primary&connectTimeout=5
```

**Level 2: Connection pool retry**
```java
HikariConfig config = new HikariConfig();
config.setConnectionTimeout(5000);    // Short timeout
config.setMaximumPoolSize(10);
config.setInitializationFailTimeout(-1); // Don't fail on startup if DB is down
```

**Level 3: Application-level retry**
```java
@Retryable(
    retryFor = SQLTransientConnectionException.class,
    maxAttempts = 3,
    backoff = @Backoff(delay = 1000, multiplier = 2)
)
public User findUser(long id) {
    return jdbcTemplate.queryForObject(
        "SELECT * FROM users WHERE id = ?", userRowMapper, id
    );
}
```

**Level 4: DNS-based failover**
Use a DNS name (e.g., AWS RDS endpoint) that automatically points to the new primary after failover. The connection pool will create new connections to the new primary as old ones die.

---

### S4. "PreparedStatement cache hit ratio is low — why?"

**Answer:**

**Root causes:**

1. **String concatenation in SQL** — even a space difference creates a new plan
```java
// WRONG — generates a new plan for each call
String sql = "SELECT * FROM users WHERE id = " + id; // Different SQL each time

// RIGHT — identical SQL, different parameters
PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE id = ?");
```

2. **Dynamic IN clauses** — different sizes generate different SQL
```java
// WRONG — "WHERE id IN (?,?)" and "WHERE id IN (?,?,?)" are different
String sql = "SELECT * FROM users WHERE id IN ("
    + ids.stream().map(i -> "?").collect(Collectors.joining(",")) + ")";

// FIX — use a fixed-size array or PostgreSQL's ANY()
PreparedStatement ps = conn.prepareStatement(
    "SELECT * FROM users WHERE id = ANY(?)"
);
ps.setArray(1, conn.createArrayOf("INTEGER", ids.toArray()));
```

3. **ORM-generated SQL variations** — Hibernate generates slightly different SQL based on which fields are loaded

4. **Per-connection cache on PostgreSQL** — each connection has its own plan cache. With a big pool, caches are cold.

**How to measure:**
```sql
-- PostgreSQL
SELECT query, calls, mean_exec_time
FROM pg_stat_statements
ORDER BY calls DESC;
```

---

### S5. "How do you implement retry logic for transient database failures?"

**Answer:**

```java
public <T> T executeWithRetry(Supplier<T> operation, int maxRetries) {
    int attempt = 0;
    while (true) {
        try {
            return operation.get();
        } catch (SQLTransientException e) {
            attempt++;
            if (attempt >= maxRetries) {
                throw new DataAccessException("Failed after " + maxRetries + " retries", e);
            }
            long backoff = (long) Math.pow(2, attempt) * 100; // exponential backoff
            log.warn("Transient DB error, retry {}/{} in {}ms", attempt, maxRetries, backoff);
            Thread.sleep(backoff);
        } catch (SQLNonTransientException e) {
            throw new DataAccessException("Non-transient DB error", e); // Don't retry
        }
    }
}
```

**With Spring Retry:**
```java
@Retryable(
    retryFor = {TransientDataAccessException.class, CannotAcquireLockException.class},
    noRetryFor = {DuplicateKeyException.class},
    maxAttempts = 3,
    backoff = @Backoff(delay = 200, multiplier = 2, maxDelay = 5000)
)
public void saveOrder(Order order) {
    jdbcTemplate.update("INSERT INTO orders ...", order.getId(), order.getTotal());
}

@Recover
public void saveOrderFallback(TransientDataAccessException e, Order order) {
    log.error("Order {} failed after retries, sending to dead letter queue", order.getId());
    deadLetterQueue.send(order);
}
```

**Key rules:**
- Only retry **transient** errors (network blips, deadlocks, lock timeouts)
- Never retry constraint violations or syntax errors
- Use **exponential backoff with jitter** to avoid thundering herd
- Set a **maximum retry count** (3-5 is typical)
- Ensure the operation is **idempotent** (use idempotency keys)

---

### S6. "Your batch insert is slow — how to optimize?"

**Answer:**

**Baseline — naive approach (~5 inserts/sec):**
```java
for (Order o : orders) {
    ps.setInt(1, o.getId());
    ps.executeUpdate(); // One round-trip per row!
}
```

**Level 1: JDBC batch (~500 inserts/sec)**
```java
conn.setAutoCommit(false);
for (Order o : orders) {
    ps.setInt(1, o.getId());
    ps.addBatch();
}
ps.executeBatch();
conn.commit();
```

**Level 2: Rewrite batched statements (~5,000 inserts/sec for MySQL)**
```properties
jdbc:mysql://host/db?rewriteBatchedStatements=true
# Converts individual INSERTs into: INSERT INTO t VALUES (...),(...),(...)
```

**Level 3: COPY protocol (~50,000+ inserts/sec for PostgreSQL)**
```java
PGConnection pgConn = conn.unwrap(PGConnection.class);
CopyManager copy = pgConn.getCopyAPI();
copy.copyIn("COPY orders FROM STDIN WITH CSV", csvInputStream);
```

**Level 4: Application-level parallelism**
```java
// Split data into chunks, insert in parallel with multiple connections
List<List<Order>> chunks = Lists.partition(orders, 1000);
ExecutorService executor = Executors.newFixedThreadPool(4);
chunks.forEach(chunk -> executor.submit(() -> batchInsert(chunk)));
```

**Checklist:**
- [x] Auto-commit OFF
- [x] Use `addBatch()`/`executeBatch()`
- [x] Use `rewriteBatchedStatements=true` (MySQL)
- [x] Batch size 500-5000
- [x] Drop indexes before bulk load, recreate after
- [x] Use `UNLOGGED` tables for temp loads (PostgreSQL)

---

### S7. "How do you prevent SQL injection in dynamic queries?"

**Answer:**

**Scenario:** Build a search query with optional filters and dynamic sort.

```java
// UNSAFE approach — DO NOT DO THIS
String sql = "SELECT * FROM products WHERE 1=1";
if (name != null) sql += " AND name LIKE '%" + name + "%'";
if (category != null) sql += " AND category = '" + category + "'";
sql += " ORDER BY " + sortColumn + " " + sortDirection;

// SAFE approach
public List<Product> search(String name, String category, String sortColumn, String sortDir) {
    // Whitelist sort column and direction
    Set<String> validColumns = Set.of("name", "price", "created_at");
    Set<String> validDirs = Set.of("ASC", "DESC");
    if (!validColumns.contains(sortColumn)) throw new IllegalArgumentException("Invalid sort");
    if (!validDirs.contains(sortDir.toUpperCase())) throw new IllegalArgumentException("Invalid dir");

    StringBuilder sql = new StringBuilder("SELECT * FROM products WHERE 1=1");
    List<Object> params = new ArrayList<>();

    if (name != null) {
        sql.append(" AND name LIKE ?");
        params.add("%" + name + "%");
    }
    if (category != null) {
        sql.append(" AND category = ?");
        params.add(category);
    }
    sql.append(" ORDER BY ").append(sortColumn).append(" ").append(sortDir);

    PreparedStatement ps = conn.prepareStatement(sql.toString());
    for (int i = 0; i < params.size(); i++) {
        ps.setObject(i + 1, params.get(i));
    }
    return mapResults(ps.executeQuery());
}
```

---

### S8. "Connection leak detected in production — investigation steps?"

**Answer:**

**Step 1: Confirm with HikariCP metrics**
```
WARN  HikariPool-1 - Connection leak detection triggered for connection com.mysql.cj.jdbc.ConnectionImpl@1a2b3c,
on thread http-nio-8080-exec-5, stack trace follows
```

**Step 2: Read the stack trace** — it shows exactly where the connection was checked out but never returned.

**Step 3: Common patterns that cause leaks:**

```java
// LEAK Pattern 1: Exception before close()
Connection conn = dataSource.getConnection();
PreparedStatement ps = conn.prepareStatement("...");
ps.executeUpdate(); // throws exception
conn.close(); // NEVER REACHED

// FIX: try-with-resources
try (Connection conn = dataSource.getConnection();
     PreparedStatement ps = conn.prepareStatement("...")) {
    ps.executeUpdate();
}

// LEAK Pattern 2: Early return
Connection conn = dataSource.getConnection();
if (someCondition) {
    return null; // conn is leaked!
}
conn.close();

// LEAK Pattern 3: Storing connection in instance variable
class UserDao {
    private Connection conn; // WRONG — shared across requests
    
    public UserDao(DataSource ds) {
        this.conn = ds.getConnection(); // Checked out once, never returned
    }
}
```

**Step 4: Enable leak detection**
```properties
spring.datasource.hikari.leak-detection-threshold=30000
```

**Step 5: Search codebase for anti-patterns**
```bash
grep -rn "getConnection()" src/ | grep -v "try"
```

---

### S9. "Walk me through a real-world HikariCP configuration for a Spring Boot production app."

**Answer:**

```yaml
# application.yml — production config
spring:
  datasource:
    url: jdbc:postgresql://db-primary.internal:5432/orderdb?ssl=true&sslmode=require
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    hikari:
      pool-name: OrderServicePool
      maximum-pool-size: 10        # 4 cores * 2 + 1 = ~10
      minimum-idle: 5              # Pre-warm 5 connections
      connection-timeout: 30000    # 30s max wait for connection
      idle-timeout: 600000         # 10min before idle connection is closed
      max-lifetime: 1800000        # 30min max connection lifetime
      leak-detection-threshold: 60000  # Warn if connection held > 60s
      validation-timeout: 5000     # 5s for validation
      keepalive-time: 300000       # Send keepalive every 5min
      data-source-properties:
        prepStmtCacheSize: 250     # PreparedStatement cache per connection
        prepStmtCacheSqlLimit: 2048
        useServerPrepStmts: true   # Server-side prepared statements
```

**Key decisions explained:**
- `maximum-pool-size: 10` — Start small. Monitor and increase only if `threadsAwaitingConnection` is consistently > 0.
- `max-lifetime: 1800000` — Must be < database's connection timeout (PostgreSQL default: `tcp_keepalives_idle`). Prevents stale connections after network events.
- `leak-detection-threshold: 60000` — In production, any connection held > 60s is suspicious.
- `keepalive-time: 300000` — Prevents firewalls from killing idle connections.

---

### S10. "Explain transaction isolation level trade-offs with a concrete example."

**Answer:**

**Scenario:** An e-commerce system checking inventory before placing an order.

**`READ_COMMITTED` (default in PostgreSQL):**
```
Thread 1: SELECT stock FROM products WHERE id = 1;  → 5
Thread 2: SELECT stock FROM products WHERE id = 1;  → 5
Thread 1: UPDATE products SET stock = 4 WHERE id = 1;
Thread 1: COMMIT;
Thread 2: UPDATE products SET stock = 4 WHERE id = 1; // BUG! Stock goes 5→4→4, should be 3
Thread 2: COMMIT;
```
**Problem:** Lost update. Two threads both "see" 5, both decrement to 4.

**`SERIALIZABLE` (prevents all anomalies):**
```
Thread 1: BEGIN SERIALIZABLE;
Thread 1: SELECT stock FROM products WHERE id = 1;  → 5
Thread 2: BEGIN SERIALIZABLE;
Thread 2: SELECT stock FROM products WHERE id = 1;  → 5
Thread 1: UPDATE products SET stock = 4 WHERE id = 1;
Thread 1: COMMIT;
Thread 2: UPDATE products SET stock = 4 WHERE id = 1;
Thread 2: COMMIT; → ERROR: could not serialize access
```
**Fix in Thread 2:** Retry the entire transaction.

**Practical recommendation:**
Use `READ_COMMITTED` + `SELECT ... FOR UPDATE` for the specific rows you need to protect:

```java
conn.setAutoCommit(false);
conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

PreparedStatement ps = conn.prepareStatement(
    "SELECT stock FROM products WHERE id = ? FOR UPDATE" // Row-level lock
);
ps.setInt(1, productId);
ResultSet rs = ps.executeQuery();
if (rs.next() && rs.getInt("stock") > 0) {
    conn.prepareStatement("UPDATE products SET stock = stock - 1 WHERE id = ?")
        .executeUpdate();
}
conn.commit();
```

---

### S11. "How do you detect and prevent deadlocks via JDBC?"

**Answer:**

**Deadlock scenario:**
```
Thread A: UPDATE accounts SET balance = balance - 100 WHERE id = 1;  (locks row 1)
Thread B: UPDATE accounts SET balance = balance - 200 WHERE id = 2;  (locks row 2)
Thread A: UPDATE accounts SET balance = balance + 100 WHERE id = 2;  (waits for row 2 → LOCKED by B)
Thread B: UPDATE accounts SET balance = balance + 200 WHERE id = 1;  (waits for row 1 → LOCKED by A)
// DEADLOCK!
```

**Prevention strategies:**

1. **Consistent ordering** — always acquire locks in the same order (e.g., by account ID ascending)
```java
long[] ids = {fromId, toId};
Arrays.sort(ids);
for (long id : ids) {
    ps.setLong(1, id);
    ps.executeUpdate(); // Lock in consistent order
}
```

2. **Lock timeout** — fail fast instead of waiting forever
```java
Statement stmt = conn.createStatement();
stmt.execute("SET lock_timeout = '5s'"); // PostgreSQL
```

3. **Retry on deadlock detection**
```java
try {
    transfer(fromId, toId, amount);
} catch (SQLException e) {
    if ("40P01".equals(e.getSQLState())) { // PostgreSQL deadlock
        log.warn("Deadlock detected, retrying...");
        transfer(fromId, toId, amount); // Retry
    }
}
```

---

### S12. "You're migrating from a monolith to microservices. The monolith has a single database with cross-table transactions. How do you handle this?"

**Answer:**

**Phase 1: Identify transaction boundaries**
```sql
-- Current monolith: single transaction across tables
BEGIN;
INSERT INTO orders (id, user_id, total) VALUES (...);
INSERT INTO order_items (order_id, product_id, qty) VALUES (...);
UPDATE inventory SET stock = stock - qty WHERE product_id = ...;
UPDATE user_loyalty SET points = points + ... WHERE user_id = ...;
COMMIT;
```

**Phase 2: Determine service boundaries**
- Order Service: `orders`, `order_items`
- Inventory Service: `inventory`
- Loyalty Service: `user_loyalty`

**Phase 3: Replace with Saga pattern**
```java
// Orchestrator Saga
public class CreateOrderSaga {
    public void execute(OrderRequest request) {
        try {
            orderService.createOrder(request);    // Local transaction
            inventoryService.reserve(request);     // API call, separate transaction
            loyaltyService.addPoints(request);     // API call, separate transaction
        } catch (InventoryException e) {
            orderService.cancelOrder(request);     // Compensating transaction
            throw e;
        } catch (LoyaltyException e) {
            inventoryService.release(request);     // Compensating transaction
            orderService.cancelOrder(request);     // Compensating transaction
            throw e;
        }
    }
}
```

---

### S13. "Your application uses JPA/Hibernate but you need raw JDBC for a bulk operation. How do you mix them safely?"

**Answer:**

```java
@Service
public class BulkImportService {

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public void bulkImport(List<Record> records) {
        // Flush Hibernate session first to avoid stale data
        em.flush();
        em.clear();

        // Get raw JDBC connection from Hibernate session
        Session session = em.unwrap(Session.class);
        session.doWork(connection -> {
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO records (id, data) VALUES (?, ?) ON CONFLICT DO NOTHING")) {
                for (Record r : records) {
                    ps.setLong(1, r.getId());
                    ps.setString(2, r.getData());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            // Don't commit here — let @Transactional manage it
        });
    }
}
```

**Key points:**
- `em.flush()` — writes pending Hibernate changes to DB before raw JDBC sees the table
- `em.clear()` — detaches entities so Hibernate doesn't think its cache is current
- Don't call `commit()`/`rollback()` inside `doWork()` — let Spring manage the transaction

---

### S14. "Your monitoring shows connections are being created and destroyed rapidly. What's wrong?"

**Answer:**

**Diagnosis:** Connections are "thrashing" — being created, used briefly, and destroyed instead of being pooled.

**Common causes:**

| Cause | Evidence | Fix |
|---|---|---|
| `DriverManager` used instead of `DataSource` | No pool at all | Switch to HikariCP |
| `maxLifetime` too short | Connections expire before reuse | Set to 30min (1800000ms) |
| `idleTimeout` too short | Idle connections evicted too fast | Set to 10min (600000ms) |
| `minimumIdle` too low | Pool drains during low traffic | Match to expected baseline |
| `maxLifetime` close to DB timeout | Race condition — pool closes during DB timeout | Set `maxLifetime` 30s less than DB timeout |
| Connection validation failure | Connections are created, fail validation, destroyed | Check network, fix validation query |

```yaml
# Fix: tune pool timings
spring:
  datasource:
    hikari:
      minimum-idle: 5
      maximum-pool-size: 10
      idle-timeout: 600000      # 10 minutes
      max-lifetime: 1800000     # 30 minutes
      keepalive-time: 300000    # 5 minutes
```

---

### S15. "How do you implement a multi-tenant application with JDBC?"

**Answer:**

**Strategy 1: Schema-per-tenant (moderate isolation)**
```java
public class TenantAwareDataSource extends AbstractRoutingDataSource {
    @Override
    protected Object determineCurrentLookupKey() {
        return TenantContext.getCurrentTenant(); // From ThreadLocal
    }
}

// Set schema per request
public class TenantInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, ...) {
        String tenant = request.getHeader("X-Tenant-ID");
        TenantContext.setCurrentTenant(tenant);
        return true;
    }
}
```

**Strategy 2: Database-per-tenant (maximum isolation)**
```java
// Separate connection pool per tenant
Map<String, DataSource> tenantDataSources = new ConcurrentHashMap<>();

public DataSource getDataSource(String tenantId) {
    return tenantDataSources.computeIfAbsent(tenantId, id -> {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:postgresql://localhost:5432/tenant_" + id);
        config.setMaximumPoolSize(5);
        return new HikariDataSource(config);
    });
}
```

**Strategy 3: Shared table with tenant column (minimal isolation)**
```java
// Every query must include tenant filter
PreparedStatement ps = conn.prepareStatement(
    "SELECT * FROM orders WHERE tenant_id = ? AND id = ?"
);
ps.setString(1, TenantContext.getCurrentTenant());
ps.setLong(2, orderId);
```

---

### S16. "How do you test JDBC code without a real database?"

**Answer:**

**Option 1: In-memory database (H2)**
```java
@SpringBootTest
@AutoConfigureTestDatabase // Uses H2 by default
class UserRepositoryTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldInsertUser() {
        jdbcTemplate.update("INSERT INTO users (name) VALUES (?)", "Alice");
        int count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
        assertEquals(1, count);
    }
}
```

**Option 2: Testcontainers (real database in Docker)**
```java
@Testcontainers
class UserRepositoryTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
}
```

**Which to choose?** Use H2 for unit tests (fast). Use Testcontainers for integration tests (real DB behavior, catches SQL dialect issues).

---

### S17. "Your production database has 10M rows in the `orders` table. A developer wrote `SELECT * FROM orders` — what happens?"

**Answer:**

**What happens:**
1. Database executes a full table scan (no WHERE clause)
2. All 10M rows are loaded into JDBC driver memory (default fetch size fetches all)
3. **`OutOfMemoryError`** — 10M rows × ~1KB each = ~10GB in JVM heap

**Immediate fix — set fetch size for streaming:**
```java
conn.setAutoCommit(false); // Required for PostgreSQL cursor mode
PreparedStatement ps = conn.prepareStatement("SELECT * FROM orders");
ps.setFetchSize(500); // Fetch 500 rows at a time

ResultSet rs = ps.executeQuery();
while (rs.next()) {
    // Process one row at a time — constant memory usage
}
```

**Long-term fix — pagination:**
```java
PreparedStatement ps = conn.prepareStatement(
    "SELECT * FROM orders WHERE id > ? ORDER BY id LIMIT ?"
);
long lastId = 0;
int pageSize = 1000;

while (true) {
    ps.setLong(1, lastId);
    ps.setInt(2, pageSize);
    ResultSet rs = ps.executeQuery();
    int count = 0;
    while (rs.next()) {
        lastId = rs.getLong("id");
        count++;
        // process row
    }
    if (count < pageSize) break; // Last page
}
```

---

### S18. "How do you monitor JDBC connection pool health in production?"

**Answer:**

**1. Expose HikariCP metrics via Micrometer (Spring Boot Actuator):**
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,metrics
  metrics:
    tags:
      application: order-service
```

**2. Key metrics to alert on:**

| Metric | Threshold | Action |
|---|---|---|
| `hikaricp.connections.active` | > 80% of max | Investigate slow queries |
| `hikaricp.connections.pending` | > 0 for > 30s | Connection starvation |
| `hikaricp.connections.timeout.total` | Any increase | Critical — requests are failing |
| `hikaricp.connections.creation.total` | Rapid increases | Connection thrashing |

**3. Grafana dashboard queries (Prometheus):**
```promql
hikaricp_connections_active{pool="OrderServicePool"}
hikaricp_connections_idle{pool="OrderServicePool"}
hikaricp_connections_pending{pool="OrderServicePool"}
rate(hikaricp_connections_timeout_total[5m])
```

---

### S19. "You need to execute a long-running report query without blocking the main connection pool."

**Answer:**

```java
@Configuration
public class DataSourceConfig {

    @Bean
    @Primary
    public DataSource transactionalPool() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:postgresql://primary:5432/mydb");
        config.setMaximumPoolSize(10);
        config.setPoolName("TransactionalPool");
        return new HikariDataSource(config);
    }

    @Bean("reportPool")
    public DataSource reportPool() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:postgresql://replica:5432/mydb"); // Read replica
        config.setMaximumPoolSize(3);   // Small pool for reports
        config.setPoolName("ReportPool");
        config.setReadOnly(true);
        // Longer timeouts for reports
        config.addDataSourceProperty("socketTimeout", "300"); // 5 min
        return new HikariDataSource(config);
    }
}

@Service
public class ReportService {
    @Autowired
    @Qualifier("reportPool")
    private DataSource reportDataSource;

    public ReportData generateMonthlyReport(YearMonth month) {
        try (Connection conn = reportDataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement ps = conn.prepareStatement("SELECT ...");
            ps.setFetchSize(1000); // Stream results
            ps.setQueryTimeout(300); // 5 min max
            // ...
        }
    }
}
```

---

### S20. "Explain how Spring's `JdbcTemplate` wraps raw JDBC and when you'd use it."

**Answer:**

`JdbcTemplate` eliminates JDBC boilerplate (resource management, exception translation) while keeping you in control of SQL:

```java
// Raw JDBC — 20 lines
Connection conn = null;
PreparedStatement ps = null;
ResultSet rs = null;
try {
    conn = dataSource.getConnection();
    ps = conn.prepareStatement("SELECT * FROM users WHERE id = ?");
    ps.setInt(1, userId);
    rs = ps.executeQuery();
    if (rs.next()) {
        return new User(rs.getInt("id"), rs.getString("name"));
    }
    return null;
} catch (SQLException e) {
    throw new DataAccessException("Query failed", e);
} finally {
    if (rs != null) rs.close();
    if (ps != null) ps.close();
    if (conn != null) conn.close();
}

// JdbcTemplate — 3 lines
User user = jdbcTemplate.queryForObject(
    "SELECT * FROM users WHERE id = ?",
    (rs, rowNum) -> new User(rs.getInt("id"), rs.getString("name")),
    userId
);
```

**When to use what:**

| Approach | Use When |
|---|---|
| Raw JDBC | Performance-critical batch ops, COPY protocol, driver-specific features |
| `JdbcTemplate` | CRUD operations, simple queries, when you want SQL control |
| Spring Data JPA | Standard CRUD with entities, when you want to avoid writing SQL |
| jOOQ | Complex type-safe queries, reporting |

---

### S21. "How do you implement read/write splitting at the JDBC level?"

**Answer:**

```java
public class ReadWriteRoutingDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        return TransactionSynchronizationManager.isCurrentTransactionReadOnly()
            ? DataSourceType.READ
            : DataSourceType.WRITE;
    }
}

@Configuration
public class RoutingConfig {
    @Bean
    public DataSource routingDataSource(
            @Qualifier("writeDS") DataSource writeDS,
            @Qualifier("readDS") DataSource readDS) {
        ReadWriteRoutingDataSource routing = new ReadWriteRoutingDataSource();
        Map<Object, Object> map = Map.of(
            DataSourceType.WRITE, writeDS,
            DataSourceType.READ, readDS
        );
        routing.setTargetDataSources(map);
        routing.setDefaultTargetDataSource(writeDS);
        return routing;
    }
}

// Usage — just mark your service method
@Transactional(readOnly = true) // Routes to read replica
public List<Order> getOrders() { ... }

@Transactional // Routes to primary
public void createOrder(Order order) { ... }
```

---

### S22. "Your JDBC-based batch job processes 100M rows. How do you make it resumable after a failure?"

**Answer:**

```java
public void processInChunks() {
    long lastProcessedId = getCheckpoint(); // Load from checkpoint table

    while (true) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM records WHERE id > ? ORDER BY id LIMIT 10000"
            );
            ps.setLong(1, lastProcessedId);
            ps.setFetchSize(1000);
            ResultSet rs = ps.executeQuery();

            int count = 0;
            while (rs.next()) {
                processRecord(rs);
                lastProcessedId = rs.getLong("id");
                count++;
            }

            // Save checkpoint in the SAME transaction
            PreparedStatement checkpoint = conn.prepareStatement(
                "UPDATE job_checkpoints SET last_id = ?, updated_at = NOW() WHERE job_name = ?"
            );
            checkpoint.setLong(1, lastProcessedId);
            checkpoint.setString(2, "batch_import");
            checkpoint.executeUpdate();

            conn.commit();

            if (count < 10000) break; // Done
        }
    }
}

private long getCheckpoint() {
    return jdbcTemplate.queryForObject(
        "SELECT COALESCE(last_id, 0) FROM job_checkpoints WHERE job_name = ?",
        Long.class, "batch_import"
    );
}
```

---

### S23. "You see `Too many connections` error on your MySQL database — how do you investigate and fix?"

**Answer:**

**Step 1: Check current connections**
```sql
SHOW STATUS LIKE 'Threads_connected';
SHOW VARIABLES LIKE 'max_connections';  -- Default: 151
SHOW PROCESSLIST;
```

**Step 2: Identify the source**
```sql
-- Group connections by user/host
SELECT user, host, db, command, COUNT(*) as count
FROM information_schema.processlist
GROUP BY user, host, db, command
ORDER BY count DESC;
```

**Step 3: Common causes and fixes**

| Cause | Fix |
|---|---|
| Too many app instances × large pool | Reduce `maximumPoolSize` per instance |
| Connection leaks | Enable `leakDetectionThreshold`, fix code |
| Sleeping connections from old deploy | Set `wait_timeout=300` in MySQL |
| Monitoring tools holding connections | Use separate credentials with lower limits |
| No connection pooling | Add HikariCP |

**Step 4: Calculate needed connections**
```
Total = instances × pool_size_per_instance + admin_connections
       = 5 × 10 + 5 = 55 connections

Set max_connections = 75 (with headroom)
```

---

### S24. "How do you handle time zones correctly with JDBC?"

**Answer:**

```java
// WRONG — loses timezone information
Timestamp ts = rs.getTimestamp("created_at");
// The Timestamp is adjusted to JVM's default timezone — unpredictable

// RIGHT — use OffsetDateTime or ZonedDateTime
OffsetDateTime odt = rs.getObject("created_at", OffsetDateTime.class);

// When inserting, be explicit:
ps.setObject(1, OffsetDateTime.now(ZoneOffset.UTC));

// JDBC URL — set session timezone
// PostgreSQL:
// jdbc:postgresql://host/db?options=-c%20timezone=UTC

// MySQL:
// jdbc:mysql://host/db?serverTimezone=UTC&useLegacyDatetimeCode=false
```

**Best practice:** Store everything as `TIMESTAMP WITH TIME ZONE` in the database and use `OffsetDateTime` in Java. Convert to the user's timezone only in the presentation layer.

---

### S25. "Explain N+1 query problem from a JDBC perspective and how to solve it."

**Answer:**

**The problem:**
```java
// 1 query: Get all orders
ResultSet orders = stmt.executeQuery("SELECT * FROM orders");

while (orders.next()) {
    long orderId = orders.getLong("id");
    // N queries: Get items for EACH order
    PreparedStatement itemsPs = conn.prepareStatement(
        "SELECT * FROM order_items WHERE order_id = ?"
    );
    itemsPs.setLong(1, orderId);
    ResultSet items = itemsPs.executeQuery();
    // ... 1000 orders = 1001 queries!
}
```

**Solution 1: JOIN**
```java
ResultSet rs = stmt.executeQuery(
    "SELECT o.*, oi.product_id, oi.quantity " +
    "FROM orders o JOIN order_items oi ON o.id = oi.order_id"
);
```

**Solution 2: Batch fetch with IN clause**
```java
// Get all order IDs first
List<Long> orderIds = ...;

// Fetch ALL items in ONE query
PreparedStatement ps = conn.prepareStatement(
    "SELECT * FROM order_items WHERE order_id = ANY(?)"
);
ps.setArray(1, conn.createArrayOf("BIGINT", orderIds.toArray()));
ResultSet items = ps.executeQuery();

// Group in memory
Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
while (items.next()) {
    long orderId = items.getLong("order_id");
    itemsByOrder.computeIfAbsent(orderId, k -> new ArrayList<>())
                .add(mapItem(items));
}
```

---

### S26. "Design a simple connection pool from scratch — what would you need?"

**Answer:**

This is a system design question testing your understanding of pooling internals:

```java
public class SimpleConnectionPool {
    private final BlockingQueue<Connection> pool;
    private final String url, user, password;
    private final int maxSize;
    private final AtomicInteger currentSize = new AtomicInteger(0);

    public SimpleConnectionPool(String url, String user, String password, int maxSize) {
        this.url = url;
        this.user = user;
        this.password = password;
        this.maxSize = maxSize;
        this.pool = new LinkedBlockingQueue<>(maxSize);
    }

    public Connection getConnection(long timeoutMs) throws SQLException {
        Connection conn = pool.poll(); // Non-blocking
        if (conn != null && conn.isValid(2)) {
            return wrapConnection(conn);
        }

        if (currentSize.get() < maxSize) {
            if (currentSize.incrementAndGet() <= maxSize) {
                return wrapConnection(DriverManager.getConnection(url, user, password));
            }
            currentSize.decrementAndGet();
        }

        // Pool full — wait
        try {
            conn = pool.poll(timeoutMs, TimeUnit.MILLISECONDS);
            if (conn == null) throw new SQLException("Connection timeout");
            return wrapConnection(conn);
        } catch (InterruptedException e) {
            throw new SQLException("Interrupted waiting for connection", e);
        }
    }

    private Connection wrapConnection(Connection real) {
        // Return a proxy that overrides close() to return to pool
        return (Connection) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class[]{Connection.class},
            (proxy, method, args) -> {
                if ("close".equals(method.getName())) {
                    pool.offer(real); // Return to pool instead of closing
                    return null;
                }
                return method.invoke(real, args);
            }
        );
    }
}
```

**What a production pool (HikariCP) adds:**
- Connection validation health checks
- Background eviction of idle/expired connections
- Thread-safe with `ConcurrentBag` (lock-free data structure)
- Metrics and JMX monitoring
- Leak detection
- Connection reset (clear transaction state)
- Suspend/resume capability

---

### S27. "How do you handle database connection encryption (SSL/TLS) in JDBC?"

**Answer:**

```properties
# PostgreSQL
jdbc:postgresql://host:5432/db?ssl=true&sslmode=verify-full&sslrootcert=/path/ca.crt

# MySQL
jdbc:mysql://host:3306/db?useSSL=true&requireSSL=true&verifyServerCertificate=true
    &trustCertificateKeyStoreUrl=file:/path/truststore.jks
    &trustCertificateKeyStorePassword=changeit

# Oracle
jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS=(PROTOCOL=tcps)(HOST=host)(PORT=2484))(CONNECT_DATA=(SERVICE_NAME=orcl)))
```

**SSL modes (PostgreSQL):**

| Mode | Encryption | Certificate Validation |
|---|---|---|
| `disable` | No | No |
| `allow` | Optional | No |
| `prefer` | Try SSL, fall back | No |
| `require` | **Yes** | **No** — vulnerable to MITM |
| `verify-ca` | Yes | Validates CA |
| `verify-full` | Yes | **Validates CA + hostname** — use this |

**Follow-up trap:** *"Is `sslmode=require` secure?"*
No. It encrypts the connection but doesn't verify the server's identity. An attacker could intercept the connection (MITM). Always use `verify-full` in production.

---

### S28. "Your Java application needs to support both PostgreSQL and MySQL. How do you write portable JDBC code?"

**Answer:**

1. **Use ANSI SQL** wherever possible
2. **Abstract database-specific SQL** behind a strategy pattern
3. **Test with both databases** using Testcontainers

```java
public interface SqlDialect {
    String upsertSql(String table, String... columns);
    String paginate(String sql, int offset, int limit);
}

public class PostgresDialect implements SqlDialect {
    @Override
    public String upsertSql(String table, String... columns) {
        return "INSERT INTO " + table + " (...) VALUES (...) ON CONFLICT DO UPDATE SET ...";
    }

    @Override
    public String paginate(String sql, int offset, int limit) {
        return sql + " OFFSET " + offset + " LIMIT " + limit;
    }
}

public class MySqlDialect implements SqlDialect {
    @Override
    public String upsertSql(String table, String... columns) {
        return "INSERT INTO " + table + " (...) VALUES (...) ON DUPLICATE KEY UPDATE ...";
    }

    @Override
    public String paginate(String sql, int offset, int limit) {
        return sql + " LIMIT " + limit + " OFFSET " + offset;
    }
}
```

**Portability pitfalls:**
- `BOOLEAN` type: PostgreSQL native, MySQL `TINYINT(1)`
- Auto-increment: PostgreSQL `SERIAL`/`GENERATED`, MySQL `AUTO_INCREMENT`
- String comparison: PostgreSQL case-sensitive by default, MySQL depends on collation
- `LIMIT/OFFSET` vs `FETCH FIRST` (ANSI SQL)
- JSON handling: completely different between databases

---

### S29. "Walk me through what happens at the network level when you execute a JDBC query."

**Answer:**

```
1. Application: ps.executeQuery()
2. JDBC Driver: Serializes SQL + parameters into database wire protocol
   - PostgreSQL: Extended Query protocol (Parse, Bind, Describe, Execute, Sync messages)
   - MySQL: COM_STMT_EXECUTE packet
3. TCP: Send packet(s) to database server (may require multiple TCP segments)
4. TLS: If SSL enabled, encrypt the payload
5. Network: Packets traverse the network (1-5ms within same DC, 50-200ms cross-region)
6. Database Server:
   a. Parse SQL (or find in prepared statement cache)
   b. Plan query (or find plan in cache)
   c. Execute plan (read from disk/buffer cache)
   d. Serialize results into wire protocol
7. Results sent back: row data in protocol-specific format
8. JDBC Driver: Deserializes rows into ResultSet
   - Fetches `fetchSize` rows at a time (driver-dependent default)
9. Application: rs.next() returns first row
```

**Where time is spent:**
- Network RTT: 0.1ms (local) to 200ms (cross-region)
- Parse/Plan: 0.01–1ms (cached), 1–100ms (cold)
- Execution: depends entirely on the query
- Data transfer: depends on result size and network bandwidth

This is why connection pooling (eliminates steps 1-4 for setup) and prepared statements (eliminates parse/plan) are so important.

---

### S30. "How do you audit database access in a JDBC application?"

**Answer:**

**Level 1: Application-level audit with JDBC wrapper**
```java
public class AuditingConnection implements InvocationHandler {
    private final Connection target;
    private final AuditLogger auditLogger;

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if (method.getName().equals("prepareStatement")) {
            String sql = (String) args[0];
            auditLogger.log(SecurityContext.getCurrentUser(), sql, Instant.now());
        }
        return method.invoke(target, args);
    }
}
```

**Level 2: Framework-level audit (Spring)**
```java
@Component
public class JdbcAuditInterceptor extends EmptyInterceptor {
    @Override
    public String onPrepareStatement(String sql) {
        MDC.put("sql", sql);
        log.info("Executing SQL: {}", sql);
        return sql;
    }
}
```

**Level 3: Database-level audit (most reliable)**
```sql
-- PostgreSQL: pgaudit extension
CREATE EXTENSION pgaudit;
ALTER SYSTEM SET pgaudit.log = 'read, write, ddl';

-- MySQL: audit plugin
INSTALL PLUGIN audit_log SONAME 'audit_log.so';
```

**Best practice:** Combine Level 1 (what user triggered it) with Level 3 (what actually executed). Log the application user, not just the DB user.
