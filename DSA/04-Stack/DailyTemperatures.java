/**
 * ============================================================
 * DAILY TEMPERATURES (LeetCode #739) — Medium
 * ============================================================
 * PROBLEM:
 *   Given an array of daily temperatures, return an array where
 *   answer[i] is the number of days you have to wait after day i
 *   to get a warmer temperature. If no future day is warmer,
 *   answer[i] = 0.
 *
 * BRUTE FORCE:
 *   For each day i, scan forward to find the first j > i where
 *   temperatures[j] > temperatures[i]. Set answer[i] = j - i.
 *   Time: O(N²) — nested loops
 *   Space: O(1) — excluding output array
 *
 * OPTIMAL APPROACH (Monotonic Decreasing Stack):
 *   Maintain a stack of INDICES (not values!) in decreasing order
 *   of their temperatures.
 *
 *   1. Iterate through temperatures from left to right.
 *   2. While the stack is non-empty AND current temp > temp at
 *      stack's top index:
 *      → Pop the index. We found the next warmer day for it!
 *      → answer[popped] = currentIndex - poppedIndex
 *   3. Push the current index onto the stack.
 *
 *   WHY DECREASING STACK: We keep "waiting" indices on the stack.
 *   When a warmer day arrives, it resolves all cooler days on top.
 *   The stack naturally maintains a decreasing temperature order.
 *
 *   Time: O(N) — each index is pushed and popped at most once
 *   Space: O(N) — stack can hold all indices in worst case
 *
 * DRY RUN:  temps = [73, 74, 75, 71, 69, 72, 76, 73]
 *
 *   i=0 (73): stack empty, push 0         stack: [0]
 *   i=1 (74): 74>73 → pop 0, ans[0]=1-0=1, push 1   stack: [1]
 *   i=2 (75): 75>74 → pop 1, ans[1]=2-1=1, push 2   stack: [2]
 *   i=3 (71): 71<75 → push 3             stack: [2,3]
 *   i=4 (69): 69<71 → push 4             stack: [2,3,4]
 *   i=5 (72): 72>69 → pop 4, ans[4]=5-4=1
 *             72>71 → pop 3, ans[3]=5-3=2
 *             72<75 → push 5             stack: [2,5]
 *   i=6 (76): 76>72 → pop 5, ans[5]=6-5=1
 *             76>75 → pop 2, ans[2]=6-2=4
 *             push 6                     stack: [6]
 *   i=7 (73): 73<76 → push 7             stack: [6,7]
 *
 *   Remaining in stack (indices 6,7) → answer stays 0
 *   Result: [1, 1, 4, 2, 1, 1, 0, 0] ✓
 *
 * EDGE CASES:
 *   - All same temperatures → all zeros
 *   - Strictly decreasing → all zeros (stack never pops)
 *   - Strictly increasing → all ones (each resolves immediately)
 *   - Single element → [0]
 *
 * INTERVIEW TIPS:
 *   - Interviewer wants to see if you know the MONOTONIC STACK pattern.
 *   - KEY INSIGHT: Store INDICES on the stack, not values.
 *     Indices let you compute the distance (j - i).
 *   - This is the gentlest intro to monotonic stacks. If you
 *     understand this, LargestRectangleHistogram becomes approachable.
 *   - Variation: "Next Greater Element I/II" (LC #496, #503).
 *   - Follow-up: "What if the array is circular?" → iterate 2N times
 *     using modulo (like Next Greater Element II).
 * ============================================================
 */

import java.util.Arrays;
import java.util.Stack;

public class DailyTemperatures {

    // ─── BRUTE FORCE: For each day, scan forward ───
    // Time: O(N²) | Space: O(1)
    public static int[] dailyTemperaturesBrute(int[] temperatures) {
        int n = temperatures.length;
        int[] answer = new int[n];

        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (temperatures[j] > temperatures[i]) {
                    answer[i] = j - i;
                    break;
                }
            }
            // WHY: If no warmer day found, answer[i] stays 0 (default)
        }
        return answer;
    }

    // ─── OPTIMAL: Monotonic Decreasing Stack ───
    // Time: O(N) | Space: O(N)
    public static int[] dailyTemperatures(int[] temperatures) {
        int n = temperatures.length;
        int[] answer = new int[n];
        // WHY: Stack stores INDICES, not temperatures.
        // We look up temperatures[stack.peek()] to compare values.
        Stack<Integer> stack = new Stack<>();

        for (int i = 0; i < n; i++) {
            // WHY: While current temp is warmer than the day at stack top,
            // we've found the answer for that waiting day
            while (!stack.isEmpty() && temperatures[i] > temperatures[stack.peek()]) {
                int prevDay = stack.pop();
                answer[prevDay] = i - prevDay;
                // INTERVIEW TIP: The distance formula (i - prevDay) is why
                // we store indices instead of values
            }
            stack.push(i);
        }

        // WHY: Days remaining in the stack have no warmer future day → 0
        // (already 0 by default array initialization)

        return answer;
    }

    public static void main(String[] args) {
        System.out.println("=== Daily Temperatures ===\n");

        // Test 1: Standard case
        int[] t1 = {73, 74, 75, 71, 69, 72, 76, 73};
        int[] e1 = {1, 1, 4, 2, 1, 1, 0, 0};
        int[] r1 = dailyTemperatures(t1);
        System.out.printf("Test 1: %s (expected %s) %s%n",
                Arrays.toString(r1), Arrays.toString(e1),
                Arrays.equals(r1, e1) ? "PASS" : "FAIL");

        // Test 2: Already decreasing
        int[] t2 = {100, 90, 80, 70};
        int[] e2 = {0, 0, 0, 0};
        int[] r2 = dailyTemperatures(t2);
        System.out.printf("Test 2: %s (expected %s) %s%n",
                Arrays.toString(r2), Arrays.toString(e2),
                Arrays.equals(r2, e2) ? "PASS" : "FAIL");

        // Test 3: Already increasing
        int[] t3 = {30, 40, 50, 60};
        int[] e3 = {1, 1, 1, 0};
        int[] r3 = dailyTemperatures(t3);
        System.out.printf("Test 3: %s (expected %s) %s%n",
                Arrays.toString(r3), Arrays.toString(e3),
                Arrays.equals(r3, e3) ? "PASS" : "FAIL");

        // Test 4: All same
        int[] t4 = {50, 50, 50};
        int[] e4 = {0, 0, 0};
        int[] r4 = dailyTemperatures(t4);
        System.out.printf("Test 4: %s (expected %s) %s%n",
                Arrays.toString(r4), Arrays.toString(e4),
                Arrays.equals(r4, e4) ? "PASS" : "FAIL");

        // Test 5: Single element
        int[] t5 = {42};
        int[] e5 = {0};
        int[] r5 = dailyTemperatures(t5);
        System.out.printf("Test 5: %s (expected %s) %s%n",
                Arrays.toString(r5), Arrays.toString(e5),
                Arrays.equals(r5, e5) ? "PASS" : "FAIL");

        // Verify brute force matches
        System.out.println("\nBrute force verification:");
        System.out.printf("Test 1 brute: %s %s%n",
                Arrays.toString(dailyTemperaturesBrute(t1)),
                Arrays.equals(dailyTemperaturesBrute(t1), e1) ? "PASS" : "FAIL");
    }
}
