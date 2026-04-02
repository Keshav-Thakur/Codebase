import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

/**
 * ============================================================
 * SPELL CHECKER USING HASHING
 * ============================================================
 * 
 * CONCEPT: Uses a HashSet (hash table) to store a dictionary
 * of valid words. Spell checking becomes an O(1) lookup!
 * 
 * HOW HASHING WORKS (Interview must-know):
 * 1. A hash function converts a key to an integer (hash code)
 * 2. The hash code maps to a bucket/index in an array
 * 3. Collisions (two keys → same bucket) are handled by:
 *    - Chaining: each bucket has a linked list of entries
 *    - Open addressing: probe for next empty slot
 * 
 * JAVA'S HASHING:
 * - HashMap<K,V>: key-value pairs, O(1) avg get/put
 * - HashSet<E>: unique elements, O(1) avg add/contains
 * - Object.hashCode(): returns int hash code
 * - String hash: s[0]*31^(n-1) + s[1]*31^(n-2) + ... + s[n-1]
 * 
 * KEY INTERVIEW TOPICS:
 * - Hash function properties (deterministic, uniform distribution)
 * - Collision resolution strategies
 * - Load factor and rehashing
 * - HashSet vs HashMap vs Hashtable
 * - Time: O(1) average, O(n) worst case (all collisions)
 * 
 * WHY HASHING FOR SPELL CHECK?
 * - Dictionary has thousands of words
 * - Need very fast lookup: "Is this word valid?"
 * - HashSet gives O(1) average lookup vs O(n) for list/array
 * ============================================================
 */
public class SpellChecker {

    // Dictionary stored as a HashSet — O(1) average lookup
    // INTERVIEW: HashSet uses HashMap internally! Each element
    // is a key in the HashMap with a dummy value.
    static Set<String> dictionary = new HashSet<>();

    // Suggestions cache using HashMap — word → suggested corrections
    static Map<String, String> commonMisspellings = new HashMap<>();

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // Load dictionary
        loadDictionary();
        loadCommonMisspellings();

        System.out.println("===== Spell Checker (Hashing) =====");
        System.out.println("Dictionary loaded with " + dictionary.size() + " words.\n");

        boolean running = true;
        while (running) {
            System.out.println("\n1. Check a word");
            System.out.println("2. Check a sentence");
            System.out.println("3. Add word to dictionary");
            System.out.println("4. Show suggestions for misspelled word");
            System.out.println("5. Dictionary statistics");
            System.out.println("6. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: checkWord(scanner); break;
                case 2: checkSentence(scanner); break;
                case 3: addWord(scanner); break;
                case 4: suggestCorrection(scanner); break;
                case 5: showStats(); break;
                case 6: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * LOAD DICTIONARY — O(n) to build hash set
     * INTERVIEW: Building a HashSet is O(n) where n = number of words.
     * Each insert is O(1) average, so n inserts = O(n).
     */
    static void loadDictionary() {
        // Sample dictionary — in production, load from a file
        String[] words = {
            "the", "be", "to", "of", "and", "a", "in", "that", "have", "i",
            "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
            "this", "but", "his", "by", "from", "they", "we", "say", "her",
            "she", "or", "an", "will", "my", "one", "all", "would", "there",
            "their", "what", "so", "up", "out", "if", "about", "who", "get",
            "which", "go", "me", "when", "make", "can", "like", "time", "no",
            "just", "him", "know", "take", "people", "into", "year", "your",
            "good", "some", "could", "them", "see", "other", "than", "then",
            "now", "look", "only", "come", "its", "over", "think", "also",
            "back", "after", "use", "two", "how", "our", "work", "first",
            "well", "way", "even", "new", "want", "because", "any", "these",
            "give", "day", "most", "us", "great", "hello", "world", "java",
            "programming", "computer", "science", "algorithm", "data",
            "structure", "hash", "table", "tree", "graph", "stack", "queue",
            "array", "list", "map", "set", "string", "number", "function",
            "class", "object", "method", "variable", "loop", "condition",
            "input", "output", "file", "system", "memory", "search", "sort",
            "binary", "linked", "node", "pointer", "reference", "interface",
            "abstract", "inheritance", "polymorphism", "encapsulation"
        };

        // INTERVIEW: HashSet.add() returns false if element already exists
        // This is useful for detecting duplicates!
        for (String word : words) {
            dictionary.add(word.toLowerCase());
        }
    }

    /**
     * LOAD COMMON MISSPELLINGS
     * Using HashMap for word → correction mapping
     * INTERVIEW: HashMap stores key-value pairs with O(1) avg access
     */
    static void loadCommonMisspellings() {
        commonMisspellings.put("teh", "the");
        commonMisspellings.put("recieve", "receive");
        commonMisspellings.put("wierd", "weird");
        commonMisspellings.put("occured", "occurred");
        commonMisspellings.put("seperate", "separate");
        commonMisspellings.put("definately", "definitely");
        commonMisspellings.put("goverment", "government");
        commonMisspellings.put("enviroment", "environment");
        commonMisspellings.put("programing", "programming");
        commonMisspellings.put("algorthm", "algorithm");
        commonMisspellings.put("struture", "structure");
    }

    /**
     * CHECK WORD — O(1) average using HashSet.contains()
     * INTERVIEW: This is the core operation! HashSet lookup:
     * 1. Compute hashCode() of the word
     * 2. Map to bucket index: hashCode % arrayLength
     * 3. Search within the bucket (usually 0-2 elements)
     */
    static void checkWord(Scanner scanner) {
        System.out.print("Enter word: ");
        String word = scanner.nextLine().trim().toLowerCase();

        // O(1) average lookup — the power of hashing!
        if (dictionary.contains(word)) {
            System.out.println("'" + word + "' is CORRECT ✓");
        } else {
            System.out.println("'" + word + "' is MISSPELLED ✗");

            // Try to suggest a correction
            if (commonMisspellings.containsKey(word)) {
                System.out.println("Did you mean: " + commonMisspellings.get(word) + "?");
            } else {
                // Find similar words (simple edit distance approach)
                System.out.println("Suggestions: " + findSimilar(word));
            }
        }
    }

    /**
     * CHECK SENTENCE — Split and check each word
     */
    static void checkSentence(Scanner scanner) {
        System.out.print("Enter sentence: ");
        String sentence = scanner.nextLine();

        // Remove punctuation and split by spaces
        String[] words = sentence.replaceAll("[^a-zA-Z\\s]", "").toLowerCase().split("\\s+");

        System.out.println("\n--- Spell Check Results ---");
        int errors = 0;
        for (String word : words) {
            if (word.isEmpty()) continue;
            boolean correct = dictionary.contains(word);
            if (!correct) {
                errors++;
                String suggestion = commonMisspellings.getOrDefault(word, "no suggestion");
                System.out.println("  ✗ '" + word + "' — suggestion: " + suggestion);
            }
        }

        if (errors == 0) {
            System.out.println("  All words are correct! ✓");
        } else {
            System.out.println("\nTotal errors: " + errors);
        }
    }

    /**
     * ADD WORD TO DICTIONARY — O(1) average
     * INTERVIEW: HashSet.add() computes hash, places in bucket.
     * If word already exists, it returns false (no duplicates in sets).
     */
    static void addWord(Scanner scanner) {
        System.out.print("Enter word to add: ");
        String word = scanner.nextLine().trim().toLowerCase();

        if (dictionary.add(word)) {
            System.out.println("'" + word + "' added to dictionary.");
        } else {
            System.out.println("'" + word + "' already in dictionary.");
        }
    }

    /**
     * SUGGEST CORRECTION — Simple similarity check
     * INTERVIEW: Real spell checkers use Edit Distance (Levenshtein).
     * This simplified version checks for words that differ by 1 character.
     * 
     * Edit Distance between two strings = minimum number of
     * insertions, deletions, or substitutions to transform one to the other.
     */
    static void suggestCorrection(Scanner scanner) {
        System.out.print("Enter misspelled word: ");
        String word = scanner.nextLine().trim().toLowerCase();

        // Check known misspellings first — O(1) HashMap lookup
        if (commonMisspellings.containsKey(word)) {
            System.out.println("Suggestion: " + commonMisspellings.get(word));
        } else {
            String similar = findSimilar(word);
            System.out.println("Similar words found: " + similar);
        }
    }

    /**
     * FIND SIMILAR WORDS
     * INTERVIEW CONCEPT: This is a simplified edit distance.
     * We check if any dictionary word differs by at most 1 character.
     * 
     * Real-world uses Levenshtein Distance (DP approach):
     *   dp[i][j] = min operations to convert first i chars to first j chars
     */
    static String findSimilar(String word) {
        StringBuilder suggestions = new StringBuilder();

        for (String dictWord : dictionary) {
            // Only compare words of similar length
            if (Math.abs(dictWord.length() - word.length()) <= 1) {
                if (editDistance(word, dictWord) <= 2) {
                    if (suggestions.length() > 0) suggestions.append(", ");
                    suggestions.append(dictWord);
                }
            }
        }

        return suggestions.length() > 0 ? suggestions.toString() : "no suggestions";
    }

    /**
     * EDIT DISTANCE (Levenshtein) — Classic DP problem!
     * TIME: O(m*n) where m and n are string lengths
     * SPACE: O(m*n) for the DP table
     * 
     * INTERVIEW: This is a very common DP question!
     * dp[i][j] = edit distance between first i chars of s1 and first j chars of s2
     */
    static int editDistance(String s1, String s2) {
        int m = s1.length(), n = s2.length();
        int[][] dp = new int[m + 1][n + 1];

        // Base cases: transforming empty string
        for (int i = 0; i <= m; i++) dp[i][0] = i; // Delete all chars
        for (int j = 0; j <= n; j++) dp[0][j] = j; // Insert all chars

        // Fill the DP table
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (s1.charAt(i - 1) == s2.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1]; // Characters match, no cost
                } else {
                    dp[i][j] = 1 + Math.min(
                        dp[i - 1][j - 1], // Replace
                        Math.min(
                            dp[i - 1][j],  // Delete
                            dp[i][j - 1]   // Insert
                        )
                    );
                }
            }
        }
        return dp[m][n];
    }

    static void showStats() {
        System.out.println("\n--- Dictionary Statistics ---");
        System.out.println("Total words: " + dictionary.size());
        System.out.println("Known misspellings: " + commonMisspellings.size());
        System.out.println("Hash table implementation: java.util.HashSet");
        System.out.println("Load factor: 0.75 (default)");
        System.out.println("Avg lookup time: O(1)");
    }
}
