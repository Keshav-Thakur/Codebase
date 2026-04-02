# Chapter 10: Annotations & Reflection

---

## Part A: Theory Questions (20)

---

**Q1: What are annotations in Java, and why were they introduced?**

Annotations are a form of metadata that provide data about a program but are not part of the program logic itself. Introduced in Java 5 (JSR 175), they replaced XML-heavy configuration patterns (e.g., EJB 2.x deployment descriptors). Annotations can be read at compile time by annotation processors or at runtime via reflection, enabling frameworks to wire behavior declaratively.

Key benefits:
- Compile-time checking (`@Override` catches signature mismatches)
- Code generation (Lombok, MapStruct)
- Runtime configuration (Spring `@Autowired`, JPA `@Entity`)

⚡ **Follow-up Trap:** "Can annotations change program behavior?" — Not directly. Annotations are inert metadata. It's the *tooling* (compiler plugins, annotation processors, reflection-based frameworks) that reads them and acts.

---

**Q2: Explain the built-in annotations: `@Override`, `@Deprecated`, `@SuppressWarnings`, `@FunctionalInterface`.**

| Annotation | Purpose | Retention |
|---|---|---|
| `@Override` | Signals the method overrides a superclass/interface method. Compiler error if no match. | `SOURCE` |
| `@Deprecated` | Marks an element as obsolete. Compiler warning on usage. Since Java 9, supports `since` and `forRemoval`. | `RUNTIME` |
| `@SuppressWarnings` | Suppresses specific compiler warnings (e.g., `"unchecked"`, `"deprecation"`). | `SOURCE` |
| `@FunctionalInterface` | Enforces exactly one abstract method (SAM). Compiler error otherwise. | `RUNTIME` |

```java
@Deprecated(since = "11", forRemoval = true)
public void oldMethod() { }

@FunctionalInterface
interface Transformer<T, R> {
    R transform(T input);
    // Adding a second abstract method → compile error
}
```

💡 **Real-world Insight:** `@FunctionalInterface` is optional for lambda compatibility — any interface with one abstract method works as a lambda target. The annotation is purely a compile-time guard.

---

**Q3: What are meta-annotations? List and explain each.**

Meta-annotations are annotations that annotate other annotations. Java defines five:

1. **`@Target(ElementType[])`** — Where the annotation can be applied: `TYPE`, `METHOD`, `FIELD`, `PARAMETER`, `CONSTRUCTOR`, `LOCAL_VARIABLE`, `ANNOTATION_TYPE`, `PACKAGE`, `TYPE_PARAMETER` (Java 8), `TYPE_USE` (Java 8), `MODULE` (Java 9), `RECORD_COMPONENT` (Java 16).

2. **`@Retention(RetentionPolicy)`** — How long the annotation is kept:
   - `SOURCE` — Discarded by compiler. Used by linters, IDE hints.
   - `CLASS` — Written to `.class` file but not available at runtime. Default if omitted.
   - `RUNTIME` — Available via reflection at runtime. Required for frameworks like Spring/JPA.

3. **`@Documented`** — Includes the annotation in Javadoc output.

4. **`@Inherited`** — If a class is annotated, subclasses inherit the annotation. Only works on class-level annotations, not methods.

5. **`@Repeatable(ContainerAnnotation.class)`** (Java 8) — Allows applying the same annotation multiple times on a single element.

⚡ **Follow-up Trap:** "What's the default retention?" — `CLASS`, not `RUNTIME`. A common mistake — if you forget `@Retention(RUNTIME)`, your custom annotation won't be visible via reflection.

---

**Q4: How do you create a custom annotation?**

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Cacheable {
    String key() default "";
    int ttlSeconds() default 300;
    Class<? extends CacheSerializer> serializer() default DefaultSerializer.class;
}
```

Rules for annotation elements:
- Return types must be: primitives, `String`, `Class<?>`, enums, annotations, or arrays of these
- No `null` defaults allowed
- No generics on elements
- No `throws` clause
- Elements with `default` are optional at usage site

```java
@Cacheable(key = "user_#{id}", ttlSeconds = 600)
public User findById(long id) { ... }
```

---

**Q5: Explain `@Repeatable` with an example.**

```java
// Container annotation
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Schedules {
    Schedule[] value();
}

// Repeatable annotation
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(Schedules.class)
public @interface Schedule {
    String cron();
}

// Usage — same annotation applied twice
@Schedule(cron = "0 0 * * *")
@Schedule(cron = "0 12 * * *")
public void generateReport() { ... }
```

At runtime, calling `method.getAnnotationsByType(Schedule.class)` returns both. The compiler wraps them into a `@Schedules` container automatically.

---

**Q6: What is the Reflection API? What are its core classes?**

Reflection allows inspecting and manipulating classes, methods, fields, and constructors at runtime. Core classes live in `java.lang.reflect`:

| Class | Purpose |
|---|---|
| `java.lang.Class<T>` | Entry point. Represents a loaded class/interface. |
| `Method` | Represents a method. Invoke via `method.invoke(obj, args)`. |
| `Field` | Represents a field. Read/write via `field.get(obj)` / `field.set(obj, value)`. |
| `Constructor<T>` | Represents a constructor. Instantiate via `constructor.newInstance(args)`. |
| `Modifier` | Utility to decode modifiers (`public`, `static`, `final`, etc.). |
| `Parameter` | Represents a method parameter (names available if compiled with `-parameters`). |

Three ways to obtain a `Class` object:
```java
Class<?> c1 = String.class;                    // Class literal
Class<?> c2 = "hello".getClass();              // From instance
Class<?> c3 = Class.forName("java.lang.String"); // Dynamic lookup
```

💡 **Real-world Insight:** `Class.forName()` also triggers static initializers. JDBC drivers historically relied on this: `Class.forName("com.mysql.cj.jdbc.Driver")` registered the driver via a static block.

---

**Q7: What is the difference between `getMethod()` / `getField()` and `getDeclaredMethod()` / `getDeclaredField()`?**

| Method | Scope | Includes Private? | Includes Inherited? |
|---|---|---|---|
| `getMethod()` | Public methods | No | Yes (including from superclasses/interfaces) |
| `getDeclaredMethod()` | All methods declared in *this* class | Yes | No |
| `getField()` | Public fields | No | Yes |
| `getDeclaredField()` | All fields declared in *this* class | Yes | No |

To access a private member from a superclass, you must walk the hierarchy:

```java
Class<?> clazz = obj.getClass();
while (clazz != null) {
    try {
        Field f = clazz.getDeclaredField("secretField");
        f.setAccessible(true);
        return f.get(obj);
    } catch (NoSuchFieldException e) {
        clazz = clazz.getSuperclass();
    }
}
```

---

**Q8: What does `setAccessible(true)` do, and what are its implications in Java 9+?**

`setAccessible(true)` bypasses Java access control checks (private, protected). Pre-Java 9, this worked universally. Post-Java 9: the **Java Platform Module System (JPMS)** introduced strong encapsulation.

Rules in Java 9+:
- **Open modules / open packages:** Reflection works as before
- **Non-open modules:** `setAccessible(true)` on a member from another module throws `InaccessibleObjectException`
- **Unnamed module** (classpath code): Can reflect on each other freely, but not into `java.base` internals

```
// JVM flag to open specific packages for reflection
--add-opens java.base/java.lang=ALL-UNNAMED
```

⚡ **Follow-up Trap:** "Can you still access `String.value` via reflection in Java 17?" — Not by default. `java.base` is a strongly encapsulated module. You need `--add-opens java.base/java.lang=ALL-UNNAMED`, and even then it's a warning/error depending on flags.

---

**Q9: What is the performance cost of reflection?**

Reflection is 5–50x slower than direct calls due to:

1. **No JIT optimization** — Reflective calls are opaque to the JIT compiler; it can't inline them
2. **Security checks** — Each call checks access permissions (mitigated partially by `setAccessible(true)`)
3. **Boxing/unboxing** — `Method.invoke(Object, Object...)` requires boxing primitives
4. **No compile-time verification** — Method signatures resolved at runtime
5. **Array creation** — Varargs `Object[]` allocated per call

Mitigations:
- Cache `Method`/`Field` objects — don't look them up repeatedly
- Use `setAccessible(true)` to skip access checks
- Use `MethodHandle` (Java 7+) — JIT-friendly, near-direct-call speed after warmup
- Use code generation (CGLIB, ByteBuddy) instead of repeated reflection

💡 **Real-world Insight:** Spring caches reflected metadata in `BeanDefinition` objects. Hibernate caches `Field` accessors per entity class. Neither performs reflection lookups on every request.

---

**Q10: What are `MethodHandle` and `VarHandle`? How do they compare to reflection?**

`java.lang.invoke.MethodHandle` (Java 7) is a typed, directly executable reference to a method, constructor, or field. It's designed to be JIT-optimizable, unlike `Method.invoke()`.

```java
MethodHandles.Lookup lookup = MethodHandles.lookup();
MethodType type = MethodType.methodType(String.class, int.class);
MethodHandle mh = lookup.findVirtual(String.class, "substring", type);
String result = (String) mh.invoke("Hello World", 6); // "World"
```

| Feature | Reflection | MethodHandle |
|---|---|---|
| Type safety | None (`Object[]` args) | Strongly typed via `MethodType` |
| JIT optimization | Cannot inline | Can be inlined when `static final` |
| Access checks | Every call (or `setAccessible`) | Once at lookup time |
| Performance | 5–50x slower | Near direct-call after warmup |
| Use case | Framework introspection | High-performance invocation |

`VarHandle` (Java 9) is the field equivalent — provides atomic and volatile access semantics, replacing `sun.misc.Unsafe` for many use cases.

---

**Q11: What are dynamic proxies in Java?**

`java.lang.reflect.Proxy` creates a runtime implementation of one or more interfaces. All method calls are routed to an `InvocationHandler`.

```java
public interface UserService {
    User findById(long id);
}

InvocationHandler handler = (proxy, method, args) -> {
    System.out.println("Before: " + method.getName());
    Object result = realService.findById((long) args[0]); // delegate
    System.out.println("After: " + method.getName());
    return result;
};

UserService proxy = (UserService) Proxy.newProxyInstance(
    UserService.class.getClassLoader(),
    new Class<?>[] { UserService.class },
    handler
);
```

Limitations:
- Only works with **interfaces**, not concrete classes
- For class proxies, use CGLIB or ByteBuddy (which subclass the target)
- Generated proxy classes are named like `$Proxy0`, `$Proxy1`

💡 **Real-world Insight:** Spring AOP uses JDK dynamic proxies for interface-based beans and CGLIB proxies for class-based beans. Since Spring Boot 2.0, CGLIB is the default (`proxyTargetClass=true`).

---

**Q12: How does Spring use annotations and reflection internally?**

Spring's annotation-driven model relies heavily on both:

1. **Component Scanning:** At startup, Spring scans the classpath (using ASM bytecode reading, not full reflection) for classes annotated with `@Component`, `@Service`, `@Repository`, `@Controller`.

2. **Bean Definition:** Metadata (scope, lazy, dependencies) is extracted from annotations and stored in `BeanDefinition` objects.

3. **Dependency Injection:** `@Autowired` fields/constructors are resolved using reflection — `Field.set()` or `Constructor.newInstance()`.

4. **AOP Proxies:** `@Transactional`, `@Cacheable`, `@Async` trigger proxy creation. The proxy intercepts calls, adds cross-cutting behavior, then delegates to the real bean.

5. **`@Configuration` classes:** CGLIB-subclassed so that `@Bean` method calls between beans return the singleton, not new instances.

```java
// What Spring does internally (simplified):
for (Class<?> clazz : scannedClasses) {
    if (clazz.isAnnotationPresent(Component.class)) {
        Object bean = clazz.getDeclaredConstructor().newInstance();
        for (Field f : clazz.getDeclaredFields()) {
            if (f.isAnnotationPresent(Autowired.class)) {
                f.setAccessible(true);
                f.set(bean, resolve(f.getType()));
            }
        }
        register(bean);
    }
}
```

---

**Q13: How does Lombok work? Is it reflection-based?**

No. Lombok is a **compile-time annotation processor** that hooks into the Java compiler's AST (Abstract Syntax Tree). It operates at `RetentionPolicy.SOURCE` — annotations like `@Getter`, `@Setter`, `@Builder` are completely gone in the `.class` file.

Process:
1. `javac` parses source → AST
2. Lombok's processor intercepts via `javax.annotation.processing.Processor` (registered via `META-INF/services`)
3. Lombok modifies the AST directly (adds getter/setter method nodes)
4. `javac` compiles the modified AST to bytecode

This is why Lombok has zero runtime overhead — the generated methods exist in bytecode as if hand-written.

⚡ **Follow-up Trap:** "Does Lombok use reflection?" — Never. It modifies the compiler's internal AST using non-public APIs (`com.sun.tools.javac`). This is also why Lombok can break between JDK versions.

---

**Q14: What is compile-time annotation processing (APT)?**

The Annotation Processing Tool (integrated into `javac` since Java 6) allows generating new source files, resources, or validation errors during compilation.

```java
@SupportedAnnotationTypes("com.example.AutoValue")
@SupportedSourceVersion(SourceVersion.RELEASE_17)
public class AutoValueProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations,
                           RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(AutoValue.class)) {
            // Generate implementation class
            generateClass(element);
        }
        return true; // claim these annotations
    }
}
```

Registered via `META-INF/services/javax.annotation.processing.Processor` or `@AutoService(Processor.class)`.

Key difference from runtime reflection:
- APT runs at **compile time** — no runtime cost
- APT **cannot modify** existing classes (Lombok cheats by using internal APIs)
- APT **generates new** source files that are compiled in subsequent rounds

💡 **Real-world Insight:** Dagger 2 generates its entire DI wiring at compile time via APT — zero reflection at runtime, making it ideal for Android where startup time matters.

---

**Q15: What is `@Inherited` and when does it apply?**

`@Inherited` makes an annotation on a **class** automatically present on its subclasses.

```java
@Inherited
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditable { }

@Auditable
class BaseEntity { }

class User extends BaseEntity { }

// true — inherited from BaseEntity
User.class.isAnnotationPresent(Auditable.class);
```

Critical limitations:
- Only works on **class-level** annotations
- Does **not** work on interfaces, methods, fields, or constructors
- Does **not** work on interface implementations — only class inheritance

⚡ **Follow-up Trap:** "If I put `@Inherited` on a method annotation, will subclass overrides inherit it?" — No. `@Inherited` is completely ignored for non-class targets. Spring works around this by manually walking the class hierarchy (`AnnotationUtils.findAnnotation()`).

---

**Q16: How do you read annotation values at runtime?**

```java
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RateLimit {
    int maxRequests() default 100;
    int windowSeconds() default 60;
}

// Reading at runtime
Method method = MyController.class.getMethod("handleRequest");
if (method.isAnnotationPresent(RateLimit.class)) {
    RateLimit rl = method.getAnnotation(RateLimit.class);
    int max = rl.maxRequests();     // 100
    int window = rl.windowSeconds(); // 60
}
```

For repeatable annotations:
```java
Schedule[] schedules = method.getAnnotationsByType(Schedule.class);
// OR via container
Schedules container = method.getAnnotation(Schedules.class);
```

Note: `getAnnotations()` returns only directly present + inherited annotations. Use `getDeclaredAnnotations()` for only directly present.

---

**Q17: What is the type annotation feature added in Java 8?**

Java 8 introduced `ElementType.TYPE_USE` and `ElementType.TYPE_PARAMETER`, allowing annotations on any use of a type:

```java
// Annotated type uses
@NonNull String name;
List<@NonNull String> items;
String @NonNull [] array;
(@NonNull String) obj;
void process() throws @Critical IOException;
class Box<@Covariant T> { }
```

These are primarily consumed by **pluggable type checkers** like the Checker Framework, which performs nullability analysis, taint tracking, and units-of-measure checking at compile time.

---

**Q18: What is `AnnotatedElement` and how does the annotation lookup hierarchy work?**

`AnnotatedElement` is the interface implemented by `Class`, `Method`, `Field`, `Constructor`, `Package`, and `Parameter`. It defines:

- `isAnnotationPresent(Class)` — checks if annotation exists
- `getAnnotation(Class)` — returns the annotation or `null`
- `getAnnotations()` — all annotations (including inherited)
- `getDeclaredAnnotations()` — only directly present annotations
- `getAnnotationsByType(Class)` — handles `@Repeatable` (Java 8)

Spring extends this with `AnnotatedElementUtils` which supports **composed annotations** (meta-annotation lookup):

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component  // meta-annotated
@Transactional
public @interface TransactionalService { }

@TransactionalService  // Spring finds @Component via meta-annotation search
public class OrderService { }
```

---

**Q19: How does Java's module system (JPMS) affect reflection?**

JPMS (Java 9+) introduces **strong encapsulation** that restricts reflection:

| Scenario | Pre-JPMS | Post-JPMS |
|---|---|---|
| Reflect on public API | ✅ | ✅ |
| Reflect on internal package | ✅ | ❌ (unless `opens` declared) |
| `setAccessible(true)` on internal class | ✅ | ❌ `InaccessibleObjectException` |
| Access `sun.misc.Unsafe` | ✅ | ❌ (use `VarHandle`) |

Module descriptor controls:
```java
module my.module {
    exports com.example.api;           // public API — reflection on publics only
    opens com.example.internal;        // deep reflection allowed for all
    opens com.example.entity to hibernate.core; // deep reflection for specific module
}
```

JVM flags for migration:
- `--add-opens module/package=target-module` — opens a package
- `--illegal-access=permit|warn|deny` — removed in Java 17; `deny` is now default

---

**Q20: What are the security implications of reflection?**

Reflection can bypass encapsulation, creating attack vectors:

1. **Access control bypass:** `setAccessible(true)` exposes private fields (passwords, keys)
2. **Singleton breaking:** Reflective constructor access can create additional instances
3. **Immutability violation:** Final fields can be modified (pre-Java 17)
4. **Deserialization attacks:** Reflection + crafted payload → arbitrary code execution
5. **SecurityManager bypass:** Deprecated in Java 17, removed in Java 24

Defenses:
- Use JPMS to lock down internal packages (`opens` only what's needed)
- Enum singletons (reflection on enum constructors throws `IllegalArgumentException`)
- Validate inputs in constructors even for private classes
- In Java 17+, rely on strong encapsulation defaults

💡 **Real-world Insight:** The Log4Shell vulnerability (CVE-2021-44228) partly exploited JNDI + reflection-based class loading. Modern Java defaults (strong encapsulation, no SecurityManager) reduce but don't eliminate reflection-based attack surface.

---

## Part B: Scenario Questions (15)

---

**Q21: How does Spring find all `@Component` classes at startup? Explain the component scanning mechanism.**

Spring's `ClassPathBeanDefinitionScanner` performs these steps:

1. **Determine base packages** from `@ComponentScan(basePackages = "com.example")` or the package of the `@SpringBootApplication` class.

2. **Scan the classpath** using `PathMatchingResourcePatternResolver` to find all `.class` files under those packages (pattern: `classpath*:com/example/**/*.class`).

3. **Read class metadata** using ASM bytecode library (not reflection!) via `MetadataReader`. This avoids class loading — critical because loading thousands of classes for filtering would be slow and cause side effects.

4. **Apply include/exclude filters** — checks for `@Component` (and meta-annotated stereotypes like `@Service`, `@Repository`) without loading the class.

5. **Create `BeanDefinition`** for matching classes — stores class name, scope, lazy flag, etc.

6. **Register beans** in the `ApplicationContext`. Actual class loading and reflection happen only during bean instantiation.

```java
// What happens internally (simplified):
ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
Resource[] resources = resolver.getResources("classpath*:com/example/**/*.class");

for (Resource resource : resources) {
    MetadataReader reader = metadataReaderFactory.getMetadataReader(resource);
    AnnotationMetadata metadata = reader.getAnnotationMetadata();

    if (metadata.hasAnnotation(Component.class.getName()) ||
        metadata.hasMetaAnnotation(Component.class.getName())) {
        BeanDefinition bd = new ScannedGenericBeanDefinition(reader);
        registry.registerBeanDefinition(generateBeanName(bd), bd);
    }
}
```

⚡ **Follow-up Trap:** "Does Spring use `Class.forName()` during scanning?" — No. ASM reads bytecode directly from `.class` files without loading them into the JVM. Class loading happens lazily during bean creation.

---

**Q22: You use reflection to set a private field. It works in Java 8 but breaks in Java 17. Why?**

Java 9 introduced JPMS with strong encapsulation. By Java 17, `--illegal-access=deny` is the enforced default (the flag itself was removed in Java 16).

```java
// Works in Java 8, fails in Java 17:
Field field = String.class.getDeclaredField("value");
field.setAccessible(true); // throws InaccessibleObjectException in Java 17
```

The `String.value` field is in module `java.base`, package `java.lang` — which is **not open** for deep reflection.

**Fix options (worst to best):**
1. `--add-opens java.base/java.lang=ALL-UNNAMED` — JVM flag, quick hack
2. Use `MethodHandles.privateLookupIn()` with proper module access
3. Redesign: don't reflect into JDK internals — use public APIs or `VarHandle`

💡 **Real-world Insight:** Hibernate, Jackson, and Spring all required `--add-opens` flags during the Java 9→17 migration. Modern versions use `MethodHandle` or bytecode generation to avoid this.

---

**Q23: Design a custom `@RateLimit` annotation and implement it using Spring AOP.**

```java
// 1. Define the annotation
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {
    int maxRequests() default 100;
    int windowSeconds() default 60;
}

// 2. Create the AOP aspect
@Aspect
@Component
public class RateLimitAspect {

    private final Map<String, Deque<Long>> requestLog = new ConcurrentHashMap<>();

    @Around("@annotation(rateLimit)")
    public Object enforce(ProceedingJoinPoint pjp, RateLimit rateLimit) throws Throwable {
        String key = pjp.getSignature().toLongString();
        long now = System.currentTimeMillis();
        long windowStart = now - (rateLimit.windowSeconds() * 1000L);

        Deque<Long> timestamps = requestLog.computeIfAbsent(key,
            k -> new ConcurrentLinkedDeque<>());

        // Remove expired entries
        while (!timestamps.isEmpty() && timestamps.peekFirst() < windowStart) {
            timestamps.pollFirst();
        }

        if (timestamps.size() >= rateLimit.maxRequests()) {
            throw new RateLimitExceededException(
                "Rate limit exceeded: " + rateLimit.maxRequests() +
                " requests per " + rateLimit.windowSeconds() + "s");
        }

        timestamps.addLast(now);
        return pjp.proceed();
    }
}

// 3. Usage
@RestController
public class ApiController {
    @RateLimit(maxRequests = 10, windowSeconds = 60)
    @GetMapping("/api/data")
    public ResponseEntity<Data> getData() { ... }
}
```

⚡ **Follow-up Trap:** "Why does this need `@Around` and not `@Before`?" — `@Before` can't prevent method execution. `@Around` wraps the call, letting you throw before `pjp.proceed()`.

---

**Q24: You call a method via reflection 1 million times vs. a direct call. What's the performance difference?**

Benchmark (JMH-style, Java 17):

```java
// Direct call
for (int i = 0; i < 1_000_000; i++) {
    obj.process();  // ~2–5 ns per call (JIT-inlined)
}

// Reflection (cached Method, setAccessible)
Method m = obj.getClass().getDeclaredMethod("process");
m.setAccessible(true);
for (int i = 0; i < 1_000_000; i++) {
    m.invoke(obj);  // ~50–200 ns per call
}

// MethodHandle (static final)
static final MethodHandle MH = lookup.findVirtual(...);
for (int i = 0; i < 1_000_000; i++) {
    MH.invoke(obj);  // ~3–8 ns per call (JIT can inline)
}
```

| Approach | Approximate Latency | JIT Inlinable |
|---|---|---|
| Direct call | 2–5 ns | Yes |
| MethodHandle (`static final`) | 3–8 ns | Yes |
| MethodHandle (non-constant) | 20–50 ns | Partially |
| Reflection (cached + accessible) | 50–200 ns | No |
| Reflection (lookup every call) | 500–2000 ns | No |

Key insight: After ~15 reflective invocations, the JVM generates a bytecode accessor (inflation), improving performance. But it never reaches direct-call speed.

💡 **Real-world Insight:** In hot paths, prefer `MethodHandle` or code generation (ByteBuddy). In cold paths (startup, config), reflection overhead is negligible.

---

**Q25: How would you implement a custom validation framework using annotations?**

```java
// Step 1: Define constraint annotations
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface NotBlank {
    String message() default "must not be blank";
}

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Range {
    int min() default 0;
    int max() default Integer.MAX_VALUE;
    String message() default "out of range";
}

// Step 2: Validation engine
public class Validator {
    public static List<String> validate(Object obj) {
        List<String> errors = new ArrayList<>();
        for (Field field : obj.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            try {
                Object value = field.get(obj);
                if (field.isAnnotationPresent(NotBlank.class) &&
                    (value == null || value.toString().isBlank())) {
                    errors.add(field.getName() + ": " +
                        field.getAnnotation(NotBlank.class).message());
                }
                if (field.isAnnotationPresent(Range.class)) {
                    Range range = field.getAnnotation(Range.class);
                    int val = ((Number) value).intValue();
                    if (val < range.min() || val > range.max()) {
                        errors.add(field.getName() + ": " + range.message());
                    }
                }
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        return errors;
    }
}

// Step 3: Usage
public class UserDTO {
    @NotBlank
    private String name;

    @Range(min = 18, max = 120)
    private int age;
}
```

---

**Q26: Explain how `@Transactional` works under the hood in Spring.**

`@Transactional` relies on **AOP proxies** and **reflection**:

1. Spring detects `@Transactional` on a bean method during context initialization.
2. It creates a proxy (CGLIB subclass or JDK dynamic proxy) around the bean.
3. When the proxied method is called, the `TransactionInterceptor` intercepts it.

```
Caller → Proxy → TransactionInterceptor → Actual Bean Method
                  ├─ Begin transaction
                  ├─ Invoke real method
                  ├─ Commit (on success)
                  └─ Rollback (on RuntimeException)
```

```java
// Simplified TransactionInterceptor logic
public Object invoke(MethodInvocation invocation) throws Throwable {
    TransactionStatus status = txManager.getTransaction(txDefinition);
    try {
        Object result = invocation.proceed(); // call real method
        txManager.commit(status);
        return result;
    } catch (RuntimeException ex) {
        txManager.rollback(status);
        throw ex;
    }
}
```

⚡ **Follow-up Trap:** "Why doesn't `@Transactional` work on private methods?" — The proxy can't override private methods (CGLIB) or intercept them (JDK proxy). Also, self-invocation (`this.method()`) bypasses the proxy entirely.

---

**Q27: How would you use reflection to build a simple dependency injection container?**

```java
public class MiniContainer {
    private final Map<Class<?>, Object> beans = new HashMap<>();

    public void scan(String basePackage) throws Exception {
        // Simplified: assume we have a list of classes
        for (Class<?> clazz : findClasses(basePackage)) {
            if (clazz.isAnnotationPresent(Component.class)) {
                Object instance = createInstance(clazz);
                beans.put(clazz, instance);
                // Also register by interfaces
                for (Class<?> iface : clazz.getInterfaces()) {
                    beans.put(iface, instance);
                }
            }
        }
        // Inject dependencies
        for (Object bean : beans.values()) {
            injectFields(bean);
        }
    }

    private Object createInstance(Class<?> clazz) throws Exception {
        Constructor<?> ctor = clazz.getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        Class<?>[] paramTypes = ctor.getParameterTypes();
        Object[] args = new Object[paramTypes.length];
        for (int i = 0; i < paramTypes.length; i++) {
            args[i] = beans.get(paramTypes[i]); // constructor injection
        }
        return ctor.newInstance(args);
    }

    private void injectFields(Object bean) throws Exception {
        for (Field field : bean.getClass().getDeclaredFields()) {
            if (field.isAnnotationPresent(Inject.class)) {
                field.setAccessible(true);
                field.set(bean, beans.get(field.getType()));
            }
        }
    }
}
```

💡 **Real-world Insight:** Real DI containers handle circular dependencies (lazy proxies), scopes (prototype vs singleton), qualifiers, and lifecycle callbacks — but the core mechanism is exactly this: reflection + annotations.

---

**Q28: A library you depend on uses reflection to access `sun.misc.Unsafe`. How do you migrate this for Java 17+?**

`sun.misc.Unsafe` is strongly encapsulated in Java 17. Migration path:

| `Unsafe` Operation | Modern Replacement |
|---|---|
| `compareAndSwapInt` | `VarHandle.compareAndSet()` |
| `putOrderedLong` | `VarHandle.setRelease()` |
| `getObjectVolatile` | `VarHandle.getVolatile()` |
| `allocateInstance` | `MethodHandles.Lookup.defineHiddenClass()` or Objenesis |
| `defineClass` | `MethodHandles.Lookup.defineClass()` |
| Off-heap memory | `java.lang.foreign.MemorySegment` (Java 22 stable) |

```java
// Before (Unsafe)
long offset = unsafe.objectFieldOffset(MyClass.class.getDeclaredField("counter"));
unsafe.compareAndSwapInt(instance, offset, expected, updated);

// After (VarHandle, Java 9+)
VarHandle vh = MethodHandles.lookup()
    .findVarHandle(MyClass.class, "counter", int.class);
vh.compareAndSet(instance, expected, updated);
```

Short-term workaround: `--add-opens java.base/jdk.internal.misc=ALL-UNNAMED`

---

**Q29: How does Jackson serialize/deserialize POJOs using reflection?**

Jackson's `ObjectMapper` uses reflection extensively:

1. **Introspection:** `BeanSerializerFactory` uses `Class.getDeclaredMethods()` and `getDeclaredFields()` to discover properties.
2. **Naming convention:** Matches `getXxx()` / `setXxx()` / `isXxx()` to JSON property names.
3. **Annotation override:** `@JsonProperty`, `@JsonIgnore`, `@JsonCreator` override defaults.
4. **Deserialization:** Calls constructor (or `@JsonCreator` factory), then invokes setters or sets fields directly.

```java
// Jackson internally does something like:
Object bean = clazz.getDeclaredConstructor().newInstance();
for (SettableBeanProperty prop : properties) {
    Method setter = prop.getSetter();
    setter.setAccessible(true);
    setter.invoke(bean, deserializedValue);
}
```

Optimization: Jackson caches all introspection results in `SerializerCache` and `DeserializerCache`. After first use, no reflection lookups happen — only cached `Method.invoke()` calls.

⚡ **Follow-up Trap:** "Can Jackson work without reflection?" — Yes, with `jackson-module-afterburner` (bytecode generation) or `jackson-jr` (manual mapping). GraalVM native-image also requires reflection config for Jackson.

---

**Q30: How do you write an annotation processor that generates a Builder class at compile time?**

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.SOURCE)
public @interface GenerateBuilder { }

@SupportedAnnotationTypes("com.example.GenerateBuilder")
public class BuilderProcessor extends AbstractProcessor {

    @Override
    public boolean process(Set<? extends TypeElement> annotations,
                           RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(GenerateBuilder.class)) {
            TypeElement typeElement = (TypeElement) element;
            String className = typeElement.getSimpleName().toString();
            String packageName = processingEnv.getElementUtils()
                .getPackageOf(typeElement).toString();

            StringBuilder builder = new StringBuilder();
            builder.append("package ").append(packageName).append(";\n\n");
            builder.append("public class ").append(className).append("Builder {\n");

            for (Element enclosed : typeElement.getEnclosedElements()) {
                if (enclosed.getKind() == ElementKind.FIELD) {
                    String fieldName = enclosed.getSimpleName().toString();
                    String fieldType = enclosed.asType().toString();
                    builder.append("    private ").append(fieldType)
                           .append(" ").append(fieldName).append(";\n");
                    builder.append("    public ").append(className).append("Builder ")
                           .append(fieldName).append("(").append(fieldType)
                           .append(" val) {\n");
                    builder.append("        this.").append(fieldName)
                           .append(" = val; return this;\n    }\n");
                }
            }

            builder.append("    public ").append(className).append(" build() {\n");
            builder.append("        return new ").append(className).append("(this);\n");
            builder.append("    }\n}\n");

            try {
                JavaFileObject file = processingEnv.getFiler()
                    .createSourceFile(packageName + "." + className + "Builder");
                try (Writer writer = file.openWriter()) {
                    writer.write(builder.toString());
                }
            } catch (IOException e) {
                processingEnv.getMessager().printMessage(
                    Diagnostic.Kind.ERROR, e.getMessage());
            }
        }
        return true;
    }
}
```

---

**Q31: How would you implement a test framework that discovers and runs `@Test` methods using reflection?**

```java
public class MiniTestRunner {

    public static void run(Class<?> testClass) throws Exception {
        Object instance = testClass.getDeclaredConstructor().newInstance();
        int passed = 0, failed = 0;

        // Run @BeforeEach
        for (Method m : testClass.getDeclaredMethods()) {
            if (m.isAnnotationPresent(BeforeEach.class)) {
                m.setAccessible(true);
                m.invoke(instance);
            }
        }

        // Discover and run @Test methods
        for (Method method : testClass.getDeclaredMethods()) {
            if (!method.isAnnotationPresent(Test.class)) continue;
            method.setAccessible(true);

            Test testAnno = method.getAnnotation(Test.class);
            try {
                method.invoke(instance);
                passed++;
                System.out.println("✅ PASS: " + method.getName());
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (testAnno.expected() != Test.None.class &&
                    testAnno.expected().isInstance(cause)) {
                    passed++;
                    System.out.println("✅ PASS (expected exception): "
                        + method.getName());
                } else {
                    failed++;
                    System.out.println("❌ FAIL: " + method.getName()
                        + " — " + cause.getMessage());
                }
            }
        }
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
    }
}
```

💡 **Real-world Insight:** JUnit 5's `TestEngine` works similarly but adds extension points, parameter resolvers, and conditional execution. The `@Test` annotation is `RUNTIME` retention because JUnit must discover it via reflection.

---

**Q32: How do you prevent reflection from breaking a Singleton?**

```java
public class Singleton {
    private static final Singleton INSTANCE = new Singleton();
    private static boolean instantiated = false;

    private Singleton() {
        // Guard against reflective construction
        if (instantiated) {
            throw new IllegalStateException(
                "Use getInstance() — reflection attack blocked");
        }
        instantiated = true;
    }

    public static Singleton getInstance() {
        return INSTANCE;
    }

    // Guard against deserialization
    private Object readResolve() {
        return INSTANCE;
    }
}
```

The **enum approach** is inherently safe:
```java
public enum Singleton {
    INSTANCE;
    // Reflection on enum constructor throws IllegalArgumentException
    // Serialization returns same INSTANCE by default
}
```

⚡ **Follow-up Trap:** "Can you bypass the enum protection?" — The JVM explicitly blocks reflective construction of enums in `Constructor.newInstance()` — it throws `IllegalArgumentException("Cannot reflectively create enum objects")`.

---

**Q33: You're building a plugin system where JARs are loaded at runtime. How do you use reflection to instantiate plugin classes?**

```java
public interface Plugin {
    String name();
    void execute(Map<String, Object> context);
}

public class PluginLoader {

    public List<Plugin> loadPlugins(Path pluginDir) throws Exception {
        List<Plugin> plugins = new ArrayList<>();

        try (DirectoryStream<Path> jars =
                 Files.newDirectoryStream(pluginDir, "*.jar")) {
            for (Path jar : jars) {
                URLClassLoader loader = new URLClassLoader(
                    new URL[] { jar.toUri().toURL() },
                    getClass().getClassLoader()
                );

                // Service loader pattern (META-INF/services)
                ServiceLoader<Plugin> sl = ServiceLoader.load(Plugin.class, loader);
                sl.forEach(plugins::add);
            }
        }
        return plugins;
    }
}
```

Key considerations:
- Use `ServiceLoader` (since Java 6) instead of raw `Class.forName()` — cleaner, standard
- Isolate plugins with separate `ClassLoader` instances to prevent version conflicts
- In JPMS, use `provides...with` in `module-info.java`
- Watch for memory leaks: unreferenced `ClassLoader` should be GC'd, but static references can pin them

---

**Q34: How does GraalVM native-image handle reflection?**

GraalVM compiles Java ahead-of-time (AOT), which requires knowing all reflective targets at build time. Since reflection is inherently dynamic, GraalVM requires explicit configuration:

```json
// reflect-config.json
[
  {
    "name": "com.example.User",
    "allDeclaredConstructors": true,
    "allDeclaredMethods": true,
    "allDeclaredFields": true
  }
]
```

Approaches to generate config:
1. **Tracing agent:** `java -agentlib:native-image-agent=config-output-dir=config -jar app.jar` — runs the app and records all reflective access
2. **`@RegisterForReflection`** (Quarkus) — annotation-driven
3. **Feature interface** — programmatic registration via `RuntimeReflection.register()`
4. **Frameworks adapting:** Spring Native, Micronaut, and Quarkus minimize or eliminate reflection at build time

💡 **Real-world Insight:** Micronaut was designed ground-up to use compile-time DI (annotation processing) instead of reflection, making it natively GraalVM-friendly without extra configuration.

---

**Q35: Compare the approaches: Reflection vs. MethodHandle vs. ByteBuddy vs. Annotation Processing. When do you use each?**

| Approach | When | Performance | Compile-time? | Modifies existing classes? |
|---|---|---|---|---|
| **Reflection** | Framework introspection, testing, serialization | Slow | No (runtime) | No |
| **MethodHandle** | High-perf invocation in libraries | Fast (JIT-friendly) | No (runtime) | No |
| **ByteBuddy / CGLIB** | AOP proxies, mocking, ORM enhancers | Fast (generated bytecode) | No (runtime / build-time) | Yes (subclasses or redefines) |
| **Annotation Processing** | Code generation (Dagger, MapStruct) | Zero runtime cost | Yes | No (generates new files) |

Decision guide:
- **Startup-time critical (Android, serverless)?** → Annotation processing (Dagger, Micronaut)
- **Need to intercept method calls?** → ByteBuddy / CGLIB (Spring AOP, Mockito)
- **One-off dynamic lookup?** → Reflection is fine
- **Hot path invocation?** → MethodHandle or generated code
- **GraalVM native-image?** → Avoid reflection; prefer compile-time approaches

---

*End of Chapter 10: Annotations & Reflection*
