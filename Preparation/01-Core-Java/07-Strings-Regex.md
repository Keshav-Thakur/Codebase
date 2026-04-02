# Chapter 7: Strings & Regex

---

## 📘 Theory Questions

---

**Q1: Why are Strings immutable in Java?**

Immutability serves multiple critical purposes:

1. **String Pool Optimization** — The JVM maintains a pool of unique string literals. If strings were mutable, changing one reference would corrupt all others pointing to the same pooled object.
2. **Security** — Strings are used for class loading, network connections, file paths, and database URLs. Immutability prevents malicious modification after security checks.
3. **HashCode Caching** — `String` caches its `hashCode` on first computation. Since the value can't change, `HashMap`/`HashSet` lookups are O(1) without recomputation.
4. **Thread Safety** — Immutable objects are inherently thread-safe. No synchronization needed when sharing strings across threads.

```java
String s = "jdbc:mysql://prod-db:3306";
// If s were mutable, code receiving this reference could change it
// after a SecurityManager check but before the actual connection
```

⚡ **Follow-up Trap:** "Can you modify a String using reflection?"
Yes, prior to Java 9 you could use `Field.setAccessible(true)` on the internal `char[]` (or `byte[]` post-Java 9). From Java 16+, strong encapsulation blocks this by default. This is undefined behavior and breaks the JVM's assumptions about string identity.

💡 **Real-world Insight:** In Spring Security, configuration properties like database passwords flow through `String` objects. Immutability ensures that once a password string passes validation, it can't be tampered with in transit.

---

**Q2: How does the String Pool (intern pool) work?**

The String Pool is a special memory region (moved from PermGen to Heap in Java 7) that stores unique string literals.

- **Literals** — `"hello"` automatically goes into the pool.
- **`new String("hello")`** — Creates a new object on the heap, bypassing the pool.
- **`intern()`** — Returns the canonical pool reference for the string's value, adding it to the pool if absent.

```java
String s1 = "hello";                    // pool
String s2 = "hello";                    // same pool reference
String s3 = new String("hello");        // heap (new object)
String s4 = s3.intern();               // returns pool reference

System.out.println(s1 == s2);           // true
System.out.println(s1 == s3);           // false
System.out.println(s1 == s4);           // true
```

⚡ **Follow-up Trap:** "How many objects does `new String("hello")` create?"
Up to **two**: one in the pool (if `"hello"` literal isn't already there) and one on the heap via `new`.

---

**Q3: String vs StringBuilder vs StringBuffer — when to use which?**

| Feature | String | StringBuilder | StringBuffer |
|---------|--------|---------------|--------------|
| Mutability | Immutable | Mutable | Mutable |
| Thread-safe | Yes (immutable) | No | Yes (synchronized) |
| Performance | Slow for concatenation | Fastest for mutation | Slower than StringBuilder |
| Use case | Constants, keys | Single-threaded building | Legacy multi-threaded building |

```java
// StringBuilder — the default choice for building strings
StringBuilder sb = new StringBuilder(256); // pre-size to avoid resizing
for (int i = 0; i < 1000; i++) {
    sb.append("item-").append(i).append('\n');
}
String result = sb.toString();
```

💡 **Real-world Insight:** `StringBuffer` is effectively deprecated in practice. Use `StringBuilder` and handle synchronization externally if needed. Modern concurrent code favors `StringBuilder` per-thread or `StringJoiner`.

---

**Q4: What happens when you concatenate Strings with `+` in a loop?**

Prior to Java 9, the compiler translates `+` into `StringBuilder` operations, but **inside a loop**, a new `StringBuilder` is created on each iteration:

```java
// What you write:
String result = "";
for (int i = 0; i < 100_000; i++) {
    result = result + i; // new StringBuilder each iteration!
}

// What the compiler generates (pre-Java 9):
// result = new StringBuilder().append(result).append(i).toString();
// This is O(n²) — copies the growing string every iteration
```

From **Java 9+**, `invokedynamic`-based `StringConcatFactory` optimizes simple concatenation, but **loop concatenation is still inefficient** because each iteration produces a new string.

⚡ **Follow-up Trap:** "Does Java 9+ fix loop concatenation?"
No. `StringConcatFactory` optimizes single-expression concatenation (`a + b + c`), not loops. Always use `StringBuilder` for loops.

---

**Q5: `==` vs `equals()` vs `compareTo()` for Strings — what's the difference?**

```java
String a = "hello";
String b = new String("hello");

a == b;              // false — compares references (identity)
a.equals(b);         // true  — compares character content
a.compareTo(b);      // 0     — lexicographic comparison (0 = equal)
a.equalsIgnoreCase("HELLO"); // true
```

- `==` checks if two references point to the **same object**.
- `equals()` checks if the **content** is identical.
- `compareTo()` returns negative, zero, or positive for ordering.

⚡ **Follow-up Trap:** "When does `==` work for string comparison?"
Only with pool references: `"hello" == "hello"` is `true`. But relying on this is a bug waiting to happen. Always use `equals()`.

---

**Q6: Why use `char[]` instead of `String` for passwords?**

1. **Strings linger in memory** — Being immutable, a `String` password stays in the heap until GC collects it. You can't zero it out.
2. **char[] can be wiped** — After authentication, you can overwrite the array: `Arrays.fill(password, '\0')`.
3. **String pool risk** — If `intern()` is called (or the literal is used), the password lives in the pool for the JVM's lifetime.
4. **Heap dumps** — Tools like `jmap` can extract string values from heap dumps. A zeroed `char[]` leaves no trace.

```java
// Swing's JPasswordField returns char[] for this reason
char[] password = passwordField.getPassword();
try {
    authenticate(password);
} finally {
    Arrays.fill(password, '\0'); // wipe immediately
}
```

💡 **Real-world Insight:** OWASP guidelines explicitly recommend `char[]` for in-memory password handling. Spring Security's `PasswordEncoder` accepts `CharSequence` to support both.

---

**Q7: How does `hashCode()` caching work in String?**

```java
// Simplified String.hashCode() implementation
public int hashCode() {
    int h = hash; // cached value, default 0
    if (h == 0 && !hashIsZero) {
        h = computeHashCode();
        if (h == 0) {
            hashIsZero = true;
        } else {
            hash = h;
        }
    }
    return h;
}
```

The hash is computed **lazily** on the first call and stored in a private field. Since the string is immutable, the cached value is always valid. This makes repeated `HashMap` lookups with string keys very fast.

⚡ **Follow-up Trap:** "What if the hashCode computes to 0?"
Java 8 had a bug where hash `0` was recomputed every time. Java 9+ added a `hashIsZero` flag to handle this edge case.

---

**Q8: What are Compact Strings (Java 9+)?**

Before Java 9, `String` internally used `char[]` (2 bytes per character). Java 9 introduced **Compact Strings**: strings containing only Latin-1 characters use `byte[]` with 1 byte per character (LATIN1 encoding), halving memory usage for ASCII-heavy workloads.

```java
// Internal representation (Java 9+):
// private final byte[] value;
// private final byte coder; // LATIN1 = 0, UTF16 = 1

String ascii = "hello";      // stored as byte[] with LATIN1 coder
String unicode = "héllo";    // stored as byte[] with UTF16 coder (2 bytes/char)
```

Controlled by `-XX:+CompactStrings` (enabled by default).

💡 **Real-world Insight:** In microservices processing JSON payloads (mostly ASCII), compact strings can reduce heap usage by 20-30%. This directly impacts GC pressure and response latency.

---

**Q9: What are Text Blocks (Java 13+, finalized Java 15)?**

Text blocks allow multi-line string literals with triple-quote delimiters `"""`. They handle indentation intelligently via common leading whitespace removal.

```java
// Before text blocks:
String json = "{\n" +
    "  \"name\": \"Alice\",\n" +
    "  \"age\": 30\n" +
    "}";

// With text blocks:
String json = """
        {
          "name": "Alice",
          "age": 30
        }
        """;
// Incidental indentation is stripped automatically
```

Key details:
- `\` at end of line — line continuation (no newline)
- `\s` — explicit space preservation
- Closing `"""` position controls trailing indentation

⚡ **Follow-up Trap:** "Do text blocks go into the String pool?"
Yes, text blocks are compile-time constants and are interned just like regular string literals.

---

**Q10: Explain `substring()` behavior — how did it change in Java 7?**

**Pre-Java 7u6:** `substring()` shared the underlying `char[]` with the original string (offset + length view). This caused **memory leaks** — a small substring could keep a huge parent string alive.

**Java 7u6+:** `substring()` creates a **new** `char[]`, copying only the needed characters. No more shared backing array, no memory leak.

```java
String huge = loadGiantFile();          // 10 MB string
String tiny = huge.substring(0, 10);    // pre-7u6: holds ref to 10 MB char[]
                                        // post-7u6: owns its own 10-char array
huge = null; // pre-7u6: 10 MB NOT eligible for GC if tiny is alive
```

---

**Q11: How do `trim()` vs `strip()` differ?**

```java
String s = " \t hello \u2005 ";  // \u2005 is a Unicode whitespace

s.trim();    // removes chars <= U+0020 (ASCII space) → "\t hello \u2005"
              // Actually removes leading/trailing ASCII control chars + space
s.strip();   // removes all Unicode whitespace (Character.isWhitespace) → "hello"

s.stripLeading();   // removes leading Unicode whitespace only
s.stripTrailing();  // removes trailing Unicode whitespace only
```

`strip()` (Java 11+) is Unicode-aware. `trim()` only handles ASCII. Always prefer `strip()` in modern Java.

---

**Q12: How does `String.format()` vs `formatted()` work?**

```java
// Traditional
String msg = String.format("User %s has %d items", name, count);

// Java 15+ instance method
String msg = "User %s has %d items".formatted(name, count);

// Common format specifiers:
// %s  — String
// %d  — integer
// %f  — floating point
// %n  — platform line separator
// %02d — zero-padded 2-digit integer
```

⚡ **Follow-up Trap:** "Is `String.format()` efficient in hot paths?"
No. It parses the format string every call. For high-throughput logging, use `StringBuilder` or `MessageFormat` with pre-compiled patterns.

---

**Q13: Can Strings be used in switch expressions?**

Yes, since Java 7 for `switch` statements and Java 14+ for `switch` expressions:

```java
// Switch expression (Java 14+)
String status = "ACTIVE";
int code = switch (status) {
    case "ACTIVE"    -> 1;
    case "INACTIVE"  -> 0;
    case "SUSPENDED" -> -1;
    default          -> throw new IllegalArgumentException("Unknown: " + status);
};
```

Under the hood, the compiler uses `hashCode()` + `equals()` for dispatch — it's not a simple jump table like `int` switches.

---

**Q14: How does `split()` work and what are its gotchas?**

```java
"a,b,,c".split(",");      // ["a", "b", "", "c"]
"a,b,,c,".split(",");     // ["a", "b", "", "c"] — trailing empties removed!
"a,b,,c,".split(",", -1); // ["a", "b", "", "c", ""] — -1 keeps trailing empties

"foo.bar".split(".");     // [] — "." is regex for any char!
"foo.bar".split("\\.");   // ["foo", "bar"] — escape the dot
"foo.bar".split(Pattern.quote(".")); // safer alternative
```

⚡ **Follow-up Trap:** "Why does `split(".")` return an empty array?"
Because `.` in regex matches **every character**, creating splits everywhere, and trailing empty strings are dropped by default — leaving nothing.

---

**Q15: What is `Pattern` and `Matcher` in Java regex?**

```java
// Compile once, use many times — Pattern is thread-safe
private static final Pattern EMAIL_PATTERN =
    Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$");

public boolean isValidEmail(String input) {
    return EMAIL_PATTERN.matcher(input).matches();
}

// Groups and named groups
Pattern p = Pattern.compile("(?<year>\\d{4})-(?<month>\\d{2})-(?<day>\\d{2})");
Matcher m = p.matcher("2026-03-31");
if (m.find()) {
    String year = m.group("year");   // "2026"
    String month = m.group("month"); // "03"
}
```

💡 **Real-world Insight:** Always compile `Pattern` objects as `static final` constants. Compiling a regex on every call is expensive — the NFA construction is O(n) to O(n²) in pattern length.

---

**Q16: What are common regex patterns every Java developer should know?**

```java
// Email (simplified, RFC-compliant validation is much more complex)
"^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$"

// Phone (US format)
"^\\+?1?[-.\\s]?\\(?\\d{3}\\)?[-.\\s]?\\d{3}[-.\\s]?\\d{4}$"

// URL
"^https?://[\\w.-]+(?:\\.[a-zA-Z]{2,})(?:/[\\w./-]*)*$"

// IPv4
"^(?:(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$"

// UUID
"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
```

⚡ **Follow-up Trap:** "Should you validate emails with regex in production?"
For strict RFC 5322 compliance, regex is impractical (the full pattern is thousands of characters). Use `javax.mail.internet.InternetAddress` or a dedicated library. Regex is fine for basic format checks.

---

**Q17: What are `String.chars()` and `String.codePoints()`?**

```java
// chars() — returns IntStream of char values (may split surrogates)
"hello".chars()
    .mapToObj(c -> (char) c)
    .forEach(System.out::print); // h e l l o

// codePoints() — returns IntStream of Unicode code points (handles surrogates)
"Hello 🌍".codePoints()
    .mapToObj(Character::toString)
    .forEach(System.out::println);
// H, e, l, l, o, ' ', 🌍 (emoji as single code point)
```

Use `codePoints()` when processing text that may contain emoji or characters outside the Basic Multilingual Plane (BMP).

---

**Q18: How does `String.join()` and `StringJoiner` work?**

```java
// String.join — simple delimiter joining
String csv = String.join(", ", "a", "b", "c"); // "a, b, c"
String csv2 = String.join(", ", List.of("x", "y")); // "x, y"

// StringJoiner — with prefix, suffix, and empty handling
StringJoiner sj = new StringJoiner(", ", "[", "]");
sj.setEmptyValue("[]");
sj.add("one").add("two").add("three");
sj.toString(); // "[one, two, three]"

// Collectors.joining — in streams
String result = names.stream()
    .filter(n -> n.length() > 3)
    .collect(Collectors.joining(", ", "Names: ", "."));
```

---

**Q19: What is `String.valueOf()` vs `toString()` vs `"" + obj`?**

```java
Object obj = null;

String.valueOf(obj);   // "null" — null-safe
obj.toString();        // NullPointerException!
"" + obj;              // "null" — compiler uses String.valueOf internally
Objects.toString(obj, "default"); // "default" — custom null fallback
```

⚡ **Follow-up Trap:** "What does `"" + 5` compile to?"
Pre-Java 9: `new StringBuilder().append("").append(5).toString()`. Java 9+: `StringConcatFactory.makeConcatWithConstants(...)` via invokedynamic — more efficient, no intermediate `StringBuilder`.

---

**Q20: What are `replace()`, `replaceAll()`, and `replaceFirst()` — and why do people confuse them?**

```java
"a.b.c".replace(".", "-");       // "a-b-c" — literal replacement, NOT regex
"a.b.c".replaceAll("\\.", "-");  // "a-b-c" — regex replacement, must escape
"a.b.c".replaceAll(".", "-");    // "-----" — . matches everything in regex!
"a.b.c".replaceFirst("\\.", "-");// "a-b.c" — replaces only first match

// Key difference:
// replace(CharSequence, CharSequence) — literal matching
// replaceAll(String regex, String replacement) — regex matching
```

💡 **Real-world Insight:** This is one of the most common bugs in Java string manipulation. When you don't need regex, use `replace()` — it's safer and often faster.

---

## 🔥 Scenario-Based Questions

---

**Q21: `String s1 = "hello"; String s2 = new String("hello"); s1 == s2?` — How to make them equal by reference?**

```java
String s1 = "hello";
String s2 = new String("hello");

System.out.println(s1 == s2);           // false — different objects
System.out.println(s1.equals(s2));      // true  — same content

// Method 1: intern()
String s3 = s2.intern();
System.out.println(s1 == s3);           // true — both point to pool

// Method 2: avoid new String() entirely
String s4 = "hello";
System.out.println(s1 == s4);           // true — same pool literal
```

The fix is to either call `intern()` on the heap string or simply avoid `new String()` unless you explicitly need a distinct object (rare).

---

**Q22: You're concatenating 100,000 strings in a loop. Compare the performance of `String` vs `StringBuilder`.**

```java
// BAD — O(n²) time, creates ~100,000 intermediate String objects
String result = "";
for (int i = 0; i < 100_000; i++) {
    result += i;  // each += copies the entire accumulated string
}
// Time: ~6,500 ms (varies by JVM)

// GOOD — O(n) time, single mutable buffer
StringBuilder sb = new StringBuilder(1_000_000); // pre-allocate
for (int i = 0; i < 100_000; i++) {
    sb.append(i);
}
String result = sb.toString();
// Time: ~5 ms
```

The `String` version is **~1000x slower** because each `+=` creates a new `StringBuilder`, copies the accumulated string, appends, and creates a new `String`. With `n` iterations, this copies approximately `n*(n+1)/2` characters total.

💡 **Real-world Insight:** This pattern commonly appears in building CSV exports, log messages, or SQL `IN` clauses. Always use `StringBuilder` or `StringJoiner` for iterative string building.

---

**Q23: Your regex takes 30 seconds on a long input string. What's happening?**

This is **catastrophic backtracking** (ReDoS). It happens when a regex has **nested quantifiers** or **overlapping alternatives** that cause the NFA engine to explore exponentially many paths.

```java
// Vulnerable regex — nested quantifiers
Pattern bad = Pattern.compile("(a+)+b");  // O(2^n) on input "aaaaaaaaaaaa"

// The engine tries every possible way to split 'a's across the groups
// For n a's with no 'b': 2^n combinations

// Fix 1: Remove nested quantifiers
Pattern fixed = Pattern.compile("a+b");

// Fix 2: Use possessive quantifiers (no backtracking)
Pattern safe = Pattern.compile("(a++)+b");

// Fix 3: Use atomic groups
Pattern atomic = Pattern.compile("(?>a+)+b");
```

Real-world vulnerable patterns:
```java
// Email validation gone wrong
"^([a-zA-Z0-9]+\\.)+[a-zA-Z]{2,}$"  // catastrophic on "aaaa...aaaa"

// Fix: limit repetition or use possessive quantifiers
"^([a-zA-Z0-9]++\\.)+[a-zA-Z]{2,}$"
```

⚡ **Follow-up Trap:** "How do you protect a server from ReDoS?"
Set a timeout: `Matcher.find()` doesn't support timeouts natively. Run regex in a separate thread with `Future.get(timeout)`, or use libraries like RE2/J that guarantee linear-time matching.

---

**Q24: When does `String.intern()` help and when does it hurt in a high-throughput server?**

**Helps when:**
- You have many duplicate strings (e.g., parsing repeated field names from JSON/XML)
- Memory savings outweigh the lookup cost
- Strings are long-lived (cached, stored in data structures)

**Hurts when:**
- Strings are unique or nearly unique (UUIDs, timestamps, request IDs)
- The intern table becomes a contention point — it uses a native hashtable with a global lock
- In Java 7, interned strings were in PermGen (fixed size — could cause `OutOfMemoryError`)

```java
// Good use case: deduplicating repeated status values
String status = rawStatus.intern(); // "ACTIVE" appears millions of times

// Bad use case: interning unique request IDs
String requestId = UUID.randomUUID().toString().intern(); // fills intern table, no dedup benefit
```

💡 **Real-world Insight:** Java 7+ moved the intern table to the heap and made it resizable (`-XX:StringTableSize`). Default size is 65536 buckets. For heavy interning, increase it to reduce collisions: `-XX:StringTableSize=1000003` (use a prime number).

---

**Q25: You're parsing a 500 MB log file line by line. Each line has a timestamp, level, and message. How do you extract fields efficiently?**

```java
// AVOID: split() on every line — creates regex overhead + temp arrays
// AVOID: String concatenation for output building

private static final Pattern LOG_PATTERN =
    Pattern.compile("^(\\d{4}-\\d{2}-\\d{2}T[\\d:.]+)\\s+(\\w+)\\s+(.*)$");

public void processFile(Path path) throws IOException {
    try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
        String line;
        while ((line = reader.readLine()) != null) {
            Matcher m = LOG_PATTERN.matcher(line);
            if (m.matches()) {
                String timestamp = m.group(1);
                String level = m.group(2);
                String message = m.group(3);
                // process fields...
            }
        }
    }
}
// Pattern is compiled once. Matcher is lightweight and reusable per line.
```

Key optimizations:
1. Compile the `Pattern` once as a `static final` field
2. Use `BufferedReader` with explicit charset
3. Avoid `split()` — `Matcher` with compiled pattern is faster for structured data

---

**Q26: A junior developer writes: `if (input == "admin") { grantAccess(); }`. What's the bug?**

```java
// BUG: using == compares references, not content
String input = request.getParameter("username"); // runtime String (heap)
if (input == "admin") {   // "admin" is a pool literal — different object!
    grantAccess();        // NEVER reached even with correct input
}

// FIX 1: use equals()
if ("admin".equals(input)) {  // null-safe: "admin" can't be null
    grantAccess();
}

// FIX 2: equalsIgnoreCase for case-insensitive comparison
if ("admin".equalsIgnoreCase(input)) {
    grantAccess();
}
```

⚡ **Follow-up Trap:** "Why put the literal first — `"admin".equals(input)` instead of `input.equals("admin")`?"
If `input` is `null`, `input.equals("admin")` throws `NullPointerException`. The literal-first pattern avoids this.

---

**Q27: You need to build an SQL `IN` clause with 10,000 IDs. How do you do it safely?**

```java
// NEVER do this — SQL injection risk
String sql = "SELECT * FROM users WHERE id IN (" + String.join(",", ids) + ")";

// Safe approach: parameterized query with StringJoiner
StringJoiner placeholders = new StringJoiner(", ", "(", ")");
for (int i = 0; i < ids.size(); i++) {
    placeholders.add("?");
}
String sql = "SELECT * FROM users WHERE id IN " + placeholders;

try (PreparedStatement ps = conn.prepareStatement(sql)) {
    for (int i = 0; i < ids.size(); i++) {
        ps.setLong(i + 1, ids.get(i));
    }
    ResultSet rs = ps.executeQuery();
}
```

💡 **Real-world Insight:** Most databases have a limit on bind parameters (Oracle: 1000, PostgreSQL: 32767). For large ID lists, batch the query or use a temp table.

---

**Q28: Your application stores user-submitted regex patterns and matches them against data. What could go wrong?**

```java
// Dangerous: user controls the regex
String userRegex = request.getParameter("pattern");
Pattern p = Pattern.compile(userRegex);           // can throw PatternSyntaxException
boolean match = p.matcher(hugeInput).matches();   // can hang (ReDoS)

// Safe approach:
public Optional<Pattern> safeCompile(String regex) {
    try {
        // Validate length
        if (regex.length() > 100) return Optional.empty();

        // Compile with timeout wrapper
        Pattern p = Pattern.compile(regex);
        return Optional.of(p);
    } catch (PatternSyntaxException e) {
        return Optional.empty();
    }
}

// Execute with timeout
ExecutorService executor = Executors.newSingleThreadExecutor();
Future<Boolean> future = executor.submit(() -> pattern.matcher(input).matches());
try {
    return future.get(1, TimeUnit.SECONDS);
} catch (TimeoutException e) {
    future.cancel(true);
    throw new IllegalArgumentException("Regex too complex");
}
```

⚡ **Follow-up Trap:** "Can `Pattern.compile()` itself be exploited?"
Yes — extremely complex patterns can consume excessive memory during NFA compilation. Always validate regex length and complexity before compilation.

---

**Q29: You're migrating a legacy app from Java 8 to Java 17. The app uses `substring()` to extract fields from fixed-width records. Any risks?**

No risks from `substring()` behavior — the copy-on-substring change happened in Java 7u6, well before Java 8. However, check for:

```java
// 1. trim() vs strip() — if data contains Unicode whitespace
record.trim();   // only ASCII whitespace in Java 8
record.strip();  // use this in Java 17 for Unicode-aware trimming

// 2. Compact Strings may change performance profile
// Latin-1 strings use byte[] (1 byte/char) — faster for ASCII data
// Multi-byte strings use UTF-16 encoding internally

// 3. Text blocks for any hardcoded format templates
// Before:
String template = "Name: %-20s Age: %3d\n" +
                  "City: %-20s\n";
// After:
String template = """
    Name: %-20s Age: %3d
    City: %-20s
    """;
```

---

**Q30: How would you implement a case-insensitive, locale-aware String comparison?**

```java
// WRONG for internationalization
s1.toLowerCase().equals(s2.toLowerCase()); // Turkish 'I' problem!

// In Turkish locale:
// "I".toLowerCase(Locale.TURKISH) → "ı" (dotless i)
// "I".toLowerCase(Locale.ENGLISH) → "i"

// CORRECT: use Collator for locale-sensitive comparison
Collator collator = Collator.getInstance(Locale.GERMAN);
collator.setStrength(Collator.SECONDARY); // ignore case
int cmp = collator.compare("straße", "STRASSE"); // 0 — equal in German

// For simple case-insensitive comparison (English/ASCII):
s1.equalsIgnoreCase(s2); // fine for non-locale-sensitive contexts
```

💡 **Real-world Insight:** In multi-language applications, never use `toLowerCase()` without an explicit `Locale`. The default locale varies by JVM/server configuration and can produce inconsistent results across environments.

---

**Q31: A microservice receives JSON with fields like `"status": "ACTIVE"` repeated millions of times. How do you optimize memory?**

```java
// Problem: Jackson creates a new String for each "ACTIVE" occurrence
// Solution 1: Enable Jackson's string interning for field names
ObjectMapper mapper = new ObjectMapper();
mapper.getFactory().enable(JsonFactory.Feature.INTERN_FIELD_NAMES); // default: on

// Solution 2: Manual interning for known repeated values
public class StatusDeserializer extends JsonDeserializer<String> {
    private static final Map<String, String> CACHE = Map.of(
        "ACTIVE", "ACTIVE",
        "INACTIVE", "INACTIVE",
        "PENDING", "PENDING"
    );

    @Override
    public String deserialize(JsonParser p, DeserializationContext ctx) throws IOException {
        String value = p.getText();
        return CACHE.getOrDefault(value, value);
    }
}

// Solution 3: Use enum instead of String
enum Status { ACTIVE, INACTIVE, PENDING }
```

⚡ **Follow-up Trap:** "Should you call `intern()` on deserialized values?"
Not blindly. `intern()` has a global lock and can become a bottleneck. A local `ConcurrentHashMap` cache (bounded with eviction) is safer for high-throughput scenarios.

---

**Q32: You need to mask sensitive data (credit card numbers, SSNs) in log output. How?**

```java
private static final Pattern CREDIT_CARD =
    Pattern.compile("\\b(\\d{4})[-\\s]?\\d{4}[-\\s]?\\d{4}[-\\s]?(\\d{4})\\b");

private static final Pattern SSN =
    Pattern.compile("\\b\\d{3}-\\d{2}-(\\d{4})\\b");

public String maskSensitiveData(String logMessage) {
    String masked = CREDIT_CARD.matcher(logMessage)
        .replaceAll("$1-****-****-$2");    // "4111-****-****-1111"

    masked = SSN.matcher(masked)
        .replaceAll("***-**-$1");          // "***-**-6789"

    return masked;
}

// Usage in logging
log.info("Payment processed: {}", maskSensitiveData(transactionDetails));
```

💡 **Real-world Insight:** In production, use a logging framework's built-in masking (Logback's `MaskingPatternLayout`, Log4j2's `Replace` plugin) rather than manual regex replacement. This ensures all log outputs are covered.

---

**Q33: Explain what `String.chars()` returns for emoji and why it can be problematic.**

```java
String emoji = "🎉";
System.out.println(emoji.length());        // 2 — two UTF-16 code units (surrogate pair)
System.out.println(emoji.codePointCount(0, emoji.length())); // 1 — one Unicode code point

// chars() returns individual chars — BREAKS surrogates
emoji.chars().forEach(c -> System.out.printf("U+%04X ", c));
// U+D83C U+DF89 — garbage surrogate values!

// codePoints() handles surrogates correctly
emoji.codePoints().forEach(cp -> System.out.printf("U+%X ", cp));
// U+1F389 — party popper emoji
```

This matters when:
- Counting visible characters: use `codePointCount()`, not `length()`
- Iterating over user text: use `codePoints()`, not `chars()`
- Truncating strings: use `offsetByCodePoints()` to find safe cut points

---

**Q34: You have a method that accepts a regex pattern and a replacement string. How do you protect against replacement string injection?**

```java
// Problem: $ and \ have special meaning in replacement strings
String userReplacement = "$1 or \\1"; // user-controlled input

// UNSAFE:
input.replaceAll(pattern, userReplacement); // interprets $1 as group reference

// SAFE: escape the replacement string
input.replaceAll(pattern, Matcher.quoteReplacement(userReplacement));

// Similarly, to use user input as a literal regex (not as pattern):
Pattern.compile(Pattern.quote(userInput)); // treats all chars as literals
```

⚡ **Follow-up Trap:** "What's the difference between `Pattern.quote()` and `Matcher.quoteReplacement()`?"
- `Pattern.quote(s)` — wraps `s` in `\Q...\E` so it's treated as a literal in the **search pattern**
- `Matcher.quoteReplacement(s)` — escapes `$` and `\` in the **replacement string**

---

**Q35: Design a method that checks if a string is a palindrome, handling Unicode, case-insensitivity, and ignoring non-alphanumeric characters.**

```java
public boolean isPalindrome(String input) {
    // Normalize: lowercase + extract only alphanumeric code points
    int[] codePoints = input.codePoints()
        .map(Character::toLowerCase)
        .filter(Character::isLetterOrDigit)
        .toArray();

    int left = 0, right = codePoints.length - 1;
    while (left < right) {
        if (codePoints[left] != codePoints[right]) {
            return false;
        }
        left++;
        right--;
    }
    return true;
}

// Works with:
isPalindrome("A man, a plan, a canal: Panama"); // true
isPalindrome("Résumé müseR");                   // true (Unicode-aware)
isPalindrome("🏎️race car🏎️");                    // true (handles emoji)
```

The key insight is using `codePoints()` instead of `charAt()` to correctly handle multi-byte Unicode characters, and `Character.toLowerCase(int codePoint)` which works with full Unicode code points rather than just BMP `char` values.

---

File created. 300+ lines covering all requested topics.
