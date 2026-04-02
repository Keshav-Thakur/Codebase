import java.util.*;

/**
 * ============================================================
 * MAZE PATH FINDER — Backtracking + BFS
 * ============================================================
 *
 * CONCEPT: Find path(s) through a maze from start to end.
 * Uses BFS for shortest path and Backtracking for all paths.
 *
 * MAZE:  0 = open, 1 = wall, S = start, E = end
 *
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ BFS                  │ Shortest path (guaranteed)       │
 * │ DFS + Backtracking   │ All paths / any path             │
 * │ A*                   │ Shortest with heuristic (faster) │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * Time: O(M * N) for BFS shortest path
 *       O(4^(M*N)) worst case for all paths (backtracking)
 * ============================================================
 */
public class MazePathFinder {

    private static final int[][] DIRS = {{0,1},{0,-1},{1,0},{-1,0}};
    private static final String[] DIR_NAMES = {"R", "L", "D", "U"};

    // ==================== BFS SHORTEST PATH ====================
    /**
     * Find SHORTEST path using BFS.
     *
     * INTERVIEW: BFS guarantees shortest path in unweighted graph.
     * Track parent to reconstruct path.
     *
     * Time: O(M*N), Space: O(M*N)
     */
    public static List<int[]> bfsShortestPath(int[][] maze, int[] start, int[] end) {
        int rows = maze.length, cols = maze[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int[][] parent = new int[rows * cols][2];
        Arrays.fill(parent, new int[]{-1, -1});

        Queue<int[]> queue = new LinkedList<>();
        queue.offer(start);
        visited[start[0]][start[1]] = true;

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();

            if (cell[0] == end[0] && cell[1] == end[1]) {
                // Reconstruct path
                List<int[]> path = new ArrayList<>();
                int r = end[0], c = end[1];
                while (r != -1) {
                    path.add(new int[]{r, c});
                    int[] p = parent[r * cols + c];
                    r = p[0]; c = p[1];
                }
                Collections.reverse(path);
                return path;
            }

            for (int[] d : DIRS) {
                int nr = cell[0] + d[0], nc = cell[1] + d[1];
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                    && maze[nr][nc] == 0 && !visited[nr][nc]) {
                    visited[nr][nc] = true;
                    parent[nr * cols + nc] = new int[]{cell[0], cell[1]};
                    queue.offer(new int[]{nr, nc});
                }
            }
        }
        return Collections.emptyList(); // No path
    }

    // ==================== DFS ALL PATHS ====================
    /**
     * Find ALL paths using DFS + Backtracking.
     *
     * INTERVIEW: Mark cell visited → explore → UN-mark (backtrack).
     * This allows revisiting cells on different paths.
     *
     * Time: O(4^(M*N)) worst case
     */
    public static List<List<int[]>> findAllPaths(int[][] maze, int[] start, int[] end) {
        boolean[][] visited = new boolean[maze.length][maze[0].length];
        List<List<int[]>> allPaths = new ArrayList<>();
        List<int[]> currentPath = new ArrayList<>();

        currentPath.add(start);
        visited[start[0]][start[1]] = true;
        dfsAllPaths(maze, start[0], start[1], end, visited, currentPath, allPaths);

        return allPaths;
    }

    private static void dfsAllPaths(int[][] maze, int r, int c, int[] end,
                                     boolean[][] visited, List<int[]> path, List<List<int[]>> allPaths) {
        if (r == end[0] && c == end[1]) {
            allPaths.add(new ArrayList<>(path)); // Found a path!
            return;
        }

        for (int[] d : DIRS) {
            int nr = r + d[0], nc = c + d[1];
            if (nr >= 0 && nr < maze.length && nc >= 0 && nc < maze[0].length
                && maze[nr][nc] == 0 && !visited[nr][nc]) {

                visited[nr][nc] = true;        // Choose
                path.add(new int[]{nr, nc});
                dfsAllPaths(maze, nr, nc, end, visited, path, allPaths);  // Explore
                path.remove(path.size() - 1);  // Un-choose (BACKTRACK)
                visited[nr][nc] = false;
            }
        }
    }

    // ==================== DFS WITH DIRECTIONS ====================
    /**
     * Return path as direction strings (R, L, D, U).
     */
    public static String pathDirections(List<int[]> path) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < path.size(); i++) {
            int dr = path.get(i)[0] - path.get(i-1)[0];
            int dc = path.get(i)[1] - path.get(i-1)[1];
            if (dr == 0 && dc == 1) sb.append("R ");
            else if (dr == 0 && dc == -1) sb.append("L ");
            else if (dr == 1 && dc == 0) sb.append("D ");
            else sb.append("U ");
        }
        return sb.toString().trim();
    }

    // ==================== MAZE GENERATION ====================
    /**
     * Generate a random maze using recursive backtracking.
     */
    public static int[][] generateMaze(int rows, int cols) {
        int[][] maze = new int[rows][cols];
        for (int[] row : maze) Arrays.fill(row, 1); // All walls

        Random rand = new Random();
        carvePath(maze, 0, 0, rand);

        maze[0][0] = 0; // Ensure start is open
        maze[rows-1][cols-1] = 0; // Ensure end is open
        return maze;
    }

    private static void carvePath(int[][] maze, int r, int c, Random rand) {
        maze[r][c] = 0;
        int[][] dirs = {{0,2},{0,-2},{2,0},{-2,0}};
        List<int[]> shuffled = Arrays.asList(dirs);
        Collections.shuffle(shuffled, rand);

        for (int[] d : shuffled) {
            int nr = r + d[0], nc = c + d[1];
            if (nr >= 0 && nr < maze.length && nc >= 0 && nc < maze[0].length && maze[nr][nc] == 1) {
                maze[r + d[0]/2][c + d[1]/2] = 0; // Carve wall between
                carvePath(maze, nr, nc, rand);
            }
        }
    }

    // ==================== VISUALIZATION ====================
    public static void printMaze(int[][] maze, List<int[]> path, int[] start, int[] end) {
        Set<String> pathCells = new HashSet<>();
        if (path != null) for (int[] p : path) pathCells.add(p[0] + "," + p[1]);

        System.out.println();
        for (int r = 0; r < maze.length; r++) {
            System.out.print("  ");
            for (int c = 0; c < maze[0].length; c++) {
                if (r == start[0] && c == start[1]) System.out.print("S ");
                else if (r == end[0] && c == end[1]) System.out.print("E ");
                else if (pathCells.contains(r + "," + c)) System.out.print("· ");
                else if (maze[r][c] == 1) System.out.print("█ ");
                else System.out.print("  ");
            }
            System.out.println();
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Maze Path Finder (Backtracking + BFS) =====\n");

        int[][] maze = {
            {0, 0, 1, 0, 0},
            {1, 0, 1, 0, 1},
            {0, 0, 0, 0, 0},
            {0, 1, 1, 1, 0},
            {0, 0, 0, 0, 0}
        };

        int[] start = {0, 0}, end = {4, 4};

        System.out.println("--- Maze (S=start, E=end, █=wall) ---");
        printMaze(maze, null, start, end);

        // BFS shortest path
        System.out.println("\n--- BFS Shortest Path ---");
        List<int[]> shortest = bfsShortestPath(maze, start, end);
        if (!shortest.isEmpty()) {
            System.out.printf("  Length: %d steps%n", shortest.size() - 1);
            System.out.println("  Directions: " + pathDirections(shortest));
            printMaze(maze, shortest, start, end);
        } else {
            System.out.println("  No path found!");
        }

        // All paths
        System.out.println("\n--- All Paths (Backtracking) ---");
        List<List<int[]>> allPaths = findAllPaths(maze, start, end);
        System.out.printf("  Found %d paths%n", allPaths.size());
        for (int i = 0; i < Math.min(allPaths.size(), 5); i++) {
            System.out.printf("  Path %d (%d steps): %s%n", i + 1,
                allPaths.get(i).size() - 1, pathDirections(allPaths.get(i)));
        }
        if (allPaths.size() > 5)
            System.out.printf("  ... and %d more%n", allPaths.size() - 5);

        // Generated maze
        System.out.println("\n--- Generated Random Maze (9x9) ---");
        int[][] genMaze = generateMaze(9, 9);
        int[] gs = {0, 0}, ge = {8, 8};
        printMaze(genMaze, null, gs, ge);
        List<int[]> genPath = bfsShortestPath(genMaze, gs, ge);
        if (!genPath.isEmpty()) {
            System.out.printf("  Shortest path: %d steps%n", genPath.size() - 1);
            printMaze(genMaze, genPath, gs, ge);
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Solve default maze  2. Generate random maze  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    printMaze(maze, bfsShortestPath(maze, start, end), start, end); break;
                case 2:
                    System.out.print("  Size (odd number, e.g. 11): "); int n = Integer.parseInt(scanner.nextLine());
                    if (n % 2 == 0) n++;
                    int[][] gm = generateMaze(n, n);
                    int[] s = {0,0}, e = {n-1,n-1};
                    printMaze(gm, null, s, e);
                    List<int[]> gp = bfsShortestPath(gm, s, e);
                    if (!gp.isEmpty()) {
                        System.out.printf("  Path found: %d steps%n", gp.size()-1);
                        printMaze(gm, gp, s, e);
                    } else System.out.println("  No path!");
                    break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
