import java.util.*;

/**
 * ============================================================
 * GRID PATH OPTIMIZER — DP + Matrix
 * ============================================================
 *
 * CONCEPT: Find optimal paths in grids. Classic DP on matrices.
 *
 * PROBLEMS COVERED:
 * ┌──────────────────────┬──────────┬─────────────────────────┐
 * │ Problem              │ LC #     │ Key Idea                │
 * ├──────────────────────┼──────────┼─────────────────────────┤
 * │ Unique Paths         │ 62       │ Count paths → DP        │
 * │ Unique Paths II      │ 63       │ With obstacles          │
 * │ Min Path Sum         │ 64       │ Min cost top-left→bot-R │
 * │ Maximal Square       │ 221      │ Largest 1-square in 0/1 │
 * │ Dungeon Game         │ 174      │ Min HP, bottom-up       │
 * └──────────────────────┴──────────┴─────────────────────────┘
 *
 * PATTERN: dp[i][j] depends on dp[i-1][j] and dp[i][j-1]
 * (or dp[i+1][j] and dp[i][j+1] for bottom-up problems)
 *
 * Time: O(M*N), Space: O(M*N) → often optimizable to O(N)
 * ============================================================
 */
public class GridPathOptimizer {

    // ==================== UNIQUE PATHS (LC 62) ====================
    /**
     * Count paths from (0,0) to (m-1,n-1), moving only right or down.
     *
     * dp[i][j] = dp[i-1][j] + dp[i][j-1]
     * Also: C(m+n-2, m-1) combinatorial formula.
     *
     * INTERVIEW: Math solution is O(min(m,n)), DP is O(m*n).
     * Time: O(M*N), Space: O(N)
     */
    public static int uniquePaths(int m, int n) {
        int[] dp = new int[n];
        Arrays.fill(dp, 1);

        for (int i = 1; i < m; i++)
            for (int j = 1; j < n; j++)
                dp[j] += dp[j - 1];

        return dp[n - 1];
    }

    /**
     * Combinatorial: C(m+n-2, m-1) = (m+n-2)! / ((m-1)! * (n-1)!)
     */
    public static long uniquePathsMath(int m, int n) {
        long result = 1;
        for (int i = 1; i < m; i++)
            result = result * (n - 1 + i) / i;
        return result;
    }

    // ==================== UNIQUE PATHS WITH OBSTACLES (LC 63) ====================
    /**
     * grid[i][j] = 1 means obstacle.
     * dp[i][j] = 0 if obstacle, else dp[i-1][j] + dp[i][j-1]
     *
     * Time: O(M*N), Space: O(N)
     */
    public static int uniquePathsWithObstacles(int[][] grid) {
        int m = grid.length, n = grid[0].length;
        if (grid[0][0] == 1 || grid[m - 1][n - 1] == 1) return 0;

        int[] dp = new int[n];
        dp[0] = 1;

        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                if (grid[i][j] == 1) {
                    dp[j] = 0;
                } else if (j > 0) {
                    dp[j] += dp[j - 1];
                }
            }
        }
        return dp[n - 1];
    }

    // ==================== MINIMUM PATH SUM (LC 64) ====================
    /**
     * Find path from top-left to bottom-right with minimum sum.
     * dp[i][j] = grid[i][j] + min(dp[i-1][j], dp[i][j-1])
     *
     * Time: O(M*N), Space: O(N)
     */
    public static int minPathSum(int[][] grid) {
        int m = grid.length, n = grid[0].length;
        int[] dp = new int[n];
        dp[0] = grid[0][0];

        // First row
        for (int j = 1; j < n; j++)
            dp[j] = dp[j - 1] + grid[0][j];

        for (int i = 1; i < m; i++) {
            dp[0] += grid[i][0];
            for (int j = 1; j < n; j++) {
                dp[j] = grid[i][j] + Math.min(dp[j], dp[j - 1]);
            }
        }
        return dp[n - 1];
    }

    /**
     * Min path sum with path reconstruction.
     */
    public static List<int[]> minPathSumWithPath(int[][] grid) {
        int m = grid.length, n = grid[0].length;
        int[][] dp = new int[m][n];
        dp[0][0] = grid[0][0];

        for (int j = 1; j < n; j++) dp[0][j] = dp[0][j - 1] + grid[0][j];
        for (int i = 1; i < m; i++) dp[i][0] = dp[i - 1][0] + grid[i][0];

        for (int i = 1; i < m; i++)
            for (int j = 1; j < n; j++)
                dp[i][j] = grid[i][j] + Math.min(dp[i - 1][j], dp[i][j - 1]);

        // Backtrack
        LinkedList<int[]> path = new LinkedList<>();
        int i = m - 1, j = n - 1;
        path.addFirst(new int[]{i, j});
        while (i > 0 || j > 0) {
            if (i == 0) j--;
            else if (j == 0) i--;
            else if (dp[i - 1][j] < dp[i][j - 1]) i--;
            else j--;
            path.addFirst(new int[]{i, j});
        }
        return path;
    }

    // ==================== MAXIMAL SQUARE (LC 221) ====================
    /**
     * Find largest square of 1s in a binary matrix.
     *
     * dp[i][j] = side length of largest square with bottom-right at (i,j)
     * dp[i][j] = min(dp[i-1][j], dp[i][j-1], dp[i-1][j-1]) + 1
     *
     * INTERVIEW: The min() of three neighbors is the key insight.
     *
     * Time: O(M*N), Space: O(N)
     */
    public static int maximalSquare(char[][] matrix) {
        int m = matrix.length, n = matrix[0].length;
        int[] dp = new int[n + 1];
        int maxSide = 0, prev = 0;

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                int temp = dp[j];
                if (matrix[i - 1][j - 1] == '1') {
                    dp[j] = Math.min(Math.min(dp[j - 1], dp[j]), prev) + 1;
                    maxSide = Math.max(maxSide, dp[j]);
                } else {
                    dp[j] = 0;
                }
                prev = temp;
            }
        }
        return maxSide * maxSide;
    }

    // ==================== DUNGEON GAME (LC 174) ====================
    /**
     * Find minimum initial HP to reach bottom-right (HP >= 1 always).
     *
     * INTERVIEW: Must solve BOTTOM-UP (right-to-left, bottom-to-top).
     * Top-down doesn't work because min HP depends on the rest of path.
     *
     * dp[i][j] = min HP needed at (i,j) to reach end
     * Time: O(M*N), Space: O(N)
     */
    public static int dungeonGame(int[][] dungeon) {
        int m = dungeon.length, n = dungeon[0].length;
        int[] dp = new int[n + 1];
        Arrays.fill(dp, Integer.MAX_VALUE);
        dp[n - 1] = 1;

        for (int i = m - 1; i >= 0; i--) {
            for (int j = n - 1; j >= 0; j--) {
                int minNext = Math.min(dp[j], j + 1 < n ? dp[j + 1] : Integer.MAX_VALUE);
                dp[j] = Math.max(1, minNext - dungeon[i][j]);
            }
            if (i > 0) dp[n] = Integer.MAX_VALUE; // Reset guard
        }
        return dp[0];
    }

    // ==================== VISUALIZATION ====================
    public static void visualizeGrid(int[][] grid) {
        int m = grid.length, n = grid[0].length;
        System.out.println("\n  Grid:");
        for (int[] row : grid) {
            System.out.print("    ");
            for (int v : row) System.out.printf("%3d", v);
            System.out.println();
        }

        System.out.println("  Unique paths: " + uniquePaths(m, n));
        System.out.println("  Min path sum: " + minPathSum(grid));

        List<int[]> path = minPathSumWithPath(grid);
        Set<String> pathSet = new HashSet<>();
        for (int[] p : path) pathSet.add(p[0] + "," + p[1]);

        System.out.println("  Min path:");
        for (int i = 0; i < m; i++) {
            System.out.print("    ");
            for (int j = 0; j < n; j++) {
                if (pathSet.contains(i + "," + j))
                    System.out.printf("[%d]", grid[i][j]);
                else
                    System.out.printf(" %d ", grid[i][j]);
            }
            System.out.println();
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Grid Path Optimizer (DP) =====\n");

        // Unique paths
        System.out.println("--- Unique Paths ---");
        System.out.println("  3x7 grid: " + uniquePaths(3, 7) + " paths");
        System.out.println("  3x7 math: " + uniquePathsMath(3, 7) + " paths");

        // With obstacles
        System.out.println("\n--- Unique Paths with Obstacles ---");
        int[][] obs = {{0,0,0},{0,1,0},{0,0,0}};
        System.out.println("  Paths: " + uniquePathsWithObstacles(obs));

        // Min path sum
        System.out.println("\n--- Min Path Sum ---");
        visualizeGrid(new int[][]{{1,3,1},{1,5,1},{4,2,1}});
        visualizeGrid(new int[][]{{1,2,3},{4,5,6}});

        // Maximal square
        System.out.println("\n--- Maximal Square ---");
        char[][] matrix = {
            {'1','0','1','0','0'},
            {'1','0','1','1','1'},
            {'1','1','1','1','1'},
            {'1','0','0','1','0'}
        };
        System.out.println("  Max square area: " + maximalSquare(matrix));

        // Dungeon
        System.out.println("\n--- Dungeon Game ---");
        int[][] dungeon = {{-2,-3,3},{-5,-10,1},{10,30,-5}};
        System.out.println("  Min initial HP: " + dungeonGame(dungeon));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Unique paths  2. Min path sum  3. Dungeon  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  Rows: "); int r = scanner.nextInt();
                    System.out.print("  Cols: "); int cl = scanner.nextInt();
                    System.out.println("  Paths: " + uniquePaths(r, cl)); break;
                case 2:
                    System.out.print("  Rows: "); int mr = scanner.nextInt();
                    System.out.print("  Cols: "); int mc = scanner.nextInt();
                    int[][] g = new int[mr][mc];
                    System.out.println("  Enter grid values:");
                    for (int i = 0; i < mr; i++)
                        for (int j = 0; j < mc; j++) g[i][j] = scanner.nextInt();
                    visualizeGrid(g); break;
                case 3:
                    System.out.print("  Rows: "); int dr = scanner.nextInt();
                    System.out.print("  Cols: "); int dc = scanner.nextInt();
                    int[][] d = new int[dr][dc];
                    System.out.println("  Enter dungeon values:");
                    for (int i = 0; i < dr; i++)
                        for (int j = 0; j < dc; j++) d[i][j] = scanner.nextInt();
                    System.out.println("  Min HP: " + dungeonGame(d)); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
