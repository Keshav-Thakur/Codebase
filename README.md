# Java Interview Preparation — DSA, Projects & Backend Engineering

A structured, hands-on repository for preparing for software engineering interviews at product-based companies. Covers **Data Structures & Algorithms**, **Java Backend Engineering**, and **System Design** — all in one place.

---

## Repository Structure

```
CodeBase/
├── DSA/                  ← 98 LeetCode problems organized by pattern (NeetCode style)
├── Projects/             ← 100 self-contained Java projects (Beginner → Advanced)
├── Preparation/          ← 900+ interview Q&A across 29 topic files
└── Java/                 ← Miscellaneous Java practice & notes
```

---

## DSA — Data Structures & Algorithms

Pattern-first approach to solving coding problems. Each folder contains clean Java solutions with comments explaining the approach, time/space complexity, and edge cases.

| # | Pattern | Problems | Key Topics |
|---|---------|----------|------------|
| 00 | [Data Structure Reference](DSA/00-DataStructures/) | 10 cheat sheets | Arrays, Strings, Trees, Graphs, Tries, Heaps |
| 01 | [Arrays & Hashing](DSA/01-Arrays-Hashing/) | 7 | HashMap, frequency counting, grouping |
| 02 | [Two Pointers](DSA/02-Two-Pointers/) | 5 | Sorted pairs, container problems |
| 03 | [Sliding Window](DSA/03-Sliding-Window/) | 5 | Subarray/substring optimization |
| 04 | [Stack](DSA/04-Stack/) | 5 | Monotonic stack, expression evaluation |
| 05 | [Binary Search](DSA/05-Binary-Search/) | 6 | Search space reduction, rotated arrays |
| 06 | [Linked List](DSA/06-Linked-List/) | 7 | Pointer manipulation, fast/slow, merge |
| 07 | [Trees](DSA/07-Trees/) | 10 | DFS/BFS, BST operations, LCA |
| 08 | [Heap](DSA/08-Heap/) | 4 | Top-K, median, scheduling |
| 09 | [Backtracking](DSA/09-Backtracking/) | 6 | Permutations, combinations, N-Queens |
| 10 | [Graphs](DSA/10-Graphs/) | 7 | BFS/DFS, topological sort, connected components |
| 11 | [Dynamic Programming](DSA/11-Dynamic-Programming/) | 12 | 1D/2D DP, knapsack, LCS, edit distance |
| 12 | [Greedy](DSA/12-Greedy/) | 5 | Jump game, partitioning, gas station |
| 13 | [Intervals](DSA/13-Intervals/) | 5 | Merge, insert, meeting rooms |
| 14 | [Bit Manipulation](DSA/14-Bit-Manipulation/) | 6 | XOR tricks, counting bits, masks |
| 15 | [Tries](DSA/15-Tries/) | 3 | Prefix trees, word search |
| 16 | [Math & Geometry](DSA/16-Math-Geometry/) | 5 | Matrix rotation, spiral, modular math |

> **Total: 98 problems** across 16 patterns with 10 data structure reference guides.

---

## Projects — Hands-On Java Implementations

100 standalone, runnable Java projects organized by difficulty. Each file is self-contained with a `main` method — no external dependencies.

| Tier | Folder | Count | Focus |
|------|--------|-------|-------|
| Beginner | [Projects/Beginner/](Projects/Beginner/) | 20 | Stacks, queues, linked lists, arrays, HashMaps |
| Intermediate | [Projects/Intermediate/](Projects/Intermediate/) | 21 | LRU/LFU cache, URL shortener, rate limiter, Dijkstra |
| Algo-Based | [Projects/Algo-Based-Mixed/](Projects/Algo-Based-Mixed/) | 20 | Sudoku solver, N-Queens, maze finder, autocomplete |
| DP & Trees | [Projects/DynamicProgramming-Trees-Advanced/](Projects/DynamicProgramming-Trees-Advanced/) | 20 | Segment tree, Fenwick tree, knapsack, scheduling |
| Advanced | [Projects/Advanced/](Projects/Advanced/) | 20 | Distributed systems, MiniRedis, message queues, search engines |

> **Total: 100+ projects** — from balanced brackets to consistent hash load balancers.

---

## Preparation — Interview Q&A Guide

Structured question-and-answer guide covering the full Java backend interview stack. 900+ questions with detailed answers, code examples, and scenario-based explanations.

| Section | Files | Topics |
|---------|-------|--------|
| [Core Java](Preparation/01-Core-Java/) | 18 chapters | JVM, OOP, multithreading, collections, streams, design patterns, security |
| [Spring & Spring Boot](Preparation/02-Spring-SpringBoot/) | 5 files | DI, auto-config, REST APIs, JPA, Spring Security |
| [Docker](Preparation/03-Docker/) | 1 file | Dockerfiles, multi-stage builds, JVM tuning |
| [Cloud & DevOps](Preparation/04-Cloud-DevOps/) | 1 file | AWS, Kubernetes, CI/CD, Terraform, monitoring |
| [Database & Caching](Preparation/05-Database-Caching/) | 1 file | SQL optimization, transactions, Redis, Elasticsearch |
| [System Design](Preparation/06-System-Design/) | 3 files | Scalability, CAP theorem, 40+ design questions |

---

## Tech Stack

- **Language:** Java
- **Topics:** DSA, System Design, Spring Boot, Docker, Cloud, Databases
- **Format:** Markdown guides + self-contained Java files (no build tool required)

---

## How to Use

1. **DSA** — Follow the [study plan](DSA/README.md) pattern-by-pattern. Each folder has its own README with technique breakdowns.
2. **Projects** — Pick a difficulty tier, build each project, then compare with the solution.
3. **Preparation** — Read each chapter, answer questions before revealing answers, and practice explaining out loud.

```bash
# Run any Java file directly
cd DSA/01-Arrays-Hashing
javac TwoSum.java && java TwoSum

# Or any project
cd Projects/Beginner
javac MazeSolver.java && java MazeSolver
```

---

## License

This repository is for personal learning and interview preparation.
