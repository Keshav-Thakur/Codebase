/*
 * PROBLEM: 98. Validate Binary Search Tree (Medium)
 * Given the root of a binary tree, determine if it is a valid BST.
 *
 * A valid BST:
 * - Left subtree contains only nodes with values < node's value
 * - Right subtree contains only nodes with values > node's value
 * - Both left and right subtrees must also be valid BSTs
 *
 * Example 1: [2,1,3] → true
 * Example 2: [5,1,4,null,null,3,6] → false (4 < 5 but is right child)
 *
 * BRUTE FORCE:
 * - Inorder traversal → check if result array is strictly increasing
 * - Time: O(N), Space: O(N) for the array
 *
 * OPTIMAL APPROACH 1 (Min/Max Bounds):
 * - Pass down valid range [min, max] for each node
 * - Root: range is (-∞, +∞)
 * - Going left: update max bound to parent's value
 * - Going right: update min bound to parent's value
 * - Time: O(N), Space: O(H) recursion stack
 *
 * OPTIMAL APPROACH 2 (Inorder Property):
 * - Do inorder traversal, track previous node value
 * - Each value must be strictly greater than previous
 * - Time: O(N), Space: O(H)
 *
 * DRY RUN: Tree = [5,1,4,null,null,3,6]
 * isValid(5, -∞, +∞): 5 in range ✓
 *   isValid(1, -∞, 5): 1 in range ✓ → true
 *   isValid(4, 5, +∞): 4 NOT > 5 → false ✗
 * Return false ✓ (4 violates BST property)
 *
 * EDGE CASES:
 * - Empty tree → true
 * - Single node → true
 * - All same values → false (BST requires strictly less/greater)
 * - Integer.MIN_VALUE or MAX_VALUE in tree → use Long to avoid overflow
 * - Left child valid locally but violates ancestor constraint
 *
 * INTERVIEW TIPS:
 * - Common mistake: only checking node vs. immediate children
 *   A node must satisfy constraints from ALL ancestors, not just parent
 * - Use Long.MIN_VALUE / Long.MAX_VALUE to handle edge values
 * - Two approaches: bounds-passing (top-down) vs. inorder (bottom-up)
 * - Follow-up: "What about duplicate values?" → depends on problem definition
 */

import java.util.LinkedList;
import java.util.Queue;

public class ValidateBST {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // ---- Approach 1: Min/Max Bounds (preferred in interviews) ----
    // WHY: Top-down approach — pass valid range, tighten bounds as we descend
    public boolean isValidBST(TreeNode root) {
        return validate(root, Long.MIN_VALUE, Long.MAX_VALUE);
    }

    private boolean validate(TreeNode node, long min, long max) {
        if (node == null) return true; // WHY: empty subtree is always valid

        // WHY: node value must be strictly within (min, max)
        if (node.val <= min || node.val >= max) return false;

        // WHY: left child must be < current value (tighten max)
        //      right child must be > current value (tighten min)
        // INTERVIEW TIP: this ensures constraints from ALL ancestors are respected
        return validate(node.left, min, node.val)
            && validate(node.right, node.val, max);
    }

    // ---- Approach 2: Inorder Traversal (elegant alternative) ----
    // WHY: Inorder traversal of a valid BST produces strictly increasing sequence
    private TreeNode prev = null; // WHY: track previous node in inorder sequence

    public boolean isValidBSTInorder(TreeNode root) {
        prev = null;
        return inorderCheck(root);
    }

    private boolean inorderCheck(TreeNode node) {
        if (node == null) return true;

        // WHY: check left subtree first (inorder = left, root, right)
        if (!inorderCheck(node.left)) return false;

        // WHY: current value must be strictly greater than previous
        if (prev != null && node.val <= prev.val) return false;
        prev = node; // WHY: update previous to current

        // WHY: check right subtree
        return inorderCheck(node.right);
    }

    // INTERVIEW TIP: Iterative inorder using stack
    public boolean isValidBSTIterative(TreeNode root) {
        java.util.Stack<TreeNode> stack = new java.util.Stack<>();
        TreeNode curr = root;
        long prevVal = Long.MIN_VALUE; // WHY: use long to handle Integer.MIN_VALUE nodes

        while (curr != null || !stack.isEmpty()) {
            // WHY: go as far left as possible
            while (curr != null) {
                stack.push(curr);
                curr = curr.left;
            }

            curr = stack.pop();

            // WHY: check strictly increasing property
            if (curr.val <= prevVal) return false;
            prevVal = curr.val;

            curr = curr.right; // WHY: move to right subtree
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
        ValidateBST sol = new ValidateBST();

        // Test 1: Valid BST
        TreeNode t1 = buildTree(new Integer[]{2, 1, 3});
        System.out.println("Test 1: " + sol.isValidBST(t1)); // Expected: true

        // Test 2: Invalid BST (4 in wrong position)
        TreeNode t2 = buildTree(new Integer[]{5, 1, 4, null, null, 3, 6});
        System.out.println("Test 2: " + sol.isValidBST(t2)); // Expected: false

        // Test 3: Single node
        TreeNode t3 = buildTree(new Integer[]{1});
        System.out.println("Test 3: " + sol.isValidBST(t3)); // Expected: true

        // Test 4: Empty tree
        System.out.println("Test 4: " + sol.isValidBST(null)); // Expected: true

        // Test 5: Tricky — valid locally but invalid globally
        // Tree: 5→(4→(3,6)) — 6 is right child of 4, but 6 > 5 (violates root constraint)
        TreeNode t5 = buildTree(new Integer[]{5, 4, null, 3, 6});
        System.out.println("Test 5 (tricky): " + sol.isValidBST(t5)); // Expected: false

        // Test 6: Inorder approach
        TreeNode t6 = buildTree(new Integer[]{2, 1, 3});
        System.out.println("Test 6 (inorder): " + sol.isValidBSTInorder(t6)); // Expected: true

        // Test 7: Iterative approach
        TreeNode t7 = buildTree(new Integer[]{5, 1, 4, null, null, 3, 6});
        System.out.println("Test 7 (iterative): " + sol.isValidBSTIterative(t7)); // Expected: false

        // Test 8: Edge — Integer.MIN_VALUE node
        TreeNode t8 = buildTree(new Integer[]{Integer.MIN_VALUE});
        System.out.println("Test 8 (MIN_VALUE): " + sol.isValidBST(t8)); // Expected: true
    }
}
