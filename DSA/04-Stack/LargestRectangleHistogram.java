/**
 * ============================================================
 * LARGEST RECTANGLE IN HISTOGRAM (LeetCode #84) — Hard
 * ============================================================
 * PROBLEM:
 *   Given an array of integers heights representing the histogram's
 *   bar heights (each bar has width 1), find the area of the largest
 *   rectangle that can be formed in the histogram.
 *
 * BRUTE FORCE:
 *   For every pair (i, j), find the minimum height in heights[i..j]
 *   and compute area = minHeight * (j - i + 1). Track the maximum.
 *   Time: O(N²) — or O(N³) without running min optimization
 *   Space: O(1)
 *
 * OPTIMAL APPROACH (Monotonic Increasing Stack):
 *   KEY INSIGHT: For each bar, find how far LEFT and RIGHT it can
 *   extend as the shortest bar. The rectangle using that bar as
 *   height has width = (rightBoundary - leftBoundary - 1).
 *
 *   ALGORITHM:
 *   1. Maintain a stack of indices in INCREASING order of heights.
 *   2. For each bar i:
 *      - While stack is non-empty AND heights[i] < heights[stack.peek()]:
 *        → Pop the top index. This bar is "trapped" — it can't extend
 *          further right (current bar is shorter).
 *        → The popped bar's LEFT boundary is the new stack top (or -1
 *          if stack is empty).
 *        → The popped bar's RIGHT boundary is i.
 *        → width = i - leftBoundary - 1
 *        → area = heights[popped] * width
 *      - Push i onto stack.
 *   3. After the loop, process remaining bars in stack (their right
 *      boundary is N, meaning they extend to the end).
 *
 *   WHY INCREASING STACK: We need to find the "next smaller element"
 *   on both sides of each bar. An increasing stack naturally gives us:
 *     - Next Smaller to the RIGHT → the bar that causes a pop
 *     - Next Smaller to the LEFT  → the element below in the stack
 *
 *   Time: O(N) — each index pushed and popped at most once
 *   Space: O(N) — stack
 *
 * DRY RUN:  heights = [2, 1, 5, 6, 2, 3]
 *
 *   i=0 (h=2): push 0                    stack: [0]
 *   i=1 (h=1): 1<2 → pop 0
 *     popped h=2, left=-1, right=1, width=1-(-1)-1=1, area=2*1=2
 *     push 1                             stack: [1]
 *   i=2 (h=5): 5>1 → push 2             stack: [1,2]
 *   i=3 (h=6): 6>5 → push 3             stack: [1,2,3]
 *   i=4 (h=2): 2<6 → pop 3
 *     popped h=6, left=2, right=4, width=4-2-1=1, area=6*1=6
 *     2<5 → pop 2
 *     popped h=5, left=1, right=4, width=4-1-1=2, area=5*2=10 ★
 *     2≥1 → stop, push 4                stack: [1,4]
 *   i=5 (h=3): 3>2 → push 5             stack: [1,4,5]
 *
 *   Process remaining stack (right boundary = 6):
 *     pop 5: h=3, left=4, right=6, width=6-4-1=1, area=3
 *     pop 4: h=2, left=1, right=6, width=6-1-1=4, area=8
 *     pop 1: h=1, left=-1, right=6, width=6-(-1)-1=6, area=6
 *
 *   Maximum area = 10 ✓  (bar of height 5 extending width 2)
 *
 * EDGE CASES:
 *   - Single bar → area = its height
 *   - All same height → area = height * N
 *   - Strictly increasing → largest at end processing
 *   - Strictly decreasing → each bar triggers a pop immediately
 *   - Empty array → 0
 *
 * INTERVIEW TIPS:
 *   - THIS IS THE #1 MONOTONIC STACK PROBLEM. Master this and you
 *     can handle any monotonic stack variant.
 *   - Interviewer expects you to explain WHY you use an increasing
 *     stack (finding next smaller on both sides).
 *   - The "width = right - left - 1" formula is the core — practice
 *     deriving it, don't just memorize.
 *   - This problem is the building block for:
 *     → Maximal Rectangle in Binary Matrix (LC #85) — apply per row
 *     → Trapping Rain Water (LC #42) — similar stack technique
 *   - Common mistake: forgetting to process remaining elements in
 *     the stack after the main loop.
 *   - Follow-up: "What if bars have different widths?" → weighted version
 * ============================================================
 */

import java.util.Stack;

public class LargestRectangleHistogram {

    // ─── BRUTE FORCE: Check all pairs ───
    // Time: O(N²) | Space: O(1)
    public static int largestRectangleBrute(int[] heights) {
        int maxArea = 0;
        int n = heights.length;

        for (int i = 0; i < n; i++) {
            // WHY: Use each bar as the limiting (shortest) bar
            // and expand outward
            int minHeight = heights[i];
            for (int j = i; j < n; j++) {
                minHeight = Math.min(minHeight, heights[j]);
                int area = minHeight * (j - i + 1);
                maxArea = Math.max(maxArea, area);
            }
        }
        return maxArea;
    }

    // ─── OPTIMAL: Monotonic Increasing Stack ───
    // Time: O(N) | Space: O(N)
    public static int largestRectangleArea(int[] heights) {
        int n = heights.length;
        int maxArea = 0;
        // WHY: Stack stores indices in order of INCREASING heights.
        // When we encounter a shorter bar, we resolve all taller bars.
        Stack<Integer> stack = new Stack<>();

        for (int i = 0; i < n; i++) {
            // WHY: Current bar is shorter than stack top → the bar at
            // stack top can't extend further right. Time to calculate.
            while (!stack.isEmpty() && heights[i] < heights[stack.peek()]) {
                int height = heights[stack.pop()];

                // WHY: Left boundary is the element BELOW the popped element
                // in the stack. If stack is empty, it extends to index -1.
                // INTERVIEW TIP: This is the trickiest part — the stack
                // implicitly tracks the "next smaller to the left"
                int leftBoundary = stack.isEmpty() ? -1 : stack.peek();

                // Right boundary is the current index i (the bar that
                // caused the pop — it's shorter)
                int width = i - leftBoundary - 1;

                maxArea = Math.max(maxArea, height * width);
            }
            stack.push(i);
        }

        // WHY: Bars remaining in stack have no shorter bar to their right.
        // Their right boundary is N (they extend all the way to the end).
        // INTERVIEW TIP: Forgetting this cleanup is the #1 bug!
        while (!stack.isEmpty()) {
            int height = heights[stack.pop()];
            int leftBoundary = stack.isEmpty() ? -1 : stack.peek();
            int width = n - leftBoundary - 1;
            maxArea = Math.max(maxArea, height * width);
        }

        return maxArea;
    }

    // ─── ALTERNATIVE OPTIMAL: Append sentinel value ───
    // Time: O(N) | Space: O(N)
    // WHY: By appending a 0 at the end, we force all remaining bars
    // to be popped inside the main loop, eliminating the cleanup phase.
    public static int largestRectangleAreaSentinel(int[] heights) {
        int n = heights.length;
        int maxArea = 0;
        Stack<Integer> stack = new Stack<>();

        for (int i = 0; i <= n; i++) {
            // INTERVIEW TIP: "Sentinel" trick — treat index N as height 0
            int currentHeight = (i == n) ? 0 : heights[i];

            while (!stack.isEmpty() && currentHeight < heights[stack.peek()]) {
                int height = heights[stack.pop()];
                int leftBoundary = stack.isEmpty() ? -1 : stack.peek();
                int width = i - leftBoundary - 1;
                maxArea = Math.max(maxArea, height * width);
            }
            stack.push(i);
        }
        return maxArea;
    }

    public static void main(String[] args) {
        System.out.println("=== Largest Rectangle in Histogram ===\n");

        // Test 1: Standard case
        int[] h1 = {2, 1, 5, 6, 2, 3};
        System.out.printf("Test 1: Optimal=%d, Sentinel=%d, Brute=%d (expected 10) %s%n",
                largestRectangleArea(h1), largestRectangleAreaSentinel(h1),
                largestRectangleBrute(h1),
                largestRectangleArea(h1) == 10 ? "PASS" : "FAIL");

        // Test 2: Two bars
        int[] h2 = {2, 4};
        System.out.printf("Test 2: Optimal=%d (expected 4) %s%n",
                largestRectangleArea(h2),
                largestRectangleArea(h2) == 4 ? "PASS" : "FAIL");

        // Test 3: Single bar
        int[] h3 = {7};
        System.out.printf("Test 3: Optimal=%d (expected 7) %s%n",
                largestRectangleArea(h3),
                largestRectangleArea(h3) == 7 ? "PASS" : "FAIL");

        // Test 4: All same height
        int[] h4 = {3, 3, 3, 3};
        System.out.printf("Test 4: Optimal=%d (expected 12) %s%n",
                largestRectangleArea(h4),
                largestRectangleArea(h4) == 12 ? "PASS" : "FAIL");

        // Test 5: Strictly increasing
        int[] h5 = {1, 2, 3, 4, 5};
        // Best: height 3, width 3 (indices 2-4) = 9
        System.out.printf("Test 5: Optimal=%d (expected 9) %s%n",
                largestRectangleArea(h5),
                largestRectangleArea(h5) == 9 ? "PASS" : "FAIL");

        // Test 6: Strictly decreasing
        int[] h6 = {5, 4, 3, 2, 1};
        // Best: height 3, width 3 (indices 0-2) = 9
        System.out.printf("Test 6: Optimal=%d (expected 9) %s%n",
                largestRectangleArea(h6),
                largestRectangleArea(h6) == 9 ? "PASS" : "FAIL");

        // Test 7: Classic interview case
        int[] h7 = {6, 2, 5, 4, 5, 1, 6};
        // Best: height 4, width 3 (indices 2-4) = 12
        System.out.printf("Test 7: Optimal=%d (expected 12) %s%n",
                largestRectangleArea(h7),
                largestRectangleArea(h7) == 12 ? "PASS" : "FAIL");

        // Verify all three methods agree
        System.out.println("\n--- Cross-verification ---");
        int[][] allTests = {h1, h2, h3, h4, h5, h6, h7};
        boolean allMatch = true;
        for (int i = 0; i < allTests.length; i++) {
            int opt = largestRectangleArea(allTests[i]);
            int sen = largestRectangleAreaSentinel(allTests[i]);
            int bru = largestRectangleBrute(allTests[i]);
            if (opt != sen || opt != bru) {
                System.out.printf("MISMATCH on test %d: opt=%d, sentinel=%d, brute=%d%n",
                        i + 1, opt, sen, bru);
                allMatch = false;
            }
        }
        if (allMatch) System.out.println("All three methods agree on all tests ✓");
    }
}
