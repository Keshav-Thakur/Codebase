/*
 * PROBLEM: Rotting Oranges (LeetCode #994) — Medium
 * In a grid, 0 = empty, 1 = fresh orange, 2 = rotten orange.
 * Every minute, fresh oranges adjacent (4-dir) to rotten ones become rotten.
 * Return minutes until no fresh oranges remain. If impossible, return -1.
 *
 * BRUTE FORCE:
 *   Simulate minute by minute: scan entire grid, rot adjacent fresh oranges,
 *   repeat until no changes. Each simulation pass is O(M×N), up to O(M×N)
 *   passes → O((M×N)²) total. Wasteful re-scanning unchanged cells.
 *
 * OPTIMAL APPROACH — Multi-Source BFS:
 *   1. Scan grid: enqueue ALL rotten oranges into queue. Count fresh oranges.
 *   2. BFS level by level (each level = 1 minute):
 *      - For each rotten orange in current level, rot its fresh neighbors.
 *      - Decrement fresh count for each newly rotten orange.
 *   3. After BFS: if fresh == 0 → return minutes. Else → return -1.
 *
 *   Key insight: multi-source BFS starts from ALL rotten oranges simultaneously,
 *   so we don't need separate BFS from each rotten orange.
 *
 *   Time:  O(M × N) — each cell processed at most once
 *   Space: O(M × N) — queue can hold all cells in worst case
 *
 * DRY RUN:
 *   grid = [[2, 1, 1],
 *           [1, 1, 0],
 *           [0, 1, 1]]
 *
 *   Initial: queue = [(0,0)], fresh = 6
 *
 *   Minute 1: process (0,0)
 *     → rot (0,1) and (1,0). fresh = 4. queue = [(0,1),(1,0)]
 *
 *   Minute 2: process (0,1) and (1,0)
 *     → (0,1) rots (0,2) and (1,1). (1,0) rots (1,1) already rotten.
 *     Actually: (0,1)→(0,2),(1,1). (1,0)→(1,1) already done.
 *     fresh = 2. queue = [(0,2),(1,1)]
 *
 *   Minute 3: process (0,2) and (1,1)
 *     → (1,1) rots (2,1). (0,2) has no fresh neighbors.
 *     fresh = 1. queue = [(2,1)]
 *
 *   Minute 4: process (2,1)
 *     → rots (2,2). fresh = 0. queue = [(2,2)]
 *
 *   fresh == 0 → return 4 ✓
 *
 * EDGE CASES:
 *   - No fresh oranges → return 0 (already done)
 *   - No rotten oranges but fresh exist → return -1
 *   - Fresh orange isolated (surrounded by empty) → return -1
 *   - All rotten → return 0
 *   - Single cell: [2] → 0, [1] → -1, [0] → 0
 *
 * INTERVIEW TIPS:
 *   - "Multi-source BFS" is the key phrase — say it explicitly.
 *   - All sources enqueued at time 0 — this is what makes it "simultaneous."
 *   - Don't forget to count fresh oranges upfront — needed for the -1 check.
 *   - Similar pattern: 01 Matrix (#542), Shortest Path in Binary Matrix (#1091).
 */

import java.util.*;

public class RottenOranges {

    private static final int[][] DIRS = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

    public static int orangesRotting(int[][] grid) {
        int rows = grid.length, cols = grid[0].length;
        Queue<int[]> queue = new LinkedList<>();
        int fresh = 0;

        // WHY: seed multi-source BFS with ALL initially rotten oranges
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == 2) {
                    queue.offer(new int[]{r, c});
                } else if (grid[r][c] == 1) {
                    fresh++;
                }
            }
        }

        // WHY: no fresh oranges → nothing to rot → 0 minutes
        // INTERVIEW TIP: handle this BEFORE BFS to avoid returning -1 on empty cases
        if (fresh == 0) return 0;

        int minutes = 0;

        while (!queue.isEmpty()) {
            int size = queue.size();
            // WHY: process entire level (all oranges that rot at this minute) together
            boolean rotted = false;

            for (int i = 0; i < size; i++) {
                int[] cell = queue.poll();

                for (int[] d : DIRS) {
                    int nr = cell[0] + d[0], nc = cell[1] + d[1];

                    // WHY: only rot fresh oranges within bounds
                    if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) continue;
                    if (grid[nr][nc] != 1) continue;

                    // WHY: mark as rotten immediately to prevent duplicate processing
                    grid[nr][nc] = 2;
                    fresh--;
                    queue.offer(new int[]{nr, nc});
                    rotted = true;
                }
            }

            // WHY: only increment time if we actually rotted something this minute
            if (rotted) minutes++;
        }

        // WHY: if fresh > 0, some oranges were unreachable → impossible
        return fresh == 0 ? minutes : -1;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard case
        int[][] g1 = {
            {2, 1, 1},
            {1, 1, 0},
            {0, 1, 1}
        };
        System.out.println("Test 1 (expect 4): " + orangesRotting(g1));

        // Test 2: Impossible — fresh orange isolated
        int[][] g2 = {
            {2, 1, 1},
            {0, 1, 1},
            {1, 0, 1}
        };
        System.out.println("Test 2 (expect -1): " + orangesRotting(g2));

        // Test 3: No fresh oranges
        int[][] g3 = {{0, 2}};
        System.out.println("Test 3 (expect 0): " + orangesRotting(g3));

        // Test 4: All fresh, no rotten
        int[][] g4 = {{1, 1}};
        System.out.println("Test 4 (expect -1): " + orangesRotting(g4));

        // Test 5: Already all rotten
        int[][] g5 = {{2, 2}};
        System.out.println("Test 5 (expect 0): " + orangesRotting(g5));

        // Test 6: Multiple rotten sources
        int[][] g6 = {
            {2, 1, 1},
            {1, 1, 1},
            {1, 1, 2}
        };
        System.out.println("Test 6 (expect 2): " + orangesRotting(g6));

        // Test 7: Single rotten
        int[][] g7 = {{2}};
        System.out.println("Test 7 (expect 0): " + orangesRotting(g7));
    }
}
