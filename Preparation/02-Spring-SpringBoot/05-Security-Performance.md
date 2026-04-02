# Spring Security, Caching & Performance Tuning

> *"Spring Security is the most commonly tested Spring topic in interviews. If you can explain the filter chain, JWT flow, and OAuth patterns clearly — you've already impressed 90% of interviewers."*

---

## Part 1: Spring Security — Theory Q&A

---

### Q1. What is Spring Security and how does it work at a high level?

**Answer:**
Spring Security is a powerful, customizable authentication and authorization framework. It works through a **chain of servlet filters** that intercept every HTTP request before it reaches your controller.

```
Client Request → DelegatingFilterProxy → SecurityFilterChain → Your Controller
```

Key architecture:
- `DelegatingFilterProxy` — bridges servlet container to Spring's filter chain
- `FilterChainProxy` — manages one or more `SecurityFilterChain` instances
- Each `SecurityFilterChain` contains 15-20 filters executed in order

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable()) // REST API — stateless
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
```

**Follow-up trap:** *"How many filters are in Spring Security's default chain?"*
Approximately 15-16 filters including: `SecurityContextPersistenceFilter`, `CsrfFilter`, `LogoutFilter`, `UsernamePasswordAuthenticationFilter`, `BasicAuthenticationFilter`, `ExceptionTranslationFilter`, `FilterSecurityInterceptor`, etc.

---

### Q2. Explain the Spring Security filter chain execution order.

**Answer:**

| Order | Filter | Purpose |
|-------|--------|---------|
| 1 | `SecurityContextPersistenceFilter` | Loads/stores SecurityContext (pre-authentication state) |
| 2 | `HeaderWriterFilter` | Adds security headers (X-Frame-Options, X-XSS-Protection) |
| 3 | `CsrfFilter` | CSRF token validation |
| 4 | `LogoutFilter` | Handles logout URL |
| 5 | `UsernamePasswordAuthenticationFilter` | Form login processing |
| 6 | `BasicAuthenticationFilter` | HTTP Basic auth |
| 7 | `RequestCacheAwareFilter` | Restores pre-authentication request |
| 8 | `SecurityContextHolderAwareRequestFilter` | Wraps request with security methods |
| 9 | `AnonymousAuthenticationFilter` | Creates anonymous auth if none exists |
| 10 | `SessionManagementFilter` | Session fixation protection |
| 11 | `ExceptionTranslationFilter` | Translates security exceptions to HTTP responses |
| 12 | `FilterSecurityInterceptor` | Final authorization check |

**Key point:** When you add a custom JWT filter with `addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)`, it runs at position 5 — before form login processing.

---

### Q3. Authentication vs Authorization — where does each happen?

**Answer:**

| Aspect | Authentication | Authorization |
|--------|---------------|---------------|
| **Question** | "Who are you?" | "What can you do?" |
| **When** | Early in filter chain (filters 5-6) | Late in filter chain (filter 12) |
| **Handled by** | `AuthenticationManager` + providers | `AccessDecisionManager` / `AuthorizationManager` |
| **Result** | `Authentication` object in SecurityContext | Allow/deny access decision |
| **Failure** | 401 Unauthorized | 403 Forbidden |
| **Spring class** | `AuthenticationProvider` | `FilterSecurityInterceptor`, `@PreAuthorize` |

Flow:
```
Request → Authentication Filter (who are you?) → SecurityContext stores auth
        → Authorization Filter (can you access this?) → Allow/Deny
```

**Follow-up trap:** *"What's the difference between 401 and 403?"*
- **401 Unauthorized** — authentication failed or not provided (misleading name — should be "Unauthenticated")
- **403 Forbidden** — authenticated but lacking permission

---

### Q4. How does UserDetailsService work?

**Answer:**
`UserDetailsService` is the core interface for loading user-specific data. Spring calls it during authentication to fetch user details from your data source.

```java
@Service
public class CustomUserDetailsService implements UserDetailsService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // INTERVIEW TIP: This is called by DaoAuthenticationProvider
        User user = userRepository.findByEmail(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        
        return org.springframework.security.core.userdetails.User.builder()
            .username(user.getEmail())
            .password(user.getPassword()) // Already BCrypt encoded
            .roles(user.getRoles().stream().map(Role::getName).toArray(String[]::new))
            .build();
    }
}
```

Authentication flow:
```
AuthenticationManager → DaoAuthenticationProvider → UserDetailsService.loadUserByUsername()
                     → PasswordEncoder.matches(rawPassword, encodedPassword)
                     → If match → Authentication object created
```

**Follow-up trap:** *"When does loadUserByUsername() get called — every request?"*
No! Only during the initial login/authentication. For stateless JWT, it's called once at login. For session-based, it's called once per session creation. For JWT with no caching, your JWT filter validates the token without calling UserDetailsService on every request (unless you choose to re-load the user).

---

### Q5. Why use BCrypt instead of MD5 or SHA for passwords?

**Answer:**

| Feature | MD5/SHA | BCrypt |
|---------|---------|--------|
| Designed for | Fast hashing (checksums) | **Slow** password hashing |
| Speed | Lightning fast (vulnerability!) | Intentionally slow (configurable) |
| Salt | Manual addition needed | **Built-in random salt** |
| Rainbow table attack | Vulnerable without salt | Resistant (salt + slowness) |
| Work factor | Fixed | **Adjustable** (cost factor) |
| Brute force | Fast with GPUs | 10,000x slower |

```java
@Bean
public PasswordEncoder passwordEncoder() {
    // INTERVIEW TIP: Strength 10 is default — balance security vs performance
    return new BCryptPasswordEncoder(12); // ~250ms per hash
}

// Usage:
String encoded = passwordEncoder.encode("rawPassword");
// Result: $2a$12$LJ3m4ys3... (includes algorithm, cost, salt, hash)

boolean matches = passwordEncoder.matches("rawPassword", encoded); // true
```

**Key insight:** BCrypt includes the salt IN the hash output. You don't store the salt separately.

**Follow-up trap:** *"If BCrypt is slow, doesn't that hurt API performance?"*
BCrypt is only called during login (once). After that, the session or JWT handles authentication. The slowness is a feature — it prevents attackers from brute-forcing even if they get the hash database.

---

### Q6. What is the difference between Role and Authority in Spring Security?

**Answer:**

```
Authority: "READ_PRIVILEGE", "WRITE_PRIVILEGE", "DELETE_PRIVILEGE"
Role:      "ROLE_ADMIN", "ROLE_USER" (convention: prefixed with ROLE_)
```

| Aspect | Role | Authority/Privilege |
|--------|------|-------------------|
| Convention | Prefixed with `ROLE_` | No prefix |
| Granularity | Coarse (admin, user, manager) | Fine (read, write, delete) |
| Spring method | `hasRole("ADMIN")` | `hasAuthority("READ_PRIVILEGE")` |
| Internally | `hasRole("ADMIN")` checks for `ROLE_ADMIN` | `hasAuthority()` checks exact string |

```java
// Method-level security
@PreAuthorize("hasRole('ADMIN')")           // Checks ROLE_ADMIN
@PreAuthorize("hasAuthority('WRITE_DATA')") // Checks exact string WRITE_DATA

// In SecurityFilterChain
.requestMatchers("/admin/**").hasRole("ADMIN")           // Adds ROLE_ prefix
.requestMatchers("/data/**").hasAuthority("READ_DATA")   // Exact match
```

**Follow-up trap:** *"If I grant ROLE_ADMIN, does hasAuthority('ROLE_ADMIN') return true?"*
Yes! Roles ARE authorities. `hasRole("ADMIN")` is just shorthand for `hasAuthority("ROLE_ADMIN")`.

---

### Q7. How does SecurityContextHolder work? How does authentication propagate across threads?

**Answer:**

`SecurityContextHolder` stores the `SecurityContext` which holds the `Authentication` object. By default, it uses `ThreadLocal` storage — meaning each thread has its own copy.

```java
// Get current authenticated user anywhere in your code
Authentication auth = SecurityContextHolder.getContext().getAuthentication();
String username = auth.getName();
Collection<? extends GrantedAuthority> authorities = auth.getAuthorities();
```

**Strategy modes:**

| Mode | Storage | Use Case |
|------|---------|----------|
| `MODE_THREADLOCAL` (default) | Thread-local | Normal web apps |
| `MODE_INHERITABLETHREADLOCAL` | Inherited by child threads | @Async with security context |
| `MODE_GLOBAL` | Single static field | Standalone apps |

**Problem:** `@Async` methods lose SecurityContext because they run in different threads!

```java
// Fix: Configure security context propagation
@Configuration
public class AsyncConfig {
    @Bean
    public TaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.initialize();
        // Wrap with security context delegating executor
        return new DelegatingSecurityContextAsyncTaskExecutor(executor);
    }
}
```

---

### Q8. How do you configure CORS in Spring Security?

**Answer:**

CORS (Cross-Origin Resource Sharing) must be configured in BOTH Spring MVC and Spring Security. If only one is configured, requests may still be blocked.

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            // ... other config
        return http.build();
    }
    
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("https://myapp.com")); // NOT "*" with credentials!
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(true); // Required for cookies/JWT in headers
        config.setMaxAge(3600L); // Cache preflight response for 1 hour
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
```

**Follow-up trap:** *"Why can't you use `allowedOrigins("*")` with `allowCredentials(true)`?"*
Browser security restriction. When credentials (cookies, Authorization header) are sent, the server must specify exact origins — wildcard is not allowed. Use `allowedOriginPatterns("*")` as workaround in dev.

---

### Q9. When should CSRF protection be enabled vs disabled?

**Answer:**

| Application Type | CSRF Needed? | Why? |
|-----------------|-------------|------|
| **Server-rendered (Thymeleaf, JSP)** | ✅ Yes | Browser sends session cookies automatically |
| **REST API with JWT** | ❌ No | JWT in Authorization header — not sent automatically by browser |
| **REST API with cookies** | ✅ Yes | Cookies ARE sent automatically |
| **Mobile backend** | ❌ No | No browser = no CSRF risk |

```java
// Enable CSRF (default) — for server-rendered apps
http.csrf(Customizer.withDefaults());

// Disable CSRF — for stateless REST APIs with JWT
http.csrf(csrf -> csrf.disable());

// Selective CSRF — disable only for API endpoints
http.csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"));
```

**The attack explained:**
1. User logs into `bank.com` → session cookie stored
2. User visits `evil.com`
3. `evil.com` has hidden form that POSTs to `bank.com/transfer?amount=10000`
4. Browser auto-sends session cookie → bank processes transfer!
5. CSRF token prevents this — evil.com can't know the token

---

### Q10. Explain `@PreAuthorize` vs `@Secured` vs `@RolesAllowed`.

**Answer:**

| Annotation | Source | SpEL Support | Expression Examples |
|-----------|--------|-------------|-------------------|
| `@PreAuthorize` | Spring Security | ✅ Yes | `@PreAuthorize("hasRole('ADMIN') and #id == authentication.principal.id")` |
| `@Secured` | Spring Security | ❌ No | `@Secured("ROLE_ADMIN")` |
| `@RolesAllowed` | Jakarta EE (JSR-250) | ❌ No | `@RolesAllowed("ADMIN")` |

```java
// Most powerful — use SpEL expressions
@PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
public UserDTO getUser(@PathVariable Long userId) { ... }

// Check AFTER method execution
@PostAuthorize("returnObject.owner == authentication.principal.username")
public Document getDocument(Long id) { ... }

// Simple role check — no SpEL
@Secured({"ROLE_ADMIN", "ROLE_MANAGER"})
public void deleteUser(Long id) { ... }
```

**INTERVIEW TIP:** Always use `@PreAuthorize` in modern Spring apps — it's the most flexible and powerful. `@Secured` and `@RolesAllowed` are legacy.

**Follow-up trap:** *"Why isn't my @PreAuthorize working?"*
Three common causes:
1. Missing `@EnableMethodSecurity` on config class
2. Calling the method from within the same class (proxy bypass!)
3. Method visibility — must be public for proxy-based AOP

---

## Part 2: JWT Authentication — Theory Q&A

---

### Q11. What is JWT and how is it structured?

**Answer:**

JWT (JSON Web Token) is a compact, URL-safe token format for securely transmitting claims between parties.

```
eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyQGVtYWlsLmNvbSIsImlhdCI6MTcxMjAwMDAwMCwiZXhwIjoxNzEyMDAzNjAwfQ.signature_here
│         HEADER        │                              PAYLOAD                                          │    SIGNATURE     │
```

| Part | Content | Encoded |
|------|---------|---------|
| **Header** | `{"alg": "HS256", "typ": "JWT"}` | Base64url |
| **Payload** | `{"sub": "user@email.com", "iat": 1712000000, "exp": 1712003600, "roles": ["ADMIN"]}` | Base64url |
| **Signature** | `HMACSHA256(base64(header) + "." + base64(payload), secret)` | Binary |

**Critical points:**
- Payload is NOT encrypted — it's just Base64 encoded (anyone can decode!)
- Never put sensitive data (passwords, SSN) in JWT payload
- Signature ensures the token wasn't tampered with
- `exp` claim prevents tokens from being valid forever

---

### Q12. Implement JWT authentication flow with Spring Security.

**Answer:**

**Flow:**
```
1. POST /api/auth/login {email, password}
   → Server validates → Creates JWT → Returns token

2. GET /api/data (Authorization: Bearer <jwt>)
   → JwtFilter extracts token → Validates → Sets SecurityContext → Controller runs
```

**JWT Filter:**
```java
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    // INTERVIEW TIP: Extend OncePerRequestFilter, NOT GenericFilterBean
    // WHY: OncePerRequestFilter guarantees single execution per request
    
    @Autowired
    private JwtService jwtService;
    
    @Autowired
    private UserDetailsService userDetailsService;
    
    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain) 
            throws ServletException, IOException {
        
        // Step 1: Extract token from Authorization header
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response); // No token — continue chain
            return;
        }
        
        String token = authHeader.substring(7); // Remove "Bearer "
        
        // Step 2: Extract username from token
        String username = jwtService.extractUsername(token);
        
        // Step 3: If username valid AND not already authenticated
        if (username != null && SecurityContextHolder.getContext()
                .getAuthentication() == null) {
            
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            
            // Step 4: Validate token
            if (jwtService.isTokenValid(token, userDetails)) {
                // Step 5: Create authentication and set in context
                UsernamePasswordAuthenticationToken authToken = 
                    new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                authToken.setDetails(new WebAuthenticationDetailsSource()
                    .buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        
        filterChain.doFilter(request, response);
    }
}
```

**JWT Service:**
```java
@Service
public class JwtService {
    @Value("${jwt.secret}")
    private String secretKey;
    
    private static final long ACCESS_TOKEN_EXPIRY = 15 * 60 * 1000; // 15 minutes
    
    public String generateToken(UserDetails userDetails) {
        return Jwts.builder()
            .setSubject(userDetails.getUsername())
            .claim("roles", userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList())
            .setIssuedAt(new Date())
            .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_EXPIRY))
            .signWith(getSigningKey(), SignatureAlgorithm.HS256)
            .compact();
    }
    
    public boolean isTokenValid(String token, UserDetails userDetails) {
        String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }
    
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }
    
    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }
    
    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = Jwts.parserBuilder()
            .setSigningKey(getSigningKey())
            .build()
            .parseClaimsJws(token)
            .getBody();
        return resolver.apply(claims);
    }
    
    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey));
    }
}
```

---

### Q13. Access Token vs Refresh Token — why do we need both?

**Answer:**

| Aspect | Access Token | Refresh Token |
|--------|-------------|---------------|
| **Purpose** | Authorize API requests | Get new access tokens |
| **Lifetime** | Short (15 min - 1 hour) | Long (7 - 30 days) |
| **Stored** | Memory / httpOnly cookie | httpOnly cookie / DB |
| **Sent with** | Every API request | Only to `/refresh` endpoint |
| **Contains** | User info, roles, expiry | Just user ID + expiry |
| **If compromised** | Limited damage (short life) | Can revoke in DB |

**Why not just use a long-lived access token?**
If stolen, the attacker has access for the entire duration. Short-lived access + revocable refresh is the security sweet spot.

```java
@PostMapping("/api/auth/refresh")
public ResponseEntity<?> refreshToken(@CookieValue("refreshToken") String refreshToken) {
    // 1. Validate refresh token exists in DB and not expired
    RefreshToken stored = refreshTokenRepository.findByToken(refreshToken)
        .orElseThrow(() -> new TokenException("Invalid refresh token"));
    
    if (stored.getExpiryDate().isBefore(Instant.now())) {
        refreshTokenRepository.delete(stored);
        throw new TokenException("Refresh token expired. Please login again.");
    }
    
    // 2. Generate new access token
    String newAccessToken = jwtService.generateToken(stored.getUser());
    
    // 3. OPTIONAL: Rotate refresh token (more secure)
    String newRefreshToken = UUID.randomUUID().toString();
    stored.setToken(newRefreshToken);
    refreshTokenRepository.save(stored);
    
    return ResponseEntity.ok(new AuthResponse(newAccessToken, newRefreshToken));
}
```

**Follow-up trap:** *"Where should the client store the JWT?"*

| Storage | XSS Vulnerable | CSRF Vulnerable | Recommended? |
|---------|---------------|----------------|-------------|
| `localStorage` | ✅ Yes | ❌ No | ❌ Not for sensitive apps |
| `sessionStorage` | ✅ Yes | ❌ No | ❌ Same as above |
| `httpOnly cookie` | ❌ No | ✅ Yes (fix with CSRF token) | ✅ Most secure |
| `In-memory (JS var)` | ❌ No | ❌ No | ✅ But lost on refresh |

Best practice: Access token in memory, refresh token in httpOnly cookie.

---

### Q14. How do you handle JWT token revocation?

**Answer:**

JWTs are stateless — the server doesn't track issued tokens. This is a problem when you need to invalidate a token (logout, password change, compromised account).

**Strategies:**

| Strategy | How | Trade-off |
|---------|-----|-----------|
| **Short expiry** | 15 min access tokens | User impact minimal, but doesn't solve immediate revocation |
| **Token blacklist** | Store revoked tokens in Redis with TTL = remaining token life | Adds state, but targeted |
| **Token versioning** | Store `tokenVersion` per user in DB. Increment on logout/password change. Reject old versions | DB hit per request |
| **Refresh token rotation** | Delete old refresh token on refresh. Detect reuse = compromised | Good security, no per-request overhead |

```java
// Token blacklist approach with Redis
@Service
public class TokenBlacklistService {
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    
    public void blacklistToken(String token) {
        Date expiry = jwtService.extractExpiration(token);
        long ttl = expiry.getTime() - System.currentTimeMillis();
        if (ttl > 0) {
            // Store only until token would naturally expire
            redisTemplate.opsForValue().set("blacklist:" + token, "revoked", 
                ttl, TimeUnit.MILLISECONDS);
        }
    }
    
    public boolean isBlacklisted(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey("blacklist:" + token));
    }
}
```

---

### Q15. Common JWT security vulnerabilities to know in interviews.

**Answer:**

| Vulnerability | Attack | Prevention |
|--------------|--------|-----------|
| **Algorithm none attack** | Set `alg: none` in header → bypass signature | Always validate algorithm server-side |
| **Weak signing key** | Brute-force short HMAC secret | Use 256+ bit keys |
| **Token in URL** | JWT in query params logged by servers | Always use Authorization header |
| **Missing expiry** | Token valid forever if stolen | Always set `exp` claim |
| **Sensitive data in payload** | Base64 decoded easily | Never put passwords, PII in JWT |
| **Key confusion** | HS256 token validated with RS256 public key | Explicitly set expected algorithm |

---

## Part 3: Spring Security — Scenario Q&A

---

### S1. "Your JWT token works in Postman but fails from the browser with a CORS error. Why?"

**Answer:**
This is a **CORS issue**. Browsers enforce Same-Origin Policy; Postman doesn't.

**Root cause:** Your Spring Security configuration doesn't include CORS config, or the CORS filter runs AFTER the security filter that rejects the request.

**Fix checklist:**
1. Add `.cors()` to `SecurityFilterChain` config
2. Define `CorsConfigurationSource` bean
3. Ensure `Authorization` is in `allowedHeaders`
4. If using cookies: set `allowCredentials(true)` + specific origins (not `*`)

```java
// Common mistake: configuring CORS only in Spring MVC, not Security
@Bean
public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .cors(cors -> cors.configurationSource(corsConfig())) // MUST be here
        // ...
    return http.build();
}
```

**Follow-up:** *"The preflight OPTIONS request returns 401. Why?"*
`OPTIONS` requests must be permitted without authentication. Add: `.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()`

---

### S2. "A user's role was changed in the database, but they still have old permissions until they re-login. How to fix?"

**Answer:**
The problem is that **Spring caches the UserDetails** in the session/token. Changing the database doesn't update the in-flight session.

**Solutions by auth type:**

| Auth Type | Fix |
|-----------|-----|
| **Session-based** | Invalidate user's session: `sessionRegistry.getAllSessions(user, false).forEach(SessionInformation::expireNow)` |
| **JWT-based** | Force token refresh: increment tokenVersion in DB, reject old version in JWT filter |
| **Real-time** | Use short-lived tokens (5-15 min) + re-fetch roles on each request from cache |

```java
// JWT approach: version-based invalidation
@Entity
public class User {
    @Column(name = "token_version")
    private int tokenVersion = 0; // Increment on role change
}

// In JWT filter
int tokenVersion = jwtService.extractClaim(token, claims -> claims.get("ver", Integer.class));
if (tokenVersion < user.getTokenVersion()) {
    throw new TokenExpiredException("Token version outdated. Please re-login.");
}
```

---

### S3. "You added a new endpoint but it's accessible without authentication. Why?"

**Answer:**
**Most common cause:** The endpoint path matches a `permitAll()` pattern.

Check order:
1. Security matcher order — **first match wins**
2. New endpoint might match `/api/public/**` or similar wildcard
3. Method-level security (`@PreAuthorize`) might be missing

```java
http.authorizeHttpRequests(auth -> auth
    .requestMatchers("/api/auth/**").permitAll()  // This might match your new endpoint!
    .requestMatchers("/api/public/**").permitAll()
    .anyRequest().authenticated()                  // This should catch everything else
);
```

**Fix:** Be specific with permit patterns. Avoid broad wildcards. Use `.anyRequest().authenticated()` as the last rule.

**Follow-up trap:** *"I added @PreAuthorize but it's still not enforced."*
Check: Is `@EnableMethodSecurity` on a `@Configuration` class? Is the method `public`? Is it being called from within the same class (proxy bypass)?

---

### S4. "POST requests return 403 Forbidden but GET works fine. What's happening?"

**Answer:**
This is almost certainly **CSRF protection**. Spring Security enables CSRF by default, which protects state-changing methods (POST, PUT, DELETE) but not GET.

For REST APIs with JWT, CSRF should be disabled:
```java
http.csrf(csrf -> csrf.disable()); // Safe because JWT isn't auto-sent by browser
```

For session-based apps, include CSRF token in forms:
```html
<input type="hidden" name="_csrf" th:value="${_csrf.token}"/>
```

**Follow-up:** *"Is it safe to disable CSRF for all REST APIs?"*
Only if you use token-based auth (JWT in Authorization header). If your API uses cookies for authentication, keep CSRF enabled!

---

### S5. "Your custom filter runs twice per request. Why?"

**Answer:**
You likely extended `GenericFilterBean` or `Filter` instead of `OncePerRequestFilter`.

```java
// WRONG — may run multiple times (internal forwards, includes)
public class JwtFilter extends GenericFilterBean { ... }

// CORRECT — guaranteed once per request
public class JwtFilter extends OncePerRequestFilter { ... }
```

Also check: Are you registering the filter as both a `@Component` (auto-discovered) AND manually in `SecurityFilterChain`? That causes double registration.

```java
// If @Component is on the filter, don't also add it manually
// Option 1: Remove @Component, register manually:
.addFilterBefore(new JwtFilter(jwtService), UsernamePasswordAuthenticationFilter.class)

// Option 2: Keep @Component, inject and register:
.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
// But NOT both!
```

---

### S6. "@PreAuthorize is being completely ignored. What went wrong?"

**Answer:**

Checklist in order of likelihood:

1. **Missing annotation:** `@EnableMethodSecurity` not on any `@Configuration` class
   ```java
   @Configuration
   @EnableMethodSecurity // THIS IS REQUIRED
   public class SecurityConfig { ... }
   ```

2. **Self-invocation (proxy bypass):** Calling the secured method from the same class
   ```java
   public class UserService {
       public void doSomething() {
           deleteUser(1L); // BYPASSES proxy! @PreAuthorize ignored!
       }
       
       @PreAuthorize("hasRole('ADMIN')")
       public void deleteUser(Long id) { ... }
   }
   ```

3. **Non-public method:** CGLIB proxies can't intercept private/protected methods

4. **Wrong import:** Using `@PreAuthorize` from wrong package

---

### S7. "Token expiry is 1 hour, but users get logged out after 15 minutes. Diagnose."

**Answer:**

Possible causes:

| Cause | How to Detect |
|-------|--------------|
| **Server clock drift** | Servers in different time zones, JWT `iat` and `exp` use server time |
| **Session timeout** | Spring session timeout < JWT expiry: `server.servlet.session.timeout=15m` |
| **Load balancer routing** | Different servers have different JWT secrets → token invalid on other server |
| **Multiple auth layers** | Gateway/proxy has its own shorter timeout |

**Fix:** Ensure all servers use UTC, same secret/key, stateless session (no server session timeout), and check infrastructure timeouts.

---

### S8. "Your microservice-to-microservice auth fails. What's the right pattern?"

**Answer:**

Don't propagate user JWT between services — use **service-to-service authentication**:

| Pattern | How | When |
|---------|-----|------|
| **Shared JWT secret** | Same signing key on all services | Simple, not recommended at scale |
| **OAuth2 Client Credentials** | Service has its own client_id/secret, gets token from auth server | ✅ Recommended |
| **mTLS (Mutual TLS)** | Both sides present certificates | Infrastructure-level, most secure |
| **Service mesh (Istio)** | Sidecar handles auth transparently | K8s environments |

```java
// OAuth2 Client Credentials flow
@Configuration
public class WebClientConfig {
    @Bean
    public WebClient webClient(OAuth2AuthorizedClientManager clientManager) {
        var filter = new ServletOAuth2AuthorizedClientExchangeFilterFunction(clientManager);
        filter.setDefaultClientRegistrationId("internal-service");
        return WebClient.builder()
            .apply(filter.oauth2Configuration())
            .build();
    }
}
```

---

### S9. "Rate limiting returns 429 but legitimate users are affected. How to improve?"

**Answer:**

Problems with basic rate limiting:
1. **One limit for all** — power users and casual users get same limit
2. **IP-based limiting** — shared IPs (corporate NAT) block many users
3. **No burst allowance** — brief spikes get blocked

**Improvements:**

```java
// Tiered rate limiting based on user type
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, 
            HttpServletResponse response, FilterChain chain) {
        String key = getUserIdentifier(request); // User ID, not IP
        Bucket bucket = buckets.computeIfAbsent(key, k -> createBucket(request));
        
        if (bucket.tryConsume(1)) {
            response.addHeader("X-Rate-Limit-Remaining", 
                String.valueOf(bucket.getAvailableTokens()));
            chain.doFilter(request, response);
        } else {
            response.setStatus(429);
            response.addHeader("Retry-After", "60");
            response.getWriter().write("{\"error\": \"Rate limit exceeded\"}");
        }
    }
    
    private Bucket createBucket(HttpServletRequest request) {
        // Different limits for different user tiers
        if (isAdminUser(request)) return Bucket.builder()
            .addLimit(Bandwidth.classic(1000, Refill.greedy(1000, Duration.ofMinutes(1)))).build();
        return Bucket.builder()
            .addLimit(Bandwidth.classic(100, Refill.greedy(100, Duration.ofMinutes(1)))).build();
    }
}
```

**Best practices:** Rate limit by user ID (not IP), use sliding window (not fixed), add `Retry-After` header, implement graceful degradation, use distributed rate limiting (Redis) in multi-instance deployments.

---

## Part 4: Spring Caching — Theory & Scenarios

---

### Q16. How does Spring Cache abstraction work?

**Answer:**

Spring provides a transparent caching layer through annotations. The core annotations:

| Annotation | Purpose | When |
|-----------|---------|------|
| `@Cacheable` | Cache the result | First call → execute + cache. Subsequent → return cached |
| `@CacheEvict` | Remove from cache | When data changes |
| `@CachePut` | Update cache | Always execute method + update cache |
| `@Caching` | Combine multiple cache operations | Complex scenarios |
| `@CacheConfig` | Class-level cache defaults | Reduce repetition |

```java
@Service
@CacheConfig(cacheNames = "users") // Default cache name for all methods
public class UserService {
    
    @Cacheable(key = "#id") // Cache key = method param "id"
    public User findById(Long id) {
        log.info("DB HIT for user: {}", id); // Only logged on cache miss
        return userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException(id));
    }
    
    @CachePut(key = "#user.id") // Update cache after save
    public User updateUser(User user) {
        return userRepository.save(user);
    }
    
    @CacheEvict(key = "#id") // Remove from cache on delete
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }
    
    @CacheEvict(allEntries = true) // Clear entire cache
    @Scheduled(fixedRate = 3600000) // Every hour
    public void evictAllCache() {
        log.info("Cache cleared");
    }
}
```

**Configuration:**
```java
@Configuration
@EnableCaching
public class CacheConfig {
    @Bean
    public CacheManager cacheManager() {
        // Simple in-memory cache
        CaffeineCacheManager manager = new CaffeineCacheManager("users", "products");
        manager.setCaffeine(Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .recordStats()); // Enable cache hit/miss metrics
        return manager;
    }
}
```

---

### Q17. Compare cache providers — when to use which?

**Answer:**

| Provider | Type | Best For | Limitations |
|---------|------|----------|-------------|
| **ConcurrentHashMap** | In-memory, single JVM | Dev, testing | No TTL, no eviction |
| **Caffeine** | In-memory, single JVM | High-performance local cache | Single JVM only |
| **EhCache** | In-memory + disk | Medium apps with overflow | Heavier config |
| **Redis** | Distributed | Multi-instance, microservices | Network latency, extra infra |
| **Hazelcast** | Distributed, embedded | Clustered apps, near-cache | Complex topology |

**Decision tree:**
```
Single instance? → Caffeine (fastest)
Multiple instances? → Redis (most common) or Hazelcast
Need disk overflow? → EhCache
Need pub/sub + cache? → Redis
```

---

### Q18. What is the Cache Stampede problem and how to prevent it?

**Answer:**

**Cache stampede** (aka thundering herd) happens when a popular cache entry expires and hundreds of concurrent requests ALL hit the database simultaneously to rebuild the cache.

```
Cache entry expires
    ↓
100 requests arrive simultaneously
    ↓
All 100 get cache miss
    ↓
All 100 hit database → DB overwhelmed!
```

**Solutions:**

| Strategy | How | Trade-off |
|---------|-----|-----------|
| **Locking** | Only first request queries DB, others wait | Latency for waiting requests |
| **Probabilistic early expiry** | Randomly refresh before TTL | Slight staleness |
| **Background refresh** | Cron job refreshes cache before expiry | Wasted resources if data rarely accessed |
| **Never expire + async refresh** | Always serve stale, refresh in background | Brief staleness |

```java
// Locking approach with @Cacheable + sync
@Cacheable(value = "products", key = "#id", sync = true)
// sync = true → only one thread loads cache on miss, others wait
public Product findById(Long id) {
    return productRepository.findById(id).orElseThrow();
}
```

---

### S10. "Cache returns stale data after you updated the database. What happened?"

**Answer:**

**Root causes:**
1. **Missing `@CacheEvict` on update/delete methods**
2. **Cache key mismatch** — update uses different key than read
3. **Transaction ordering** — cache evicted before DB committed (another request reads old DB data into cache)
4. **Distributed cache + local cache** — updated Redis but local Caffeine still has old value

**Fix pattern:**
```java
// WRONG — updates DB but cache still has old data
public void updateProduct(Product p) {
    productRepository.save(p);
    // Cache not touched!
}

// CORRECT — evict cache after DB update
@CacheEvict(value = "products", key = "#product.id")
@Transactional
public Product updateProduct(Product product) {
    return productRepository.save(product);
}

// EVEN BETTER — update cache with new value
@CachePut(value = "products", key = "#product.id")
@Transactional
public Product updateProduct(Product product) {
    return productRepository.save(product);
}
```

---

## Part 5: Performance Tuning — Theory & Scenarios

---

### Q19. How do you configure HikariCP connection pool optimally?

**Answer:**

HikariCP is Spring Boot's default connection pool. Wrong configuration is one of the top causes of production issues.

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 10      # Max connections in pool
      minimum-idle: 5             # Min idle connections
      idle-timeout: 300000        # 5 min — close idle connections
      max-lifetime: 1800000       # 30 min — recycle connections
      connection-timeout: 30000   # 30 sec — wait for connection
      leak-detection-threshold: 60000  # 60 sec — log connection leaks
```

**Sizing formula:**
```
Pool Size = (core_count * 2) + effective_spindle_count
For most web apps: 10-20 connections is optimal
```

**Common mistakes:**

| Mistake | Problem | Fix |
|---------|---------|-----|
| Pool size = 100 | DB overwhelmed, connection overhead | Start with 10, measure |
| No leak detection | Connections never returned to pool | Set `leak-detection-threshold` |
| No max-lifetime | Stale connections cause errors | Set to less than DB timeout |
| minimum-idle = maximum | No elasticity | Let minimum-idle < maximum |

---

### Q20. How do you tune JVM for Spring Boot in production?

**Answer:**

```bash
java -server \
  -Xms512m -Xmx512m \    # Set min=max heap to avoid resizing
  -XX:+UseG1GC \           # G1 GC — good default for most apps
  -XX:MaxGCPauseMillis=200 \  # Target max GC pause
  -XX:+HeapDumpOnOutOfMemoryError \  # Dump heap on OOM for analysis
  -XX:HeapDumpPath=/var/log/app/heapdump.hprof \
  -Xlog:gc*:file=/var/log/app/gc.log:time,uptime,level:filecount=5,filesize=10M \
  -jar app.jar
```

**Key decisions:**

| Parameter | Guidance |
|-----------|----------|
| **Heap size (-Xmx)** | 70% of container memory for Docker; leave room for metaspace + threads |
| **GC Algorithm** | G1GC for most apps, ZGC for ultra-low latency, Parallel for batch |
| **Metaspace** | Usually fine with defaults unless heavy reflection/proxies |
| **Thread stack size (-Xss)** | Default 1MB; reduce to 512KB if many threads |

**INTERVIEW TIP:** "-Xms and -Xmx should be the SAME in production. Different values cause the JVM to pause for resizing."

---

### Q21. Explain the N+1 query problem and all ways to fix it in Spring Data JPA.

**Answer:**

**The problem:**
```java
// 1 query: SELECT * FROM departments
List<Department> depts = departmentRepository.findAll();

// N queries: SELECT * FROM employees WHERE dept_id = ? (for EACH department)
for (Department d : depts) {
    d.getEmployees().size(); // Triggers lazy load → 1 query per department!
}
// Total: 1 + N queries = 101 queries for 100 departments!
```

**All solutions:**

| Solution | How | Pros | Cons |
|---------|-----|------|------|
| `@EntityGraph` | Hint to JPA to fetch eagerly | Declarative, clean | Static |
| `JOIN FETCH` (JPQL) | Explicit join in query | Full control | Verbosity |
| `@BatchSize` | Batch lazy loads | Reduces to 1 + N/batch | Still multiple queries |
| `@Fetch(FetchMode.SUBSELECT)` | One subselect for all collections | Single extra query | Hibernate-specific |
| DTO projection | Select only needed fields | Most efficient | More code |

```java
// Solution 1: @EntityGraph
@EntityGraph(attributePaths = {"employees"})
List<Department> findAll();

// Solution 2: JOIN FETCH
@Query("SELECT d FROM Department d JOIN FETCH d.employees")
List<Department> findAllWithEmployees();

// Solution 3: @BatchSize on entity
@OneToMany(mappedBy = "department")
@BatchSize(size = 20) // Load employees in batches of 20
private List<Employee> employees;
```

---

### S11. "API response time degraded from 50ms to 2 seconds over 6 months. How do you diagnose?"

**Answer:**

**Systematic investigation order:**

1. **Check metrics first** — Grafana/Actuator for CPU, memory, GC pauses, thread count
2. **Database slow queries** — Enable slow query log, check execution plans
3. **Connection pool exhaustion** — Hikari metrics: active connections hitting max?
4. **Data growth** — Same queries, but tables grew from 1K to 1M rows without indexes
5. **Memory leaks** — Heap growing over time, frequent full GCs
6. **External service degradation** — HTTP client timeouts increased
7. **Thread pool saturation** — All threads busy, requests queuing

```yaml
# Enable Actuator metrics
management:
  endpoints:
    web:
      exposure:
        include: health,metrics,hikaricp,caches
  metrics:
    tags:
      application: myapp
```

**Quick wins to check:**
```sql
-- Find slow queries
SHOW PROCESSLIST;
-- Check missing indexes
EXPLAIN SELECT * FROM orders WHERE user_id = 123;
-- Check table sizes
SELECT table_name, table_rows, data_length/1024/1024 AS size_mb
FROM information_schema.tables WHERE table_schema = 'mydb';
```

---

### S12. "Memory keeps growing until OutOfMemoryError. How do you find the leak?"

**Answer:**

**Step 1: Enable heap dump on OOM**
```bash
-XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/heapdump.hprof
```

**Step 2: Analyze with tools**
- Eclipse MAT (Memory Analyzer Tool) — find dominator tree
- JVisualVM — real-time monitoring
- `jmap -dump:format=b,file=heap.hprof <pid>` — manual dump

**Common Spring Boot memory leaks:**

| Leak Source | How It Happens | Fix |
|-------------|---------------|-----|
| `@Scope("singleton")` holding data | Static list that only grows | Use bounded collections |
| Thread-local not cleaned | ThreadLocal in pooled threads (Tomcat) | Always clean in `finally` |
| Hibernate session cache | Large query results cached in L1 | Clear session periodically |
| Event listeners not removed | Observer pattern accumulates listeners | Use weak references |
| Ehcache/Caffeine misconfigured | No max size, no TTL | Set `maximumSize` + `expireAfterWrite` |
| Custom ClassLoader | Hot-reload leaves old classes | Proper unloading |

---

### S13. "Thread pool exhaustion: all requests hang under load. Diagnose."

**Answer:**

```bash
# Get thread dump
jstack <pid> > threaddump.txt

# Look for: all threads in WAITING/BLOCKED state
grep -c "WAITING\|BLOCKED" threaddump.txt
```

**Common causes:**

| Cause | Thread Dump Shows | Fix |
|-------|-------------------|-----|
| **Slow DB queries** | Threads waiting on JDBC connection | Optimize queries, add indexes |
| **Connection pool exhausted** | Threads waiting on `HikariPool.getConnection()` | Increase pool size or fix leaks |
| **Deadlock** | Two threads each holding a lock the other needs | Fix lock ordering |
| **External service timeout** | Threads blocked on HTTP call | Add timeouts, circuit breaker |
| **Synchronized method** | All threads waiting on one lock | Use concurrent data structures |

```java
// Fix: Always set timeouts on external calls
RestTemplate restTemplate = new RestTemplate();
HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory();
factory.setConnectTimeout(3000);  // 3 sec connect
factory.setReadTimeout(5000);     // 5 sec read
restTemplate.setRequestFactory(factory);

// Fix: Circuit breaker for failing services
@CircuitBreaker(name = "userService", fallbackMethod = "getUserFallback")
public User getUser(Long id) {
    return restTemplate.getForObject("http://user-service/users/" + id, User.class);
}
```

---

### Q22. What is Spring Boot Actuator and which endpoints are critical for production?

**Answer:**

| Endpoint | Purpose | Production? |
|----------|---------|------------|
| `/actuator/health` | App health + dependency checks | ✅ Essential (K8s probes) |
| `/actuator/metrics` | JVM, HTTP, Hikari, cache metrics | ✅ Essential |
| `/actuator/info` | Build info, git commit | ✅ Useful |
| `/actuator/env` | Environment properties | ⚠️ Careful — may expose secrets |
| `/actuator/beans` | All Spring beans | 🔒 Dev only |
| `/actuator/threaddump` | Thread dump | 🔒 Admin only |
| `/actuator/heapdump` | Heap dump | 🔒 Never in production |

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: when-authorized # Don't expose DB details publicly
  health:
    db:
      enabled: true
    redis:
      enabled: true
```

**Custom health indicator:**
```java
@Component
public class PaymentGatewayHealthIndicator implements HealthIndicator {
    @Override
    public Health health() {
        boolean isUp = checkPaymentGateway();
        return isUp ? Health.up().withDetail("provider", "Stripe").build()
                     : Health.down().withDetail("error", "Connection refused").build();
    }
}
```

---

### Q23. Virtual Threads (Project Loom) in Spring Boot — what changes?

**Answer:**

Java 21 virtual threads are lightweight threads managed by the JVM, not the OS. Spring Boot 3.2+ supports them with a single property:

```yaml
spring:
  threads:
    virtual:
      enabled: true  # All request handling uses virtual threads
```

**Impact:**

| Aspect | Platform Threads | Virtual Threads |
|--------|-----------------|----------------|
| Cost | ~1MB stack each | ~1KB each |
| Count | Hundreds | Millions |
| Blocking I/O | Blocks expensive OS thread | Blocks cheap virtual thread |
| Connection pool | MUST limit pool to prevent DB overload | Same — STILL need pool limits! |
| CPU-bound work | Same performance | No benefit (may be worse) |

**INTERVIEW TIP:** Virtual threads don't replace connection pooling or reactive programming for CPU-bound tasks. They eliminate the need for reactive patterns when the bottleneck is I/O waiting.

```java
// What virtual threads solve: No need for WebFlux just for I/O concurrency
// Before (reactive for performance):
Mono<User> getUser(Long id);

// After (virtual threads — blocking is cheap):
User getUser(Long id); // Simple, blocking, but still concurrent!
```

**Follow-up trap:** *"Should we remove HikariCP connection pool limits with virtual threads?"*
No! Virtual threads can handle millions of concurrent requests, but your database can't handle millions of concurrent connections. Keep the pool at 10-20.

---

*Next sections: Docker, Cloud/DevOps, Database/Caching, and System Design continue in their respective files.*
