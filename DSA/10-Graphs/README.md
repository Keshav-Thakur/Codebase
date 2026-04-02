# Graphs

## Core Concepts

### Graph Representations
- **Adjacency List**: `Map<Integer, List<Integer>>` or `List<List<Integer>>` — O(V+E) space, best for sparse graphs
- **Adjacency Matrix**: `boolean[V][V]` — O(V²) space, best for dense graphs, O(1) edge lookup
- **Edge List**: `List<int[]>` — simple but O(E) lookup, useful for Union-Find
- **Implicit Graph (Grid)**: `char[][]` or `int[][]` — adjacency defined by 4/8 neighbors

### BFS vs DFS

| Aspect | BFS | DFS |
|--------|-----|-----|
| Data Structure | Queue | Stack / Recursion |
| Explores | Level by level | Branch by branch |
| Shortest Path? | Yes (unweighted) | No |
| Space | O(width) | O(depth) |
| Use When | Shortest path, level-order, multi-source | Connectivity, cycle detection, backtracking |

### Topological Sort (DAG only)
- **Kahn's BFS**: Track in-degrees → enqueue nodes with in-degree 0 → process, decrement neighbors' in-degree → repeat
- **DFS**: Post-order traverse → reverse gives topo order. Use 3-color (white/gray/black) to detect cycles
- If processed count ≠ total nodes → cycle exists

### Union-Find (Disjoint Set Union)
```
find(x):                          // Path compression
    if parent[x] != x:
        parent[x] = find(parent[x])
    return parent[x]

union(x, y):                      // Union by rank
    rootX, rootY = find(x), find(y)
    if rootX == rootY: return false
    attach smaller tree under larger
    decrement component count
    return true
```

### Multi-Source BFS
- Enqueue ALL sources at time 0 → BFS normally
- Distance from each cell = distance to nearest source
- Classic for: rotten oranges, 01 matrix, shortest bridge

## Key Patterns

| Pattern | When to Use | Example |
|---------|------------|---------|
| Grid DFS/BFS | Connected region in matrix | Number of Islands |
| HashMap clone | Deep copy graph | Clone Graph |
| Reverse BFS from borders | Reachability from boundary | Pacific Atlantic Water Flow |
| Topological Sort (Kahn's) | Ordering with prerequisites | Course Schedule I & II |
| Multi-source BFS | Simultaneous spread from multiple points | Rotten Oranges |
| Union-Find | Dynamic connectivity, count components | Connected Components |

## Complexity Cheat Sheet

| Algorithm | Time | Space |
|-----------|------|-------|
| BFS / DFS (adj list) | O(V + E) | O(V) |
| BFS / DFS (grid) | O(M × N) | O(M × N) |
| Topological Sort | O(V + E) | O(V + E) |
| Union-Find (optimized) | O(α(N)) per op ≈ O(1) | O(N) |

## Problems

| # | Problem | Difficulty | Key Technique |
|---|---------|-----------|---------------|
| 1 | [Number of Islands](NumberOfIslands.java) | Medium | DFS/BFS flood fill on grid |
| 2 | [Clone Graph](CloneGraph.java) | Medium | BFS/DFS + HashMap old→new |
| 3 | [Pacific Atlantic Water Flow](PacificAtlanticWaterFlow.java) | Medium | Reverse BFS/DFS from ocean borders |
| 4 | [Course Schedule](CourseSchedule.java) | Medium | Topological sort — cycle detection |
| 5 | [Course Schedule II](CourseScheduleII.java) | Medium | Topological sort — return order |
| 6 | [Rotten Oranges](RottenOranges.java) | Medium | Multi-source BFS |
| 7 | [Number of Connected Components](NumberOfConnectedComponents.java) | Medium | Union-Find with path compression |

## Interview Tips
- **Always clarify**: Directed vs undirected? Weighted? Can there be cycles? 0-indexed or 1-indexed?
- **Grid = implicit graph**: Rows×Cols nodes, up to 4 edges per cell. No need to build adjacency list.
- **BFS for shortest path** in unweighted graphs — interviewers love asking "why not DFS?"
- **Topological sort only works on DAGs** — if asked on a graph that may have cycles, detect and handle.
- **Union-Find vs DFS**: Both solve connectivity. Union-Find shines when edges added dynamically.
