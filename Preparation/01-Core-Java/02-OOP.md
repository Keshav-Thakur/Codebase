# Chapter 2: Object-Oriented Programming (Design-Focused)

> Premium Java Backend Interview Preparation Kit — Deep OOP mastery with SOLID, design trade-offs, and real-world backend patterns.

---

## Part A: Theory Questions (25)

---

**Q1: What are the four pillars of OOP? Explain each with a backend-specific example.**

The four pillars are **Encapsulation**, **Abstraction**, **Inheritance**, and **Polymorphism**.

- **Encapsulation**: A `UserEntity` class keeps fields like `passwordHash` private and exposes only controlled setters that enforce validation. The internal representation is hidden — callers never touch raw fields.
- **Abstraction**: A `PaymentService` interface exposes `processPayment(Order order)` but hides whether it talks to Stripe, PayPal, or a bank API internally. The caller doesn't know or care about HTTP clients, retries, or serialization.
- **Inheritance**: All custom exceptions like `OrderNotFoundException` and `PaymentDeclinedException` extend a base `BusinessException`, which itself extends `RuntimeException`. This creates a clean hierarchy for global exception handlers.
- **Polymorphism**: A `NotificationSender` interface with `EmailSender`, `SmsSender`, and `PushSender` implementations lets the controller call `sender.send(message)` without knowing the channel. Spring injects the right bean at runtime.

⚡ **Follow-up Trap**: *"Can you have polymorphism without inheritance?"* — Yes. Interface-based polymorphism doesn't require class inheritance. In Java, a class can implement multiple interfaces and be polymorphic across all of them without extending any superclass beyond `Object`.

---

**Q2: What is the difference between Abstraction and Encapsulation? This is the #1 confusion in interviews.**

**Abstraction** is about *hiding complexity* — exposing **what** an object does while hiding **how** it does it. **Encapsulation** is about *hiding data* — bundling fields and methods together and restricting direct access to internal state.

Think of it this way: Abstraction is a design-level concept (deciding what to expose in an interface), while Encapsulation is an implementation-level concept (making fields private, using getters/setters). A `Repository` interface is abstraction — callers don't know if it's JPA, JDBC, or MongoDB underneath. The `private` fields inside `JpaUserRepository` with controlled accessors is encapsulation.

| Aspect | Abstraction | Encapsulation |
|---|---|---|
| **Focus** | Hiding complexity | Hiding data |
| **Level** | Design / Interface | Implementation / Class |
| **Achieved via** | Interfaces, abstract classes | Access modifiers, getters/setters |
| **Example** | `PaymentGateway` interface | `private BigDecimal balance` in `Account` |
| **Goal** | Simplify interaction | Protect invariants |

💡 **Real-world Insight**: In Spring Boot, your `@Service` layer is abstraction (the controller only sees the interface). The `@Entity` class with `private` fields and `@Column` annotations is encapsulation. Both work together — abstraction defines the contract, encapsulation protects the implementation.

---

**Q3: Why do we say "favor composition over inheritance"? When is inheritance still appropriate?**

Inheritance creates a rigid **is-a** relationship and tight coupling. If `EmailService extends NotificationService`, every change to `NotificationService` ripples into `EmailService`. With composition, `EmailService` *has-a* `TemplateEngine` and *has-a* `SmtpClient` — each can be swapped independently. Composition gives you flexibility, testability (easy to mock dependencies), and avoids the **fragile base class problem** where a parent class change silently breaks subclasses.

Inheritance is appropriate when there's a genuine **is-a** relationship that won't change, like exception hierarchies (`OrderNotFoundException extends BusinessException`) or when using the **Template Method** pattern where the skeleton algorithm lives in the base class. The Java collections framework also uses inheritance well: `ArrayList extends AbstractList`.

```java
// BAD: Inheritance for code reuse
class OrderService extends BaseService { // just to get logging?
    public void placeOrder(Order order) { ... }
}

// GOOD: Composition
class OrderService {
    private final Logger logger;           // has-a
    private final OrderRepository repo;    // has-a
    private final PaymentGateway gateway;  // has-a

    public void placeOrder(Order order) { ... }
}
```

⚡ **Follow-up Trap**: *"If composition is always better, why does Java itself use inheritance in collections?"* — Java collections were designed in JDK 1.2 (1998). The `AbstractList` / `AbstractSet` pattern uses the **Template Method** design pattern where inheritance is the correct choice — the base class defines the algorithm skeleton and subclasses fill in the blanks. It's not code reuse for convenience; it's an intentional design pattern.

---

**Q4: Interface vs Abstract Class — what changed with Java 8+ default methods?**

Before Java 8, the distinction was simple: interfaces had only abstract methods (contracts), while abstract classes could have both abstract and concrete methods (partial implementations). Java 8 blurred this line by adding **default methods** and **static methods** to interfaces. Java 9 added **private methods** in interfaces.

| Feature | Interface (Java 8+) | Abstract Class |
|---|---|---|
| **Fields** | Only `public static final` constants | Can have instance fields, any access modifier |
| **Constructors** | No | Yes |
| **Multiple inheritance** | Yes (a class can implement many) | No (single extends) |
| **Default methods** | Yes (Java 8+) | Yes (always had concrete methods) |
| **State** | Cannot hold instance state | Can hold instance state |
| **Access modifiers** | Methods are `public` (or `private` since Java 9) | Any access modifier |

The key remaining difference is **state**. Abstract classes can hold mutable instance fields and constructors, making them suitable when shared state or initialization logic is needed. Interfaces still cannot hold instance state. Use interfaces when defining a contract across unrelated classes. Use abstract classes when you need shared state or a common constructor chain among related classes.

💡 **Real-world Insight**: In Spring, `JpaRepository<T, ID>` is an interface with default behavior provided by Spring Data's proxy mechanism. You rarely need abstract classes for repositories because there's no shared mutable state — it's pure contract definition. But `AbstractRoutingDataSource` is an abstract class because it holds connection state and routing logic that subclasses extend.

---

**Q5: Explain the Single Responsibility Principle with a backend example.**

SRP states that a class should have **only one reason to change**. This means one responsibility, one actor, one axis of change. If a class does two things, a change in one responsibility can inadvertently break the other.

```java
// VIOLATES SRP — UserService does too much
class UserService {
    public User createUser(UserDto dto) { ... }
    public void sendWelcomeEmail(User user) { ... }    // Email logic
    public String generateReport(List<User> users) { ... }  // Reporting logic
}

// FOLLOWS SRP — each class has one job
class UserService {
    public User createUser(UserDto dto) { ... }
}

class EmailService {
    public void sendWelcomeEmail(User user) { ... }
}

class UserReportGenerator {
    public String generateReport(List<User> users) { ... }
}
```

The original `UserService` has three reasons to change: user logic changes, email template changes, or report format changes. After refactoring, each class changes for exactly one reason. This also improves testability — you can unit test `EmailService` without touching user creation logic.

⚡ **Follow-up Trap**: *"Does SRP mean one method per class?"* — No. SRP is about **one responsibility**, not one method. A `UserRepository` can have `findById()`, `save()`, `delete()`, `findByEmail()` — all are part of the single responsibility of user data access.

---

**Q6: Explain the Open/Closed Principle. How do you add a new payment type without modifying existing code?**

OCP says classes should be **open for extension** but **closed for modification**. You should be able to add new behavior without changing existing, tested code.

```java
// VIOLATES OCP — adding a new payment type requires modifying this method
class PaymentProcessor {
    public void process(Payment payment) {
        if (payment.getType() == PaymentType.CREDIT_CARD) {
            // process credit card
        } else if (payment.getType() == PaymentType.PAYPAL) {
            // process PayPal
        }
        // Adding UPI means modifying this class!
    }
}

// FOLLOWS OCP — Strategy Pattern
interface PaymentStrategy {
    void process(Payment payment);
}

class CreditCardPayment implements PaymentStrategy { ... }
class PayPalPayment implements PaymentStrategy { ... }
class UpiPayment implements PaymentStrategy { ... }  // Just add a new class!

class PaymentProcessor {
    private final Map<PaymentType, PaymentStrategy> strategies;

    public void process(Payment payment) {
        strategies.get(payment.getType()).process(payment);
    }
}
```

With the strategy map, adding UPI means creating a new `UpiPayment` class and registering it — zero changes to `PaymentProcessor`. In Spring, you can even use `@Autowired List<PaymentStrategy>` to auto-discover all implementations.

---

**Q7: Explain the Liskov Substitution Principle with the classic Rectangle/Square problem.**

LSP states that objects of a superclass should be replaceable with objects of a subclass **without breaking correctness**. If `Square extends Rectangle`, and you call `setWidth(5)` followed by `setHeight(10)`, you expect area = 50. But a `Square` would set both dimensions to 10 (since sides must be equal), giving area = 100. This violates the behavioral contract of `Rectangle`.

```java
class Rectangle {
    protected int width, height;
    public void setWidth(int w) { this.width = w; }
    public void setHeight(int h) { this.height = h; }
    public int area() { return width * height; }
}

class Square extends Rectangle {
    @Override
    public void setWidth(int w) { this.width = w; this.height = w; }  // LSP violation!
    @Override
    public void setHeight(int h) { this.width = h; this.height = h; }
}
```

Any code that uses `Rectangle` and relies on width/height being independent will break when given a `Square`. The fix is to not make `Square` extend `Rectangle`. Instead, both could implement a `Shape` interface with an `area()` method. LSP is about behavioral compatibility, not just type compatibility.

⚡ **Follow-up Trap**: *"But mathematically, a square IS a rectangle. Why doesn't inheritance work?"* — Because OOP inheritance is about **behavioral substitutability**, not mathematical set theory. A mutable square violates the behavioral contract of a mutable rectangle. If both were immutable (no setters), the relationship could work because there are no mutating operations to violate.

---

**Q8: Explain the Interface Segregation Principle with a repository pattern example.**

ISP says clients should not be forced to depend on interfaces they don't use. A fat interface forces implementors to write useless stub methods and couples clients to methods they never call.

```java
// VIOLATES ISP — one fat interface
interface CrudRepository<T> {
    T findById(Long id);
    List<T> findAll();
    T save(T entity);
    void delete(T entity);
    void bulkInsert(List<T> entities);    // Not all repos need this
    List<T> fullTextSearch(String query);  // Not all repos need this
}

// FOLLOWS ISP — segregated interfaces
interface ReadRepository<T> {
    T findById(Long id);
    List<T> findAll();
}

interface WriteRepository<T> {
    T save(T entity);
    void delete(T entity);
}

interface BulkRepository<T> {
    void bulkInsert(List<T> entities);
}

interface SearchableRepository<T> {
    List<T> fullTextSearch(String query);
}
```

Now a read-only reporting service depends only on `ReadRepository`, and a data migration job depends on `BulkRepository`. Changes to search logic don't affect either of them. Spring Data itself follows this — `CrudRepository`, `PagingAndSortingRepository`, and `JpaRepository` form a hierarchy of progressively richer interfaces.

---

**Q9: Explain the Dependency Inversion Principle with a Spring controller example.**

DIP says high-level modules should not depend on low-level modules — both should depend on **abstractions**. The controller (high-level) should depend on a `UserService` interface, not on `UserServiceImpl` directly.

```java
// VIOLATES DIP — controller depends on concrete class
@RestController
class UserController {
    private final UserServiceImpl userService;  // Tied to implementation!
}

// FOLLOWS DIP — controller depends on abstraction
@RestController
class UserController {
    private final UserService userService;  // Interface reference
    // Spring injects the right implementation at runtime
}

interface UserService {
    UserDto getUser(Long id);
}

@Service
class UserServiceImpl implements UserService {
    @Override
    public UserDto getUser(Long id) { ... }
}
```

This enables swapping implementations (e.g., `MockUserService` for testing, `CachedUserService` for production) without touching the controller. Spring's dependency injection container is built around this principle — the `@Autowired` mechanism always injects through interfaces.

💡 **Real-world Insight**: DIP is why Spring Boot apps are so testable. In tests, you inject mocks via `@MockBean` replacing the production implementation. If the controller depended on the concrete class, you'd need PowerMock or reflection hacks to substitute it.

---

**Q10: What is method overloading vs method overriding? Explain compile-time vs runtime binding.**

| Aspect | Overloading | Overriding |
|---|---|---|
| **Where** | Same class (or parent-child) | Subclass overrides parent method |
| **Method signature** | Same name, **different parameters** | **Same name, same parameters** |
| **Return type** | Can differ | Must be same or covariant |
| **Binding** | **Compile-time** (static binding) | **Runtime** (dynamic dispatch) |
| **Access modifier** | No restriction | Cannot be more restrictive |
| **`static` methods** | Can be overloaded | Cannot be overridden (hidden) |

```java
// Overloading — resolved at compile time based on reference type
class MathUtils {
    int add(int a, int b) { return a + b; }
    double add(double a, double b) { return a + b; }  // Different param types
}

// Overriding — resolved at runtime based on actual object type
class Animal {
    String speak() { return "..."; }
}
class Dog extends Animal {
    @Override
    String speak() { return "Woof"; }  // Runtime polymorphism
}

Animal a = new Dog();
a.speak();  // Returns "Woof" — resolved at runtime
```

Overloading is resolved by the compiler looking at the **reference type** and **argument types**. Overriding is resolved by the JVM at runtime looking at the **actual object type** in the heap — this is virtual method dispatch via the vtable.

⚡ **Follow-up Trap**: *"Can you override a static method?"* — No. Static methods are **hidden**, not overridden. If a parent and child both define `static void log()`, calling `Parent.log()` and `Child.log()` resolves at compile time based on the reference type. There's no dynamic dispatch for static methods.

---

**Q11: What are covariant return types in Java?**

Since Java 5, an overriding method can return a **subtype** of the return type declared in the parent method. This is called a covariant return type. It avoids unnecessary casting at the call site.

```java
class Animal {
    Animal create() { return new Animal(); }
}

class Dog extends Animal {
    @Override
    Dog create() { return new Dog(); }  // Covariant return — Dog is subtype of Animal
}

Dog d = new Dog().create();  // No casting needed!
```

Without covariant returns, `new Dog().create()` would return `Animal`, and you'd need an explicit cast. The compiler ensures the return type is a subtype, so it's type-safe. This is widely used in the **Builder pattern** where `Builder.build()` returns the specific type, and in `clone()` overrides.

---

**Q12: Explain the `equals()` contract. What are the five properties it must satisfy?**

The `equals()` method must satisfy these five properties defined in the `Object` javadoc:

1. **Reflexive**: `x.equals(x)` must return `true`.
2. **Symmetric**: If `x.equals(y)` is `true`, then `y.equals(x)` must also be `true`.
3. **Transitive**: If `x.equals(y)` and `y.equals(z)`, then `x.equals(z)`.
4. **Consistent**: Multiple calls to `x.equals(y)` return the same result if neither object is modified.
5. **Non-null**: `x.equals(null)` must return `false`.

```java
@Override
public boolean equals(Object o) {
    if (this == o) return true;                          // Reflexive + performance
    if (o == null || getClass() != o.getClass()) return false;  // Non-null + type check
    User user = (User) o;
    return Objects.equals(id, user.id) &&
           Objects.equals(email, user.email);
}
```

A common mistake is using `instanceof` instead of `getClass()`. Using `instanceof` can break symmetry when subclasses are involved — `employee.equals(manager)` might return `true` but `manager.equals(employee)` might return `false` if `Manager` adds extra fields to the equality check.

⚡ **Follow-up Trap**: *"Should you use `instanceof` or `getClass()` in equals?"* — `getClass()` is safer for non-final classes because it preserves symmetry across subclass types. `instanceof` is acceptable if the class is `final` (no subclasses possible) or if you explicitly design for cross-class equality using a well-defined interface contract (like `List.equals()` in Java Collections).

---

**Q13: What is the `hashCode()` contract and how does it relate to `equals()`?**

The contract states: (1) If `a.equals(b)` is `true`, then `a.hashCode() == b.hashCode()` must be `true`. (2) If `a.hashCode() != b.hashCode()`, then `a.equals(b)` must be `false`. (3) The converse is NOT required — two unequal objects CAN have the same hash code (collisions are allowed).

The critical rule: **if you override `equals()`, you MUST override `hashCode()`**. If you don't, objects that are logically equal will end up in different buckets in `HashMap`/`HashSet`, making them unfindable.

```java
@Override
public int hashCode() {
    return Objects.hash(id, email);  // Must use same fields as equals()
}
```

The fields used in `hashCode()` must be the same (or a subset of) fields used in `equals()`. If `equals()` uses `id` and `email`, then `hashCode()` must also be based on `id` and `email`. Using different fields breaks the contract.

---

**Q14: What does `toString()` do and why should you always override it?**

The default `Object.toString()` returns `ClassName@hexHashCode` (e.g., `User@1a2b3c`), which is useless for debugging. Overriding it to return meaningful field values makes logs, debugger output, and error messages vastly more helpful.

```java
@Override
public String toString() {
    return "User{id=" + id + ", email='" + email + "'}";
}
```

In backend systems, good `toString()` implementations are critical for log readability. When a `NullPointerException` occurs and your log shows `Processing order: Order{id=42, userId=7, status=PENDING}`, you can diagnose the issue immediately. Without it, you'd see `Processing order: Order@3f8a2c` and have no context.

💡 **Real-world Insight**: Lombok's `@ToString` or Java records generate `toString()` automatically. But be careful — don't include sensitive fields like `password`, `ssn`, or `creditCardNumber` in `toString()`. Use `@ToString.Exclude` in Lombok or manually exclude them.

---

**Q15: What are the pitfalls of the `clone()` method?**

`clone()` is deeply flawed by design. It creates a copy by calling `Object.clone()`, which does a **shallow copy** — primitive fields are copied, but object references are shared. This means mutating a nested object in the clone also mutates the original.

```java
class Order implements Cloneable {
    private List<Item> items;

    @Override
    protected Order clone() throws CloneNotSupportedException {
        Order cloned = (Order) super.clone();
        cloned.items = new ArrayList<>(this.items);  // Manual deep copy!
        return cloned;
    }
}
```

Additional pitfalls: (1) The `Cloneable` interface has no `clone()` method — it's a marker interface that modifies behavior of `Object.clone()`, which is bizarre API design. (2) `clone()` bypasses constructors, so any validation in constructors is skipped. (3) Final fields cannot be reassigned in `clone()`, making deep copies impossible for immutable-field designs.

Prefer **copy constructors** or **static factory methods** (`User.copyOf(original)`) over `clone()`. They're explicit, constructor-based, and don't have the shallow copy trap.

---

**Q16: How do you design a properly immutable class in Java?**

The complete recipe for immutability:

1. Declare the class as `final` (prevent subclasses from adding mutability).
2. Make all fields `private final`.
3. Don't provide setters.
4. If a field is a mutable object (like `Date` or `List`), make **defensive copies** in the constructor and in getters.
5. Provide only getters that return copies of mutable fields.

```java
public final class Transaction {
    private final String id;
    private final BigDecimal amount;
    private final Date timestamp;   // Date is mutable!

    public Transaction(String id, BigDecimal amount, Date timestamp) {
        this.id = id;
        this.amount = amount;
        this.timestamp = new Date(timestamp.getTime());  // Defensive copy IN
    }

    public Date getTimestamp() {
        return new Date(timestamp.getTime());  // Defensive copy OUT
    }

    public String getId() { return id; }
    public BigDecimal getAmount() { return amount; }  // BigDecimal is already immutable
}
```

Immutable objects are inherently thread-safe because their state cannot change after construction. No synchronization needed. This is why `String`, `BigDecimal`, `LocalDate` are immutable — they can be safely shared across threads.

⚡ **Follow-up Trap**: *"Are Java records automatically immutable?"* — Records are **shallowly immutable**. The record's fields are `final`, but if a field is a mutable type like `List`, the list contents can still be changed. You must use `List.copyOf()` or `Collections.unmodifiableList()` in the compact constructor for true immutability.

---

**Q17: What are Java Records and how do they relate to immutability?**

Records (Java 16+) are a concise way to declare immutable data carriers. The compiler auto-generates `equals()`, `hashCode()`, `toString()`, a canonical constructor, and accessor methods.

```java
public record UserDto(Long id, String name, String email) {
    // Compact constructor for validation
    public UserDto {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Invalid email");
        }
    }
}
```

Records are ideal for DTOs, API responses, value objects, and event payloads in backend systems. However, they are NOT suitable for JPA entities (entities need a no-arg constructor and mutable fields for proxying) or when you need inheritance (records are implicitly final and extend `Record`).

---

**Q18: What is Association, Aggregation, and Composition? How do they differ?**

All three describe relationships between objects, differing in **ownership** and **lifecycle coupling**.

| Relationship | Ownership | Lifecycle | Example |
|---|---|---|---|
| **Association** | No ownership | Independent | `Teacher` ↔ `Student` (many-to-many) |
| **Aggregation** | Weak "has-a" | Child can exist alone | `Department` → `Employee` (employee exists without dept) |
| **Composition** | Strong "has-a" | Child dies with parent | `Order` → `OrderLineItem` (line item is meaningless without order) |

```java
// Composition — OrderLineItem cannot exist without Order
class Order {
    private final List<OrderLineItem> items = new ArrayList<>();  // Owns them
    // When Order is deleted, all items are deleted (cascade)
}

// Aggregation — Department doesn't own Employees
class Department {
    private List<Employee> employees;  // References, doesn't own
    // Deleting department doesn't delete employees
}

// Association — loose relationship
class Student {
    private List<Course> enrolledCourses;  // Neither owns the other
}
```

In JPA, composition maps to `@OneToMany(cascade = ALL, orphanRemoval = true)`. Aggregation maps to `@ManyToOne` without cascade delete. The cascade strategy directly reflects the ownership semantics.

---

**Q19: Can an interface extend multiple interfaces? Can a class implement multiple interfaces?**

Yes to both. Java supports **multiple interface inheritance** but not multiple class inheritance. A class can implement as many interfaces as needed, and an interface can extend multiple interfaces.

```java
interface Readable { byte[] read(); }
interface Writable { void write(byte[] data); }
interface ReadWritable extends Readable, Writable { }  // Interface extends multiple

class FileHandler implements Readable, Writable, Closeable {  // Class implements multiple
    // Must implement all methods from all interfaces
}
```

The diamond problem arises when two interfaces provide default methods with the same signature. In this case, the implementing class **must** override the conflicting method to resolve ambiguity. Java does not pick one automatically.

---

**Q20: What is the diamond problem in Java and how is it resolved?**

The diamond problem occurs when a class inherits from two interfaces that both provide a default method with the same signature. Java forces the implementing class to explicitly resolve the conflict.

```java
interface Logger {
    default void log(String msg) { System.out.println("Logger: " + msg); }
}

interface Auditor {
    default void log(String msg) { System.out.println("Auditor: " + msg); }
}

class Service implements Logger, Auditor {
    @Override
    public void log(String msg) {
        Logger.super.log(msg);    // Explicitly choose Logger's version
        Auditor.super.log(msg);   // Or call both
    }
}
```

If the class does not override `log()`, the compiler throws an error: *"class Service inherits unrelated defaults for log(String) from types Logger and Auditor"*. This is Java's safe resolution — it never silently picks one over the other.

---

**Q21: What is the difference between `this` and `super` keywords?**

`this` refers to the **current object instance** — used to access current class fields, call current class constructors, or pass the current object as an argument. `super` refers to the **parent class** — used to access parent class fields, call parent class methods, or invoke the parent constructor.

```java
class Animal {
    String name;
    Animal(String name) { this.name = name; }
    void speak() { System.out.println("..."); }
}

class Dog extends Animal {
    String breed;
    Dog(String name, String breed) {
        super(name);         // Calls Animal(String)
        this.breed = breed;  // Refers to Dog's field
    }

    @Override
    void speak() {
        super.speak();  // Calls Animal's speak()
        System.out.println("Woof!");
    }
}
```

`super()` must be the **first statement** in a constructor. You cannot use both `this()` and `super()` in the same constructor because both must be the first statement. The compiler inserts `super()` automatically if you don't write it.

---

**Q22: Can we override `private` or `static` or `final` methods?**

- **`private` methods**: Cannot be overridden. They are not visible to subclasses. If a subclass defines a method with the same name, it's a completely new method, not an override.
- **`static` methods**: Cannot be overridden — they are **hidden**. Method resolution for static methods is based on the reference type (compile-time), not the object type (runtime).
- **`final` methods**: Cannot be overridden. The `final` keyword explicitly prevents subclasses from overriding. This is used when the method's behavior is critical and must not be changed (e.g., `getClass()` in `Object`).

⚡ **Follow-up Trap**: *"If you can't override a static method, what happens if a subclass defines the same static method?"* — It compiles fine. The subclass method **hides** the parent method. `Parent.method()` calls the parent version, `Child.method()` calls the child version. But if you have `Parent ref = new Child()`, `ref.method()` calls `Parent.method()` because static dispatch uses the reference type.

---

**Q23: What is an abstract class? Can it have constructors? Can it have final methods?**

An abstract class is a class that **cannot be instantiated** and may contain abstract methods (no body) that subclasses must implement. Yes, it can have constructors — they are called via `super()` from subclass constructors. Yes, it can have `final` methods — these provide behavior that subclasses inherit but cannot modify.

```java
abstract class BaseEntity {
    private final LocalDateTime createdAt;

    protected BaseEntity() {                          // Constructor — called by subclasses
        this.createdAt = LocalDateTime.now();
    }

    abstract void validate();                         // Subclass must implement

    final LocalDateTime getCreatedAt() {              // Final — cannot be overridden
        return createdAt;
    }
}

class User extends BaseEntity {
    @Override
    void validate() { /* user-specific validation */ }
}
```

The constructor in an abstract class is for **initializing shared state**. The `final` method ensures `getCreatedAt()` behavior is consistent across all entities — no subclass can tamper with it.

---

**Q24: What is the `Object` class? List its important methods.**

`Object` is the root of the Java class hierarchy. Every class implicitly extends `Object`. Its key methods:

| Method | Purpose |
|---|---|
| `equals(Object o)` | Logical equality check |
| `hashCode()` | Hash code for hash-based collections |
| `toString()` | String representation |
| `clone()` | Creates a shallow copy |
| `getClass()` | Returns runtime class (reflection) |
| `finalize()` | Called by GC before reclaiming (deprecated since Java 9) |
| `wait()`, `notify()`, `notifyAll()` | Thread communication on object monitors |

`finalize()` is deprecated because it's unpredictable (GC timing is non-deterministic), slow (adds GC overhead), and can cause resurrection bugs. Use `try-with-resources` and `Cleaner` (Java 9+) instead.

---

**Q25: What is the difference between `==` and `.equals()` in Java?**

`==` compares **references** (memory addresses) — it checks if two variables point to the same object on the heap. `.equals()` compares **logical equality** — it checks if two objects are meaningfully equivalent based on their field values.

```java
String a = new String("hello");
String b = new String("hello");

a == b       // false — different objects on heap
a.equals(b)  // true  — same character sequence

Integer x = 127;
Integer y = 127;
x == y       // true — Integer cache for -128 to 127

Integer p = 128;
Integer q = 128;
p == q       // false — outside cache range, different objects
```

For wrapper types (`Integer`, `Long`, etc.), `==` works for small values due to caching but fails for larger values. **Always use `.equals()`** for object comparison. For primitives, `==` is the only option since primitives don't have methods.

⚡ **Follow-up Trap**: *"Why does `Integer == Integer` work for 127 but not 128?"* — Java caches `Integer` objects from -128 to 127 (the `IntegerCache`). Within this range, autoboxing returns the same cached object, so `==` compares the same reference. Beyond this range, new objects are created, so `==` compares different references and returns `false`.

---

## Part B: Scenario-Based Questions (20)

---

**Q26: You override `equals()` but forget to override `hashCode()`. You put objects in a `HashMap`. What breaks and why?**

The `HashMap` is fundamentally broken for your objects. When you call `map.put(key, value)`, the map uses `key.hashCode()` to determine the bucket. When you later call `map.get(new Key(sameData))`, it computes `hashCode()` on the new key object. Since you didn't override `hashCode()`, it uses `Object.hashCode()` which returns a value based on the memory address. The new key object is at a different memory address, so it lands in a **different bucket**, and the map never even calls `equals()` to compare.

```java
class UserId {
    private final Long id;
    @Override
    public boolean equals(Object o) { /* compares id field */ }
    // hashCode() NOT overridden!
}

Map<UserId, String> map = new HashMap<>();
map.put(new UserId(1L), "Alice");
map.get(new UserId(1L));  // Returns null! Different hashCode → different bucket
```

Even though `new UserId(1L).equals(new UserId(1L))` is `true`, the `HashMap` never gets to call `equals()` because the hash codes differ and the objects land in different buckets. The `hashCode()` contract states: if `a.equals(b)`, then `a.hashCode() == b.hashCode()`. Violating this contract silently corrupts all hash-based collections.

⚡ **Follow-up Trap**: *"What if two objects have the same hashCode but are not equal?"* — That's fine. It's called a hash collision. They end up in the same bucket, and the `HashMap` uses `equals()` to distinguish them within that bucket. Same hash code + different `equals` is allowed; same `equals` + different hash code is a contract violation.

---

**Q27: Design an immutable `Transaction` class with a mutable `Date` field. What's the trap?**

The trap is that `java.util.Date` is mutable. If you store the caller's `Date` reference directly, they can mutate it after construction, breaking immutability. Similarly, if your getter returns the internal `Date` reference, callers can mutate it.

```java
// BROKEN — caller can mutate the "immutable" object
public final class Transaction {
    private final Date timestamp;

    public Transaction(Date timestamp) {
        this.timestamp = timestamp;  // TRAP: storing caller's reference
    }

    public Date getTimestamp() {
        return timestamp;  // TRAP: returning internal reference
    }
}

// Usage that breaks immutability:
Date d = new Date();
Transaction t = new Transaction(d);
d.setYear(2000);  // Mutates t's internal state!
t.getTimestamp().setYear(1999);  // Also mutates internal state!
```

The fix is **defensive copying** — copy the `Date` both in the constructor (copy-in) and in the getter (copy-out):

```java
public final class Transaction {
    private final Date timestamp;

    public Transaction(Date timestamp) {
        this.timestamp = new Date(timestamp.getTime());  // Defensive copy IN
    }

    public Date getTimestamp() {
        return new Date(timestamp.getTime());  // Defensive copy OUT
    }
}
```

💡 **Real-world Insight**: Modern Java avoids this entirely by using `java.time.Instant` or `LocalDateTime`, which are immutable. In new codebases, using `java.util.Date` is a code smell. If you're in an interview and they ask this, mention the defensive copy solution and then recommend `java.time` as the real fix.

---

**Q28: Your team has a God class `OrderManager` with 3000 lines. Which SOLID principles are violated and how would you fix it?**

Multiple SOLID violations are likely:

- **SRP violated**: The class handles order creation, validation, payment processing, inventory updates, email notifications, PDF generation, and reporting. Each of these is a different reason to change.
- **OCP violated**: Adding new order types or workflows requires modifying this massive class instead of extending behavior.
- **ISP violated**: Consumers of `OrderManager` depend on all 3000 lines even if they only need order creation.
- **DIP violated**: The class likely creates its own dependencies internally (`new EmailClient()`) instead of receiving them via injection.

**Refactoring strategy:**

```java
// Extract each responsibility into its own class
class OrderCreationService {
    private final OrderValidator validator;
    private final OrderRepository repository;
    public Order createOrder(OrderRequest request) { ... }
}

class OrderPaymentService {
    private final PaymentGateway gateway;
    public PaymentResult processPayment(Order order) { ... }
}

class OrderNotificationService {
    private final EmailService emailService;
    public void notifyOrderCreated(Order order) { ... }
}

class InventoryService {
    public void reserveStock(Order order) { ... }
}

// Orchestrator ties them together
class OrderFacade {
    private final OrderCreationService creation;
    private final OrderPaymentService payment;
    private final OrderNotificationService notification;
    private final InventoryService inventory;

    public OrderResult placeOrder(OrderRequest request) {
        Order order = creation.createOrder(request);
        PaymentResult result = payment.processPayment(order);
        inventory.reserveStock(order);
        notification.notifyOrderCreated(order);
        return new OrderResult(order, result);
    }
}
```

The Facade pattern keeps the orchestration simple while each service is independently testable, deployable, and maintainable.

---

**Q29: You have a `PaymentService` with if-else for 12 payment types. Refactor using OOP.**

This violates OCP — every new payment type requires modifying the existing `PaymentService`. Refactor using the **Strategy Pattern**:

```java
// Step 1: Define the strategy interface
interface PaymentProcessor {
    PaymentType getType();
    PaymentResult process(PaymentRequest request);
}

// Step 2: One implementation per payment type
@Component
class CreditCardProcessor implements PaymentProcessor {
    public PaymentType getType() { return PaymentType.CREDIT_CARD; }
    public PaymentResult process(PaymentRequest request) { /* Stripe API */ }
}

@Component
class UpiProcessor implements PaymentProcessor {
    public PaymentType getType() { return PaymentType.UPI; }
    public PaymentResult process(PaymentRequest request) { /* UPI gateway */ }
}

// Step 3: Registry replaces if-else chain
@Service
class PaymentService {
    private final Map<PaymentType, PaymentProcessor> processors;

    public PaymentService(List<PaymentProcessor> processors) {
        this.processors = processors.stream()
            .collect(Collectors.toMap(PaymentProcessor::getType, Function.identity()));
    }

    public PaymentResult pay(PaymentRequest request) {
        PaymentProcessor processor = processors.get(request.getType());
        if (processor == null) throw new UnsupportedPaymentException(request.getType());
        return processor.process(request);
    }
}
```

Adding payment type #13 means creating one new `@Component` class. Zero changes to `PaymentService`. Spring auto-discovers it via component scanning and injects it into the list. This is OCP in action.

---

**Q30: An interface has a default method. The implementing class also extends a class with the same method signature. What happens?**

The **class method wins**. Java's rule is: **"class always wins over interface default"**. If a class inherits a concrete method from a superclass and a default method from an interface with the same signature, the superclass method takes precedence.

```java
class BaseService {
    public void execute() { System.out.println("BaseService"); }
}

interface Executable {
    default void execute() { System.out.println("Executable"); }
}

class MyService extends BaseService implements Executable {
    // No compilation error — BaseService.execute() wins
}

new MyService().execute();  // Prints "BaseService"
```

This rule exists to maintain backward compatibility. When default methods were added in Java 8, existing classes that already extended a superclass with the same method should not suddenly break because an interface added a default method. The rationale is that the class hierarchy was explicitly chosen by the developer, so it takes priority.

⚡ **Follow-up Trap**: *"What if you implement two interfaces with the same default method and DON'T extend a class?"* — Then the compiler forces you to override the method. There's no class method to "win," so the ambiguity is unresolvable without your explicit choice.

---

**Q31: How would you make a `HashMap` key class work correctly?**

The class must correctly override both `equals()` and `hashCode()`, and ideally be immutable. Mutable keys are dangerous because if a key's hash code changes after insertion, it becomes unretrievable — it's in the wrong bucket.

```java
public final class AccountKey {  // final — no subclasses can break contracts
    private final String region;
    private final Long accountId;

    public AccountKey(String region, Long accountId) {
        this.region = region;
        this.accountId = accountId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AccountKey that = (AccountKey) o;
        return Objects.equals(region, that.region) &&
               Objects.equals(accountId, that.accountId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(region, accountId);
    }
}
```

Making the key immutable (`final` class + `final` fields + no setters) guarantees that the hash code never changes after construction. This is why `String` is the most common `HashMap` key — it's immutable by design.

---

**Q32: Explain a real scenario where Liskov Substitution Principle is violated in backend code.**

Consider a caching layer where you have `ReadWriteCache` and want a `ReadOnlyCache`:

```java
class ReadWriteCache {
    public Object get(String key) { ... }
    public void put(String key, Object value) { ... }
    public void evict(String key) { ... }
}

class ReadOnlyCache extends ReadWriteCache {
    @Override
    public void put(String key, Object value) {
        throw new UnsupportedOperationException("Read-only cache!");
    }

    @Override
    public void evict(String key) {
        throw new UnsupportedOperationException("Read-only cache!");
    }
}
```

Any code that accepts `ReadWriteCache` and calls `put()` will break at runtime when given a `ReadOnlyCache`. This is an LSP violation — the subtype doesn't honor the behavioral contract of the supertype. The fix is to invert the hierarchy: define `ReadableCache` (with only `get()`) and `WritableCache extends ReadableCache` (adds `put()` and `evict()`). Code that only reads uses `ReadableCache`, and the read-only cache is a valid substitution.

---

**Q33: You need to create a thread-safe singleton in Java. What are the approaches and trade-offs?**

```java
// Approach 1: Enum singleton (recommended by Effective Java)
enum PaymentGateway {
    INSTANCE;

    public PaymentResult process(PaymentRequest request) { ... }
}

// Approach 2: Double-checked locking
class ConnectionPool {
    private static volatile ConnectionPool instance;

    private ConnectionPool() { }

    public static ConnectionPool getInstance() {
        if (instance == null) {                     // First check (no lock)
            synchronized (ConnectionPool.class) {
                if (instance == null) {             // Second check (with lock)
                    instance = new ConnectionPool();
                }
            }
        }
        return instance;
    }
}

// Approach 3: Holder pattern (lazy + thread-safe via class loading)
class AppConfig {
    private AppConfig() { }

    private static class Holder {
        static final AppConfig INSTANCE = new AppConfig();
    }

    public static AppConfig getInstance() { return Holder.INSTANCE; }
}
```

Enum is the simplest and handles serialization/reflection attacks automatically. The Holder pattern is lazy and thread-safe without `synchronized`. Double-checked locking requires `volatile` (Java 5+) and is more complex. In Spring, just use `@Component` with default singleton scope — Spring manages the lifecycle.

---

**Q34: What happens when you serialize and deserialize a singleton?**

Without precautions, deserialization creates a **new instance**, breaking the singleton guarantee. The `ObjectInputStream.readObject()` method always creates a new object using the `Serializable` mechanism (bypassing constructors).

```java
class Singleton implements Serializable {
    private static final Singleton INSTANCE = new Singleton();

    public static Singleton getInstance() { return INSTANCE; }

    // Without this, deserialization creates a new object
    private Object readResolve() {
        return INSTANCE;  // Replace deserialized object with existing singleton
    }
}
```

The `readResolve()` method tells the deserialization mechanism: "Don't use the new object you just created — use this one instead." The enum singleton avoids this entirely because Java guarantees enum constants are never duplicated during serialization/deserialization.

⚡ **Follow-up Trap**: *"Can reflection also break a singleton?"* — Yes. `Constructor.setAccessible(true)` can invoke the private constructor. Defend against this by throwing an exception in the constructor if the instance already exists. Enum singletons are immune to reflection attacks — the JVM prevents instantiating enum types via reflection.

---

**Q35: How do you prevent a class from being subclassed? Why would you want to?**

Mark the class as `final`. This prevents `extends` from being used. You prevent subclassing to: (1) guarantee immutability (subclass cannot add mutable state), (2) prevent breaking `equals()`/`hashCode()` contracts, (3) enable JIT optimizations (the JVM can inline final class methods).

```java
public final class ImmutableConfig {
    private final String dbUrl;
    private final int maxConnections;
    // ... no one can extend and add mutable fields
}
```

`String`, `Integer`, `LocalDate` are all `final` for these reasons. In backend code, value objects and DTOs are strong candidates for `final`. However, don't make every class `final` — classes meant for extension (template method pattern, framework hook points) should remain open.

---

**Q36: You're calling a method `process(Animal a)`. You pass a `Dog` object. Which method is called: the parent's or the child's?**

It depends on whether `Dog` overrides `process`-relevant methods. When you call `a.process()` where `a` references a `Dog`, Java uses **dynamic dispatch**: the JVM looks at the actual runtime type (`Dog`) and calls `Dog`'s version of the method if it overrides it. This is runtime polymorphism.

```java
class Animal {
    void speak() { System.out.println("Animal"); }
}

class Dog extends Animal {
    @Override
    void speak() { System.out.println("Dog"); }
}

void handle(Animal a) {
    a.speak();  // Calls Dog.speak() if a is actually a Dog
}

handle(new Dog());  // Prints "Dog"
```

But if `handle` is overloaded — `handle(Animal a)` and `handle(Dog d)` — the **method overload** is resolved at compile time based on the **declared type** of the argument, not the runtime type. This is a common interview trick.

---

**Q37: What happens if you use a mutable object as a key in HashMap and then mutate it?**

The object becomes **lost** in the map. When you inserted it, `hashCode()` computed a bucket based on the original field values. After mutation, `hashCode()` returns a different value (because the fields changed), so `get()` looks in the wrong bucket. The object is still physically in the old bucket, but no lookup can find it — it's a memory leak.

```java
class MutableKey {
    String name;
    @Override public int hashCode() { return name.hashCode(); }
    @Override public boolean equals(Object o) { /* compares name */ }
}

Map<MutableKey, String> map = new HashMap<>();
MutableKey key = new MutableKey();
key.name = "Alice";
map.put(key, "value");

key.name = "Bob";      // Mutate the key!
map.get(key);          // null! Hash of "Bob" → different bucket
map.containsKey(key);  // false!
map.size();            // Still 1 — entry exists but is unreachable
```

This is why **HashMap keys should always be immutable**. Use `String`, `Integer`, records, or your own immutable classes as keys. If you must use mutable keys, never mutate them after insertion.

---

**Q38: Why can't you use `List<Dog>` where `List<Animal>` is expected, even though `Dog extends Animal`?**

Because Java generics are **invariant**, not covariant. `List<Dog>` is NOT a subtype of `List<Animal>`. If it were, you could do this:

```java
List<Dog> dogs = new ArrayList<>();
List<Animal> animals = dogs;      // Suppose this were allowed
animals.add(new Cat());           // Legal — Cat is an Animal
Dog d = dogs.get(0);              // Horror — a Cat masquerading as a Dog!
```

Java prevents this at compile time. If you need to read animals from any list, use `List<? extends Animal>` (covariant — safe for reading). If you need to write animals into a list, use `List<? super Dog>` (contravariant — safe for writing). This is the **PECS principle: Producer Extends, Consumer Super**.

⚡ **Follow-up Trap**: *"But arrays ARE covariant in Java — `Dog[]` IS assignable to `Animal[]`. Why the inconsistency?"* — This is a known design flaw from Java 1.0 (before generics existed). Array covariance allows `Cat` to be inserted into a `Dog[]` at compile time, but throws `ArrayStoreException` at runtime. Generics fixed this by catching the error at compile time through invariance.

---

**Q39: You have an abstract class with only abstract methods. Should it be an interface instead?**

Almost certainly yes. If an abstract class has no instance state (fields), no constructors with logic, and only abstract methods, it's functionally identical to an interface but with the **major disadvantage** of consuming the single-inheritance slot. A class can extend only one class but implement many interfaces.

The only exception is if you anticipate adding protected/package-private methods or instance fields in the future — interfaces can only have `public` methods (and `private` since Java 9). But "designing for hypothetical futures" is generally an anti-pattern. Convert it to an interface until you have a concrete need for abstract class features.

---

**Q40: Explain how Spring uses OOP principles internally.**

Spring is a masterclass in OOP:

- **DIP**: The entire IoC container is built on DIP. Beans depend on interfaces, and Spring wires implementations at runtime.
- **OCP**: `BeanPostProcessor` lets you extend Spring's behavior (e.g., `@Transactional` proxying) without modifying its source code.
- **Strategy Pattern (Polymorphism)**: `ViewResolver`, `HandlerMapping`, `MessageConverter` — Spring defines interfaces and auto-discovers implementations.
- **Template Method (Inheritance)**: `JdbcTemplate`, `RestTemplate`, `AbstractRoutingDataSource` define the algorithm skeleton; you fill in the specifics.
- **Proxy Pattern**: `@Transactional`, `@Cacheable`, and `@Async` work through dynamic proxies (JDK proxies for interfaces, CGLIB for classes) that wrap your bean and add behavior.
- **Factory Pattern**: `BeanFactory` and `ApplicationContext` are factories that create and manage bean instances.

💡 **Real-world Insight**: When an interviewer asks "explain OOP with real examples," use Spring. It demonstrates every design pattern and SOLID principle in a context every Java developer knows. It's far more impressive than textbook `Animal`/`Dog` examples.

---

**Q41: What's the difference between `abstract class` and `sealed class` (Java 17)?**

Sealed classes restrict **which classes** can extend them, while abstract classes allow any class to subclass them.

```java
// Abstract — anyone can extend
abstract class Shape { }
class Triangle extends Shape { }   // Fine
class Hexagon extends Shape { }    // Also fine — no restriction

// Sealed — only permitted subclasses
sealed class Shape permits Circle, Rectangle, Triangle { }
final class Circle extends Shape { }
non-sealed class Rectangle extends Shape { }  // Rectangle's subclasses are unrestricted
final class Triangle extends Shape { }

class Hexagon extends Shape { }  // COMPILER ERROR — not in permits list
```

Sealed classes are powerful for pattern matching (Java 21). The compiler knows all possible subtypes, enabling exhaustive `switch` expressions without a `default` case. This is ideal for modeling domain types like `PaymentStatus`, `OrderState`, or `ResponseType` where the set of subtypes is fixed.

---

**Q42: You need to model a `Notification` that can be Email, SMS, or Push. How do you design this using modern Java?**

Use a **sealed interface** with records for each type:

```java
sealed interface Notification permits EmailNotification, SmsNotification, PushNotification {
    String recipient();
    String message();
}

record EmailNotification(String recipient, String message, String subject) implements Notification { }
record SmsNotification(String recipient, String message, String senderId) implements Notification { }
record PushNotification(String recipient, String message, String deviceToken) implements Notification { }

// Pattern matching in Java 21
String process(Notification n) {
    return switch (n) {
        case EmailNotification e -> sendEmail(e.recipient(), e.subject(), e.message());
        case SmsNotification s -> sendSms(s.recipient(), s.senderId(), s.message());
        case PushNotification p -> sendPush(p.deviceToken(), p.message());
        // No default needed — compiler knows all cases are covered
    };
}
```

This combines sealed types (exhaustive type hierarchy), records (immutable data), and pattern matching (type-safe dispatch). It's the modern Java replacement for the visitor pattern and type-discriminated if-else chains.

---

**Q43: A junior developer puts business logic inside a DTO. What's wrong with this?**

DTOs (Data Transfer Objects) are supposed to be **dumb data carriers** — they shuttle data between layers or services. Putting business logic in them violates SRP (the DTO now has two reasons to change: data structure changes AND business rule changes) and creates tight coupling between the transport layer and business rules.

```java
// BAD — business logic in DTO
class OrderDTO {
    private double price;
    private int quantity;

    public double calculateTotal() {
        return price * quantity * 0.9;  // 10% discount — business rule in a DTO!
    }
}

// GOOD — business logic in service/domain
class OrderDTO {
    private double price;
    private int quantity;
    // Only getters/setters
}

class PricingService {
    public BigDecimal calculateTotal(OrderDTO order) {
        return order.getPrice()
            .multiply(BigDecimal.valueOf(order.getQuantity()))
            .multiply(discountRate);
    }
}
```

DTOs may be serialized, sent over the network, or converted — they should not carry behavior. Domain objects or service classes are where business logic belongs.

---

**Q44: Can an abstract class implement an interface without implementing all its methods?**

Yes. An abstract class can implement an interface and leave some (or all) methods unimplemented. The unimplemented methods remain abstract, and concrete subclasses must implement them.

```java
interface Repository<T> {
    T findById(Long id);
    List<T> findAll();
    T save(T entity);
}

abstract class AbstractRepository<T> implements Repository<T> {
    @Override
    public T findById(Long id) { /* common JDBC logic */ }

    // findAll() and save() left abstract — subclass must implement
}

class UserRepository extends AbstractRepository<User> {
    @Override
    public List<User> findAll() { /* user-specific query */ }

    @Override
    public User save(User user) { /* user-specific insert */ }
}
```

This is the **Template Method** pattern — the abstract class provides common behavior and delegates specifics to subclasses. Spring Data's `SimpleJpaRepository` follows exactly this pattern.

---

**Q45: What is the difference between tight coupling and loose coupling? Give a backend example.**

**Tight coupling**: A class directly depends on concrete implementations. Changes in one class force changes in another. Testing requires the real dependency.

**Loose coupling**: A class depends on abstractions (interfaces). Implementations can be swapped without modifying the consumer. Testing uses mocks.

```java
// TIGHT coupling — OrderService directly creates EmailClient
class OrderService {
    private EmailClient client = new EmailClient("smtp.company.com");  // Hardcoded

    public void placeOrder(Order order) {
        // ... order logic ...
        client.send(order.getCustomerEmail(), "Order confirmed");
    }
}

// LOOSE coupling — OrderService depends on interface, injected by Spring
class OrderService {
    private final NotificationService notificationService;  // Interface

    public OrderService(NotificationService notificationService) {
        this.notificationService = notificationService;    // Injected
    }

    public void placeOrder(Order order) {
        // ... order logic ...
        notificationService.notify(order);
    }
}
```

With loose coupling, you can inject `EmailNotificationService` in production and `MockNotificationService` in tests. You can also switch to SMS or Slack notifications without touching `OrderService`. This is DIP and OCP working together.

⚡ **Follow-up Trap**: *"Is dependency injection the only way to achieve loose coupling?"* — No. Factory patterns, service locators, and event-driven architectures also decouple classes. But DI (especially constructor injection) is the most common and testable approach in modern Java backends.

---

## Quick Reference: OOP Concepts Cheat Sheet

| Concept | Key Insight |
|---|---|
| Encapsulation | Hide fields, expose contracts. Protects invariants. |
| Abstraction | Hide complexity, expose intent. Simplifies interaction. |
| Polymorphism | One interface, many implementations. Runtime dispatch. |
| Inheritance | is-a relationship. Use sparingly — prefer composition. |
| SRP | One class, one reason to change. Not "one method." |
| OCP | Extend via new classes, don't modify existing ones. |
| LSP | Subtypes must honor supertype's behavioral contract. |
| ISP | Small focused interfaces > one fat interface. |
| DIP | Depend on abstractions, not concretions. |
| `equals/hashCode` | Override both or neither. Same fields in both. |
| Immutability | `final` class + `final` fields + defensive copies. |
| Composition > Inheritance | has-a is more flexible than is-a. |
| Sealed classes (17+) | Restrict subtype set. Enables exhaustive pattern matching. |
| Records (16+) | Immutable data carriers with auto-generated methods. |

---

*End of Chapter 2 — Object-Oriented Programming (Design-Focused)*
