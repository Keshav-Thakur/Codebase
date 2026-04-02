/*
 * PROBLEM: Set Matrix Zeroes (LeetCode #73) — Medium
 * Given an M×N integer matrix, if an element is 0, set its entire row and column to 0.
 * You must do it IN-PLACE.
 *
 * BRUTE FORCE:
 *   Use an O(M×N) copy. Scan for zeroes, mark entire rows/cols in the copy.
 *   Time: O(M×N×(M+N)), Space: O(M×N).
 *
 * BETTER APPROACH — Row/Col Sets:
 *   Use a HashSet for zero-rows and another for zero-cols.
 *   First pass: record which rows and columns contain a 0.
 *   Second pass: if row or col is in the set, set cell to 0.
 *   Time: O(M×N), Space: O(M+N).
 *
 * OPTIMAL APPROACH — First Row/Col as Markers:
 *   Use the first row and first column of the matrix itself as markers.
 *   1. Track whether the first row and first column originally contain 0 (two booleans).
 *   2. For every other cell (i,j) that is 0, set matrix[i][0] = 0 and matrix[0][j] = 0.
 *   3. Second pass: for i >= 1, j >= 1, if matrix[i][0] == 0 or matrix[0][j] == 0, zero it.
 *   4. Finally, zero out the first row/col if their flags are set.
 *   Time: O(M×N), Space: O(1).
 *
 * DRY RUN (Optimal, 3×4):
 *   Original:                   After marking:          After zeroing:
 *   [1, 1, 1, 0]               [1, 1, 1, 0]           [0, 0, 0, 0]
 *   [1, 0, 1, 1]    →          [0, 0, 1, 0]    →      [0, 0, 0, 0]
 *   [1, 1, 1, 1]               [1, 1, 1, 0]           [1, 0, 1, 0]
 *   firstRowZero = true (has 0 at [0][3])
 *   firstColZero = false
 *   Mark: [1][1]=0 → matrix[1][0]=0, matrix[0][1]=0
 *         [0][3]=0 → matrix[0][0]=0, matrix[0][3]=0 (already 0)
 *   Zero inner cells using markers, then zero first row ✓
 *
 * EDGE CASES:
 *   - No zeroes → matrix unchanged
 *   - All zeroes → entire matrix stays zero
 *   - Zero only in first row or first column
 *   - 1×1 matrix
 *   - Single row or single column
 *
 * INTERVIEW TIPS:
 *   - Start with O(M+N) space solution, then optimize to O(1).
 *   - The key insight: first row/col can serve double duty as data AND markers.
 *   - Careful with ordering: zero inner cells first, then first row/col last.
 *   - If you zero first row/col early, you corrupt the markers.
 */

import java.util.*;

public class SetMatrixZeroes {

    // ======================== APPROACH 1: O(M+N) Space — HashSets ========================
    public static void setZeroesExtraSpace(int[][] matrix) {
        int m = matrix.length, n = matrix[0].length;
        Set<Integer> zeroRows = new HashSet<>();
        Set<Integer> zeroCols = new HashSet<>();

        // WHY: First pass — record which rows and columns need to be zeroed
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                if (matrix[i][j] == 0) {
                    zeroRows.add(i);
                    zeroCols.add(j);
                }
            }
        }

        // WHY: Second pass — zero any cell whose row or column is in the set
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                if (zeroRows.contains(i) || zeroCols.contains(j)) {
                    matrix[i][j] = 0;
                }
            }
        }
    }

    // ======================== APPROACH 2: O(1) Space — First Row/Col as Markers ========================
    public static void setZeroes(int[][] matrix) {
        int m = matrix.length, n = matrix[0].length;

        // WHY: Need separate flags because first row and first col overlap at [0][0]
        // INTERVIEW TIP: This overlap at [0][0] is the trickiest part — explain it explicitly
        boolean firstRowZero = false;
        boolean firstColZero = false;

        // WHY: Check if first column has any zero
        for (int i = 0; i < m; i++) {
            if (matrix[i][0] == 0) firstColZero = true;
        }

        // WHY: Check if first row has any zero
        for (int j = 0; j < n; j++) {
            if (matrix[0][j] == 0) firstRowZero = true;
        }

        // WHY: Use first row/col as markers for the rest of the matrix
        for (int i = 1; i < m; i++) {
            for (int j = 1; j < n; j++) {
                if (matrix[i][j] == 0) {
                    matrix[i][0] = 0;   // WHY: Mark this row
                    matrix[0][j] = 0;   // WHY: Mark this column
                }
            }
        }

        // WHY: Zero inner cells based on markers (skip first row/col — handle last)
        for (int i = 1; i < m; i++) {
            for (int j = 1; j < n; j++) {
                if (matrix[i][0] == 0 || matrix[0][j] == 0) {
                    matrix[i][j] = 0;
                }
            }
        }

        // INTERVIEW TIP: Zero first row/col LAST to avoid corrupting markers
        if (firstRowZero) {
            for (int j = 0; j < n; j++) matrix[0][j] = 0;
        }
        if (firstColZero) {
            for (int i = 0; i < m; i++) matrix[i][0] = 0;
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[][] m1 = {{1,1,1},{1,0,1},{1,1,1}};
        setZeroes(m1);
        System.out.println("Standard:     " + Arrays.deepToString(m1));
        // Expected: [[1,0,1],[0,0,0],[1,0,1]]

        // Test 2: Multiple zeroes
        int[][] m2 = {{0,1,2,0},{3,4,5,2},{1,3,1,5}};
        setZeroes(m2);
        System.out.println("Multi-zero:   " + Arrays.deepToString(m2));
        // Expected: [[0,0,0,0],[0,4,5,0],[0,3,1,0]]

        // Test 3: No zeroes
        int[][] m3 = {{1,2},{3,4}};
        setZeroes(m3);
        System.out.println("No zeroes:    " + Arrays.deepToString(m3));
        // Expected: [[1,2],[3,4]]

        // Test 4: All zeroes
        int[][] m4 = {{0,0},{0,0}};
        setZeroes(m4);
        System.out.println("All zeroes:   " + Arrays.deepToString(m4));
        // Expected: [[0,0],[0,0]]

        // Test 5: 1×1 with zero
        int[][] m5 = {{0}};
        setZeroes(m5);
        System.out.println("1×1 zero:     " + Arrays.deepToString(m5));
        // Expected: [[0]]

        // Test 6: Zero only in first row — verify O(M+N) approach
        int[][] m6 = {{1,0,3},{4,5,6},{7,8,9}};
        setZeroesExtraSpace(m6);
        System.out.println("HashSet:      " + Arrays.deepToString(m6));
        // Expected: [[0,0,0],[4,0,6],[7,0,9]]

        // Test 7: Single row
        int[][] m7 = {{1,0,3}};
        setZeroes(m7);
        System.out.println("Single row:   " + Arrays.deepToString(m7));
        // Expected: [[0,0,0]]
    }
}
