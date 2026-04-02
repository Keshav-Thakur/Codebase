# 📂 Advanced — Distributed Systems & Complex System Design

> **20 Self-Contained Java Projects** simulating real-world distributed systems and infrastructure components commonly asked in senior-level interviews.

---

## 🎯 What This Folder Covers

This folder implements **production-grade system components** — the kind of systems you'd design on a whiteboard in a System Design interview. Each project simulates a real infrastructure service: message brokers, search engines, load balancers, code judges, and more.

**Core Topics:** Distributed Systems, Message Queues, Consistent Hashing, Rate Limiting, Pub/Sub, Caching Hierarchies, Search Ranking, Real-Time Systems, Geospatial Algorithms

---

## 🗂️ File Index

| # | File | Topic | Key Concepts | Difficulty |
|---|------|-------|-------------|------------|
| 1 | `ConsistentHashLB.java` | Load balancing | Hash ring, virtual nodes, minimal redistribution | ⭐⭐⭐ Hard |
| 2 | `DependencyResolver.java` | Topological sort for DAGs | Kahn's algorithm, cycle detection, parallel scheduling | ⭐⭐⭐ Hard |
| 3 | `DistributedRateLimiter.java` | Rate limiting algorithms | Token bucket, leaky bucket, fixed/sliding window | ⭐⭐⭐ Hard |
| 4 | `DistributedTaskQueue.java` | Task queue with retry | Exponential backoff, dead-letter queue, at-least-once | ⭐⭐⭐ Hard |
| 5 | `EventDrivenMQ.java` | Kafka-like message broker | Topics, partitions, consumer groups, offset management | ⭐⭐⭐ Hard |
| 6 | `FileDeduplication.java` | Content-based dedup | SHA-256 fingerprints, chunking strategies, ref counting | ⭐⭐⭐ Hard |
| 7 | `FraudDetectionEngine.java` | Rule-based fraud scoring | Real-time velocity checks, pattern matching, thresholds | ⭐⭐⭐ Hard |
| 8 | `LeaderboardSystem.java` | Real-time score tracking | TreeMap ranks, `O(log n)` updates, percentiles | ⭐⭐⭐ Hard |
| 9 | `LogAggregationSystem.java` | Centralized log search | Inverted index, multi-level storage, field indexing | ⭐⭐⭐ Hard |
| 10 | `MatchmakingEngine.java` | Elo-based game matching | Elo rating, expanding windows, skill bands | ⭐⭐⭐ Hard |
| 11 | `MiniRedis.java` | In-memory key-value store | Multi-type DS, TTL, pub/sub, transactions | ⭐⭐⭐ Hard |
| 12 | `MultiLevelCache.java` | L1/L2/L3 cache hierarchy | Write-through/back/around, eviction cascading | ⭐⭐⭐ Hard |
| 13 | `NotificationPubSub.java` | Fan-out notifications | Publish-subscribe, async delivery, offline queueing | ⭐⭐⭐ Hard |
| 14 | `OnlineCodeJudge.java` | Sandboxed code execution | Verdict generation, time/memory limits, isolation | ⭐⭐⭐ Hard |
| 15 | `RealTimeChatSystem.java` | Messaging system | Message ordering, read receipts, presence tracking | ⭐⭐⭐ Hard |
| 16 | `RecommendationSystem.java` | Collaborative filtering | Cosine similarity, TF-IDF, cold-start fallback | ⭐⭐⭐ Hard |
| 17 | `RideMatchingSystem.java` | Geographic ride matching | Haversine distance, grid indexing, surge pricing | ⭐⭐⭐ Hard |
| 18 | `SearchEngineRanking.java` | TF-IDF + PageRank | Full search pipeline, BM25, ranking algorithms | ⭐⭐⭐ Hard |
| 19 | `TrafficRoutingSystem.java` | Dynamic graph routing | Dijkstra, A*, real-time traffic, ETA calculation | ⭐⭐⭐ Hard |
| 20 | `URLCrawlingSystem.java` | Web crawler | URL frontier, dedup, robots.txt, domain throttling | ⭐⭐⭐ Hard |

---

## 📖 Recommended Study Order

### Phase 1: Core Infrastructure Components
Start with the building blocks that appear in almost every system design.

1. **ConsistentHashLB** — Understand how data distributes across nodes with minimal reshuffling
2. **DistributedRateLimiter** — 4 rate limiting algorithms (token, leaky, fixed, sliding)
3. **MultiLevelCache** — L1/L2/L3 caching, write policies, eviction cascading
4. **MiniRedis** — In-memory store covering strings, lists, sets, sorted sets, TTL, pub/sub

### Phase 2: Messaging & Event Systems
Critical for "Design a Notification System" / "Design Kafka" interviews.

5. **EventDrivenMQ** — Kafka model: topics, partitions, consumer groups, offset tracking
6. **NotificationPubSub** — Fan-out architecture, subscriber management, offline queueing
7. **DistributedTaskQueue** — Retry logic, exponential backoff, dead-letter queues

### Phase 3: Search & Ranking
For "Design Google Search" / "Design a Recommendation Engine" interviews.

8. **SearchEngineRanking** — Complete pipeline: crawling → indexing → TF-IDF/BM25 → PageRank
9. **LogAggregationSystem** — Inverted index for structured log search (Design Splunk)
10. **RecommendationSystem** — Collaborative + content-based filtering, cold-start problem

### Phase 4: Real-Time Systems
Systems requiring low-latency, real-time processing.

11. **RealTimeChatSystem** — Message ordering, read receipts, presence (Design WhatsApp)
12. **LeaderboardSystem** — Real-time rank updates with TreeMap (Design a Gaming Leaderboard)
13. **MatchmakingEngine** — Elo ratings, skill-band matching (Design Game Matchmaking)
14. **FraudDetectionEngine** — Real-time scoring, velocity checks (Design Fraud Detection)

### Phase 5: Domain-Specific Systems
Specialized systems that combine multiple patterns.

15. **RideMatchingSystem** — Geospatial matching, surge pricing (Design Uber/Lyft)
16. **TrafficRoutingSystem** — Dynamic routing with Dijkstra/A* (Design Google Maps)
17. **URLCrawlingSystem** — URL frontier, politeness, dedup (Design Web Crawler)
18. **OnlineCodeJudge** — Sandboxed execution, verdicts (Design LeetCode)
19. **DependencyResolver** — Topological sort, cycle detection (Design Build System)
20. **FileDeduplication** — Content fingerprinting, SHA-256 hashing (Design Dropbox Dedup)

---

## 🧠 Key System Design Patterns

### Consistent Hashing
- **Problem**: Adding/removing nodes shouldn't reshuffle all keys
- **Solution**: Hash ring with virtual nodes for even distribution
- **Used in**: Load balancers, distributed caches, database sharding

### Rate Limiting (4 Algorithms)
| Algorithm | Mechanism | Pros | Cons |
|-----------|-----------|------|------|
| Token Bucket | Tokens refill at fixed rate | Allows bursts | Requires storage per user |
| Leaky Bucket | Requests drain at fixed rate | Smooth output | No burst tolerance |
| Fixed Window | Count per time window | Simple | Spike at boundaries |
| Sliding Window | Rolling window count | Accurate | More memory |

### Pub/Sub vs Message Queue
- **Pub/Sub**: One-to-many, fire-and-forget (notifications, events)
- **Message Queue**: One-to-one, guaranteed delivery (task processing)
- **Kafka model**: Combines both — partitioned topics with consumer groups

### Cache Write Policies
| Policy | Behavior | Best For |
|--------|----------|----------|
| Write-Through | Write to cache AND DB | Consistency-critical |
| Write-Back | Write cache only, flush later | Write-heavy workloads |
| Write-Around | Write DB only, cache on read | Read-heavy after write |

### Search Pipeline
```
Crawling → Tokenization → Indexing (Inverted Index) → Ranking (TF-IDF / BM25 / PageRank) → Result
```

---

## 🎤 Common Interview Questions This Folder Prepares You For

| Interview Question | Relevant File(s) |
|-------------------|------------------|
| "Design Redis" | `MiniRedis` |
| "Design a URL Shortener" (advanced caching) | `MultiLevelCache`, `ConsistentHashLB` |
| "Design Kafka / Message Queue" | `EventDrivenMQ`, `DistributedTaskQueue` |
| "Design a Notification System" | `NotificationPubSub` |
| "Design WhatsApp / Chat" | `RealTimeChatSystem` |
| "Design Google Search" | `SearchEngineRanking`, `URLCrawlingSystem` |
| "Design Uber / Lyft" | `RideMatchingSystem` |
| "Design Google Maps" | `TrafficRoutingSystem` |
| "Design a Rate Limiter" | `DistributedRateLimiter` |
| "Design a Leaderboard" | `LeaderboardSystem` |
| "Design LeetCode / HackerRank" | `OnlineCodeJudge` |
| "Design Dropbox Dedup" | `FileDeduplication` |
| "Design a Recommendation Engine" | `RecommendationSystem` |
| "Design a Build System" | `DependencyResolver` |
| "Design Splunk / Log System" | `LogAggregationSystem` |

---

## 🚀 How to Run Any File

```bash
# Compile and run
javac MiniRedis.java
java MiniRedis

# Or in one line
javac ConsistentHashLB.java && java ConsistentHashLB
```

Each program includes built-in test scenarios, an interactive REPL for experimentation, ASCII diagrams showing architecture, and detailed inline comments.

---

## 🔗 Prerequisites & Next Steps

**Before this folder:**
- Complete [Beginner](../Beginner/) — Core data structure fundamentals
- Complete [Intermediate](../Intermediate/) — LRU/LFU Cache, Graphs, Trie, System Design basics

**Complementary folders:**
- **[Algo-Based-Mixed](../Algo-Based-Mixed/)** — Algorithm skills needed for coding rounds
- **[DP-Trees-Advanced](../DynamicProgramming-Trees-Advanced/)** — DP and tree algorithms for coding rounds

---

## 💡 Study Tips

1. **System Design is about trade-offs** — for each system, ask: What happens at 10x scale? 100x?
2. **Start with requirements** → high-level design → deep-dive into components
3. **Know the numbers**: latency of cache hit (~1ms) vs DB read (~10ms) vs disk (~100ms)
4. **Every system has**: API design → data model → high-level architecture → deep dives
5. **Practice explaining** each system in 30 minutes (that's your interview time budget)
6. **Cross-reference**: e.g., `ConsistentHashLB` is used inside `DistributedCacheSim` (Intermediate)
