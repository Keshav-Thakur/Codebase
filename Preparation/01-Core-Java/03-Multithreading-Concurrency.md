# Chapter 3: Multithreading & Concurrency

---

## Part A: Theory Questions (25)

---

**Q1: What are the three ways to create a thread in Java? Why is Callable preferred over Runnable?**

| Approach | Return Value | Exception Handling | Interface |
|----------|-------------|-------------------|-----------|
| `extends Thread` | ❌ | ❌ checked | `run()` |
| `implements Runnable` | ❌ | ❌ checked | `run()` |
| `implements Callable<V>` | ✅ `Future<V>` | ✅ throws Exception | `call()` |

```java
// Thread class — tightly coupled, wastes single inheritance
class MyThread extends Thread {
    public void run() { System.out.println("Running"); }
}

// Runnable — preferred over Thread, but no return value
Runnable task = () -> System.out.println("Running");
new Thread(task).start();

// Callable — returns result, throws checked exceptions
Callable<Integer> callable = () -> {
    Thread.sleep(1000);
    return 42;
};
ExecutorService executor = Executors.newSingleThreadExecutor();
Future<Integer> future = executor.submit(callable);
int result = future.get(); // blocks until result is ready
```

**Callable is preferred because:**
- Returns a typed result via `Future<V>`
- Can throw checked exceptions (Runnable's `run()` cannot)
- Works seamlessly with `ExecutorService` and `CompletableFuture`

> ⚡ Follow-up Trap: "Can you submit a Runnable to an ExecutorService?" — Yes. `executor.submit(runnable)` returns `Future<?>` where `get()` returns `null`.

---

**Q2: Explain the complete thread lifecycle with all states.**

```
        start()
NEW ──────────► RUNNABLE ◄──────────────────────────────┐
                   │                                     │
                   │ scheduler picks                     │
                   ▼                                     │
                RUNNING ─────────────────────────────────┤
                   │         run() completes             │
                   │                                     │
          ┌────────┼────────────┐                        │
          │        │            │                        │
          ▼        ▼            ▼                        │
      BLOCKED  WAITING   TIMED_WAITING                   │
     (monitor) (wait/   (sleep/wait(ms)/                 │
               join)     join(ms))                       │
          │        │            │                        │
          └────────┴────────────┘── notify/timeout ──────┘
                   │
                   ▼
              TERMINATED
```

- **NEW** — Thread object created, `start()` not yet called
- **RUNNABLE** — Eligible to run, waiting for CPU time (JVM doesn't distinguish "ready" vs "running")
- **BLOCKED** — Waiting to acquire a monitor lock (another thread holds it)
- **WAITING** — Indefinite wait: `Object.wait()`, `Thread.join()`, `LockSupport.park()`
- **TIMED_WAITING** — Bounded wait: `Thread.sleep(ms)`, `wait(ms)`, `join(ms)`
- **TERMINATED** — `run()` completed or uncaught exception thrown

> ⚡ Follow-up Trap: "What's the difference between BLOCKED and WAITING?" — BLOCKED is waiting for a **monitor lock**. WAITING is explicitly parked by API calls like `wait()`/`join()`. A thread in WAITING transitions to BLOCKED when notified but the lock isn't available.

---

**Q3: What is the `synchronized` keyword and how does it work internally?**

Every Java object has an **intrinsic lock** (monitor). `synchronized` acquires this lock before entering and releases it on exit (even on exception).

```java
// Method-level — locks 'this' (or Class object for static)
public synchronized void increment() {
    count++;
}

// Block-level — finer granularity, locks specific object
public void transfer(Account from, Account to, int amount) {
    synchronized (from) {
        synchronized (to) {
            from.debit(amount);
            to.credit(amount);
        }
    }
}

// Static synchronized — locks the Class object
public static synchronized void globalOp() { ... }
```

**Key properties:**
- **Mutual exclusion** — only one thread holds the lock at a time
- **Visibility** — changes made inside `synchronized` are visible to the next thread acquiring the same lock
- **Reentrant** — a thread can re-acquire a lock it already holds (recursive calls work)

> 💡 Real-world Insight: Block-level sync is almost always preferred. Method-level sync locks `this`, which is publicly accessible — any external code can `synchronized(yourObject)` and cause unexpected contention.

---

**Q4: How is `ReentrantLock` different from `synchronized`? When would you choose each?**

| Feature | `synchronized` | `ReentrantLock` |
|---------|---------------|-----------------|
| Lock acquisition | Implicit (enter block) | Explicit `lock()`/`unlock()` |
| Try without blocking | ❌ | ✅ `tryLock()` |
| Timed attempt | ❌ | ✅ `tryLock(time, unit)` |
| Interruptible | ❌ | ✅ `lockInterruptibly()` |
| Fairness policy | ❌ | ✅ `new ReentrantLock(true)` |
| Multiple conditions | 1 wait-set per monitor | Multiple `Condition` objects |
| Automatic release | ✅ (even on exception) | ❌ Must `unlock()` in finally |

```java
ReentrantLock lock = new ReentrantLock(true); // fair lock

public void safeMethod() {
    lock.lock();
    try {
        // critical section
    } finally {
        lock.unlock(); // MUST be in finally — no auto-release
    }
}

// tryLock — non-blocking, avoids deadlock
public boolean tryTransfer() {
    if (lock.tryLock(500, TimeUnit.MILLISECONDS)) {
        try {
            // do work
            return true;
        } finally {
            lock.unlock();
        }
    }
    return false; // couldn't acquire lock, handle gracefully
}
```

> ⚡ Follow-up Trap: "What happens if you forget `unlock()` in finally?" — The lock is **never released**. Every other thread waiting on it is permanently blocked. This is the #1 `ReentrantLock` bug in production.

---

**Q5: What is `ReadWriteLock` and when should you use it?**

`ReadWriteLock` maintains a pair of locks: one for reads (shared), one for writes (exclusive). Multiple readers can hold the read lock simultaneously, but a writer needs exclusive access.

```java
ReadWriteLock rwLock = new ReentrantReadWriteLock();
Map<String, String> cache = new HashMap<>();

public String read(String key) {
    rwLock.readLock().lock();
    try {
        return cache.get(key);
    } finally {
        rwLock.readLock().unlock();
    }
}

public void write(String key, String value) {
    rwLock.writeLock().lock();
    try {
        cache.put(key, value);
    } finally {
        rwLock.writeLock().unlock();
    }
}
```

**Use when:** reads vastly outnumber writes (e.g., 95% reads / 5% writes). A config cache, feature flags, or reference data store are classic examples.

**Don't use when:** writes are frequent — writer starvation is possible, and overhead of managing two locks outweighs the benefit.

> 💡 Real-world Insight: Java 8 introduced `StampedLock` with optimistic reads. It's faster than `ReadWriteLock` for read-heavy workloads but isn't reentrant and is harder to use correctly.

---

**Q6: What does `volatile` guarantee? Why is `volatile int count; count++` NOT thread-safe?**

`volatile` provides two guarantees:
1. **Visibility** — reads always see the latest write (no CPU cache staleness)
2. **Ordering** — prevents instruction reordering around volatile access (happens-before)

But `volatile` does **NOT** provide **atomicity**.

```java
volatile int count = 0;

// count++ is actually THREE operations:
// 1. READ count from main memory
// 2. INCREMENT in CPU register
// 3. WRITE back to main memory
//
// Thread A reads 5, Thread B reads 5
// Both increment to 6, both write 6
// Expected: 7, Actual: 6 — LOST UPDATE
```

**When to use volatile:**
- Boolean flags (`volatile boolean running = true;`)
- The "Double-Checked Locking" singleton pattern (prevents half-constructed object visibility)
- Publishing immutable objects

> ⚡ Follow-up Trap: "Is volatile enough for a singleton's double-checked locking?" — Yes, but the field **must** be volatile. Without it, another thread may see a partially constructed object due to instruction reordering during `new Singleton()`.

---

**Q7: Explain `wait()`, `notify()`, and `notifyAll()`. Why must you use a `while` loop, not `if`?**

These are `Object` methods that manage thread coordination on the object's monitor.

```java
// Producer-Consumer with wait/notify
class BoundedBuffer<T> {
    private final Queue<T> queue = new LinkedList<>();
    private final int capacity;

    public BoundedBuffer(int capacity) { this.capacity = capacity; }

    public synchronized void produce(T item) throws InterruptedException {
        while (queue.size() == capacity) { // WHILE, not IF
            wait(); // releases lock, thread enters WAITING
        }
        queue.add(item);
        notifyAll(); // wake up all waiting consumers
    }

    public synchronized T consume() throws InterruptedException {
        while (queue.isEmpty()) { // WHILE, not IF
            wait();
        }
        T item = queue.poll();
        notifyAll(); // wake up all waiting producers
        return item;
    }
}
```

**Why `while` and not `if`?**
1. **Spurious wakeups** — JVM/OS can wake a thread without `notify()` being called (permitted by spec)
2. **Multiple waiters** — `notifyAll()` wakes everyone, but only one can proceed. Others must re-check the condition
3. **Condition change** — between `notify()` and the awakened thread re-acquiring the lock, another thread may have already consumed the item

> 💡 Real-world Insight: Modern code should prefer `BlockingQueue` (handles all synchronization internally) or `Condition` objects from `ReentrantLock` (more flexible, supports multiple conditions).

---

**Q8: Explain `ExecutorService` and the different types of thread pools.**

`ExecutorService` decouples task submission from execution. Never create raw threads in production — use thread pools.

```java
// Fixed — bounded pool, tasks queue up if all threads busy
ExecutorService fixed = Executors.newFixedThreadPool(10);

// Cached — unbounded, creates threads on demand, reuses idle ones (60s timeout)
ExecutorService cached = Executors.newCachedThreadPool();

// Single — one thread, tasks execute sequentially
ExecutorService single = Executors.newSingleThreadExecutor();

// Scheduled — for delayed/periodic tasks
ScheduledExecutorService scheduled = Executors.newScheduledThreadPool(5);
scheduled.scheduleAtFixedRate(() -> cleanup(), 0, 1, TimeUnit.HOURS);
```

**Custom `ThreadPoolExecutor` — production-grade control:**
```java
ThreadPoolExecutor executor = new ThreadPoolExecutor(
    10,                              // corePoolSize — always alive
    50,                              // maxPoolSize — scales under load
    60L, TimeUnit.SECONDS,           // keepAlive for non-core threads
    new ArrayBlockingQueue<>(100),   // bounded queue (backpressure!)
    new ThreadFactoryBuilder()       // name threads for debugging
        .setNameFormat("api-worker-%d").build(),
    new ThreadPoolExecutor.CallerRunsPolicy() // rejection policy
);
```

**Rejection policies when queue is full AND max threads are active:**
- `AbortPolicy` — throws `RejectedExecutionException` (default)
- `CallerRunsPolicy` — submitting thread runs the task (natural throttle)
- `DiscardPolicy` — silently drops the task
- `DiscardOldestPolicy` — drops oldest queued task, retries

> ⚡ Follow-up Trap: "Why should you avoid `Executors.newCachedThreadPool()` in production?" — It creates **unlimited threads**. A traffic spike can spawn thousands of threads, exhaust memory, and crash the JVM with `OutOfMemoryError`.

---

**Q9: What is `CompletableFuture` and how do you compose async pipelines?**

`CompletableFuture` is Java 8's async programming API — far richer than `Future`.

```java
// Basic async pipeline
CompletableFuture<String> result = CompletableFuture
    .supplyAsync(() -> fetchUserFromDB(userId))        // runs in ForkJoinPool
    .thenApply(user -> user.getEmail())                // transform (sync)
    .thenCompose(email -> sendEmailAsync(email))       // flatMap (async)
    .exceptionally(ex -> {                             // error handling
        log.error("Pipeline failed", ex);
        return "fallback@example.com";
    });

// Combining two independent futures
CompletableFuture<Order> order = CompletableFuture
    .supplyAsync(() -> fetchOrder(orderId));
CompletableFuture<Inventory> stock = CompletableFuture
    .supplyAsync(() -> checkInventory(orderId));

CompletableFuture<OrderStatus> status = order
    .thenCombine(stock, (o, s) -> computeStatus(o, s)); // runs when BOTH complete

// Wait for all
CompletableFuture.allOf(future1, future2, future3).join();

// Wait for any (first to complete wins)
CompletableFuture.anyOf(future1, future2).thenAccept(System.out::println);
```

**Key methods cheat sheet:**
| Method | Input → Output | Blocking? |
|--------|---------------|-----------|
| `thenApply(fn)` | `T → U` | No (sync transform) |
| `thenCompose(fn)` | `T → CompletableFuture<U>` | No (async flatMap) |
| `thenCombine(other, fn)` | `(T, U) → V` | No (merge two) |
| `thenAccept(consumer)` | `T → void` | No (terminal) |
| `exceptionally(fn)` | `Throwable → T` | No (recover) |
| `handle(fn)` | `(T, Throwable) → U` | No (both paths) |

> 💡 Real-world Insight: Always supply a custom `Executor` to `supplyAsync` in production. The default `ForkJoinPool.commonPool()` is shared across the entire JVM — a slow task in one module starves others.

---

**Q10: How does `ConcurrentHashMap` work in Java 7 vs Java 8?**

**Java 7 — Segment locking:**
- Map split into 16 `Segment` objects (each is a mini-HashMap with its own lock)
- Concurrent writes to different segments don't block each other
- Reads mostly lock-free; writes lock only the affected segment
- Concurrency level fixed at creation time

**Java 8+ — CAS + synchronized (per-bin):**
- No more `Segment` class. Uses a flat `Node[]` array
- Empty bins: use **CAS** (`compareAndSwap`) for lock-free insertion
- Non-empty bins: `synchronized` on the **head node** of that bin only
- Long chains (≥8 nodes) convert to **red-black trees** for O(log n) lookup
- Much better scalability under high contention

```java
ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();

// Atomic operations — no external synchronization needed
map.putIfAbsent("key", 0);
map.compute("key", (k, v) -> v == null ? 1 : v + 1);  // atomic increment
map.merge("key", 1, Integer::sum);                      // atomic merge

// WRONG — not atomic, race condition
Integer val = map.get("key");
map.put("key", val + 1); // another thread may have changed val
```

> ⚡ Follow-up Trap: "`ConcurrentHashMap` size() is accurate?" — No. `size()` is an **estimate** in concurrent scenarios. Use `mappingCount()` in Java 8+ for a `long` result, but it's still a best-effort count.

---

**Q11: What is `CopyOnWriteArrayList` and when should you use it?**

Every mutation (add, set, remove) creates a **full copy** of the underlying array. Reads are lock-free and never block.

```java
CopyOnWriteArrayList<String> listeners = new CopyOnWriteArrayList<>();

// Iteration never throws ConcurrentModificationException
// because iterator uses a snapshot of the array at creation time
for (String listener : listeners) {
    notify(listener); // safe even if another thread adds/removes
}
```

**Use when:** reads vastly outnumber writes (event listeners, observer pattern, config lists).
**Avoid when:** frequent writes — each write copies the entire array, O(n) time and memory.

---

**Q12: What is a deadlock? What are the four necessary conditions?**

A deadlock occurs when two or more threads are **permanently blocked**, each waiting for a lock held by the other.

**Four Coffman conditions (ALL must hold):**
1. **Mutual Exclusion** — resources cannot be shared
2. **Hold and Wait** — thread holds one lock while waiting for another
3. **No Preemption** — locks can't be forcibly taken away
4. **Circular Wait** — T1 waits for T2's lock, T2 waits for T1's lock

**Prevention strategies:**
- **Break circular wait** — always acquire locks in a **consistent global order**
- **Break hold-and-wait** — acquire all locks atomically, or release all before retrying
- **Use `tryLock` with timeout** — `ReentrantLock.tryLock(1, SECONDS)` breaks deadlock

```java
// DEADLOCK-PRONE CODE
void transfer(Account a, Account b, int amount) {
    synchronized (a) {        // Thread1: locks A
        synchronized (b) {    // Thread1: waits for B (held by Thread2)
            a.debit(amount);
            b.credit(amount);
        }
    }
}
// Thread1: transfer(A, B) — locks A, waits B
// Thread2: transfer(B, A) — locks B, waits A → DEADLOCK

// FIX — consistent lock ordering by account ID
void transferSafe(Account a, Account b, int amount) {
    Account first = a.id < b.id ? a : b;
    Account second = a.id < b.id ? b : a;
    synchronized (first) {
        synchronized (second) {
            a.debit(amount);
            b.credit(amount);
        }
    }
}
```

> 💡 Real-world Insight: Use `jstack <pid>` or JVisualVM to detect deadlocks. The JVM prints "Found one Java-level deadlock" with the exact threads and locks involved.

---

**Q13: What is `ThreadLocal` and what's the memory leak trap with thread pools?**

`ThreadLocal` gives each thread its own isolated copy of a variable. No synchronization needed.

```java
// Common use: per-request context in web apps
private static final ThreadLocal<UserContext> userContext = new ThreadLocal<>();

public void handleRequest(HttpServletRequest req) {
    userContext.set(extractUser(req));
    try {
        // all downstream code can access without passing it around
        processBusinessLogic();
    } finally {
        userContext.remove(); // CRITICAL in thread pools!
    }
}
```

**Memory leak with thread pools:**
- Thread pools **reuse** threads. A `ThreadLocal` value set during request #1 persists when the same thread handles request #2.
- If you don't call `remove()`, you get **data leakage** (user A sees user B's data) and **memory leaks** (values can't be GC'd because the thread still references them via `ThreadLocalMap`).

```
Thread ──► ThreadLocalMap ──► Entry(ThreadLocal ref, value)
                                    │
                            WeakReference to key
                            STRONG reference to value ← LEAK!
```

The key is a `WeakReference`, but the **value is a strong reference**. Even after `ThreadLocal` is GC'd, the value stays in the map until the thread dies — which never happens in a pool.

> ⚡ Follow-up Trap: "Can `InheritableThreadLocal` solve this?" — No. It copies parent thread's values to child threads, which is a different use case. It doesn't solve the pool leak — you still must call `remove()`.

---

**Q14: What are `Atomic` classes and how does CAS work?**

`Atomic` classes use **Compare-And-Swap (CAS)** — a CPU-level instruction that atomically reads, compares, and writes in a single operation. No locks, no blocking.

```java
AtomicInteger counter = new AtomicInteger(0);

counter.incrementAndGet();    // atomic i++
counter.compareAndSet(5, 10); // if current == 5, set to 10, return true

// How CAS works internally (pseudocode):
boolean compareAndSwap(expectedValue, newValue) {
    // single atomic CPU instruction (CMPXCHG on x86)
    if (currentValue == expectedValue) {
        currentValue = newValue;
        return true;
    }
    return false; // someone else changed it, retry
}
```

**Spin loop pattern (what `incrementAndGet` does):**
```java
int prev, next;
do {
    prev = get();         // read current
    next = prev + 1;      // compute new
} while (!compareAndSet(prev, next)); // retry if someone else changed it
```

**ABA Problem:** Thread reads A, another thread changes A→B→A, first thread's CAS succeeds incorrectly. Fix: `AtomicStampedReference` adds a version stamp.

Available classes: `AtomicInteger`, `AtomicLong`, `AtomicBoolean`, `AtomicReference<V>`, `AtomicIntegerArray`, `LongAdder` (Java 8, better under high contention than `AtomicLong`).

> 💡 Real-world Insight: Under high contention, `LongAdder` outperforms `AtomicLong` by distributing updates across multiple cells and summing on read. Use it for counters/metrics.

---

**Q15: What is the Fork/Join framework?**

A parallel computation framework optimized for recursive divide-and-conquer tasks. Uses **work-stealing** — idle threads steal tasks from busy threads' deques.

```java
class SumTask extends RecursiveTask<Long> {
    private final int[] arr;
    private final int start, end;
    private static final int THRESHOLD = 10_000;

    SumTask(int[] arr, int start, int end) {
        this.arr = arr; this.start = start; this.end = end;
    }

    @Override
    protected Long compute() {
        if (end - start <= THRESHOLD) {
            // base case — compute directly
            long sum = 0;
            for (int i = start; i < end; i++) sum += arr[i];
            return sum;
        }
        int mid = (start + end) / 2;
        SumTask left = new SumTask(arr, start, mid);
        SumTask right = new SumTask(arr, mid, end);
        left.fork();              // submit left to pool
        long rightResult = right.compute(); // compute right in current thread
        long leftResult = left.join();      // wait for left
        return leftResult + rightResult;
    }
}

ForkJoinPool pool = new ForkJoinPool(); // default: Runtime.availableProcessors()
long result = pool.invoke(new SumTask(array, 0, array.length));
```

**Work-stealing:** Each thread has a deque. It pushes/pops from the **head** (LIFO). Idle threads steal from the **tail** (FIFO) of other threads' deques — minimizes contention.

> ⚡ Follow-up Trap: "`RecursiveTask` vs `RecursiveAction`?" — `RecursiveTask<V>` returns a result, `RecursiveAction` returns void. Use `RecursiveAction` for parallel side-effect tasks (e.g., parallel sort in-place).

---

**Q16: What is the happens-before relationship?**

The **happens-before** guarantee defines when memory writes by one thread are guaranteed visible to reads by another thread. Without it, threads may see stale data due to CPU caches and reordering.

**Key happens-before rules:**
1. **Program order** — within a single thread, each action happens-before the next
2. **Monitor lock** — unlock happens-before every subsequent lock of that monitor
3. **Volatile** — write to volatile happens-before every subsequent read of that volatile
4. **Thread start** — `thread.start()` happens-before any action in the started thread
5. **Thread join** — all actions in a thread happen-before `join()` returns
6. **Transitivity** — if A happens-before B, and B happens-before C, then A happens-before C

```java
// Without happens-before — Thread B may see x = 0 even after Thread A writes
int x = 0;
volatile boolean ready = false;

// Thread A
x = 42;           // (1)
ready = true;     // (2) volatile write — establishes happens-before

// Thread B
if (ready) {      // (3) volatile read — sees (2)
    print(x);     // (4) guaranteed to see 42 (transitivity: 1→2→3→4)
}
```

> 💡 Real-world Insight: This is the theoretical foundation behind `volatile`, `synchronized`, `Lock`, and `Atomic*`. If you can't identify a happens-before edge between a write and a read, you have a **data race**.

---

**Q17: What is a `BlockingQueue` and what are its variants?**

A `BlockingQueue` blocks the calling thread when you try to take from an empty queue or put into a full queue.

| Implementation | Bounded? | Ordering | Use Case |
|---------------|----------|----------|----------|
| `ArrayBlockingQueue` | ✅ (fixed) | FIFO | General producer-consumer |
| `LinkedBlockingQueue` | Optional | FIFO | Higher throughput (two locks) |
| `PriorityBlockingQueue` | ❌ (unbounded) | Priority | Task scheduling |
| `SynchronousQueue` | 0 capacity | Direct handoff | Thread pools (CachedThreadPool uses this) |
| `DelayQueue` | ❌ | Delay-based | Scheduled tasks, expiry |

```java
BlockingQueue<Task> queue = new ArrayBlockingQueue<>(100);
// Producer — blocks if queue is full
queue.put(new Task());
// Consumer — blocks if queue is empty
Task task = queue.take();
```

> ⚡ Follow-up Trap: "`LinkedBlockingQueue` default capacity?" — `Integer.MAX_VALUE`. This is effectively unbounded — can cause `OutOfMemoryError` if producer is faster than consumer. Always specify a capacity.

---

**Q18: What are `CountDownLatch` and `CyclicBarrier`?**

| Feature | `CountDownLatch` | `CyclicBarrier` |
|---------|-----------------|-----------------|
| Reusable? | ❌ One-time | ✅ Resets after each round |
| Who waits? | Main thread waits for N workers | Workers wait for each other |
| Count changes? | Counts down to 0 | Counts up to parties |

```java
// CountDownLatch — main waits for 3 services to initialize
CountDownLatch latch = new CountDownLatch(3);
for (Service s : services) {
    executor.submit(() -> {
        s.initialize();
        latch.countDown(); // decrement
    });
}
latch.await(); // main blocks until count reaches 0
System.out.println("All services ready");

// CyclicBarrier — all threads meet at a point, then proceed together
CyclicBarrier barrier = new CyclicBarrier(3, () -> System.out.println("Phase complete"));
for (int i = 0; i < 3; i++) {
    executor.submit(() -> {
        doPhase1();
        barrier.await(); // blocks until all 3 arrive
        doPhase2();
        barrier.await(); // barrier resets, blocks again
    });
}
```

---

**Q19: What is `Semaphore` and how does it differ from a lock?**

A `Semaphore` controls access to a resource by maintaining a set of **permits**. Unlike a lock (1 permit), a semaphore can allow N concurrent accesses.

```java
// Rate-limit to 5 concurrent DB connections
Semaphore semaphore = new Semaphore(5);

public Result queryDB(String sql) throws InterruptedException {
    semaphore.acquire(); // blocks if no permits available
    try {
        return executeQuery(sql);
    } finally {
        semaphore.release(); // return permit
    }
}
```

**Key difference from locks:** Semaphore permits are **not owned** — any thread can release a permit (even one that didn't acquire it). Locks are thread-owned.

---

**Q20: What is thread starvation and how do you prevent it?**

Starvation occurs when a thread can't access shared resources because higher-priority threads constantly monopolize them.

**Common causes:**
- `synchronized` with high-priority threads always winning lock acquisition
- Writer starvation in `ReadWriteLock` when readers are constant
- Unfair lock policies

**Prevention:**
```java
// Fair ReentrantLock — threads acquire in FIFO order
ReentrantLock lock = new ReentrantLock(true);

// Fair semaphore
Semaphore sem = new Semaphore(5, true);
```

> ⚡ Follow-up Trap: "Fair locks solve everything?" — No. Fair locks have **much higher overhead** (~ 2x slower) because they must maintain an ordered queue. Use only when starvation is a real problem.

---

**Q21: What is a `Phaser` and how does it improve over `CyclicBarrier`?**

`Phaser` is a reusable, flexible synchronization barrier where the number of participants can **change dynamically**.

```java
Phaser phaser = new Phaser(1); // register self

for (int i = 0; i < 3; i++) {
    phaser.register(); // dynamic registration
    executor.submit(() -> {
        doWork();
        phaser.arriveAndAwaitAdvance(); // wait for all
        doMoreWork();
        phaser.arriveAndDeregister();   // leave the party
    });
}
phaser.arriveAndDeregister(); // main deregisters
```

---

**Q22: What is the difference between `sleep()`, `wait()`, and `yield()`?**

| Method | Releases lock? | Wakes on | Purpose |
|--------|---------------|----------|---------|
| `Thread.sleep(ms)` | ❌ | Timeout | Pause execution for a duration |
| `object.wait()` | ✅ | `notify()`/`notifyAll()` | Thread coordination |
| `Thread.yield()` | ❌ | Immediately (hint) | Suggest scheduler give others a chance |

> ⚡ Follow-up Trap: "`sleep(0)` vs `yield()`?" — Nearly identical in practice. Both hint the scheduler. `yield()` gives same-priority threads a chance; `sleep(0)` may allow lower-priority threads. Neither is reliable for scheduling.

---

**Q23: What is the `interrupt()` mechanism in Java threads?**

`interrupt()` is a **cooperative** mechanism — it sets a flag. The target thread must check it.

```java
Thread worker = new Thread(() -> {
    while (!Thread.currentThread().isInterrupted()) {
        try {
            // Blocking methods throw InterruptedException
            Thread.sleep(1000);
            doWork();
        } catch (InterruptedException e) {
            // sleep/wait/join CLEARS the interrupt flag
            // Re-set it so the loop condition detects it
            Thread.currentThread().interrupt();
            break;
        }
    }
});

worker.start();
worker.interrupt(); // sets interrupt flag
```

**Critical rule:** When you catch `InterruptedException`, **always** either re-interrupt or propagate. Swallowing it silently breaks the interruption contract.

---

**Q24: What is `FutureTask`? How does it relate to `Future` and `Callable`?**

`FutureTask` implements both `Runnable` and `Future`. It wraps a `Callable` and can be submitted to a thread or executor.

```java
FutureTask<Integer> task = new FutureTask<>(() -> computeExpensiveResult());

// Can pass to Thread (Runnable)
new Thread(task).start();

// Can get result (Future)
Integer result = task.get(); // blocks

// Submitted to executor
executor.submit(task);
```

**The key insight:** `ExecutorService.submit(callable)` internally wraps the `Callable` in a `FutureTask`.

---

**Q25: What is `ThreadGroup` and should you use it?**

`ThreadGroup` is a legacy mechanism for grouping threads. It's effectively **deprecated in practice**.

- `ThreadGroup.stop()` and `ThreadGroup.suspend()` are deprecated (unsafe)
- Exception handling is better done with `Thread.UncaughtExceptionHandler`
- Thread management is better done with `ExecutorService`

> 💡 Real-world Insight: The only remaining use is `ThreadGroup.uncaughtException()` as a catch-all handler, but `Thread.setDefaultUncaughtExceptionHandler()` is cleaner and preferred.

---

## Part B: Scenario Questions (20)

---

**Q1: Two threads increment a shared counter to 10,000 each. Expected result is 20,000. What is the actual result? How do you fix it?**

**Expected:** 20,000  
**Actual:** Something less (e.g., 14,000–19,999) due to **lost updates**. `count++` is not atomic — it's read-modify-write. Both threads read the same value, increment, and overwrite each other's result.

**Three fixes:**

```java
// Fix 1: synchronized
private int count = 0;
public synchronized void increment() { count++; }

// Fix 2: AtomicInteger (lock-free, best performance)
private AtomicInteger count = new AtomicInteger(0);
public void increment() { count.incrementAndGet(); }

// Fix 3: ReentrantLock
private int count = 0;
private ReentrantLock lock = new ReentrantLock();
public void increment() {
    lock.lock();
    try { count++; }
    finally { lock.unlock(); }
}
```

> 💡 Real-world Insight: For simple counters, `AtomicInteger` or `LongAdder` is the best choice. `synchronized` is overkill, and `ReentrantLock` adds complexity. Only reach for heavier options when the critical section includes multiple operations.

---

**Q2: A REST API has a 200-thread pool but processes only 10 requests/second under load. Diagnose.**

**Likely causes (check in order):**

1. **Thread starvation from blocking I/O** — All 200 threads are blocked waiting on downstream calls (database, external API). Take a thread dump (`jstack`) — if 190+ threads show `WAITING` or `TIMED_WAITING` on socket read or DB connection acquire, this is it.

2. **Database connection pool too small** — If HikariCP has `maximumPoolSize=10`, only 10 threads can query simultaneously. The other 190 block on `getConnection()`.

3. **Synchronized bottleneck** — A `synchronized` method or block serializes all 200 threads through a single lock. One thread works while 199 wait.

4. **External API with rate limiting** — Downstream service limits to 10 RPS. Your threads queue up.

**Diagnosis steps:**
```bash
# Thread dump — see what threads are doing
jstack <pid> > threaddump.txt
grep -c "BLOCKED\|WAITING" threaddump.txt

# Check for deadlocks
jstack <pid> | grep "deadlock"

# Monitor connection pool
# HikariCP exposes metrics: hikariPool.getActiveConnections()
```

**Fix:** Increase DB pool size, add async non-blocking calls, use `CompletableFuture` for downstream I/O, or implement circuit breakers.

---

**Q3: Production throws `ConcurrentModificationException` from a shared `HashMap`. Explain and fix.**

A `HashMap` is **not thread-safe**. If one thread iterates while another modifies, the fail-fast iterator throws `ConcurrentModificationException`.

Worse: concurrent writes can corrupt the internal structure (infinite loops in Java 7 due to rehashing, data loss in Java 8+).

```java
// BROKEN — shared HashMap with no synchronization
Map<String, Session> sessions = new HashMap<>();

// Thread 1: iterating
for (Map.Entry<String, Session> e : sessions.entrySet()) { ... }

// Thread 2: modifying
sessions.put("user123", newSession); // 💥 ConcurrentModificationException
```

**Fixes:**
```java
// Fix 1: ConcurrentHashMap (preferred)
Map<String, Session> sessions = new ConcurrentHashMap<>();

// Fix 2: Collections.synchronizedMap (wraps with synchronized, less performant)
Map<String, Session> sessions = Collections.synchronizedMap(new HashMap<>());
// Still need synchronized(sessions) when iterating!

// Fix 3: CopyOnWriteArrayList for list case (reads >> writes)
```

> ⚡ Follow-up Trap: "`Collections.synchronizedMap` solves everything?" — No. Iteration is NOT synchronized. You must wrap iteration in `synchronized(map) { for (...) { } }` or you'll still get `ConcurrentModificationException`.

---

**Q4: You use `ThreadLocal` in a servlet. Users report seeing other users' data. Why?**

Servlet containers (Tomcat, Jetty) use **thread pools**. The thread handling User A's request is recycled for User B. If `ThreadLocal` wasn't cleaned up after User A's request, User B sees User A's data.

```java
// BROKEN
private static final ThreadLocal<User> currentUser = new ThreadLocal<>();

public void doGet(HttpServletRequest req, HttpServletResponse resp) {
    currentUser.set(extractUser(req));
    // ... handler code sees correct user
    // PROBLEM: no cleanup! Next request on this thread sees stale user
}

// FIXED — always clean up in finally
public void doGet(HttpServletRequest req, HttpServletResponse resp) {
    currentUser.set(extractUser(req));
    try {
        processRequest(req, resp);
    } finally {
        currentUser.remove(); // CRITICAL
    }
}
```

> 💡 Real-world Insight: Spring's `RequestContextHolder` uses `ThreadLocal` internally — but Spring's `DispatcherServlet` calls `resetContextHolders()` in a `finally` block. Always follow this pattern if you use `ThreadLocal` directly.

---

**Q5: A `CompletableFuture` chain — one stage fails. What happens to downstream stages?**

If any stage throws an exception, **all downstream `thenApply`/`thenCompose` stages are skipped**. The exception propagates to the first `exceptionally()` or `handle()` block.

```java
CompletableFuture<String> pipeline = CompletableFuture
    .supplyAsync(() -> {
        if (true) throw new RuntimeException("DB down");
        return "data";
    })
    .thenApply(data -> transform(data))    // SKIPPED
    .thenCompose(t -> enrichAsync(t))      // SKIPPED
    .thenApply(e -> format(e))             // SKIPPED
    .exceptionally(ex -> {
        log.error("Pipeline failed: " + ex.getMessage()); // EXECUTES
        return "default";
    });

String result = pipeline.join(); // "default"
```

**Key nuances:**
- `exceptionally()` returns a **recovery value** — downstream stages after it continue normally
- `handle((result, ex) -> ...)` sees BOTH success and failure — use when you need to transform both paths
- `whenComplete((result, ex) -> ...)` doesn't transform the result — use for logging/cleanup

> ⚡ Follow-up Trap: "Does `exceptionally()` catch exceptions from previous `exceptionally()` blocks?" — No. Each `exceptionally()` only catches exceptions from stages **before** it. If the recovery itself throws, you need another handler downstream.

---

**Q6: Show a deadlock scenario, its thread dump, and the fix.**

```java
// DEADLOCK CODE
Object lockA = new Object();
Object lockB = new Object();

Thread t1 = new Thread(() -> {
    synchronized (lockA) {
        sleep(100); // gives t2 time to lock B
        synchronized (lockB) { // waits for t2 to release B — NEVER HAPPENS
            System.out.println("T1 done");
        }
    }
});

Thread t2 = new Thread(() -> {
    synchronized (lockB) {
        sleep(100); // gives t1 time to lock A
        synchronized (lockA) { // waits for t1 to release A — NEVER HAPPENS
            System.out.println("T2 done");
        }
    }
});

t1.start(); t2.start();
```

**Thread dump output (`jstack`):**
```
Found one Java-level deadlock:
  "Thread-0":
    waiting to lock monitor 0x00007f... (object 0x000000076..., lockB)
    which is held by "Thread-1"
  "Thread-1":
    waiting to lock monitor 0x00007f... (object 0x000000076..., lockA)
    which is held by "Thread-0"
```

**Fix — consistent lock ordering:**
```java
// Always acquire lockA before lockB (or use comparable ID)
Thread t1 = new Thread(() -> {
    synchronized (lockA) {
        synchronized (lockB) { doWork(); }
    }
});
Thread t2 = new Thread(() -> {
    synchronized (lockA) { // SAME ORDER as t1
        synchronized (lockB) { doWork(); }
    }
});
```

---

**Q7: You have a cache that's read 99% of the time, written 1%. What concurrency strategy do you use?**

Use `ReadWriteLock` or `StampedLock` for maximum read throughput:

```java
class Cache<K, V> {
    private final Map<K, V> map = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public V get(K key) {
        lock.readLock().lock(); // multiple readers allowed concurrently
        try { return map.get(key); }
        finally { lock.readLock().unlock(); }
    }

    public void put(K key, V value) {
        lock.writeLock().lock(); // exclusive write
        try { map.put(key, value); }
        finally { lock.writeLock().unlock(); }
    }
}
```

**For even better performance (Java 8+):**
```java
// StampedLock with optimistic read
StampedLock lock = new StampedLock();

public V get(K key) {
    long stamp = lock.tryOptimisticRead(); // no lock acquired!
    V value = map.get(key);
    if (!lock.validate(stamp)) { // check if a write happened
        stamp = lock.readLock();  // fall back to read lock
        try { value = map.get(key); }
        finally { lock.unlockRead(stamp); }
    }
    return value;
}
```

> 💡 Real-world Insight: If the cache is small and refresh is infrequent, consider `ConcurrentHashMap` or even a `volatile` reference to an immutable map — swap the entire map atomically on refresh. Simpler, no locks needed.

---

**Q8: `Executors.newFixedThreadPool(10)` starts OOMing under high load. Why?**

`newFixedThreadPool(10)` uses a `LinkedBlockingQueue` with **unbounded capacity** (`Integer.MAX_VALUE`).

If tasks arrive faster than 10 threads can process them, the queue grows **without limit**, accumulating millions of task objects until the JVM runs out of heap memory.

```java
// DANGEROUS (unbounded queue)
ExecutorService pool = Executors.newFixedThreadPool(10);

// SAFE (bounded queue + rejection policy)
ExecutorService pool = new ThreadPoolExecutor(
    10, 10, 0L, TimeUnit.MILLISECONDS,
    new ArrayBlockingQueue<>(1000),              // bounded!
    new ThreadPoolExecutor.CallerRunsPolicy()    // backpressure
);
```

> ⚡ Follow-up Trap: "Which `Executors` factory methods are safe?" — None for production. All of `newFixedThreadPool`, `newSingleThreadExecutor`, and `newCachedThreadPool` use unbounded queues or unlimited threads. Always use `ThreadPoolExecutor` directly.

---

**Q9: A scheduled task runs every 5 minutes but sometimes takes 7 minutes. What happens?**

With `scheduleAtFixedRate`: The next execution starts **immediately** after the current one finishes (no overlap — single thread executes sequentially). It doesn't skip or cancel the overrun.

With `scheduleWithFixedDelay`: Waits 5 minutes **after** each completion. So the cycle becomes 7 min (execution) + 5 min (delay) = 12 minutes between starts.

```java
// Fixed rate: tries to maintain 5-min cadence (runs drift-free under normal conditions)
scheduler.scheduleAtFixedRate(task, 0, 5, TimeUnit.MINUTES);

// Fixed delay: always 5 minutes between end-of-previous and start-of-next
scheduler.scheduleWithFixedDelay(task, 0, 5, TimeUnit.MINUTES);
```

**Critical trap:** If the task throws an uncaught exception, the `ScheduledExecutorService` **silently stops scheduling** it. No logs, no errors. The task just disappears.

```java
// ALWAYS wrap in try-catch
scheduler.scheduleAtFixedRate(() -> {
    try {
        doWork();
    } catch (Exception e) {
        log.error("Scheduled task failed", e); // don't let it propagate
    }
}, 0, 5, TimeUnit.MINUTES);
```

---

**Q10: You're implementing a concurrent rate limiter that allows 100 requests per second. Which tools do you use?**

```java
class RateLimiter {
    private final Semaphore semaphore;
    private final ScheduledExecutorService scheduler;

    public RateLimiter(int permitsPerSecond) {
        this.semaphore = new Semaphore(permitsPerSecond);
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
        // Replenish permits every second
        scheduler.scheduleAtFixedRate(
            () -> semaphore.release(permitsPerSecond - semaphore.availablePermits()),
            1, 1, TimeUnit.SECONDS
        );
    }

    public boolean tryAcquire() {
        return semaphore.tryAcquire();
    }
}
```

> 💡 Real-world Insight: For production use, prefer Guava's `RateLimiter` (token bucket algorithm, smooth burst handling) or Resilience4j's rate limiter that integrates with circuit breakers and retry patterns.

---

**Q11: A `ConcurrentHashMap.size()` call in a monitoring dashboard shows wildly inconsistent numbers. Why?**

`size()` is a **best-effort estimate** under concurrent modifications. It traverses the internal table and counts entries, but concurrent puts/removes can make it inconsistent mid-traversal.

```java
ConcurrentHashMap<String, Object> map = ...;

// Unstable — traversal races with concurrent updates
int size = map.size(); // may return stale count

// Slightly better (returns long, since Java 8)
long count = map.mappingCount(); // still an estimate

// If exact count needed, use external AtomicInteger or synchronize
AtomicInteger exactCount = new AtomicInteger();
map.compute(key, (k, v) -> {
    exactCount.incrementAndGet();
    return newValue;
});
```

---

**Q12: Your application uses `parallelStream()` for CPU-intensive work. It became slower after deploying alongside a heavy batch job. Why?**

`parallelStream()` uses `ForkJoinPool.commonPool()` by default. The common pool is **shared across the entire JVM**. The batch job's `parallelStream()` operations compete for the same threads.

```java
// PROBLEM — both use commonPool
listA.parallelStream().map(this::cpuHeavy).collect(toList());  // feature A
listB.parallelStream().map(this::batchProcess).collect(toList()); // batch job

// FIX — use a dedicated ForkJoinPool for the batch
ForkJoinPool batchPool = new ForkJoinPool(4);
batchPool.submit(() ->
    listB.parallelStream().map(this::batchProcess).collect(toList())
).get();
```

> ⚡ Follow-up Trap: "How many threads does the common pool have?" — `Runtime.getRuntime().availableProcessors() - 1`. On an 8-core machine, that's 7 threads + the calling thread = 8 parallel lanes total.

---

**Q13: An API method reads from a local cache, then on miss, fetches from DB and populates the cache. Under thundering herd, DB melts. Fix it.**

**Problem:** 1000 concurrent requests for the same missing key all see cache miss, all query DB simultaneously.

```java
// BROKEN — thundering herd
public Data getData(String key) {
    Data data = cache.get(key);
    if (data == null) {
        data = db.query(key);   // 1000 threads hit DB
        cache.put(key, data);
    }
    return data;
}

// FIX — use ConcurrentHashMap.computeIfAbsent (single-flight)
ConcurrentHashMap<String, Data> cache = new ConcurrentHashMap<>();

public Data getData(String key) {
    return cache.computeIfAbsent(key, k -> db.query(k));
    // Only ONE thread calls db.query for a given key
    // Others block on the same key until value is computed
}
```

> ⚡ Follow-up Trap: "`computeIfAbsent` locks the entire map?" — No. In Java 8+, it only **locks the bin** (hash bucket) for that key. Other keys are unaffected.

---

**Q14: You need to call 3 external services in parallel and combine results. If any takes >2 seconds, use a default. Implement it.**

```java
public OrderSummary getOrderSummary(String orderId) {
    ExecutorService pool = Executors.newFixedThreadPool(3);

    CompletableFuture<UserProfile> userFuture = CompletableFuture
        .supplyAsync(() -> userService.getProfile(orderId), pool)
        .completeOnTimeout(UserProfile.DEFAULT, 2, TimeUnit.SECONDS);

    CompletableFuture<Inventory> inventoryFuture = CompletableFuture
        .supplyAsync(() -> inventoryService.check(orderId), pool)
        .completeOnTimeout(Inventory.DEFAULT, 2, TimeUnit.SECONDS);

    CompletableFuture<Pricing> pricingFuture = CompletableFuture
        .supplyAsync(() -> pricingService.calculate(orderId), pool)
        .completeOnTimeout(Pricing.DEFAULT, 2, TimeUnit.SECONDS);

    return userFuture.thenCombine(inventoryFuture, (u, i) -> new Pair<>(u, i))
        .thenCombine(pricingFuture, (pair, p) ->
            new OrderSummary(pair.first, pair.second, p))
        .join();
}
```

> 💡 Real-world Insight: `completeOnTimeout` (Java 9+) is cleaner than `get(timeout)` because it doesn't throw an exception — it gracefully provides a fallback and the pipeline continues.

---

**Q15: `String.intern()` causes contention under high load. Why?**

`String.intern()` adds strings to the JVM's internal string pool, which is protected by a **global lock**. Under high concurrency, all threads contend for this lock, serializing access.

```java
// BROKEN — global lock contention
public String process(String input) {
    return input.intern(); // all threads serialize here
}

// FIX — use a ConcurrentHashMap as a local pool
private final ConcurrentHashMap<String, String> pool = new ConcurrentHashMap<>();

public String process(String input) {
    return pool.computeIfAbsent(input, k -> k); // lock-free per bucket
}
```

---

**Q16: Your thread dump shows 50 threads in `BLOCKED` state, all waiting on a logging framework's synchronized method. Fix it.**

**Root cause:** The logging framework (e.g., Log4j 1.x) uses `synchronized` internally, serializing all log writes.

**Fixes:**
1. **Upgrade to async logging** — Log4j 2 with `AsyncAppender` or Logback's `AsyncAppender` uses a `BlockingQueue` internally
2. **Use LMAX Disruptor** — Log4j 2 `AsyncLogger` uses a lock-free ring buffer
3. **Reduce log verbosity** — Don't log at DEBUG in production

```xml
<!-- Log4j 2 async logger config -->
<Configuration>
    <Appenders>
        <File name="File" fileName="app.log"/>
    </Appenders>
    <Loggers>
        <AsyncLogger name="com.myapp" level="info">
            <AppenderRef ref="File"/>
        </AsyncLogger>
    </Loggers>
</Configuration>
```

---

**Q17: Your Spring Boot app with `@Async` methods isn't actually running them asynchronously. Why?**

Common causes:

1. **Missing `@EnableAsync`** — Spring needs this on a `@Configuration` class to activate async processing
2. **Self-invocation** — calling `@Async` method from the same class bypasses the proxy

```java
@Service
public class OrderService {
    // BROKEN — self-invocation bypasses proxy
    public void processOrder(Order order) {
        sendNotification(order); // calls directly, NOT async
    }

    @Async
    public void sendNotification(Order order) { ... }
}

// FIX — inject self or extract to separate service
@Service
public class OrderService {
    @Autowired
    private NotificationService notificationService; // separate bean

    public void processOrder(Order order) {
        notificationService.sendNotification(order); // goes through proxy ✅
    }
}
```

3. **Default executor** — without a custom `TaskExecutor`, Spring uses `SimpleAsyncTaskExecutor` which creates a **new thread per invocation** (no pooling!). Always configure a pool.

> 💡 Real-world Insight: Configure `ThreadPoolTaskExecutor` with bounded queue and meaningful thread names. Without named threads, debugging async issues from thread dumps is nearly impossible.

---

**Q18: You need to limit concurrent access to a third-party API to 5 simultaneous calls. If more come in, queue them. If queue exceeds 50, reject.**

```java
// Custom ThreadPoolExecutor as a gateway
private final ExecutorService apiGateway = new ThreadPoolExecutor(
    5,                                    // core = max concurrent calls
    5,                                    // max = same (no scaling beyond 5)
    0L, TimeUnit.MILLISECONDS,
    new ArrayBlockingQueue<>(50),          // queue up to 50
    new ThreadFactory() {
        private final AtomicInteger counter = new AtomicInteger();
        public Thread newThread(Runnable r) {
            return new Thread(r, "api-gateway-" + counter.incrementAndGet());
        }
    },
    new ThreadPoolExecutor.AbortPolicy()   // reject if queue full
);

public CompletableFuture<Response> callApi(Request req) {
    return CompletableFuture.supplyAsync(() -> {
        return thirdPartyClient.call(req);
    }, apiGateway);
}
```

---

**Q19: A developer wrote `if (flag == true)` where `flag` is a non-volatile `boolean` shared between threads. The reading thread never sees the update. Why?**

Without `volatile`, the JVM is free to:
1. **Cache the variable** in a CPU register — the reading thread's loop never re-reads from main memory
2. **Hoist the read** out of the loop — the JIT compiler sees the value doesn't change within the loop and optimizes it

```java
// BROKEN — JIT may hoist flag read out of loop
class Worker {
    boolean running = true; // NOT volatile

    void run() {
        while (running) { // JIT may optimize to: if (running) while(true)
            doWork();
        }
    }

    void stop() { running = false; } // Thread B sets this — Thread A never sees it
}

// FIX — declare volatile
volatile boolean running = true;
```

> ⚡ Follow-up Trap: "Would this bug appear during development?" — Usually **not**. The JIT only aggressively optimizes after the code runs "hot" (thousands of iterations). This is a production-only bug, making it extremely nasty.

---

**Q20: Design a simple bounded producer-consumer using `BlockingQueue`. Then explain what happens if the producer is faster — and how to handle backpressure.**

```java
class ProducerConsumer {
    private final BlockingQueue<Task> queue;

    public ProducerConsumer(int capacity) {
        this.queue = new ArrayBlockingQueue<>(capacity); // bounded
    }

    // Producer — blocks when queue is full (natural backpressure)
    public void produce(Task task) throws InterruptedException {
        queue.put(task); // blocks if queue.size() == capacity
    }

    // Consumer — blocks when queue is empty
    public void consume() throws InterruptedException {
        while (true) {
            Task task = queue.take(); // blocks if empty
            task.execute();
        }
    }
}
```

**Backpressure strategies when producer is faster:**

| Strategy | Mechanism |
|----------|-----------|
| **Block producer** | `queue.put()` blocks — simple, safe, may slow upstream |
| **Drop newest** | `queue.offer()` returns `false` — discard new task |
| **Drop oldest** | Custom: poll + offer — discard stale work |
| **Apply timeout** | `queue.offer(task, 1, SECONDS)` — try then fallback |
| **Caller runs** | Like `CallerRunsPolicy` — producer thread handles overflow |

> 💡 Real-world Insight: Kafka, RabbitMQ, and reactive frameworks (Project Reactor/RxJava) all solve backpressure at the framework level. When building in-process pipelines, `BlockingQueue` with `put()` is the simplest correct approach.

---

## Quick Reference: Thread-Safety Cheat Sheet

| Need | Tool | When |
|------|------|------|
| Simple counter | `AtomicInteger` / `LongAdder` | Single variable, high contention |
| Shared mutable map | `ConcurrentHashMap` | General concurrent access |
| Shared list (read-heavy) | `CopyOnWriteArrayList` | Listeners, observers |
| Producer-consumer | `BlockingQueue` | Work queues |
| One-time barrier | `CountDownLatch` | Startup coordination |
| Reusable barrier | `CyclicBarrier` / `Phaser` | Phased computation |
| Limited concurrency | `Semaphore` | Connection pools, rate limiting |
| Read-heavy locking | `ReadWriteLock` / `StampedLock` | Caches |
| Async pipelines | `CompletableFuture` | Non-blocking composition |
| Parallel divide & conquer | `ForkJoinPool` | CPU-bound recursive tasks |

---
