/*
 * PROBLEM: Spiral Matrix (LeetCode #54) — Medium
 * Given an M×N matrix, return all elements in spiral order (clockwise from outside in).
 *
 * BRUTE FORCE:
 *   Use a visited[][] boolean matrix. Walk right→down→left→up, turning when hitting
 *   a boundary or visited cell. O(M×N) time, O(M×N) space for visited array.
 *
 * OPTIMAL APPROACH — Four Boundaries:
 *   Track four boundaries: top, bottom, left, right.
 *   1. Traverse right across top row → increment top.
 *   2. Traverse down along right column → decrement right.
 *   3. Traverse left across bottom row (if top <= bottom) → decrement bottom.
 *   4. Traverse up along left column (if left <= right) → increment left.
 *   Repeat until all boundaries converge.
 *   Time: O(M×N), Space: O(1) excluding output.
 *
 * DRY RUN (3×3):
 *   Matrix:           Boundaries start: top=0, bottom=2, left=0, right=2
 *   [1, 2, 3]
 *   [4, 5, 6]         Right: 1,2,3 → top=1
 *   [7, 8, 9]         Down:  6,9   → right=1
 *                      Left:  8,7   → bottom=1
 *                      Up:    4     → left=1
 *                      Right: 5     → top=2
 *                      top > bottom → STOP
 *   Output: [1,2,3,6,9,8,7,4,5] ✓
 *
 * DRY RUN (2×4 rectangle):
 *   [1, 2, 3, 4]      Right: 1,2,3,4 → top=1
 *   [5, 6, 7, 8]      Down:  8       → right=2
 *                      Left:  7,6,5   → bottom=0
 *                      Up:    (top > bottom) → skip
 *   Output: [1,2,3,4,8,7,6,5] ✓
 *
 * EDGE CASES:
 *   - Single row (1×N) → just traverse right
 *   - Single column (N×1) → just traverse down
 *   - 1×1 matrix → return the single element
 *   - Empty matrix → return empty list
 *   - Non-square matrix (M ≠ N) — need the if-guards after left/up traversals
 *
 * INTERVIEW TIPS:
 *   - The if-guards for left and up traversals are the most common bug.
 *     Without them, non-square matrices cause duplicate elements.
 *   - Mention O(1) space advantage over the visited-matrix approach.
 *   - Follow-up: Spiral Matrix II (#59) asks you to fill instead of read,
 *     same boundary technique works.
 */

import java.util.*;

public class SpiralMatrix {

    // ======================== APPROACH: Four Boundaries ========================
    public static List<Integer> spiralOrder(int[][] matrix) {
        List<Integer> result = new ArrayList<>();
        if (matrix.length == 0 || matrix[0].length == 0) return result;

        int top = 0, bottom = matrix.length - 1;
        int left = 0, right = matrix[0].length - 1;

        while (top <= bottom && left <= right) {
            // WHY: Traverse right across the current top row
            for (int col = left; col <= right; col++) {
                result.add(matrix[top][col]);
            }
            top++;

            // WHY: Traverse down along the current right column
            for (int row = top; row <= bottom; row++) {
                result.add(matrix[row][right]);
            }
            right--;

            // WHY: Guard needed — after top++ the top may have passed bottom (single row left)
            // INTERVIEW TIP: This if-guard is the #1 bug source. Draw a 1×4 matrix to see why.
            if (top <= bottom) {
                // WHY: Traverse left across the current bottom row
                for (int col = right; col >= left; col--) {
                    result.add(matrix[bottom][col]);
                }
                bottom--;
            }

            // WHY: Guard needed — after right-- the right may have passed left (single column left)
            if (left <= right) {
                // WHY: Traverse up along the current left column
                for (int row = bottom; row >= top; row--) {
                    result.add(matrix[row][left]);
                }
                left++;
            }
        }

        return result;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: 3×3 square matrix
        int[][] m1 = {{1,2,3},{4,5,6},{7,8,9}};
        System.out.println("3×3:      " + spiralOrder(m1));
        // Expected: [1,2,3,6,9,8,7,4,5]

        // Test 2: 3×4 rectangle
        int[][] m2 = {{1,2,3,4},{5,6,7,8},{9,10,11,12}};
        System.out.println("3×4:      " + spiralOrder(m2));
        // Expected: [1,2,3,4,8,12,11,10,9,5,6,7]

        // Test 3: Single row
        int[][] m3 = {{1,2,3,4}};
        System.out.println("1×4:      " + spiralOrder(m3));
        // Expected: [1,2,3,4]

        // Test 4: Single column
        int[][] m4 = {{1},{2},{3}};
        System.out.println("3×1:      " + spiralOrder(m4));
        // Expected: [1,2,3]

        // Test 5: 1×1 matrix
        int[][] m5 = {{42}};
        System.out.println("1×1:      " + spiralOrder(m5));
        // Expected: [42]

        // Test 6: 2×2 matrix
        int[][] m6 = {{1,2},{3,4}};
        System.out.println("2×2:      " + spiralOrder(m6));
        // Expected: [1,2,4,3]

        // Test 7: 4×3 tall rectangle
        int[][] m7 = {{1,2,3},{4,5,6},{7,8,9},{10,11,12}};
        System.out.println("4×3:      " + spiralOrder(m7));
        // Expected: [1,2,3,6,9,12,11,10,7,4,5,8]
    }
}
