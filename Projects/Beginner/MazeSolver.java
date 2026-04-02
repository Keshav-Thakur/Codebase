import java.util.LinkedList;
import java.util.Queue;
import java.util.Scanner;

/**
 * ============================================================
 * MAZE SOLVER USING BFS (Breadth-First Search)
 * ============================================================
 * 
 * CONCEPT: BFS explores all neighbors at current depth before
 * moving to the next depth level. It guarantees finding the
 * SHORTEST PATH in an unweighted graph/grid.
 * 
 * MAZE REPRESENTATION:
 * - 2D grid: 0 = open path, 1 = wall
 * - Start: top-left (0,0)
 * - End: bottom-right (rows-1, cols-1)
 * - Can move: UP, DOWN, LEFT, RIGHT
 * 
 * BFS ALGORITHM:
 * 1. Start at source, mark visited, add to queue
 * 2. While queue is not empty:
 *    a. Dequeue a cell
 *    b. If it's the destination → found shortest path!
 *    c. Enqueue all valid unvisited neighbors
 * 3. If queue empties without finding destination → no path
 * 
 * KEY INTERVIEW TOPICS:
 * - BFS guarantees shortest path in unweighted graphs
 * - BFS vs DFS: BFS = queue, DFS = stack/recursion
 * - 2D grid traversal using direction arrays
 * - Visited array to avoid cycles
 * - Parent tracking for path reconstruction
 * 
 * TIME COMPLEXITY: O(rows × cols) — visit each cell at most once
 * SPACE COMPLEXITY: O(rows × cols) — queue + visited array
 * 
 * BFS vs DFS (Common Interview Question):
 * | Feature           | BFS                | DFS                |
 * |-------------------|--------------------|--------------------|
 * | Data structure    | Queue              | Stack/Recursion    |
 * | Shortest path?    | Yes (unweighted)   | Not guaranteed     |
 * | Memory            | More (stores level)| Less (depth only)  |
 * | Best for          | Shortest path      | Connectivity, cycles|
 * ============================================================
 */
public class MazeSolver {

    // Direction arrays — a clean way to handle 4 directions
    // INTERVIEW: This pattern is used in almost every grid problem!
    // UP, DOWN, LEFT, RIGHT
    static int[] dRow = {-1, 1, 0, 0};
    static int[] dCol = {0, 0, -1, 1};
    static String[] dirNames = {"UP", "DOWN", "LEFT", "RIGHT"};

    public static void main(String[] args) {
        System.out.println("===== Maze Solver using BFS =====\n");

        // Sample maze: 0 = path, 1 = wall
        int[][] maze = {
            {0, 0, 1, 0, 0},
            {0, 1, 0, 0, 1},
            {0, 0, 0, 1, 0},
            {1, 1, 0, 0, 0},
            {0, 0, 0, 1, 0}
        };

        System.out.println("Maze (0=path, 1=wall):");
        printMaze(maze, null);

        System.out.println("\nSolving from (0,0) to (" +
            (maze.length - 1) + "," + (maze[0].length - 1) + ")...\n");

        solveMaze(maze, 0, 0, maze.length - 1, maze[0].length - 1);

        // Demo 2: Unsolvable maze
        System.out.println("\n\n--- Demo 2: Unsolvable Maze ---");
        int[][] unsolvable = {
            {0, 0, 1},
            {1, 1, 1},
            {0, 0, 0}
        };
        printMaze(unsolvable, null);
        solveMaze(unsolvable, 0, 0, 2, 2);
    }

    /**
     * BFS MAZE SOLVER — O(rows × cols)
     * 
     * INTERVIEW WALKTHROUGH:
     * 1. Use a queue of coordinate pairs
     * 2. Mark cells as visited to prevent revisiting
     * 3. Track parent of each cell for path reconstruction
     * 4. BFS level by level guarantees shortest path
     */
    static void solveMaze(int[][] maze, int startRow, int startCol, int endRow, int endCol) {
        int rows = maze.length;
        int cols = maze[0].length;

        // Validate start and end
        if (maze[startRow][startCol] == 1 || maze[endRow][endCol] == 1) {
            System.out.println("Start or end position is a wall!");
            return;
        }

        // Visited array — prevents revisiting cells (avoiding infinite loops)
        // INTERVIEW: This is essential! Without it, BFS loops forever.
        boolean[][] visited = new boolean[rows][cols];

        // Parent tracking for path reconstruction
        // parent[r][c] = {parentRow, parentCol}
        // INTERVIEW: To find the actual path, we trace back from
        // destination to source using parent pointers.
        int[][][] parent = new int[rows][cols][2];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                parent[i][j] = new int[]{-1, -1}; // No parent initially
            }
        }

        // Distance array to track shortest distance
        int[][] distance = new int[rows][cols];

        // BFS Queue — stores {row, col} pairs
        // INTERVIEW: We use a queue of int arrays for coordinates.
        // Alternative: create a Cell class with row and col fields.
        Queue<int[]> queue = new LinkedList<>();

        // Initialize: mark start as visited and enqueue
        visited[startRow][startCol] = true;
        queue.offer(new int[]{startRow, startCol});
        distance[startRow][startCol] = 0;

        boolean found = false;

        // BFS LOOP
        while (!queue.isEmpty()) {
            // Dequeue current cell
            int[] current = queue.poll();
            int row = current[0];
            int col = current[1];

            // Check if we reached the destination
            if (row == endRow && col == endCol) {
                found = true;
                break;
            }

            // Explore all 4 neighbors
            // INTERVIEW: Direction arrays make this very clean!
            // Without them, you'd need 4 separate if-blocks.
            for (int d = 0; d < 4; d++) {
                int newRow = row + dRow[d];
                int newCol = col + dCol[d];

                // Check bounds and validity
                // INTERVIEW: Always validate bounds FIRST to avoid ArrayIndexOutOfBounds
                if (isValid(newRow, newCol, rows, cols, maze, visited)) {
                    visited[newRow][newCol] = true;
                    distance[newRow][newCol] = distance[row][col] + 1;
                    parent[newRow][newCol] = new int[]{row, col};
                    queue.offer(new int[]{newRow, newCol});
                }
            }
        }

        // Display results
        if (found) {
            System.out.println("PATH FOUND! Shortest distance: " + distance[endRow][endCol] + " steps");

            // Reconstruct path by tracing parents from end to start
            boolean[][] path = new boolean[rows][cols];
            int r = endRow, c = endCol;
            System.out.print("\nPath (from end to start): ");

            StringBuilder pathStr = new StringBuilder();
            while (r != -1 && c != -1) {
                pathStr.insert(0, "(" + r + "," + c + ") → ");
                path[r][c] = true;
                int pr = parent[r][c][0];
                int pc = parent[r][c][1];
                r = pr;
                c = pc;
            }
            // Remove trailing arrow
            System.out.println(pathStr.substring(0, pathStr.length() - 3));

            System.out.println("\nMaze with solution path (★ = path):");
            printMaze(maze, path);
        } else {
            System.out.println("NO PATH EXISTS from start to end!");
        }
    }

    /**
     * IS VALID — Check if a cell can be visited
     * INTERVIEW: This helper keeps the BFS loop clean.
     * Check: in bounds, not a wall, not visited.
     */
    static boolean isValid(int row, int col, int rows, int cols,
                           int[][] maze, boolean[][] visited) {
        return row >= 0 && row < rows &&    // Row in bounds
               col >= 0 && col < cols &&    // Col in bounds
               maze[row][col] == 0 &&       // Not a wall
               !visited[row][col];          // Not already visited
    }

    /**
     * PRINT MAZE — Visual representation
     */
    static void printMaze(int[][] maze, boolean[][] path) {
        for (int i = 0; i < maze.length; i++) {
            for (int j = 0; j < maze[0].length; j++) {
                if (path != null && path[i][j]) {
                    System.out.print(" ★ "); // Path cell
                } else if (maze[i][j] == 1) {
                    System.out.print(" ▓ "); // Wall
                } else {
                    System.out.print(" · "); // Open path
                }
            }
            System.out.println();
        }
    }
}
