import java.util.*;

/**
 * ============================================================
 * BINARY TREE SERIALIZER/DESERIALIZER — Tree + DFS/BFS
 * ============================================================
 *
 * CONCEPT: Convert a binary tree to a string and back.
 * LeetCode 297 (hard) — a favorite interview question.
 *
 * APPROACHES:
 * ┌──────────────────┬──────────────────────────────────────┐
 * │ Method           │ Format example                      │
 * ├──────────────────┼──────────────────────────────────────┤
 * │ Preorder DFS     │ "1,2,#,#,3,4,#,#,5,#,#"            │
 * │ Level-order BFS  │ "1,2,3,#,#,4,5,#,#,#,#"            │
 * │ Preorder+Inorder │ Requires both, no nulls needed      │
 * └──────────────────┴──────────────────────────────────────┘
 *
 * INTERVIEW TIP: DFS preorder is simplest. Use "#" for null.
 * Serialize: preorder, append value or "#".
 * Deserialize: preorder, consume tokens sequentially.
 *
 * Time: O(N) for both serialize and deserialize
 * Space: O(N)
 * ============================================================
 */
public class BTreeSerializerDeserializer {

    static class TreeNode {
        int val;
        TreeNode left, right;
        TreeNode(int val) { this.val = val; }
    }

    // ==================== DFS PREORDER SERIALIZATION (LC 297) ====================
    /**
     * Serialize: preorder traversal, "#" for null, "," separator.
     * Time: O(N), Space: O(N)
     */
    public static String serializeDFS(TreeNode root) {
        StringBuilder sb = new StringBuilder();
        serializeHelper(root, sb);
        return sb.toString();
    }

    private static void serializeHelper(TreeNode node, StringBuilder sb) {
        if (node == null) {
            sb.append("#,");
            return;
        }
        sb.append(node.val).append(",");
        serializeHelper(node.left, sb);
        serializeHelper(node.right, sb);
    }

    /**
     * Deserialize: consume tokens in preorder.
     * Use Queue to track current position.
     *
     * INTERVIEW: Queue-based token consumption is clean.
     */
    public static TreeNode deserializeDFS(String data) {
        Queue<String> tokens = new LinkedList<>(Arrays.asList(data.split(",")));
        return deserializeHelper(tokens);
    }

    private static TreeNode deserializeHelper(Queue<String> tokens) {
        String val = tokens.poll();
        if (val == null || val.equals("#")) return null;
        TreeNode node = new TreeNode(Integer.parseInt(val));
        node.left = deserializeHelper(tokens);
        node.right = deserializeHelper(tokens);
        return node;
    }

    // ==================== BFS LEVEL-ORDER SERIALIZATION ====================
    /**
     * Level-order: serialize level by level, include nulls.
     * More intuitive for visualization.
     *
     * Time: O(N), Space: O(N)
     */
    public static String serializeBFS(TreeNode root) {
        if (root == null) return "#";
        StringBuilder sb = new StringBuilder();
        Queue<TreeNode> queue = new LinkedList<>();
        queue.offer(root);

        while (!queue.isEmpty()) {
            TreeNode node = queue.poll();
            if (node == null) {
                sb.append("#,");
            } else {
                sb.append(node.val).append(",");
                queue.offer(node.left);
                queue.offer(node.right);
            }
        }
        // Remove trailing nulls
        String result = sb.toString();
        while (result.endsWith("#,")) result = result.substring(0, result.length() - 2);
        return result;
    }

    public static TreeNode deserializeBFS(String data) {
        if (data.equals("#")) return null;
        String[] tokens = data.split(",");
        TreeNode root = new TreeNode(Integer.parseInt(tokens[0]));
        Queue<TreeNode> queue = new LinkedList<>();
        queue.offer(root);
        int i = 1;

        while (!queue.isEmpty() && i < tokens.length) {
            TreeNode node = queue.poll();
            if (i < tokens.length && !tokens[i].equals("#")) {
                node.left = new TreeNode(Integer.parseInt(tokens[i]));
                queue.offer(node.left);
            }
            i++;
            if (i < tokens.length && !tokens[i].equals("#")) {
                node.right = new TreeNode(Integer.parseInt(tokens[i]));
                queue.offer(node.right);
            }
            i++;
        }
        return root;
    }

    // ==================== PREORDER + INORDER RECONSTRUCTION (LC 105) ====================
    /**
     * Build tree from preorder and inorder traversals.
     *
     * INTERVIEW: Classic recursive construction.
     * Preorder[0] is root → find in inorder → split left/right.
     * Use HashMap for O(1) index lookup.
     *
     * Time: O(N), Space: O(N)
     */
    public static TreeNode buildFromPreIn(int[] preorder, int[] inorder) {
        Map<Integer, Integer> inMap = new HashMap<>();
        for (int i = 0; i < inorder.length; i++) inMap.put(inorder[i], i);
        return buildPreIn(preorder, 0, preorder.length - 1,
                          inorder, 0, inorder.length - 1, inMap);
    }

    private static TreeNode buildPreIn(int[] pre, int preL, int preR,
                                        int[] in, int inL, int inR,
                                        Map<Integer, Integer> inMap) {
        if (preL > preR) return null;
        TreeNode root = new TreeNode(pre[preL]);
        int inIdx = inMap.get(pre[preL]);
        int leftSize = inIdx - inL;

        root.left = buildPreIn(pre, preL + 1, preL + leftSize, in, inL, inIdx - 1, inMap);
        root.right = buildPreIn(pre, preL + leftSize + 1, preR, in, inIdx + 1, inR, inMap);
        return root;
    }

    // ==================== INORDER + POSTORDER (LC 106) ====================
    public static TreeNode buildFromInPost(int[] inorder, int[] postorder) {
        Map<Integer, Integer> inMap = new HashMap<>();
        for (int i = 0; i < inorder.length; i++) inMap.put(inorder[i], i);
        return buildInPost(inorder, 0, inorder.length - 1,
                           postorder, 0, postorder.length - 1, inMap);
    }

    private static TreeNode buildInPost(int[] in, int inL, int inR,
                                         int[] post, int postL, int postR,
                                         Map<Integer, Integer> inMap) {
        if (inL > inR) return null;
        TreeNode root = new TreeNode(post[postR]);
        int inIdx = inMap.get(post[postR]);
        int leftSize = inIdx - inL;

        root.left = buildInPost(in, inL, inIdx - 1, post, postL, postL + leftSize - 1, inMap);
        root.right = buildInPost(in, inIdx + 1, inR, post, postL + leftSize, postR - 1, inMap);
        return root;
    }

    // ==================== TRAVERSALS ====================
    public static List<Integer> preorder(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        preorderHelper(root, res);
        return res;
    }
    private static void preorderHelper(TreeNode n, List<Integer> r) {
        if (n == null) return;
        r.add(n.val); preorderHelper(n.left, r); preorderHelper(n.right, r);
    }

    public static List<Integer> inorder(TreeNode root) {
        List<Integer> res = new ArrayList<>();
        inorderHelper(root, res);
        return res;
    }
    private static void inorderHelper(TreeNode n, List<Integer> r) {
        if (n == null) return;
        inorderHelper(n.left, r); r.add(n.val); inorderHelper(n.right, r);
    }

    // ==================== LEVEL ORDER DISPLAY ====================
    public static void levelOrderDisplay(TreeNode root) {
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
        System.out.println("===== Binary Tree Serializer/Deserializer =====\n");

        // Build sample tree:     1
        //                       / \
        //                      2   3
        //                         / \
        //                        4   5
        TreeNode root = new TreeNode(1);
        root.left = new TreeNode(2);
        root.right = new TreeNode(3);
        root.right.left = new TreeNode(4);
        root.right.right = new TreeNode(5);

        System.out.println("--- Original Tree ---");
        levelOrderDisplay(root);

        // DFS serialization
        System.out.println("\n--- DFS Preorder Serialization (LC 297) ---");
        String dfs = serializeDFS(root);
        System.out.println("  Serialized:   " + dfs);
        TreeNode restored = deserializeDFS(dfs);
        System.out.println("  Deserialized:");
        levelOrderDisplay(restored);
        System.out.println("  Roundtrip OK: " + serializeDFS(restored).equals(dfs));

        // BFS serialization
        System.out.println("\n--- BFS Level-Order Serialization ---");
        String bfs = serializeBFS(root);
        System.out.println("  Serialized:   " + bfs);
        TreeNode restored2 = deserializeBFS(bfs);
        System.out.println("  Deserialized:");
        levelOrderDisplay(restored2);

        // Build from preorder + inorder
        System.out.println("\n--- Build from Preorder + Inorder (LC 105) ---");
        int[] pre = {3, 9, 20, 15, 7};
        int[] in = {9, 3, 15, 20, 7};
        System.out.println("  Preorder: " + Arrays.toString(pre));
        System.out.println("  Inorder:  " + Arrays.toString(in));
        TreeNode built = buildFromPreIn(pre, in);
        System.out.println("  Reconstructed:");
        levelOrderDisplay(built);

        // Build from inorder + postorder
        System.out.println("\n--- Build from Inorder + Postorder (LC 106) ---");
        int[] post = {9, 15, 7, 20, 3};
        System.out.println("  Inorder:   " + Arrays.toString(in));
        System.out.println("  Postorder: " + Arrays.toString(post));
        TreeNode built2 = buildFromInPost(in, post);
        System.out.println("  Reconstructed:");
        levelOrderDisplay(built2);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Serialize/Deserialize  2. Build (pre+in)  3. Build (in+post)  4. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  DFS string (e.g. 1,2,#,#,3,#,#): ");
                    String s = scanner.nextLine();
                    TreeNode t = deserializeDFS(s);
                    System.out.println("  Tree:"); levelOrderDisplay(t);
                    System.out.println("  Re-serialized: " + serializeDFS(t)); break;
                case 2:
                    System.out.print("  Preorder: ");
                    int[] pi = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Inorder: ");
                    int[] ii = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    TreeNode bt = buildFromPreIn(pi, ii);
                    levelOrderDisplay(bt); break;
                case 3:
                    System.out.print("  Inorder: ");
                    int[] i2 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    System.out.print("  Postorder: ");
                    int[] p2 = Arrays.stream(scanner.nextLine().split("\\s+")).mapToInt(Integer::parseInt).toArray();
                    TreeNode bt2 = buildFromInPost(i2, p2);
                    levelOrderDisplay(bt2); break;
                case 4: running = false; break;
            }
        }
        scanner.close();
    }
}
