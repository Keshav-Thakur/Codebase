# Chapter 8: Advanced Java

---

## 🔷 Theory Questions

---

**Q: What is type erasure in Java generics, and why does it exist?**

Type erasure is the process by which the Java compiler removes all generic type information at compile time, replacing type parameters with their bounds (or `Object` if unbounded). This was a deliberate design choice for **backward compatibility** with pre-generics Java code (Java < 5).

```java
// What you write:
List<String> list = new ArrayList<>();
list.add("hello");
String s = list.get(0);

// What the compiler produces (after erasure):
List list = new ArrayList();
list.add("hello");
String s = (String) list.get(0);
```

At runtime, `List<String>` and `List<Integer>` are the **same class** — just `List`. This is why `list instanceof List<String>` is illegal.

⚡ **Follow-up Trap:** "Can you get generic type info at runtime?" — Yes, for **fields and method signatures** via reflection (`Field.getGenericType()`, `Method.getGenericParameterTypes()`), but NOT for local variables. Frameworks like Jackson and Gson use `TypeToken` / `TypeReference` tricks to capture generic types.

💡 **Real-world Insight:** Type erasure is why Spring's `RestTemplate.exchange()` requires a `ParameterizedTypeReference<List<User>>` — the framework needs the generic type at runtime to deserialize JSON correctly.

---

**Q: Explain `? extends T` vs `? super T` and the PECS principle.**

- `? extends T` — **upper-bounded wildcard**. Accepts `T` or any subtype. You can **read** from it (producer), but cannot write (except `null`).
- `? super T` — **lower-bounded wildcard**. Accepts `T` or any supertype. You can **write** to it (consumer), but reads return `Object`.

**PECS = Producer Extends, Consumer Super.**

```java
// PRODUCER — reads items out (extends)
public double sum(List<? extends Number> numbers) {
    double total = 0;
    for (Number n : numbers) total += n.doubleValue();
    return total;
    // numbers.add(1); // COMPILE ERROR — can't write
}

// CONSUMER — puts items in (super)
public void addIntegers(List<? super Integer> list) {
    list.add(1);
    list.add(2);
    // Integer x = list.get(0); // COMPILE ERROR — reads return Object
}
```

⚡ **Follow-up Trap:** "What does `Collections.copy()` signature look like?" — `copy(List<? super T> dest, List<? extends T> src)` — classic PECS. Source produces, destination consumes.

💡 **Real-world Insight:** Every well-designed generic API in the JDK follows PECS. If your method only reads from a collection, use `extends`. If it only writes, use `super`. If both, use exact type.

---

**Q: What are bounded type parameters, and how do they differ from wildcards?**

Bounded type parameters constrain a generic type at the **declaration** level, while wildcards constrain at the **usage** level.

```java
// Bounded type parameter — T is fixed for the entire method
public <T extends Comparable<T>> T max(T a, T b) {
    return a.compareTo(b) >= 0 ? a : b;
}

// Wildcard — unknown type at call site
public void print(List<? extends Comparable<?>> items) {
    for (Comparable<?> item : items) System.out.println(item);
}
```

Key difference: with `<T extends X>`, you can **use T** as a concrete type within the method (declare variables of type `T`, return `T`). Wildcards (`?`) are anonymous — you cannot refer to the captured type.

⚡ **Follow-up Trap:** "Can you have multiple bounds?" — Yes: `<T extends Serializable & Comparable<T>>`. Only one class bound (must be first), multiple interface bounds allowed.

---

**Q: How do enums work internally in Java?**

Every enum is implicitly a `final class` extending `java.lang.Enum<E>`. Each constant is a `public static final` singleton instance created at class loading time.

```java
public enum Status {
    ACTIVE, INACTIVE, SUSPENDED;
}

// Compiler generates roughly:
public final class Status extends Enum<Status> {
    public static final Status ACTIVE = new Status("ACTIVE", 0);
    public static final Status INACTIVE = new Status("INACTIVE", 1);
    public static final Status SUSPENDED = new Status("SUSPENDED", 2);

    private static final Status[] VALUES = {ACTIVE, INACTIVE, SUSPENDED};

    public static Status[] values() { return VALUES.clone(); }
    public static Status valueOf(String name) { return Enum.valueOf(Status.class, name); }
}
```

- `ordinal()` returns the zero-based position (fragile — never persist this).
- `values()` returns a **new array clone** every call — cache it in hot paths.
- `name()` returns the exact declared name.

⚡ **Follow-up Trap:** "`values()` allocates a new array each time?" — Yes. In performance-critical code, store `Status.values()` in a `private static final` field.

---

**Q: Can enums have abstract methods? How do enum-based state machines work?**

Yes. Each enum constant can override abstract methods, enabling **constant-specific behavior** — the foundation of enum-based state machines.

```java
public enum OrderState {
    NEW {
        @Override
        public OrderState next() { return PROCESSING; }
    },
    PROCESSING {
        @Override
        public OrderState next() { return SHIPPED; }
    },
    SHIPPED {
        @Override
        public OrderState next() { return DELIVERED; }
    },
    DELIVERED {
        @Override
        public OrderState next() { throw new IllegalStateException("Final state"); }
    };

    public abstract OrderState next();
}
```

Each constant becomes an **anonymous subclass** of the enum with its own implementation.

💡 **Real-world Insight:** Enum state machines eliminate fragile `switch` statements scattered across the codebase. The state itself knows its valid transitions, making illegal states unrepresentable.

---

**Q: What is `EnumSet` and why is it preferred over `HashSet<MyEnum>`?**

`EnumSet` is a specialized `Set` implementation for enum types, backed by a **bit vector** internally. For enums with ≤ 64 constants, it uses a single `long` — every operation is a single bitwise operation (`O(1)`).

```java
EnumSet<Permission> perms = EnumSet.of(Permission.READ, Permission.WRITE);
perms.add(Permission.EXECUTE);
perms.contains(Permission.READ); // single bit-check

// Instead of:
Set<Permission> perms = new HashSet<>(); // boxing, hashing overhead
```

- **Memory:** `EnumSet` uses ~8 bytes (one `long`) vs `HashSet`'s ~hundreds of bytes.
- **Speed:** Bitwise ops vs hash computation + bucket lookup.
- **Iteration:** `EnumSet` iterates in **declaration order**.

⚡ **Follow-up Trap:** "Is `EnumSet` thread-safe?" — No. Use `Collections.synchronizedSet(EnumSet.of(...))` or `ConcurrentHashMap.newKeySet()` for concurrent access.

---

**Q: What is heap pollution with varargs, and what does `@SafeVarargs` do?**

Heap pollution occurs when a variable of a parameterized type refers to an object that is NOT of that parameterized type. Varargs with generics create this risk because varargs are implemented as **arrays**, and generic arrays are unsafe.

```java
// DANGEROUS — heap pollution
static void addToLists(List<String>... lists) {
    Object[] array = lists;          // valid — arrays are covariant
    array[0] = List.of(42);         // puts List<Integer> into List<String>[]
    String s = lists[0].get(0);     // ClassCastException at runtime!
}

// SAFE — only reads from the varargs array
@SafeVarargs
static <T> List<T> combine(List<T>... lists) {
    List<T> result = new ArrayList<>();
    for (List<T> list : lists) result.addAll(list);
    return result;
}
```

`@SafeVarargs` suppresses the warning and is a **promise** by the developer that the method does not perform unsafe operations on the varargs array. It can only be applied to `static`, `final`, or `private` methods (and constructors).

💡 **Real-world Insight:** `List.of(E... elements)` is annotated `@SafeVarargs` — it only reads the array to create an immutable list.

---

**Q: Explain the ClassLoader hierarchy in Java.**

Java has a **parent-delegation model** with three built-in classloaders:

1. **Bootstrap ClassLoader** — Loads core JDK classes (`java.lang.*`, `java.util.*`) from `rt.jar` / modules. Written in native code (C/C++). Returns `null` as classloader.
2. **Platform (Extension) ClassLoader** — Loads from `jre/lib/ext` or the module path. Parent: Bootstrap.
3. **Application (System) ClassLoader** — Loads classes from the classpath (`-cp`). Parent: Platform.

```
Bootstrap ClassLoader (null)
    └── Platform ClassLoader
            └── Application ClassLoader
                    └── Custom ClassLoaders
```

**Delegation model:** When asked to load a class, a classloader first **delegates to its parent**. Only if the parent fails does it attempt to load the class itself. This prevents user code from shadowing core JDK classes.

```java
// Checking the hierarchy:
ClassLoader cl = MyClass.class.getClassLoader();      // AppClassLoader
ClassLoader parent = cl.getParent();                   // PlatformClassLoader
ClassLoader grandparent = parent.getParent();          // null (Bootstrap)
```

⚡ **Follow-up Trap:** "Can two classes with the same fully-qualified name coexist?" — Yes, if loaded by **different classloaders**. This is how application servers isolate WARs and how tools like hot-reload (JRebel, Spring DevTools) work.

---

**Q: What are common causes of memory leaks in Java?**

Despite garbage collection, memory leaks are real in Java. Common causes:

1. **Static collections that only grow** — A `static Map` used as a cache without eviction. Objects accumulate for the entire JVM lifetime.
2. **Unclosed resources** — `InputStream`, `Connection`, `ResultSet` not closed in `finally`/try-with-resources. Native memory or pooled objects leak.
3. **Inner classes holding outer reference** — Non-static inner classes implicitly hold a reference to the enclosing instance, preventing its GC.
4. **Listeners/callbacks not deregistered** — Adding observers without removing them.
5. **ClassLoader leaks** — Common in app servers. A single object from the old classloader prevents the entire classloader (and all loaded classes) from being collected.
6. **ThreadLocal not removed** — Thread pools reuse threads; `ThreadLocal` values persist across requests.

```java
// Classic leak: static map never cleared
public class UserCache {
    private static final Map<Long, UserSession> sessions = new HashMap<>();

    public static void login(Long userId, UserSession session) {
        sessions.put(userId, session); // entries never removed on logout!
    }
}
```

💡 **Real-world Insight:** Use `-XX:+HeapDumpOnOutOfMemoryError` to capture a heap dump on OOM, then analyze with Eclipse MAT or VisualVM to find the **dominator tree** — the objects holding the most retained memory.

---

**Q: Explain the four Reference types in Java: Strong, Weak, Soft, Phantom.**

| Type | GC Behavior | Use Case |
|------|-------------|----------|
| **Strong** | Never collected while reachable | Normal references |
| **Soft** | Collected only under memory pressure (before OOM) | Memory-sensitive caches |
| **Weak** | Collected at next GC cycle if only weakly reachable | Canonicalizing maps, metadata |
| **Phantom** | Enqueued after finalization, before memory reclaimed | Resource cleanup, leak detection |

```java
// Soft reference — survives until memory pressure
SoftReference<byte[]> cache = new SoftReference<>(new byte[10_000_000]);
byte[] data = cache.get(); // might be null if GC cleared it

// Weak reference — cleared at next GC
WeakReference<ExpensiveObject> weak = new WeakReference<>(obj);
obj = null; // remove strong ref
System.gc();
weak.get(); // likely null

// Phantom reference — always returns null from get()
ReferenceQueue<Object> queue = new ReferenceQueue<>();
PhantomReference<Object> phantom = new PhantomReference<>(obj, queue);
phantom.get(); // ALWAYS null — used only for post-mortem cleanup
```

⚡ **Follow-up Trap:** "`WeakHashMap` — what gets weakly referenced?" — The **keys**, not the values. When a key has no strong references, the entry is eligible for GC. Values are strongly held until the entry is expunged.

---

**Q: What is Reflection in Java and what is its performance cost?**

Reflection allows inspecting and modifying class structure, methods, fields, and constructors at **runtime**. It bypasses compile-time type checking.

```java
Class<?> clazz = Class.forName("com.example.User");
Object user = clazz.getDeclaredConstructor().newInstance();

Method setter = clazz.getMethod("setName", String.class);
setter.invoke(user, "Alice");

Field field = clazz.getDeclaredField("age");
field.setAccessible(true); // bypass private
field.set(user, 30);
```

**Performance costs:**
- **No JIT optimization** — reflective calls cannot be inlined or optimized by the JIT compiler.
- **Security checks** — each invocation verifies access permissions.
- **Boxing/unboxing** — parameters are `Object[]`, primitives must be boxed.
- **~10-50x slower** than direct calls for single invocations. However, `MethodHandle` (Java 7+) and `LambdaMetafactory` (Java 8+) can bring near-direct-call performance.

💡 **Real-world Insight:** Spring uses reflection at startup for dependency injection and component scanning, then caches everything. Frameworks are migrating to compile-time code generation (Spring Native, Micronaut, Quarkus) to eliminate reflection overhead entirely.

---

**Q: How does `Proxy.newProxyInstance()` work, and how does Spring AOP use it?**

`Proxy.newProxyInstance()` creates a **dynamic proxy** — a class generated at runtime that implements specified interfaces and delegates all method calls to an `InvocationHandler`.

```java
public interface UserService {
    User findById(long id);
}

UserService proxy = (UserService) Proxy.newProxyInstance(
    UserService.class.getClassLoader(),
    new Class<?>[]{ UserService.class },
    (proxyObj, method, args) -> {
        System.out.println("Before: " + method.getName());
        Object result = method.invoke(realService, args); // delegate
        System.out.println("After: " + method.getName());
        return result;
    }
);
```

**Spring AOP uses this for interface-based proxies:**
- If the bean implements an interface → JDK dynamic proxy.
- If no interface → CGLIB (generates a **subclass** at runtime via bytecode manipulation).

This is how `@Transactional`, `@Cacheable`, `@Async` work — Spring wraps your bean in a proxy that adds cross-cutting behavior before/after method calls.

⚡ **Follow-up Trap:** "Why does `@Transactional` not work on private methods or self-calls?" — The proxy intercepts calls from **outside** the bean. Internal `this.method()` calls bypass the proxy entirely.

---

**Q: What are Records in Java (16+)?**

Records are **transparent carriers for immutable data** — the language generates `equals()`, `hashCode()`, `toString()`, accessors, and a canonical constructor.

```java
public record Point(int x, int y) { }

// Compiler generates:
// - private final int x, y
// - public Point(int x, int y) { this.x = x; this.y = y; }
// - public int x() { return x; }  (no "get" prefix)
// - equals, hashCode (based on all components)
// - toString: "Point[x=1, y=2]"

Point p = new Point(1, 2);
p.x();  // 1 — accessor method, not field access
```

Records can have:
- **Compact constructors** for validation (no parameter list).
- Static fields and methods.
- Custom method implementations.

```java
public record Email(String value) {
    public Email {  // compact constructor
        if (!value.contains("@")) throw new IllegalArgumentException("Invalid");
        value = value.toLowerCase(); // reassignment allowed in compact constructor
    }
}
```

Records **cannot** extend other classes (they implicitly extend `Record`), cannot be abstract, and fields are always `final`.

💡 **Real-world Insight:** Records are perfect for DTOs, event payloads, and value objects in DDD. They work seamlessly with Jackson for JSON serialization.

---

**Q: What are Sealed classes (Java 17+)?**

Sealed classes restrict which other classes can extend them, providing **exhaustive** type hierarchies.

```java
public sealed interface Shape permits Circle, Rectangle, Triangle { }

public record Circle(double radius) implements Shape { }
public record Rectangle(double w, double h) implements Shape { }
public final class Triangle implements Shape {
    // ...
}
```

Permitted subclasses must be:
- In the **same module** (or same package if unnamed module).
- Declared `final`, `sealed`, or `non-sealed`.

⚡ **Follow-up Trap:** "What does `non-sealed` mean?" — It re-opens the hierarchy. A `non-sealed` subclass can be extended by anyone, breaking the exhaustiveness guarantee for that branch.

💡 **Real-world Insight:** Sealed classes + records + pattern matching = **algebraic data types** in Java. The compiler can verify that `switch` covers all permitted subtypes.

---

**Q: Explain pattern matching for `instanceof` and `switch` in modern Java.**

**Pattern matching for `instanceof`** (Java 16+) eliminates redundant casts:

```java
// Before:
if (obj instanceof String) {
    String s = (String) obj;
    System.out.println(s.length());
}

// After:
if (obj instanceof String s) {
    System.out.println(s.length());
}
```

**Pattern matching for `switch`** (Java 21+) enables type-based switching with exhaustiveness checks:

```java
// With sealed interface Shape:
double area = switch (shape) {
    case Circle c    -> Math.PI * c.radius() * c.radius();
    case Rectangle r -> r.w() * r.h();
    case Triangle t  -> t.area();
    // No default needed — compiler knows all subtypes of sealed Shape
};
```

**Guarded patterns** allow conditions:

```java
switch (obj) {
    case Integer i when i > 0 -> System.out.println("Positive: " + i);
    case Integer i            -> System.out.println("Non-positive: " + i);
    case String s             -> System.out.println("String: " + s);
    default                   -> System.out.println("Other");
}
```

---

**Q: Why is `new T()` illegal in generic Java code?**

Because of type erasure, `T` is erased to `Object` (or its bound) at runtime. The JVM has no knowledge of what `T` actually is, so it cannot invoke the constructor.

```java
public <T> T create() {
    return new T(); // COMPILE ERROR — type unknown at runtime
}
```

**Workarounds:**

```java
// 1. Pass a Class<T> token
public <T> T create(Class<T> clazz) throws Exception {
    return clazz.getDeclaredConstructor().newInstance();
}

// 2. Pass a Supplier<T>
public <T> T create(Supplier<T> factory) {
    return factory.get();
}
User user = create(User::new);
```

⚡ **Follow-up Trap:** "Can you create a generic array `new T[]`?" — No, for the same reason. Use `Array.newInstance(clazz, size)` or `List<T>` instead.

---

**Q: What is the difference between `Class.forName()` and `ClassLoader.loadClass()`?**

| Aspect | `Class.forName(name)` | `classLoader.loadClass(name)` |
|--------|-----------------------|-------------------------------|
| **Initialization** | Runs static initializers | Does NOT initialize the class |
| **ClassLoader used** | Caller's classloader (by default) | The specified classloader |
| **JDBC drivers** | `Class.forName("com.mysql.cj.jdbc.Driver")` triggers static registration | Would NOT register the driver |

```java
// This runs static { DriverManager.registerDriver(...) }
Class.forName("com.mysql.cj.jdbc.Driver");

// This only loads the class bytecode — no initialization
ClassLoader.getSystemClassLoader().loadClass("com.mysql.cj.jdbc.Driver");
```

💡 **Real-world Insight:** Post JDBC 4.0 (Java 6+), `ServiceLoader` auto-discovers drivers, making explicit `Class.forName()` unnecessary. But it still appears in legacy codebases and interview questions.

---

**Q: What are `MethodHandle` and `VarHandle`?**

**`MethodHandle`** (Java 7+) is a typed, directly executable reference to a method, constructor, or field. Unlike reflection, the JVM can **inline** method handle calls.

```java
MethodHandles.Lookup lookup = MethodHandles.lookup();
MethodHandle mh = lookup.findVirtual(String.class, "length", MethodType.methodType(int.class));
int len = (int) mh.invoke("hello"); // 5
```

**`VarHandle`** (Java 9+) provides fine-grained atomic operations on fields/array elements without `Unsafe`:

```java
VarHandle vh = MethodHandles.lookup()
    .findVarHandle(Counter.class, "count", int.class);
vh.compareAndSet(counter, 0, 1); // atomic CAS
vh.getAndAdd(counter, 5);       // atomic add
```

⚡ **Follow-up Trap:** "When would you use MethodHandle over reflection?" — In frameworks that need to invoke methods repeatedly at high speed (e.g., lambda bootstrapping uses `LambdaMetafactory` which internally uses MethodHandles).

---

**Q: How does `ThreadLocal` cause memory leaks in web applications?**

In servlet containers, threads are **pooled and reused** across requests. If a `ThreadLocal` is set during a request but never cleared, the value persists across subsequent requests on the same thread.

```java
// Leak pattern:
public class RequestContext {
    private static final ThreadLocal<UserSession> ctx = new ThreadLocal<>();

    public static void set(UserSession session) { ctx.set(session); }
    public static UserSession get() { return ctx.get(); }
    // Missing: public static void clear() { ctx.remove(); }
}
```

The `ThreadLocalMap` entry holds a **weak reference** to the `ThreadLocal` key but a **strong reference** to the value. If the `ThreadLocal` variable itself is garbage-collected but the thread lives on, the value cannot be collected (the key is `null` but the value entry remains).

**Fix:** Always call `ThreadLocal.remove()` in a `finally` block or servlet filter.

💡 **Real-world Insight:** Spring's `RequestContextHolder` and `SecurityContextHolder` properly clean up `ThreadLocal` via `RequestContextFilter` and `SecurityContextPersistenceFilter`.

---

**Q: What is the diamond problem, and how does Java handle it with default methods?**

When two interfaces provide default implementations of the same method, and a class implements both, Java **refuses to compile** — the class must explicitly override the method.

```java
interface A { default void greet() { System.out.println("A"); } }
interface B { default void greet() { System.out.println("B"); } }

class C implements A, B {
    @Override
    public void greet() {
        A.super.greet(); // explicitly choose A's implementation
    }
}
```

Resolution rules:
1. **Class always wins** over interface default.
2. **More specific interface wins** (sub-interface over super-interface).
3. If ambiguity remains → **compile error**, must override.

---

## 🔷 Scenario Questions

---

**Q: You have `List<Dog> dogs`. Can you pass it to a method expecting `List<Animal>`? Why not? How do you fix it?**

**No.** Generics are **invariant** in Java. `List<Dog>` is NOT a subtype of `List<Animal>`, even though `Dog extends Animal`.

**Why?** If it were allowed:

```java
List<Dog> dogs = new ArrayList<>();
List<Animal> animals = dogs; // HYPOTHETICALLY allowed
animals.add(new Cat());      // legal — Cat is Animal
Dog d = dogs.get(0);         // ClassCastException! It's a Cat!
```

**Fix — use wildcards:**

```java
// If the method only READS from the list:
void feedAll(List<? extends Animal> animals) {
    for (Animal a : animals) a.feed(); // works
    // animals.add(new Dog()); // COMPILE ERROR — safe!
}

feedAll(dogs); // compiles!

// If the method only WRITES to the list:
void addDogs(List<? super Dog> list) {
    list.add(new Dog()); // works
}
```

💡 **Real-world Insight:** This is why Java's `Arrays.asList()` returns `List<T>` not `List<Object>` — covariant containers are unsafe. Kotlin and C# support declaration-site variance (`out`/`in`) to make this less painful.

---

**Q: Your app's heap grows over days until OOM. You suspect a `static HashMap` is never cleared. How do you diagnose and fix this?**

**Diagnosis steps:**

1. **Enable heap dump on OOM:** `-XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/`
2. **Monitor heap growth:** Use JVisualVM, JConsole, or Prometheus + Micrometer to track `jvm.memory.used`.
3. **Analyze heap dump** with Eclipse MAT:
   - Open dominator tree → find the object retaining the most memory.
   - Check GC roots → trace the reference chain back to the `static` field.
4. **Confirm:** The `HashMap` is a GC root (static field → class → classloader → bootstrap). Every entry is reachable.

```java
// THE LEAK:
public class EventCache {
    private static final Map<String, Event> cache = new HashMap<>();

    public static void record(String key, Event event) {
        cache.put(key, event); // entries accumulate forever
    }
}
```

**Fixes:**

```java
// Fix 1: Bounded cache with eviction (LRU)
private static final Map<String, Event> cache =
    new LinkedHashMap<>(100, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Event> eldest) {
            return size() > 1000;
        }
    };

// Fix 2: Use Caffeine (production-grade)
private static final Cache<String, Event> cache = Caffeine.newBuilder()
    .maximumSize(10_000)
    .expireAfterWrite(Duration.ofHours(1))
    .build();

// Fix 3: WeakHashMap (entries GC'd when keys are no longer referenced)
private static final Map<String, Event> cache =
    Collections.synchronizedMap(new WeakHashMap<>());
```

⚡ **Follow-up Trap:** "Why not just increase heap size?" — That delays the OOM but doesn't fix the leak. The map will eventually consume any amount of memory.

---

**Q: When would you use `SoftReference` for a cache vs `WeakReference`?**

| Aspect | `SoftReference` | `WeakReference` |
|--------|-----------------|-----------------|
| **GC behavior** | Cleared only under memory pressure | Cleared at the next GC cycle |
| **Cache use case** | **Memory-sensitive cache** — keep data as long as memory allows | **Canonicalizing map** — don't prevent GC at all |
| **Example** | Image thumbnails, parsed config | Metadata attached to objects you don't own |

```java
// SoftReference cache — images stay until memory runs low
Map<String, SoftReference<BufferedImage>> imageCache = new HashMap<>();

public BufferedImage getImage(String path) {
    SoftReference<BufferedImage> ref = imageCache.get(path);
    BufferedImage img = (ref != null) ? ref.get() : null;
    if (img == null) {
        img = loadFromDisk(path);
        imageCache.put(path, new SoftReference<>(img));
    }
    return img;
}

// WeakReference — tracking live objects without preventing GC
Map<Widget, WeakReference<Tooltip>> tooltips = new WeakHashMap<>();
```

**When to choose:**
- **SoftReference:** You WANT the data to survive as long as possible (caching). The JVM guarantees soft refs are cleared **before** OOM.
- **WeakReference:** You DON'T CARE if the data disappears — you're just associating metadata. Use `WeakHashMap` for this pattern.

💡 **Real-world Insight:** In practice, most teams use **Caffeine or Guava Cache** over manual `SoftReference` caches. They provide eviction policies, size bounds, expiration, and metrics — far more predictable than relying on GC behavior.

---

**Q: You're building a plugin system. How would you use a custom ClassLoader to load plugins at runtime?**

```java
public class PluginLoader extends URLClassLoader {
    public PluginLoader(URL[] pluginJars) {
        super(pluginJars, PluginLoader.class.getClassLoader());
    }
}

// Load a plugin JAR at runtime:
URL pluginUrl = new File("/plugins/myplugin.jar").toURI().toURL();
try (PluginLoader loader = new PluginLoader(new URL[]{pluginUrl})) {
    Class<?> pluginClass = loader.loadClass("com.plugin.MyPlugin");
    Plugin plugin = (Plugin) pluginClass.getDeclaredConstructor().newInstance();
    plugin.execute();
} // closing the classloader allows GC of all loaded classes
```

**Critical design decisions:**
- **Interface in parent, implementation in plugin** — the `Plugin` interface must be loaded by the parent classloader so the main app can cast to it.
- **Close the classloader** when unloading plugins to prevent classloader leaks.
- **Isolate dependencies** — each plugin gets its own classloader so conflicting library versions don't clash.

⚡ **Follow-up Trap:** "What happens if the plugin holds a static reference to a class from the parent?" — The plugin classloader cannot be GC'd. This is the classic **classloader leak** in app servers.

---

**Q: You need to implement a retry mechanism that wraps any method call. How would you do it with dynamic proxies?**

```java
public class RetryHandler implements InvocationHandler {
    private final Object target;
    private final int maxRetries;

    public RetryHandler(Object target, int maxRetries) {
        this.target = target;
        this.maxRetries = maxRetries;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        int attempts = 0;
        while (true) {
            try {
                attempts++;
                return method.invoke(target, args);
            } catch (InvocationTargetException e) {
                if (attempts >= maxRetries) throw e.getCause();
                Thread.sleep(1000L * attempts); // exponential-ish backoff
            }
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T wrap(T target, Class<T> iface, int maxRetries) {
        return (T) Proxy.newProxyInstance(
            iface.getClassLoader(),
            new Class<?>[]{ iface },
            new RetryHandler(target, maxRetries)
        );
    }
}

// Usage:
PaymentService service = RetryHandler.wrap(realService, PaymentService.class, 3);
service.charge(order); // retries up to 3 times on failure
```

💡 **Real-world Insight:** This is exactly how Resilience4j's `@Retry` annotation works under the hood — Spring creates a proxy that wraps the real bean with retry logic.

---

**Q: You see this code. What's the problem?**

```java
public class Outer {
    private byte[] largeData = new byte[10_000_000]; // 10 MB

    public Runnable createTask() {
        return new Runnable() {
            @Override
            public void run() {
                System.out.println("Running task");
            }
        };
    }
}
```

**Problem:** The anonymous `Runnable` is a **non-static inner class**. It implicitly holds a reference to the `Outer` instance, including its `largeData` field. If the `Runnable` outlives the `Outer` (e.g., submitted to an executor), the 10 MB cannot be garbage collected.

**Fix — use a lambda or static nested class:**

```java
// Fix 1: Lambda (captures nothing from Outer if nothing is referenced)
public Runnable createTask() {
    return () -> System.out.println("Running task");
}

// Fix 2: Static nested class (no implicit outer reference)
private static class Task implements Runnable {
    @Override
    public void run() {
        System.out.println("Running task");
    }
}
```

⚡ **Follow-up Trap:** "Do lambdas always avoid capturing the outer instance?" — No. If the lambda references `this.someField` or any instance method/field of the enclosing class, it captures `this`.

---

**Q: How would you use Reflection to build a simple dependency injection container?**

```java
public class MiniContainer {
    private final Map<Class<?>, Object> beans = new HashMap<>();

    public <T> void register(Class<T> type) throws Exception {
        Constructor<?> ctor = type.getDeclaredConstructors()[0];
        Class<?>[] paramTypes = ctor.getParameterTypes();

        Object[] args = new Object[paramTypes.length];
        for (int i = 0; i < paramTypes.length; i++) {
            args[i] = beans.get(paramTypes[i]); // resolve dependency
            if (args[i] == null) {
                register(paramTypes[i]); // recursive registration
                args[i] = beans.get(paramTypes[i]);
            }
        }

        T instance = type.cast(ctor.newInstance(args));
        beans.put(type, instance);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Class<T> type) {
        return (T) beans.get(type);
    }
}

// Usage:
MiniContainer container = new MiniContainer();
container.register(UserRepository.class);
container.register(UserService.class); // auto-injects UserRepository
UserService service = container.get(UserService.class);
```

💡 **Real-world Insight:** Spring's `DefaultListableBeanFactory` does exactly this, plus: circular dependency detection, scope management, lazy initialization, proxying, and annotation processing. Understanding the core reflection-based approach demystifies Spring's "magic."

---

**Q: You're using an enum to represent HTTP status codes. The `values()` call is appearing in profiling as a hotspot. Why, and how do you fix it?**

`Enum.values()` creates a **new array clone** on every invocation. In a high-throughput HTTP server, calling `HttpStatus.values()` per request generates massive garbage.

```java
// Problem:
public enum HttpStatus {
    OK(200), NOT_FOUND(404), INTERNAL_ERROR(500);
    private final int code;
    HttpStatus(int code) { this.code = code; }

    // Called per request — allocates a new array every time!
    public static HttpStatus fromCode(int code) {
        for (HttpStatus status : values()) { // values() = new array
            if (status.code == code) return status;
        }
        throw new IllegalArgumentException("Unknown code: " + code);
    }
}

// Fix: Cache values() and use a lookup map
public enum HttpStatus {
    OK(200), NOT_FOUND(404), INTERNAL_ERROR(500);

    private final int code;
    private static final Map<Integer, HttpStatus> LOOKUP =
        Arrays.stream(values())
              .collect(Collectors.toUnmodifiableMap(s -> s.code, s -> s));

    HttpStatus(int code) { this.code = code; }

    public static HttpStatus fromCode(int code) {
        HttpStatus status = LOOKUP.get(code);
        if (status == null) throw new IllegalArgumentException("Unknown: " + code);
        return status;
    }
}
```

⚡ **Follow-up Trap:** "Is the `LOOKUP` map initialized thread-safely?" — Yes. Static initializers run during class loading, which the JVM guarantees is synchronized. The `unmodifiableMap` is also inherently thread-safe for reads.

---

**Q: Explain this generic method signature: `<T extends Comparable<? super T>>`**

This is the **gold standard** bound for sorted/comparable APIs throughout the JDK (e.g., `Collections.sort()`, `TreeSet`).

```java
public static <T extends Comparable<? super T>> void sort(List<T> list) { ... }
```

Breaking it down:
- `T extends Comparable<...>` — `T` must be comparable.
- `Comparable<? super T>` — `T` can be compared to itself OR any supertype.

**Why `? super T` instead of just `T`?**

```java
class Animal implements Comparable<Animal> {
    public int compareTo(Animal o) { return 0; }
}
class Dog extends Animal { } // inherits Comparable<Animal>, NOT Comparable<Dog>

List<Dog> dogs = List.of(new Dog(), new Dog());
Collections.sort(dogs); // Works! Because Dog extends Comparable<? super Dog>
                         // (Dog IS comparable via Animal's compareTo)
```

Without `? super T`, `sort(List<Dog>)` would fail because `Dog` implements `Comparable<Animal>`, not `Comparable<Dog>`.

💡 **Real-world Insight:** Always use `<T extends Comparable<? super T>>` when writing sorted utilities. It's more flexible and matches the JDK convention.

---

**Q: How would you detect method-level annotation presence and build a simple `@Timed` annotation processor using Reflection + Dynamic Proxy?**

```java
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Timed { }

public class TimingProxy implements InvocationHandler {
    private final Object target;

    public TimingProxy(Object target) { this.target = target; }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        // Find the method on the actual target class (proxy's method lacks annotations)
        Method targetMethod = target.getClass().getMethod(method.getName(), method.getParameterTypes());

        if (targetMethod.isAnnotationPresent(Timed.class)) {
            long start = System.nanoTime();
            try {
                return method.invoke(target, args);
            } finally {
                long elapsed = System.nanoTime() - start;
                System.out.printf("%s took %d ms%n", method.getName(), elapsed / 1_000_000);
            }
        }
        return method.invoke(target, args);
    }

    @SuppressWarnings("unchecked")
    public static <T> T create(T target, Class<T> iface) {
        return (T) Proxy.newProxyInstance(
            iface.getClassLoader(),
            new Class<?>[]{ iface },
            new TimingProxy(target)
        );
    }
}
```

⚡ **Follow-up Trap:** "Why check the target class for annotations instead of the proxy's method?" — The proxy class is generated at runtime and has no source annotations. You must reflect on the **real** implementation class.

---

**Q: You see `@SuppressWarnings("unchecked")` everywhere in a codebase. When is it justified vs dangerous?**

**Justified cases:**
```java
// 1. Type-safe by construction — you know the cast is safe
@SuppressWarnings("unchecked")
public <T> T get(Class<T> type) {
    return (T) registry.get(type); // safe if registry maps Class<T> → T
}

// 2. Varargs with generics (PECS-safe usage)
@SafeVarargs // implies @SuppressWarnings("unchecked")
public static <T> List<T> of(T... elements) { ... }
```

**Dangerous / unjustified:**
```java
// Silencing a real type-safety problem
@SuppressWarnings("unchecked")
Map<String, List<Integer>> map = (Map) untypedData; // Could be anything!
```

**Rules of thumb:**
1. Suppress on the **narrowest possible scope** — local variable, not entire method.
2. Add a comment explaining **why** it's safe.
3. Never suppress to silence a warning you don't understand.

---

**Q: Your sealed interface has 5 implementations, and you add a 6th. What happens to existing `switch` expressions?**

```java
public sealed interface Event permits
    Click, Scroll, KeyPress, Hover, Focus { }

// Existing code:
String handle(Event e) {
    return switch (e) {
        case Click c    -> "click";
        case Scroll s   -> "scroll";
        case KeyPress k -> "key";
        case Hover h    -> "hover";
        case Focus f    -> "focus";
        // No default — exhaustive
    };
}
```

When you add `Resize` to the permits list:

```java
public sealed interface Event permits
    Click, Scroll, KeyPress, Hover, Focus, Resize { }
```

**The existing switch expression will NOT compile.** The compiler detects it's no longer exhaustive and forces you to handle the new case. This is the entire point of sealed classes — **compile-time safety** when the type hierarchy changes.

💡 **Real-world Insight:** This is vastly superior to open hierarchies where adding a new subtype silently falls into a `default` case. Sealed types make your code **fail loudly at compile time** rather than silently at runtime.

---

**Q: You're debugging a ClassLoader leak after hot-redeploying a web app. What's happening?**

After redeployment, the old classloader (and all classes it loaded) should be GC'd. But if **any object** loaded by the old classloader is reachable from outside, the entire classloader subtree is retained.

**Common culprits:**
1. **JDBC driver registered in `DriverManager`** — static collection in the bootstrap classloader holds references to the old driver class.
2. **ThreadLocal values** — thread pool threads survive redeployment; their `ThreadLocal` values reference classes from the old classloader.
3. **Logging framework** — `java.util.logging` holds references to handlers loaded by the old classloader.
4. **Shutdown hooks** — registered in the Runtime, pointing to old classloader classes.

**Diagnosis:**
```
jmap -histo:live <pid> | grep "classloader"
// Or use Eclipse MAT → "Duplicate Classes" analysis
```

**Prevention:**
- Use a servlet `contextDestroyed()` listener to deregister drivers, remove `ThreadLocal`s, and cancel timers.
- Modern frameworks like Spring Boot handle this, but standalone WARs on Tomcat are still vulnerable.

⚡ **Follow-up Trap:** "How much memory does a classloader leak waste?" — It retains ALL classes loaded by that classloader, ALL their static fields, AND all objects reachable from those statics. A single leaked driver can hold tens of megabytes.

---

**Q: How do Records interact with serialization, and what's the advantage over regular classes?**

Records have a **superior serialization mechanism** compared to regular classes:

```java
public record User(String name, int age) implements Serializable { }
```

- **No `serialVersionUID` needed** — records use the canonical constructor for deserialization, not field injection.
- **No bypass of constructor** — unlike regular classes where `ObjectInputStream` uses `Unsafe` to create instances without calling constructors, records ALWAYS go through the canonical constructor.
- **Validation preserved** — if your compact constructor has validation, it runs during deserialization too.

```java
public record Email(String value) implements Serializable {
    public Email {
        if (!value.contains("@")) throw new IllegalArgumentException();
    }
}
// Deserialization of invalid data THROWS — unlike regular classes where
// invalid state silently bypasses constructor checks
```

💡 **Real-world Insight:** This makes records immune to the classic serialization attack where malicious byte streams bypass constructor validation. It's a significant security improvement.

---

**Q: Your generic utility method compiles but throws `ClassCastException` at runtime. What happened?**

```java
public class Utils {
    @SuppressWarnings("unchecked")
    public static <T> T unsafeCast(Object obj) {
        return (T) obj; // unchecked cast — erased to (Object)
    }
}

// Usage:
String s = Utils.unsafeCast(42); // ClassCastException!
```

**What happens at the bytecode level:**
1. `(T) obj` is erased to `(Object) obj` — always succeeds.
2. The actual cast to `String` happens at the **call site** where the compiler inserts a `checkcast String` instruction.
3. The exception is thrown at the call site, not inside `unsafeCast()`.

**This is why stack traces for generic `ClassCastException`s point to the caller, not the generic method.** The real problem is the `@SuppressWarnings("unchecked")` hiding the danger.

⚡ **Follow-up Trap:** "How do you make this safe?" — Accept a `Class<T>` parameter and use `clazz.cast(obj)`, which throws a meaningful `ClassCastException` at the right place with a clear message.

---

**Q: Design a type-safe heterogeneous container using generics.**

A container that maps `Class<T>` keys to `T` values, providing compile-time type safety for mixed-type storage:

```java
public class TypeSafeContainer {
    private final Map<Class<?>, Object> map = new HashMap<>();

    public <T> void put(Class<T> type, T value) {
        map.put(type, type.cast(value)); // runtime type check
    }

    public <T> T get(Class<T> type) {
        return type.cast(map.get(type)); // safe downcast
    }
}

// Usage:
TypeSafeContainer container = new TypeSafeContainer();
container.put(String.class, "hello");
container.put(Integer.class, 42);

String s = container.get(String.class); // "hello" — no cast needed
Integer i = container.get(Integer.class); // 42
// container.put(String.class, 42); // COMPILE ERROR
```

This pattern is used in `ChannelOption` in Netty, `TypeLiteral` in Guice, and `AttributeKey` in various frameworks.

💡 **Real-world Insight:** Josh Bloch calls this the **typesafe heterogeneous container** pattern in Effective Java. It leverages the fact that `Class<T>` is parameterized — each key carries its own type information.

---

*End of Chapter 8 — Advanced Java*
