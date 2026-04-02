# Linked List Patterns

## Core Patterns

### 1. Reverse a Linked List
- **When:** Need to reverse order, compare with original, or restructure
- **How:** Maintain `prev`, `curr`, `next` pointers; shift one step at a time
- **Key insight:** You only need O(1) space — just rewire pointers in place
- **Recursive variant:** Reverse the rest, then fix the last two pointers

### 2. Fast & Slow Pointers (Floyd's Tortoise & Hare)
- **When:** Find middle, detect cycle, find cycle start, check palindrome
- **How:** Slow moves 1 step, fast moves 2 steps
- **Key insight:** When fast reaches end, slow is at middle. If they meet → cycle exists
- **Follow-up:** To find cycle start, reset one pointer to head and move both at speed 1

### 3. Dummy Node
- **When:** Head might change (deletion, merge, insertion at front)
- **How:** Create `dummy = new ListNode(0)`, set `dummy.next = head`, return `dummy.next`
- **Key insight:** Eliminates all edge cases around head node manipulation

### 4. Two Pointers with Gap
- **When:** Find Nth from end, partition, or distance-based problems
- **How:** Advance fast pointer N steps, then move both until fast reaches end
- **Key insight:** Maintains a fixed gap — when fast hits null, slow is at the target

### 5. Merge Pattern
- **When:** Merge sorted lists, interleave, or combine lists
- **How:** Compare heads, attach smaller, advance that pointer
- **Key insight:** Use dummy node to simplify merge logic; handle remaining nodes at end

---

## Problems

| # | Problem | Difficulty | Key Pattern | LeetCode |
|---|---------|-----------|-------------|----------|
| 1 | [Reverse Linked List](ReverseLinkedList.java) | Easy | Reverse pointers | #206 |
| 2 | [Merge Two Sorted Lists](MergeTwoSortedLists.java) | Easy | Dummy node + merge | #21 |
| 3 | [Linked List Cycle](LinkedListCycle.java) | Easy | Fast/Slow pointers | #141 |
| 4 | [Reorder List](ReorderList.java) | Medium | Find mid + reverse + merge | #143 |
| 5 | [Remove Nth From End](RemoveNthFromEnd.java) | Medium | Two pointers with gap | #19 |
| 6 | [Add Two Numbers](AddTwoNumbers.java) | Medium | Digit-by-digit + carry | #2 |
| 7 | [Merge K Sorted Lists](MergeKSortedLists.java) | Hard | Min-heap / Divide & conquer | #23 |

---

## Pattern Decision Tree

```
Linked List Problem
├── Need to reverse? → Reverse pattern (prev/curr/next)
├── Need middle or cycle? → Fast/Slow pointers
├── Head might change? → Use dummy node
├── Nth from end / fixed distance? → Two pointers with gap
├── Merge / combine lists? → Merge pattern with dummy
└── Multiple sorted lists? → Min-heap or divide & conquer
```

## Interview Tips
- **Always ask:** Is the list singly or doubly linked? Can it have cycles?
- **Draw it out:** Linked list pointer manipulation is error-prone — sketch the state
- **Dummy node:** When in doubt, use a dummy node to avoid head edge cases
- **In-place vs extra space:** Most linked list problems expect O(1) extra space
- **Don't lose references:** Save `next` before rewiring any pointer
