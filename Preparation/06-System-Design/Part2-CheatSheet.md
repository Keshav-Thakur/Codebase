# System Design — Part 2: Quick Revision Cheat Sheet

> Bullet-point summaries of every concept for rapid revision before interviews. Organized by topic — scan in 30 minutes, recall in seconds.

---

## 1. Scalability

- **Vertical scaling** = bigger machine (CPU, RAM). Simple but has a ceiling.
- **Horizontal scaling** = more machines. Requires stateless design.
- Stateless services: no in-memory sessions → store state in Redis/DB.
- Scale reads → add read replicas.
- Scale writes → shard the database.
- Scale compute → add more app server instances behind load balancer.
- **Amdahl's Law**: Speedup limited by the serial portion of the system.

---

## 2. Latency Numbers Every Engineer Should Know

| Operation | Latency |
|---|---|
| L1 cache reference | 0.5 ns |
| L2 cache reference | 7 ns |
| Main memory reference | 100 ns |
| SSD random read | 150 μs |
| HDD random read | 10 ms |
| Round trip within datacenter | 0.5 ms |
| Redis GET | 0.5-1 ms |
| PostgreSQL simple query | 1-5 ms |
| Send packet CA → Netherlands → CA | 150 ms |

**1 ns = 10⁻⁹ s | 1 μs = 10⁻⁶ s | 1 ms = 10⁻³ s**

---

## 3. CAP & PACELC

- **CAP**: Pick 2 of Consistency, Availability, Partition tolerance. Since P is mandatory → choose C or A.
- **CP** systems: refuse requests if unsure about consistency (PostgreSQL, ZooKeeper).
- **AP** systems: always respond, might serve stale data (Cassandra, DynamoDB).
- **PACELC**: During Partition → A or C. Else → Latency or Consistency.
- Real-world: tune per operation, not per system. Payments = CP, product catalog = AP.

---

## 4. Consistency Models (Quick Reference)

- **Strong**: latest write always visible. Slow, safe. (Single-leader DB)
- **Eventual**: replicas converge. Fast, might serve stale. (Cassandra, S3, DNS)
- **Causal**: related operations in order, concurrent ops unordered.
- **Read-your-writes**: you always see your own writes.
- **Monotonic reads**: once you see a value, you never see an older one.

---

## 5. Database Replication

- **Leader-follower**: writes to leader, reads from replicas. Replication lag = eventual consistency.
- **Leader-leader**: both accept writes. Conflict resolution needed.
- **Synchronous replication**: leader waits for follower ACK. Durable but slow.
- **Asynchronous replication**: leader doesn't wait. Fast but data loss possible.
- **Semi-synchronous**: wait for 1 follower ACK (PostgreSQL synchronous_commit).

---

## 6. Database Sharding

- **Hash-based**: `shard = hash(key) % N`. Even distribution, hard to reshard.
- **Range-based**: `key 1-1M → shard 1`. Easy range queries, possible hot spots.
- **Directory-based**: lookup table maps key → shard. Flexible, lookup is bottleneck.
- **Cross-shard queries are expensive**: denormalize or use scatter-gather.
- **Cross-shard transactions**: Saga pattern (no native 2PC in most systems).
- **IDs**: Use UUIDs, Snowflake IDs, or ULID — not auto-increment per shard.

---

## 7. Caching

- **Cache-aside**: app checks cache → miss → read DB → populate cache. (Spring @Cacheable)
- **Write-through**: write to cache + DB together. Always fresh, write latency.
- **Write-behind**: write to cache, async flush to DB. Fast, data loss risk.
- **Read-through**: cache itself fetches from DB on miss.
- **TTL**: simple but stale during window.
- **Event-driven invalidation**: publish events on write → consumers evict cache.
- **Cache stampede**: popular key expires → 1000 requests hit DB. Fix: lock, early refresh.
- **Cache penetration**: non-existent key always misses. Fix: cache nulls, Bloom filter.
- **Hot key**: one key overwhelms cache node. Fix: local cache, replicate hot keys.
- **Two-tier**: L1 Caffeine (per-instance, μs) + L2 Redis (shared, ms).

---

## 8. Consistent Hashing

- Regular `hash % N` redistributes ALL keys when N changes.
- Consistent hashing: only `K/N` keys move when adding/removing a node.
- **Hash ring**: nodes placed on ring, key maps to nearest clockwise node.
- **Virtual nodes**: each physical node gets 100-200 positions for even distribution.
- Used in: Redis Cluster, Cassandra, DynamoDB, CDNs.

---

## 9. Message Queues & Kafka

- **Queue** (SQS/RabbitMQ): one consumer per message. Task distribution.
- **Pub-Sub** (SNS): all subscribers receive. Fan-out notifications.
- **Kafka**: event streaming. Retained, replayable, ordered per partition.
- **Kafka partitions**: parallelism unit. 1 consumer per partition per group.
- **Consumer group**: each message consumed by one member. Multiple groups = multiple independent consumers.
- **At-least-once**: default. Consumer must be idempotent.
- **Exactly-once**: transactional producer + idempotent consumer.
- **Ordering**: guaranteed within partition only. Use order_id as partition key.
- **Retention**: configurable (7 days default). Replay by resetting offset.

---

## 10. Microservices vs Monolith

- **Monolith**: simple, one codebase, one deploy, one DB. Good for small teams.
- **Modular monolith**: monolith with well-defined module boundaries. Best starting point.
- **Microservices**: independent deploy/scale, DB-per-service. Adds distributed complexity.
- Start monolith → extract services when needed. Don't start with microservices.
- **Service communication**: sync (REST/gRPC) or async (Kafka/SQS).
- **Data consistency**: Saga pattern, not distributed transactions.
- **API Gateway**: single entry point, routing, auth, rate limiting.
- **Service discovery**: DNS-based (K8s Service) or registry (Eureka).

---

## 11. API Design

- **REST**: resource-based URLs, HTTP verbs, stateless. Public APIs.
- **GraphQL**: client specifies fields, single endpoint, no over-fetching. Mobile/frontend-driven.
- **gRPC**: binary (protobuf), HTTP/2, bidirectional streaming. Internal service-to-service.
- **Versioning**: URL (`/v2/users`), header (`Accept: application/vnd.api+v2`), or query param.
- **Pagination**: offset-based (simple, slow at depth) vs cursor-based (consistent, fast).
- **Rate limiting**: per API key, per endpoint, per user.
- **Idempotency**: `Idempotency-Key` header for non-idempotent operations (POST).

---

## 12. Load Balancing

- **Round robin**: rotate servers. Simple.
- **Least connections**: route to least-busy server. Best for varying request costs.
- **IP hash**: consistent server per client. Sticky sessions.
- **Layer 4** (TCP): fast, no content inspection. AWS NLB.
- **Layer 7** (HTTP): path-based routing, SSL termination. AWS ALB, Nginx.
- **Health checks**: LB pings `/health` → removes unhealthy servers.
- **Session affinity**: use only if absolutely needed. Prefer stateless + Redis sessions.

---

## 13. Resilience Patterns

- **Circuit breaker**: CLOSED → fails → OPEN (reject) → timeout → HALF-OPEN (test) → CLOSED.
- **Retry with exponential backoff**: 1s, 2s, 4s, 8s + jitter. Avoid retry storms.
- **Timeout**: always set. Unbounded calls = resource leak.
- **Bulkhead**: isolate resources per dependency. One slow service doesn't drain all threads.
- **Fallback**: cached data, default response, degraded functionality.
- **Dead letter queue**: failed messages go to DLQ for investigation, not lost.
- **Idempotency**: safe to retry if operations are idempotent.

---

## 14. Rate Limiting Algorithms

- **Token bucket**: refill tokens at constant rate, consume per request. Allows bursts.
- **Leaky bucket**: requests queue, process at fixed rate. Smooth output.
- **Fixed window**: count per time window. Simple but edge-of-window spike.
- **Sliding window**: weighted average of current + previous window. Best balance.
- **Implementation**: Redis (distributed), in-memory (per-instance).
- **HTTP responses**: `429 Too Many Requests`, `Retry-After` header.

---

## 15. CDN

- Places content close to users (edge servers worldwide).
- Static assets: JS, CSS, images → always CDN.
- Dynamic content: API responses → CDN with short TTL if cacheable.
- **Pull model**: CDN fetches from origin on first request, caches.
- **Push model**: you upload to CDN proactively.
- **Cache-Control headers**: `max-age`, `s-maxage`, `stale-while-revalidate`, `no-cache`.
- **Cache invalidation**: purge API, versioned URLs (`app.v82.js`).

---

## 16. Storage

- **SQL (PostgreSQL)**: ACID, relations, JOINs. Structured data.
- **NoSQL Document (MongoDB)**: flexible schema, embedded docs. Semi-structured.
- **NoSQL KV (Redis, DynamoDB)**: fast lookups by key. Sessions, cache, simple entities.
- **NoSQL Column (Cassandra)**: high write throughput, wide rows. Time-series, IoT.
- **Search (Elasticsearch)**: inverted index. Full-text search, analytics.
- **Graph (Neo4j)**: relationships are first-class. Social networks, recommendations.
- **Object/Blob (S3)**: files, images, backups. Unlimited, cheap.
- **Time-series (TimescaleDB)**: optimized for temporal queries. Monitoring, IoT.

---

## 17. Back-of-Envelope Estimation

**Key numbers:**
```
1 million   = 10⁶
1 billion   = 10⁹

1 KB  = 10³ bytes
1 MB  = 10⁶ bytes
1 GB  = 10⁹ bytes
1 TB  = 10¹² bytes

1 day  = 86,400 seconds ≈ 100K seconds
1 month = 2.5M seconds
1 year  = 30M seconds

QPS from DAU:
  100M DAU × 10 actions/day = 1B actions/day
  1B / 100K seconds = 10,000 QPS
  Peak = 2-3× average = 20,000-30,000 QPS
```

**Storage estimate example (Twitter-like):**
```
500M tweets/day × 280 chars × 2 bytes/char = 280 GB/day text
+ metadata (user_id, timestamp, etc.) = ~1 KB/tweet → 500 GB/day
+ media (10% have images, 500KB avg) = 25 TB/day
Total: ~25 TB/day, ~9 PB/year
```

**Bandwidth:**
```
25 TB/day = 25 × 10¹² / 86400 = ~300 MB/s outbound
With 10:1 read:write = 3 GB/s read bandwidth
```

---

## 18. Distributed System Patterns

- **Leader election**: one node coordinates (ZooKeeper, etcd, Raft).
- **Quorum**: W + R > N for consistency. N=3, W=2, R=2 → always read latest.
- **Gossip protocol**: nodes randomly share state. Eventually consistent. (Cassandra).
- **Vector clocks**: detect causal ordering and conflicts in distributed systems.
- **Bloom filter**: probabilistic "is X in set?" → false positives possible, no false negatives. Space-efficient.
- **Merkle tree**: hash tree for efficient data sync between replicas.
- **Write-ahead log (WAL)**: write to log first, then commit. Crash recovery.
- **Two-phase commit (2PC)**: prepare → commit. Blocking, avoid in microservices.
- **Saga**: sequence of local transactions with compensating actions. Use for distributed transactions.

---

## 19. Security Essentials

- **Authentication**: JWT (stateless), Session (stateful), OAuth2 (third-party).
- **Authorization**: RBAC (role-based), ABAC (attribute-based).
- **HTTPS everywhere**: TLS 1.3, SSL termination at load balancer.
- **API keys**: for service-to-service, not for user auth.
- **Secrets**: never in code/env vars → AWS Secrets Manager, Vault.
- **SQL injection**: use parameterized queries, never string concatenation.
- **XSS**: sanitize output, CSP headers.
- **CSRF**: SameSite cookies, anti-CSRF tokens.
- **Rate limiting**: prevent brute force, DDoS.
- **Principle of least privilege**: minimal permissions for each service.

---

## 20. Monitoring & Observability

- **Three pillars**: Logs, Metrics, Traces.
- **Logs**: structured JSON, include traceId. ELK / CloudWatch.
- **Metrics**: counters, gauges, histograms. Prometheus + Grafana.
- **Traces**: distributed tracing with OpenTelemetry. Jaeger / Zipkin.
- **Key metrics**: error rate, latency (P50, P95, P99), throughput, saturation.
- **RED method** (request-based): Rate, Errors, Duration.
- **USE method** (resource-based): Utilization, Saturation, Errors.
- **Alerting**: alert on symptoms (error rate), not causes (CPU). PagerDuty/Opsgenie.
- **SLI/SLO/SLA**: SLI = metric (P99 < 200ms), SLO = target (99.9%), SLA = contract with penalty.

---

## 21. Common System Design Components Cheatsheet

| Component | Options | Pick When |
|---|---|---|
| Load Balancer | ALB, NLB, Nginx, HAProxy | Always in front of web tier |
| API Gateway | Kong, AWS API Gateway, Spring Cloud Gateway | Microservices, auth, rate limit |
| Cache | Redis, Memcached, Caffeine | Read-heavy, expensive queries |
| Message Queue | Kafka, SQS, RabbitMQ | Async processing, decoupling |
| Search | Elasticsearch, Algolia | Full-text, autocomplete |
| Object Storage | S3, GCS, Azure Blob | Files, images, backups |
| SQL DB | PostgreSQL, MySQL | Transactions, structured data |
| NoSQL DB | MongoDB, DynamoDB, Cassandra | Flexible schema, high scale |
| CDN | CloudFront, Cloudflare, Akamai | Static assets, global users |
| DNS | Route 53, Cloudflare DNS | Domain routing, geo-routing |
| Monitoring | Prometheus+Grafana, Datadog | Always — non-negotiable |
| Logging | ELK, CloudWatch, Loki | Always — non-negotiable |

---

## 22. Interview Estimation Quick Reference

| Need to support | Approach |
|---|---|
| 100 req/s | Single server, monolith |
| 1,000 req/s | Multiple servers + LB, caching |
| 10,000 req/s | Read replicas, Redis, CDN |
| 100,000 req/s | Sharding, microservices, Kafka |
| 1,000,000 req/s | Custom infra, edge computing, multi-region |

| Data size | Storage approach |
|---|---|
| < 10 GB | Single PostgreSQL |
| 10-100 GB | PostgreSQL + Redis cache |
| 100 GB - 1 TB | Read replicas + sharding |
| 1-100 TB | Distributed DB (Cassandra, DynamoDB) |
| > 100 TB | Data lake (S3 + Spark/BigQuery) |

---

## 23. System Design Interview Structure (5-Step Framework)

```
Step 1 — REQUIREMENTS (3-5 min)
  Functional: What features? Users, writes, reads?
  Non-functional: Scale, latency, consistency, availability?
  Constraints: Budget, team, timeline?

Step 2 — ESTIMATION (3-5 min)
  DAU → QPS → peak QPS → storage → bandwidth

Step 3 — HIGH-LEVEL DESIGN (10-15 min)
  Draw components: clients, LB, API servers, DB, cache, queue
  Define APIs: endpoints, request/response
  Data flow: read path, write path

Step 4 — DEEP DIVE (10-15 min)
  Database schema + indexing
  Caching strategy
  Scaling approach
  Special algorithms (ranking, search, matching)

Step 5 — WRAP UP (3-5 min)
  Bottlenecks and mitigations
  Monitoring/alerting
  Trade-offs made and why
  Future improvements
```

---

*End of System Design — Part 2: Quick Revision Cheat Sheet*
