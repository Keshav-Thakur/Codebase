# Chapter 17: Cloud Fundamentals — Cloud-Native Java

> _"The cloud isn't just someone else's computer — it's a fundamentally different model of building, deploying, and operating software. A senior Java engineer who can't reason about cloud-native patterns is writing code for a world that no longer exists."_

---

## Part 1: Theory Q&A

---

### Q1. What is cloud computing? Explain IaaS vs PaaS vs SaaS with examples.

**Answer:**

Cloud computing is on-demand delivery of compute, storage, networking, and other IT resources over the internet with pay-as-you-go pricing.

| Model | You Manage | Provider Manages | Example |
|-------|-----------|-----------------|---------|
| **IaaS** | OS, runtime, app, data | Hardware, networking, virtualization | AWS EC2, Azure VMs, GCP Compute Engine |
| **PaaS** | App code, data | OS, runtime, middleware, scaling | AWS Elastic Beanstalk, Azure App Service, Heroku |
| **SaaS** | Nothing (just use it) | Everything | Gmail, Salesforce, Slack |

**Java-specific mapping:**
- **IaaS** → You spin up an EC2 instance, install JDK 21, deploy your JAR manually.
- **PaaS** → You push a Spring Boot JAR to Elastic Beanstalk; it handles Tomcat, scaling, health checks.
- **SaaS** → You integrate with Twilio's API for SMS — no infrastructure concern at all.

**Follow-up trap:** _"Where does Kubernetes fit?"_ — Kubernetes itself is infrastructure orchestration (IaaS-level). Managed Kubernetes (EKS, GKE, AKS) blurs the line into PaaS territory since the control plane is managed for you.

---

### Q2. What makes an application "cloud-native"?

**Answer:**

Cloud-native means the application is **designed from the ground up** to exploit cloud advantages — elasticity, resilience, observability, and automation.

Key characteristics:
1. **Containerized** — packaged with dependencies, runs identically anywhere
2. **Dynamically orchestrated** — scheduled and managed by platforms like Kubernetes
3. **Microservices-oriented** — loosely coupled, independently deployable services
4. **Automated** — CI/CD pipelines handle build, test, deploy without manual steps
5. **Observable** — emits metrics, logs, and traces for real-time operational insight
6. **Resilient** — designed to handle failure gracefully (circuit breakers, retries, fallbacks)

**Cloud-native ≠ cloud-hosted.** You can run a monolithic WAR file on EC2 — that's cloud-hosted, not cloud-native. Cloud-native means the architecture leverages cloud primitives.

**CNCF (Cloud Native Computing Foundation)** maintains the landscape: Kubernetes, Prometheus, Envoy, Helm, etc.

---

### Q3. Explain all 12 factors of the 12-Factor App methodology for a Java backend.

**Answer:**

The 12-Factor App is a methodology for building SaaS apps that are portable, scalable, and maintainable.

| # | Factor | Java Context |
|---|--------|-------------|
| 1 | **Codebase** | One Git repo per service. Shared code → libraries (Maven artifacts), not copy-paste. |
| 2 | **Dependencies** | Explicitly declare in `pom.xml` or `build.gradle`. Never rely on system-wide packages. |
| 3 | **Config** | Externalize via env vars or Spring Cloud Config. No `application-prod.properties` with hardcoded secrets. |
| 4 | **Backing Services** | Treat databases, caches, queues as attached resources. Swap Postgres for MySQL by changing a URL. |
| 5 | **Build, Release, Run** | Build: `mvn package` → JAR. Release: JAR + config. Run: `java -jar app.jar`. Strictly separate. |
| 6 | **Processes** | Stateless processes. No sticky sessions. Store state in Redis/DB, not in-memory `HttpSession`. |
| 7 | **Port Binding** | Export HTTP via embedded Tomcat/Netty. Spring Boot does this by default. |
| 8 | **Concurrency** | Scale out via multiple processes (horizontal scaling), not bigger JVM heap alone. |
| 9 | **Disposability** | Fast startup, graceful shutdown. Handle `SIGTERM` → finish in-flight requests, close DB pools. |
| 10 | **Dev/Prod Parity** | Use Docker + Testcontainers to run same Postgres locally as in production. |
| 11 | **Logs** | Write to `stdout`. Let the platform (ELK, CloudWatch) collect. No `FileAppender` in production. |
| 12 | **Admin Processes** | DB migrations via Flyway/Liquibase as part of startup, not manual SQL scripts. |

**Follow-up trap:** _"Which factor do Java apps violate most often?"_ — Factor 6 (Stateless Processes). Developers store session data in `HttpSession` with sticky sessions — this breaks horizontal scaling.

---

### Q4. Containers vs VMs — how do they differ architecturally?

**Answer:**

```
┌──────────────┐    ┌──────────────┐
│     App A    │    │     App A    │
│   Bins/Libs  │    │   Bins/Libs  │
│   Guest OS   │    │──────────────│
│──────────────│    │   Container  │
│  Hypervisor  │    │   Runtime    │
│  Host OS     │    │   Host OS    │
│  Hardware    │    │   Hardware   │
└──────────────┘    └──────────────┘
      VM               Container
```

| Aspect | VM | Container |
|--------|-----|-----------|
| **Isolation** | Full OS-level (hardware virtualization) | Process-level (shared kernel via namespaces/cgroups) |
| **Size** | GBs (includes full guest OS) | MBs (just app + dependencies) |
| **Startup** | Minutes | Seconds |
| **Density** | ~10-20 per host | ~100s per host |
| **Use case** | Multi-tenant, different OS requirements | Microservices, CI/CD, rapid scaling |

**When to use VMs:** Strict security isolation, regulatory compliance requiring OS-level separation, running Windows workloads on Linux hosts.

**When to use containers:** Microservices, dev/prod parity, fast scaling, CI/CD pipelines.

**Java-specific note:** A typical Spring Boot app in a container uses a JRE base image (~200MB with Eclipse Temurin), while a VM image is 1-2GB+. GraalVM native images can bring container size down to ~50MB.

---

### Q5. Microservices vs Monolith — when should you NOT use microservices?

**Answer:**

| Aspect | Monolith | Microservices |
|--------|----------|---------------|
| **Deployment** | Single artifact (WAR/JAR) | Independent services, independent deploy |
| **Data** | Shared database | Database-per-service |
| **Communication** | In-process method calls | Network calls (HTTP/gRPC/messaging) |
| **Complexity** | Simple operational model | Distributed systems complexity |
| **Team scaling** | One team, one repo | Multiple teams, multiple repos |

**Do NOT use microservices when:**
1. **Small team (< 5 devs)** — operational overhead will crush productivity
2. **Unclear domain boundaries** — you'll split wrong and pay for it with tight coupling across services
3. **Startup/MVP stage** — ship fast with a monolith, extract services when you prove product-market fit
4. **No DevOps maturity** — without CI/CD, observability, container orchestration, microservices are a liability

**The real trade-off:** Microservices trade **development complexity** for **organizational scalability**. If you don't have the org-scale problem, you're taking on complexity for free.

**Recommended path:** Start with a well-structured **modular monolith** (clearly defined modules with clean interfaces). Extract to microservices when a specific module needs independent scaling/deployment.

---

### Q6. What is the API Gateway pattern?

**Answer:**

An API Gateway is a single entry point for all client requests that routes them to appropriate backend services.

```
Client → API Gateway → Service A
                     → Service B
                     → Service C
```

**Responsibilities:**
- **Routing** — map `/api/orders/*` to Order Service, `/api/users/*` to User Service
- **Rate Limiting** — 100 requests/minute per API key
- **Authentication/Authorization** — validate JWT tokens before forwarding
- **Request/Response Transformation** — aggregate responses from multiple services
- **TLS Termination** — handle HTTPS at the edge, forward HTTP internally
- **Caching** — cache GET responses to reduce backend load
- **Load Balancing** — distribute requests across service instances

**Tools:**
| Gateway | Type | Best For |
|---------|------|----------|
| **Spring Cloud Gateway** | Java-native, reactive | Spring ecosystem, custom Java logic |
| **Kong** | Open-source, plugin-based | Language-agnostic, rich plugin ecosystem |
| **AWS API Gateway** | Managed service | Serverless, Lambda integration |
| **NGINX/Envoy** | Reverse proxy | High-performance, Kubernetes ingress |

**Pitfall:** The API Gateway can become a **monolithic bottleneck** if too much business logic lives in it. Keep it thin — routing, security, rate limiting only.

---

### Q7. Explain Service Discovery — client-side vs server-side.

**Answer:**

In a dynamic cloud environment, service instances come and go. Service discovery enables services to find each other without hardcoded IPs.

**Client-side discovery:**
```
Service A → Registry (get instances of B) → [B1:8080, B2:8081, B3:8082]
         → picks B2 via load-balancing algorithm
         → calls B2:8081 directly
```
- Client queries the registry and does load balancing itself.
- Tools: Netflix Eureka + Ribbon/Spring Cloud LoadBalancer

**Server-side discovery:**
```
Service A → Load Balancer / DNS → routes to B2
```
- Client calls a stable DNS/LB endpoint; routing is server-side.
- Tools: Kubernetes Services (kube-dns), AWS ALB, Consul + Envoy

| Aspect | Client-Side | Server-Side |
|--------|------------|-------------|
| **LB logic** | In the client | In the infrastructure |
| **Coupling** | Client depends on registry SDK | Client is registry-unaware |
| **Flexibility** | Custom LB strategies | Standard LB only |
| **Kubernetes** | Not typical | Default (kube-proxy + Services) |

**In Spring Boot:**
```java
// Client-side with Eureka
@EnableDiscoveryClient
@SpringBootApplication
public class OrderServiceApplication { }

// application.yml
eureka:
  client:
    serviceUrl:
      defaultZone: http://eureka-server:8761/eureka/
```

**Modern trend:** Server-side discovery dominates in Kubernetes environments. Service meshes (Istio, Linkerd) handle discovery transparently.

---

### Q8. Load Balancing — L4 vs L7, and common algorithms.

**Answer:**

| Layer | Operates On | Visibility | Example |
|-------|------------|------------|---------|
| **L4 (Transport)** | TCP/UDP packets | IP + port only | AWS NLB, HAProxy (TCP mode) |
| **L7 (Application)** | HTTP requests | URL, headers, cookies, body | AWS ALB, NGINX, Envoy |

**L7 advantage:** Can route `/api/v1/orders` to Service A and `/api/v2/orders` to Service B. Can do sticky sessions based on cookies. Can inspect headers for auth.

**Common algorithms:**

| Algorithm | How It Works | Best For |
|-----------|-------------|----------|
| **Round Robin** | Rotate sequentially | Equal-capacity servers |
| **Weighted Round Robin** | Rotate with weights | Mixed-capacity servers |
| **Least Connections** | Route to server with fewest active connections | Varying request durations |
| **IP Hash** | Hash client IP to determine server | Session affinity without cookies |
| **Consistent Hashing** | Hash key maps to a ring of servers | Cache distribution (Redis cluster), minimizes reshuffling on scale-out |
| **Random** | Pick a random server | Simple, surprisingly effective at scale |

**Consistent hashing deep dive:** When a node is added/removed, only ~1/N keys need to be remapped (vs. all keys with modulo hashing). Critical for distributed caches.

---

### Q9. Auto-scaling — horizontal vs vertical, metrics, and policies.

**Answer:**

| Type | What Changes | Downtime? | Limit |
|------|-------------|-----------|-------|
| **Vertical (scale up)** | Bigger instance (more CPU/RAM) | Usually yes (restart) | Hardware ceiling |
| **Horizontal (scale out)** | More instances | No | Virtually unlimited |

Cloud-native apps prefer **horizontal scaling** because it's seamless, has no ceiling, and aligns with stateless process design (12-Factor #6).

**Metrics for auto-scaling:**
- **CPU utilization** — scale out when avg CPU > 70%
- **Memory utilization** — scale out when memory pressure is high
- **Request count / RPS** — scale based on incoming traffic
- **Queue depth** — scale consumers when message backlog grows
- **Custom metrics** — p99 latency > 500ms, active DB connections > 80%

**AWS Auto Scaling policies:**
1. **Target Tracking** — "Keep avg CPU at 50%" (simplest, recommended)
2. **Step Scaling** — "If CPU > 70%, add 2 instances; if CPU > 90%, add 5"
3. **Scheduled** — "Scale to 10 instances every Monday 9 AM"
4. **Predictive** — ML-based, learns traffic patterns

**Kubernetes HPA (Horizontal Pod Autoscaler):**
```yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: order-service-hpa
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: order-service
  minReplicas: 2
  maxReplicas: 20
  metrics:
    - type: Resource
      resource:
        name: cpu
        target:
          type: Utilization
          averageUtilization: 60
```

---

### Q10. Liveness vs Readiness probes — how do they differ?

**Answer:**

| Probe | Question It Answers | Action on Failure |
|-------|-------------------|-------------------|
| **Liveness** | "Is the process alive and not deadlocked?" | **Kill and restart** the container |
| **Readiness** | "Is the service ready to accept traffic?" | **Remove from load balancer** (but don't restart) |
| **Startup** | "Has initial startup completed?" | Protect slow-starting apps from being killed by liveness checks |

**Spring Boot Actuator endpoints:**
```properties
# application.properties
management.endpoints.web.exposure.include=health
management.endpoint.health.probes.enabled=true
management.endpoint.health.group.liveness.include=livenessState
management.endpoint.health.group.readiness.include=readinessState,db,redis
```

- `/actuator/health/liveness` → simple "am I alive?" check
- `/actuator/health/readiness` → checks DB connectivity, cache availability, downstream dependencies

**Kubernetes probe config:**
```yaml
livenessProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 8080
  initialDelaySeconds: 30
  periodSeconds: 10
  failureThreshold: 3
readinessProbe:
  httpGet:
    path: /actuator/health/readiness
    port: 8080
  initialDelaySeconds: 10
  periodSeconds: 5
  failureThreshold: 3
```

**Critical mistake:** Making the liveness probe check downstream dependencies (e.g., DB). If the DB is down, Kubernetes kills and restarts ALL your pods — making things worse. Liveness should only check if the process itself is healthy.

---

### Q11. Configuration management — externalized config for Java apps.

**Answer:**

**Rule:** Application config must live **outside** the deployable artifact. The same JAR must run in dev, staging, and production with zero code changes.

**Spring Boot config resolution order (highest to lowest priority):**
1. Command-line arguments (`--server.port=9090`)
2. Java system properties (`-Dserver.port=9090`)
3. OS environment variables (`SERVER_PORT=9090`)
4. `application-{profile}.properties/yml`
5. `application.properties/yml`

**Tools for centralized config:**

| Tool | How It Works | Best For |
|------|-------------|----------|
| **Spring Cloud Config Server** | Git-backed config served over HTTP | Spring ecosystem, version-controlled config |
| **HashiCorp Consul** | KV store + service discovery | Multi-language environments |
| **AWS Parameter Store** | Managed KV in AWS | AWS-native apps |
| **HashiCorp Vault** | Secret management with lease/rotation | Secrets specifically (DB passwords, API keys) |
| **Kubernetes ConfigMaps/Secrets** | Mounted as env vars or files | K8s-native apps |

**Never do this:**
```properties
# WRONG — secrets in source control
spring.datasource.password=SuperSecretProd123
```

**Do this instead:**
```properties
# RIGHT — reference external secret
spring.datasource.password=${DB_PASSWORD}
```

---

### Q12. Distributed tracing — correlation IDs, OpenTelemetry, Zipkin.

**Answer:**

In a microservices architecture, a single user request may traverse 5-10 services. Distributed tracing connects the dots.

**Key concepts:**
- **Trace** — the entire journey of a request across all services
- **Span** — a single unit of work within a service (e.g., DB query, HTTP call)
- **Trace ID** — unique ID propagated across all services for one request
- **Span ID** — unique ID for each span within a trace
- **Parent Span ID** — links child spans to their parent

```
User → API Gateway → Order Service → Payment Service → Notification Service
        span-1          span-2           span-3              span-4
        ←─────────────── trace-id: abc123 ──────────────────────→
```

**Spring Boot with OpenTelemetry (Micrometer Tracing):**
```xml
<!-- pom.xml -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-exporter-zipkin</artifactId>
</dependency>
```

```properties
management.tracing.sampling.probability=1.0
management.zipkin.tracing.endpoint=http://zipkin:9411/api/v2/spans
```

Trace ID is automatically propagated via HTTP headers (`traceparent` in W3C format).

**Zipkin vs Jaeger:**
| Feature | Zipkin | Jaeger |
|---------|--------|--------|
| **Origin** | Twitter | Uber |
| **Storage** | In-memory, MySQL, Cassandra, Elasticsearch | Cassandra, Elasticsearch, Kafka |
| **UI** | Simple, effective | Richer, comparison view |
| **CNCF** | No | Yes (graduated) |

---

### Q13. Centralized logging — ELK stack and structured logging.

**Answer:**

**Problem:** 20 containers across 5 services, each writing logs locally. A request fails — which container has the relevant log entry?

**Solution: Centralized logging pipeline.**

```
App → stdout → Log Collector (Fluentd/Filebeat) → Elasticsearch → Kibana
```

**ELK Stack:**
- **Elasticsearch** — distributed search engine for log storage/indexing
- **Logstash** (or **Fluentd**) — log processing pipeline (parse, filter, enrich)
- **Kibana** — visualization and search UI

**Structured logging (JSON format):**
```java
// Instead of: log.info("Order created for user " + userId);
// Use structured logging:
log.info("Order created", kv("userId", userId), kv("orderId", orderId), kv("amount", 99.99));
```

Output:
```json
{
  "timestamp": "2026-04-01T10:15:30Z",
  "level": "INFO",
  "message": "Order created",
  "userId": "u-123",
  "orderId": "o-456",
  "amount": 99.99,
  "traceId": "abc123",
  "service": "order-service"
}
```

**Why structured?** Because `grep "Order created"` doesn't scale. Structured JSON lets you query: _"Show all ERROR logs from order-service where userId=u-123 in the last hour."_

**Production log levels:**
- `ERROR` — something broke, needs attention
- `WARN` — unexpected but handled
- `INFO` — significant business events (order placed, payment processed)
- `DEBUG` / `TRACE` — **never in production** by default (volume will kill your log pipeline and budget)

---

### Q14. Circuit Breaker pattern in cloud systems.

**Answer:**

**Problem:** Service A calls Service B, which is down. Without protection, A keeps sending requests → thread pool exhaustion → A also goes down → cascading failure.

**Circuit breaker states:**
```
CLOSED ──(failures exceed threshold)──→ OPEN
  ↑                                       │
  │                                  (wait duration)
  │                                       ↓
  └────(success)──── HALF-OPEN ←──────────┘
```

- **CLOSED** — requests flow normally, failures are counted
- **OPEN** — requests are immediately rejected with fallback (no network call)
- **HALF-OPEN** — a limited number of trial requests are sent to test recovery

**Resilience4j in Spring Boot:**
```java
@CircuitBreaker(name = "paymentService", fallbackMethod = "paymentFallback")
public PaymentResponse processPayment(PaymentRequest request) {
    return paymentClient.charge(request);
}

public PaymentResponse paymentFallback(PaymentRequest request, Throwable t) {
    // Queue for retry, return pending status
    return PaymentResponse.pending("Payment queued for processing");
}
```

```properties
resilience4j.circuitbreaker.instances.paymentService.failure-rate-threshold=50
resilience4j.circuitbreaker.instances.paymentService.wait-duration-in-open-state=30s
resilience4j.circuitbreaker.instances.paymentService.sliding-window-size=10
resilience4j.circuitbreaker.instances.paymentService.permitted-number-of-calls-in-half-open-state=3
```

**Complementary patterns:**
- **Bulkhead** — isolate thread pools per dependency (failure in Payment doesn't starve Inventory calls)
- **Retry** — retry transient failures with exponential backoff
- **Timeout** — fail fast if a call exceeds acceptable latency

---

### Q15. Event-driven architecture — Kafka vs RabbitMQ, event sourcing vs event-driven.

**Answer:**

**Event-driven architecture (EDA):** Services communicate by producing and consuming events rather than direct synchronous calls.

```
Order Service ──(OrderPlaced event)──→ Message Broker ──→ Payment Service
                                                       ──→ Inventory Service
                                                       ──→ Notification Service
```

**Kafka vs RabbitMQ:**

| Aspect | Apache Kafka | RabbitMQ |
|--------|-------------|----------|
| **Model** | Distributed log (append-only) | Traditional message broker |
| **Retention** | Keeps messages (configurable, days/forever) | Deletes after consumption (by default) |
| **Throughput** | Millions of messages/sec | Tens of thousands/sec |
| **Ordering** | Per partition | Per queue |
| **Consumer model** | Pull-based (consumers poll) | Push-based (broker delivers) |
| **Best for** | Event streaming, replay, analytics | Task queues, request-reply, routing |

**Event sourcing vs event-driven:**
- **Event-driven** — services react to events. You might still store current state. _"OrderPlaced happened → update inventory."_
- **Event sourcing** — the event log IS the source of truth. Current state is derived by replaying events. _"What's the order status? Replay: Created → Paid → Shipped → Delivered."_

Event sourcing is much harder to implement correctly and isn't always necessary. Don't confuse the two.

---

### Q16. Message queues — point-to-point vs pub-sub, delivery guarantees.

**Answer:**

| Pattern | Behavior | Use Case |
|---------|----------|----------|
| **Point-to-Point** | One producer → one consumer (single delivery) | Task queue, job processing |
| **Pub-Sub** | One producer → many consumers (fan-out) | Event notification, broadcast updates |

**Delivery guarantees:**

| Guarantee | Meaning | Trade-off |
|-----------|---------|-----------|
| **At-most-once** | Message may be lost, never duplicated | Fastest, lossy |
| **At-least-once** | Message guaranteed delivered, may be duplicated | Requires idempotent consumers |
| **Exactly-once** | Delivered exactly once | Very expensive, often impractical across systems |

**Reality check:** True exactly-once delivery across distributed systems is extremely difficult. Most production systems use **at-least-once delivery + idempotent consumers**.

**Idempotency pattern:**
```java
public void processPayment(PaymentEvent event) {
    // Check if already processed using idempotency key
    if (paymentRepository.existsByIdempotencyKey(event.getIdempotencyKey())) {
        log.info("Duplicate event ignored: {}", event.getIdempotencyKey());
        return;
    }
    // Process and store idempotency key atomically
    paymentRepository.saveWithIdempotencyKey(event.getIdempotencyKey(), processedPayment);
}
```

---

### Q17. CAP theorem simplified.

**Answer:**

In a distributed system, you can only guarantee **two out of three:**

| Property | Meaning |
|----------|---------|
| **Consistency** | Every read receives the most recent write |
| **Availability** | Every request receives a response (success or failure) |
| **Partition Tolerance** | System continues operating despite network failures between nodes |

**You must always choose P** (network partitions are inevitable in distributed systems). So the real choice is:

- **CP (Consistency + Partition Tolerance)** — during a partition, refuse requests rather than return stale data. Examples: ZooKeeper, HBase, MongoDB (default config).
- **AP (Availability + Partition Tolerance)** — during a partition, serve requests but data may be stale. Examples: Cassandra, DynamoDB, CouchDB.

**Java backend implications:**
- User authentication → **CP** (you must never serve stale auth decisions)
- Social media feed → **AP** (showing a slightly stale feed is fine)
- Shopping cart → **AP** (availability matters more; merge conflicts later)
- Financial transactions → **CP** (strict consistency required)

**PACELC extension:** Even when there's **no partition (E)**, you still choose between **Latency (L)** and **Consistency (C)**. Most systems make this trade-off more often than actual partition decisions.

---

### Q18. Serverless (FaaS) — AWS Lambda, cold starts, and Java suitability.

**Answer:**

Serverless means you deploy functions, not servers. The cloud provider handles provisioning, scaling (to zero), and billing (per invocation).

**AWS Lambda execution model:**
```
Request → Cold Start (init JVM, load Spring context) → Handle Request → Response
                    (can be 5-15 seconds for Java!)
```

**Cold start problem for Java:**
- JVM startup: ~1-2s
- Spring Boot context initialization: ~3-10s
- Total cold start: **5-15 seconds** (unacceptable for user-facing APIs)

**Mitigations:**
| Solution | How It Helps | Cold Start |
|----------|-------------|------------|
| **Provisioned Concurrency** | Keep N instances warm | Eliminated (but costs $) |
| **AWS SnapStart** | Snapshots initialized JVM state (CRaC-based) | ~200ms |
| **GraalVM Native Image** | AOT compilation, no JVM startup | ~50-200ms |
| **Lightweight frameworks** | Quarkus, Micronaut (designed for serverless) | ~1-2s |

**When Lambda is suitable for Java:**
- Async background jobs (S3 event processing, SQS consumers)
- Scheduled tasks (cron-like)
- Low-traffic APIs where cold starts are acceptable
- Event-driven processing (DynamoDB streams, Kinesis)

**When Lambda is NOT suitable:** High-traffic synchronous APIs, long-running processes (>15 min limit), applications needing persistent connections (WebSocket).

---

### Q19. Infrastructure as Code — Terraform basics.

**Answer:**

**IaC** means managing infrastructure through code rather than manual console clicks. It's version-controlled, reviewable, repeatable, and auditable.

**Declarative vs Imperative:**
| Approach | You Specify | Tool Figures Out | Example |
|----------|------------|-----------------|---------|
| **Declarative** | Desired end state | How to get there | Terraform, CloudFormation |
| **Imperative** | Step-by-step instructions | Nothing (you control everything) | Ansible scripts, AWS CLI scripts |

**Terraform basics:**
```hcl
# main.tf — declare an EC2 instance
provider "aws" {
  region = "us-east-1"
}

resource "aws_instance" "app_server" {
  ami           = "ami-0c55b159cbfafe1f0"
  instance_type = "t3.medium"

  tags = {
    Name = "order-service"
    Env  = "production"
  }
}

resource "aws_db_instance" "postgres" {
  engine         = "postgres"
  engine_version = "15.4"
  instance_class = "db.t3.micro"
  # ...
}
```

**Terraform workflow:**
```
terraform init    → download providers
terraform plan    → preview changes (diff)
terraform apply   → execute changes
terraform destroy → tear down everything
```

**Key concept: State file.** Terraform maintains a state file mapping your config to real infrastructure. The state file must be stored remotely (S3 + DynamoDB locking) in team environments — never in Git.

---

### Q20. CI/CD basics — continuous integration, delivery, and deployment.

**Answer:**

| Term | Definition | Gate |
|------|-----------|------|
| **Continuous Integration** | Merge code frequently → automated build + tests on every commit | Automated tests |
| **Continuous Delivery** | Code is always in a deployable state; deploy to prod on manual approval | Human approval |
| **Continuous Deployment** | Every passing commit goes to production automatically | No manual gate |

**Typical Java CI/CD pipeline:**
```
Push to main
  → Build (mvn package)
  → Unit Tests
  → Static Analysis (SonarQube)
  → Build Docker Image
  → Push to Container Registry
  → Deploy to Staging
  → Integration Tests
  → Manual Approval (for Continuous Delivery)
  → Deploy to Production
  → Smoke Tests
  → Monitor
```

**Tools:** GitHub Actions, GitLab CI, Jenkins, AWS CodePipeline, CircleCI.

**Key practices:**
- Keep the build fast (< 10 minutes ideally)
- Fail fast — run unit tests before expensive integration tests
- Never deploy what you haven't tested
- Make rollback easy (if deploy fails, revert automatically)

---

### Q21. Blue-Green vs Canary vs Rolling update.

**Answer:**

| Strategy | How It Works | Rollback Speed | Risk |
|----------|-------------|---------------|------|
| **Blue-Green** | Two identical environments; switch traffic from Blue (old) to Green (new) | Instant (switch back) | Double infrastructure cost |
| **Canary** | Route 5% traffic to new version, monitor, gradually increase | Fast (route 100% back to old) | Lowest risk, complex routing |
| **Rolling Update** | Replace instances one-by-one with new version | Moderate (roll forward or back) | Mixed versions during rollout |

```
Blue-Green:
  [Blue v1 ←── 100% traffic]    [Green v2 idle]
  [Blue v1 idle]                 [Green v2 ←── 100% traffic]  ← switch

Canary:
  [v1 ←── 95% traffic]    [v2 ←── 5% traffic]    ← monitor
  [v1 ←── 50% traffic]    [v2 ←── 50% traffic]    ← looks good
  [v1 ←── 0%  traffic]    [v2 ←── 100% traffic]   ← full rollout

Rolling:
  [v1] [v1] [v1] [v1]    ← start
  [v2] [v1] [v1] [v1]    ← replace one
  [v2] [v2] [v1] [v1]    ← replace next
  [v2] [v2] [v2] [v2]    ← done
```

**Kubernetes default** is Rolling Update. Blue-Green and Canary require service mesh (Istio) or ingress controller config.

---

### Q22. Feature flags and trunk-based development.

**Answer:**

**Feature flags** are runtime switches that enable/disable features without deploying new code.

```java
if (featureFlagService.isEnabled("new-checkout-flow", userId)) {
    return newCheckoutFlow(cart);
} else {
    return legacyCheckoutFlow(cart);
}
```

**Use cases:**
- **Gradual rollout** — enable for 5% of users, then 20%, then 100%
- **Kill switch** — disable a broken feature instantly without redeployment
- **A/B testing** — show different UIs to different user segments
- **Trunk-based development** — everyone commits to `main`; incomplete features are behind flags

**Tools:** LaunchDarkly, Unleash, AWS AppConfig, Flagsmith.

**Trunk-based development + feature flags:**
- No long-lived feature branches (no merge hell)
- All devs commit to `main` daily
- Incomplete features are behind flags (disabled in production)
- When ready → flip the flag → feature goes live

**Pitfall:** Feature flag debt. Old flags that are never cleaned up become dead code maze. Establish a process to remove flags after full rollout.

---

### Q23. Observability — the three pillars.

**Answer:**

Observability is the ability to understand the internal state of a system by examining its outputs.

| Pillar | What It Tells You | Tools |
|--------|-------------------|-------|
| **Metrics** | Quantitative measurements over time (CPU, latency, error rate) | Prometheus + Grafana, CloudWatch, Datadog |
| **Logs** | Discrete events with context (what happened) | ELK, CloudWatch Logs, Splunk |
| **Traces** | Request flow across services (where time was spent) | Jaeger, Zipkin, AWS X-Ray |

**How they complement each other:**
1. **Metrics** alert: _"Error rate spiked to 15% at 3:42 PM."_
2. **Logs** diagnose: _"NullPointerException in PaymentService.processRefund() for orderId=o-789."_
3. **Traces** pinpoint: _"The request spent 4.2s waiting for InventoryService, which was calling a slow DB query."_

**Spring Boot observability stack:**
```xml
<!-- Metrics → Prometheus -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>

<!-- Tracing → Zipkin -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>

<!-- Logs → stdout (collected by Fluentd/Filebeat) -->
<!-- Use Logback with JSON encoder -->
```

**RED method for service metrics:**
- **R**ate — requests per second
- **E**rrors — failed requests per second
- **D**uration — latency distribution (p50, p95, p99)

---

### Q24. Cloud security basics — IAM, security groups, encryption.

**Answer:**

**IAM (Identity and Access Management):**
- **Principle of least privilege** — grant only the minimum permissions needed
- **Users** — human identities with credentials
- **Roles** — assumed by services (e.g., EC2 instance role to access S3)
- **Policies** — JSON documents defining permissions

```json
{
  "Effect": "Allow",
  "Action": ["s3:GetObject"],
  "Resource": "arn:aws:s3:::my-bucket/reports/*"
}
```

**Never hardcode AWS credentials in Java code.** Use IAM roles + SDK default credential chain.

**Network security:**
- **Security Groups** — stateful firewall at instance level (allow inbound 443, deny everything else)
- **NACLs** — stateless firewall at subnet level
- **Private subnets** — databases and internal services should not be internet-accessible
- **VPC** — isolated virtual network

**Encryption:**
| Type | Protects Against | Implementation |
|------|-----------------|----------------|
| **In transit** | Eavesdropping, MITM | TLS/HTTPS, mTLS between services |
| **At rest** | Data theft from storage | AES-256, AWS KMS-managed keys |

**Java-specific security practices:**
- Use AWS SDK's default credential provider (reads from IAM role, env vars, etc.)
- Store secrets in AWS Secrets Manager or Vault — never in `application.properties`
- Enable TLS for all inter-service communication
- Scan dependencies for CVEs (Dependabot, Snyk, OWASP Dependency-Check)

---

### Q25. Cost optimization strategies in the cloud.

**Answer:**

| Strategy | Savings | Risk |
|----------|---------|------|
| **Right-sizing** | 30-50% | Under-provisioning → performance issues |
| **Reserved Instances** | Up to 72% | Commit to 1-3 years; inflexible |
| **Savings Plans** | Up to 72% | More flexible than RIs, still a commitment |
| **Spot Instances** | Up to 90% | Can be terminated with 2 min notice |
| **Auto-scaling** | Variable | Scale down too aggressively → user impact |
| **Turn off non-prod** | 65% (non-prod) | Forgetting to turn on before testing |

**Java-specific cost tips:**
- **Right-size JVM heap** — a 2GB heap on a 4GB instance leaves no room for metaspace, thread stacks, OS. Profile actual usage.
- **GraalVM native images** — lower memory footprint means smaller (cheaper) instances.
- **Connection pooling** — reuse DB connections (HikariCP) instead of creating new ones per request.
- **Caching** — add Redis/ElastiCache to reduce expensive DB calls.
- **Async processing** — use SQS/Kafka to defer work instead of scaling synchronous compute.

**Cost monitoring:** AWS Cost Explorer, budget alerts, tagging resources by team/project for accountability.

**The #1 rule:** "Cloud makes it easy to spend money. Set up billing alerts before you deploy anything."

---

## Part 2: Scenario-Based Q&A

---

### Scenario 1: "Your Spring Boot app takes 45 seconds to start on AWS Lambda."

**Problem:** Java + Spring Boot = heavy cold start. The JVM needs time to initialize, and Spring's classpath scanning and dependency injection add seconds.

**Solutions (from least to most effort):**

1. **Provisioned Concurrency** — keep warm instances ($$$ but zero effort).
2. **AWS SnapStart** — takes a snapshot of initialized JVM state after `init`. On cold start, restores from snapshot (~200ms). Enable with one config change:
   ```yaml
   # SAM template
   Properties:
     SnapStart:
       ApplyOn: PublishedVersions
   ```
   **Caveat:** Avoid caching time-sensitive values during init (connections, tokens). Use `CRaC` hooks to restore these.
3. **GraalVM Native Image** — AOT compile to a native binary. No JVM startup. ~50ms cold start. But: limited reflection support, Spring Native required, longer build times.
4. **Switch to lightweight framework** — Quarkus or Micronaut are designed for serverless. Quarkus cold start: ~1-2s (JVM mode), ~10ms (native mode).
5. **Evaluate if Lambda is the right fit** — if you need sub-200ms cold starts with full Spring Boot, consider ECS Fargate or EKS with minimum task count instead.

---

### Scenario 2: "Microservice A calls B calls C — one failure cascades everything."

**Problem:** Cascading failure. C goes down → B waits → B's thread pool fills up → B goes down → A goes down. Classic distributed system failure mode.

**Solution stack:**

```java
@CircuitBreaker(name = "serviceC", fallbackMethod = "fallbackC")
@Bulkhead(name = "serviceC", type = Bulkhead.Type.THREADPOOL)
@TimeLimiter(name = "serviceC")
@Retry(name = "serviceC")
public CompletionStage<Response> callServiceC(Request req) {
    return CompletableFuture.supplyAsync(() -> serviceCClient.call(req));
}
```

| Pattern | Purpose |
|---------|---------|
| **Circuit Breaker** | Stop calling C after N failures; fail fast with fallback |
| **Bulkhead** | Isolate thread pool for C calls; failure doesn't exhaust A's or B's threads |
| **Timeout** | Don't wait indefinitely; fail after 2 seconds |
| **Retry** | Retry transient failures (with exponential backoff + jitter) |
| **Fallback** | Return cached/default response when C is unavailable |

**Architecture-level fix:** Make the dependency on C **asynchronous** where possible. Instead of A→B→C synchronous chain, have B publish an event and C process it later.

---

### Scenario 3: "Your config file has production DB passwords committed to Git."

**Problem:** Secrets in source control = security breach waiting to happen. Anyone with repo access has production database credentials.

**Immediate response:**
1. **Rotate the compromised credentials immediately.**
2. Revoke the old password in the database.
3. Remove from Git history (not just current commit — use `git filter-branch` or BFG Repo-Cleaner).

**Permanent fix:**
```properties
# application.properties — reference external secret
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
```

**Secret management options:**
| Tool | Integration |
|------|------------|
| **HashiCorp Vault** | Spring Cloud Vault auto-injects secrets at startup |
| **AWS Secrets Manager** | SDK-based retrieval, auto-rotation support |
| **K8s Secrets** | Mounted as env vars or volume (but base64 ≠ encryption; use Sealed Secrets or external-secrets-operator) |

**Pre-commit hooks:** Use tools like `git-secrets` or `gitleaks` to prevent secrets from being committed in the first place.

---

### Scenario 4: "You need to trace a request across 8 microservices."

**Problem:** User reports an error. The request touched 8 services. Which one failed? Where was time spent?

**Solution: Distributed tracing with correlation IDs.**

```
Request → Gateway generates trace-id: "abc-123"
  → Service A (span 1, 50ms)
    → Service B (span 2, 120ms)
      → Service D (span 3, 800ms ← BOTTLENECK)
    → Service C (span 4, 30ms)
      → Service E (span 5, 20ms)
```

**Implementation:**
1. Add Micrometer Tracing + OpenTelemetry bridge to all services.
2. Trace context is automatically propagated via HTTP headers (`traceparent`).
3. All services export spans to a collector (Jaeger/Zipkin).
4. Search by trace ID in the UI to see the full request waterfall.

**Also add trace ID to logs:**
```
2026-04-01 10:15:30 [trace-id=abc-123] [span-id=span-3] ERROR PaymentService - Timeout calling Stripe API
```

Now you can correlate logs and traces: find the problematic trace, see which span failed, search logs by that trace ID for details.

---

### Scenario 5: "Your app works fine locally but fails in Kubernetes."

**Problem:** Classic dev/prod parity violation (12-Factor #10).

**Common causes and fixes:**

| Cause | Symptom | Fix |
|-------|---------|-----|
| **Hardcoded localhost** | `Connection refused` to localhost:5432 | Use env vars for all service URLs |
| **Missing env vars** | NPE or config errors | Define all config in ConfigMaps/Secrets |
| **File system dependency** | `FileNotFoundException` | Use object storage (S3) or volume mounts |
| **In-memory state** | Works with 1 pod, breaks with 2 | Externalize state to Redis/DB |
| **DNS resolution** | Can't find `payment-service` | Use K8s service names, check namespace |
| **Resource limits** | `OOMKilled` | Set proper memory limits; JVM heap < container memory |

**JVM + Kubernetes memory gotcha:**
```yaml
resources:
  limits:
    memory: "512Mi"
```
```bash
# JVM must know about container memory limits
java -XX:MaxRAMPercentage=75.0 -jar app.jar
```
Set `MaxRAMPercentage` to 75% of the container's memory limit, leaving room for metaspace, thread stacks, and native memory.

---

### Scenario 6: "Auto-scaling isn't triggering even though response time is slow."

**Problem:** You configured CPU-based auto-scaling, but the bottleneck is I/O (waiting on DB queries, external API calls), not CPU. CPU sits at 20% while p99 latency is 5 seconds.

**Root cause:** Wrong metric. CPU-based scaling doesn't detect I/O-bound bottlenecks.

**Fix: Use custom metrics.**
```yaml
# HPA with custom metric
metrics:
  - type: Pods
    pods:
      metric:
        name: http_request_duration_seconds_p99
      target:
        type: AverageValue
        averageValue: "500m"  # scale if p99 > 500ms
```

**Other metrics to consider:**
- Request queue depth / active connections
- Response time percentiles (p95, p99)
- Application-specific: pending orders, message backlog
- Thread pool utilization

**Also investigate:** Maybe scaling isn't the fix — maybe the slow DB query needs an index, or the external API call needs a cache.

---

### Scenario 7: "Your message consumer processes the same message twice."

**Problem:** At-least-once delivery means duplicates are guaranteed. Your consumer must be **idempotent**.

**Strategies:**

**1. Idempotency key in the database:**
```java
@Transactional
public void processOrder(OrderEvent event) {
    if (processedEventRepo.existsById(event.getEventId())) {
        log.warn("Duplicate event: {}", event.getEventId());
        return;
    }
    // Process business logic
    orderService.createOrder(event);
    processedEventRepo.save(new ProcessedEvent(event.getEventId()));
}
```

**2. Database unique constraint:**
```sql
-- If inserting duplicate, it fails with constraint violation → caught and ignored
ALTER TABLE payments ADD CONSTRAINT uk_idempotency_key UNIQUE (idempotency_key);
```

**3. Conditional writes (DynamoDB):**
```
PutItem with ConditionExpression: "attribute_not_exists(eventId)"
```

**Key principle:** Make every operation safe to execute multiple times with the same result. `INSERT IF NOT EXISTS`, not just `INSERT`.

---

### Scenario 8: "You deployed a bug and need to rollback instantly."

**Toolbox:**

| Strategy | Rollback Time | Pre-requisite |
|----------|--------------|---------------|
| **Blue-Green switch** | Seconds (swap target group) | Blue-Green setup, old version still running |
| **Feature flag toggle** | Seconds (disable the flag) | Feature behind a flag |
| **K8s rollback** | ~30 seconds (`kubectl rollout undo`) | Previous ReplicaSet still available |
| **Revert commit + redeploy** | 5-15 minutes (CI/CD pipeline) | Fast CI/CD pipeline |

**Kubernetes rollback:**
```bash
# Check rollout history
kubectl rollout history deployment/order-service

# Rollback to previous version
kubectl rollout undo deployment/order-service

# Rollback to specific revision
kubectl rollout undo deployment/order-service --to-revision=3
```

**Best practice:** Always have a rollback plan before you deploy. "What's the blast radius?" and "How do I undo this?" should be answered before clicking deploy.

---

### Scenario 9: "Your microservices have circular dependencies."

**Problem:** Service A calls Service B, and Service B calls Service A. Tight coupling, deployment ordering nightmares, cascading failures.

```
Order Service ←→ Payment Service  (circular!)
```

**Fix: Event-driven decoupling.**

```
Order Service ──(OrderPlaced)──→ Kafka ──→ Payment Service
Payment Service ──(PaymentCompleted)──→ Kafka ──→ Order Service
```

Now neither service directly calls the other. They communicate through events asynchronously.

**Other approaches:**
- **Extract shared logic** into a third service
- **Merge the services** — if they're this tightly coupled, maybe they should be one service
- **API composition** — introduce a BFF (Backend for Frontend) that orchestrates both

**Design principle:** Dependency graph should be a **DAG** (Directed Acyclic Graph). Circular dependencies signal incorrect service boundaries.

---

### Scenario 10: "Logs are scattered across 20 containers."

**Solution: Centralized logging pipeline.**

```
Container stdout → DaemonSet (Fluentd/Filebeat) → Elasticsearch → Kibana
```

**Step 1: Structured JSON logging in Spring Boot.**
```xml
<!-- logback-spring.xml -->
<appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
    <encoder class="net.logstash.logback.encoder.LogstashEncoder">
        <includeMdcKeyName>traceId</includeMdcKeyName>
        <includeMdcKeyName>spanId</includeMdcKeyName>
    </encoder>
</appender>
```

**Step 2: Deploy Fluentd as DaemonSet** (one per node, collects from all containers).

**Step 3: Query in Kibana:**
```
service: "order-service" AND level: "ERROR" AND traceId: "abc-123"
```

**Key rules:**
- Log to `stdout` only — never to files inside containers.
- Include trace ID, service name, and request context in every log entry.
- Use structured (JSON) format — makes Kibana queries possible.
- Set retention policies — don't store DEBUG logs for 90 days.

---

### Scenario 11: "Your cloud bill increased 300% this month."

**Investigation steps:**

1. **AWS Cost Explorer / Billing Dashboard** — identify which service caused the spike.
2. **Common culprits:**

| Cause | Symptom | Fix |
|-------|---------|-----|
| **Forgotten resources** | Dev environments left running over the weekend | Tag + auto-shutdown policies |
| **Data transfer costs** | Cross-region replication, NAT Gateway charges | Review architecture, use VPC endpoints |
| **Over-provisioned instances** | Running `m5.4xlarge` at 5% CPU | Right-size based on CloudWatch metrics |
| **Auto-scaling gone wrong** | Scaled to 100 instances and never scaled down | Check scale-down policies, cooldown periods |
| **Logging/monitoring volume** | CloudWatch Logs ingestion exploded | Reduce DEBUG logs in production, set log retention |
| **Unoptimized DB queries** | RDS instance scaled up to handle load | Fix the queries, add indexes, add caching |

3. **Preventive measures:**
   - Set billing alerts (e.g., alarm at 50%, 80%, 100% of monthly budget)
   - Tag all resources by team/project for accountability
   - Schedule non-production environments to shut down at night
   - Use Savings Plans or Reserved Instances for predictable workloads
   - Regular cost review meetings (monthly)

---

### Scenario 12: "Health check passes but the app is actually unhealthy."

**Problem:** Liveness probe returns 200 OK, but the app can't process requests (e.g., DB connection pool exhausted, downstream dependency down, thread pool full).

**Root cause:** Health check is too shallow — it only checks "is the process running" not "can I serve traffic."

**Fix: Deep health checks for readiness probe.**

```java
@Component
public class DatabaseHealthIndicator implements HealthIndicator {
    @Override
    public Health health() {
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return Health.up().build();
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
```

```properties
# Readiness probe checks everything that matters
management.endpoint.health.group.readiness.include=readinessState,db,redis,customDownstream

# Liveness probe stays shallow (only process health)
management.endpoint.health.group.liveness.include=livenessState
```

**Important separation:**
- **Liveness** = "Should Kubernetes restart my pod?" → Keep it simple.
- **Readiness** = "Should Kubernetes send me traffic?" → Check all critical dependencies.

If readiness fails, the pod stays alive but gets no traffic. This is the correct behavior — the pod might recover when the DB comes back.

---

### Scenario 13: "Service discovery intermittently fails."

**Problem:** Calls to other services randomly fail with `UnknownHostException` or connection refused — then work fine on retry.

**Common causes:**

| Cause | Fix |
|-------|-----|
| **DNS caching** | JVM caches DNS forever by default. Set `networkaddress.cache.ttl=30` in `java.security`. |
| **Stale Eureka registry** | Instance deregistered but client has cached list. Reduce `registryFetchIntervalSeconds`. |
| **K8s endpoint propagation delay** | New pod registered but kube-proxy hasn't updated iptables. Add readiness check to prevent premature registration. |
| **Client-side LB cache** | Spring Cloud LoadBalancer caches instances. Reduce cache TTL. |

**JVM DNS fix:**
```java
// In application startup or via JVM argument
java.security.Security.setProperty("networkaddress.cache.ttl", "30");
// Or via JVM flag: -Dsun.net.inetaddr.ttl=30
```

**Best practice:** Always use retry + circuit breaker in inter-service communication. Transient discovery failures should be handled gracefully.

---

### Scenario 14: "Your API Gateway is a single point of failure."

**Problem:** All traffic goes through one API Gateway instance. If it goes down, everything is unreachable.

**Solutions:**

1. **Multiple instances behind a load balancer:**
   ```
   DNS → NLB (Network Load Balancer) → [Gateway-1, Gateway-2, Gateway-3]
   ```

2. **Multi-AZ deployment** — run gateway instances in at least 2 availability zones.

3. **Multi-region with DNS failover** — Route53 health checks failover to a gateway in another region if the primary region is down.

4. **Managed API Gateway** — AWS API Gateway, Azure API Management are inherently redundant (multi-AZ by default).

5. **Service mesh alternative** — Istio/Linkerd handle routing at the sidecar level, eliminating the centralized gateway for east-west traffic. Keep the gateway only for north-south (external) traffic.

**Key insight:** Any centralized component is a potential SPOF. Either make it redundant or push its responsibility to the edges.

---

### Scenario 15: "Two services need to stay in sync but use different databases."

**Problem:** Order Service (Postgres) and Inventory Service (MongoDB) must reflect the same truth. Traditional distributed transactions (2PC) are fragile and slow.

**Solution: Saga pattern with eventual consistency.**

**Choreography-based Saga:**
```
Order Service                  Inventory Service
    │                                │
    ├── OrderCreated event ─────────→│
    │                                ├── Reserve inventory
    │                                ├── InventoryReserved event ──→
    │←── Confirm order ──────────────│
    │                                │
    │   (if inventory unavailable)   │
    │←── InventoryFailed event ──────│
    ├── Cancel order (compensate)    │
```

**Orchestration-based Saga:**
```
Saga Orchestrator
    ├── Step 1: Create Order (Order Service)
    ├── Step 2: Reserve Inventory (Inventory Service)
    ├── Step 3: Charge Payment (Payment Service)
    │
    └── On failure at Step 3:
        ├── Compensate Step 2: Release Inventory
        └── Compensate Step 1: Cancel Order
```

**Key principles:**
- Accept **eventual consistency** — the system will be consistent, just not immediately.
- Every action must have a **compensating action** (undo).
- Use unique IDs for idempotency — compensating actions may run multiple times.

---

### Scenario 16: "Your serverless function times out after 15 minutes."

**Problem:** AWS Lambda has a hard 15-minute execution limit. Your batch processing job takes 45 minutes.

**This is the wrong workload for Lambda.**

**Alternatives:**

| Workload Duration | Solution |
|-------------------|----------|
| < 15 minutes | Lambda (chunk the work) |
| 15 min – 12 hours | AWS Step Functions + Lambda (orchestrate smaller steps) |
| Long-running | ECS Fargate task, EKS batch job |
| Periodic heavy batch | AWS Batch (optimized for batch compute) |

**Step Functions approach:**
```
Start → Lambda: Fetch next batch (100 records)
      → Lambda: Process batch
      → Choice: More records?
        → Yes: Loop back to Fetch
        → No: Complete
```

Each Lambda invocation processes a small chunk within the time limit. Step Functions orchestrates the loop.

**General rule:** Lambda is for **event-driven, short-lived, stateless** functions. Not for batch processing, long-running computations, or anything needing persistent connections.

---

### Scenario 17: "Kubernetes pod keeps restarting."

**Diagnostic flow:**

```bash
# 1. Check pod status
kubectl get pods -n production

# 2. Describe for events
kubectl describe pod order-service-7d8f9 -n production

# 3. Check logs (including previous crashed instance)
kubectl logs order-service-7d8f9 -n production --previous
```

**Common causes:**

| Status | Cause | Fix |
|--------|-------|-----|
| **OOMKilled** | Container exceeded memory limit | Increase limit OR reduce JVM heap: `java -XX:MaxRAMPercentage=75.0` |
| **CrashLoopBackOff** | App crashes on startup repeatedly | Check logs (`--previous`), fix the startup error |
| **Liveness probe failure** | Probe fails → K8s restarts | Increase `initialDelaySeconds`, simplify probe |
| **Exit code 137** | OOM Kill (SIGKILL from kernel) | Same as OOMKilled — memory limit too low |
| **Exit code 143** | SIGTERM (graceful shutdown took too long) | Handle `SIGTERM` properly, increase `terminationGracePeriodSeconds` |

**Java-specific OOMKilled fix:**
```yaml
containers:
  - name: order-service
    resources:
      requests:
        memory: "512Mi"
      limits:
        memory: "768Mi"
    env:
      - name: JAVA_OPTS
        value: "-XX:MaxRAMPercentage=75.0 -XX:+UseG1GC"
```

75% of 768Mi = ~576MB for heap, leaving ~192MB for metaspace, thread stacks, native memory, and OS overhead.

---

### Scenario 18: "Your CI pipeline takes 45 minutes."

**Problem:** Slow CI means slow feedback. Developers stack changes, merge conflicts grow, bugs are found late.

**Optimization strategies:**

| Technique | Impact |
|-----------|--------|
| **Parallel test execution** | Run unit tests across multiple containers simultaneously |
| **Test splitting** | Divide tests into groups, run in parallel jobs |
| **Build caching** | Cache Maven/Gradle dependencies between runs (`~/.m2/repository`) |
| **Docker layer caching** | Multi-stage builds, cache dependency layers separately |
| **Selective testing** | Only run tests for changed modules (Gradle's `--tests`, monorepo tools) |
| **Skip redundant steps** | Don't rebuild Docker image if only docs changed (path filters) |
| **Smaller base images** | Alpine-based images download faster |
| **Move expensive tests** | Integration/E2E tests run post-merge, not on every PR |

**GitHub Actions example with caching:**
```yaml
- uses: actions/cache@v4
  with:
    path: ~/.m2/repository
    key: ${{ runner.os }}-maven-${{ hashFiles('**/pom.xml') }}
    restore-keys: ${{ runner.os }}-maven-

- name: Run tests in parallel
  run: mvn test -T 4  # 4 threads
```

**Target:** CI pipeline should ideally complete in **< 10 minutes** for fast feedback.

---

### Scenario 19: "Feature worked in staging but broke in production."

**Problem:** 12-Factor violation #10 — Dev/Prod Parity.

**Common causes:**

| Difference | Example | Fix |
|-----------|---------|-----|
| **Data volume** | Staging has 100 rows, prod has 10M rows → timeout | Test with production-like data volumes |
| **Config differences** | Different feature flags, different timeouts | Use same config mechanism, diff only secrets |
| **Infrastructure** | Staging is single-node, prod is multi-node | Mirror production topology in staging |
| **Dependencies** | Staging uses mock payment gateway, prod uses real | Use sandbox/test mode of real services, not mocks |
| **Traffic patterns** | Staging gets 1 RPS, prod gets 1000 RPS | Load test staging before promoting |

**Best practices:**
- **Docker** — same image runs in staging and production (only config differs)
- **Infrastructure as Code** — staging and production are defined by the same Terraform modules with different variables
- **Feature flags** — use the same flag configurations (just different ON/OFF states)
- **Data seeding** — staging should have representative production-scale data
- **Canary deploys** — even after staging passes, roll out to 5% of production traffic first

---

### Scenario 20: "Your monolith needs to be cloud-ready but you can't rewrite it."

**Solution: Strangler Fig pattern.**

Instead of a risky Big Bang rewrite, incrementally extract functionality from the monolith into new microservices.

```
Phase 1:
  Client → API Gateway → Monolith (handles everything)

Phase 2:
  Client → API Gateway → /orders → New Order Service
                       → /users  → Monolith (still handles users)
                       → /products → Monolith

Phase 3:
  Client → API Gateway → /orders → Order Service
                       → /users  → User Service (extracted)
                       → /products → Product Service (extracted)

Phase 4:
  Monolith is empty → decommission
```

**Steps:**
1. **Put an API Gateway in front of the monolith** — all traffic routes through it.
2. **Identify a bounded context** — pick a well-defined domain (e.g., notifications).
3. **Build the new service** — implement the same functionality as a microservice.
4. **Redirect traffic** — update the gateway to route that path to the new service.
5. **Remove old code** from the monolith.
6. **Repeat** for the next bounded context.

**Key principles:**
- Start with the **least coupled** module (easiest to extract).
- Use the **Branch by Abstraction** pattern — introduce an interface in the monolith, implement it in the new service.
- Run the monolith and new service **side by side** during migration.
- **Anti-corruption layer** — don't let the new service adopt the monolith's data model. Translate at the boundary.

**Practical tip:** Containerize the monolith first (even as a single container). This gets you CI/CD, environment parity, and infrastructure automation — all without rewriting a single line of business logic.

---

> _"Cloud is not a destination — it's an operating model. The engineer who understands both the theory and the failure modes will architect systems that survive contact with reality."_
