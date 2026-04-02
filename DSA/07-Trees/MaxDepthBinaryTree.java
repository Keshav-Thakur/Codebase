/*
 * PROBLEM: 104. Maximum Depth of Binary Tree (Easy)
 * Given the root of a binary tree, return its maximum depth.
 * Maximum depth = number of nodes along the longest path from root to leaf.
 *
 * Example:
 *     3
 *    / \
 *   9  20
 *      / \
 *     15  7
 * Output: 3
 *
 * BRUTE FORCE:
 * - BFS level-order traversal, count levels
 * - Time: O(N), Space: O(N) for the queue
 *
 * OPTIMAL APPROACH (DFS Recursive):
 * - Base case: null node → depth 0
 * - Recursive: 1 + max(maxDepth(left), maxDepth(right))
 * - Time: O(N) — visit every node
 * - Space: O(H) — recursion stack depth
 *
 * DRY RUN: Tree = [3, 9, 20, null, null, 15, 7]
 * maxDepth(3):
 *   maxDepth(9):
 *     maxDepth(null) = 0, maxDepth(null) = 0
 *     return 1 + max(0,0) = 1
 *   maxDepth(20):
 *     maxDepth(15): return 1
 *     maxDepth(7): return 1
 *     return 1 + max(1,1) = 2
 *   return 1 + max(1,2) = 3 ✓
 *
 * EDGE CASES:
 * - Empty tree → 0
 * - Single node → 1
 * - Skewed tree (linked list) → depth = N
 * - Perfectly balanced → depth = log₂(N) + 1
 *
 * INTERVIEW TIPS:
 * - One of the simplest tree recursion problems — nail the base case
 * - Know both DFS (recursive) and BFS (iterative) approaches
 * - BFS approach: count number of levels processed
 * - Clarify: depth = edges or nodes? LeetCode counts nodes
 */

import java.util.LinkedList;
import java.util.Queue;

public class MaxDepthBinaryTree {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // WHY: Classic DFS — depth of tree = 1 + max depth of its subtrees
    public int maxDepth(TreeNode root) {
        if (root == null) return 0; // WHY: base case — no node means depth 0

        int leftDepth = maxDepth(root.left);
        int rightDepth = maxDepth(root.right);

        return 1 + Math.max(leftDepth, rightDepth); // WHY: current node adds 1 to the deeper subtree
    }

    // INTERVIEW TIP: BFS approach — count levels instead of recursion
    public int maxDepthBFS(TreeNode root) {
        if (root == null) return 0;

        Queue<TreeNode> queue = new LinkedList<>();
        queue.add(root);
        int depth = 0;

        while (!queue.isEmpty()) {
            int size = queue.size(); // WHY: process one full level at a time
            depth++;
            for (int i = 0; i < size; i++) {
                TreeNode node = queue.poll();
                if (node.left != null) queue.add(node.left);
                if (node.right != null) queue.add(node.right);
            }
        }
        return depth;
    }

    // INTERVIEW TIP: Iterative DFS using stack — good to mention as alternative
    public int maxDepthIterativeDFS(TreeNode root) {
        if (root == null) return 0;

        java.util.Stack<int[]> stack = new java.util.Stack<>(); // WHY: store node reference index + depth
        // Using a parallel approach with Stack of Object pairs
        java.util.Stack<TreeNode> nodeStack = new java.util.Stack<>();
        java.util.Stack<Integer> depthStack = new java.util.Stack<>();
        nodeStack.push(root);
        depthStack.push(1);
        int maxDepth = 0;

        while (!nodeStack.isEmpty()) {
            TreeNode node = nodeStack.pop();
            int d = depthStack.pop();
            maxDepth = Math.max(maxDepth, d);

            if (node.left != null) {
                nodeStack.push(node.left);
                depthStack.push(d + 1);
            }
            if (node.right != null) {
                nodeStack.push(node.right);
                depthStack.push(d + 1);
            }
        }
        return maxDepth;
    }

    // ---- Helper ----
    private static TreeNode buildTree(Integer[] arr) {
        if (arr == null || arr.length == 0 || arr[0] == null) return null;
        TreeNode root = new TreeNode(arr[0]);
        Queue<TreeNode> q = new LinkedList<>();
        q.add(root);
        int i = 1;
        while (i < arr.length) {
            TreeNode curr = q.poll();
            if (i < arr.length && arr[i] != null) {
                curr.left = new TreeNode(arr[i]);
                q.add(curr.left);
            }
            i++;
            if (i < arr.length && arr[i] != null) {
                curr.right = new TreeNode(arr[i]);
                q.add(curr.right);
            }
            i++;
        }
        return root;
    }

    public static void main(String[] args) {
        MaxDepthBinaryTree sol = new MaxDepthBinaryTree();

        // Test 1: Normal tree — depth 3
        TreeNode t1 = buildTree(new Integer[]{3, 9, 20, null, null, 15, 7});
        System.out.println("Test 1 (DFS): " + sol.maxDepth(t1)); // Expected: 3

        // Test 2: Empty tree
        System.out.println("Test 2: " + sol.maxDepth(null)); // Expected: 0

        // Test 3: Single node
        TreeNode t3 = buildTree(new Integer[]{1});
        System.out.println("Test 3: " + sol.maxDepth(t3)); // Expected: 1

        // Test 4: Skewed tree
        TreeNode t4 = buildTree(new Integer[]{1, 2, null, 3, null, 4, null});
        System.out.println("Test 4 (skewed): " + sol.maxDepth(t4)); // Expected: 4

        // Test 5: BFS approach
        TreeNode t5 = buildTree(new Integer[]{3, 9, 20, null, null, 15, 7});
        System.out.println("Test 5 (BFS): " + sol.maxDepthBFS(t5)); // Expected: 3

        // Test 6: Iterative DFS
        TreeNode t6 = buildTree(new Integer[]{3, 9, 20, null, null, 15, 7});
        System.out.println("Test 6 (Iterative DFS): " + sol.maxDepthIterativeDFS(t6)); // Expected: 3
    }
}
