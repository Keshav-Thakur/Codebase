import java.util.*;

/**
 * ============================================================
 * MATRIX CHAIN MULTIPLICATION — Dynamic Programming
 * ============================================================
 *
 * CONCEPT: Given N matrices, find the optimal way to
 * parenthesize their multiplication to minimize total operations.
 *
 * KEY INSIGHT:
 * Matrix A(p×q) * B(q×r) costs p*q*r operations.
 * Order of multiplication matters!
 *
 * Example: A(10×30) * B(30×5) * C(5×60)
 *   (AB)C = 10*30*5 + 10*5*60 = 1500 + 3000 = 4500
 *   A(BC) = 30*5*60 + 10*30*60 = 9000 + 18000 = 27000
 *   → 6x difference!
 *
 * DP RECURRENCE:
 *   dp[i][j] = min cost to multiply matrices i..j
 *   dp[i][j] = min over k of:
 *     dp[i][k] + dp[k+1][j] + dims[i]*dims[k+1]*dims[j+1]
 *
 * INTERVIEW: Classic interval DP pattern.
 * Time: O(N³), Space: O(N²)
 * ============================================================
 */
public class MatrixChainMultiplication {

    // ==================== MCM BASIC ====================
    /**
     * dims[i] = rows of matrix i, dims[i+1] = cols of matrix i
     * So matrix i has dimensions dims[i] × dims[i+1]
     * n matrices → dims array has n+1 elements.
     *
     * INTERVIEW: Interval DP. Fill diagonally by chain length.
     *
     * Time: O(N³), Space: O(N²)
     */
    public static int mcm(int[] dims) {
        int n = dims.length - 1; // Number of matrices
        int[][] dp = new int[n][n];

        // len = chain length (2 to n)
        for (int len = 2; len <= n; len++) {
            for (int i = 0; i <= n - len; i++) {
                int j = i + len - 1;
                dp[i][j] = Integer.MAX_VALUE;

                for (int k = i; k < j; k++) {
                    int cost = dp[i][k] + dp[k + 1][j]
                             + dims[i] * dims[k + 1] * dims[j + 1];
                    dp[i][j] = Math.min(dp[i][j], cost);
                }
            }
        }
        return dp[0][n - 1];
    }

    // ==================== MCM WITH PARENTHESIZATION ====================
    /**
     * Track split points to reconstruct optimal parenthesization.
     */
    public static String mcmWithParens(int[] dims) {
        int n = dims.length - 1;
        int[][] dp = new int[n][n];
        int[][] split = new int[n][n];

        for (int len = 2; len <= n; len++) {
            for (int i = 0; i <= n - len; i++) {
                int j = i + len - 1;
                dp[i][j] = Integer.MAX_VALUE;
                for (int k = i; k < j; k++) {
                    int cost = dp[i][k] + dp[k + 1][j] + dims[i] * dims[k + 1] * dims[j + 1];
                    if (cost < dp[i][j]) {
                        dp[i][j] = cost;
                        split[i][j] = k;
                    }
                }
            }
        }

        return buildParens(split, 0, n - 1);
    }

    private static String buildParens(int[][] split, int i, int j) {
        if (i == j) return "M" + (i + 1);
        return "(" + buildParens(split, i, split[i][j])
                 + " × " + buildParens(split, split[i][j] + 1, j) + ")";
    }

    // ==================== RECURSIVE WITH MEMOIZATION ====================
    /**
     * Top-down approach for comparison.
     * Sometimes more intuitive in interviews.
     */
    public static int mcmMemo(int[] dims) {
        int n = dims.length - 1;
        int[][] memo = new int[n][n];
        for (int[] row : memo) Arrays.fill(row, -1);
        return solve(dims, 0, n - 1, memo);
    }

    private static int solve(int[] dims, int i, int j, int[][] memo) {
        if (i == j) return 0;
        if (memo[i][j] != -1) return memo[i][j];

        int min = Integer.MAX_VALUE;
        for (int k = i; k < j; k++) {
            int cost = solve(dims, i, k, memo) + solve(dims, k + 1, j, memo)
                     + dims[i] * dims[k + 1] * dims[j + 1];
            min = Math.min(min, cost);
        }
        return memo[i][j] = min;
    }

    // ==================== BURST BALLOONS STYLE (related) ====================
    /**
     * Minimum score triangulation of polygon (LC 1039).
     * Same interval DP pattern as MCM.
     *
     * dp[i][j] = min score to triangulate polygon vertices i..j
     * dp[i][j] = min over k of:
     *   dp[i][k] + dp[k][j] + values[i]*values[k]*values[j]
     */
    public static int minScoreTriangulation(int[] values) {
        int n = values.length;
        int[][] dp = new int[n][n];

        for (int len = 3; len <= n; len++) {
            for (int i = 0; i <= n - len; i++) {
                int j = i + len - 1;
                dp[i][j] = Integer.MAX_VALUE;
                for (int k = i + 1; k < j; k++) {
                    dp[i][j] = Math.min(dp[i][j],
                        dp[i][k] + dp[k][j] + values[i] * values[k] * values[j]);
                }
            }
        }
        return dp[0][n - 1];
    }

    // ==================== VISUALIZATION ====================
    public static void visualize(int[] dims) {
        int n = dims.length - 1;
        System.out.println("\n  Matrices:");
        for (int i = 0; i < n; i++)
            System.out.printf("    M%d: %d × %d%n", i + 1, dims[i], dims[i + 1]);

        // Build DP and split tables
        int[][] dp = new int[n][n];
        int[][] split = new int[n][n];
        for (int len = 2; len <= n; len++) {
            for (int i = 0; i <= n - len; i++) {
                int j = i + len - 1;
                dp[i][j] = Integer.MAX_VALUE;
                for (int k = i; k < j; k++) {
                    int cost = dp[i][k] + dp[k + 1][j] + dims[i] * dims[k + 1] * dims[j + 1];
                    if (cost < dp[i][j]) { dp[i][j] = cost; split[i][j] = k; }
                }
            }
        }

        // Print DP table
        System.out.println("  DP Table (dp[i][j] = min ops for M_i..M_j):");
        System.out.print("       ");
        for (int j = 0; j < n; j++) System.out.printf("%7s", "M" + (j + 1));
        System.out.println();
        for (int i = 0; i < n; i++) {
            System.out.printf("  M%-2d  ", i + 1);
            for (int j = 0; j < n; j++) {
                if (j < i) System.out.print("      ·");
                else System.out.printf("%7d", dp[i][j]);
            }
            System.out.println();
        }

        System.out.printf("  Min operations: %d%n", dp[0][n - 1]);
        System.out.printf("  Optimal order:  %s%n", buildParens(split, 0, n - 1));
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Matrix Chain Multiplication (DP) =====\n");

        // Classic example
        System.out.println("--- Example 1 ---");
        visualize(new int[]{10, 30, 5, 60});

        System.out.println("\n--- Example 2 ---");
        visualize(new int[]{40, 20, 30, 10, 30});

        System.out.println("\n--- Example 3 ---");
        visualize(new int[]{1, 2, 3, 4, 3});

        // Compare approaches
        System.out.println("\n--- Approach Comparison ---");
        int[] dims = {10, 30, 5, 60};
        System.out.println("  Bottom-up: " + mcm(dims));
        System.out.println("  Top-down:  " + mcmMemo(dims));
        System.out.println("  Parens:    " + mcmWithParens(dims));

        // Polygon triangulation
        System.out.println("\n--- Polygon Triangulation (LC 1039) ---");
        System.out.println("  [1,2,3]:   " + minScoreTriangulation(new int[]{1, 2, 3}));
        System.out.println("  [3,7,4,5]: " + minScoreTriangulation(new int[]{3, 7, 4, 5}));
        System.out.println("  [1,3,1,4,1,5]: " + minScoreTriangulation(new int[]{1, 3, 1, 4, 1, 5}));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. MCM analysis  2. Triangulation  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  # matrices: "); int nm = scanner.nextInt();
                    int[] d = new int[nm + 1];
                    System.out.print("  Dimensions (" + (nm + 1) + " values): ");
                    for (int i = 0; i <= nm; i++) d[i] = scanner.nextInt();
                    visualize(d); break;
                case 2:
                    System.out.print("  Polygon values (space-separated): ");
                    scanner.nextLine();
                    int[] v = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.println("  Min score: " + minScoreTriangulation(v)); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
