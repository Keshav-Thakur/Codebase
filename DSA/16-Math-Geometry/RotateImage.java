/*
 * PROBLEM: Rotate Image (LeetCode #48) — Medium
 * Given an N×N 2D matrix, rotate it 90° clockwise IN-PLACE.
 * You must modify the input matrix directly — do not allocate another 2D matrix.
 *
 * BRUTE FORCE:
 *   Create a new N×N matrix. For each cell (i, j), place it at (j, N-1-i).
 *   Copy back to original. Time: O(N²), Space: O(N²).
 *
 * OPTIMAL APPROACH 1 — Transpose + Reverse:
 *   Step 1: Transpose the matrix — swap(matrix[i][j], matrix[j][i]) for i < j.
 *   Step 2: Reverse each row.
 *   This achieves 90° clockwise rotation in-place.
 *   Time: O(N²), Space: O(1).
 *
 * OPTIMAL APPROACH 2 — Layer-by-Layer (Four-Way Swap):
 *   Process concentric layers from outside in.
 *   For each layer, rotate 4 corresponding cells in a cycle:
 *     top → right → bottom → left → top.
 *   Time: O(N²), Space: O(1).
 *
 * DRY RUN (Transpose + Reverse, 3×3):
 *   Original:        Transposed:       Row-reversed:
 *   [1, 2, 3]        [1, 4, 7]         [7, 4, 1]
 *   [4, 5, 6]   →    [2, 5, 8]    →    [8, 5, 2]
 *   [7, 8, 9]        [3, 6, 9]         [9, 6, 3]
 *   Result is 90° clockwise rotation ✓
 *
 * EDGE CASES:
 *   - 1×1 matrix → no-op
 *   - 2×2 matrix → single layer, still works
 *   - Even vs odd N → odd has center element that stays, both work
 *
 * INTERVIEW TIPS:
 *   - Draw the transpose step clearly — only swap upper triangle (i < j).
 *   - Know all variants: 90° CCW = reverse rows then transpose.
 *     180° = reverse each row, then reverse each column.
 *   - Layer-by-layer is harder to code but shows deeper understanding.
 *   - State the constraint: "in-place" means O(1) extra space.
 */

import java.util.Arrays;

public class RotateImage {

    // ======================== APPROACH 1: Transpose + Reverse ========================
    public static void rotate(int[][] matrix) {
        int n = matrix.length;

        // WHY: Transposing converts rows to columns — it mirrors across the main diagonal
        for (int i = 0; i < n; i++) {
            // WHY: Start j at i+1 to only swap the upper triangle, avoiding double-swaps
            for (int j = i + 1; j < n; j++) {
                int temp = matrix[i][j];
                matrix[i][j] = matrix[j][i];
                matrix[j][i] = temp;
            }
        }

        // WHY: Reversing each row after transpose completes the 90° clockwise rotation
        for (int i = 0; i < n; i++) {
            int left = 0, right = n - 1;
            while (left < right) {
                int temp = matrix[i][left];
                matrix[i][left] = matrix[i][right];
                matrix[i][right] = temp;
                left++;
                right--;
            }
        }
    }

    // ======================== APPROACH 2: Layer-by-Layer (Four-Way Swap) ========================
    public static void rotateLayerByLayer(int[][] matrix) {
        int n = matrix.length;

        // WHY: Process n/2 layers from outermost to innermost
        for (int layer = 0; layer < n / 2; layer++) {
            int first = layer;
            int last = n - 1 - layer;

            for (int i = first; i < last; i++) {
                int offset = i - first;

                // INTERVIEW TIP: Save top, then rotate 4 cells counterclockwise
                int top = matrix[first][i];

                // WHY: left → top
                matrix[first][i] = matrix[last - offset][first];

                // WHY: bottom → left
                matrix[last - offset][first] = matrix[last][last - offset];

                // WHY: right → bottom
                matrix[last][last - offset] = matrix[i][last];

                // WHY: saved top → right
                matrix[i][last] = top;
            }
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: 3×3 matrix
        int[][] m1 = {{1,2,3},{4,5,6},{7,8,9}};
        rotate(m1);
        System.out.println("3×3 transpose+reverse: " + Arrays.deepToString(m1));
        // Expected: [[7,4,1],[8,5,2],[9,6,3]]

        // Test 2: 4×4 matrix using layer-by-layer
        int[][] m2 = {{5,1,9,11},{2,4,8,10},{13,3,6,7},{15,14,12,16}};
        rotateLayerByLayer(m2);
        System.out.println("4×4 layer-by-layer:    " + Arrays.deepToString(m2));
        // Expected: [[15,13,2,5],[14,3,4,1],[12,6,8,9],[16,7,10,11]]

        // Test 3: 1×1 matrix — no-op
        int[][] m3 = {{1}};
        rotate(m3);
        System.out.println("1×1 no-op:             " + Arrays.deepToString(m3));
        // Expected: [[1]]

        // Test 4: 2×2 matrix
        int[][] m4 = {{1,2},{3,4}};
        rotate(m4);
        System.out.println("2×2 transpose+reverse: " + Arrays.deepToString(m4));
        // Expected: [[3,1],[4,2]]

        // Test 5: Verify both approaches match on 3×3
        int[][] m5a = {{1,2,3},{4,5,6},{7,8,9}};
        int[][] m5b = {{1,2,3},{4,5,6},{7,8,9}};
        rotate(m5a);
        rotateLayerByLayer(m5b);
        System.out.println("Both match:            " + Arrays.deepEquals(m5a, m5b));
        // Expected: true
    }
}
