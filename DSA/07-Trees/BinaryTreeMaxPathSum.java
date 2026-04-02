/*
 * PROBLEM: 124. Binary Tree Maximum Path Sum (Hard)
 * A path is any sequence of nodes connected by edges where each node
 * appears at most once. The path does NOT need to pass through the root.
 * Return the maximum path sum of any non-empty path.
 *
 * Example:
 *     -10
 *     / \
 *    9  20
 *      / \
 *     15  7
 * Output: 42 (path: 15 → 20 → 7)
 *
 * BRUTE FORCE:
 * - Consider every pair of nodes, find path sum between them
 * - Time: O(N²) or O(N³), completely impractical
 *
 * OPTIMAL APPROACH (Post-order DFS + Global Max):
 * - At each node, compute the best "one-sided" path sum (can only extend in one direction)
 * - Update global maximum considering the "arch" path through current node:
 *   arch = max(leftGain, 0) + node.val + max(rightGain, 0)
 * - Return to parent: node.val + max(leftGain, rightGain, 0)
 *   (can only choose ONE side when extending upward)
 * - Key insight: negative gains are replaced with 0 (skip that subtree)
 * - Time: O(N) — visit every node once
 * - Space: O(H) — recursion stack
 *
 * DRY RUN: Tree = [-10, 9, 20, null, null, 15, 7]
 * maxGain(15): no children → arch=15, return 15
 * maxGain(7):  no children → arch=7, return 7
 * maxGain(20): left=15, right=7
 *   arch = 15 + 20 + 7 = 42, globalMax = 42
 *   return 20 + max(15, 7) = 35 (pick best side)
 * maxGain(9): no children → arch=9, return 9
 * maxGain(-10): left=9, right=35
 *   arch = 9 + (-10) + 35 = 34 < 42
 *   return -10 + max(9, 35) = 25
 * globalMax = 42 ✓
 *
 * EDGE CASES:
 * - All negative values → answer is the least negative (single node)
 * - Single node → that node's value
 * - Path is just the root → if children are negative, don't include them
 * - Very deep tree → recursion stack overflow (unlikely in interviews)
 *
 * INTERVIEW TIPS:
 * - TWO things at each node: (1) update global max with arch,
 *   (2) return one-sided max to parent
 * - max(gain, 0) is the trick — skip subtrees with negative contribution
 * - Explain clearly: "I can use both sides for the arch (global update),
 *   but can only return one side to the parent (can't split the path)"
 * - This is a HARD problem — if you get it in an interview, they want
 *   to see your thought process, not just the code
 * - Similar pattern: #543 Diameter of Binary Tree (track global, return one side)
 */

import java.util.LinkedList;
import java.util.Queue;

public class BinaryTreeMaxPathSum {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    private int globalMax; // WHY: tracks the best path sum seen across all nodes

    public int maxPathSum(TreeNode root) {
        globalMax = Integer.MIN_VALUE; // WHY: handle all-negative trees
        maxGain(root);
        return globalMax;
    }

    // WHY: returns the maximum "one-sided" gain starting from this node going downward
    private int maxGain(TreeNode node) {
        if (node == null) return 0; // WHY: null contributes nothing

        // WHY: get best gain from left and right subtrees
        // max(..., 0) means we skip a subtree if it has negative contribution
        int leftGain = Math.max(maxGain(node.left), 0);
        int rightGain = Math.max(maxGain(node.right), 0);

        // WHY: "arch" path through this node uses BOTH sides
        // This is a candidate for the overall maximum path sum
        int archSum = leftGain + node.val + rightGain;

        // WHY: update global max — the arch might be the best path in the entire tree
        // INTERVIEW TIP: this is where we find paths that DON'T extend to parent
        globalMax = Math.max(globalMax, archSum);

        // WHY: return one-sided max to parent — path can only extend in ONE direction
        // INTERVIEW TIP: this is the key distinction from the arch calculation
        return node.val + Math.max(leftGain, rightGain);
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
        BinaryTreeMaxPathSum sol = new BinaryTreeMaxPathSum();

        // Test 1: Standard example
        TreeNode t1 = buildTree(new Integer[]{-10, 9, 20, null, null, 15, 7});
        System.out.println("Test 1: " + sol.maxPathSum(t1)); // Expected: 42

        // Test 2: Simple tree
        TreeNode t2 = buildTree(new Integer[]{1, 2, 3});
        System.out.println("Test 2: " + sol.maxPathSum(t2)); // Expected: 6

        // Test 3: Single node
        TreeNode t3 = buildTree(new Integer[]{-3});
        System.out.println("Test 3: " + sol.maxPathSum(t3)); // Expected: -3

        // Test 4: All negative
        TreeNode t4 = buildTree(new Integer[]{-2, -1, -3});
        System.out.println("Test 4 (all negative): " + sol.maxPathSum(t4));
        // Expected: -1 (just the node -1 alone)

        // Test 5: Path doesn't go through root
        //       1
        //      / \
        //    -2   3
        //    /   / \
        //   4   5   6
        TreeNode t5 = buildTree(new Integer[]{1, -2, 3, 4, null, 5, 6});
        System.out.println("Test 5: " + sol.maxPathSum(t5));
        // Expected: 14 (5 → 3 → 6)

        // Test 6: All positive — path through root
        TreeNode t6 = buildTree(new Integer[]{10, 5, 15, 3, 7, 12, 20});
        System.out.println("Test 6 (all positive): " + sol.maxPathSum(t6));
        // Expected: 10+15+20 = 45... let's trace:
        // Actually: 7+5+10+15+20 = 57? No, path can't branch.
        // Arch at 10: max(5+7,0)+10+max(15+20,0) = 12+10+35 = 57
        // Expected: 57

        // Test 7: Negative root, positive children
        TreeNode t7 = buildTree(new Integer[]{-5, 10, 20});
        System.out.println("Test 7: " + sol.maxPathSum(t7));
        // Expected: 25 (10 + (-5) + 20 = 25)

        // Test 8: Single path
        TreeNode t8 = buildTree(new Integer[]{2, -1, null});
        System.out.println("Test 8: " + sol.maxPathSum(t8)); // Expected: 2
    }
}
