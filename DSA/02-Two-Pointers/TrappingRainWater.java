/**
 * ============================================================
 * TRAPPING RAIN WATER (LeetCode #42) — Hard
 * ============================================================
 * PROBLEM:
 * Given N non-negative integers representing bar heights in an
 * elevation map, compute how much water can be trapped after rain.
 * Example: [0,1,0,2,1,0,1,3,2,1,2,1] → 6 units of water
 *
 * BRUTE FORCE:
 * For each bar at index i:
 *   water[i] = min(maxLeft[i], maxRight[i]) - height[i]
 * Scan left for maxLeft, scan right for maxRight → O(N) each but
 * done for every bar → O(N²) total, or O(N) with prefix arrays.
 * Time: O(N) with prefix | Space: O(N) — two extra arrays
 *
 * OPTIMAL APPROACH (Two Pointers):
 * 1. left = 0, right = n-1, leftMax = 0, rightMax = 0.
 * 2. At each step, process the side with the SMALLER max:
 *    - If leftMax <= rightMax, process the left bar:
 *      water += leftMax - height[left], then left++.
 *    - Else process the right bar:
 *      water += rightMax - height[right], then right--.
 * 3. WHY this works: Water at any bar depends on min(leftMax, rightMax).
 *    If leftMax < rightMax, the water at left bar is determined by leftMax
 *    regardless of what rightMax actually is (it's already bigger).
 *
 * DRY RUN: height = [0, 1, 0, 2, 1, 0, 1, 3, 2, 1, 2, 1]
 *   left=0, right=11, leftMax=0, rightMax=0
 *   leftMax(0) <= rightMax(0): height[0]=0, leftMax=max(0,0)=0, water+=0-0=0, left=1
 *   leftMax(0) <= rightMax(0): height[1]=1, leftMax=max(0,1)=1, water+=1-1=0, left=2
 *   leftMax(1) > rightMax(0):  height[11]=1, rightMax=max(0,1)=1, water+=1-1=0, right=10
 *   leftMax(1) <= rightMax(1): height[2]=0, water+=1-0=1, left=3, total=1
 *   leftMax(1) <= rightMax(1): height[3]=2, leftMax=2, water+=2-2=0, left=4, total=1
 *   ... continues
 *   Final answer: 6
 *
 * EDGE CASES:
 * - Empty array or length < 3 → 0 (can't trap any water)
 * - Flat: [3, 3, 3] → 0
 * - Ascending or descending: [1, 2, 3] → 0
 * - Single valley: [3, 0, 3] → 3
 * - All zeros: [0, 0, 0] → 0
 *
 * INTERVIEW TIPS:
 * - This is a top-5 Hard problem. Practice explaining the intuition.
 * - Start with brute force (per-bar analysis), then prefix arrays,
 *   then two pointers. Show progression.
 * - The key insight: "process from the side with the smaller max"
 *   because that max is the bottleneck for water at that position.
 * - Follow-up: Trapping Rain Water II (LC #407) — 3D version with BFS.
 * - Variation: Can you solve it with a stack? Yes — monotonic stack approach.
 * ============================================================
 */

public class TrappingRainWater {

    // ==================== BRUTE FORCE (with prefix arrays) ====================
    // Precompute leftMax[] and rightMax[] for every index.
    // Time: O(N) | Space: O(N)
    public static int trapBrute(int[] height) {
        if (height == null || height.length < 3) return 0;

        int n = height.length;
        int[] leftMax = new int[n];
        int[] rightMax = new int[n];

        // WHY: leftMax[i] = tallest bar from index 0 to i
        leftMax[0] = height[0];
        for (int i = 1; i < n; i++) {
            leftMax[i] = Math.max(leftMax[i - 1], height[i]);
        }

        // WHY: rightMax[i] = tallest bar from index i to n-1
        rightMax[n - 1] = height[n - 1];
        for (int i = n - 2; i >= 0; i--) {
            rightMax[i] = Math.max(rightMax[i + 1], height[i]);
        }

        // WHY: water at each bar = min(leftMax, rightMax) - height
        // The water level is limited by the shorter of the two walls
        int water = 0;
        for (int i = 0; i < n; i++) {
            water += Math.min(leftMax[i], rightMax[i]) - height[i];
        }
        return water;
    }

    // ==================== OPTIMAL: Two Pointers ====================
    // Process from the side with the smaller max.
    // Time: O(N) | Space: O(1)
    public static int trapOptimal(int[] height) {
        if (height == null || height.length < 3) return 0;

        int left = 0;
        int right = height.length - 1;
        int leftMax = 0;   // max height seen from the left so far
        int rightMax = 0;  // max height seen from the right so far
        int water = 0;

        while (left < right) {
            // WHY: We process the side with the smaller max because:
            // Water at any position = min(leftMax, rightMax) - height[i].
            // If leftMax <= rightMax, then min() = leftMax, so the water
            // at position 'left' is fully determined by leftMax — we don't
            // even need to know the exact rightMax (it's guaranteed >= leftMax).
            if (leftMax <= rightMax) {
                // INTERVIEW TIP: Update max BEFORE computing water.
                // If current height is a new max, no water is trapped here.
                leftMax = Math.max(leftMax, height[left]);

                // WHY: water at this bar is leftMax - height[left]
                // If height[left] == leftMax, this adds 0 (no water on a peak)
                water += leftMax - height[left];
                left++;
            } else {
                rightMax = Math.max(rightMax, height[right]);

                // WHY: symmetric logic for the right side
                water += rightMax - height[right];
                right--;
            }
        }
        return water;
    }

    // ==================== MONOTONIC STACK (Bonus Approach) ====================
    // Uses a stack to find boundaries for water pools.
    // Time: O(N) | Space: O(N) — stack space
    public static int trapStack(int[] height) {
        if (height == null || height.length < 3) return 0;

        java.util.Stack<Integer> stack = new java.util.Stack<>();
        int water = 0;

        for (int i = 0; i < height.length; i++) {
            // WHY: When we find a bar taller than the stack's top,
            // we can compute water trapped between the current bar
            // and the previous taller bar (below top in the stack).
            while (!stack.isEmpty() && height[i] > height[stack.peek()]) {
                int bottom = stack.pop();

                if (stack.isEmpty()) break; // no left wall

                int leftWall = stack.peek();
                int width = i - leftWall - 1;
                int boundedHeight = Math.min(height[i], height[leftWall]) - height[bottom];
                water += width * boundedHeight;
            }
            stack.push(i);
        }
        return water;
    }

    // ==================== TEST CASES ====================
    public static void main(String[] args) {
        // Test 1: Classic example
        System.out.println("Test 1: " + trapOptimal(
            new int[]{0, 1, 0, 2, 1, 0, 1, 3, 2, 1, 2, 1}));
        // Expected: 6

        // Test 2: Two tall walls
        System.out.println("Test 2: " + trapOptimal(new int[]{4, 2, 0, 3, 2, 5}));
        // Expected: 9

        // Test 3: No water (ascending)
        System.out.println("Test 3: " + trapOptimal(new int[]{1, 2, 3, 4, 5}));
        // Expected: 0

        // Test 4: No water (descending)
        System.out.println("Test 4: " + trapOptimal(new int[]{5, 4, 3, 2, 1}));
        // Expected: 0

        // Test 5: Single valley
        System.out.println("Test 5: " + trapOptimal(new int[]{3, 0, 3}));
        // Expected: 3

        // Test 6: Too small
        System.out.println("Test 6: " + trapOptimal(new int[]{1, 2}));
        // Expected: 0

        // Test 7: Flat
        System.out.println("Test 7: " + trapOptimal(new int[]{3, 3, 3, 3}));
        // Expected: 0

        // Verify all approaches match
        int[] testCase = {0, 1, 0, 2, 1, 0, 1, 3, 2, 1, 2, 1};
        System.out.println("\n--- All Approaches Verification ---");
        System.out.println("Prefix arrays: " + trapBrute(testCase));
        System.out.println("Two pointers:  " + trapOptimal(testCase));
        System.out.println("Monotonic stack:" + trapStack(testCase));
    }
}
