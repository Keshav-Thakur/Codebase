/*
 * PROBLEM: 102. Binary Tree Level Order Traversal (Medium)
 * Given the root of a binary tree, return the level order traversal
 * of its nodes' values (i.e., from left to right, level by level).
 *
 * Example:
 *     3
 *    / \
 *   9  20
 *      / \
 *     15  7
 * Output: [[3], [9, 20], [15, 7]]
 *
 * BRUTE FORCE:
 * - DFS with depth tracking, add values to list at index = depth
 * - Time: O(N), Space: O(N)
 * - Works but BFS is more natural for level-order
 *
 * OPTIMAL APPROACH (BFS with Queue):
 * - Use a queue, process nodes level by level
 * - Key insight: capture queue.size() BEFORE inner loop
 *   to know how many nodes belong to current level
 * - Time: O(N) — every node processed exactly once
 * - Space: O(N) — queue holds at most one full level (≤ N/2 for last level)
 *
 * DRY RUN: Tree = [3, 9, 20, null, null, 15, 7]
 * Queue: [3], size=1
 *   Level 0: poll 3, add children 9, 20 → result [[3]]
 * Queue: [9, 20], size=2
 *   Level 1: poll 9 (no children), poll 20 (add 15, 7) → result [[3],[9,20]]
 * Queue: [15, 7], size=2
 *   Level 2: poll 15, poll 7 → result [[3],[9,20],[15,7]]
 * Queue empty → done ✓
 *
 * EDGE CASES:
 * - Empty tree → []
 * - Single node → [[val]]
 * - Skewed tree → [[1],[2],[3],...] — one node per level
 * - Complete binary tree → last level has N/2 nodes
 *
 * INTERVIEW TIPS:
 * - This is THE BFS template — memorize it, used in many variants:
 *   #107 (bottom-up), #199 (right view), #103 (zigzag), #637 (averages)
 * - Key: size = queue.size() BEFORE the inner for-loop
 * - DFS alternative: pass depth parameter, use result.get(depth)
 * - Follow-up: "What if we need bottom-up?" → Just reverse the result
 */

import java.util.*;

public class BinaryTreeLevelOrder {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // WHY: BFS with queue — the standard level-order template
    public List<List<Integer>> levelOrder(TreeNode root) {
        List<List<Integer>> result = new ArrayList<>();
        if (root == null) return result;

        Queue<TreeNode> queue = new LinkedList<>();
        queue.add(root);

        while (!queue.isEmpty()) {
            int size = queue.size(); // WHY: snapshot level size BEFORE processing
            List<Integer> level = new ArrayList<>();

            for (int i = 0; i < size; i++) {
                TreeNode node = queue.poll();
                level.add(node.val);

                // WHY: add children for next level
                if (node.left != null) queue.add(node.left);
                if (node.right != null) queue.add(node.right);
            }
            result.add(level);
        }
        return result;
    }

    // INTERVIEW TIP: DFS approach — sometimes asked as follow-up
    public List<List<Integer>> levelOrderDFS(TreeNode root) {
        List<List<Integer>> result = new ArrayList<>();
        dfs(root, 0, result);
        return result;
    }

    private void dfs(TreeNode node, int depth, List<List<Integer>> result) {
        if (node == null) return;

        // WHY: first time reaching this depth — create new level list
        if (depth == result.size()) {
            result.add(new ArrayList<>());
        }

        result.get(depth).add(node.val);
        dfs(node.left, depth + 1, result);
        dfs(node.right, depth + 1, result);
    }

    // INTERVIEW TIP: Bottom-up level order (#107) — just reverse the BFS result
    public List<List<Integer>> levelOrderBottom(TreeNode root) {
        List<List<Integer>> result = levelOrder(root);
        Collections.reverse(result);
        return result;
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
        BinaryTreeLevelOrder sol = new BinaryTreeLevelOrder();

        // Test 1: Normal tree
        TreeNode t1 = buildTree(new Integer[]{3, 9, 20, null, null, 15, 7});
        System.out.println("Test 1 (BFS): " + sol.levelOrder(t1));
        // Expected: [[3], [9, 20], [15, 7]]

        // Test 2: Empty tree
        System.out.println("Test 2: " + sol.levelOrder(null));
        // Expected: []

        // Test 3: Single node
        TreeNode t3 = buildTree(new Integer[]{1});
        System.out.println("Test 3: " + sol.levelOrder(t3));
        // Expected: [[1]]

        // Test 4: Skewed tree
        TreeNode t4 = buildTree(new Integer[]{1, 2, null, 3, null});
        System.out.println("Test 4 (skewed): " + sol.levelOrder(t4));
        // Expected: [[1], [2], [3]]

        // Test 5: DFS approach
        TreeNode t5 = buildTree(new Integer[]{3, 9, 20, null, null, 15, 7});
        System.out.println("Test 5 (DFS): " + sol.levelOrderDFS(t5));
        // Expected: [[3], [9, 20], [15, 7]]

        // Test 6: Bottom-up
        TreeNode t6 = buildTree(new Integer[]{3, 9, 20, null, null, 15, 7});
        System.out.println("Test 6 (bottom-up): " + sol.levelOrderBottom(t6));
        // Expected: [[15, 7], [9, 20], [3]]
    }
}
