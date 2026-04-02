# Arrays & Hashing Pattern

## When to Use This Pattern

Arrays & Hashing problems leverage **HashMap** and **HashSet** data structures to achieve optimal time complexity by trading space for speed. This is one of the most frequently tested patterns in coding interviews.

### Key Techniques

| Technique | Data Structure | Use Case |
|-----------|---------------|----------|
| **Complement Lookup** | HashMap | Find pairs that satisfy a condition (e.g., Two Sum) |
| **Frequency Counting** | HashMap / int[] | Count occurrences, find top-K, check anagrams |
| **Duplicate Detection** | HashSet | Check existence in O(1) |
| **Grouping by Key** | HashMap<Key, List> | Group elements sharing a property (e.g., anagrams) |
| **Prefix/Suffix Products** | Arrays | Compute cumulative results without division |
| **Set Membership** | HashSet | O(1) lookup for sequence problems |

### When to Reach for HashMap vs HashSet

- **HashMap** → When you need to associate a value with each key (index, count, group)
- **HashSet** → When you only need to check existence or uniqueness
- **int[] frequency array** → When keys are bounded (e.g., lowercase letters a-z → size 26)

### Common Interview Signals

- "Find a pair / triplet that..."  → HashMap complement lookup
- "Check for duplicates / unique" → HashSet
- "Group elements by..." → HashMap with computed key
- "Most frequent / Top K" → HashMap + Bucket Sort or Heap
- "Consecutive sequence" → HashSet + smart iteration
- "Product without division" → Prefix & Suffix arrays

---

## Problems in This Section

| # | Problem | LeetCode | Difficulty | Key Technique |
|---|---------|----------|------------|---------------|
| 1 | [Two Sum](TwoSum.java) | #1 | Easy | HashMap complement lookup |
| 2 | [Contains Duplicate](ContainsDuplicate.java) | #217 | Easy | HashSet existence check |
| 3 | [Valid Anagram](ValidAnagram.java) | #242 | Easy | Frequency array / HashMap |
| 4 | [Group Anagrams](GroupAnagrams.java) | #49 | Medium | HashMap with sorted key |
| 5 | [Top K Frequent Elements](TopKFrequentElements.java) | #347 | Medium | HashMap + Bucket Sort |
| 6 | [Product Except Self](ProductExceptSelf.java) | #238 | Medium | Prefix & Suffix products |
| 7 | [Longest Consecutive Sequence](LongestConsecutiveSequence.java) | #128 | Medium | HashSet sequence detection |

---

## Complexity Cheat Sheet

| Operation | HashMap | HashSet | Sorted Array |
|-----------|---------|---------|-------------|
| Insert | O(1) avg | O(1) avg | O(N) |
| Lookup | O(1) avg | O(1) avg | O(log N) |
| Delete | O(1) avg | O(1) avg | O(N) |
| Space | O(N) | O(N) | O(1) extra |

> **Interview Tip:** Always mention that HashMap/HashSet operations are O(1) *amortized average case* — worst case is O(N) due to hash collisions, but practically treated as O(1).
