import java.util.*;

/**
 * ============================================================
 * LOWEST COMMON ANCESTOR — Tree
 * ============================================================
 *
 * CONCEPT: Find the lowest common ancestor of two nodes in a
 * binary tree. LeetCode 236 (BT) / 235 (BST).
 *
 * VARIANTS:
 * ┌──────────────────────┬──────┬──────────────────────────────┐
 * │ Problem              │ LC # │ Approach                     │
 * ├──────────────────────┼──────┼──────────────────────────────┤
 * │ LCA of Binary Tree   │ 236  │ Post-order recursion         │
 * │ LCA of BST           │ 235  │ Use BST property             │
 * │ LCA with parent ptrs │ 1650 │ Like intersection of lists   │
 * │ LCA of deepest leaves│ 1123 │ DFS + depth tracking         │
 * │ Distance between nodes│ —   │ LCA + depth calculation      │
 * └──────────────────────┴──────┴──────────────────────────────┘
 *
 * KEY PATTERN (LC 236):
 *   If root is null or p or q → return root
 *   Recurse left and right
 *   If both non-null → root is LCA
 *   Else return non-null side
 *
 * Time: O(N), Space: O(H)
 * ============================================================
 */
public class LowestCommonAncestor {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // ==================== LCA IN BINARY TREE (LC 236) ====================
    /**
     * Post-order traversal. If both left and right return non-null,
     * current node is LCA.
     *
     * INTERVIEW: One of the most asked tree questions.
     * The beauty is in its simplicity.
     *
     * Time: O(N), Space: O(H)
     */
    public static TreeNode lcaBinaryTree(TreeNode root, TreeNode p, TreeNode q) {
        if (root == null || root == p || root == q) return root;

        TreeNode left = lcaBinaryTree(root.left, p, q);
        TreeNode right = lcaBinaryTree(root.right, p, q);

        if (left != null && right != null) return root; // Found on both sides
        return left != null ? left : right;            // Found on one side
    }

    // ==================== LCA IN BST (LC 235) ====================
    /**
     * Use BST property: if both p and q < root, go left.
     * If both > root, go right. Otherwise root is LCA.
     *
     * INTERVIEW: O(H) time, much better than generic BT approach for BST.
     *
     * Time: O(H), Space: O(H) recursive / O(1) iterative
     */
    public static TreeNode lcaBST(TreeNode root, TreeNode p, TreeNode q) {
        if (root == null) return null;
        if (p.val < root.val && q.val < root.val)
            return lcaBST(root.left, p, q);
        if (p.val > root.val && q.val > root.val)
            return lcaBST(root.right, p, q);
        return root;
    }

    /** Iterative version */
    public static TreeNode lcaBSTIterative(TreeNode root, int p, int q) {
        while (root != null) {
            if (p < root.val && q < root.val) root = root.left;
            else if (p > root.val && q > root.val) root = root.right;
            else return root;
        }
        return null;
    }

    // ==================== LCA WITH PATH ====================
    /**
     * Find path from root to target, then compare paths.
     * More intuitive but less efficient than recursive approach.
     *
     * Time: O(N), Space: O(N)
     */
    public static TreeNode lcaWithPath(TreeNode root, TreeNode p, TreeNode q) {
        List<TreeNode> pathP = new ArrayList<>();
        List<TreeNode> pathQ = new ArrayList<>();
        findPath(root, p, pathP);
        findPath(root, q, pathQ);

        TreeNode lca = null;
        for (int i = 0; i < Math.min(pathP.size(), pathQ.size()); i++) {
            if (pathP.get(i) == pathQ.get(i)) lca = pathP.get(i);
            else break;
        }
        return lca;
    }

    private static boolean findPath(TreeNode root, TreeNode target, List<TreeNode> path) {
        if (root == null) return false;
        path.add(root);
        if (root == target) return true;
        if (findPath(root.left, target, path) || findPath(root.right, target, path))
            return true;
        path.remove(path.size() - 1);
        return false;
    }

    // ==================== DISTANCE BETWEEN NODES ====================
    /**
     * Distance = depth(p) + depth(q) - 2 * depth(LCA)
     *
     * INTERVIEW: Combine LCA with depth calculation.
     */
    public static int distance(TreeNode root, TreeNode p, TreeNode q) {
        TreeNode lca = lcaBinaryTree(root, p, q);
        return depth(lca, p, 0) + depth(lca, q, 0);
    }

    private static int depth(TreeNode from, TreeNode target, int d) {
        if (from == null) return -1;
        if (from == target) return d;
        int left = depth(from.left, target, d + 1);
        return left != -1 ? left : depth(from.right, target, d + 1);
    }

    // ==================== LCA OF DEEPEST LEAVES (LC 1123) ====================
    /**
     * Find LCA of all deepest leaves.
     *
     * Approach: Track depth. If left depth == right depth,
     * current node is LCA of deepest leaves.
     *
     * Time: O(N), Space: O(H)
     */
    public static TreeNode lcaDeepestLeaves(TreeNode root) {
        return lcaDeepHelper(root).node;
    }

    private static Result lcaDeepHelper(TreeNode node) {
        if (node == null) return new Result(null, 0);
        Result left = lcaDeepHelper(node.left);
        Result right = lcaDeepHelper(node.right);

        if (left.depth > right.depth) return new Result(left.node, left.depth + 1);
        if (right.depth > left.depth) return new Result(right.node, right.depth + 1);
        return new Result(node, left.depth + 1); // Equal depths → current is LCA
    }

    static class Result {
        TreeNode node; int depth;
        Result(TreeNode node, int depth) { this.node = node; this.depth = depth; }
    }

    // ==================== FIND NODE BY VALUE ====================
    public static TreeNode findNode(TreeNode root, int val) {
        if (root == null) return null;
        if (root.val == val) return root;
        TreeNode left = findNode(root.left, val);
        return left != null ? left : findNode(root.right, val);
    }

    // ==================== LEVEL ORDER DISPLAY ====================
    public static void levelOrder(TreeNode root) {
        if (root == null) { System.out.println("    (empty)"); return; }
        Queue<TreeNode> q = new LinkedList<>();
        q.offer(root);
        int level = 0;
        while (!q.isEmpty()) {
            int size = q.size();
            System.out.printf("    Level %d: ", level++);
            for (int i = 0; i < size; i++) {
                TreeNode n = q.poll();
                System.out.print(n.val + " ");
                if (n.left != null) q.offer(n.left);
                if (n.right != null) q.offer(n.right);
            }
            System.out.println();
        }
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Lowest Common Ancestor (Tree) =====\n");

        // Build tree:       3
        //                 /   \
        //                5     1
        //               / \   / \
        //              6   2 0   8
        //                 / \
        //                7   4
        TreeNode root = new TreeNode(3);
        root.left = new TreeNode(5);
        root.right = new TreeNode(1);
        root.left.left = new TreeNode(6);
        root.left.right = new TreeNode(2);
        root.right.left = new TreeNode(0);
        root.right.right = new TreeNode(8);
        root.left.right.left = new TreeNode(7);
        root.left.right.right = new TreeNode(4);

        System.out.println("  Tree:");
        levelOrder(root);

        // LCA examples
        System.out.println("\n--- LCA of Binary Tree (LC 236) ---");
        TreeNode p5 = findNode(root, 5), q1 = findNode(root, 1);
        System.out.println("  LCA(5, 1) = " + lcaBinaryTree(root, p5, q1).val);

        TreeNode p6 = findNode(root, 6), q4 = findNode(root, 4);
        System.out.println("  LCA(6, 4) = " + lcaBinaryTree(root, p6, q4).val);

        TreeNode p7 = findNode(root, 7), q8 = findNode(root, 8);
        System.out.println("  LCA(7, 8) = " + lcaBinaryTree(root, p7, q8).val);

        // LCA with path trace
        System.out.println("\n--- LCA with Path ---");
        System.out.println("  LCA(7, 4) via path: " + lcaWithPath(root, p7, q4).val);

        // Distance
        System.out.println("\n--- Distance Between Nodes ---");
        System.out.println("  dist(6, 4) = " + distance(root, p6, q4));
        System.out.println("  dist(5, 8) = " + distance(root, p5, q8));

        // LCA deepest leaves
        System.out.println("\n--- LCA of Deepest Leaves (LC 1123) ---");
        System.out.println("  LCA of deepest: " + lcaDeepestLeaves(root).val);

        // BST example
        System.out.println("\n--- LCA in BST (LC 235) ---");
        TreeNode bst = new TreeNode(6);
        bst.left = new TreeNode(2);
        bst.right = new TreeNode(8);
        bst.left.left = new TreeNode(0);
        bst.left.right = new TreeNode(4);
        bst.right.left = new TreeNode(7);
        bst.right.right = new TreeNode(9);
        bst.left.right.left = new TreeNode(3);
        bst.left.right.right = new TreeNode(5);

        System.out.println("  BST:");
        levelOrder(bst);
        TreeNode bp2 = findNode(bst, 2), bp8 = findNode(bst, 8);
        System.out.println("  LCA_BST(2, 8) = " + lcaBST(bst, bp2, bp8).val);
        System.out.println("  LCA_BST(2, 4) = " + lcaBSTIterative(bst, 2, 4).val);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. LCA  2. Distance  3. LCA BST  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  Node p value: "); int pv = scanner.nextInt();
                    System.out.print("  Node q value: "); int qv = scanner.nextInt();
                    TreeNode pp = findNode(root, pv), qq = findNode(root, qv);
                    if (pp != null && qq != null)
                        System.out.println("  LCA: " + lcaBinaryTree(root, pp, qq).val);
                    else System.out.println("  Node not found."); break;
                case 2:
                    System.out.print("  Node p value: "); int dp = scanner.nextInt();
                    System.out.print("  Node q value: "); int dq = scanner.nextInt();
                    TreeNode dpn = findNode(root, dp), dqn = findNode(root, dq);
                    if (dpn != null && dqn != null)
                        System.out.println("  Distance: " + distance(root, dpn, dqn));
                    else System.out.println("  Node not found."); break;
                case 3:
                    System.out.print("  BST node p: "); int bp = scanner.nextInt();
                    System.out.print("  BST node q: "); int bq = scanner.nextInt();
                    TreeNode lr = lcaBSTIterative(bst, bp, bq);
                    System.out.println("  LCA: " + (lr != null ? lr.val : "not found")); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
