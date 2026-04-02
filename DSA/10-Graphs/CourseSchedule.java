/*
 * PROBLEM: Course Schedule (LeetCode #207) — Medium
 * There are numCourses courses (0 to numCourses-1). You are given
 * prerequisites[i] = [a, b] meaning you must take b before a.
 * Return true if you can finish all courses (no cycle in the dependency graph).
 *
 * BRUTE FORCE:
 *   Try all possible orderings of courses (N!), check if each ordering
 *   satisfies all prerequisites. Completely impractical.
 *
 * OPTIMAL APPROACH 1 — Kahn's BFS (Topological Sort with In-Degree):
 *   1. Build adjacency list + in-degree array from prerequisites.
 *   2. Enqueue all courses with in-degree 0 (no prerequisites).
 *   3. BFS: dequeue a course, decrement in-degree of its dependents.
 *      If any dependent's in-degree becomes 0, enqueue it.
 *   4. Count processed courses. If count == numCourses → no cycle → true.
 *
 *   Time:  O(V + E) where V = numCourses, E = prerequisites.length
 *   Space: O(V + E) for adjacency list + in-degree array + queue
 *
 * OPTIMAL APPROACH 2 — DFS with 3-Color Cycle Detection:
 *   Color each node: WHITE (unvisited), GRAY (in current DFS path), BLACK (done).
 *   If we visit a GRAY node → back edge → CYCLE → return false.
 *
 * DRY RUN (Kahn's BFS):
 *   numCourses = 4, prerequisites = [[1,0],[2,0],[3,1],[3,2]]
 *
 *   Adjacency: 0→[1,2], 1→[3], 2→[3]
 *   In-degree: [0, 1, 1, 2]
 *
 *   Queue: [0] (in-degree 0)
 *   Process 0 → decrement 1 (in-deg=0, enqueue), decrement 2 (in-deg=0, enqueue). count=1
 *   Process 1 → decrement 3 (in-deg=1). count=2
 *   Process 2 → decrement 3 (in-deg=0, enqueue). count=3
 *   Process 3 → count=4
 *   count(4) == numCourses(4) → true ✓
 *
 *   Cycle example: [[0,1],[1,0]]
 *   In-degree: [1, 1] → no node with in-degree 0 → queue empty → count=0 ≠ 2 → false ✓
 *
 * EDGE CASES:
 *   - No prerequisites → always true
 *   - numCourses = 1 → always true
 *   - Self-loop [0,0] → cycle → false
 *   - Disconnected components → works fine with Kahn's (all in-degree-0 nodes start)
 *
 * INTERVIEW TIPS:
 *   - Know BOTH Kahn's BFS and DFS 3-color — interviewer may ask for both.
 *   - Kahn's is easier to implement and explain in interview setting.
 *   - This is pure "detect cycle in directed graph" — frame it that way.
 *   - prerequisites[i] = [a, b] means b → a (b must come before a).
 */

import java.util.*;

public class CourseSchedule {

    // ===================== KAHN'S BFS =====================
    public static boolean canFinish(int numCourses, int[][] prerequisites) {
        // WHY: build adjacency list and track in-degrees for topological sort
        List<List<Integer>> adj = new ArrayList<>();
        int[] inDegree = new int[numCourses];

        for (int i = 0; i < numCourses; i++) adj.add(new ArrayList<>());

        for (int[] pre : prerequisites) {
            // WHY: pre = [a, b] means b → a (must take b before a)
            adj.get(pre[1]).add(pre[0]);
            inDegree[pre[0]]++;
        }

        // WHY: start with courses that have no prerequisites
        Queue<Integer> queue = new LinkedList<>();
        for (int i = 0; i < numCourses; i++) {
            if (inDegree[i] == 0) queue.offer(i);
        }

        int count = 0;
        while (!queue.isEmpty()) {
            int course = queue.poll();
            count++;
            // INTERVIEW TIP: decrementing in-degrees simulates "taking" the course
            for (int next : adj.get(course)) {
                inDegree[next]--;
                // WHY: in-degree 0 means all prerequisites satisfied → ready to take
                if (inDegree[next] == 0) queue.offer(next);
            }
        }

        // WHY: if we processed all courses, no cycle exists
        return count == numCourses;
    }

    // ===================== DFS 3-COLOR =====================
    public static boolean canFinishDFS(int numCourses, int[][] prerequisites) {
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < numCourses; i++) adj.add(new ArrayList<>());
        for (int[] pre : prerequisites) adj.get(pre[1]).add(pre[0]);

        // WHY: 0 = WHITE (unvisited), 1 = GRAY (in progress), 2 = BLACK (done)
        int[] color = new int[numCourses];

        for (int i = 0; i < numCourses; i++) {
            // INTERVIEW TIP: only start DFS from unvisited nodes
            if (color[i] == 0 && hasCycle(adj, i, color)) return false;
        }
        return true;
    }

    private static boolean hasCycle(List<List<Integer>> adj, int node, int[] color) {
        // WHY: GRAY = currently being explored → back edge → cycle!
        color[node] = 1;

        for (int neighbor : adj.get(node)) {
            if (color[neighbor] == 1) return true;   // WHY: back edge = cycle
            if (color[neighbor] == 0 && hasCycle(adj, neighbor, color)) return true;
        }

        // WHY: mark BLACK = fully explored, no cycle through this node
        color[node] = 2;
        return false;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: No cycle
        System.out.println("Test 1 (expect true): "
                + canFinish(4, new int[][]{{1,0},{2,0},{3,1},{3,2}}));

        // Test 2: Cycle
        System.out.println("Test 2 (expect false): "
                + canFinish(2, new int[][]{{0,1},{1,0}}));

        // Test 3: No prerequisites
        System.out.println("Test 3 (expect true): "
                + canFinish(3, new int[][]{}));

        // Test 4: Single course
        System.out.println("Test 4 (expect true): "
                + canFinish(1, new int[][]{}));

        // Test 5: Chain — 0→1→2→3 (no cycle)
        System.out.println("Test 5 (expect true): "
                + canFinish(4, new int[][]{{1,0},{2,1},{3,2}}));

        // Test 6: DFS version — cycle
        System.out.println("\nDFS Test (expect false): "
                + canFinishDFS(2, new int[][]{{0,1},{1,0}}));

        // Test 7: DFS version — no cycle
        System.out.println("DFS Test (expect true): "
                + canFinishDFS(4, new int[][]{{1,0},{2,0},{3,1},{3,2}}));
    }
}
