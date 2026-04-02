# Stack Problems

## Core Patterns

### 1. Matching Brackets
Use a stack to match opening and closing brackets. Push opening brackets, pop when a closing bracket arrives and verify the match. Classic validation pattern.

### 2. Monotonic Stack (Next Greater / Smaller)
Maintain a stack in increasing or decreasing order to efficiently find the next greater or next smaller element for every position. Reduces O(N²) brute force to O(N).
- **Monotonic Decreasing Stack** → finds **next greater** element
- **Monotonic Increasing Stack** → finds **next smaller** element (or width-based problems like largest rectangle)

### 3. Expression Evaluation
Evaluate postfix (RPN), infix, or prefix expressions using a stack. Push operands, pop when an operator is encountered, compute, and push the result back.

### 4. Min Stack Design
Design a stack that supports `push`, `pop`, `top`, and `getMin` all in O(1). Track the running minimum alongside each element using a secondary stack or storing pairs.

---

## Problems

| # | Problem | Difficulty | Pattern | File |
|---|---------|------------|---------|------|
| 1 | Valid Parentheses (LC #20) | Easy | Matching Brackets | `ValidParentheses.java` |
| 2 | Min Stack (LC #155) | Medium | Min Stack Design | `MinStack.java` |
| 3 | Evaluate Reverse Polish Notation (LC #150) | Medium | Expression Evaluation | `EvaluateRPN.java` |
| 4 | Daily Temperatures (LC #739) | Medium | Monotonic Decreasing Stack | `DailyTemperatures.java` |
| 5 | Largest Rectangle in Histogram (LC #84) | Hard | Monotonic Increasing Stack | `LargestRectangleHistogram.java` |

---

## When to Use a Stack
- **LIFO processing** — most recent element matters first
- **Nested structures** — brackets, HTML tags, recursive call simulation
- **"Next greater/smaller"** — monotonic stack pattern
- **Undo operations** — expression evaluation, backtracking
- **Histogram / trapping rain water** — width calculation via indices on stack

## Key Interview Insight
> If a problem asks about matching, nesting, or "next greater/smaller", think **Stack** immediately. If it asks for O(1) min/max retrieval alongside push/pop, think **auxiliary stack**.
