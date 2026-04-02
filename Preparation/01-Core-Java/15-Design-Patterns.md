# Chapter 15: Design Patterns — Backend-Focused

> "Design patterns are not blueprints you blindly follow — they are battle-tested vocabularies that help engineers communicate solutions. The worst code I've seen came from someone who memorized all 23 GoF patterns and used them all in one project." — A Staff Engineer during a design review

---

## Part 1: Theory Q&A

### Q1. What are design patterns and how are they categorized?

**Answer:**

Design patterns are **reusable solutions to commonly occurring problems** in software design. They are not finished code — they are templates that describe how to solve a problem in many different situations.

The Gang of Four (GoF) categorized 23 patterns into three groups:

| Category       | Purpose                                  | Examples                                      |
|----------------|------------------------------------------|-----------------------------------------------|
| **Creational** | Object creation mechanisms               | Singleton, Factory, Abstract Factory, Builder, Prototype |
| **Structural** | Composing classes/objects into larger structures | Adapter, Decorator, Facade, Proxy, Composite  |
| **Behavioral** | Communication and responsibility between objects | Strategy, Observer, Template Method, Command, Chain of Responsibility, Iterator, State |

**In backend development**, you also encounter architectural patterns:
- **Repository / DAO** — data access abstraction
- **Circuit Breaker** — resilience in distributed systems
- **CQRS** — separating reads from writes
- **Event Sourcing** — storing state changes as events

> **Trap Question:** "Should you use a design pattern for every problem?"
> No. Patterns add indirection and complexity. Use them when the problem genuinely matches. Premature abstraction is just as dangerous as no abstraction.

---

### Q2. Explain the Singleton pattern with all thread-safe variants.

**Answer:**

Singleton ensures **exactly one instance** of a class exists and provides a global access point to it.

**Variant 1: Eager Initialization**

```java
public class EagerSingleton {
    private static final EagerSingleton INSTANCE = new EagerSingleton();

    private EagerSingleton() {}

    public static EagerSingleton getInstance() {
        return INSTANCE;
    }
}
```
- Instance created at class loading time
- Thread-safe by default (JVM guarantees static initialization is thread-safe)
- Downside: instance created even if never used

**Variant 2: Lazy Initialization (Not Thread-Safe)**

```java
public class LazySingleton {
    private static LazySingleton instance;

    private LazySingleton() {}

    public static LazySingleton getInstance() {
        if (instance == null) {
            instance = new LazySingleton(); // Race condition!
        }
        return instance;
    }
}
```
- Two threads can both see `instance == null` and create two instances

**Variant 3: Synchronized Method (Thread-Safe, Slow)**

```java
public static synchronized LazySingleton getInstance() {
    if (instance == null) {
        instance = new LazySingleton();
    }
    return instance;
}
```
- Thread-safe but every call pays the synchronization cost, even after instance exists

**Variant 4: Double-Checked Locking (DCL)**

```java
public class DCLSingleton {
    private static volatile DCLSingleton instance; // volatile is CRITICAL

    private DCLSingleton() {}

    public static DCLSingleton getInstance() {
        if (instance == null) {                    // First check (no lock)
            synchronized (DCLSingleton.class) {
                if (instance == null) {            // Second check (with lock)
                    instance = new DCLSingleton();
                }
            }
        }
        return instance;
    }
}
```
- `volatile` prevents instruction reordering — without it, another thread may see a partially constructed object
- Only synchronizes during first creation

**Variant 5: Initialization-on-Demand Holder (Bill Pugh)**

```java
public class HolderSingleton {
    private HolderSingleton() {}

    private static class Holder {
        private static final HolderSingleton INSTANCE = new HolderSingleton();
    }

    public static HolderSingleton getInstance() {
        return Holder.INSTANCE;
    }
}
```
- Inner class is not loaded until `getInstance()` is called → lazy
- JVM guarantees class loading is thread-safe → no locks needed
- **Best approach for most cases**

**Variant 6: Enum Singleton (Joshua Bloch's Recommendation)**

```java
public enum EnumSingleton {
    INSTANCE;

    public void doSomething() {
        System.out.println("Singleton via enum");
    }
}
```
- JVM guarantees only one instance, even against reflection and serialization
- Cannot do lazy initialization
- **Most robust variant**

| Variant          | Lazy? | Thread-Safe? | Reflection-Safe? | Serialization-Safe? |
|------------------|-------|--------------|-------------------|---------------------|
| Eager            | No    | Yes          | No                | No                  |
| Synchronized     | Yes   | Yes          | No                | No                  |
| DCL              | Yes   | Yes          | No                | No                  |
| Holder (Bill Pugh)| Yes  | Yes          | No                | No                  |
| Enum             | No    | Yes          | Yes               | Yes                 |

---

### Q3. How can Singleton be broken, and how do you prevent it?

**Answer:**

**Attack 1: Reflection**

```java
Constructor<DCLSingleton> constructor = DCLSingleton.class.getDeclaredConstructor();
constructor.setAccessible(true);
DCLSingleton reflectedInstance = constructor.newInstance(); // Second instance!
```

**Prevention:** Throw exception in constructor if instance already exists:

```java
private DCLSingleton() {
    if (instance != null) {
        throw new IllegalStateException("Singleton already constructed");
    }
}
```

**Attack 2: Serialization**

```java
// Serialize
ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream("singleton.ser"));
out.writeObject(instance);

// Deserialize — creates NEW instance
ObjectInputStream in = new ObjectInputStream(new FileInputStream("singleton.ser"));
DCLSingleton deserialized = (DCLSingleton) in.readObject(); // Different object!
```

**Prevention:** Implement `readResolve()`:

```java
protected Object readResolve() {
    return getInstance();
}
```

**Attack 3: Cloning**

```java
DCLSingleton cloned = (DCLSingleton) instance.clone(); // New instance!
```

**Prevention:** Override `clone()` to throw or return the same instance:

```java
@Override
protected Object clone() throws CloneNotSupportedException {
    throw new CloneNotSupportedException("Singleton cannot be cloned");
}
```

> **Interview trap:** "Which Singleton variant is immune to all three attacks?" → **Enum Singleton**. The JVM prevents reflection on enum constructors, handles serialization natively, and enums don't support cloning.

---

### Q4. Explain the Factory Method pattern with a Java example.

**Answer:**

Factory Method defines an interface for creating objects but lets subclasses decide which class to instantiate. It promotes **loose coupling** — the client code doesn't know the concrete class.

```java
// Product interface
public interface Notification {
    void send(String message);
}

// Concrete products
public class EmailNotification implements Notification {
    @Override
    public void send(String message) {
        System.out.println("Email: " + message);
    }
}

public class SMSNotification implements Notification {
    @Override
    public void send(String message) {
        System.out.println("SMS: " + message);
    }
}

public class PushNotification implements Notification {
    @Override
    public void send(String message) {
        System.out.println("Push: " + message);
    }
}

// Factory
public class NotificationFactory {
    public static Notification createNotification(String type) {
        return switch (type.toUpperCase()) {
            case "EMAIL" -> new EmailNotification();
            case "SMS"   -> new SMSNotification();
            case "PUSH"  -> new PushNotification();
            default -> throw new IllegalArgumentException("Unknown type: " + type);
        };
    }
}

// Client — doesn't know concrete classes
Notification notification = NotificationFactory.createNotification("EMAIL");
notification.send("Hello World");
```

**Why not just `new EmailNotification()`?**
- Client code couples to concrete class
- Adding a new type requires changing client code
- Factory centralizes creation logic

> **Follow-up trap:** "Is this actually the Factory Method pattern from GoF?" Strictly speaking, GoF Factory Method uses inheritance — a creator class with an abstract method that subclasses override. What we commonly call "Factory" in practice is often a **Simple Factory** or **Static Factory Method**.

---

### Q5. Abstract Factory vs Factory Method — when to use which?

**Answer:**

| Aspect               | Factory Method                          | Abstract Factory                        |
|----------------------|------------------------------------------|------------------------------------------|
| **Creates**          | One product                              | Family of related products               |
| **Mechanism**        | Inheritance (subclass overrides method)  | Composition (factory object passed around)|
| **Complexity**       | Simpler                                  | More complex                             |
| **Use when**         | You need to delegate creation of one type | You need consistent families of objects  |

**Abstract Factory Example:** UI toolkit that creates buttons + checkboxes for different OS:

```java
public interface UIFactory {
    Button createButton();
    Checkbox createCheckbox();
}

public class WindowsUIFactory implements UIFactory {
    public Button createButton()     { return new WindowsButton(); }
    public Checkbox createCheckbox() { return new WindowsCheckbox(); }
}

public class MacUIFactory implements UIFactory {
    public Button createButton()     { return new MacButton(); }
    public Checkbox createCheckbox() { return new MacCheckbox(); }
}

// Client works with factory — doesn't know Windows/Mac details
public class Application {
    private final UIFactory factory;

    public Application(UIFactory factory) {
        this.factory = factory;
    }

    public void render() {
        Button btn = factory.createButton();
        Checkbox chk = factory.createCheckbox();
        btn.render();
        chk.render();
    }
}
```

> **Rule of thumb:** If you need ONE product → Factory Method. If you need a **family of products** that must be consistent → Abstract Factory.

---

### Q6. Builder pattern — solving the telescoping constructor problem.

**Answer:**

Telescoping constructors happen when a class has many optional parameters:

```java
// Anti-pattern: telescoping constructors
public User(String name) { ... }
public User(String name, String email) { ... }
public User(String name, String email, int age) { ... }
public User(String name, String email, int age, String phone) { ... }
// Impossible to maintain with 10+ fields
```

**Manual Builder:**

```java
public class User {
    private final String name;    // required
    private final String email;   // required
    private final int age;        // optional
    private final String phone;   // optional

    private User(Builder builder) {
        this.name  = builder.name;
        this.email = builder.email;
        this.age   = builder.age;
        this.phone = builder.phone;
    }

    public static class Builder {
        private final String name;   // required
        private final String email;  // required
        private int age;
        private String phone;

        public Builder(String name, String email) {
            this.name  = name;
            this.email = email;
        }

        public Builder age(int age)       { this.age = age; return this; }
        public Builder phone(String phone) { this.phone = phone; return this; }

        public User build() {
            // Validation here
            if (age < 0) throw new IllegalStateException("Age cannot be negative");
            return new User(this);
        }
    }
}

// Usage — clear, readable, immutable
User user = new User.Builder("Alice", "alice@mail.com")
        .age(30)
        .phone("+1234567890")
        .build();
```

**With Lombok:**

```java
@Builder
@Getter
@ToString
public class User {
    private final String name;
    private final String email;
    @Builder.Default private final int age = 0;
    private final String phone;
}

User user = User.builder()
        .name("Alice")
        .email("alice@mail.com")
        .age(30)
        .build();
```

> **Trap question:** "Can a Builder create mutable objects?" Yes, but the pattern is most valuable for **immutable** objects. If the object is mutable, setters might suffice.

---

### Q7. Prototype pattern — clone(), shallow vs deep copy.

**Answer:**

Prototype creates new objects by **cloning an existing instance** instead of calling constructors. Useful when object creation is expensive (DB call, network fetch, complex computation).

```java
public class GameConfig implements Cloneable {
    private String mapName;
    private List<String> weapons;

    @Override
    public GameConfig clone() {
        try {
            GameConfig copy = (GameConfig) super.clone();
            // Deep copy mutable fields
            copy.weapons = new ArrayList<>(this.weapons);
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(); // Won't happen — we implement Cloneable
        }
    }
}
```

| Copy Type        | Primitive Fields | Reference Fields               |
|------------------|------------------|---------------------------------|
| **Shallow Copy** | Copied           | Same reference (shared)         |
| **Deep Copy**    | Copied           | New independent copy            |

**Shallow copy trap:**

```java
GameConfig original = new GameConfig("Map1", Arrays.asList("Sword", "Bow"));
GameConfig shallow = (GameConfig) super.clone();
shallow.getWeapons().add("Axe"); // Modifies original's list too!
```

> **In practice**, prefer copy constructors or serialization-based deep copy over `Cloneable`, which is considered a broken API by Joshua Bloch.

---

### Q8. Strategy pattern — replacing if/else chains.

**Answer:**

Strategy lets you define a **family of algorithms**, put each in its own class, and make them interchangeable at runtime.

**Problem — the if/else disaster:**

```java
// Don't do this
public double calculateFee(String paymentType, double amount) {
    if (paymentType.equals("CREDIT_CARD")) {
        return amount * 0.03;
    } else if (paymentType.equals("PAYPAL")) {
        return amount * 0.025;
    } else if (paymentType.equals("CRYPTO")) {
        return amount * 0.01;
    } else if (paymentType.equals("BANK_TRANSFER")) {
        return amount * 0.005;
    }
    throw new IllegalArgumentException("Unknown type");
}
```

**Solution — Strategy pattern:**

```java
// Strategy interface
@FunctionalInterface
public interface PaymentStrategy {
    double calculateFee(double amount);
}

// Concrete strategies
public class CreditCardPayment implements PaymentStrategy {
    @Override
    public double calculateFee(double amount) { return amount * 0.03; }
}

public class PayPalPayment implements PaymentStrategy {
    @Override
    public double calculateFee(double amount) { return amount * 0.025; }
}

public class CryptoPayment implements PaymentStrategy {
    @Override
    public double calculateFee(double amount) { return amount * 0.01; }
}

// Context
public class PaymentProcessor {
    private PaymentStrategy strategy;

    public PaymentProcessor(PaymentStrategy strategy) {
        this.strategy = strategy;
    }

    public void setStrategy(PaymentStrategy strategy) {
        this.strategy = strategy;
    }

    public double process(double amount) {
        return strategy.calculateFee(amount);
    }
}

// Usage
PaymentProcessor processor = new PaymentProcessor(new CreditCardPayment());
System.out.println(processor.process(100.0)); // 3.0

processor.setStrategy(new CryptoPayment());
System.out.println(processor.process(100.0)); // 1.0
```

**With Java 8 lambdas (since it's a functional interface):**

```java
PaymentProcessor processor = new PaymentProcessor(amount -> amount * 0.03);
```

> **Follow-up trap:** "How does Strategy differ from State?" Strategy swaps algorithms externally. State changes behavior internally based on the object's current state.

---

### Q9. Observer pattern — event-driven, publish-subscribe.

**Answer:**

Observer defines a **one-to-many dependency** — when one object changes state, all dependents are notified.

**Custom Implementation:**

```java
// Observer interface
public interface EventListener {
    void onEvent(String eventType, String data);
}

// Subject (Publisher)
public class EventManager {
    private final Map<String, List<EventListener>> listeners = new HashMap<>();

    public void subscribe(String eventType, EventListener listener) {
        listeners.computeIfAbsent(eventType, k -> new ArrayList<>()).add(listener);
    }

    public void unsubscribe(String eventType, EventListener listener) {
        List<EventListener> subs = listeners.get(eventType);
        if (subs != null) subs.remove(listener);
    }

    public void notify(String eventType, String data) {
        List<EventListener> subs = listeners.getOrDefault(eventType, Collections.emptyList());
        for (EventListener listener : subs) {
            listener.onEvent(eventType, data);
        }
    }
}

// Concrete observers
public class EmailAlertListener implements EventListener {
    @Override
    public void onEvent(String eventType, String data) {
        System.out.println("Email alert: [" + eventType + "] " + data);
    }
}

public class LoggingListener implements EventListener {
    @Override
    public void onEvent(String eventType, String data) {
        System.out.println("Log: [" + eventType + "] " + data);
    }
}

// Usage
EventManager manager = new EventManager();
manager.subscribe("ORDER_PLACED", new EmailAlertListener());
manager.subscribe("ORDER_PLACED", new LoggingListener());
manager.notify("ORDER_PLACED", "Order #1234 by Alice");
```

**In Spring, this is built-in:**

```java
// Event
public class OrderPlacedEvent extends ApplicationEvent {
    private final String orderId;
    public OrderPlacedEvent(Object source, String orderId) {
        super(source);
        this.orderId = orderId;
    }
    public String getOrderId() { return orderId; }
}

// Publisher
@Service
public class OrderService {
    @Autowired private ApplicationEventPublisher publisher;

    public void placeOrder(Order order) {
        // ... save order
        publisher.publishEvent(new OrderPlacedEvent(this, order.getId()));
    }
}

// Listener
@Component
public class NotificationListener {
    @EventListener
    public void handleOrderPlaced(OrderPlacedEvent event) {
        System.out.println("Send notification for: " + event.getOrderId());
    }
}
```

> **Trap question:** "What's the difference between Observer and Pub-Sub?" In classic Observer, the subject knows its observers directly. In Pub-Sub, there's a **message broker** in between — publishers and subscribers are fully decoupled.

---

### Q10. Template Method pattern — algorithm skeleton.

**Answer:**

Template Method defines the **skeleton of an algorithm** in a base class, deferring some steps to subclasses.

```java
public abstract class DataProcessor {

    // Template method — defines the algorithm skeleton
    public final void process() {
        connect();
        fetchData();
        transformData();
        saveData();
        disconnect();
    }

    protected abstract void connect();
    protected abstract void fetchData();
    protected abstract void saveData();
    protected abstract void disconnect();

    // Hook — optional override
    protected void transformData() {
        // Default: no transformation
    }
}

public class MySQLProcessor extends DataProcessor {
    @Override protected void connect()    { System.out.println("Connecting to MySQL..."); }
    @Override protected void fetchData()  { System.out.println("SELECT * FROM ..."); }
    @Override protected void saveData()   { System.out.println("INSERT INTO ..."); }
    @Override protected void disconnect() { System.out.println("Closing MySQL connection"); }
}

public class MongoProcessor extends DataProcessor {
    @Override protected void connect()    { System.out.println("Connecting to MongoDB..."); }
    @Override protected void fetchData()  { System.out.println("db.collection.find()"); }
    @Override protected void saveData()   { System.out.println("db.collection.insertMany()"); }
    @Override protected void disconnect() { System.out.println("Closing MongoDB connection"); }

    @Override
    protected void transformData() {
        System.out.println("Transforming BSON to JSON...");
    }
}
```

> **Key detail:** The template method is `final` — subclasses cannot change the algorithm's structure, only individual steps.

---

### Q11. Decorator pattern — wrapping behavior dynamically.

**Answer:**

Decorator attaches **additional responsibilities** to an object dynamically, providing a flexible alternative to subclassing.

**Real-world Java example — I/O streams:**

```java
// Base: FileInputStream
// Decorated with: BufferedInputStream → DataInputStream
InputStream stream = new DataInputStream(
    new BufferedInputStream(
        new FileInputStream("data.bin")
    )
);
```

Each wrapper adds behavior — buffering, data type parsing — without modifying the original class.

**Custom example — notification decorator:**

```java
public interface Notifier {
    void send(String message);
}

public class BasicNotifier implements Notifier {
    @Override
    public void send(String message) {
        System.out.println("Basic notification: " + message);
    }
}

// Base decorator
public abstract class NotifierDecorator implements Notifier {
    protected final Notifier wrapped;

    public NotifierDecorator(Notifier wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public void send(String message) {
        wrapped.send(message);
    }
}

public class SMSDecorator extends NotifierDecorator {
    public SMSDecorator(Notifier wrapped) { super(wrapped); }

    @Override
    public void send(String message) {
        super.send(message);
        System.out.println("+ SMS: " + message);
    }
}

public class SlackDecorator extends NotifierDecorator {
    public SlackDecorator(Notifier wrapped) { super(wrapped); }

    @Override
    public void send(String message) {
        super.send(message);
        System.out.println("+ Slack: " + message);
    }
}

// Stack decorators
Notifier notifier = new SlackDecorator(new SMSDecorator(new BasicNotifier()));
notifier.send("Server is down!");
// Output:
// Basic notification: Server is down!
// + SMS: Server is down!
// + Slack: Server is down!
```

> **Trap question:** "When would you choose Decorator over inheritance?" When you need to combine behaviors dynamically. With inheritance, 3 features = 8 subclass combinations (2³). With Decorator, you just stack wrappers.

---

### Q12. Adapter pattern — incompatible interfaces.

**Answer:**

Adapter converts the interface of a class into another interface the client expects. It lets classes with incompatible interfaces work together.

**Scenario:** You have a new analytics service, but the legacy system uses an old API:

```java
// New interface your code expects
public interface AnalyticsService {
    void trackEvent(String event, Map<String, String> properties);
}

// Legacy third-party library you can't modify
public class LegacyTracker {
    public void logAction(String actionName, String metadata) {
        System.out.println("Legacy tracking: " + actionName + " | " + metadata);
    }
}

// Adapter bridges the gap
public class LegacyTrackerAdapter implements AnalyticsService {
    private final LegacyTracker legacyTracker;

    public LegacyTrackerAdapter(LegacyTracker legacyTracker) {
        this.legacyTracker = legacyTracker;
    }

    @Override
    public void trackEvent(String event, Map<String, String> properties) {
        String metadata = properties.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining(","));
        legacyTracker.logAction(event, metadata);
    }
}

// Client code works with AnalyticsService — doesn't know about LegacyTracker
AnalyticsService analytics = new LegacyTrackerAdapter(new LegacyTracker());
analytics.trackEvent("PAGE_VIEW", Map.of("page", "/home", "user", "alice"));
```

> **Java standard library adapters:** `Arrays.asList()` adapts an array to List interface. `Collections.enumeration()` adapts Iterator to Enumeration.

---

### Q13. Facade pattern — simplifying complex subsystems.

**Answer:**

Facade provides a **unified, simplified interface** to a complex subsystem.

```java
// Complex subsystem classes
public class VideoDecoder {
    public void decode(String filename) { System.out.println("Decoding video: " + filename); }
}
public class AudioExtractor {
    public void extract(String filename) { System.out.println("Extracting audio: " + filename); }
}
public class SubtitleParser {
    public void parse(String filename) { System.out.println("Parsing subtitles: " + filename); }
}
public class Renderer {
    public void render() { System.out.println("Rendering final output..."); }
}

// Facade — single entry point
public class VideoConversionFacade {
    private final VideoDecoder decoder = new VideoDecoder();
    private final AudioExtractor audio = new AudioExtractor();
    private final SubtitleParser subtitles = new SubtitleParser();
    private final Renderer renderer = new Renderer();

    public void convert(String filename) {
        decoder.decode(filename);
        audio.extract(filename);
        subtitles.parse(filename);
        renderer.render();
        System.out.println("Conversion complete!");
    }
}

// Client — doesn't need to know subsystem internals
new VideoConversionFacade().convert("movie.mp4");
```

> **Real-world:** Spring's `JdbcTemplate` is a facade over raw JDBC (Connection, Statement, ResultSet). SLF4J is a facade over logging implementations.

---

### Q14. Proxy pattern — lazy init, access control, Spring AOP.

**Answer:**

Proxy provides a **surrogate or placeholder** for another object to control access to it.

**Types of proxies:**
- **Virtual Proxy** — lazy initialization of expensive objects
- **Protection Proxy** — access control
- **Remote Proxy** — represent objects in different address spaces (RMI)
- **Logging/Caching Proxy** — add cross-cutting concerns

```java
// Subject
public interface DatabaseService {
    List<String> query(String sql);
}

// Real subject (expensive)
public class RealDatabaseService implements DatabaseService {
    public RealDatabaseService() {
        System.out.println("Opening database connection... (slow)");
    }

    @Override
    public List<String> query(String sql) {
        System.out.println("Executing: " + sql);
        return List.of("row1", "row2");
    }
}

// Proxy — lazy init + caching
public class DatabaseProxy implements DatabaseService {
    private RealDatabaseService realService; // Lazy
    private final Map<String, List<String>> cache = new HashMap<>();

    @Override
    public List<String> query(String sql) {
        if (cache.containsKey(sql)) {
            System.out.println("Cache hit for: " + sql);
            return cache.get(sql);
        }
        if (realService == null) {
            realService = new RealDatabaseService(); // Created only when needed
        }
        List<String> result = realService.query(sql);
        cache.put(sql, result);
        return result;
    }
}
```

**Spring AOP Proxies:**

Spring uses two types of proxies:
- **JDK Dynamic Proxy** — for interfaces (`Proxy.newProxyInstance()`)
- **CGLIB Proxy** — for concrete classes (generates a subclass at runtime)

```java
@Service
public class OrderService {
    @Transactional  // Spring wraps this with a proxy
    public void placeOrder(Order order) {
        // transaction begin (proxy handles)
        orderRepository.save(order);
        // transaction commit (proxy handles)
    }
}
```

> **Trap question:** "Why doesn't `@Transactional` work on private methods or self-invocations?" Because the proxy can't intercept private methods (CGLIB subclass can't override them), and self-calls bypass the proxy entirely — `this.method()` goes directly to the real object, not through the proxy.

---

### Q15. Chain of Responsibility — filter chains, validation pipelines.

**Answer:**

Chain of Responsibility passes a request along a **chain of handlers**. Each handler decides to process the request or pass it to the next handler.

```java
public abstract class RequestHandler {
    private RequestHandler next;

    public RequestHandler setNext(RequestHandler next) {
        this.next = next;
        return next; // For chaining
    }

    public void handle(HttpRequest request) {
        if (canHandle(request)) {
            doHandle(request);
        } else if (next != null) {
            next.handle(request);
        } else {
            System.out.println("Request unhandled: " + request);
        }
    }

    protected abstract boolean canHandle(HttpRequest request);
    protected abstract void doHandle(HttpRequest request);
}

public class AuthenticationHandler extends RequestHandler {
    @Override protected boolean canHandle(HttpRequest request) { return true; }

    @Override
    protected void doHandle(HttpRequest request) {
        if (request.getHeader("Authorization") == null) {
            throw new SecurityException("Missing auth token");
        }
        System.out.println("Auth passed");
        // Optionally pass to next
    }
}

public class RateLimitHandler extends RequestHandler {
    @Override protected boolean canHandle(HttpRequest request) { return true; }

    @Override
    protected void doHandle(HttpRequest request) {
        // Check rate limit
        System.out.println("Rate limit check passed");
    }
}

// Build chain
RequestHandler chain = new AuthenticationHandler();
chain.setNext(new RateLimitHandler())
     .setNext(new InputValidationHandler());
chain.handle(incomingRequest);
```

> **Real-world:** Servlet Filters, Spring Security filter chain, OkHttp interceptors, and Java exception handling (catch blocks form a chain).

---

### Q16. Command pattern — undo/redo, task queuing.

**Answer:**

Command encapsulates a **request as an object**, allowing parameterization, queuing, logging, and undo operations.

```java
// Command interface
public interface Command {
    void execute();
    void undo();
}

// Concrete commands
public class InsertTextCommand implements Command {
    private final StringBuilder document;
    private final String text;
    private final int position;

    public InsertTextCommand(StringBuilder document, String text, int position) {
        this.document = document;
        this.text = text;
        this.position = position;
    }

    @Override public void execute() { document.insert(position, text); }
    @Override public void undo()    { document.delete(position, position + text.length()); }
}

// Invoker with undo/redo support
public class TextEditor {
    private final StringBuilder document = new StringBuilder();
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void executeCommand(Command cmd) {
        cmd.execute();
        undoStack.push(cmd);
        redoStack.clear(); // New action invalidates redo history
    }

    public void undo() {
        if (!undoStack.isEmpty()) {
            Command cmd = undoStack.pop();
            cmd.undo();
            redoStack.push(cmd);
        }
    }

    public void redo() {
        if (!redoStack.isEmpty()) {
            Command cmd = redoStack.pop();
            cmd.execute();
            undoStack.push(cmd);
        }
    }

    public String getDocument() { return document.toString(); }
}
```

> **Backend use cases:** Job/task queues (each job is a Command object), transaction logs, macro recording.

---

### Q17. Iterator pattern — Java Iterable/Iterator contract.

**Answer:**

Iterator provides a way to access elements of a collection **sequentially without exposing the underlying structure**.

```java
public class NumberRange implements Iterable<Integer> {
    private final int start;
    private final int end;

    public NumberRange(int start, int end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public Iterator<Integer> iterator() {
        return new Iterator<>() {
            private int current = start;

            @Override public boolean hasNext() { return current <= end; }
            @Override public Integer next() {
                if (!hasNext()) throw new NoSuchElementException();
                return current++;
            }
        };
    }
}

// Now works with for-each
for (int num : new NumberRange(1, 5)) {
    System.out.println(num); // 1, 2, 3, 4, 5
}
```

**Contract:**
- `Iterable<T>` → has `iterator()` method → enables for-each loop
- `Iterator<T>` → has `hasNext()`, `next()`, `remove()` (optional)

> **Trap question:** "What happens if you modify a collection while iterating?" `ConcurrentModificationException` with fail-fast iterators (ArrayList, HashMap). Use `Iterator.remove()` or a `ConcurrentHashMap` to avoid this.

---

### Q18. State pattern vs Strategy pattern — how they differ.

**Answer:**

Both involve delegating behavior to another object, but they solve **different problems**:

| Aspect          | Strategy                           | State                                    |
|-----------------|-------------------------------------|------------------------------------------|
| **Intent**      | Choose algorithm at will            | Change behavior when internal state changes |
| **Who decides** | Client picks the strategy           | Object transitions itself                |
| **Transitions** | External — client calls `setStrategy()` | Internal — state objects trigger transitions |
| **Awareness**   | Strategies don't know each other    | States know about other states           |
| **Example**     | Sorting algorithm selection         | Order: CREATED → PAID → SHIPPED → DELIVERED |

**State pattern example:**

```java
public interface OrderState {
    void next(Order order);
    void prev(Order order);
    String getStatus();
}

public class PaidState implements OrderState {
    @Override
    public void next(Order order) {
        order.setState(new ShippedState());
    }

    @Override
    public void prev(Order order) {
        order.setState(new CreatedState());
    }

    @Override
    public String getStatus() { return "PAID"; }
}

public class Order {
    private OrderState state = new CreatedState();

    public void setState(OrderState state) { this.state = state; }
    public void nextStep()   { state.next(this); }
    public void prevStep()   { state.prev(this); }
    public String getStatus() { return state.getStatus(); }
}
```

> **Memory aid:** Strategy = *what* to do (chosen externally). State = *how to behave* (based on current internal state).

---

### Q19. Repository pattern vs DAO pattern.

**Answer:**

| Aspect           | DAO                                    | Repository                              |
|------------------|----------------------------------------|------------------------------------------|
| **Abstraction level** | Close to database (table-centric) | Close to domain (aggregate-centric)      |
| **Returns**      | Database entities / rows               | Domain objects                           |
| **Naming**       | `UserDao.findById()`                   | `UserRepository.findByUsername()`         |
| **DDD alignment**| Not part of DDD                        | Core DDD concept                         |
| **Queries**      | SQL/JPQL focused                       | Domain-language focused                  |

```java
// DAO — data-access focused
public interface UserDao {
    void insert(UserEntity entity);
    UserEntity findById(long id);
    List<UserEntity> findAll();
    void update(UserEntity entity);
    void delete(long id);
}

// Repository — domain focused
public interface UserRepository {
    User findByUsername(String username);
    List<User> findActiveUsers();
    void save(User user);  // Handles both insert and update
}
```

> **In Spring Data JPA**, `JpaRepository` is technically a hybrid — it uses DAO-like method signatures but is called "Repository." The naming can be confusing, but Spring's convention leans toward the Repository pattern.

---

### Q20. Dependency Injection as a pattern.

**Answer:**

DI is a form of **Inversion of Control** — instead of a class creating its own dependencies, they are provided (injected) from outside.

**Three types of injection:**

```java
// 1. Constructor Injection (RECOMMENDED)
@Service
public class OrderService {
    private final PaymentGateway paymentGateway;
    private final InventoryService inventoryService;

    // Spring injects these automatically
    public OrderService(PaymentGateway paymentGateway, InventoryService inventoryService) {
        this.paymentGateway = paymentGateway;
        this.inventoryService = inventoryService;
    }
}

// 2. Setter Injection
@Service
public class OrderService {
    private PaymentGateway paymentGateway;

    @Autowired
    public void setPaymentGateway(PaymentGateway paymentGateway) {
        this.paymentGateway = paymentGateway;
    }
}

// 3. Field Injection (NOT RECOMMENDED)
@Service
public class OrderService {
    @Autowired
    private PaymentGateway paymentGateway; // Can't be final, hard to test
}
```

**Why Constructor Injection is preferred:**
- Dependencies are `final` → immutable, clear contract
- Impossible to create an object without required dependencies
- Easy to unit test — just pass mocks to the constructor
- No reflection needed

> **Trap question:** "What if constructor injection creates a circular dependency?" Spring throws `BeanCurrentlyInCreationException`. Fix it by redesigning (extract shared logic to a third service) or use `@Lazy` on one of the dependencies.

---

### Q21. MVC pattern in backend context.

**Answer:**

MVC separates an application into three interconnected components:

| Component   | Responsibility                     | Spring Equivalent          |
|-------------|------------------------------------|-----------------------------|
| **Model**   | Data and business logic            | Entity + Service + Repository |
| **View**    | Presentation / response formatting | JSON response / Thymeleaf  |
| **Controller** | Handles requests, delegates to Model | `@RestController`          |

```java
// Controller — handles HTTP, delegates to service
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }
}

// Service (Model — business logic)
@Service
public class UserService {
    private final UserRepository userRepository;

    public UserDTO getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        return UserMapper.toDTO(user);
    }
}
```

> In REST APIs, the "View" is typically the **serialized JSON response**, not a template. Some argue REST APIs follow more of a "Model-Controller" pattern since the view is just data.

---

### Q22. Circuit Breaker pattern — Resilience4j.

**Answer:**

Circuit Breaker prevents a system from **repeatedly calling a failing service**, giving it time to recover.

**Three states:**

```
CLOSED → (failures exceed threshold) → OPEN → (wait duration) → HALF_OPEN → (test call succeeds) → CLOSED
                                                                           → (test call fails)   → OPEN
```

| State       | Behavior                                              |
|-------------|-------------------------------------------------------|
| **Closed**  | Requests flow normally. Failures are counted.         |
| **Open**    | All requests fail immediately (fast-fail). No calls to downstream. |
| **Half-Open** | A limited number of test requests are allowed through. |

**Resilience4j example:**

```java
@Service
public class PaymentService {
    private final RestTemplate restTemplate;

    @CircuitBreaker(name = "paymentService", fallbackMethod = "paymentFallback")
    public PaymentResponse processPayment(PaymentRequest request) {
        return restTemplate.postForObject(
                "http://payment-gateway/api/pay", request, PaymentResponse.class);
    }

    private PaymentResponse paymentFallback(PaymentRequest request, Throwable t) {
        // Queue for retry, return cached response, or graceful degradation
        return new PaymentResponse("PENDING", "Payment queued for retry");
    }
}
```

**Configuration:**

```yaml
resilience4j.circuitbreaker:
  instances:
    paymentService:
      failureRateThreshold: 50           # Open if 50%+ calls fail
      waitDurationInOpenState: 30000      # Wait 30s before half-open
      slidingWindowSize: 10              # Evaluate last 10 calls
      permittedNumberOfCallsInHalfOpenState: 3  # Allow 3 test calls
```

> **Trap question:** "Should you use Circuit Breaker for database calls?" Yes, if the database is remote/shared. No, if it's an embedded database. The pattern is for **network boundaries** where transient failures are expected.

---

### Q23. CQRS (Command Query Responsibility Segregation).

**Answer:**

CQRS separates **read operations** (queries) from **write operations** (commands) into different models.

```
Traditional:     User → [Single Model] → Database

CQRS:            User → Command Model → Write DB
                  User ← Query Model  ← Read DB (optimized views)
```

**Why?**
- Read and write patterns are fundamentally different — reads are frequent and need speed; writes need consistency
- Different scaling — read replicas vs write master
- Read models can be denormalized for fast queries

```java
// Command side
public class CreateOrderCommand {
    private String customerId;
    private List<OrderItem> items;
}

@Service
public class OrderCommandService {
    public void handle(CreateOrderCommand cmd) {
        // Validate, apply business rules, persist
        Order order = new Order(cmd.getCustomerId(), cmd.getItems());
        orderWriteRepository.save(order);
        eventPublisher.publish(new OrderCreatedEvent(order));
    }
}

// Query side — separate, optimized model
@Service
public class OrderQueryService {
    public OrderSummaryDTO getOrderSummary(String orderId) {
        // Read from denormalized view/table optimized for this query
        return orderReadRepository.findSummaryById(orderId);
    }
}
```

> **Caution:** CQRS adds significant complexity. Use it only when read/write patterns are drastically different (e.g., 1000:1 read-to-write ratio).

---

### Q24. Event Sourcing basics.

**Answer:**

Event Sourcing stores the **sequence of state-changing events** rather than the current state. The current state is derived by replaying events.

```
Traditional:  UPDATE account SET balance = 900 WHERE id = 1;
              (Previous state is LOST)

Event Sourcing:
  Event 1: AccountCreated { id: 1, balance: 1000 }
  Event 2: MoneyWithdrawn { id: 1, amount: 100 }
  Event 3: MoneyDeposited { id: 1, amount: 50 }
  Current state = replay(events) → balance = 950
```

```java
// Events
public sealed interface AccountEvent permits AccountCreated, MoneyDeposited, MoneyWithdrawn {}

public record AccountCreated(String accountId, double initialBalance) implements AccountEvent {}
public record MoneyDeposited(String accountId, double amount) implements AccountEvent {}
public record MoneyWithdrawn(String accountId, double amount) implements AccountEvent {}

// Aggregate — rebuild state from events
public class BankAccount {
    private String accountId;
    private double balance;

    public static BankAccount replay(List<AccountEvent> events) {
        BankAccount account = new BankAccount();
        for (AccountEvent event : events) {
            account.apply(event);
        }
        return account;
    }

    private void apply(AccountEvent event) {
        switch (event) {
            case AccountCreated e -> { this.accountId = e.accountId(); this.balance = e.initialBalance(); }
            case MoneyDeposited e -> this.balance += e.amount();
            case MoneyWithdrawn e -> this.balance -= e.amount();
        }
    }
}
```

**Benefits:** Full audit trail, time-travel debugging, temporal queries ("what was the balance on March 1?")

**Drawbacks:** Complexity, event versioning challenges, eventual consistency, storage growth

> Event Sourcing is often paired with CQRS — events feed into read-optimized projections.

---

### Q25. Anti-patterns — when NOT to use patterns.

**Answer:**

| Anti-Pattern         | Description                                     | Symptom                                       |
|----------------------|--------------------------------------------------|-----------------------------------------------|
| **God Object**       | One class does everything                        | 3000+ line class with 50+ methods             |
| **Spaghetti Code**   | No structure, tangled control flow               | Can't trace execution path                    |
| **Lava Flow**        | Dead code nobody dares remove                    | "Don't touch it, it might break something"    |
| **Golden Hammer**    | Using one pattern/tool for everything            | "Everything looks like a nail"                |
| **Premature Abstraction** | Abstracting before you have a second use case | Interfaces with one implementation            |

**When NOT to use patterns:**
- **Singleton:** When you need testability (Singletons are hidden global state). Prefer DI.
- **Observer:** When order of notification matters or you need guaranteed delivery. Use a proper message queue instead.
- **Factory:** For a class with a single simple constructor. A `new` is fine.
- **Strategy:** When you'll only ever have one algorithm. A simple method is enough.
- **Decorator:** When the stacking order doesn't matter and you just need AOP. Spring AOP is simpler.

> **Rule of three:** Don't abstract until you've seen the same problem three times. The first time, just solve it. The second time, note the duplication. The third time, *now* create the pattern.

---

## Part 2: Scenario-Based Q&A

### Q1. "You have 5 payment methods each with different logic. Design without if/else."

**Answer:**

This is a textbook **Strategy pattern** application — with a **registry** for clean lookup.

```java
@FunctionalInterface
public interface PaymentStrategy {
    PaymentResult process(PaymentRequest request);
}

@Component
public class CreditCardPayment implements PaymentStrategy {
    @Override
    public PaymentResult process(PaymentRequest request) {
        // Credit card specific: tokenization, 3D Secure, etc.
        return new PaymentResult(true, "CC-" + UUID.randomUUID());
    }
}

@Component
public class PayPalPayment implements PaymentStrategy { /* ... */ }

@Component
public class CryptoPayment implements PaymentStrategy { /* ... */ }

// Registry — maps type to strategy, eliminates if/else and switch
@Component
public class PaymentStrategyRegistry {
    private final Map<PaymentType, PaymentStrategy> strategies;

    public PaymentStrategyRegistry(List<PaymentStrategy> strategyList) {
        strategies = new EnumMap<>(PaymentType.class);
        // Register via convention or annotation
        strategies.put(PaymentType.CREDIT_CARD, findStrategy(strategyList, CreditCardPayment.class));
        strategies.put(PaymentType.PAYPAL, findStrategy(strategyList, PayPalPayment.class));
        strategies.put(PaymentType.CRYPTO, findStrategy(strategyList, CryptoPayment.class));
    }

    public PaymentStrategy getStrategy(PaymentType type) {
        PaymentStrategy strategy = strategies.get(type);
        if (strategy == null) throw new UnsupportedPaymentException(type);
        return strategy;
    }

    private PaymentStrategy findStrategy(List<PaymentStrategy> list, Class<?> clazz) {
        return list.stream().filter(clazz::isInstance).findFirst().orElseThrow();
    }
}

// Usage in service — clean, no if/else
@Service
public class PaymentService {
    private final PaymentStrategyRegistry registry;

    public PaymentResult pay(PaymentType type, PaymentRequest request) {
        return registry.getStrategy(type).process(request);
    }
}
```

**Trade-offs:**
- Adding a new payment method = add one class + register it. Zero changes to existing code (**Open/Closed Principle**)
- Slightly more classes, but each is focused and testable

> **Follow-up trap:** "What if some payment methods need different dependencies?" Each Strategy implementation is a Spring bean — it can `@Autowire` whatever it needs independently.

---

### Q2. "Your Singleton creates two instances in a multithreaded environment."

**Answer:**

This is the classic **broken Double-Checked Locking** problem — missing `volatile`.

**Broken code:**

```java
public class BrokenSingleton {
    private static BrokenSingleton instance; // BUG: no volatile

    public static BrokenSingleton getInstance() {
        if (instance == null) {
            synchronized (BrokenSingleton.class) {
                if (instance == null) {
                    instance = new BrokenSingleton(); // Instruction reordering!
                }
            }
        }
        return instance;
    }
}
```

**Why it breaks:** `instance = new BrokenSingleton()` is not atomic. The JVM can reorder it as:
1. Allocate memory
2. Assign reference to `instance` ← another thread sees non-null but **uninitialized** object
3. Call constructor

**Fix:** Add `volatile`:

```java
private static volatile BrokenSingleton instance;
```

`volatile` prevents instruction reordering and ensures happens-before guarantee.

**Even better fix:** Use Bill Pugh's Holder pattern:

```java
public class Singleton {
    private Singleton() {}
    private static class Holder {
        private static final Singleton INSTANCE = new Singleton();
    }
    public static Singleton getInstance() { return Holder.INSTANCE; }
}
```

> **Follow-up:** "Can two instances still be created with the volatile fix?" Not through normal code paths. But reflection can break it (see Q3 in Theory).

---

### Q3. "A team member created 15 constructors for one class."

**Answer:**

This is the **telescoping constructor anti-pattern**. Apply the **Builder pattern**.

```java
// Before — unreadable, error-prone (which String is which?)
Report report = new Report("Q1 Sales", "PDF", true, false, "Alice",
        "Finance", LocalDate.now(), null, 72, true, "A4", false, null, true, "footer.txt");

// After — self-documenting
Report report = Report.builder()
        .title("Q1 Sales")
        .format("PDF")
        .includeCharts(true)
        .author("Alice")
        .department("Finance")
        .generatedDate(LocalDate.now())
        .dpi(72)
        .landscape(true)
        .pageSize("A4")
        .includeFooter(true)
        .footerTemplate("footer.txt")
        .build();
```

The Builder's `build()` method should **validate state** before creating the object:

```java
public Report build() {
    if (title == null || title.isBlank()) throw new IllegalStateException("Title required");
    if (dpi != null && dpi < 72) throw new IllegalStateException("DPI must be >= 72");
    if ("PDF".equals(format) && includeCharts && dpi == null) {
        throw new IllegalStateException("DPI required for PDF with charts");
    }
    return new Report(this);
}
```

> **Trade-off:** More upfront code, but the 15-constructor class was already more code — and far more dangerous.

---

### Q4. "You need to add logging to 20 service methods without modifying them."

**Answer:**

Use **AOP (Aspect-Oriented Programming)** — which is the Decorator/Proxy pattern applied through Spring's proxy mechanism.

```java
@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    @Around("execution(* com.myapp.service.*.*(..))")
    public Object logMethodExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = joinPoint.getSignature().toShortString();
        log.info("→ Entering: {} with args: {}", method, joinPoint.getArgs());

        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            long elapsed = System.currentTimeMillis() - start;
            log.info("← Exiting: {} ({}ms) returned: {}", method, elapsed, result);
            return result;
        } catch (Exception e) {
            log.error("✗ Exception in {}: {}", method, e.getMessage());
            throw e;
        }
    }
}
```

**Zero changes** to any of the 20 service methods. Spring creates proxy wrappers around each bean.

> **Follow-up trap:** "Why doesn't this work for private methods?" Spring AOP works through proxies — either JDK dynamic proxy (interface-based) or CGLIB (subclass-based). Neither can intercept private methods. For that, you'd need compile-time weaving with AspectJ.

---

### Q5. "Your notification system needs email, SMS, push, Slack."

**Answer:**

Combine **Strategy** (different notification channels) + **Factory** (channel creation) + **Composite** (send to multiple channels).

```java
public interface NotificationChannel {
    void send(String userId, String message);
    boolean supports(String channelType);
}

@Component
public class EmailChannel implements NotificationChannel {
    @Override public void send(String userId, String message) { /* send email */ }
    @Override public boolean supports(String type) { return "EMAIL".equals(type); }
}

@Component
public class SlackChannel implements NotificationChannel {
    @Override public void send(String userId, String message) { /* send Slack */ }
    @Override public boolean supports(String type) { return "SLACK".equals(type); }
}

// SMS and Push similarly...

@Service
public class NotificationService {
    private final List<NotificationChannel> channels;

    public NotificationService(List<NotificationChannel> channels) {
        this.channels = channels;
    }

    public void notify(String userId, String message, Set<String> channelTypes) {
        channels.stream()
                .filter(ch -> channelTypes.stream().anyMatch(ch::supports))
                .forEach(ch -> ch.send(userId, message));
    }
}

// Usage
notificationService.notify("user123", "Your order shipped!", Set.of("EMAIL", "PUSH"));
```

> Adding Slack = add one `@Component` class. No changes to `NotificationService`.

---

### Q6. "A microservice keeps calling a failing downstream service."

**Answer:**

Apply the **Circuit Breaker pattern** to stop cascading failures.

**Without Circuit Breaker:**
```
Service A → Service B (down) → timeout 30s → retry → timeout 30s → thread pool exhausted → Service A crashes
```

**With Circuit Breaker:**
```
Service A → Circuit Breaker [CLOSED] → Service B (down) → failure counted
  ... after threshold ...
Service A → Circuit Breaker [OPEN] → immediate fallback (no call to Service B)
  ... after wait duration ...
Service A → Circuit Breaker [HALF_OPEN] → test call → if success → CLOSED
```

```java
@Service
public class InventoryServiceClient {

    @CircuitBreaker(name = "inventory", fallbackMethod = "inventoryFallback")
    @Retry(name = "inventory")
    @TimeLimiter(name = "inventory")
    public CompletableFuture<InventoryStatus> checkStock(String productId) {
        return CompletableFuture.supplyAsync(() ->
            restTemplate.getForObject("/api/inventory/" + productId, InventoryStatus.class));
    }

    private CompletableFuture<InventoryStatus> inventoryFallback(String productId, Throwable t) {
        // Return cached/default data or queue for later
        return CompletableFuture.completedFuture(InventoryStatus.unknown(productId));
    }
}
```

**Trade-offs:**
- Need to choose thresholds carefully — too aggressive and you'll open the circuit on normal spikes
- Fallback logic can become complex
- Need monitoring to track circuit state changes

---

### Q7. "Your application creates expensive DB connections repeatedly."

**Answer:**

Use the **Proxy + Object Pool** pattern. In practice, use a connection pool library like **HikariCP**.

```java
// Conceptual proxy
public class ConnectionPoolProxy implements DataSource {
    private final Queue<Connection> pool;
    private final int maxSize;

    public ConnectionPoolProxy(int maxSize, String url) {
        this.maxSize = maxSize;
        this.pool = new ConcurrentLinkedQueue<>();
        // Pre-create connections
        for (int i = 0; i < maxSize; i++) {
            pool.offer(DriverManager.getConnection(url));
        }
    }

    @Override
    public Connection getConnection() {
        Connection conn = pool.poll();
        if (conn == null) throw new RuntimeException("Pool exhausted");
        return new ConnectionWrapper(conn, pool); // Wrapper returns to pool on close()
    }
}
```

**In Spring Boot — just configure HikariCP:**

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/mydb
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
```

> **Follow-up trap:** "What's the default pool size in Spring Boot?" HikariCP defaults to **10**. A common formula: `pool_size = (core_count * 2) + effective_spindle_count` (usually ~10-20 for most apps).

---

### Q8. "You need to support undo/redo in a text editor backend."

**Answer:**

**Command pattern** with an undo stack and redo stack.

```java
public interface EditorCommand {
    void execute();
    void undo();
    String description();
}

public class DeleteLineCommand implements EditorCommand {
    private final Document doc;
    private final int lineNumber;
    private String deletedContent; // Saved for undo

    public DeleteLineCommand(Document doc, int lineNumber) {
        this.doc = doc;
        this.lineNumber = lineNumber;
    }

    @Override
    public void execute() {
        this.deletedContent = doc.getLine(lineNumber);
        doc.removeLine(lineNumber);
    }

    @Override
    public void undo() {
        doc.insertLine(lineNumber, deletedContent);
    }

    @Override
    public String description() { return "Delete line " + lineNumber; }
}

public class EditorHistory {
    private final Deque<EditorCommand> undoStack = new ArrayDeque<>();
    private final Deque<EditorCommand> redoStack = new ArrayDeque<>();

    public void execute(EditorCommand cmd) {
        cmd.execute();
        undoStack.push(cmd);
        redoStack.clear();
    }

    public void undo() {
        if (undoStack.isEmpty()) return;
        EditorCommand cmd = undoStack.pop();
        cmd.undo();
        redoStack.push(cmd);
    }

    public void redo() {
        if (redoStack.isEmpty()) return;
        EditorCommand cmd = redoStack.pop();
        cmd.execute();
        undoStack.push(cmd);
    }
}
```

> **Trade-off:** Every command must store enough state to reverse itself, which can be memory-intensive for large operations.

---

### Q9. "Multiple services need to react when an order is placed."

**Answer:**

**Observer / Event-Driven architecture.** In a monolith, use Spring Events. In microservices, use a message broker (Kafka, RabbitMQ).

```java
// Event
public record OrderPlacedEvent(String orderId, String customerId, BigDecimal total, Instant timestamp) {}

// Publisher
@Service
public class OrderService {
    private final ApplicationEventPublisher events;

    @Transactional
    public Order placeOrder(CreateOrderRequest request) {
        Order order = orderRepository.save(mapToOrder(request));
        events.publishEvent(new OrderPlacedEvent(
                order.getId(), order.getCustomerId(), order.getTotal(), Instant.now()));
        return order;
    }
}

// Independent listeners — each handles its own concern
@Component
public class InventoryListener {
    @EventListener
    public void onOrderPlaced(OrderPlacedEvent event) {
        inventoryService.reserveItems(event.orderId());
    }
}

@Component
public class EmailListener {
    @Async // Runs in separate thread — doesn't block order flow
    @EventListener
    public void onOrderPlaced(OrderPlacedEvent event) {
        emailService.sendOrderConfirmation(event.customerId(), event.orderId());
    }
}

@Component
public class AnalyticsListener {
    @Async
    @EventListener
    public void onOrderPlaced(OrderPlacedEvent event) {
        analyticsService.trackPurchase(event.total());
    }
}
```

**In microservices — Kafka:**

```java
// Producer service
kafkaTemplate.send("order-events", new OrderPlacedEvent(...));

// Consumer services (separate microservices)
@KafkaListener(topics = "order-events", groupId = "inventory-service")
public void handleOrderPlaced(OrderPlacedEvent event) { /* reserve stock */ }
```

> **Trade-off:** Eventual consistency. The email might fail after the order is saved. Need idempotency and retry mechanisms.

---

### Q10. "You have a complex subsystem with 20 classes for PDF generation."

**Answer:**

Apply the **Facade pattern** — one simple entry point that orchestrates the 20 classes.

```java
// Client doesn't need to know about: TemplateEngine, FontManager, ChartRenderer,
// TableBuilder, HeaderBuilder, FooterBuilder, PageLayout, MarginCalculator...

public class PdfGenerationFacade {
    private final TemplateEngine templateEngine;
    private final FontManager fontManager;
    private final ChartRenderer chartRenderer;
    private final TableBuilder tableBuilder;
    private final PdfCompiler compiler;

    public PdfGenerationFacade(/* injected dependencies */) { /* ... */ }

    public byte[] generateReport(ReportRequest request) {
        Template template = templateEngine.load(request.getTemplateName());
        fontManager.registerFonts(request.getFontPack());
        List<Chart> charts = chartRenderer.render(request.getChartData());
        List<Table> tables = tableBuilder.build(request.getTableData());

        Document doc = new Document(template);
        doc.addAll(charts);
        doc.addAll(tables);

        return compiler.compile(doc, request.getOutputOptions());
    }
}

// Client — one simple call
byte[] pdf = pdfFacade.generateReport(new ReportRequest("quarterly", salesData, chartData));
```

> **Important:** The Facade doesn't **replace** the subsystem — it adds a **convenience layer**. Power users can still access subsystem classes directly if needed.

---

### Q11. "Your API needs to work with both XML and JSON legacy systems."

**Answer:**

**Adapter pattern** — create adapters that convert between your internal format and each legacy format.

```java
// Your internal interface
public interface DataParser {
    OrderData parse(String rawData);
    String serialize(OrderData data);
}

// JSON adapter
public class JsonDataAdapter implements DataParser {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public OrderData parse(String rawData) {
        return mapper.readValue(rawData, OrderData.class);
    }

    @Override
    public String serialize(OrderData data) {
        return mapper.writeValueAsString(data);
    }
}

// XML adapter
public class XmlDataAdapter implements DataParser {
    private final XmlMapper xmlMapper = new XmlMapper();

    @Override
    public OrderData parse(String rawData) {
        return xmlMapper.readValue(rawData, OrderData.class);
    }

    @Override
    public String serialize(OrderData data) {
        return xmlMapper.writeValueAsString(data);
    }
}

// Factory to pick the right adapter
@Component
public class DataParserFactory {
    public DataParser getParser(String contentType) {
        return switch (contentType) {
            case "application/json" -> new JsonDataAdapter();
            case "application/xml"  -> new XmlDataAdapter();
            default -> throw new UnsupportedMediaTypeException(contentType);
        };
    }
}
```

> Your service layer works with `DataParser` — it doesn't care whether the source is XML or JSON.

---

### Q12. "You need to validate requests through authentication, rate limiting, input validation."

**Answer:**

**Chain of Responsibility** — each validator is a link in the chain.

```java
public abstract class ValidationHandler {
    private ValidationHandler next;

    public ValidationHandler linkWith(ValidationHandler next) {
        this.next = next;
        return next;
    }

    public final ValidationResult validate(ApiRequest request) {
        ValidationResult result = doValidate(request);
        if (!result.isValid()) return result;
        if (next != null) return next.validate(request);
        return ValidationResult.success();
    }

    protected abstract ValidationResult doValidate(ApiRequest request);
}

public class AuthValidator extends ValidationHandler {
    protected ValidationResult doValidate(ApiRequest request) {
        if (request.getToken() == null) return ValidationResult.fail("Missing auth token");
        if (!tokenService.isValid(request.getToken())) return ValidationResult.fail("Invalid token");
        return ValidationResult.success();
    }
}

public class RateLimitValidator extends ValidationHandler {
    protected ValidationResult doValidate(ApiRequest request) {
        if (rateLimiter.isExceeded(request.getClientId())) {
            return ValidationResult.fail("Rate limit exceeded");
        }
        return ValidationResult.success();
    }
}

public class InputValidator extends ValidationHandler {
    protected ValidationResult doValidate(ApiRequest request) {
        if (request.getBody() == null || request.getBody().isBlank()) {
            return ValidationResult.fail("Empty request body");
        }
        return ValidationResult.success();
    }
}

// Build the chain
ValidationHandler chain = new AuthValidator();
chain.linkWith(new RateLimitValidator())
     .linkWith(new InputValidator());

ValidationResult result = chain.validate(request);
```

> **This is exactly how Servlet Filters work** — `doFilter(request, response, chain)` either handles the request or calls `chain.doFilter()` to pass it along.

---

### Q13. "Your class hierarchy has become 50+ classes deep with combinations."

**Answer:**

This is the classic **inheritance explosion**. Replace with **Decorator / Composition**.

**Problem with inheritance:**
```
Beverage → Coffee → CoffeeWithMilk → CoffeeWithMilkAndSugar → CoffeeWithMilkAndSugarAndWhip
                  → CoffeeWithSugar → CoffeeWithSugarAndWhip
         → Tea    → TeaWithMilk → ...
// Combinations explode: n features = 2^n subclasses
```

**Solution — Decorator:**

```java
public interface Beverage {
    String description();
    double cost();
}

public class Coffee implements Beverage {
    public String description() { return "Coffee"; }
    public double cost() { return 2.00; }
}

public abstract class BeverageDecorator implements Beverage {
    protected final Beverage wrapped;
    public BeverageDecorator(Beverage wrapped) { this.wrapped = wrapped; }
}

public class MilkDecorator extends BeverageDecorator {
    public MilkDecorator(Beverage wrapped) { super(wrapped); }
    public String description() { return wrapped.description() + " + Milk"; }
    public double cost() { return wrapped.cost() + 0.50; }
}

public class SugarDecorator extends BeverageDecorator {
    public SugarDecorator(Beverage wrapped) { super(wrapped); }
    public String description() { return wrapped.description() + " + Sugar"; }
    public double cost() { return wrapped.cost() + 0.25; }
}

// Any combination, any order
Beverage drink = new SugarDecorator(new MilkDecorator(new Coffee()));
System.out.println(drink.description()); // Coffee + Milk + Sugar
System.out.println(drink.cost());        // 2.75
```

From 50+ subclasses to **5 classes** (1 interface + 1 base + 3 decorators) that can be combined freely.

---

### Q14. "You need different sorting algorithms swappable at runtime."

**Answer:**

**Strategy pattern** — each sorting algorithm is a strategy.

```java
@FunctionalInterface
public interface SortStrategy<T extends Comparable<T>> {
    void sort(List<T> list);
}

public class QuickSort<T extends Comparable<T>> implements SortStrategy<T> {
    @Override public void sort(List<T> list) {
        Collections.sort(list); // Simplified — uses TimSort internally
    }
}

public class BubbleSort<T extends Comparable<T>> implements SortStrategy<T> {
    @Override
    public void sort(List<T> list) {
        for (int i = 0; i < list.size(); i++) {
            for (int j = 0; j < list.size() - i - 1; j++) {
                if (list.get(j).compareTo(list.get(j + 1)) > 0) {
                    Collections.swap(list, j, j + 1);
                }
            }
        }
    }
}

public class DataSorter<T extends Comparable<T>> {
    private SortStrategy<T> strategy;

    public DataSorter(SortStrategy<T> strategy) { this.strategy = strategy; }
    public void setStrategy(SortStrategy<T> strategy) { this.strategy = strategy; }
    public void sort(List<T> data) { strategy.sort(data); }
}

// Runtime swap — small data uses insertion, large data uses quicksort
DataSorter<Integer> sorter = new DataSorter<>(list.size() < 100
        ? new BubbleSort<>()
        : new QuickSort<>());
sorter.sort(data);
```

> **Java already does this:** `Collections.sort()` uses TimSort. `Arrays.sort()` uses dual-pivot Quicksort for primitives. The JDK chose the strategy for you.

---

### Q15. "Your ETL pipeline has fixed steps but custom transformations."

**Answer:**

**Template Method** — the pipeline structure is fixed; individual steps are customizable.

```java
public abstract class ETLPipeline<S, T> {

    // Template method — fixed structure
    public final void run() {
        List<S> rawData = extract();
        List<S> validated = validate(rawData);
        List<T> transformed = transform(validated);
        load(transformed);
        generateReport(transformed.size());
    }

    protected abstract List<S> extract();
    protected abstract List<T> transform(List<S> data);
    protected abstract void load(List<T> data);

    // Default implementations — can be overridden
    protected List<S> validate(List<S> data) {
        return data.stream().filter(Objects::nonNull).collect(Collectors.toList());
    }

    protected void generateReport(int recordCount) {
        System.out.println("Processed " + recordCount + " records");
    }
}

public class CsvToPostgresPipeline extends ETLPipeline<String[], UserEntity> {
    @Override protected List<String[]> extract() { /* read CSV */ return csvReader.readAll(); }
    @Override protected List<UserEntity> transform(List<String[]> data) {
        return data.stream().map(row -> new UserEntity(row[0], row[1], row[2])).toList();
    }
    @Override protected void load(List<UserEntity> data) { userRepository.saveAll(data); }
}
```

> **Trade-off:** Template Method uses inheritance, which limits flexibility (single parent class). If you need more flexibility, combine with Strategy — pass transformation functions as parameters instead.

---

### Q16. "A Spring bean is proxied by CGLIB but private methods aren't intercepted."

**Answer:**

This is a fundamental **Proxy pattern limitation** in Spring.

**How Spring proxies work:**

```java
@Service
public class OrderService {

    @Transactional
    public void processOrder(Order order) {
        saveOrder(order);
        sendConfirmation(order);    // Self-invocation — bypasses proxy!
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendConfirmation(Order order) {
        // This @Transactional is IGNORED when called from processOrder()
    }

    private void validateOrder(Order order) {
        // Private methods can NEVER be intercepted by proxy
    }
}
```

**Why?**
- CGLIB creates a subclass of `OrderService`
- `private` methods can't be overridden → can't be intercepted
- `this.sendConfirmation()` bypasses the proxy — calls the real method directly

**Fixes:**
1. **Inject self:** `@Autowired private OrderService self;` then call `self.sendConfirmation()`
2. **Extract to another service:** Move `sendConfirmation` to `NotificationService`
3. **Use `ApplicationContext`:** `context.getBean(OrderService.class).sendConfirmation()`
4. **Use AspectJ** compile-time weaving instead of Spring AOP

> **Fix #2 is the cleanest** — it also follows Single Responsibility Principle.

---

### Q17. "You need to iterate over a custom tree structure with for-each."

**Answer:**

Implement `Iterable<T>` and provide an `Iterator` — this enables for-each loops.

```java
public class TreeNode<T> implements Iterable<T> {
    private final T value;
    private final List<TreeNode<T>> children = new ArrayList<>();

    public TreeNode(T value) { this.value = value; }

    public TreeNode<T> addChild(T value) {
        TreeNode<T> child = new TreeNode<>(value);
        children.add(child);
        return child;
    }

    // BFS iterator
    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private final Queue<TreeNode<T>> queue = new LinkedList<>();
            { queue.offer(TreeNode.this); }

            @Override
            public boolean hasNext() { return !queue.isEmpty(); }

            @Override
            public T next() {
                if (!hasNext()) throw new NoSuchElementException();
                TreeNode<T> current = queue.poll();
                queue.addAll(current.children);
                return current.value;
            }
        };
    }
}

// Now works with for-each and streams!
TreeNode<String> root = new TreeNode<>("CEO");
TreeNode<String> cto = root.addChild("CTO");
cto.addChild("Dev Lead");
cto.addChild("QA Lead");
root.addChild("CFO");

for (String title : root) {
    System.out.println(title); // CEO, CTO, CFO, Dev Lead, QA Lead (BFS order)
}

// Also works with streams
StreamSupport.stream(root.spliterator(), false)
        .filter(title -> title.contains("Lead"))
        .forEach(System.out::println);
```

---

### Q18. "Your monolith Factory class has 200 cases in a switch."

**Answer:**

Split into **Abstract Factory + Registration pattern** using a registry map.

**Before (nightmare):**

```java
public class MegaFactory {
    public static Object create(String type) {
        switch (type) {
            case "A": return new A();
            case "B": return new B();
            // ... 198 more cases
            default: throw new IllegalArgumentException();
        }
    }
}
```

**After — self-registering factories:**

```java
// Each product family has its own factory
public interface ProductFactory<T> {
    T create();
    String getType();
}

@Component
public class WidgetAFactory implements ProductFactory<Widget> {
    @Override public Widget create() { return new WidgetA(); }
    @Override public String getType() { return "WIDGET_A"; }
}

// Registry — auto-discovers all factories via Spring injection
@Component
public class ProductRegistry {
    private final Map<String, ProductFactory<?>> factories;

    public ProductRegistry(List<ProductFactory<?>> factoryList) {
        factories = factoryList.stream()
                .collect(Collectors.toMap(ProductFactory::getType, Function.identity()));
    }

    @SuppressWarnings("unchecked")
    public <T> T create(String type) {
        ProductFactory<T> factory = (ProductFactory<T>) factories.get(type);
        if (factory == null) throw new IllegalArgumentException("Unknown type: " + type);
        return factory.create();
    }
}
```

Adding a new product = add one `@Component` class. The registry auto-discovers it. **Zero modifications** to existing code.

---

### Q19. "Thread-safe Singleton with lazy initialization without synchronized penalty."

**Answer:**

Use the **Initialization-on-Demand Holder Idiom (Bill Pugh Singleton)**.

```java
public class AppConfig {

    // Private constructor prevents external instantiation
    private AppConfig() {
        // Expensive initialization: read config files, establish connections, etc.
        System.out.println("AppConfig initialized");
    }

    // Inner static class — NOT loaded until getInstance() is called
    private static class Holder {
        private static final AppConfig INSTANCE = new AppConfig();
    }

    public static AppConfig getInstance() {
        return Holder.INSTANCE;
    }
}
```

**Why it works:**
1. `Holder` class is not loaded by the JVM until `getInstance()` is called → **lazy**
2. Class loading in Java is **guaranteed to be thread-safe** by the JLS (§12.4.2)
3. No `synchronized`, no `volatile`, no locking overhead → **zero penalty** after first access

**Compared to other approaches:**

| Approach         | Lazy | Thread-Safe | Performance           |
|------------------|------|-------------|------------------------|
| Eager            | No   | Yes         | Best (no check)        |
| Synchronized     | Yes  | Yes         | Worst (lock every call)|
| DCL + volatile   | Yes  | Yes         | Good (volatile read)   |
| **Holder**       | Yes  | Yes         | **Best (no overhead)** |
| Enum             | No   | Yes         | Best (no check)        |

> **Follow-up:** "What if the constructor throws an exception?" The JVM marks the class initialization as failed and subsequent calls throw `NoClassDefFoundError`. This is a corner case worth handling if your initialization can fail.

---

### Q20. "Your microservice architecture has tight coupling between services."

**Answer:**

Apply **Event-Driven Architecture** (Observer at system level) to decouple services.

**Tight coupling (synchronous):**

```
Order Service → HTTP → Inventory Service → HTTP → Payment Service → HTTP → Email Service
(If Inventory is down, entire chain fails)
```

**Loose coupling (event-driven):**

```
Order Service → publishes "OrderCreated" event to Kafka
   ├── Inventory Service (consumes event, reserves stock)
   ├── Payment Service (consumes event, processes payment)
   └── Email Service (consumes event, sends confirmation)
Each service is independent — failure of one doesn't cascade
```

```java
// Order Service — publishes event, doesn't know about consumers
@Service
public class OrderService {
    private final KafkaTemplate<String, OrderEvent> kafka;

    public void placeOrder(OrderRequest request) {
        Order order = orderRepository.save(new Order(request));
        kafka.send("order-events", order.getId(),
                new OrderCreatedEvent(order.getId(), order.getItems(), order.getTotal()));
    }
}

// Inventory Service — independent consumer
@Service
public class InventoryConsumer {
    @KafkaListener(topics = "order-events", groupId = "inventory-svc")
    public void onOrderCreated(OrderCreatedEvent event) {
        for (OrderItem item : event.getItems()) {
            inventoryRepository.decrementStock(item.getProductId(), item.getQuantity());
        }
    }
}
```

**Trade-offs:**
- Eventual consistency — inventory might not be reserved instantly
- Need idempotency — events can be delivered more than once
- Debugging is harder — distributed tracing (Zipkin/Jaeger) becomes essential
- Schema evolution — events need versioning

---

### Q21. "You need to create different report types (PDF, CSV, Excel)."

**Answer:**

Combine **Factory** (select format) + **Strategy** (format-specific rendering logic).

```java
// Strategy — each format renders differently
public interface ReportGenerator {
    byte[] generate(ReportData data);
    String getFormat();
}

@Component
public class PdfReportGenerator implements ReportGenerator {
    @Override
    public byte[] generate(ReportData data) {
        // Use iText or Apache PDFBox
        return pdfBytes;
    }

    @Override public String getFormat() { return "PDF"; }
}

@Component
public class CsvReportGenerator implements ReportGenerator {
    @Override
    public byte[] generate(ReportData data) {
        StringBuilder csv = new StringBuilder();
        csv.append(String.join(",", data.getHeaders())).append("\n");
        for (List<String> row : data.getRows()) {
            csv.append(String.join(",", row)).append("\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override public String getFormat() { return "CSV"; }
}

@Component
public class ExcelReportGenerator implements ReportGenerator {
    @Override
    public byte[] generate(ReportData data) {
        // Use Apache POI
        return excelBytes;
    }

    @Override public String getFormat() { return "EXCEL"; }
}

// Factory/Registry
@Service
public class ReportService {
    private final Map<String, ReportGenerator> generators;

    public ReportService(List<ReportGenerator> generatorList) {
        generators = generatorList.stream()
                .collect(Collectors.toMap(ReportGenerator::getFormat, Function.identity()));
    }

    public byte[] generateReport(String format, ReportData data) {
        ReportGenerator generator = generators.get(format.toUpperCase());
        if (generator == null) throw new UnsupportedFormatException(format);
        return generator.generate(data);
    }
}
```

> Adding a new format (e.g., XML report) = one new `@Component`. Zero changes to `ReportService`.

---

### Q22. "Your Builder allows setting invalid state combinations."

**Answer:**

Add **validation in `build()`** — the Builder's final checkpoint.

```java
public class ServerConfig {
    private final String host;
    private final int port;
    private final boolean sslEnabled;
    private final String sslCertPath;
    private final String sslKeyPath;
    private final int maxConnections;
    private final int timeoutMs;

    private ServerConfig(Builder builder) {
        this.host = builder.host;
        this.port = builder.port;
        this.sslEnabled = builder.sslEnabled;
        this.sslCertPath = builder.sslCertPath;
        this.sslKeyPath = builder.sslKeyPath;
        this.maxConnections = builder.maxConnections;
        this.timeoutMs = builder.timeoutMs;
    }

    public static class Builder {
        private String host;
        private int port;
        private boolean sslEnabled;
        private String sslCertPath;
        private String sslKeyPath;
        private int maxConnections = 100;
        private int timeoutMs = 30000;

        public Builder host(String host)             { this.host = host; return this; }
        public Builder port(int port)                { this.port = port; return this; }
        public Builder ssl(boolean enabled)          { this.sslEnabled = enabled; return this; }
        public Builder sslCertPath(String path)      { this.sslCertPath = path; return this; }
        public Builder sslKeyPath(String path)       { this.sslKeyPath = path; return this; }
        public Builder maxConnections(int max)       { this.maxConnections = max; return this; }
        public Builder timeoutMs(int timeout)        { this.timeoutMs = timeout; return this; }

        public ServerConfig build() {
            // === Validation: catch invalid combinations ===
            List<String> errors = new ArrayList<>();

            if (host == null || host.isBlank()) errors.add("Host is required");
            if (port < 1 || port > 65535) errors.add("Port must be 1-65535");

            if (sslEnabled) {
                if (sslCertPath == null) errors.add("SSL cert path required when SSL enabled");
                if (sslKeyPath == null)  errors.add("SSL key path required when SSL enabled");
            }

            if (!sslEnabled && (sslCertPath != null || sslKeyPath != null)) {
                errors.add("SSL paths provided but SSL is disabled — contradictory config");
            }

            if (maxConnections < 1) errors.add("maxConnections must be positive");
            if (timeoutMs < 100) errors.add("Timeout too low — minimum 100ms");

            if (!errors.isEmpty()) {
                throw new IllegalStateException(
                        "Invalid ServerConfig:\n" + String.join("\n", errors));
            }

            return new ServerConfig(this);
        }
    }
}

// This throws at build() — caught early, not at runtime
ServerConfig config = new ServerConfig.Builder()
        .host("localhost")
        .port(443)
        .ssl(true)
        // Missing sslCertPath and sslKeyPath — build() catches this!
        .build();
```

**Key principle:** The `build()` method is the **last line of defense**. Invalid objects should never be constructable. Fail fast, fail loud, with clear error messages.

> **Follow-up trap:** "Should each setter validate individually?" For simple validations (null check), yes. For **cross-field validations** (SSL enabled but no cert), it must be in `build()` — you don't know the final state until all setters have been called.

---

> **Final note:** Design patterns are tools, not goals. The best codebase isn't the one that uses the most patterns — it's the one where each pattern earns its place by solving a real problem. If your code is clear without a pattern, leave it alone.
