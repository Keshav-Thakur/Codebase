/*
 * PROBLEM: 100. Same Tree (Easy)
 * Given the roots of two binary trees p and q, check if they are
 * structurally identical and have the same node values.
 *
 * Example 1: p=[1,2,3], q=[1,2,3] → true
 * Example 2: p=[1,2],   q=[1,null,2] → false
 *
 * BRUTE FORCE:
 * - Serialize both trees (preorder + null markers), compare strings
 * - Time: O(N), Space: O(N) for strings
 *
 * OPTIMAL APPROACH (DFS Recursive):
 * - Base cases:
 *   1. Both null → true (same empty subtree)
 *   2. One null, other not → false (structural mismatch)
 *   3. Values differ → false
 * - Recurse: isSameTree(p.left, q.left) AND isSameTree(p.right, q.right)
 * - Time: O(N) — visit every node
 * - Space: O(H) — recursion stack
 *
 * DRY RUN: p=[1,2,3], q=[1,2,3]
 * isSame(1,1): vals equal
 *   isSame(2,2): vals equal
 *     isSame(null,null) = true ← left
 *     isSame(null,null) = true ← right
 *     return true
 *   isSame(3,3): vals equal
 *     isSame(null,null) = true
 *     isSame(null,null) = true
 *     return true
 *   return true ✓
 *
 * EDGE CASES:
 * - Both empty → true
 * - One empty, one not → false
 * - Same structure, different values → false
 * - Single nodes with same value → true
 *
 * INTERVIEW TIPS:
 * - Foundation for #572 (Subtree of Another Tree) — master this first
 * - Three-way base case pattern is reusable across many tree problems
 * - Can also solve iteratively with two queues (BFS comparison)
 * - Mention: O(1) best case if roots differ immediately
 */

import java.util.LinkedList;
import java.util.Queue;

public class SameTree {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // WHY: Three base cases cover all structural/value mismatches
    public boolean isSameTree(TreeNode p, TreeNode q) {
        // WHY: both null means matching empty subtrees
        if (p == null && q == null) return true;

        // WHY: one null and other not = structural mismatch
        if (p == null || q == null) return false;

        // WHY: both non-null but different values
        if (p.val != q.val) return false;

        // WHY: values match, now verify both subtrees match
        return isSameTree(p.left, q.left) && isSameTree(p.right, q.right);
    }

    // INTERVIEW TIP: Iterative BFS using two queues — demonstrates breadth-first comparison
    public boolean isSameTreeIterative(TreeNode p, TreeNode q) {
        Queue<TreeNode> queue = new LinkedList<>();
        queue.add(p);
        queue.add(q);

        while (!queue.isEmpty()) {
            TreeNode n1 = queue.poll();
            TreeNode n2 = queue.poll();

            if (n1 == null && n2 == null) continue;
            if (n1 == null || n2 == null) return false;
            if (n1.val != n2.val) return false;

            // WHY: enqueue children in matching pairs
            queue.add(n1.left);
            queue.add(n2.left);
            queue.add(n1.right);
            queue.add(n2.right);
        }
        return true;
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
        SameTree sol = new SameTree();

        // Test 1: Identical trees
        TreeNode p1 = buildTree(new Integer[]{1, 2, 3});
        TreeNode q1 = buildTree(new Integer[]{1, 2, 3});
        System.out.println("Test 1: " + sol.isSameTree(p1, q1)); // Expected: true

        // Test 2: Different structure
        TreeNode p2 = buildTree(new Integer[]{1, 2});
        TreeNode q2 = buildTree(new Integer[]{1, null, 2});
        System.out.println("Test 2: " + sol.isSameTree(p2, q2)); // Expected: false

        // Test 3: Different values
        TreeNode p3 = buildTree(new Integer[]{1, 2, 1});
        TreeNode q3 = buildTree(new Integer[]{1, 1, 2});
        System.out.println("Test 3: " + sol.isSameTree(p3, q3)); // Expected: false

        // Test 4: Both empty
        System.out.println("Test 4: " + sol.isSameTree(null, null)); // Expected: true

        // Test 5: One empty
        TreeNode p5 = buildTree(new Integer[]{1});
        System.out.println("Test 5: " + sol.isSameTree(p5, null)); // Expected: false

        // Test 6: Iterative approach
        TreeNode p6 = buildTree(new Integer[]{1, 2, 3});
        TreeNode q6 = buildTree(new Integer[]{1, 2, 3});
        System.out.println("Test 6 (iterative): " + sol.isSameTreeIterative(p6, q6)); // Expected: true
    }
}
