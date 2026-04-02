import java.util.*;

/**
 * ============================================================
 * BALANCED BST GENERATOR — Tree + Recursion
 * ============================================================
 *
 * CONCEPT: Build, balance, and manipulate Binary Search Trees.
 * Covers BST construction, balancing, and conversion.
 *
 * PROBLEMS COVERED:
 * ┌───────────────────────────┬──────┬──────────────────────────┐
 * │ Problem                   │ LC # │ Key Idea                 │
 * ├───────────────────────────┼──────┼──────────────────────────┤
 * │ Sorted Array → BST       │ 108  │ Binary search split      │
 * │ Sorted List → BST        │ 109  │ Slow/fast pointer + recur│
 * │ Validate BST             │ 98   │ In-order or range check  │
 * │ Balance a BST            │ 1382 │ In-order → sorted → build│
 * │ Kth Smallest             │ 230  │ In-order traversal       │
 * │ BST Iterator             │ 173  │ Controlled in-order      │
 * └───────────────────────────┴──────┴──────────────────────────┘
 *
 * INTERVIEW TIP: A balanced BST has height O(log N).
 * Sorted array → BST is the "reverse" of in-order traversal.
 * ============================================================
 */
public class BalancedBSTGenerator {

    // ==================== NODE ====================
    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // ==================== SORTED ARRAY → BST (LC 108) ====================
    /**
     * Pick middle element as root → left half → left subtree,
     * right half → right subtree.
     *
     * INTERVIEW: Classic divide & conquer on arrays.
     * Time: O(N), Space: O(log N) stack
     */
    public static TreeNode sortedArrayToBST(int[] nums) {
        return buildFromArray(nums, 0, nums.length - 1);
    }

    private static TreeNode buildFromArray(int[] nums, int lo, int hi) {
        if (lo > hi) return null;
        int mid = lo + (hi - lo) / 2;
        TreeNode node = new TreeNode(nums[mid]);
        node.left = buildFromArray(nums, lo, mid - 1);
        node.right = buildFromArray(nums, mid + 1, hi);
        return node;
    }

    // ==================== INSERT INTO BST ====================
    public static TreeNode insert(TreeNode root, int val) {
        if (root == null) return new TreeNode(val);
        if (val < root.val) root.left = insert(root.left, val);
        else if (val > root.val) root.right = insert(root.right, val);
        return root;
    }

    // ==================== VALIDATE BST (LC 98) ====================
    /**
     * Each node must be within (min, max) range.
     *
     * INTERVIEW: Common mistake is only checking parent-child.
     * Must check entire subtree range.
     *
     * Time: O(N), Space: O(H)
     */
    public static boolean isValidBST(TreeNode root) {
        return validate(root, Long.MIN_VALUE, Long.MAX_VALUE);
    }

    private static boolean validate(TreeNode node, long min, long max) {
        if (node == null) return true;
        if (node.val <= min || node.val >= max) return false;
        return validate(node.left, min, node.val) && validate(node.right, node.val, max);
    }

    // ==================== BALANCE BST (LC 1382) ====================
    /**
     * Balance any BST: in-order → sorted array → build balanced BST.
     * Time: O(N), Space: O(N)
     */
    public static TreeNode balanceBST(TreeNode root) {
        List<Integer> sorted = new ArrayList<>();
        inOrder(root, sorted);
        int[] arr = sorted.stream().mapToInt(Integer::intValue).toArray();
        return sortedArrayToBST(arr);
    }

    private static void inOrder(TreeNode node, List<Integer> list) {
        if (node == null) return;
        inOrder(node.left, list);
        list.add(node.val);
        inOrder(node.right, list);
    }

    // ==================== KTH SMALLEST (LC 230) ====================
    /**
     * In-order traversal gives sorted order. Return kth.
     * Time: O(H + K), Space: O(H)
     */
    public static int kthSmallest(TreeNode root, int k) {
        int[] state = {k, 0}; // [remaining, result]
        kthHelper(root, state);
        return state[1];
    }

    private static void kthHelper(TreeNode node, int[] state) {
        if (node == null || state[0] <= 0) return;
        kthHelper(node.left, state);
        if (--state[0] == 0) { state[1] = node.val; return; }
        kthHelper(node.right, state);
    }

    // ==================== BST ITERATOR (LC 173) ====================
    /**
     * Controlled in-order traversal using stack.
     * next() and hasNext() in O(1) amortized.
     *
     * INTERVIEW: Iterative in-order using explicit stack.
     */
    static class BSTIterator {
        private Deque<TreeNode> stack = new ArrayDeque<>();

        BSTIterator(TreeNode root) { pushLeft(root); }

        private void pushLeft(TreeNode node) {
            while (node != null) { stack.push(node); node = node.left; }
        }

        public boolean hasNext() { return !stack.isEmpty(); }

        public int next() {
            TreeNode node = stack.pop();
            pushLeft(node.right);
            return node.val;
        }
    }

    // ==================== HEIGHT & BALANCE CHECK ====================
    public static int height(TreeNode root) {
        if (root == null) return 0;
        return 1 + Math.max(height(root.left), height(root.right));
    }

    public static boolean isBalanced(TreeNode root) {
        return checkBalance(root) != -1;
    }

    private static int checkBalance(TreeNode node) {
        if (node == null) return 0;
        int l = checkBalance(node.left);
        if (l == -1) return -1;
        int r = checkBalance(node.right);
        if (r == -1) return -1;
        if (Math.abs(l - r) > 1) return -1;
        return 1 + Math.max(l, r);
    }

    // ==================== VISUALIZATION ====================
    public static void printTree(TreeNode root) {
        if (root == null) { System.out.println("    (empty)"); return; }
        List<List<String>> lines = new ArrayList<>();
        buildLines(root, lines, 0);
        for (List<String> line : lines) {
            System.out.print("    ");
            for (String s : line) System.out.print(s);
            System.out.println();
        }
    }

    private static void buildLines(TreeNode node, List<List<String>> lines, int depth) {
        if (node == null) return;
        if (depth >= lines.size()) lines.add(new ArrayList<>());

        buildLines(node.left, lines, depth + 1);
        String prefix = depth == 0 ? "" : "── ";
        lines.get(depth).add(prefix + node.val + "  ");
        buildLines(node.right, lines, depth + 1);
    }

    // Simple level-order display
    public static void levelOrder(TreeNode root) {
        if (root == null) return;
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
        System.out.println("===== Balanced BST Generator (Tree + Recursion) =====\n");

        // Sorted array → BST
        System.out.println("--- Sorted Array → Balanced BST (LC 108) ---");
        int[] sorted = {1, 2, 3, 4, 5, 6, 7};
        System.out.println("  Input: " + Arrays.toString(sorted));
        TreeNode balanced = sortedArrayToBST(sorted);
        System.out.println("  Level order:");
        levelOrder(balanced);
        System.out.println("  Height: " + height(balanced) + ", Balanced: " + isBalanced(balanced));
        System.out.println("  Valid BST: " + isValidBST(balanced));

        // Unbalanced → Balanced
        System.out.println("\n--- Unbalanced → Balanced (LC 1382) ---");
        TreeNode skewed = null;
        for (int v : new int[]{1, 2, 3, 4, 5, 6, 7})
            skewed = insert(skewed, v);
        System.out.println("  Skewed BST (height=" + height(skewed) + "):");
        levelOrder(skewed);
        TreeNode rebalanced = balanceBST(skewed);
        System.out.println("  Balanced BST (height=" + height(rebalanced) + "):");
        levelOrder(rebalanced);

        // Kth smallest
        System.out.println("\n--- Kth Smallest (LC 230) ---");
        for (int k = 1; k <= 5; k++)
            System.out.println("  K=" + k + ": " + kthSmallest(balanced, k));

        // BST Iterator
        System.out.println("\n--- BST Iterator (LC 173) ---");
        BSTIterator it = new BSTIterator(balanced);
        System.out.print("  In-order: ");
        while (it.hasNext()) System.out.print(it.next() + " ");
        System.out.println();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        TreeNode tree = null;
        boolean running = true;
        while (running) {
            System.out.println("\n1. Insert  2. Build from sorted  3. Balance  4. Validate  5. Kth smallest  6. Show  7. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt();
            switch (c) {
                case 1:
                    System.out.print("  Value: "); int v = scanner.nextInt();
                    tree = insert(tree, v);
                    System.out.println("  Tree:"); levelOrder(tree); break;
                case 2:
                    System.out.print("  Sorted values: "); scanner.nextLine();
                    int[] arr = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    tree = sortedArrayToBST(arr);
                    levelOrder(tree); break;
                case 3:
                    tree = balanceBST(tree);
                    System.out.println("  Balanced:"); levelOrder(tree); break;
                case 4:
                    System.out.println("  Valid BST: " + isValidBST(tree));
                    System.out.println("  Balanced: " + isBalanced(tree)); break;
                case 5:
                    System.out.print("  K: "); int kk = scanner.nextInt();
                    System.out.println("  Result: " + kthSmallest(tree, kk)); break;
                case 6:
                    System.out.println("  Height: " + height(tree));
                    levelOrder(tree); break;
                case 7: running = false; break;
            }
        }
        scanner.close();
    }
}
