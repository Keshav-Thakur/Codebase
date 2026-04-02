# System Design — Part 1: Core Concepts

> Master the foundational concepts behind every system design interview: scalability, CAP theorem, consistency models, sharding, caching, messaging, microservices vs monolith, API design patterns, load balancing, circuit breakers, and more — with Java-centric examples throughout.

---

## Table of Contents

- [1. Scalability, Latency & Throughput](#1-scalability-latency--throughput)
- [2. CAP Theorem & PACELC](#2-cap-theorem--pacelc)
- [3. Consistency Models](#3-consistency-models)
- [4. Database Scaling — Replication & Sharding](#4-database-scaling--replication--sharding)
- [5. Caching at Scale](#5-caching-at-scale)
- [6. Consistent Hashing](#6-consistent-hashing)
- [7. Message Queues & Event Streaming](#7-message-queues--event-streaming)
- [8. Microservices vs Monolith](#8-microservices-vs-monolith)
- [9. API Design — REST vs GraphQL vs gRPC](#9-api-design--rest-vs-graphql-vs-grpc)
- [10. Load Balancing](#10-load-balancing)
- [11. Resilience Patterns](#11-resilience-patterns)
- [12. Rate Limiting & Throttling](#12-rate-limiting--throttling)
- [13. CDN & Edge Computing](#13-cdn--edge-computing)
- [14. Blob/Object Storage](#14-blobobject-storage)
- [15. Database Selection Guide](#15-database-selection-guide)
- [16. Idempotency & Exactly-Once Processing](#16-idempotency--exactly-once-processing)

---

## 1. Scalability, Latency & Throughput

**Scalability** — The ability to handle increasing load by adding resources.

| Type | How | Example | Limits |
|---|---|---|---|
| **Vertical (Scale Up)** | Bigger machine (more CPU/RAM) | 8 cores → 64 cores | Hardware ceiling, single point of failure |
| **Horizontal (Scale Out)** | More machines | 1 server → 10 servers | Requires stateless design, distributed complexity |

**Latency** — Time to complete one operation.
```
Network latency:    1-100ms  (within datacenter: 0.5ms, cross-region: 50-150ms)
SSD read:           0.1ms
HDD read:           10ms
Redis GET:          0.5-1ms
PostgreSQL query:   1-50ms
HTTP API call:      5-500ms
```

**Throughput** — Number of operations per unit time.
```
Single-threaded Java:        10,000 req/s  (simple computation)
Spring Boot (Tomcat):         5,000 req/s  (REST API, DB queries)
Spring Boot (Virtual Threads): 50,000 req/s  (I/O-bound workloads)
Redis:                       100,000 ops/s  (single node)
Kafka:                     1,000,000 msg/s  (per broker)
```

**Little's Law:**
```
L = λ × W

L = concurrent requests in system
λ = arrival rate (req/s)
W = average response time (seconds)

Example: 1000 req/s × 0.2s avg = 200 concurrent requests
→ You need at least 200 threads (or virtual threads)
→ Connection pool needs at least 200 connections
```

---

## 2. CAP Theorem & PACELC

**CAP Theorem:** A distributed system can guarantee at most **two** of three:

| Property | Meaning |
|---|---|
| **Consistency** | Every read returns the most recent write |
| **Availability** | Every request receives a response (even if stale) |
| **Partition Tolerance** | System works despite network splits |

```
Since network partitions are inevitable in distributed systems,
you really choose between:

CP (Consistency + Partition Tolerance):
  → Refuse to respond if data might be stale
  → Examples: ZooKeeper, HBase, MongoDB (default), PostgreSQL

AP (Availability + Partition Tolerance):
  → Always respond, might return stale data
  → Examples: Cassandra, DynamoDB, CouchDB, DNS
```

**PACELC** — Extends CAP for normal operation:

```
If Partition:
  Choose A or C (same as CAP)
Else (normal operation):
  Choose Latency or Consistency

Examples:
  DynamoDB:  PA/EL  → Available during partition, Low latency normally
  PostgreSQL: PC/EC → Consistent during partition, Consistent normally
  Cassandra:  PA/EL → Available during partition, Low latency (tunable)
  MongoDB:    PA/EC → Available during partition, Consistent normally
```

**Interview tip:** Don't just say "CAP theorem." Explain that in practice, you tune **per-operation**: a payment system needs strong consistency (CP), but a product catalog can be eventually consistent (AP).

---

## 3. Consistency Models

| Model | Guarantee | Latency | Example |
|---|---|---|---|
| **Strong (Linearizable)** | Read always sees latest write | High | Single-leader DB, ZooKeeper |
| **Sequential** | All nodes see operations in same order | Medium | Replicated log (Raft/Paxos) |
| **Causal** | Causally related ops seen in order | Medium | Social media feeds |
| **Eventual** | All replicas converge eventually | Low | DNS, Cassandra, S3 |
| **Read-your-writes** | You always see your own writes | Low | Session-sticky + write-through |

**In practice for Java backends:**

```java
// Strong consistency (synchronous replication)
// Payment service — MUST see latest balance
@Transactional(isolation = Isolation.SERIALIZABLE)
public void transferMoney(Long from, Long to, BigDecimal amount) {
    Account source = accountRepository.findByIdForUpdate(from);  // SELECT ... FOR UPDATE
    Account dest = accountRepository.findByIdForUpdate(to);
    source.debit(amount);
    dest.credit(amount);
}

// Eventual consistency (async replication)
// Product catalog — stale data acceptable for a few seconds
@Cacheable(value = "products", key = "#id")
public Product getProduct(Long id) {
    return productRepository.findById(id).orElseThrow();
}
// Cache TTL = 30 seconds → data can be up to 30s stale
```

---

## 4. Database Scaling — Replication & Sharding

### Replication

```
Leader-Follower (Master-Slave):

  ┌─────────┐     sync/async     ┌──────────┐
  │  Leader  │ ──────────────────▶│ Follower1│ ← Read queries
  │ (writes) │ ──────────────────▶│ Follower2│ ← Read queries
  └─────────┘                    └──────────┘

Leader-Leader (Multi-Master):

  ┌─────────┐ ◄────────────────▶ ┌──────────┐
  │ Leader 1│   bidirectional     │ Leader 2 │
  │ (R/W)   │   replication       │ (R/W)    │
  └─────────┘                    └──────────┘
  ⚠️ Conflicts possible!
```

**Spring Boot read/write splitting:**
```java
@Configuration
public class DataSourceConfig {
    
    @Bean
    public DataSource routingDataSource() {
        var routing = new AbstractRoutingDataSource() {
            @Override
            protected Object determineCurrentLookupKey() {
                return TransactionSynchronizationManager.isCurrentTransactionReadOnly() 
                    ? "replica" : "primary";
            }
        };
        routing.setTargetDataSources(Map.of(
            "primary", primaryDataSource(),
            "replica", replicaDataSource()
        ));
        return routing;
    }
}

// Usage:
@Transactional(readOnly = true)   // → routes to replica
public List<Product> searchProducts(String query) { ... }

@Transactional                     // → routes to primary
public Product createProduct(Product p) { ... }
```

### Sharding

```
Shard by customer_id:

  customer_id % 4 = shard_number

  Shard 0: customers 0, 4, 8, 12...    → PostgreSQL Instance 1
  Shard 1: customers 1, 5, 9, 13...    → PostgreSQL Instance 2
  Shard 2: customers 2, 6, 10, 14...   → PostgreSQL Instance 3
  Shard 3: customers 3, 7, 11, 15...   → PostgreSQL Instance 4
```

**Sharding strategies:**

| Strategy | Pros | Cons |
|---|---|---|
| **Hash-based** (id % N) | Even distribution | Hard to add new shards (resharding) |
| **Range-based** (id 1-1M, 1M-2M) | Easy range queries | Hot spots if distribution uneven |
| **Directory-based** (lookup table) | Flexible, easy rebalancing | Lookup table is bottleneck/SPOF |
| **Geo-based** (region) | Data locality | Uneven shard sizes |

**Challenges:**
- **Cross-shard queries**: JOINs across shards are expensive → denormalize or use scatter-gather
- **Cross-shard transactions**: No native support → use Saga pattern
- **Resharding**: Adding shards requires data migration → use consistent hashing
- **Auto-increment IDs**: Each shard generates its own → use UUIDs or Snowflake IDs

---

## 5. Caching at Scale

### Cache hierarchy

```
┌─ Client ──────────────────────────────────────────────┐
│  Browser cache (HTTP headers: Cache-Control, ETag)    │
└───────────────────────┬───────────────────────────────┘
                        │
┌─ CDN ─────────────────▼───────────────────────────────┐
│  Static assets, API responses (GraphQL, REST)         │
└───────────────────────┬───────────────────────────────┘
                        │
┌─ Application ─────────▼───────────────────────────────┐
│  L1: In-process (Caffeine) — sub-μs, per-instance     │
│  L2: Distributed (Redis) — <1ms, shared               │
└───────────────────────┬───────────────────────────────┘
                        │
┌─ Database ────────────▼───────────────────────────────┐
│  Buffer pool, query cache, materialized views          │
└───────────────────────────────────────────────────────┘
```

### Cache invalidation strategies

| Strategy | How | Trade-off |
|---|---|---|
| **TTL-based** | Cache expires after N seconds | Simple but stale during TTL window |
| **Event-driven** | Invalidate on write event (Kafka) | Fresh but complex |
| **Write-through** | Update cache on every write | Always fresh, write latency |
| **Write-behind** | Async cache-to-DB flush | Fast writes, data loss risk |
| **Versioned** | Cache key includes data version | No staleness, key explosion |

### Cache problems

| Problem | Description | Solution |
|---|---|---|
| **Cache stampede** | Popular key expires → 1000 requests hit DB | Distributed lock, early refresh |
| **Cache penetration** | Queries for non-existent keys bypass cache | Cache null values, Bloom filter |
| **Cache avalanche** | Many keys expire simultaneously → DB spike | Jittered TTLs, warmup |
| **Hot key** | One key gets disproportionate traffic → Redis bottleneck | Local cache, key sharding |

---

## 6. Consistent Hashing

Regular hashing fails when adding/removing nodes:
```
hash(key) % 3 → 1    (3 nodes)
hash(key) % 4 → 3    (added a node → DIFFERENT node! All data must move)
```

**Consistent hashing** — only K/N keys need to move when adding a node:

```
Hash Ring (0 to 2^32):

        Node A (pos 1000)
       /
  ----●----------●----------●----------●----
  0        Node B (5000)  Node C (9000)   2^32

  Key "user:123" → hash = 3500 → closest clockwise node = B
  Key "user:456" → hash = 8000 → closest clockwise node = C

  Add Node D at position 7000:
  Only keys between 5001-7000 move from C to D
  Keys on A and B are unaffected!
```

**Virtual nodes** improve distribution:
```
Instead of 1 point per node, create 100-200 virtual nodes:
  Node A: positions 1000, 3456, 7891, ...
  Node B: positions 2345, 5678, 9012, ...

Result: Even distribution even with few physical nodes
```

**Used in:** Redis Cluster, Cassandra, Memcached, CDNs, DynamoDB

---

## 7. Message Queues & Event Streaming

### Point-to-Point Queue vs Pub-Sub vs Event Streaming

| Aspect | Queue (SQS, RabbitMQ) | Pub-Sub (SNS, RabbitMQ fanout) | Streaming (Kafka) |
|---|---|---|---|
| Delivery | One consumer per message | All subscribers get every message | Consumer groups + replayable |
| Ordering | Not guaranteed (SQS standard) | Not guaranteed | Guaranteed within partition |
| Retention | Deleted after consumption | No retention | Retained for days/weeks |
| Replay | Not possible | Not possible | Can replay from any offset |
| Use case | Task queues, background jobs | Notifications, fan-out | Event sourcing, data pipelines |

### Kafka fundamentals

```
Producer → Topic (partitioned) → Consumer Group

┌─── Topic: order-events ───────────────────────────────┐
│                                                        │
│  Partition 0: [msg1] [msg4] [msg7] [msg10]            │
│  Partition 1: [msg2] [msg5] [msg8] [msg11]            │
│  Partition 2: [msg3] [msg6] [msg9] [msg12]            │
│                                                        │
│  Consumer Group "order-processor":                     │
│    Consumer A ← reads Partition 0                      │
│    Consumer B ← reads Partition 1                      │
│    Consumer C ← reads Partition 2                      │
│                                                        │
│  Consumer Group "analytics":                           │
│    Consumer X ← reads Partition 0, 1                   │
│    Consumer Y ← reads Partition 2                      │
└────────────────────────────────────────────────────────┘
```

**Kafka guarantees:**
- **Ordering**: Guaranteed within a partition (use partition key = order ID)
- **Durability**: Replicated across brokers (replication factor = 3)
- **At-least-once**: Consumer might process message twice → need idempotency
- **Exactly-once**: Available with transactional producer + consumer

**Spring Boot Kafka:**
```java
// Producer
@Service
public class OrderEventPublisher {
    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;
    
    public void publishOrderCreated(Order order) {
        OrderEvent event = new OrderEvent("ORDER_CREATED", order);
        kafkaTemplate.send("order-events", order.getId().toString(), event);
        // Key = orderId ensures all events for an order go to same partition
    }
}

// Consumer
@KafkaListener(topics = "order-events", groupId = "order-processor")
public void handleOrderEvent(OrderEvent event) {
    switch (event.getType()) {
        case "ORDER_CREATED" -> inventoryService.reserve(event.getOrder());
        case "ORDER_CANCELLED" -> inventoryService.release(event.getOrder());
    }
}
```

### RabbitMQ vs Kafka

| Aspect | RabbitMQ | Kafka |
|---|---|---|
| Model | Message broker (queue) | Event streaming platform |
| Throughput | ~10K msg/s per queue | ~1M msg/s per broker |
| Retention | Deleted after ack | Retained for configured period |
| Routing | Complex (exchanges, bindings) | Simple (topics, partitions) |
| Message size | Any size (but large = slow) | Optimized for small messages |
| Best for | Task queues, RPC, complex routing | Event sourcing, data pipelines, analytics |
| Ordering | Per-queue | Per-partition |

---

## 8. Microservices vs Monolith

```
Monolith:                          Microservices:
┌──────────────────┐              ┌──────┐ ┌──────┐ ┌──────┐
│  User Module     │              │ User │ │Order │ │Pay-  │
│  Order Module    │              │ Svc  │ │ Svc  │ │ment  │
│  Payment Module  │              └──┬───┘ └──┬───┘ └──┬───┘
│  Notification    │                 │        │        │
│  ────────────    │              ┌──▼────────▼────────▼──┐
│  Single DB       │              │    Message Bus /       │
│  Single Deploy   │              │    API Gateway         │
└──────────────────┘              └────────────────────────┘
```

| Aspect | Monolith | Microservices |
|---|---|---|
| Deployment | All or nothing | Independent per service |
| Scaling | Entire application | Per service |
| Data | Single DB, JOINs easy | DB per service, distributed data |
| Consistency | ACID transactions | Eventual consistency (Sagas) |
| Debugging | Stack trace in one process | Distributed tracing needed |
| Team size | < 10 developers | > 10, organized by business domain |
| Complexity | In the code | In the infrastructure |

**Modular Monolith** — the middle ground:
```
┌─────────────────────────────────────┐
│  Modular Monolith                    │
│  ┌──────┐ ┌──────┐ ┌──────────┐    │
│  │ User │ │Order │ │ Payment  │    │
│  │Module│ │Module│ │ Module   │    │
│  └──┬───┘ └──┬───┘ └────┬─────┘    │
│     │        │           │          │
│  Well-defined APIs between modules   │
│  Shared DB but separate schemas      │
│  Single deployment unit              │
└─────────────────────────────────────┘

Can be split into microservices later when needed.
```

**Decision guide:**
```
Starting a new project?                → Modular Monolith
Team < 10 engineers?                   → Monolith or Modular Monolith
Need independent scaling per feature?  → Microservices
Need independent deployment cycles?    → Microservices
Distributed team per business domain?  → Microservices
```

---

## 9. API Design — REST vs GraphQL vs gRPC

| Aspect | REST | GraphQL | gRPC |
|---|---|---|---|
| Protocol | HTTP/1.1 or HTTP/2 | HTTP/1.1 or HTTP/2 | HTTP/2 (required) |
| Data format | JSON | JSON | Protocol Buffers (binary) |
| Schema | OpenAPI/Swagger (optional) | Strongly typed (required) | `.proto` files (required) |
| Over-fetching | Common (fixed response) | Solved (client picks fields) | Solved (defined in proto) |
| Under-fetching | Common (multiple calls) | Solved (single query) | N/A (define what you need) |
| Caching | HTTP caching (easy) | Complex (POST requests) | Custom |
| Streaming | Limited (SSE, WebSocket) | Subscriptions | Bidirectional streaming |
| Best for | Public APIs, CRUD | Frontend-driven APIs, mobile | Internal service-to-service |
| Performance | Good | Good | **Best** (binary, H/2) |

**When to use each:**
```
Public API for third parties?              → REST (universally understood)
Mobile app with varying data needs?        → GraphQL (avoid over/under-fetching)
Internal microservice communication?       → gRPC (fastest, strongly typed)
Real-time data (chat, live updates)?       → gRPC streams or WebSocket
Simple CRUD backend?                       → REST
```

**gRPC in Spring Boot:**
```protobuf
// user.proto
service UserService {
  rpc GetUser (GetUserRequest) returns (UserResponse);
  rpc ListUsers (ListUsersRequest) returns (stream UserResponse);  // Server streaming
}

message GetUserRequest {
  int64 id = 1;
}

message UserResponse {
  int64 id = 1;
  string name = 2;
  string email = 3;
}
```

---

## 10. Load Balancing

```
             ┌──────────────────┐
             │   Load Balancer  │
             └────────┬─────────┘
                      │
          ┌───────────┼───────────┐
          │           │           │
     ┌────▼───┐  ┌───▼────┐  ┌──▼─────┐
     │Server 1│  │Server 2│  │Server 3│
     └────────┘  └────────┘  └────────┘
```

**Algorithms:**

| Algorithm | How | Best For |
|---|---|---|
| **Round Robin** | Rotate through servers sequentially | Equal-capacity servers |
| **Weighted Round Robin** | More requests to higher-weight servers | Mixed-capacity servers |
| **Least Connections** | Route to server with fewest active connections | Long-lived connections |
| **IP Hash** | Hash client IP → consistent server | Sticky sessions |
| **Random** | Pick random server | Simple, good enough often |
| **Least Response Time** | Route to fastest-responding server | Performance-critical |

**Layer 4 vs Layer 7:**

| Aspect | Layer 4 (TCP/UDP) | Layer 7 (HTTP) |
|---|---|---|
| Operates at | Transport layer | Application layer |
| Decisions based on | IP, port, TCP flags | URL, headers, cookies, content |
| Path-based routing | ❌ | ✅ (`/api/users` → user service) |
| SSL termination | ❌ (pass-through) | ✅ |
| Performance | Faster (less processing) | Slower (inspects content) |
| Examples | AWS NLB, HAProxy (TCP mode) | AWS ALB, Nginx, HAProxy (HTTP) |

---

## 11. Resilience Patterns

### Circuit Breaker

```
States:
  CLOSED ──(failures exceed threshold)──▶ OPEN
    ▲                                       │
    │                              (timeout expires)
    │                                       │
    └──(success)── HALF-OPEN ◀──────────────┘
                   (allows limited requests to test)
```

```java
// Spring Boot + Resilience4j
@CircuitBreaker(name = "paymentService", fallbackMethod = "paymentFallback")
public PaymentResult processPayment(PaymentRequest request) {
    return paymentClient.charge(request);
}

public PaymentResult paymentFallback(PaymentRequest request, Exception e) {
    // Queue for retry or return cached/default response
    return PaymentResult.queued("Payment will be retried");
}
```

### Other resilience patterns

| Pattern | Purpose | Implementation |
|---|---|---|
| **Retry** | Transient failures | Resilience4j `@Retry`, exponential backoff |
| **Timeout** | Prevent hanging calls | `@TimeLimiter(name = "payment")` |
| **Bulkhead** | Isolate failures, limit concurrency | Thread pool or semaphore per dependency |
| **Rate Limiter** | Protect downstream services | Resilience4j `@RateLimiter` |
| **Fallback** | Graceful degradation | Default response, cached data |

```java
@Service
public class ProductService {
    
    @Retry(name = "inventory", fallbackMethod = "defaultStock")
    @CircuitBreaker(name = "inventory", fallbackMethod = "defaultStock")
    @Bulkhead(name = "inventory", type = Bulkhead.Type.THREADPOOL)
    @TimeLimiter(name = "inventory")
    public CompletableFuture<Integer> getStock(Long productId) {
        return CompletableFuture.supplyAsync(() -> 
            inventoryClient.getStock(productId));
    }
    
    public CompletableFuture<Integer> defaultStock(Long productId, Exception e) {
        return CompletableFuture.completedFuture(-1);  // Unknown stock
    }
}
```

---

## 12. Rate Limiting & Throttling

**Algorithms:**

| Algorithm | How | Pros | Cons |
|---|---|---|---|
| **Token Bucket** | Tokens refill at constant rate. Each request consumes a token. | Allows bursts | Slightly complex |
| **Leaky Bucket** | Requests queue; processed at fixed rate. | Smooth output | No bursts allowed |
| **Fixed Window** | Count requests per time window (e.g., per minute) | Simple | Boundary spike (2x at window edge) |
| **Sliding Window Log** | Track timestamp of each request | Accurate | Memory-heavy |
| **Sliding Window Counter** | Weighted count across current + previous window | Good balance | Approximate |

**Token Bucket with Redis (distributed):**
```java
public boolean isAllowed(String clientId, int maxTokens, int refillRate) {
    String key = "ratelimit:" + clientId;
    long now = System.currentTimeMillis();
    
    // Lua script for atomic token bucket
    String script = """
        local key = KEYS[1]
        local max_tokens = tonumber(ARGV[1])
        local refill_rate = tonumber(ARGV[2])
        local now = tonumber(ARGV[3])
        
        local data = redis.call('HMGET', key, 'tokens', 'last_refill')
        local tokens = tonumber(data[1]) or max_tokens
        local last_refill = tonumber(data[2]) or now
        
        -- Refill tokens
        local elapsed = (now - last_refill) / 1000
        tokens = math.min(max_tokens, tokens + elapsed * refill_rate)
        
        local allowed = 0
        if tokens >= 1 then
            tokens = tokens - 1
            allowed = 1
        end
        
        redis.call('HMSET', key, 'tokens', tokens, 'last_refill', now)
        redis.call('EXPIRE', key, 60)
        return allowed
        """;
    
    Long result = redis.execute(new DefaultRedisScript<>(script, Long.class),
            List.of(key), String.valueOf(maxTokens), String.valueOf(refillRate), String.valueOf(now));
    return result != null && result == 1;
}
```

**Where to rate limit:**

| Layer | Tool | Scope |
|---|---|---|
| API Gateway | Kong, AWS API Gateway | Per API key, per endpoint |
| Load Balancer | Nginx, HAProxy | Per IP address |
| Application | Resilience4j, Bucket4j | Per user, per operation |
| Database | Connection pool limit | Per service |

---

## 13. CDN & Edge Computing

```
Without CDN:
  User (Tokyo) ──── 200ms ──── Origin Server (US-East) ── 15ms ── DB

With CDN:
  User (Tokyo) ──── 5ms ──── CDN Edge (Tokyo) ──── cache hit!
                                     │
                              (cache miss)
                                     │
                              Origin Server (US-East)
```

| What to CDN | Example |
|---|---|
| Static assets | JS, CSS, images, fonts |
| API responses (carefully) | Product listings, public data |
| Pre-rendered pages | SEO pages, landing pages |
| Media | Video, audio, PDFs |

**Cache-Control headers from Spring Boot:**
```java
@GetMapping("/products/{id}")
public ResponseEntity<Product> getProduct(@PathVariable Long id) {
    Product product = productService.findById(id);
    return ResponseEntity.ok()
            .cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES)
                    .staleWhileRevalidate(30, TimeUnit.SECONDS))
            .eTag(String.valueOf(product.getVersion()))
            .body(product);
}
```

---

## 14. Blob/Object Storage

**When to use S3/Object Storage vs Database:**

| Store in S3 | Store in Database |
|---|---|
| Images, videos, PDFs | Metadata (filename, size, URL) |
| Backups, logs, archives | User records, transactions |
| Static website assets | Structured queryable data |
| ML model artifacts | Configuration |

**Pattern: Store metadata in DB, files in S3:**
```java
@Service
public class FileService {
    
    public FileMetadata upload(MultipartFile file) {
        String key = UUID.randomUUID() + "/" + file.getOriginalFilename();
        
        s3Client.putObject(PutObjectRequest.builder()
                .bucket("my-app-files")
                .key(key)
                .contentType(file.getContentType())
                .build(),
                RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        
        // Store metadata in PostgreSQL
        FileMetadata metadata = new FileMetadata();
        metadata.setS3Key(key);
        metadata.setOriginalName(file.getOriginalFilename());
        metadata.setSize(file.getSize());
        return fileRepository.save(metadata);
    }
    
    // Generate pre-signed URL (secure, time-limited access)
    public String getDownloadUrl(String s3Key) {
        var presignedRequest = s3Presigner.presignGetObject(r -> r
                .signatureDuration(Duration.ofMinutes(15))
                .getObjectRequest(g -> g.bucket("my-app-files").key(s3Key)));
        return presignedRequest.url().toString();
    }
}
```

---

## 15. Database Selection Guide

| Requirement | Database | Why |
|---|---|---|
| ACID transactions, relations | **PostgreSQL** | Gold standard for relational data |
| High write throughput, time-series | **Cassandra, ScyllaDB** | Linear horizontal scaling |
| Flexible schema, documents | **MongoDB** | Schema-less, rapid development |
| Key-value cache | **Redis** | In-memory, sub-millisecond |
| Full-text search | **Elasticsearch** | Inverted index, relevance scoring |
| Graph relationships | **Neo4j** | Friend-of-friend, recommendations |
| Wide-column analytics | **ClickHouse, BigQuery** | OLAP, columnar storage |
| Global distribution | **CockroachDB, Spanner** | Multi-region strong consistency |
| Simple key-value at scale | **DynamoDB** | Serverless, predictable performance |
| Time-series data | **TimescaleDB, InfluxDB** | Optimized for time-based queries |

**Polyglot persistence in a real system:**
```
┌─── E-Commerce System ──────────────────────────────────┐
│                                                         │
│  PostgreSQL  → Orders, Users, Payments (transactional)  │
│  Redis       → Sessions, Caching, Rate Limiting         │
│  Elasticsearch → Product Search, Autocomplete           │
│  Kafka       → Event Streaming, Audit Log               │
│  S3          → Product Images, Invoices (PDFs)          │
│  DynamoDB    → Shopping Cart (high write, simple KV)    │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

---

## 16. Idempotency & Exactly-Once Processing

**Idempotency** — Performing the same operation multiple times produces the same result.

**Why it matters:** In distributed systems, retries are inevitable. Without idempotency, a payment might be charged twice.

```
Client → POST /payments → 200 OK  (payment processed)
Client → [never receives 200 — network timeout]
Client → POST /payments → ??? 

Without idempotency: Second charge!
With idempotency:    Detects duplicate, returns original result
```

**Implementation — Idempotency Key:**
```java
@PostMapping("/payments")
public ResponseEntity<PaymentResult> processPayment(
        @RequestHeader("Idempotency-Key") String idempotencyKey,
        @RequestBody PaymentRequest request) {
    
    // Check if this request was already processed
    Optional<PaymentResult> existing = paymentRepository
            .findByIdempotencyKey(idempotencyKey);
    if (existing.isPresent()) {
        return ResponseEntity.ok(existing.get());  // Return cached result
    }
    
    // Process payment
    PaymentResult result = paymentGateway.charge(request);
    result.setIdempotencyKey(idempotencyKey);
    paymentRepository.save(result);
    
    return ResponseEntity.status(201).body(result);
}
```

**Database-level idempotency:**
```sql
-- Unique constraint prevents duplicate processing
CREATE TABLE payments (
    id BIGSERIAL PRIMARY KEY,
    idempotency_key VARCHAR(255) UNIQUE NOT NULL,
    order_id BIGINT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT NOW()
);

-- INSERT with conflict handling
INSERT INTO payments (idempotency_key, order_id, amount, status)
VALUES ('key-123', 42, 99.99, 'COMPLETED')
ON CONFLICT (idempotency_key) DO NOTHING
RETURNING *;
```

**Kafka exactly-once:**
```java
// Producer: transactional writes
@Bean
public ProducerFactory<String, OrderEvent> producerFactory() {
    Map<String, Object> config = Map.of(
        ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true,
        ProducerConfig.TRANSACTIONAL_ID_CONFIG, "order-tx-"
    );
    return new DefaultKafkaProducerFactory<>(config);
}

// Consumer: read-process-write atomically
@KafkaListener(topics = "orders")
@Transactional
public void process(OrderEvent event) {
    // Idempotent: check if already processed
    if (processedEventRepository.existsById(event.getEventId())) {
        return;  // Skip duplicate
    }
    
    orderService.processOrder(event);
    processedEventRepository.save(new ProcessedEvent(event.getEventId()));
}
```

---

> **Interview Framework for System Design Questions:**
> 1. **Clarify requirements** — Functional + non-functional (scale, latency, consistency)
> 2. **Back-of-envelope estimation** — Users, QPS, storage, bandwidth
> 3. **High-level design** — Components, data flow, API design
> 4. **Deep dive** — Database schema, caching strategy, scaling approach
> 5. **Trade-offs** — CAP choices, consistency vs latency, cost vs performance
> 6. **Bottlenecks & monitoring** — What breaks first? How do you know?

---

*End of System Design — Part 1: Core Concepts*
