/*
 * PROBLEM: Course Schedule II (LeetCode #210) — Medium
 * There are numCourses courses (0 to numCourses-1) with prerequisites.
 * Return a valid ordering of courses to finish all of them.
 * If impossible (cycle exists), return an empty array.
 *
 * BRUTE FORCE:
 *   Try all permutations of courses, check if each satisfies prerequisites.
 *   O(N!) — completely impractical.
 *
 * OPTIMAL APPROACH — Kahn's BFS (Topological Sort):
 *   Same as Course Schedule I, but instead of just counting, record the
 *   ORDER in which courses are dequeued.
 *
 *   1. Build adjacency list + in-degree array.
 *   2. Enqueue all courses with in-degree 0.
 *   3. BFS: dequeue course → add to result order → decrement dependents' in-degrees.
 *   4. If result.length == numCourses → return result. Else → cycle → return [].
 *
 *   Time:  O(V + E)
 *   Space: O(V + E)
 *
 * DRY RUN:
 *   numCourses = 4, prerequisites = [[1,0],[2,0],[3,1],[3,2]]
 *
 *   Adjacency: 0→[1,2], 1→[3], 2→[3]
 *   In-degree: [0, 1, 1, 2]
 *
 *   Queue: [0], order = []
 *   Dequeue 0 → order=[0]. Decrement 1(→0, enqueue), 2(→0, enqueue). Queue=[1,2]
 *   Dequeue 1 → order=[0,1]. Decrement 3(→1). Queue=[2]
 *   Dequeue 2 → order=[0,1,2]. Decrement 3(→0, enqueue). Queue=[3]
 *   Dequeue 3 → order=[0,1,2,3].
 *   Length 4 == numCourses → return [0,1,2,3] ✓
 *
 *   Note: [0,2,1,3] is also valid — topological order is not unique.
 *
 * EDGE CASES:
 *   - No prerequisites → any order (e.g., [0,1,2,...])
 *   - Cycle → return []
 *   - Single course → [0]
 *   - Linear chain → only one valid order
 *   - Disconnected graph → still works, all in-degree-0 nodes start
 *
 * INTERVIEW TIPS:
 *   - This extends Course Schedule I — mention you're building ON TOP of it.
 *   - Multiple valid orderings exist — state that upfront.
 *   - If asked for DFS version: do postorder DFS, reverse the result.
 *   - Both approaches handle disconnected components automatically.
 */

import java.util.*;

public class CourseScheduleII {

    // ===================== KAHN'S BFS =====================
    public static int[] findOrder(int numCourses, int[][] prerequisites) {
        List<List<Integer>> adj = new ArrayList<>();
        int[] inDegree = new int[numCourses];

        for (int i = 0; i < numCourses; i++) adj.add(new ArrayList<>());

        for (int[] pre : prerequisites) {
            // WHY: pre = [a, b] → edge b → a (b is prerequisite of a)
            adj.get(pre[1]).add(pre[0]);
            inDegree[pre[0]]++;
        }

        // WHY: start with courses having no prerequisites (in-degree 0)
        Queue<Integer> queue = new LinkedList<>();
        for (int i = 0; i < numCourses; i++) {
            if (inDegree[i] == 0) queue.offer(i);
        }

        int[] order = new int[numCourses];
        int idx = 0;

        while (!queue.isEmpty()) {
            int course = queue.poll();
            // WHY: dequeue order IS the topological order
            order[idx++] = course;

            for (int next : adj.get(course)) {
                inDegree[next]--;
                if (inDegree[next] == 0) queue.offer(next);
            }
        }

        // WHY: if we couldn't process all courses, cycle exists → impossible
        // INTERVIEW TIP: same cycle detection as Course Schedule I, just return [] instead of false
        return idx == numCourses ? order : new int[]{};
    }

    // ===================== DFS POSTORDER =====================
    public static int[] findOrderDFS(int numCourses, int[][] prerequisites) {
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < numCourses; i++) adj.add(new ArrayList<>());
        for (int[] pre : prerequisites) adj.get(pre[1]).add(pre[0]);

        int[] color = new int[numCourses]; // 0=white, 1=gray, 2=black
        List<Integer> postOrder = new ArrayList<>();

        for (int i = 0; i < numCourses; i++) {
            // WHY: try DFS from every unvisited node (handles disconnected components)
            if (color[i] == 0 && dfs(adj, i, color, postOrder)) {
                return new int[]{}; // cycle detected
            }
        }

        // WHY: reverse postorder = topological order
        // INTERVIEW TIP: postorder finishes deepest dependencies first → reverse gives valid order
        int[] result = new int[numCourses];
        for (int i = 0; i < numCourses; i++) {
            result[i] = postOrder.get(numCourses - 1 - i);
        }
        return result;
    }

    private static boolean dfs(List<List<Integer>> adj, int node,
                               int[] color, List<Integer> postOrder) {
        color[node] = 1; // GRAY — in current path

        for (int neighbor : adj.get(node)) {
            if (color[neighbor] == 1) return true; // WHY: back edge → cycle
            if (color[neighbor] == 0 && dfs(adj, neighbor, color, postOrder)) return true;
        }

        color[node] = 2; // BLACK — done
        postOrder.add(node); // WHY: add to postorder AFTER all descendants processed
        return false;
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Standard DAG
        int[] r1 = findOrder(4, new int[][]{{1,0},{2,0},{3,1},{3,2}});
        System.out.println("Test 1: " + Arrays.toString(r1));
        // [0,1,2,3] or [0,2,1,3]

        // Test 2: Cycle
        int[] r2 = findOrder(2, new int[][]{{0,1},{1,0}});
        System.out.println("Test 2 (expect []): " + Arrays.toString(r2));

        // Test 3: No prerequisites
        int[] r3 = findOrder(3, new int[][]{});
        System.out.println("Test 3: " + Arrays.toString(r3));

        // Test 4: Single course
        int[] r4 = findOrder(1, new int[][]{});
        System.out.println("Test 4 (expect [0]): " + Arrays.toString(r4));

        // Test 5: Linear chain
        int[] r5 = findOrder(4, new int[][]{{1,0},{2,1},{3,2}});
        System.out.println("Test 5 (expect [0,1,2,3]): " + Arrays.toString(r5));

        // Test 6: DFS version
        int[] r6 = findOrderDFS(4, new int[][]{{1,0},{2,0},{3,1},{3,2}});
        System.out.println("\nDFS Test: " + Arrays.toString(r6));

        // Test 7: DFS — cycle
        int[] r7 = findOrderDFS(2, new int[][]{{0,1},{1,0}});
        System.out.println("DFS cycle (expect []): " + Arrays.toString(r7));
    }
}
