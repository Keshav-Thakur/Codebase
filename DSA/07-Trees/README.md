# Trees

## Core Concepts

### Tree Traversals — DFS
- **Preorder** (Root → Left → Right): Used for serialization, copying trees
- **Inorder** (Left → Root → Right): BST gives sorted order
- **Postorder** (Left → Right → Root): Used for deletion, calculating heights

### Tree Traversals — BFS
- **Level-order**: Use queue, process level by level with `queue.size()`
- Foundation for: level averages, zigzag, right view, min depth

### BST Properties
- Left subtree values < node < Right subtree values
- Inorder traversal yields sorted sequence
- Search/Insert/Delete: O(H) where H = log N (balanced) or N (skewed)

### Tree Construction
- Need two traversals to uniquely construct a tree (preorder+inorder or postorder+inorder)
- Preorder first element = root; find in inorder to split left/right

## Key Patterns

| Pattern | When to Use | Example |
|---------|------------|---------|
| Recursive DFS | Most tree problems | Max depth, invert, same tree |
| Pass min/max bounds | Validate structure | Validate BST |
| Post-order return values | Bottom-up computation | Max path sum, LCA |
| BFS with queue | Level-by-level processing | Level order traversal |
| Inorder on BST | Need sorted order | Kth smallest |
| HashMap + recursion | Tree construction | Build from preorder+inorder |

## Complexity Cheat Sheet

| Operation | Balanced BST | Skewed Tree |
|-----------|-------------|-------------|
| Search | O(log N) | O(N) |
| Insert | O(log N) | O(N) |
| Traversal | O(N) | O(N) |
| Space (recursive) | O(log N) stack | O(N) stack |

## Problems

| # | Problem | Difficulty | Key Technique |
|---|---------|-----------|---------------|
| 1 | [Invert Binary Tree](InvertBinaryTree.java) | Easy | Recursion — swap children |
| 2 | [Max Depth of Binary Tree](MaxDepthBinaryTree.java) | Easy | DFS / BFS |
| 3 | [Same Tree](SameTree.java) | Easy | Simultaneous DFS |
| 4 | [Subtree of Another Tree](SubtreeOfAnotherTree.java) | Easy | DFS + Same Tree helper |
| 5 | [Lowest Common Ancestor](LowestCommonAncestor.java) | Medium | Post-order DFS |
| 6 | [Binary Tree Level Order](BinaryTreeLevelOrder.java) | Medium | BFS with queue |
| 7 | [Validate BST](ValidateBST.java) | Medium | Min/max bounds DFS |
| 8 | [Kth Smallest in BST](KthSmallestInBST.java) | Medium | Inorder traversal |
| 9 | [Construct from Preorder & Inorder](ConstructFromPreorderInorder.java) | Medium | Divide & conquer + HashMap |
| 10 | [Binary Tree Max Path Sum](BinaryTreeMaxPathSum.java) | Hard | Post-order + global max |

## Interview Tips
- **Always clarify**: Is it a BST or general binary tree?
- **Null checks first**: Base case `if (root == null)` in every recursive function
- **Think return value**: What does each recursive call return to its parent?
- **Space complexity**: Mention O(H) stack space for recursion (H = log N balanced, N worst case)
- **Iterative alternatives**: Know iterative DFS (stack) and BFS (queue) for follow-ups
