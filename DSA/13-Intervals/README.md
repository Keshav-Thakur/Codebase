# Intervals

## Core Pattern — Sort, Scan, Merge/Count

```
Most interval problems follow this skeleton:

1. SORT intervals by start (or end) time
2. SCAN through intervals left-to-right
3. DECIDE: merge, count, or track overlaps
```

Intervals are one of the most common interview patterns. The key insight is that **sorting transforms a chaotic set of intervals into a linear scan problem**.

## Three Fundamental Techniques

### 1. Sort by Start → Merge Overlapping
Used when you need to combine intervals that overlap.
```
Sort by start time.
For each interval:
    if it overlaps the previous → extend end = max(end, current.end)
    else → start a new merged interval
```
**Used in:** Merge Intervals, Insert Interval

### 2. Sort by End → Greedy Selection
Used when you want to **maximize non-overlapping** intervals (or minimize removals).
```
Sort by end time.
Pick the interval that ends earliest.
Skip any interval that starts before the current one ends.
```
**Used in:** Non-Overlapping Intervals, Meeting Rooms

### 3. Sweep Line (Event-Based)
Used when you need to track **concurrent** intervals at any point in time.
```
Create events: +1 at start, -1 at end.
Sort events by time.
Scan and track running count → max count = answer.
```
**Used in:** Meeting Rooms II, Minimum Platforms

## When to Use Each Technique

| Signal | Technique | Example |
|--------|-----------|---------|
| "Merge overlapping" | Sort by start + merge | Merge Intervals |
| "Insert into sorted" | Three-phase scan | Insert Interval |
| "Min removals for non-overlapping" | Sort by end (greedy) | Non-Overlapping Intervals |
| "Can all fit?" | Sort by start + check overlap | Meeting Rooms |
| "Max concurrent / min resources" | Min-heap or sweep line | Meeting Rooms II |

## Key Insights

1. **Sort by start** when merging — you process intervals in order and extend.
2. **Sort by end** when selecting — greedy: pick the interval that finishes earliest.
3. **Min-heap of end times** tracks "active" intervals — if new start >= heap top, reuse.
4. **Sweep line** decouples starts and ends — count events, track max concurrency.
5. **Overlap condition**: `a.start < b.end && b.start < a.end` (or `a[0] < b[1] && b[0] < a[1]`).

## Complexity Patterns

| Problem | Time | Space | Technique |
|---------|------|-------|-----------|
| Merge Intervals | O(N log N) | O(N) | Sort by start + merge |
| Insert Interval | O(N) | O(N) | Three-phase linear scan |
| Non-Overlapping Intervals | O(N log N) | O(1) | Sort by end + greedy |
| Meeting Rooms | O(N log N) | O(1) | Sort by start + check |
| Meeting Rooms II | O(N log N) | O(N) | Min-heap or sweep line |

## Common Pitfalls

1. **Sorting by start vs end** — Using the wrong sort key is the #1 mistake.
   - Merge → sort by start. Greedy selection → sort by end.
2. **Overlap check off-by-one** — Is `[1,2]` and `[2,3]` overlapping? Depends on problem definition (closed vs open intervals).
3. **Forgetting to extend the merged interval** — Use `max(end, interval.end)`, not just `interval.end`.
4. **Heap: poll vs peek** — Only poll when reusing a room. Always offer the new end time.

---

## Problems

| # | Problem | Difficulty | Key Technique |
|---|---------|------------|---------------|
| 1 | [Merge Intervals](MergeIntervals.java) | Medium | Sort by start + merge |
| 2 | [Insert Interval](InsertInterval.java) | Medium | Three-phase scan |
| 3 | [Non-Overlapping Intervals](NonOverlappingIntervals.java) | Medium | Sort by end + greedy |
| 4 | [Meeting Rooms](MeetingRooms.java) | Easy | Sort by start + check |
| 5 | [Meeting Rooms II](MeetingRoomsII.java) | Medium | Min-heap + sweep line |
