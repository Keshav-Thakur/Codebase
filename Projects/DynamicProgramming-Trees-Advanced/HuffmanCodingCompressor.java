import java.util.*;

/**
 * ============================================================
 * HUFFMAN CODING COMPRESSOR — Greedy + Heap
 * ============================================================
 *
 * CONCEPT: Build optimal prefix-free binary encoding.
 * Frequent characters get shorter codes. Greedy approach.
 *
 * ALGORITHM:
 * 1. Count character frequencies
 * 2. Create leaf nodes, add to min-heap
 * 3. While heap.size > 1:
 *    - Extract two smallest nodes
 *    - Create parent with combined frequency
 *    - Add parent back to heap
 * 4. The remaining node is the root
 *
 * PROPERTIES:
 * ┌────────────────────────┬──────────────────────────────────┐
 * │ Prefix-free            │ No code is prefix of another     │
 * │ Optimal                │ Minimizes weighted path length   │
 * │ Variable-length        │ Frequent chars → shorter codes   │
 * │ Lossless               │ Perfect reconstruction           │
 * └────────────────────────┴──────────────────────────────────┘
 *
 * INTERVIEW TIP: Huffman is the canonical greedy algorithm.
 * Proof: greedy-choice property + optimal substructure.
 *
 * Time: O(N log N), Space: O(N)
 * ============================================================
 */
public class HuffmanCodingCompressor {

    // ==================== HUFFMAN NODE ====================
    static class HuffNode implements Comparable<HuffNode> {
        char ch;
        int freq;
        HuffNode left, right;

        HuffNode(char ch, int freq) {
            this.ch = ch;
            this.freq = freq;
        }

        HuffNode(int freq, HuffNode left, HuffNode right) {
            this.ch = '\0';
            this.freq = freq;
            this.left = left;
            this.right = right;
        }

        boolean isLeaf() { return left == null && right == null; }

        @Override
        public int compareTo(HuffNode other) {
            return this.freq - other.freq;
        }
    }

    // ==================== BUILD HUFFMAN TREE ====================
    /**
     * Greedy: always merge the two smallest frequency nodes.
     *
     * INTERVIEW: This greedy choice is provably optimal.
     * Less frequent chars end up deeper in the tree (longer codes).
     *
     * Time: O(N log N), Space: O(N)
     */
    public static HuffNode buildTree(Map<Character, Integer> freqMap) {
        PriorityQueue<HuffNode> heap = new PriorityQueue<>();
        for (Map.Entry<Character, Integer> e : freqMap.entrySet())
            heap.offer(new HuffNode(e.getKey(), e.getValue()));

        if (heap.size() == 1) {
            HuffNode single = heap.poll();
            return new HuffNode(single.freq, single, null);
        }

        while (heap.size() > 1) {
            HuffNode left = heap.poll();
            HuffNode right = heap.poll();
            heap.offer(new HuffNode(left.freq + right.freq, left, right));
        }
        return heap.poll();
    }

    // ==================== GENERATE CODES ====================
    public static Map<Character, String> generateCodes(HuffNode root) {
        Map<Character, String> codes = new HashMap<>();
        if (root != null) buildCodes(root, "", codes);
        return codes;
    }

    private static void buildCodes(HuffNode node, String code, Map<Character, String> codes) {
        if (node.isLeaf()) {
            codes.put(node.ch, code.isEmpty() ? "0" : code);
            return;
        }
        if (node.left != null) buildCodes(node.left, code + "0", codes);
        if (node.right != null) buildCodes(node.right, code + "1", codes);
    }

    // ==================== ENCODE ====================
    public static String encode(String text, Map<Character, String> codes) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) sb.append(codes.get(c));
        return sb.toString();
    }

    // ==================== DECODE ====================
    public static String decode(String encoded, HuffNode root) {
        StringBuilder sb = new StringBuilder();
        HuffNode current = root;

        for (char bit : encoded.toCharArray()) {
            current = (bit == '0') ? current.left : current.right;
            if (current.isLeaf()) {
                sb.append(current.ch);
                current = root;
            }
        }
        return sb.toString();
    }

    // ==================== COMPUTE FREQUENCIES ====================
    public static Map<Character, Integer> computeFreq(String text) {
        Map<Character, Integer> freq = new HashMap<>();
        for (char c : text.toCharArray())
            freq.merge(c, 1, Integer::sum);
        return freq;
    }

    // ==================== COMPRESSION STATS ====================
    public static void compressionStats(String text, String encoded) {
        int originalBits = text.length() * 8; // ASCII
        int compressedBits = encoded.length();
        double ratio = (double) compressedBits / originalBits * 100;
        double savings = 100 - ratio;

        System.out.printf("  Original:   %d chars × 8 = %d bits%n", text.length(), originalBits);
        System.out.printf("  Compressed: %d bits%n", compressedBits);
        System.out.printf("  Ratio:      %.1f%% (saved %.1f%%)%n", ratio, savings);
    }

    // ==================== VISUALIZE TREE ====================
    public static void visualizeTree(HuffNode node, String prefix, boolean isLeft) {
        if (node == null) return;

        System.out.print("    " + prefix);
        System.out.print(isLeft ? "├── " : "└── ");

        if (node.isLeaf()) {
            String ch = node.ch == ' ' ? "SPC" : "'" + node.ch + "'";
            System.out.printf("%s (%d)%n", ch, node.freq);
        } else {
            System.out.printf("[%d]%n", node.freq);
        }

        visualizeTree(node.left, prefix + (isLeft ? "│   " : "    "), true);
        visualizeTree(node.right, prefix + (isLeft ? "│   " : "    "), false);
    }

    // ==================== FULL ANALYSIS ====================
    public static void analyze(String text) {
        System.out.printf("\n  Text: \"%s\"%n", text.length() > 50 ? text.substring(0, 50) + "..." : text);

        Map<Character, Integer> freq = computeFreq(text);
        HuffNode tree = buildTree(freq);
        Map<Character, String> codes = generateCodes(tree);

        // Sort codes by frequency
        List<Map.Entry<Character, String>> sortedCodes = new ArrayList<>(codes.entrySet());
        sortedCodes.sort((a, b) -> freq.get(b.getKey()) - freq.get(a.getKey()));

        System.out.println("  Code Table:");
        System.out.println("  ┌──────┬───────┬────────────────┬─────┐");
        System.out.println("  │ Char │ Freq  │ Code           │ Len │");
        System.out.println("  ├──────┼───────┼────────────────┼─────┤");
        for (Map.Entry<Character, String> e : sortedCodes) {
            char c = e.getKey();
            String ch = c == ' ' ? "SPC" : "'" + c + "'";
            System.out.printf("  │ %-4s │ %5d │ %-14s │ %3d │%n",
                ch, freq.get(c), e.getValue(), e.getValue().length());
        }
        System.out.println("  └──────┴───────┴────────────────┴─────┘");

        String encoded = encode(text, codes);
        compressionStats(text, encoded);

        System.out.println("\n  Huffman Tree:");
        visualizeTree(tree, "", false);

        // Verify roundtrip
        String decoded = decode(encoded, tree);
        System.out.println("  Decode matches: " + decoded.equals(text));
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        System.out.println("===== Huffman Coding Compressor (Greedy + Heap) =====\n");

        // Simple example
        System.out.println("--- Simple Example ---");
        analyze("aaaaabbbccdd");

        // English text
        System.out.println("\n--- English Text ---");
        analyze("huffman coding is a greedy algorithm used for lossless data compression");

        // Repeated characters (best case)
        System.out.println("\n--- Best Case (few unique chars) ---");
        analyze("aaaaaaaaabbbbbccdd");

        // Worst case (all unique)
        System.out.println("\n--- Worst Case (all unique) ---");
        analyze("abcdefghij");

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Compress text  2. Encode/Decode  3. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("  Text: "); String t = scanner.nextLine();
                    analyze(t); break;
                case 2:
                    System.out.print("  Text: "); String t2 = scanner.nextLine();
                    Map<Character, Integer> f = computeFreq(t2);
                    HuffNode tree = buildTree(f);
                    Map<Character, String> codes = generateCodes(tree);
                    String enc = encode(t2, codes);
                    System.out.println("  Encoded: " + (enc.length() > 60 ? enc.substring(0, 60) + "..." : enc));
                    System.out.println("  Decoded: " + decode(enc, tree)); break;
                case 3: running = false; break;
            }
        }
        scanner.close();
    }
}
