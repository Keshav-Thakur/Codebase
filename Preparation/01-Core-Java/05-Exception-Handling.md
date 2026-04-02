# Chapter 5: Exception Handling

---

## 🔷 Theory Questions

---

**Q: What is the exception hierarchy in Java?**

All exceptions and errors extend `Throwable`. It has two direct subclasses:
- **`Error`** — serious JVM-level problems (`OutOfMemoryError`, `StackOverflowError`). You should **not** catch these.
- **`Exception`** — application-level problems. Further split into:
  - **Checked exceptions** (`IOException`, `SQLException`) — must be declared or caught at compile time.
  - **Unchecked exceptions** (`RuntimeException` subclasses like `NullPointerException`, `IllegalArgumentException`) — not enforced at compile time.

```
Throwable
├── Error (unchecked — don't catch)
│   ├── OutOfMemoryError
│   ├── StackOverflowError
│   └── ...
└── Exception
    ├── IOException (checked)
    ├── SQLException (checked)
    └── RuntimeException (unchecked)
        ├── NullPointerException
        ├── IllegalArgumentException
        └── ...
```

⚡ **Follow-up Trap:** "Is `Error` checked or unchecked?" — Unchecked. Only `Exception` subclasses (excluding `RuntimeException`) are checked.

---

**Q: What is the difference between checked and unchecked exceptions?**

| Aspect | Checked | Unchecked |
|--------|---------|-----------|
| Enforced at | Compile time | Runtime only |
| Superclass | `Exception` (not `RuntimeException`) | `RuntimeException`, `Error` |
| Must declare/catch? | Yes | No |
| Typical cause | External failures (I/O, DB) | Programming bugs (null deref, bad index) |

```java
// Checked — compiler forces handling
public void readFile() throws IOException {
    FileInputStream fis = new FileInputStream("data.txt");
}

// Unchecked — compiles fine, blows up at runtime
public void process(String s) {
    s.length(); // NullPointerException if s is null
}
```

💡 **Real-world Insight:** Spring and Hibernate deliberately use unchecked exceptions (`DataAccessException`, `HibernateException`) to avoid polluting service layers with `throws` clauses.

---

**Q: What is the difference between `throw` and `throws`?**

- **`throw`** — used inside a method body to actually throw an exception object.
- **`throws`** — used in the method signature to declare that a method *might* throw certain exceptions.

```java
// throws — declaration
public void connect() throws SQLException {
    // ...
    // throw — actual throwing
    throw new SQLException("Connection refused");
}
```

⚡ **Follow-up Trap:** "Can `throws` declare unchecked exceptions?" — Yes, it's legal but unnecessary since the compiler doesn't enforce it.

---

**Q: How does `try-catch-finally` work? Is `finally` always executed?**

`finally` executes **after** `try` (and `catch` if triggered), regardless of whether an exception occurred. It is guaranteed to run unless:
1. `System.exit()` is called.
2. The JVM crashes or the thread is killed.
3. An infinite loop or deadlock in `try`/`catch`.

```java
try {
    int result = 10 / 0;
} catch (ArithmeticException e) {
    System.out.println("Caught: " + e.getMessage());
} finally {
    System.out.println("Always runs"); // always prints
}
```

💡 **Real-world Insight:** `finally` is the classic place for resource cleanup (closing streams, releasing locks) in pre-Java-7 code.

---

**Q: What is `try-with-resources` and how does it work?**

Introduced in Java 7. Any resource declared in the `try(...)` parentheses is automatically closed at the end of the block. The resource must implement `AutoCloseable`.

```java
try (BufferedReader br = new BufferedReader(new FileReader("file.txt"))) {
    return br.readLine();
} // br.close() called automatically — even if exception is thrown
```

The compiler generates an implicit `finally` block that calls `close()`. If both the `try` body and `close()` throw exceptions, the `close()` exception becomes a **suppressed exception** attached to the primary one.

⚡ **Follow-up Trap:** "What interface must a resource implement — `Closeable` or `AutoCloseable`?" — `AutoCloseable`. `Closeable` extends `AutoCloseable` but restricts `close()` to throw only `IOException`.

---

**Q: What are suppressed exceptions?**

When `try-with-resources` encounters an exception in the `try` block AND the `close()` method also throws, the close exception is **suppressed** (not lost). You retrieve them via `Throwable.getSuppressed()`.

```java
try (MyResource r = new MyResource()) {
    throw new RuntimeException("Primary");
} // r.close() throws new RuntimeException("From close")

// Caught exception: "Primary"
// e.getSuppressed()[0].getMessage() → "From close"
```

💡 **Real-world Insight:** Before Java 7, the close exception would silently replace the original, making debugging a nightmare.

---

**Q: What is multi-catch and when should you use it?**

Java 7 introduced multi-catch — handling multiple exception types in a single `catch` block using `|`.

```java
try {
    // risky code
} catch (IOException | SQLException e) {
    logger.error("External system failure", e);
    throw new ServiceException("Operation failed", e);
}
```

Rules:
- The exceptions must **not** be in the same hierarchy (can't do `Exception | IOException`).
- The variable `e` is implicitly `final` — you cannot reassign it.

⚡ **Follow-up Trap:** "Can you rethrow `e` inside a multi-catch?" — Yes, and Java 7+ performs precise rethrow analysis, narrowing the type.

---

**Q: What is exception chaining and why is it important?**

Exception chaining wraps a lower-level exception inside a higher-level one using the `cause` parameter. This preserves the full stack trace across abstraction layers.

```java
try {
    jdbcTemplate.query(...);
} catch (DataAccessException e) {
    throw new ServiceException("Failed to fetch users", e); // 'e' is the cause
}
```

Without chaining, you lose the root cause. Always pass the original exception as the `cause`.

💡 **Real-world Insight:** Spring's `DataAccessException` internally chains the original JDBC `SQLException`, so you can inspect `getCause()` for vendor-specific error codes.

---

**Q: When and how should you create custom exceptions?**

Create custom exceptions when:
1. You need **domain-specific semantics** (e.g., `InsufficientBalanceException`).
2. You want to carry **extra context** (error codes, entity IDs).
3. Standard exceptions don't convey *why* something failed.

```java
public class OrderNotFoundException extends RuntimeException {
    private final String orderId;

    public OrderNotFoundException(String orderId) {
        super("Order not found: " + orderId);
        this.orderId = orderId;
    }

    public String getOrderId() {
        return orderId;
    }
}
```

Best practices:
- Extend `RuntimeException` for business logic violations.
- Extend `Exception` only if callers **must** handle it.
- Provide constructors accepting `String message` and `Throwable cause`.

---

**Q: Why should you never catch `Throwable` or `Exception` broadly?**

Catching `Throwable` swallows `Error` types like `OutOfMemoryError` — the JVM is in an unstable state and your catch block may not even work. Catching generic `Exception` hides bugs like `NullPointerException` that should crash loudly.

```java
// ❌ Dangerous
try {
    processOrder();
} catch (Throwable t) {
    log.error("Something happened", t); // OOM? StackOverflow? Silenced.
}

// ✅ Specific
try {
    processOrder();
} catch (OrderValidationException e) {
    return ResponseEntity.badRequest().body(e.getMessage());
}
```

⚡ **Follow-up Trap:** "What about a global exception handler?" — Frameworks like Spring have `@ControllerAdvice` specifically for this; you still catch specific types within it.

---

**Q: What happens if you put a `return` statement in `finally`?**

The `return` in `finally` **overrides** any return from `try` or `catch`. This is a well-known pitfall.

```java
public int getValue() {
    try {
        return 1;
    } finally {
        return 2; // this wins — method returns 2
    }
}
```

It also **swallows exceptions**: if `try` throws and `finally` returns, the exception is silently lost.

💡 **Real-world Insight:** Most static analysis tools (SonarQube, SpotBugs) flag `return` in `finally` as a critical code smell.

---

**Q: What is exception translation in a layered architecture?**

Each layer catches exceptions from the layer below and wraps them in exceptions meaningful to its own abstraction:

```
DAO Layer     → throws DataAccessException
Service Layer → catches DataAccessException, throws ServiceException
Controller    → catches ServiceException, returns proper HTTP response
```

```java
// Service layer
public User getUser(Long id) {
    try {
        return userRepository.findById(id);
    } catch (DataAccessException e) {
        throw new ServiceException("User lookup failed", e);
    }
}
```

This prevents low-level details (SQL errors, file paths) from leaking to API consumers.

---

**Q: How does Spring `@ControllerAdvice` handle exceptions?**

`@ControllerAdvice` is a global exception handler for Spring MVC/REST controllers. Methods annotated with `@ExceptionHandler` catch exceptions thrown from any controller.

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(OrderNotFoundException e) {
        return ResponseEntity.status(404)
            .body(new ErrorResponse(e.getMessage(), "ORDER_NOT_FOUND"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneral(Exception e) {
        log.error("Unhandled exception", e);
        return ResponseEntity.status(500)
            .body(new ErrorResponse("Internal server error", "INTERNAL_ERROR"));
    }
}
```

⚡ **Follow-up Trap:** "What's the order of `@ExceptionHandler` matching?" — Spring picks the most specific exception type first. If both `RuntimeException` and `NullPointerException` handlers exist, NPE matches the NPE handler.

---

**Q: How should you log exceptions properly?**

Always pass the exception object as the **last argument** to the logger — SLF4J then prints the full stack trace.

```java
// ✅ Correct — stack trace preserved
log.error("Payment processing failed for order {}", orderId, exception);

// ❌ Wrong — loses stack trace
log.error("Payment processing failed: " + exception.getMessage());

// ❌ Wrong — toString() instead of stack trace
log.error("Payment processing failed: {}", exception);
```

💡 **Real-world Insight:** In production, lost stack traces are the #1 reason debugging takes hours instead of minutes.

---

**Q: What is the difference between `final`, `finally`, and `finalize`?**

| Keyword | Purpose |
|---------|---------|
| `final` | Modifier — class can't be extended, method can't be overridden, variable can't be reassigned |
| `finally` | Block that always executes after try-catch |
| `finalize()` | Deprecated method called by GC before object destruction (removed in Java 18+) |

⚡ **Follow-up Trap:** "Should you rely on `finalize()` for cleanup?" — Never. Use `try-with-resources` or explicit close methods. `finalize()` has unpredictable timing and was deprecated in Java 9.

---

**Q: Can a `finally` block throw an exception? What happens?**

Yes. If `finally` throws, it **replaces** any exception from `try`/`catch`. The original exception is lost.

```java
try {
    throw new IOException("Original");
} finally {
    throw new RuntimeException("From finally"); // IOException is lost!
}
```

This is another reason `try-with-resources` is preferred — it handles this via suppressed exceptions instead of silently replacing.

---

**Q: What is the difference between `Closeable` and `AutoCloseable`?**

| Aspect | `AutoCloseable` | `Closeable` |
|--------|----------------|-------------|
| Package | `java.lang` | `java.io` |
| Method | `close() throws Exception` | `close() throws IOException` |
| Idempotent? | Not required | Required to be idempotent |
| Used with | `try-with-resources` | `try-with-resources` (extends AutoCloseable) |

💡 **Real-world Insight:** Implement `AutoCloseable` for non-I/O resources (database connections, thread pools, locks).

---

**Q: Can you have `try` without `catch`?**

Yes, in two cases:
1. `try-finally` (no catch needed).
2. `try-with-resources` (no catch or finally needed).

```java
// try-finally — valid
try {
    lock.lock();
} finally {
    lock.unlock();
}

// try-with-resources — valid with no catch/finally
try (Connection conn = dataSource.getConnection()) {
    // use conn
}
```

---

**Q: What are best practices for exception handling in Java?**

1. **Catch specific exceptions** — never `catch (Exception e)` unless you're at the top-level handler.
2. **Don't swallow exceptions** — always log or rethrow.
3. **Use try-with-resources** — for anything `AutoCloseable`.
4. **Chain exceptions** — always pass `cause` when wrapping.
5. **Fail fast** — validate inputs early with `Objects.requireNonNull()`.
6. **Don't use exceptions for flow control** — they're expensive (stack trace capture).
7. **Document checked exceptions** — use `@throws` in Javadoc.
8. **Prefer unchecked for programming errors** — `IllegalArgumentException`, `IllegalStateException`.
9. **Never return `null` to indicate failure** — throw an exception or use `Optional`.
10. **Centralize handling** — use `@ControllerAdvice` in Spring apps.

---

**Q: Why are exceptions expensive in Java?**

The cost comes from `fillInStackTrace()` — when an exception object is created, the JVM walks the entire call stack to build the trace. This is orders of magnitude slower than normal control flow.

```java
// ❌ Anti-pattern — using exceptions for control flow
try {
    int value = Integer.parseInt(input);
} catch (NumberFormatException e) {
    // not a number — use default
    value = 0;
}

// ✅ Better
if (input.matches("-?\\d+")) {
    value = Integer.parseInt(input);
} else {
    value = 0;
}
```

⚡ **Follow-up Trap:** "Can you create an exception without the stack trace cost?" — Yes, override `fillInStackTrace()` to return `this`. Some frameworks do this for performance-critical exception types.

---

## 🔶 Scenario Questions

---

**Q: `return` in both `try` and `finally` — what gets returned and why?**

```java
public String test() {
    try {
        return "from try";
    } finally {
        return "from finally"; // ⚠️ compiler warning
    }
}
// Returns: "from finally"
```

**Why:** The JVM evaluates `return "from try"` and stores the value, but before the method actually returns, `finally` executes. The `return` in `finally` overwrites the pending return value.

**Worse scenario — exception swallowed:**
```java
public String test() {
    try {
        throw new RuntimeException("Boom!");
    } finally {
        return "from finally"; // exception silently eaten
    }
}
// Returns: "from finally" — no exception propagated!
```

💡 **Real-world Insight:** This has caused production incidents where errors silently disappeared. SonarQube rule `java:S1143` specifically flags this.

---

**Q: Your API swallows `NullPointerException` and returns 200. What goes wrong?**

```java
@GetMapping("/orders/{id}")
public ResponseEntity<Order> getOrder(@PathVariable Long id) {
    try {
        Order order = orderService.findById(id); // returns null
        return ResponseEntity.ok(order.toDto());  // NPE here!
    } catch (Exception e) {
        return ResponseEntity.ok().build(); // 200 with empty body 😱
    }
}
```

**What goes wrong:**
1. Client receives HTTP 200 with empty/null body — thinks success.
2. Downstream systems process a "successful" response with no data.
3. NPE is never logged — you have **zero visibility** into the bug.
4. The actual problem (service returning `null`) is masked indefinitely.

**Fix:**
```java
@GetMapping("/orders/{id}")
public ResponseEntity<Order> getOrder(@PathVariable Long id) {
    Order order = orderService.findById(id);
    if (order == null) {
        throw new OrderNotFoundException(id);
    }
    return ResponseEntity.ok(order.toDto());
}
// Let @ControllerAdvice handle OrderNotFoundException → 404
```

---

**Q: When should you create custom exceptions vs use standard ones?**

**Use standard exceptions when:**
- The meaning is already clear: `IllegalArgumentException` for bad input, `IllegalStateException` for wrong object state, `UnsupportedOperationException` for unimplemented methods.

**Create custom exceptions when:**
- You need **domain context**: `InsufficientFundsException(accountId, balance, requested)`.
- You want **error codes** for API consumers: `ApiException(ErrorCode.DUPLICATE_EMAIL)`.
- You need to differentiate in `@ExceptionHandler` — standard exceptions are too broad to map to specific HTTP statuses.

```java
// Standard — sufficient
if (age < 0) throw new IllegalArgumentException("Age cannot be negative");

// Custom — needed for domain meaning
if (account.getBalance() < amount) {
    throw new InsufficientFundsException(account.getId(), account.getBalance(), amount);
}
```

⚡ **Follow-up Trap:** "Should custom exceptions be checked or unchecked?" — Unchecked (extend `RuntimeException`) for most backend applications. Checked exceptions pollute method signatures across layers.

---

**Q: `try-with-resources` with two resources — one `close()` fails. What happens to the other?**

Both resources are closed in **reverse declaration order**, and closing continues even if one fails.

```java
try (ResourceA a = new ResourceA();  // closed second
     ResourceB b = new ResourceB()) { // closed first
    b.doWork();
}
```

If `b.close()` throws and then `a.close()` also throws:
- `b.close()`'s exception is the **primary** exception.
- `a.close()`'s exception becomes a **suppressed** exception on the primary.

If the `try` body throws AND `close()` throws:
- Body's exception is primary; `close()` exceptions are suppressed.

```java
// Verification
try {
    // ...
} catch (Exception e) {
    System.out.println("Primary: " + e.getMessage());
    for (Throwable s : e.getSuppressed()) {
        System.out.println("Suppressed: " + s.getMessage());
    }
}
```

💡 **Real-world Insight:** This is exactly how JDBC `Connection` + `PreparedStatement` cleanup works — both get closed even if one fails.

---

**Q: Exception translation in layered architecture: DAO → Service → Controller**

```java
// DAO Layer
@Repository
public class UserRepositoryImpl implements UserRepository {
    public User findById(Long id) {
        try {
            return jdbcTemplate.queryForObject(SQL, mapper, id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
        // Other DataAccessExceptions propagate naturally
    }
}

// Service Layer — translates data exceptions to business exceptions
@Service
public class UserService {
    public UserDto getUser(Long id) {
        User user = userRepository.findById(id);
        if (user == null) {
            throw new UserNotFoundException(id); // business exception
        }
        try {
            enrichUserProfile(user);
        } catch (ExternalApiException e) {
            throw new ServiceException("Profile enrichment failed", e); // chain it
        }
        return UserMapper.toDto(user);
    }
}

// Controller — handled by @ControllerAdvice, no try-catch needed
@RestController
public class UserController {
    @GetMapping("/users/{id}")
    public ResponseEntity<UserDto> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUser(id));
    }
}

// Global Exception Handler
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorBody> handleNotFound(UserNotFoundException e) {
        return ResponseEntity.status(404).body(new ErrorBody(e.getMessage()));
    }

    @ExceptionHandler(ServiceException.class)
    public ResponseEntity<ErrorBody> handleServiceError(ServiceException e) {
        log.error("Service layer failure", e);
        return ResponseEntity.status(500).body(new ErrorBody("Internal error"));
    }
}
```

**Key principle:** Each layer only knows about exceptions from *its own* abstraction level.

---

**Q: A developer writes `catch (Exception e) {}` — an empty catch block. What's the impact?**

This is called **exception swallowing** — one of the worst anti-patterns.

**Impact:**
1. **Silent data corruption** — a failed database write is never retried or reported.
2. **Impossible debugging** — no log entry, no stack trace, no evidence anything went wrong.
3. **Cascading failures** — downstream code assumes the operation succeeded.

```java
// ❌ This code has caused production outages
try {
    paymentGateway.charge(order);
} catch (Exception e) {
    // "it'll never happen"
}
order.setStatus(PAID); // marked as paid even if charge failed!
```

**Fix — at minimum, log it:**
```java
try {
    paymentGateway.charge(order);
} catch (PaymentException e) {
    log.error("Payment failed for order {}", order.getId(), e);
    throw new OrderProcessingException("Payment failed", e);
}
```

---

**Q: You see `catch (NullPointerException e)` in a code review. What's your feedback?**

**Reject it.** Catching NPE is almost always a code smell — it means the code doesn't validate its inputs or handle nulls properly.

```java
// ❌ Catching NPE
try {
    String city = user.getAddress().getCity().toUpperCase();
} catch (NullPointerException e) {
    city = "UNKNOWN";
}

// ✅ Proper null handling
String city = Optional.ofNullable(user)
    .map(User::getAddress)
    .map(Address::getCity)
    .map(String::toUpperCase)
    .orElse("UNKNOWN");
```

⚡ **Follow-up Trap:** "Is there ever a valid case for catching NPE?" — Rarely. When calling third-party library code with poor documentation, it *may* be acceptable as a defensive measure, but it should be logged and documented.

---

**Q: How do you handle exceptions in a `CompletableFuture` pipeline?**

`CompletableFuture` doesn't throw checked exceptions directly. Exceptions propagate through the chain and are handled with `exceptionally()` or `handle()`.

```java
CompletableFuture.supplyAsync(() -> {
        return orderService.findOrder(id); // may throw
    })
    .thenApply(order -> enrichOrder(order))
    .exceptionally(ex -> {
        log.error("Order pipeline failed", ex);
        return fallbackOrder(id);
    });
```

**Pitfalls:**
- `exceptionally()` receives a `CompletionException` wrapping the original — call `getCause()`.
- If you need both result and exception, use `handle((result, ex) -> ...)`.
- Uncaught exceptions in `CompletableFuture` are **silently lost** if you never call `get()` or `join()`.

💡 **Real-world Insight:** In microservices, async exception handling is where most bugs hide. Always add `.exceptionally()` to every pipeline.

---

**Q: What happens when an exception is thrown inside a `@Transactional` method?**

Spring's default behavior:
- **Unchecked exceptions** (`RuntimeException` and its subclasses) → **rollback**.
- **Checked exceptions** → **no rollback** (commit proceeds).

```java
@Transactional
public void transferMoney(Long from, Long to, BigDecimal amount) {
    accountRepo.debit(from, amount);
    accountRepo.credit(to, amount);
    
    // If this throws RuntimeException → both debit and credit are rolled back ✅
    notificationService.send(from, to, amount);
}
```

**Override with annotation:**
```java
@Transactional(rollbackFor = Exception.class)           // rollback on ALL exceptions
@Transactional(noRollbackFor = MailSendException.class)  // don't rollback for this one
```

⚡ **Follow-up Trap:** "What if the `@Transactional` method catches the exception internally?" — The transaction won't rollback because Spring's proxy never sees the exception. The proxy intercepts at the method boundary.

---

**Q: Your application throws `StackOverflowError`. How do you diagnose and fix it?**

`StackOverflowError` is an `Error` (not `Exception`) caused by unbounded recursion.

**Diagnosis:**
1. Read the stack trace — look for repeating method calls.
2. The repeating pattern reveals the infinite recursion cycle.

**Common causes:**
```java
// 1. Missing base case in recursion
public int factorial(int n) {
    return n * factorial(n - 1); // never stops for negative n
}

// 2. Circular toString/hashCode — JPA entities referencing each other
@Entity
public class Order {
    @OneToMany(mappedBy = "order")
    private List<OrderItem> items; // items.toString() → order.toString() → items...
}

// 3. Circular dependency in bean initialization (Spring)
```

**Fix:**
- Add proper base cases.
- Use `@ToString.Exclude` (Lombok) or custom `toString()` for bidirectional JPA relationships.
- Increase stack size with `-Xss` only as a last resort.

---

**Q: A checked exception is thrown inside a lambda. How do you handle it?**

Functional interfaces like `Function`, `Consumer`, and `Supplier` don't declare checked exceptions. You cannot throw checked exceptions from lambdas directly.

```java
// ❌ Won't compile
list.stream()
    .map(item -> parseJson(item))   // parseJson throws IOException
    .collect(Collectors.toList());
```

**Solutions:**

```java
// 1. Wrap in unchecked exception
list.stream()
    .map(item -> {
        try {
            return parseJson(item);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    })
    .collect(Collectors.toList());

// 2. Create a sneaky-throw utility (use with caution)
@FunctionalInterface
public interface CheckedFunction<T, R> {
    R apply(T t) throws Exception;
}

public static <T, R> Function<T, R> unchecked(CheckedFunction<T, R> fn) {
    return t -> {
        try { return fn.apply(t); }
        catch (Exception e) { throw new RuntimeException(e); }
    };
}

// Usage
list.stream().map(unchecked(item -> parseJson(item))).collect(toList());
```

💡 **Real-world Insight:** Libraries like Vavr and Lombok (`@SneakyThrows`) provide cleaner solutions, but understand the trade-offs before using them.

---

**Q: You have a REST API and want consistent error responses. Design the exception handling strategy.**

```java
// 1. Base API exception
public abstract class ApiException extends RuntimeException {
    private final String errorCode;
    private final HttpStatus status;

    protected ApiException(String message, String errorCode, HttpStatus status) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }
    // getters
}

// 2. Specific exceptions
public class ResourceNotFoundException extends ApiException {
    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " not found: " + id, "NOT_FOUND", HttpStatus.NOT_FOUND);
    }
}

public class BusinessRuleViolationException extends ApiException {
    public BusinessRuleViolationException(String message) {
        super(message, "BUSINESS_RULE_VIOLATION", HttpStatus.UNPROCESSABLE_ENTITY);
    }
}

// 3. Unified error response DTO
public record ErrorResponse(
    String errorCode,
    String message,
    Instant timestamp,
    String path
) {}

// 4. Global handler
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(
            ApiException e, HttpServletRequest request) {
        ErrorResponse body = new ErrorResponse(
            e.getErrorCode(), e.getMessage(), Instant.now(), request.getRequestURI()
        );
        return ResponseEntity.status(e.getStatus()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException e, HttpServletRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
            .map(f -> f.getField() + ": " + f.getDefaultMessage())
            .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest()
            .body(new ErrorResponse("VALIDATION_ERROR", message,
                Instant.now(), request.getRequestURI()));
    }
}
```

💡 **Real-world Insight:** This pattern ensures every error response has the same JSON structure — critical for frontend teams and API consumers to build reliable error handling.

---

**Q: What's wrong with this code? How does `finally` interact with the returned value?**

```java
public int increment() {
    int x = 1;
    try {
        return x;    // returns 1, not 2
    } finally {
        x++;         // x becomes 2, but the return value was already captured
    }
}
```

**Answer:** The method returns `1`. The return value (primitive `int`) is captured *before* `finally` runs. `finally` modifies the local variable, but the return value is already on the stack.

**But with mutable objects, it's different:**
```java
public List<String> getNames() {
    List<String> names = new ArrayList<>();
    try {
        names.add("Alice");
        return names;       // returns reference — list IS mutable 
    } finally {
        names.add("Bob");   // modifies the SAME object
    }
}
// Returns: ["Alice", "Bob"] — finally mutated the object!
```

⚡ **Follow-up Trap:** "Does this apply to `String`?" — No, because `String` is immutable. Reassigning the local variable in `finally` doesn't affect the already-captured return value.

---

**Q: Your microservice calls three downstream services. How do you handle partial failures?**

```java
public OrderResult processOrder(Order order) {
    List<String> warnings = new ArrayList<>();

    // Critical — must succeed
    PaymentResult payment;
    try {
        payment = paymentService.charge(order);
    } catch (PaymentException e) {
        throw new OrderFailedException("Payment failed", e); // hard fail
    }

    // Important but degradable
    try {
        inventoryService.reserve(order);
    } catch (InventoryException e) {
        log.warn("Inventory reservation failed, queuing for retry", e);
        retryQueue.enqueue(new InventoryReservation(order));
        warnings.add("Inventory reservation pending");
    }

    // Non-critical
    try {
        notificationService.sendConfirmation(order);
    } catch (NotificationException e) {
        log.warn("Notification failed", e);
        warnings.add("Confirmation email not sent");
    }

    return new OrderResult(payment, warnings);
}
```

**Pattern:** Classify each call as critical (fail hard), degradable (retry later), or non-critical (log and continue). Never use a blanket `catch (Exception e)` for all three.

💡 **Real-world Insight:** This is the basis of the **Bulkhead pattern** — isolating failures so one downstream outage doesn't bring down the entire flow.

---

**Q: Can you create an exception without a stack trace for performance?**

Yes. Override `fillInStackTrace()` to skip the expensive stack walk. Useful for control-flow exceptions that are thrown and caught frequently.

```java
public class FlowControlException extends RuntimeException {
    public static final FlowControlException INSTANCE = new FlowControlException();

    private FlowControlException() {
        super("Flow control signal", null, true, false); // last arg: writableStackTrace=false
    }

    @Override
    public synchronized Throwable fillInStackTrace() {
        return this; // no-op
    }
}
```

The constructor `RuntimeException(String, Throwable, boolean, boolean)` has `enableSuppression` and `writableStackTrace` flags.

⚡ **Follow-up Trap:** "When should you use this?" — Almost never in business code. Only in performance-critical library code. In application code, the stack trace is essential for debugging.

---
