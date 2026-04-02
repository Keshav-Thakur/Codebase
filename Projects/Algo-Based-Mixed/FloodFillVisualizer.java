import java.util.*;

/**
 * ============================================================
 * FLOOD FILL VISUALIZER — Graph BFS
 * ============================================================
 *
 * CONCEPT: LeetCode 733 — Flood Fill. Given an image (2D grid),
 * starting pixel, and new color, fill all connected pixels of
 * the same color. Like the "paint bucket" tool in image editors.
 *
 * APPROACH:
 *   BFS/DFS from starting pixel. Change color of all connected
 *   pixels that match the original color.
 *
 * Time: O(M * N) — visit each pixel at most once
 * Space: O(M * N) — queue/stack worst case
 *
 * INTERVIEW VARIATIONS:
 * - Flood Fill (this)
 * - Surrounded Regions (LeetCode 130): Flip 'O' surrounded by 'X'
 * - Walls and Gates (LeetCode 286): Multi-source BFS
 * - Rotting Oranges (LeetCode 994): Multi-source BFS with time
 * ============================================================
 */
public class FloodFillVisualizer {

    private static final int[][] DIRS = {{0,1},{0,-1},{1,0},{-1,0}};

    // ==================== FLOOD FILL (BFS) ====================
    /**
     * BFS Flood Fill — paint bucket tool.
     *
     * INTERVIEW: Start BFS from (sr, sc). Change all connected
     * cells with oldColor to newColor.
     *
     * Edge case: if oldColor == newColor, return immediately!
     * (Otherwise infinite loop.)
     */
    public static int[][] floodFillBFS(int[][] image, int sr, int sc, int newColor) {
        int oldColor = image[sr][sc];
        if (oldColor == newColor) return image; // EDGE CASE!

        int rows = image.length, cols = image[0].length;
        Queue<int[]> queue = new LinkedList<>();
        queue.offer(new int[]{sr, sc});
        image[sr][sc] = newColor;

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRS) {
                int nr = cell[0] + d[0], nc = cell[1] + d[1];
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && image[nr][nc] == oldColor) {
                    image[nr][nc] = newColor;
                    queue.offer(new int[]{nr, nc});
                }
            }
        }
        return image;
    }

    // ==================== FLOOD FILL (DFS) ====================
    /**
     * Recursive DFS Flood Fill.
     */
    public static int[][] floodFillDFS(int[][] image, int sr, int sc, int newColor) {
        int oldColor = image[sr][sc];
        if (oldColor == newColor) return image;
        dfsFill(image, sr, sc, oldColor, newColor);
        return image;
    }

    private static void dfsFill(int[][] image, int r, int c, int oldColor, int newColor) {
        if (r < 0 || r >= image.length || c < 0 || c >= image[0].length) return;
        if (image[r][c] != oldColor) return;

        image[r][c] = newColor;
        for (int[] d : DIRS) dfsFill(image, r + d[0], c + d[1], oldColor, newColor);
    }

    // ==================== SURROUNDED REGIONS (LeetCode 130) ====================
    /**
     * Capture surrounded regions: flip 'O' to 'X' if completely surrounded.
     *
     * INTERVIEW TRICK: Instead of finding surrounded regions,
     * find UNsurrounded ones (connected to border) and protect them!
     *
     * 1. BFS/DFS from all border 'O' cells, mark as safe
     * 2. All remaining 'O' cells are surrounded → flip to 'X'
     */
    public static void surroundedRegions(char[][] board) {
        int rows = board.length, cols = board[0].length;

        // Mark border-connected 'O' as safe ('S')
        for (int r = 0; r < rows; r++) {
            if (board[r][0] == 'O') markSafe(board, r, 0);
            if (board[r][cols-1] == 'O') markSafe(board, r, cols-1);
        }
        for (int c = 0; c < cols; c++) {
            if (board[0][c] == 'O') markSafe(board, 0, c);
            if (board[rows-1][c] == 'O') markSafe(board, rows-1, c);
        }

        // Flip remaining 'O' to 'X', restore 'S' to 'O'
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++) {
                if (board[r][c] == 'O') board[r][c] = 'X';
                else if (board[r][c] == 'S') board[r][c] = 'O';
            }
    }

    private static void markSafe(char[][] board, int r, int c) {
        Queue<int[]> queue = new LinkedList<>();
        queue.offer(new int[]{r, c});
        board[r][c] = 'S';
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRS) {
                int nr = cell[0]+d[0], nc = cell[1]+d[1];
                if (nr >= 0 && nr < board.length && nc >= 0 && nc < board[0].length && board[nr][nc] == 'O') {
                    board[nr][nc] = 'S';
                    queue.offer(new int[]{nr, nc});
                }
            }
        }
    }

    // ==================== ROTTING ORANGES (LeetCode 994) ====================
    /**
     * Multi-source BFS: Rotting oranges spread to adjacent fresh ones.
     * Return minutes until no fresh oranges remain, or -1 if impossible.
     *
     * INTERVIEW: Multi-source BFS — add ALL rotten oranges to queue first,
     * then BFS level by level (each level = 1 minute).
     */
    public static int rottingOranges(int[][] grid) {
        int rows = grid.length, cols = grid[0].length;
        Queue<int[]> queue = new LinkedList<>();
        int fresh = 0;

        // Add all rotten oranges to queue
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == 2) queue.offer(new int[]{r, c});
                else if (grid[r][c] == 1) fresh++;
            }

        if (fresh == 0) return 0;
        int minutes = 0;

        while (!queue.isEmpty()) {
            int size = queue.size();
            boolean rotted = false;
            for (int i = 0; i < size; i++) {
                int[] cell = queue.poll();
                for (int[] d : DIRS) {
                    int nr = cell[0]+d[0], nc = cell[1]+d[1];
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && grid[nr][nc] == 1) {
                        grid[nr][nc] = 2;
                        fresh--;
                        rotted = true;
                        queue.offer(new int[]{nr, nc});
                    }
                }
            }
            if (rotted) minutes++;
        }
        return fresh == 0 ? minutes : -1;
    }

    // ==================== VISUALIZATION ====================
    public static void printGrid(int[][] grid, String title) {
        System.out.printf("\n  %s:%n", title);
        String[] colors = {"~", "■", "█", "▓", "░", "▒", "◆", "◇", "●", "○"};
        for (int r = 0; r < grid.length; r++) {
            System.out.print("  ");
            for (int c = 0; c < grid[0].length; c++) {
                int val = grid[r][c];
                System.out.print(val < colors.length ? colors[val] + " " : val + " ");
            }
            System.out.println();
        }
    }

    public static void printCharGrid(char[][] grid, String title) {
        System.out.printf("\n  %s:%n", title);
        for (char[] row : grid) {
            System.out.print("  ");
            for (char c : row) System.out.print(c + " ");
            System.out.println();
        }
    }

    private static int[][] copyGrid(int[][] g) {
        int[][] c = new int[g.length][];
        for (int i = 0; i < g.length; i++) c[i] = g[i].clone();
        return c;
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Flood Fill Visualizer (BFS) =====\n");

        // Demo 1: Basic flood fill
        int[][] image = {
            {1, 1, 1, 0, 0},
            {1, 1, 0, 0, 0},
            {1, 0, 2, 2, 0},
            {0, 0, 2, 2, 2},
            {0, 0, 0, 2, 2}
        };

        System.out.println("--- Flood Fill ---");
        printGrid(image, "Before (fill from [1,1] with color 3)");
        int[][] filled = floodFillBFS(copyGrid(image), 1, 1, 3);
        printGrid(filled, "After BFS fill");

        int[][] filledDFS = floodFillDFS(copyGrid(image), 1, 1, 3);
        printGrid(filledDFS, "After DFS fill");

        // Demo 2: Fill bottom-right region
        printGrid(image, "Before (fill from [3,3] with color 5)");
        int[][] filled2 = floodFillBFS(copyGrid(image), 3, 3, 5);
        printGrid(filled2, "After fill");

        // Demo 3: Surrounded Regions
        System.out.println("\n--- Surrounded Regions ---");
        char[][] board = {
            {'X','X','X','X'},
            {'X','O','O','X'},
            {'X','X','O','X'},
            {'X','O','X','X'}
        };
        printCharGrid(board, "Before");
        surroundedRegions(board);
        printCharGrid(board, "After (surrounded O → X)");

        // Demo 4: Rotting Oranges
        System.out.println("\n--- Rotting Oranges ---");
        int[][] oranges = {
            {2, 1, 1},
            {1, 1, 0},
            {0, 1, 1}
        };
        printGrid(oranges, "Grid (2=rotten, 1=fresh, 0=empty)");
        int minutes = rottingOranges(copyGrid(oranges));
        System.out.printf("  Minutes to rot all: %d%n", minutes);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Flood fill  2. Random grid fill  3. Rotting oranges  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Grid size (N for NxN): "); int n = Integer.parseInt(scanner.nextLine());
                    int[][] grid = new int[n][n];
                    Random rand = new Random();
                    for (int r = 0; r < n; r++)
                        for (int j = 0; j < n; j++)
                            grid[r][j] = rand.nextInt(3);
                    printGrid(grid, "Random grid");
                    System.out.print("  Start row: "); int sr = Integer.parseInt(scanner.nextLine());
                    System.out.print("  Start col: "); int sc = Integer.parseInt(scanner.nextLine());
                    System.out.print("  New color: "); int nc = Integer.parseInt(scanner.nextLine());
                    printGrid(floodFillBFS(copyGrid(grid), sr, sc, nc), "After fill");
                    break;
                case 2:
                    int[][] rg = new int[8][8];
                    Random r2 = new Random();
                    for (int[] row : rg) Arrays.fill(row, r2.nextInt(2));
                    printGrid(rg, "Before");
                    printGrid(floodFillBFS(copyGrid(rg), 0, 0, 5), "After fill(0,0,5)");
                    break;
                case 3:
                    int[][] og = {{2,1,1},{1,1,0},{0,1,1}};
                    System.out.println("  Minutes: " + rottingOranges(og));
                    break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
