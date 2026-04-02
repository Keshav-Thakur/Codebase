import java.util.*;

/**
 * ============================================================
 * SPELL CHECKER USING TRIE + HASHING
 * ============================================================
 *
 * CONCEPT: Combines Trie (for prefix search & word structure)
 * with Hashing (for O(1) lookups and edit distance suggestions).
 * More advanced than the Beginner SpellChecker — uses a Trie
 * to generate intelligent suggestions by exploring near-misses.
 *
 * SUGGESTION STRATEGIES:
 * 1. DELETION: Remove one char ("helo" → "hlo", "heo", "hel")
 * 2. INSERTION: Add one char ("helo" → "ahelo", "haelo", ...)
 * 3. SUBSTITUTION: Replace one char ("helo" → "aelo", "hblo", ...)
 * 4. TRANSPOSITION: Swap adjacent chars ("helo" → "ehlo", "hleo", ...)
 *
 * These are all words within EDIT DISTANCE 1 (Damerau-Levenshtein).
 *
 * DATA STRUCTURES:
 * - Trie: stores dictionary, O(L) lookup, prefix-based exploration
 * - HashSet: O(1) word existence check
 * - HashMap: word → frequency for ranking suggestions
 *
 * TIME COMPLEXITIES:
 *   Check word:    O(L) via Trie or O(1) via HashSet
 *   Suggestions:   O(26 * L) for 1-edit candidates
 *   Prefix search: O(L + results)
 * ============================================================
 */
public class SpellCheckerTrie {

    // ==================== TRIE ====================
    static class TrieNode {
        TrieNode[] children = new TrieNode[26];
        boolean isWord;
        String word;
    }

    private TrieNode root = new TrieNode();
    private Set<String> wordSet = new HashSet<>();
    private Map<String, Integer> wordFrequency = new HashMap<>();

    /**
     * INSERT into Trie + HashSet
     */
    public void addWord(String word) {
        String lower = word.toLowerCase();
        wordSet.add(lower);
        wordFrequency.merge(lower, 1, Integer::sum);

        TrieNode node = root;
        for (char ch : lower.toCharArray()) {
            int idx = ch - 'a';
            if (node.children[idx] == null) {
                node.children[idx] = new TrieNode();
            }
            node = node.children[idx];
        }
        node.isWord = true;
        node.word = lower;
    }

    /**
     * CHECK — Is word correctly spelled? O(1) via HashSet
     */
    public boolean isCorrect(String word) {
        return wordSet.contains(word.toLowerCase());
    }

    /**
     * SUGGEST CORRECTIONS — Generate all words within edit distance 1
     *
     * INTERVIEW KEY CONCEPT:
     * Instead of computing edit distance against every dictionary word O(n*L),
     * we GENERATE all possible 1-edit variants and check which ones exist
     * in our dictionary. Much faster for large dictionaries!
     *
     * Number of candidates generated:
     *   Deletions:     L candidates
     *   Insertions:    26 * (L+1) candidates
     *   Substitutions: 25 * L candidates
     *   Transpositions: L-1 candidates
     *   Total: ~54L + 26, typically a few hundred for normal words
     */
    public List<String> suggest(String word) {
        String lower = word.toLowerCase();
        Set<String> candidates = new LinkedHashSet<>();

        // STRATEGY 1: DELETIONS — remove each character
        // "hello" → "ello", "hllo", "helo", "helo", "hell"
        for (int i = 0; i < lower.length(); i++) {
            String candidate = lower.substring(0, i) + lower.substring(i + 1);
            if (wordSet.contains(candidate)) {
                candidates.add(candidate);
            }
        }

        // STRATEGY 2: INSERTIONS — insert each letter at each position
        // "helo" → "ahelo", "bhelo", ..., "heloa", "helob", ...
        for (int i = 0; i <= lower.length(); i++) {
            for (char c = 'a'; c <= 'z'; c++) {
                String candidate = lower.substring(0, i) + c + lower.substring(i);
                if (wordSet.contains(candidate)) {
                    candidates.add(candidate);
                }
            }
        }

        // STRATEGY 3: SUBSTITUTIONS — replace each char with each letter
        // "helo" → "aelo", "belo", ..., "hezo"
        for (int i = 0; i < lower.length(); i++) {
            for (char c = 'a'; c <= 'z'; c++) {
                if (c != lower.charAt(i)) {
                    String candidate = lower.substring(0, i) + c + lower.substring(i + 1);
                    if (wordSet.contains(candidate)) {
                        candidates.add(candidate);
                    }
                }
            }
        }

        // STRATEGY 4: TRANSPOSITIONS — swap adjacent characters
        // "helo" → "ehlo", "hleo", "hoel"
        for (int i = 0; i < lower.length() - 1; i++) {
            char[] chars = lower.toCharArray();
            char temp = chars[i];
            chars[i] = chars[i + 1];
            chars[i + 1] = temp;
            String candidate = new String(chars);
            if (wordSet.contains(candidate)) {
                candidates.add(candidate);
            }
        }

        // Sort by frequency (most common words first)
        List<String> result = new ArrayList<>(candidates);
        result.sort((a, b) -> wordFrequency.getOrDefault(b, 0) - wordFrequency.getOrDefault(a, 0));

        return result;
    }

    /**
     * AUTOCOMPLETE using Trie — prefix search
     */
    public List<String> autocomplete(String prefix) {
        List<String> results = new ArrayList<>();
        TrieNode node = root;

        for (char ch : prefix.toLowerCase().toCharArray()) {
            int idx = ch - 'a';
            if (node.children[idx] == null) return results;
            node = node.children[idx];
        }

        collectWords(node, results, 10);
        return results;
    }

    private void collectWords(TrieNode node, List<String> results, int max) {
        if (results.size() >= max) return;
        if (node.isWord) results.add(node.word);
        for (int i = 0; i < 26; i++) {
            if (node.children[i] != null) {
                collectWords(node.children[i], results, max);
            }
        }
    }

    /**
     * CHECK SENTENCE — Spell check each word with context
     */
    public void checkSentence(String sentence) {
        String[] words = sentence.split("\\s+");
        int errors = 0;

        System.out.println("\n--- Spell Check Results ---");
        for (String word : words) {
            String cleaned = word.replaceAll("[^a-zA-Z]", "");
            if (cleaned.isEmpty()) continue;

            if (isCorrect(cleaned)) {
                System.out.println("  ✓ " + word);
            } else {
                errors++;
                List<String> suggestions = suggest(cleaned);
                System.out.println("  ✗ " + word + " → suggestions: " +
                    (suggestions.isEmpty() ? "none" : suggestions));
            }
        }
        System.out.println("Errors found: " + errors);
    }

    // ==================== DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Spell Checker (Trie + Hashing) =====\n");

        SpellCheckerTrie checker = new SpellCheckerTrie();

        // Load dictionary
        String[] dictionary = {
            "the", "be", "to", "of", "and", "a", "in", "that", "have", "it",
            "for", "not", "on", "with", "he", "as", "you", "do", "at", "this",
            "but", "his", "by", "from", "they", "we", "say", "her", "she",
            "or", "will", "my", "one", "all", "would", "there", "their", "what",
            "about", "which", "when", "make", "can", "like", "time", "just",
            "him", "know", "take", "people", "into", "year", "your", "good",
            "some", "them", "see", "other", "than", "then", "now", "look",
            "only", "come", "think", "also", "back", "after", "use", "how",
            "our", "work", "first", "well", "way", "even", "new", "want",
            "because", "any", "these", "give", "day", "most", "us",
            "hello", "world", "java", "programming", "computer", "science",
            "algorithm", "data", "structure", "beautiful", "believe", "receive",
            "develop", "development", "environment", "government", "separate",
            "definitely", "necessary", "occurred", "reference", "experience",
            "application", "performance", "function", "implement"
        };
        for (String w : dictionary) checker.addWord(w);
        System.out.println("Dictionary loaded: " + dictionary.length + " words\n");

        // Demo spell checking
        System.out.println("--- Single Word Checks ---");
        String[] testWords = {"hello", "helo", "wrold", "progrmaing", "teh", "definately", "recieve"};
        for (String w : testWords) {
            boolean correct = checker.isCorrect(w);
            System.out.print("\"" + w + "\" → " + (correct ? "CORRECT ✓" : "MISSPELLED ✗"));
            if (!correct) {
                System.out.print("  suggestions: " + checker.suggest(w));
            }
            System.out.println();
        }

        // Demo sentence checking
        System.out.println("\n--- Sentence Check ---");
        checker.checkSentence("teh quik brwn fox jumpd ovr teh layz dog");

        // Demo autocomplete
        System.out.println("\n--- Autocomplete ---");
        String[] prefixes = {"pro", "dev", "com", "alg"};
        for (String p : prefixes) {
            System.out.println("Prefix \"" + p + "\" → " + checker.autocomplete(p));
        }

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Check word  2. Check sentence  3. Autocomplete  4. Add word  5. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt();
            scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Word: ");
                    String w = scanner.nextLine();
                    System.out.println(checker.isCorrect(w) ? "Correct ✓" : "Misspelled ✗ → " + checker.suggest(w));
                    break;
                case 2:
                    System.out.print("Sentence: ");
                    checker.checkSentence(scanner.nextLine()); break;
                case 3:
                    System.out.print("Prefix: ");
                    System.out.println(checker.autocomplete(scanner.nextLine())); break;
                case 4:
                    System.out.print("Word: ");
                    checker.addWord(scanner.nextLine()); System.out.println("Added!"); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
