# Chapter 1: Java Basics

> Part of the **Java Backend Interview Preparation Kit**
> Covers JVM internals, memory model, data types, garbage collection, and core language fundamentals.

---

## Theory Q&A

---

### Q1: What happens step by step when you run `java MyApp`?

The OS launches the JVM process. The **Bootstrap ClassLoader** loads core classes from `rt.jar` (or the module system in Java 9+). The **Extension ClassLoader** loads classes from `jre/lib/ext`. The **Application ClassLoader** loads your `MyApp.class` from the classpath. The JVM then verifies bytecode for safety, allocates **Runtime Data Areas** (Heap, Method Area, thread Stacks, PC Registers, Native Method Stacks), and invokes the `public static void main(String[] args)` method. The **Execution Engine** interprets bytecode initially; once a method is called frequently (reaching the compilation threshold, ~10,000 invocations by default), the **JIT compiler** compiles it to native machine code for performance.

⚡ **Follow-up Trap:** *"What if MyApp doesn't have a main method?"* — The JVM throws `java.lang.NoSuchMethodError: main` at runtime, not at compile time (the class compiles fine without main).

---

### Q2: Explain the JVM ClassLoader subsystem and its hierarchy.

Java uses a **delegation model** with three built-in classloaders arranged in a parent-child chain:

| ClassLoader | Loads From | Parent |
|---|---|---|
| **Bootstrap** | `java.base` module / `rt.jar` (core Java classes like `java.lang.*`) | None (native code) |
| **Extension (Platform)** | `jre/lib/ext` or `java.ext.dirs` | Bootstrap |
| **Application (System)** | Classpath (`-cp` or `CLASSPATH`) | Extension |

When a class is requested, the classloader **delegates upward first** before attempting to load itself. This prevents user code from overriding core classes (e.g., you can't write your own `java.lang.String`). This is called the **Parent Delegation Model**. If the parent can't find the class, the child attempts loading.

⚡ **Follow-up Trap:** *"Can you break the parent delegation model?"* — Yes. Frameworks like Tomcat and OSGi use custom classloaders that load classes themselves first (child-first loading) to allow different web apps to use different versions of the same library.

---

### Q3: What are the JVM Runtime Data Areas?

The JVM allocates five key memory regions:

| Area | Scope | Stores |
|---|---|---|
| **Method Area (Metaspace)** | Shared across all threads | Class metadata, static variables, constant pool, method bytecode |
| **Heap** | Shared across all threads | All object instances and arrays |
| **Stack** | Per thread | Stack frames (local variables, operand stack, frame data) |
| **PC Register** | Per thread | Address of the current instruction being executed |
| **Native Method Stack** | Per thread | State for native (C/C++) method calls via JNI |

The Heap and Method Area are shared and thus need synchronization. The Stack, PC Register, and Native Method Stack are thread-private, making them inherently thread-safe.

💡 **Real-world Insight:** In production, you'll mostly tune Heap (`-Xmx`, `-Xms`) and Metaspace (`-XX:MaxMetaspaceSize`). Stack size (`-Xss`) is rarely changed unless you hit `StackOverflowError` from deep recursion.

---

### Q4: What is the difference between JVM, JRE, and JDK?

| Component | Contains | Use Case |
|---|---|---|
| **JVM** | Execution engine, classloaders, runtime data areas | Runs bytecode — it's a specification, not a standalone install |
| **JRE** | JVM + core libraries (`java.lang`, `java.util`, etc.) + deployment tools | Enough to **run** Java applications |
| **JDK** | JRE + development tools (`javac`, `jdb`, `jconsole`, `jvisualvm`, `javadoc`) | Required to **develop and compile** Java applications |

Since Java 11, Oracle no longer ships a separate JRE — you download the full JDK. In containers, you use slim JDK images or `jlink` to create custom minimal runtimes with only the modules your app needs.

⚡ **Follow-up Trap:** *"Can you run a Java app with just the JVM?"* — No. The JVM alone is a spec. You need at minimum the JRE (JVM + libraries). In practice you install the JDK.

---

### Q5: Explain Stack memory vs Heap memory with examples.

**Stack memory** is thread-local. Each thread gets its own stack. It stores **stack frames** — one per method call — containing local variables, method parameters, and return addresses. It follows LIFO order. Memory is automatically reclaimed when a method returns. It's fast because allocation is just a pointer bump.

**Heap memory** is shared across all threads. It stores all **object instances** and arrays. It's managed by the Garbage Collector. Heap is slower to allocate (needs free-list or pointer-bump in TLAB) and requires GC to reclaim.

```java
public void example() {
    int x = 10;              // x stored on STACK
    String name = "Java";    // 'name' reference on STACK, String object on HEAP
    List<Integer> list = new ArrayList<>();  // 'list' ref on STACK, ArrayList object on HEAP
}
// When example() returns, stack frame is popped. 
// Heap objects become eligible for GC if no other references exist.
```

⚡ **Follow-up Trap:** *"Where are static variables stored?"* — In the **Method Area (Metaspace)**, not on the stack or heap. They live for the entire lifetime of the class.

---

### Q6: Why did Java replace PermGen with Metaspace in Java 8?

**PermGen** (Permanent Generation) was a fixed-size region of the heap that stored class metadata, interned strings, and static variables. Its fixed size (`-XX:MaxPermSize`, default ~64-256MB) caused frequent `java.lang.OutOfMemoryError: PermGen space` errors, especially in application servers that load/unload classes dynamically (like Tomcat during redeployments).

**Metaspace** replaced PermGen in Java 8. Key differences:

| Aspect | PermGen | Metaspace |
|---|---|---|
| Location | Part of JVM heap | Native memory (OS-level) |
| Default size | Fixed (64-256MB) | Auto-grows (limited only by OS) |
| Tuning | `-XX:MaxPermSize` | `-XX:MaxMetaspaceSize` |
| String pool | Stored here (pre-Java 7) | Moved to Heap in Java 7 |

Metaspace auto-grows, so you rarely see OOM errors for class metadata. However, in production you should still set `-XX:MaxMetaspaceSize` to prevent runaway classloading from consuming all native memory.

---

### Q7: What are the 8 primitive data types in Java?

| Type | Size | Default | Range |
|---|---|---|---|
| `byte` | 1 byte | 0 | -128 to 127 |
| `short` | 2 bytes | 0 | -32,768 to 32,767 |
| `int` | 4 bytes | 0 | -2³¹ to 2³¹ - 1 |
| `long` | 8 bytes | 0L | -2⁶³ to 2⁶³ - 1 |
| `float` | 4 bytes | 0.0f | ~±3.4 × 10³⁸ |
| `double` | 8 bytes | 0.0d | ~±1.7 × 10³⁰⁸ |
| `char` | 2 bytes | '\u0000' | 0 to 65,535 (Unicode) |
| `boolean` | JVM-specific | false | true / false |

Every primitive has a **wrapper class** (`Integer`, `Double`, etc.) that allows it to be used in collections and generics. Java performs **autoboxing** (primitive → wrapper) and **unboxing** (wrapper → primitive) automatically, but this has performance implications in tight loops.

⚡ **Follow-up Trap:** *"What's the size of boolean?"* — The JVM spec doesn't define it. In practice, HotSpot uses 1 byte for a `boolean` variable and 1 bit in a `boolean[]` array (though the array element still takes 1 byte due to alignment).

---

### Q8: What are autoboxing and unboxing pitfalls?

**Autoboxing** converts primitives to wrapper objects automatically. **Unboxing** does the reverse. The pitfalls:

1. **NullPointerException on unboxing:**
```java
Integer num = null;
int x = num;  // NPE! Unboxing null throws NullPointerException
```

2. **Performance in loops** — autoboxing creates thousands of objects:
```java
Long sum = 0L;
for (int i = 0; i < 1_000_000; i++) {
    sum += i;  // Creates ~1 million Long objects!
}
// Fix: use primitive 'long sum = 0L;'
```

3. **Equality traps** — `==` compares references for wrappers, not values (except cached range). Use `.equals()` for wrapper comparisons.

💡 **Real-world Insight:** In high-performance code (financial systems, game engines), autoboxing in hot paths is a serious issue. Profilers like JFR (Java Flight Recorder) can detect excessive autoboxing allocations.

---

### Q9: Explain "pass by value" in Java. Is Java pass by reference?

Java is **always pass by value**. There is no pass by reference. Period.

- For **primitives**, the value itself is copied. Changes inside the method don't affect the caller.
- For **objects**, the **reference (memory address) is copied**. The method gets a copy of the pointer. It can modify the object through that pointer, but it cannot make the caller's variable point to a different object.

```java
void changeRef(StringBuilder sb) {
    sb.append(" World");     // Modifies the SAME object — caller sees this
    sb = new StringBuilder("New");  // Reassigns local copy — caller does NOT see this
}

StringBuilder s = new StringBuilder("Hello");
changeRef(s);
System.out.println(s);  // "Hello World" — not "New"
```

The confusion arises because people see that object mutations are visible to the caller and assume it's pass by reference. But it's pass by value of the reference — a crucial distinction.

⚡ **Follow-up Trap:** *"Then how does swapping two objects work?"* — It doesn't. You cannot write a generic `swap(a, b)` method in Java that swaps the caller's references, unlike C++ where you can with pointers/references.

---

### Q10: What are GC roots and why are they important?

**GC roots** are the starting points for the garbage collector's reachability analysis. Any object reachable from a GC root is considered **alive** and will not be collected. Objects unreachable from all GC roots are eligible for garbage collection.

The main GC roots are:
- **Local variables** on active thread stacks
- **Static variables** of loaded classes
- **Active threads** themselves
- **JNI references** from native code
- **Synchronized monitors** (objects used in `synchronized` blocks)

The GC performs a **mark phase** starting from these roots, traversing all object references (mark-and-sweep). Anything not marked is swept (collected). This is why setting a reference to `null` can help — it makes the object unreachable from its former root path.

💡 **Real-world Insight:** Memory leaks in Java happen when objects remain reachable but are no longer needed — like static collections that keep growing, or listeners that are never unregistered. Tools like Eclipse MAT help trace GC root paths to find the leak source.

---

### Q11: Explain generational garbage collection.

The JVM Heap is divided into generations based on the observation that most objects die young (the **Generational Hypothesis**):

| Generation | Contents | GC Type |
|---|---|---|
| **Young Gen** | Newly created objects | **Minor GC** (fast, frequent) |
| → Eden Space | Objects first allocated here | Collected on Minor GC |
| → Survivor S0, S1 | Objects that survived 1+ Minor GCs | Copy-collected between S0/S1 |
| **Old Gen (Tenured)** | Long-lived objects (survived ~15 Minor GCs) | **Major/Full GC** (slow, infrequent) |

New objects are allocated in **Eden**. When Eden fills up, a Minor GC runs — surviving objects are copied to a Survivor space. After an object survives enough Minor GCs (controlled by `-XX:MaxTenuringThreshold`, default 15), it's promoted to **Old Gen**. Full GC collects Old Gen and is much slower because it typically needs to scan/compact a larger region.

⚡ **Follow-up Trap:** *"What triggers a Full GC?"* — Old Gen running out of space, explicit `System.gc()` call (which is a hint, not guarantee), Metaspace running out of space, or promotion failure (not enough Old Gen space for promoted objects).

---

### Q12: Compare G1 GC vs ZGC.

| Feature | G1 GC | ZGC |
|---|---|---|
| Default since | Java 9 | Experimental Java 11, production Java 15 |
| Pause target | Configurable (`-XX:MaxGCPauseMillis`, default 200ms) | Sub-millisecond (< 1ms) |
| Heap layout | Region-based (2048 equal regions) | Region-based (small/medium/large) |
| Concurrent | Partially (concurrent marking, but STW for evacuation) | Fully concurrent (marking, relocation, remapping) |
| Heap range | Up to ~32GB efficiently | Up to 16TB |
| Best for | General-purpose, balanced throughput/latency | Ultra-low latency (trading, real-time systems) |
| Compaction | Incremental (per-region) | Concurrent |

G1 is the default GC since Java 9 and works well for most workloads. ZGC is designed for applications that cannot tolerate GC pauses — like financial trading platforms where even 10ms pauses cost real money.

💡 **Real-world Insight:** For most microservices, G1 with default settings is fine. Only switch to ZGC if profiling shows GC pauses are a bottleneck. Use `-Xlog:gc*` (Java 9+) to log GC behavior.

---

### Q13: Explain the `static` keyword — where can it be used?

`static` means the member belongs to the **class**, not to any instance.

| Usage | Behavior |
|---|---|
| **Static variable** | Shared across all instances. One copy in Method Area. |
| **Static method** | Called without an instance. Cannot access `this` or instance members. |
| **Static block** | Runs once when the class is loaded. Used for complex static initialization. |
| **Static nested class** | Doesn't hold a reference to the outer class. Can be instantiated without outer. |

```java
class Counter {
    static int count = 0;          // Shared across all instances
    static { count = loadFromDB(); }  // Runs once at class loading

    static int getCount() { return count; }  // No 'this' access
    
    static class Helper { }       // No implicit outer reference
}
```

⚡ **Follow-up Trap:** *"Can you override a static method?"* — No. Static methods are resolved at **compile time** (static binding). If a subclass defines the same static method, it **hides** (not overrides) the parent's method. Polymorphism doesn't apply.

---

### Q14: Explain the `final` keyword — variable, method, and class.

| Usage | Effect |
|---|---|
| **final variable** | Cannot be reassigned after initialization. Must be initialized exactly once. |
| **final method** | Cannot be overridden by subclasses. |
| **final class** | Cannot be extended. (`String`, `Integer` are final classes.) |
| **final parameter** | Cannot be reassigned within the method body. |

The critical distinction: **final reference ≠ final object**.

```java
final List<String> list = new ArrayList<>();
list.add("Hello");       // ALLOWED — modifying the object
list = new ArrayList<>(); // COMPILE ERROR — reassigning the reference

final int[] arr = {1, 2, 3};
arr[0] = 99;             // ALLOWED — modifying array contents
arr = new int[5];        // COMPILE ERROR — reassigning the reference
```

⚡ **Follow-up Trap:** *"What's 'effectively final'?"* — A variable that is never reassigned after initialization, even without the `final` keyword. Required for use in lambda expressions and anonymous classes (since Java 8). The compiler checks this for you.

---

### Q15: How does JIT compilation work in HotSpot JVM?

The JVM starts by **interpreting** bytecode line by line (slow but immediate startup). The JIT (Just-In-Time) compiler monitors method execution counts. When a method is called frequently (exceeds the **compilation threshold**, ~10,000 invocations for `-server`), it's compiled to **native machine code** and cached.

HotSpot uses **tiered compilation** (default since Java 8):
- **Tier 0:** Interpreter
- **Tiers 1-3:** C1 compiler (client) — fast compilation, light optimizations
- **Tier 4:** C2 compiler (server) — slow compilation, aggressive optimizations (inlining, loop unrolling, escape analysis, dead code elimination)

The compiled code replaces the interpreted version — subsequent calls run the optimized native code directly. This is why Java applications get faster as they "warm up."

💡 **Real-world Insight:** In containerized environments, warm-up time matters. For short-lived serverless functions, JIT warm-up can dominate execution time. That's why GraalVM's **Ahead-of-Time (AOT)** compilation and the CRaC (Coordinated Restore at Checkpoint) project exist — they eliminate warm-up.

---

### Q16: Why is String immutable in Java?

`String` is immutable for three key reasons:

1. **String Pool optimization** — The JVM maintains a pool of unique String literals in heap memory. If Strings were mutable, changing one would affect all references pointing to the same pooled instance.
2. **Security** — Strings are used for class names, file paths, network URLs, and database connection strings. Immutability prevents malicious modification after security checks.
3. **Thread safety** — Immutable objects are inherently thread-safe. No synchronization needed.
4. **Hashcode caching** — `String` caches its `hashCode()` on first call. This is safe only because the value can't change. This makes `String` an ideal `HashMap` key.

```java
String s1 = "Hello";          // Goes to String Pool
String s2 = "Hello";          // Reuses same pool reference
String s3 = new String("Hello");  // Creates NEW object on heap (bypasses pool)

System.out.println(s1 == s2);      // true — same pool reference
System.out.println(s1 == s3);      // false — different objects
System.out.println(s1.equals(s3)); // true — same content
```

⚡ **Follow-up Trap:** *"How many objects are created by `String s = new String("Hello");`?"* — Potentially **two**: one in the String Pool (for the literal `"Hello"` if not already there) and one on the heap (from `new`). If `"Hello"` is already in the pool, then only one (the heap object).

---

### Q17: What is `String.intern()` and when would you use it?

`intern()` returns a canonical representation from the **String Pool**. If the pool already contains a string equal to this String (by `equals()`), that pooled reference is returned. Otherwise, this string is added to the pool and returned.

```java
String s1 = new String("Java");  // Heap object
String s2 = s1.intern();         // Returns pool reference
String s3 = "Java";              // Pool reference

System.out.println(s1 == s2);  // false — heap vs pool
System.out.println(s2 == s3);  // true — both from pool
```

Use `intern()` when you have many duplicate strings created at runtime (e.g., parsing large CSV files with repeated column values). Interning deduplicates them to save heap memory. But beware: before Java 7, the pool was in PermGen (fixed size). Since Java 7, it's in the heap, so it's more flexible. Still, excessive interning can cause GC pressure from maintaining the pool's internal `HashTable`.

---

### Q18: What is escape analysis in JVM?

**Escape analysis** is a JIT optimization that determines whether an object's lifetime is confined to a method or thread. If an object doesn't "escape" the method scope, the JVM can apply optimizations:

1. **Stack allocation** — Allocate the object on the stack instead of the heap. No GC needed.
2. **Lock elision** — Remove synchronization if the object is thread-local.
3. **Scalar replacement** — Break the object into individual fields (scalars) stored in registers/stack.

```java
public int compute() {
    Point p = new Point(3, 4);  // p doesn't escape this method
    return p.x + p.y;
    // JIT can replace this with: return 3 + 4; (scalar replacement)
}
```

This is why creating small, short-lived objects in Java is often virtually free — the JIT eliminates the allocation entirely.

💡 **Real-world Insight:** This is one reason why "avoid creating objects for performance" is outdated advice in modern Java. The JIT is smarter than most manual optimizations.

---

### Q19: What is the difference between `==` and `.equals()`?

`==` compares **references** (memory addresses) for objects and **values** for primitives. `.equals()` compares **logical equality** (content) — but only if the class overrides it.

| Scenario | `==` | `.equals()` |
|---|---|---|
| Primitives (`int`, `char`, etc.) | Compares values | N/A (primitives don't have methods) |
| Objects (default `Object.equals`) | Compares references | Same as `==` (unless overridden) |
| `String`, `Integer`, etc. | Compares references | Compares content (overridden) |

```java
String a = new String("test");
String b = new String("test");
System.out.println(a == b);      // false — different objects
System.out.println(a.equals(b)); // true — same content
```

⚡ **Follow-up Trap:** *"If you override `equals()`, what else must you override?"* — `hashCode()`. The contract: if `a.equals(b)` is true, then `a.hashCode() == b.hashCode()` must be true. Violating this breaks `HashMap`, `HashSet`, and any hash-based collection.

---

### Q20: What is the difference between `StringBuilder` and `StringBuffer`?

| Feature | StringBuilder | StringBuffer |
|---|---|---|
| Thread-safe | No | Yes (all methods `synchronized`) |
| Performance | Faster (no sync overhead) | Slower |
| Introduced | Java 1.5 | Java 1.0 |
| Use when | Single-threaded string building | Multi-threaded (rare in practice) |

In virtually all real-world scenarios, use `StringBuilder`. Multi-threaded string building is an unusual pattern — you'd typically build strings within a single thread and use other concurrency mechanisms for sharing results.

```java
// BAD — creates many intermediate String objects
String result = "";
for (String s : list) {
    result += s;  // Each += creates a new String object
}

// GOOD — single mutable buffer
StringBuilder sb = new StringBuilder();
for (String s : list) {
    sb.append(s);
}
String result = sb.toString();
```

---

### Q21: What are the different types of references in Java?

Java provides four reference types (in `java.lang.ref`) with different GC behaviors:

| Reference Type | GC Behavior | Use Case |
|---|---|---|
| **Strong** (default) | Never collected while reachable | Normal references |
| **Weak** (`WeakReference`) | Collected at next GC cycle | Caches, canonicalized mappings (`WeakHashMap`) |
| **Soft** (`SoftReference`) | Collected only when memory is low | Memory-sensitive caches |
| **Phantom** (`PhantomReference`) | Collected; enqueued in `ReferenceQueue` for cleanup | Resource cleanup, finer control than `finalize()` |

```java
SoftReference<byte[]> cache = new SoftReference<>(new byte[1024 * 1024]);
byte[] data = cache.get();  // May return null if GC reclaimed it
```

💡 **Real-world Insight:** Soft references are commonly used for image caches in Android. `WeakHashMap` is used in frameworks for listener registries — entries are automatically removed when the key is no longer strongly referenced, preventing memory leaks.

---

### Q22: What is the `volatile` keyword?

`volatile` guarantees **visibility** and **ordering** of a variable across threads. When a thread writes to a volatile variable, the change is immediately visible to all other threads. It prevents the JVM from caching the variable in CPU registers or reordering reads/writes around it.

```java
volatile boolean running = true;  // All threads see updates immediately

// Thread 1
running = false;

// Thread 2
while (running) {  // Without volatile, this might loop forever
    // JIT could cache 'running' in a register and never re-read from memory
}
```

`volatile` does **NOT** provide atomicity. `count++` on a volatile variable is still not thread-safe (it's read-modify-write: three operations). For atomic increments, use `AtomicInteger`.

⚡ **Follow-up Trap:** *"Is volatile a substitute for synchronization?"* — Only for simple flag variables (read/write). For compound actions (check-then-act, read-modify-write), you still need `synchronized` or `Atomic*` classes.

---

### Q23: Explain `transient` and `serialVersionUID`.

`transient` marks a field to be **excluded from serialization**. When an object is serialized (converted to byte stream), transient fields are skipped and get default values upon deserialization.

```java
class User implements Serializable {
    private static final long serialVersionUID = 1L;
    String username;
    transient String password;  // Not serialized — security!
}
```

`serialVersionUID` is a version identifier for serialized classes. If you don't declare it, Java auto-generates one from the class structure. If you then change the class (add a field), the auto-generated UID changes and deserialization of old data fails with `InvalidClassException`. Explicitly declaring it gives you control over compatibility.

💡 **Real-world Insight:** In modern Java, serialization is being phased out. Prefer JSON (Jackson/Gson) or Protocol Buffers. Java's built-in serialization has security vulnerabilities (deserialization attacks) and is being deprecated.

---

### Q24: What is the `ClassNotFoundException` vs `NoClassDefFoundError`?

| Aspect | ClassNotFoundException | NoClassDefFoundError |
|---|---|---|
| Type | Checked Exception | Error (unchecked) |
| When | `Class.forName()`, `ClassLoader.loadClass()` — class not on classpath at runtime | Class was present at compile time but missing at runtime |
| Cause | Dynamic class loading failure | Classpath misconfiguration, missing dependency JAR |
| Recovery | Catchable, can fallback | Usually fatal — indicates broken deployment |

```java
// ClassNotFoundException
try {
    Class.forName("com.mysql.cj.jdbc.Driver");  // Driver JAR not in classpath
} catch (ClassNotFoundException e) { ... }

// NoClassDefFoundError — compiled against a library, but JAR missing at runtime
// Compile: javac -cp lib/commons.jar MyApp.java  ← works
// Run:     java MyApp                             ← NoClassDefFoundError (missing JAR)
```

---

### Q25: What is a memory leak in Java and how does it happen?

A memory leak in Java occurs when objects are no longer needed but remain **reachable from GC roots**, preventing garbage collection. Common causes:

1. **Static collections** that grow without bound:
```java
static List<Object> cache = new ArrayList<>();  // Never cleared
```
2. **Unclosed resources** — `InputStream`, `Connection`, `ResultSet` not closed in `finally` or try-with-resources.
3. **Listener/callback registration** without deregistration.
4. **Inner classes** holding implicit references to outer class instances.
5. **ThreadLocal variables** not removed after use (especially in thread pools where threads are reused).

```java
// Memory leak with ThreadLocal in a thread pool
ThreadLocal<byte[]> buffer = new ThreadLocal<>();
executor.submit(() -> {
    buffer.set(new byte[1024 * 1024]);
    // Never calls buffer.remove() → memory leaks as thread is reused
});
```

💡 **Real-world Insight:** Use tools like Eclipse MAT, VisualVM, or `jmap`/`jhat` to analyze heap dumps. Look for the largest retained objects and trace their GC root paths to find the leak.

---

## Scenario-Based Q&A

---

### Scenario 1: Integer Cache Trap

**Q:** What does this code print and why?
```java
Integer a = 127;
Integer b = 127;
System.out.println(a == b);   // ?

Integer c = 128;
Integer d = 128;
System.out.println(c == d);   // ?
```

**A:** It prints `true` then `false`. Java caches `Integer` objects for values **-128 to 127** (the `IntegerCache`). When you autobox `127`, both `a` and `b` point to the same cached object, so `==` returns true. For `128`, no caching occurs — two different `Integer` objects are created on the heap, so `==` (reference comparison) returns false. This is why you should **always use `.equals()`** for wrapper type comparison. The cache range can be extended with `-XX:AutoBoxCacheMax=<size>`, but relying on this is fragile and non-portable.

⚡ **Follow-up Trap:** *"Does this apply to other wrappers?"* — `Byte`, `Short`, `Integer`, `Long` cache -128 to 127. `Character` caches 0 to 127. `Boolean` caches `TRUE` and `FALSE`. `Float` and `Double` do **not** cache any values.

---

### Scenario 2: String Memory Explosion

**Q:** Your app creates 10,000 Strings in a loop with `new String("text")`. What's the memory impact vs using literals?

```java
// Version A
for (int i = 0; i < 10_000; i++) {
    String s = new String("text");  // 10,000 heap objects + 1 pool entry
}

// Version B
for (int i = 0; i < 10_000; i++) {
    String s = "text";  // 1 pool entry, all references point to it
}
```

**A:** Version A creates **10,001 objects**: 10,000 on the heap (from `new`) plus 1 in the String Pool (the literal `"text"`). Each heap String is ~56 bytes (object header + char array reference + hash + coder), totaling ~560KB of wasted memory that needs GC. Version B creates **1 object** in the String Pool; all 10,000 references point to the same instance. In real applications parsing large files, this difference can mean hundreds of MB. Use literals when possible, or `intern()` for runtime-generated strings with high duplication rates.

---

### Scenario 3: Full GC Pauses in Production

**Q:** Your application has frequent Full GC pauses of 3+ seconds. How would you diagnose and fix?

**A:** Step-by-step approach:

1. **Enable GC logging:** `-Xlog:gc*:file=gc.log:time,uptime,level,tags` (Java 9+). This shows pause times, heap usage before/after, GC cause.
2. **Analyze the logs:** Look for promotion failures, allocation failures, and how often Old Gen fills up. Tools: GCViewer, GCEasy.io.
3. **Take a heap dump** during the issue: `jmap -dump:live,format=b,file=heap.hprof <pid>`. Analyze with Eclipse MAT to find memory leaks or oversized caches.
4. **Common fixes:**
   - Increase heap (`-Xmx`) if the application genuinely needs more memory.
   - Fix memory leaks (static caches, unclosed resources, listener leaks).
   - Switch to **G1 GC** (`-XX:+UseG1GC`) with `-XX:MaxGCPauseMillis=200` for predictable pauses.
   - Switch to **ZGC** (`-XX:+UseZGC`) for sub-millisecond pauses (Java 15+).
   - Tune Young Gen size — if too small, objects get promoted to Old Gen prematurely.

💡 **Real-world Insight:** The #1 cause of Full GC in production is usually a memory leak causing Old Gen to fill. Fix the leak first before tuning GC parameters.

---

### Scenario 4: Pass by Value Confusion

**Q:** A developer passes an `ArrayList` to a method and the method adds elements. The caller sees the changes. But passing an `int` and incrementing it doesn't show changes. They say Java is inconsistent. Explain.

**A:** Java is perfectly consistent — it's **always pass by value**. The difference is *what* is being copied:

```java
void addItem(List<String> list) {
    list.add("new");  // Modifies the SAME object — caller sees it
}

void increment(int x) {
    x++;  // Modifies the LOCAL copy — caller doesn't see it
}
```

For the `int`, the **value 5** is copied. Changing the copy has no effect on the original. For the `ArrayList`, the **reference (memory address)** is copied. Both the caller and the method have references pointing to the **same object** on the heap. So modifications through either reference are visible. But if the method did `list = new ArrayList<>()`, the caller would NOT see that — because reassigning the local reference doesn't affect the caller's reference.

---

### Scenario 5: Container Memory Configuration

**Q:** Your microservice runs on a container with 512MB RAM. How do you configure JVM memory?

**A:** Key considerations for containerized JVMs:

```bash
java -XX:+UseContainerSupport \       # Enabled by default since Java 10
     -XX:MaxRAMPercentage=75.0 \      # Use 75% of container memory for heap
     -XX:InitialRAMPercentage=50.0 \  # Start with 50%
     -XX:+UseG1GC \                   # Best general-purpose GC
     -jar app.jar
```

**Why 75% and not higher?** The JVM needs non-heap memory too: Metaspace (~50-100MB), thread stacks (1MB * thread count), direct byte buffers, JIT code cache, GC overhead, and native memory. Setting `-Xmx` to 512MB on a 512MB container guarantees OOM kills by the container runtime.

Before Java 10, the JVM didn't detect container memory limits — it saw the host's total RAM and would try to allocate based on that, causing immediate OOM kills. Always use Java 11+ in containers.

⚡ **Follow-up Trap:** *"What if the container is killed but no OutOfMemoryError is logged?"* — This is the dreaded **OOM Kill by the container runtime** (not the JVM). Check `dmesg` or Kubernetes events. The JVM exceeded the container's cgroup memory limit with native memory. Set `-XX:MaxRAMPercentage` lower or increase container memory.

---

### Scenario 6: StackOverflowError

**Q:** A recursive method throws `StackOverflowError`. What's happening and how do you fix it?

```java
int factorial(int n) {
    return n * factorial(n - 1);  // Missing base case!
}
```

**A:** Each method call creates a new **stack frame** on the thread's stack. Without a base case (`if (n <= 1) return 1`), recursion never terminates and the stack grows until it exceeds its limit (default ~512KB-1MB, configurable with `-Xss`). The fix is ALWAYS to add a proper base case, not to increase stack size (that just delays the error). For deep legitimate recursion, convert to an iterative approach using an explicit stack data structure. Note: Java does **not** support tail-call optimization (unlike Kotlin/Scala), so even well-structured recursion can overflow on large inputs.

---

### Scenario 7: Immutable String Surprise

**Q:** A junior developer writes this and expects `s` to be `"HELLO"`:
```java
String s = "hello";
s.toUpperCase();
System.out.println(s);  // Prints "hello" — why?
```

**A:** `String` is **immutable**. `toUpperCase()` doesn't modify `s` — it returns a **new** String. The original `s` still points to `"hello"`. The fix: `s = s.toUpperCase();`. This is a classic beginner mistake. Every String method that appears to modify the string (`replace`, `trim`, `concat`, `substring`) actually returns a new String object. This immutability is by design for thread safety, String Pool integrity, and security.

---

### Scenario 8: Static Initialization Order

**Q:** What does this print?
```java
class Init {
    static int x = getValue();
    static int y = 10;
    
    static int getValue() { return y; }
    
    public static void main(String[] args) {
        System.out.println(x + " " + y);
    }
}
```

**A:** It prints `0 10`. Static fields are initialized in **declaration order**, top to bottom. When `x = getValue()` executes, `getValue()` returns `y`, but `y` hasn't been initialized yet — it still has its default value `0`. Then `y` is assigned `10`. This is a gotcha with static initialization order dependencies. The fix: declare `y` before `x`, or avoid circular dependencies in static initializers.

⚡ **Follow-up Trap:** *"When exactly do static blocks and fields run?"* — When the class is **first loaded** (first access to a static member, first instantiation, reflection via `Class.forName()`). Not at JVM startup.

---

### Scenario 9: Final Doesn't Mean Immutable

**Q:** Is this code safe for multithreading?
```java
final Map<String, String> config = new HashMap<>();
config.put("key", "value");  // Thread 1
config.get("key");           // Thread 2
```

**A:** **No.** `final` prevents reassigning the `config` reference, but does NOT make the `HashMap` thread-safe. Two threads concurrently reading and writing a `HashMap` can cause infinite loops (in old implementations), lost updates, or corrupted data. The fix: use `ConcurrentHashMap`, `Collections.synchronizedMap()`, or make the map unmodifiable after initialization with `Collections.unmodifiableMap()` or `Map.of()`.

---

### Scenario 10: The Billion-Dollar NullPointerException

**Q:** A method returns `null` sometimes. How do you design your code to handle this safely?

**A:** Modern Java offers several strategies:

```java
// 1. Optional (Java 8+) — best for return types
public Optional<User> findUser(String id) {
    User user = db.query(id);
    return Optional.ofNullable(user);
}
// Caller:
findUser("123").ifPresent(user -> process(user));
String name = findUser("123").map(User::getName).orElse("Unknown");

// 2. Objects.requireNonNull — fail fast at method entry
public void save(User user) {
    Objects.requireNonNull(user, "User cannot be null");
    // ... proceed safely
}

// 3. Null Object pattern — return a safe default
public List<Order> getOrders() {
    return orders != null ? orders : Collections.emptyList();
}
```

Never return `null` from methods that return collections — return an empty collection instead. Use `Optional` for values that might be absent. Use `requireNonNull` to catch null inputs early with clear messages.

---

### Scenario 11: Thread Stack Explosion

**Q:** Your application creates 2,000 threads and crashes with `OutOfMemoryError: unable to create new native thread`. The heap has plenty of space. Why?

**A:** Each thread gets its own **stack** (default 1MB via `-Xss`). 2,000 threads × 1MB = **~2GB** of stack memory alone, on top of heap, Metaspace, and other native memory. The OS has a limit on total process memory and thread count (`ulimit -u`). Fix options: reduce thread count using a thread pool (`ExecutorService` with bounded pool), reduce stack size (`-Xss256k` if no deep recursion), or use virtual threads (Java 21) which are lightweight and don't require OS-level thread stacks.

💡 **Real-world Insight:** This is common in applications that create a new thread per request. Always use thread pools. Virtual threads in Java 21 are a game-changer — you can create millions of them.

---

### Scenario 12: Double Precision Surprise

**Q:** What does `0.1 + 0.2 == 0.3` return in Java?

```java
System.out.println(0.1 + 0.2 == 0.3);  // false!
System.out.println(0.1 + 0.2);          // 0.30000000000000004
```

**A:** `false`. IEEE 754 floating-point arithmetic cannot represent 0.1 and 0.2 exactly in binary, so the sum is approximately `0.30000000000000004`. For money or any exact decimal arithmetic, use **`BigDecimal`**:

```java
BigDecimal a = new BigDecimal("0.1");  // Use String constructor!
BigDecimal b = new BigDecimal("0.2");
BigDecimal sum = a.add(b);
System.out.println(sum.compareTo(new BigDecimal("0.3")) == 0);  // true
```

⚡ **Follow-up Trap:** *"Why use `new BigDecimal("0.1")` instead of `new BigDecimal(0.1)`?"* — `new BigDecimal(0.1)` creates a BigDecimal with the exact value of the `double` 0.1, which is `0.1000000000000000055511151231257827021181583404541015625`. The String constructor parses exactly what you write.

---

### Scenario 13: ClassCastException with Generics

**Q:** This compiles fine but throws `ClassCastException` at runtime. Why?
```java
List list = new ArrayList();
list.add("hello");
list.add(123);
Integer num = (Integer) list.get(0);  // ClassCastException!
```

**A:** Using **raw types** (`List` without `<T>`) bypasses compile-time type checking. The compiler doesn't know what types are in the list, so the cast to `Integer` compiles. At runtime, `list.get(0)` returns a `String`, and casting it to `Integer` fails. This is exactly why generics exist — use `List<String>` or `List<Integer>` to catch this at compile time. Raw types exist only for backward compatibility with pre-Java-5 code.

---

### Scenario 14: Metaspace OutOfMemoryError

**Q:** Your application server throws `OutOfMemoryError: Metaspace`. What's happening?

**A:** Metaspace stores class metadata. This error means too many classes are being loaded. Common causes:

1. **Hot redeployments** in app servers (Tomcat/Jetty) — old classes from previous deployments aren't unloaded because classloaders are leaked.
2. **Dynamic proxy/bytecode generation** — frameworks like Hibernate, Spring AOP, and CGLIB generate classes at runtime.
3. **Groovy/scripting engines** that compile scripts to classes on each evaluation.

Fix: Set `-XX:MaxMetaspaceSize=256m` to fail fast and expose the leak. Use `-verbose:class` to see which classes are being loaded. For app server redeployments, restart the JVM instead of hot-redeploying. Analyze with `jcmd <pid> GC.class_stats`.

---

### Scenario 15: finally vs return

**Q:** What does this method return?
```java
int test() {
    try {
        return 1;
    } finally {
        return 2;
    }
}
```

**A:** It returns **2**. The `finally` block always executes — even when `return` is in the `try` block. A `return` in `finally` overrides the `try` block's return value. This is why you should **never put a return statement in a finally block** — it silently swallows exceptions too. If the `try` block throws an exception, the `finally` return will suppress it entirely. Most linters and IDEs warn about this pattern.

---

### Scenario 16: Enum Singleton Pattern

**Q:** Why is `enum` considered the best way to implement a singleton in Java?

```java
public enum DatabaseConnection {
    INSTANCE;
    
    private final Connection conn;
    
    DatabaseConnection() {
        conn = createConnection();
    }
    
    public Connection getConnection() { return conn; }
}
// Usage: DatabaseConnection.INSTANCE.getConnection();
```

**A:** Enum singletons solve all the problems other approaches have: (1) **Thread safety** — the JVM guarantees enum instances are created exactly once, during class loading, which is thread-safe. (2) **Serialization safety** — `enum` deserialization returns the existing instance, unlike classes where deserialization creates a new object (breaking singleton). (3) **Reflection safety** — you cannot create enum instances via reflection; the JVM prevents it. The double-checked locking, static holder, and eager initialization patterns all have edge cases that enums handle automatically.

---

### Scenario 17: String Concatenation in a Loop

**Q:** A code review shows a loop with `+=` on strings processed 100,000 times per second. What's the performance impact?

```java
String result = "";
for (String item : items) {
    result += item;  // How bad is this?
}
```

**A:** Before Java 9, each `+=` creates a **new StringBuilder**, appends, and calls `toString()` — creating 2 objects per iteration. For 1,000 items, that's ~2,000 temporary objects for GC. Since Java 9, the compiler uses `invokedynamic`-based `StringConcatFactory` which is smarter, but in a loop it still creates intermediate strings. The fix is always `StringBuilder` for loops:

```java
StringBuilder sb = new StringBuilder(items.size() * avgLength);  // Pre-size!
for (String item : items) {
    sb.append(item);
}
String result = sb.toString();  // One final String
```

Pre-sizing the StringBuilder avoids internal array resizing and copying.

---

### Scenario 18: Classloader Leak in Web Apps

**Q:** After redeploying your web app on Tomcat 5 times, the server crashes with `OutOfMemoryError: Metaspace`. The app works fine on first deployment. Why?

**A:** Each web app deployment gets its own classloader. On redeployment, Tomcat creates a **new classloader** and tries to GC the old one. But if any thread, static field, JDBC driver, shutdown hook, or ThreadLocal still references a class from the old classloader, the **entire old classloader and all its classes** cannot be garbage collected. After 5 deployments, you have 5 copies of all your classes in Metaspace.

Common leak causes: JDBC drivers registered in `DriverManager` (static), ThreadLocal values referencing app classes, background threads started by the app, and logging frameworks storing app references. Fix: properly clean up in `ServletContextListener.contextDestroyed()`, or simply **restart Tomcat** instead of hot-redeploying in production.

---

### Scenario 19: Comparing Enums

**Q:** Should you use `==` or `.equals()` to compare enums?

```java
enum Status { ACTIVE, INACTIVE }
Status s = Status.ACTIVE;
System.out.println(s == Status.ACTIVE);      // true
System.out.println(s.equals(Status.ACTIVE)); // true
```

**A:** Both work, but `==` is **preferred** for enums. Enum values are guaranteed to be singletons — there's exactly one instance of each constant. So `==` (reference comparison) is safe and correct. Advantages of `==`: it's null-safe (`null == Status.ACTIVE` returns `false`, while `null.equals(...)` throws NPE), it's faster (no method call), and it's a compile-time error if you compare incompatible enum types.

---

### Scenario 20: JVM Crash vs Application Error

**Q:** Your Java application suddenly terminates with no exception in logs. An `hs_err_pid*.log` file is created. What happened?

**A:** The **JVM itself crashed** — this is a JVM bug or native code issue, not a Java exception. The `hs_err_pid*.log` file contains the crash dump. Key sections to examine:

1. **Signal info** — `SIGSEGV` (segfault) or `SIGBUS` usually indicates JNI/native code bugs.
2. **Thread that crashed** — often a JIT compiler thread or native method call.
3. **Stack trace** — shows C/C++ frames if the crash is in native code.
4. **JVM version** — check if it's a known bug, search the JDK bug database.

Common causes: buggy JNI code, JVM bugs (rare but real), native memory corruption from third-party libraries, hardware issues (bad RAM). Actions: update to latest JDK patch version, test without JNI libraries, check if `-XX:-TieredCompilation` avoids the crash (indicates JIT compiler bug), report to JDK bug tracker with the crash log.

💡 **Real-world Insight:** `hs_err_pid` crashes are rare but terrifying. Unlike `OutOfMemoryError` or exceptions, there's nothing your Java code can do to catch or handle them. Keep your JDK updated and avoid unnecessary JNI.

---

> **Next Chapter:** [02-OOP-Concepts.md](02-OOP-Concepts.md) — Inheritance, Polymorphism, Abstraction, SOLID Principles
