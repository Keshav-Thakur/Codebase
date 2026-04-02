/*
 * PROBLEM: 572. Subtree of Another Tree (Easy)
 * Given roots of two binary trees root and subRoot, return true if there
 * is a subtree of root with the same structure and values as subRoot.
 *
 * Example:
 *       3            4
 *      / \          / \
 *     4   5        1   2
 *    / \
 *   1   2
 * Output: true (subtree rooted at 4 matches subRoot)
 *
 * BRUTE FORCE:
 * - At every node in the main tree, check if the subtree rooted there
 *   is identical to subRoot using isSameTree
 * - Time: O(M × N) where M = nodes in root, N = nodes in subRoot
 * - Space: O(H) recursion stack
 * - This IS the standard approach — hard to beat without advanced techniques
 *
 * OPTIMAL APPROACH (DFS + Same Tree):
 * - Same as brute force — traverse main tree with DFS
 * - At each node, call isSameTree to compare with subRoot
 * - Short-circuits if isSameTree returns true early
 * - Time: O(M × N) worst case
 * - Space: O(M) recursion stack (depth of main tree)
 *
 * ADVANCED: Serialize both trees, use KMP/Rabin-Karp string matching → O(M+N)
 * (Rarely expected in interviews)
 *
 * DRY RUN: root=[3,4,5,1,2], subRoot=[4,1,2]
 * isSubtree(3, [4,1,2]):
 *   isSameTree(3,[4,1,2]) → 3≠4 → false
 *   isSubtree(4, [4,1,2]):
 *     isSameTree(4,[4,1,2]) → 4==4, check children
 *       isSameTree(1,1) → true
 *       isSameTree(2,2) → true
 *     → true! ✓ Return true
 *
 * EDGE CASES:
 * - subRoot is null → true (empty tree is subtree of anything)
 * - root is null, subRoot is not → false
 * - Exact same tree → true
 * - subRoot matches at leaf → true
 * - Values match but structure differs → false
 *
 * INTERVIEW TIPS:
 * - Builds on #100 Same Tree — explicitly mention this connection
 * - Clarify: subtree must include ALL descendants, not just a partial match
 * - Two levels of recursion: outer DFS traverses main tree,
 *   inner isSameTree checks match at each node
 * - Time complexity: O(M×N) — be ready to explain why
 */

import java.util.LinkedList;
import java.util.Queue;

public class SubtreeOfAnotherTree {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    public boolean isSubtree(TreeNode root, TreeNode subRoot) {
        // WHY: empty subtree is always a subtree
        if (subRoot == null) return true;

        // WHY: non-empty subtree can't be found in empty tree
        if (root == null) return false;

        // WHY: check if current node is root of a matching subtree
        if (isSameTree(root, subRoot)) return true;

        // WHY: if not, search in left and right subtrees
        // INTERVIEW TIP: short-circuit OR — returns true as soon as one side matches
        return isSubtree(root.left, subRoot) || isSubtree(root.right, subRoot);
    }

    // WHY: Reuses Same Tree logic (#100) — three base cases
    private boolean isSameTree(TreeNode p, TreeNode q) {
        if (p == null && q == null) return true;
        if (p == null || q == null) return false;
        if (p.val != q.val) return false;
        return isSameTree(p.left, q.left) && isSameTree(p.right, q.right);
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
        SubtreeOfAnotherTree sol = new SubtreeOfAnotherTree();

        // Test 1: subRoot is a subtree
        TreeNode r1 = buildTree(new Integer[]{3, 4, 5, 1, 2});
        TreeNode s1 = buildTree(new Integer[]{4, 1, 2});
        System.out.println("Test 1: " + sol.isSubtree(r1, s1)); // Expected: true

        // Test 2: subRoot has extra node — not a subtree
        TreeNode r2 = buildTree(new Integer[]{3, 4, 5, 1, 2, null, null, null, null, 0});
        TreeNode s2 = buildTree(new Integer[]{4, 1, 2});
        System.out.println("Test 2: " + sol.isSubtree(r2, s2)); // Expected: false

        // Test 3: Same tree
        TreeNode r3 = buildTree(new Integer[]{1, 2, 3});
        TreeNode s3 = buildTree(new Integer[]{1, 2, 3});
        System.out.println("Test 3: " + sol.isSubtree(r3, s3)); // Expected: true

        // Test 4: subRoot is null
        TreeNode r4 = buildTree(new Integer[]{1});
        System.out.println("Test 4: " + sol.isSubtree(r4, null)); // Expected: true

        // Test 5: root is null, subRoot is not
        TreeNode s5 = buildTree(new Integer[]{1});
        System.out.println("Test 5: " + sol.isSubtree(null, s5)); // Expected: false

        // Test 6: Single matching leaf
        TreeNode r6 = buildTree(new Integer[]{1, 2, 3});
        TreeNode s6 = buildTree(new Integer[]{2});
        System.out.println("Test 6: " + sol.isSubtree(r6, s6)); // Expected: true
    }
}
