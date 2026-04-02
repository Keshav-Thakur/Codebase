import java.util.*;

/**
 * ============================================================
 * SUDOKU SOLVER — Backtracking
 * ============================================================
 *
 * CONCEPT: Solve a 9x9 Sudoku board using backtracking.
 * LeetCode 37. Classic constraint satisfaction problem.
 *
 * BACKTRACKING TEMPLATE:
 *   1. Find empty cell
 *   2. Try digits 1-9
 *   3. If valid → place digit, recurse
 *   4. If recursion fails → undo (backtrack), try next digit
 *   5. If no digit works → return false (trigger backtracking)
 *
 * OPTIMIZATIONS:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Basic backtracking   │ Try 1-9, check validity          │
 * │ Constraint propagation│ Track used values per row/col/box│
 * │ MRV heuristic        │ Choose cell with fewest options  │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * Time: O(9^(empty cells)) worst case, but much faster with pruning
 * Space: O(81) recursion depth
 * ============================================================
 */
public class SudokuSolver {

    // ==================== APPROACH 1: BASIC BACKTRACKING ====================
    /**
     * Solve Sudoku using basic backtracking.
     *
     * INTERVIEW: This is the template for all backtracking problems:
     * Choose → Validate → Recurse → Undo if failed
     */
    public static boolean solve(int[][] board) {
        // Find next empty cell
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (board[r][c] == 0) {
                    // Try each digit 1-9
                    for (int num = 1; num <= 9; num++) {
                        if (isValid(board, r, c, num)) {
                            board[r][c] = num;        // Choose

                            if (solve(board))          // Recurse
                                return true;

                            board[r][c] = 0;           // Backtrack (undo)
                        }
                    }
                    return false; // No valid digit → trigger backtracking
                }
            }
        }
        return true; // All cells filled → solved!
    }

    /**
     * Check if placing num at (row, col) is valid.
     *
     * INTERVIEW: Check 3 constraints:
     * 1. No duplicate in row
     * 2. No duplicate in column
     * 3. No duplicate in 3x3 box
     */
    static boolean isValid(int[][] board, int row, int col, int num) {
        // Check row
        for (int c = 0; c < 9; c++)
            if (board[row][c] == num) return false;

        // Check column
        for (int r = 0; r < 9; r++)
            if (board[r][col] == num) return false;

        // Check 3x3 box
        int boxRow = (row / 3) * 3, boxCol = (col / 3) * 3;
        for (int r = boxRow; r < boxRow + 3; r++)
            for (int c = boxCol; c < boxCol + 3; c++)
                if (board[r][c] == num) return false;

        return true;
    }

    // ==================== APPROACH 2: OPTIMIZED WITH BITSETS ====================
    /**
     * Optimized solver using boolean arrays to track used numbers.
     * O(1) validity check instead of O(9) scan.
     *
     * INTERVIEW: Pre-compute constraints for faster checking.
     */
    static boolean[][] rowUsed = new boolean[9][10];
    static boolean[][] colUsed = new boolean[9][10];
    static boolean[][] boxUsed = new boolean[9][10];

    public static boolean solveOptimized(int[][] board) {
        // Initialize constraint sets
        for (boolean[] row : rowUsed) Arrays.fill(row, false);
        for (boolean[] row : colUsed) Arrays.fill(row, false);
        for (boolean[] row : boxUsed) Arrays.fill(row, false);

        for (int r = 0; r < 9; r++)
            for (int c = 0; c < 9; c++)
                if (board[r][c] != 0) {
                    int num = board[r][c];
                    rowUsed[r][num] = true;
                    colUsed[c][num] = true;
                    boxUsed[(r/3)*3 + c/3][num] = true;
                }

        return solveOpt(board);
    }

    private static boolean solveOpt(int[][] board) {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (board[r][c] == 0) {
                    int box = (r/3)*3 + c/3;
                    for (int num = 1; num <= 9; num++) {
                        if (!rowUsed[r][num] && !colUsed[c][num] && !boxUsed[box][num]) {
                            board[r][c] = num;
                            rowUsed[r][num] = colUsed[c][num] = boxUsed[box][num] = true;

                            if (solveOpt(board)) return true;

                            board[r][c] = 0;
                            rowUsed[r][num] = colUsed[c][num] = boxUsed[box][num] = false;
                        }
                    }
                    return false;
                }
            }
        }
        return true;
    }

    // ==================== VALIDATION ====================
    public static boolean isValidBoard(int[][] board) {
        for (int r = 0; r < 9; r++) {
            Set<Integer> rowSet = new HashSet<>(), colSet = new HashSet<>();
            for (int c = 0; c < 9; c++) {
                if (board[r][c] != 0 && !rowSet.add(board[r][c])) return false;
                if (board[c][r] != 0 && !colSet.add(board[c][r])) return false;
            }
        }
        for (int box = 0; box < 9; box++) {
            Set<Integer> boxSet = new HashSet<>();
            int br = (box/3)*3, bc = (box%3)*3;
            for (int r = br; r < br+3; r++)
                for (int c = bc; c < bc+3; c++)
                    if (board[r][c] != 0 && !boxSet.add(board[r][c])) return false;
        }
        return true;
    }

    // ==================== DISPLAY ====================
    public static void printBoard(int[][] board) {
        System.out.println("  ╔═══════╤═══════╤═══════╗");
        for (int r = 0; r < 9; r++) {
            System.out.print("  ║ ");
            for (int c = 0; c < 9; c++) {
                System.out.print(board[r][c] == 0 ? "." : board[r][c]);
                System.out.print(c % 3 == 2 ? (c == 8 ? " ║" : " │ ") : " ");
            }
            System.out.println();
            if (r % 3 == 2 && r != 8)
                System.out.println("  ╟───────┼───────┼───────╢");
        }
        System.out.println("  ╚═══════╧═══════╧═══════╝");
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Sudoku Solver (Backtracking) =====\n");

        int[][] board = {
            {5, 3, 0, 0, 7, 0, 0, 0, 0},
            {6, 0, 0, 1, 9, 5, 0, 0, 0},
            {0, 9, 8, 0, 0, 0, 0, 6, 0},
            {8, 0, 0, 0, 6, 0, 0, 0, 3},
            {4, 0, 0, 8, 0, 3, 0, 0, 1},
            {7, 0, 0, 0, 2, 0, 0, 0, 6},
            {0, 6, 0, 0, 0, 0, 2, 8, 0},
            {0, 0, 0, 4, 1, 9, 0, 0, 5},
            {0, 0, 0, 0, 8, 0, 0, 7, 9}
        };

        System.out.println("--- Puzzle ---");
        printBoard(board);
        System.out.println("  Valid board? " + isValidBoard(board));

        int[][] copy = new int[9][];
        for (int i = 0; i < 9; i++) copy[i] = board[i].clone();

        long start = System.nanoTime();
        boolean solved = solve(board);
        long elapsed = System.nanoTime() - start;

        System.out.println("\n--- Solution (Basic Backtracking) ---");
        if (solved) {
            printBoard(board);
            System.out.printf("  Solved in %.3f ms%n", elapsed / 1_000_000.0);
        } else {
            System.out.println("  No solution exists!");
        }

        // Optimized
        start = System.nanoTime();
        solveOptimized(copy);
        elapsed = System.nanoTime() - start;
        System.out.printf("\n  Optimized solver: %.3f ms%n", elapsed / 1_000_000.0);

        // Harder puzzle
        System.out.println("\n--- Hard Puzzle ---");
        int[][] hard = {
            {0, 0, 0, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 3, 0, 8, 5},
            {0, 0, 1, 0, 2, 0, 0, 0, 0},
            {0, 0, 0, 5, 0, 7, 0, 0, 0},
            {0, 0, 4, 0, 0, 0, 1, 0, 0},
            {0, 9, 0, 0, 0, 0, 0, 0, 0},
            {5, 0, 0, 0, 0, 0, 0, 7, 3},
            {0, 0, 2, 0, 1, 0, 0, 0, 0},
            {0, 0, 0, 0, 4, 0, 0, 0, 9}
        };
        printBoard(hard);
        start = System.nanoTime();
        solve(hard);
        elapsed = System.nanoTime() - start;
        System.out.println("  Solved:");
        printBoard(hard);
        System.out.printf("  Time: %.3f ms%n", elapsed / 1_000_000.0);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Enter puzzle  2. Solve example  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.println("  Enter 9 rows (use 0 for empty):");
                    int[][] custom = new int[9][9];
                    for (int r = 0; r < 9; r++) {
                        String line = scanner.nextLine().replaceAll("[^0-9]", "");
                        for (int j = 0; j < 9 && j < line.length(); j++)
                            custom[r][j] = line.charAt(j) - '0';
                    }
                    printBoard(custom);
                    if (solve(custom)) { System.out.println("  Solved:"); printBoard(custom); }
                    else System.out.println("  No solution!");
                    break;
                case 2:
                    int[][] ex = {{5,3,0,0,7,0,0,0,0},{6,0,0,1,9,5,0,0,0},{0,9,8,0,0,0,0,6,0},
                        {8,0,0,0,6,0,0,0,3},{4,0,0,8,0,3,0,0,1},{7,0,0,0,2,0,0,0,6},
                        {0,6,0,0,0,0,2,8,0},{0,0,0,4,1,9,0,0,5},{0,0,0,0,8,0,0,7,9}};
                    solve(ex); printBoard(ex); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
