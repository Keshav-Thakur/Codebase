/*
 * PROBLEM: 105. Construct Binary Tree from Preorder and Inorder Traversal (Medium)
 * Given two integer arrays preorder and inorder where:
 * - preorder is the preorder traversal of a binary tree
 * - inorder is the inorder traversal of the same tree
 * Construct and return the binary tree.
 *
 * Example:
 * preorder = [3,9,20,15,7], inorder = [9,3,15,20,7]
 * Output:
 *     3
 *    / \
 *   9  20
 *      / \
 *     15  7
 *
 * BRUTE FORCE:
 * - Preorder[0] = root. Search for root in inorder (linear scan).
 * - Split inorder into left and right subtrees. Recurse.
 * - Time: O(N²) — linear search in inorder at each level
 * - Space: O(N) for recursion + new arrays
 *
 * OPTIMAL APPROACH (HashMap for O(1) lookup):
 * - Build HashMap: inorder value → index for O(1) root lookup
 * - preorder[0] = root. Find root index in inorder via map.
 * - Left subtree: inorder[inStart..rootIdx-1] — size = rootIdx - inStart
 * - Right subtree: inorder[rootIdx+1..inEnd]
 * - Use preorder index pointer that increments globally
 * - Time: O(N) — each node processed once
 * - Space: O(N) — HashMap + recursion stack
 *
 * DRY RUN: preorder=[3,9,20,15,7], inorder=[9,3,15,20,7]
 * Map: {9→0, 3→1, 15→2, 20→3, 7→4}
 * build(preIdx=0, inStart=0, inEnd=4):
 *   root = pre[0] = 3, rootIdx in inorder = 1
 *   left  = build(preIdx=1, inStart=0, inEnd=0) → node 9 (leaf)
 *   right = build(preIdx=2, inStart=2, inEnd=4):
 *     root = pre[2] = 20, rootIdx = 3
 *     left  = build(preIdx=3, inStart=2, inEnd=2) → node 15
 *     right = build(preIdx=4, inStart=4, inEnd=4) → node 7
 *     return 20
 *   return 3 ✓
 *
 * EDGE CASES:
 * - Single element → single node tree
 * - All left children (descending preorder) → left-skewed tree
 * - All right children (ascending preorder) → right-skewed tree
 * - Duplicate values → problem guarantees no duplicates
 *
 * INTERVIEW TIPS:
 * - Key insight: preorder gives us the root; inorder tells us the split
 * - HashMap eliminates O(N) search → brings total to O(N)
 * - Use a global/class-level preorder index that always moves forward
 * - Similar technique for #106 (Postorder + Inorder) — process from right
 * - Clarify: "Are all values unique?" (must be yes for this to work)
 */

import java.util.*;

public class ConstructFromPreorderInorder {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    private int preIdx; // WHY: global pointer — always moves forward through preorder
    private Map<Integer, Integer> inorderMap; // WHY: O(1) lookup of root position in inorder

    public TreeNode buildTree(int[] preorder, int[] inorder) {
        preIdx = 0;
        inorderMap = new HashMap<>();

        // WHY: build map for O(1) lookup of any value's index in inorder
        for (int i = 0; i < inorder.length; i++) {
            inorderMap.put(inorder[i], i);
        }

        return build(preorder, 0, inorder.length - 1);
    }

    private TreeNode build(int[] preorder, int inStart, int inEnd) {
        // WHY: no elements in this subtree range
        if (inStart > inEnd) return null;

        // WHY: preorder[preIdx] is always the next root to construct
        int rootVal = preorder[preIdx++];
        TreeNode root = new TreeNode(rootVal);

        // WHY: find where root sits in inorder — everything left is left subtree
        int rootIdx = inorderMap.get(rootVal);

        // WHY: build left subtree FIRST — matches preorder's left-before-right order
        // INTERVIEW TIP: left MUST come before right because preorder visits left first
        root.left = build(preorder, inStart, rootIdx - 1);
        root.right = build(preorder, rootIdx + 1, inEnd);

        return root;
    }

    // ---- Alternative: Passing preorder subarray indices explicitly ----
    // INTERVIEW TIP: Some interviewers prefer this — no global state
    public TreeNode buildTreeExplicit(int[] preorder, int[] inorder) {
        Map<Integer, Integer> map = new HashMap<>();
        for (int i = 0; i < inorder.length; i++) {
            map.put(inorder[i], i);
        }
        return buildExplicit(preorder, 0, preorder.length - 1,
                             0, inorder.length - 1, map);
    }

    private TreeNode buildExplicit(int[] preorder, int preStart, int preEnd,
                                    int inStart, int inEnd,
                                    Map<Integer, Integer> map) {
        if (preStart > preEnd || inStart > inEnd) return null;

        TreeNode root = new TreeNode(preorder[preStart]);
        int rootIdx = map.get(preorder[preStart]);

        // WHY: leftSize determines how many preorder elements belong to left subtree
        int leftSize = rootIdx - inStart;

        root.left = buildExplicit(preorder, preStart + 1, preStart + leftSize,
                                   inStart, rootIdx - 1, map);
        root.right = buildExplicit(preorder, preStart + leftSize + 1, preEnd,
                                    rootIdx + 1, inEnd, map);
        return root;
    }

    // ---- Helpers ----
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
        String result = sb.toString().replaceAll("(,null)+,$", ",");
        return result.substring(0, result.length() - 1) + "]";
    }

    public static void main(String[] args) {
        ConstructFromPreorderInorder sol = new ConstructFromPreorderInorder();

        // Test 1: Standard example
        TreeNode t1 = sol.buildTree(
            new int[]{3, 9, 20, 15, 7},
            new int[]{9, 3, 15, 20, 7}
        );
        System.out.println("Test 1: " + levelOrder(t1));
        // Expected: [3,9,20,null,null,15,7]

        // Test 2: Single node
        TreeNode t2 = sol.buildTree(new int[]{1}, new int[]{1});
        System.out.println("Test 2: " + levelOrder(t2));
        // Expected: [1]

        // Test 3: Left-skewed
        TreeNode t3 = sol.buildTree(
            new int[]{3, 2, 1},
            new int[]{1, 2, 3}
        );
        System.out.println("Test 3 (left-skewed): " + levelOrder(t3));
        // Expected: [3,2,null,1]

        // Test 4: Right-skewed
        TreeNode t4 = sol.buildTree(
            new int[]{1, 2, 3},
            new int[]{1, 2, 3}
        );
        System.out.println("Test 4 (right-skewed): " + levelOrder(t4));
        // Expected: [1,null,2,null,3]

        // Test 5: Explicit index approach
        TreeNode t5 = sol.buildTreeExplicit(
            new int[]{3, 9, 20, 15, 7},
            new int[]{9, 3, 15, 20, 7}
        );
        System.out.println("Test 5 (explicit): " + levelOrder(t5));
        // Expected: [3,9,20,null,null,15,7]

        // Test 6: Two nodes
        TreeNode t6 = sol.buildTree(new int[]{1, 2}, new int[]{2, 1});
        System.out.println("Test 6: " + levelOrder(t6));
        // Expected: [1,2]
    }
}
