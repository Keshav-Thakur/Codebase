# System Design — Part 3: Design Questions

> 40+ system design problems with architecture discussions, component choices, trade-offs, ASCII diagrams, and Java-oriented implementation notes. Organized from frequently asked to advanced.

---

## Table of Contents

- [Tier 1 — Most Frequently Asked](#tier-1--most-frequently-asked)
- [Tier 2 — Commonly Asked](#tier-2--commonly-asked)
- [Tier 3 — Advanced / Specialized](#tier-3--advanced--specialized)

---

## Tier 1 — Most Frequently Asked

---

### 1. Design a URL Shortener (like bit.ly)

**Requirements:**
- Shorten long URLs → short code (e.g., `bit.ly/abc123`)
- Redirect short URL → original URL
- Analytics (click count, optional)
- Scale: 100M URLs created/month, 10:1 read:write ratio

**Estimation:**
```
Write: 100M/month = ~40 URLs/sec
Read:  1B/month = ~400 redirects/sec
Storage: 100M × 1KB = 100 GB/year
Short code: 7 chars base62 = 62^7 = 3.5 trillion possibilities
```

**High-Level Design:**
```
Client → LB → API Server → Cache (Redis) → Database (PostgreSQL)
                 │
              Generate short code
              Store mapping
              Redirect on GET
```

**API:**
```
POST /api/shorten   { "url": "https://long-url.com/..." }  → { "short_url": "abc123" }
GET  /{shortCode}   → 301 Redirect to original URL
```

**Short Code Generation:**
- **Option A:** Base62 encode auto-increment ID. Simple, sequential.
- **Option B:** MD5/SHA256 hash → take first 7 chars. Collision possible.
- **Option C:** Pre-generate unique codes (counter service / Snowflake ID).

**Database Schema:**
```sql
CREATE TABLE urls (
    id BIGSERIAL PRIMARY KEY,
    short_code VARCHAR(7) UNIQUE NOT NULL,
    original_url TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT NOW(),
    click_count BIGINT DEFAULT 0
);
CREATE INDEX idx_short_code ON urls (short_code);
```

**Key Decisions:**
| Decision | Choice | Why |
|---|---|---|
| Redirect code | 301 (permanent) vs 302 (temporary) | 301 = browser caches, less server load. 302 = track every click |
| Cache | Redis for hot URLs | Most redirects hit same popular URLs |
| ID generation | Snowflake/ULID | Distributed, no single-point counter |

**Scaling:**
- Cache top 20% URLs (80% of traffic) in Redis
- Read replicas for database reads
- Shard by short_code hash if data exceeds single DB

---

### 2. Design a Rate Limiter

**Requirements:**
- Limit requests per user/IP per time window
- Distributed (works across multiple API servers)
- Low latency (< 1ms overhead)
- Return `429 Too Many Requests` when limit exceeded

**High-Level Design:**
```
Client → API Gateway → Rate Limiter (Redis) → Backend Service
                            │
                     Check: allowed?
                     Yes → forward request
                     No  → 429 response
```

**Algorithm: Sliding Window Counter (Redis)**
```java
public boolean isAllowed(String clientId, int limit, int windowSeconds) {
    String key = "rate:" + clientId;
    long now = Instant.now().getEpochSecond();
    long windowStart = now - windowSeconds;
    
    // Lua script: atomic check-and-increment
    String script = """
        redis.call('ZREMRANGEBYSCORE', KEYS[1], 0, ARGV[1])
        local count = redis.call('ZCARD', KEYS[1])
        if count < tonumber(ARGV[2]) then
            redis.call('ZADD', KEYS[1], ARGV[3], ARGV[3] .. ':' .. math.random())
            redis.call('EXPIRE', KEYS[1], ARGV[4])
            return 1
        end
        return 0
    """;
    return redis.execute(script, key, windowStart, limit, now, windowSeconds) == 1;
}
```

**Response headers:**
```
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 23
X-RateLimit-Reset: 1680000060
Retry-After: 30
```

**Rules engine** — different limits per endpoint:
```
POST /api/login       → 5 req/min per IP (brute force protection)
GET  /api/products    → 100 req/min per user
POST /api/payments    → 10 req/min per user
```

---

### 3. Design a Notification System

**Requirements:**
- Push notifications (mobile), Email, SMS, In-app
- Support 10M+ users
- Template-based, priority-based delivery
- Retry on failure, rate limiting per user

**High-Level Design:**
```
┌────────────┐    ┌──────────────┐    ┌──────────────────────────┐
│  Services  │───▶│ Notification │───▶│  Message Queue (Kafka)   │
│ (triggers) │    │   Service    │    │  topic per channel       │
└────────────┘    └──────────────┘    └──────┬───────────────────┘
                                             │
                    ┌────────────────────────┬┴────────────────────┐
                    ▼                        ▼                      ▼
             ┌──────────┐           ┌─────────────┐         ┌──────────┐
             │  Email   │           │    Push      │         │   SMS    │
             │  Worker  │           │   Worker     │         │  Worker  │
             │(SendGrid)│           │(FCM/APNs)   │         │(Twilio)  │
             └──────────┘           └─────────────┘         └──────────┘
```

**Key Components:**
- **Notification Service**: validates, renders template, enqueues to correct topic
- **Channel Workers**: consume from topic, send via provider (SendGrid, FCM, Twilio)
- **Template Engine**: `"Hello {name}, your order {orderId} is shipped"`
- **User Preferences**: stored in DB. User can opt-out per channel.
- **DLQ**: failed notifications retried 3 times → dead letter queue → alert ops

**Rate limiting per user:**
```
Max 5 push notifications/hour per user
Max 3 emails/day per user (prevent spam)
```

**Database:**
```sql
CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL,
    channel VARCHAR(20),          -- EMAIL, PUSH, SMS, IN_APP
    status VARCHAR(20),           -- PENDING, SENT, FAILED, DELIVERED
    template_id VARCHAR(50),
    payload JSONB,
    priority INT DEFAULT 5,       -- 1=critical, 10=low
    created_at TIMESTAMP,
    sent_at TIMESTAMP,
    retry_count INT DEFAULT 0
);
```

---

### 4. Design a Chat System (like WhatsApp/Slack)

**Requirements:**
- 1:1 and group chat
- Real-time message delivery
- Message persistence and history
- Online/offline status
- Read receipts

**High-Level Design:**
```
┌──────────┐   WebSocket   ┌─────────────┐    ┌─────────┐
│  Client  │ ◄───────────▶ │  Chat Server│───▶│  Kafka  │
│  (App)   │               │  (Gateway)  │    │ (events)│
└──────────┘               └──────┬──────┘    └────┬────┘
                                  │                 │
                           ┌──────▼──────┐   ┌─────▼──────┐
                           │   Redis     │   │  Cassandra  │
                           │ (sessions,  │   │ (messages)  │
                           │  presence)  │   │             │
                           └─────────────┘   └────────────┘
```

**Message flow (1:1):**
```
1. User A sends message via WebSocket
2. Chat Server looks up User B's WebSocket connection (Redis)
3. If B online → deliver via WebSocket
4. If B offline → store in "undelivered" queue, send push notification
5. Message persisted to Cassandra regardless
6. When B comes online → deliver queued messages
```

**Data model (Cassandra — optimized for "get messages by chat"):**
```
Table: messages
  Partition key: chat_id
  Clustering key: message_id (TimeUUID — sorted by time)
  Columns: sender_id, content, type, created_at, status
```

**Group chat fan-out:**
```
Small groups (< 100 members): Write-time fan-out
  → Send message to each member's WebSocket

Large groups (> 100 or channels): Read-time fan-out
  → Store once, members read from group timeline
```

**Key decisions:**
| Component | Choice | Why |
|---|---|---|
| Protocol | WebSocket | Full-duplex, real-time |
| Message DB | Cassandra | High write throughput, ordered by time |
| Presence | Redis | Fast in-memory, pub/sub for status changes |
| Push | FCM/APNs | Offline message delivery |
| ID generation | Snowflake/ULID | Sorted by time, globally unique |

---

### 5. Design a News Feed / Timeline (like Twitter/Instagram)

**Requirements:**
- User posts content
- Followers see posts in reverse chronological order (with some ranking)
- Scale: 500M users, 10K celebrities with millions of followers

**Two approaches:**

**Fan-out on Write (Push model):**
```
User A posts → Write to A's own timeline
            → Push to all follower timelines (Redis lists)

Pros: Read is fast (just read your timeline)
Cons: Celebrity with 10M followers = 10M writes per post (slow!)
```

**Fan-out on Read (Pull model):**
```
User B opens feed → Fetch latest posts from all users B follows
                  → Merge and rank

Pros: Write is fast (just store the post)
Cons: Read requires fetching from hundreds of followees (slow!)
```

**Hybrid approach (Twitter's model):**
```
Regular user posts → Fan-out on Write (push to followers' caches)
Celebrity posts    → Fan-out on Read (fetch when follower opens feed)

User opens feed:
  1. Read pre-computed timeline from Redis (regular user posts)
  2. Fetch latest from followed celebrities
  3. Merge, rank, return top N
```

```
┌──────────┐     ┌────────────┐     ┌──────────────┐     ┌────────────┐
│  Post    │────▶│  Post      │────▶│  Fan-out     │────▶│  Timeline  │
│  Service │     │  Storage   │     │  Service     │     │  Cache     │
│          │     │  (DB)      │     │  (push to    │     │  (Redis)   │
│          │     │            │     │   followers) │     │            │
└──────────┘     └────────────┘     └──────────────┘     └────────────┘
                                                               │
                                                         ┌─────▼──────┐
                                                         │  Client    │
                                                         │  reads     │
                                                         │  timeline  │
                                                         └────────────┘
```

**Database:**
```sql
-- Posts
CREATE TABLE posts (
    id BIGINT PRIMARY KEY,        -- Snowflake ID
    user_id BIGINT NOT NULL,
    content TEXT,
    media_urls TEXT[],
    created_at TIMESTAMP
);

-- Social graph
CREATE TABLE follows (
    follower_id BIGINT,
    followee_id BIGINT,
    PRIMARY KEY (follower_id, followee_id)
);
CREATE INDEX idx_followee ON follows (followee_id);  -- "who follows me"
```

---

### 6. Design an E-Commerce System (like Amazon)

**Requirements:**
- Product catalog with search
- Shopping cart
- Order processing with payment
- Inventory management
- Scale: 100K concurrent users

**Architecture:**
```
┌──────────┐     ┌──────────────┐     ┌──────────────────────────────┐
│  Client  │────▶│  API Gateway │────▶│  Microservices              │
│  (Web/   │     │  (Kong/APIGW)│     │                              │
│   Mobile)│     └──────────────┘     │  ┌─────────┐ ┌────────────┐  │
└──────────┘                          │  │ Product │ │   Search   │  │
                                      │  │ Service │ │  Service   │  │
                                      │  └────┬────┘ └─────┬──────┘  │
                                      │       │            │         │
                                      │  ┌────▼────┐ ┌─────▼──────┐  │
                                      │  │PostgreSQL│ │Elasticsearch│  │
                                      │  └─────────┘ └────────────┘  │
                                      │                              │
                                      │  ┌─────────┐ ┌────────────┐  │
                                      │  │  Cart   │ │  Order     │  │
                                      │  │ Service │ │  Service   │  │
                                      │  └────┬────┘ └─────┬──────┘  │
                                      │       │            │         │
                                      │  ┌────▼────┐ ┌─────▼──────┐  │
                                      │  │  Redis  │ │ PostgreSQL │  │
                                      │  └─────────┘ └────────────┘  │
                                      │                              │
                                      │  ┌──────────┐ ┌───────────┐  │
                                      │  │ Payment  │ │ Inventory │  │
                                      │  │ Service  │ │  Service  │  │
                                      │  └──────────┘ └───────────┘  │
                                      │                              │
                                      │  ┌──────── Kafka ─────────┐  │
                                      │  │ Order events, inventory │  │
                                      │  │ updates, notifications  │  │
                                      │  └────────────────────────┘  │
                                      └──────────────────────────────┘
```

**Key decisions:**
| Component | Choice | Why |
|---|---|---|
| Cart | Redis (hash per user) | Fast reads/writes, TTL for abandoned carts |
| Product search | Elasticsearch | Full-text, facets, autocomplete |
| Product catalog | PostgreSQL | ACID, relational data |
| Order processing | Saga pattern | Distributed transaction across payment + inventory |
| Inventory | Pessimistic lock | Prevent overselling |
| Event bus | Kafka | Decouple services, audit trail |

**Inventory - prevent overselling:**
```sql
-- Pessimistic lock: SELECT FOR UPDATE
BEGIN;
SELECT stock FROM products WHERE id = 42 FOR UPDATE;
-- Check stock >= quantity
UPDATE products SET stock = stock - 1 WHERE id = 42;
COMMIT;
```

---

### 7. Design a Distributed Cache (like Redis)

**Requirements:**
- Key-value store with TTL
- Distributed across nodes
- High throughput (100K+ ops/sec)
- Data partitioning and replication

**Architecture:**
```
┌─────────────────────────────────────────────────────────┐
│                   Consistent Hash Ring                   │
│                                                         │
│   Client → hash(key) → route to correct node            │
│                                                         │
│   ┌─────────┐    ┌─────────┐    ┌─────────┐           │
│   │ Node A  │    │ Node B  │    │ Node C  │           │
│   │ Primary │    │ Primary │    │ Primary │           │
│   │ Replica │←──▶│ Replica │←──▶│ Replica │           │
│   │ of C    │    │ of A    │    │ of B    │           │
│   └─────────┘    └─────────┘    └─────────┘           │
└─────────────────────────────────────────────────────────┘
```

**Key components:**
- **Consistent hashing**: distribute keys across nodes, minimize redistribution
- **Replication**: each key stored on N nodes (e.g., primary + 2 replicas)
- **Eviction policy**: LRU, LFU, or TTL-based
- **Hash slots**: Redis Cluster uses 16,384 slots, mapped to nodes
- **Client routing**: smart client hashes key → knows which node to contact

**Eviction strategies:**
| Policy | Description |
|---|---|
| LRU | Remove least recently used |
| LFU | Remove least frequently used |
| TTL | Remove keys closest to expiration |
| Random | Remove random keys |

---

### 8. Design a Web Crawler

**Requirements:**
- Crawl billions of web pages
- Politeness (respect robots.txt, rate limit per domain)
- Deduplication (don't crawl same page twice)
- Store content for search indexing

**Architecture:**
```
┌────────────┐    ┌──────────────┐    ┌──────────────┐
│   Seed     │───▶│  URL Queue   │───▶│   Crawler    │
│   URLs     │    │  (Kafka /    │    │   Workers    │
│            │    │   priority)  │    │   (Java)     │
└────────────┘    └──────────────┘    └──────┬───────┘
                                             │
                        ┌────────────────────┼───────────────┐
                        ▼                    ▼               ▼
                 ┌────────────┐    ┌──────────────┐   ┌──────────┐
                 │ robots.txt │    │  Content     │   │   URL    │
                 │   Cache    │    │  Storage     │   │  Dedup   │
                 │  (Redis)   │    │  (S3)        │   │ (Bloom   │
                 └────────────┘    └──────────────┘   │  filter) │
                                                      └──────────┘
                                                           │
                                                    Extract new URLs
                                                    → back to queue
```

**Key challenges:**
| Challenge | Solution |
|---|---|
| Deduplication | Bloom filter (probabilistic, space-efficient) |
| Politeness | Per-domain rate limiter + respect robots.txt |
| Priority | Priority queue — important domains first |
| Trap avoidance | Max depth, max pages per domain, detect loops |
| DNS resolution | DNS cache to avoid repeated lookups |

---

### 9. Design a Search Autocomplete / Typeahead

**Requirements:**
- Suggest top 5 completions as user types
- Low latency (< 100ms)
- Frequency-based ranking
- Scale: billions of search queries/day

**Architecture:**
```
User types "how" → Client sends request every keystroke (debounced)
                 → API returns ["how to cook", "how are you", "how old is earth"]

┌──────────┐    ┌──────────────┐    ┌──────────────────┐
│  Client  │───▶│  API Server  │───▶│  Trie Service    │
│          │    │              │    │  (in-memory or   │
│          │    │              │    │   Redis)         │
└──────────┘    └──────────────┘    └──────────────────┘
                                           │
                                    ┌──────▼────────┐
                                    │ Analytics     │
                                    │ (query freq   │
                                    │  aggregation) │
                                    └───────────────┘
```

**Data structure — Trie (prefix tree):**
```
          root
         / | \
        h  w  ...
        |
        o
        |
        w (suggestions: ["how to cook", "how are you", ...])
       / \
      ' '  ...
      |
      t
      |
      o (suggestions: ["how to cook", "how to code", ...])
```

**Each trie node stores top-K suggestions** so retrieval is O(prefix length), not O(all words).

**Build/update process:**
```
1. Collect search queries → Kafka → Analytics pipeline
2. Aggregate query frequencies (hourly/daily)
3. Rebuild trie with updated frequencies
4. Swap old trie → new trie (zero downtime)
```

**Optimization:**
- Cache at API layer (Redis): prefix → top 5 suggestions
- Only update trie periodically (not real-time) — search trends don't change by the second
- Client-side caching: cache responses for typed prefixes

---

### 10. Design a Key-Value Store (like DynamoDB)

**Requirements:**
- Simple API: `put(key, value)`, `get(key)`, `delete(key)`
- High availability, partition-tolerant
- Tunable consistency (strong or eventual)
- Scale to petabytes

**Architecture:**
```
┌─ Dynamo-style Architecture ──────────────────────────┐
│                                                       │
│  Client → Coordinator Node → hash(key) → Target Node │
│                                                       │
│  Consistent hashing ring with virtual nodes           │
│  Each key replicated to N nodes (N=3)                 │
│                                                       │
│  Write:  send to N nodes, wait for W ACKs             │
│  Read:   send to N nodes, wait for R responses        │
│  Quorum: W + R > N → strong consistency               │
│                                                       │
│  Conflict resolution: Vector clocks + Last-write-wins │
│  Failure detection: Gossip protocol                   │
│  Anti-entropy: Merkle trees for sync                  │
└───────────────────────────────────────────────────────┘
```

**Tunable consistency:**
```
N=3, W=2, R=2 → Strong consistency (W+R > N)
N=3, W=1, R=1 → Eventual consistency (faster but stale possible)
N=3, W=3, R=1 → Strong write, fast read
```

---

## Tier 2 — Commonly Asked

---

### 11. Design a Parking Lot System

**Key components:** ParkingLot, ParkingFloor, ParkingSpot (types: SMALL, MEDIUM, LARGE), Vehicle, Ticket, PaymentService.

**Strategy:** Find available spot by type → assign spot → generate ticket → on exit: calculate fee, process payment, free spot.

**Concurrency:** Use pessimistic locking (`SELECT ... FOR UPDATE`) on parking spots to prevent double-booking.

**Scale:** Single building = single DB. Multi-location = service per location or sharded by location_id.

---

### 12. Design a Hotel Booking System (like Booking.com)

**Architecture:**
```
Search Service (Elasticsearch) → check availability
Booking Service → create reservation (with idempotency key)
Payment Service → charge customer
Notification Service → confirmation email

Concurrency: Optimistic locking on room availability
  → If two users book last room simultaneously, one gets "sold out"
  
Overbooking strategy: Allow 5-10% overbooking (industry standard)
  → Handle with upgrades or partner hotels
```

**Availability check: Interval tree or date-range queries:**
```sql
SELECT room_id FROM rooms r
WHERE r.hotel_id = 42
  AND r.type = 'DELUXE'
  AND r.id NOT IN (
    SELECT room_id FROM reservations
    WHERE check_in < '2026-04-10' AND check_out > '2026-04-05'
  );
```

---

### 13. Design an Online Code Judge (like LeetCode)

```
User submits code → API → Message Queue → Execution Worker
                                              │
                                      Docker Container (sandboxed)
                                         run code + test cases
                                         time/memory limits enforced
                                              │
                                      Results → DB → notify user
```

**Security:** Run user code in isolated Docker containers with:
- CPU/memory limits
- No network access
- Read-only filesystem
- Time limit (kill after N seconds)
- Seccomp profile (restrict system calls)

---

### 14. Design a File Storage System (like Google Drive / Dropbox)

**Key challenges:** Large file upload, sync across devices, versioning, sharing.

```
┌──────────┐    ┌──────────────┐    ┌─────────────┐
│  Client  │───▶│  Metadata    │    │  Block      │
│  (Sync   │    │  Service     │    │  Storage    │
│   Agent) │    │  (PostgreSQL)│    │  (S3)       │
└──────────┘    └──────────────┘    └─────────────┘
```

**Chunked upload:**
```
Large file (1 GB) → split into 4 MB chunks
Upload each chunk independently (resumable)
Server reassembles or stores as chunks

Benefits:
- Resumable uploads (retry single chunk, not whole file)
- Deduplication (same chunk across files stored once)
- Parallel upload
```

**Sync protocol:**
```
1. Client detects local file change
2. Compute file hash → compare with server hash
3. Upload only changed chunks (delta sync)
4. Server notifies other devices via WebSocket/long-poll
5. Other devices download changed chunks
```

---

### 15. Design a Ride-Sharing System (like Uber)

```
┌──────────┐          ┌──────────────┐          ┌──────────┐
│  Rider   │─────────▶│  API Gateway │◀─────────│  Driver  │
│  App     │          └──────┬───────┘          │  App     │
└──────────┘                 │                  └──────────┘
                    ┌────────┼─────────┐
                    ▼        ▼         ▼
             ┌──────────┐ ┌────────┐ ┌──────────┐
             │  Ride    │ │Location│ │ Matching │
             │ Service  │ │Service │ │ Service  │
             └──────────┘ └───┬────┘ └──────────┘
                              │
                         ┌────▼─────┐
                         │  Redis   │
                         │ GeoIndex │ (driver locations)
                         └──────────┘
```

**Driver location tracking:**
```java
// Redis GEO commands — store driver locations
redis.opsForGeo().add("driver-locations", 
    new Point(longitude, latitude), driverId);

// Find nearby drivers within 5 km
redis.opsForGeo().radius("driver-locations", 
    new Circle(new Point(riderLong, riderLat), new Distance(5, Metrics.KILOMETERS)));
```

**Matching algorithm:**
1. Find drivers within radius (Redis GEO)
2. Filter by availability, vehicle type
3. Rank by distance + ETA + rating
4. Send request to best match → 15s timeout → next driver

**ETA calculation:** Precomputed road graph + Dijkstra/A* or use Google Maps Directions API.

---

### 16. Design a Payment System

```
┌──────────┐    ┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│ Client   │───▶│  Payment     │───▶│  Payment     │───▶│  Payment     │
│          │    │  Service     │    │  Gateway     │    │  Provider    │
│          │    │  (our code)  │    │  (Stripe/    │    │  (Visa/MC)   │
│          │    │              │    │   Square)    │    │              │
└──────────┘    └──────┬───────┘    └──────────────┘    └──────────────┘
                       │
                ┌──────▼───────┐
                │  PostgreSQL  │ (ledger, transactions)
                └──────────────┘
```

**Critical requirements:**
- **Idempotency**: Idempotency key per payment → prevent double-charge
- **Exactly-once**: Use DB unique constraint on idempotency key
- **Double-entry ledger**: Every transaction has debit + credit entries
- **Reconciliation**: Periodic check of our records vs payment gateway records
- **PCI compliance**: Never store card numbers — use tokenization (Stripe tokens)

**Ledger pattern:**
```sql
CREATE TABLE ledger_entries (
    id BIGSERIAL PRIMARY KEY,
    transaction_id UUID NOT NULL,
    account_id BIGINT NOT NULL,
    entry_type VARCHAR(10) CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    amount DECIMAL(15,2) NOT NULL,
    created_at TIMESTAMP DEFAULT NOW()
);

-- Every payment creates TWO entries:
-- DEBIT  from buyer  (decrease buyer balance)
-- CREDIT to seller   (increase seller balance)
-- Sum of all entries for a transaction = 0 (balanced)
```

---

### 17. Design a Social Media Feed Ranking System

**Beyond chronological — rank by engagement signals:**

```
Score = w1 × recency + w2 × engagement + w3 × affinity + w4 × content_type

recency:      exponential decay (recent = higher)
engagement:   likes + comments + shares (normalize)
affinity:     how often viewer interacts with author
content_type: video > image > text (based on user preference)
```

**Architecture:**
```
User opens feed:
  1. Candidate generation: Fetch 500 posts from followed users + suggested
  2. Ranking: ML model scores each candidate (0-1 probability of engagement)
  3. Diversity: Ensure mix of content types, authors, topics
  4. Filtering: Remove seen posts, blocked users, policy violations
  5. Return top 50 → paginate
```

**Pre-compute vs real-time:**
- **Pre-compute**: Run ranking pipeline periodically, cache results. Simple, slightly stale.
- **Real-time**: Score on request. Fresh, but expensive at scale.
- **Hybrid**: Pre-rank candidates + real-time re-rank top candidates.

---

### 18. Design a Distributed Task Scheduler (like cron at scale)

```
┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│  Scheduler   │───▶│  Task Queue  │───▶│   Workers    │
│  (assigns    │    │  (Redis /    │    │  (execute    │
│   tasks to   │    │   Kafka)     │    │   tasks)     │
│   workers)   │    └──────────────┘    └──────────────┘
└──────────────┘
       │
       │ reads
  ┌────▼─────┐
  │   DB     │ (task definitions, schedules, status)
  └──────────┘
```

**Key challenges:**
- **At-most-once / at-least-once execution:** Use distributed lock (Redis) to claim task
- **Leader election:** Only one scheduler instance active (ZooKeeper / Redis lock)
- **Missed schedules:** If scheduler was down, catch up on missed executions
- **Dead workers:** Health check workers, reassign stuck tasks after timeout

---

### 19. Design a Metrics/Monitoring System (like Datadog)

```
┌──────────┐    ┌──────────────┐    ┌──────────────┐    ┌──────────┐
│  Apps    │───▶│   Agent      │───▶│  Ingest      │───▶│   TSDB   │
│ (Spring  │    │ (metrics     │    │  Pipeline    │    │(InfluxDB │
│  Boot    │    │  collector)  │    │ (Kafka →     │    │ TimeScale│
│  /actuator)   │              │    │  aggregator) │    │ ClickH.) │
└──────────┘    └──────────────┘    └──────────────┘    └────┬─────┘
                                                             │
                                                      ┌──────▼──────┐
                                                      │   Grafana   │
                                                      │  Dashboards │
                                                      │  + Alerts   │
                                                      └─────────────┘
```

**Data model (time-series):**
```
Metric: http_requests_total
Tags:   {service="user-service", method="GET", status="200"}
Values: [(t1, 150), (t2, 152), (t3, 148), ...]

Aggregation: `rate(http_requests_total[5m])` → 150 req/s
```

**Storage optimization:**
- **Downsampling**: Keep 1s resolution for 24h, 1m for 7d, 1h for 1y
- **Compression**: Delta-delta encoding for timestamps, XOR for values (Gorilla compression)
- **Write path**: Buffer → batch write → compressed on disk

---

### 20. Design a Content Delivery Network (CDN)

```
User → DNS → Resolve to nearest PoP (Point of Presence)
  → Edge Server (cache hit?) → Yes: serve directly (5ms)
  → No: fetch from Origin Server → cache at edge → serve (200ms first time)

┌─────────────────────────────────────────────────────────┐
│                    DNS Resolution                        │
│  user.example.com → CDN (GeoDNS resolves to nearest PoP)│
└─────────────────────┬───────────────────────────────────┘
                      │
      ┌───────────────┼───────────────┐
      ▼               ▼               ▼
 ┌────────┐     ┌────────┐     ┌────────┐
 │PoP NYC │     │PoP LON │     │PoP TKY │
 │(Edge)  │     │(Edge)  │     │(Edge)  │
 └───┬────┘     └───┬────┘     └───┬────┘
     └───────────────┼───────────────┘
                     │ (cache miss)
              ┌──────▼──────┐
              │   Origin    │
              │   Server    │
              └─────────────┘
```

**Cache invalidation strategies:**
- **TTL-based**: `Cache-Control: max-age=86400` (1 day)
- **Purge API**: Programmatically invalidate specific URLs
- **Versioned URLs**: `app.v42.js` — new version = new URL = no invalidation needed
- **Stale-while-revalidate**: Serve stale content while fetching fresh in background

---

## Tier 3 — Advanced / Specialized

---

### 21. Design a Video Streaming Platform (like YouTube/Netflix)

**Key components:**
```
Upload:  Video → Transcode (multiple resolutions/codecs) → Store (S3) → CDN
Watch:   Client → CDN edge → Adaptive bitrate streaming (HLS/DASH)
```

**Transcoding pipeline:**
```
Original 4K video
  → 1080p H.264 (various bitrates: 8Mbps, 5Mbps, 3Mbps)
  → 720p H.264 (2Mbps, 1.5Mbps)  
  → 480p H.264 (1Mbps, 0.5Mbps)
  → Audio tracks (AAC, various bitrates)
  → Subtitles (WebVTT)
  → Thumbnails (every 10 seconds)
```

**Adaptive bitrate:** Client monitors bandwidth → dynamically switches between quality levels. Buffers ahead to prevent stuttering.

---

### 22. Design a Distributed Message Queue (like Kafka)

**Core concepts:**
- **Topics** partitioned for parallelism
- **Write-ahead log** (append-only) per partition
- **Consumer offsets** tracked per consumer group
- **Replication**: ISR (In-Sync Replicas) for durability
- **Zero-copy**: `sendFile()` syscall for high throughput

**Why Kafka is fast:**
```
Sequential disk writes (append-only log) → 600+ MB/s
Zero-copy transfer (OS sendFile) → no user-space copy
Batching + compression → fewer network calls
Page cache → reads from OS memory, not disk
```

---

### 23. Design a Distributed Lock Service (like ZooKeeper)

**Use cases:** Leader election, distributed mutex, configuration management.

**Approaches:**
| Approach | Pros | Cons |
|---|---|---|
| Redis SETNX | Simple, fast | Not fully safe (clock issues) |
| Redlock (multi-node Redis) | Safer | Complex, debated |
| ZooKeeper ephemeral znodes | Strong guarantees | Operational complexity |
| etcd lease | Strong consistency (Raft) | Fewer features than ZK |

---

### 24. Design a Recommendation System

```
┌──────────┐    ┌──────────────────┐    ┌──────────────┐
│  User    │───▶│  Candidate       │───▶│  Ranking     │
│  Request │    │  Generation      │    │  Model       │
│          │    │                  │    │  (ML)        │
└──────────┘    └──────────────────┘    └──────┬───────┘
                       │                       │
              ┌────────┼───────┐         filtered, ranked
              ▼        ▼       ▼         recommendations
        Collaborative  Content  Popular
        Filtering      Based    Items
```

**Approaches:**
- **Collaborative filtering**: Users who liked X also liked Y
- **Content-based**: Items similar to what user liked (by features)
- **Hybrid**: Combine both + trending/popular items
- **Real-time signals**: Recent clicks, search queries → adjust recommendations

---

### 25. Design a Ticket Booking System (like BookMyShow)

**Critical challenge: Prevent double-booking of seats.**

```
1. User selects seats → Temporary hold (Redis, 10 min TTL)
2. User completes payment → Confirm booking (DB transaction)
3. Hold expires → Seats released back to pool

Concurrency: Redis SETNX for seat hold
  → Only one user can hold a seat at a time
  → If payment fails → TTL expires → seat auto-released
```

**Why not just DB locks?**
- DB locks are held for the entire transaction duration
- User might take 10 minutes to pay → holding DB lock = terrible
- Redis temporary hold = no long DB transactions

---

### 26. Design Google Maps / Route Planning

**Key components:**
- **Map tiles**: Pre-rendered at multiple zoom levels → served via CDN
- **Geocoding**: Address → latitude/longitude
- **Route planning**: Dijkstra/A* on road graph (preprocessed with Contraction Hierarchies)
- **ETA**: Historical traffic data + live GPS data from drivers
- **Live traffic**: Aggregate speed data from all active users on road segments

---

### 27. Design a Distributed File System (like HDFS/GFS)

```
┌──────────────┐
│  Name Node   │  (metadata: file → chunk locations)
│  (master)    │
└──────┬───────┘
       │
┌──────┼──────────────────┐
▼      ▼                  ▼
┌──────────┐  ┌──────────┐  ┌──────────┐
│Data Node │  │Data Node │  │Data Node │
│(chunks)  │  │(chunks)  │  │(chunks)  │
└──────────┘  └──────────┘  └──────────┘

File split into fixed-size chunks (64-128 MB)
Each chunk replicated to 3 nodes
NameNode: maps filename → list of (chunkId, nodeId) pairs
```

---

### 28. Design a Logging/Analytics Pipeline

```
Apps → Fluentd/Fluent Bit → Kafka → Stream Processing → Storage + Visualization

Storage tiers:
  Hot:  Elasticsearch (last 7 days, searchable)
  Warm: S3 + Athena (last 90 days, queryable)
  Cold: S3 Glacier (archival, compliance)
```

**Scale:** 10 TB/day of logs across 100 microservices.  
**Key:** Parse, enrich (add traceId, service name), and index logs for fast search. Alert on error patterns.

---

### 29. Design a Fraud Detection System

```
Transaction → Feature Extraction → ML Model (real-time scoring)
                                         │
                                    Score > threshold?
                                    Yes → Flag for review
                                    No  → Allow transaction

Features: transaction amount, location, time of day, merchant category,
          user history, device fingerprint, IP geolocation
```

**Requirements:**
- **Latency**: < 100ms per transaction (real-time scoring)
- **False positive rate**: < 1% (don't block legitimate users)
- **Feature store**: Redis for real-time features, Hive for historical features
- **Model updates**: A/B test new models, gradual rollout

---

### 30. Design a Collaborative Document Editor (like Google Docs)

**Key challenge: Multiple users editing simultaneously — conflict resolution.**

**Approaches:**
- **Operational Transformation (OT)**: Transform concurrent operations to maintain consistency (used by Google Docs)
- **CRDT (Conflict-free Replicated Data Types)**: Data structures that merge automatically without conflicts (used by Figma)

```
User A inserts "Hello" at position 5
User B deletes char at position 3 (simultaneously)

OT transforms A's operation:
  A's insert position shifts from 5 to 4 (because B deleted before position 5)
  
Result: Both operations applied correctly on all clients
```

**Communication:** WebSocket for real-time collaboration. Server broadcasts changes to all connected clients.

---

### 31. Design an API Rate Limiter Service

Extending the basic rate limiter (#2) to a **standalone service**:

```
┌───────────┐    ┌──────────────┐    ┌──────────────┐
│  Service  │───▶│  Rate Limit  │───▶│   Redis      │
│  (client) │    │  Service     │    │  Cluster     │
│           │◀───│  (gRPC API)  │    │              │
└───────────┘    └──────────────┘    └──────────────┘

API: isAllowed(clientId, resource, limit) → {allowed: true, remaining: 42}

Rules engine:
  - Per API key limits
  - Per endpoint limits  
  - Per IP limits
  - Burst allowance
  - Custom rules via config
```

---

### 32. Design a URL Monitoring System (like Pingdom)

```
User configures: Monitor https://api.example.com every 30s
  → Scheduler creates check tasks
  → Workers in multiple regions perform HTTP checks
  → Results stored in time-series DB
  → Alert if consecutive failures exceed threshold

Multi-region: Check from US-East, EU-West, AP-Southeast
  → Avoid false alarms from single-region network issues
  → Alert only if failures from 2+ regions
```

---

### 33. Design a Feature Flag System (like LaunchDarkly)

```
┌──────────┐    ┌──────────────┐    ┌──────────────┐
│  SDK     │───▶│  Feature Flag│◀───│  Admin UI    │
│ (in app) │    │  Service     │    │  (create/    │
│          │    │              │    │   update     │
│          │◀── │  (flags +    │    │   flags)     │
│ evaluate │    │   rules)     │    │              │
│  locally │    └──────────────┘    └──────────────┘

Evaluation rules:
  - Percentage rollout: 10% of users get new feature
  - User segment: beta users, internal team
  - Context-based: region, device, plan
  
Architecture:
  - Flags cached in SDK (in-process) for zero-latency evaluation
  - SSE/WebSocket for real-time flag updates from server
  - Fallback to cached values if service unavailable
```

---

### 34. Design a Typeahead Search with Personalization

Extension of #9 with user-specific suggestions:

```
Global suggestions: ["how to cook", "how to code"]
+ Personal history: ["how to deploy spring boot", "how to use docker"]
= Merged and ranked:
  1. "how to deploy spring boot"     (personal + recency boost)
  2. "how to cook"                   (global popularity)
  3. "how to use docker"             (personal)
  4. "how to code"                   (global)
```

**Storage:** Per-user search history in Redis Sorted Set (recent queries with timestamps).

---

### 35. Design a Distributed Counter (at Scale)

**Challenge:** Counting likes, views, etc. at millions of increments/second.

**Naive:** `UPDATE posts SET likes = likes + 1` → DB bottleneck under high contention.

**Solution: Sharded counter + periodic flush:**
```
Increment → Random shard counter (Redis) → Periodic sum and flush to DB

redis INCRBY "likes:post:123:shard:0" 1
redis INCRBY "likes:post:123:shard:1" 1
redis INCRBY "likes:post:123:shard:2" 1
...

Total = SUM of all shards

Periodically: flush sum to DB, reset counters
```

**Why sharding?** Single Redis key under 100K writes/sec = hot key bottleneck. Spread across 10 shards = 10× throughput.

---

### 36. Design a Location-Based Service (Nearby Places)

**Requirements:** Given user's location, find restaurants/places within 5km.

**Approaches:**
| Approach | How | Pros | Cons |
|---|---|---|---|
| **Geohash** | Encode lat/lng to string prefix | Simple, works with B-tree index | Edge cases at boundaries |
| **Quadtree** | Recursive subdivision of 2D space | Dynamic density | Complex implementation |
| **R-tree** | Spatial index (PostGIS) | Built-in to PostgreSQL | Good enough for most |
| **Redis GEO** | Geohash internally | Simple API, fast | In-memory only |
| **S2 Geometry** | Spherical cell indexing | Google uses it, handles sphere | Complex library |

**PostgreSQL + PostGIS:**
```sql
SELECT name, ST_Distance(location, ST_MakePoint(-73.99, 40.73)::geography) as distance
FROM places
WHERE ST_DWithin(location, ST_MakePoint(-73.99, 40.73)::geography, 5000)  -- 5km
ORDER BY distance
LIMIT 20;
```

---

### 37. Design an Event-Driven Architecture

```
┌───────────┐    ┌───────────┐    ┌───────────────────────────────┐
│  Order    │───▶│  Kafka    │───▶│  Consumers                   │
│  Service  │    │  (events) │    │                               │
│           │    │           │    │  Inventory Service (reserve)  │
└───────────┘    │           │    │  Payment Service (charge)     │
                 │           │    │  Notification Service (email) │
                 │           │    │  Analytics Service (track)    │
                 └───────────┘    └───────────────────────────────┘
```

**Event types:**
- **Domain events:** `OrderCreated`, `PaymentProcessed`, `ItemShipped`
- **Integration events:** Cross-service communication
- **Commands:** Request for action (`ProcessPayment`)

**Event schema evolution:**
- Use Avro/Protobuf with Schema Registry
- Backward-compatible changes only (add optional fields, never remove/rename)

---

### 38. Design a Multi-Tenant SaaS Platform

```
Tenant isolation strategies:

1. Database-per-tenant:    Strongest isolation, expensive
   └── Each tenant gets own PostgreSQL instance

2. Schema-per-tenant:      Good isolation, moderate cost
   └── Shared DB, separate schemas (tenant_a.users, tenant_b.users)

3. Row-level isolation:    Least isolation, cheapest
   └── Shared tables with tenant_id column, row-level security

Decision: Start with row-level → migrate high-paying tenants to dedicated DB
```

**Spring Boot multi-tenancy:**
```java
@Component
public class TenantFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, ...) {
        String tenantId = request.getHeader("X-Tenant-ID");
        TenantContext.setCurrentTenant(tenantId);
        filterChain.doFilter(request, response);
        TenantContext.clear();
    }
}

// AbstractRoutingDataSource switches DB based on TenantContext
```

---

### 39. Design a Notification Aggregation System

**Problem:** User gets 100 notifications in 5 minutes → annoying. Aggregate them.

```
Raw events:
  "Alice liked your photo" (10:01)
  "Bob liked your photo" (10:02)
  "Carol liked your photo" (10:03)
  
Aggregated:
  "Alice, Bob, Carol and 2 others liked your photo" (10:05)
```

**Implementation:**
```
Events → Buffer (Redis, 5-min window) → Aggregation Worker → Send notification

Worker logic:
  1. Group events by (user, event_type, target_entity)
  2. If count > threshold → aggregate
  3. Generate aggregated message
  4. Send single notification
```

---

### 40. Design a Search Engine (Simplified)

```
Document Ingestion → Tokenize → Index (Inverted Index) → Query Processing

Inverted Index:
  "java"    → [doc1, doc3, doc7, doc12]
  "spring"  → [doc1, doc5, doc7]
  "boot"    → [doc1, doc7, doc9]

Query: "java spring boot"
  → Intersect posting lists: doc1, doc7
  → Rank by TF-IDF / BM25 score
  → Return top results

Components:
  Crawler → collects documents
  Indexer → builds inverted index (MapReduce/Spark)
  Query service → parses query, intersects posting lists, ranks
  Storage → inverted index on SSD, document store on S3
```

---

> **Interview Mindset for System Design:**
>
> 1. **There is no perfect answer.** Show your thought process and trade-off reasoning.
> 2. **Start simple, then iterate.** Don't jump to Kafka + K8s + Redis right away.
> 3. **Drive the conversation.** Don't wait for the interviewer to guide every step.
> 4. **Quantify when possible.** "100K QPS" is better than "lots of traffic."
> 5. **Know your components.** When you say "use Redis," know why and how.
> 6. **Address failure modes.** What happens when X goes down? How do you recover?
> 7. **Think about evolution.** How does this system grow from 1K to 1M users?

---

*End of System Design — Part 3: Design Questions*
