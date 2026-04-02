/*
 * PROBLEM: Number of Islands (LeetCode #200) — Medium
 * Given an m×n 2D grid of '1's (land) and '0's (water),
 * return the number of islands. An island is surrounded by water
 * and formed by connecting adjacent '1's horizontally or vertically.
 *
 * BRUTE FORCE:
 *   For every cell, run a full BFS/DFS to check if it belongs to a
 *   previously counted island. Without marking visited cells, you'd
 *   recount the same island multiple times. Not practical.
 *
 * OPTIMAL APPROACH — DFS Flood Fill:
 *   1. Scan grid left-to-right, top-to-bottom.
 *   2. When you hit a '1', increment island count.
 *   3. Run DFS from that cell — mark every connected '1' as '0' (sink it).
 *   4. Continue scanning. Already-sunk cells won't trigger new counts.
 *
 *   Why mark as '0' instead of separate visited array?
 *     → Saves O(M×N) space. Modifying input is acceptable when told
 *       "you may modify the grid" or in interviews (always ask first).
 *
 *   Time:  O(M × N) — each cell visited at most twice (scan + DFS)
 *   Space: O(M × N) worst-case recursion depth (all land, single snake)
 *
 * DRY RUN:
 *   grid = [['1','1','0','0'],
 *           ['1','1','0','0'],
 *           ['0','0','1','0'],
 *           ['0','0','0','1']]
 *
 *   (0,0)='1' → count=1, DFS sinks (0,0),(0,1),(1,0),(1,1)
 *   (0,1)='0' skip, (0,2)='0' skip, (0,3)='0' skip
 *   (1,0)='0' skip (already sunk), ...
 *   (2,2)='1' → count=2, DFS sinks (2,2)
 *   (3,3)='1' → count=3, DFS sinks (3,3)
 *   Result: 3 ✓
 *
 * EDGE CASES:
 *   - All water → 0
 *   - All land → 1 (single island)
 *   - Single cell ['1'] → 1
 *   - Single cell ['0'] → 0
 *   - Grid is one row or one column
 *
 * INTERVIEW TIPS:
 *   - Ask "Can I modify the input grid?" If yes, sink in-place. If no, use visited[][].
 *   - BFS also works (use queue) — mention both, pick one.
 *   - Union-Find is a third approach — great to mention for follow-ups.
 *   - For very large grids, iterative BFS avoids stack overflow risk of DFS.
 */

public class NumberOfIslands {

    // WHY: 4-directional movement — right, left, down, up
    private static final int[][] DIRS = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

    public static int numIslands(char[][] grid) {
        // WHY: edge case — null or empty grid has no islands
        if (grid == null || grid.length == 0) return 0;

        int rows = grid.length, cols = grid[0].length;
        int count = 0;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == '1') {
                    count++;
                    // WHY: sink entire island so we don't count it again
                    dfs(grid, r, c, rows, cols);
                }
            }
        }
        return count;
    }

    private static void dfs(char[][] grid, int r, int c, int rows, int cols) {
        // WHY: boundary check + water check = base case for recursion
        if (r < 0 || r >= rows || c < 0 || c >= cols || grid[r][c] == '0') return;

        // WHY: mark current cell as visited by sinking it (avoid separate visited array)
        grid[r][c] = '0';

        // INTERVIEW TIP: Explore all 4 directions — using DIRS array is cleaner
        for (int[] d : DIRS) {
            dfs(grid, r + d[0], c + d[1], rows, cols);
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Multiple islands
        char[][] g1 = {
            {'1','1','0','0','0'},
            {'1','1','0','0','0'},
            {'0','0','1','0','0'},
            {'0','0','0','1','1'}
        };
        System.out.println("Test 1 (expect 3): " + numIslands(g1));

        // Test 2: Single island
        char[][] g2 = {
            {'1','1','1'},
            {'0','1','0'},
            {'1','1','1'}
        };
        System.out.println("Test 2 (expect 1): " + numIslands(g2));

        // Test 3: All water
        char[][] g3 = {
            {'0','0','0'},
            {'0','0','0'}
        };
        System.out.println("Test 3 (expect 0): " + numIslands(g3));

        // Test 4: All land
        char[][] g4 = {
            {'1','1'},
            {'1','1'}
        };
        System.out.println("Test 4 (expect 1): " + numIslands(g4));

        // Test 5: Single cell
        char[][] g5 = {{'1'}};
        System.out.println("Test 5 (expect 1): " + numIslands(g5));

        // Test 6: Diagonal doesn't connect
        char[][] g6 = {
            {'1','0'},
            {'0','1'}
        };
        System.out.println("Test 6 (expect 2): " + numIslands(g6));
    }
}
