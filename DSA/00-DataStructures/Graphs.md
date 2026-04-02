# 🕸️ Graphs — Quick Reference

## What Is It?
A collection of **vertices (nodes)** connected by **edges**. Can be directed or undirected, weighted or unweighted.

## Types

| Type | Description | Example |
|------|-------------|---------|
| **Undirected** | Edges go both ways | Social network friendships |
| **Directed** | Edges have direction | Web page links, dependencies |
| **Weighted** | Edges have costs | Road distances, network latency |
| **DAG** | Directed Acyclic Graph | Task dependencies, build systems |

## Representations

### Adjacency List (Most Common)
```java
// Unweighted
Map<Integer, List<Integer>> graph = new HashMap<>();
graph.computeIfAbsent(u, k -> new ArrayList<>()).add(v);
graph.computeIfAbsent(v, k -> new ArrayList<>()).add(u); // undirected

// Or with array (when nodes are 0..n-1)
List<List<Integer>> graph = new ArrayList<>();
for (int i = 0; i < n; i++) graph.add(new ArrayList<>());
graph.get(u).add(v);

// Weighted
Map<Integer, List<int[]>> graph = new HashMap<>(); // int[] = {neighbor, weight}
```

### Adjacency Matrix
```java
int[][] graph = new int[n][n];
graph[u][v] = 1;  // unweighted
graph[u][v] = weight;  // weighted
```

| | Adjacency List | Adjacency Matrix |
|--|----------------|-----------------|
| Space | **O(V + E)** | O(V²) |
| Check edge | O(degree) | **O(1)** |
| Find neighbors | **O(degree)** | O(V) |
| Best for | **Sparse graphs** | Dense graphs |

## Core Algorithms

### BFS (Shortest Path in Unweighted Graph)
```java
Queue<Integer> queue = new LinkedList<>();
boolean[] visited = new boolean[n];
queue.offer(start);
visited[start] = true;
int level = 0;

while (!queue.isEmpty()) {
    int size = queue.size();
    for (int i = 0; i < size; i++) {
        int node = queue.poll();
        // process node at distance 'level' from start
        for (int neighbor : graph.get(node)) {
            if (!visited[neighbor]) {
                visited[neighbor] = true;
                queue.offer(neighbor);
            }
        }
    }
    level++;
}
```

### DFS (Explore All Paths)
```java
// Recursive
void dfs(int node, boolean[] visited) {
    visited[node] = true;
    // process node
    for (int neighbor : graph.get(node)) {
        if (!visited[neighbor]) {
            dfs(neighbor, visited);
        }
    }
}

// Iterative (using stack)
Deque<Integer> stack = new ArrayDeque<>();
stack.push(start);
while (!stack.isEmpty()) {
    int node = stack.pop();
    if (visited[node]) continue;
    visited[node] = true;
    for (int neighbor : graph.get(node))
        if (!visited[neighbor]) stack.push(neighbor);
}
```

### Dijkstra (Shortest Path in Weighted Graph)
```java
int[] dist = new int[n];
Arrays.fill(dist, Integer.MAX_VALUE);
dist[start] = 0;
PriorityQueue<int[]> pq = new PriorityQueue<>((a, b) -> a[1] - b[1]); // {node, dist}
pq.offer(new int[]{start, 0});

while (!pq.isEmpty()) {
    int[] curr = pq.poll();
    int u = curr[0], d = curr[1];
    if (d > dist[u]) continue; // already found better
    for (int[] edge : graph.get(u)) {
        int v = edge[0], w = edge[1];
        if (dist[u] + w < dist[v]) {
            dist[v] = dist[u] + w;
            pq.offer(new int[]{v, dist[v]});
        }
    }
}
```

### Topological Sort (Kahn's BFS)
```java
int[] inDegree = new int[n];
for (int u = 0; u < n; u++)
    for (int v : graph.get(u)) inDegree[v]++;

Queue<Integer> queue = new LinkedList<>();
for (int i = 0; i < n; i++)
    if (inDegree[i] == 0) queue.offer(i);

List<Integer> order = new ArrayList<>();
while (!queue.isEmpty()) {
    int node = queue.poll();
    order.add(node);
    for (int neighbor : graph.get(node))
        if (--inDegree[neighbor] == 0) queue.offer(neighbor);
}
// If order.size() != n → CYCLE exists!
```

### Union-Find (Disjoint Set)
```java
int[] parent, rank;
int find(int x) {
    if (parent[x] != x) parent[x] = find(parent[x]); // path compression
    return parent[x];
}
void union(int x, int y) {
    int px = find(x), py = find(y);
    if (px == py) return;
    if (rank[px] < rank[py]) parent[px] = py;      // union by rank
    else if (rank[px] > rank[py]) parent[py] = px;
    else { parent[py] = px; rank[px]++; }
}
```

## When to Use Each Algorithm

| Problem Type | Algorithm |
|-------------|-----------|
| Shortest path (unweighted) | **BFS** |
| Shortest path (weighted, non-negative) | **Dijkstra** |
| Shortest path (negative weights) | **Bellman-Ford** |
| All-pairs shortest | **Floyd-Warshall** |
| Dependency ordering | **Topological Sort** |
| Connected components | **DFS/BFS or Union-Find** |
| Cycle detection (directed) | **DFS (3-color)** |
| Cycle detection (undirected) | **Union-Find or DFS** |
| Minimum spanning tree | **Kruskal's / Prim's** |

## Grid as Graph
```java
// 4-directional movement
int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
for (int[] d : dirs) {
    int nr = row + d[0], nc = col + d[1];
    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && grid[nr][nc] == target)
        // process neighbor
}
```

## Interview Gotchas
- **Build the graph first** — many problems give edge lists, convert to adjacency list
- **Visited set** — ALWAYS track visited nodes to avoid infinite loops
- **BFS for shortest** — DFS does NOT guarantee shortest path in unweighted graphs
- **Dijkstra needs non-negative weights** — use Bellman-Ford for negative
- **Topological sort only for DAGs** — cycle = no valid ordering
