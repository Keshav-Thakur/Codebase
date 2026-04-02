/**
 * ============================================================
 * SEARCH A 2D MATRIX (LeetCode #74) — Medium
 * ============================================================
 *
 * PROBLEM:
 *   Given an m×n matrix where:
 *     - Each row is sorted in ascending order.
 *     - The first integer of each row is greater than the last
 *       integer of the previous row.
 *   Given an integer target, return true if target is in the matrix.
 *
 * BRUTE FORCE:
 *   Scan every element in the matrix.
 *   Time: O(M × N) | Space: O(1)
 *
 * OPTIMAL APPROACH (Binary Search on virtual 1D array):
 *   1. The matrix is effectively a sorted 1D array of M×N elements.
 *   2. Use binary search with left = 0, right = M×N - 1.
 *   3. Map the 1D index "mid" to 2D coordinates:
 *        row = mid / cols
 *        col = mid % cols
 *   4. Compare matrix[row][col] with target and adjust bounds.
 *
 * DRY RUN:  matrix = [[1,3,5,7],[10,11,16,20],[23,30,34,60]], target = 3
 *   M=3, N=4, total = 12
 *   left=0, right=11 → mid=5 → row=5/4=1, col=5%4=1 → val=11 > 3 → right=4
 *   left=0, right=4  → mid=2 → row=2/4=0, col=2%4=2 → val=5  > 3 → right=1
 *   left=0, right=1  → mid=0 → row=0/4=0, col=0%4=0 → val=1  < 3 → left=1
 *   left=1, right=1  → mid=1 → row=1/4=0, col=1%4=1 → val=3 == 3 → return true ✓
 *
 * EDGE CASES:
 *   - 1×1 matrix → single element check
 *   - Target smaller than matrix[0][0] → return false
 *   - Target larger than matrix[M-1][N-1] → return false
 *   - Single row or single column matrix
 *
 * INTERVIEW TIPS:
 *   - Key insight: treat the 2D matrix as a 1D sorted array.
 *   - The formula row = mid/cols, col = mid%cols is the star of this problem.
 *   - Don't actually flatten the matrix — that wastes O(M×N) space.
 *   - Follow-up: LC #240 (Search 2D Matrix II) has differently sorted matrix
 *     → use staircase search (start top-right), not binary search.
 *   - Mention O(log(M×N)) = O(log M + log N) — same as binary searching
 *     for the row, then binary searching within the row.
 *
 * ============================================================
 */

public class Search2DMatrix {

    // ─── BRUTE FORCE: Scan every element ───
    // Time: O(M × N) | Space: O(1)
    public static boolean searchMatrixBrute(int[][] matrix, int target) {
        for (int[] row : matrix) {
            for (int val : row) {
                if (val == target) return true;
            }
        }
        return false;
    }

    // ─── OPTIMAL: Binary search on virtual 1D array ───
    // Time: O(log(M × N)) | Space: O(1)
    public static boolean searchMatrix(int[][] matrix, int target) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        int left = 0;
        int right = rows * cols - 1;

        while (left <= right) {
            int mid = left + (right - left) / 2;

            // WHY: Convert 1D index to 2D coordinates
            // mid/cols gives the row, mid%cols gives the column
            int row = mid / cols;
            int col = mid % cols;
            int value = matrix[row][col];

            if (value == target) {
                return true;
            } else if (value < target) {
                // WHY: Target is in the right half of the virtual array
                left = mid + 1;
            } else {
                // WHY: Target is in the left half of the virtual array
                right = mid - 1;
            }
        }

        return false;
    }

    // ─── ALTERNATIVE: Two-step binary search ───
    // Step 1: Binary search for the correct row.
    // Step 2: Binary search within that row.
    // Time: O(log M + log N) | Space: O(1)
    public static boolean searchMatrixTwoStep(int[][] matrix, int target) {
        int rows = matrix.length;
        int cols = matrix[0].length;

        // Step 1: Find the row where target could exist
        int top = 0, bottom = rows - 1;
        int targetRow = -1;
        while (top <= bottom) {
            int midRow = top + (bottom - top) / 2;
            if (target < matrix[midRow][0]) {
                bottom = midRow - 1;
            } else if (target > matrix[midRow][cols - 1]) {
                top = midRow + 1;
            } else {
                // WHY: target is within this row's range
                targetRow = midRow;
                break;
            }
        }

        if (targetRow == -1) return false;

        // Step 2: Binary search within the found row
        int left = 0, right = cols - 1;
        while (left <= right) {
            int mid = left + (right - left) / 2;
            if (matrix[targetRow][mid] == target) {
                return true;
            } else if (matrix[targetRow][mid] < target) {
                left = mid + 1;
            } else {
                right = mid - 1;
            }
        }

        return false;
    }

    public static void main(String[] args) {
        // Test 1: Target exists
        int[][] matrix1 = {
            {1, 3, 5, 7},
            {10, 11, 16, 20},
            {23, 30, 34, 60}
        };
        System.out.println("Test 1: " + searchMatrix(matrix1, 3));       // Expected: true
        System.out.println("Brute:  " + searchMatrixBrute(matrix1, 3));  // Expected: true

        // Test 2: Target does NOT exist
        System.out.println("Test 2: " + searchMatrix(matrix1, 13));      // Expected: false

        // Test 3: Target at first element
        System.out.println("Test 3: " + searchMatrix(matrix1, 1));       // Expected: true

        // Test 4: Target at last element
        System.out.println("Test 4: " + searchMatrix(matrix1, 60));      // Expected: true

        // Test 5: Single element matrix — found
        int[][] matrix2 = {{5}};
        System.out.println("Test 5: " + searchMatrix(matrix2, 5));       // Expected: true

        // Test 6: Single element matrix — not found
        System.out.println("Test 6: " + searchMatrix(matrix2, 3));       // Expected: false

        // Test 7: Two-step approach
        System.out.println("Test 7 (Two-step): " + searchMatrixTwoStep(matrix1, 16)); // Expected: true
    }
}
