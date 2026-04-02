# Chapter 4: Networking

---

## Part A: Theory Questions (20)

---

**Q1: What are the key differences between TCP and UDP?**

| Aspect | TCP | UDP |
|--------|-----|-----|
| Connection | Connection-oriented (3-way handshake) | Connectionless |
| Reliability | Guaranteed delivery, ordering, retransmission | Best-effort, no guarantees |
| Flow Control | Yes (sliding window) | No |
| Overhead | Higher (20-byte header minimum) | Lower (8-byte header) |
| Use Cases | HTTP, FTP, SSH, DB connections | DNS, video streaming, gaming, VoIP |

TCP ensures in-order, reliable delivery at the cost of latency. UDP trades reliability for speed — the application must handle packet loss if needed.

```java
// TCP Server
ServerSocket server = new ServerSocket(8080);
Socket client = server.accept(); // blocks until connection

// UDP Server
DatagramSocket socket = new DatagramSocket(9090);
byte[] buf = new byte[1024];
DatagramPacket packet = new DatagramPacket(buf, buf.length);
socket.receive(packet); // blocks until datagram arrives
```

⚡ **Follow-up Trap:** "Is DNS always UDP?" — DNS uses UDP for queries under 512 bytes but falls back to TCP for zone transfers and large responses (EDNS extends UDP limit to ~4096 bytes).

💡 **Real-world Insight:** gRPC uses HTTP/2 over TCP, but Google's QUIC protocol (used in HTTP/3) runs over UDP to avoid TCP's head-of-line blocking while implementing its own reliability layer.

---

**Q2: Explain the TCP 3-way handshake and 4-way teardown.**

**3-Way Handshake (Connection Establishment):**
1. **SYN** — Client sends SYN with initial sequence number (ISN)
2. **SYN-ACK** — Server responds with its own ISN and ACKs client's ISN+1
3. **ACK** — Client ACKs server's ISN+1. Connection established.

**4-Way Teardown (Connection Termination):**
1. **FIN** — Initiator signals it's done sending
2. **ACK** — Receiver acknowledges the FIN
3. **FIN** — Receiver signals it's also done sending
4. **ACK** — Initiator acknowledges. Connection enters TIME_WAIT (2×MSL)

⚡ **Follow-up Trap:** "Why TIME_WAIT?" — It prevents delayed packets from a previous connection being interpreted as part of a new connection on the same port. It lasts 2×MSL (Maximum Segment Lifetime), typically 60 seconds. High TIME_WAIT counts on servers indicate rapid short-lived connections — use connection pooling.

💡 **Real-world Insight:** In microservices with heavy inter-service calls, excessive TIME_WAIT sockets can exhaust ephemeral ports. Solutions: enable `SO_REUSEADDR`, use connection pooling (HikariCP, Apache HttpClient pool), or switch to HTTP/2 multiplexing.

---

**Q3: What is the difference between HTTP/1.1, HTTP/2, and HTTP/3?**

| Feature | HTTP/1.1 | HTTP/2 | HTTP/3 |
|---------|----------|--------|--------|
| Transport | TCP | TCP | QUIC (over UDP) |
| Multiplexing | No (one request per connection) | Yes (streams over single connection) | Yes |
| Header Compression | No | HPACK | QPACK |
| Server Push | No | Yes | Yes |
| Head-of-Line Blocking | Yes (at HTTP & TCP level) | Solved at HTTP level, still at TCP | Solved at both levels |
| TLS | Optional | Effectively required (TLS 1.2+) | Built-in (TLS 1.3) |

⚡ **Follow-up Trap:** "HTTP/2 solves head-of-line blocking completely, right?" — No. HTTP/2 solves it at the application layer via multiplexing, but a single lost TCP packet still blocks all streams at the transport layer. HTTP/3 uses QUIC over UDP where each stream has independent loss recovery.

💡 **Real-world Insight:** Spring Boot with embedded Tomcat supports HTTP/2 via `server.http2.enabled=true`. For HTTP/3, you'd typically terminate it at a CDN/load balancer (Cloudflare, nginx with quiche) rather than in the Java application.

---

**Q4: How does `ServerSocket` and `Socket` work in Java?**

`ServerSocket` listens on a port and accepts incoming connections. Each `accept()` call returns a `Socket` representing a client connection with its own input/output streams.

```java
// Server
try (ServerSocket serverSocket = new ServerSocket(8080)) {
    while (true) {
        Socket clientSocket = serverSocket.accept(); // blocking call
        new Thread(() -> handleClient(clientSocket)).start();
    }
}

private void handleClient(Socket socket) {
    try (BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream()));
         PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
        String line;
        while ((line = in.readLine()) != null) {
            out.println("Echo: " + line);
        }
    } catch (IOException e) {
        e.printStackTrace();
    }
}
```

⚡ **Follow-up Trap:** "What's wrong with thread-per-connection?" — It doesn't scale. 10,000 connections = 10,000 threads, each consuming ~1MB stack space. Use `java.nio` with `Selector` for non-blocking I/O, or frameworks like Netty for event-driven architecture.

---

**Q5: What is the difference between URL, URI, and URN?**

- **URI (Uniform Resource Identifier):** Superset — identifies a resource. Can be a URL or URN.
- **URL (Uniform Resource Locator):** Specifies *where* and *how* to access a resource. `https://api.example.com/users/1`
- **URN (Uniform Resource Name):** Specifies a *name* in a namespace. `urn:isbn:0451450523`

```java
URI uri = new URI("https://api.example.com/users?page=1#section");
uri.getScheme();    // "https"
uri.getHost();      // "api.example.com"
uri.getPath();      // "/users"
uri.getQuery();     // "page=1"
uri.getFragment();  // "section"

URL url = uri.toURL();
HttpURLConnection conn = (HttpURLConnection) url.openConnection();
```

⚡ **Follow-up Trap:** "Should I use `HttpURLConnection` in production?" — Prefer `java.net.http.HttpClient` (Java 11+) or libraries like OkHttp/Apache HttpClient. `HttpURLConnection` has a clunky API, poor error handling, and no built-in connection pooling.

---

**Q6: What are the main HTTP methods and their idempotency guarantees?**

| Method | Purpose | Idempotent | Safe | Has Body |
|--------|---------|------------|------|----------|
| GET | Retrieve resource | Yes | Yes | No |
| POST | Create resource / trigger action | **No** | No | Yes |
| PUT | Replace entire resource | Yes | No | Yes |
| PATCH | Partial update | **No** (can be) | No | Yes |
| DELETE | Remove resource | Yes | No | Optional |
| HEAD | GET without body (metadata) | Yes | Yes | No |
| OPTIONS | Discover allowed methods | Yes | Yes | No |

**Idempotent** means calling it N times produces the same result as calling it once. PUT replacing a resource with the same data is idempotent. POST creating a new resource each time is not.

⚡ **Follow-up Trap:** "Is DELETE truly idempotent?" — The first DELETE removes the resource (200/204). Subsequent calls return 404. The *server state* is the same after all calls (resource gone), so it's idempotent — the response code difference doesn't violate idempotency.

💡 **Real-world Insight:** PATCH *can* be idempotent if it sets absolute values (`{"status": "active"}`), but isn't if it's relative (`{"balance": "+100"}`). Design your PATCH payloads to be idempotent when possible.

---

**Q7: Explain important HTTP status codes a backend dev must know.**

| Code | Meaning | When to Use |
|------|---------|-------------|
| 200 | OK | Successful GET/PUT/PATCH |
| 201 | Created | Successful POST that created a resource |
| 204 | No Content | Successful DELETE |
| 301 | Moved Permanently | URL permanently changed |
| 302 | Found (Temporary Redirect) | Temporary redirect |
| 400 | Bad Request | Malformed syntax, validation failure |
| 401 | Unauthorized | Missing/invalid authentication |
| 403 | Forbidden | Authenticated but lacks permission |
| 404 | Not Found | Resource doesn't exist |
| 405 | Method Not Allowed | Wrong HTTP method |
| 409 | Conflict | Concurrent modification conflict |
| 429 | Too Many Requests | Rate limit exceeded |
| 500 | Internal Server Error | Unhandled server exception |
| 502 | Bad Gateway | Upstream service returned invalid response |
| 503 | Service Unavailable | Server overloaded or in maintenance |
| 504 | Gateway Timeout | Upstream service didn't respond in time |

⚡ **Follow-up Trap:** "What's the difference between 401 and 403?" — 401 means "I don't know who you are" (missing/bad credentials). 403 means "I know who you are, but you're not allowed." Retrying 401 with valid credentials may succeed; retrying 403 with the same identity won't.

---

**Q8: Explain the HTTPS/TLS handshake.**

1. **Client Hello** — Client sends supported TLS versions, cipher suites, and a random number
2. **Server Hello** — Server selects TLS version and cipher suite, sends its certificate and random number
3. **Certificate Verification** — Client validates server certificate against trusted CAs
4. **Key Exchange** — Client generates pre-master secret, encrypts with server's public key (RSA) or they derive keys via Diffie-Hellman
5. **Session Keys** — Both sides derive symmetric session keys from the pre-master secret and randoms
6. **Finished** — Both send encrypted "Finished" messages to verify the handshake

TLS 1.3 reduces this to a **1-RTT handshake** (or 0-RTT for resumption) by combining steps.

```java
// Java HTTPS client
HttpClient client = HttpClient.newBuilder()
    .sslContext(SSLContext.getDefault())
    .connectTimeout(Duration.ofSeconds(5))
    .build();

HttpRequest request = HttpRequest.newBuilder()
    .uri(URI.create("https://api.example.com/data"))
    .build();

HttpResponse<String> response = client.send(request, 
    HttpResponse.BodyHandlers.ofString());
```

💡 **Real-world Insight:** In microservices, mTLS (mutual TLS) authenticates both client and server. Service meshes like Istio handle mTLS automatically between pods, eliminating the need for application-level certificate management.

---

**Q9: How does DNS resolution work?**

1. **Browser cache** — Check local DNS cache
2. **OS resolver cache** — Check `/etc/hosts` and OS DNS cache
3. **Recursive resolver** — ISP's DNS server (or 8.8.8.8)
4. **Root nameserver** — Returns address of TLD server (e.g., `.com`)
5. **TLD nameserver** — Returns address of authoritative nameserver
6. **Authoritative nameserver** — Returns the actual IP address

DNS records: **A** (IPv4), **AAAA** (IPv6), **CNAME** (alias), **MX** (mail), **NS** (nameserver), **TXT** (metadata/verification), **SRV** (service discovery).

```java
// Java DNS lookup
InetAddress[] addresses = InetAddress.getAllByName("api.example.com");
for (InetAddress addr : addresses) {
    System.out.println(addr.getHostAddress());
}
```

⚡ **Follow-up Trap:** "Does Java cache DNS indefinitely?" — Yes, by default the JVM caches successful DNS lookups **forever** (TTL = -1) when a SecurityManager is installed. Set `networkaddress.cache.ttl=30` in `java.security` or via `-Dsun.net.inetaddr.ttl=30` for dynamic environments like AWS where IPs change.

---

**Q10: What are WebSockets and how do they differ from HTTP?**

| Aspect | HTTP | WebSocket |
|--------|------|-----------|
| Communication | Request-Response | Full-duplex, bidirectional |
| Connection | Short-lived (or keep-alive) | Persistent |
| Overhead | Headers on every request | Minimal framing after handshake |
| Protocol | `http://` / `https://` | `ws://` / `wss://` |
| Use Case | REST APIs, page loads | Chat, live feeds, gaming, notifications |

WebSocket starts as an HTTP upgrade request:
```
GET /chat HTTP/1.1
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==
```

Server responds with `101 Switching Protocols`, and the connection becomes a persistent WebSocket.

💡 **Real-world Insight:** Spring Boot supports WebSockets via `@ServerEndpoint` (JSR 356) or Spring's `WebSocketHandler`. For scalable real-time systems, consider STOMP over WebSocket with a message broker (RabbitMQ/Redis) for pub/sub across multiple server instances.

---

**Q11: What is connection pooling and why is it important?**

Connection pooling maintains a cache of reusable connections (TCP, DB, HTTP) to avoid the overhead of creating and destroying connections for each request.

**Cost of a new TCP connection:**
- DNS lookup (~5-50ms)
- TCP handshake (~1 RTT, ~10-100ms)
- TLS handshake (~1-2 RTTs, ~20-200ms)
- Total: 35-350ms per connection

```java
// Apache HttpClient with connection pool
PoolingHttpClientConnectionManager cm = 
    new PoolingHttpClientConnectionManager();
cm.setMaxTotal(200);              // max total connections
cm.setDefaultMaxPerRoute(20);     // max per host

CloseableHttpClient httpClient = HttpClients.custom()
    .setConnectionManager(cm)
    .build();
```

⚡ **Follow-up Trap:** "Can you pool too aggressively?" — Yes. Too many idle connections waste server resources and file descriptors. Too few cause request queuing. Monitor pool metrics: active, idle, wait time, timeouts. HikariCP recommends pool size = `(core_count * 2) + effective_spindle_count` for DB pools.

---

**Q12: What is HTTP keep-alive and how does it work?**

HTTP/1.1 defaults to persistent connections (`Connection: keep-alive`). The TCP connection stays open for multiple request-response cycles instead of closing after each one.

**Without keep-alive:** Each request = new TCP + TLS handshake → high latency.
**With keep-alive:** Multiple requests reuse the same connection → reduced latency.

Server sends `Keep-Alive: timeout=5, max=100` to indicate it'll keep the connection open for 5 seconds of inactivity, up to 100 requests.

⚡ **Follow-up Trap:** "Is keep-alive the same as HTTP/2 multiplexing?" — No. Keep-alive reuses a connection *sequentially* (one request at a time per connection). HTTP/2 multiplexes *concurrent* requests over a single connection via streams.

---

**Q13: Explain the different timeout types in network programming.**

| Timeout | What It Controls | Typical Value |
|---------|-----------------|---------------|
| **Connect Timeout** | Time to establish TCP connection | 3-5 seconds |
| **Read/Socket Timeout** | Time waiting for data after connection is established | 10-30 seconds |
| **Idle Timeout** | Time a pooled connection sits unused before eviction | 30-60 seconds |
| **Request Timeout** | Total time for entire request (connect + send + receive) | 30-60 seconds |
| **Connection TTL** | Max lifetime of a pooled connection | 5-30 minutes |

```java
// Java 11+ HttpClient
HttpClient client = HttpClient.newBuilder()
    .connectTimeout(Duration.ofSeconds(5))
    .build();

HttpRequest request = HttpRequest.newBuilder()
    .uri(URI.create("https://api.example.com/data"))
    .timeout(Duration.ofSeconds(30)) // request timeout
    .build();

// Apache HttpClient
RequestConfig config = RequestConfig.custom()
    .setConnectTimeout(5000)
    .setSocketTimeout(30000)
    .setConnectionRequestTimeout(3000) // time to get conn from pool
    .build();
```

💡 **Real-world Insight:** Always set all three timeouts. Missing a read timeout is the #1 cause of thread exhaustion — a thread blocks indefinitely waiting for a response that never comes, eventually exhausting the thread pool.

---

**Q14: What is the difference between L4 and L7 load balancing?**

| Aspect | L4 (Transport Layer) | L7 (Application Layer) |
|--------|---------------------|----------------------|
| Operates on | TCP/UDP (IP + port) | HTTP (headers, URL, cookies) |
| Speed | Faster (less inspection) | Slower (deep packet inspection) |
| Routing | Based on IP/port | Based on URL path, headers, cookies |
| SSL Termination | No (pass-through) | Yes |
| Examples | AWS NLB, HAProxy (TCP mode) | AWS ALB, nginx, HAProxy (HTTP mode) |

**L4** forwards raw TCP connections — it can't inspect HTTP content. Useful for non-HTTP protocols or when you need raw speed.

**L7** understands HTTP — it can route `/api/*` to backend services and `/static/*` to CDN, add/remove headers, terminate SSL, and do content-based routing.

⚡ **Follow-up Trap:** "Which is 'better'?" — Neither. Use L4 for high-throughput TCP/UDP traffic (gaming, databases). Use L7 for HTTP APIs where you need path-based routing, SSL termination, or WAF integration. Many architectures use both: L4 in front of L7 load balancers.

---

**Q15: What is the difference between a proxy and a reverse proxy?**

| Aspect | Forward Proxy | Reverse Proxy |
|--------|--------------|---------------|
| Sits in front of | Clients | Servers |
| Client knows about it | Yes (configured in browser/OS) | No (transparent) |
| Purpose | Anonymity, caching, filtering | Load balancing, SSL termination, caching |
| Examples | Squid, corporate proxies | nginx, HAProxy, Envoy, AWS ALB |

**Forward proxy:** Client → Proxy → Internet. The proxy acts on behalf of the client. The server doesn't know the real client IP.

**Reverse proxy:** Internet → Reverse Proxy → Backend Servers. The proxy acts on behalf of servers. The client doesn't know which backend served the request.

💡 **Real-world Insight:** In Spring Boot microservices, an API Gateway (Spring Cloud Gateway, Kong) acts as a reverse proxy — routing, rate limiting, authentication, and circuit breaking in one layer.

---

**Q16: What is CORS and why does it exist?**

**CORS (Cross-Origin Resource Sharing)** is a browser security mechanism that restricts web pages from making requests to a different origin (scheme + host + port) than the one that served the page.

A request from `https://frontend.com` to `https://api.backend.com` is cross-origin. The browser sends a **preflight OPTIONS request** to check if the server allows it.

```
OPTIONS /api/users HTTP/1.1
Origin: https://frontend.com
Access-Control-Request-Method: POST
Access-Control-Request-Headers: Content-Type

HTTP/1.1 200 OK
Access-Control-Allow-Origin: https://frontend.com
Access-Control-Allow-Methods: GET, POST, PUT, DELETE
Access-Control-Allow-Headers: Content-Type, Authorization
Access-Control-Max-Age: 3600
```

```java
// Spring Boot CORS configuration
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("https://frontend.com")
            .allowedMethods("GET", "POST", "PUT", "DELETE")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
    }
}
```

⚡ **Follow-up Trap:** "Can I just set `Access-Control-Allow-Origin: *`?" — That disables CORS protection entirely. Worse, you **cannot** use `*` with `allowCredentials(true)` — the browser will reject it. Always whitelist specific origins in production.

---

**Q17: How does `java.net.http.HttpClient` (Java 11+) differ from `HttpURLConnection`?**

| Feature | `HttpURLConnection` | `HttpClient` (Java 11+) |
|---------|---------------------|--------------------------|
| API Style | Imperative, verbose | Fluent builder pattern |
| Async Support | No | Yes (`sendAsync` returns `CompletableFuture`) |
| HTTP/2 | No | Yes (built-in) |
| WebSocket | No | Yes (`WebSocket.Builder`) |
| Connection Pooling | Basic | Built-in |
| Immutability | Mutable | Immutable, thread-safe |

```java
HttpClient client = HttpClient.newBuilder()
    .version(HttpClient.Version.HTTP_2)
    .followRedirects(HttpClient.Redirect.NORMAL)
    .connectTimeout(Duration.ofSeconds(5))
    .build();

// Async request
client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
    .thenApply(HttpResponse::body)
    .thenAccept(System.out::println)
    .join();
```

💡 **Real-world Insight:** `HttpClient` is suitable for lightweight use. For production microservices with retry policies, circuit breakers, and observability, use Resilience4j + WebClient (reactive) or OkHttp/Apache HttpClient with interceptors.

---

**Q18: What is the Nagle's Algorithm and how does it affect latency?**

Nagle's Algorithm buffers small TCP packets and sends them together to reduce overhead. It waits until either:
- The buffer reaches MSS (Maximum Segment Size), or
- An ACK for the previous packet is received

This is efficient for bulk transfers but adds latency for small, frequent messages (like real-time protocols).

```java
// Disable Nagle's Algorithm for low-latency
socket.setTcpNoDelay(true);
```

⚡ **Follow-up Trap:** "Should I always disable it?" — No. Disabling it (`TCP_NODELAY=true`) sends every tiny write as a separate TCP packet, increasing network overhead. Only disable for latency-sensitive applications (trading systems, gaming, interactive protocols). For HTTP APIs behind a reverse proxy, the default is usually fine.

---

**Q19: What is the difference between blocking, non-blocking, and asynchronous I/O in Java?**

| Model | Java API | Thread Behavior | Scalability |
|-------|----------|----------------|-------------|
| **Blocking (BIO)** | `java.io` / `ServerSocket` | Thread blocks on read/write | 1 thread per connection |
| **Non-blocking (NIO)** | `java.nio` / `Selector` | Thread polls for readiness | 1 thread handles many connections |
| **Asynchronous (AIO)** | `java.nio.channels.AsynchronousSocketChannel` | OS notifies on completion | Callback/Future based |

```java
// NIO with Selector
Selector selector = Selector.open();
ServerSocketChannel serverChannel = ServerSocketChannel.open();
serverChannel.configureBlocking(false);
serverChannel.bind(new InetSocketAddress(8080));
serverChannel.register(selector, SelectionKey.OP_ACCEPT);

while (true) {
    selector.select(); // blocks until events are ready
    Set<SelectionKey> keys = selector.selectedKeys();
    for (SelectionKey key : keys) {
        if (key.isAcceptable()) { /* accept */ }
        if (key.isReadable()) { /* read */ }
    }
    keys.clear();
}
```

💡 **Real-world Insight:** Netty uses NIO Selectors under the hood but provides a much higher-level API. Spring WebFlux uses Netty for non-blocking HTTP. Virtual Threads (Java 21) are changing the game — you get blocking-style code with non-blocking scalability.

---

**Q20: How do Virtual Threads (Java 21) change network programming?**

Virtual Threads (Project Loom) allow blocking I/O code to scale like non-blocking code. When a virtual thread blocks on I/O, the carrier (platform) thread is released to handle other virtual threads.

```java
// Before: Thread-per-request with platform threads (limited ~2000)
ExecutorService executor = Executors.newFixedThreadPool(200);

// After: Virtual threads (millions possible)
ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

try (var server = new ServerSocket(8080)) {
    while (true) {
        Socket socket = server.accept();
        executor.submit(() -> handleClient(socket)); // virtual thread
    }
}
```

You write simple, blocking code (`socket.read()`, `connection.query()`), but the runtime schedules millions of virtual threads across a few platform threads.

⚡ **Follow-up Trap:** "Can I use synchronized blocks with virtual threads?" — Be cautious. `synchronized` pins the virtual thread to its carrier, defeating the purpose. Prefer `ReentrantLock` which supports virtual thread unmounting during contention.

💡 **Real-world Insight:** Spring Boot 3.2+ supports virtual threads via `spring.threads.virtual.enabled=true`. Tomcat, Jetty, and Undertow all support virtual thread executors. This eliminates the need for reactive programming (WebFlux) in many scenarios.

---

## Part B: Scenario Questions (15)

---

**Q21: Your API call to an external service hangs for 30 seconds. What's happening and how do you prevent it?**

**Root causes (in order of likelihood):**
1. **No read timeout configured** — The client connected successfully but the server is slow or unresponsive. The thread blocks indefinitely on `read()`.
2. **DNS resolution hanging** — DNS server is unreachable or slow.
3. **Connection pool exhaustion** — All connections are in use; new requests queue waiting for a free connection.
4. **Server-side issue** — External service is under heavy load, deadlocked, or doing a long DB query.
5. **Network issue** — Firewall silently dropping packets (no RST, no timeout).

**Prevention:**
```java
// ALWAYS set all timeouts
HttpClient client = HttpClient.newBuilder()
    .connectTimeout(Duration.ofSeconds(3))
    .build();

HttpRequest request = HttpRequest.newBuilder()
    .uri(URI.create("https://external-api.com/data"))
    .timeout(Duration.ofSeconds(10))
    .build();

// With Resilience4j circuit breaker
CircuitBreaker cb = CircuitBreaker.ofDefaults("externalService");
Supplier<String> decorated = CircuitBreaker.decorateSupplier(cb, 
    () -> client.send(request, BodyHandlers.ofString()).body());
```

**Checklist:** Connect timeout (3-5s) + Read timeout (10-30s) + Circuit breaker + Retry with backoff + Fallback response.

---

**Q22: A REST API returns HTTP 200 for all responses, including errors (with an error field in the body). Why is this bad?**

**Problems:**
1. **Breaks HTTP contract** — Clients, proxies, CDNs, and monitoring tools rely on status codes. A 200 with `{"error": "not found"}` looks like success.
2. **Caching issues** — CDNs/proxies may cache error responses as valid data.
3. **Monitoring blind spots** — Dashboards tracking 5xx rates will show 0% errors even when the system is failing.
4. **Client complexity** — Every client must parse the body to detect errors instead of checking status codes.
5. **Retry logic breaks** — Libraries like Resilience4j retry on 5xx/timeout but won't retry a 200.

**Correct approach:**
```java
// BAD — 200 for everything
@GetMapping("/users/{id}")
public ResponseEntity<?> getUser(@PathVariable Long id) {
    User user = userService.findById(id);
    if (user == null) {
        return ResponseEntity.ok(Map.of("error", "User not found")); // WRONG
    }
    return ResponseEntity.ok(user);
}

// GOOD — proper status codes
@GetMapping("/users/{id}")
public ResponseEntity<?> getUser(@PathVariable Long id) {
    User user = userService.findById(id);
    if (user == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(new ErrorResponse("USER_NOT_FOUND", "User not found"));
    }
    return ResponseEntity.ok(user);
}
```

💡 **Real-world Insight:** Some legacy APIs (notably older SOAP-to-REST wrappers) return 200 for everything. If you're stuck consuming such an API, wrap it in a client that checks the body and throws appropriate exceptions.

---

**Q23: You see "Connection reset by peer" in logs. Diagnose.**

This means the remote side sent a TCP RST (reset) packet, forcibly closing the connection.

**Common causes:**
1. **Server closed idle connection** — The server's keep-alive timeout expired, but the client tried to reuse the stale connection. Fix: align client idle timeout to be shorter than server's.
2. **Server crashed or restarted** — The OS sends RST for connections to processes that no longer exist.
3. **Load balancer timeout** — An ALB/nginx closed the connection after its idle timeout (default 60s). The backend's timeout should be shorter.
4. **Firewall/NAT dropping connections** — Stateful firewalls drop idle connections after their timeout (often 5 min). The RST comes when the client tries to reuse.
5. **Application error** — Server code closed the socket without reading all data, or threw an unhandled exception.

**Diagnosis steps:**
```bash
# Check if it's intermittent or consistent
grep "Connection reset" app.log | awk '{print $1}' | sort | uniq -c

# Check connection pool metrics
# - Active connections
# - Idle connections  
# - Connection age

# Network-level diagnosis
tcpdump -i eth0 'tcp[tcpflags] & tcp-rst != 0' -nn
```

**Fix:** Configure connection pool to validate connections before reuse (`testOnBorrow`), set idle timeout below server/LB timeout, and implement retry logic for transient resets.

---

**Q24: Why is HTTP/2 faster than HTTP/1.1? When might you still use HTTP/1.1?**

**Why HTTP/2 is faster:**
1. **Multiplexing** — Multiple requests/responses on a single TCP connection simultaneously, no head-of-line blocking at HTTP level.
2. **Header compression (HPACK)** — HTTP headers are often 500-800 bytes per request. HPACK compresses them to ~20-50 bytes using Huffman encoding and a dynamic table.
3. **Binary framing** — HTTP/2 frames are binary (vs text in HTTP/1.1), enabling efficient parsing.
4. **Stream prioritization** — Client can indicate which resources are more important.
5. **Server push** — Server can proactively send resources the client will need.

**When HTTP/1.1 is still used:**
- **Server-Sent Events (SSE)** — HTTP/2 SSE works but some proxies handle HTTP/1.1 SSE better.
- **Simple debugging** — HTTP/1.1 is human-readable; HTTP/2 binary frames require tools.
- **Legacy proxies/firewalls** — Some corporate environments don't support HTTP/2.
- **WebSocket upgrades** — HTTP/1.1 `Upgrade` header is the standard way (though HTTP/2 has extended CONNECT).
- **Very simple services** — If you make one request per connection, multiplexing adds no benefit.

---

**Q25: Your microservice makes 100 HTTP calls per second to another service. Response times are spiking. What do you check?**

**Investigation order:**
1. **Connection pool sizing** — Are requests queuing for connections? Check `ConnectionRequestTimeout` exceptions.
2. **DNS caching** — Is each request doing a DNS lookup? JVM DNS cache TTL might be 0.
3. **Thread pool exhaustion** — Are all handler threads blocked waiting on HTTP responses?
4. **Keep-alive disabled** — Each request may be doing TCP+TLS handshake (~100ms overhead × 100 = 10s of overhead).
5. **SSL session caching** — TLS handshake for every connection is expensive. Ensure session resumption.
6. **Target service health** — The downstream service might be slow (check its latency metrics).

```java
// Optimized Apache HttpClient for high-throughput
PoolingHttpClientConnectionManager cm = 
    new PoolingHttpClientConnectionManager();
cm.setMaxTotal(200);
cm.setDefaultMaxPerRoute(50); // per-host limit

// Evict stale connections
cm.setValidateAfterInactivity(2000); // validate after 2s idle

RequestConfig config = RequestConfig.custom()
    .setConnectTimeout(3000)
    .setSocketTimeout(10000)
    .setConnectionRequestTimeout(1000) // fail fast if pool exhausted
    .build();
```

💡 **Real-world Insight:** Switch to HTTP/2 — one connection handles all 100 concurrent requests via multiplexing. Or use gRPC (HTTP/2 based) for inter-service communication with protobuf serialization for smaller payloads.

---

**Q26: You're designing a REST API. A client creates an order, but the network drops before the response. The client retries. How do you prevent duplicate orders?**

**Idempotency Key Pattern:**

```java
@PostMapping("/orders")
public ResponseEntity<Order> createOrder(
        @RequestHeader("Idempotency-Key") String idempotencyKey,
        @RequestBody OrderRequest request) {
    
    // Check if this key was already processed
    Optional<Order> existing = orderService.findByIdempotencyKey(idempotencyKey);
    if (existing.isPresent()) {
        return ResponseEntity.ok(existing.get()); // return cached response
    }
    
    Order order = orderService.createOrder(request, idempotencyKey);
    return ResponseEntity.status(HttpStatus.CREATED).body(order);
}
```

The client generates a UUID as the idempotency key and sends it with every retry. The server checks if it's already processed that key and returns the cached response.

⚡ **Follow-up Trap:** "Where do you store the idempotency key?" — In the database with a unique constraint, or in Redis with TTL. It must be checked atomically with the order creation (same transaction or using `SETNX` in Redis).

---

**Q27: A WebSocket connection drops every 60 seconds. What's happening?**

**Most likely cause:** A proxy, load balancer, or CDN is closing idle WebSocket connections after its timeout (commonly 60s).

**Diagnosis:**
- Check nginx config: `proxy_read_timeout 60s;` (default)
- Check AWS ALB: idle timeout defaults to 60s
- Check Cloudflare: WebSocket timeout is 100s

**Fix: Implement ping/pong heartbeat:**
```java
// Spring WebSocket
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(myHandler(), "/ws")
            .setAllowedOrigins("https://frontend.com");
    }
}

// Client-side heartbeat (JavaScript)
// setInterval(() => ws.send(JSON.stringify({type: "ping"})), 30000);
```

Also increase proxy timeouts:
```nginx
location /ws {
    proxy_pass http://backend;
    proxy_http_version 1.1;
    proxy_set_header Upgrade $http_upgrade;
    proxy_set_header Connection "upgrade";
    proxy_read_timeout 300s;  # Increase to 5 minutes
}
```

---

**Q28: Your service calls a third-party API that is rate-limited to 100 requests/minute. How do you handle this?**

**Strategy: Token Bucket / Client-Side Rate Limiting + Retry with Backoff**

```java
// Using Resilience4j RateLimiter
RateLimiterConfig config = RateLimiterConfig.custom()
    .limitForPeriod(100)            // 100 calls
    .limitRefreshPeriod(Duration.ofMinutes(1))
    .timeoutDuration(Duration.ofSeconds(5)) // wait up to 5s for permit
    .build();

RateLimiter rateLimiter = RateLimiter.of("thirdPartyApi", config);

Supplier<String> restricted = RateLimiter.decorateSupplier(rateLimiter,
    () -> callThirdPartyApi());

// Handle 429 responses with exponential backoff
RetryConfig retryConfig = RetryConfig.custom()
    .maxAttempts(3)
    .waitDuration(Duration.ofSeconds(2))
    .retryOnResult(r -> r.statusCode() == 429)
    .intervalFunction(IntervalFunction.ofExponentialBackoff(1000, 2))
    .build();
```

**Additional strategies:**
- **Request queuing** — Enqueue requests and drain at 100/min
- **Caching** — Cache responses to reduce call count
- **Batch API** — If available, batch multiple items in one call
- **Respect `Retry-After` header** — The 429 response often includes when to retry

---

**Q29: You need to call 5 independent external APIs and aggregate the results. How do you optimize this?**

**Make calls in parallel instead of sequential:**

```java
HttpClient client = HttpClient.newHttpClient();

List<HttpRequest> requests = List.of(
    HttpRequest.newBuilder(URI.create("https://api1.com/data")).build(),
    HttpRequest.newBuilder(URI.create("https://api2.com/data")).build(),
    HttpRequest.newBuilder(URI.create("https://api3.com/data")).build(),
    HttpRequest.newBuilder(URI.create("https://api4.com/data")).build(),
    HttpRequest.newBuilder(URI.create("https://api5.com/data")).build()
);

// Parallel async calls
List<CompletableFuture<String>> futures = requests.stream()
    .map(req -> client.sendAsync(req, BodyHandlers.ofString())
        .thenApply(HttpResponse::body)
        .orTimeout(5, TimeUnit.SECONDS)             // per-call timeout
        .exceptionally(ex -> "fallback-response"))   // graceful degradation
    .toList();

// Wait for all and aggregate
List<String> results = futures.stream()
    .map(CompletableFuture::join)
    .toList();
```

**Sequential:** 5 × 200ms = 1000ms.  
**Parallel:** max(200ms) = 200ms.

⚡ **Follow-up Trap:** "What if one API is slow?" — Use `orTimeout()` or `completeOnTimeout()` to cap individual calls. Combine with `exceptionally()` for fallback values so one failure doesn't block the aggregate.

---

**Q30: Explain how you would debug a `javax.net.ssl.SSLHandshakeException`.**

**Common causes and diagnosis:**

1. **Certificate expired** — Check with `openssl s_client -connect host:443`
2. **Self-signed certificate** — Server cert not in client's truststore
3. **Hostname mismatch** — Cert's CN/SAN doesn't match the requested hostname
4. **TLS version mismatch** — Server requires TLS 1.2+ but client offers TLS 1.0
5. **Cipher suite mismatch** — No common cipher between client and server
6. **Missing intermediate CA** — Server doesn't send the full certificate chain

```bash
# Diagnose with OpenSSL
openssl s_client -connect api.example.com:443 -servername api.example.com

# Java debug flag — shows full TLS handshake
java -Djavax.net.debug=ssl:handshake -jar app.jar
```

```java
// Import custom cert into truststore
keytool -importcert -file server.crt -alias myserver \
    -keystore $JAVA_HOME/lib/security/cacerts -storepass changeit

// Or use custom SSLContext in code
SSLContext sslContext = SSLContext.getInstance("TLS");
TrustManagerFactory tmf = TrustManagerFactory.getInstance("X509");
KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
ks.load(new FileInputStream("custom-truststore.jks"), "password".toCharArray());
tmf.init(ks);
sslContext.init(null, tmf.getTrustManagers(), null);
```

💡 **Real-world Insight:** Never disable certificate verification in production (`TrustAllCerts`). It's a common quick fix during development that silently opens you to MITM attacks if it gets to production.

---

**Q31: Your REST API works fine with Postman but fails from the browser. What's wrong?**

**Almost certainly CORS.**

The browser enforces Same-Origin Policy. Postman doesn't — it's not a browser and doesn't enforce CORS.

**Diagnosis:**
1. Open browser DevTools → Network tab → Look for a failed **OPTIONS** preflight request
2. Check the console for: `Access to XMLHttpRequest at 'X' from origin 'Y' has been blocked by CORS policy`

**Common fixes:**
- Server doesn't return `Access-Control-Allow-Origin` header
- Server doesn't handle OPTIONS preflight requests
- `Access-Control-Allow-Headers` missing required headers like `Authorization` or `Content-Type`
- Using `*` with `credentials: include` (not allowed)

Other possibilities if CORS is configured:
- **Mixed content** — Browser blocks HTTP requests from HTTPS pages
- **Cookie/auth differences** — Browser sends cookies and CSRF tokens; Postman doesn't
- **Content-Type** — Browser may send `application/x-www-form-urlencoded` instead of `application/json`

---

**Q32: How would you implement health checks for a microservice that depends on a database and an external API?**

```java
@RestController
public class HealthController {

    @Autowired private DataSource dataSource;
    @Autowired private ExternalApiClient apiClient;

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = new LinkedHashMap<>();
        boolean allHealthy = true;

        // Database check
        try (Connection conn = dataSource.getConnection()) {
            conn.isValid(2); // 2 second timeout
            health.put("database", "UP");
        } catch (SQLException e) {
            health.put("database", "DOWN: " + e.getMessage());
            allHealthy = false;
        }

        // External API check (with short timeout)
        try {
            apiClient.ping(); // lightweight endpoint
            health.put("externalApi", "UP");
        } catch (Exception e) {
            health.put("externalApi", "DOWN: " + e.getMessage());
            // Don't fail overall health for non-critical dependency
        }

        health.put("status", allHealthy ? "UP" : "DEGRADED");
        return ResponseEntity
            .status(allHealthy ? 200 : 503)
            .body(health);
    }
}
```

⚡ **Follow-up Trap:** "Should a failing external API make the health check fail?" — It depends. Use **liveness** (is my process alive? → `/health/live`) vs **readiness** (can I serve traffic? → `/health/ready`). A DB being down affects readiness, but a non-critical external API might only degrade functionality — don't take the whole service out of rotation.

---

**Q33: You're getting `java.net.SocketException: Too many open files`. What's happening?**

Each TCP connection (socket) uses a file descriptor. You've exhausted the OS limit.

**Diagnosis:**
```bash
# Check current limit
ulimit -n         # usually 1024 or 4096

# Count open file descriptors for your process
ls /proc/<pid>/fd | wc -l
# or on macOS:
lsof -p <pid> | wc -l

# Check what files/sockets are open
lsof -p <pid> | grep ESTABLISHED
```

**Common causes:**
1. **Connection leak** — Opening HTTP/DB connections without closing them (missing `try-with-resources`)
2. **No connection pooling** — Creating a new connection per request
3. **Too many outbound connections** — Fan-out calls without limits
4. **Slow consumers** — Connections pile up because responses are processed slowly

**Fix:**
```java
// ALWAYS use try-with-resources
try (CloseableHttpClient client = HttpClients.createDefault();
     CloseableHttpResponse response = client.execute(new HttpGet(url))) {
    EntityUtils.toString(response.getEntity());
}

// Increase OS limit if genuinely needed
// /etc/security/limits.conf
// appuser soft nofile 65536
// appuser hard nofile 65536
```

---

**Q34: Your service is behind an nginx reverse proxy. Clients show `502 Bad Gateway`. Diagnose.**

**502 means nginx successfully received the request but got an invalid response from the upstream (your Java service).**

**Common causes:**
1. **Java service crashed or is not running** — `systemctl status myapp`
2. **Java service is too slow** — nginx's `proxy_read_timeout` (default 60s) expired before the response came back
3. **Wrong upstream port** — nginx config points to the wrong port
4. **Java service is returning a malformed HTTP response** — Rare, but possible with custom protocols
5. **Out of memory** — Java process killed by OOM killer

**Diagnosis:**
```bash
# Check nginx error log
tail -f /var/log/nginx/error.log
# Look for: "upstream prematurely closed connection"
# or: "connect() failed (111: Connection refused)"

# Check if Java service is listening
ss -tlnp | grep 8080

# Check Java process
ps aux | grep java
dmesg | grep -i "oom\|killed"   # OOM killer?
```

**Fixes:**
- Increase nginx timeouts: `proxy_read_timeout 120s;`
- Fix upstream health: add health check endpoint
- Use nginx `upstream` block with multiple backends for failover
- Monitor with `proxy_next_upstream` for automatic retry on 502

---

**Q35: How do you secure inter-service communication in a microservices architecture?**

**Layers of security:**

1. **mTLS (Mutual TLS)** — Both client and server present certificates. Service meshes (Istio, Linkerd) automate this.
2. **Service-to-service authentication** — JWT tokens or OAuth2 client credentials grant between services.
3. **Network policies** — Kubernetes NetworkPolicy or AWS security groups restricting which services can talk.
4. **API Gateway** — Centralized authentication, rate limiting, and request validation.
5. **Encrypted data in transit** — TLS everywhere, even within the internal network (zero-trust).

```java
// Spring Boot with mTLS
// application.yml
server:
  ssl:
    enabled: true
    key-store: classpath:server.p12
    key-store-password: ${KEY_STORE_PASS}
    key-store-type: PKCS12
    client-auth: need                    # require client certificate
    trust-store: classpath:truststore.p12
    trust-store-password: ${TRUST_STORE_PASS}
```

💡 **Real-world Insight:** Zero-trust networking assumes the internal network is compromised. Every service authenticates every request. Istio's sidecar proxy handles mTLS, retry, circuit breaking, and observability without application code changes — a huge operational win.

---
