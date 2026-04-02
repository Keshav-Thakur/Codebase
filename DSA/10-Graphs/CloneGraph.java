/*
 * PROBLEM: Clone Graph (LeetCode #133) — Medium
 * Given a reference of a node in a connected undirected graph,
 * return a deep copy (clone) of the graph. Each node has a val
 * and a list of neighbors.
 *
 * BRUTE FORCE:
 *   Traverse graph, collect all nodes, then create new nodes and
 *   manually reconstruct edges. Two-pass approach works but messy
 *   without a clean mapping structure.
 *
 * OPTIMAL APPROACH — BFS with HashMap (old → new):
 *   1. Create a HashMap mapping original_node → cloned_node.
 *   2. Start BFS from the given node. Clone it, put in map + queue.
 *   3. For each node dequeued, iterate its neighbors:
 *      - If neighbor not in map → clone it, add to map + queue.
 *      - Add the CLONED neighbor to the CLONED node's neighbor list.
 *   4. The map ensures each node is cloned exactly once.
 *
 *   Time:  O(V + E) — visit every node and edge once
 *   Space: O(V) — HashMap stores V cloned nodes + BFS queue
 *
 * DRY RUN:
 *   Graph: 1 -- 2
 *          |    |
 *          4 -- 3
 *
 *   Start: node 1
 *   map = {1 → 1'}, queue = [1]
 *   Process 1: neighbors [2, 4]
 *     2 not in map → clone 2', map = {1→1', 2→2'}, queue = [2]
 *     4 not in map → clone 4', map = {..., 4→4'}, queue = [2, 4]
 *     1'.neighbors = [2', 4']
 *   Process 2: neighbors [1, 3]
 *     1 in map → skip clone. 2'.neighbors += [1']
 *     3 not in map → clone 3', queue = [4, 3]
 *     2'.neighbors += [3']
 *   Process 4: neighbors [1, 3]
 *     1 in map → 4'.neighbors += [1']
 *     3 in map → 4'.neighbors += [3']
 *   Process 3: neighbors [2, 4]
 *     2 in map → 3'.neighbors += [2']
 *     4 in map → 3'.neighbors += [4']
 *   Return map.get(node) = 1' ✓
 *
 * EDGE CASES:
 *   - null input → return null
 *   - Single node, no neighbors → return clone of single node
 *   - Self-loop → node's neighbor list includes itself
 *   - Already visited node appears as neighbor → use map to avoid re-cloning
 *
 * INTERVIEW TIPS:
 *   - HashMap is the KEY insight — it serves as both "visited" set and old→new mapping.
 *   - DFS recursive version is shorter but BFS is easier to reason about in interviews.
 *   - Clarify: are node values unique? (Yes, per problem constraints.)
 *   - This pattern generalizes to deep copying any linked structure.
 */

import java.util.*;

public class CloneGraph {

    // ===================== NODE DEFINITION =====================
    static class Node {
        public int val;
        public List<Node> neighbors;

        public Node(int val) {
            this.val = val;
            this.neighbors = new ArrayList<>();
        }
    }

    // ===================== BFS SOLUTION =====================
    public static Node cloneGraph(Node node) {
        if (node == null) return null;

        // WHY: HashMap serves dual purpose — visited check + old→new mapping
        Map<Node, Node> map = new HashMap<>();
        Queue<Node> queue = new LinkedList<>();

        // WHY: clone the starting node and seed the BFS
        Node clone = new Node(node.val);
        map.put(node, clone);
        queue.offer(node);

        while (!queue.isEmpty()) {
            Node current = queue.poll();

            for (Node neighbor : current.neighbors) {
                if (!map.containsKey(neighbor)) {
                    // WHY: first time seeing this neighbor — clone it
                    map.put(neighbor, new Node(neighbor.val));
                    queue.offer(neighbor);
                }
                // WHY: link the CLONED current to the CLONED neighbor
                // INTERVIEW TIP: always use map.get() to reference cloned versions
                map.get(current).neighbors.add(map.get(neighbor));
            }
        }

        return map.get(node);
    }

    // ===================== DFS SOLUTION =====================
    public static Node cloneGraphDFS(Node node) {
        if (node == null) return null;
        return dfs(node, new HashMap<>());
    }

    private static Node dfs(Node node, Map<Node, Node> map) {
        // WHY: if already cloned, return the clone — prevents infinite loops
        if (map.containsKey(node)) return map.get(node);

        Node clone = new Node(node.val);
        // INTERVIEW TIP: put in map BEFORE recursing to handle cycles
        map.put(node, clone);

        for (Node neighbor : node.neighbors) {
            clone.neighbors.add(dfs(neighbor, map));
        }
        return clone;
    }

    // ======================== TESTS ========================
    private static Node buildGraph(int[][] adjList) {
        if (adjList.length == 0) return null;
        Node[] nodes = new Node[adjList.length + 1];
        for (int i = 1; i <= adjList.length; i++) nodes[i] = new Node(i);
        for (int i = 1; i <= adjList.length; i++) {
            for (int neighbor : adjList[i - 1]) {
                nodes[i].neighbors.add(nodes[neighbor]);
            }
        }
        return nodes[1];
    }

    private static String graphToString(Node node) {
        if (node == null) return "null";
        Map<Integer, List<Integer>> adj = new TreeMap<>();
        Queue<Node> q = new LinkedList<>();
        Set<Integer> visited = new HashSet<>();
        q.offer(node);
        visited.add(node.val);
        while (!q.isEmpty()) {
            Node curr = q.poll();
            List<Integer> nList = new ArrayList<>();
            for (Node n : curr.neighbors) {
                nList.add(n.val);
                if (visited.add(n.val)) q.offer(n);
            }
            adj.put(curr.val, nList);
        }
        return adj.toString();
    }

    public static void main(String[] args) {
        // Test 1: Square graph 1-2-3-4
        int[][] adj1 = {{2, 4}, {1, 3}, {2, 4}, {1, 3}};
        Node original = buildGraph(adj1);
        Node cloned = cloneGraph(original);
        System.out.println("Original: " + graphToString(original));
        System.out.println("Clone:    " + graphToString(cloned));
        System.out.println("Different objects? " + (original != cloned));

        // Test 2: Single node
        Node single = new Node(1);
        Node singleClone = cloneGraph(single);
        System.out.println("\nSingle node clone val: " + singleClone.val
                + ", neighbors: " + singleClone.neighbors.size());

        // Test 3: Null input
        System.out.println("Null clone: " + cloneGraph(null));

        // Test 4: DFS version on square graph
        Node original2 = buildGraph(adj1);
        Node clonedDFS = cloneGraphDFS(original2);
        System.out.println("\nDFS clone: " + graphToString(clonedDFS));
    }
}
