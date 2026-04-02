/*
 * PROBLEM: Pacific Atlantic Water Flow (LeetCode #417) — Medium
 * Given an m×n matrix of heights, water can flow to neighboring cells
 * (up/down/left/right) with height ≤ current cell. Pacific ocean touches
 * top and left edges. Atlantic ocean touches bottom and right edges.
 * Return all cells where water can flow to BOTH oceans.
 *
 * BRUTE FORCE:
 *   For each cell, run DFS/BFS to check if it can reach Pacific AND Atlantic.
 *   Time: O((M×N)²) — DFS from every cell. Way too slow.
 *
 * OPTIMAL APPROACH — Reverse BFS/DFS from Ocean Borders:
 *   Instead of "can water from cell X reach ocean?", ask:
 *   "Which cells can the ocean reach by flowing UPHILL?"
 *
 *   1. Create two boolean grids: pacific[][] and atlantic[][]
 *   2. BFS/DFS from Pacific border (top row + left col) — mark reachable cells
 *      moving to neighbors with height ≥ current (reverse flow = uphill)
 *   3. BFS/DFS from Atlantic border (bottom row + right col) — same
 *   4. Result = cells where pacific[r][c] AND atlantic[r][c] are both true
 *
 *   Time:  O(M × N) — each cell visited at most twice (once per ocean)
 *   Space: O(M × N) — two visited arrays + BFS queues
 *
 * DRY RUN:
 *   heights = [[1, 2, 2, 3, 5],
 *              [3, 2, 3, 4, 4],
 *              [2, 4, 5, 3, 1],
 *              [6, 7, 1, 4, 5],
 *              [5, 1, 1, 2, 4]]
 *
 *   Pacific BFS starts from: top row (0,0..4) + left col (0..4,0)
 *   Atlantic BFS starts from: bottom row (4,0..4) + right col (0..4,4)
 *
 *   Pacific reachable includes: (0,4)=5, (1,3)=4, (1,4)=4, (2,2)=5, (3,0)=6, (3,1)=7 ...
 *   Atlantic reachable includes: (0,4)=5, (1,3)=4, (1,4)=4, (2,2)=5, (3,0)=6, (3,1)=7 ...
 *
 *   Intersection: [[0,4],[1,3],[1,4],[2,2],[3,0],[3,1],[4,0]] ✓
 *
 * EDGE CASES:
 *   - 1×1 grid → that single cell reaches both oceans → [[0,0]]
 *   - All same height → every cell reaches both → return all cells
 *   - Strictly decreasing from corner → only corner cells
 *
 * INTERVIEW TIPS:
 *   - The KEY insight is reversing the flow direction — BFS from ocean, go UPHILL.
 *   - Explain WHY: forward approach is O((MN)²), reverse is O(MN).
 *   - "height ≥ current" not "height ≤ current" because we're going against flow.
 *   - This reverse-from-boundary pattern also appears in "Surrounded Regions" (#130).
 */

import java.util.*;

public class PacificAtlanticWaterFlow {

    private static final int[][] DIRS = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

    public static List<List<Integer>> pacificAtlantic(int[][] heights) {
        List<List<Integer>> result = new ArrayList<>();
        if (heights == null || heights.length == 0) return result;

        int rows = heights.length, cols = heights[0].length;
        boolean[][] pacific = new boolean[rows][cols];
        boolean[][] atlantic = new boolean[rows][cols];

        Queue<int[]> pacQueue = new LinkedList<>();
        Queue<int[]> atlQueue = new LinkedList<>();

        // WHY: seed BFS from ocean borders
        for (int c = 0; c < cols; c++) {
            // INTERVIEW TIP: top row = Pacific, bottom row = Atlantic
            pacQueue.offer(new int[]{0, c});
            pacific[0][c] = true;
            atlQueue.offer(new int[]{rows - 1, c});
            atlantic[rows - 1][c] = true;
        }
        for (int r = 0; r < rows; r++) {
            // WHY: left col = Pacific, right col = Atlantic
            pacQueue.offer(new int[]{r, 0});
            pacific[r][0] = true;
            atlQueue.offer(new int[]{r, cols - 1});
            atlantic[r][cols - 1] = true;
        }

        // WHY: separate BFS for each ocean — much simpler than tracking both at once
        bfs(heights, pacQueue, pacific, rows, cols);
        bfs(heights, atlQueue, atlantic, rows, cols);

        // WHY: intersection of both reachability sets = cells that drain to both oceans
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (pacific[r][c] && atlantic[r][c]) {
                    result.add(Arrays.asList(r, c));
                }
            }
        }
        return result;
    }

    private static void bfs(int[][] heights, Queue<int[]> queue,
                            boolean[][] visited, int rows, int cols) {
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            int r = cell[0], c = cell[1];

            for (int[] d : DIRS) {
                int nr = r + d[0], nc = c + d[1];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) continue;
                if (visited[nr][nc]) continue;
                // WHY: reverse flow — move to cells with GREATER OR EQUAL height
                // (water flows downhill, so tracing uphill from ocean finds sources)
                if (heights[nr][nc] < heights[r][c]) continue;

                visited[nr][nc] = true;
                queue.offer(new int[]{nr, nc});
            }
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[][] h1 = {
            {1, 2, 2, 3, 5},
            {3, 2, 3, 4, 4},
            {2, 4, 5, 3, 1},
            {6, 7, 1, 4, 5},
            {5, 1, 1, 2, 4}
        };
        System.out.println("Test 1: " + pacificAtlantic(h1));
        // [[0,4],[1,3],[1,4],[2,2],[3,0],[3,1],[4,0]]

        // Test 2: Single cell
        int[][] h2 = {{1}};
        System.out.println("Test 2 (expect [[0,0]]): " + pacificAtlantic(h2));

        // Test 3: All same height — every cell reaches both
        int[][] h3 = {
            {1, 1},
            {1, 1}
        };
        System.out.println("Test 3 (all cells): " + pacificAtlantic(h3));

        // Test 4: One row
        int[][] h4 = {{1, 2, 3}};
        System.out.println("Test 4 (one row): " + pacificAtlantic(h4));

        // Test 5: One column
        int[][] h5 = {{3}, {2}, {1}};
        System.out.println("Test 5 (one col): " + pacificAtlantic(h5));
    }
}
