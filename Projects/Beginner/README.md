# 📂 Beginner — Foundational Data Structures & Algorithms

> **20 Self-Contained Java Projects** covering the building blocks every developer needs for coding interviews.

---

## 🎯 What This Folder Covers

This folder teaches **core data structures** through real-world mini-projects. Each file is a standalone, runnable Java program with an interactive REPL, inline comments, and interview-focused explanations.

**Core Topics:** Stack, Queue, Linked List, Arrays, HashMap, HashSet, Deque, Priority Queue, Binary Tree

---

## 🗂️ File Index

| # | File | Topic | Data Structure | LeetCode | Difficulty |
|---|------|-------|---------------|----------|------------|
| 1 | `BalancedBracketsValidator.java` | Bracket matching | Stack | #20 | ⭐ Easy |
| 2 | `BankAccountSystem.java` | Linked list CRUD | Singly Linked List | — | ⭐ Easy |
| 3 | `BrowserHistoryManager.java` | Back/Forward navigation | 2 Stacks | — | ⭐ Easy |
| 4 | `ContactBook.java` | Contact management | Singly Linked List | — | ⭐ Easy |
| 5 | `HospitalTokenSystem.java` | Priority scheduling | Queue, Priority Queue | — | ⭐ Easy |
| 6 | `HuffmanCoding.java` | Greedy compression | Min-Heap, Binary Tree | — | ⭐⭐ Medium |
| 7 | `LeaderboardRankingSystem.java` | Sorting & ranking | HashMap, ArrayList | — | ⭐ Easy |
| 8 | `LibraryManagement.java` | Array-based CRUD | Arrays | — | ⭐ Easy |
| 9 | `MazeSolver.java` | BFS shortest path | Queue, 2D Array | — | ⭐⭐ Medium |
| 10 | `MusicPlaylist.java` | Circular traversal | Circular Linked List | — | ⭐ Easy |
| 11 | `OnlineExamSystem.java` | MCQ scoring | 2D Arrays | — | ⭐ Easy |
| 12 | `PalindromeChecker.java` | Two-ended checks | Deque / ArrayDeque | — | ⭐ Easy |
| 13 | `ParkingLotManagement.java` | LIFO parking | Stack | — | ⭐ Easy |
| 14 | `PhoneDirectory.java` | Key-value lookups | HashMap | — | ⭐ Easy |
| 15 | `PrinterQueueSimulation.java` | Circular queue | Queue (circular) | — | ⭐ Easy |
| 16 | `RailwayReservationSystem.java` | Waitlist management | 2 Queues | — | ⭐ Easy |
| 17 | `SimpleTextEditor.java` | Command pattern | Stack, Command Pattern | — | ⭐⭐ Medium |
| 18 | `SpellChecker.java` | Dictionary lookup | HashSet | — | ⭐ Easy |
| 19 | `StudentRecordSystem.java` | Parallel arrays | Arrays | — | ⭐ Easy |
| 20 | `UndoRedoFeature.java` | State reversal | Stack (array-based) | — | ⭐⭐ Medium |

---

## 📖 Recommended Study Order

### Phase 1: Arrays & Basic Storage
Start here to build comfort with fixed-size collections and linear operations.

1. **StudentRecordSystem** — Parallel arrays, indexing fundamentals
2. **LibraryManagement** — Array CRUD with linear search `O(n)`, bubble sort `O(n²)`
3. **OnlineExamSystem** — 2D array manipulation, scoring logic

### Phase 2: Linked Lists
Understand pointer-based structures and dynamic memory.

4. **ContactBook** — Basic linked list traversal, insertion at head `O(1)`
5. **BankAccountSystem** — Node structure, sorted insertion/deletion
6. **MusicPlaylist** — Circular linked list, handling infinite loops

### Phase 3: Stacks (LIFO)
Master the stack pattern — one of the most frequently tested structures.

7. **ParkingLotManagement** — Pure LIFO principle, dead-end analogy
8. **BalancedBracketsValidator** — Classic pair matching (LeetCode #20!)
9. **BrowserHistoryManager** — Two-stack navigation pattern
10. **UndoRedoFeature** — Array-based stack, state reversal
11. **SimpleTextEditor** — Command pattern with undo/redo history

### Phase 4: Queues (FIFO)
Learn FIFO processing, scheduling, and fairness.

12. **PrinterQueueSimulation** — Circular queue, modular arithmetic wrap-around
13. **RailwayReservationSystem** — Two-queue management, state transitions
14. **HospitalTokenSystem** — Priority queue, priority elevation

### Phase 5: Hash-Based Structures
Unlock `O(1)` average-case lookups.

15. **PhoneDirectory** — HashMap fundamentals: `O(1)` lookup/insert/delete
16. **SpellChecker** — HashSet for membership testing, collision handling
17. **LeaderboardRankingSystem** — HashMap + sorting with custom comparators

### Phase 6: Deque + Advanced Concepts
18. **PalindromeChecker** — Deque operations, two-pointer simulation
19. **MazeSolver** — BFS on grids, unweighted shortest path, visited tracking
20. **HuffmanCoding** — Min-Heap + Binary Tree, greedy algorithm, frequency analysis

---

## 🧠 Key Interview Concepts by Topic

### Stack
- **LIFO** — Last In, First Out
- Classic use case: bracket matching, undo/redo, expression evaluation
- Two-stack pattern: back/forward navigation, undo/redo
- Time: `O(1)` push/pop | Space: `O(n)` worst case

### Queue
- **FIFO** — First In, First Out
- Classic use case: BFS, task scheduling, fairness systems
- Circular queue uses modular arithmetic for wrap-around
- Priority Queue: scheduling with urgency levels

### Linked List
- Dynamic size, `O(1)` insertion at head
- Trade-off: No random access (`O(n)` search), but `O(1)` insert/delete at known positions
- Circular variant: infinite traversal (playlists, round-robin)

### HashMap / HashSet
- `O(1)` average for lookup, insert, delete
- Know how collisions work (chaining vs open addressing)
- HashSet = HashMap where value doesn't matter

### Arrays
- `O(1)` random access, `O(n)` search/insert/delete
- Parallel arrays: using index to link related data

---

## 🚀 How to Run Any File

Each file is **self-contained** — no build tools or dependencies needed.

```bash
# Compile and run
javac BalancedBracketsValidator.java
java BalancedBracketsValidator

# Or compile + run in one line
javac MazeSolver.java && java MazeSolver
```

Every program includes:
- **Built-in test cases** that run automatically on startup
- **Interactive REPL** where you can experiment with your own inputs
- **Inline comments** explaining every key decision
- **INTERVIEW markers** highlighting concepts frequently asked in interviews

---

## 🔗 Where to Go Next

After completing this folder, move to:
- **[Intermediate](../Intermediate/)** — System design patterns, Trie, Graph algorithms, Caching
- **[Algo-Based-Mixed](../Algo-Based-Mixed/)** — Backtracking, Graph traversal, Sliding window

---

## 💡 Study Tips

1. **Don't just read — run each file** and experiment with the REPL
2. **Trace through the code** manually before running (builds interview skills)
3. **Focus on the "INTERVIEW" comments** — they highlight what interviewers actually ask
4. **After each file**, try to re-implement the core algorithm from scratch on paper
5. **Time yourself** — aim to solve Easy problems in 15 min, Medium in 25 min
