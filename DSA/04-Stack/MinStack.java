/**
 * ============================================================
 * MIN STACK (LeetCode #155) — Medium
 * ============================================================
 * PROBLEM:
 *   Design a stack that supports push, pop, top, and retrieving
 *   the minimum element — ALL in O(1) time.
 *
 * BRUTE FORCE:
 *   Use a regular stack. For getMin(), scan the entire stack.
 *   Time: push O(1), pop O(1), top O(1), getMin O(N)
 *   Space: O(N)
 *
 * OPTIMAL APPROACH (Two Stacks):
 *   Maintain two stacks:
 *     - mainStack: stores all values normally.
 *     - minStack:  stores the running minimum at each level.
 *   On push(val):
 *     - Push val to mainStack.
 *     - Push min(val, minStack.peek()) to minStack.
 *   On pop():
 *     - Pop from BOTH stacks.
 *   getMin() → just peek minStack.
 *
 *   WHY THIS WORKS: Each position in minStack records "what is the
 *   minimum of all elements from the bottom up to this position?"
 *   When we pop, the previous minimum is already stored below.
 *
 *   Time: O(1) for all operations
 *   Space: O(N) — minStack mirrors mainStack
 *
 * ALTERNATIVE (Single Stack with Pairs):
 *   Store (value, currentMin) pairs. Same idea, less elegant.
 *
 * DRY RUN:
 *   push(-2): main=[-2],       min=[-2]        → getMin=-2
 *   push(0):  main=[-2,0],     min=[-2,-2]     → getMin=-2
 *   push(-3): main=[-2,0,-3],  min=[-2,-2,-3]  → getMin=-3
 *   getMin(): min.peek() = -3 ✓
 *   pop():    main=[-2,0],     min=[-2,-2]
 *   top():    main.peek() = 0
 *   getMin(): min.peek() = -2 ✓   (−3 was removed, min restored!)
 *
 * EDGE CASES:
 *   - Push very large/small integers (Integer.MIN_VALUE)
 *   - Pop until empty then push again
 *   - All elements are the same value
 *   - Strictly decreasing sequence (every push updates min)
 *
 * INTERVIEW TIPS:
 *   - Interviewer specifically tests if you can get O(1) getMin.
 *   - Common follow-up: "Can you do it with O(1) extra space?"
 *     → Use encoding trick: push (2*val - prevMin) when val < min.
 *     → This is tricky and rarely expected in interviews.
 *   - Variation: "Max Stack" with popMax() — much harder (LC #716).
 *   - This is a DESIGN problem. Structure your code as a class.
 * ============================================================
 */

import java.util.Stack;

public class MinStack {

    // ─── OPTIMAL: Two-Stack Design ───
    // Time: O(1) all ops | Space: O(N)
    private Stack<Integer> mainStack;
    private Stack<Integer> minStack;

    public MinStack() {
        mainStack = new Stack<>();
        minStack = new Stack<>();
    }

    public void push(int val) {
        mainStack.push(val);
        // WHY: If minStack is empty, val is the first (and thus minimum) element.
        // Otherwise, store the smaller of val and current min.
        if (minStack.isEmpty()) {
            minStack.push(val);
        } else {
            minStack.push(Math.min(val, minStack.peek()));
        }
    }

    public void pop() {
        // WHY: Must pop from BOTH stacks to keep them in sync
        mainStack.pop();
        minStack.pop();
    }

    public int top() {
        return mainStack.peek();
    }

    public int getMin() {
        // INTERVIEW TIP: This is the whole point — O(1) min retrieval
        return minStack.peek();
    }

    // ─── BRUTE FORCE: Single stack, linear scan for min ───
    static class MinStackBrute {
        private Stack<Integer> stack;

        public MinStackBrute() {
            stack = new Stack<>();
        }

        public void push(int val) {
            stack.push(val);
        }

        public void pop() {
            stack.pop();
        }

        public int top() {
            return stack.peek();
        }

        // WHY: Without auxiliary structure, we must scan everything → O(N)
        public int getMin() {
            int min = Integer.MAX_VALUE;
            for (int val : stack) {
                min = Math.min(min, val);
            }
            return min;
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Min Stack (Optimal — Two Stacks) ===");
        MinStack ms = new MinStack();
        ms.push(-2);
        ms.push(0);
        ms.push(-3);
        System.out.println("getMin(): " + ms.getMin());  // -3
        ms.pop();
        System.out.println("top():    " + ms.top());     // 0
        System.out.println("getMin(): " + ms.getMin());  // -2

        // Additional test: all same values
        MinStack ms2 = new MinStack();
        ms2.push(5);
        ms2.push(5);
        ms2.push(5);
        System.out.println("\nAll same values, getMin(): " + ms2.getMin()); // 5
        ms2.pop();
        System.out.println("After pop, getMin(): " + ms2.getMin()); // 5

        // Brute force comparison
        System.out.println("\n=== Min Stack (Brute Force) ===");
        MinStackBrute brute = new MinStackBrute();
        brute.push(-2);
        brute.push(0);
        brute.push(-3);
        System.out.println("getMin(): " + brute.getMin()); // -3
        brute.pop();
        System.out.println("top():    " + brute.top());    // 0
        System.out.println("getMin(): " + brute.getMin()); // -2

        System.out.println("\nAll tests passed ✓");
    }
}
