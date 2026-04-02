# Docker for Java Backend Engineers — Complete Interview Guide

> A comprehensive guide covering Docker fundamentals, Spring Boot containerization, multi-stage builds, JVM tuning in containers, Docker Compose, and production best practices — with 40+ interview Q&A and real-world scenarios.

---

## Table of Contents

- [Part 1 — Theory & Concept Questions](#part-1--theory--concept-questions)
  - [Section A: Docker Fundamentals](#section-a-docker-fundamentals)
  - [Section B: Dockerfiles & Image Building](#section-b-dockerfiles--image-building)
  - [Section C: Networking & Volumes](#section-c-networking--volumes)
  - [Section D: Docker Compose](#section-d-docker-compose)
  - [Section E: JVM & Spring Boot in Containers](#section-e-jvm--spring-boot-in-containers)
  - [Section F: Production & Security](#section-f-production--security)
- [Part 2 — Scenario-Based Questions](#part-2--scenario-based-questions)

---

## Part 1 — Theory & Concept Questions

### Section A: Docker Fundamentals

---

**Q1. What is Docker and why is it important for Java backend engineers?**

**Answer:**
Docker is a platform for building, shipping, and running applications in lightweight, isolated environments called **containers**.

For Java backend engineers, Docker solves:

| Problem Without Docker | Solution With Docker |
|---|---|
| "Works on my machine" syndrome | Identical environment everywhere |
| Complex dependency management | All dependencies bundled in image |
| Slow environment setup for new devs | `docker-compose up` and done |
| Inconsistent staging vs production | Same image in all environments |
| Resource-heavy VMs for isolation | Lightweight containers sharing host kernel |

A Docker container packages your Spring Boot JAR, JVM, OS libraries, and configuration into a single portable unit.

---

**Q2. What is the difference between a Docker Image and a Container?**

**Answer:**

| Aspect | Image | Container |
|---|---|---|
| Nature | Read-only template (blueprint) | Running instance of an image |
| State | Immutable | Has writable layer, can change state |
| Analogy | Java Class | Java Object (instance) |
| Storage | Stored in registry (Docker Hub, ECR) | Lives on host machine |
| Creation | Built from Dockerfile | Created from an image via `docker run` |

```bash
# Image is like a class
docker build -t my-app:1.0 .

# Container is like an object/instance
docker run -d --name app1 my-app:1.0
docker run -d --name app2 my-app:1.0   # Two instances from same image
```

**Follow-up trap:** "Can you modify an image directly?"
No. Images are immutable. You create a new image (new layer) via `docker commit` or by rebuilding from a modified Dockerfile.

---

**Q3. Explain Docker's layered architecture. Why does it matter?**

**Answer:**
Docker images are built as a stack of **read-only layers**. Each instruction in a Dockerfile creates a new layer.

```dockerfile
FROM eclipse-temurin:21-jre-alpine    # Layer 1: Base OS + JRE
COPY libs/ /app/libs/                  # Layer 2: Dependencies
COPY app.jar /app/app.jar              # Layer 3: Application JAR
CMD ["java", "-jar", "/app/app.jar"]   # Layer 4: Metadata (no disk content)
```

**Why it matters:**

1. **Caching** — If Layer 1 and 2 haven't changed, Docker reuses cached layers. Only Layer 3 (your code) gets rebuilt. This makes builds **fast**.
2. **Storage efficiency** — Multiple images sharing the same base layer store it only once on disk.
3. **Transfer efficiency** — When pushing/pulling, only changed layers are transferred.

**Interview insight:** Order your Dockerfile instructions from **least frequently changed** (base image, dependencies) to **most frequently changed** (application code) to maximize cache hits.

---

**Q4. What is the difference between Docker and a Virtual Machine?**

**Answer:**

| Aspect | Docker Container | Virtual Machine |
|---|---|---|
| Isolation | Process-level (shared kernel) | Full OS-level (hypervisor) |
| Boot time | Seconds | Minutes |
| Size | MBs (10-500 MB typical) | GBs (2-20 GB typical) |
| Performance | Near-native | 5-20% overhead |
| Resource usage | Lightweight, shares host kernel | Heavy, runs full guest OS |
| Use case | Microservices, CI/CD, dev environments | Full OS isolation, legacy apps |

Docker containers use Linux kernel features — **namespaces** (isolation) and **cgroups** (resource limits) — rather than hardware virtualization.

**Follow-up trap:** "Are containers truly isolated?"
Not at the VM level. Containers share the host kernel. A kernel exploit could theoretically escape container boundaries. This is why tools like **gVisor** and **Kata Containers** exist for stronger isolation.

---

**Q5. Explain the Docker daemon, Docker CLI, and Docker Engine relationship.**

**Answer:**

```
┌─────────────────────────────────────────────┐
│                Docker CLI                    │
│         (docker build, run, ps ...)          │
└──────────────────┬──────────────────────────┘
                   │ REST API
┌──────────────────▼──────────────────────────┐
│              Docker Daemon (dockerd)          │
│  - Manages images, containers, networks      │
│  - Listens on unix:///var/run/docker.sock     │
└──────────────────┬──────────────────────────┘
                   │
┌──────────────────▼──────────────────────────┐
│            containerd + runc                  │
│  - Actually creates and runs containers       │
│  - OCI-compliant container runtime            │
└──────────────────────────────────────────────┘
```

- **Docker CLI** — Human-facing command-line tool
- **Docker Daemon** — Background service that receives API calls and orchestrates everything
- **containerd** — Industry-standard container runtime
- **runc** — Low-level tool that actually creates Linux containers

---

**Q6. What are Docker registries? Name the common ones used in enterprise Java projects.**

**Answer:**
A Docker registry is a storage and distribution system for Docker images.

| Registry | Type | Common Use |
|---|---|---|
| Docker Hub | Public/Private | Open-source images, personal projects |
| Amazon ECR | Private | AWS-based Java microservices |
| Google GCR / Artifact Registry | Private | GCP deployments |
| Azure ACR | Private | Azure deployments |
| GitHub Container Registry | Public/Private | GitHub Actions CI/CD |
| JFrog Artifactory | Private | Enterprise, on-prem, multi-format |
| Harbor | Private (self-hosted) | On-prem Kubernetes clusters |

```bash
# Tag and push to ECR
docker tag my-app:1.0 123456789.dkr.ecr.us-east-1.amazonaws.com/my-app:1.0
docker push 123456789.dkr.ecr.us-east-1.amazonaws.com/my-app:1.0
```

---

### Section B: Dockerfiles & Image Building

---

**Q7. Write a production-quality Dockerfile for a Spring Boot application.**

**Answer:**

```dockerfile
# ---- Stage 1: Build ----
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /build

# Copy dependency descriptors first (cache layer)
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw dependency:resolve -B

# Copy source and build
COPY src ./src
RUN ./mvnw package -DskipTests -B && \
    java -Djarmode=layertools -jar target/*.jar extract --destination extracted

# ---- Stage 2: Runtime ----
FROM eclipse-temurin:21-jre-alpine

# Security: run as non-root
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copy extracted layers (most stable → least stable)
COPY --from=builder /build/extracted/dependencies/ ./
COPY --from=builder /build/extracted/spring-boot-loader/ ./
COPY --from=builder /build/extracted/snapshot-dependencies/ ./
COPY --from=builder /build/extracted/application/ ./

# Set ownership
RUN chown -R appuser:appgroup /app
USER appuser

EXPOSE 8080

# JVM flags for containers
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
```

**Key decisions explained:**

| Decision | Why |
|---|---|
| Multi-stage build | Final image has no JDK, Maven, or source code — smaller and more secure |
| Alpine base | ~80MB vs ~300MB for Ubuntu-based |
| Layer extraction | Spring Boot layers enable granular Docker caching |
| Non-root user | Security best practice — never run as root |
| `UseContainerSupport` | JVM respects container memory limits |
| `MaxRAMPercentage` | Uses 75% of container memory for heap — leaves room for metaspace, threads |
| `-DskipTests` in build stage | Tests should run in CI, not during image build |

---

**Q8. What is a multi-stage build and why is it critical for Java applications?**

**Answer:**
A multi-stage build uses multiple `FROM` statements in one Dockerfile. Each stage can use a different base image. Only the final stage becomes the output image.

**Why it's critical for Java:**

```
Single-stage image:  JDK + Maven + source + dependencies + JAR  ≈ 800MB
Multi-stage image:   JRE + JAR only                              ≈ 150MB
```

Without multi-stage builds, your production image contains the full JDK, Maven/Gradle, source code, and build artifacts — a security risk and a waste of space.

```dockerfile
# Stage 1: Build with full JDK + Maven
FROM eclipse-temurin:21-jdk AS build
COPY . .
RUN mvn package -DskipTests

# Stage 2: Run with minimal JRE
FROM eclipse-temurin:21-jre-alpine
COPY --from=build /target/app.jar /app.jar
CMD ["java", "-jar", "/app.jar"]
```

**Stage 1** is discarded after building. Only the JAR is copied to **Stage 2**.

---

**Q9. What is a `.dockerignore` file and what should it contain for a Java project?**

**Answer:**
`.dockerignore` prevents files from being sent to the Docker build context, making builds faster and images smaller.

```
# .dockerignore for a Java/Spring Boot project
.git
.gitignore
.idea
*.iml
.vscode
target/
build/
*.log
*.md
docker-compose*.yml
Dockerfile
.env
.env.*
node_modules
```

**Impact:** Without `.dockerignore`, a project with a 500MB `.git` directory sends all of it to the Docker daemon on every build — even though none of it is needed.

---

**Q10. Explain the difference between `CMD` and `ENTRYPOINT`.**

**Answer:**

| Aspect | ENTRYPOINT | CMD |
|---|---|---|
| Purpose | Defines the executable | Provides default arguments |
| Override | Requires `--entrypoint` flag | Easily overridden by appending args |
| Best for | The main process (e.g., `java`) | Default flags that can change |

**Best practice — use both together:**

```dockerfile
ENTRYPOINT ["java", "-jar", "/app.jar"]
CMD ["--spring.profiles.active=prod"]
```

Now you can override just the profile:
```bash
docker run my-app --spring.profiles.active=staging
```

But the `java -jar` part stays fixed unless explicitly overridden with `--entrypoint`.

**Follow-up trap:** "What's the difference between exec form and shell form?"

```dockerfile
# Exec form (preferred) — process is PID 1, receives signals properly
ENTRYPOINT ["java", "-jar", "/app.jar"]

# Shell form — wraps in /bin/sh -c, does NOT receive SIGTERM directly
ENTRYPOINT java -jar /app.jar
```

Always use exec form in production so your JVM receives `SIGTERM` for graceful shutdown.

---

**Q11. What is the difference between `COPY` and `ADD`?**

**Answer:**

| Feature | COPY | ADD |
|---|---|---|
| Copy local files | ✅ | ✅ |
| Auto-extract tar archives | ❌ | ✅ |
| Download from URL | ❌ | ✅ (but discouraged) |
| Predictability | High | Can surprise you |

**Best practice:** Always use `COPY` unless you specifically need tar auto-extraction. `ADD` has implicit behaviors that can introduce security risks (downloading from URLs) or unexpected file extraction.

---

**Q12. How do you optimize Docker layer caching for Maven/Gradle builds?**

**Answer:**
The key insight: **copy dependency definitions before source code**.

```dockerfile
# BAD — any source change invalidates dependency cache
COPY . .
RUN mvn package

# GOOD — dependencies cached separately from source
COPY pom.xml .
RUN mvn dependency:resolve
COPY src ./src
RUN mvn package -DskipTests
```

For **Gradle**:
```dockerfile
COPY build.gradle settings.gradle ./
COPY gradle ./gradle
RUN ./gradlew dependencies --no-daemon
COPY src ./src
RUN ./gradlew bootJar --no-daemon
```

**Result:** When you change only Java source files, Docker reuses the cached dependency layer (which can take 2-5 minutes to download) and only recompiles your code.

---

### Section C: Networking & Volumes

---

**Q13. Explain Docker networking modes. Which one do you use for microservices?**

**Answer:**

| Network Mode | Description | Use Case |
|---|---|---|
| **bridge** (default) | Isolated network, containers communicate by name | Single-host dev/testing |
| **host** | Container shares host network stack | Performance-critical, no port mapping needed |
| **none** | No networking | Security-isolated batch jobs |
| **overlay** | Multi-host networking | Docker Swarm / multi-node setups |
| **custom bridge** | User-defined bridge with DNS | **Microservices on a single host** |

**For microservices**, use a **custom bridge network**:

```bash
docker network create microservices-net

docker run -d --name user-service --network microservices-net user-service:1.0
docker run -d --name order-service --network microservices-net order-service:1.0
```

Services can now reach each other by container name: `http://user-service:8080/api/users`.

**Why not default bridge?** The default bridge network doesn't support DNS-based container discovery. You'd have to use IP addresses, which change on restart.

---

**Q14. What are Docker volumes? When would you use them in a Java application?**

**Answer:**
Volumes are Docker's mechanism for persisting data beyond a container's lifecycle.

**Types:**

| Type | Syntax | Managed By | Use Case |
|---|---|---|---|
| Named volume | `-v mydata:/data` | Docker | Database storage, shared configs |
| Bind mount | `-v /host/path:/container/path` | Host OS | Development hot-reload, logs |
| tmpfs | `--tmpfs /tmp` | Memory | Temporary sensitive data |

**Java application use cases:**

```yaml
# docker-compose.yml
services:
  app:
    image: my-spring-app
    volumes:
      - app-logs:/var/log/app          # Persist logs
      - ./config:/app/config:ro        # External config (read-only)

  postgres:
    image: postgres:16
    volumes:
      - pg-data:/var/lib/postgresql/data  # Persist database

volumes:
  app-logs:
  pg-data:
```

**Follow-up trap:** "What happens to data when you remove a container?"
Data in the container's writable layer is **lost**. Only data in volumes survives container removal. This is why databases in Docker **must** use named volumes.

---

### Section D: Docker Compose

---

**Q15. Write a Docker Compose file for a typical Spring Boot microservices setup.**

**Answer:**

```yaml
version: '3.9'

services:
  api-gateway:
    build: ./api-gateway
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=docker
      - USER_SERVICE_URL=http://user-service:8081
      - ORDER_SERVICE_URL=http://order-service:8082
    depends_on:
      user-service:
        condition: service_healthy
      order-service:
        condition: service_healthy
    networks:
      - backend

  user-service:
    build: ./user-service
    ports:
      - "8081:8081"
    environment:
      - SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/userdb
      - SPRING_DATASOURCE_USERNAME=app
      - SPRING_DATASOURCE_PASSWORD_FILE=/run/secrets/db_password
    depends_on:
      postgres:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8081/actuator/health"]
      interval: 15s
      timeout: 5s
      retries: 3
      start_period: 30s
    networks:
      - backend
    secrets:
      - db_password

  order-service:
    build: ./order-service
    ports:
      - "8082:8082"
    environment:
      - SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/orderdb
      - SPRING_REDIS_HOST=redis
    depends_on:
      postgres:
        condition: service_healthy
      redis:
        condition: service_started
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8082/actuator/health"]
      interval: 15s
      timeout: 5s
      retries: 3
      start_period: 30s
    networks:
      - backend

  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_USER: app
      POSTGRES_PASSWORD_FILE: /run/secrets/db_password
    volumes:
      - pg-data:/var/lib/postgresql/data
      - ./init-db:/docker-entrypoint-initdb.d
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U app"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - backend
    secrets:
      - db_password

  redis:
    image: redis:7-alpine
    command: redis-server --maxmemory 128mb --maxmemory-policy allkeys-lru
    volumes:
      - redis-data:/data
    networks:
      - backend

networks:
  backend:
    driver: bridge

volumes:
  pg-data:
  redis-data:

secrets:
  db_password:
    file: ./secrets/db_password.txt
```

**Key patterns demonstrated:**

| Pattern | Why |
|---|---|
| Health checks with `condition` | Ensures services start in correct order |
| Docker secrets | Passwords not in environment variables |
| Named volumes | Data persists across restarts |
| Custom network | DNS-based service discovery |
| `start_period` | Allows JVM warm-up before health checks count |
| Alpine images | Minimal attack surface |

---

**Q16. What is the difference between `depends_on` and health checks in Docker Compose?**

**Answer:**

Plain `depends_on` only ensures **start order** — it doesn't wait for the service to be **ready**.

```yaml
# BAD: app starts before Postgres is ready to accept connections
depends_on:
  - postgres

# GOOD: app waits until Postgres health check passes
depends_on:
  postgres:
    condition: service_healthy
```

A Spring Boot app connecting to Postgres will crash on startup if Postgres hasn't finished initialization. The `service_healthy` condition solves this.

**Alternative:** Spring Boot's built-in retry mechanism:
```properties
spring.datasource.hikari.initialization-fail-timeout=60000
```

---

**Q17. How do you handle environment-specific configuration in Docker Compose?**

**Answer:**

Use **multiple Compose files** with overrides:

```bash
# Base configuration
docker-compose.yml

# Development overrides (hot reload, debug ports)
docker-compose.dev.yml

# Production overrides (replicas, resource limits)
docker-compose.prod.yml
```

```bash
# Development
docker compose -f docker-compose.yml -f docker-compose.dev.yml up

# Production
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

**Dev override example:**
```yaml
# docker-compose.dev.yml
services:
  user-service:
    build:
      context: ./user-service
      target: builder    # Stop at build stage for hot reload
    volumes:
      - ./user-service/src:/build/src  # Hot reload
    ports:
      - "5005:5005"      # Remote debug port
    environment:
      - JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005
```

---

### Section E: JVM & Spring Boot in Containers

---

**Q18. How does the JVM detect container memory limits? What problems can occur?**

**Answer:**

**Before Java 10:** The JVM read `/proc/meminfo` and saw the **host's total memory**, not the container limit. A container with 512MB limit on a 16GB host would set heap to ~4GB → **OOMKilled**.

**Java 10+:** The JVM uses **cgroup-aware** detection (`-XX:+UseContainerSupport`, on by default):

```
Container memory limit: 1024MB
Default MaxRAMPercentage: 25%    → Heap = 256MB
Recommended MaxRAMPercentage: 75% → Heap = 768MB
```

```dockerfile
ENV JAVA_OPTS="-XX:+UseContainerSupport \
               -XX:MaxRAMPercentage=75.0 \
               -XX:InitialRAMPercentage=50.0"
```

**Why 75% and not 100%?** JVM memory includes more than just heap:

```
┌─────────────────────────────────────┐
│         Container Memory (1GB)       │
├─────────────────────────────────────┤
│  Heap (75%)           │  768 MB     │
│  Metaspace            │   64 MB     │
│  Thread stacks        │   64 MB     │
│  Code cache           │   48 MB     │
│  Direct buffers (NIO) │   32 MB     │
│  GC overhead          │   24 MB     │
│  OS/glibc overhead    │   24 MB     │
└─────────────────────────────────────┘
```

Setting heap to 100% leaves no room for off-heap memory → OOMKilled.

---

**Q19. What JVM flags should you use when running Java in Docker containers?**

**Answer:**

```bash
java \
  # Container awareness
  -XX:+UseContainerSupport \
  -XX:MaxRAMPercentage=75.0 \
  -XX:InitialRAMPercentage=50.0 \
  
  # GC selection (choose one)
  -XX:+UseG1GC \                    # General purpose (default in 21)
  # -XX:+UseZGC \                   # Low-latency, large heaps
  # -XX:+UseShenandoahGC \          # Low-pause alternative
  
  # GC logging (write to container stdout for log aggregation)
  -Xlog:gc*:stdout:time \
  
  # Thread stack size (reduce for many threads)
  -Xss512k \
  
  # DNS cache (important for service discovery)
  -Dsun.net.inetaddr.ttl=30 \
  
  # Disable JVM signal handlers that conflict with Docker
  -XX:+ExitOnOutOfMemoryError \
  
  # Spring Boot
  -Dspring.profiles.active=prod \
  
  -jar /app/app.jar
```

| Flag | Purpose |
|---|---|
| `UseContainerSupport` | Respect cgroup memory/CPU limits |
| `MaxRAMPercentage=75` | Use 75% of container memory for heap |
| `ExitOnOutOfMemoryError` | Kill container on OOM so orchestrator can restart |
| `Xss512k` | Reduce thread stack from default 1MB to 512KB |
| `sun.net.inetaddr.ttl=30` | Re-resolve DNS every 30s (services can move) |

**Follow-up trap:** "Why `ExitOnOutOfMemoryError` instead of `HeapDumpOnOutOfMemoryError`?"
In containers, heap dumps are useless unless you have a persistent volume mounted. It's better to crash fast and let Kubernetes restart the pod. For debugging, use `-XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/mnt/dumps/` with a mounted volume.

---

**Q20. How do you handle graceful shutdown of a Spring Boot app in Docker?**

**Answer:**

Three things must align:

**1. Dockerfile — use exec form:**
```dockerfile
# This makes Java PID 1, receiving SIGTERM directly
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

**2. Spring Boot — enable graceful shutdown:**
```yaml
server:
  shutdown: graceful
spring:
  lifecycle:
    timeout-per-shutdown-phase: 30s
```

**3. Docker — allow enough time:**
```bash
docker stop --time 30 my-container
```
Or in Compose:
```yaml
services:
  app:
    stop_grace_period: 30s
```

**What happens during graceful shutdown:**
1. Docker sends `SIGTERM` to PID 1 (Java process)
2. Spring Boot stops accepting new requests
3. In-flight requests complete (up to 30s)
4. Beans are destroyed (`@PreDestroy` runs)
5. DataSource connections close
6. JVM exits with code 0
7. If still running after `stop_grace_period`, Docker sends `SIGKILL`

---

**Q21. What are Spring Boot's layered JARs and how do they improve Docker builds?**

**Answer:**

Spring Boot 2.3+ can produce JARs with predefined layers:

```
┌──────────────────────────────────────┐
│  dependencies        (rarely change)  │  ← Cached Docker layer
│  spring-boot-loader  (rarely change)  │  ← Cached Docker layer
│  snapshot-dependencies (sometimes)    │  ← Cached Docker layer
│  application         (every build)    │  ← Only this rebuilds
└──────────────────────────────────────┘
```

```dockerfile
# Extract layers
FROM eclipse-temurin:21-jdk-alpine AS builder
COPY target/app.jar app.jar
RUN java -Djarmode=layertools -jar app.jar extract --destination extracted

# Build final image with layers
FROM eclipse-temurin:21-jre-alpine
COPY --from=builder /extracted/dependencies/ ./
COPY --from=builder /extracted/spring-boot-loader/ ./
COPY --from=builder /extracted/snapshot-dependencies/ ./
COPY --from=builder /extracted/application/ ./
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
```

**Benefit:** When only your code changes, Docker rebuilds only the `application` layer (~1-5MB) instead of the entire fat JAR (~80-200MB). Dramatically speeds up CI/CD pipelines.

---

**Q22. How do you configure CPU limits for Java containers?**

**Answer:**

```bash
docker run --cpus=2.0 --memory=1g my-java-app
```

**JVM 11+ respects `--cpus` via cgroups:**
- `Runtime.getRuntime().availableProcessors()` returns the container CPU limit, not host CPUs
- GC threads, ForkJoinPool, and Netty event loops scale appropriately

**Problem scenario:**
```
Host: 32 CPU cores
Container limit: 2 CPUs
JVM before Java 10: sees 32 cores → creates 32 GC threads, 32 FJP threads → massive contention
JVM 11+: sees 2 cores → creates 2 GC threads, 2 FJP threads → optimal
```

If you need to override:
```bash
-XX:ActiveProcessorCount=2
```

---

### Section F: Production & Security

---

**Q23. What are Docker image security best practices for Java applications?**

**Answer:**

| Practice | Implementation |
|---|---|
| **Run as non-root** | `RUN adduser -S appuser` + `USER appuser` |
| **Use minimal base image** | `eclipse-temurin:21-jre-alpine` not `ubuntu` |
| **Pin image versions** | `FROM eclipse-temurin:21.0.2_13-jre-alpine` not `:latest` |
| **Scan for CVEs** | `docker scout cves my-app:1.0` or Trivy/Snyk |
| **No secrets in images** | Use Docker secrets, not ENV for passwords |
| **Multi-stage builds** | Don't ship source code or build tools |
| **Read-only filesystem** | `docker run --read-only --tmpfs /tmp` |
| **Distroless images** | `gcr.io/distroless/java21-debian12` — no shell, no package manager |
| **Drop capabilities** | `--cap-drop=ALL` in production |

**Distroless example:**
```dockerfile
FROM eclipse-temurin:21-jdk-alpine AS builder
COPY . .
RUN ./mvnw package -DskipTests

FROM gcr.io/distroless/java21-debian12
COPY --from=builder /target/app.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

Distroless images have no shell — attackers can't exec into the container.

---

**Q24. How do you reduce Docker image size for Java applications?**

**Answer:**

| Technique | Size Reduction |
|---|---|
| Use `-alpine` or `-slim` base | 300MB → 80MB |
| Multi-stage build (JRE only) | Remove JDK, Maven, source |
| Use `jlink` for custom JRE | Full JRE 180MB → custom 50MB |
| `.dockerignore` | Reduce build context |
| Minimize layers | Combine RUN commands |
| Clean up in same layer | `RUN apt-get install && rm -rf /var/lib/apt/lists/*` |

**Custom JRE with jlink:**
```dockerfile
FROM eclipse-temurin:21-jdk-alpine AS jre-builder
RUN jlink \
    --add-modules java.base,java.sql,java.naming,java.net.http,java.management,java.logging \
    --strip-debug \
    --no-man-pages \
    --compress=zip-6 \
    --output /custom-jre

FROM alpine:3.19
COPY --from=jre-builder /custom-jre /opt/java
COPY --from=builder /target/app.jar /app.jar
ENV PATH="/opt/java/bin:$PATH"
CMD ["java", "-jar", "/app.jar"]
```

Result: JRE drops from ~180MB to ~50MB when you only include modules your app actually uses.

---

**Q25. How do you view container logs and debug a running Java container?**

**Answer:**

```bash
# View logs
docker logs my-container
docker logs my-container --tail 100 -f      # Follow last 100 lines
docker logs my-container --since 5m          # Last 5 minutes

# Execute commands inside running container
docker exec -it my-container /bin/sh        # Shell access
docker exec my-container jcmd 1 VM.flags    # JVM flags
docker exec my-container jcmd 1 GC.heap_info  # Heap info
docker exec my-container jcmd 1 Thread.print   # Thread dump

# Resource usage
docker stats my-container                   # CPU/memory/network live

# Inspect container details
docker inspect my-container | jq '.[0].State'
docker inspect my-container | jq '.[0].NetworkSettings.Networks'
```

**For production debugging without shell (distroless):**
```bash
# Use ephemeral debug container (Kubernetes)
kubectl debug -it my-pod --image=eclipse-temurin:21-jdk --target=app-container

# Or mount a JDK as a sidecar and use jcmd with PID namespace
```

---

**Q26. Explain Docker health checks for Spring Boot applications.**

**Answer:**

```dockerfile
HEALTHCHECK --interval=15s --timeout=5s --retries=3 --start-period=40s \
  CMD curl -f http://localhost:8080/actuator/health || exit 1
```

| Parameter | Value | Why |
|---|---|---|
| `interval` | 15s | How often to check |
| `timeout` | 5s | Max time for health endpoint to respond |
| `retries` | 3 | Failures before marking unhealthy |
| `start-period` | 40s | Grace period for JVM startup + Spring context initialization |

**Spring Boot Actuator** must be configured:
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health
  endpoint:
    health:
      show-details: never  # Don't expose internals publicly
      probes:
        enabled: true      # Enables /actuator/health/liveness and /readiness
```

**Without curl in Alpine:**
```dockerfile
# Install curl specifically for health checks
RUN apk add --no-cache curl

# Or use wget (pre-installed on Alpine)
HEALTHCHECK CMD wget -qO- http://localhost:8080/actuator/health || exit 1

# Or use Spring Boot's built-in approach with a custom health indicator
```

---

**Q27. What common mistakes do engineers make when dockerizing Java applications?**

**Answer:**

| Mistake | Impact | Fix |
|---|---|---|
| Using `:latest` tag | Unpredictable builds | Pin specific versions |
| Running as root | Security vulnerability | `USER appuser` |
| Single-stage build | 800MB+ images | Multi-stage build |
| Not setting memory limits | JVM sees host memory → OOMKilled | `-XX:MaxRAMPercentage=75` |
| Storing secrets in ENV | Visible in `docker inspect` | Docker secrets / Vault |
| Not using `.dockerignore` | Slow builds, large context | Add `.dockerignore` |
| Shell form ENTRYPOINT | No graceful shutdown | Use exec form `["java", ...]` |
| Fat JAR as single layer | Slow rebuilds | Spring Boot layered JARs |
| No health check | Compose can't determine readiness | Add HEALTHCHECK |
| Logging to files | Logs lost when container dies | Log to stdout/stderr |

---

## Part 2 — Scenario-Based Questions

---

**Scenario 1: Your Spring Boot Docker container keeps getting OOMKilled in production. The container has a 1GB memory limit. How do you investigate and fix?**

**Answer:**

**Step 1 — Verify memory configuration:**
```bash
docker inspect my-container | jq '.[0].HostConfig.Memory'
# Should show 1073741824 (1GB in bytes)

docker exec my-container jcmd 1 VM.flags | grep -i heap
# Check MaxHeapSize — if it's more than ~750MB, that's the problem
```

**Step 2 — Understand JVM memory breakdown:**
```
Container limit:  1024 MB
   Heap (-Xmx):    768 MB  (75%)
   Metaspace:        64 MB
   Thread stacks:    100 threads × 1MB = 100 MB  ← Problem!
   Code cache:        48 MB
   Direct buffers:    32 MB
   GC overhead:       24 MB
   Total:          1036 MB > 1024 MB → OOMKilled
```

**Step 3 — Fix:**
```bash
java -XX:MaxRAMPercentage=65.0 \   # Reduce heap to 65%
     -Xss512k \                     # Halve thread stack size
     -XX:MaxMetaspaceSize=128m \    # Cap metaspace
     -XX:+ExitOnOutOfMemoryError \  # Crash fast, don't hang
     -jar /app.jar
```

**Step 4 — Monitor with `docker stats`:**
```bash
docker stats my-container
# Watch MEM USAGE vs MEM LIMIT — should stay under 90%
```

**Root cause analysis checklist:**
- Too many threads (Tomcat default = 200, each uses 1MB stack)
- Native memory leak (NIO buffers, JNI, Netty)
- Metaspace growth (classloader leak, dynamic proxies)
- Heap set too high relative to container limit

---

**Scenario 2: Your Docker build takes 8 minutes. How do you optimize it?**

**Answer:**

**Diagnosis — identify slow steps:**
```bash
DOCKER_BUILDKIT=1 docker build --progress=plain -t my-app . 2>&1 | tee build.log
grep "DONE\|CACHED" build.log
```

**Common fixes:**

1. **Fix COPY ordering for cache hits:**
```dockerfile
# Before (every source change re-downloads dependencies):
COPY . .
RUN mvn package

# After (dependencies cached):
COPY pom.xml .
RUN mvn dependency:resolve
COPY src ./src
RUN mvn package -DskipTests
```

2. **Use BuildKit cache mounts:**
```dockerfile
# syntax=docker/dockerfile:1
RUN --mount=type=cache,target=/root/.m2/repository \
    mvn package -DskipTests -B
```
This caches the Maven repository across builds — no re-downloads.

3. **Add `.dockerignore`** — eliminate sending `target/`, `.git/`, `node_modules/` to build context.

4. **Use Spring Boot layered JARs** — only the application layer rebuilds.

5. **Pre-build dependency image:**
```dockerfile
# Run weekly to pre-cache dependencies
FROM eclipse-temurin:21-jdk-alpine AS deps
COPY pom.xml .
RUN mvn dependency:resolve

# Daily build uses deps as base
FROM deps AS builder
COPY src ./src
RUN mvn package -DskipTests
```

**Result:** Build drops from 8 minutes to under 1 minute for code-only changes.

---

**Scenario 3: You need to containerize a Spring Boot app that connects to a local PostgreSQL during development but AWS RDS in production. How do you manage this?**

**Answer:**

**Use environment-based configuration with Docker Compose overrides:**

**application.yml (externalized):**
```yaml
spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
```

**docker-compose.yml (base):**
```yaml
services:
  app:
    build: .
    ports:
      - "8080:8080"
```

**docker-compose.dev.yml:**
```yaml
services:
  app:
    environment:
      - DB_URL=jdbc:postgresql://postgres:5432/mydb
      - DB_USERNAME=dev
      - DB_PASSWORD=devpass
    depends_on:
      postgres:
        condition: service_healthy

  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: mydb
      POSTGRES_USER: dev
      POSTGRES_PASSWORD: devpass
    ports:
      - "5432:5432"
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U dev"]
      interval: 5s
      timeout: 3s
      retries: 5
```

**docker-compose.prod.yml:**
```yaml
services:
  app:
    environment:
      - DB_URL=jdbc:postgresql://my-rds.cluster.us-east-1.rds.amazonaws.com:5432/mydb
      - DB_USERNAME_FILE=/run/secrets/db_user
      - DB_PASSWORD_FILE=/run/secrets/db_pass
    deploy:
      resources:
        limits:
          memory: 1G
          cpus: '1.0'
    secrets:
      - db_user
      - db_pass

secrets:
  db_user:
    external: true
  db_pass:
    external: true
```

```bash
# Development
docker compose -f docker-compose.yml -f docker-compose.dev.yml up

# Production
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

---

**Scenario 4: Your team runs integration tests that need a real database. How do you set this up with Docker?**

**Answer:**

**Best approach: Testcontainers library**

```xml
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>postgresql</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-testcontainers</artifactId>
    <scope>test</scope>
</dependency>
```

```java
@SpringBootTest
@Testcontainers
class OrderRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withInitScript("schema.sql");

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void shouldSaveAndRetrieveOrder() {
        Order order = new Order("ORD-001", BigDecimal.valueOf(99.99));
        orderRepository.save(order);

        Optional<Order> found = orderRepository.findById(order.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getAmount()).isEqualByComparingTo("99.99");
    }
}
```

**Why Testcontainers over `docker-compose` for tests:**

| Aspect | Testcontainers | Docker Compose |
|---|---|---|
| Lifecycle | Per-test-class, auto-cleanup | Manual start/stop |
| Isolation | Each test suite gets fresh container | Shared state between runs |
| CI/CD | Just needs Docker daemon | Needs `docker-compose` binary |
| Port conflicts | Random port allocation | Fixed ports can clash |
| Spring Boot integration | `@ServiceConnection` auto-configures | Manual config needed |

---

**Scenario 5: You've deployed your Spring Boot app in Docker and it takes 45 seconds to start. How do you reduce startup time?**

**Answer:**

**Diagnosis:**
```bash
docker logs my-container 2>&1 | grep "Started.*in"
# "Started Application in 45.23 seconds"
```

**Optimization layers:**

| Technique | Impact | Effort |
|---|---|---|
| Lazy initialization | 30-50% faster | Low |
| Spring Boot AOT (GraalVM Native) | 90%+ faster (sub-second) | High |
| CDS (Class Data Sharing) | 15-25% faster | Medium |
| Minimize auto-configuration | 10-20% faster | Low |
| Reduce classpath scanning | 5-15% faster | Low |
| Virtual threads (Java 21+) | Faster request handling | Low |

**Quick wins:**
```yaml
spring:
  main:
    lazy-initialization: true    # Beans created on first use
  jpa:
    defer-datasource-initialization: true
  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.mail.MailAutoConfiguration
      - org.springframework.boot.autoconfigure.quartz.QuartzAutoConfiguration
```

**CDS (Class Data Sharing) in Docker:**
```dockerfile
# Training run to generate CDS archive
FROM eclipse-temurin:21-jre-alpine AS cds
COPY app.jar /app.jar
RUN java -Dspring.context.exit=onRefresh \
    -XX:ArchiveClassesAtExit=/app/app.jsa \
    -jar /app.jar

# Production image using CDS archive
FROM eclipse-temurin:21-jre-alpine
COPY --from=cds /app.jar /app.jar
COPY --from=cds /app/app.jsa /app/app.jsa
ENTRYPOINT ["java", "-XX:SharedArchiveFile=/app/app.jsa", "-jar", "/app.jar"]
```

**GraalVM Native Image (ultimate startup):**
```dockerfile
FROM ghcr.io/graalvm/native-image:21 AS builder
COPY . .
RUN ./mvnw -Pnative native:compile

FROM gcr.io/distroless/base-debian12
COPY --from=builder /target/app /app
ENTRYPOINT ["/app"]
```
Startup: **0.05 seconds** instead of 45 seconds. But: longer build time, limited reflection support.

---

**Scenario 6: Your Docker container health check keeps failing with "connection refused" but the app eventually starts. How do you fix this?**

**Answer:**

The health check starts **before** the Spring Boot app is ready to accept HTTP requests.

**Fix — increase `start-period`:**
```dockerfile
HEALTHCHECK --start-period=60s --interval=15s --timeout=5s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1
```

`start-period` tells Docker: "Don't count failures during this initial window." The JVM needs time to:
1. Load ~10,000+ classes
2. Initialize Spring context
3. Run Flyway migrations
4. Establish connection pools
5. Warm up caches

**Also ensure `curl` is installed:**
```dockerfile
RUN apk add --no-cache curl
```

Or use `wget` (included in Alpine):
```dockerfile
HEALTHCHECK CMD wget -qO- http://localhost:8080/actuator/health || exit 1
```

---

**Scenario 7: You run `docker-compose up` but your Spring Boot app crashes because it can't connect to Kafka. Kafka is in the same Compose file. What's happening?**

**Answer:**

`depends_on` only controls **start order**, not **readiness**. Kafka takes 10-20 seconds to be ready, but your app starts in 5 seconds and immediately tries to connect.

**Fix 1 — Health check condition (recommended):**
```yaml
services:
  app:
    depends_on:
      kafka:
        condition: service_healthy

  kafka:
    image: confluentinc/cp-kafka:7.6.0
    healthcheck:
      test: ["CMD", "kafka-broker-api-versions", "--bootstrap-server", "localhost:9092"]
      interval: 10s
      timeout: 10s
      retries: 5
      start_period: 30s
```

**Fix 2 — Spring Boot retry (complementary):**
```yaml
spring:
  kafka:
    listener:
      missing-topics-fatal: false
    admin:
      fail-fast: false
```

```java
@Configuration
public class KafkaConfig {
    @Bean
    public RetryTopicConfiguration retryableTopic(KafkaTemplate<String, String> template) {
        return RetryTopicConfigurationBuilder
                .newInstance()
                .maxAttempts(3)
                .fixedBackOff(5000)
                .create(template);
    }
}
```

Best practice: Use **both** — Docker health checks for infrastructure readiness AND application-level retry for resilience.

---

**Scenario 8: Your company wants to move from Docker Compose to Kubernetes. What stays the same and what changes?**

**Answer:**

| Concept | Docker Compose | Kubernetes |
|---|---|---|
| Service definition | `docker-compose.yml` | `Deployment` + `Service` YAML |
| Container spec | Same Dockerfile | Same Dockerfile |
| Networking | Docker networks | Services + Ingress |
| Storage | Named volumes | PersistentVolumeClaims |
| Scaling | `replicas: 3` (Swarm) | `replicas: 3` (built-in) |
| Health checks | HEALTHCHECK in Dockerfile | `livenessProbe` + `readinessProbe` |
| Secrets | Docker secrets (file-based) | Kubernetes Secrets (etcd) |
| Config | Environment variables / .env | ConfigMaps |
| Load balancing | Not built-in | Built-in via Service |
| Auto-scaling | Not supported | HPA (Horizontal Pod Autoscaler) |
| Rolling updates | Limited | Built-in with strategy |

**What stays the same:**
- Dockerfiles (unchanged)
- Application code and configuration approach
- Container image registry workflow
- JVM tuning flags

**What changes:**
- Orchestration YAML format
- Networking model (every pod gets an IP)
- Health probes become more sophisticated (liveness vs readiness vs startup)
- Secret management approach
- Deployment strategy (rolling, blue-green, canary)

---

**Scenario 9: You need to debug a Spring Boot container that crashes on startup. You can't exec into it because it exits immediately. How do you investigate?**

**Answer:**

```bash
# 1. Check exit code and logs
docker logs my-container
docker inspect my-container | jq '.[0].State'

# 2. Override entrypoint to keep container alive
docker run -it --entrypoint /bin/sh my-app:1.0

# 3. Inside the container, manually run the app
java -jar /app.jar 2>&1 | head -200

# 4. Check environment variables
docker run --entrypoint env my-app:1.0

# 5. Check if configuration files exist
docker run --entrypoint ls my-app:1.0 -la /app/config/

# 6. Run with extra JVM diagnostics
docker run -e JAVA_OPTS="-verbose:class -Xlog:exceptions=info" my-app:1.0

# 7. Check if the port is already in use
docker run --entrypoint sh my-app:1.0 -c "netstat -tlnp || ss -tlnp"
```

**Common crash causes:**

| Exit Code | Meaning | Likely Cause |
|---|---|---|
| 1 | Application error | Missing config, bad DB URL, port conflict |
| 137 | SIGKILL (OOMKilled) | Memory limit too low |
| 143 | SIGTERM | Graceful shutdown (normal) |
| 139 | SIGSEGV | Native library crash |

---

**Scenario 10: Your CI/CD pipeline builds a Docker image on every commit. Images are accumulating and filling up the registry. How do you manage image lifecycle?**

**Answer:**

**1. Tagging strategy:**
```bash
# Tag with git SHA (immutable, traceable)
docker build -t my-app:${GIT_SHA:0:8} .

# Also tag with semantic version for releases
docker tag my-app:${GIT_SHA:0:8} my-app:1.2.3
docker tag my-app:${GIT_SHA:0:8} my-app:latest
```

**2. Registry cleanup policy (ECR example):**
```json
{
  "rules": [
    {
      "rulePriority": 1,
      "description": "Keep last 10 tagged images",
      "selection": {
        "tagStatus": "tagged",
        "tagPrefixList": ["v"],
        "countType": "imageCountMoreThan",
        "countNumber": 10
      },
      "action": { "type": "expire" }
    },
    {
      "rulePriority": 2,
      "description": "Delete untagged images older than 7 days",
      "selection": {
        "tagStatus": "untagged",
        "countType": "sinceImagePushed",
        "countUnit": "days",
        "countNumber": 7
      },
      "action": { "type": "expire" }
    }
  ]
}
```

**3. Local cleanup:**
```bash
# Remove dangling images
docker image prune -f

# Remove all unused images
docker image prune -a --filter "until=168h"  # Older than 7 days

# Nuclear option (development only)
docker system prune -a --volumes
```

**4. CI/CD optimization — only build when relevant files change:**
```yaml
# GitHub Actions
on:
  push:
    paths:
      - 'src/**'
      - 'pom.xml'
      - 'Dockerfile'
```

---

**Scenario 11: You need to pass configuration files to your Spring Boot container without rebuilding the image. How?**

**Answer:**

**Option 1 — Bind mount configuration:**
```bash
docker run -v /host/config/application-prod.yml:/app/config/application-prod.yml \
           -e SPRING_PROFILES_ACTIVE=prod \
           my-app:1.0
```

Spring Boot automatically picks up config from `./config/` directories.

**Option 2 — Environment variables (for simple values):**
```bash
docker run -e SERVER_PORT=9090 \
           -e SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/mydb \
           my-app:1.0
```

Spring Boot maps `SPRING_DATASOURCE_URL` → `spring.datasource.url` automatically.

**Option 3 — Docker configs (Swarm/K8s):**
```yaml
services:
  app:
    configs:
      - source: app-config
        target: /app/config/application-prod.yml

configs:
  app-config:
    file: ./config/application-prod.yml
```

**Priority order (highest first):**
1. Command-line arguments
2. Environment variables
3. `config/application-{profile}.yml` (external)
4. `application-{profile}.yml` (inside JAR)
5. `application.yml` (inside JAR)

---

**Scenario 12: Your Java container works fine locally but fails in CI with "no space left on device." What do you do?**

**Answer:**

**Diagnosis:**
```bash
# Check Docker disk usage
docker system df
docker system df -v  # Verbose — shows each image/container/volume

# Check build context size
du -sh .    # If this is huge, you're missing .dockerignore
```

**Fixes:**

1. **Clean before build in CI:**
```bash
docker system prune -f
docker builder prune -f
```

2. **Add `.dockerignore`** — prevent sending `.git/`, `target/`, `node_modules/` to daemon.

3. **Use multi-stage builds** — intermediate layers are discarded.

4. **Limit BuildKit cache in CI:**
```bash
DOCKER_BUILDKIT=1 docker build \
  --build-arg BUILDKIT_INLINE_CACHE=1 \
  --cache-from my-app:cache \
  -t my-app:latest .
```

5. **CI configuration — clean workspace:**
```yaml
# GitHub Actions
- name: Free disk space
  run: |
    docker system prune -af
    sudo rm -rf /usr/share/dotnet /usr/local/lib/android
```

---

**Scenario 13: How would you set up remote debugging for a Spring Boot application running in Docker?**

**Answer:**

**1. Add debug JVM flags:**
```dockerfile
ENV JAVA_DEBUG_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"
ENTRYPOINT ["sh", "-c", "java $JAVA_DEBUG_OPTS $JAVA_OPTS -jar /app.jar"]
```

**2. Expose the debug port:**
```yaml
# docker-compose.dev.yml
services:
  app:
    ports:
      - "8080:8080"   # App port
      - "5005:5005"   # Debug port
    environment:
      - JAVA_DEBUG_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005
```

**3. Connect from IntelliJ/VS Code:**
- IntelliJ: Run → Edit Configurations → Remote JVM Debug → Host: `localhost`, Port: `5005`
- VS Code: Add `"type": "java", "request": "attach", "hostName": "localhost", "port": 5005` to launch.json

**Important settings:**
- `suspend=n` — Don't wait for debugger to connect before starting
- `address=*:5005` — Listen on all interfaces (required inside container)
- **Never expose debug port in production** — it allows remote code execution

---

> **Key Takeaways for Docker Interviews:**
> 1. Always use multi-stage builds for Java — your production image should only have JRE + JAR
> 2. Set JVM container-awareness flags — `MaxRAMPercentage=75`, `ExitOnOutOfMemoryError`
> 3. Use exec-form `ENTRYPOINT` for graceful shutdown
> 4. Run as non-root user — never deploy root containers
> 5. Use health checks with adequate `start-period` for JVM warm-up
> 6. Optimize build caching — copy dependency descriptors before source code
> 7. Use Testcontainers for integration testing, not manually managed Docker instances
> 8. Pin image versions — never use `:latest` in production

---

*End of Docker for Java Backend Engineers — Complete Interview Guide*
