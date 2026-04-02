# REST API Design, Validation & Exception Handling

---

## 1. REST Fundamentals

**Q1: What are the core principles of REST?**

**Answer:**
REST (Representational State Transfer) is an architectural style with these constraints:

| Principle | Description |
|---|---|
| Client-Server | Separation of concerns — client handles UI, server handles data |
| Stateless | Each request contains all information needed; server stores no session |
| Cacheable | Responses must define themselves as cacheable or not |
| Uniform Interface | Consistent resource identification via URIs, manipulation through representations |
| Layered System | Client can't tell if connected directly to server or intermediary |
| Code on Demand (optional) | Server can extend client functionality via scripts |

> **Follow-up trap:** "Is REST a protocol?" — No, it's an architectural **style**. HTTP is the protocol most commonly used with REST.

---

**Q2: What are the rules for RESTful resource naming?**

**Answer:**
- Use **nouns**, not verbs: `/users` not `/getUsers`
- Use **plural nouns**: `/orders` not `/order`
- Use **hyphens** for readability: `/user-profiles` not `/userProfiles`
- Use **lowercase**: `/products` not `/Products`
- Nest for relationships: `/users/{id}/orders`
- Never expose implementation: `/api/users` not `/api/jdbc/user-table`
- Use query params for filtering: `/products?category=electronics&sort=price`

```
✅  GET /api/v1/users/{userId}/orders
❌  GET /api/v1/getUserOrders?userId=5
```

---

**Q3: Which HTTP methods map to CRUD operations, and which are idempotent?**

**Answer:**

| Method | CRUD | Idempotent | Safe | Request Body |
|--------|------|------------|------|-------------|
| GET | Read | ✅ Yes | ✅ Yes | No |
| POST | Create | ❌ No | ❌ No | Yes |
| PUT | Replace | ✅ Yes | ❌ No | Yes |
| PATCH | Partial Update | ❌ No* | ❌ No | Yes |
| DELETE | Delete | ✅ Yes | ❌ No | Optional |

> **Follow-up trap:** "Is PATCH idempotent?" — It **can** be but is **not guaranteed** to be. It depends on implementation. `{"op": "increment", "path": "/counter"}` is not idempotent. `{"name": "John"}` as a merge-patch is idempotent.

> **Follow-up trap:** "Why is DELETE idempotent?" — Deleting the same resource twice produces the same server state (resource is gone). The second call may return 404, but the **server state** is the same.

---

**Q4: What is the difference between PUT and PATCH?**

**Answer:**
- **PUT** replaces the **entire** resource. Omitted fields become null/default.
- **PATCH** updates **only the provided fields**. Omitted fields remain unchanged.

```java
// PUT /api/users/1 — replaces entire user
{ "name": "John", "email": "john@example.com", "age": 30 }

// PATCH /api/users/1 — updates only email
{ "email": "newemail@example.com" }
```

> **Trap:** If you use PUT but only send partial data, you risk nullifying fields the client didn't intend to change.

---

## 2. Spring MVC Annotations

**Q5: What is the difference between `@RestController` and `@Controller`?**

**Answer:**

| Feature | `@Controller` | `@RestController` |
|---|---|---|
| Returns | View name (resolved by ViewResolver) | Response body directly |
| Equivalent to | `@Controller` | `@Controller` + `@ResponseBody` |
| Use case | Server-side rendering (Thymeleaf, JSP) | REST APIs (JSON/XML) |

```java
@RestController // Every method returns body, not view
@RequestMapping("/api/users")
public class UserController {

    @GetMapping("/{id}")
    public UserDTO getUser(@PathVariable Long id) {
        return userService.findById(id); // serialized to JSON automatically
    }
}
```

> **Trap:** If you use `@Controller` for a REST endpoint and forget `@ResponseBody`, Spring will try to resolve the return value as a view name and throw a 404 or Thymeleaf error.

---

**Q6: Explain `@RequestMapping` and its shortcut annotations.**

**Answer:**

```java
// General form
@RequestMapping(value = "/users", method = RequestMethod.GET)

// Shortcut annotations (preferred)
@GetMapping("/users")
@PostMapping("/users")
@PutMapping("/users/{id}")
@PatchMapping("/users/{id}")
@DeleteMapping("/users/{id}")
```

`@RequestMapping` at the class level sets a **base path**:

```java
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    @GetMapping            // GET /api/v1/products
    @GetMapping("/{id}")   // GET /api/v1/products/42
    @PostMapping           // POST /api/v1/products
}
```

---

**Q7: What is the difference between `@PathVariable`, `@RequestParam`, and `@RequestBody`?**

**Answer:**

| Annotation | Source | Example URL | Use Case |
|---|---|---|---|
| `@PathVariable` | URI path | `/users/42` | Resource identifier |
| `@RequestParam` | Query string | `/users?page=1&size=10` | Filtering, pagination |
| `@RequestBody` | Request body | POST payload | Creating/updating resources |

```java
@GetMapping("/users/{id}")
public UserDTO getUser(
    @PathVariable Long id,                              // from path
    @RequestParam(defaultValue = "false") boolean verbose // from query
) { ... }

@PostMapping("/users")
public UserDTO createUser(@RequestBody CreateUserRequest request) { ... }
```

> **Trap:** `@RequestParam` parameters are **required by default**. Use `required = false` or `defaultValue` to make them optional. Omitting causes 400 Bad Request.

---

**Q8: Scenario — `@RequestBody` is null even though the client sends JSON. Why?**

**Answer:**
Common causes:

1. **Missing `Content-Type: application/json` header** — Spring won't invoke Jackson deserializer without it
2. **No default constructor** on the DTO — Jackson needs it (or `@JsonCreator`)
3. **Field names don't match** — JSON key `userName` vs Java field `username` (use `@JsonProperty`)
4. **Request body already consumed** — e.g., a filter/interceptor read the `InputStream` before the controller
5. **`@RequestBody` missing entirely** — Spring treats it as a form parameter instead

Quick debug checklist:
```java
@PostMapping("/test")
public String test(@RequestBody(required = false) Map<String, Object> body) {
    System.out.println("Body: " + body); // null check
    return "ok";
}
```

---

## 3. Request Validation

**Q9: How does Bean Validation work with `@Valid` in Spring?**

**Answer:**

```java
// DTO with constraints
public class CreateUserRequest {
    @NotBlank(message = "Name is required")
    private String name;

    @Email(message = "Invalid email format")
    @NotNull
    private String email;

    @Min(value = 18, message = "Must be at least 18")
    @Max(value = 150, message = "Invalid age")
    private int age;

    @Size(min = 8, max = 100, message = "Password must be 8-100 chars")
    private String password;

    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Invalid phone number")
    private String phone;
}

// Controller
@PostMapping("/users")
public ResponseEntity<UserDTO> createUser(@Valid @RequestBody CreateUserRequest request) {
    // If validation fails, MethodArgumentNotValidException is thrown BEFORE this line
    return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
}
```

Dependency required:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

---

**Q10: What is the difference between `@Valid` and `@Validated`?**

**Answer:**

| Feature | `@Valid` (Jakarta) | `@Validated` (Spring) |
|---|---|---|
| Package | `jakarta.validation` | `org.springframework.validation.annotation` |
| Validation groups | ❌ Not supported | ✅ Supported |
| Can be used on | Fields, params, method returns | Classes, params |
| Nested validation | ✅ Triggers nested `@Valid` | ❌ Does not cascade by default |

```java
// Validation groups example
public interface OnCreate {}
public interface OnUpdate {}

public class UserRequest {
    @Null(groups = OnCreate.class)
    @NotNull(groups = OnUpdate.class)
    private Long id;

    @NotBlank(groups = {OnCreate.class, OnUpdate.class})
    private String name;
}

@PostMapping
public ResponseEntity<?> create(@Validated(OnCreate.class) @RequestBody UserRequest req) { ... }

@PutMapping("/{id}")
public ResponseEntity<?> update(@Validated(OnUpdate.class) @RequestBody UserRequest req) { ... }
```

---

**Q11: How do you create a custom validator?**

**Answer:**

Step 1 — Define the annotation:
```java
@Documented
@Constraint(validatedBy = PhoneNumberValidator.class)
@Target({FIELD, PARAMETER})
@Retention(RUNTIME)
public @interface ValidPhoneNumber {
    String message() default "Invalid phone number";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
```

Step 2 — Implement `ConstraintValidator`:
```java
public class PhoneNumberValidator implements ConstraintValidator<ValidPhoneNumber, String> {

    private static final Pattern PHONE_PATTERN =
        Pattern.compile("^\\+?[1-9]\\d{7,14}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) return true; // let @NotNull handle nulls
        return PHONE_PATTERN.matcher(value).matches();
    }
}
```

Step 3 — Use it:
```java
public class ContactDTO {
    @ValidPhoneNumber
    private String phone;
}
```

> **Best practice:** Custom validators should return `true` for null — let `@NotNull` handle null checks separately. This follows the single-responsibility principle.

---

**Q12: Scenario — Validation messages appear in the wrong locale. Why?**

**Answer:**
- Spring resolves messages via `MessageSource`. If no `LocaleResolver` is configured, it defaults to the server's locale.
- The `Accept-Language` header from the client must be used with `AcceptHeaderLocaleResolver`.
- Custom message files must follow naming: `messages_fr.properties`, `messages_de.properties`.

```java
@Bean
public LocaleResolver localeResolver() {
    AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
    resolver.setDefaultLocale(Locale.ENGLISH);
    return resolver;
}
```

```properties
# messages.properties (default)
user.name.required=Name is required

# messages_fr.properties
user.name.required=Le nom est requis
```

```java
@NotBlank(message = "{user.name.required}")
private String name;
```

> **Trap:** Using hardcoded `message = "Name is required"` instead of `message = "{user.name.required}"` bypasses `MessageSource` entirely.

---

## 4. DTO Pattern

**Q13: Why should you not expose JPA entities directly in REST responses?**

**Answer:**

| Problem | Explanation |
|---|---|
| Security | Exposes internal fields (password hash, internal IDs) |
| Coupling | API contract tied to DB schema — any schema change breaks clients |
| Circular references | `@OneToMany` / `@ManyToOne` cause infinite JSON recursion |
| Over-fetching | Lazy-loaded associations trigger N+1 queries during serialization |
| Versioning | Can't have different representations for v1 vs v2 API |

```java
// ❌ Bad — entity directly returned
@GetMapping("/users/{id}")
public User getUser(@PathVariable Long id) {
    return userRepository.findById(id).orElseThrow();
}

// ✅ Good — DTO with explicit fields
@GetMapping("/users/{id}")
public UserResponse getUser(@PathVariable Long id) {
    User user = userService.findById(id);
    return UserResponse.from(user); // or use MapStruct
}

public record UserResponse(Long id, String name, String email) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
```

---

**Q14: How do you map between entities and DTOs efficiently?**

**Answer:**
Options ranked by recommendation:

1. **Java Records / manual mapping** — simple, no dependencies, compile-time safe
2. **MapStruct** — compile-time code generation, fastest at runtime
3. **ModelMapper** — reflection-based, slower, runtime errors

```java
// MapStruct example
@Mapper(componentModel = "spring")
public interface UserMapper {
    UserResponse toResponse(User user);
    User toEntity(CreateUserRequest request);

    @Mapping(target = "fullName", expression = "java(user.getFirstName() + \" \" + user.getLastName())")
    UserResponse toResponseCustom(User user);
}
```

> **Trap:** ModelMapper silently maps wrong fields if names are similar (e.g., `orderId` → `id`). MapStruct gives compile-time errors for unmapped properties.

---

## 5. ResponseEntity

**Q15: How do you use `ResponseEntity` to control HTTP responses?**

**Answer:**

```java
@PostMapping("/users")
public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest req) {
    UserResponse user = userService.create(req);

    URI location = ServletUriComponentsBuilder
        .fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(user.id())
        .toUri();

    return ResponseEntity
        .created(location)                          // 201 Created
        .header("X-Custom-Header", "value")         // custom header
        .body(user);                                // response body
}

@DeleteMapping("/users/{id}")
public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
    userService.delete(id);
    return ResponseEntity.noContent().build();      // 204 No Content
}

@GetMapping("/users/{id}")
public ResponseEntity<UserResponse> getUser(@PathVariable Long id) {
    return userService.findById(id)
        .map(ResponseEntity::ok)                    // 200 OK
        .orElse(ResponseEntity.notFound().build());  // 404 Not Found
}
```

Common status code builders:

| Method | Status Code |
|---|---|
| `ResponseEntity.ok()` | 200 |
| `ResponseEntity.created(uri)` | 201 |
| `ResponseEntity.accepted()` | 202 |
| `ResponseEntity.noContent()` | 204 |
| `ResponseEntity.badRequest()` | 400 |
| `ResponseEntity.notFound()` | 404 |
| `ResponseEntity.status(HttpStatus.CONFLICT)` | 409 |

---

**Q16: Scenario — Your API returns 200 on error. How do you fix this?**

**Answer:**
This happens when exceptions are caught internally and returned as a body with status 200:

```java
// ❌ Bad — always returns 200
@GetMapping("/users/{id}")
public Map<String, Object> getUser(@PathVariable Long id) {
    try {
        return Map.of("data", userService.findById(id));
    } catch (Exception e) {
        return Map.of("error", e.getMessage()); // 200 with error body!
    }
}
```

Fix: Use proper HTTP status codes via `ResponseEntity` or exception handling:

```java
// ✅ Good — proper status codes
@GetMapping("/users/{id}")
public ResponseEntity<UserResponse> getUser(@PathVariable Long id) {
    return ResponseEntity.ok(userService.findById(id));
    // throws ResourceNotFoundException → handled by @ControllerAdvice → 404
}
```

> **Key rule:** HTTP status codes are for **machines**. Error messages are for **humans**. Never return 200 with an error body — it breaks client error handling, monitoring, retry logic, and API gateways.

---

## 6. Global Exception Handling

**Q17: How does `@ControllerAdvice` with `@ExceptionHandler` work?**

**Answer:**

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(ResourceNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND, ex.getMessage()
        );
        problem.setTitle("Resource Not Found");
        problem.setProperty("timestamp", Instant.now());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Validation Failed");

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
            errors.put(error.getField(), error.getDefaultMessage())
        );
        problem.setProperty("fieldErrors", errors);

        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleGeneral(Exception ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred"
        );
        // Never expose internal details to client
        // Log the actual exception server-side
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
    }
}
```

> **Trap:** Don't expose stack traces or internal exceptions to clients. Log them server-side and return a sanitized message.

---

**Q18: What is ProblemDetail (RFC 7807) and why use it?**

**Answer:**
RFC 7807 defines a standard error response format. Spring 6+ has built-in `ProblemDetail`:

```json
{
  "type": "https://api.example.com/errors/not-found",
  "title": "Resource Not Found",
  "status": 404,
  "detail": "User with ID 42 not found",
  "instance": "/api/users/42",
  "timestamp": "2026-04-01T10:30:00Z"
}
```

Benefits:
- **Standardized format** — clients can parse any API's errors the same way
- **Machine-readable `type` URI** — clients can switch on error type
- **Extensible** — add custom fields via `setProperty()`

Enable globally in `application.properties`:
```properties
spring.mvc.problemdetails.enabled=true
```

---

**Q19: How do you design a custom exception hierarchy?**

**Answer:**

```java
// Base exception
public abstract class ApiException extends RuntimeException {
    private final HttpStatus status;

    protected ApiException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}

// Specific exceptions
public class ResourceNotFoundException extends ApiException {
    public ResourceNotFoundException(String resource, Object id) {
        super(String.format("%s with ID %s not found", resource, id), HttpStatus.NOT_FOUND);
    }
}

public class DuplicateResourceException extends ApiException {
    public DuplicateResourceException(String resource, String field, Object value) {
        super(String.format("%s with %s '%s' already exists", resource, field, value),
              HttpStatus.CONFLICT);
    }
}

public class BusinessRuleViolationException extends ApiException {
    public BusinessRuleViolationException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
```

Then in `@ControllerAdvice`:
```java
@ExceptionHandler(ApiException.class)
public ResponseEntity<ProblemDetail> handleApiException(ApiException ex) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
    return ResponseEntity.status(ex.getStatus()).body(problem);
}
```

> **Best practice:** Use unchecked (runtime) exceptions for API errors. Checked exceptions pollute method signatures across layers.

---

## 7. HATEOAS

**Q20: What is HATEOAS and how does Spring HATEOAS support it?**

**Answer:**
HATEOAS (Hypermedia As The Engine Of Application State) — responses include links to related actions so clients can navigate the API dynamically.

```java
@GetMapping("/users/{id}")
public EntityModel<UserResponse> getUser(@PathVariable Long id) {
    UserResponse user = userService.findById(id);

    return EntityModel.of(user,
        linkTo(methodOn(UserController.class).getUser(id)).withSelfRel(),
        linkTo(methodOn(UserController.class).getAllUsers(Pageable.unpaged())).withRel("users"),
        linkTo(methodOn(OrderController.class).getOrdersByUser(id)).withRel("orders")
    );
}
```

Response:
```json
{
  "id": 1,
  "name": "John",
  "email": "john@example.com",
  "_links": {
    "self": { "href": "http://localhost:8080/api/users/1" },
    "users": { "href": "http://localhost:8080/api/users" },
    "orders": { "href": "http://localhost:8080/api/users/1/orders" }
  }
}
```

Dependency:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-hateoas</artifactId>
</dependency>
```

---

## 8. Content Negotiation

**Q21: How does content negotiation work in Spring?**

**Answer:**
Spring selects the response format based on:
1. `Accept` header (preferred)
2. URL suffix (deprecated)
3. Query parameter (`?format=xml`)

```java
@GetMapping(value = "/users/{id}", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
public UserResponse getUser(@PathVariable Long id) {
    return userService.findById(id);
}
```

For XML support:
```xml
<dependency>
    <groupId>com.fasterxml.jackson.dataformat</groupId>
    <artifactId>jackson-dataformat-xml</artifactId>
</dependency>
```

```properties
spring.mvc.contentnegotiation.favor-parameter=true
spring.mvc.contentnegotiation.parameter-name=format
```

---

**Q22: How do you customize Jackson serialization?**

**Answer:**

```java
// Global configuration
@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        return JsonMapper.builder()
            .serializationInclusion(JsonInclude.Include.NON_NULL)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .addModule(new JavaTimeModule())
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();
    }
}

// Per-field customization
public class UserResponse {
    @JsonProperty("user_name")
    private String userName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthDate;

    @JsonIgnore
    private String internalField;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<String> tags;
}
```

> **Trap:** If dates serialize as `[2026, 4, 1]` instead of `"2026-04-01"`, you're missing `JavaTimeModule` or haven't disabled `WRITE_DATES_AS_TIMESTAMPS`.

---

## 9. API Versioning

**Q23: What are the strategies for API versioning?**

**Answer:**

| Strategy | Example | Pros | Cons |
|---|---|---|---|
| **URI path** | `/api/v1/users` | Simple, visible, cacheable | URL pollution |
| **Query param** | `/api/users?version=1` | Optional versioning | Easy to miss |
| **Custom header** | `X-API-Version: 1` | Clean URLs | Hidden, not cacheable |
| **Content-Type** | `Accept: application/vnd.myapi.v1+json` | Semantic | Complex |

```java
// URI versioning (most common)
@RestController
@RequestMapping("/api/v1/users")
public class UserControllerV1 { ... }

@RestController
@RequestMapping("/api/v2/users")
public class UserControllerV2 { ... }

// Header versioning
@GetMapping(value = "/users", headers = "X-API-Version=1")
public List<UserV1Response> getUsersV1() { ... }

@GetMapping(value = "/users", headers = "X-API-Version=2")
public List<UserV2Response> getUsersV2() { ... }
```

> **Best practice:** URI versioning is the most widely adopted. Keep the number of active versions to 2-3 max.

---

## 10. Pagination

**Q24: How does Spring Data pagination work?**

**Answer:**

```java
@GetMapping("/users")
public Page<UserResponse> getAllUsers(
    @RequestParam(defaultValue = "0") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(defaultValue = "id,asc") String[] sort
) {
    Pageable pageable = PageRequest.of(page, size, Sort.by(
        Arrays.stream(sort)
            .map(s -> {
                String[] parts = s.split(",");
                return parts.length > 1 && parts[1].equalsIgnoreCase("desc")
                    ? Sort.Order.desc(parts[0])
                    : Sort.Order.asc(parts[0]);
            })
            .toList()
    ));

    return userRepository.findAll(pageable).map(UserResponse::from);
}
```

Or use `Pageable` directly (Spring auto-resolves from query params):

```java
@GetMapping("/users")
public Page<UserResponse> getAllUsers(Pageable pageable) {
    return userService.findAll(pageable);
}
// GET /api/users?page=0&size=20&sort=name,asc&sort=email,desc
```

`Page<T>` response includes:
```json
{
  "content": [ ... ],
  "totalElements": 150,
  "totalPages": 8,
  "size": 20,
  "number": 0,
  "first": true,
  "last": false
}
```

> **Trap:** Default page size can be huge if not limited. Set max in properties:
> ```properties
> spring.data.web.pageable.max-page-size=100
> spring.data.web.pageable.default-page-size=20
> ```

---

**Q25: When would you use `Slice` instead of `Page`?**

**Answer:**
- `Page` executes a **count query** alongside the data query — expensive on large tables.
- `Slice` only checks if there's a next page (fetches `size + 1` rows). No count query.

```java
// Use Slice for infinite scroll / "Load More" UIs
@GetMapping("/feed")
public Slice<PostResponse> getFeed(Pageable pageable) {
    return postRepository.findByPublishedTrue(pageable).map(PostResponse::from);
}
```

| | `Page` | `Slice` |
|---|---|---|
| Count query | ✅ Yes | ❌ No |
| `getTotalElements()` | ✅ | ❌ |
| `getTotalPages()` | ✅ | ❌ |
| `hasNext()` | ✅ | ✅ |
| Performance | Slower on large datasets | Faster |

---

## 11. File Upload and Download

**Q26: How do you handle file upload with `MultipartFile`?**

**Answer:**

```java
@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ResponseEntity<FileResponse> uploadFile(
    @RequestParam("file") MultipartFile file,
    @RequestParam(value = "description", required = false) String description
) {
    if (file.isEmpty()) {
        throw new BadRequestException("File is empty");
    }

    // Validate file type
    String contentType = file.getContentType();
    if (!List.of("image/png", "image/jpeg", "application/pdf").contains(contentType)) {
        throw new BadRequestException("Unsupported file type: " + contentType);
    }

    // Validate file size (also set in properties)
    if (file.getSize() > 10 * 1024 * 1024) { // 10MB
        throw new BadRequestException("File too large");
    }

    String savedPath = fileService.store(file);
    return ResponseEntity.ok(new FileResponse(savedPath, file.getOriginalFilename()));
}
```

```properties
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

---

**Q27: How do you stream large file downloads without loading them entirely in memory?**

**Answer:**

```java
@GetMapping("/download/{fileId}")
public ResponseEntity<StreamingResponseBody> downloadFile(@PathVariable String fileId) {
    FileMetadata meta = fileService.getMetadata(fileId);
    Path filePath = fileService.getFilePath(fileId);

    StreamingResponseBody stream = outputStream -> {
        try (InputStream inputStream = Files.newInputStream(filePath)) {
            inputStream.transferTo(outputStream);
        }
    };

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + meta.getName() + "\"")
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .contentLength(meta.getSize())
        .body(stream);
}
```

> **Key:** `StreamingResponseBody` writes directly to the `OutputStream` without buffering the full file in memory. Critical for large files.

---

**Q28: Scenario — Large JSON payload causes `OutOfMemoryError`. How do you handle it?**

**Answer:**

1. **Limit request size** in properties:
```properties
server.tomcat.max-http-form-post-size=2MB
server.tomcat.max-swallow-size=2MB
spring.codec.max-in-memory-size=2MB    # for WebFlux
```

2. **Use streaming JSON parsing** for large payloads:
```java
@PostMapping("/bulk-import")
public ResponseEntity<Void> bulkImport(InputStream requestBody) throws IOException {
    try (JsonParser parser = new JsonFactory().createParser(requestBody)) {
        while (parser.nextToken() != null) {
            if (parser.currentToken() == JsonToken.START_OBJECT) {
                JsonNode node = parser.readValueAsTree();
                processRecord(node); // process one record at a time
            }
        }
    }
    return ResponseEntity.accepted().build();
}
```

3. **Pagination on the client side** — instead of accepting 1M records, require paginated inserts.

> **Root cause:** Jackson's default `ObjectMapper.readValue()` loads the entire JSON tree into memory. For 500MB payloads, this means 500MB+ heap usage.

---

## 12. CORS Configuration

**Q29: How do you configure CORS in Spring?**

**Answer:**

Per-controller:
```java
@CrossOrigin(origins = "https://frontend.example.com", maxAge = 3600)
@RestController
@RequestMapping("/api/users")
public class UserController { ... }
```

Global configuration (preferred):
```java
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("https://frontend.example.com")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
    }
}
```

With Spring Security:
```java
@Bean
public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http.cors(cors -> cors.configurationSource(corsConfigurationSource()));
    return http.build();
}

@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of("https://frontend.example.com"));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
    config.setAllowCredentials(true);
    config.setAllowedHeaders(List.of("*"));

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", config);
    return source;
}
```

---

**Q30: Scenario — CORS preflight fails. What are the common causes?**

**Answer:**

Preflight = browser sends `OPTIONS` request before actual request when:
- Method is not GET/POST/HEAD
- Custom headers are present (e.g., `Authorization`, `X-Custom`)
- Content-Type is not `application/x-www-form-urlencoded`, `multipart/form-data`, or `text/plain`

Common causes of preflight failure:

| Cause | Fix |
|---|---|
| Spring Security blocks OPTIONS | Add `.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()` |
| `allowedOrigins("*")` + `allowCredentials(true)` | Can't combine — use `allowedOriginPatterns("*")` instead |
| Missing `allowedHeaders` | Add `allowedHeaders("Authorization", "Content-Type")` |
| Reverse proxy strips CORS headers | Configure proxy to pass headers through |
| CORS configured in MVC but Security filter runs first | Configure CORS in `SecurityFilterChain` |

> **Trap:** `allowedOrigins("*")` and `allowCredentials(true)` are **mutually exclusive** per spec. Use `allowedOriginPatterns("*")` as workaround.

---

## 13. API Documentation

**Q31: How do you integrate SpringDoc/OpenAPI with Spring Boot?**

**Answer:**

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.5.0</version>
</dependency>
```

```properties
springdoc.api-docs.path=/api-docs
springdoc.swagger-ui.path=/swagger-ui.html
springdoc.swagger-ui.operationsSorter=method
```

Customizing with annotations:
```java
@Operation(
    summary = "Get user by ID",
    description = "Returns a single user",
    responses = {
        @ApiResponse(responseCode = "200", description = "User found"),
        @ApiResponse(responseCode = "404", description = "User not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    }
)
@GetMapping("/{id}")
public UserResponse getUser(
    @Parameter(description = "User ID", required = true, example = "42")
    @PathVariable Long id
) {
    return userService.findById(id);
}
```

Global API info:
```java
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("User Service API")
                .version("1.0")
                .description("API for user management")
                .contact(new Contact().name("Team").email("team@example.com")))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
            .components(new Components()
                .addSecuritySchemes("bearerAuth",
                    new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")));
    }
}
```

---

## 14. Rate Limiting

**Q32: How do you implement rate limiting at the controller level?**

**Answer:**

Using Bucket4j with Spring:

```xml
<dependency>
    <groupId>com.bucket4j</groupId>
    <artifactId>bucket4j-core</artifactId>
    <version>8.10.1</version>
</dependency>
```

```java
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    private Bucket createBucket() {
        return Bucket.builder()
            .addLimit(BandwidthBuilder.builder()
                .capacity(100)
                .refillGreedy(100, Duration.ofMinutes(1))
                .build())
            .build();
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        String clientIp = request.getRemoteAddr();
        Bucket bucket = buckets.computeIfAbsent(clientIp, k -> createBucket());

        if (bucket.tryConsume(1)) {
            return true;
        }

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\": \"Rate limit exceeded. Try again later.\"}");
        return false;
    }
}
```

Register the interceptor:
```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(rateLimitInterceptor).addPathPatterns("/api/**");
    }
}
```

> **Production note:** For distributed systems, use Redis-backed rate limiting (e.g., Spring Cloud Gateway's `RequestRateLimiter` filter with Redis).

---

## 15. Async Controllers

**Q33: How do async controllers work in Spring?**

**Answer:**

```java
// Option 1: DeferredResult — manual completion
@GetMapping("/async/deferred")
public DeferredResult<ResponseEntity<String>> deferredResult() {
    DeferredResult<ResponseEntity<String>> result = new DeferredResult<>(5000L);
    result.onTimeout(() -> result.setResult(ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT).body("Timeout")));

    someAsyncService.process(data -> {
        result.setResult(ResponseEntity.ok(data));
    });

    return result; // Servlet thread released immediately
}

// Option 2: CompletableFuture — simpler
@GetMapping("/async/future")
public CompletableFuture<ResponseEntity<UserResponse>> asyncUser(@PathVariable Long id) {
    return CompletableFuture.supplyAsync(() -> {
        UserResponse user = userService.findById(id); // long operation
        return ResponseEntity.ok(user);
    });
}

// Option 3: Callable — Spring manages the thread
@GetMapping("/async/callable")
public Callable<ResponseEntity<String>> callableEndpoint() {
    return () -> {
        Thread.sleep(2000); // simulate work
        return ResponseEntity.ok("Done");
    };
}
```

Configure async thread pool:
```java
@Configuration
@EnableAsync
public class AsyncConfig {
    @Bean
    public TaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(50);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("async-");
        return executor;
    }
}
```

> **Key insight:** Async controllers release the **servlet thread** but still use a worker thread. The benefit is preventing servlet thread pool exhaustion during slow I/O operations.

---

**Q34: What is the difference between `@Async` on a service method vs returning `CompletableFuture` from a controller?**

**Answer:**

| Aspect | `@Async` on service | `CompletableFuture` from controller |
|---|---|---|
| Thread management | Spring-managed, method executes in separate thread | Manual or Spring-managed |
| Servlet thread | Released when controller returns | Released immediately |
| Error handling | Harder — exception lost unless `Future` is checked | Standard exception handling via `.exceptionally()` |
| Self-invocation | ❌ Doesn't work (proxy not used) | N/A |

```java
// @Async trap: calling from same class doesn't work
@Service
public class EmailService {
    @Async
    public void sendEmail(String to) { ... } // Works when called from another bean

    public void process() {
        sendEmail("test@test.com"); // ❌ NOT async — direct call bypasses proxy
    }
}
```

> **Trap:** `@Async` relies on Spring AOP proxy. Self-invocation bypasses the proxy, so the method runs synchronously.

---

## 16. WebSocket Basics

**Q35: How do you set up WebSocket endpoints in Spring?**

**Answer:**

```java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue"); // server → client
        registry.setApplicationDestinationPrefixes("/app"); // client → server
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOrigins("*").withSockJS();
    }
}

@Controller
public class ChatController {

    @MessageMapping("/chat.send")    // client sends to /app/chat.send
    @SendTo("/topic/messages")       // broadcast to subscribers
    public ChatMessage sendMessage(ChatMessage message) {
        return message;
    }

    @MessageMapping("/chat.private")
    public void privateMessage(ChatMessage message, SimpMessageHeaderAccessor headerAccessor) {
        messagingTemplate.convertAndSendToUser(
            message.getRecipient(), "/queue/private", message
        );
    }
}
```

Client (JavaScript):
```javascript
const socket = new SockJS('/ws');
const stompClient = Stomp.over(socket);
stompClient.connect({}, () => {
    stompClient.subscribe('/topic/messages', (msg) => {
        console.log(JSON.parse(msg.body));
    });
    stompClient.send('/app/chat.send', {}, JSON.stringify({ content: 'Hello' }));
});
```

---

## 17. Advanced Scenarios and Traps

**Q36: How do you handle `HttpMediaTypeNotAcceptableException`?**

**Answer:**
This occurs when the client's `Accept` header doesn't match any `produces` on the endpoint.

```
Accept: application/xml
// but endpoint only produces JSON
```

Handle it in `@ControllerAdvice`:
```java
@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
public ResponseEntity<String> handleMediaType(HttpMediaTypeNotAcceptableException ex) {
    return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE)
        .contentType(MediaType.TEXT_PLAIN) // can't use JSON if client doesn't accept it
        .body("Supported media types: " + ex.getSupportedMediaTypes());
}
```

---

**Q37: How do you validate `@PathVariable` and `@RequestParam`?**

**Answer:**
Bean Validation on method parameters requires `@Validated` on the **class**:

```java
@Validated // Required at class level!
@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable @Min(1) Long id) { ... }

    @GetMapping
    public Page<UserResponse> search(
        @RequestParam @Size(min = 2, max = 50) String query,
        @RequestParam @Min(0) int page
    ) { ... }
}
```

This throws `ConstraintViolationException` (not `MethodArgumentNotValidException`), so handle it separately:

```java
@ExceptionHandler(ConstraintViolationException.class)
public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex) {
    ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
    problem.setTitle("Constraint Violation");

    Map<String, String> errors = new HashMap<>();
    ex.getConstraintViolations().forEach(v ->
        errors.put(v.getPropertyPath().toString(), v.getMessage())
    );
    problem.setProperty("violations", errors);

    return ResponseEntity.badRequest().body(problem);
}
```

> **Trap:** Forgetting `@Validated` on the controller class means parameter validation annotations are **silently ignored**.

---

**Q38: How do you implement conditional request handling with ETags?**

**Answer:**

```java
@GetMapping("/users/{id}")
public ResponseEntity<UserResponse> getUser(@PathVariable Long id) {
    UserResponse user = userService.findById(id);
    String etag = "\"" + Integer.toHexString(user.hashCode()) + "\"";

    return ResponseEntity.ok()
        .eTag(etag)
        .cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS))
        .body(user);
}
```

Spring's `ShallowEtagHeaderFilter` automates this:
```java
@Bean
public FilterRegistrationBean<ShallowEtagHeaderFilter> shallowEtagFilter() {
    FilterRegistrationBean<ShallowEtagHeaderFilter> filter = new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
    filter.addUrlPatterns("/api/*");
    return filter;
}
```

> This filter computes MD5 of the response body and sets the `ETag` header. On subsequent requests with `If-None-Match`, it returns **304 Not Modified** if unchanged — saving bandwidth.

---

**Q39: How do you handle API versioning with content negotiation (media type versioning)?**

**Answer:**

```java
@GetMapping(value = "/users/{id}", produces = "application/vnd.myapi.v1+json")
public UserV1Response getUserV1(@PathVariable Long id) {
    return userService.findByIdV1(id);
}

@GetMapping(value = "/users/{id}", produces = "application/vnd.myapi.v2+json")
public UserV2Response getUserV2(@PathVariable Long id) {
    return userService.findByIdV2(id);
}
```

Register custom media types:
```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer
            .defaultContentType(MediaType.APPLICATION_JSON)
            .mediaType("v1", MediaType.valueOf("application/vnd.myapi.v1+json"))
            .mediaType("v2", MediaType.valueOf("application/vnd.myapi.v2+json"));
    }
}
```

---

**Q40: What are the best practices for designing error responses across a large API?**

**Answer:**

1. **Use a consistent error envelope** (RFC 7807 `ProblemDetail`):
```json
{
  "type": "/errors/validation-failed",
  "title": "Validation Failed",
  "status": 400,
  "detail": "Request body has 3 validation errors",
  "instance": "/api/users",
  "fieldErrors": {
    "email": "must be a valid email",
    "name": "must not be blank",
    "age": "must be at least 18"
  },
  "traceId": "abc123"
}
```

2. **Map exceptions to proper HTTP codes**:

| Exception Type | HTTP Status |
|---|---|
| Validation error | 400 Bad Request |
| Authentication failure | 401 Unauthorized |
| Authorization failure | 403 Forbidden |
| Resource not found | 404 Not Found |
| Duplicate/conflict | 409 Conflict |
| Business rule violation | 422 Unprocessable Entity |
| Rate limit | 429 Too Many Requests |
| Server error | 500 Internal Server Error |

3. **Include correlation/trace IDs** for debugging
4. **Never expose stack traces** in production
5. **Log all 5xx errors** with full stack traces server-side
6. **Document error codes** in API docs (Swagger/OpenAPI)

---

**Q41: How do you handle multipart file upload with DTO fields together?**

**Answer:**

```java
@PostMapping(value = "/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ResponseEntity<ProductResponse> createProduct(
    @RequestPart("product") @Valid CreateProductRequest product,
    @RequestPart("image") MultipartFile image
) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(productService.create(product, image));
}
```

Client sends:
```
POST /api/products
Content-Type: multipart/form-data; boundary=----Boundary

------Boundary
Content-Disposition: form-data; name="product"
Content-Type: application/json

{"name": "Widget", "price": 29.99}
------Boundary
Content-Disposition: form-data; name="image"; filename="widget.jpg"
Content-Type: image/jpeg

<binary data>
------Boundary--
```

> **Trap:** Use `@RequestPart` (not `@RequestParam`) for the JSON part — it triggers Jackson deserialization. `@RequestParam` treats it as a plain string.

---

**Q42: How do you implement request/response logging without impacting performance?**

**Answer:**

```java
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain chain) throws ServletException, IOException {
        ContentCachingRequestWrapper reqWrapper = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper resWrapper = new ContentCachingResponseWrapper(response);

        long start = System.currentTimeMillis();
        chain.doFilter(reqWrapper, resWrapper);
        long duration = System.currentTimeMillis() - start;

        log.info("{} {} → {} ({}ms)", request.getMethod(), request.getRequestURI(),
                 response.getStatus(), duration);

        resWrapper.copyBodyToResponse(); // MUST call this to write body to client
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator"); // skip health checks
    }
}
```

> **Trap:** Forgetting `resWrapper.copyBodyToResponse()` results in empty response bodies to the client.

---

**Q43: How do you implement a global request timeout for all controllers?**

**Answer:**

```properties
# Tomcat connection timeout
server.tomcat.connection-timeout=5s

# Async request timeout
spring.mvc.async.request-timeout=30000
```

Programmatic timeout with `DeferredResult`:
```java
@GetMapping("/slow-operation")
public DeferredResult<ResponseEntity<String>> slowOp() {
    DeferredResult<ResponseEntity<String>> result = new DeferredResult<>(5000L); // 5 second timeout

    result.onTimeout(() ->
        result.setResult(ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
            .body("Request timed out"))
    );

    asyncService.longRunningTask(data -> result.setResult(ResponseEntity.ok(data)));
    return result;
}
```

---

**Q44: How do you implement field-level response filtering (different fields for different API consumers)?**

**Answer:**

Using `@JsonView`:

```java
public class Views {
    public interface Summary {}
    public interface Detailed extends Summary {}
}

public class UserResponse {
    @JsonView(Views.Summary.class)
    private Long id;

    @JsonView(Views.Summary.class)
    private String name;

    @JsonView(Views.Detailed.class)
    private String email;

    @JsonView(Views.Detailed.class)
    private LocalDate birthDate;
}

@RestController
public class UserController {

    @JsonView(Views.Summary.class)
    @GetMapping("/users")
    public List<UserResponse> listUsers() { ... } // returns id + name only

    @JsonView(Views.Detailed.class)
    @GetMapping("/users/{id}")
    public UserResponse getUser(@PathVariable Long id) { ... } // returns all fields
}
```

---

**Q45: How do you handle optimistic concurrency in REST APIs?**

**Answer:**

Use `@Version` in JPA + ETags in the API:

```java
@Entity
public class Product {
    @Id private Long id;
    private String name;
    private BigDecimal price;

    @Version
    private Long version; // auto-incremented by JPA on update
}

@PutMapping("/products/{id}")
public ResponseEntity<ProductResponse> updateProduct(
    @PathVariable Long id,
    @RequestBody UpdateProductRequest request,
    @RequestHeader(value = "If-Match", required = true) String ifMatch
) {
    Product product = productService.findById(id);
    String currentEtag = "\"" + product.getVersion() + "\"";

    if (!currentEtag.equals(ifMatch)) {
        throw new OptimisticLockException("Resource has been modified by another request");
    }

    Product updated = productService.update(id, request);
    return ResponseEntity.ok()
        .eTag("\"" + updated.getVersion() + "\"")
        .body(ProductResponse.from(updated));
}
```

Client flow:
1. `GET /products/1` → Response includes `ETag: "5"`
2. `PUT /products/1` with `If-Match: "5"` → Success if version still 5
3. If version changed → `409 Conflict` or `412 Precondition Failed`

---

**Q46: Scenario — GET endpoint works with Postman but fails from browser. What's happening?**

**Answer:**
Almost always **CORS**. Browsers enforce Same-Origin Policy; Postman does not.

Debugging checklist:
1. Check browser DevTools → Network tab → look for blocked `OPTIONS` preflight
2. Verify `Access-Control-Allow-Origin` header in response
3. If using Spring Security, ensure CORS is configured **in the security filter chain**, not just `WebMvcConfigurer`
4. Check if `Authorization` header triggers preflight (it does)
5. Verify `allowCredentials` vs `allowedOrigins("*")` conflict

```java
// Quick fix for development only — never in production
@CrossOrigin(origins = "*")
@GetMapping("/test")
public String test() { return "hello"; }
```

---

**Q47: How do you implement request body size limits per endpoint?**

**Answer:**

Global limit:
```properties
server.tomcat.max-http-form-post-size=2MB
server.tomcat.max-swallow-size=2MB
spring.servlet.multipart.max-request-size=10MB
```

Per-endpoint enforcement:
```java
@PostMapping("/small-payload")
public ResponseEntity<?> limitedEndpoint(HttpServletRequest request, @RequestBody String body) {
    if (request.getContentLengthLong() > 1024) { // 1KB limit
        throw new PayloadTooLargeException("Payload exceeds 1KB limit");
    }
    return ResponseEntity.ok().build();
}
```

Custom exception:
```java
public class PayloadTooLargeException extends ApiException {
    public PayloadTooLargeException(String message) {
        super(message, HttpStatus.PAYLOAD_TOO_LARGE); // 413
    }
}
```

---

**Q48: How do you test REST controllers in Spring Boot?**

**Answer:**

```java
@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void getUser_returnsUser() throws Exception {
        when(userService.findById(1L)).thenReturn(new UserResponse(1L, "John", "john@test.com"));

        mockMvc.perform(get("/api/users/1")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("John"))
            .andExpect(jsonPath("$.email").value("john@test.com"));
    }

    @Test
    void createUser_withInvalidData_returns400() throws Exception {
        String invalidJson = """
            { "name": "", "email": "not-an-email", "age": 10 }
            """;

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.name").exists())
            .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void getUser_notFound_returns404() throws Exception {
        when(userService.findById(999L)).thenThrow(new ResourceNotFoundException("User", 999L));

        mockMvc.perform(get("/api/users/999"))
            .andExpect(status().isNotFound());
    }
}
```

> Use `@WebMvcTest` for controller-layer tests (fast, no full context). Use `@SpringBootTest` + `TestRestTemplate` for integration tests.

---

**Q49: How do you document pagination parameters in OpenAPI/Swagger?**

**Answer:**

```java
@Operation(summary = "List all users with pagination")
@Parameters({
    @Parameter(name = "page", description = "Page number (0-indexed)", example = "0"),
    @Parameter(name = "size", description = "Page size", example = "20"),
    @Parameter(name = "sort", description = "Sort field,direction", example = "name,asc")
})
@GetMapping("/users")
public Page<UserResponse> listUsers(Pageable pageable) {
    return userService.findAll(pageable);
}
```

Or globally hide Spring's `Pageable` and document manually:
```java
@Configuration
public class SpringDocConfig {
    @Bean
    public OperationCustomizer pageableCustomizer() {
        return (operation, handlerMethod) -> {
            // customize Pageable documentation globally
            return operation;
        };
    }
}
```

---

**Q50: What happens if you use `@Transactional` on a controller method? Is it a good idea?**

**Answer:**
It **works** — Spring creates a transaction around the controller method. But it's a **bad practice**:

| Issue | Explanation |
|---|---|
| Long transaction | Transaction stays open during JSON serialization, response writing |
| Connection pool exhaustion | DB connection held longer than needed |
| Layer violation | Transaction management belongs in the service layer |
| Lazy loading trap | Keeps session open, masking N+1 query issues |

```java
// ❌ Bad
@Transactional
@GetMapping("/users/{id}")
public UserResponse getUser(@PathVariable Long id) { ... }

// ✅ Good — transaction in service
@Service
public class UserService {
    @Transactional(readOnly = true)
    public UserResponse findById(Long id) { ... }
}
```

> **Rule of thumb:** Controllers handle HTTP concerns. Services handle business logic and transactions. Repositories handle data access.

---

**Q51: How do you handle `@RequestBody` with polymorphic types (deserializing different subtypes)?**

**Answer:**

```java
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = EmailNotification.class, name = "email"),
    @JsonSubTypes.Type(value = SmsNotification.class, name = "sms"),
    @JsonSubTypes.Type(value = PushNotification.class, name = "push")
})
public abstract class NotificationRequest {
    private String type;
    private String message;
}

public class EmailNotification extends NotificationRequest {
    private String to;
    private String subject;
}

public class SmsNotification extends NotificationRequest {
    private String phoneNumber;
}
```

```json
// Client sends:
{ "type": "email", "message": "Hello", "to": "john@test.com", "subject": "Greetings" }
// Jackson deserializes to EmailNotification

{ "type": "sms", "message": "Hello", "phoneNumber": "+1234567890" }
// Jackson deserializes to SmsNotification
```

```java
@PostMapping("/notifications")
public ResponseEntity<Void> send(@RequestBody NotificationRequest request) {
    notificationService.send(request); // polymorphic dispatch
    return ResponseEntity.accepted().build();
}
```

---

**Q52: What is the difference between `@RequestParam` and `@ModelAttribute`?**

**Answer:**

| Feature | `@RequestParam` | `@ModelAttribute` |
|---|---|---|
| Binds | Single query parameter | Multiple params to an object |
| Source | Query string or form data | Query string or form data |
| Use case | Simple filters | Complex filter objects |

```java
// @RequestParam — multiple individual params
@GetMapping("/search")
public List<Product> search(
    @RequestParam String category,
    @RequestParam(required = false) BigDecimal minPrice,
    @RequestParam(required = false) BigDecimal maxPrice
) { ... }

// @ModelAttribute — cleaner with many params
@GetMapping("/search")
public List<Product> search(@ModelAttribute ProductSearchCriteria criteria) { ... }

public class ProductSearchCriteria {
    private String category;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private String sortBy;
    private String sortDir;
    // getters/setters
}
// GET /search?category=electronics&minPrice=10&maxPrice=500&sortBy=price
```

---

**Q53: How do you return different HTTP status codes from the same endpoint conditionally?**

**Answer:**

```java
@PostMapping("/users")
public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
    Optional<User> existing = userService.findByEmail(request.getEmail());

    if (existing.isPresent()) {
        return ResponseEntity.status(HttpStatus.CONFLICT).build(); // 409
    }

    UserResponse created = userService.create(request);

    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
        .path("/{id}").buildAndExpand(created.id()).toUri();

    return ResponseEntity.created(location).body(created); // 201
}
```

Or throw specific exceptions and let `@ControllerAdvice` handle mapping:
```java
@PostMapping("/users")
public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
    UserResponse created = userService.create(request); // throws DuplicateResourceException → 409
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
}
```

> **Preferred:** Let exceptions flow to `@ControllerAdvice` for consistent error handling across all endpoints.

---
