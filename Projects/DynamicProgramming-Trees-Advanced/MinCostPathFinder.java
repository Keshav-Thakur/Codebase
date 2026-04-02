import java.util.*;

/**
 * ============================================================
 * MINIMUM COST PATH FINDER — Dynamic Programming
 * ============================================================
 *
 * CONCEPT: Find minimum cost path in weighted grids.
 * Extends basic grid DP with multiple directions and constraints.
 *
 * VARIANTS:
 * ┌───────────────────────┬──────────────────────────────────┐
 * │ Right + Down only     │ Simple DP O(M*N)                 │
 * │ All 4 directions      │ Dijkstra O(M*N*log(M*N))        │
 * │ Triangle (LC 120)     │ Top-down or bottom-up DP         │
 * │ Falling path (LC 931) │ Min falling path in matrix       │
 * │ Paint houses (LC 256) │ Min cost coloring with constraint│
 * └───────────────────────┴──────────────────────────────────┘
 *
 * INTERVIEW TIP: When movement is only right/down, use DP.
 * When all directions allowed, use Dijkstra (shortest path).
 * ============================================================
 */
public class MinCostPathFinder {

    // ==================== MIN COST RIGHT+DOWN (LC 64 variant) ====================
    /**
     * dp[i][j] = min cost to reach (i,j) from (0,0)
     * Can only move right or down.
     *
     * Time: O(M*N), Space: O(N)
     */
    public static int minCostRightDown(int[][] grid) {
        int m = grid.length, n = grid[0].length;
        int[] dp = new int[n];
        dp[0] = grid[0][0];
        for (int j = 1; j < n; j++) dp[j] = dp[j - 1] + grid[0][j];

        for (int i = 1; i < m; i++) {
            dp[0] += grid[i][0];
            for (int j = 1; j < n; j++)
                dp[j] = grid[i][j] + Math.min(dp[j], dp[j - 1]);
        }
        return dp[n - 1];
    }

    // ==================== MIN COST ALL DIRECTIONS (Dijkstra) ====================
    /**
     * When you can move in all 4 directions, DP doesn't work
     * because there are cycles. Use Dijkstra instead.
     *
     * INTERVIEW: This is a classic graph shortest path on a grid.
     * Time: O(M*N*log(M*N)), Space: O(M*N)
     */
    public static int minCostAllDirections(int[][] grid) {
        int m = grid.length, n = grid[0].length;
        int[][] dist = new int[m][n];
        for (int[] row : dist) Arrays.fill(row, Integer.MAX_VALUE);
        dist[0][0] = grid[0][0];

        // {cost, row, col}
        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));
        pq.offer(new int[]{grid[0][0], 0, 0});
        int[][] dirs = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

        while (!pq.isEmpty()) {
            int[] curr = pq.poll();
            int cost = curr[0], r = curr[1], c = curr[2];
            if (r == m - 1 && c == n - 1) return cost;
            if (cost > dist[r][c]) continue;

            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                if (nr >= 0 && nr < m && nc >= 0 && nc < n) {
                    int newCost = cost + grid[nr][nc];
                    if (newCost < dist[nr][nc]) {
                        dist[nr][nc] = newCost;
                        pq.offer(new int[]{newCost, nr, nc});
                    }
                }
            }
        }
        return dist[m - 1][n - 1];
    }

    // ==================== TRIANGLE (LC 120) ====================
    /**
     * Minimum path sum in triangle from top to bottom.
     *
     * INTERVIEW: Bottom-up DP is cleaner.
     * dp[j] = min(dp[j], dp[j+1]) + triangle[i][j]
     *
     * Time: O(N²), Space: O(N)
     */
    public static int minimumTriangle(List<List<Integer>> triangle) {
        int n = triangle.size();
        int[] dp = new int[n];
        for (int j = 0; j < n; j++) dp[j] = triangle.get(n - 1).get(j);

        for (int i = n - 2; i >= 0; i--) {
            for (int j = 0; j <= i; j++) {
                dp[j] = triangle.get(i).get(j) + Math.min(dp[j], dp[j + 1]);
            }
        }
        return dp[0];
    }

    // ==================== FALLING PATH SUM (LC 931) ====================
    /**
     * Min sum of falling path through matrix.
     * From row i, can go to (i+1, j-1), (i+1, j), (i+1, j+1).
     *
     * Time: O(M*N), Space: O(N)
     */
    public static int minFallingPathSum(int[][] matrix) {
        int n = matrix.length;
        int[] dp = matrix[0].clone();

        for (int i = 1; i < n; i++) {
            int[] newDp = new int[n];
            for (int j = 0; j < n; j++) {
                int best = dp[j];
                if (j > 0) best = Math.min(best, dp[j - 1]);
                if (j < n - 1) best = Math.min(best, dp[j + 1]);
                newDp[j] = matrix[i][j] + best;
            }
            dp = newDp;
        }
        int min = dp[0];
        for (int v : dp) min = Math.min(min, v);
        return min;
    }

    // ==================== PAINT HOUSES (LC 256) ====================
    /**
     * Paint n houses with 3 colors. No two adjacent same color.
     * costs[i][j] = cost to paint house i with color j.
     *
     * dp[j] = min cost to paint up to current house with color j.
     *
     * INTERVIEW: Track min and second-min for O(NK) time.
     * Time: O(N*K), Space: O(K) where K = # colors
     */
    public static int paintHouses(int[][] costs) {
        if (costs.length == 0) return 0;
        int[] dp = costs[0].clone();

        for (int i = 1; i < costs.length; i++) {
            int[] newDp = new int[3];
            newDp[0] = costs[i][0] + Math.min(dp[1], dp[2]);
            newDp[1] = costs[i][1] + Math.min(dp[0], dp[2]);
            newDp[2] = costs[i][2] + Math.min(dp[0], dp[1]);
            dp = newDp;
        }
        return Math.min(dp[0], Math.min(dp[1], dp[2]));
    }

    // ==================== PATH RECONSTRUCTION ====================
    public static List<int[]> reconstructPath(int[][] grid) {
        int m = grid.length, n = grid[0].length;
        int[][] dp = new int[m][n];
        dp[0][0] = grid[0][0];
        for (int j = 1; j < n; j++) dp[0][j] = dp[0][j - 1] + grid[0][j];
        for (int i = 1; i < m; i++) dp[i][0] = dp[i - 1][0] + grid[i][0];
        for (int i = 1; i < m; i++)
            for (int j = 1; j < n; j++)
                dp[i][j] = grid[i][j] + Math.min(dp[i - 1][j], dp[i][j - 1]);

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

    // ==================== VISUALIZATION ====================
    public static void visualize(int[][] grid) {
        System.out.println("\n  Grid:");
        for (int[] row : grid) {
            System.out.print("    ");
            for (int v : row) System.out.printf("%4d", v);
            System.out.println();
        }

        List<int[]> path = reconstructPath(grid);
        Set<String> ps = new HashSet<>();
        for (int[] p : path) ps.add(p[0] + "," + p[1]);

        System.out.println("  Min cost (R+D): " + minCostRightDown(grid));
        System.out.println("  Min cost (all): " + minCostAllDirections(grid));
        System.out.println("  Optimal path (R+D):");
        for (int[] p : path)
            System.out.printf("    (%d,%d)=%d%n", p[0], p[1], grid[p[0]][p[1]]);
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Min Cost Path Finder (DP) =====\n");

        // Basic grid
        System.out.println("--- Grid Path ---");
        visualize(new int[][]{{1,3,1},{1,5,1},{4,2,1}});
        visualize(new int[][]{{1,2,5},{3,2,1}});

        // Triangle
        System.out.println("\n--- Triangle ---");
        List<List<Integer>> tri = Arrays.asList(
            Arrays.asList(2),
            Arrays.asList(3, 4),
            Arrays.asList(6, 5, 7),
            Arrays.asList(4, 1, 8, 3)
        );
        System.out.println("  Triangle:");
        for (List<Integer> row : tri) {
            System.out.print("    ");
            for (int v : row) System.out.printf("%3d", v);
            System.out.println();
        }
        System.out.println("  Min path sum: " + minimumTriangle(tri));

        // Falling path
        System.out.println("\n--- Falling Path Sum ---");
        int[][] fall = {{2,1,3},{6,5,4},{7,8,9}};
        System.out.println("  Min falling path: " + minFallingPathSum(fall));

        // Paint houses
        System.out.println("\n--- Paint Houses ---");
        int[][] costs = {{17,2,17},{16,16,5},{14,3,19}};
        System.out.println("  Min paint cost: " + paintHouses(costs) + " (colors: R=0,G=1,B=2)");

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Grid path  2. Triangle  3. Falling path  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  Rows: "); int r = scanner.nextInt();
                    System.out.print("  Cols: "); int cl = scanner.nextInt();
                    int[][] g = new int[r][cl];
                    System.out.println("  Enter grid:");
                    for (int i = 0; i < r; i++)
                        for (int j = 0; j < cl; j++) g[i][j] = scanner.nextInt();
                    visualize(g); break;
                case 2:
                    System.out.print("  # rows: "); int tr = scanner.nextInt();
                    List<List<Integer>> t = new ArrayList<>();
                    for (int i = 0; i < tr; i++) {
                        List<Integer> row = new ArrayList<>();
                        System.out.printf("  Row %d (%d values): ", i, i + 1);
                        for (int j = 0; j <= i; j++) row.add(scanner.nextInt());
                        t.add(row);
                    }
                    System.out.println("  Min: " + minimumTriangle(t)); break;
                case 3:
                    System.out.print("  Size N: "); int fn = scanner.nextInt();
                    int[][] fm = new int[fn][fn];
                    System.out.println("  Enter matrix:");
                    for (int i = 0; i < fn; i++)
                        for (int j = 0; j < fn; j++) fm[i][j] = scanner.nextInt();
                    System.out.println("  Min: " + minFallingPathSum(fm)); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
