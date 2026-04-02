# Chapter 14: Java 8+ & Functional Programming

> *"Java 8 was the biggest shift in Java's history — lambdas, streams, and Optional changed how we write code. Interviewers expect you to not just know the syntax, but understand when functional style helps and when it hurts."*

---

## Part 1: Theory Q&A

---

### Q1. What is a lambda expression? How does it relate to functional interfaces?

**Answer:**

A lambda is an anonymous function — a concise way to represent a single-method interface implementation.

```java
// Before Java 8 — anonymous inner class
Comparator<String> comp = new Comparator<String>() {
    @Override
    public int compare(String a, String b) {
        return a.length() - b.length();
    }
};

// Java 8 lambda — same thing, less ceremony
Comparator<String> comp = (a, b) -> a.length() - b.length();
```

**Lambda syntax forms:**

| Form | Syntax | Example |
|---|---|---|
| No params | `() -> expression` | `() -> System.out.println("Hello")` |
| One param | `x -> expression` | `x -> x * 2` |
| Multiple params | `(x, y) -> expression` | `(x, y) -> x + y` |
| Block body | `(x) -> { statements; return value; }` | `(x) -> { log(x); return x * 2; }` |
| Typed params | `(int x, int y) -> x + y` | When compiler can't infer types |

**Key relationship:** A lambda can ONLY be assigned to a **functional interface** — an interface with exactly one abstract method (SAM — Single Abstract Method).

```java
@FunctionalInterface
public interface Predicate<T> {
    boolean test(T t);  // single abstract method
    // can have default and static methods
}

Predicate<String> isLong = s -> s.length() > 10;
boolean result = isLong.test("Hello World!"); // true
```

**Follow-up trap:** *"Can a lambda access local variables from the enclosing scope?"*
Yes, but only if the variable is **effectively final** (assigned once, never reassigned). The lambda captures the value, not the reference. This is because lambdas may outlive the method frame (e.g., passed to another thread).

```java
int threshold = 10; // effectively final
Predicate<Integer> isAbove = n -> n > threshold; // ✓

int threshold = 10;
threshold = 20; // now modified
Predicate<Integer> isAbove = n -> n > threshold; // ✗ COMPILE ERROR
```

---

### Q2. What is `@FunctionalInterface`? Is it required?

**Answer:**

`@FunctionalInterface` is an **informational annotation** that tells the compiler to enforce the single-abstract-method constraint.

```java
@FunctionalInterface
public interface Transformer<T, R> {
    R transform(T input);

    // These are allowed:
    default R transformOrDefault(T input, R defaultValue) {
        return input != null ? transform(input) : defaultValue;
    }
    static void log(String msg) { System.out.println(msg); }

    // This would cause a COMPILE ERROR — two abstract methods:
    // R anotherMethod(T input);
}
```

**Is it required?** No. Any interface with one abstract method works as a lambda target, with or without the annotation. But using it is strongly recommended because:
1. Compiler catches accidental addition of a second abstract method
2. Documents intent — "this interface is meant for lambdas"
3. Generates a clear error message

**What counts as SAM?**

| Method Type | Counts as Abstract? |
|---|---|
| Abstract method | Yes |
| `default` method | No |
| `static` method | No |
| Methods from `Object` (`equals`, `hashCode`, `toString`) | **No** (every class inherits them) |

```java
@FunctionalInterface
public interface Comparator<T> {
    int compare(T o1, T o2);         // THE abstract method
    boolean equals(Object obj);      // from Object — doesn't count
    // Still a valid functional interface!
}
```

**Follow-up trap:** *"Can an abstract class with one abstract method be a lambda target?"*
No. Lambdas only work with interfaces. Abstract classes require `new AbstractClass() { ... }` syntax, even if they have a single abstract method.

---

### Q3. Explain the built-in functional interfaces in `java.util.function`.

**Answer:**

| Interface | Method | Input → Output | Use Case |
|---|---|---|---|
| `Predicate<T>` | `test(T)` → `boolean` | T → boolean | Filtering, conditions |
| `Function<T,R>` | `apply(T)` → `R` | T → R | Transformation, mapping |
| `Consumer<T>` | `accept(T)` → `void` | T → void | Side effects (logging, saving) |
| `Supplier<T>` | `get()` → `T` | () → T | Lazy creation, factory |
| `UnaryOperator<T>` | `apply(T)` → `T` | T → T | Transform, same type in and out |
| `BinaryOperator<T>` | `apply(T,T)` → `T` | (T,T) → T | Reduction (sum, max) |
| `BiFunction<T,U,R>` | `apply(T,U)` → `R` | (T,U) → R | Two-arg transformation |
| `BiPredicate<T,U>` | `test(T,U)` → `boolean` | (T,U) → boolean | Two-arg condition |
| `BiConsumer<T,U>` | `accept(T,U)` → `void` | (T,U) → void | Two-arg side effect |

```java
// Predicate — filter employees earning above 100K
Predicate<Employee> highEarner = e -> e.getSalary() > 100_000;
List<Employee> result = employees.stream().filter(highEarner).toList();

// Function — extract name from employee
Function<Employee, String> getName = Employee::getName;
List<String> names = employees.stream().map(getName).toList();

// Consumer — print each employee
Consumer<Employee> printer = e -> System.out.println(e.getName());
employees.forEach(printer);

// Supplier — lazy initialization
Supplier<Connection> connSupplier = () -> dataSource.getConnection();

// Chaining Predicates
Predicate<Employee> seniorHighEarner =
    highEarner.and(e -> e.getYearsOfExp() > 10);

// Chaining Functions
Function<String, String> trimAndLower =
    ((Function<String, String>) String::trim).andThen(String::toLowerCase);
```

**Primitive specializations** (avoid autoboxing overhead):

| Generic | int | long | double |
|---|---|---|---|
| `Predicate<T>` | `IntPredicate` | `LongPredicate` | `DoublePredicate` |
| `Function<T,R>` | `IntFunction<R>` | `LongFunction<R>` | `DoubleFunction<R>` |
| `Consumer<T>` | `IntConsumer` | `LongConsumer` | `DoubleConsumer` |
| `Supplier<T>` | `IntSupplier` | `LongSupplier` | `DoubleSupplier` |

```java
IntPredicate isEven = n -> n % 2 == 0; // no boxing!
IntStream.range(0, 100).filter(isEven).sum();
```

---

### Q4. Explain method references. What forms exist?

**Answer:**

Method references are shorthand for lambdas that call a single existing method.

| Type | Syntax | Lambda Equivalent | Example |
|---|---|---|---|
| Static method | `Class::staticMethod` | `x -> Class.staticMethod(x)` | `Integer::parseInt` |
| Instance method (bound) | `instance::method` | `x -> instance.method(x)` | `System.out::println` |
| Instance method (unbound) | `Class::method` | `(obj, args) -> obj.method(args)` | `String::length` |
| Constructor | `Class::new` | `x -> new Class(x)` | `ArrayList::new` |

```java
// Static method reference
Function<String, Integer> parse = Integer::parseInt;
// equivalent: s -> Integer.parseInt(s)

// Bound instance method
String prefix = "Hello";
Predicate<String> startsWith = prefix::startsWith;
// equivalent: s -> prefix.startsWith(s)

// Unbound instance method — first param becomes the receiver
Function<String, Integer> len = String::length;
// equivalent: s -> s.length()

// More complex unbound:
BiPredicate<String, String> contains = String::contains;
// equivalent: (s, sub) -> s.contains(sub)

// Constructor reference
Supplier<List<String>> listFactory = ArrayList::new;
Function<Integer, int[]> arrayFactory = int[]::new;
```

**Follow-up trap:** *"What's the difference between `String::length` and `str::length`?"*
- `String::length` — unbound. Needs a `String` instance as input: `Function<String, Integer>`
- `str::length` — bound to a specific instance. Takes no input: `Supplier<Integer>`

```java
String str = "hello";
Supplier<Integer> bound = str::length;   // () -> str.length() = 5
Function<String, Integer> unbound = String::length;  // s -> s.length()
```

---

### Q5. What is the Stream API? Explain intermediate vs terminal operations.

**Answer:**

A Stream is a **lazy, one-time-use pipeline** for processing sequences of elements.

```
Source → [Intermediate ops...] → Terminal op → Result
  │         (lazy, chained)      (triggers execution)
  │
  ├── Collection.stream()
  ├── Arrays.stream()
  ├── Stream.of()
  ├── IntStream.range()
  └── Files.lines()
```

**Intermediate operations** (return a new Stream, lazy — nothing happens until terminal):

| Operation | Purpose | Example |
|---|---|---|
| `filter(Predicate)` | Keep matching elements | `.filter(e -> e.age > 30)` |
| `map(Function)` | Transform each element | `.map(Employee::getName)` |
| `flatMap(Function)` | Flatten nested streams | `.flatMap(order -> order.getItems().stream())` |
| `sorted()` / `sorted(Comparator)` | Sort elements | `.sorted(Comparator.comparing(Employee::getSalary))` |
| `distinct()` | Remove duplicates | `.distinct()` |
| `peek(Consumer)` | Debug/observe (side effect) | `.peek(System.out::println)` |
| `limit(n)` | Take first n elements | `.limit(10)` |
| `skip(n)` | Skip first n elements | `.skip(5)` |

**Terminal operations** (trigger pipeline execution, produce result or side effect):

| Operation | Returns | Purpose |
|---|---|---|
| `collect(Collector)` | Collection/value | Accumulate into list, map, etc. |
| `forEach(Consumer)` | void | Execute action for each element |
| `reduce(BinaryOperator)` | `Optional<T>` | Combine elements into one |
| `count()` | long | Count elements |
| `toList()` | `List<T>` (Java 16+) | Collect to unmodifiable list |
| `findFirst()` / `findAny()` | `Optional<T>` | Get an element |
| `anyMatch` / `allMatch` / `noneMatch` | boolean | Test a condition |
| `min(Comparator)` / `max(Comparator)` | `Optional<T>` | Find extremes |
| `toArray()` | `T[]` | Convert to array |

```java
// Complete pipeline
List<String> seniorNames = employees.stream()
    .filter(e -> e.getYearsOfExp() > 10)       // intermediate
    .sorted(Comparator.comparing(Employee::getSalary).reversed()) // intermediate
    .map(Employee::getName)                      // intermediate
    .limit(5)                                    // intermediate
    .collect(Collectors.toList());               // TERMINAL — triggers execution
```

**Key properties:**
1. **Lazy** — intermediate ops are not executed until a terminal op is called
2. **Single-use** — a stream cannot be reused after a terminal operation
3. **Potentially short-circuiting** — `findFirst()`, `limit()` stop early

```java
Stream<String> stream = list.stream();
stream.forEach(System.out::println);
stream.forEach(System.out::println); // IllegalStateException — stream already consumed!
```

**Follow-up trap:** *"Does `peek()` always execute?"*
No! `peek()` is lazy. If the pipeline is short-circuited (e.g., `findFirst()` finds an element early), remaining `peek()` calls won't execute.

---

### Q6. Explain `map`, `filter`, `reduce`, and `flatMap` with examples.

**Answer:**

**filter — keep elements that match a condition:**
```java
List<Integer> evens = numbers.stream()
    .filter(n -> n % 2 == 0)
    .toList();
// [1,2,3,4,5,6] → [2,4,6]
```

**map — transform each element:**
```java
List<String> upperNames = names.stream()
    .map(String::toUpperCase)
    .toList();
// ["alice","bob"] → ["ALICE","BOB"]
```

**flatMap — flatten nested structures:**
```java
// Each order has a list of items
List<OrderItem> allItems = orders.stream()
    .flatMap(order -> order.getItems().stream())  // Stream<List<Item>> → Stream<Item>
    .toList();

// Also useful for Optional chaining:
Optional<String> city = user.map(User::getAddress)
    .flatMap(addr -> Optional.ofNullable(addr.getCity()));
```

**reduce — combine all elements into one:**
```java
// Sum
int total = numbers.stream().reduce(0, Integer::sum);
// 0 + 1 + 2 + 3 + 4 + 5 = 15

// Without identity (returns Optional)
Optional<Integer> max = numbers.stream().reduce(Integer::max);

// String concatenation (prefer Collectors.joining for this)
String combined = words.stream().reduce("", (a, b) -> a + " " + b);
```

**How reduce works internally:**
```
reduce(0, Integer::sum) on [1, 2, 3, 4]:

Step 1: accumulator = 0 + 1 = 1
Step 2: accumulator = 1 + 2 = 3
Step 3: accumulator = 3 + 3 = 6
Step 4: accumulator = 6 + 4 = 10
```

**Follow-up trap:** *"What's the difference between `map` and `flatMap`?"*
- `map` applies a function to each element: `Stream<T>` → `Stream<R>` (1-to-1)
- `flatMap` applies a function that returns a stream, then flattens: `Stream<T>` → `Stream<Stream<R>>` → `Stream<R>` (1-to-many, unwrapped)

```java
// map produces Stream<Stream<String>>
orders.stream().map(o -> o.getItems().stream())   // Stream<Stream<Item>> ← nested!

// flatMap produces Stream<String>
orders.stream().flatMap(o -> o.getItems().stream()) // Stream<Item> ← flattened!
```

---

### Q7. Explain key Collectors. When do you use each?

**Answer:**

| Collector | Output | Example |
|---|---|---|
| `toList()` | `List<T>` | Collect stream to list |
| `toSet()` | `Set<T>` | Collect to set (removes duplicates) |
| `toMap(keyFn, valueFn)` | `Map<K,V>` | Convert to map |
| `groupingBy(classifier)` | `Map<K, List<V>>` | Group by a property |
| `partitioningBy(predicate)` | `Map<Boolean, List<V>>` | Split into two groups |
| `joining(delimiter)` | `String` | Concatenate strings |
| `counting()` | `Long` | Count elements |
| `summarizingInt/Long/Double` | `XxxSummaryStatistics` | count, sum, min, max, avg |
| `toUnmodifiableList()` | Immutable `List<T>` | Immutable collection |

```java
// toMap — employee ID to employee
Map<Long, Employee> byId = employees.stream()
    .collect(Collectors.toMap(Employee::getId, Function.identity()));

// toMap with merge function (handle duplicate keys)
Map<String, Employee> byName = employees.stream()
    .collect(Collectors.toMap(
        Employee::getName,
        Function.identity(),
        (existing, replacement) -> existing  // keep first on conflict
    ));

// groupingBy — group employees by department
Map<Department, List<Employee>> byDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment));

// groupingBy with downstream collector
Map<Department, Long> countByDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()));

Map<Department, Double> avgSalaryByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.averagingDouble(Employee::getSalary)
    ));

// partitioningBy — split into two groups
Map<Boolean, List<Employee>> partitioned = employees.stream()
    .collect(Collectors.partitioningBy(e -> e.getSalary() > 100_000));
List<Employee> highEarners = partitioned.get(true);
List<Employee> others = partitioned.get(false);

// joining — concatenate strings
String names = employees.stream()
    .map(Employee::getName)
    .collect(Collectors.joining(", ", "[", "]"));
// "[Alice, Bob, Charlie]"
```

**Follow-up trap:** *"What happens if `toMap` encounters duplicate keys?"*
`IllegalStateException: Duplicate key`. You MUST provide a merge function if duplicates are possible — this is a common production bug.

---

### Q8. Explain `Optional`. How should and shouldn't you use it?

**Answer:**

`Optional<T>` is a container that may or may not hold a non-null value. It forces explicit handling of absent values instead of returning `null`.

**Creation:**
```java
Optional<String> full = Optional.of("hello");        // value must be non-null
Optional<String> maybe = Optional.ofNullable(name);  // accepts null
Optional<String> empty = Optional.empty();            // explicitly empty
```

**Usage (DO — functional chaining):**
```java
// Transform
String upper = optional.map(String::toUpperCase).orElse("DEFAULT");

// Nested Optional — use flatMap
Optional<String> city = user
    .flatMap(User::getAddress)    // User → Optional<Address>
    .flatMap(Address::getCity);   // Address → Optional<String>

// Conditional action
optional.ifPresent(System.out::println);
optional.ifPresentOrElse(
    val -> process(val),
    () -> handleMissing()
);

// Provide defaults
String name = optional.orElse("Unknown");
String name = optional.orElseGet(() -> expensiveComputation()); // lazy
String name = optional.orElseThrow(() -> new NotFoundException("User not found"));

// Filter
optional.filter(s -> s.length() > 5).ifPresent(System.out::println);

// Stream integration (Java 9+)
optional.stream()  // Stream of 0 or 1 elements
```

**Anti-patterns (DON'T):**

```java
// ✗ NEVER use Optional.get() without checking
String value = optional.get(); // throws NoSuchElementException if empty!

// ✗ NEVER use Optional as a method parameter
public void process(Optional<String> name) { } // forces callers to wrap

// ✗ NEVER use Optional in fields or constructors
class User {
    private Optional<String> middleName; // adds overhead, complicates serialization
}

// ✗ NEVER use Optional in collections
List<Optional<String>> names; // use filter + null-check instead

// ✗ NEVER use Optional.of() with potentially null values
Optional.of(possiblyNull); // throws NullPointerException if null!

// ✗ Don't use isPresent() + get() — same as null check
if (optional.isPresent()) {
    doSomething(optional.get()); // old style — defeats the purpose
}
// ✓ Use instead:
optional.ifPresent(this::doSomething);
```

**When to return Optional:**

| Scenario | Return Type |
|---|---|
| Method may legitimately have no result | `Optional<T>` |
| Lookup by ID (may not exist) | `Optional<T>` |
| Method should always return a value | `T` (throw exception if impossible) |
| Collections | `List<T>` (return empty list, never Optional of list) |

**Follow-up trap:** *"Does Optional prevent NullPointerException?"*
Only if used correctly. `optional.get()` throws `NoSuchElementException`, and `Optional.of(null)` throws `NullPointerException`. Optional is a design tool, not a magic null-eliminator.

---

### Q9. Explain parallel streams. When do they help, and when do they hurt?

**Answer:**

`parallelStream()` splits the stream into chunks and processes them on multiple threads using the `ForkJoinPool.commonPool()`.

```java
// Sequential
long count = list.stream().filter(this::isValid).count();

// Parallel — uses ForkJoinPool.commonPool()
long count = list.parallelStream().filter(this::isValid).count();

// Or convert:
long count = list.stream().parallel().filter(this::isValid).count();
```

**When parallel streams HELP:**

| Condition | Why |
|---|---|
| Large dataset (10,000+ elements) | Overhead of splitting/merging needs to be amortized |
| CPU-bound operations | Each element takes significant computation |
| No ordering requirements | Ordered operations add synchronization overhead |
| Stateless operations | No shared mutable state |
| Splittable source | `ArrayList`, `IntStream.range()` split well |

**When parallel streams HURT:**

| Condition | Why |
|---|---|
| Small datasets | Thread management overhead > actual work |
| I/O-bound operations | Threads block on I/O, wasting `ForkJoinPool` |
| Shared mutable state | Race conditions, need synchronization |
| Ordered operations | `forEachOrdered`, `limit` add coordination overhead |
| `LinkedList` as source | Can't split efficiently (no random access) |
| Already in a web server | You're consuming the common pool that other requests need |

**Splittability by data source:**

| Source | Splittability | Rating |
|---|---|---|
| `ArrayList` | Excellent (index-based split) | ★★★ |
| `IntStream.range()` | Excellent | ★★★ |
| `HashSet` | Good | ★★ |
| `TreeSet` | Good | ★★ |
| `LinkedList` | Poor (sequential access) | ★ |
| `Stream.iterate()` | Poor (unknown size) | ★ |
| `BufferedReader.lines()` | Poor | ★ |

```java
// DANGEROUS — shared mutable state
List<Integer> results = new ArrayList<>(); // NOT thread-safe!
numbers.parallelStream().forEach(n -> results.add(n * 2)); // RACE CONDITION

// SAFE — use collect
List<Integer> results = numbers.parallelStream()
    .map(n -> n * 2)
    .collect(Collectors.toList()); // thread-safe accumulation
```

**Follow-up trap:** *"How many threads does a parallel stream use?"*
`ForkJoinPool.commonPool()` defaults to `Runtime.getRuntime().availableProcessors() - 1` threads. This pool is **shared** across the entire JVM. If one parallel stream saturates it, other parallel operations (including unrelated code) are starved.

---

### Q10. Explain default methods in interfaces. What about the diamond problem?

**Answer:**

Java 8 allows interfaces to have method implementations using the `default` keyword. This allows interface evolution without breaking existing implementations.

```java
public interface Collection<E> {
    // Existing abstract method
    int size();

    // New default method — added in Java 8 without breaking existing code
    default boolean isEmpty() {
        return size() == 0;
    }

    // Another default method
    default Stream<E> stream() {
        return StreamSupport.stream(spliterator(), false);
    }
}
```

**The diamond problem — what if two interfaces provide the same default method?**

```java
interface A {
    default void greet() { System.out.println("Hello from A"); }
}

interface B {
    default void greet() { System.out.println("Hello from B"); }
}

// COMPILE ERROR — ambiguous inheritance
class C implements A, B {
    // MUST override to resolve the conflict
    @Override
    public void greet() {
        A.super.greet();  // explicitly pick A's implementation
        // or: B.super.greet();
        // or: provide entirely new implementation
    }
}
```

**Resolution rules (in order):**
1. **Class always wins** — a class method overrides any default method
2. **Most specific interface wins** — if `B extends A`, B's default beats A's
3. **Ambiguity must be resolved manually** — if neither is more specific, you must override

```java
interface A {
    default void greet() { System.out.println("A"); }
}
interface B extends A {
    default void greet() { System.out.println("B"); }
}
class C implements A, B {
    // No override needed — B is more specific, so B.greet() is used
}
```

**Follow-up trap:** *"Can interfaces have `static` methods?"*
Yes, since Java 8. But static methods are NOT inherited by implementing classes — you call them on the interface: `List.of()`, `Map.entry()`.

**Follow-up trap:** *"Can interfaces have `private` methods?"*
Yes, since Java 9. Private methods in interfaces are helper methods for default methods — they reduce code duplication within the interface.

---

### Q11. Explain the Java 8+ Date/Time API (`java.time`).

**Answer:**

The old `java.util.Date` and `Calendar` were mutable, not thread-safe, and poorly designed. `java.time` (JSR-310) is immutable, thread-safe, and fluent.

| Class | Represents | Example |
|---|---|---|
| `LocalDate` | Date without time or timezone | `2025-03-31` |
| `LocalTime` | Time without date or timezone | `14:30:00` |
| `LocalDateTime` | Date + time, no timezone | `2025-03-31T14:30:00` |
| `ZonedDateTime` | Date + time + timezone | `2025-03-31T14:30+05:30[Asia/Kolkata]` |
| `Instant` | Machine timestamp (epoch seconds + nanos) | `2025-03-31T09:00:00Z` |
| `Duration` | Time-based amount (hours, minutes, seconds) | `PT2H30M` (2.5 hours) |
| `Period` | Date-based amount (years, months, days) | `P1Y2M3D` (1 year, 2 months, 3 days) |
| `DateTimeFormatter` | Formatting and parsing | `DateTimeFormatter.ofPattern("dd-MM-yyyy")` |

```java
// Creation
LocalDate today = LocalDate.now();
LocalDate birthday = LocalDate.of(1990, Month.JUNE, 15);
LocalDate parsed = LocalDate.parse("2025-03-31");

// Manipulation (immutable — returns new instance)
LocalDate nextWeek = today.plusWeeks(1);
LocalDate lastMonth = today.minusMonths(1);

// Comparison
boolean isBefore = birthday.isBefore(today);
long daysBetween = ChronoUnit.DAYS.between(birthday, today);

// Duration vs Period
Duration duration = Duration.ofHours(2).plusMinutes(30); // time-based
Period period = Period.of(1, 6, 0); // 1 year, 6 months, 0 days

// ZonedDateTime — timezone-aware
ZonedDateTime nyTime = ZonedDateTime.now(ZoneId.of("America/New_York"));
ZonedDateTime indiaTime = nyTime.withZoneSameInstant(ZoneId.of("Asia/Kolkata"));

// Formatting
DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
String formatted = LocalDateTime.now().format(fmt); // "31 Mar 2025, 14:30"

// Parsing
LocalDate parsed = LocalDate.parse("31-03-2025",
    DateTimeFormatter.ofPattern("dd-MM-yyyy"));
```

**Converting between old and new API:**
```java
// Date → Instant → LocalDateTime
Date legacyDate = new Date();
Instant instant = legacyDate.toInstant();
LocalDateTime ldt = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());

// LocalDateTime → Instant → Date
Instant back = ldt.atZone(ZoneId.systemDefault()).toInstant();
Date backToDate = Date.from(back);
```

**Follow-up trap:** *"Why shouldn't you use `LocalDateTime` for timestamps in distributed systems?"*
Because `LocalDateTime` has **no timezone information**. The same `LocalDateTime` means different actual moments in different timezones. Use `Instant` (UTC) or `ZonedDateTime` for anything that crosses timezone boundaries.

---

### Q12. Explain `CompletableFuture`. How does it improve over plain `Future`?

**Answer:**

| Feature | `Future<T>` | `CompletableFuture<T>` |
|---|---|---|
| Get result | `get()` — **blocking** | `thenApply()`, `thenAccept()` — **non-blocking** |
| Chain operations | Not possible | `thenApply`, `thenCompose`, `thenCombine` |
| Exception handling | `try { get() } catch (ExecutionException)` | `exceptionally()`, `handle()` |
| Combine futures | Manual (painful) | `allOf()`, `anyOf()` |
| Complete manually | Not possible | `complete(value)`, `completeExceptionally(ex)` |

```java
// Basic async operation
CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
    return fetchDataFromApi(); // runs on ForkJoinPool.commonPool()
});

// Chaining transformations (non-blocking)
CompletableFuture<Integer> result = CompletableFuture
    .supplyAsync(() -> fetchUser("alice"))          // async fetch
    .thenApply(user -> user.getAddress())            // transform (same thread)
    .thenApply(address -> address.getZipCode())      // transform
    .thenApply(Integer::parseInt);                   // transform

// Async chaining (each step on a separate thread)
CompletableFuture<Order> order = CompletableFuture
    .supplyAsync(() -> getUser(userId))
    .thenCompose(user -> getLatestOrder(user));      // thenCompose for nested futures

// Combining two independent futures
CompletableFuture<String> nameFuture = CompletableFuture.supplyAsync(() -> getName());
CompletableFuture<Integer> ageFuture = CompletableFuture.supplyAsync(() -> getAge());

CompletableFuture<String> combined = nameFuture.thenCombine(ageFuture,
    (name, age) -> name + " is " + age + " years old");

// Wait for all futures
CompletableFuture.allOf(future1, future2, future3)
    .thenRun(() -> System.out.println("All done!"));

// Error handling
CompletableFuture<String> safe = CompletableFuture
    .supplyAsync(() -> riskyOperation())
    .exceptionally(ex -> "fallback value")     // recover from exception
    .thenApply(String::toUpperCase);

// handle() — access both result and exception
CompletableFuture<String> handled = future.handle((result, ex) -> {
    if (ex != null) return "Error: " + ex.getMessage();
    return result.toUpperCase();
});
```

**`thenApply` vs `thenCompose`:**
- `thenApply(Function)` — like `map()`: transforms value synchronously
- `thenCompose(Function)` — like `flatMap()`: avoids `CompletableFuture<CompletableFuture<T>>` nesting

**Follow-up trap:** *"What thread pool does `CompletableFuture` use by default?"*
`ForkJoinPool.commonPool()` — shared with parallel streams. For I/O-bound operations, always provide a custom executor: `supplyAsync(task, myExecutor)`.

---

### Q13. Streams vs for loops — what's the performance reality?

**Answer:**

| Scenario | Streams | For Loops | Winner |
|---|---|---|---|
| Simple iteration | ~10-20% slower (overhead of pipeline objects) | Raw speed | For loop |
| Complex pipelines (filter+map+collect) | Comparable after JIT optimization | More boilerplate | Tie |
| Parallel CPU-bound on large data | Automatic parallelism | Manual threading | Streams |
| Small collections (<100 elements) | Object creation overhead dominates | No overhead | For loop |
| Readability for transformations | Clean, declarative | Verbose, imperative | Streams |
| Debugging | Harder (lazy, stack traces) | Easier (breakpoints) | For loop |

**Benchmark reality (JMH):**
```java
// 1 million integers — sum even numbers

// Stream: ~4ms
list.stream().filter(n -> n % 2 == 0).mapToInt(Integer::intValue).sum();

// For loop: ~2ms
int sum = 0;
for (int n : list) {
    if (n % 2 == 0) sum += n;
}

// Parallel stream (8 cores): ~1.5ms
list.parallelStream().filter(n -> n % 2 == 0).mapToInt(Integer::intValue).sum();
```

**Why streams have overhead:**
1. Object creation (stream pipeline, lambda instances, spliterators)
2. Autoboxing if using `Stream<Integer>` instead of `IntStream`
3. No short-circuit at the JIT level (JIT can fuse loop + condition, harder with streams)

**When to use which:**

```java
// USE STREAMS — complex transformation, readability matters
Map<Department, List<String>> namesByDept = employees.stream()
    .filter(e -> e.isActive())
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.mapping(Employee::getName, Collectors.toList())
    ));

// USE FOR LOOP — simple, performance-critical inner loop
int[] arr = new int[1_000_000];
for (int i = 0; i < arr.length; i++) {
    arr[i] = i * 2; // primitive, tight loop — stream adds nothing
}
```

**Follow-up trap:** *"Should I always use primitive streams (`IntStream`) instead of `Stream<Integer>`?"*
For performance-critical code, yes — it avoids autoboxing. But for most business logic, `Stream<Integer>` is fine. Don't micro-optimize unless profiling reveals a bottleneck.

---

### Q14. Explain lazy evaluation in streams. Why does it matter?

**Answer:**

Intermediate operations are **not executed** when they're declared. They form a pipeline description. Execution only starts when a terminal operation is invoked.

```java
// Nothing happens here — just builds a pipeline descriptor
Stream<String> pipeline = hugeList.stream()
    .filter(s -> {
        System.out.println("Filtering: " + s);
        return s.length() > 5;
    })
    .map(s -> {
        System.out.println("Mapping: " + s);
        return s.toUpperCase();
    });

System.out.println("Pipeline defined, no work done yet.");

// NOW execution begins
String first = pipeline.findFirst().orElse("");
```

**Output:**
```
Pipeline defined, no work done yet.
Filtering: hi           ← rejected, length ≤ 5
Filtering: wonderful    ← accepted
Mapping: wonderful      ← mapped, then findFirst() stops
```

**Key insight:** `findFirst()` caused elements to be processed **one at a time, vertically** — not "filter all, then map all." This is called **loop fusion**.

**Why this matters:**
1. **Short-circuiting** — `findFirst()`, `anyMatch()`, `limit()` stop processing early
2. **Memory efficiency** — no intermediate collections are created
3. **Performance** — only processes elements needed for the result

```java
// Without laziness, this would be extremely expensive:
Optional<String> result = millionItems.stream()
    .filter(expensive::check)     // Would check ALL million items
    .map(expensive::transform)    // Would transform ALL passing items
    .findFirst();                 // But laziness means it stops at the first match!
```

**Follow-up trap:** *"`peek()` in production — harmless debug tool?"*
No. `peek()` is lazy — it only fires for elements that reach it. If a short-circuit terminal op stops early, some `peek()` calls never execute. Don't rely on `peek()` for side effects like logging every element.

---

### Q15. Explain short-circuiting operations in streams.

**Answer:**

Short-circuiting operations can produce a result **without processing all elements**.

**Short-circuiting intermediate operations:**

| Operation | Behavior |
|---|---|
| `limit(n)` | Stops after n elements |
| `skip(n)` | Skips first n, then passes rest |
| `takeWhile(predicate)` (Java 9+) | Stops at first non-matching element |
| `dropWhile(predicate)` (Java 9+) | Skips until first non-matching element |

**Short-circuiting terminal operations:**

| Operation | Behavior |
|---|---|
| `findFirst()` | Returns first element and stops |
| `findAny()` | Returns any element (better for parallel) |
| `anyMatch(predicate)` | Returns `true` on first match |
| `allMatch(predicate)` | Returns `false` on first non-match |
| `noneMatch(predicate)` | Returns `false` on first match |

```java
// Process only 3 elements from a potentially infinite stream
List<Integer> firstThreeEvens = IntStream.iterate(1, n -> n + 1)
    .filter(n -> n % 2 == 0)
    .limit(3)                  // short-circuits infinite stream!
    .boxed()
    .toList();
// [2, 4, 6]

// Stop early on first match
boolean hasAdmin = users.stream()
    .anyMatch(u -> u.getRole().equals("ADMIN"));
// Stops at first admin found — doesn't scan the rest

// Java 9+ takeWhile on sorted data
List<Integer> belowThreshold = sortedNumbers.stream()
    .takeWhile(n -> n < 100)   // stops at first n ≥ 100
    .toList();
```

**Follow-up trap:** *"Does `findFirst()` behave differently in parallel streams?"*
`findFirst()` always returns the first element in encounter order but requires synchronization in parallel, which reduces performance. `findAny()` is more efficient in parallel because it returns whichever element is found first by any thread — no ordering guarantee.

---

### Q16. What is `Stream.collect()` and how does the `Collector` interface work internally?

**Answer:**

`collect()` is a mutable reduction — it accumulates elements into a mutable container.

**The `Collector` interface has four components:**

```java
public interface Collector<T, A, R> {
    Supplier<A> supplier();            // create empty accumulator
    BiConsumer<A, T> accumulator();    // add element to accumulator
    BinaryOperator<A> combiner();     // merge two accumulators (parallel)
    Function<A, R> finisher();        // final transformation
    Set<Characteristics> characteristics(); // optimization hints
}
// T = input type, A = accumulator type, R = result type
```

**Custom collector example — join strings with a prefix/suffix:**
```java
Collector<String, StringJoiner, String> myJoiner = Collector.of(
    () -> new StringJoiner(", ", "[", "]"),   // supplier
    StringJoiner::add,                         // accumulator
    StringJoiner::merge,                       // combiner (for parallel)
    StringJoiner::toString                     // finisher
);

String result = Stream.of("a", "b", "c").collect(myJoiner);
// "[a, b, c]"
```

**How `Collectors.toList()` works conceptually:**
```java
Collector.of(
    ArrayList::new,            // supplier: create empty list
    List::add,                 // accumulator: add element
    (list1, list2) -> {        // combiner: merge two lists (parallel)
        list1.addAll(list2);
        return list1;
    }
);
```

**Characteristics:**
- `CONCURRENT` — accumulator is thread-safe, can be used concurrently
- `UNORDERED` — collection doesn't depend on encounter order
- `IDENTITY_FINISH` — finisher is the identity function (accumulator IS the result)

---

### Q17. What new features did Java 9-17 add to functional programming?

**Answer:**

| Version | Feature | Example |
|---|---|---|
| **Java 9** | `Optional.stream()` | `opt.stream().forEach(...)` — 0 or 1 element stream |
| **Java 9** | `Optional.ifPresentOrElse()` | `opt.ifPresentOrElse(this::process, this::handleAbsent)` |
| **Java 9** | `Optional.or()` | `opt.or(() -> fallbackOptional)` |
| **Java 9** | `Stream.takeWhile/dropWhile` | `stream.takeWhile(n -> n < 10)` |
| **Java 9** | `Stream.ofNullable` | `Stream.ofNullable(value)` — empty stream if null |
| **Java 9** | `List.of()`, `Map.of()` | Immutable factory methods |
| **Java 10** | `var` (local variable type inference) | `var list = List.of(1, 2, 3)` |
| **Java 11** | `var` in lambda params | `(var x, var y) -> x + y` |
| **Java 11** | `String` methods | `isBlank()`, `strip()`, `lines()`, `repeat()` |
| **Java 11** | `Optional.isEmpty()` | `opt.isEmpty()` — opposite of `isPresent()` |
| **Java 12** | `Collectors.teeing()` | Combine two collectors |
| **Java 14** | Switch expressions | `int result = switch(x) { case 1 -> 10; default -> 0; };` |
| **Java 16** | `Stream.toList()` | `stream.toList()` — shorthand for `collect(toList())` |
| **Java 16** | Records | `record Point(int x, int y) {}` |
| **Java 16** | Pattern matching for `instanceof` | `if (obj instanceof String s) s.length();` |
| **Java 17** | Sealed classes | `sealed interface Shape permits Circle, Square {}` |

```java
// Java 9: Optional.or() — fallback chain
Optional<String> name = findInCache(id)
    .or(() -> findInDatabase(id))
    .or(() -> findInExternalService(id));

// Java 12: Collectors.teeing() — two collectors in one pass
var result = employees.stream().collect(Collectors.teeing(
    Collectors.counting(),
    Collectors.averagingDouble(Employee::getSalary),
    (count, avgSalary) -> "Count: " + count + ", Avg: " + avgSalary
));

// Java 16: Stream.toList() — shorter, unmodifiable
List<String> names = employees.stream()
    .map(Employee::getName)
    .toList(); // instead of .collect(Collectors.toList())
```

**Follow-up trap:** *"Is `stream.toList()` the same as `collect(Collectors.toList())`?"*
No! `stream.toList()` returns an **unmodifiable** list. `Collectors.toList()` returns a mutable `ArrayList`. If you need to modify the list later, use `Collectors.toList()` or `Collectors.toCollection(ArrayList::new)`.

---

### Q18. What are records and how do they relate to functional programming?

**Answer:**

Records (Java 16+) are immutable data carriers — ideal for functional programming where data flows through transformations.

```java
// Before records — 50+ lines of boilerplate
public class Point {
    private final int x;
    private final int y;
    public Point(int x, int y) { this.x = x; this.y = y; }
    public int x() { return x; }
    public int y() { return y; }
    @Override public boolean equals(Object o) { ... }
    @Override public int hashCode() { ... }
    @Override public String toString() { ... }
}

// With records — one line
public record Point(int x, int y) {}
// Auto-generates: constructor, accessors (x(), y()), equals, hashCode, toString
```

**Records in functional pipelines:**
```java
record EmployeeSummary(String name, double salary, String department) {}

List<EmployeeSummary> summaries = employees.stream()
    .filter(e -> e.isActive())
    .map(e -> new EmployeeSummary(e.getName(), e.getSalary(), e.getDept().getName()))
    .sorted(Comparator.comparing(EmployeeSummary::salary).reversed())
    .toList();
```

**Records are:**
- Implicitly `final` (can't be extended)
- Fields are `final` (immutable)
- Can implement interfaces (including functional interfaces if they have one abstract method)
- Can have static methods, additional instance methods, and compact constructors

```java
public record Email(String value) {
    // Compact constructor — validation
    public Email {
        if (!value.contains("@")) throw new IllegalArgumentException("Invalid email");
        value = value.toLowerCase(); // normalize
    }
}
```

---

### Q19. How does `var` work and when should you use it?

**Answer:**

`var` (Java 10+) is local variable type inference — the compiler infers the type from the right-hand side.

```java
// Instead of:
Map<String, List<Employee>> grouped = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment));

// You can write:
var grouped = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment));
// Type is still Map<String, List<Employee>> — just inferred
```

**Where `var` is valid:**

| Context | Allowed? |
|---|---|
| Local variables with initializer | ✓ `var x = 10;` |
| For-each loops | ✓ `for (var item : list)` |
| For loops | ✓ `for (var i = 0; i < 10; i++)` |
| Lambda parameters (Java 11) | ✓ `(var x, var y) -> x + y` |
| Method parameters | ✗ |
| Method return types | ✗ |
| Fields | ✗ |
| Uninitialized variables | ✗ `var x;` |

**When to use / avoid:**
```java
// ✓ GOOD — type is obvious from the right side
var list = new ArrayList<String>();
var stream = employees.stream();
var entry = map.entrySet().iterator().next();

// ✗ BAD — type is not clear
var result = process(data);   // What type is result?
var x = getValue();           // Unclear without reading getValue()

// ✗ BAD — diamond problem
var list = new ArrayList<>(); // list is ArrayList<Object>! Not what you want.
```

**Follow-up trap:** *"Does `var` make Java dynamically typed?"*
No. `var` is compile-time type inference — the type is fixed at compilation. The bytecode is identical. It's like C++'s `auto` or Kotlin's type inference.

---

### Q20. Explain `Predicate` composition — `and`, `or`, `negate`.

**Answer:**

Predicates can be composed to build complex conditions from simple ones:

```java
Predicate<Employee> isActive = Employee::isActive;
Predicate<Employee> highEarner = e -> e.getSalary() > 100_000;
Predicate<Employee> inEngineering = e -> "Engineering".equals(e.getDepartment());

// Compose with and/or/negate
Predicate<Employee> activeHighEarner = isActive.and(highEarner);
Predicate<Employee> activeOrHighEarner = isActive.or(highEarner);
Predicate<Employee> inactive = isActive.negate();

// Complex composition
Predicate<Employee> criteria = isActive
    .and(highEarner.or(inEngineering))
    .and(e -> e.getYearsOfExp() > 5);

List<Employee> result = employees.stream()
    .filter(criteria)
    .toList();
```

**Building predicates dynamically (real-world use):**
```java
public List<Employee> search(boolean activeOnly, Double minSalary, String dept) {
    Predicate<Employee> filter = e -> true; // start with "accept all"

    if (activeOnly) {
        filter = filter.and(Employee::isActive);
    }
    if (minSalary != null) {
        filter = filter.and(e -> e.getSalary() >= minSalary);
    }
    if (dept != null) {
        filter = filter.and(e -> dept.equals(e.getDepartment()));
    }

    return employees.stream().filter(filter).toList();
}
```

---

### Q21. What is `Function` composition — `andThen` vs `compose`?

**Answer:**

| Method | Execution Order | Mnemonic |
|---|---|---|
| `f.andThen(g)` | f first, then g | `g(f(x))` |
| `f.compose(g)` | g first, then f | `f(g(x))` |

```java
Function<String, String> trim = String::trim;
Function<String, String> lower = String::toLowerCase;
Function<String, Integer> length = String::length;

// andThen: trim → lower → length
Function<String, Integer> pipeline = trim.andThen(lower).andThen(length);
int result = pipeline.apply("  HELLO  "); // "HELLO" → "hello" → 5

// compose: length(lower(trim(x))) — reads right to left
Function<String, Integer> composed = length.compose(lower).compose(trim);
int result = composed.apply("  HELLO  "); // same result: 5
```

**`andThen` is more intuitive** — reads left to right in execution order. Use `andThen` unless you have a specific reason for `compose`.

---

### Q22. How do `Supplier<T>` and lazy initialization work together?

**Answer:**

`Supplier<T>` defers computation until `get()` is called — perfect for lazy initialization and expensive operations.

```java
// Eager — computed even if never used
String value = expensiveComputation();

// Lazy — computed only when needed
Supplier<String> lazy = () -> expensiveComputation();
// ... later, only if needed:
String value = lazy.get();
```

**Practical uses:**

```java
// 1. Default values with orElseGet (lazy) vs orElse (eager)
String name = optional.orElse(expensiveDefault());          // ALWAYS computes default
String name = optional.orElseGet(() -> expensiveDefault()); // computes only if empty

// 2. Lazy logging
logger.debug(() -> "Computed value: " + expensiveToString(obj));
// The string concatenation happens ONLY if debug logging is enabled

// 3. Factory pattern
Map<String, Supplier<Shape>> factories = Map.of(
    "circle", Circle::new,
    "square", Square::new,
    "triangle", Triangle::new
);
Shape shape = factories.get("circle").get(); // creates Circle only when requested

// 4. Memoized supplier (compute once, cache result)
public static <T> Supplier<T> memoize(Supplier<T> delegate) {
    AtomicReference<T> cache = new AtomicReference<>();
    return () -> {
        T val = cache.get();
        if (val == null) {
            val = delegate.get();
            cache.set(val);
        }
        return val;
    };
}

Supplier<DatabaseConnection> dbConn = memoize(() -> createExpensiveConnection());
```

---

### Q23. How do you handle checked exceptions in lambdas?

**Answer:**

Functional interfaces in `java.util.function` don't declare checked exceptions. This means lambdas that throw checked exceptions won't compile:

```java
// DOESN'T COMPILE — IOException is checked
Function<String, String> readFile = path -> Files.readString(Path.of(path));
// error: unhandled exception IOException
```

**Solutions:**

**1. Wrap in unchecked exception (most common):**
```java
Function<String, String> readFile = path -> {
    try {
        return Files.readString(Path.of(path));
    } catch (IOException e) {
        throw new UncheckedIOException(e);
    }
};
```

**2. Create a utility wrapper:**
```java
@FunctionalInterface
public interface ThrowingFunction<T, R> {
    R apply(T t) throws Exception;
}

public static <T, R> Function<T, R> unchecked(ThrowingFunction<T, R> fn) {
    return t -> {
        try {
            return fn.apply(t);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    };
}

// Usage — clean!
List<String> contents = paths.stream()
    .map(unchecked(path -> Files.readString(Path.of(path))))
    .toList();
```

**3. Use libraries — Vavr, jOOλ:**
```java
// Vavr
List<String> contents = paths.stream()
    .map(CheckedFunction1.liftTry(path -> Files.readString(Path.of(path))))
    .toList();
```

**Follow-up trap:** *"Why didn't Java add checked exception support to functional interfaces?"*
Because it would make the type system exponentially more complex — every generic functional interface would need an exception type parameter. The language designers chose simplicity over completeness.

---

### Q24. What is `Stream.iterate` and how is it different in Java 9+?

**Answer:**

```java
// Java 8 — infinite stream, must use limit()
Stream.iterate(0, n -> n + 2)    // 0, 2, 4, 6, 8, ...
    .limit(10)
    .forEach(System.out::println);

// Java 9+ — iterate with predicate (like a for loop)
Stream.iterate(0, n -> n < 20, n -> n + 2)  // 0, 2, 4, ..., 18
    .forEach(System.out::println);
// Equivalent to: for (int n = 0; n < 20; n += 2)
```

**`Stream.generate` — for repeated/random values:**
```java
Stream.generate(Math::random)
    .limit(5)
    .forEach(System.out::println); // 5 random doubles

Stream.generate(() -> "hello")
    .limit(3)
    .toList(); // ["hello", "hello", "hello"]
```

---

### Q25. What are sealed classes and how do they enable exhaustive pattern matching?

**Answer:**

Sealed classes (Java 17) restrict which classes can extend them — this enables the compiler to verify exhaustiveness.

```java
public sealed interface Shape permits Circle, Rectangle, Triangle {}

public record Circle(double radius) implements Shape {}
public record Rectangle(double width, double height) implements Shape {}
public record Triangle(double base, double height) implements Shape {}
```

**Exhaustive pattern matching (Java 21+):**
```java
public double area(Shape shape) {
    return switch (shape) {
        case Circle c    -> Math.PI * c.radius() * c.radius();
        case Rectangle r -> r.width() * r.height();
        case Triangle t  -> 0.5 * t.base() * t.height();
        // No default needed! Compiler knows all subtypes.
    };
}
```

**Why this matters for functional programming:**
- Sealed hierarchies + records = algebraic data types (like Rust `enum`, Haskell data types)
- Pattern matching replaces visitor pattern
- Compiler catches missing cases — no runtime `ClassCastException`

---

### Q26. Explain `Stream.reduce()` in depth — identity, accumulator, combiner.

**Answer:**

`reduce` has three forms:

```java
// Form 1: With identity value
T reduce(T identity, BinaryOperator<T> accumulator)

// Form 2: Without identity — returns Optional
Optional<T> reduce(BinaryOperator<T> accumulator)

// Form 3: With identity, accumulator, AND combiner (needed for parallel)
<U> U reduce(U identity, BiFunction<U, T, U> accumulator, BinaryOperator<U> combiner)
```

```java
// Form 1 — sum with identity 0
int sum = numbers.stream().reduce(0, Integer::sum);
// 0 + 1 + 2 + 3 = 6

// Form 2 — no identity, returns Optional
Optional<Integer> max = numbers.stream().reduce(Integer::max);
// Returns Optional.empty() for empty stream

// Form 3 — different accumulator and result types (needed for parallel correctness)
int totalLength = words.stream().reduce(
    0,                                    // identity
    (length, word) -> length + word.length(), // accumulator: int + String → int
    Integer::sum                          // combiner: merge two ints (parallel)
);
```

**Why does Form 3 need a combiner?**
In parallel execution, the stream is split into chunks processed by different threads:
```
Thread 1: ["hello", "world"] → 0 + 5 + 5 = 10
Thread 2: ["foo", "bar"]     → 0 + 3 + 3 = 6
Combiner: 10 + 6 = 16
```

**Identity value rules:**
- Must be an actual identity for the accumulator: `acc.apply(identity, x) == x`
- For `sum`: identity = 0 (because 0 + x = x)
- For `multiply`: identity = 1 (because 1 * x = x)
- For `concat`: identity = "" (because "" + s = s)

**Follow-up trap:** *"What happens if your identity value is wrong?"*
Incorrect results, especially in parallel streams. If you use `1` as identity for sum, each parallel chunk adds an extra `1`:
```java
// WRONG — identity 1 for sum
int bad = numbers.parallelStream().reduce(1, Integer::sum);
// Each chunk starts from 1 instead of 0!
```

---

## Part 2: Scenario-Based Questions

---

### S1. "Your stream pipeline is running 10x slower than a for loop. What's happening?"

**Answer:**

**Top causes in order of likelihood:**

**Cause 1: Autoboxing overhead**
```java
// SLOW — autoboxes every int to Integer and back
List<Integer> numbers = getMillionIntegers();
int sum = numbers.stream()
    .filter(n -> n % 2 == 0)    // Integer → int → boolean (unbox)
    .map(n -> n * 2)             // Integer → int → Integer (unbox, compute, box)
    .reduce(0, Integer::sum);    // unbox both, add, box result

// FAST — primitive stream, no boxing
int sum = numbers.stream()
    .mapToInt(Integer::intValue)  // unbox ONCE
    .filter(n -> n % 2 == 0)     // primitive int
    .map(n -> n * 2)              // primitive int
    .sum();                       // primitive int
```

**Cause 2: Excessive object creation in map/flatMap**
```java
// SLOW — creates a new String object AND a Stream for every element
list.stream()
    .flatMap(s -> Arrays.stream(s.split(",")))  // regex compile + array + stream per element
    .collect(Collectors.toList());

// FASTER — compile regex once, or use different approach
Pattern comma = Pattern.compile(",");
list.stream()
    .flatMap(s -> comma.splitAsStream(s))  // reuses compiled pattern
    .collect(Collectors.toList());
```

**Cause 3: Accidental quadratic behavior**
```java
// O(n²) — sorted() collects all elements, then sorts
hugeList.stream()
    .sorted()           // must buffer ALL elements, then sort: O(n log n)
    .limit(10)           // only need 10! Waste!
    .toList();

// BETTER — use a min-heap or specialized approach if you only need top-K
```

**Cause 4: Parallel stream on I/O-bound operations**
```java
// TERRIBLE — blocks ForkJoinPool threads on I/O
urls.parallelStream()
    .map(url -> httpClient.get(url))  // thread blocks on HTTP call
    .toList();

// BETTER — use CompletableFuture with a dedicated I/O thread pool
ExecutorService ioPool = Executors.newFixedThreadPool(20);
List<CompletableFuture<String>> futures = urls.stream()
    .map(url -> CompletableFuture.supplyAsync(() -> httpClient.get(url), ioPool))
    .toList();
List<String> results = futures.stream()
    .map(CompletableFuture::join)
    .toList();
```

**Debugging approach:** Use JMH (Java Microbenchmark Harness) to compare, not `System.currentTimeMillis()`.

---

### S2. "You used `Optional.get()` and got `NoSuchElementException` in production. Fix it."

**Answer:**

```java
// THE BUG
Optional<User> user = userRepository.findById(id);
String name = user.get().getName(); // 💥 NoSuchElementException if user not found
```

**Fix options, from best to worst:**

```java
// Option 1: orElseThrow with meaningful exception (BEST for required values)
User user = userRepository.findById(id)
    .orElseThrow(() -> new UserNotFoundException("User not found: " + id));

// Option 2: orElse with default (when a fallback makes sense)
String name = userRepository.findById(id)
    .map(User::getName)
    .orElse("Anonymous");

// Option 3: ifPresentOrElse (when you need different actions)
userRepository.findById(id).ifPresentOrElse(
    user -> sendWelcomeEmail(user),
    () -> log.warn("User {} not found", id)
);

// Option 4: Chain with flatMap (nested Optionals)
String city = userRepository.findById(id)
    .map(User::getAddress)
    .map(Address::getCity)
    .orElse("Unknown");
```

**Codebase-wide fix — ban `Optional.get()` via static analysis:**
```xml
<!-- In your checkstyle/SpotBugs config -->
<!-- SpotBugs -->
<Match>
    <Bug pattern="OPTIONAL_GET_WITHOUT_IS_PRESENT"/>
</Match>
```

```java
// IntelliJ inspection: Settings → Editor → Inspections
// → Java → Probable bugs → "Optional.get() without isPresent() check"
// Set severity to ERROR
```

**Follow-up trap:** *"Is `isPresent() + get()` the proper fix?"*
Technically safe, but defeats the purpose of Optional. Use `map`/`flatMap`/`orElse` for functional style:
```java
// ✗ Old style (just a glorified null check)
if (user.isPresent()) return user.get().getName();
else return "Unknown";

// ✓ Functional style
return user.map(User::getName).orElse("Unknown");
```

---

### S3. "Your parallel stream is producing inconsistent results. Why?"

**Answer:**

**Cause 1: Shared mutable state (most common)**
```java
// BUG — ArrayList is NOT thread-safe
List<String> results = new ArrayList<>();
data.parallelStream()
    .map(this::process)
    .forEach(results::add);  // RACE CONDITION — lost updates, ArrayIndexOutOfBounds

// FIX — use collect (internally uses thread-safe accumulation)
List<String> results = data.parallelStream()
    .map(this::process)
    .collect(Collectors.toList());
```

**Cause 2: Non-associative reduce operation**
```java
// BUG — subtraction is NOT associative
// Sequential: ((1-2)-3)-4 = -8
// Parallel chunk1: (1-2) = -1, chunk2: (3-4) = -1, combine: -1 - (-1) = 0 ← WRONG
int result = List.of(1,2,3,4).parallelStream()
    .reduce(0, (a,b) -> a - b);

// The `reduce` accumulator + combiner must be associative and stateless
```

**Cause 3: Order-dependent operations**
```java
// BUG — forEach doesn't guarantee order in parallel
data.parallelStream()
    .forEach(item -> orderedList.add(item)); // random order!

// FIX — use forEachOrdered (preserves encounter order, but reduces parallelism)
data.parallelStream()
    .forEachOrdered(item -> orderedList.add(item));

// BETTER FIX — use collect
List<Item> ordered = data.parallelStream().collect(Collectors.toList());
```

**Cause 4: Side effects in intermediate operations**
```java
// BUG — counter is shared across threads
AtomicInteger counter = new AtomicInteger(0);
data.parallelStream()
    .peek(item -> counter.incrementAndGet())  // "works" but breaks stream semantics
    .filter(this::isValid)
    .toList();
// counter value depends on thread scheduling! peek may not execute for all elements
```

**The golden rule:** Parallel stream operations must be **stateless, non-interfering, and associative**. If your operation modifies shared state, it's not safe for parallel execution.

---

### S4. "`groupingBy` throws `NullPointerException`. Diagnose."

**Answer:**

`Collectors.groupingBy()` does NOT allow `null` keys. If the classifier function returns `null`, you get NPE.

```java
// BUG — some employees have null department
Map<String, List<Employee>> byDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment));
// 💥 NullPointerException when getDepartment() returns null
```

**Fix options:**

```java
// Fix 1: Filter out nulls first
Map<String, List<Employee>> byDept = employees.stream()
    .filter(e -> e.getDepartment() != null)
    .collect(Collectors.groupingBy(Employee::getDepartment));

// Fix 2: Map nulls to a default value
Map<String, List<Employee>> byDept = employees.stream()
    .collect(Collectors.groupingBy(
        e -> e.getDepartment() != null ? e.getDepartment() : "Unassigned"
    ));

// Fix 3: Use toMap with merge function (allows null-safe grouping via manual logic)
// But this is complex — Fix 2 is usually cleanest
```

**Why does `groupingBy` reject null keys?**
It uses `HashMap` internally, and the implementation calls `Objects.requireNonNull(key)`. This is a design choice to prevent ambiguity — should `null` be a valid group or an error?

**Follow-up trap:** *"Does `Collectors.toMap()` have the same null key issue?"*
`toMap` allows null keys (because `HashMap` does), but it throws `NullPointerException` on **null values**! The merge function receives null and crashes.

```java
// BUG — null values in toMap
Map<Long, String> map = users.stream()
    .collect(Collectors.toMap(User::getId, User::getNickname));
// 💥 NPE if getNickname() returns null!

// FIX
Map<Long, String> map = users.stream()
    .collect(Collectors.toMap(
        User::getId,
        u -> u.getNickname() != null ? u.getNickname() : "",
        (a, b) -> a
    ));
```

---

### S5. "Transform a `List<Employee>` to `Map<Department, List<String>>` of names sorted by salary."

**Answer:**

```java
Map<Department, List<String>> result = employees.stream()
    .sorted(Comparator.comparingDouble(Employee::getSalary))   // sort first
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        LinkedHashMap::new,                                     // preserve insertion order
        Collectors.mapping(Employee::getName, Collectors.toList())
    ));
```

**Breaking it down:**

| Step | What it does |
|---|---|
| `sorted(...)` | Sort ALL employees by salary (ascending) |
| `groupingBy(getDepartment, ...)` | Group by department |
| `LinkedHashMap::new` | Preserve encounter order of departments |
| `mapping(getName, toList())` | Downstream: extract names, collect to list |

**Alternative — sort within each group:**
```java
Map<Department, List<String>> result = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.collectingAndThen(
            Collectors.toList(),
            list -> list.stream()
                .sorted(Comparator.comparingDouble(Employee::getSalary))
                .map(Employee::getName)
                .toList()
        )
    ));
```

**Follow-up trap:** *"If you need descending order by salary?"*
```java
Comparator.comparingDouble(Employee::getSalary).reversed()
```

**Follow-up trap:** *"What if you need only the top 3 earners per department?"*
```java
.sorted(...)
.map(Employee::getName)
.limit(3)  // in the downstream collector
.toList()
```

---

### S6. "You need to find the second-highest salary using streams."

**Answer:**

```java
// Approach 1: Sort descending, skip first
Optional<Double> secondHighest = employees.stream()
    .map(Employee::getSalary)
    .distinct()              // remove duplicate salaries
    .sorted(Comparator.reverseOrder())
    .skip(1)
    .findFirst();

// Approach 2: Using reduce (no sorting — O(n))
double[] top2 = {Double.MIN_VALUE, Double.MIN_VALUE}; // [highest, second]
employees.stream()
    .mapToDouble(Employee::getSalary)
    .distinct()
    .forEach(s -> {
        if (s > top2[0]) {
            top2[1] = top2[0];
            top2[0] = s;
        } else if (s > top2[1]) {
            top2[1] = s;
        }
    });
// top2[1] = second highest

// Approach 3: TreeSet for natural deduplication + ordering
Optional<Double> secondHighest = employees.stream()
    .map(Employee::getSalary)
    .collect(Collectors.toCollection(TreeSet::new))
    .descendingIterator().next(); // first = highest
    // ... need to skip one — TreeSet approach is clunky for "second"
```

**Best answer:** Approach 1 is clearest. Approach 2 is O(n) if performance matters. In practice, a SQL `ORDER BY salary DESC LIMIT 1 OFFSET 1` is the real answer for a database query.

---

### S7. "Your stream works in tests but throws `ConcurrentModificationException` in production. Why?"

**Answer:**

You're modifying the source collection while streaming over it.

```java
// BUG — modifying the source during stream processing
List<User> users = new ArrayList<>(getUsers());
users.stream()
    .filter(u -> u.isExpired())
    .forEach(u -> users.remove(u));  // 💥 ConcurrentModificationException
```

**Fix options:**

```java
// Fix 1: Collect to a separate list, then remove
List<User> expired = users.stream()
    .filter(User::isExpired)
    .toList();
users.removeAll(expired);

// Fix 2: Use removeIf (cleanest)
users.removeIf(User::isExpired);

// Fix 3: Create a new list with only non-expired users
users = users.stream()
    .filter(u -> !u.isExpired())
    .collect(Collectors.toList());
```

**Why it doesn't always fail in tests:** `ConcurrentModificationException` is thrown on a **best-effort basis**. With small test datasets, the modification might not trigger the internal structural modification check. Larger production datasets increase the probability.

---

### S8. "You have a `List<String>` of CSV lines. Parse them into objects using streams."

**Answer:**

```java
record Transaction(String id, String account, double amount, LocalDate date) {}

List<Transaction> transactions = lines.stream()
    .skip(1)  // skip header row
    .map(line -> line.split(","))
    .filter(parts -> parts.length == 4)  // skip malformed lines
    .map(parts -> new Transaction(
        parts[0].trim(),
        parts[1].trim(),
        Double.parseDouble(parts[2].trim()),
        LocalDate.parse(parts[3].trim())
    ))
    .toList();
```

**Production-grade version with error handling:**
```java
List<Transaction> transactions = new ArrayList<>();
List<String> errors = new ArrayList<>();

IntStream.range(1, lines.size())  // skip header
    .forEach(i -> {
        try {
            String[] parts = lines.get(i).split(",");
            transactions.add(new Transaction(
                parts[0].trim(), parts[1].trim(),
                Double.parseDouble(parts[2].trim()),
                LocalDate.parse(parts[3].trim())
            ));
        } catch (Exception e) {
            errors.add("Line " + (i + 1) + ": " + e.getMessage());
        }
    });

if (!errors.isEmpty()) {
    log.warn("Failed to parse {} lines: {}", errors.size(), errors);
}
```

**Follow-up trap:** *"Why not use `parallelStream()` for parsing a large CSV?"*
Parsing is CPU-light (string splitting). The overhead of parallel execution (splitting, merging, thread coordination) likely outweighs the benefit. For truly large files (millions of rows), use a proper CSV library (Apache Commons CSV, OpenCSV) which handles streaming, escaping, and quoted fields correctly.

---

### S9. "You need to merge two maps using streams."

**Answer:**

```java
Map<String, Integer> map1 = Map.of("a", 1, "b", 2, "c", 3);
Map<String, Integer> map2 = Map.of("b", 20, "c", 30, "d", 40);

// Merge — on conflict, sum the values
Map<String, Integer> merged = Stream.concat(
        map1.entrySet().stream(),
        map2.entrySet().stream()
    )
    .collect(Collectors.toMap(
        Map.Entry::getKey,
        Map.Entry::getValue,
        Integer::sum              // merge function for duplicate keys
    ));
// {a=1, b=22, c=33, d=40}
```

**Alternative — using Map.merge directly (simpler for two maps):**
```java
Map<String, Integer> merged = new HashMap<>(map1);
map2.forEach((key, value) ->
    merged.merge(key, value, Integer::sum)
);
```

**Follow-up trap:** *"What if you need to merge a list of maps?"*
```java
List<Map<String, Integer>> maps = List.of(map1, map2, map3);

Map<String, Integer> merged = maps.stream()
    .flatMap(m -> m.entrySet().stream())
    .collect(Collectors.toMap(
        Map.Entry::getKey,
        Map.Entry::getValue,
        Integer::sum
    ));
```

---

### S10. "Convert a nested `Map<String, List<Integer>>` to flat `List<String>` of 'key:value' pairs."

**Answer:**

```java
Map<String, List<Integer>> nested = Map.of(
    "a", List.of(1, 2, 3),
    "b", List.of(4, 5)
);

List<String> flat = nested.entrySet().stream()
    .flatMap(entry -> entry.getValue().stream()
        .map(val -> entry.getKey() + ":" + val))
    .toList();
// ["a:1", "a:2", "a:3", "b:4", "b:5"]
```

---

### S11. "Your `Collectors.toMap()` throws `IllegalStateException: Duplicate key`. Diagnose and fix."

**Answer:**

```java
// BUG — two employees have the same name
Map<String, Employee> byName = employees.stream()
    .collect(Collectors.toMap(Employee::getName, Function.identity()));
// 💥 IllegalStateException: Duplicate key Alice

// Fix 1: Provide merge function — keep first
Map<String, Employee> byName = employees.stream()
    .collect(Collectors.toMap(
        Employee::getName,
        Function.identity(),
        (existing, replacement) -> existing  // keep first on conflict
    ));

// Fix 2: Use groupingBy if you want ALL employees per name
Map<String, List<Employee>> byName = employees.stream()
    .collect(Collectors.groupingBy(Employee::getName));

// Fix 3: Use toMap with a specific map implementation
Map<String, Employee> byName = employees.stream()
    .collect(Collectors.toMap(
        Employee::getName,
        Function.identity(),
        (a, b) -> a,
        LinkedHashMap::new  // preserve insertion order
    ));
```

**Follow-up trap:** *"What if you want to keep the employee with the higher salary on conflict?"*
```java
(existing, replacement) ->
    existing.getSalary() >= replacement.getSalary() ? existing : replacement
```

---

### S12. "Implement a word frequency counter using streams."

**Answer:**

```java
String text = "the quick brown fox jumps over the lazy dog the fox";

Map<String, Long> frequency = Arrays.stream(text.split("\\s+"))
    .map(String::toLowerCase)
    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
// {the=3, quick=1, brown=1, fox=2, jumps=1, over=1, lazy=1, dog=1}

// Top 3 most frequent words
List<Map.Entry<String, Long>> top3 = frequency.entrySet().stream()
    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
    .limit(3)
    .toList();
// [the=3, fox=2, quick=1]
```

---

### S13. "Your `flatMap` is producing duplicates. How do you deduplicate efficiently?"

**Answer:**

```java
// Each user has multiple roles — some users share roles
List<String> allRoles = users.stream()
    .flatMap(user -> user.getRoles().stream())
    .distinct()           // O(n) — uses HashSet internally
    .sorted()
    .toList();
```

**If objects don't have proper `equals/hashCode`:**
```java
// Deduplicate by a specific field
List<User> uniqueByEmail = users.stream()
    .collect(Collectors.toMap(
        User::getEmail,       // deduplicate key
        Function.identity(),  // keep the user
        (u1, u2) -> u1       // on conflict, keep first
    ))
    .values().stream()
    .toList();
```

**Stateful deduplication with custom key:**
```java
public static <T> Predicate<T> distinctByKey(Function<? super T, ?> keyExtractor) {
    Set<Object> seen = ConcurrentHashMap.newKeySet();
    return t -> seen.add(keyExtractor.apply(t));
}

List<User> uniqueByEmail = users.stream()
    .filter(distinctByKey(User::getEmail))
    .toList();
```

**Follow-up trap:** *"Is `distinctByKey` safe for parallel streams?"*
The version above uses `ConcurrentHashMap.newKeySet()`, so yes — it's thread-safe. But using a regular `HashSet` would cause race conditions in parallel.

---

### S14. "You need to transform data with multiple independent stream operations on the same source. How do you avoid iterating multiple times?"

**Answer:**

**Option 1: `Collectors.teeing()` (Java 12+) — two collectors in one pass:**
```java
record Stats(long count, double average) {}

Stats stats = employees.stream().collect(Collectors.teeing(
    Collectors.counting(),
    Collectors.averagingDouble(Employee::getSalary),
    Stats::new
));
// One pass: count=100, average=85000.0
```

**Option 2: `summarizingDouble` for numeric stats:**
```java
DoubleSummaryStatistics stats = employees.stream()
    .collect(Collectors.summarizingDouble(Employee::getSalary));
// stats.getCount(), stats.getSum(), stats.getMin(), stats.getMax(), stats.getAverage()
```

**Option 3: Custom reducer for complex aggregation:**
```java
record EmployeeReport(int totalCount, double totalSalary, int maxYears) {
    static EmployeeReport identity() {
        return new EmployeeReport(0, 0, 0);
    }
    EmployeeReport accumulate(Employee e) {
        return new EmployeeReport(
            totalCount + 1,
            totalSalary + e.getSalary(),
            Math.max(maxYears, e.getYearsOfExp())
        );
    }
    EmployeeReport combine(EmployeeReport other) {
        return new EmployeeReport(
            totalCount + other.totalCount,
            totalSalary + other.totalSalary,
            Math.max(maxYears, other.maxYears)
        );
    }
}

EmployeeReport report = employees.stream().reduce(
    EmployeeReport.identity(),
    EmployeeReport::accumulate,
    EmployeeReport::combine
);
```

---

### S15. "Your Date/Time code works locally but produces wrong results on the server. Why?"

**Answer:**

**Root cause: timezone mismatch.**

```java
// BUG — uses system default timezone
LocalDateTime now = LocalDateTime.now(); // depends on server's timezone setting!
// Dev machine: IST (UTC+5:30) → 2025-03-31T20:30
// Server: UTC → 2025-03-31T15:00
// Different "now"!
```

**Fix:**
```java
// Always be explicit about timezone
ZonedDateTime now = ZonedDateTime.now(ZoneId.of("UTC"));
Instant now = Instant.now(); // always UTC

// For business logic, use the user's timezone
ZonedDateTime userTime = Instant.now().atZone(ZoneId.of(user.getTimezone()));
```

**Common timezone bugs:**

| Bug | Impact | Fix |
|---|---|---|
| Using `LocalDateTime.now()` on server | Wrong time if server TZ ≠ expected TZ | Use `Instant.now()` + explicit zone |
| Storing `LocalDateTime` in database | Ambiguous — which timezone? | Store as `TIMESTAMP WITH TIME ZONE` or as UTC `Instant` |
| Daylight Saving Time transitions | `2:30 AM` doesn't exist on spring-forward day | Use `ZonedDateTime` which handles gaps/overlaps |
| Comparing dates across timezones | `2025-03-31` in Tokyo started 9 hours before UTC | Convert both to `Instant` before comparing |

```java
// DST trap
ZonedDateTime beforeDST = ZonedDateTime.of(2025, 3, 9, 1, 30, 0, 0,
    ZoneId.of("America/New_York"));
ZonedDateTime plusOneHour = beforeDST.plusHours(1);
// 1:30 AM + 1 hour = 3:30 AM (not 2:30 AM — clocks jump forward!)
```

---

### S16. "You need to implement retry logic using `CompletableFuture`. How?"

**Answer:**

```java
public static <T> CompletableFuture<T> retryAsync(
        Supplier<CompletableFuture<T>> task,
        int maxRetries,
        Duration delay,
        ScheduledExecutorService scheduler) {

    CompletableFuture<T> future = task.get();

    for (int i = 0; i < maxRetries; i++) {
        final int attempt = i + 1;
        future = future.exceptionallyCompose(ex -> {
            System.out.printf("Attempt %d failed: %s. Retrying in %s%n",
                attempt, ex.getMessage(), delay);

            CompletableFuture<T> delayedRetry = new CompletableFuture<>();
            scheduler.schedule(
                () -> task.get().whenComplete((result, error) -> {
                    if (error != null) delayedRetry.completeExceptionally(error);
                    else delayedRetry.complete(result);
                }),
                delay.toMillis(),
                TimeUnit.MILLISECONDS
            );
            return delayedRetry;
        });
    }
    return future;
}

// Usage
ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
CompletableFuture<String> result = retryAsync(
    () -> CompletableFuture.supplyAsync(() -> callExternalApi()),
    3,                    // max 3 retries
    Duration.ofSeconds(2), // 2 second delay between retries
    scheduler
);

result.thenAccept(System.out::println)
      .exceptionally(ex -> { log.error("All retries failed", ex); return null; });
```

**In production, use Resilience4j instead:**
```java
Retry retry = Retry.of("api", RetryConfig.custom()
    .maxAttempts(3)
    .waitDuration(Duration.ofSeconds(2))
    .retryOnException(e -> e instanceof TimeoutException)
    .build());

CompletableFuture<String> result = Retry.decorateCompletionStage(
    retry, scheduler, () -> callExternalApi()
).toCompletableFuture();
```

---

### S17. "Explain the difference between `thenApply`, `thenApplyAsync`, and `thenCompose`."

**Answer:**

| Method | Runs On | Input/Output | Analogy |
|---|---|---|---|
| `thenApply(fn)` | Same thread that completed the previous stage | `T → R` | `Stream.map()` |
| `thenApplyAsync(fn)` | Different thread (from executor) | `T → R` | `Stream.map()` on new thread |
| `thenCompose(fn)` | Depends on the inner future | `T → CompletableFuture<R>` | `Stream.flatMap()` |

```java
CompletableFuture<String> user = getUser(id);

// thenApply — sync transform on completing thread
CompletableFuture<String> name = user.thenApply(User::getName);

// thenApplyAsync — transform on a different thread
CompletableFuture<String> name = user.thenApplyAsync(User::getName);

// thenCompose — chain another async operation (avoids nesting)
CompletableFuture<Order> order = getUser(id)
    .thenCompose(u -> getOrders(u));  // returns CompletableFuture<Order>
    // Without thenCompose: CompletableFuture<CompletableFuture<Order>> ← nested!
```

**When to use `thenApplyAsync`:**
- The transformation is CPU-intensive
- You want to free the completing thread for other work
- You need the transformation on a specific thread pool

---

### S18. "Implement a pipeline that processes a large file line by line using streams, without loading it all into memory."

**Answer:**

```java
// Stream lines lazily — only one line in memory at a time
try (Stream<String> lines = Files.lines(Path.of("huge-file.csv"), StandardCharsets.UTF_8)) {
    Map<String, Long> categoryCounts = lines
        .skip(1)                             // skip header
        .map(line -> line.split(","))
        .filter(parts -> parts.length >= 3)
        .map(parts -> parts[2].trim())       // extract category column
        .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

    categoryCounts.forEach((cat, count) ->
        System.out.printf("%s: %d%n", cat, count));
}
// Stream is auto-closed by try-with-resources
```

**Critical:** Always use try-with-resources with `Files.lines()`. Unlike collection-based streams, file streams hold OS resources (file descriptors) that must be closed.

**Follow-up trap:** *"Can you use `parallelStream()` with `Files.lines()`?"*
Technically yes (`.parallel()`), but file I/O doesn't split well — the source (`BufferedReader`) reads sequentially. You get the overhead of parallel management without much benefit. For true parallel file processing, split the file into chunks externally or use `FileChannel` with memory-mapped I/O.

---

### S19. "You have a list of employees and need to find the department with the highest average salary."

**Answer:**

```java
Optional<String> topDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.averagingDouble(Employee::getSalary)
    ))
    .entrySet().stream()
    .max(Map.Entry.comparingByValue())
    .map(Map.Entry::getKey);

topDept.ifPresent(dept ->
    System.out.println("Highest avg salary department: " + dept));
```

**With more details:**
```java
record DeptStats(String department, double avgSalary, long count) {}

List<DeptStats> rankings = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment))
    .entrySet().stream()
    .map(e -> new DeptStats(
        e.getKey(),
        e.getValue().stream().mapToDouble(Employee::getSalary).average().orElse(0),
        e.getValue().size()
    ))
    .sorted(Comparator.comparingDouble(DeptStats::avgSalary).reversed())
    .toList();
```

---

### S20. "Your `Optional` chain returns `Optional<Optional<String>>`. How do you flatten it?"

**Answer:**

```java
// THE BUG — map returns Optional<Optional<String>>
Optional<User> user = findUser(id);
Optional<Optional<String>> nested = user.map(u -> findNickname(u));
// findNickname returns Optional<String>

// FIX — use flatMap to flatten
Optional<String> nickname = user.flatMap(u -> findNickname(u));
// or: user.flatMap(this::findNickname)
```

**Rule of thumb:**
- `map()` when the function returns a plain value: `T → R` produces `Optional<R>`
- `flatMap()` when the function returns an Optional: `T → Optional<R>` produces `Optional<R>` (not `Optional<Optional<R>>`)

```java
// Deep chaining — each step might be absent
Optional<String> zipCode = findUser(id)           // Optional<User>
    .flatMap(User::getAddress)                     // Optional<Address>   (getAddress returns Optional)
    .flatMap(Address::getZipCode)                  // Optional<String>    (getZipCode returns Optional)
    .map(String::trim);                            // Optional<String>    (trim returns plain String)
```

---

### S21. "You need to partition a list into batches of N using streams."

**Answer:**

```java
public static <T> List<List<T>> partition(List<T> list, int batchSize) {
    return IntStream.range(0, (list.size() + batchSize - 1) / batchSize)
        .mapToObj(i -> list.subList(
            i * batchSize,
            Math.min((i + 1) * batchSize, list.size())
        ))
        .toList();
}

// Usage
List<List<Integer>> batches = partition(List.of(1,2,3,4,5,6,7), 3);
// [[1,2,3], [4,5,6], [7]]
```

**Alternative using Collectors:**
```java
Map<Integer, List<Integer>> batched = IntStream.range(0, list.size())
    .boxed()
    .collect(Collectors.groupingBy(
        i -> i / batchSize,
        Collectors.mapping(list::get, Collectors.toList())
    ));
```

**In production, use Guava:**
```java
List<List<Integer>> batches = Lists.partition(list, 3);
```

---

### S22. "Your stream operation runs fine but consumes too much memory. Why?"

**Answer:**

**Cause 1: `sorted()` buffers everything**
```java
Files.lines(hugePath)        // lazy ✓
    .sorted()                // 💥 must load ALL lines into memory to sort
    .limit(10)
    .toList();

// Fix: if you need top-10, use a priority queue or external sort
```

**Cause 2: `collect` into a list that's too large**
```java
List<Transaction> all = transactions.stream()
    .filter(t -> t.getAmount() > 100)
    .collect(Collectors.toList());  // if 10M match, that's 10M objects in memory

// Fix: process incrementally, don't collect everything
transactions.stream()
    .filter(t -> t.getAmount() > 100)
    .forEach(this::processSingle);   // process one at a time
```

**Cause 3: `flatMap` expanding data massively**
```java
// Each user has 1000 activities → 1000 users × 1000 activities = 1M objects
users.stream()
    .flatMap(u -> u.getActivities().stream())  // expansion!
    .collect(Collectors.toList());

// Fix: if you only need aggregates, reduce instead of collecting
long totalActivities = users.stream()
    .mapToLong(u -> u.getActivities().size())
    .sum();
```

**Cause 4: `distinct()` on huge streams** — maintains an internal `HashSet` of all seen elements.

**General rule:** If a stream operation needs all data before producing output (`sorted`, `distinct`, `collect`), it breaks the lazy/streaming benefit. Keep the pipeline as "flowing" as possible.

---

### S23. "Write a stream pipeline that implements a sliding window average."

**Answer:**

```java
public static List<Double> slidingAverage(List<Double> values, int windowSize) {
    return IntStream.rangeClosed(0, values.size() - windowSize)
        .mapToObj(i -> values.subList(i, i + windowSize))
        .map(window -> window.stream()
            .mapToDouble(Double::doubleValue)
            .average()
            .orElse(0.0))
        .toList();
}

// Usage
List<Double> prices = List.of(10.0, 20.0, 30.0, 40.0, 50.0);
List<Double> ma3 = slidingAverage(prices, 3);
// [(10+20+30)/3, (20+30+40)/3, (30+40+50)/3]
// [20.0, 30.0, 40.0]
```

**Note:** This is O(n × w) where w = window size. For production use on large datasets, use a running sum with add/subtract at the edges for O(n).

---

*End of Chapter 14*
