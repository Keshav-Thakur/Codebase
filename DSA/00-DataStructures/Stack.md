# 📚 Stack — Quick Reference

## What Is It?
A **LIFO (Last In, First Out)** data structure. The last element added is the first one removed. Think: stack of plates.

## Operations & Complexity

| Operation | Complexity |
|-----------|-----------|
| push(e) | **O(1)** |
| pop() | **O(1)** |
| peek()/top() | **O(1)** |
| isEmpty() | **O(1)** |
| search(e) | O(N) |

## Java Implementation
```java
// Option 1: Deque (RECOMMENDED)
Deque<Integer> stack = new ArrayDeque<>();
stack.push(1);         // push to top
stack.pop();           // remove & return top
stack.peek();          // view top without removing
stack.isEmpty();       // check if empty

// Option 2: Stack class (legacy, synchronized — avoid in interviews)
Stack<Integer> stack = new Stack<>();
// Same methods but thread-safe overhead
```

> **INTERVIEW TIP**: Use `ArrayDeque` as a stack. Java's `Stack` class extends `Vector` (legacy synchronized), which is slower and not recommended.

## When to Use Stack
✅ **Matching**: parentheses, HTML tags, brackets  
✅ **Monotonic problems**: next greater/smaller element  
✅ **Undo/Redo**: command history  
✅ **DFS**: iterative depth-first traversal  
✅ **Expression evaluation**: postfix, infix  
✅ **Recursion simulation**: convert recursion to iterative  

## Common Patterns

### Balanced Parentheses
```java
Deque<Character> stack = new ArrayDeque<>();
for (char c : s.toCharArray()) {
    if (c == '(' || c == '{' || c == '[') stack.push(c);
    else {
        if (stack.isEmpty()) return false;
        char top = stack.pop();
        if (c == ')' && top != '(') return false;
        if (c == '}' && top != '{') return false;
        if (c == ']' && top != '[') return false;
    }
}
return stack.isEmpty();
```

### Monotonic Stack (Next Greater Element)
```java
// Find next greater element for each element
int[] result = new int[n];
Deque<Integer> stack = new ArrayDeque<>(); // stores indices
for (int i = n - 1; i >= 0; i--) {
    while (!stack.isEmpty() && arr[stack.peek()] <= arr[i])
        stack.pop(); // remove smaller elements
    result[i] = stack.isEmpty() ? -1 : arr[stack.peek()];
    stack.push(i);
}
```

### Min Stack (O(1) getMin)
```java
// Use two stacks: one for values, one for tracking minimums
Deque<Integer> stack = new ArrayDeque<>();
Deque<Integer> minStack = new ArrayDeque<>();
// On push: push to minStack if val <= current min
// On pop: pop from minStack if val == current min
```

## Stack vs Queue vs Deque
| | Stack | Queue | Deque |
|--|-------|-------|-------|
| Order | LIFO | FIFO | Both |
| Add | push (top) | offer (rear) | offerFirst/Last |
| Remove | pop (top) | poll (front) | pollFirst/Last |
| View | peek (top) | peek (front) | peekFirst/Last |

## Interview Gotchas
- **Empty stack** — always check `isEmpty()` before `pop()` or `peek()`
- **Stack overflow** — deep recursion can overflow the call stack (default ~512KB-1MB)
- **Use ArrayDeque** — NOT `Stack` class (mention this to interviewer)
- **Monotonic stack** — one of the most powerful patterns, learn it well
