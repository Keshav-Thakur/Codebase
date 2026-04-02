/*
 * PROBLEM: 226. Invert Binary Tree (Easy)
 * Given the root of a binary tree, invert the tree (mirror it)
 * and return its root.
 * 
 * Example:
 *     4              4
 *    / \    →       / \
 *   2   7         7   2
 *  / \ / \       / \ / \
 * 1  3 6  9     9  6 3  1
 *
 * BRUTE FORCE:
 * - BFS/DFS traversal, at each node swap left and right children
 * - Same as optimal — this problem has a clean recursive solution
 * - Time: O(N), Space: O(N) for queue or O(H) for recursion stack
 *
 * OPTIMAL APPROACH (DFS Recursive):
 * - Base case: if node is null, return null
 * - Recursively invert left subtree and right subtree
 * - Swap the left and right children
 * - Return the root
 * - Time: O(N) — visit every node once
 * - Space: O(H) — recursion stack, H = height (log N balanced, N skewed)
 *
 * DRY RUN: Tree = [4, 2, 7, 1, 3, 6, 9]
 * invert(4): swap children → left=invert(7), right=invert(2)
 *   invert(7): swap → left=invert(9), right=invert(6)
 *     invert(9): null children → return 9
 *     invert(6): null children → return 6
 *     7.left=9, 7.right=6 → return 7
 *   invert(2): swap → left=invert(3), right=invert(1)
 *     invert(3): return 3
 *     invert(1): return 1
 *     2.left=3, 2.right=1 → return 2
 * 4.left=7, 4.right=2 → return 4
 * Result: [4, 7, 2, 9, 6, 3, 1] ✓
 *
 * EDGE CASES:
 * - Empty tree (null root) → return null
 * - Single node → return that node (no children to swap)
 * - Already symmetric tree → inversion produces same tree
 * - Skewed tree (only left or right children) → flips to other side
 *
 * INTERVIEW TIPS:
 * - This is THE classic recursion warm-up question
 * - Mention both DFS (recursive) and BFS (iterative) approaches
 * - Explain that swap happens AFTER recursive calls (post-order flavor)
 *   or BEFORE — both work since we visit every node regardless
 * - If asked for iterative: use a queue (BFS) or stack (DFS), same swap logic
 */

import java.util.LinkedList;
import java.util.Queue;

public class InvertBinaryTree {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // WHY: Post-order-style DFS — invert children, then swap
    // Either pre-order (swap then recurse) or post-order (recurse then swap) works
    public TreeNode invertTree(TreeNode root) {
        if (root == null) return null; // WHY: base case — nothing to invert

        // WHY: recursively invert both subtrees first
        TreeNode left = invertTree(root.left);
        TreeNode right = invertTree(root.right);

        // WHY: swap the children
        root.left = right;
        root.right = left;

        return root;
    }

    // INTERVIEW TIP: Iterative BFS approach — shows you can think beyond recursion
    public TreeNode invertTreeIterative(TreeNode root) {
        if (root == null) return null;

        Queue<TreeNode> queue = new LinkedList<>();
        queue.add(root);

        while (!queue.isEmpty()) {
            TreeNode node = queue.poll();

            // WHY: swap children at each level
            TreeNode temp = node.left;
            node.left = node.right;
            node.right = temp;

            if (node.left != null) queue.add(node.left);
            if (node.right != null) queue.add(node.right);
        }
        return root;
    }

    // ---- Helper: Build tree from array (BFS order, null = no node) ----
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

    // ---- Helper: Print tree level-order ----
    private static String levelOrder(TreeNode root) {
        if (root == null) return "[]";
        StringBuilder sb = new StringBuilder("[");
        Queue<TreeNode> q = new LinkedList<>();
        q.add(root);
        while (!q.isEmpty()) {
            TreeNode node = q.poll();
            if (node == null) { sb.append("null,"); continue; }
            sb.append(node.val).append(",");
            q.add(node.left);
            q.add(node.right);
        }
        // trim trailing nulls
        String result = sb.toString().replaceAll("(,null)+,$", ",");
        return result.substring(0, result.length() - 1) + "]";
    }

    public static void main(String[] args) {
        InvertBinaryTree sol = new InvertBinaryTree();

        // Test 1: Normal tree
        TreeNode t1 = buildTree(new Integer[]{4, 2, 7, 1, 3, 6, 9});
        System.out.println("Test 1: " + levelOrder(sol.invertTree(t1)));
        // Expected: [4,7,2,9,6,3,1]

        // Test 2: Empty tree
        System.out.println("Test 2: " + levelOrder(sol.invertTree(null)));
        // Expected: []

        // Test 3: Single node
        TreeNode t3 = buildTree(new Integer[]{1});
        System.out.println("Test 3: " + levelOrder(sol.invertTree(t3)));
        // Expected: [1]

        // Test 4: Left-skewed tree
        TreeNode t4 = buildTree(new Integer[]{1, 2, null, 3, null});
        System.out.println("Test 4: " + levelOrder(sol.invertTree(t4)));
        // Expected: [1,null,2,null,3]

        // Test 5: Iterative approach
        TreeNode t5 = buildTree(new Integer[]{4, 2, 7, 1, 3, 6, 9});
        System.out.println("Test 5 (iterative): " + levelOrder(sol.invertTreeIterative(t5)));
        // Expected: [4,7,2,9,6,3,1]
    }
}
