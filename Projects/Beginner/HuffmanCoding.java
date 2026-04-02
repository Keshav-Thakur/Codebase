import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Scanner;

/**
 * ============================================================
 * FILE COMPRESSION USING HUFFMAN CODING
 * ============================================================
 * 
 * CONCEPT: Huffman Coding is a greedy algorithm that assigns
 * variable-length binary codes to characters based on frequency.
 * More frequent characters get shorter codes → compression!
 * 
 * ALGORITHM:
 * 1. Count frequency of each character
 * 2. Create a leaf node for each character
 * 3. Build a min-heap (priority queue) of nodes by frequency
 * 4. Repeatedly extract two minimum nodes, merge them into
 *    a new internal node with combined frequency
 * 5. The final node is the root of the Huffman Tree
 * 6. Traverse tree: left = 0, right = 1 → generates codes
 * 
 * KEY INTERVIEW TOPICS:
 * - Greedy algorithm (locally optimal → globally optimal)
 * - Binary tree construction
 * - Priority Queue (Min-Heap)
 * - Prefix-free codes (no code is prefix of another)
 * - Variable-length encoding vs fixed-length (ASCII)
 * 
 * WHY HUFFMAN IS OPTIMAL:
 * - Produces minimum-length prefix-free code
 * - More frequent chars → shorter codes → less total bits
 * - Prefix-free: no ambiguity when decoding
 * 
 * TIME COMPLEXITY: O(n log n) — n is number of unique characters
 * SPACE COMPLEXITY: O(n) for the tree
 * ============================================================
 */
public class HuffmanCoding {

    /**
     * HUFFMAN TREE NODE
     * Can be a leaf (has character) or internal node (has children).
     * Implements Comparable for PriorityQueue ordering.
     * 
     * INTERVIEW: PriorityQueue requires elements to be Comparable
     * or provide a Comparator. Here we use Comparable.
     */
    static class HuffmanNode implements Comparable<HuffmanNode> {
        char character;
        int frequency;
        HuffmanNode left, right;

        // Leaf node constructor
        HuffmanNode(char character, int frequency) {
            this.character = character;
            this.frequency = frequency;
            this.left = this.right = null;
        }

        // Internal node constructor
        HuffmanNode(int frequency, HuffmanNode left, HuffmanNode right) {
            this.character = '\0'; // Internal nodes don't have characters
            this.frequency = frequency;
            this.left = left;
            this.right = right;
        }

        boolean isLeaf() {
            return left == null && right == null;
        }

        // INTERVIEW: compareTo defines the natural ordering
        // PriorityQueue (min-heap) uses this to order nodes
        @Override
        public int compareTo(HuffmanNode other) {
            return this.frequency - other.frequency; // Lower frequency = higher priority
        }
    }

    // Store the generated Huffman codes
    static Map<Character, String> huffmanCodes = new HashMap<>();

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("===== Huffman Coding Compression =====\n");

        boolean running = true;
        while (running) {
            System.out.println("1. Compress a string");
            System.out.println("2. Demo with sample text");
            System.out.println("3. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1:
                    System.out.print("Enter text to compress: ");
                    String input = scanner.nextLine();
                    compress(input);
                    break;
                case 2:
                    demo();
                    break;
                case 3:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * MAIN COMPRESSION PIPELINE
     * Shows the complete Huffman coding process step by step.
     */
    static void compress(String text) {
        if (text == null || text.isEmpty()) {
            System.out.println("Empty input!");
            return;
        }

        huffmanCodes.clear();

        // STEP 1: Count character frequencies — O(n)
        // INTERVIEW: HashMap for frequency counting is a classic pattern!
        System.out.println("\n--- Step 1: Character Frequency Count ---");
        Map<Character, Integer> freqMap = new HashMap<>();
        for (char ch : text.toCharArray()) {
            // getOrDefault avoids null checks — very clean!
            freqMap.put(ch, freqMap.getOrDefault(ch, 0) + 1);
        }

        for (Map.Entry<Character, Integer> entry : freqMap.entrySet()) {
            char displayChar = entry.getKey() == ' ' ? '⎵' : entry.getKey();
            System.out.println("  '" + displayChar + "' → " + entry.getValue());
        }

        // Handle edge case: single unique character
        if (freqMap.size() == 1) {
            char onlyChar = freqMap.keySet().iterator().next();
            huffmanCodes.put(onlyChar, "0");
            System.out.println("\nOnly one unique character. Code: '0'");
            showResults(text);
            return;
        }

        // STEP 2: Build Min-Heap using PriorityQueue — O(n)
        // INTERVIEW: PriorityQueue in Java is a Min-Heap by default.
        // Elements are ordered by compareTo() (natural ordering).
        System.out.println("\n--- Step 2: Build Min-Heap ---");
        PriorityQueue<HuffmanNode> minHeap = new PriorityQueue<>();

        for (Map.Entry<Character, Integer> entry : freqMap.entrySet()) {
            // Each character becomes a leaf node in the heap
            minHeap.offer(new HuffmanNode(entry.getKey(), entry.getValue()));
        }
        System.out.println("Min-heap created with " + minHeap.size() + " nodes.");

        // STEP 3: Build Huffman Tree — O(n log n)
        // INTERVIEW KEY ALGORITHM:
        // Repeat until only 1 node remains:
        //   1. Extract two nodes with minimum frequency
        //   2. Create new internal node with combined frequency
        //   3. The two extracted nodes become children
        //   4. Insert new node back into heap
        System.out.println("\n--- Step 3: Build Huffman Tree ---");
        int step = 1;

        while (minHeap.size() > 1) {
            // Extract two minimums
            HuffmanNode left = minHeap.poll();   // Smallest
            HuffmanNode right = minHeap.poll();  // Second smallest

            // Create internal node with combined frequency
            int combinedFreq = left.frequency + right.frequency;
            HuffmanNode merged = new HuffmanNode(combinedFreq, left, right);

            // Insert back into heap
            minHeap.offer(merged);

            System.out.println("  Merge #" + step + ": (" + left.frequency +
                             " + " + right.frequency + ") = " + combinedFreq);
            step++;
        }

        // The remaining node is the root of the Huffman Tree
        HuffmanNode root = minHeap.poll();
        System.out.println("Huffman Tree built! Root frequency: " + root.frequency);

        // STEP 4: Generate codes by traversing the tree — O(n)
        // Left edge = 0, Right edge = 1
        System.out.println("\n--- Step 4: Generate Huffman Codes ---");
        generateCodes(root, "");

        for (Map.Entry<Character, String> entry : huffmanCodes.entrySet()) {
            char displayChar = entry.getKey() == ' ' ? '⎵' : entry.getKey();
            System.out.println("  '" + displayChar + "' → " + entry.getValue() +
                             " (" + entry.getValue().length() + " bits)");
        }

        // STEP 5: Encode the text
        showResults(text);
    }

    /**
     * GENERATE CODES — Recursive tree traversal
     * INTERVIEW: This is a pre-order traversal variant.
     * - Go left: append '0'
     * - Go right: append '1'
     * - At leaf: save the accumulated code
     * 
     * WHY PREFIX-FREE?
     * Because codes are only assigned at LEAF nodes.
     * Any path to a leaf never passes through another leaf,
     * so no code is a prefix of another code.
     */
    static void generateCodes(HuffmanNode node, String code) {
        if (node == null) return;

        // Leaf node — store the code
        if (node.isLeaf()) {
            huffmanCodes.put(node.character, code.isEmpty() ? "0" : code);
            return;
        }

        // Recurse left with '0' appended
        generateCodes(node.left, code + "0");

        // Recurse right with '1' appended
        generateCodes(node.right, code + "1");
    }

    /**
     * SHOW COMPRESSION RESULTS
     * Compare original size (ASCII: 8 bits/char) with Huffman encoding.
     */
    static void showResults(String text) {
        System.out.println("\n--- Step 5: Compression Results ---");

        // Encode the text
        StringBuilder encoded = new StringBuilder();
        for (char ch : text.toCharArray()) {
            encoded.append(huffmanCodes.get(ch));
        }

        // Calculate sizes
        int originalBits = text.length() * 8; // ASCII: 8 bits per character
        int compressedBits = encoded.length();
        double ratio = (1.0 - (double) compressedBits / originalBits) * 100;

        System.out.println("Original text: \"" + text + "\"");
        System.out.println("Encoded: " + encoded);
        System.out.println("\nOriginal size:   " + originalBits + " bits (" + text.length() + " chars × 8 bits)");
        System.out.println("Compressed size: " + compressedBits + " bits");
        System.out.printf("Compression:     %.1f%% saved%n", ratio);

        // Decode to verify
        System.out.println("\n--- Verification: Decoding ---");
        String decoded = decode(encoded.toString());
        System.out.println("Decoded: \"" + decoded + "\"");
        System.out.println("Match: " + text.equals(decoded));
    }

    /**
     * DECODE — Reverse the encoding using the code map
     * INTERVIEW: Build reverse map (code → character) and match
     * prefixes. Since codes are prefix-free, there's only one valid match.
     */
    static String decode(String encoded) {
        // Build reverse map: code → character
        Map<String, Character> reverseMap = new HashMap<>();
        for (Map.Entry<Character, String> entry : huffmanCodes.entrySet()) {
            reverseMap.put(entry.getValue(), entry.getKey());
        }

        StringBuilder decoded = new StringBuilder();
        StringBuilder currentCode = new StringBuilder();

        for (char bit : encoded.toCharArray()) {
            currentCode.append(bit);
            // Check if current accumulated bits match any code
            if (reverseMap.containsKey(currentCode.toString())) {
                decoded.append(reverseMap.get(currentCode.toString()));
                currentCode.setLength(0); // Reset for next character
            }
        }

        return decoded.toString();
    }

    /**
     * DEMO — Run with a sample text to show everything working
     */
    static void demo() {
        System.out.println("\n====== HUFFMAN CODING DEMO ======");
        compress("hello world huffman coding");
    }
}
