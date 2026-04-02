import java.util.*;

/**
 * ============================================================
 * SEARCH ENGINE INDEXING SYSTEM
 * ============================================================
 *
 * CONCEPT: Implements an inverted index — the core data structure
 * behind search engines like Google. An inverted index maps each
 * word to the set of documents containing it, enabling fast
 * full-text search.
 *
 * KEY INTERVIEW TOPICS:
 * - Inverted Index: word → set of (docId, frequency, positions)
 * - TF-IDF scoring: Term Frequency × Inverse Document Frequency
 * - Boolean search: AND, OR, NOT operations using set ops
 * - Tokenization & normalization (lowercase, remove punctuation)
 *
 * DATA STRUCTURES:
 * ┌──────────────┬──────────────────────────────────┐
 * │ Structure    │ Purpose                          │
 * ├──────────────┼──────────────────────────────────┤
 * │ HashMap      │ Inverted index (word → postings) │
 * │ TreeMap      │ Sorted doc frequency map          │
 * │ HashSet      │ Set intersection/union for search │
 * │ ArrayList    │ Ordered postings list             │
 * └──────────────┴──────────────────────────────────┘
 *
 * COMPLEXITY:
 * - Index one document: O(n) where n = words in doc
 * - Search one term:    O(1) lookup + O(k) results
 * - AND of two terms:   O(min(p1, p2)) set intersection
 * - TF-IDF scoring:     O(results × terms)
 *
 * INTERVIEW: "How does Google search work?"
 * 1. Crawl web pages → tokenize → build inverted index
 * 2. Query comes in → tokenize → look up each term
 * 3. Intersect posting lists (for AND queries)
 * 4. Rank results using TF-IDF / PageRank
 * ============================================================
 */
public class SearchEngineIndexing {

    /**
     * POSTING — One occurrence record for a word in a document
     */
    static class Posting {
        int docId;
        int frequency;           // How many times word appears
        List<Integer> positions; // Where in the doc it appears

        Posting(int docId) {
            this.docId = docId;
            this.frequency = 0;
            this.positions = new ArrayList<>();
        }

        void addPosition(int pos) {
            positions.add(pos);
            frequency++;
        }
    }

    /**
     * DOCUMENT — Stored document metadata
     */
    static class Document {
        int id;
        String title;
        String content;
        int wordCount;

        Document(int id, String title, String content) {
            this.id = id;
            this.title = title;
            this.content = content;
            this.wordCount = tokenize(content).length;
        }
    }

    // ==================== CORE DATA STRUCTURES ====================

    // Document store: docId → Document
    private Map<Integer, Document> documents = new HashMap<>();
    // Inverted index: word → map of (docId → Posting)
    // INTERVIEW: This is the heart of any search engine
    private Map<String, Map<Integer, Posting>> invertedIndex = new HashMap<>();
    private int nextDocId = 1;

    // ==================== TOKENIZATION ====================

    /**
     * TOKENIZE — Split text into searchable tokens
     * INTERVIEW: Real search engines do much more:
     * - Stemming (running → run)
     * - Stop word removal (the, is, at)
     * - Synonym expansion
     * - N-gram generation
     */
    private static String[] tokenize(String text) {
        return text.toLowerCase()
                   .replaceAll("[^a-z0-9\\s]", "")  // Remove punctuation
                   .trim()
                   .split("\\s+");                    // Split on whitespace
    }

    // ==================== INDEXING ====================

    /**
     * INDEX DOCUMENT — Add to inverted index
     * Time: O(n) where n = number of words in document
     *
     * INTERVIEW: Walk through what happens:
     * 1. Tokenize the document
     * 2. For each word at position i:
     *    - Look up word in inverted index
     *    - Create posting for this doc if first occurrence
     *    - Record position and increment frequency
     */
    public int indexDocument(String title, String content) {
        int docId = nextDocId++;
        Document doc = new Document(docId, title, content);
        documents.put(docId, doc);

        String[] tokens = tokenize(content);
        for (int i = 0; i < tokens.length; i++) {
            String word = tokens[i];
            if (word.isEmpty()) continue;

            // Get or create posting list for this word
            // INTERVIEW: computeIfAbsent is cleaner than get/put check
            Map<Integer, Posting> postings = invertedIndex.computeIfAbsent(word, k -> new HashMap<>());
            Posting posting = postings.computeIfAbsent(docId, k -> new Posting(docId));
            posting.addPosition(i);
        }

        System.out.println("Indexed doc #" + docId + ": \"" + title + "\" (" + tokens.length + " words)");
        return docId;
    }

    // ==================== SEARCH ====================

    /**
     * SIMPLE SEARCH — Find documents containing a single term
     * Time: O(1) for index lookup + O(k) for results
     */
    public List<Integer> searchTerm(String term) {
        String normalized = term.toLowerCase().replaceAll("[^a-z0-9]", "");
        Map<Integer, Posting> postings = invertedIndex.get(normalized);
        if (postings == null) return Collections.emptyList();
        return new ArrayList<>(postings.keySet());
    }

    /**
     * BOOLEAN AND SEARCH — Documents containing ALL terms
     * INTERVIEW: Set intersection of posting lists.
     * Start with smallest posting list for efficiency.
     */
    public Set<Integer> searchAND(String... terms) {
        Set<Integer> result = null;
        for (String term : terms) {
            Set<Integer> docs = new HashSet<>(searchTerm(term));
            if (result == null) {
                result = docs;
            } else {
                result.retainAll(docs); // Set intersection
            }
        }
        return result != null ? result : Collections.emptySet();
    }

    /**
     * BOOLEAN OR SEARCH — Documents containing ANY term
     * INTERVIEW: Set union of posting lists.
     */
    public Set<Integer> searchOR(String... terms) {
        Set<Integer> result = new HashSet<>();
        for (String term : terms) {
            result.addAll(searchTerm(term)); // Set union
        }
        return result;
    }

    /**
     * BOOLEAN NOT SEARCH — term1 AND NOT term2
     * INTERVIEW: Set difference
     */
    public Set<Integer> searchNOT(String include, String exclude) {
        Set<Integer> result = new HashSet<>(searchTerm(include));
        result.removeAll(searchTerm(exclude)); // Set difference
        return result;
    }

    // ==================== TF-IDF RANKING ====================

    /**
     * TF (Term Frequency) — How important is this term in THIS doc?
     * TF = (count of term in doc) / (total words in doc)
     *
     * INTERVIEW: High TF = term appears frequently in doc
     */
    private double tf(String term, int docId) {
        Map<Integer, Posting> postings = invertedIndex.get(term);
        if (postings == null || !postings.containsKey(docId)) return 0;
        return (double) postings.get(docId).frequency / documents.get(docId).wordCount;
    }

    /**
     * IDF (Inverse Document Frequency) — How rare is this term across ALL docs?
     * IDF = log(total docs / docs containing term)
     *
     * INTERVIEW: High IDF = rare word (more distinguishing)
     * "the" → low IDF (appears everywhere)
     * "quantum" → high IDF (appears in few docs)
     */
    private double idf(String term) {
        Map<Integer, Posting> postings = invertedIndex.get(term);
        if (postings == null || postings.isEmpty()) return 0;
        return Math.log((double) documents.size() / postings.size());
    }

    /**
     * TF-IDF SEARCH — Rank documents by relevance
     * Score = sum of TF × IDF for each query term
     *
     * INTERVIEW: This is the foundation of document ranking.
     * Modern engines use BM25 (improved TF-IDF) + PageRank.
     */
    public void searchRanked(String query) {
        String[] terms = tokenize(query);
        Set<Integer> candidateDocs = searchOR(terms);

        if (candidateDocs.isEmpty()) {
            System.out.println("No results found for: \"" + query + "\"");
            return;
        }

        // Score each candidate document
        // INTERVIEW: TreeMap with reverse order for auto-sorting by score
        TreeMap<Double, List<Integer>> scoreMap = new TreeMap<>(Collections.reverseOrder());
        for (int docId : candidateDocs) {
            double score = 0;
            for (String term : terms) {
                score += tf(term, docId) * idf(term);
            }
            scoreMap.computeIfAbsent(score, k -> new ArrayList<>()).add(docId);
        }

        // Display ranked results
        System.out.println("\n  Search results for: \"" + query + "\"");
        System.out.println("  " + "-".repeat(50));
        int rank = 1;
        for (Map.Entry<Double, List<Integer>> entry : scoreMap.entrySet()) {
            for (int docId : entry.getValue()) {
                Document doc = documents.get(docId);
                System.out.printf("  %d. [%.4f] \"%s\" (Doc #%d)%n",
                    rank++, entry.getKey(), doc.title, docId);
                // Show matching terms with positions
                for (String term : terms) {
                    Map<Integer, Posting> postings = invertedIndex.get(term);
                    if (postings != null && postings.containsKey(docId)) {
                        Posting p = postings.get(docId);
                        System.out.printf("     '%s' found %d times at positions %s%n",
                            term, p.frequency, p.positions);
                    }
                }
            }
        }
    }

    /** SHOW INDEX STATS */
    public void showStats() {
        System.out.println("\n=== Index Stats ===");
        System.out.println("Documents indexed: " + documents.size());
        System.out.println("Unique terms: " + invertedIndex.size());
        // Most common terms
        List<Map.Entry<String, Map<Integer, Posting>>> sorted = new ArrayList<>(invertedIndex.entrySet());
        sorted.sort((a, b) -> {
            int freqA = a.getValue().values().stream().mapToInt(p -> p.frequency).sum();
            int freqB = b.getValue().values().stream().mapToInt(p -> p.frequency).sum();
            return Integer.compare(freqB, freqA);
        });
        System.out.println("Top 10 terms:");
        for (int i = 0; i < Math.min(10, sorted.size()); i++) {
            var entry = sorted.get(i);
            int totalFreq = entry.getValue().values().stream().mapToInt(p -> p.frequency).sum();
            System.out.printf("  %-15s  freq=%d  in %d docs%n",
                entry.getKey(), totalFreq, entry.getValue().size());
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Search Engine Indexing System =====\n");

        SearchEngineIndexing engine = new SearchEngineIndexing();

        // Index sample documents
        engine.indexDocument("Java Collections",
            "Java provides HashMap, TreeMap, and LinkedHashMap for key value storage. " +
            "HashMap offers O(1) average lookup. TreeMap maintains sorted order. " +
            "Java collections framework is essential for interviews.");

        engine.indexDocument("Data Structures Guide",
            "Data structures include arrays, linked lists, stacks, queues, trees, and graphs. " +
            "Choosing the right data structure is crucial for optimal algorithms. " +
            "Binary trees and hash tables are the most commonly used structures.");

        engine.indexDocument("System Design Basics",
            "System design interviews test your ability to design scalable systems. " +
            "Key concepts include load balancing, caching, and database sharding. " +
            "Understanding distributed systems is essential for senior roles.");

        engine.indexDocument("Algorithm Complexity",
            "Big O notation describes algorithm efficiency. Common complexities are " +
            "O(1) constant, O(log n) logarithmic, O(n) linear, O(n log n), and O(n^2) quadratic. " +
            "Understanding time and space complexity is essential for coding interviews.");

        engine.indexDocument("Java Streams and Lambda",
            "Java 8 introduced streams and lambda expressions for functional programming. " +
            "Streams allow declarative data processing with map, filter, and reduce operations. " +
            "Lambda expressions enable concise anonymous functions in Java.");

        // Demonstrate searches
        System.out.println("\n--- Simple Term Search ---");
        System.out.println("Documents containing 'java': " + engine.searchTerm("java"));
        System.out.println("Documents containing 'essential': " + engine.searchTerm("essential"));

        System.out.println("\n--- Boolean AND Search ---");
        System.out.println("'java' AND 'interviews': " + engine.searchAND("java", "interviews"));

        System.out.println("\n--- Boolean OR Search ---");
        System.out.println("'streams' OR 'trees': " + engine.searchOR("streams", "trees"));

        System.out.println("\n--- Boolean NOT Search ---");
        System.out.println("'essential' NOT 'system': " + engine.searchNOT("essential", "system"));

        System.out.println("\n--- TF-IDF Ranked Search ---");
        engine.searchRanked("java data structures");
        engine.searchRanked("interview essential");
        engine.searchRanked("system design scalable");

        engine.showStats();

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Search (ranked)  2. AND search  3. OR search  4. Index new doc  5. Stats  6. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Query: ");
                    engine.searchRanked(scanner.nextLine()); break;
                case 2:
                    System.out.print("Terms (space-separated): ");
                    System.out.println("Result: " + engine.searchAND(scanner.nextLine().split("\\s+"))); break;
                case 3:
                    System.out.print("Terms (space-separated): ");
                    System.out.println("Result: " + engine.searchOR(scanner.nextLine().split("\\s+"))); break;
                case 4:
                    System.out.print("Title: "); String t = scanner.nextLine();
                    System.out.print("Content: "); String c = scanner.nextLine();
                    engine.indexDocument(t, c); break;
                case 5: engine.showStats(); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
