import java.util.*;

/**
 * ============================================================
 * ISLAND COUNTER TOOL — Graph DFS/BFS
 * ============================================================
 *
 * CONCEPT: LeetCode 200 — Number of Islands. Given a 2D grid
 * of '1' (land) and '0' (water), count connected components.
 *
 * APPROACH: Iterate grid. When we find '1', increment count
 * and DFS/BFS to mark all connected land as visited.
 *
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ DFS (recursive)      │ Simple, uses call stack          │
 * │ DFS (iterative)      │ Explicit stack, no overflow risk │
 * │ BFS                  │ Level-by-level, uses queue       │
 * │ Union-Find           │ Good for dynamic grids           │
 * └──────────────────────┴──────────────────────────────────┘
 * All: Time O(M*N), Space O(M*N) worst case
 *
 * VARIATIONS:
 * - Number of Islands (this)
 * - Max Area of Island (LeetCode 695)
 * - Number of Distinct Islands (shapes)
 * - Surrounded Regions (LeetCode 130)
 * - Number of Enclaves
 * ============================================================
 */
public class IslandCounter {

    private static final int[][] DIRS = {{0,1},{0,-1},{1,0},{-1,0}};

    // ==================== COUNT ISLANDS (DFS) ====================
    /**
     * Count islands using DFS flood fill.
     *
     * INTERVIEW: Classic grid DFS. Mark visited cells to avoid
     * revisiting. Each new '1' triggers a new DFS → new island.
     *
     * Time: O(M * N), Space: O(M * N) recursion stack worst case
     */
    public static int countIslandsDFS(char[][] grid) {
        if (grid.length == 0) return 0;
        int rows = grid.length, cols = grid[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int count = 0;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == '1' && !visited[r][c]) {
                    count++;
                    dfsFlood(grid, visited, r, c);
                }
            }
        }
        return count;
    }

    private static void dfsFlood(char[][] grid, boolean[][] visited, int r, int c) {
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length) return;
        if (grid[r][c] == '0' || visited[r][c]) return;

        visited[r][c] = true;
        for (int[] d : DIRS) dfsFlood(grid, visited, r + d[0], c + d[1]);
    }

    // ==================== COUNT ISLANDS (BFS) ====================
    /**
     * BFS approach — avoids stack overflow for large grids.
     */
    public static int countIslandsBFS(char[][] grid) {
        if (grid.length == 0) return 0;
        int rows = grid.length, cols = grid[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int count = 0;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == '1' && !visited[r][c]) {
                    count++;
                    bfsFlood(grid, visited, r, c);
                }
            }
        }
        return count;
    }

    private static void bfsFlood(char[][] grid, boolean[][] visited, int startR, int startC) {
        Queue<int[]> queue = new LinkedList<>();
        queue.offer(new int[]{startR, startC});
        visited[startR][startC] = true;

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRS) {
                int nr = cell[0] + d[0], nc = cell[1] + d[1];
                if (nr >= 0 && nr < grid.length && nc >= 0 && nc < grid[0].length
                    && grid[nr][nc] == '1' && !visited[nr][nc]) {
                    visited[nr][nc] = true;
                    queue.offer(new int[]{nr, nc});
                }
            }
        }
    }

    // ==================== MAX AREA OF ISLAND ====================
    /**
     * LeetCode 695: Find the island with the largest area.
     *
     * INTERVIEW: Same DFS but count cells instead of just marking.
     */
    public static int maxAreaOfIsland(char[][] grid) {
        int rows = grid.length, cols = grid[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int maxArea = 0;

        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                if (grid[r][c] == '1' && !visited[r][c])
                    maxArea = Math.max(maxArea, dfsArea(grid, visited, r, c));
        return maxArea;
    }

    private static int dfsArea(char[][] grid, boolean[][] visited, int r, int c) {
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length) return 0;
        if (grid[r][c] == '0' || visited[r][c]) return 0;

        visited[r][c] = true;
        int area = 1;
        for (int[] d : DIRS) area += dfsArea(grid, visited, r + d[0], c + d[1]);
        return area;
    }

    // ==================== ISLAND PERIMETER ====================
    /**
     * LeetCode 463: Calculate perimeter of island.
     *
     * INTERVIEW: Each land cell contributes 4 - 2*(shared edges).
     * Or count border edges directly.
     */
    public static int islandPerimeter(char[][] grid) {
        int perimeter = 0;
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[0].length; c++) {
                if (grid[r][c] == '1') {
                    perimeter += 4;
                    if (r > 0 && grid[r-1][c] == '1') perimeter -= 2;
                    if (c > 0 && grid[r][c-1] == '1') perimeter -= 2;
                }
            }
        }
        return perimeter;
    }

    // ==================== VISUALIZE GRID ====================
    public static void visualizeGrid(char[][] grid) {
        boolean[][] visited = new boolean[grid.length][grid[0].length];
        int[][] islandIds = new int[grid.length][grid[0].length];
        int islandCount = 0;

        for (int r = 0; r < grid.length; r++)
            for (int c = 0; c < grid[0].length; c++)
                if (grid[r][c] == '1' && !visited[r][c]) {
                    islandCount++;
                    markIsland(grid, visited, islandIds, r, c, islandCount);
                }

        System.out.println("\n  Grid Visualization:");
        System.out.print("    ");
        for (int c = 0; c < grid[0].length; c++) System.out.printf("%2d", c);
        System.out.println();
        for (int r = 0; r < grid.length; r++) {
            System.out.printf("  %2d ", r);
            for (int c = 0; c < grid[0].length; c++) {
                if (grid[r][c] == '1') System.out.printf(" %d", islandIds[r][c]);
                else System.out.print(" ~");
            }
            System.out.println();
        }
        System.out.printf("  Islands found: %d%n", islandCount);
    }

    private static void markIsland(char[][] grid, boolean[][] visited, int[][] ids, int r, int c, int id) {
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length) return;
        if (grid[r][c] == '0' || visited[r][c]) return;
        visited[r][c] = true;
        ids[r][c] = id;
        for (int[] d : DIRS) markIsland(grid, visited, ids, r + d[0], c + d[1], id);
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Island Counter Tool (Graph DFS/BFS) =====\n");

        char[][] grid1 = {
            {'1','1','0','0','0'},
            {'1','1','0','0','0'},
            {'0','0','1','0','0'},
            {'0','0','0','1','1'}
        };

        System.out.println("--- Grid 1 ---");
        visualizeGrid(grid1);
        System.out.println("  Count (DFS): " + countIslandsDFS(copyGrid(grid1)));
        System.out.println("  Count (BFS): " + countIslandsBFS(copyGrid(grid1)));
        System.out.println("  Max area: " + maxAreaOfIsland(copyGrid(grid1)));
        System.out.println("  Perimeter: " + islandPerimeter(grid1));

        char[][] grid2 = {
            {'1','1','1','1','0'},
            {'1','1','0','1','0'},
            {'1','1','0','0','0'},
            {'0','0','0','0','0'}
        };

        System.out.println("\n--- Grid 2 (single large island) ---");
        visualizeGrid(grid2);
        System.out.println("  Count: " + countIslandsDFS(copyGrid(grid2)));
        System.out.println("  Max area: " + maxAreaOfIsland(copyGrid(grid2)));
        System.out.println("  Perimeter: " + islandPerimeter(grid2));

        char[][] grid3 = {
            {'1','0','1','0','1'},
            {'0','1','0','1','0'},
            {'1','0','1','0','1'},
            {'0','1','0','1','0'}
        };

        System.out.println("\n--- Grid 3 (checkerboard) ---");
        visualizeGrid(grid3);
        System.out.println("  Count: " + countIslandsDFS(copyGrid(grid3)));

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Create custom grid  2. Random grid  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Rows: "); int rows = Integer.parseInt(scanner.nextLine());
                    System.out.print("  Cols: "); int cols = Integer.parseInt(scanner.nextLine());
                    char[][] custom = new char[rows][cols];
                    System.out.println("  Enter grid (1=land, 0=water, row by row):");
                    for (int r = 0; r < rows; r++) {
                        String line = scanner.nextLine().replaceAll("\\s+", "");
                        for (int j = 0; j < cols && j < line.length(); j++)
                            custom[r][j] = line.charAt(j);
                    }
                    visualizeGrid(custom);
                    System.out.println("  Islands: " + countIslandsDFS(copyGrid(custom)));
                    System.out.println("  Max area: " + maxAreaOfIsland(copyGrid(custom)));
                    break;
                case 2:
                    System.out.print("  Size (N for NxN): "); int n = Integer.parseInt(scanner.nextLine());
                    char[][] rg = new char[n][n];
                    Random rand = new Random();
                    for (int r = 0; r < n; r++)
                        for (int j = 0; j < n; j++)
                            rg[r][j] = rand.nextDouble() < 0.4 ? '1' : '0';
                    visualizeGrid(rg);
                    System.out.println("  Islands: " + countIslandsDFS(copyGrid(rg)));
                    break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }

    private static char[][] copyGrid(char[][] grid) {
        char[][] copy = new char[grid.length][];
        for (int i = 0; i < grid.length; i++) copy[i] = grid[i].clone();
        return copy;
    }
}
