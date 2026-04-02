# 🔗 Linked List — Quick Reference

## What Is It?
A **sequence of nodes** where each node stores data + a pointer to the next (and optionally previous) node. Not stored contiguously in memory.

## Types

| Type | Structure | Use Case |
|------|-----------|----------|
| **Singly** | `data → next` | Stacks, simple lists |
| **Doubly** | `prev ← data → next` | LRU Cache, deques |
| **Circular** | Last node → first node | Round-robin, playlists |

## Operations & Complexity

| Operation | Singly | Doubly |
|-----------|--------|--------|
| Access by index | **O(N)** | **O(N)** |
| Search | **O(N)** | **O(N)** |
| Insert at head | **O(1)** | **O(1)** |
| Insert at tail | **O(N)** / O(1)* | **O(1)** |
| Delete at head | **O(1)** | **O(1)** |
| Delete by node ref | **O(N)** | **O(1)** |
| Delete at tail | **O(N)** | **O(1)** |

*O(1) if tail pointer maintained

## Java Node Definition
```java
// Singly Linked List Node
class ListNode {
    int val;
    ListNode next;
    ListNode(int val) { this.val = val; }
}

// Doubly Linked List Node
class DLLNode {
    int val;
    DLLNode prev, next;
    DLLNode(int val) { this.val = val; }
}
```

## Java Built-in: LinkedList
```java
LinkedList<Integer> list = new LinkedList<>();
list.addFirst(1);          // O(1)
list.addLast(2);           // O(1)
list.removeFirst();        // O(1)
list.removeLast();         // O(1)
list.getFirst();           // O(1)
list.getLast();             // O(1)
list.get(index);           // O(N) — avoid this!
```

## Essential Patterns

### Reverse a Linked List
```java
ListNode prev = null, curr = head;
while (curr != null) {
    ListNode next = curr.next; // save next
    curr.next = prev;          // reverse pointer
    prev = curr;               // advance prev
    curr = next;               // advance curr
}
return prev; // new head
```

### Fast & Slow Pointers (Floyd's)
```java
// Find middle
ListNode slow = head, fast = head;
while (fast != null && fast.next != null) {
    slow = slow.next;
    fast = fast.next.next;
}
// slow is at middle

// Detect cycle
ListNode slow = head, fast = head;
while (fast != null && fast.next != null) {
    slow = slow.next;
    fast = fast.next.next;
    if (slow == fast) return true; // cycle!
}
return false;
```

### Dummy Node Technique
```java
// Avoids edge cases with head node
ListNode dummy = new ListNode(0);
dummy.next = head;
ListNode curr = dummy;
// ... manipulate ...
return dummy.next; // new head
```

### Merge Two Sorted Lists
```java
ListNode dummy = new ListNode(0), curr = dummy;
while (l1 != null && l2 != null) {
    if (l1.val <= l2.val) { curr.next = l1; l1 = l1.next; }
    else                  { curr.next = l2; l2 = l2.next; }
    curr = curr.next;
}
curr.next = (l1 != null) ? l1 : l2;
return dummy.next;
```

## When to Use
✅ Frequent insert/delete at head (O(1) vs O(N) for arrays)  
✅ Don't need random access  
✅ Building LRU Cache (Doubly LL + HashMap)  
✅ Implementing stacks/queues  

## When NOT to Use
❌ Need random access by index → use Array  
❌ Cache-unfriendly (nodes scattered in memory)  
❌ Extra memory for pointers  

## Interview Gotchas
- **Null pointer exceptions** — always check `node != null` before `node.next`
- **Losing reference** — save `next` before modifying `curr.next`
- **Dummy node** — use it to avoid special-casing head operations
- **Draw it out** — always draw the linked list before and after operations
