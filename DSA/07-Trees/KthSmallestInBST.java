/*
 * PROBLEM: 230. Kth Smallest Element in a BST (Medium)
 * Given the root of a BST and an integer k, return the kth smallest
 * value (1-indexed) of all values in the BST.
 *
 * Example:
 *       3
 *      / \
 *     1   4
 *      \
 *       2
 * k=1 → 1, k=2 → 2, k=3 → 3, k=4 → 4
 *
 * BRUTE FORCE:
 * - Inorder traversal to collect all values into sorted array
 * - Return array[k-1]
 * - Time: O(N), Space: O(N)
 *
 * OPTIMAL APPROACH (Inorder with Early Stop):
 * - Inorder traversal of BST visits nodes in ascending order
 * - Count nodes visited; stop when count == k
 * - Time: O(H + k) — descend to leftmost, then visit k nodes
 * - Space: O(H) — recursion or stack depth
 *
 * DRY RUN: BST = [3,1,4,null,2], k=2
 * Inorder: visit 1 (count=1), visit 2 (count=2 == k) → return 2 ✓
 *
 * EDGE CASES:
 * - k = 1 → leftmost (smallest) node
 * - k = N → rightmost (largest) node
 * - Single node, k=1 → that node's value
 * - Skewed tree → inorder still works, O(N) time
 *
 * INTERVIEW TIPS:
 * - Key insight: inorder traversal of BST = sorted order
 * - Iterative is preferred — easier to stop early without unwinding recursion
 * - Follow-up: "What if BST is modified often and kth smallest queried frequently?"
 *   → Augment BST with subtree sizes for O(H) queries
 * - Follow-up: "Kth largest?" → Reverse inorder (right, root, left)
 */

import java.util.*;

public class KthSmallestInBST {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // ---- Approach 1: Iterative Inorder (preferred — easy early termination) ----
    // WHY: Iterative stack-based inorder lets us stop exactly at the kth node
    public int kthSmallest(TreeNode root, int k) {
        Stack<TreeNode> stack = new Stack<>();
        TreeNode curr = root;

        while (curr != null || !stack.isEmpty()) {
            // WHY: go as far left as possible (smallest values first)
            while (curr != null) {
                stack.push(curr);
                curr = curr.left;
            }

            curr = stack.pop();
            k--; // WHY: this is the next node in sorted order

            // WHY: early termination — found the kth smallest
            // INTERVIEW TIP: this avoids visiting all N nodes
            if (k == 0) return curr.val;

            curr = curr.right; // WHY: move to right subtree for next larger values
        }

        return -1; // WHY: should never reach here if k is valid
    }

    // ---- Approach 2: Recursive Inorder with counter ----
    private int count;
    private int result;

    public int kthSmallestRecursive(TreeNode root, int k) {
        count = 0;
        result = -1;
        inorder(root, k);
        return result;
    }

    private void inorder(TreeNode node, int k) {
        if (node == null || count >= k) return; // WHY: prune after finding answer

        inorder(node.left, k); // WHY: visit left subtree first (smaller values)

        count++;
        if (count == k) {
            result = node.val; // WHY: found the kth smallest
            return;
        }

        inorder(node.right, k); // WHY: then visit right subtree
    }

    // INTERVIEW TIP: Kth largest — reverse inorder (right → root → left)
    public int kthLargest(TreeNode root, int k) {
        Stack<TreeNode> stack = new Stack<>();
        TreeNode curr = root;

        while (curr != null || !stack.isEmpty()) {
            // WHY: go as far RIGHT as possible (largest values first)
            while (curr != null) {
                stack.push(curr);
                curr = curr.right;
            }

            curr = stack.pop();
            k--;

            if (k == 0) return curr.val;

            curr = curr.left; // WHY: move to left subtree for next smaller values
        }
        return -1;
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

    // Helper: insert into BST (for building proper BSTs)
    private static TreeNode insertBST(TreeNode root, int val) {
        if (root == null) return new TreeNode(val);
        if (val < root.val) root.left = insertBST(root.left, val);
        else root.right = insertBST(root.right, val);
        return root;
    }

    public static void main(String[] args) {
        KthSmallestInBST sol = new KthSmallestInBST();

        // Build BST: insert 5, 3, 6, 2, 4, 1
        // Sorted: 1, 2, 3, 4, 5, 6
        TreeNode bst = null;
        for (int v : new int[]{5, 3, 6, 2, 4, 1}) {
            bst = insertBST(bst, v);
        }

        // Test 1: k=1 → smallest
        System.out.println("Test 1 (k=1): " + sol.kthSmallest(bst, 1)); // Expected: 1

        // Test 2: k=3
        System.out.println("Test 2 (k=3): " + sol.kthSmallest(bst, 3)); // Expected: 3

        // Test 3: k=6 → largest
        System.out.println("Test 3 (k=6): " + sol.kthSmallest(bst, 6)); // Expected: 6

        // Test 4: Single node
        TreeNode single = new TreeNode(42);
        System.out.println("Test 4 (single): " + sol.kthSmallest(single, 1)); // Expected: 42

        // Test 5: Recursive approach
        System.out.println("Test 5 (recursive, k=2): " + sol.kthSmallestRecursive(bst, 2));
        // Expected: 2

        // Test 6: Kth largest
        System.out.println("Test 6 (kth largest, k=1): " + sol.kthLargest(bst, 1));
        // Expected: 6

        // Test 7: Kth largest, k=3
        System.out.println("Test 7 (kth largest, k=3): " + sol.kthLargest(bst, 3));
        // Expected: 4

        // Test 8: BST from array
        TreeNode t8 = buildTree(new Integer[]{3, 1, 4, null, 2});
        System.out.println("Test 8 (k=1): " + sol.kthSmallest(t8, 1)); // Expected: 1
        System.out.println("Test 8 (k=2): " + sol.kthSmallest(t8, 2)); // Expected: 2
    }
}
