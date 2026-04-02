# Cloud & DevOps for Java Backend Engineers — Complete Interview Guide

> Covering AWS deployment (EC2, ECS, Lambda), Kubernetes fundamentals, CI/CD pipelines, Infrastructure as Code (Terraform), monitoring & observability, and a mini deployment guide — with 50+ interview Q&A and real-world scenarios.

---

## Table of Contents

- [Part 1 — Theory & Concept Questions](#part-1--theory--concept-questions)
  - [Section A: Cloud Fundamentals & AWS](#section-a-cloud-fundamentals--aws)
  - [Section B: Kubernetes for Java Engineers](#section-b-kubernetes-for-java-engineers)
  - [Section C: CI/CD Pipelines](#section-c-cicd-pipelines)
  - [Section D: Infrastructure as Code](#section-d-infrastructure-as-code)
  - [Section E: Monitoring & Observability](#section-e-monitoring--observability)
  - [Section F: Networking & Security in Cloud](#section-f-networking--security-in-cloud)
- [Part 2 — Scenario-Based Questions](#part-2--scenario-based-questions)
- [Mini Guide — Deploy a Spring Boot Microservice to Production](#mini-guide--deploy-a-spring-boot-microservice-to-production)

---

## Part 1 — Theory & Concept Questions

### Section A: Cloud Fundamentals & AWS

---

**Q1. What are the different cloud deployment models for a Java backend application?**

**Answer:**

| Model | Description | When to Use |
|---|---|---|
| **IaaS** (EC2, GCE) | You manage OS, JVM, app, networking | Full control needed, legacy migration |
| **PaaS** (Elastic Beanstalk, App Engine) | You manage code only | Quick deployment, less operational burden |
| **CaaS** (ECS, EKS, GKE) | You manage containers | Microservices, Docker-based apps |
| **FaaS** (Lambda, Cloud Functions) | You manage functions | Event-driven, sporadic workloads |

**Decision framework:**
```
Need full control over OS/network?     → EC2 (IaaS)
Microservices with Docker?             → ECS/EKS (CaaS)
Simple web app, minimal ops?           → Elastic Beanstalk (PaaS)
Event-driven, short-lived processing?  → Lambda (FaaS)
```

---

**Q2. Compare the AWS compute services for running Java applications.**

**Answer:**

| Service | What You Manage | Cold Start | Scaling | Cost Model | Best For |
|---|---|---|---|---|---|
| **EC2** | Everything (OS, JVM, deploy) | None (always running) | Manual / ASG | Per-hour | Predictable load, legacy |
| **ECS (Fargate)** | Container + task definition | 30-60s | Auto | Per vCPU-second | Microservices without managing servers |
| **ECS (EC2 launch)** | Container + EC2 fleet | None | ASG + service scaling | Per EC2 instance | Cost-optimized containers |
| **EKS** | K8s manifests + pods | None (pods pre-scheduled) | HPA + cluster autoscaler | EC2/Fargate + EKS fee | Complex microservices, multi-cloud |
| **Lambda** | Function code only | 5-15s (Java!) | Instant (1000 concurrent) | Per-invocation | Event-driven, low traffic APIs |
| **Elastic Beanstalk** | Application code/JAR | None | Auto | Per underlying EC2 | Quick deploy, minimal config |

**Interview insight:** Java Lambda cold starts are 5-15 seconds due to JVM startup + Spring context. Mitigations:
- **SnapStart** (AWS): Pre-initializes JVM snapshot → cold start drops to ~1s
- **GraalVM Native Image**: Sub-100ms cold start but limited reflection support
- **Provisioned Concurrency**: Keep N instances warm (costs more)

---

**Q3. What is AWS ECS and how does it work with Spring Boot?**

**Answer:**

ECS (Elastic Container Service) orchestrates Docker containers on AWS.

```
┌──────────────────────────────────────────────────┐
│                    ECS Cluster                    │
├──────────────────────────────────────────────────┤
│                                                   │
│  ┌─── Service: user-service ──────────────────┐  │
│  │  Task Definition:                           │  │
│  │    - Image: 123456.dkr.ecr.../user:1.0     │  │
│  │    - CPU: 512   Memory: 1024               │  │
│  │    - Port: 8080                             │  │
│  │    - Health check: /actuator/health         │  │
│  │                                             │  │
│  │  Running Tasks:                             │  │
│  │    [Task 1] ──→ Fargate container           │  │
│  │    [Task 2] ──→ Fargate container           │  │
│  │    [Task 3] ──→ Fargate container           │  │
│  └─────────────────────────────────────────────┘  │
│                                                   │
│  ALB ──→ Target Group ──→ Tasks (port 8080)       │
└──────────────────────────────────────────────────┘
```

**Key concepts:**
- **Task Definition** — Blueprint (like a `docker-compose` service): image, CPU, memory, ports, env vars
- **Task** — Running instance of a task definition (= running container)
- **Service** — Maintains desired count of tasks, handles rolling deploys, integrates with ALB
- **Cluster** — Logical grouping of services

**Fargate vs EC2 launch type:**
- **Fargate**: Serverless — no EC2 instances to manage. Pay per vCPU-second.
- **EC2**: You manage the EC2 fleet. Cheaper for steady-state workloads. Can use Spot instances.

---

**Q4. How does AWS Lambda work with Java? What are its limitations?**

**Answer:**

```java
public class OrderHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    
    private final ObjectMapper mapper = new ObjectMapper();
    private final OrderService orderService;
    
    public OrderHandler() {
        // Constructor runs during cold start (INIT phase)
        this.orderService = new OrderService(new DynamoDbOrderRepository());
    }
    
    @Override
    public APIGatewayProxyResponseEvent handleRequest(
            APIGatewayProxyRequestEvent event, Context context) {
        try {
            CreateOrderRequest request = mapper.readValue(event.getBody(), CreateOrderRequest.class);
            Order order = orderService.createOrder(request);
            
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(201)
                    .withBody(mapper.writeValueAsString(order));
        } catch (Exception e) {
            context.getLogger().log("Error: " + e.getMessage());
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(500)
                    .withBody("{\"error\":\"Internal error\"}");
        }
    }
}
```

**Limitations for Java:**

| Limitation | Impact | Mitigation |
|---|---|---|
| Cold start (5-15s) | Unacceptable for user-facing APIs | SnapStart, GraalVM native, provisioned concurrency |
| 15-minute max execution | Can't run long processes | Step Functions for workflows |
| 10 GB max memory | Limits large data processing | Use ECS for memory-heavy |
| No persistent local state | Can't maintain connections | DynamoDB, ElastiCache |
| 250 MB deployment package | Spring Boot fat JAR can exceed | Minimize dependencies, use layers |
| No WebSocket support | Can't do real-time comms | Use API Gateway WebSocket |

**SnapStart configuration:**
```yaml
# AWS SAM template
Resources:
  OrderFunction:
    Type: AWS::Serverless::Function
    Properties:
      Handler: com.example.OrderHandler::handleRequest
      Runtime: java21
      SnapStart:
        ApplyOn: PublishedVersions
      MemorySize: 512
```

---

**Q5. What is an Application Load Balancer (ALB) and how do you configure it for microservices?**

**Answer:**

An ALB distributes incoming traffic across multiple targets (EC2 instances, containers, Lambdas) based on request content.

```
                     ┌─────────────────┐
  Internet ──────────│       ALB       │
                     └────────┬────────┘
                              │
              ┌───────────────┼───────────────┐
              │               │               │
     /api/users/*      /api/orders/*     /api/payments/*
              │               │               │
    ┌─────────▼──┐   ┌───────▼────┐   ┌──────▼───────┐
    │ User TG    │   │ Order TG   │   │ Payment TG   │
    │ (3 tasks)  │   │ (3 tasks)  │   │ (2 tasks)    │
    └────────────┘   └────────────┘   └──────────────┘
```

**Key features used with Spring Boot:**
- **Path-based routing**: Route `/api/users/*` to user-service, `/api/orders/*` to order-service
- **Health checks**: ALB pings `/actuator/health` on each target
- **Sticky sessions**: Route same user to same instance (if needed)
- **SSL termination**: HTTPS at ALB, HTTP internally
- **Connection draining**: Wait for in-flight requests during deployment

---

**Q6. Explain AWS S3, SQS, and SNS — common services Java backends interact with.**

**Answer:**

| Service | Purpose | Java SDK Usage |
|---|---|---|
| **S3** | Object storage (files, images, backups) | Upload/download files, pre-signed URLs |
| **SQS** | Message queue (async processing) | Send/receive messages, dead-letter queues |
| **SNS** | Pub/sub notifications | Publish events, fan-out to multiple SQS queues |

**Spring Boot integration example with SQS:**

```java
@Configuration
public class SqsConfig {
    @Bean
    public SqsClient sqsClient() {
        return SqsClient.builder()
                .region(Region.US_EAST_1)
                .build();
    }
}

@Service
public class OrderEventPublisher {
    private final SqsClient sqsClient;
    private final String queueUrl;

    public void publishOrderCreated(Order order) {
        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(objectMapper.writeValueAsString(order))
                .messageGroupId(order.getCustomerId())  // FIFO queue
                .build());
    }
}
```

**Fan-out pattern (SNS → SQS):**
```
Order Created Event
       │
    ┌──▼──┐
    │ SNS │  (Topic: order-events)
    └──┬──┘
       │── SQS: inventory-queue   → Inventory Service
       │── SQS: notification-queue → Notification Service
       │── SQS: analytics-queue   → Analytics Service
```

---

### Section B: Kubernetes for Java Engineers

---

**Q7. Explain the core Kubernetes concepts a Java backend engineer needs to know.**

**Answer:**

| Concept | What It Is | Java Analogy |
|---|---|---|
| **Pod** | Smallest deployable unit (1+ containers) | JVM process |
| **Deployment** | Manages pod replicas, rolling updates | Service orchestrator |
| **Service** | Stable network endpoint for pods | Load balancer / DNS entry |
| **ConfigMap** | External configuration | `application.yml` externalized |
| **Secret** | Sensitive configuration | Encrypted passwords |
| **Ingress** | HTTP routing rules | API Gateway |
| **Namespace** | Logical isolation | Package/module |
| **PersistentVolumeClaim** | Storage request | Database file system |
| **HPA** | Auto-scaling based on metrics | Dynamic thread pool |

```
┌─ Kubernetes Cluster ─────────────────────────────┐
│                                                    │
│  Namespace: production                             │
│  ┌──────────────────────────────────────────────┐  │
│  │  Deployment: user-service (replicas: 3)      │  │
│  │    ┌─────┐  ┌─────┐  ┌─────┐                │  │
│  │    │Pod 1│  │Pod 2│  │Pod 3│                │  │
│  │    └──┬──┘  └──┬──┘  └──┬──┘                │  │
│  │       └────────┼────────┘                    │  │
│  │            ┌───▼───┐                         │  │
│  │            │Service│ (ClusterIP)             │  │
│  │            └───┬───┘                         │  │
│  │            ┌───▼───┐                         │  │
│  │            │Ingress│ → user.myapp.com        │  │
│  │            └───────┘                         │  │
│  └──────────────────────────────────────────────┘  │
└────────────────────────────────────────────────────┘
```

---

**Q8. Write a complete Kubernetes manifest for deploying a Spring Boot application.**

**Answer:**

```yaml
# deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: user-service
  namespace: production
  labels:
    app: user-service
    version: v1.2.0
spec:
  replicas: 3
  selector:
    matchLabels:
      app: user-service
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxUnavailable: 1
      maxSurge: 1
  template:
    metadata:
      labels:
        app: user-service
        version: v1.2.0
    spec:
      serviceAccountName: user-service-sa
      containers:
        - name: user-service
          image: 123456789.dkr.ecr.us-east-1.amazonaws.com/user-service:v1.2.0
          ports:
            - containerPort: 8080
              name: http
          
          # Resource management
          resources:
            requests:
              cpu: 500m
              memory: 512Mi
            limits:
              cpu: 1000m
              memory: 1Gi
          
          # Environment from ConfigMap and Secrets
          envFrom:
            - configMapRef:
                name: user-service-config
          env:
            - name: DB_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: user-service-secrets
                  key: db-password
            - name: JAVA_OPTS
              value: "-XX:MaxRAMPercentage=75.0 -XX:+UseContainerSupport"
          
          # Health probes
          startupProbe:
            httpGet:
              path: /actuator/health/liveness
              port: 8080
            failureThreshold: 30
            periodSeconds: 2
          livenessProbe:
            httpGet:
              path: /actuator/health/liveness
              port: 8080
            initialDelaySeconds: 0
            periodSeconds: 15
            timeoutSeconds: 5
            failureThreshold: 3
          readinessProbe:
            httpGet:
              path: /actuator/health/readiness
              port: 8080
            initialDelaySeconds: 0
            periodSeconds: 10
            timeoutSeconds: 5
            failureThreshold: 3
          
          # Graceful shutdown
          lifecycle:
            preStop:
              exec:
                command: ["sh", "-c", "sleep 5"]
      
      terminationGracePeriodSeconds: 60

---
# service.yaml
apiVersion: v1
kind: Service
metadata:
  name: user-service
  namespace: production
spec:
  selector:
    app: user-service
  ports:
    - port: 80
      targetPort: 8080
      protocol: TCP
  type: ClusterIP

---
# configmap.yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: user-service-config
  namespace: production
data:
  SPRING_PROFILES_ACTIVE: "prod"
  SPRING_DATASOURCE_URL: "jdbc:postgresql://postgres-service:5432/userdb"
  SERVER_PORT: "8080"

---
# hpa.yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: user-service-hpa
  namespace: production
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: user-service
  minReplicas: 3
  maxReplicas: 10
  metrics:
    - type: Resource
      resource:
        name: cpu
        target:
          type: Utilization
          averageUtilization: 70
    - type: Resource
      resource:
        name: memory
        target:
          type: Utilization
          averageUtilization: 80
```

**Key decisions explained:**

| Decision | Why |
|---|---|
| `startupProbe` | Allows up to 60s (30×2s) for JVM + Spring Boot initialization |
| `preStop` sleep 5 | Gives load balancer time to remove pod from rotation |
| `requests` vs `limits` | Requests = guaranteed minimum; limits = maximum allowed |
| `RollingUpdate` | Zero-downtime deployments |
| HPA on CPU + Memory | Scale based on actual resource pressure |

---

**Q9. Explain Kubernetes health probes — liveness, readiness, startup. Why do Java apps need all three?**

**Answer:**

| Probe | Question It Answers | Action on Failure | Java Relevance |
|---|---|---|---|
| **Startup** | "Has the app finished starting?" | Keep waiting (don't kill) | JVM + Spring Boot takes 15-60s to start |
| **Liveness** | "Is the app alive or deadlocked?" | **Restart the pod** | Detect JVM deadlock, OOM, hung threads |
| **Readiness** | "Can the app handle requests?" | **Remove from Service** (stop traffic) | DB connection lost, dependent service down |

**Why Java needs all three:**

Without `startupProbe`, the `livenessProbe` starts checking immediately. If `initialDelaySeconds` is too short:
```
Pod starts → livenessProbe fires at t=10s → Spring Boot still initializing → probe fails 3 times → K8s RESTARTS → infinite loop
```

**Spring Boot Actuator probes:**
```yaml
management:
  endpoint:
    health:
      probes:
        enabled: true
      group:
        liveness:
          include: livenessState
        readiness:
          include: readinessState, db, redis
```

- `/actuator/health/liveness` — Only checks JVM is alive (fast, lightweight)
- `/actuator/health/readiness` — Also checks DB, Redis, Kafka connections

**Critical pattern:** Liveness should NEVER check external dependencies. If the database is down, restarting your Java pod won't fix it — it just thrashes.

---

**Q10. How does Kubernetes handle rolling updates for a Spring Boot deployment?**

**Answer:**

```yaml
strategy:
  type: RollingUpdate
  rollingUpdate:
    maxUnavailable: 1    # At most 1 pod down during update
    maxSurge: 1           # At most 1 extra pod during update
```

**Timeline (3 replicas, updating v1 → v2):**

```
Step 1: [v1] [v1] [v1]           # Initial state
Step 2: [v1] [v1] [v1] [v2]     # New pod created (maxSurge=1)
Step 3: [v1] [v1] [v2✓] [v2]    # v2 passes readiness → one v1 terminated
Step 4: [v1] [v2✓] [v2✓]        # Another v2 ready, remove v1
Step 5: [v2✓] [v2✓] [v2✓]       # All updated, zero downtime
```

**For Java apps, add `preStop` hook:**
```yaml
lifecycle:
  preStop:
    exec:
      command: ["sh", "-c", "sleep 5"]
```

Why: When K8s marks a pod for termination, it simultaneously:
1. Sends SIGTERM to the container
2. Removes the pod from Service endpoints

But endpoint removal takes a few seconds to propagate. During that window, traffic might still route to the terminating pod. The `sleep 5` ensures the pod keeps running until endpoints are updated.

Combined with Spring Boot's `server.shutdown=graceful`, in-flight requests complete safely.

---

**Q11. What are Kubernetes ConfigMaps and Secrets? How does Spring Boot consume them?**

**Answer:**

**ConfigMap** — Non-sensitive configuration:
```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: app-config
data:
  SPRING_PROFILES_ACTIVE: "prod"
  APP_FEATURE_FLAGS: '{"newUI": true, "beta": false}'
  application-prod.yml: |
    server:
      port: 8080
    logging:
      level:
        root: INFO
        com.myapp: DEBUG
```

**Secret** — Sensitive data (base64-encoded, encrypted at rest):
```yaml
apiVersion: v1
kind: Secret
metadata:
  name: app-secrets
type: Opaque
data:
  db-password: cGFzc3dvcmQxMjM=    # base64 encoded
  jwt-secret: bXktand0LXNlY3JldA==
```

**Consumption patterns:**
```yaml
# As environment variables
env:
  - name: DB_PASSWORD
    valueFrom:
      secretKeyRef:
        name: app-secrets
        key: db-password

# As mounted files
volumeMounts:
  - name: config-volume
    mountPath: /app/config
volumes:
  - name: config-volume
    configMap:
      name: app-config
      items:
        - key: application-prod.yml
          path: application-prod.yml
```

Spring Boot automatically picks up config from mounted `/app/config/application-prod.yml`.

---

### Section C: CI/CD Pipelines

---

**Q12. Design a CI/CD pipeline for a Java Spring Boot microservice.**

**Answer:**

```
┌──────────┐     ┌──────────┐     ┌──────────┐     ┌──────────┐     ┌──────────┐
│  Commit  │────▶│  Build   │────▶│  Test    │────▶│  Deploy  │────▶│  Verify  │
│  & Push  │     │  & Scan  │     │  Gates   │     │  Stage   │     │  & Prod  │
└──────────┘     └──────────┘     └──────────┘     └──────────┘     └──────────┘
```

**GitHub Actions example:**

```yaml
name: CI/CD Pipeline

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

env:
  ECR_REGISTRY: 123456789.dkr.ecr.us-east-1.amazonaws.com
  IMAGE_NAME: user-service

jobs:
  # --- Stage 1: Build & Unit Test ---
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      
      - name: Build & Unit Test
        run: mvn verify -B
      
      - name: Upload coverage report
        uses: actions/upload-artifact@v4
        with:
          name: coverage
          path: target/site/jacoco/

  # --- Stage 2: Code Quality ---
  quality:
    needs: build
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      
      - name: SonarQube Analysis
        run: mvn sonar:sonar -Dsonar.host.url=${{ secrets.SONAR_URL }}
      
      - name: OWASP Dependency Check
        run: mvn org.owasp:dependency-check-maven:check

  # --- Stage 3: Integration Tests ---
  integration-test:
    needs: build
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      
      - name: Integration Tests (Testcontainers)
        run: mvn verify -Pintegration-tests -B

  # --- Stage 4: Build & Push Docker Image ---
  docker:
    needs: [quality, integration-test]
    runs-on: ubuntu-latest
    outputs:
      image-tag: ${{ steps.meta.outputs.version }}
    steps:
      - uses: actions/checkout@v4
      
      - name: Configure AWS credentials
        uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: ${{ secrets.AWS_ROLE_ARN }}
          aws-region: us-east-1
      
      - name: Login to ECR
        uses: aws-actions/amazon-ecr-login@v2
      
      - name: Build & Push
        run: |
          IMAGE_TAG=${GITHUB_SHA::8}
          docker build -t $ECR_REGISTRY/$IMAGE_NAME:$IMAGE_TAG .
          docker push $ECR_REGISTRY/$IMAGE_NAME:$IMAGE_TAG

  # --- Stage 5: Deploy to Staging ---
  deploy-staging:
    needs: docker
    runs-on: ubuntu-latest
    environment: staging
    steps:
      - name: Deploy to ECS Staging
        run: |
          aws ecs update-service \
            --cluster staging \
            --service user-service \
            --force-new-deployment

  # --- Stage 6: Deploy to Production (manual approval) ---
  deploy-prod:
    needs: deploy-staging
    runs-on: ubuntu-latest
    environment: production    # Requires manual approval
    if: github.ref == 'refs/heads/main'
    steps:
      - name: Deploy to ECS Production
        run: |
          aws ecs update-service \
            --cluster production \
            --service user-service \
            --force-new-deployment
```

---

**Q13. What is the difference between Continuous Integration, Continuous Delivery, and Continuous Deployment?**

**Answer:**

| Concept | Pipeline Ends At | Human Approval? |
|---|---|---|
| **Continuous Integration (CI)** | Build + Test pass → artifact created | N/A — just build |
| **Continuous Delivery (CD)** | Ready to deploy to production | **Yes** — manual trigger |
| **Continuous Deployment (CD)** | Automatically deployed to production | **No** — fully automated |

```
CI:       Code → Build → Test → Artifact ✓
Delivery: Code → Build → Test → Staging → [Manual Approval] → Production
Deploy:   Code → Build → Test → Staging → Production (automatic)
```

Most enterprise Java teams use **Continuous Delivery** — automated pipeline up to staging, with a manual approval gate before production.

---

**Q14. How do you manage database migrations in CI/CD pipelines?**

**Answer:**

**Tool: Flyway (most popular for Java/Spring Boot)**

```
src/main/resources/db/migration/
├── V1__create_users_table.sql
├── V2__add_email_column.sql
├── V3__create_orders_table.sql
├── V4__add_indexes.sql
```

**Integration with CI/CD:**

```yaml
# In Spring Boot application.yml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
    validate-on-migrate: true
```

**Pipeline strategy:**
```
1. CI: Run Flyway validate (check migration files are valid)
2. Staging: Deploy app → Flyway migrates staging DB automatically
3. Smoke test staging
4. Production: Deploy app → Flyway migrates prod DB automatically
```

**Rules for safe migrations:**
- **Never** rename or delete a column directly — add new, migrate data, then drop old
- Each migration is **immutable** — never edit a migration that's been applied
- Backward-compatible changes only (old code + new schema must work during rolling deploy)
- Test rollback plan for every migration

---

**Q15. What branching strategy works best for CI/CD with microservices?**

**Answer:**

**Trunk-Based Development** (recommended for microservices):

```
main ──●──●──●──●──●──●──●──●──●──→  (always deployable)
        \   /     \   /
    feature/auth  feature/orders
    (short-lived: 1-2 days max)
```

| Strategy | Pros | Cons | Best For |
|---|---|---|---|
| **Trunk-Based** | Fast CI/CD, small changes | Requires feature flags | Microservices, experienced teams |
| **GitHub Flow** | Simple (main + feature branches) | Manual merge | Small-medium teams |
| **GitFlow** | Structured releases | Complex, slow releases | Monoliths, release trains |

**Feature flags for trunk-based:**
```java
@RestController
public class OrderController {
    
    @Value("${feature.new-checkout:false}")
    private boolean newCheckoutEnabled;
    
    @PostMapping("/checkout")
    public ResponseEntity<?> checkout(@RequestBody CheckoutRequest request) {
        if (newCheckoutEnabled) {
            return newCheckoutService.process(request);
        }
        return legacyCheckoutService.process(request);
    }
}
```

---

### Section D: Infrastructure as Code

---

**Q16. What is Infrastructure as Code (IaC) and why should Java engineers understand it?**

**Answer:**

IaC manages infrastructure (servers, databases, networks) through code files rather than manual configuration.

**Why Java engineers need IaC knowledge:**

| Old Way | IaC Way |
|---|---|
| "Can someone from ops provision a DB?" | PR with Terraform code → auto-provision |
| "Why does staging differ from production?" | Same code deploys both environments |
| "Who changed the security group?" | Git blame shows exactly who and when |
| "How do I recreate this environment?" | `terraform apply` |

---

**Q17. Write Terraform code to deploy a Spring Boot app on ECS Fargate.**

**Answer:**

```hcl
# ---- ECS Cluster ----
resource "aws_ecs_cluster" "main" {
  name = "production-cluster"

  setting {
    name  = "containerInsights"
    value = "enabled"
  }
}

# ---- Task Definition ----
resource "aws_ecs_task_definition" "user_service" {
  family                   = "user-service"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = 512
  memory                   = 1024
  execution_role_arn       = aws_iam_role.ecs_execution.arn
  task_role_arn            = aws_iam_role.ecs_task.arn

  container_definitions = jsonencode([
    {
      name      = "user-service"
      image     = "${var.ecr_registry}/user-service:${var.image_tag}"
      essential = true
      
      portMappings = [
        {
          containerPort = 8080
          protocol      = "tcp"
        }
      ]

      environment = [
        { name = "SPRING_PROFILES_ACTIVE", value = "prod" },
        { name = "JAVA_OPTS", value = "-XX:MaxRAMPercentage=75.0" }
      ]

      secrets = [
        {
          name      = "DB_PASSWORD"
          valueFrom = aws_secretsmanager_secret.db_password.arn
        }
      ]

      healthCheck = {
        command     = ["CMD-SHELL", "curl -f http://localhost:8080/actuator/health || exit 1"]
        interval    = 15
        timeout     = 5
        retries     = 3
        startPeriod = 60
      }

      logConfiguration = {
        logDriver = "awslogs"
        options = {
          "awslogs-group"         = "/ecs/user-service"
          "awslogs-region"        = var.aws_region
          "awslogs-stream-prefix" = "ecs"
        }
      }
    }
  ])
}

# ---- ECS Service ----
resource "aws_ecs_service" "user_service" {
  name            = "user-service"
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.user_service.arn
  desired_count   = 3
  launch_type     = "FARGATE"

  network_configuration {
    subnets         = var.private_subnet_ids
    security_groups = [aws_security_group.ecs_service.id]
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.user_service.arn
    container_name   = "user-service"
    container_port   = 8080
  }

  deployment_configuration {
    maximum_percent         = 200
    minimum_healthy_percent = 100
  }
}

# ---- Auto Scaling ----
resource "aws_appautoscaling_target" "user_service" {
  max_capacity       = 10
  min_capacity       = 3
  resource_id        = "service/${aws_ecs_cluster.main.name}/${aws_ecs_service.user_service.name}"
  scalable_dimension = "ecs:service:DesiredCount"
  service_namespace  = "ecs"
}

resource "aws_appautoscaling_policy" "cpu" {
  name               = "cpu-auto-scaling"
  policy_type        = "TargetTrackingScaling"
  resource_id        = aws_appautoscaling_target.user_service.resource_id
  scalable_dimension = aws_appautoscaling_target.user_service.scalable_dimension
  service_namespace  = aws_appautoscaling_target.user_service.service_namespace

  target_tracking_scaling_policy_configuration {
    predefined_metric_specification {
      predefined_metric_type = "ECSServiceAverageCPUUtilization"
    }
    target_value = 70.0
  }
}
```

---

**Q18. Compare Terraform, CloudFormation, and Pulumi.**

**Answer:**

| Aspect | Terraform | CloudFormation | Pulumi |
|---|---|---|---|
| Language | HCL (declarative) | JSON/YAML (declarative) | Java, Python, TypeScript (imperative) |
| Cloud support | Multi-cloud | AWS only | Multi-cloud |
| State management | Local / remote (S3) | Managed by AWS | Managed / self-hosted |
| Learning curve | Medium | Low (for AWS users) | Low (use existing language) |
| Pros | Industry standard, huge ecosystem | Native AWS, no state mgmt | Familiar languages, strong typing |
| Cons | HCL is another language to learn | AWS lock-in | Smaller community |

**For Java engineers:** Pulumi lets you write infrastructure in Java:
```java
var cluster = new Cluster("prod-cluster");
var service = new FargateService("user-service",
    FargateServiceArgs.builder()
        .cluster(cluster.arn())
        .desiredCount(3)
        .taskDefinitionArgs(/* ... */)
        .build());
```

---

### Section E: Monitoring & Observability

---

**Q19. What are the three pillars of observability? How do they apply to Java microservices?**

**Answer:**

| Pillar | What | Java Tools | Purpose |
|---|---|---|---|
| **Logs** | Timestamped event records | SLF4J + Logback, ELK Stack | Debug specific issues, audit trail |
| **Metrics** | Numeric measurements over time | Micrometer + Prometheus | Trends, alerting, dashboards |
| **Traces** | Request path across services | OpenTelemetry, Zipkin, Jaeger | Latency analysis, dependency mapping |

```
User Request → API Gateway → User Service → Order Service → Payment Service
                    │              │               │
                    ▼              ▼               ▼
              [Trace ID: abc-123 spans across all services]
              [Metrics: latency, error rate, throughput per service]
              [Logs: structured JSON with trace ID for correlation]
```

**Spring Boot integration:**
```xml
<!-- Metrics (Prometheus) -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>

<!-- Tracing (OpenTelemetry) -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-otel</artifactId>
</dependency>
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-exporter-otlp</artifactId>
</dependency>
```

---

**Q20. How do you set up Prometheus + Grafana monitoring for Spring Boot?**

**Answer:**

**Step 1 — Expose metrics from Spring Boot:**
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health, info, prometheus, metrics
  metrics:
    tags:
      application: user-service
    distribution:
      percentiles-histogram:
        http.server.requests: true
```

This exposes `/actuator/prometheus` with all metrics in Prometheus format.

**Step 2 — Prometheus scrape config:**
```yaml
# prometheus.yml
scrape_configs:
  - job_name: 'spring-boot-apps'
    metrics_path: '/actuator/prometheus'
    scrape_interval: 15s
    kubernetes_sd_configs:
      - role: pod
    relabel_configs:
      - source_labels: [__meta_kubernetes_pod_annotation_prometheus_io_scrape]
        action: keep
        regex: true
```

**Step 3 — Key metrics to monitor:**

| Metric | PromQL | Alert Threshold |
|---|---|---|
| Request rate | `rate(http_server_requests_seconds_count[5m])` | Anomaly detection |
| Error rate | `rate(http_server_requests_seconds_count{status=~"5.."}[5m])` | > 1% |
| P99 latency | `histogram_quantile(0.99, rate(http_server_requests_seconds_bucket[5m]))` | > 2s |
| JVM heap usage | `jvm_memory_used_bytes{area="heap"}` | > 85% of max |
| GC pause time | `rate(jvm_gc_pause_seconds_sum[5m])` | > 500ms/min |
| Active threads | `jvm_threads_live_threads` | > 300 |
| DB connection pool | `hikaricp_connections_active` | > 80% of max |

**Step 4 — Custom business metrics:**
```java
@Service
public class OrderService {
    private final Counter orderCounter;
    private final Timer orderProcessingTimer;

    public OrderService(MeterRegistry meterRegistry) {
        this.orderCounter = meterRegistry.counter("orders.created", "type", "standard");
        this.orderProcessingTimer = meterRegistry.timer("orders.processing.time");
    }

    public Order createOrder(CreateOrderRequest request) {
        return orderProcessingTimer.record(() -> {
            Order order = processOrder(request);
            orderCounter.increment();
            return order;
        });
    }
}
```

---

**Q21. What is distributed tracing and how do you implement it in Spring Boot microservices?**

**Answer:**

Distributed tracing tracks a single request as it flows through multiple microservices.

```
Trace ID: abc-123
├─ Span 1: API Gateway (2ms)
│  └─ Span 2: User Service (15ms)
│     ├─ Span 3: PostgreSQL query (5ms)
│     └─ Span 4: Order Service (HTTP call) (45ms)
│        ├─ Span 5: Redis cache lookup (1ms) — MISS
│        └─ Span 6: MongoDB query (12ms)
```

**Spring Boot 3 + Micrometer Tracing:**

```yaml
# application.yml
management:
  tracing:
    sampling:
      probability: 1.0    # Sample 100% in dev, 10% in prod
  otlp:
    tracing:
      endpoint: http://jaeger:4318/v1/traces
```

Trace context is automatically propagated through:
- HTTP headers (W3C Trace Context / B3)
- Kafka message headers
- Spring `RestClient`, `WebClient`, `RestTemplate` (auto-instrumented)

**Structured logging with trace ID:**
```xml
<!-- logback-spring.xml -->
<encoder class="net.logstash.logback.encoder.LogstashEncoder">
    <provider class="net.logstash.logback.composite.logback.StackTraceJsonProvider"/>
</encoder>
```

Every log line now includes `traceId` and `spanId`:
```json
{
  "timestamp": "2026-04-02T10:30:45.123Z",
  "level": "INFO",
  "message": "Order created: ORD-001",
  "traceId": "abc123def456",
  "spanId": "789ghi",
  "service": "order-service"
}
```

Now you can search all logs across all services for a single request using the trace ID.

---

**Q22. How do you set up alerting for a Java microservice in production?**

**Answer:**

**Alert categories for Java backend:**

| Category | Metric | Threshold | Severity |
|---|---|---|---|
| Availability | Error rate (5xx) | > 1% for 5 min | Critical |
| Latency | P99 response time | > 2s for 5 min | Warning |
| Saturation | CPU usage | > 85% for 10 min | Warning |
| Saturation | Heap usage | > 90% for 5 min | Critical |
| Saturation | DB connection pool | > 80% active for 5 min | Warning |
| Errors | GC pause | > 1s | Warning |
| Business | Order creation rate | < 50% of normal | Critical |

**Prometheus alerting rules:**
```yaml
groups:
  - name: spring-boot-alerts
    rules:
      - alert: HighErrorRate
        expr: |
          rate(http_server_requests_seconds_count{status=~"5.."}[5m])
          / rate(http_server_requests_seconds_count[5m]) > 0.01
        for: 5m
        labels:
          severity: critical
        annotations:
          summary: "High error rate on {{ $labels.application }}"
          description: "Error rate is {{ $value | humanizePercentage }}"

      - alert: HighHeapUsage
        expr: |
          jvm_memory_used_bytes{area="heap"}
          / jvm_memory_max_bytes{area="heap"} > 0.9
        for: 5m
        labels:
          severity: critical
        annotations:
          summary: "JVM heap usage above 90% on {{ $labels.application }}"
```

---

### Section F: Networking & Security in Cloud

---

**Q23. Explain VPCs, subnets, and security groups for a Java microservice deployment.**

**Answer:**

```
┌─ VPC (10.0.0.0/16) ─────────────────────────────────────┐
│                                                           │
│  ┌─ Public Subnet (10.0.1.0/24) ──────────────────────┐  │
│  │  ALB (Application Load Balancer)                     │  │
│  │  NAT Gateway                                         │  │
│  └──────────────────────────────────────────────────────┘  │
│                                                           │
│  ┌─ Private Subnet (10.0.10.0/24) ─────────────────────┐  │
│  │  ECS Tasks / EC2 instances (Spring Boot apps)        │  │
│  │  Security Group: allow 8080 from ALB only            │  │
│  └──────────────────────────────────────────────────────┘  │
│                                                           │
│  ┌─ Private Subnet (10.0.20.0/24) ─────────────────────┐  │
│  │  RDS PostgreSQL                                      │  │
│  │  ElastiCache Redis                                   │  │
│  │  Security Group: allow 5432/6379 from app subnet     │  │
│  └──────────────────────────────────────────────────────┘  │
└───────────────────────────────────────────────────────────┘
```

| Concept | Purpose |
|---|---|
| **VPC** | Isolated virtual network — your private cloud |
| **Public subnet** | Has internet access (via Internet Gateway) |
| **Private subnet** | No direct internet access — uses NAT Gateway for outbound |
| **Security Group** | Instance-level firewall (stateful) |
| **NACL** | Subnet-level firewall (stateless) |
| **NAT Gateway** | Allows private instances to reach internet (for pulling Docker images, etc.) |

**Rule of thumb:** Application servers and databases go in **private subnets**. Only load balancers go in **public subnets**.

---

**Q24. How do you manage secrets in a cloud deployment? Compare approaches.**

**Answer:**

| Approach | Security Level | Complexity | Cost |
|---|---|---|---|
| Environment variables | Low — visible in `docker inspect`, process listing | Low | Free |
| Docker/K8s Secrets | Medium — base64 encoded (not encrypted in K8s by default) | Medium | Free |
| AWS Secrets Manager | High — encrypted, rotation, audit trail | Low | ~$0.40/secret/month |
| HashiCorp Vault | Highest — dynamic secrets, fine-grained ACL | High | Free (open) / Paid (enterprise) |
| AWS SSM Parameter Store | Medium-High — encrypted, versioned | Low | Free (standard) |

**Spring Boot + AWS Secrets Manager:**
```yaml
# bootstrap.yml
spring:
  config:
    import: aws-secretsmanager:/prod/user-service
```

```java
// Secret auto-mapped to Spring properties
@Value("${db.password}")   // From Secrets Manager key "db.password"
private String dbPassword;
```

**Best practice hierarchy:**
1. **Development:** `.env` files (git-ignored) or Docker Compose secrets
2. **CI/CD:** GitHub Secrets → injected as environment variables
3. **Production:** AWS Secrets Manager or Vault → fetched at runtime

---

**Q25. What is a Service Mesh? When does a Java team need one?**

**Answer:**

A service mesh is an infrastructure layer that handles service-to-service communication — routing, load balancing, retries, circuit breaking, mTLS, observability — **without changing application code**.

```
Without Service Mesh:              With Service Mesh (Istio):
┌───────────┐                      ┌───────────┬─────────┐
│ App Code  │                      │ App Code  │ Envoy   │ (sidecar proxy)
│ + retries │                      │ (simple)  │ Proxy   │
│ + circuit │                      └───────────┴────┬────┘
│   breaker │                                       │
│ + mTLS    │                           ┌───────────▼─────────┐
│ + tracing │                           │  Istio Control Plane │
└───────────┘                           │  (routing, mTLS,     │
                                        │   observability)     │
                                        └──────────────────────┘
```

**When you need it:**
- **> 10 microservices** — manual configuration becomes unmanageable
- **Strict security requirements** — need mTLS between all services
- **Advanced traffic management** — canary deploys, A/B testing, traffic mirroring
- **Multi-language services** — can't embed libraries in every language

**When you DON'T need it:**
- < 5 services — Spring Cloud (Resilience4j, Eureka) suffices
- Simple monolith or modular monolith
- Team doesn't have Kubernetes expertise

---

## Part 2 — Scenario-Based Questions

---

**Scenario 1: Your Spring Boot app runs fine locally but returns 502 Bad Gateway in AWS behind an ALB. How do you troubleshoot?**

**Answer:**

**Systematic diagnosis:**

```
Step 1: Check ALB target group health
  aws elbv2 describe-target-health --target-group-arn <arn>
  → If targets are "unhealthy", the ALB can't route to them → 502

Step 2: Verify health check configuration
  - Path: /actuator/health (does it exist? Is Actuator configured?)
  - Port: Does it match the container port?
  - Timeout: Is it longer than the app takes to respond?
  - Healthy threshold: Not too aggressive?

Step 3: Check security groups
  - ALB SG → allows inbound 80/443 from internet
  - App SG → allows inbound 8080 from ALB SG
  (Most common issue: app SG doesn't allow traffic from ALB)

Step 4: Check app logs
  docker logs <container> OR CloudWatch Logs
  → Is Spring Boot actually starting? Port binding correct?

Step 5: Check networking
  - Is the app in the correct subnet?
  - Is the subnet associated with the ALB target group?
  - Can the ALB reach the app's private IP?
```

**Most common causes:**
1. Security group misconfiguration (80% of cases)
2. Health check path mismatch
3. App listening on wrong port
4. App hasn't fully started when health check runs

---

**Scenario 2: Your ECS service deploys a new version, but all tasks keep failing and restarting. How do you investigate?**

**Answer:**

```bash
# 1. Check task status and stop reasons
aws ecs describe-tasks --cluster prod --tasks <task-id>
# Look for "stoppedReason" — common: "Essential container exited", "OutOfMemory"

# 2. Check CloudWatch logs
aws logs get-log-events --log-group-name /ecs/user-service --limit 100

# 3. Check if it's a health check issue
# New version might take longer to start → health check fails → ECS restarts

# 4. Check resource limits
# Task memory: 512MB but Spring Boot needs 768MB → OOMKilled

# 5. Rollback immediately
aws ecs update-service --cluster prod --service user-service \
  --task-definition user-service:PREVIOUS_VERSION
```

**Prevention strategies:**
- **Circuit breaker deployment:** ECS stops deploying if new tasks keep failing
- **Deployment alarms:** CloudWatch alarm triggers rollback on high error rate
- **Blue/green deployment:** Route traffic to new version only after it's fully healthy

```json
// ECS deployment circuit breaker
"deploymentConfiguration": {
  "deploymentCircuitBreaker": {
    "enable": true,
    "rollback": true
  }
}
```

---

**Scenario 3: Your CI pipeline takes 15 minutes. How do you reduce it to under 5 minutes?**

**Answer:**

| Optimization | Time Saved | Implementation |
|---|---|---|
| **Cache Maven dependencies** | 2-4 min | `actions/setup-java` with `cache: 'maven'` |
| **Parallel test execution** | 3-5 min | `maven-surefire-plugin` with `forkCount=2C` |
| **Skip unchanged modules** | 1-3 min | `mvn -pl :changed-module -am` |
| **Docker layer caching** | 1-3 min | BuildKit cache mount, `--cache-from` |
| **Parallel pipeline stages** | 2-4 min | Run lint, unit tests, security scan in parallel |
| **Thin test suites** | 1-2 min | Separate unit tests (fast) from integration (slower) |

```yaml
# Parallel stages in GitHub Actions
jobs:
  unit-test:
    runs-on: ubuntu-latest
    # ...
  
  lint:
    runs-on: ubuntu-latest    # Runs in parallel with unit-test
    # ...
  
  security-scan:
    runs-on: ubuntu-latest    # Runs in parallel with both
    # ...
  
  integration-test:
    needs: unit-test           # Runs after unit-test passes
    # ...
```

**Maven parallel execution:**
```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <forkCount>2C</forkCount>       <!-- 2 forks per CPU core -->
        <reuseForks>true</reuseForks>
    </configuration>
</plugin>
```

---

**Scenario 4: Your Kubernetes pod keeps getting OOMKilled but the JVM heap usage is only at 60%. What's happening?**

**Answer:**

The JVM uses more memory than just the heap. Kubernetes tracks **total container memory** (RSS), not just JVM heap.

```
K8s memory limit: 512Mi
JVM breakdown:
  Heap (-Xmx):        307 MB  (60% of limit)
  Metaspace:            80 MB  (loaded classes)
  Thread stacks:       100 MB  (100 threads × 1MB)
  Code cache:           48 MB
  Direct buffers:       32 MB  (NIO, Netty)
  GC overhead:          20 MB
  ─────────────────────────────
  Total:              ~587 MB  > 512 MB → OOMKilled!
```

**Fixes:**
1. **Increase pod memory limit** to accommodate off-heap:
```yaml
resources:
  limits:
    memory: 1Gi    # Was 512Mi
```

2. **Or reduce JVM memory consumption:**
```bash
-XX:MaxRAMPercentage=65.0       # Leave 35% for non-heap
-Xss512k                        # Reduce thread stack (default 1MB)
-XX:MaxMetaspaceSize=128m       # Cap metaspace
-XX:ReservedCodeCacheSize=64m   # Cap code cache
```

3. **Monitor non-heap memory:**
```bash
# Inside pod
jcmd 1 VM.native_memory summary
```

---

**Scenario 5: Your team is deploying 8 microservices. They want to use Kubernetes but no one has K8s experience. What do you recommend?**

**Answer:**

**Progressive approach — don't jump to K8s:**

| Phase | Platform | Timeline | Complexity |
|---|---|---|---|
| 1. Start | ECS Fargate | Week 1-2 | Low — Dockerfile + task definition |
| 2. Grow | ECS + Service Discovery | Month 1-3 | Medium — load balancing, auto-scaling |
| 3. Mature | EKS (managed K8s) | Month 6+ | High — full K8s API, Helm charts |
| 4. Advanced | EKS + Istio | Year 1+ | Very high — service mesh |

**Why ECS Fargate first:**
- No cluster management (serverless containers)
- 80% of K8s benefits with 20% of complexity
- AWS-native integrations (ALB, CloudWatch, Secrets Manager)
- Team focuses on application, not infrastructure

**When to move to K8s:**
- Need multi-cloud portability
- > 20 microservices (K8s ecosystem has better tooling at scale)
- Need advanced deployment strategies (canary, traffic splitting)
- Team has dedicated platform engineering capacity

---

**Scenario 6: You need to implement blue-green deployment for a critical Spring Boot payment service. How?**

**Answer:**

```
Blue-Green Deployment:

     ┌──── ALB ────┐
     │              │
     ▼              ▼
┌─────────┐   ┌─────────┐
│  BLUE   │   │  GREEN  │
│  v1.0   │   │  v1.1   │
│ (live)  │   │ (idle)  │
└─────────┘   └─────────┘

Step 1: Deploy v1.1 to GREEN
Step 2: Run smoke tests against GREEN
Step 3: Switch ALB target → GREEN
Step 4: Monitor for 15 min
Step 5: If OK → decommission BLUE
        If NOT → switch ALB back to BLUE (instant rollback)
```

**AWS implementation with ECS:**
```bash
# CodeDeploy blue-green for ECS
aws deploy create-deployment \
  --application-name user-service \
  --deployment-group-name prod \
  --revision '{"revisionType": "AppSpecContent", "appSpecContent": {"content": "..."}}'
```

**AppSpec for ECS blue-green:**
```yaml
version: 0.0
Resources:
  - TargetService:
      Type: AWS::ECS::Service
      Properties:
        TaskDefinition: arn:aws:ecs:...:task-definition/user-service:42
        LoadBalancerInfo:
          ContainerName: user-service
          ContainerPort: 8080

Hooks:
  - AfterAllowTestTraffic: "arn:aws:lambda:...:smoke-test-function"
```

**Key benefit:** Rollback is instant — just switch the ALB back. No need to redeploy.

---

**Scenario 7: Your centralized logging system is dropping logs during traffic spikes. How do you fix the logging pipeline?**

**Answer:**

**Typical logging pipeline:**
```
App (stdout) → Fluentd/Fluent Bit → Elasticsearch → Kibana
```

**Where it breaks during spikes:**
1. **Fluentd buffer overflow** — More logs produced than can be shipped
2. **Elasticsearch indexing bottleneck** — Can't ingest fast enough
3. **Network bandwidth** — Too much log data

**Fixes:**

1. **Buffer with backpressure:**
```yaml
# fluent-bit.conf
[OUTPUT]
    Name  es
    Host  elasticsearch
    Port  9200
    Buffer_Size 64MB
    Retry_Limit 5
    
[SERVICE]
    storage.path /var/log/flb-storage/
    storage.sync normal
    storage.max_chunks_up 128
```

2. **Add Kafka as buffer:**
```
App → Fluent Bit → Kafka → Logstash → Elasticsearch
```
Kafka absorbs spikes; Logstash consumes at sustainable rate.

3. **Log sampling (for non-critical logs):**
```java
// Only log 10% of debug-level messages
if (ThreadLocalRandom.current().nextInt(10) == 0) {
    log.debug("Processing request: {}", requestId);
}
```

4. **Structured logging with rate limiting:**
```yaml
# logback-spring.xml
<turboFilter class="ch.qos.logback.classic.turbo.DuplicateMessageFilter">
    <AllowedRepetitions>5</AllowedRepetitions>
    <CacheSize>500</CacheSize>
</turboFilter>
```

5. **Elasticsearch optimization:**
- Use ILM (Index Lifecycle Management) to roll indices daily
- Hot-warm-cold architecture for cost optimization
- Increase shard count for write throughput

---

**Scenario 8: You need to scale your Spring Boot application automatically based on message queue depth. How?**

**Answer:**

**Kubernetes KEDA (Kubernetes Event-Driven Autoscaler):**

```yaml
apiVersion: keda.sh/v1alpha1
kind: ScaledObject
metadata:
  name: order-processor
spec:
  scaleTargetRef:
    name: order-processor
  minReplicaCount: 1
  maxReplicaCount: 20
  triggers:
    - type: aws-sqs-queue
      metadata:
        queueURL: https://sqs.us-east-1.amazonaws.com/123456789/orders
        queueLength: "5"          # Scale up when > 5 messages per pod
        awsRegion: us-east-1
      authenticationRef:
        name: aws-credentials
```

**ECS equivalent using Step Scaling:**
```bash
# CloudWatch alarm on SQS queue depth
aws cloudwatch put-metric-alarm \
  --alarm-name high-queue-depth \
  --metric-name ApproximateNumberOfMessagesVisible \
  --namespace AWS/SQS \
  --dimensions Name=QueueName,Value=orders \
  --threshold 100 \
  --comparison-operator GreaterThanThreshold \
  --evaluation-periods 2 \
  --period 60 \
  --statistic Average

# Auto-scaling policy triggered by alarm
aws application-autoscaling put-scaling-policy \
  --service-namespace ecs \
  --resource-id service/prod/order-processor \
  --scalable-dimension ecs:service:DesiredCount \
  --policy-name scale-on-queue-depth \
  --policy-type StepScaling \
  --step-scaling-policy-configuration '{
    "AdjustmentType": "ChangeInCapacity",
    "StepAdjustments": [
      {"MetricIntervalLowerBound": 0, "MetricIntervalUpperBound": 500, "ScalingAdjustment": 2},
      {"MetricIntervalLowerBound": 500, "ScalingAdjustment": 5}
    ]
  }'
```

---

**Scenario 9: How would you handle a production incident where a Spring Boot microservice has a memory leak?**

**Answer:**

**Immediate response (15 minutes):**
```bash
# 1. Confirm the issue
kubectl top pods -n production | grep user-service
# Or: aws ecs describe-tasks

# 2. Take a heap dump from one pod BEFORE it OOMs
kubectl exec -it user-service-pod -- jcmd 1 GC.heap_dump /tmp/heap.hprof
kubectl cp user-service-pod:/tmp/heap.hprof ./heap.hprof

# 3. Scale up to buy time
kubectl scale deployment user-service --replicas=5

# 4. Restart leaking pods periodically
# K8s will auto-restart OOMKilled pods, but you can force:
kubectl rollout restart deployment user-service
```

**Root cause analysis (hours-days):**
```bash
# Analyze heap dump with Eclipse MAT or VisualVM
# Look for:
# - Dominator tree → largest retained objects
# - Leak suspects report → automated detection
# - Histogram → class instance counts over time
```

**Common Java memory leak patterns:**
| Pattern | Cause | Fix |
|---|---|---|
| Unclosed resources | DB connections, HTTP clients, streams | try-with-resources |
| Static collections | `static Map<>` growing unbounded | Use bounded cache (Caffeine) |
| Thread-local leak | ThreadLocal not cleaned in thread pool | `ThreadLocal.remove()` in finally |
| Classloader leak | Hot-deploy frameworks (Tomcat, OSGI) | Proper classloader lifecycle |
| Event listener leak | Registered but never deregistered | Weak references, auto-cleanup |

**Prevention:**
- Enable `-XX:+ExitOnOutOfMemoryError` in containers
- Monitor `jvm_memory_used_bytes` with Prometheus alerts
- Run periodic load tests with memory profiling
- Use `-XX:NativeMemoryTracking=summary` in staging

---

## Mini Guide — Deploy a Spring Boot Microservice to Production

> A step-by-step walkthrough from code to production.

### Step 1: Prepare the Application

```yaml
# application-prod.yml
server:
  port: 8080
  shutdown: graceful

spring:
  lifecycle:
    timeout-per-shutdown-phase: 30s
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    hikari:
      maximum-pool-size: 20

management:
  endpoints:
    web:
      exposure:
        include: health, info, prometheus
  endpoint:
    health:
      probes:
        enabled: true
  metrics:
    tags:
      application: ${spring.application.name}
```

### Step 2: Dockerize

```dockerfile
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /build
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw dependency:resolve -B
COPY src ./src
RUN ./mvnw package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
RUN chown -R app:app /app
USER app
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

### Step 3: Set Up Infrastructure (Terraform)

```hcl
module "vpc" {
  source  = "terraform-aws-modules/vpc/aws"
  cidr    = "10.0.0.0/16"
  azs     = ["us-east-1a", "us-east-1b"]
  private_subnets = ["10.0.10.0/24", "10.0.11.0/24"]
  public_subnets  = ["10.0.1.0/24", "10.0.2.0/24"]
  enable_nat_gateway = true
}

module "ecs" {
  source = "./modules/ecs"
  vpc_id = module.vpc.vpc_id
  # ... task definitions, services, ALB
}

module "rds" {
  source = "./modules/rds"
  vpc_id = module.vpc.vpc_id
  subnet_ids = module.vpc.private_subnets
  # ... PostgreSQL config
}
```

### Step 4: CI/CD Pipeline

```yaml
# Triggered on merge to main
# 1. Build + Test → 2. Docker Build → 3. Push to ECR
# 4. Deploy to Staging → 5. Smoke Test → 6. Deploy to Prod
```

### Step 5: Monitoring

```
Prometheus → scrapes /actuator/prometheus every 15s
Grafana → dashboards for HTTP metrics, JVM, business KPIs
PagerDuty → alerts on error rate > 1%, P99 > 2s, heap > 90%
ELK → centralized logs with traceId correlation
Jaeger → distributed tracing across services
```

### Step 6: Post-Deployment Checklist

| Check | Command | Expected |
|---|---|---|
| Health check | `curl /actuator/health` | `{"status":"UP"}` |
| Metrics flowing | Check Grafana dashboard | Data points appearing |
| Logs available | Check CloudWatch/ELK | Application logs visible |
| Auto-scaling | Load test | Pods/tasks scale up |
| Graceful shutdown | `kubectl rollout restart` | Zero 5xx during restart |
| Rollback works | Deploy previous version | Instant rollback via ECS/K8s |

---

> **Key Takeaways for Cloud & DevOps Interviews:**
> 1. Know the AWS service decision tree — EC2 vs ECS vs Lambda vs EKS
> 2. Understand Kubernetes core concepts even if using ECS — it's the industry standard
> 3. CI/CD pipeline = Build → Test → Scan → Deploy Staging → Approve → Deploy Prod
> 4. The three pillars of observability: Logs, Metrics, Traces — know tools for each
> 5. Infrastructure as Code (Terraform) is not optional for modern Java backends
> 6. Security: private subnets for apps, secrets management, least-privilege IAM
> 7. Auto-scaling should be based on meaningful metrics (CPU, queue depth, request rate)
> 8. Always have a rollback strategy — blue-green or rolling update with circuit breaker

---

*End of Cloud & DevOps for Java Backend Engineers — Complete Interview Guide*
