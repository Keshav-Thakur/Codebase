import java.util.*;

/**
 * ============================================================
 * SEARCH ENGINE (Ranking + Indexing)
 * ============================================================
 *
 * CONCEPT: Full text search engine with inverted index, TF-IDF ranking,
 * BM25 scoring, PageRank simulation, phrase search, and auto-suggest.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Search Engine":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Pipeline:                                                │
 * │ 1. Crawl → collect documents                            │
 * │ 2. Parse → tokenize, normalize, stem                    │
 * │ 3. Index → build inverted index                         │
 * │ 4. Query → parse query, find matching docs              │
 * │ 5. Rank → score docs (TF-IDF, BM25, PageRank)          │
 * │ 6. Return → top-K results with snippets                 │
 * └──────────────────────────────────────────────────────────┘
 *
 * RANKING ALGORITHMS:
 * ┌───────────────┬────────────────────────────────────────────┐
 * │ TF-IDF        │ term_freq × log(N/doc_freq)               │
 * │ BM25          │ TF-IDF variant with saturation + length   │
 * │ PageRank      │ Link analysis: important pages link to me │
 * │ Freshness     │ Recent documents score higher             │
 * │ Personalized  │ User history + preferences                │
 * └───────────────┴────────────────────────────────────────────┘
 *
 * COMPLEXITY:
 * ┌───────────────┬──────────────────────────────────────────┐
 * │ Index build   │ O(D × W) D=docs, W=avg words per doc    │
 * │ Search        │ O(K × P) K=query terms, P=postings      │
 * │ BM25 score    │ O(K × P) per query                      │
 * │ PageRank      │ O(V + E) × iterations                   │
 * └───────────────┴──────────────────────────────────────────┘
 * ============================================================
 */
public class SearchEngineRanking {

    // ==================== DOCUMENT MODEL ====================

    static class Document {
        int id;
        String title, url, content;
        List<String> tokens;
        Map<String, Integer> termFreq;
        double pageRank;
        long timestamp;

        Document(int id, String title, String url, String content) {
            this.id = id; this.title = title; this.url = url;
            this.content = content; this.pageRank = 1.0;
            this.timestamp = System.currentTimeMillis();
            this.tokens = tokenize(content + " " + title);
            this.termFreq = new HashMap<>();
            for (String t : tokens) termFreq.merge(t, 1, Integer::sum);
        }
    }

    static class SearchResult implements Comparable<SearchResult> {
        Document doc;
        double score;
        String snippet;
        Map<String, Double> scoreBreakdown;

        SearchResult(Document doc, double score, String snippet) {
            this.doc = doc; this.score = score; this.snippet = snippet;
            this.scoreBreakdown = new HashMap<>();
        }

        @Override
        public int compareTo(SearchResult o) { return Double.compare(o.score, this.score); }
    }

    // ==================== INVERTED INDEX ====================

    /**
     * INVERTED INDEX — Maps term → list of (docId, positions)
     *
     * INTERVIEW: Core data structure of all search engines.
     * term → [doc1(pos1,pos5), doc3(pos2), doc7(pos1,pos3)]
     *
     * Posting list is sorted by docId for efficient merging.
     * Compression: delta encoding, variable-byte encoding.
     */
    private Map<String, List<int[]>> invertedIndex = new HashMap<>();
    // Each int[] = {docId, position}

    /** Document store */
    private Map<Integer, Document> documents = new HashMap<>();

    /** Document frequency: term → count of docs containing term */
    private Map<String, Integer> docFrequency = new HashMap<>();

    /** Total documents indexed */
    private int totalDocs = 0;
    private double avgDocLength = 0;

    /** Link graph for PageRank */
    private Map<Integer, Set<Integer>> linkGraph = new HashMap<>();

    // ==================== INDEXING ====================

    /**
     * INDEX DOCUMENT — Tokenize and build inverted index
     *
     * INTERVIEW: Steps:
     * 1. Tokenize (split into words)
     * 2. Normalize (lowercase, remove punctuation)
     * 3. Remove stop words (the, is, at, etc.)
     * 4. Stem (running → run) — simplified here
     * 5. Add to inverted index with position info
     */
    public void indexDocument(String title, String url, String content) {
        int id = ++totalDocs;
        Document doc = new Document(id, title, url, content);
        documents.put(id, doc);

        // Build inverted index with positions
        for (int pos = 0; pos < doc.tokens.size(); pos++) {
            String term = doc.tokens.get(pos);
            invertedIndex.computeIfAbsent(term, k -> new ArrayList<>())
                .add(new int[]{id, pos});
        }

        // Update document frequency
        for (String term : doc.termFreq.keySet()) {
            docFrequency.merge(term, 1, Integer::sum);
        }

        // Update average document length
        avgDocLength = documents.values().stream()
            .mapToInt(d -> d.tokens.size()).average().orElse(0);

        System.out.printf("  [INDEX] Doc %d: '%s' (%d tokens)%n", id, title, doc.tokens.size());
    }

    /** Add link between documents (for PageRank) */
    public void addLink(int fromDocId, int toDocId) {
        linkGraph.computeIfAbsent(fromDocId, k -> new HashSet<>()).add(toDocId);
    }

    // ==================== TOKENIZATION ====================

    /**
     * TOKENIZE — Normalize text into searchable terms
     * Real engines use: Lucene analyzers, ICU tokenizer
     */
    static List<String> tokenize(String text) {
        Set<String> stopWords = Set.of("the", "is", "at", "in", "on", "a", "an",
            "and", "or", "to", "of", "for", "with", "as", "by", "it", "this", "that");

        List<String> tokens = new ArrayList<>();
        String[] words = text.toLowerCase().replaceAll("[^a-z0-9\\s]", "").split("\\s+");
        for (String w : words) {
            if (!w.isEmpty() && !stopWords.contains(w)) {
                tokens.add(w);
            }
        }
        return tokens;
    }

    // ==================== SEARCH & RANKING ====================

    /**
     * SEARCH — Query parsing + ranking
     *
     * Steps:
     * 1. Tokenize query
     * 2. Find candidate documents (union of posting lists)
     * 3. Score each candidate with BM25
     * 4. Sort by score, return top-K
     */
    public List<SearchResult> search(String query, int topK) {
        List<String> queryTerms = tokenize(query);
        if (queryTerms.isEmpty()) return Collections.emptyList();

        // Find candidate documents
        Set<Integer> candidates = new HashSet<>();
        for (String term : queryTerms) {
            List<int[]> postings = invertedIndex.getOrDefault(term, Collections.emptyList());
            for (int[] posting : postings) candidates.add(posting[0]);
        }

        // Score each candidate
        PriorityQueue<SearchResult> results = new PriorityQueue<>();
        for (int docId : candidates) {
            Document doc = documents.get(docId);
            double bm25Score = computeBM25(doc, queryTerms);
            double prScore = doc.pageRank * 0.1; // PageRank boost
            double totalScore = bm25Score + prScore;

            String snippet = generateSnippet(doc, queryTerms);
            SearchResult result = new SearchResult(doc, totalScore, snippet);
            result.scoreBreakdown.put("BM25", bm25Score);
            result.scoreBreakdown.put("PageRank", prScore);
            results.add(result);
        }

        List<SearchResult> topResults = new ArrayList<>();
        while (!results.isEmpty() && topResults.size() < topK) {
            topResults.add(results.poll());
        }
        return topResults;
    }

    /**
     * BM25 SCORING — Industry standard ranking function
     *
     * INTERVIEW: BM25 = Okapi Best Matching 25
     * Improvement over TF-IDF with:
     * 1. Term frequency saturation (diminishing returns)
     * 2. Document length normalization
     *
     * Formula per term:
     * score += IDF × (tf × (k1 + 1)) / (tf + k1 × (1 - b + b × docLen/avgDocLen))
     *
     * k1 = 1.2 (term frequency saturation parameter)
     * b = 0.75 (document length normalization, 0=no norm, 1=full)
     */
    private double computeBM25(Document doc, List<String> queryTerms) {
        double k1 = 1.2, b = 0.75;
        double score = 0;

        for (String term : queryTerms) {
            int tf = doc.termFreq.getOrDefault(term, 0);
            if (tf == 0) continue;

            int df = docFrequency.getOrDefault(term, 0);
            // IDF with smoothing: log((N - df + 0.5) / (df + 0.5) + 1)
            double idf = Math.log((totalDocs - df + 0.5) / (df + 0.5) + 1);

            // BM25 term score
            double docLen = doc.tokens.size();
            double tfNorm = (tf * (k1 + 1)) / (tf + k1 * (1 - b + b * docLen / avgDocLength));

            score += idf * tfNorm;
        }
        return score;
    }

    /**
     * TF-IDF SCORING — Classic ranking function
     *
     * INTERVIEW:
     * TF (Term Frequency) = count of term in document / total terms in doc
     * IDF (Inverse Document Frequency) = log(N / df)
     * TF-IDF = TF × IDF
     *
     * High TF-IDF = term appears often in THIS doc but rarely in others
     */
    private double computeTFIDF(Document doc, List<String> queryTerms) {
        double score = 0;
        for (String term : queryTerms) {
            int tf = doc.termFreq.getOrDefault(term, 0);
            if (tf == 0) continue;
            double tfNorm = (double) tf / doc.tokens.size();
            int df = docFrequency.getOrDefault(term, 1);
            double idf = Math.log((double) totalDocs / df);
            score += tfNorm * idf;
        }
        return score;
    }

    // ==================== PAGERANK ====================

    /**
     * PAGERANK — Link analysis algorithm
     *
     * INTERVIEW: Core idea: A page is important if important pages link to it.
     *
     * PR(A) = (1-d)/N + d × Σ(PR(Bi) / L(Bi))
     *   d = damping factor (0.85)
     *   Bi = pages that link to A
     *   L(Bi) = number of outgoing links from Bi
     *
     * Converges after ~20-30 iterations.
     * Google's original breakthrough algorithm (1998).
     */
    public void computePageRank(int iterations) {
        double d = 0.85; // Damping factor
        int N = documents.size();
        if (N == 0) return;

        // Initialize
        Map<Integer, Double> pr = new HashMap<>();
        for (int id : documents.keySet()) pr.put(id, 1.0 / N);

        // Build reverse graph: who links TO each page
        Map<Integer, Set<Integer>> inLinks = new HashMap<>();
        for (var entry : linkGraph.entrySet()) {
            for (int target : entry.getValue()) {
                inLinks.computeIfAbsent(target, k -> new HashSet<>()).add(entry.getKey());
            }
        }

        // Iterate
        for (int iter = 0; iter < iterations; iter++) {
            Map<Integer, Double> newPr = new HashMap<>();
            for (int id : documents.keySet()) {
                double rank = (1 - d) / N;
                Set<Integer> incoming = inLinks.getOrDefault(id, Collections.emptySet());
                for (int src : incoming) {
                    int outDegree = linkGraph.getOrDefault(src, Collections.emptySet()).size();
                    if (outDegree > 0) rank += d * pr.get(src) / outDegree;
                }
                newPr.put(id, rank);
            }
            pr = newPr;
        }

        // Update documents
        for (var entry : pr.entrySet()) {
            documents.get(entry.getKey()).pageRank = entry.getValue();
        }
        System.out.printf("  [PAGERANK] Computed over %d iterations%n", iterations);
    }

    // ==================== SNIPPETS ====================

    /** Generate search result snippet highlighting query terms */
    private String generateSnippet(Document doc, List<String> queryTerms) {
        String content = doc.content;
        Set<String> terms = new HashSet<>(queryTerms);
        String[] words = content.split("\\s+");

        int bestStart = 0;
        int bestCount = 0;
        int windowSize = 15;

        for (int i = 0; i <= words.length - Math.min(windowSize, words.length); i++) {
            int count = 0;
            for (int j = i; j < Math.min(i + windowSize, words.length); j++) {
                if (terms.contains(words[j].toLowerCase().replaceAll("[^a-z0-9]", ""))) count++;
            }
            if (count > bestCount) { bestCount = count; bestStart = i; }
        }

        StringBuilder sb = new StringBuilder();
        for (int i = bestStart; i < Math.min(bestStart + windowSize, words.length); i++) {
            String w = words[i];
            String normalized = w.toLowerCase().replaceAll("[^a-z0-9]", "");
            if (terms.contains(normalized)) sb.append("[").append(w).append("]");
            else sb.append(w);
            sb.append(" ");
        }
        return sb.toString().trim() + "...";
    }

    // ==================== AUTO-SUGGEST ====================

    /** Prefix-based auto-suggest from indexed terms */
    public List<String> autoSuggest(String prefix, int limit) {
        String lowerPrefix = prefix.toLowerCase();
        List<String> suggestions = new ArrayList<>();
        for (String term : invertedIndex.keySet()) {
            if (term.startsWith(lowerPrefix)) suggestions.add(term);
        }
        suggestions.sort(Comparator.comparingInt((String t) ->
            -docFrequency.getOrDefault(t, 0)));
        return suggestions.subList(0, Math.min(limit, suggestions.size()));
    }

    // ==================== DISPLAY ====================

    public void showResults(List<SearchResult> results, String query) {
        System.out.printf("\n  Search results for: \"%s\" (%d results)%n", query, results.size());
        System.out.println("  ─────────────────────────────────────────────");
        int rank = 1;
        for (SearchResult r : results) {
            System.out.printf("  %d. %s%n", rank++, r.doc.title);
            System.out.printf("     %s%n", r.doc.url);
            System.out.printf("     %s%n", r.snippet);
            System.out.printf("     Score: %.4f (BM25=%.4f, PR=%.4f)%n",
                r.score, r.scoreBreakdown.getOrDefault("BM25", 0.0),
                r.scoreBreakdown.getOrDefault("PageRank", 0.0));
            System.out.println();
        }
    }

    public void showIndexStats() {
        System.out.println("\n  ╔═══════════════════════════════════╗");
        System.out.println("  ║  Search Engine Index Stats        ║");
        System.out.println("  ╠═══════════════════════════════════╣");
        System.out.printf("  ║  Documents:     %-18d ║%n", totalDocs);
        System.out.printf("  ║  Unique terms:  %-18d ║%n", invertedIndex.size());
        System.out.printf("  ║  Avg doc length: %-17.1f ║%n", avgDocLength);
        int totalPostings = invertedIndex.values().stream().mapToInt(List::size).sum();
        System.out.printf("  ║  Total postings: %-17d ║%n", totalPostings);
        System.out.println("  ╚═══════════════════════════════════╝");
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Search Engine (Ranking + Indexing) =====\n");

        SearchEngineRanking engine = new SearchEngineRanking();

        // Index documents
        engine.indexDocument("Introduction to Java Programming",
            "https://example.com/java-intro",
            "Java is a popular programming language used for building web applications, " +
            "mobile applications, and enterprise software. Java provides object-oriented " +
            "programming features including classes, inheritance, and polymorphism.");

        engine.indexDocument("Python vs Java: Which is Better?",
            "https://example.com/python-vs-java",
            "Python and Java are both popular programming languages. Python excels in data " +
            "science and machine learning while Java is preferred for enterprise applications " +
            "and Android mobile development.");

        engine.indexDocument("Data Structures and Algorithms",
            "https://example.com/dsa",
            "Understanding data structures like arrays, linked lists, trees, and graphs is " +
            "essential for programming interviews. Algorithms such as sorting, searching, " +
            "and dynamic programming are fundamental concepts.");

        engine.indexDocument("System Design Interview Guide",
            "https://example.com/system-design",
            "System design interviews test your ability to design scalable distributed systems. " +
            "Key topics include load balancing, caching, database sharding, and microservices " +
            "architecture for web applications.");

        engine.indexDocument("Machine Learning Basics",
            "https://example.com/ml-basics",
            "Machine learning is a subset of artificial intelligence that enables systems to " +
            "learn from data. Popular algorithms include linear regression, decision trees, " +
            "neural networks, and deep learning for applications in vision and NLP.");

        engine.indexDocument("Web Development with JavaScript",
            "https://example.com/web-dev",
            "JavaScript is the language of the web. Modern web development uses frameworks " +
            "like React, Angular, and Vue for building interactive user interfaces and " +
            "Node.js for server-side programming and web applications.");

        // Add links for PageRank
        engine.addLink(1, 2); engine.addLink(1, 3);
        engine.addLink(2, 1); engine.addLink(2, 4);
        engine.addLink(3, 1); engine.addLink(3, 4);
        engine.addLink(4, 1); engine.addLink(4, 3);
        engine.addLink(5, 3); engine.addLink(6, 1);
        engine.addLink(6, 4);

        // Compute PageRank
        engine.computePageRank(20);

        // Search queries
        String[] queries = {"java programming", "machine learning data", "web applications",
                           "system design interview", "algorithms sorting"};
        for (String q : queries) {
            List<SearchResult> results = engine.search(q, 3);
            engine.showResults(results, q);
        }

        // Auto-suggest
        System.out.println("  Auto-suggest for 'pro': " + engine.autoSuggest("pro", 5));
        System.out.println("  Auto-suggest for 'dat': " + engine.autoSuggest("dat", 5));

        engine.showIndexStats();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Search  2. Index doc  3. Auto-suggest  4. Stats  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Query: "); String q = scanner.nextLine();
                    engine.showResults(engine.search(q, 5), q); break;
                case 2:
                    System.out.print("Title: "); String title = scanner.nextLine();
                    System.out.print("URL: "); String url = scanner.nextLine();
                    System.out.print("Content: "); String content = scanner.nextLine();
                    engine.indexDocument(title, url, content); break;
                case 3:
                    System.out.print("Prefix: "); System.out.println(engine.autoSuggest(scanner.nextLine(), 5)); break;
                case 4: engine.showIndexStats(); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
