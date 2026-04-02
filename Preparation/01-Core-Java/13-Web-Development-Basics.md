# Chapter 13: Web Development Basics — Servlets, JSP & HTTP Lifecycle

> *"Every Spring Boot controller is a servlet in disguise. Understanding the raw HTTP lifecycle beneath the abstraction makes you a fundamentally better backend engineer — and interviewers know it."*

---

## Part 1: Theory Q&A

---

### Q1. Explain the complete Servlet lifecycle. What methods are called and when?

**Answer:**

The servlet container (e.g., Tomcat) manages the lifecycle:

```
Client Request
     │
     ▼
1. Container loads servlet class (lazy — on first request, or eager with load-on-startup)
2. Container calls init(ServletConfig) — ONCE
     │
     ▼
3. Container calls service(request, response) — for EVERY request
     │   └── HttpServlet.service() dispatches to doGet/doPost/doPut/doDelete
     │
     ▼
4. Container calls destroy() — ONCE (on shutdown or undeploy)
     │
     ▼
5. Servlet instance is garbage collected
```

```java
public class LifecycleServlet extends HttpServlet {

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config); // MUST call super if overriding init(ServletConfig)
        System.out.println("init — load DB pool, caches, one-time setup");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.getWriter().write("Handling GET request");
    }

    @Override
    public void destroy() {
        System.out.println("destroy — release DB pool, flush caches");
    }
}
```

**Critical detail:** There is typically **one servlet instance** per servlet definition, shared across all threads. The container creates a thread per request (or uses a thread pool), and each thread calls `service()` on the **same instance**.

**Follow-up trap:** *"What's the difference between `init()` and `init(ServletConfig)`?"*
`GenericServlet` provides a no-arg `init()` convenience method. If you override `init(ServletConfig)`, you **must** call `super.init(config)` or the `ServletConfig` won't be stored. If you just override `init()`, the parent handles the config automatically. Best practice: override the no-arg version.

---

### Q2. GenericServlet vs HttpServlet — what's the difference?

**Answer:**

| Feature | GenericServlet | HttpServlet |
|---|---|---|
| Package | `javax.servlet` | `javax.servlet.http` |
| Protocol | Protocol-independent | HTTP-specific |
| Key method | `service(ServletRequest, ServletResponse)` | `service()` + `doGet()`, `doPost()`, etc. |
| Use case | Non-HTTP protocols (FTP, SMTP) | **All web applications** |
| Inheritance | Implements `Servlet`, `ServletConfig` | Extends `GenericServlet` |

```
Servlet (interface)
   └── GenericServlet (abstract class — protocol-agnostic)
           └── HttpServlet (abstract class — HTTP-specific)
                   └── YourServlet
```

**In practice:** You never extend `GenericServlet` directly for web apps. Always extend `HttpServlet` and override `doGet()`/`doPost()`.

**Follow-up trap:** *"Is HttpServlet abstract? Can you instantiate it?"*
Yes, it's abstract. But here's the catch — it has **no abstract methods**. It's declared abstract to force you to subclass and override at least one `doXxx()` method. The default implementations return `405 Method Not Allowed`.

---

### Q3. doGet vs doPost — when do you use which?

**Answer:**

| Aspect | doGet | doPost |
|---|---|---|
| HTTP method | GET | POST |
| Parameters | In URL query string | In request body |
| Idempotent | **Yes** (repeated calls = same result) | **No** |
| Cacheable | **Yes** (browsers/CDNs cache GET) | **No** |
| Bookmarkable | **Yes** | **No** |
| Data limit | ~2KB (URL length limit) | No practical limit |
| Security | Params visible in URL, logs, history | Params in body (still plaintext without HTTPS) |
| Use cases | Search, fetch data, navigation | Login, file upload, form submission, mutations |

```java
// GET — fetching data, search
@Override
protected void doGet(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    String query = req.getParameter("q"); // from ?q=java
    List<Product> results = productService.search(query);
    req.setAttribute("results", results);
    req.getRequestDispatcher("/results.jsp").forward(req, resp);
}

// POST — mutations, form submissions
@Override
protected void doPost(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    String username = req.getParameter("username");
    String password = req.getParameter("password");
    // authenticate and redirect
    resp.sendRedirect("/dashboard");
}
```

**Follow-up trap:** *"Is POST more secure than GET?"*
Not inherently. POST hides data from the URL bar and browser history, but without HTTPS, both are sent as plaintext over the wire. POST is more *private*, not more *secure*. Always use HTTPS for sensitive data.

**Follow-up trap:** *"Can a GET request have a body?"*
The HTTP spec doesn't forbid it, but most servers and proxies ignore or reject it. Elasticsearch used to accept GET-with-body for queries but moved to POST `_search` for compatibility.

---

### Q4. How does a servlet container (Tomcat) process a request internally?

**Answer:**

```
Browser: GET /myapp/users?id=5
         │
         ▼
   ┌─────────────────────┐
   │   Tomcat (Port 8080) │
   │   ┌───────────────┐  │
   │   │  Connector     │──── Accepts TCP connection, parses HTTP
   │   └───────┬───────┘  │
   │           ▼           │
   │   ┌───────────────┐  │
   │   │   Engine       │──── Top-level container
   │   │ ┌───────────┐ │  │
   │   │ │   Host     │ │──── Virtual host (e.g., localhost)
   │   │ │ ┌───────┐  │ │  │
   │   │ │ │Context│  │ │──── Web application (/myapp)
   │   │ │ │┌─────┐│  │ │  │
   │   │ │ ││Wrapper│  │ │──── Servlet mapping (/users → UserServlet)
   │   │ │ │└─────┘│  │ │  │
   │   │ │ └───────┘  │ │  │
   │   │ └───────────┘ │  │
   │   └───────────────┘  │
   └─────────────────────┘
```

**Step-by-step:**
1. **Connector** receives the TCP connection, parses HTTP request into `HttpServletRequest`
2. **Engine** → **Host** → **Context** → Routes to the correct web application using the context path (`/myapp`)
3. **Wrapper** maps the URL pattern (`/users`) to the appropriate `Servlet` class
4. **Filter chain** executes (any defined filters for this URL pattern)
5. Servlet's `service()` → `doGet()` is invoked
6. Response flows back through the filter chain
7. Connector serializes `HttpServletResponse` into bytes and sends via TCP

**Key configuration:** `server.xml` defines Connectors, Hosts, and the Engine. `web.xml` (or annotations) defines servlet mappings within each Context.

**Follow-up trap:** *"What's the difference between Tomcat's BIO and NIO connectors?"*
BIO (Blocking I/O) dedicates one thread per connection — doesn't scale past ~500 concurrent connections. NIO (Non-blocking I/O, now the default) uses a selector thread to multiplex connections, so a few threads can handle thousands of connections.

---

### Q5. Explain RequestDispatcher — forward vs redirect. What's the difference?

**Answer:**

| Aspect | forward() | sendRedirect() |
|---|---|---|
| Where it happens | **Server-side** | **Client-side** (browser) |
| HTTP round-trips | **1** | **2** (redirect + new request) |
| URL in browser | **Unchanged** | **Changes** to new URL |
| Request/response | **Same** objects (shared attributes) | **New** request/response objects |
| Can cross contexts | No (same web app) | Yes (any URL, even external) |
| Speed | Faster (internal dispatch) | Slower (network round-trip) |
| Method | `RequestDispatcher.forward()` | `HttpServletResponse.sendRedirect()` |

```java
// Forward — server-side dispatch (URL stays /login)
RequestDispatcher rd = req.getRequestDispatcher("/dashboard.jsp");
rd.forward(req, resp);

// Redirect — tells browser to make a new GET request
resp.sendRedirect("/dashboard"); // URL changes to /dashboard
// Can also redirect externally:
resp.sendRedirect("https://google.com");
```

**When to use which:**

| Scenario | Use |
|---|---|
| After form POST (PRG pattern) | **Redirect** — prevents double-submit on refresh |
| Dispatching to a JSP for rendering | **Forward** — keep request attributes |
| After login, go to dashboard | **Redirect** — so URL reflects /dashboard |
| Passing data to a view | **Forward** — `req.setAttribute()` survives |
| Sending user to external site | **Redirect** — only option |

**Follow-up trap:** *"What happens if you call `forward()` after writing to the response?"*
You get `IllegalStateException` — once the response is committed (headers/data sent), you cannot forward. Always forward **before** writing output.

---

### Q6. Explain session management in servlets. What are the approaches?

**Answer:**

HTTP is stateless — the server doesn't inherently know that two requests come from the same user. Session management solves this.

**Approach 1: HttpSession (most common)**
```java
// Creating / retrieving session
HttpSession session = req.getSession();        // creates if doesn't exist
HttpSession session = req.getSession(false);   // returns null if doesn't exist

session.setAttribute("user", userObj);
User user = (User) session.getAttribute("user");
session.invalidate(); // logout — destroy session
session.setMaxInactiveInterval(1800); // timeout in seconds (30 min)
```

**Approach 2: Cookies**
```java
// Server sets cookie
Cookie cookie = new Cookie("sessionToken", tokenValue);
cookie.setHttpOnly(true);  // not accessible via JavaScript (XSS protection)
cookie.setSecure(true);     // only sent over HTTPS
cookie.setMaxAge(3600);     // 1 hour
cookie.setPath("/");
resp.addCookie(cookie);

// Server reads cookie
Cookie[] cookies = req.getCookies();
for (Cookie c : cookies) {
    if ("sessionToken".equals(c.getName())) {
        // validate token
    }
}
```

**Approach 3: URL Rewriting (fallback when cookies disabled)**
```java
// Appends ;jsessionid=ABC123 to the URL
String url = resp.encodeURL("/dashboard");
// Result: /dashboard;jsessionid=ABC123
```

**Approach 4: Hidden Form Fields**
```html
<input type="hidden" name="sessionId" value="ABC123">
```

**How HttpSession works under the hood:**
1. Server creates a `JSESSIONID` cookie on first `getSession()` call
2. Browser sends this cookie with every subsequent request
3. Server uses the `JSESSIONID` to look up the `HttpSession` object in memory
4. If cookies are disabled, falls back to URL rewriting (if `encodeURL` is used)

| Approach | Pros | Cons |
|---|---|---|
| HttpSession | Easy API, server-managed | Server memory, not cluster-friendly by default |
| Cookies | Client-side, scalable | 4KB limit, user can disable |
| URL Rewriting | Works without cookies | Ugly URLs, session ID in logs = security risk |
| Hidden Fields | Simple | Only works with forms |

**Follow-up trap:** *"How do you make HttpSession work in a cluster?"*
You need session replication (sticky sessions or distributed session store). Options: Tomcat's `DeltaManager` for small clusters, Redis/Hazelcast session store for large ones, or go stateless with JWTs.

---

### Q7. Explain Servlet Filters. How does the filter chain work?

**Answer:**

Filters intercept requests/responses **before and after** the servlet processes them. Think of them as middleware.

```
Client → Filter1 → Filter2 → Filter3 → Servlet
Client ← Filter1 ← Filter2 ← Filter3 ← Servlet
```

```java
@WebFilter(urlPatterns = "/*")
public class LoggingFilter implements Filter {

    @Override
    public void init(FilterConfig config) throws ServletException {
        // one-time setup
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        long start = System.currentTimeMillis();

        // Pre-processing (before servlet)
        HttpServletRequest httpReq = (HttpServletRequest) req;
        System.out.println("Request: " + httpReq.getMethod() + " " + httpReq.getRequestURI());

        chain.doFilter(req, resp); // Pass to next filter or servlet

        // Post-processing (after servlet)
        long duration = System.currentTimeMillis() - start;
        System.out.println("Response time: " + duration + "ms");
    }

    @Override
    public void destroy() {
        // cleanup
    }
}
```

**Common filter use cases:**

| Filter | Purpose |
|---|---|
| Authentication | Check if user is logged in, redirect to login page |
| Authorization | Check user roles/permissions |
| Logging/Auditing | Log request details, timing |
| CORS | Add `Access-Control-Allow-Origin` headers |
| Compression | GZIP response body |
| Character Encoding | Set `request.setCharacterEncoding("UTF-8")` |
| Rate Limiting | Track request counts per IP |

**Filter chain order** is determined by:
1. **`web.xml`** — order of `<filter-mapping>` declarations (top-to-bottom)
2. **Annotations** — `@WebFilter` does NOT guarantee order. If order matters, use `web.xml`.

**Follow-up trap:** *"What happens if you don't call `chain.doFilter()`?"*
The request stops there. The servlet (and downstream filters) **never execute**. This is intentional for authentication filters — block the request if the user isn't authorized.

---

### Q8. Explain Servlet Listeners. What types exist?

**Answer:**

Listeners react to **lifecycle events** in the servlet container — application startup, session creation, attribute changes, etc.

| Listener | Event Triggered By |
|---|---|
| `ServletContextListener` | Application startup / shutdown |
| `ServletContextAttributeListener` | Context attribute added/removed/replaced |
| `HttpSessionListener` | Session created / destroyed |
| `HttpSessionAttributeListener` | Session attribute added/removed/replaced |
| `HttpSessionBindingListener` | Object bound/unbound to session (implement on the value itself) |
| `ServletRequestListener` | Request initialized / destroyed |
| `ServletRequestAttributeListener` | Request attribute added/removed/replaced |

```java
@WebListener
public class AppInitListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // Application startup — initialize DB pool, load config
        System.out.println("App started. Context path: " +
            sce.getServletContext().getContextPath());
        sce.getServletContext().setAttribute("startTime", System.currentTimeMillis());
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // Application shutdown — release resources
        System.out.println("App shutting down.");
    }
}

@WebListener
public class SessionCounter implements HttpSessionListener {
    private final AtomicInteger activeSessions = new AtomicInteger(0);

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        int count = activeSessions.incrementAndGet();
        se.getSession().getServletContext()
           .setAttribute("activeSessionCount", count);
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        activeSessions.decrementAndGet();
    }
}
```

**Follow-up trap:** *"What's the difference between `HttpSessionListener` and `HttpSessionBindingListener`?"*
`HttpSessionListener` is registered globally (via annotation or `web.xml`) and gets notified about ALL session events. `HttpSessionBindingListener` is implemented by the **value object itself** and only fires when that specific object is bound/unbound from a session. No registration needed.

---

### Q9. Explain the JSP lifecycle. How is a JSP converted to a servlet?

**Answer:**

```
browser.jsp (authored by developer)
      │
      ▼ [Translation phase — ONCE per JSP or on modification]
browser_jsp.java (generated servlet source)
      │
      ▼ [Compilation phase — ONCE]
browser_jsp.class (compiled servlet)
      │
      ▼ [Execution phase — EVERY request]
_jspInit()  → _jspService(request, response) → _jspDestroy()
```

**Step-by-step:**
1. First request arrives for `product.jsp`
2. Container translates `product.jsp` → `product_jsp.java` (extends `HttpJspBase`, which extends `HttpServlet`)
3. Container compiles `product_jsp.java` → `product_jsp.class`
4. Container loads and initializes the servlet (`_jspInit()`)
5. Subsequent requests call `_jspService()` directly (no re-translation)
6. If the JSP file is modified, the container re-translates and re-compiles

```jsp
<%-- product.jsp --%>
<%@ page contentType="text/html;charset=UTF-8" %>
<html>
<body>
    <h1>Product: <%= request.getParameter("name") %></h1>
    <% for (int i = 0; i < 5; i++) { %>
        <p>Item <%= i %></p>
    <% } %>
</body>
</html>
```

This translates to something like:
```java
public class product_jsp extends HttpJspBase {
    public void _jspService(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        JspWriter out = response.getWriter();
        out.write("<html><body>");
        out.write("<h1>Product: " + request.getParameter("name") + "</h1>");
        for (int i = 0; i < 5; i++) {
            out.write("<p>Item " + i + "</p>");
        }
        out.write("</body></html>");
    }
}
```

**Follow-up trap:** *"Why is the first request to a JSP slow?"*
Translation + compilation happen on the first request. Subsequent requests are fast because the compiled class is cached. You can precompile JSPs at build time using `jspc` to eliminate first-request latency.

---

### Q10. What are JSP implicit objects? List all of them.

**Answer:**

These are predefined variables available in every JSP page without explicit declaration:

| Object | Type | Purpose |
|---|---|---|
| `request` | `HttpServletRequest` | Current request |
| `response` | `HttpServletResponse` | Current response |
| `out` | `JspWriter` | Output stream (write to response body) |
| `session` | `HttpSession` | User's session (`null` if `session="false"` in page directive) |
| `application` | `ServletContext` | Application-wide shared context |
| `config` | `ServletConfig` | Servlet configuration |
| `pageContext` | `PageContext` | Provides access to all scopes and JSP-specific APIs |
| `page` | `Object` (this) | Reference to the current servlet instance |
| `exception` | `Throwable` | Available only in error pages (`isErrorPage="true"`) |

```jsp
<%-- Using implicit objects --%>
Request URI: <%= request.getRequestURI() %>
Session ID: <%= session.getId() %>
App Name: <%= application.getInitParameter("appName") %>

<%-- pageContext provides scope access --%>
<% pageContext.setAttribute("key", "value", PageContext.SESSION_SCOPE); %>
```

**Scopes from narrowest to widest:**

| Scope | Object | Lifetime |
|---|---|---|
| Page | `pageContext` | Current JSP only |
| Request | `request` | Current request (survives forward) |
| Session | `session` | User's session |
| Application | `application` | Entire web app lifetime |

**Follow-up trap:** *"What happens if you use `session` in a JSP with `<%@ page session='false' %>`?"*
Compilation error or `NullPointerException` at runtime — the container doesn't create the `session` implicit object.

---

### Q11. What annotations did Servlet 3.0+ introduce? How do they replace web.xml?

**Answer:**

Servlet 3.0 (Java EE 6) made `web.xml` **optional** by introducing annotations:

| Annotation | Replaces in web.xml | Usage |
|---|---|---|
| `@WebServlet` | `<servlet>` + `<servlet-mapping>` | Declare a servlet |
| `@WebFilter` | `<filter>` + `<filter-mapping>` | Declare a filter |
| `@WebListener` | `<listener>` | Declare a listener |
| `@WebInitParam` | `<init-param>` | Servlet/filter init parameters |
| `@MultipartConfig` | `<multipart-config>` | File upload configuration |

```java
// Before Servlet 3.0 (web.xml):
// <servlet>
//   <servlet-name>UserServlet</servlet-name>
//   <servlet-class>com.app.UserServlet</servlet-class>
// </servlet>
// <servlet-mapping>
//   <servlet-name>UserServlet</servlet-name>
//   <url-pattern>/users/*</url-pattern>
// </servlet-mapping>

// After Servlet 3.0 (annotation):
@WebServlet(
    name = "UserServlet",
    urlPatterns = {"/users/*"},
    loadOnStartup = 1,
    initParams = {
        @WebInitParam(name = "maxResults", value = "50")
    }
)
public class UserServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String max = getInitParameter("maxResults"); // "50"
        // ...
    }
}
```

**Servlet 3.0 also introduced:**
- **Async processing:** `req.startAsync()` — long-polling, non-blocking I/O
- **Programmatic registration:** `servletContext.addServlet()` in `ServletContainerInitializer`
- **Web fragments:** libraries can contribute `web-fragment.xml` for plug-and-play behavior

**Follow-up trap:** *"Can you have both `web.xml` and annotations?"*
Yes. `web.xml` entries **override** annotations. This is useful for overriding third-party library servlets without modifying their source. Set `metadata-complete="true"` in `web.xml` to **disable** annotation scanning entirely.

---

### Q12. Are servlets thread-safe? What are the implications?

**Answer:**

**No. Servlets are NOT thread-safe by default.**

The container creates **one instance** of each servlet and dispatches multiple request threads to it simultaneously. If the servlet has instance variables, you have a race condition.

```java
// DANGEROUS — shared mutable state
@WebServlet("/counter")
public class UnsafeServlet extends HttpServlet {
    private int count = 0; // instance variable — shared across ALL threads!

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        count++; // RACE CONDITION — count++ is not atomic
        resp.getWriter().write("Count: " + count);
    }
}
```

**Safe approaches:**

| Approach | Example | Recommendation |
|---|---|---|
| Local variables | Declare inside `doGet()` | **Best — always prefer** |
| `AtomicInteger` | `private AtomicInteger count` | Good for counters |
| `synchronized` block | `synchronized(this) { count++; }` | Last resort — kills throughput |
| `SingleThreadModel` | `implements SingleThreadModel` | **Deprecated. Never use.** |
| Stateless design | No instance variables | **Ideal for web apps** |

```java
// SAFE — local variables are thread-local
@WebServlet("/safe")
public class SafeServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        int count = 0;  // local variable — each thread gets its own copy
        count++;
        resp.getWriter().write("Count: " + count);
    }
}
```

**Follow-up trap:** *"What about `SingleThreadModel`?"*
It was deprecated in Servlet 2.4. It told the container to either serialize requests (destroying throughput) or create a pool of servlet instances (wasting memory). Neither solution is acceptable. Just write thread-safe code.

---

### Q13. How does modern Spring MVC replace raw servlets?

**Answer:**

Spring MVC is built **on top of** the Servlet API. It doesn't replace servlets — it abstracts them away.

```
                    Spring MVC Architecture
                    ═══════════════════════

Browser Request
     │
     ▼
DispatcherServlet (Front Controller — it IS a servlet)
     │
     ├── HandlerMapping — which controller handles this URL?
     │
     ├── HandlerAdapter — invoke the controller method
     │       │
     │       ▼
     │   @Controller / @RestController — your code
     │       │
     │       ▼
     │   ViewResolver — resolve view name to JSP/Thymeleaf/JSON
     │
     ▼
Response sent to browser
```

| Raw Servlet Concept | Spring MVC Equivalent |
|---|---|
| `@WebServlet` | `@Controller` + `@RequestMapping` |
| `doGet()`/`doPost()` | `@GetMapping`/`@PostMapping` methods |
| `req.getParameter()` | `@RequestParam`, `@PathVariable`, `@RequestBody` |
| `req.setAttribute()` + forward to JSP | Return `ModelAndView` or `Model` |
| `resp.sendRedirect()` | Return `"redirect:/path"` |
| `Filter` | `HandlerInterceptor` (or still use `Filter`) |
| `HttpSession` | `@SessionAttributes`, `@SessionScope` |
| `web.xml` | `application.properties` + auto-configuration |

```java
// Raw Servlet approach
@WebServlet("/users")
public class UserServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String id = req.getParameter("id");
        User user = userService.findById(Long.parseLong(id));
        req.setAttribute("user", user);
        req.getRequestDispatcher("/user.jsp").forward(req, resp);
    }
}

// Spring MVC equivalent
@RestController
@RequestMapping("/users")
public class UserController {
    @GetMapping("/{id}")
    public User getUser(@PathVariable Long id) {
        return userService.findById(id); // auto-serialized to JSON
    }
}
```

**Under the hood:** `DispatcherServlet` is registered as a servlet with URL pattern `/`. It intercepts every request and delegates to your `@Controller` methods.

---

### Q14. Explain HTTP methods. When should you use each one?

**Answer:**

| Method | Purpose | Idempotent | Safe | Has Body |
|---|---|---|---|---|
| **GET** | Retrieve a resource | Yes | Yes | No (technically allowed, rarely used) |
| **POST** | Create a resource / submit data | No | No | Yes |
| **PUT** | Replace a resource completely | Yes | No | Yes |
| **PATCH** | Partially update a resource | No* | No | Yes |
| **DELETE** | Remove a resource | Yes | No | Optional |
| **HEAD** | Like GET but no response body | Yes | Yes | No |
| **OPTIONS** | Discover allowed methods (CORS preflight) | Yes | Yes | No |

**Idempotent** = calling N times produces the same result as calling once.  
**Safe** = does not modify server state.

```
POST   /users          → Create user      → 201 Created
GET    /users/5        → Fetch user 5     → 200 OK
PUT    /users/5        → Replace user 5   → 200 OK
PATCH  /users/5        → Update user 5's email → 200 OK
DELETE /users/5        → Delete user 5    → 204 No Content
```

**Common interview confusion — PUT vs POST:**
- **POST** — server decides the URI of the new resource (`/users` → server assigns `/users/42`)
- **PUT** — client specifies the URI (`/users/42` — create or replace at this exact location)

**Follow-up trap:** *"Is DELETE truly idempotent?"*
Yes. Deleting a resource that doesn't exist should return `404`, not an error. The *server state* is the same after 1 or 10 DELETE calls. However, many APIs incorrectly return `404` on the second call and developers argue it's "not idempotent." The HTTP spec says it is.

---

### Q15. Explain HTTP status code families. Give real-world examples.

**Answer:**

| Family | Range | Meaning | Common Codes |
|---|---|---|---|
| **1xx** | 100-199 | Informational | `100 Continue`, `101 Switching Protocols` (WebSocket) |
| **2xx** | 200-299 | Success | `200 OK`, `201 Created`, `204 No Content` |
| **3xx** | 300-399 | Redirection | `301 Moved Permanently`, `302 Found`, `304 Not Modified` |
| **4xx** | 400-499 | Client Error | `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found` |
| **5xx** | 500-599 | Server Error | `500 Internal Server Error`, `502 Bad Gateway`, `503 Service Unavailable` |

**Frequently confused codes:**

| Code | Meaning | When to Use |
|---|---|---|
| `401 Unauthorized` | Authentication required (misleading name) | No token, token expired |
| `403 Forbidden` | Authenticated but not authorized | User lacks permission |
| `404 Not Found` | Resource doesn't exist | Wrong URL, deleted resource |
| `405 Method Not Allowed` | HTTP method not supported | POST to a read-only endpoint |
| `409 Conflict` | State conflict | Duplicate email on registration |
| `429 Too Many Requests` | Rate limited | Throttled API calls |

**Follow-up trap:** *"What's the difference between `301` and `302`?"*
- `301 Moved Permanently` — Browser caches this redirect forever. Search engines update their index. Use for domain migration.
- `302 Found` (temporary redirect) — Browser doesn't cache. Use for login redirects, A/B testing.
- `307 Temporary Redirect` — Like `302` but **preserves the HTTP method** (POST stays POST). `302` may change POST to GET in old browsers.

---

### Q16. Explain important HTTP request and response headers.

**Answer:**

**Request headers (client → server):**

| Header | Purpose | Example |
|---|---|---|
| `Host` | Target server hostname | `Host: api.example.com` |
| `Accept` | Desired response content type | `Accept: application/json` |
| `Content-Type` | Body format of the request | `Content-Type: application/json` |
| `Authorization` | Authentication credentials | `Authorization: Bearer eyJhbG...` |
| `Cookie` | Send stored cookies | `Cookie: JSESSIONID=ABC123` |
| `User-Agent` | Client software identifier | `User-Agent: Mozilla/5.0...` |
| `Accept-Encoding` | Supported compression | `Accept-Encoding: gzip, deflate` |
| `If-None-Match` | Conditional GET (caching) | `If-None-Match: "etag-value"` |

**Response headers (server → client):**

| Header | Purpose | Example |
|---|---|---|
| `Content-Type` | Response body format | `Content-Type: application/json; charset=UTF-8` |
| `Set-Cookie` | Store cookie on client | `Set-Cookie: sid=xyz; HttpOnly; Secure` |
| `Cache-Control` | Caching directives | `Cache-Control: max-age=3600, public` |
| `Location` | Redirect target URL | `Location: /dashboard` (used with 3xx) |
| `ETag` | Resource version for caching | `ETag: "33a64df551"` |
| `Access-Control-Allow-Origin` | CORS policy | `Access-Control-Allow-Origin: *` |
| `X-Content-Type-Options` | Prevent MIME sniffing | `X-Content-Type-Options: nosniff` |
| `Strict-Transport-Security` | Force HTTPS | `Strict-Transport-Security: max-age=31536000` |

```java
// Setting headers in a servlet
resp.setContentType("application/json");
resp.setCharacterEncoding("UTF-8");
resp.setHeader("Cache-Control", "no-cache, no-store");
resp.setHeader("X-Request-Id", UUID.randomUUID().toString());
resp.setStatus(HttpServletResponse.SC_OK);
```

---

### Q17. What is content negotiation in HTTP?

**Answer:**

Content negotiation is the mechanism by which a client and server agree on the format of the response. The client specifies what it can handle; the server responds with the best match.

**Server-driven negotiation (most common):**
```
Client:  Accept: application/json, application/xml;q=0.9, text/html;q=0.5
Server:  Content-Type: application/json  (picks highest quality)
```

The `q` value (0.0 to 1.0) indicates preference — default is 1.0.

**In a servlet:**
```java
@Override
protected void doGet(HttpServletRequest req, HttpServletResponse resp)
        throws IOException {
    String accept = req.getHeader("Accept");

    if (accept != null && accept.contains("application/json")) {
        resp.setContentType("application/json");
        resp.getWriter().write(objectMapper.writeValueAsString(product));
    } else if (accept != null && accept.contains("application/xml")) {
        resp.setContentType("application/xml");
        resp.getWriter().write(xmlMapper.writeValueAsString(product));
    } else {
        resp.setContentType("text/html");
        req.getRequestDispatcher("/product.jsp").forward(req, resp);
    }
}
```

**In Spring MVC (much cleaner):**
```java
@GetMapping(value = "/products/{id}",
            produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
public Product getProduct(@PathVariable Long id) {
    return productService.findById(id);
    // Spring auto-negotiates based on Accept header + registered HttpMessageConverters
}
```

**Follow-up trap:** *"What happens if the server can't produce any of the requested types?"*
It should return `406 Not Acceptable`. Spring does this automatically.

---

### Q18. What are the core REST principles?

**Answer:**

REST (Representational State Transfer) is an architectural style defined by Roy Fielding in his 2000 dissertation.

| Principle | Meaning | Example |
|---|---|---|
| **Client-Server** | Separation of concerns | Frontend and backend evolve independently |
| **Stateless** | Each request contains all needed context | No server-side session (use tokens/JWTs) |
| **Cacheable** | Responses must define cacheability | `Cache-Control`, `ETag` headers |
| **Uniform Interface** | Consistent resource-based URLs, standard methods | `GET /users/5`, not `GET /getUserById?id=5` |
| **Layered System** | Client can't tell if it's talking to the origin server | Load balancers, proxies, API gateways in between |
| **Code on Demand** (optional) | Server can send executable code to client | JavaScript served by server |

**RESTful URL design:**

```
✗ Bad:   GET  /getUser?id=5
✗ Bad:   POST /createUser
✗ Bad:   GET  /deleteUser/5

✓ Good:  GET    /users/5          → retrieve user
✓ Good:  POST   /users            → create user
✓ Good:  PUT    /users/5          → replace user
✓ Good:  DELETE /users/5          → delete user
✓ Good:  GET    /users/5/orders   → user's orders (nested resources)
```

**Follow-up trap:** *"Is your typical 'REST API' actually RESTful?"*
Most APIs described as "REST" are actually **HTTP APIs** (or "REST-ish"). True REST requires HATEOAS (Hypermedia As The Engine Of Application State) — responses include links to related actions. Almost nobody implements this fully. Be honest about this in interviews.

---

### Q19. What is the Post-Redirect-Get (PRG) pattern and why is it important?

**Answer:**

PRG prevents **duplicate form submissions** when the user refreshes the page after a POST.

```
Without PRG:
    POST /order → processes order → renders confirmation page
    User hits F5 → browser re-POSTs → duplicate order!

With PRG:
    POST /order → processes order → 302 Redirect to /order/confirmation
    User hits F5 → browser GETs /order/confirmation → safe!
```

```java
@Override
protected void doPost(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    // Process the order
    String orderId = orderService.placeOrder(req.getParameter("productId"));

    // PRG: redirect instead of forwarding
    resp.sendRedirect(req.getContextPath() + "/order/confirmation?id=" + orderId);
    // Now, refreshing the confirmation page is a harmless GET
}
```

**Follow-up trap:** *"Can a redirect carry request attributes?"*
No! Redirect creates a **new request**. Use flash attributes (Spring) or query parameters or session to pass data across a redirect.

---

### Q20. How do you handle file uploads in a servlet?

**Answer:**

**Before Servlet 3.0:** Required Apache Commons FileUpload. Painful.

**Servlet 3.0+:** Native `@MultipartConfig` support.

```java
@WebServlet("/upload")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,     // 1MB — write to disk above this
    maxFileSize = 1024 * 1024 * 10,       // 10MB max per file
    maxRequestSize = 1024 * 1024 * 50     // 50MB max total request
)
public class FileUploadServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Part filePart = req.getPart("file");               // "file" = form field name
        String fileName = filePart.getSubmittedFileName();
        long fileSize = filePart.getSize();
        String contentType = filePart.getContentType();

        // Validate file type (NEVER trust client-provided values alone)
        if (!contentType.startsWith("image/")) {
            resp.sendError(400, "Only images allowed");
            return;
        }

        // Save to disk
        Path destination = Paths.get("/uploads", fileName);
        try (InputStream in = filePart.getInputStream()) {
            Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
        }

        resp.getWriter().write("Uploaded: " + fileName + " (" + fileSize + " bytes)");
    }
}
```

**Follow-up trap:** *"Is checking `Content-Type` enough for security?"*
Absolutely not. The `Content-Type` is set by the client and can be spoofed. You should also: validate the actual file bytes (magic numbers), generate a new filename (never use the original), store outside the web-accessible directory, and scan for malware.

---

### Q21. Explain the `web.xml` deployment descriptor. What can you configure?

**Answer:**

The `web.xml` is the XML-based configuration for a servlet-based web application, located at `WEB-INF/web.xml`.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<web-app xmlns="http://xmlns.jcp.org/xml/ns/javaee"
         version="4.0">

    <!-- Context parameters (application-wide) -->
    <context-param>
        <param-name>dbUrl</param-name>
        <param-value>jdbc:mysql://localhost:3306/mydb</param-value>
    </context-param>

    <!-- Servlet declaration + mapping -->
    <servlet>
        <servlet-name>UserServlet</servlet-name>
        <servlet-class>com.app.UserServlet</servlet-class>
        <load-on-startup>1</load-on-startup>
    </servlet>
    <servlet-mapping>
        <servlet-name>UserServlet</servlet-name>
        <url-pattern>/users/*</url-pattern>
    </servlet-mapping>

    <!-- Filter -->
    <filter>
        <filter-name>AuthFilter</filter-name>
        <filter-class>com.app.AuthFilter</filter-class>
    </filter>
    <filter-mapping>
        <filter-name>AuthFilter</filter-name>
        <url-pattern>/api/*</url-pattern>
    </filter-mapping>

    <!-- Listener -->
    <listener>
        <listener-class>com.app.AppInitListener</listener-class>
    </listener>

    <!-- Session timeout (minutes) -->
    <session-config>
        <session-timeout>30</session-timeout>
    </session-config>

    <!-- Welcome file -->
    <welcome-file-list>
        <welcome-file>index.html</welcome-file>
    </welcome-file-list>

    <!-- Error pages -->
    <error-page>
        <error-code>404</error-code>
        <location>/error/404.jsp</location>
    </error-page>
    <error-page>
        <exception-type>java.lang.Exception</exception-type>
        <location>/error/500.jsp</location>
    </error-page>
</web-app>
```

**Follow-up trap:** *"Is `web.xml` required in Servlet 3.0+?"*
No. Annotations + `ServletContainerInitializer` can fully replace it. But you can still use `web.xml` to override annotations or set `metadata-complete="true"` to disable scanning.

---

### Q22. What is the difference between `ServletContext`, `ServletConfig`, and `PageContext`?

**Answer:**

| Object | Scope | Lifetime | Accessible From | Purpose |
|---|---|---|---|---|
| `ServletContext` | Application-wide | App startup → shutdown | All servlets | Shared state, init params, logging |
| `ServletConfig` | Per-servlet | Servlet init → destroy | One servlet | Servlet-specific init params |
| `PageContext` | Per-JSP request | One JSP invocation | One JSP | Access to all scopes, JSP utilities |

```java
// ServletContext — shared across ALL servlets
ServletContext ctx = getServletContext();
String dbUrl = ctx.getInitParameter("dbUrl");  // from <context-param>
ctx.setAttribute("appName", "MyApp");          // global attribute

// ServletConfig — specific to THIS servlet
ServletConfig config = getServletConfig();
String maxResults = config.getInitParameter("maxResults"); // from <init-param>
```

**Follow-up trap:** *"If you call `getServletContext().setAttribute("key", value)`, who can see it?"*
Every servlet, filter, and listener in the **same web application**. It's essentially a global map for the application.

---

### Q23. Explain async servlets (`request.startAsync()`). When are they useful?

**Answer:**

Normally, a servlet method holds a **container thread** for the entire duration of request processing. For long-running operations (external API calls, queued jobs), this wastes threads and limits concurrency.

Async processing releases the container thread while work continues on a separate thread.

```java
@WebServlet(urlPatterns = "/report", asyncSupported = true)
public class AsyncReportServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        AsyncContext asyncCtx = req.startAsync(); // Release container thread
        asyncCtx.setTimeout(30000); // 30 second timeout

        // Process on a separate thread
        CompletableFuture.runAsync(() -> {
            try {
                String report = reportService.generateReport(); // slow operation
                asyncCtx.getResponse().getWriter().write(report);
            } catch (IOException e) {
                throw new RuntimeException(e);
            } finally {
                asyncCtx.complete(); // Signal completion — MUST call this
            }
        });
    }
}
```

**When to use:**
- Long-polling / server-sent events
- Waiting for external API responses
- Queued/batch operations
- Real-time notifications

**Follow-up trap:** *"Do filters need changes for async servlets?"*
Yes! Filters in the chain must also declare `asyncSupported = true`, otherwise you get `IllegalStateException`. In annotation: `@WebFilter(asyncSupported = true)`.

---

### Q24. What URL patterns are supported in servlet mappings?

**Answer:**

| Pattern | Example | Matches |
|---|---|---|
| Exact match | `/users/profile` | Only `/users/profile` |
| Path prefix | `/api/*` | `/api/users`, `/api/orders/5` |
| Extension | `*.do` | `/login.do`, `/search.do` |
| Default servlet | `/` | Catches everything not matched elsewhere |

**Matching priority (highest to lowest):**
1. Exact match (`/users/profile`)
2. Longest path prefix (`/api/v2/*` beats `/api/*`)
3. Extension match (`*.jsp`)
4. Default servlet (`/`)

```java
@WebServlet("/api/*")          // Path prefix
@WebServlet("/users/profile")  // Exact match (takes priority over /users/*)
@WebServlet("*.json")          // Extension match
```

**Follow-up trap:** *"What's the difference between `/` and `/*`?"*
- `/` — replaces the container's **default servlet** (serves static content). Your Spring `DispatcherServlet` is typically mapped to `/`.
- `/*` — matches **everything**, including `.jsp` files. This will intercept JSP requests and prevent them from being rendered. Generally don't use `/*` for servlets.

---

### Q25. What are servlet wrapper classes? When would you use them?

**Answer:**

`HttpServletRequestWrapper` and `HttpServletResponseWrapper` allow you to **modify** the request or response without touching the original objects. Commonly used in filters.

```java
// Custom wrapper that makes all parameters lowercase
public class LowercaseRequestWrapper extends HttpServletRequestWrapper {

    public LowercaseRequestWrapper(HttpServletRequest request) {
        super(request);
    }

    @Override
    public String getParameter(String name) {
        String value = super.getParameter(name);
        return value != null ? value.toLowerCase() : null;
    }
}

// Usage in a filter
@WebFilter("/*")
public class NormalizeFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest wrapped = new LowercaseRequestWrapper((HttpServletRequest) req);
        chain.doFilter(wrapped, resp); // Servlet sees the wrapped version
    }
}
```

**Common use cases:**
- Add/modify headers (e.g., inject authentication headers)
- Cache response body for logging
- Measure response size
- Apply character encoding

---

### Q26. Explain servlet security — authentication and authorization mechanisms.

**Answer:**

The Servlet spec provides built-in declarative security:

**Authentication types:**

| Type | Mechanism | Use Case |
|---|---|---|
| `BASIC` | Base64-encoded username:password in `Authorization` header | Internal tools, APIs |
| `DIGEST` | Hashed credentials (more secure than BASIC) | Rarely used (HTTPS replaced it) |
| `FORM` | Custom HTML login form | Web applications |
| `CLIENT-CERT` | Client SSL certificate | High-security enterprise apps |

```xml
<!-- web.xml declarative security -->
<security-constraint>
    <web-resource-collection>
        <web-resource-name>Admin Area</web-resource-name>
        <url-pattern>/admin/*</url-pattern>
        <http-method>GET</http-method>
        <http-method>POST</http-method>
    </web-resource-collection>
    <auth-constraint>
        <role-name>ADMIN</role-name>
    </auth-constraint>
</security-constraint>

<login-config>
    <auth-method>FORM</auth-method>
    <form-login-config>
        <form-login-page>/login.html</form-login-page>
        <form-error-page>/login-error.html</form-error-page>
    </form-login-config>
</login-config>
```

**In real-world apps:** Nobody uses Servlet spec security directly. Everyone uses **Spring Security**, which provides OAuth2, JWT, remember-me, CSRF protection, and fine-grained method-level security via annotations.

```java
// Spring Security equivalent (much more powerful)
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll()
            )
            .formLogin(form -> form.loginPage("/login"))
            .build();
    }
}
```

---

### Q27. What is CORS and how do you handle it in a servlet?

**Answer:**

CORS (Cross-Origin Resource Sharing) allows a browser to make requests to a different domain, port, or protocol than the one that served the web page.

**Without CORS:** A JavaScript app on `https://app.com` trying to call `https://api.com/data` gets blocked by the browser.

```java
@WebFilter("/*")
public class CorsFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletResponse response = (HttpServletResponse) resp;
        HttpServletRequest request = (HttpServletRequest) req;

        response.setHeader("Access-Control-Allow-Origin", "https://app.com"); // NOT * in production
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type");
        response.setHeader("Access-Control-Allow-Credentials", "true");
        response.setHeader("Access-Control-Max-Age", "3600"); // cache preflight for 1 hour

        // Handle preflight (OPTIONS request)
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return; // Don't pass to servlet
        }

        chain.doFilter(req, resp);
    }
}
```

**How CORS works:**
1. **Simple requests** (GET/POST with standard headers) — browser adds `Origin` header, server responds with `Access-Control-Allow-Origin`
2. **Preflight requests** (PUT/DELETE, custom headers) — browser sends an OPTIONS request first to check permissions

**Follow-up trap:** *"Can you set `Access-Control-Allow-Origin: *` with `Allow-Credentials: true`?"*
No. Browsers reject this combination. If you need credentials (cookies, auth headers), you must specify an explicit origin.

---

## Part 2: Scenario-Based Questions

---

### S1. "A servlet is receiving concurrent requests — is it thread-safe by default?"

**Answer:**

**No.** The servlet container typically creates a **single instance** per servlet declaration. Multiple threads invoke `service()` on the same instance concurrently.

**The bug scenario:**
```java
@WebServlet("/transfer")
public class TransferServlet extends HttpServlet {
    private Connection conn;         // instance variable — SHARED!
    private String lastTransferId;   // instance variable — SHARED!

    @Override
    public void init() throws ServletException {
        conn = dataSource.getConnection(); // ONE connection for ALL threads
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        lastTransferId = req.getParameter("id"); // Thread A writes, Thread B overwrites
        // Thread A now operates on Thread B's transfer ID!
        processTransfer(conn, lastTransferId);   // conn is shared — statements interleave
    }
}
```

**The fix:**
```java
@WebServlet("/transfer")
public class TransferServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String transferId = req.getParameter("id"); // LOCAL variable = thread-safe
        try (Connection conn = dataSource.getConnection()) { // Thread-local connection
            processTransfer(conn, transferId);
        }
    }
}
```

**Rules of thumb:**
- **Never** store request-specific state in instance variables
- Database connections: get-from-pool → use → close (let the pool manage sharing)
- If you must share state, use `AtomicReference`, `ConcurrentHashMap`, or synchronized access

**Follow-up trap:** *"What if two users are logged in and one sees the other's data?"*
Classic thread-safety bug. Somewhere, user-specific data (like a user ID or session token) is stored in an instance variable instead of being passed through method parameters or read from the request/session.

---

### S2. "Your filter modifies request headers but changes aren't reaching the servlet. Why?"

**Answer:**

`HttpServletRequest` is **immutable** with respect to headers. There is no `request.setHeader()` method. If you try to add or modify headers, the original request object ignores the changes.

**The broken code:**
```java
@WebFilter("/*")
public class AuthFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) req;
        // This method doesn't exist on HttpServletRequest!
        // httpReq.setHeader("X-Auth-User", "admin"); // COMPILE ERROR

        chain.doFilter(req, resp);
    }
}
```

**The fix — use `HttpServletRequestWrapper`:**
```java
public class HeaderModifyingRequest extends HttpServletRequestWrapper {
    private final Map<String, String> customHeaders = new HashMap<>();

    public HeaderModifyingRequest(HttpServletRequest request) {
        super(request);
    }

    public void putHeader(String name, String value) {
        customHeaders.put(name, value);
    }

    @Override
    public String getHeader(String name) {
        String custom = customHeaders.get(name);
        return custom != null ? custom : super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
        Set<String> names = new LinkedHashSet<>(customHeaders.keySet());
        Enumeration<String> original = super.getHeaderNames();
        while (original.hasMoreElements()) {
            names.add(original.nextElement());
        }
        return Collections.enumeration(names);
    }
}

// In the filter
@Override
public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
        throws IOException, ServletException {
    HeaderModifyingRequest wrapped = new HeaderModifyingRequest((HttpServletRequest) req);
    wrapped.putHeader("X-Auth-User", "admin");
    chain.doFilter(wrapped, resp); // Servlet sees the wrapped request
}
```

**Follow-up trap:** *"What if you're modifying attributes instead of headers?"*
`request.setAttribute()` works fine — attributes are mutable. It's only headers and parameters that are read-only on `HttpServletRequest`.

---

### S3. "HttpSession is null in your servlet. What happened?"

**Answer:**

You called `req.getSession(false)` instead of `req.getSession()`.

| Method | Behavior |
|---|---|
| `req.getSession()` or `req.getSession(true)` | Returns existing session **or creates a new one** |
| `req.getSession(false)` | Returns existing session **or null** |

**Common scenarios where session is null with `getSession(false)`:**
1. **User's first visit** — no session exists yet
2. **Cookies disabled** — `JSESSIONID` cookie wasn't sent, server can't find the session
3. **Session timed out** — `maxInactiveInterval` exceeded
4. **Session invalidated** — `session.invalidate()` was called (e.g., logout) and subsequent code tries `getSession(false)`
5. **Load balancer misroute** — session is on Server A but request went to Server B (no sticky sessions, no session replication)
6. **Context path mismatch** — cookie has `Path=/app` but you're accessing `/app2`

```java
// CRASHES if no session exists
HttpSession session = req.getSession(false);
String username = (String) session.getAttribute("username"); // NullPointerException!

// SAFE pattern
HttpSession session = req.getSession(false);
if (session == null) {
    resp.sendRedirect("/login");
    return;
}
String username = (String) session.getAttribute("username");
```

**Production debugging checklist:**
1. Check browser dev tools → Application → Cookies → Is `JSESSIONID` present?
2. Check if the cookie path matches the context path
3. Check load balancer sticky session configuration
4. Check `session-timeout` in `web.xml` or `server.xml`
5. Check if any filter is calling `session.invalidate()` prematurely

---

### S4. "Your JSP throws ClassNotFoundException. What's going wrong?"

**Answer:**

**Root causes, from most to least common:**

| Cause | Diagnosis | Fix |
|---|---|---|
| Missing JAR in `WEB-INF/lib` | Check the class name in the error | Add the dependency JAR |
| Class not in `WEB-INF/classes` | Compiled servlet/bean missing | Rebuild and redeploy |
| JSP uses `<%@ page import="..." %>` for a class that isn't deployed | Check the import statement | Add JAR or fix import |
| **Stale compiled JSP** | Container is using old `_jsp.class` that references a deleted class | Clear Tomcat's `work/` directory |
| Classpath conflict | Two JARs with different versions of the same class | Check for duplicate JARs, use `mvn dependency:tree` |
| Class loaded by wrong classloader | Works in IDE but not in Tomcat | Understand Tomcat's classloader hierarchy |

**Tomcat classloader hierarchy:**
```
Bootstrap ClassLoader (JDK classes)
    └── System ClassLoader (Tomcat internal classes)
        └── Common ClassLoader ($CATALINA_HOME/lib — shared across apps)
            └── WebApp ClassLoader (WEB-INF/lib, WEB-INF/classes — per app, ISOLATED)
```

**The fix workflow:**
```bash
# 1. Clear Tomcat's compiled JSP cache
rm -rf $CATALINA_HOME/work/Catalina/localhost/myapp/

# 2. Verify the class exists in deployment
jar -tf WEB-INF/lib/mylib.jar | grep MissingClass

# 3. Check for classpath conflicts
mvn dependency:tree -Dincludes=groupId:artifactId
```

**Follow-up trap:** *"Your JSP worked yesterday but broke after a redeploy. No code changed."*
Stale compiled JSP. Tomcat caches the compiled `.class` files in the `work/` directory. If the original `.java` dependency was removed or changed, the cached class references break. Clearing the `work/` directory forces re-translation.

---

### S5. "You're choosing between forward and redirect for a post-payment page. Which and why?"

**Answer:**

**Redirect (POST-Redirect-GET pattern). Always.**

Why:
1. **Prevents duplicate payments** — if user hits F5 (refresh), a forward would re-submit the POST. A redirect means refresh only re-submits the harmless GET to the confirmation page.
2. **Correct URL** — after redirect, the browser shows `/payment/confirmation`, not `/payment/process`
3. **Bookmarkable** — user can bookmark the confirmation page

```java
@Override
protected void doPost(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    String cardNumber = req.getParameter("card");
    PaymentResult result = paymentService.charge(cardNumber, amount);

    // Store result in session (redirect loses request attributes)
    req.getSession().setAttribute("paymentResult", result);

    // PRG pattern: redirect after POST
    resp.sendRedirect(req.getContextPath() + "/payment/confirmation");
}

// Separate servlet/controller for confirmation page
@Override
protected void doGet(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    PaymentResult result = (PaymentResult) req.getSession().getAttribute("paymentResult");
    req.getSession().removeAttribute("paymentResult"); // Clean up

    if (result == null) {
        resp.sendRedirect("/payment"); // No result = send back to payment page
        return;
    }
    req.setAttribute("result", result);
    req.getRequestDispatcher("/WEB-INF/views/confirmation.jsp").forward(req, resp);
}
```

**Follow-up trap:** *"Why not just use forward and add JavaScript to disable the refresh?"*
Because JavaScript can be disabled, browsers handle this inconsistently, and the back button would still re-POST. Server-side PRG is the only robust solution. Never rely on client-side workarounds for server-side correctness.

**Follow-up trap:** *"What if the redirect itself fails (network drops)?"*
The payment was already processed. The user will need to check their account or email confirmation. This is why payment systems use **idempotency keys** — if the user retries, the server recognizes the duplicate and returns the existing result.

---

### S6. "Your webapp is leaking memory in production. Sessions are suspected. How do you investigate?"

**Answer:**

**Step 1: Confirm the symptom**
```bash
# Monitor Tomcat heap usage
jstat -gcutil <tomcat_pid> 1000  # GC stats every second
jmap -heap <tomcat_pid>          # Heap summary
```

**Step 2: Check active session count**
```java
// Add a session counter listener
@WebListener
public class SessionTracker implements HttpSessionListener {
    private static final AtomicInteger count = new AtomicInteger(0);

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        int c = count.incrementAndGet();
        log.info("Session created. Active: {}. New ID: {}", c, se.getSession().getId());
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        int c = count.decrementAndGet();
        log.info("Session destroyed. Active: {}. Removed ID: {}", c, se.getSession().getId());
    }

    public static int getActiveCount() { return count.get(); }
}
```

**Step 3: Common causes**

| Cause | Symptom | Fix |
|---|---|---|
| Objects stored in session never removed | Heap grows with active users | Remove attributes when done; keep session lean |
| Session timeout too long | Sessions accumulate | Reduce `session-timeout` to 15-30 min |
| No `session.invalidate()` on logout | Sessions linger forever | Always invalidate on logout |
| Storing large objects (file uploads, images) | Each session consumes MBs | Store in DB/cache, keep session as reference only |
| Third-party library binding objects to session | Unexpected attributes in session | Enumerate `session.getAttributeNames()` and log sizes |
| Ajax calls creating new sessions | Thousands of sessions for bots | Check if JSESSIONID cookie is passed with Ajax requests |

**Step 4: Heap dump analysis**
```bash
jmap -dump:format=b,file=heap.hprof <pid>
# Open in Eclipse MAT or VisualVM
# Look for: org.apache.catalina.session.StandardSession instances
# Check retained size of each session's attribute map
```

---

### S7. "Your filter chain isn't executing in the order you expect. How do you fix it?"

**Answer:**

**Root cause:** You're using `@WebFilter` annotations, which do **not guarantee** execution order. The Servlet spec says filter ordering via annotations is undefined.

**The fix:** Define filter order explicitly in `web.xml`:

```xml
<!-- Filters execute in the ORDER they appear in web.xml -->
<filter>
    <filter-name>CorsFilter</filter-name>
    <filter-class>com.app.CorsFilter</filter-class>
</filter>
<filter>
    <filter-name>AuthFilter</filter-name>
    <filter-class>com.app.AuthFilter</filter-class>
</filter>
<filter>
    <filter-name>LoggingFilter</filter-name>
    <filter-class>com.app.LoggingFilter</filter-class>
</filter>

<!-- Now map them — order of <filter-mapping> determines execution order -->
<filter-mapping>
    <filter-name>CorsFilter</filter-name>
    <url-pattern>/*</url-pattern>
</filter-mapping>
<filter-mapping>
    <filter-name>AuthFilter</filter-name>
    <url-pattern>/api/*</url-pattern>
</filter-mapping>
<filter-mapping>
    <filter-name>LoggingFilter</filter-name>
    <url-pattern>/*</url-pattern>
</filter-mapping>
```

**In Spring Boot (much easier):**
```java
@Bean
public FilterRegistrationBean<CorsFilter> corsFilter() {
    FilterRegistrationBean<CorsFilter> reg = new FilterRegistrationBean<>(new CorsFilter());
    reg.setOrder(1); // Lower number = higher priority
    return reg;
}

@Bean
public FilterRegistrationBean<AuthFilter> authFilter() {
    FilterRegistrationBean<AuthFilter> reg = new FilterRegistrationBean<>(new AuthFilter());
    reg.setOrder(2);
    return reg;
}
```

---

### S8. "Your servlet returns garbled text for non-English characters. How do you fix it?"

**Answer:**

**Root cause:** Character encoding is not set — defaults to ISO-8859-1, which doesn't support CJK/emoji/accented characters.

**Fix — set encoding at every layer:**

```java
// 1. In the servlet
@Override
protected void doGet(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    req.setCharacterEncoding("UTF-8");   // MUST be called BEFORE reading params
    resp.setContentType("text/html; charset=UTF-8"); // Response encoding
    resp.setCharacterEncoding("UTF-8");

    String name = req.getParameter("name"); // Now correctly decodes UTF-8
    resp.getWriter().write("<h1>Hello, " + name + "</h1>");
}
```

```java
// 2. Better — use a filter (applies to ALL requests)
@WebFilter("/*")
public class EncodingFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        chain.doFilter(req, resp);
    }
}
```

```xml
<!-- 3. Tomcat connector — ensure URIs are decoded as UTF-8 -->
<!-- server.xml -->
<Connector port="8080" URIEncoding="UTF-8" />
```

**Follow-up trap:** *"`req.setCharacterEncoding()` must be called before any `getParameter()` call. Why?"*
Because `getParameter()` triggers parsing of the request body. Once parsed, the encoding can't be changed. This is why a filter is the best place — it runs before any servlet reads parameters.

---

### S9. "Users are complaining about CSRF attacks on your servlet-based app. How do you protect against them?"

**Answer:**

CSRF (Cross-Site Request Forgery) tricks a user's browser into making unwanted requests to a site they're authenticated on.

**Attack scenario:**
```html
<!-- Attacker's page -->
<img src="https://yourbank.com/transfer?to=attacker&amount=10000" />
<!-- User's browser sends the request WITH their session cookie! -->
```

**Protection — Synchronizer Token Pattern:**

```java
// 1. Generate token and store in session
@Override
protected void doGet(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    String csrfToken = UUID.randomUUID().toString();
    req.getSession().setAttribute("csrfToken", csrfToken);
    req.setAttribute("csrfToken", csrfToken);
    req.getRequestDispatcher("/form.jsp").forward(req, resp);
}
```

```html
<!-- 2. Include token in every form -->
<form action="/transfer" method="POST">
    <input type="hidden" name="csrfToken" value="${csrfToken}" />
    <input type="text" name="amount" />
    <button type="submit">Transfer</button>
</form>
```

```java
// 3. Validate token on every POST
@Override
protected void doPost(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    String sessionToken = (String) req.getSession().getAttribute("csrfToken");
    String requestToken = req.getParameter("csrfToken");

    if (sessionToken == null || !sessionToken.equals(requestToken)) {
        resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid CSRF token");
        return;
    }

    // Process the request
}
```

**In modern Spring Security, CSRF protection is enabled by default:**
```java
// Spring auto-generates and validates CSRF tokens
// Just include in Thymeleaf forms:
// <input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}" />
```

---

### S10. "Your servlet-based app works perfectly in development but throws `404` on every request in production (Tomcat). What do you check?"

**Answer:**

**Systematic debugging checklist:**

| # | Check | How |
|---|---|---|
| 1 | Context path | Is it `/myapp` in prod but `/` in dev? Try `http://server:8080/myapp/users` |
| 2 | WAR deployed? | `ls $CATALINA_HOME/webapps/` — is your WAR file there? Is it exploded? |
| 3 | Deployment error | `tail $CATALINA_HOME/logs/catalina.out` — look for startup exceptions |
| 4 | Servlet mapping | Check `web.xml` or `@WebServlet` — does the URL pattern match? |
| 5 | WAR structure | `jar -tf myapp.war` — is `WEB-INF/classes/` populated? Are JARs in `WEB-INF/lib/`? |
| 6 | Class compilation | Build produced `.class` files? Sometimes IDE builds but Maven doesn't if tests fail |
| 7 | Filter blocking | A security filter returning 404 or redirecting |
| 8 | `metadata-complete` | `web.xml` has `metadata-complete="true"` → annotations like `@WebServlet` are **ignored** |
| 9 | Tomcat version | Servlet 3.0 annotations require Tomcat 7+. Servlet 4.0 requires Tomcat 9+ |
| 10 | Port/firewall | Is Tomcat actually running on the expected port? `curl localhost:8080` |

**The most common production mistake:**
```
Dev URL:   http://localhost:8080/users        (ROOT context, WAR deployed as ROOT.war)
Prod URL:  http://server:8080/myapp/users     (context path = /myapp)
```

The fix: either deploy as `ROOT.war` or update all URLs to include the context path.

---

### S11. "You need to implement a rate limiter as a servlet filter. How?"

**Answer:**

```java
@WebFilter("/*")
public class RateLimitFilter implements Filter {

    // IP → list of request timestamps
    private final ConcurrentHashMap<String, Deque<Long>> requestLog = new ConcurrentHashMap<>();
    private static final int MAX_REQUESTS = 100;        // 100 requests
    private static final long WINDOW_MS = 60_000;       // per minute

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) req;
        HttpServletResponse httpResp = (HttpServletResponse) resp;

        String clientIp = httpReq.getRemoteAddr();
        long now = System.currentTimeMillis();

        Deque<Long> timestamps = requestLog.computeIfAbsent(clientIp,
            k -> new ConcurrentLinkedDeque<>());

        // Remove expired entries
        while (!timestamps.isEmpty() && timestamps.peekFirst() < now - WINDOW_MS) {
            timestamps.pollFirst();
        }

        if (timestamps.size() >= MAX_REQUESTS) {
            httpResp.setStatus(429); // Too Many Requests
            httpResp.setHeader("Retry-After", "60");
            httpResp.getWriter().write("Rate limit exceeded. Try again later.");
            return;
        }

        timestamps.addLast(now);
        chain.doFilter(req, resp);
    }
}
```

**Limitations of this approach:**
- Only works for a single server (not cluster-safe)
- Memory grows with unique IPs (add eviction for old entries)
- Works around `X-Forwarded-For` header if behind a load balancer

**Production-grade:** Use Redis + Lua script for distributed rate limiting, or use a gateway (API Gateway, Kong, Envoy) that handles it for you.

---

### S12. "Your servlet is slow — taking 5 seconds per request. How do you diagnose?"

**Answer:**

**Step 1: Identify where time is spent**
```java
@Override
protected void doGet(HttpServletRequest req, HttpServletResponse resp)
        throws IOException {
    long t0 = System.currentTimeMillis();

    long t1 = System.currentTimeMillis();
    List<Product> products = productService.findAll(); // Database call
    long t2 = System.currentTimeMillis();

    String json = objectMapper.writeValueAsString(products); // Serialization
    long t3 = System.currentTimeMillis();

    resp.getWriter().write(json); // I/O
    long t4 = System.currentTimeMillis();

    log.info("DB: {}ms, Serial: {}ms, IO: {}ms, Total: {}ms",
        t2-t1, t3-t2, t4-t3, t4-t0);
}
```

**Step 2: Common causes**

| Cause | Symptom | Fix |
|---|---|---|
| Slow database query | DB time dominates | Add indexes, optimize query, check N+1 problem |
| Connection pool exhausted | Request hangs before DB call | Increase pool size, check for leaked connections |
| External API call | Blocked waiting for response | Add timeouts, use async/circuit breaker |
| Large response serialization | Serial time high | Paginate results, use streaming serialization |
| Synchronization bottleneck | `synchronized` block or lock | Reduce lock scope, use concurrent data structures |
| DNS resolution | First request slow | Cache DNS, use IP directly in internal services |
| GC pauses | Periodic spikes across all requests | Tune GC, reduce object allocation |

**Step 3: Use proper tooling**
```bash
# Thread dump — see what threads are blocked on
jstack <pid> > thread_dump.txt

# CPU profiling
async-profiler -d 30 -f profile.html <pid>

# Enable Tomcat access log with response time
# server.xml:
# <Valve className="org.apache.catalina.valves.AccessLogValve"
#        pattern="%h %t &quot;%r&quot; %s %b %D" />  ← %D = response time in ms
```

---

### S13. "You need to serve a REST API and a web UI from the same servlet application. How do you structure it?"

**Answer:**

```java
// API servlets return JSON
@WebServlet("/api/users/*")
public class UserApiServlet extends HttpServlet {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        resp.setContentType("application/json");
        List<User> users = userService.findAll();
        mapper.writeValue(resp.getWriter(), users);
    }
}

// Web servlets forward to JSP
@WebServlet("/users")
public class UserWebServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("users", userService.findAll());
        req.getRequestDispatcher("/WEB-INF/views/users.jsp").forward(req, resp);
    }
}
```

**Filter structure:**
```
/api/*  → CorsFilter → AuthTokenFilter → API Servlets (return JSON)
/admin/* → SessionAuthFilter → Admin Web Servlets (return HTML)
/*      → EncodingFilter → LoggingFilter → Public Servlets
```

**Better approach: use Spring MVC** — one `@RestController` for API, one `@Controller` for web, sharing the same service layer.

---

### S14. "A user logs out but can still access protected pages by hitting the back button. Why?"

**Answer:**

**Browser caching.** Even after `session.invalidate()`, the browser displays cached pages from its history.

**Server-side fix — add no-cache headers in a filter:**
```java
@WebFilter("/secure/*")
public class NoCacheFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletResponse httpResp = (HttpServletResponse) resp;

        httpResp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        httpResp.setHeader("Pragma", "no-cache"); // HTTP 1.0 backward compat
        httpResp.setDateHeader("Expires", 0);

        chain.doFilter(req, resp);
    }
}
```

**Also ensure your auth filter checks session on every request:**
```java
@WebFilter("/secure/*")
public class AuthFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) req;
        HttpSession session = httpReq.getSession(false);

        if (session == null || session.getAttribute("user") == null) {
            ((HttpServletResponse) resp).sendRedirect("/login");
            return;
        }
        chain.doFilter(req, resp);
    }
}
```

Now, when the user presses back, the browser re-fetches from the server (due to `no-cache`), and the auth filter catches the invalid session.

---

### S15. "Your JSP includes another JSP, but changes to the included file aren't showing. What's the issue?"

**Answer:**

You're using the **include directive** instead of the **include action**.

| Mechanism | Syntax | When Included | Changes Reflected |
|---|---|---|---|
| Include Directive | `<%@ include file="header.jsp" %>` | **Translation time** (compile-time) | Only after re-compiling parent JSP |
| Include Action | `<jsp:include page="header.jsp" />` | **Request time** (runtime) | **Immediately** on every request |

```jsp
<%-- Static include — content is copied at translation time --%>
<%@ include file="header.jsp" %>
<!-- Changes to header.jsp won't appear until prod.jsp is recompiled -->

<%-- Dynamic include — separate request at runtime --%>
<jsp:include page="header.jsp" />
<!-- Changes to header.jsp appear immediately (it's a separate servlet call) -->
```

**Fix options:**
1. Switch to `<jsp:include>` for files that change frequently
2. Clear Tomcat's `work/` directory to force re-translation
3. In development, configure Tomcat to check JSP modification timestamps: `development="true"` in `web.xml` JSP config

---

### S16. "Your API accepts JSON in POST but `req.getParameter()` returns null. Why?"

**Answer:**

`req.getParameter()` only works for **form-encoded** data (`application/x-www-form-urlencoded`) and **multipart** data. JSON in the request body is NOT parsed as parameters.

```java
// This WON'T work for JSON:
String name = req.getParameter("name"); // null!

// You must read the body yourself:
@Override
protected void doPost(HttpServletRequest req, HttpServletResponse resp)
        throws IOException {
    // Read raw JSON from request body
    StringBuilder sb = new StringBuilder();
    try (BufferedReader reader = req.getReader()) {
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
    }

    // Parse JSON
    ObjectMapper mapper = new ObjectMapper();
    UserRequest user = mapper.readValue(sb.toString(), UserRequest.class);
    // Now user.getName() works
}
```

**Important caveat:** You can only call `req.getReader()` OR `req.getInputStream()` — **never both** on the same request. Calling the other after one has been used throws `IllegalStateException`. Similarly, if `getParameter()` triggers parsing, the input stream may be consumed.

**In Spring MVC, `@RequestBody` handles all of this automatically:**
```java
@PostMapping("/users")
public ResponseEntity<User> createUser(@RequestBody UserRequest user) {
    // Jackson deserialization happens automatically
    return ResponseEntity.status(201).body(userService.create(user));
}
```

---

### S17. "You're migrating from `web.xml` to Servlet 3.0 annotations, but some servlets stop working. Why?"

**Answer:**

**Check for `metadata-complete="true"` in your `web.xml`:**

```xml
<!-- This DISABLES annotation scanning -->
<web-app xmlns="http://xmlns.jcp.org/xml/ns/javaee"
         version="4.0"
         metadata-complete="true">  ← PROBLEM!
```

When `metadata-complete="true"`, the container **ignores all annotations** (`@WebServlet`, `@WebFilter`, `@WebListener`). It only reads `web.xml`.

**Fix:** Either remove `metadata-complete="true"` or set it to `false`.

**Other migration pitfalls:**

| Issue | Symptom | Fix |
|---|---|---|
| `@WebFilter` ordering | Filters execute in random order | Use `web.xml` for filter ordering |
| `load-on-startup` missing | Servlet initializes lazily (slow first request) | Add `loadOnStartup = 1` to `@WebServlet` |
| Duplicate declaration | Servlet defined in both `web.xml` AND annotation | `web.xml` takes precedence; remove one |
| URL pattern wrong | `@WebServlet("users")` missing leading `/` | Must be `@WebServlet("/users")` |

---

### S18. "Your servlet needs to call two external APIs in parallel. How do you implement this?"

**Answer:**

```java
@WebServlet(urlPatterns = "/dashboard", asyncSupported = true)
public class DashboardServlet extends HttpServlet {

    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        CompletableFuture<UserProfile> profileFuture =
            CompletableFuture.supplyAsync(() -> userService.getProfile(userId), executor);

        CompletableFuture<List<Order>> ordersFuture =
            CompletableFuture.supplyAsync(() -> orderService.getRecentOrders(userId), executor);

        // Wait for both to complete (with timeout)
        try {
            CompletableFuture.allOf(profileFuture, ordersFuture)
                .get(5, TimeUnit.SECONDS);

            UserProfile profile = profileFuture.get();
            List<Order> orders = ordersFuture.get();

            resp.setContentType("application/json");
            resp.getWriter().write(buildDashboardJson(profile, orders));

        } catch (TimeoutException e) {
            resp.sendError(504, "Upstream service timeout");
        } catch (Exception e) {
            resp.sendError(500, "Internal error");
        }
    }

    @Override
    public void destroy() {
        executor.shutdown();
    }
}
```

**Key points:**
- Use a bounded thread pool — don't use `ForkJoinPool.commonPool()` for I/O-bound tasks
- Always set timeouts on external calls
- Shut down the executor in `destroy()` to prevent thread leaks
- For production, use a circuit breaker (Resilience4j) to handle failing upstream services

---

### S19. "Your servlet returns HTTP 200 but the browser shows no content. What's wrong?"

**Answer:**

**Common causes:**

| # | Cause | How to Verify |
|---|---|---|
| 1 | Used `resp.getOutputStream()` and `resp.getWriter()` | Check for `IllegalStateException` in logs — you can only use one per response |
| 2 | Forgot to write anything | Check if `resp.getWriter().write()` or `print()` was actually called |
| 3 | Forward/redirect after writing | `forward()` after `getWriter()` call = `IllegalStateException` (silently consumed) |
| 4 | Content-Type mismatch | Set `text/html` but sent JSON — browser may not render |
| 5 | GZIP filter compressing empty body | Filter applies `Content-Encoding: gzip` but body is empty |
| 6 | `resp.flushBuffer()` not called | Rare, but for streaming responses, data may be buffered |
| 7 | Filter consuming the response | `HttpServletResponseWrapper` caching content but not writing it through |

**Debug approach:**
```bash
# Use curl to see raw response (bypass browser rendering)
curl -v http://localhost:8080/myapp/endpoint
# Check: Content-Length header, Content-Type header, actual body bytes
```

```java
// Common mistake — using both output mechanisms
resp.getOutputStream().write(imageBytes);   // binary output
resp.getWriter().write("Done");              // text output → IllegalStateException!
```

---

### S20. "You need to implement a servlet that handles long-running SSE (Server-Sent Events). How?"

**Answer:**

```java
@WebServlet(urlPatterns = "/events", asyncSupported = true)
public class SSEServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        resp.setContentType("text/event-stream");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Cache-Control", "no-cache");
        resp.setHeader("Connection", "keep-alive");

        AsyncContext asyncCtx = req.startAsync();
        asyncCtx.setTimeout(0); // No timeout

        PrintWriter writer = resp.getWriter();

        // Simulate event stream
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            try {
                if (writer.checkError()) { // Client disconnected
                    asyncCtx.complete();
                    scheduler.shutdown();
                    return;
                }
                writer.write("data: " + System.currentTimeMillis() + "\n\n");
                writer.flush();
            } catch (Exception e) {
                asyncCtx.complete();
                scheduler.shutdown();
            }
        }, 0, 1, TimeUnit.SECONDS);
    }
}
```

**Client-side:**
```javascript
const source = new EventSource('/events');
source.onmessage = function(event) {
    console.log('Received:', event.data);
};
```

**Key points:**
- `asyncSupported = true` is mandatory — otherwise the container times out
- Always check `writer.checkError()` to detect client disconnection
- Clean up threads and resources when the client disconnects
- For production, consider WebSockets (bidirectional) or a dedicated messaging system

---

### S21. "Your application stores passwords in HttpSession. Your security team flagged this. Why is it a problem?"

**Answer:**

| Risk | Explanation |
|---|---|
| **Heap dumps** | If someone takes a heap dump (for debugging), passwords are visible in plain text in the session map |
| **Session serialization** | If sessions are replicated across a cluster or persisted to disk, passwords are written in serialized form |
| **Session fixation** | If an attacker steals the session ID, they get the password too |
| **Logging** | Debugging tools/frameworks may log session attributes, including the password |
| **Memory lifetime** | Password stays in memory until session expires, increasing exposure window |

**Fix:** Never store passwords in session. After authentication, store only a user ID or role, and clear the password from memory immediately.

```java
// BAD
session.setAttribute("password", rawPassword); // 🚨

// GOOD
boolean authenticated = authService.verify(username, rawPassword);
if (authenticated) {
    session.setAttribute("userId", user.getId());
    session.setAttribute("roles", user.getRoles());
    // rawPassword goes out of scope and is GC'd
}
```

**Deeper fix:** Use `char[]` instead of `String` for passwords, and explicitly zero it after use:
```java
char[] password = request.getParameter("password").toCharArray();
boolean valid = authService.verify(username, password);
Arrays.fill(password, '\0'); // Wipe from memory
```

---

### S22. "You're load testing your servlet app with 1000 concurrent users. It handles 200 fine but starts timing out at 500. What's the bottleneck?"

**Answer:**

**Investigation sequence:**

| Check | Tool | What to Look For |
|---|---|---|
| Thread pool saturation | `jstack <pid>`, Tomcat `maxThreads` | All threads in `WAITING` or `BLOCKED` state |
| Connection pool exhaustion | HikariCP metrics, `maxPoolSize` | All connections checked out, requests queuing |
| Database locks | `SHOW PROCESSLIST` (MySQL) | Queries stuck in `Lock wait` |
| GC pressure | `jstat -gcutil <pid>` | Long GC pauses (>1s), frequent Full GCs |
| File descriptor limit | `ulimit -n`, `lsof -p <pid> | wc -l` | Hitting OS fd limit |
| TCP connection backlog | `netstat -an | grep TIME_WAIT` | Thousands of TIME_WAIT connections |

**Most likely culprit — Tomcat thread pool + DB connection pool mismatch:**

```xml
<!-- server.xml — Tomcat accepts 200 threads by default -->
<Connector port="8080"
           maxThreads="200"        <!-- Tomcat threads -->
           acceptCount="100"       <!-- OS-level backlog queue -->
           connectionTimeout="20000" />
```

```properties
# HikariCP — only 10 connections by default!
spring.datasource.hikari.maximum-pool-size=10
```

**The math:** 200 Tomcat threads fight for 10 DB connections. 190 threads block waiting. Under load, request timeouts cascade.

**Fix:**
1. **Right-size the pools:** `maxPoolSize` ≈ `maxThreads / avg_queries_per_request` (but rarely above 20-30 for most apps)
2. **Add connection pool metrics:** Monitor wait times, active connections
3. **Profile queries:** Slow queries hold connections longer → fewer available → cascading failure
4. **Consider async I/O:** For I/O-bound work, NIO and CompletableFuture can handle thousands of connections with fewer threads

---

### S23. "Your error page shows a stack trace in production. How do you fix this AND properly handle errors?"

**Answer:**

**Step 1: Never show stack traces in production**

```xml
<!-- web.xml — catch all errors -->
<error-page>
    <error-code>404</error-code>
    <location>/WEB-INF/views/error/404.jsp</location>
</error-page>
<error-page>
    <error-code>500</error-code>
    <location>/WEB-INF/views/error/500.jsp</location>
</error-page>
<error-page>
    <exception-type>java.lang.Throwable</exception-type>
    <location>/WEB-INF/views/error/generic.jsp</location>
</error-page>
```

**Step 2: Log the error server-side, show a friendly page to the user**

```jsp
<%-- /WEB-INF/views/error/500.jsp --%>
<%@ page isErrorPage="true" %>
<%
    // Log the actual exception server-side
    if (exception != null) {
        log("Unhandled exception", exception);
    }
%>
<html>
<body>
    <h1>Something went wrong</h1>
    <p>Our team has been notified. Please try again later.</p>
    <!-- NO stack trace. NO exception message. NO internal details. -->
</body>
</html>
```

**Step 3: In servlet code, catch and translate exceptions:**
```java
@Override
protected void doGet(HttpServletRequest req, HttpServletResponse resp)
        throws ServletException, IOException {
    try {
        Product product = productService.findById(req.getParameter("id"));
        // ... render
    } catch (ProductNotFoundException e) {
        resp.sendError(HttpServletResponse.SC_NOT_FOUND);
    } catch (Exception e) {
        log("Error processing request: " + req.getRequestURI(), e);
        resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }
}
```

**Why hiding stack traces matters:** Stack traces reveal class names, library versions, file paths, and SQL queries — all valuable to attackers for crafting targeted exploits.

---

*End of Chapter 13*
