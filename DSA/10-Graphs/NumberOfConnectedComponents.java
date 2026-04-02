/*
 * PROBLEM: Number of Connected Components in an Undirected Graph (LeetCode #323) — Medium
 * Given n nodes labeled 0 to n-1 and a list of undirected edges,
 * return the number of connected components in the graph.
 *
 * BRUTE FORCE:
 *   For each unvisited node, run DFS/BFS to find its connected component.
 *   Count how many times you start a new DFS. This is actually already
 *   optimal at O(V+E), but Union-Find is an alternative with amortized O(1) per edge.
 *
 * OPTIMAL APPROACH 1 — Union-Find (Disjoint Set Union):
 *   1. Initialize: each node is its own parent, rank = 0, components = n.
 *   2. For each edge [u, v], call union(u, v).
 *      - find(u) and find(v) with PATH COMPRESSION.
 *      - If same root → already connected, skip. Else → merge by RANK, decrement components.
 *   3. Return final component count.
 *
 *   Time:  O(E × α(N)) ≈ O(E) — α is inverse Ackermann, practically constant
 *   Space: O(N) for parent and rank arrays
 *
 * OPTIMAL APPROACH 2 — DFS:
 *   Build adjacency list, iterate nodes, DFS from each unvisited node.
 *   Each DFS start = one component.
 *   Time: O(V + E), Space: O(V + E)
 *
 * DRY RUN (Union-Find):
 *   n=5, edges=[[0,1],[1,2],[3,4]]
 *
 *   Initial: parent=[0,1,2,3,4], rank=[0,0,0,0,0], components=5
 *
 *   Edge [0,1]: find(0)=0, find(1)=1, different → union. parent=[0,0,2,3,4], comp=4
 *   Edge [1,2]: find(1)→find(0)=0, find(2)=2, different → union. parent=[0,0,0,3,4], comp=3
 *   Edge [3,4]: find(3)=3, find(4)=4, different → union. parent=[0,0,0,3,3], comp=2
 *
 *   Return 2 ✓ (components: {0,1,2} and {3,4})
 *
 * DRY RUN (DFS):
 *   n=5, adj: 0→[1], 1→[0,2], 2→[1], 3→[4], 4→[3]
 *   visited = [F,F,F,F,F]
 *
 *   i=0: not visited → DFS(0) visits 0,1,2. count=1
 *   i=1: visited, skip
 *   i=2: visited, skip
 *   i=3: not visited → DFS(3) visits 3,4. count=2
 *   i=4: visited, skip
 *   Return 2 ✓
 *
 * EDGE CASES:
 *   - n=1, no edges → 1 (single node = one component)
 *   - n=5, no edges → 5 (each node is its own component)
 *   - Fully connected graph → 1
 *   - Self-loops → union with self = no change (already same component)
 *
 * INTERVIEW TIPS:
 *   - Union-Find is the "textbook" solution — interviewers expect it for this problem.
 *   - ALWAYS implement both path compression AND union by rank — mention time complexity.
 *   - α(N) = inverse Ackermann function, practically ≤ 5 for any realistic N.
 *   - DFS approach is simpler but Union-Find is better when edges arrive dynamically.
 *   - Know when to use Union-Find vs DFS: static graph → either; dynamic edges → Union-Find.
 */

import java.util.*;

public class NumberOfConnectedComponents {

    // ===================== UNION-FIND =====================
    private static int[] parent;
    private static int[] rank;

    public static int countComponents(int n, int[][] edges) {
        parent = new int[n];
        rank = new int[n];
        int components = n;

        // WHY: initially each node is its own parent (self-loop = isolated component)
        for (int i = 0; i < n; i++) parent[i] = i;

        for (int[] edge : edges) {
            // WHY: each successful union merges two components → decrement count
            if (union(edge[0], edge[1])) {
                components--;
            }
        }
        return components;
    }

    private static int find(int x) {
        // WHY: path compression — point every node directly to root
        // INTERVIEW TIP: this flattens the tree, making future finds O(1)
        if (parent[x] != x) {
            parent[x] = find(parent[x]);
        }
        return parent[x];
    }

    private static boolean union(int x, int y) {
        int rootX = find(x), rootY = find(y);

        // WHY: same root = already in same component, no merge needed
        if (rootX == rootY) return false;

        // WHY: union by rank — attach shorter tree under taller tree
        // INTERVIEW TIP: keeps tree balanced → find stays near O(1)
        if (rank[rootX] < rank[rootY]) {
            parent[rootX] = rootY;
        } else if (rank[rootX] > rank[rootY]) {
            parent[rootY] = rootX;
        } else {
            parent[rootY] = rootX;
            rank[rootX]++;
        }
        return true;
    }

    // ===================== DFS APPROACH =====================
    public static int countComponentsDFS(int n, int[][] edges) {
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());

        // WHY: undirected graph → add edge both directions
        for (int[] edge : edges) {
            adj.get(edge[0]).add(edge[1]);
            adj.get(edge[1]).add(edge[0]);
        }

        boolean[] visited = new boolean[n];
        int components = 0;

        for (int i = 0; i < n; i++) {
            if (!visited[i]) {
                // WHY: each new DFS start = a new connected component
                components++;
                dfs(adj, i, visited);
            }
        }
        return components;
    }

    private static void dfs(List<List<Integer>> adj, int node, boolean[] visited) {
        visited[node] = true;
        for (int neighbor : adj.get(node)) {
            if (!visited[neighbor]) {
                dfs(adj, neighbor, visited);
            }
        }
    }

    // ======================== TESTS ========================
    public static void main(String[] args) {
        // Test 1: Two components
        System.out.println("Test 1 (expect 2): "
                + countComponents(5, new int[][]{{0,1},{1,2},{3,4}}));

        // Test 2: One component (fully connected)
        System.out.println("Test 2 (expect 1): "
                + countComponents(5, new int[][]{{0,1},{1,2},{2,3},{3,4}}));

        // Test 3: No edges — each node isolated
        System.out.println("Test 3 (expect 5): "
                + countComponents(5, new int[][]{}));

        // Test 4: Single node
        System.out.println("Test 4 (expect 1): "
                + countComponents(1, new int[][]{}));

        // Test 5: Triangle + isolated node
        System.out.println("Test 5 (expect 2): "
                + countComponents(4, new int[][]{{0,1},{1,2},{2,0}}));

        // Test 6: All connected via star topology
        System.out.println("Test 6 (expect 1): "
                + countComponents(4, new int[][]{{0,1},{0,2},{0,3}}));

        // DFS approach tests
        System.out.println("\n--- DFS Approach ---");

        // Test 7: Two components (DFS)
        System.out.println("Test 7 (expect 2): "
                + countComponentsDFS(5, new int[][]{{0,1},{1,2},{3,4}}));

        // Test 8: No edges (DFS)
        System.out.println("Test 8 (expect 5): "
                + countComponentsDFS(5, new int[][]{}));

        // Test 9: Fully connected (DFS)
        System.out.println("Test 9 (expect 1): "
                + countComponentsDFS(5, new int[][]{{0,1},{1,2},{2,3},{3,4}}));
    }
}
