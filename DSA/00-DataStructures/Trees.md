# 🌳 Trees — Quick Reference

## What Is It?
A **hierarchical data structure** with a root node, where each node has zero or more children. No cycles allowed.

## Types of Trees

| Type | Description | Key Property |
|------|-------------|-------------|
| **Binary Tree** | Each node has ≤ 2 children | General structure |
| **BST** | Left < Root < Right | O(log N) search if balanced |
| **Balanced BST** | Height = O(log N) | AVL, Red-Black |
| **Complete BT** | All levels full except last (filled left) | Used for heaps |
| **Full BT** | Every node has 0 or 2 children | — |
| **Perfect BT** | All leaves at same level, all internal nodes have 2 children | 2^h - 1 nodes |

## Operations & Complexity

| Operation | BST (avg) | BST (worst) | Balanced BST |
|-----------|-----------|-------------|-------------|
| Search | **O(log N)** | O(N) | **O(log N)** |
| Insert | **O(log N)** | O(N) | **O(log N)** |
| Delete | **O(log N)** | O(N) | **O(log N)** |
| Traversal | O(N) | O(N) | O(N) |

## Java Node Definition
```java
class TreeNode {
    int val;
    TreeNode left, right;
    TreeNode(int val) { this.val = val; }
}
```

## Java Built-in: TreeMap / TreeSet
```java
TreeMap<Integer, String> map = new TreeMap<>();  // sorted by key
TreeSet<Integer> set = new TreeSet<>();          // sorted set
map.floorKey(5);     // largest key ≤ 5
map.ceilingKey(5);   // smallest key ≥ 5
map.firstKey();      // minimum
map.lastKey();       // maximum
map.subMap(2, 8);    // keys in range [2, 8)
```

## Tree Traversals

### DFS Traversals
```java
// INORDER (Left → Root → Right) — gives sorted order for BST!
void inorder(TreeNode node) {
    if (node == null) return;
    inorder(node.left);
    process(node.val);     // ← process here
    inorder(node.right);
}

// PREORDER (Root → Left → Right) — used for serialization
void preorder(TreeNode node) {
    if (node == null) return;
    process(node.val);     // ← process here
    preorder(node.left);
    preorder(node.right);
}

// POSTORDER (Left → Right → Root) — used for deletion, bottom-up
void postorder(TreeNode node) {
    if (node == null) return;
    postorder(node.left);
    postorder(node.right);
    process(node.val);     // ← process here
}
```

### BFS (Level Order Traversal)
```java
Queue<TreeNode> queue = new LinkedList<>();
queue.offer(root);
while (!queue.isEmpty()) {
    int size = queue.size(); // nodes in current level
    for (int i = 0; i < size; i++) {
        TreeNode node = queue.poll();
        process(node.val);
        if (node.left != null) queue.offer(node.left);
        if (node.right != null) queue.offer(node.right);
    }
}
```

## Essential Tree Patterns

### Max Depth
```java
int maxDepth(TreeNode root) {
    if (root == null) return 0;
    return 1 + Math.max(maxDepth(root.left), maxDepth(root.right));
}
```

### Validate BST
```java
boolean isValidBST(TreeNode node, long min, long max) {
    if (node == null) return true;
    if (node.val <= min || node.val >= max) return false;
    return isValidBST(node.left, min, node.val)
        && isValidBST(node.right, node.val, max);
}
// Call: isValidBST(root, Long.MIN_VALUE, Long.MAX_VALUE)
```

### Lowest Common Ancestor
```java
TreeNode lca(TreeNode root, TreeNode p, TreeNode q) {
    if (root == null || root == p || root == q) return root;
    TreeNode left = lca(root.left, p, q);
    TreeNode right = lca(root.right, p, q);
    if (left != null && right != null) return root; // found in both subtrees
    return left != null ? left : right;
}
```

## When to Use
✅ **Hierarchical data** — file systems, org charts  
✅ **BST for sorted data** — O(log N) search/insert  
✅ **Binary decisions** — each node chooses left or right  
✅ **Recursion practice** — most tree problems are recursive  

## Key Formulas
- **Height of balanced tree**: `h = log₂(N)`
- **Nodes in perfect tree**: `N = 2^h - 1`
- **Leaves in perfect tree**: `2^(h-1)`
- **Max nodes at level k**: `2^k`

## Interview Gotchas
- **Base case** — always handle `null` node first
- **Return type** — decide if you return value (bottom-up) or pass state (top-down)
- **BST property** — it's `left < root < right` for ENTIRE subtree, not just immediate children
- **Use long for BST bounds** — `Integer.MIN_VALUE` can be a valid node value
- **DFS vs BFS** — DFS for path/depth problems, BFS for level-by-level
