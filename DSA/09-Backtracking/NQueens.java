/*
 * PROBLEM: N-Queens (LeetCode #51) — Hard
 * Place N queens on an N×N chessboard so that no two queens attack each other.
 * Return all distinct solutions. Each solution is a board configuration where
 * 'Q' = queen and '.' = empty.
 *
 * BRUTE FORCE: Try placing queens in all N² positions and check validity.
 * O(N^(2N)) — incredibly wasteful.
 *
 * OPTIMAL APPROACH — Backtracking Row by Row:
 *   Place one queen per row (guaranteed since N queens in N rows).
 *   For each row, try each column. Use three sets to track attacks:
 *     - columns: which columns are occupied
 *     - diagonals: row - col (constant along ↘ diagonals)
 *     - antiDiagonals: row + col (constant along ↙ diagonals)
 *
 *   backtrack(row):
 *       if row == n: add board to results
 *       for col = 0 to n-1:
 *           if col, row-col, row+col all NOT in sets:
 *               place queen, add to sets           ← CHOOSE
 *               backtrack(row + 1)                 ← EXPLORE
 *               remove queen, remove from sets     ← UNCHOOSE
 *
 *   Time: O(N!) — at most N choices for row 0, N-1 for row 1, etc.
 *   Space: O(N²) for board + O(N) for sets
 *
 * DRY RUN (N = 4):
 *   backtrack(row=0)
 *   ├── col=0: place Q at (0,0), cols={0}, diag={0}, anti={0}
 *   │   ├── row=1, col=0: skip (col 0 used)
 *   │   ├── col=1: skip (anti 0+1=1? no, diag 1-1=0 in diag!) → skip
 *   │   ├── col=2: ok → place (1,2), cols={0,2}, diag={0,-1}, anti={0,3}
 *   │   │   ├── row=2: all cols conflict → backtrack
 *   │   ├── col=3: place (1,3), cols={0,3}, diag={0,-2}, anti={0,4}
 *   │   │   ├── row=2, col=1: ok → place (2,1)
 *   │   │   │   ├── row=3: all conflict → backtrack
 *   │   │   └── ... eventually no solution from (0,0)
 *   ├── col=1: place Q at (0,1)
 *   │   ├── col=3 at row=1 → col=0 at row=2 → col=2 at row=3
 *   │   └── ✓ Solution: [".Q..","...Q","Q...","..Q."]
 *   ├── col=2: place Q at (0,2)
 *   │   └── ✓ Solution: ["..Q.","Q...","...Q",".Q.."]
 *   └── col=3: ... (symmetric, no new unique solutions)
 *
 *   Result for N=4: 2 solutions ✓
 *
 * EDGE CASES:
 *   - N = 1 → [["Q"]]
 *   - N = 2, 3 → [] (no solutions exist)
 *   - N = 4 → 2 solutions
 *   - Large N → works but slow; 8-queens has 92 solutions
 *
 * INTERVIEW TIPS:
 *   - Diagonal trick: row-col is constant along ↘, row+col along ↙. Must explain.
 *   - Using sets for O(1) conflict checking is key — avoids O(N) scanning.
 *   - Mention: "We place one queen per row, so row conflicts are impossible."
 *   - Follow-up N-Queens II (#52): just count solutions → change List to int counter.
 */

import java.util.*;

public class NQueens {

    public static List<List<String>> solveNQueens(int n) {
        List<List<String>> result = new ArrayList<>();
        char[][] board = new char[n][n];
        for (char[] row : board) Arrays.fill(row, '.');

        // WHY: Three sets give O(1) conflict checking for column and both diagonals
        Set<Integer> cols = new HashSet<>();
        Set<Integer> diags = new HashSet<>();       // row - col
        Set<Integer> antiDiags = new HashSet<>();   // row + col

        backtrack(board, 0, n, cols, diags, antiDiags, result);
        return result;
    }

    private static void backtrack(char[][] board, int row, int n,
                                  Set<Integer> cols, Set<Integer> diags,
                                  Set<Integer> antiDiags,
                                  List<List<String>> result) {
        // WHY: All N queens placed successfully — record this solution
        if (row == n) {
            List<String> solution = new ArrayList<>();
            for (char[] r : board) solution.add(new String(r));
            result.add(solution);
            return;
        }

        for (int col = 0; col < n; col++) {
            int diag = row - col;
            int antiDiag = row + col;

            // WHY: If column or either diagonal is occupied, this position is under attack
            if (cols.contains(col) || diags.contains(diag)
                    || antiDiags.contains(antiDiag)) {
                continue;
            }

            // CHOOSE: Place queen and mark column + diagonals
            board[row][col] = 'Q';
            cols.add(col);
            diags.add(diag);
            antiDiags.add(antiDiag);

            // EXPLORE: Move to next row
            backtrack(board, row + 1, n, cols, diags, antiDiags, result);

            // UNCHOOSE: Remove queen and unmark (backtrack)
            // INTERVIEW TIP: Forgetting to remove from ALL three sets is a common bug
            board[row][col] = '.';
            cols.remove(col);
            diags.remove(diag);
            antiDiags.remove(antiDiag);
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: N = 4 (2 solutions)
        List<List<String>> sol4 = solveNQueens(4);
        System.out.println("N=4 solutions (" + sol4.size() + "):");
        for (List<String> board : sol4) {
            for (String row : board) System.out.println("  " + row);
            System.out.println();
        }
        // .Q..    ..Q.
        // ...Q    Q...
        // Q...    ...Q
        // ..Q.    .Q..

        // Test 2: N = 1
        System.out.println("N=1: " + solveNQueens(1));   // [["Q"]]

        // Test 3: N = 2 (no solution)
        System.out.println("N=2: " + solveNQueens(2));   // []

        // Test 4: N = 3 (no solution)
        System.out.println("N=3: " + solveNQueens(3));   // []

        // Test 5: N = 8 (92 solutions)
        System.out.println("N=8 count: " + solveNQueens(8).size());  // 92
    }
}
