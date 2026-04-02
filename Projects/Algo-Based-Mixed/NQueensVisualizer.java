import java.util.*;

/**
 * ============================================================
 * N-QUEENS VISUALIZER — Backtracking
 * ============================================================
 *
 * CONCEPT: Place N queens on an N×N chessboard so no two queens
 * attack each other. Classic backtracking problem (LeetCode 51/52).
 *
 * CONSTRAINTS: No two queens share same row, column, or diagonal.
 *
 * OPTIMIZATION INSIGHT:
 *   Place one queen per row (eliminates row conflicts).
 *   Track used columns, diagonals, anti-diagonals.
 *   Diagonal property: row-col is constant along diagonals.
 *   Anti-diagonal: row+col is constant along anti-diagonals.
 *
 * ┌──────────────┬──────────────────────────────────────────┐
 * │ N=4          │ 2 solutions                              │
 * │ N=8          │ 92 solutions                             │
 * │ N=12         │ 14,200 solutions                         │
 * └──────────────┴──────────────────────────────────────────┘
 *
 * Time: O(N!) — N choices first row, N-1 second, etc.
 * Space: O(N) for sets + O(N) recursion
 * ============================================================
 */
public class NQueensVisualizer {

    // ==================== FIND ALL SOLUTIONS ====================
    /**
     * Find all valid N-Queens placements.
     *
     * INTERVIEW: Place queens row by row. For each row:
     * - Try each column
     * - Check if column, diagonal, anti-diagonal are free
     * - Place queen, recurse to next row
     * - Backtrack if stuck
     *
     * Optimization: Use HashSets for O(1) conflict checking.
     */
    public static List<List<Integer>> solveNQueens(int n) {
        List<List<Integer>> solutions = new ArrayList<>();
        Set<Integer> cols = new HashSet<>();      // Used columns
        Set<Integer> diag = new HashSet<>();      // Used diagonals (row-col)
        Set<Integer> antiDiag = new HashSet<>();   // Used anti-diagonals (row+col)
        int[] queens = new int[n]; // queens[row] = column

        backtrack(n, 0, queens, cols, diag, antiDiag, solutions);
        return solutions;
    }

    private static void backtrack(int n, int row, int[] queens,
                                   Set<Integer> cols, Set<Integer> diag, Set<Integer> antiDiag,
                                   List<List<Integer>> solutions) {
        if (row == n) {
            // Found valid placement!
            List<Integer> solution = new ArrayList<>();
            for (int q : queens) solution.add(q);
            solutions.add(solution);
            return;
        }

        for (int col = 0; col < n; col++) {
            int d = row - col;    // Diagonal identifier
            int ad = row + col;   // Anti-diagonal identifier

            if (cols.contains(col) || diag.contains(d) || antiDiag.contains(ad))
                continue; // Conflict → skip

            // Place queen
            queens[row] = col;
            cols.add(col);
            diag.add(d);
            antiDiag.add(ad);

            backtrack(n, row + 1, queens, cols, diag, antiDiag, solutions);

            // Backtrack (remove queen)
            cols.remove(col);
            diag.remove(d);
            antiDiag.remove(ad);
        }
    }

    // ==================== COUNT SOLUTIONS ONLY ====================
    /**
     * LeetCode 52: Just count solutions (faster, no list building).
     */
    public static int countSolutions(int n) {
        return countHelper(n, 0, new HashSet<>(), new HashSet<>(), new HashSet<>());
    }

    private static int countHelper(int n, int row, Set<Integer> cols,
                                    Set<Integer> diag, Set<Integer> antiDiag) {
        if (row == n) return 1;

        int count = 0;
        for (int col = 0; col < n; col++) {
            int d = row - col, ad = row + col;
            if (cols.contains(col) || diag.contains(d) || antiDiag.contains(ad)) continue;

            cols.add(col); diag.add(d); antiDiag.add(ad);
            count += countHelper(n, row + 1, cols, diag, antiDiag);
            cols.remove(col); diag.remove(d); antiDiag.remove(ad);
        }
        return count;
    }

    // ==================== CHECK IF VALID ====================
    public static boolean isValidPlacement(int[] queens) {
        int n = queens.length;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (queens[i] == queens[j]) return false; // Same column
                if (Math.abs(queens[i] - queens[j]) == Math.abs(i - j)) return false; // Same diagonal
            }
        }
        return true;
    }

    // ==================== VISUALIZATION ====================
    public static void visualize(List<Integer> solution) {
        int n = solution.size();
        System.out.println("  ┌" + "───┬".repeat(n - 1) + "───┐");
        for (int r = 0; r < n; r++) {
            System.out.print("  │");
            for (int c = 0; c < n; c++) {
                if (solution.get(r) == c) System.out.print(" ♛ │");
                else System.out.print((r + c) % 2 == 0 ? " · │" : "   │");
            }
            System.out.println();
            if (r < n - 1)
                System.out.println("  ├" + "───┼".repeat(n - 1) + "───┤");
        }
        System.out.println("  └" + "───┴".repeat(n - 1) + "───┘");
    }

    public static void visualizeCompact(List<Integer> solution) {
        int n = solution.size();
        for (int r = 0; r < n; r++) {
            System.out.print("  ");
            for (int c = 0; c < n; c++)
                System.out.print(solution.get(r) == c ? "Q " : ". ");
            System.out.println();
        }
    }

    // ==================== ATTACK VISUALIZATION ====================
    public static void showAttacks(int n, int queenRow, int queenCol) {
        System.out.printf("\n  Queen at (%d,%d) attacks:%n", queenRow, queenCol);
        for (int r = 0; r < n; r++) {
            System.out.print("  ");
            for (int c = 0; c < n; c++) {
                if (r == queenRow && c == queenCol) System.out.print("♛ ");
                else if (r == queenRow || c == queenCol ||
                         Math.abs(r - queenRow) == Math.abs(c - queenCol))
                    System.out.print("× ");
                else System.out.print("· ");
            }
            System.out.println();
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== N-Queens Visualizer (Backtracking) =====\n");

        // Show attack pattern
        System.out.println("--- Queen Attack Pattern (8×8 board) ---");
        showAttacks(8, 3, 3);

        // Solve N=4
        System.out.println("\n--- N=4: All Solutions ---");
        List<List<Integer>> solutions4 = solveNQueens(4);
        for (int i = 0; i < solutions4.size(); i++) {
            System.out.printf("\n  Solution %d: queens at columns %s%n", i + 1, solutions4.get(i));
            visualize(solutions4.get(i));
        }

        // Solve N=8
        System.out.println("\n--- N=8: First 3 solutions (of 92) ---");
        List<List<Integer>> solutions8 = solveNQueens(8);
        System.out.printf("  Total solutions: %d%n", solutions8.size());
        for (int i = 0; i < Math.min(3, solutions8.size()); i++) {
            System.out.printf("\n  Solution %d:%n", i + 1);
            visualizeCompact(solutions8.get(i));
        }

        // Count solutions for various N
        System.out.println("\n--- Solution Counts ---");
        for (int n = 1; n <= 12; n++) {
            long start = System.nanoTime();
            int count = countSolutions(n);
            long ms = (System.nanoTime() - start) / 1_000_000;
            System.out.printf("  N=%2d → %6d solutions (%d ms)%n", n, count, ms);
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Solve N-Queens  2. Show attack pattern  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  N: "); int n = Integer.parseInt(scanner.nextLine());
                    List<List<Integer>> sols = solveNQueens(n);
                    System.out.printf("  Found %d solutions%n", sols.size());
                    for (int i = 0; i < Math.min(sols.size(), 3); i++) {
                        System.out.printf("\n  Solution %d:%n", i+1);
                        if (n <= 10) visualize(sols.get(i));
                        else visualizeCompact(sols.get(i));
                    } break;
                case 2:
                    System.out.print("  Board size: "); int bs = Integer.parseInt(scanner.nextLine());
                    System.out.print("  Queen row: "); int qr = Integer.parseInt(scanner.nextLine());
                    System.out.print("  Queen col: "); int qc = Integer.parseInt(scanner.nextLine());
                    showAttacks(bs, qr, qc); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
