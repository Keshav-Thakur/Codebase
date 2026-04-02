/*
 * PROBLEM: 236. Lowest Common Ancestor of a Binary Tree (Medium)
 * Given a binary tree and two nodes p and q, find their lowest common ancestor.
 * LCA = deepest node that is an ancestor of both p and q (a node can be its own ancestor).
 *
 * Also covers: 235. LCA of a Binary Search Tree (Easy)
 *
 * Example:
 *        3
 *       / \
 *      5   1
 *     / \ / \
 *    6  2 0  8
 *      / \
 *     7   4
 * LCA(5, 1) = 3, LCA(5, 4) = 5
 *
 * BRUTE FORCE:
 * - Find path from root to p and root to q
 * - Compare paths, last common node is LCA
 * - Time: O(N), Space: O(N) for paths
 *
 * OPTIMAL APPROACH (Post-order DFS — #236 General BT):
 * - Base case: null → null, node == p or q → return node
 * - Recurse left and right
 * - If both return non-null → current node is LCA (split point)
 * - If only one side returns non-null → propagate that result up
 * - Time: O(N), Space: O(H)
 *
 * BST VARIANT (#235):
 * - If both p, q < root → LCA is in left subtree
 * - If both p, q > root → LCA is in right subtree
 * - Otherwise → root is the split point (LCA)
 * - Time: O(H), Space: O(1) iterative
 *
 * DRY RUN: Tree above, p=5, q=4
 * lca(3, 5, 4):
 *   lca(5, 5, 4): node==p → return 5
 *   lca(1, 5, 4):
 *     lca(0) → null, lca(8) → null → return null
 *   left=5, right=null → return 5
 * Result: 5 ✓ (5 is ancestor of 4)
 *
 * EDGE CASES:
 * - p is ancestor of q → p is LCA
 * - p and q are the same node → that node is LCA
 * - p and q are in different subtrees → root of their split is LCA
 * - p or q is the root → root is LCA
 *
 * INTERVIEW TIPS:
 * - Ask: "Is this a BST or general binary tree?" — changes approach significantly
 * - For general BT: post-order DFS, checking if children found on both sides
 * - For BST: exploit ordering property for O(H) solution
 * - Common follow-up: "What if nodes might not exist in tree?"
 *   → Need two booleans to track if p and q were actually found
 */

import java.util.LinkedList;
import java.util.Queue;

public class LowestCommonAncestor {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // ---- #236: General Binary Tree LCA ----
    // WHY: Post-order DFS — find p and q in subtrees, propagate results up
    public TreeNode lowestCommonAncestor(TreeNode root, TreeNode p, TreeNode q) {
        // WHY: base case — reached null or found one of the targets
        if (root == null || root == p || root == q) return root;

        // WHY: search both subtrees (post-order: process children first)
        TreeNode left = lowestCommonAncestor(root.left, p, q);
        TreeNode right = lowestCommonAncestor(root.right, p, q);

        // WHY: if both sides returned non-null, p and q are in different subtrees
        // → current node is the split point = LCA
        if (left != null && right != null) return root;

        // WHY: if only one side found something, propagate it up
        // INTERVIEW TIP: this handles the case where p is ancestor of q
        return left != null ? left : right;
    }

    // ---- #235: BST LCA — exploit sorted property ----
    // WHY: In BST, we can use value comparison to navigate directly to LCA
    public TreeNode lcaBST(TreeNode root, TreeNode p, TreeNode q) {
        TreeNode curr = root;
        while (curr != null) {
            // WHY: both targets smaller → LCA must be in left subtree
            if (p.val < curr.val && q.val < curr.val) {
                curr = curr.left;
            }
            // WHY: both targets larger → LCA must be in right subtree
            else if (p.val > curr.val && q.val > curr.val) {
                curr = curr.right;
            }
            // WHY: split point found — one is left, one is right (or one equals curr)
            else {
                return curr;
            }
        }
        return null;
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

    // Helper: find node by value
    private static TreeNode findNode(TreeNode root, int val) {
        if (root == null) return null;
        if (root.val == val) return root;
        TreeNode left = findNode(root.left, val);
        return left != null ? left : findNode(root.right, val);
    }

    public static void main(String[] args) {
        LowestCommonAncestor sol = new LowestCommonAncestor();

        // --- General Binary Tree Tests (#236) ---
        // Tree: [3,5,1,6,2,0,8,null,null,7,4]
        TreeNode t1 = buildTree(new Integer[]{3, 5, 1, 6, 2, 0, 8, null, null, 7, 4});

        // Test 1: p=5, q=1 → LCA=3
        TreeNode p1 = findNode(t1, 5), q1 = findNode(t1, 1);
        System.out.println("Test 1 (LCA 5,1): " + sol.lowestCommonAncestor(t1, p1, q1).val);
        // Expected: 3

        // Test 2: p=5, q=4 → LCA=5
        TreeNode p2 = findNode(t1, 5), q2 = findNode(t1, 4);
        System.out.println("Test 2 (LCA 5,4): " + sol.lowestCommonAncestor(t1, p2, q2).val);
        // Expected: 5

        // Test 3: p=7, q=4 → LCA=2
        TreeNode p3 = findNode(t1, 7), q3 = findNode(t1, 4);
        System.out.println("Test 3 (LCA 7,4): " + sol.lowestCommonAncestor(t1, p3, q3).val);
        // Expected: 2

        // --- BST Tests (#235) ---
        // BST: [6,2,8,0,4,7,9,null,null,3,5]
        TreeNode bst = buildTree(new Integer[]{6, 2, 8, 0, 4, 7, 9, null, null, 3, 5});

        // Test 4: BST p=2, q=8 → LCA=6
        TreeNode bp1 = findNode(bst, 2), bq1 = findNode(bst, 8);
        System.out.println("Test 4 (BST LCA 2,8): " + sol.lcaBST(bst, bp1, bq1).val);
        // Expected: 6

        // Test 5: BST p=2, q=4 → LCA=2
        TreeNode bp2 = findNode(bst, 2), bq2 = findNode(bst, 4);
        System.out.println("Test 5 (BST LCA 2,4): " + sol.lcaBST(bst, bp2, bq2).val);
        // Expected: 2

        // Test 6: BST p=3, q=5 → LCA=4
        TreeNode bp3 = findNode(bst, 3), bq3 = findNode(bst, 5);
        System.out.println("Test 6 (BST LCA 3,5): " + sol.lcaBST(bst, bp3, bq3).val);
        // Expected: 4
    }
}
