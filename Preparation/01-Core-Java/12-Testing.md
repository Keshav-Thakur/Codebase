# Chapter 12: Testing — JUnit 5, Mockito & TDD

> *"The quality of your tests reveals the quality of your engineering. In interviews, testing questions separate senior engineers from everyone else."*

---

## Part 1: Theory Q&A

---

### Q1. Explain the JUnit 5 architecture. How is it different from JUnit 4?

**Answer:**
JUnit 5 is split into three sub-projects:

| Module | Purpose |
|---|---|
| **JUnit Platform** | Foundation for launching test frameworks — provides `TestEngine` API, console launcher, IDE/build tool integration |
| **JUnit Jupiter** | The new programming model and extension model (what you write tests with) |
| **JUnit Vintage** | Backward compatibility — runs JUnit 3/4 tests on the JUnit 5 platform |

**Key differences from JUnit 4:**

| Feature | JUnit 4 | JUnit 5 |
|---|---|---|
| Package | `org.junit` | `org.junit.jupiter.api` |
| Test annotation | `@Test` | `@Test` (no `expected` or `timeout` params) |
| Lifecycle | `@Before`/`@After` | `@BeforeEach`/`@AfterEach` |
| Class-level | `@BeforeClass`/`@AfterClass` | `@BeforeAll`/`@AfterAll` |
| Assertions | `Assert.assertEquals` | `Assertions.assertEquals` (message is LAST param) |
| Assumptions | `Assume` | `Assumptions` |
| Extensions | `@RunWith` + `@Rule` | `@ExtendWith` (unified model) |
| Test class visibility | `public` required | **Package-private is fine** |

```java
// JUnit 4
@RunWith(MockitoJUnitRunner.class)
public class UserServiceTest {
    @Before
    public void setUp() { ... }
    @Test(expected = IllegalArgumentException.class)
    public void testInvalidInput() { ... }
}

// JUnit 5
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @BeforeEach
    void setUp() { ... }
    @Test
    void shouldThrowOnInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.validate(null));
    }
}
```

**Follow-up trap:** *"Can you run JUnit 4 and JUnit 5 tests in the same project?"*
Yes, that's exactly what JUnit Vintage is for. Add `junit-vintage-engine` to your classpath and both run on the JUnit Platform.

---

### Q2. Explain the JUnit 5 test lifecycle. What's the execution order?

**Answer:**

```
@BeforeAll (once per class — must be static*)
    │
    ├── @BeforeEach (before EACH test method)
    │       │
    │       ├── @Test method1
    │       │
    │       └── @AfterEach (after EACH test method)
    │
    ├── @BeforeEach
    │       │
    │       ├── @Test method2
    │       │
    │       └── @AfterEach
    │
    └── @AfterAll (once per class — must be static*)
```

```java
class LifecycleDemo {
    @BeforeAll
    static void initAll() {
        System.out.println("1. BeforeAll — DB connection pool");
    }

    @BeforeEach
    void init() {
        System.out.println("2. BeforeEach — Reset test data");
    }

    @Test
    void testA() { System.out.println("3. Test A"); }

    @Test
    void testB() { System.out.println("3. Test B"); }

    @AfterEach
    void tearDown() {
        System.out.println("4. AfterEach — Clean up");
    }

    @AfterAll
    static void tearDownAll() {
        System.out.println("5. AfterAll — Close DB pool");
    }
}
```

**`*` Important note:** `@BeforeAll`/`@AfterAll` must be `static` by default because JUnit creates a **new instance** of the test class for each test method. You can change this with `@TestInstance(Lifecycle.PER_CLASS)`.

```java
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SharedStateTest {
    @BeforeAll
    void initAll() { /* non-static now! */ }
}
```

**Follow-up trap:** *"Why does JUnit create a new instance per test?"*
To ensure **test isolation**. If tests share instance state, one test's side effects could affect another. This is a deliberate design choice.

---

### Q3. Explain the key assertion methods in JUnit 5.

**Answer:**

```java
// Basic assertions
assertEquals(expected, actual);
assertEquals(expected, actual, "Custom failure message");
assertNotEquals(unexpected, actual);
assertTrue(condition);
assertFalse(condition);
assertNull(object);
assertNotNull(object);
assertSame(expected, actual);     // Same reference (==)
assertNotSame(expected, actual);

// Exception testing
Exception ex = assertThrows(IllegalArgumentException.class, () -> {
    service.process(null);
});
assertEquals("Input cannot be null", ex.getMessage());

// Asserting no exception
assertDoesNotThrow(() -> service.process(validInput));

// Grouped assertions — ALL are evaluated even if one fails
assertAll("user validation",
    () -> assertEquals("Alice", user.getName()),
    () -> assertEquals("alice@example.com", user.getEmail()),
    () -> assertTrue(user.isActive())
);

// Timeout assertions
assertTimeout(Duration.ofSeconds(2), () -> {
    service.heavyOperation();
});

// assertTimeoutPreemptively — kills the test if it exceeds the timeout
assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
    service.heavyOperation();
});

// Array/Iterable assertions
assertArrayEquals(new int[]{1, 2, 3}, result);
assertIterableEquals(List.of("a", "b"), result);
assertLinesMatch(List.of("\\d+", "hello"), lines);
```

**Follow-up trap:** *"What's the difference between `assertTimeout` and `assertTimeoutPreemptively`?"*
`assertTimeout` waits for completion then checks duration. `assertTimeoutPreemptively` runs the code in a **separate thread** and aborts it if it takes too long. The preemptive version can cause issues with `ThreadLocal`-dependent code (like Spring's `@Transactional`).

---

### Q4. How do parameterized tests work in JUnit 5?

**Answer:**

```java
// @ValueSource — simple single-argument tests
@ParameterizedTest
@ValueSource(strings = {"racecar", "madam", "level"})
void shouldDetectPalindrome(String word) {
    assertTrue(StringUtils.isPalindrome(word));
}

// @NullAndEmptySource — adds null and "" as test cases
@ParameterizedTest
@NullAndEmptySource
@ValueSource(strings = {"  ", "\t", "\n"})
void shouldRejectBlankInput(String input) {
    assertThrows(IllegalArgumentException.class, () -> service.process(input));
}

// @CsvSource — multiple arguments
@ParameterizedTest
@CsvSource({
    "1, 1, 2",
    "2, 3, 5",
    "-1, 1, 0",
    "0, 0, 0"
})
void shouldAddNumbers(int a, int b, int expected) {
    assertEquals(expected, calculator.add(a, b));
}

// @MethodSource — complex objects
@ParameterizedTest
@MethodSource("provideUsersForValidation")
void shouldValidateUser(User user, boolean expectedValid) {
    assertEquals(expectedValid, validator.isValid(user));
}

static Stream<Arguments> provideUsersForValidation() {
    return Stream.of(
        Arguments.of(new User("Alice", "alice@test.com"), true),
        Arguments.of(new User("", "alice@test.com"), false),
        Arguments.of(new User("Alice", "invalid-email"), false),
        Arguments.of(new User(null, null), false)
    );
}

// @EnumSource — test with enum values
@ParameterizedTest
@EnumSource(value = OrderStatus.class, names = {"PENDING", "PROCESSING"})
void shouldAllowCancellation(OrderStatus status) {
    assertTrue(orderService.canCancel(status));
}

// @CsvFileSource — load from CSV file
@ParameterizedTest
@CsvFileSource(resources = "/test-data.csv", numLinesToSkip = 1)
void shouldProcessFromFile(String name, int age, String expected) {
    assertEquals(expected, service.categorize(name, age));
}
```

**Follow-up trap:** *"How do you give parameterized tests meaningful names?"*
```java
@ParameterizedTest(name = "{index}: add({0}, {1}) = {2}")
@CsvSource({"1,1,2", "2,3,5"})
void shouldAddNumbers(int a, int b, int expected) { ... }
// Output: "1: add(1, 1) = 2", "2: add(2, 3) = 5"
```

---

### Q5. How do nested tests work and when should you use them?

**Answer:**
`@Nested` lets you group related tests hierarchically, sharing setup code:

```java
@DisplayName("UserService")
class UserServiceTest {

    private UserService service;
    private UserRepository repo;

    @BeforeEach
    void setUp() {
        repo = mock(UserRepository.class);
        service = new UserService(repo);
    }

    @Nested
    @DisplayName("when creating a user")
    class CreateUser {

        @Test
        @DisplayName("should save valid user")
        void shouldSaveValidUser() {
            User user = new User("Alice", "alice@test.com");
            when(repo.save(any())).thenReturn(user);

            User result = service.create(user);

            assertNotNull(result);
            verify(repo).save(user);
        }

        @Test
        @DisplayName("should reject duplicate email")
        void shouldRejectDuplicateEmail() {
            when(repo.existsByEmail("alice@test.com")).thenReturn(true);

            assertThrows(DuplicateEmailException.class,
                () -> service.create(new User("Alice", "alice@test.com"))
            );
        }

        @Nested
        @DisplayName("with admin role")
        class WithAdminRole {
            @Test
            @DisplayName("should bypass email verification")
            void shouldBypassVerification() {
                // inherits service and repo from outer class
            }
        }
    }

    @Nested
    @DisplayName("when deleting a user")
    class DeleteUser {
        @Test
        void shouldSoftDelete() { ... }
    }
}
```

**When to use:** When you have multiple test scenarios for the same class that share different setup contexts. It produces readable test reports:
```
UserService
  ├── when creating a user
  │   ├── should save valid user ✓
  │   ├── should reject duplicate email ✓
  │   └── with admin role
  │       └── should bypass email verification ✓
  └── when deleting a user
      └── should soft delete ✓
```

**Follow-up trap:** *"Can @Nested classes be static?"*
No. `@Nested` test classes are **inner classes** (non-static), which means they have access to the enclosing class's instance fields. `@BeforeAll`/`@AfterAll` won't work in `@Nested` classes unless you use `@TestInstance(Lifecycle.PER_CLASS)`.

---

### Q6. How does test ordering work in JUnit 5?

**Answer:**
By default, test execution order is **deterministic but intentionally non-obvious** (internal algorithm). You can control it:

```java
// Order by method name
@TestMethodOrder(MethodOrderer.MethodName.class)
class OrderedTest { ... }

// Order by @Order annotation
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderedTest {
    @Test @Order(1) void createUser() { ... }
    @Test @Order(2) void updateUser() { ... }
    @Test @Order(3) void deleteUser() { ... }
}

// Random order (to detect hidden dependencies)
@TestMethodOrder(MethodOrderer.Random.class)
class RandomTest { ... }

// DisplayName alphabetical order
@TestMethodOrder(MethodOrderer.DisplayName.class)
class AlphaTest { ... }
```

**Follow-up trap:** *"Should tests depend on execution order?"*
Almost never. Ordered tests signal a test smell — they share state. Each test should set up its own state and be independent. Exception: integration test suites where ordering avoids recreating expensive resources.

---

### Q7. Explain Mockito fundamentals — mock, spy, verify, when/thenReturn.

**Answer:**

**`mock()`** — creates a dummy object where all methods return default values (null, 0, false):

```java
UserRepository repo = mock(UserRepository.class);
repo.findById(1L); // returns null (default for object)
repo.count();       // returns 0 (default for long)
```

**`when(...).thenReturn(...)`** — defines behavior (stubbing):

```java
when(repo.findById(1L)).thenReturn(Optional.of(new User("Alice")));
when(repo.findById(999L)).thenReturn(Optional.empty());
when(repo.count()).thenReturn(42L);
```

**`spy()`** — wraps a real object; calls real methods unless stubbed:

```java
List<String> realList = new ArrayList<>();
List<String> spyList = spy(realList);

spyList.add("hello");  // REAL add() is called
assertEquals(1, spyList.size()); // Real size

when(spyList.size()).thenReturn(100); // Override just size()
assertEquals(100, spyList.size()); // Stubbed
assertEquals("hello", spyList.get(0)); // Still real
```

**`verify()`** — asserts that a method was called:

```java
service.createUser(user);

verify(repo).save(user);                    // Was save() called with this user?
verify(repo, times(1)).save(user);          // Exactly once
verify(repo, never()).delete(any());        // Never called
verify(emailService).sendWelcomeEmail(user.getEmail()); // Side effect verified
```

**Complete test example:**

```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository repo;
    @Mock private EmailService emailService;
    @InjectMocks private UserService service;

    @Test
    void shouldCreateUserAndSendWelcomeEmail() {
        User user = new User("Alice", "alice@test.com");
        when(repo.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        User result = service.create(user);

        assertEquals(1L, result.getId());
        verify(repo).save(user);
        verify(emailService).sendWelcomeEmail("alice@test.com");
    }
}
```

---

### Q8. Explain `ArgumentCaptor` and argument matchers in Mockito.

**Answer:**

**Argument matchers** — flexible matching in stubbing and verification:

```java
// any() — matches anything
when(repo.findByName(any())).thenReturn(List.of(user));

// Typed matchers
when(repo.findById(anyLong())).thenReturn(Optional.of(user));
when(repo.findByName(anyString())).thenReturn(List.of(user));
when(repo.search(eq("Alice"), anyInt())).thenReturn(List.of(user));
// IMPORTANT: if one arg uses a matcher, ALL must use matchers
// WRONG:  when(repo.search("Alice", anyInt()))
// RIGHT:  when(repo.search(eq("Alice"), anyInt()))

// argThat — custom matcher
when(repo.save(argThat(user -> user.getEmail().endsWith("@company.com"))))
    .thenReturn(savedUser);
```

**`ArgumentCaptor`** — captures the actual argument passed to a mock:

```java
@Captor
ArgumentCaptor<User> userCaptor;

@Test
void shouldSetCreationDateBeforeSaving() {
    service.create(new User("Alice", "alice@test.com"));

    verify(repo).save(userCaptor.capture());

    User savedUser = userCaptor.getValue();
    assertNotNull(savedUser.getCreatedAt());
    assertEquals("alice@test.com", savedUser.getEmail());
}

// Capturing multiple invocations
@Test
void shouldSendMultipleEmails() {
    service.notifyAll(List.of("a@test.com", "b@test.com"));

    ArgumentCaptor<String> emailCaptor = ArgumentCaptor.forClass(String.class);
    verify(emailService, times(2)).send(emailCaptor.capture());

    List<String> emails = emailCaptor.getAllValues();
    assertIterableEquals(List.of("a@test.com", "b@test.com"), emails);
}
```

**Follow-up trap:** *"When should you prefer ArgumentCaptor over argThat?"*
Use `argThat` for simple conditions in verification. Use `ArgumentCaptor` when you need to assert **multiple properties** of the captured argument — it gives you the full object to inspect.

---

### Q9. Explain `@Mock` vs `@Spy` vs `@InjectMocks`.

**Answer:**

| Annotation | What it does | Real methods? |
|---|---|---|
| `@Mock` | Creates a mock — all methods return defaults | **No** — all stubbed |
| `@Spy` | Wraps a real instance — real methods unless overridden | **Yes** — real by default |
| `@InjectMocks` | Creates real instance and injects `@Mock`/`@Spy` fields into it | **Yes** — it's the real class |

```java
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository repo;         // Fully mocked — no real DB calls

    @Spy
    private PricingCalculator calculator; // Real calculations, can override specific methods

    @InjectMocks
    private OrderService service;         // Real service with mocks injected

    @Test
    void shouldCalculateOrderTotal() {
        // calculator.calculatePrice() calls REAL method
        // repo.save() is MOCKED

        Order order = service.placeOrder(items);

        verify(repo).save(any(Order.class));
        // calculator used real logic — no stubbing needed
    }
}
```

**How `@InjectMocks` injection works:**
1. Tries **constructor injection** first (preferred)
2. Falls back to **setter injection**
3. Falls back to **field injection** (reflection)

**Follow-up trap:** *"What if `@InjectMocks` can't find a matching mock for a constructor parameter?"*
Mockito will pass `null` for the unmatched parameter. This can cause subtle `NullPointerException` at runtime. Always ensure you have mocks for ALL constructor parameters.

---

### Q10. How do you stub void methods in Mockito?

**Answer:**

```java
// doNothing() — suppress the void method (default behavior for mocks)
doNothing().when(emailService).sendEmail(any());

// doThrow() — make void method throw
doThrow(new MailException("SMTP down"))
    .when(emailService).sendEmail(any());

@Test
void shouldHandleEmailFailureGracefully() {
    doThrow(new MailException("SMTP down"))
        .when(emailService).sendEmail(anyString());

    // Service should catch the exception and continue
    assertDoesNotThrow(() -> service.createUser(user));
    verify(repo).save(user); // User still saved
}

// doAnswer() — custom logic for void methods
doAnswer(invocation -> {
    String email = invocation.getArgument(0);
    System.out.println("Would send email to: " + email);
    return null; // void methods return null
}).when(emailService).sendEmail(anyString());

// doCallRealMethod() — call the actual implementation (useful with @Spy)
doCallRealMethod().when(spyService).validate(any());
```

**Follow-up trap:** *"Why can't you use `when().thenThrow()` for void methods?"*
Because `when()` requires a return value expression inside the parentheses. `when(mock.voidMethod())` is syntactically invalid — `voidMethod()` returns void, which can't be passed to `when()`. That's why Mockito uses the `doX().when()` syntax for void methods.

---

### Q11. Explain Mockito verification modes.

**Answer:**

```java
// Exact number of invocations
verify(repo, times(1)).save(any());    // Exactly once (default)
verify(repo, times(3)).save(any());    // Exactly three times

// Range
verify(repo, atLeast(1)).save(any());  // 1 or more times
verify(repo, atLeastOnce()).save(any());// Same as atLeast(1)
verify(repo, atMost(5)).save(any());   // No more than 5 times

// Never called
verify(repo, never()).delete(any());

// No more interactions (strict)
verify(repo).save(any());
verifyNoMoreInteractions(repo);        // Fails if repo had ANY other method called

// No interactions at all
verifyNoInteractions(auditService);    // Fails if auditService was called at all

// Ordered verification
InOrder inOrder = inOrder(repo, emailService);
inOrder.verify(repo).save(any());
inOrder.verify(emailService).sendEmail(any()); // Must be called AFTER save()

// Timeout verification (for async code)
verify(repo, timeout(1000)).save(any()); // Wait up to 1s for save() to be called
verify(repo, timeout(1000).times(2)).save(any()); // Wait for 2 invocations
```

**Follow-up trap:** *"Should you verify every mock interaction in every test?"*
No. Only verify **meaningful side effects** — the things that matter for the behavior you're testing. Over-verification makes tests brittle. If a test breaks because you refactored an internal method call that doesn't affect behavior, that's a bad test.

---

### Q12. Explain the TDD workflow (Red-Green-Refactor).

**Answer:**

```
┌──────────┐     ┌──────────┐     ┌──────────┐
│   RED    │────▶│  GREEN   │────▶│ REFACTOR │──┐
│Write a   │     │Write the │     │Improve   │  │
│failing   │     │minimum   │     │code      │  │
│test      │     │code to   │     │quality   │  │
│          │     │pass      │     │          │  │
└──────────┘     └──────────┘     └──────────┘  │
     ▲                                          │
     └──────────────────────────────────────────┘
```

**Example — building a password validator:**

**Step 1 — RED** (write a failing test):
```java
@Test
void shouldRejectPasswordShorterThan8Characters() {
    PasswordValidator validator = new PasswordValidator();
    assertFalse(validator.isValid("short"));
}
// Compile error — PasswordValidator doesn't exist yet!
```

**Step 2 — GREEN** (minimum code to pass):
```java
public class PasswordValidator {
    public boolean isValid(String password) {
        return password.length() >= 8;
    }
}
```

**Step 3 — RED again** (next requirement):
```java
@Test
void shouldRejectPasswordWithoutUppercase() {
    assertFalse(validator.isValid("lowercase1"));
}
```

**Step 4 — GREEN:**
```java
public boolean isValid(String password) {
    return password.length() >= 8
        && password.chars().anyMatch(Character::isUpperCase);
}
```

**Step 5 — REFACTOR** (clean up when tests are green):
```java
public boolean isValid(String password) {
    return meetsLengthRequirement(password)
        && containsUppercase(password);
}

private boolean meetsLengthRequirement(String password) {
    return password.length() >= 8;
}

private boolean containsUppercase(String password) {
    return password.chars().anyMatch(Character::isUpperCase);
}
```

**Follow-up trap:** *"Do you always practice TDD in production code?"*
Not always. TDD works best for well-defined business logic. For exploratory code, UI, or integration work, it can slow you down. The key insight from TDD is **testability** — design your code to be testable, even if you write the tests after.

---

### Q13. What's the difference between Unit, Integration, and E2E testing?

**Answer:**

| Aspect | Unit | Integration | E2E |
|---|---|---|---|
| **Scope** | Single class/method | Multiple components together | Entire system |
| **Dependencies** | All mocked | Some real, some mocked | All real |
| **Speed** | Milliseconds | Seconds | Minutes |
| **Reliability** | Very stable | Moderate | Flaky |
| **What it catches** | Logic bugs | Wiring/configuration bugs | User-facing bugs |
| **Count** | Many (hundreds) | Moderate (dozens) | Few (handful) |

```
         /\              Few, slow, expensive
        /E2E\
       /------\
      / Integ. \         Moderate number
     /----------\
    /   Unit     \       Many, fast, cheap
   /--------------\
   Testing Pyramid
```

**Example for an Order Service:**

```java
// UNIT — tests business logic in isolation
@Test
void shouldApplyDiscountForOrderOver100() {
    PricingService pricing = new PricingService();
    BigDecimal result = pricing.calculateDiscount(new BigDecimal("150"));
    assertEquals(new BigDecimal("15.00"), result);
}

// INTEGRATION — tests DB interaction
@SpringBootTest
@Testcontainers
class OrderRepositoryIntegrationTest {
    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:15");

    @Autowired OrderRepository repo;

    @Test
    void shouldPersistOrder() {
        Order order = new Order("item-1", 2);
        repo.save(order);
        assertNotNull(order.getId());
    }
}

// E2E — tests full HTTP flow
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class OrderApiE2ETest {
    @Autowired TestRestTemplate restTemplate;

    @Test
    void shouldCreateOrderViaApi() {
        ResponseEntity<Order> response = restTemplate.postForEntity(
            "/api/orders", new OrderRequest("item-1", 2), Order.class
        );
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }
}
```

---

### Q14. What are code coverage metrics and what are their limitations?

**Answer:**

**Types of coverage:**

| Metric | What it measures |
|---|---|
| **Line coverage** | % of source code lines executed by tests |
| **Branch coverage** | % of if/else/switch branches taken |
| **Method coverage** | % of methods called |
| **Condition coverage** | % of boolean sub-expressions evaluated to both true and false |
| **Path coverage** | % of all possible execution paths (exponentially complex) |

```java
// Example: 100% line coverage but buggy
public int divide(int a, int b) {
    return a / b;
}

@Test
void testDivide() {
    assertEquals(5, divide(10, 2)); // 100% line coverage!
    // But no test for b=0 → ArithmeticException
}
```

**Limitations of coverage metrics:**

1. **High coverage ≠ good tests** — you can hit every line without asserting correctness
2. **Doesn't measure assertion quality** — `assertEquals` vs no assertion
3. **Ignores edge cases** — null, empty, boundary values
4. **Encourages testing trivial code** — getters/setters to boost numbers
5. **Branch coverage misses combinations** — `if (a && b)` needs 3 tests for full condition coverage, but branch coverage only requires 2

**Reasonable targets:**
- Business logic: 80-90% line + branch coverage
- Controllers/DTOs: Don't chase coverage
- Overall project: 70-80% is healthy

**Follow-up trap:** *"Your manager mandates 100% code coverage. What do you say?"*
I'd argue against it. 100% leads to testing trivial code (getters, constructors) and writing tests that add no value. Focus instead on **mutation testing** (PIT) — it verifies that tests actually catch bugs, not just execute lines.

---

### Q15. What are testing best practices?

**Answer:**

**1. AAA Pattern (Arrange-Act-Assert):**
```java
@Test
void shouldCalculateOrderTotal() {
    // Arrange
    Order order = new Order();
    order.addItem(new Item("Widget", new BigDecimal("10.00"), 3));
    order.addItem(new Item("Gadget", new BigDecimal("25.00"), 1));

    // Act
    BigDecimal total = order.calculateTotal();

    // Assert
    assertEquals(new BigDecimal("55.00"), total);
}
```

**2. Test naming — describe behavior, not implementation:**
```java
// BAD — describes implementation
void testCalculateTotal() { ... }

// GOOD — describes behavior
void shouldSumAllItemPricesTimesQuantity() { ... }

// GOOD — BDD-style
void givenMultipleItems_whenCalculatingTotal_thenSumsAllPrices() { ... }
```

**3. One assertion concept per test:**
```java
// BAD — testing two behaviors
@Test
void testUser() {
    service.createUser(user);
    verify(repo).save(user);          // creation behavior
    verify(emailService).send(any()); // notification behavior
    // If save fails, you never know if email works
}

// GOOD — separate tests
@Test void shouldSaveUser() { ... }
@Test void shouldSendWelcomeEmail() { ... }
```

**4. Don't test implementation details:**
```java
// BAD — testing HOW
verify(repo, times(1)).save(any());

// GOOD — testing WHAT
User result = service.findUser(1L);
assertEquals("Alice", result.getName());
```

**5. Use descriptive assertion messages:**
```java
assertTrue(user.isActive(), "User should be active after email verification");
```

**6. Keep tests independent — no shared mutable state between tests.**

---

### Q16. How does Mockito handle final classes and methods?

**Answer:**

By default, Mockito **cannot mock** final classes/methods because it creates subclass proxies (CGLIB).

**Solution:** Enable the inline mock maker (default since Mockito 5.x):

```
# src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker
mock-maker-inline
```

Or in Mockito 5+, inline mocking is the **default** — no configuration needed.

```java
// This works with inline mock maker
final class UserValidator {
    final boolean isValid(User user) { ... }
}

@Test
void canMockFinalClass() {
    UserValidator validator = mock(UserValidator.class);
    when(validator.isValid(any())).thenReturn(true);
}
```

**Follow-up trap:** *"Can Mockito mock static methods?"*
Yes, since Mockito 3.4.0 using `mockStatic()`:

```java
@Test
void shouldMockStaticMethod() {
    try (MockedStatic<UUID> mockedUuid = mockStatic(UUID.class)) {
        UUID fixedUuid = UUID.fromString("12345678-1234-1234-1234-123456789abc");
        mockedUuid.when(UUID::randomUUID).thenReturn(fixedUuid);

        assertEquals(fixedUuid, UUID.randomUUID());
    }
    // Static mock is automatically closed — original behavior restored
}
```

**Warning:** If you frequently need to mock statics, it's often a design smell. Consider injecting a wrapper or factory instead.

---

### Q17. What is `@ExtendWith` in JUnit 5 and how do extensions work?

**Answer:**
Extensions replace JUnit 4's `@RunWith` + `@Rule` with a single unified mechanism:

```java
@ExtendWith(MockitoExtension.class)   // Initializes @Mock, @Spy, @InjectMocks
@ExtendWith(SpringExtension.class)    // Spring context (used by @SpringBootTest)
class MyTest { ... }

// Multiple extensions
@ExtendWith({MockitoExtension.class, SystemPropertyExtension.class})
class MyTest { ... }
```

**Custom extension example:**

```java
// Extension that times each test
public class TimingExtension implements BeforeTestExecutionCallback, AfterTestExecutionCallback {

    private static final String START_TIME = "start_time";

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        getStore(context).put(START_TIME, System.currentTimeMillis());
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        long start = getStore(context).get(START_TIME, long.class);
        long duration = System.currentTimeMillis() - start;
        System.out.println(context.getDisplayName() + " took " + duration + "ms");
    }

    private ExtensionContext.Store getStore(ExtensionContext context) {
        return context.getStore(ExtensionContext.Namespace.create(getClass(), context.getRequiredTestMethod()));
    }
}

@ExtendWith(TimingExtension.class)
class PerformanceTest { ... }
```

**Available extension points:**
- `BeforeAllCallback`, `AfterAllCallback`
- `BeforeEachCallback`, `AfterEachCallback`
- `BeforeTestExecutionCallback`, `AfterTestExecutionCallback`
- `ParameterResolver` — inject constructor/method parameters
- `TestInstancePostProcessor` — modify test instance after creation
- `ExecutionCondition` — conditionally disable tests
- `TestWatcher` — react to test results

---

### Q18. How do you use assumptions in JUnit 5?

**Answer:**
Assumptions allow you to **abort** a test (not fail it) when preconditions aren't met:

```java
@Test
void shouldRunOnlyOnLinux() {
    assumeTrue(System.getProperty("os.name").contains("Linux"),
        "Test requires Linux");
    // Test body only runs on Linux — silently skipped otherwise
}

@Test
void shouldConnectToStagingDb() {
    assumeTrue(System.getenv("STAGING_DB_URL") != null,
        "Staging DB URL not configured");
    // Skipped in local dev, runs in CI with staging config
}

// assumingThat — conditional assertion within a test
@Test
void shouldHandlePlatformSpecificBehavior() {
    String os = System.getProperty("os.name");

    assumingThat(os.contains("Windows"), () -> {
        assertEquals("\\", File.separator);
    });

    // This always runs regardless of OS
    assertNotNull(File.separator);
}
```

---

### Q19. What's the `@Disabled` annotation and its conditional variants?

**Answer:**

```java
@Disabled("Bug #1234 — re-enable when fixed")
@Test
void brokenTest() { ... }

// Conditional disabling
@EnabledOnOs(OS.LINUX)
@Test void linuxOnly() { ... }

@EnabledOnJre(JRE.JAVA_17)
@Test void java17Only() { ... }

@EnabledIfSystemProperty(named = "env", matches = "staging|prod")
@Test void nonLocalOnly() { ... }

@EnabledIfEnvironmentVariable(named = "CI", matches = "true")
@Test void ciOnly() { ... }

// Custom conditions
@EnabledIf("isWeekday")
@Test void weekdayTest() { ... }

boolean isWeekday() {
    return !Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
               .contains(LocalDate.now().getDayOfWeek());
}
```

---

### Q20. How does `@RepeatedTest` work and when is it useful?

**Answer:**

```java
@RepeatedTest(value = 5, name = "Attempt {currentRepetition}/{totalRepetitions}")
void shouldHandleConcurrentAccess(RepetitionInfo info) {
    System.out.println("Run " + info.getCurrentRepetition());
    // Useful for detecting flaky behavior, race conditions
}
```

**Use cases:**
- Detecting intermittent failures (flaky tests)
- Testing random/probabilistic behavior
- Stress testing with concurrent access

---

### Q21. How do you use `@TempDir` for file-based tests?

**Answer:**

```java
@Test
void shouldWriteAndReadFile(@TempDir Path tempDir) throws IOException {
    Path file = tempDir.resolve("test.txt");
    Files.writeString(file, "Hello, World!");

    String content = Files.readString(file);
    assertEquals("Hello, World!", content);
    // tempDir is automatically deleted after the test
}

// Shared across all tests in a class
@TempDir
static Path sharedTempDir;

@BeforeAll
static void setup() throws IOException {
    Files.writeString(sharedTempDir.resolve("config.json"), "{}");
}
```

---

### Q22. What is test fixture and how do you manage it?

**Answer:**
A test fixture is the fixed state (data, objects, environment) that tests run against.

```java
class OrderServiceTest {

    // Shared fixtures — initialized once
    private static DataSource dataSource;

    // Per-test fixtures — fresh for each test
    private OrderService service;
    private User testUser;
    private Product testProduct;

    @BeforeAll
    static void initShared() {
        dataSource = createTestDataSource();
    }

    @BeforeEach
    void initPerTest() {
        service = new OrderService(new JdbcOrderRepository(dataSource));
        testUser = TestFixtures.createUser("Alice");
        testProduct = TestFixtures.createProduct("Widget", "10.00");
    }
}

// Fixture factory — reusable across test classes
public class TestFixtures {
    public static User createUser(String name) {
        return new User(name, name.toLowerCase() + "@test.com");
    }

    public static Product createProduct(String name, String price) {
        return new Product(name, new BigDecimal(price));
    }

    public static Order createOrder(User user, Product... products) {
        Order order = new Order(user);
        Arrays.stream(products).forEach(order::addItem);
        return order;
    }
}
```

**Follow-up trap:** *"What's the Builder pattern for test fixtures?"*
```java
User testUser = UserBuilder.aUser()
    .withName("Alice")
    .withEmail("alice@test.com")
    .withRole(Role.ADMIN)
    .build();
```
This is called the **Test Data Builder** pattern — cleaner than telescoping constructors and self-documenting.

---

### Q23. How does `assertThrows` work and how do you test exception details?

**Answer:**

```java
// Basic — assert that exception is thrown
@Test
void shouldThrowOnNullInput() {
    assertThrows(NullPointerException.class, () -> service.process(null));
}

// Assert specific exception properties
@Test
void shouldThrowWithDescriptiveMessage() {
    IllegalArgumentException ex = assertThrows(
        IllegalArgumentException.class,
        () -> service.createUser(new User("", "invalid"))
    );
    assertEquals("Name cannot be empty", ex.getMessage());
}

// Assert exception type hierarchy
@Test
void shouldThrowRuntimeException() {
    assertThrows(RuntimeException.class, () -> service.riskyOp());
    // Passes for any RuntimeException subclass
}

// Assert exception cause
@Test
void shouldWrapDatabaseException() {
    DataAccessException ex = assertThrows(
        DataAccessException.class,
        () -> service.save(entity)
    );
    assertInstanceOf(SQLException.class, ex.getCause());
}

// Assert NO exception is thrown
@Test
void shouldNotThrowOnValidInput() {
    assertDoesNotThrow(() -> service.process(validInput));
}
```

---

### Q24. What are dynamic tests in JUnit 5?

**Answer:**
`@TestFactory` generates tests at runtime — useful when test data comes from external sources:

```java
@TestFactory
Stream<DynamicTest> shouldValidateAllCountryCodes() {
    return loadCountryCodes().stream()
        .map(code -> DynamicTest.dynamicTest(
            "Validating country code: " + code,
            () -> assertTrue(CountryValidator.isValid(code))
        ));
}

@TestFactory
Collection<DynamicTest> shouldCalculateTax() {
    return List.of(
        dynamicTest("US tax", () -> assertEquals(0.08, taxCalc.rate("US"))),
        dynamicTest("UK tax", () -> assertEquals(0.20, taxCalc.rate("UK"))),
        dynamicTest("No tax", () -> assertEquals(0.00, taxCalc.rate("SG")))
    );
}
```

---

### Q25. What is the difference between `@MockBean` and `@Mock`?

**Answer:**

| Feature | `@Mock` (Mockito) | `@MockBean` (Spring Boot) |
|---|---|---|
| **Framework** | Pure Mockito | Spring Boot Test |
| **Scope** | Test class only | **Replaces bean in Spring context** |
| **Injection** | Via `@InjectMocks` | Via Spring `@Autowired` |
| **Use case** | Unit tests | Integration tests with Spring |
| **Context impact** | None | **Triggers context reload if bean changed** |

```java
// @Mock — pure unit test (fast)
@ExtendWith(MockitoExtension.class)
class UserServiceUnitTest {
    @Mock UserRepository repo;
    @InjectMocks UserService service;

    @Test
    void test() { ... }
}

// @MockBean — Spring integration test (slower)
@SpringBootTest
class UserServiceIntegrationTest {
    @MockBean UserRepository repo; // Replaces the REAL bean in Spring context
    @Autowired UserService service; // Gets the real service with mocked repo

    @Test
    void test() { ... }
}
```

**Follow-up trap:** *"Why does @MockBean slow down tests?"*
Each unique combination of `@MockBean` declarations creates a **separate Spring application context**. If test class A mocks `RepoA` and test class B mocks `RepoB`, Spring creates two contexts. Use `@MockBean` consistently across test classes to maximize context caching.

---

### Q26. Explain BDD-style testing with Mockito.

**Answer:**
Mockito's `BDDMockito` class provides aliases that read like Given-When-Then:

```java
import static org.mockito.BDDMockito.*;

@Test
void shouldReturnUserWhenFound() {
    // Given
    given(repo.findById(1L)).willReturn(Optional.of(new User("Alice")));

    // When
    User result = service.findUser(1L);

    // Then
    then(repo).should().findById(1L);
    assertThat(result.getName()).isEqualTo("Alice");
}

@Test
void shouldThrowWhenUserNotFound() {
    // Given
    given(repo.findById(anyLong())).willReturn(Optional.empty());

    // When / Then
    assertThatThrownBy(() -> service.findUser(999L))
        .isInstanceOf(UserNotFoundException.class)
        .hasMessage("User not found: 999");

    then(repo).should(never()).delete(any());
}
```

---

### Q27. How do you handle Mockito strict stubbing?

**Answer:**

Mockito (with `MockitoExtension` or `MockitoJUnitRunner`) uses **strict stubbing** by default — it detects:

1. **Unnecessary stubbing** — a `when()` that's never used
2. **Stubbing argument mismatch** — stubbed for `findById(1L)` but called with `findById(2L)`

```java
// This test FAILS with strict stubbing — unnecessary stub
@Test
void example() {
    when(repo.findById(1L)).thenReturn(Optional.of(user)); // Set up but never called!
    when(repo.count()).thenReturn(42L);

    long count = service.getUserCount();
    assertEquals(42L, count);
    // Exception: Unnecessary stubbings detected — findById(1L)
}
```

**Fixing options:**

```java
// Option 1: Remove the unnecessary stub
// Option 2: Use lenient() for specific stubs
lenient().when(repo.findById(1L)).thenReturn(Optional.of(user));

// Option 3: Disable strict stubbing (not recommended)
@MockitoSettings(strictness = Strictness.LENIENT)
class MyTest { ... }
```

**Follow-up trap:** *"Why does Mockito enforce strict stubbing?"*
It catches copy-paste errors (stubs from a different test left over), dead code in tests, and tests that don't actually exercise the code path they think they do. It improves test maintainability.

---

### Q28. How do you test code that uses `LocalDateTime.now()` or `Clock`?

**Answer:**

**Bad design (hard to test):**
```java
public class AgeCalculator {
    public int getAge(LocalDate birthDate) {
        return Period.between(birthDate, LocalDate.now()).getYears(); // Untestable!
    }
}
```

**Good design (inject `Clock`):**
```java
public class AgeCalculator {
    private final Clock clock;

    public AgeCalculator(Clock clock) {
        this.clock = clock;
    }

    public int getAge(LocalDate birthDate) {
        return Period.between(birthDate, LocalDate.now(clock)).getYears();
    }
}

@Test
void shouldCalculateAge() {
    Clock fixedClock = Clock.fixed(
        LocalDate.of(2025, 1, 1).atStartOfDay(ZoneId.systemDefault()).toInstant(),
        ZoneId.systemDefault()
    );
    AgeCalculator calculator = new AgeCalculator(fixedClock);

    assertEquals(30, calculator.getAge(LocalDate.of(1995, 1, 1)));
}
```

**Spring Boot way:**
```java
@Bean
public Clock clock() {
    return Clock.systemDefaultZone(); // Production
}

// In test:
@MockBean
private Clock clock;

@BeforeEach
void setUp() {
    when(clock.instant()).thenReturn(fixedInstant);
    when(clock.getZone()).thenReturn(ZoneId.systemDefault());
}
```

---

### Q29. What are test doubles? Explain the different types.

**Answer:**

| Type | Purpose | Example |
|---|---|---|
| **Dummy** | Passed but never used — fills parameter lists | `new User("dummy", "dummy@test.com")` |
| **Stub** | Returns canned answers | `when(repo.findById(1L)).thenReturn(user)` |
| **Spy** | Records calls + delegates to real object | `spy(realService)` |
| **Mock** | Pre-programmed with expectations, verifies interactions | `verify(repo).save(user)` |
| **Fake** | Working implementation with shortcuts | In-memory H2 instead of PostgreSQL |

```java
// Dummy — just fills a parameter, never used
User dummyUser = new User("x", "x@x.com");
service.processOrder(order, dummyUser); // dummyUser might not be accessed

// Stub — provides canned data
when(configService.getMaxRetries()).thenReturn(3);

// Fake — real but simplified implementation
class InMemoryUserRepository implements UserRepository {
    private final Map<Long, User> store = new HashMap<>();
    public User save(User u) { store.put(u.getId(), u); return u; }
    public Optional<User> findById(Long id) { return Optional.ofNullable(store.get(id)); }
}
```

---

### Q30. What is mutation testing and how does it go beyond code coverage?

**Answer:**
Mutation testing (e.g., PITest) introduces **small bugs** into your code (mutations) and checks if your tests catch them:

| Mutation | Example |
|---|---|
| Negate conditional | `if (a > b)` → `if (a <= b)` |
| Remove void call | `sendEmail(user)` → *(removed)* |
| Change return value | `return true` → `return false` |
| Change constant | `return 0` → `return 1` |

```xml
<!-- pom.xml — PITest -->
<plugin>
    <groupId>org.pitest</groupId>
    <artifactId>pitest-maven</artifactId>
    <version>1.15.0</version>
    <configuration>
        <targetClasses>com.example.service.*</targetClasses>
        <targetTests>com.example.service.*Test</targetTests>
    </configuration>
</plugin>
```

```bash
mvn test-compile org.pitest:pitest-maven:mutationCoverage
```

**Output:**
```
>> Mutations: 50 generated, 45 killed, 5 survived
>> Mutation coverage: 90%
```

If a mutation **survives** (tests still pass), your tests are missing a scenario. This is far more valuable than line coverage.

---

## Part 2: Scenario-Based Questions

---

### S1. "How do you test a method that calls an external API?"

**Answer:**

**Option 1: Mock the HTTP client**
```java
@Mock
private RestTemplate restTemplate;

@InjectMocks
private WeatherService weatherService;

@Test
void shouldReturnTemperature() {
    WeatherResponse response = new WeatherResponse(25.5);
    when(restTemplate.getForObject(anyString(), eq(WeatherResponse.class)))
        .thenReturn(response);

    double temp = weatherService.getTemperature("London");

    assertEquals(25.5, temp);
}

@Test
void shouldHandleApiTimeout() {
    when(restTemplate.getForObject(anyString(), eq(WeatherResponse.class)))
        .thenThrow(new ResourceAccessException("Timeout"));

    assertThrows(WeatherServiceException.class,
        () -> weatherService.getTemperature("London"));
}
```

**Option 2: WireMock (fake HTTP server)**
```java
@WireMockTest(httpPort = 8089)
class WeatherServiceIntegrationTest {

    private WeatherService service = new WeatherService("http://localhost:8089");

    @Test
    void shouldParseApiResponse() {
        stubFor(get(urlPathEqualTo("/weather"))
            .withQueryParam("city", equalTo("London"))
            .willReturn(aResponse()
                .withHeader("Content-Type", "application/json")
                .withBody("{\"temperature\": 25.5}")
            ));

        double temp = service.getTemperature("London");
        assertEquals(25.5, temp);
    }

    @Test
    void shouldRetryOnServerError() {
        stubFor(get(urlPathEqualTo("/weather"))
            .inScenario("retry")
            .whenScenarioStateIs(STARTED)
            .willReturn(aResponse().withStatus(500))
            .willSetStateTo("recovered"));

        stubFor(get(urlPathEqualTo("/weather"))
            .inScenario("retry")
            .whenScenarioStateIs("recovered")
            .willReturn(aResponse()
                .withBody("{\"temperature\": 25.5}")
            ));

        double temp = service.getTemperature("London");
        assertEquals(25.5, temp);
    }
}
```

**Which to use:** Use mocks for unit tests (fast, focused). Use WireMock for integration tests (verifies serialization, error handling, retry logic).

---

### S2. "Your test passes locally but fails in CI — why?"

**Answer:**

**Top causes and investigation steps:**

| Cause | How to Detect | Fix |
|---|---|---|
| **Timezone** | Test uses `LocalDate.now()` | Inject `Clock`, fix to UTC |
| **File paths** | Hardcoded `/Users/me/...` | Use classpath resources, `@TempDir` |
| **Port conflicts** | `Address already in use` | Use random ports, Testcontainers |
| **Test ordering** | Test A sets state that test B relies on | Make tests independent |
| **Race conditions** | Intermittent failures in async tests | Use `Awaitility`, proper synchronization |
| **Environment variables** | `DB_URL` not set in CI | Use CI secrets, mock env dependencies |
| **Locale/encoding** | String comparison fails | Explicitly set `Locale.US`, UTF-8 |
| **File system** | Case sensitivity (Mac vs Linux) | Consistent naming, CI matches prod OS |
| **Docker not available** | Testcontainers can't start | Install Docker in CI, use CI service containers |
| **Memory** | `OutOfMemoryError` | CI has less RAM — reduce test data size |

```java
// FRAGILE — depends on timezone
@Test
void testDate() {
    assertEquals("2025-03-31", LocalDate.now().toString()); // Fails in different TZ!
}

// ROBUST — fixed time
@Test
void testDate() {
    Clock clock = Clock.fixed(Instant.parse("2025-03-31T00:00:00Z"), ZoneId.of("UTC"));
    assertEquals("2025-03-31", LocalDate.now(clock).toString());
}
```

**Debugging technique:** Add this to your CI:
```yaml
- name: Run tests
  run: mvn test -Duser.timezone=UTC -Dfile.encoding=UTF-8
  env:
    TZ: UTC
```

---

### S3. "How do you test multithreaded code?"

**Answer:**

**Challenge:** Thread scheduling is non-deterministic — a test might pass 99/100 times.

**Strategy 1: Use `Awaitility` for async assertions**
```java
@Test
void shouldProcessAsynchronously() {
    service.submitTask("task-1");

    await().atMost(5, SECONDS)
           .pollInterval(100, MILLISECONDS)
           .until(() -> service.isCompleted("task-1"));

    assertEquals("DONE", service.getStatus("task-1"));
}
```

**Strategy 2: `CountDownLatch` for coordination**
```java
@Test
void shouldHandleConcurrentUpdates() throws Exception {
    int threadCount = 10;
    CountDownLatch startLatch = new CountDownLatch(1);
    CountDownLatch doneLatch = new CountDownLatch(threadCount);

    AtomicInteger successCount = new AtomicInteger();
    AtomicInteger failCount = new AtomicInteger();

    for (int i = 0; i < threadCount; i++) {
        new Thread(() -> {
            try {
                startLatch.await(); // All threads start simultaneously
                service.decrementStock(productId);
                successCount.incrementAndGet();
            } catch (Exception e) {
                failCount.incrementAndGet();
            } finally {
                doneLatch.countDown();
            }
        }).start();
    }

    startLatch.countDown(); // Release all threads at once
    doneLatch.await(10, TimeUnit.SECONDS); // Wait for all to finish

    assertEquals(threadCount, successCount.get() + failCount.get());
    assertEquals(0, service.getStock(productId)); // All stock consumed
}
```

**Strategy 3: Extract and test the logic separately**
```java
// Instead of testing the threading, test the logic in isolation
@Test
void shouldRejectWhenStockIsZero() {
    product.setStock(0);
    assertThrows(OutOfStockException.class, () -> service.decrementStock(product));
}
```

**Follow-up trap:** *"How do you make a concurrent test reliable?"*
1. Use `Awaitility` instead of `Thread.sleep()`
2. Run the test 100x in CI (`@RepeatedTest(100)`)
3. Use `CyclicBarrier`/`CountDownLatch` to force true concurrency
4. Test thread-safety guarantees, not specific scheduling outcomes

---

### S4. "How do you test a private method?" (and why you usually shouldn't)

**Answer:**

**Short answer:** You don't test private methods directly. You test them **through the public methods** that call them.

```java
public class OrderService {
    public BigDecimal calculateTotal(Order order) {
        BigDecimal subtotal = calculateSubtotal(order.getItems());  // private
        BigDecimal tax = calculateTax(subtotal, order.getRegion()); // private
        return subtotal.add(tax);
    }

    private BigDecimal calculateSubtotal(List<Item> items) { ... }
    private BigDecimal calculateTax(BigDecimal amount, String region) { ... }
}

// Test via public method — the private methods are implicitly tested
@Test
void shouldCalculateTotalWithTax() {
    Order order = new Order("US", List.of(new Item("Widget", "10.00", 2)));
    BigDecimal total = service.calculateTotal(order);
    assertEquals(new BigDecimal("21.60"), total); // $20 + 8% tax
}
```

**If you absolutely must test private logic directly, it's a design signal:**

```java
// BEFORE — complex private method
public class OrderService {
    private BigDecimal calculateTax(BigDecimal amount, String region) {
        // 50 lines of complex tax logic
    }
}

// AFTER — extract to its own class
public class TaxCalculator {
    public BigDecimal calculate(BigDecimal amount, String region) {
        // Same logic, now PUBLIC and testable
    }
}

@Test
void shouldCalculateUSTax() {
    assertEquals(new BigDecimal("1.60"), taxCalc.calculate(new BigDecimal("20"), "US"));
}
```

**If forced (legacy code), use reflection:**
```java
// Last resort — breaks if method is renamed
Method method = OrderService.class.getDeclaredMethod("calculateTax", BigDecimal.class, String.class);
method.setAccessible(true);
BigDecimal result = (BigDecimal) method.invoke(service, new BigDecimal("100"), "US");
```

**Follow-up trap:** *"An interviewer insists you should use `@VisibleForTesting`. Thoughts?"*
`@VisibleForTesting` (from Guava) is a compromise — it documents that a method is package-private only for testing. It's acceptable in practice, but it signals that the class might be doing too much. Consider extracting a collaborator instead.

---

### S5. "What's wrong with this test?" — Flaky test examples

**Answer:**

**Flaky Test 1: Time-dependent**
```java
@Test
void shouldExpireAfter24Hours() {
    Token token = service.createToken();
    // Occasionally fails at midnight when date rolls over
    assertEquals(LocalDate.now().plusDays(1), token.getExpiryDate());
}
```
**Fix:** Use `Clock.fixed()` to freeze time.

**Flaky Test 2: Order-dependent**
```java
@Test
void shouldReturnAllUsers() {
    List<User> users = service.findAll();
    assertEquals("Alice", users.get(0).getName()); // Assumes insertion order
}
```
**Fix:** Assert set membership, not list ordering:
```java
assertThat(users).extracting(User::getName).containsExactlyInAnyOrder("Alice", "Bob");
```

**Flaky Test 3: Port conflict**
```java
@Test
void shouldStartServer() {
    Server server = new Server(8080); // Port might be in use
    server.start();
}
```
**Fix:** Use random port: `new Server(0)` (OS assigns free port).

**Flaky Test 4: Async without proper waiting**
```java
@Test
void shouldSendEmail() {
    service.processOrder(order);
    Thread.sleep(1000);  // Arbitrary wait — might not be enough
    verify(emailService).send(any());
}
```
**Fix:** Use `Awaitility`:
```java
await().atMost(5, SECONDS).untilAsserted(
    () -> verify(emailService).send(any())
);
```

**Flaky Test 5: Shared state**
```java
static int counter = 0; // Shared across tests — order matters!

@Test void testA() { counter++; assertEquals(1, counter); }
@Test void testB() { counter++; assertEquals(2, counter); } // Fails if testB runs first
```
**Fix:** Initialize state in `@BeforeEach`.

---

### S6. "How do you test database operations without a real database?"

**Answer:**

**Tier 1: In-memory database (H2)**
```java
@DataJpaTest // Configures H2 automatically
class UserRepositoryTest {
    @Autowired
    private UserRepository repo;

    @Test
    void shouldFindByEmail() {
        repo.save(new User("Alice", "alice@test.com"));
        Optional<User> found = repo.findByEmail("alice@test.com");
        assertTrue(found.isPresent());
    }
}
```
**Pros:** Fast, easy setup. **Cons:** SQL dialect differences (H2 ≠ PostgreSQL).

**Tier 2: Testcontainers (real DB in Docker)**
```java
@Testcontainers
@SpringBootTest
class UserRepositoryTest {
    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    void shouldUsePostgresSpecificFeatures() {
        // Tests run against a REAL PostgreSQL instance
        // JSONB, full-text search, etc. all work correctly
    }
}
```
**Pros:** Real DB behavior. **Cons:** Requires Docker, slower startup.

**Tier 3: Mock the repository (for service tests)**
```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock UserRepository repo;
    @InjectMocks UserService service;

    @Test
    void shouldReturnUserFromRepo() {
        when(repo.findById(1L)).thenReturn(Optional.of(new User("Alice")));
        User user = service.getUser(1L);
        assertEquals("Alice", user.getName());
    }
}
```

**Recommendation:** Use mocked repos for unit tests, H2 for simple integration tests, Testcontainers for anything that depends on DB-specific behavior.

---

### S7. "Your code coverage is 90% but bugs still slip through — why?"

**Answer:**

**Root causes:**

1. **Tests without assertions** — execute code but don't verify behavior:
```java
@Test
void testCreateUser() {
    service.createUser(user); // No assertion! Just runs the code.
}
```

2. **Missing edge cases** — happy path tested, error paths ignored:
```java
// Tested: valid quantities (1, 5, 100)
// NOT tested: 0, -1, Integer.MAX_VALUE, null
```

3. **Missing integration tests** — units work perfectly, but wiring is broken:
```java
// Unit test mocks the repo — passes
// Real repo has a SQL typo — bug in production
```

4. **Mocks hiding real behavior** — mock returns what you expect, not what the real code does:
```java
when(repo.save(any())).thenReturn(user); // Assumes save always works
// In reality, save throws ConstraintViolationException for duplicates
```

5. **No boundary testing:**
```java
// Tested: amount = 100
// NOT tested: amount = 0, amount = -1, amount = BigDecimal.MAX_VALUE
// NOT tested: null amount, empty string parsing
```

6. **No concurrency testing** — works in single-thread test, race condition in multi-threaded prod

**How to catch these gaps:**
- **Mutation testing (PITest)** — finds tests without meaningful assertions
- **Exploratory testing** — humans thinking like attackers
- **Property-based testing (jqwik)** — generates thousands of random inputs
- **Code review focused on edge cases** — "What if this is null?"

---

### S8. "How do you test exception scenarios comprehensively?"

**Answer:**

```java
class PaymentServiceTest {

    @Mock PaymentGateway gateway;
    @InjectMocks PaymentService service;

    // Test exception is thrown
    @Test
    void shouldThrowWhenPaymentDeclined() {
        when(gateway.charge(any())).thenThrow(new PaymentDeclinedException("Insufficient funds"));

        PaymentException ex = assertThrows(PaymentException.class,
            () -> service.processPayment(new Payment("card-123", new BigDecimal("100")))
        );
        assertEquals("Payment declined: Insufficient funds", ex.getMessage());
        assertEquals("DECLINED", ex.getErrorCode());
    }

    // Test exception is handled gracefully
    @Test
    void shouldRetryOnNetworkError() {
        when(gateway.charge(any()))
            .thenThrow(new NetworkException("Timeout"))   // First call fails
            .thenReturn(new ChargeResult("txn-123"));     // Second call succeeds

        PaymentResult result = service.processPayment(payment);

        assertTrue(result.isSuccess());
        verify(gateway, times(2)).charge(any()); // Retried once
    }

    // Test cleanup happens on exception
    @Test
    void shouldReleaseResourcesOnFailure() {
        when(gateway.charge(any())).thenThrow(new RuntimeException("Fatal"));

        assertThrows(PaymentException.class, () -> service.processPayment(payment));

        verify(gateway).releaseHold(any()); // Cleanup was called
    }

    // Test wrapped exception preserves cause
    @Test
    void shouldPreserveOriginalException() {
        SQLException sqlEx = new SQLException("Connection refused");
        when(gateway.charge(any())).thenThrow(new DataAccessException("DB error", sqlEx));

        PaymentException ex = assertThrows(PaymentException.class,
            () -> service.processPayment(payment));

        assertInstanceOf(DataAccessException.class, ex.getCause());
        assertInstanceOf(SQLException.class, ex.getCause().getCause());
    }
}
```

---

### S9. "When should you use `@Spy` vs `@Mock`?"

**Answer:**

**Use `@Mock` when:**
- You want full control over all method returns
- The real implementation has side effects (DB, HTTP, file I/O)
- You're testing a collaborator's interface, not its implementation

**Use `@Spy` when:**
- Most methods should work normally, but you need to override one or two
- You want to verify that a real method was called
- The class has complex internal logic you want to exercise

```java
// @Mock — when the real EmailService would actually send emails
@Mock EmailService emailService;

// @Spy — when you want real calculation but need to override one method
@Spy PricingService pricingService;

@Test
void shouldApplySpecialDiscount() {
    // Real calculateSubtotal(), but override getDiscountRate()
    doReturn(0.20).when(pricingService).getDiscountRate(any());

    BigDecimal total = pricingService.calculateTotal(order);

    // calculateSubtotal() was called for REAL
    // getDiscountRate() returned our override
    assertEquals(expectedTotal, total);
}
```

**Common pitfall with `@Spy`:**
```java
// WRONG — calls the REAL method, then stubs (side effect already happened!)
when(spyService.riskyMethod()).thenReturn("safe");

// RIGHT — stubs WITHOUT calling the real method
doReturn("safe").when(spyService).riskyMethod();
```

---

### S10. "What are common Mockito pitfalls?"

**Answer:**

**Pitfall 1: Stubbing after `@InjectMocks` creation**
```java
@Mock UserRepository repo;
@InjectMocks UserService service; // Created BEFORE setUp()

@BeforeEach
void setUp() {
    // This works — repo was already injected (as a mock with defaults)
    when(repo.findById(1L)).thenReturn(Optional.of(user));
}
```

**Pitfall 2: Mismatched argument types**
```java
when(repo.findById(1L)).thenReturn(user);
// Later:
service.findUser(1); // int, not long! — findById(int) ≠ findById(long) — returns null
```

**Pitfall 3: Returning the same mutable object**
```java
List<User> users = new ArrayList<>();
when(repo.findAll()).thenReturn(users);

// Test A modifies the shared list
service.addUser(user); // adds to the shared list
// Test B gets a dirty list!
```
**Fix:** Return a new list each time: `when(repo.findAll()).thenAnswer(inv -> new ArrayList<>(users));`

**Pitfall 4: Mocking objects you don't own**
```java
// BAD — mocking java.util.List
List<String> mockList = mock(List.class);
when(mockList.get(0)).thenReturn("hello");
// This tells you nothing about how your code handles real lists

// GOOD — use a real list
List<String> realList = List.of("hello");
```

**Pitfall 5: Forgetting `@ExtendWith(MockitoExtension.class)`**
```java
class UserServiceTest {
    @Mock UserRepository repo;      // null! Mockito annotations not processed
    @InjectMocks UserService service; // NullPointerException
}
```

**Pitfall 6: Order of stubbing matters**
```java
when(repo.findById(anyLong())).thenReturn(Optional.of(userA));
when(repo.findById(1L)).thenReturn(Optional.of(userB));
// findById(1L) returns userB (last matching stub wins)

when(repo.findById(1L)).thenReturn(Optional.of(userB));
when(repo.findById(anyLong())).thenReturn(Optional.of(userA));
// findById(1L) returns userA! (anyLong() matches 1L too, and it's the last stub)
```
**Rule:** Define more specific stubs AFTER generic ones.

---

### S11. "How do you test with Spring's `@SpringBootTest`?"

**Answer:**

```java
// Full context — loads everything
@SpringBootTest
class FullIntegrationTest { ... }

// Web layer only
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ApiTest {
    @Autowired TestRestTemplate restTemplate;

    @Test
    void shouldCreateUser() {
        ResponseEntity<User> response = restTemplate.postForEntity(
            "/api/users", new CreateUserRequest("Alice"), User.class
        );
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }
}

// Sliced tests — load only what you need
@WebMvcTest(UserController.class) // Only web layer
class UserControllerTest {
    @Autowired MockMvc mockMvc;
    @MockBean UserService userService; // Mock the service

    @Test
    void shouldReturn404WhenUserNotFound() throws Exception {
        when(userService.findById(999L)).thenThrow(new UserNotFoundException(999L));

        mockMvc.perform(get("/api/users/999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("User not found: 999"));
    }
}

@DataJpaTest      // Only JPA layer (repo + H2)
@JsonTest          // Only JSON serialization
@RestClientTest    // Only REST client
```

**Performance tip:** Use slice tests (`@WebMvcTest`, `@DataJpaTest`) instead of `@SpringBootTest` wherever possible. Full context startup is 3-10 seconds; sliced tests are < 1 second.

---

### S12. "How do you structure tests in a real Spring Boot project?"

**Answer:**

```
src/test/
├── java/com/example/
│   ├── unit/                      # Pure unit tests (no Spring)
│   │   ├── service/
│   │   │   ├── UserServiceTest.java
│   │   │   └── OrderServiceTest.java
│   │   └── util/
│   │       └── PricingCalculatorTest.java
│   ├── integration/               # Spring context tests
│   │   ├── repository/
│   │   │   └── UserRepositoryIT.java
│   │   ├── api/
│   │   │   └── UserControllerIT.java
│   │   └── service/
│   │       └── OrderServiceIT.java
│   └── e2e/                       # Full system tests
│       └── OrderFlowE2ETest.java
└── resources/
    ├── application-test.yml       # Test config
    └── test-data/
        └── users.json             # Test fixtures
```

**Maven Surefire/Failsafe convention:**
```xml
<!-- Surefire runs unit tests (default) — *Test.java -->
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <includes>
            <include>**/*Test.java</include>
        </includes>
    </configuration>
</plugin>

<!-- Failsafe runs integration tests — *IT.java -->
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-failsafe-plugin</artifactId>
    <configuration>
        <includes>
            <include>**/*IT.java</include>
        </includes>
    </configuration>
</plugin>
```

Run: `mvn test` (unit only) vs `mvn verify` (unit + integration)

---

### S13. "How do you test REST API responses with MockMvc?"

**Answer:**

```java
@WebMvcTest(UserController.class)
class UserControllerTest {
    @Autowired MockMvc mockMvc;
    @MockBean UserService service;

    @Test
    void shouldReturnUserAsJson() throws Exception {
        when(service.findById(1L)).thenReturn(new User(1L, "Alice", "alice@test.com"));

        mockMvc.perform(get("/api/users/1")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("Alice"))
            .andExpect(jsonPath("$.email").value("alice@test.com"));
    }

    @Test
    void shouldCreateUser() throws Exception {
        when(service.create(any())).thenReturn(new User(1L, "Alice", "alice@test.com"));

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "Alice", "email": "alice@test.com"}
                """))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void shouldValidateRequestBody() throws Exception {
        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "", "email": "invalid"}
                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors").isArray())
            .andExpect(jsonPath("$.errors[?(@.field=='name')]").exists());
    }

    @Test
    void shouldReturnPaginatedResults() throws Exception {
        when(service.findAll(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(user1, user2)));

        mockMvc.perform(get("/api/users?page=0&size=10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.totalElements").value(2));
    }
}
```

---

### S14. "How do you test asynchronous code with `@Async` in Spring?"

**Answer:**

```java
@Service
public class NotificationService {
    @Async
    public CompletableFuture<String> sendNotification(String userId) {
        // Sends email asynchronously
        emailService.send(userId);
        return CompletableFuture.completedFuture("sent");
    }
}

// UNIT TEST — test the logic, not the async
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock EmailService emailService;
    @InjectMocks NotificationService service;

    @Test
    void shouldSendEmail() throws Exception {
        CompletableFuture<String> result = service.sendNotification("user-1");
        assertEquals("sent", result.get());
        verify(emailService).send("user-1");
    }
}

// INTEGRATION TEST — verify async actually works
@SpringBootTest
@EnableAsync
class NotificationServiceAsyncTest {
    @Autowired NotificationService service;
    @MockBean EmailService emailService;

    @Test
    void shouldSendNotificationAsynchronously() {
        service.sendNotification("user-1");

        // Use Awaitility — the method runs on a different thread
        await().atMost(5, SECONDS)
               .untilAsserted(() -> verify(emailService).send("user-1"));
    }
}
```

---

### S15. "How do you test scheduled tasks (`@Scheduled`)?"

**Answer:**

```java
@Component
public class DataCleanupTask {
    private final ExpiredDataRepository repo;

    @Scheduled(cron = "0 0 2 * * *") // Every day at 2 AM
    public void cleanup() {
        int deleted = repo.deleteExpiredRecords(LocalDate.now().minusDays(30));
        log.info("Deleted {} expired records", deleted);
    }
}

// Test the logic — NOT the scheduling
@ExtendWith(MockitoExtension.class)
class DataCleanupTaskTest {
    @Mock ExpiredDataRepository repo;
    @InjectMocks DataCleanupTask task;

    @Test
    void shouldDeleteRecordsOlderThan30Days() {
        when(repo.deleteExpiredRecords(any())).thenReturn(42);

        task.cleanup(); // Call directly — don't test Spring's scheduler

        verify(repo).deleteExpiredRecords(LocalDate.now().minusDays(30));
    }
}
```

**Follow-up trap:** *"How do you verify the cron expression is correct?"*
1. Use `CronExpression.parse("0 0 2 * * *")` to validate syntax
2. Write a test that calculates the next execution time:
```java
@Test
void shouldRunAtTwoAM() {
    CronExpression cron = CronExpression.parse("0 0 2 * * *");
    LocalDateTime next = cron.next(LocalDateTime.of(2025, 3, 31, 0, 0));
    assertEquals(LocalDateTime.of(2025, 3, 31, 2, 0), next);
}
```

---

### S16. "How do you test code that reads from a properties file or environment variables?"

**Answer:**

**Spring profiles:**
```yaml
# application-test.yml
payment:
  gateway:
    url: http://localhost:8089/mock-gateway
    timeout: 5000
    retries: 0
```

```java
@SpringBootTest(properties = {
    "payment.gateway.url=http://mock:8080",
    "payment.gateway.timeout=1000"
})
class PaymentTest { ... }
```

**Environment variables:**
```java
// Option 1: @SpringBootTest with properties
@SpringBootTest(properties = "API_KEY=test-key-123")

// Option 2: System.setProperty in @BeforeAll
@BeforeAll
static void setUp() {
    System.setProperty("API_KEY", "test-key-123");
}

// Option 3: JUnit 5 extension (e.g., system-stubs)
@ExtendWith(SystemStubsExtension.class)
class EnvTest {
    @SystemStub
    private EnvironmentVariables env = new EnvironmentVariables("API_KEY", "test-key-123");

    @Test
    void shouldReadApiKey() {
        assertEquals("test-key-123", System.getenv("API_KEY"));
    }
}
```

---

### S17. "How do you write a custom JUnit 5 extension?"

**Answer:**

```java
// Extension that provides a test database connection
public class DatabaseExtension implements BeforeAllCallback, AfterAllCallback,
                                          BeforeEachCallback, AfterEachCallback {

    private static Connection connection;

    @Override
    public void beforeAll(ExtensionContext context) throws Exception {
        connection = DriverManager.getConnection("jdbc:h2:mem:testdb");
        connection.createStatement().execute("CREATE TABLE users (id INT, name VARCHAR)");
    }

    @Override
    public void beforeEach(ExtensionContext context) throws Exception {
        connection.createStatement().execute("DELETE FROM users"); // Clean state
    }

    @Override
    public void afterEach(ExtensionContext context) throws Exception {
        connection.rollback();
    }

    @Override
    public void afterAll(ExtensionContext context) throws Exception {
        connection.close();
    }

    // Make the connection available to tests via parameter injection
    public static Connection getConnection() { return connection; }
}

// Extension that injects connection as a parameter
public class DatabaseParameterResolver implements ParameterResolver {
    @Override
    public boolean supportsParameter(ParameterContext paramCtx, ExtensionContext extCtx) {
        return paramCtx.getParameter().getType().equals(Connection.class);
    }

    @Override
    public Object resolveParameter(ParameterContext paramCtx, ExtensionContext extCtx) {
        return DatabaseExtension.getConnection();
    }
}

// Usage
@ExtendWith({DatabaseExtension.class, DatabaseParameterResolver.class})
class UserDaoTest {
    @Test
    void shouldInsertUser(Connection conn) throws Exception {
        conn.createStatement().execute("INSERT INTO users VALUES (1, 'Alice')");
        ResultSet rs = conn.createStatement().executeQuery("SELECT COUNT(*) FROM users");
        rs.next();
        assertEquals(1, rs.getInt(1));
    }
}
```

---

### S18. "How do you test Spring Security-protected endpoints?"

**Answer:**

```java
@WebMvcTest(AdminController.class)
@ImportAutoConfiguration(SecurityAutoConfiguration.class)
class AdminControllerSecurityTest {

    @Autowired MockMvc mockMvc;
    @MockBean AdminService adminService;

    @Test
    void shouldReturn401ForUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldAllowAdminAccess() throws Exception {
        when(adminService.getAllUsers()).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldDenyNonAdminAccess() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice", roles = "ADMIN")
    void shouldReturnCurrentUserInfo() throws Exception {
        mockMvc.perform(get("/api/admin/me"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("alice"));
    }

    // Custom authentication
    @Test
    void shouldAcceptValidJwtToken() throws Exception {
        String token = generateTestJwt("alice", "ROLE_ADMIN");

        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }
}
```

---

### S19. "What is property-based testing and when is it useful?"

**Answer:**

Instead of writing specific test cases, you define **properties** that must hold for all inputs, and the framework generates hundreds of random inputs:

```java
// Using jqwik
@Property
void absoluteValueIsNeverNegative(@ForAll int number) {
    assertTrue(Math.abs(number) >= 0);
    // Catches: Math.abs(Integer.MIN_VALUE) returns negative!
}

@Property
void reversingTwiceReturnsOriginal(@ForAll String text) {
    String reversed = new StringBuilder(text).reverse().toString();
    String doubleReversed = new StringBuilder(reversed).reverse().toString();
    assertEquals(text, doubleReversed);
}

@Property
void sortedListIsSorted(@ForAll List<@IntRange(min = -1000, max = 1000) Integer> list) {
    List<Integer> sorted = new ArrayList<>(list);
    Collections.sort(sorted);

    for (int i = 1; i < sorted.size(); i++) {
        assertTrue(sorted.get(i - 1) <= sorted.get(i));
    }
}

@Property
void encodeThenDecodeIsIdentity(@ForAll @StringLength(max = 1000) String input) {
    String encoded = Base64.getEncoder().encodeToString(input.getBytes());
    String decoded = new String(Base64.getDecoder().decode(encoded));
    assertEquals(input, decoded);
}
```

**When to use:**
- Serialization/deserialization roundtrips
- Mathematical properties (commutativity, associativity)
- Data structure invariants (sorted list stays sorted after insert)
- Parsers (valid input should parse without errors)
- Security (no input should cause a crash)

---

### S20. "How do you test legacy code that wasn't designed for testability?"

**Answer:**

**Technique 1: Seam-based testing (Michael Feathers' approach)**
```java
// Legacy code — direct static call, hard to mock
public class OrderProcessor {
    public void process(Order order) {
        // Impossible to test without sending a real email!
        EmailUtil.sendEmail(order.getUserEmail(), "Order confirmed");
    }
}

// Introduce a seam — override in tests
public class OrderProcessor {
    public void process(Order order) {
        sendEmail(order.getUserEmail(), "Order confirmed");
    }

    protected void sendEmail(String to, String subject) { // Seam!
        EmailUtil.sendEmail(to, subject);
    }
}

// Test subclass overrides the seam
class TestableOrderProcessor extends OrderProcessor {
    String lastEmailTo;
    @Override
    protected void sendEmail(String to, String subject) {
        this.lastEmailTo = to; // Capture instead of sending
    }
}
```

**Technique 2: Extract and Override**
```java
// Legacy: constructor does work
public class ReportGenerator {
    private final Connection conn;

    public ReportGenerator() {
        this.conn = DriverManager.getConnection("jdbc:prod-db"); // Yikes!
    }
}

// Refactor: extract dependency
public class ReportGenerator {
    private final Connection conn;

    public ReportGenerator() {
        this(DriverManager.getConnection("jdbc:prod-db"));
    }

    ReportGenerator(Connection conn) { // Package-private for testing
        this.conn = conn;
    }
}
```

**Technique 3: mockStatic for truly untouchable code**
```java
@Test
void shouldHandleLegacyStaticCall() {
    try (MockedStatic<LegacyUtil> mocked = mockStatic(LegacyUtil.class)) {
        mocked.when(() -> LegacyUtil.doSomething(anyString())).thenReturn("mocked");

        String result = service.processWithLegacy("input");
        assertEquals("mocked", result);
    }
}
```

---

### S21. "How do you prevent test pollution in a shared test suite?"

**Answer:**

**Test pollution** = one test's side effects affect another test.

| Type | Cause | Prevention |
|---|---|---|
| Shared static state | `static` mutable field | Reset in `@BeforeEach` or use `@TestInstance(PER_METHOD)` |
| Database state | Previous test's data persists | Use `@Transactional` (auto-rollback) or `@DirtiesContext` |
| System properties | `System.setProperty()` left behind | Restore in `@AfterEach` |
| Singletons | Global state modified | Avoid singletons or reset state |
| Spring context | `@MockBean` changes cached context | Be consistent with mocking |
| File system | Test creates files | Use `@TempDir`, clean up in `@AfterEach` |

```java
// @Transactional — auto-rollback after each test
@SpringBootTest
@Transactional // Each test runs in a transaction that's rolled back
class UserRepositoryTest {
    @Autowired UserRepository repo;

    @Test
    void testA() {
        repo.save(new User("Alice"));
        assertEquals(1, repo.count()); // Sees Alice
    }

    @Test
    void testB() {
        assertEquals(0, repo.count()); // Transaction from testA was rolled back
    }
}
```

---

### S22. "How do you test event-driven code (listeners, publishers)?"

**Answer:**

```java
@Service
public class OrderService {
    private final ApplicationEventPublisher publisher;

    public Order placeOrder(OrderRequest request) {
        Order order = createOrder(request);
        publisher.publishEvent(new OrderPlacedEvent(order));
        return order;
    }
}

@Component
public class InventoryListener {
    @EventListener
    public void onOrderPlaced(OrderPlacedEvent event) {
        reserveInventory(event.getOrder());
    }
}

// Test 1: Verify event is published (unit test)
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock ApplicationEventPublisher publisher;
    @InjectMocks OrderService service;

    @Test
    void shouldPublishOrderPlacedEvent() {
        service.placeOrder(request);

        ArgumentCaptor<OrderPlacedEvent> captor =
            ArgumentCaptor.forClass(OrderPlacedEvent.class);
        verify(publisher).publishEvent(captor.capture());

        assertEquals(request.getProductId(), captor.getValue().getOrder().getProductId());
    }
}

// Test 2: Verify listener reacts (integration test)
@SpringBootTest
class OrderEventIntegrationTest {
    @Autowired OrderService orderService;
    @MockBean InventoryService inventoryService; // Mock downstream

    @Test
    void shouldReserveInventoryWhenOrderPlaced() {
        orderService.placeOrder(request);

        verify(inventoryService).reserveInventory(any(Order.class));
    }
}
```

---

### S23. "How do you test a method that uses `Random` or generates UUIDs?"

**Answer:**

```java
// BAD design — untestable
public class TokenService {
    public String generateToken() {
        return UUID.randomUUID().toString(); // Can't predict output
    }
}

// GOOD design — inject the source of randomness
public class TokenService {
    private final Supplier<UUID> uuidSupplier;

    public TokenService() {
        this(UUID::randomUUID);              // Production default
    }

    TokenService(Supplier<UUID> uuidSupplier) { // Testable constructor
        this.uuidSupplier = uuidSupplier;
    }

    public String generateToken() {
        return uuidSupplier.get().toString();
    }
}

@Test
void shouldGeneratePredictableToken() {
    UUID fixedUuid = UUID.fromString("12345678-1234-1234-1234-123456789abc");
    TokenService service = new TokenService(() -> fixedUuid);

    assertEquals("12345678-1234-1234-1234-123456789abc", service.generateToken());
}
```

**For `Random`:**
```java
public class DiceRoller {
    private final Random random;

    public DiceRoller(Random random) { this.random = random; }

    public int roll() { return random.nextInt(6) + 1; }
}

@Test
void shouldReturnPredictableRolls() {
    Random seededRandom = new Random(42); // Deterministic seed
    DiceRoller roller = new DiceRoller(seededRandom);

    // With seed 42, first roll is always the same
    assertEquals(1, roller.roll()); // Predictable!
}
```

---

### S24. "What is contract testing and when do you use it?"

**Answer:**
Contract testing verifies that a service's API contract (request/response format) is honored by both the producer and consumer.

```java
// Consumer side (using Spring Cloud Contract)
@SpringBootTest
@AutoConfigureStubRunner(
    ids = "com.example:user-service:+:stubs:8090",
    stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
class OrderServiceContractTest {
    @Autowired OrderService orderService;

    @Test
    void shouldGetUserFromUserService() {
        // Stub runner starts WireMock with user-service's contract stubs
        User user = orderService.getUser(1L);
        assertNotNull(user);
        assertEquals("Alice", user.getName());
    }
}

// Producer side — contract definition (Groovy DSL)
// src/test/resources/contracts/shouldReturnUser.groovy
Contract.make {
    request {
        method GET()
        url "/api/users/1"
    }
    response {
        status 200
        body(id: 1, name: "Alice", email: "alice@test.com")
        headers { contentType(applicationJson()) }
    }
}
```

**When to use:**
- Microservices communicating via REST/gRPC
- When integration testing is too slow or fragile
- When teams own different services and need independent deployment
- As a replacement for expensive E2E test suites

---

### S25. "How do you use AssertJ for more readable assertions?"

**Answer:**

```java
// JUnit assertions — functional but verbose
assertEquals("Alice", user.getName());
assertTrue(users.size() >= 3);
assertNotNull(user.getEmail());

// AssertJ — fluent and expressive
assertThat(user.getName()).isEqualTo("Alice");
assertThat(users).hasSizeGreaterThanOrEqualTo(3);
assertThat(user.getEmail()).isNotNull();

// Collection assertions
assertThat(users)
    .hasSize(3)
    .extracting(User::getName)
    .containsExactlyInAnyOrder("Alice", "Bob", "Charlie");

// Exception assertions
assertThatThrownBy(() -> service.findUser(999L))
    .isInstanceOf(UserNotFoundException.class)
    .hasMessageContaining("999")
    .hasNoCause();

// String assertions
assertThat(response.getBody())
    .contains("success")
    .doesNotContain("error")
    .startsWith("{")
    .endsWith("}");

// Soft assertions — collect all failures
SoftAssertions.assertSoftly(softly -> {
    softly.assertThat(user.getName()).isEqualTo("Alice");
    softly.assertThat(user.getAge()).isGreaterThan(0);
    softly.assertThat(user.getEmail()).contains("@");
    // All failures reported together, not just the first one
});

// Object field-by-field comparison
assertThat(actual)
    .usingRecursiveComparison()
    .ignoringFields("id", "createdAt")
    .isEqualTo(expected);
```

---

### S26. "How do you measure and enforce test quality in CI?"

**Answer:**

```xml
<!-- JaCoCo — code coverage -->
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <executions>
        <execution>
            <goals><goal>prepare-agent</goal></goals>
        </execution>
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals><goal>report</goal></goals>
        </execution>
        <execution>
            <id>check</id>
            <phase>verify</phase>
            <goals><goal>check</goal></goals>
            <configuration>
                <rules>
                    <rule>
                        <element>BUNDLE</element>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                            <limit>
                                <counter>BRANCH</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.75</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

**CI pipeline stages:**
```yaml
test:
  stage: test
  script:
    - mvn test                    # Unit tests
    - mvn verify                  # Integration tests
    - mvn pitest:mutationCoverage # Mutation testing
  artifacts:
    reports:
      junit: target/surefire-reports/*.xml
      coverage: target/site/jacoco/index.html
```

---

### S27. "How do you test data serialization/deserialization (JSON)?"

**Answer:**

```java
@JsonTest
class UserJsonTest {

    @Autowired JacksonTester<User> json;

    @Test
    void shouldSerializeUser() throws Exception {
        User user = new User(1L, "Alice", "alice@test.com");

        JsonContent<User> result = json.write(user);

        assertThat(result).extractingJsonPathNumberValue("$.id").isEqualTo(1);
        assertThat(result).extractingJsonPathStringValue("$.name").isEqualTo("Alice");
        assertThat(result).doesNotHaveJsonPath("$.password"); // Sensitive field excluded
    }

    @Test
    void shouldDeserializeUser() throws Exception {
        String content = """
            {"id": 1, "name": "Alice", "email": "alice@test.com"}
            """;

        User user = json.parseObject(content);

        assertEquals(1L, user.getId());
        assertEquals("Alice", user.getName());
    }

    @Test
    void shouldHandleUnknownProperties() throws Exception {
        String content = """
            {"id": 1, "name": "Alice", "unknownField": "value"}
            """;

        assertDoesNotThrow(() -> json.parseObject(content));
    }

    @Test
    void shouldHandleDateSerialization() throws Exception {
        Event event = new Event("Meeting", LocalDateTime.of(2025, 3, 31, 10, 0));

        JsonContent<Event> result = json.write(event);

        assertThat(result).extractingJsonPathStringValue("$.dateTime")
            .isEqualTo("2025-03-31T10:00:00");
    }
}
```

---

### S28. "How do you test retry and circuit breaker logic?"

**Answer:**

```java
@ExtendWith(MockitoExtension.class)
class ResilientServiceTest {

    @Mock ExternalApi api;
    @InjectMocks ResilientService service;

    @Test
    void shouldRetryThreeTimesOnTransientFailure() {
        when(api.call())
            .thenThrow(new TransientException("Timeout"))
            .thenThrow(new TransientException("Timeout"))
            .thenReturn("success");

        String result = service.callWithRetry();

        assertEquals("success", result);
        verify(api, times(3)).call();
    }

    @Test
    void shouldFailAfterMaxRetries() {
        when(api.call()).thenThrow(new TransientException("Timeout"));

        assertThrows(ServiceUnavailableException.class,
            () -> service.callWithRetry());

        verify(api, times(3)).call(); // Tried 3 times, then gave up
    }

    @Test
    void shouldNotRetryOnPermanentFailure() {
        when(api.call()).thenThrow(new IllegalArgumentException("Bad request"));

        assertThrows(IllegalArgumentException.class,
            () -> service.callWithRetry());

        verify(api, times(1)).call(); // No retry for non-transient errors
    }
}

// Testing Resilience4j circuit breaker
@Test
void shouldOpenCircuitAfterConsecutiveFailures() {
    CircuitBreakerConfig config = CircuitBreakerConfig.custom()
        .failureRateThreshold(50)
        .minimumNumberOfCalls(4)
        .waitDurationInOpenState(Duration.ofSeconds(5))
        .build();

    CircuitBreaker breaker = CircuitBreaker.of("test", config);

    // 4 failures → circuit opens
    for (int i = 0; i < 4; i++) {
        try {
            breaker.executeSupplier(() -> { throw new RuntimeException(); });
        } catch (Exception ignored) {}
    }

    assertEquals(CircuitBreaker.State.OPEN, breaker.getState());

    // Next call is rejected without hitting the service
    assertThrows(CallNotPermittedException.class,
        () -> breaker.executeSupplier(() -> "success"));
}
```

---

### S29. "How do you test database migrations (Flyway/Liquibase)?"

**Answer:**

```java
@Testcontainers
class FlywayMigrationTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Test
    void shouldApplyAllMigrationsSuccessfully() {
        Flyway flyway = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .locations("classpath:db/migration")
            .load();

        flyway.migrate();

        // Verify final schema state
        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            DatabaseMetaData meta = conn.getMetaData();
            ResultSet tables = meta.getTables(null, "public", "users", null);
            assertTrue(tables.next(), "users table should exist");

            ResultSet columns = meta.getColumns(null, "public", "users", "email");
            assertTrue(columns.next(), "email column should exist");
        }
    }

    @Test
    void shouldMigrateDataCorrectly() {
        // Apply migrations up to V3
        Flyway flyway = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .target(MigrationVersion.fromVersion("3"))
            .load();
        flyway.migrate();

        // Insert test data in V3 schema
        jdbcTemplate.update("INSERT INTO users (name) VALUES (?)", "Alice");

        // Apply V4 migration (adds email column with default)
        flyway = Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .load();
        flyway.migrate();

        // Verify data survived migration
        String email = jdbcTemplate.queryForObject(
            "SELECT email FROM users WHERE name = ?", String.class, "Alice"
        );
        assertEquals("unknown@example.com", email); // Default value from V4
    }
}
```

---

### S30. "Design a testing strategy for a new microservice from scratch."

**Answer:**

**1. Testing pyramid plan:**

```
Layer          | Count  | Tools                     | What it validates
─────────────── ──────── ─────────────────────────── ────────────────────────────
Unit           | ~200   | JUnit 5, Mockito          | Business logic, validation
Integration    | ~50    | Testcontainers, WireMock  | DB queries, API contracts
Component      | ~20    | @SpringBootTest           | Full service with mocks for externals
Contract       | ~10    | Spring Cloud Contract     | API compatibility with consumers
E2E            | ~5     | TestRestTemplate          | Critical user journeys
Performance    | ~3     | JMH, Gatling              | Latency, throughput baselines
```

**2. What to test at each layer:**

```java
// UNIT — pure business logic
@Test void shouldRejectOrderExceedingCreditLimit() { ... }
@Test void shouldCalculateTaxBasedOnRegion() { ... }
@Test void shouldApplyLoyaltyDiscount() { ... }

// INTEGRATION — data layer
@Test void shouldPersistOrderWithItems() { ... }
@Test void shouldFindOrdersByDateRange() { ... }
@Test void shouldHandleConcurrentStockReduction() { ... }

// COMPONENT — full service
@Test void shouldReturn201WhenOrderCreated() { ... }
@Test void shouldReturn400WhenInvalidInput() { ... }
@Test void shouldReturn503WhenPaymentServiceDown() { ... }

// CONTRACT — API compatibility
@Test void shouldReturnOrderInExpectedFormat() { ... }

// E2E — critical paths
@Test void shouldCompleteFullOrderFlow() { ... }
```

**3. CI pipeline:**
```yaml
stages:
  - unit-tests:        # 30 seconds — runs on every commit
      run: mvn test -Dgroups=unit
  - integration-tests: # 2 minutes — runs on every PR
      run: mvn verify -Dgroups=integration
      services: [postgres, redis]
  - contract-tests:    # 1 minute — runs on every PR
      run: mvn verify -Dgroups=contract
  - e2e-tests:         # 5 minutes — runs before merge to main
      run: mvn verify -Dgroups=e2e
  - mutation-tests:    # 10 minutes — runs nightly
      run: mvn pitest:mutationCoverage
```

**4. Non-negotiable testing rules:**
- Every bug fix includes a regression test
- No PR merges with test coverage below 80%
- Flaky tests are quarantined and fixed within 48 hours
- Integration tests use Testcontainers, not shared dev databases
- Tests are named for behavior, not implementation
