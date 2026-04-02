/**
 * ============================================================
 * CONTAINER WITH MOST WATER (LeetCode #11) — Medium
 * ============================================================
 * PROBLEM:
 * Given N vertical lines where line i has height height[i],
 * find two lines that together with the x-axis form a container
 * that holds the most water. Return the maximum area.
 * Area = min(height[left], height[right]) × (right - left)
 * Example: [1,8,6,2,5,4,8,3,7] → 49  (lines at index 1 and 8)
 *
 * BRUTE FORCE:
 * Try every pair of lines (i, j), compute area, track maximum.
 * Time: O(N²) | Space: O(1)
 *
 * OPTIMAL APPROACH (Two Pointers):
 * 1. Start with widest container: left = 0, right = n-1.
 * 2. Compute area = min(height[left], height[right]) × (right - left).
 * 3. Move the pointer pointing to the SHORTER line inward.
 * 4. Repeat until pointers meet.
 *
 * KEY INSIGHT — WHY move the shorter line?
 * - Area = min(h_left, h_right) × width.
 * - Width ALWAYS decreases by 1 when we move any pointer.
 * - If we move the TALLER line, min() stays the same or gets smaller,
 *   so area definitely decreases. USELESS move.
 * - If we move the SHORTER line, min() MIGHT increase,
 *   so area MIGHT increase despite smaller width. ONLY HOPE.
 *
 * DRY RUN: height = [1, 8, 6, 2, 5, 4, 8, 3, 7]
 *   left=0(1), right=8(7) → area=min(1,7)×8=8, maxArea=8
 *     height[0]=1 < height[8]=7 → move left
 *   left=1(8), right=8(7) → area=min(8,7)×7=49, maxArea=49
 *     height[8]=7 < height[1]=8 → move right
 *   left=1(8), right=7(3) → area=min(8,3)×6=18, maxArea=49
 *     height[7]=3 < height[1]=8 → move right
 *   ... continues until left >= right
 *   Answer: 49
 *
 * EDGE CASES:
 * - Two elements: [1, 1] → area = 1
 * - Decreasing heights: [5, 4, 3, 2, 1] → 6  (index 0 and 3)
 * - All same height: [3, 3, 3, 3] → 9  (index 0 and 3)
 * - One very tall line: [1, 1, 1, 100] → 3  (limited by shorter line)
 *
 * INTERVIEW TIPS:
 * - The WHY behind moving the shorter line is the key insight.
 *   Practice explaining it clearly — interviewers love this question.
 * - Don't confuse with Trapping Rain Water (LC #42) — different problem.
 * - This is a GREEDY approach — we never revisit discarded options.
 * - Follow-up: Can you prove no optimal pair is skipped?
 * ============================================================
 */

public class ContainerWithMostWater {

    // ==================== BRUTE FORCE ====================
    // Check every pair of lines. Simple but slow.
    // Time: O(N²) | Space: O(1)
    public static int maxAreaBrute(int[] height) {
        int maxArea = 0;

        for (int i = 0; i < height.length; i++) {
            for (int j = i + 1; j < height.length; j++) {
                // WHY: container height is limited by SHORTER line
                int area = Math.min(height[i], height[j]) * (j - i);
                maxArea = Math.max(maxArea, area);
            }
        }
        return maxArea;
    }

    // ==================== OPTIMAL: Two Pointers ====================
    // Start widest, greedily move the shorter line inward.
    // Time: O(N) | Space: O(1)
    public static int maxAreaOptimal(int[] height) {
        int left = 0;
        int right = height.length - 1;
        int maxArea = 0;

        while (left < right) {
            // WHY: the container's water level = shorter of the two lines
            int width = right - left;
            int h = Math.min(height[left], height[right]);
            int area = h * width;
            maxArea = Math.max(maxArea, area);

            // WHY: moving the shorter line is the ONLY way area can increase.
            // Moving the taller line cannot help because:
            //   - width decreases by 1 (always)
            //   - min height stays same or gets smaller
            //   - so area is guaranteed to decrease or stay same
            // Moving the shorter line:
            //   - width decreases by 1 (always)
            //   - min height MIGHT increase (if new line is taller)
            //   - so area MIGHT increase
            if (height[left] < height[right]) {
                left++;
            } else {
                // INTERVIEW TIP: When heights are equal, moving either pointer
                // is fine. We won't miss the optimal pair because:
                // any pair involving BOTH these lines is already computed.
                right--;
            }
        }
        return maxArea;
    }

    // ==================== TEST CASES ====================
    public static void main(String[] args) {
        // Test 1: Standard case
        System.out.println("Test 1: " + maxAreaOptimal(new int[]{1, 8, 6, 2, 5, 4, 8, 3, 7}));
        // Expected: 49

        // Test 2: Two elements
        System.out.println("Test 2: " + maxAreaOptimal(new int[]{1, 1}));
        // Expected: 1

        // Test 3: Decreasing heights
        System.out.println("Test 3: " + maxAreaOptimal(new int[]{5, 4, 3, 2, 1}));
        // Expected: 6

        // Test 4: All same height
        System.out.println("Test 4: " + maxAreaOptimal(new int[]{3, 3, 3, 3}));
        // Expected: 9

        // Test 5: One tall line
        System.out.println("Test 5: " + maxAreaOptimal(new int[]{1, 1, 1, 100}));
        // Expected: 3

        // Test 6: Increasing then decreasing
        System.out.println("Test 6: " + maxAreaOptimal(new int[]{1, 3, 5, 7, 5, 3, 1}));
        // Expected: 12

        // Brute force verification
        System.out.println("\n--- Brute Force Verification ---");
        System.out.println("Test 1 brute: " + maxAreaBrute(new int[]{1, 8, 6, 2, 5, 4, 8, 3, 7}));
        System.out.println("Test 4 brute: " + maxAreaBrute(new int[]{3, 3, 3, 3}));
    }
}
