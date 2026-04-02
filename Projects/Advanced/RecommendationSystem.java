import java.util.*;

/**
 * ============================================================
 * REAL-TIME RECOMMENDATION SYSTEM
 * ============================================================
 *
 * CONCEPT: Implements collaborative filtering and content-based
 * recommendation algorithms. Covers user-item matrices, cosine
 * similarity, and popularity-based fallback.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Recommendation Engine":
 * ┌───────────────────────────────────────────────────────────┐
 * │ 1. COLLABORATIVE FILTERING:                               │
 * │    - User-User: "Users similar to you also liked..."      │
 * │    - Item-Item: "Items often bought together..."          │
 * │                                                           │
 * │ 2. CONTENT-BASED:                                         │
 * │    - Recommend items with similar attributes/tags         │
 * │                                                           │
 * │ 3. HYBRID:                                                │
 * │    - Combine both approaches for better accuracy          │
 * │                                                           │
 * │ 4. COLD START PROBLEM:                                    │
 * │    - New user? → Popularity-based fallback                │
 * │    - New item? → Content-based using metadata              │
 * └───────────────────────────────────────────────────────────┘
 *
 * ALGORITHMS:
 * ┌─────────────────────┬────────────────────────────────────┐
 * │ Algorithm           │ When to Use                        │
 * ├─────────────────────┼────────────────────────────────────┤
 * │ Cosine Similarity   │ Comparing user preference vectors  │
 * │ Jaccard Similarity  │ Comparing sets of liked items      │
 * │ TF-IDF              │ Content-based text matching        │
 * │ Matrix Factorization│ Large-scale (Netflix Prize)        │
 * │ Popularity          │ Cold-start fallback                │
 * └─────────────────────┴────────────────────────────────────┘
 * ============================================================
 */
public class RecommendationSystem {

    // ==================== DATA MODEL ====================

    // User-Item rating matrix: userId → (itemId → rating)
    private Map<String, Map<String, Double>> userRatings = new HashMap<>();
    // Item metadata: itemId → set of tags/categories
    private Map<String, Set<String>> itemTags = new HashMap<>();
    // Item names
    private Map<String, String> itemNames = new HashMap<>();
    // Global popularity count
    private Map<String, Integer> itemPopularity = new HashMap<>();

    public void addUser(String userId) {
        userRatings.putIfAbsent(userId, new HashMap<>());
    }

    public void addItem(String itemId, String name, String... tags) {
        itemNames.put(itemId, name);
        itemTags.put(itemId, new HashSet<>(Arrays.asList(tags)));
        itemPopularity.putIfAbsent(itemId, 0);
    }

    /** Rate an item (1.0 - 5.0) */
    public void rate(String userId, String itemId, double rating) {
        userRatings.computeIfAbsent(userId, k -> new HashMap<>()).put(itemId, rating);
        itemPopularity.merge(itemId, 1, Integer::sum);
    }

    // ==================== COLLABORATIVE FILTERING ====================

    /**
     * COSINE SIMILARITY — Measure angle between two user vectors
     *
     * INTERVIEW: Core of User-User collaborative filtering.
     *
     *              Σ(Ai × Bi)
     * cos(θ) = ─────────────────────
     *           √(Σ Ai²) × √(Σ Bi²)
     *
     * Range: -1 (opposite) to 1 (identical)
     * Only considers items both users have rated.
     */
    public double cosineSimilarity(String user1, String user2) {
        Map<String, Double> r1 = userRatings.getOrDefault(user1, Collections.emptyMap());
        Map<String, Double> r2 = userRatings.getOrDefault(user2, Collections.emptyMap());

        // Find common items
        Set<String> common = new HashSet<>(r1.keySet());
        common.retainAll(r2.keySet());
        if (common.isEmpty()) return 0;

        double dotProduct = 0, norm1 = 0, norm2 = 0;
        for (String item : common) {
            dotProduct += r1.get(item) * r2.get(item);
            norm1 += r1.get(item) * r1.get(item);
            norm2 += r2.get(item) * r2.get(item);
        }

        if (norm1 == 0 || norm2 == 0) return 0;
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * JACCARD SIMILARITY — Overlap of liked items (binary sets)
     *
     *                |A ∩ B|
     * J(A,B) = ─────────────────
     *              |A ∪ B|
     *
     * INTERVIEW: Simpler than cosine, works when ratings are binary
     * (liked/not liked). Used by Amazon for item-item similarity.
     */
    public double jaccardSimilarity(String user1, String user2) {
        Set<String> items1 = userRatings.getOrDefault(user1, Collections.emptyMap()).keySet();
        Set<String> items2 = userRatings.getOrDefault(user2, Collections.emptyMap()).keySet();

        Set<String> intersection = new HashSet<>(items1);
        intersection.retainAll(items2);

        Set<String> union = new HashSet<>(items1);
        union.addAll(items2);

        return union.isEmpty() ? 0 : (double) intersection.size() / union.size();
    }

    /**
     * USER-USER COLLABORATIVE FILTERING
     *
     * INTERVIEW: "Users similar to you rated these items highly."
     *
     * Algorithm:
     * 1. Find K most similar users (by cosine similarity)
     * 2. Collect items they rated highly but target user hasn't seen
     * 3. Score = weighted average of similar users' ratings
     * 4. Weight = similarity score
     */
    public List<String> recommendCollaborative(String userId, int maxResults) {
        Map<String, Double> myRatings = userRatings.getOrDefault(userId, Collections.emptyMap());

        // Step 1: Calculate similarity with all other users
        Map<String, Double> similarities = new HashMap<>();
        for (String otherUser : userRatings.keySet()) {
            if (!otherUser.equals(userId)) {
                double sim = cosineSimilarity(userId, otherUser);
                if (sim > 0) similarities.put(otherUser, sim);
            }
        }

        // Step 2: Weighted score for unseen items
        Map<String, Double> scores = new HashMap<>();
        Map<String, Double> simSums = new HashMap<>();

        for (Map.Entry<String, Double> simEntry : similarities.entrySet()) {
            String otherUser = simEntry.getKey();
            double similarity = simEntry.getValue();

            Map<String, Double> otherRatings = userRatings.get(otherUser);
            for (Map.Entry<String, Double> ratingEntry : otherRatings.entrySet()) {
                String item = ratingEntry.getKey();
                if (myRatings.containsKey(item)) continue; // Skip already rated

                scores.merge(item, similarity * ratingEntry.getValue(), Double::sum);
                simSums.merge(item, similarity, Double::sum);
            }
        }

        // Normalize scores
        Map<String, Double> normalizedScores = new HashMap<>();
        for (String item : scores.keySet()) {
            normalizedScores.put(item, scores.get(item) / simSums.get(item));
        }

        // Sort by score descending
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(normalizedScores.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        List<String> recommendations = new ArrayList<>();
        for (int i = 0; i < Math.min(maxResults, sorted.size()); i++) {
            recommendations.add(sorted.get(i).getKey());
        }
        return recommendations;
    }

    // ==================== CONTENT-BASED FILTERING ====================

    /**
     * CONTENT-BASED RECOMMENDATION
     *
     * INTERVIEW: "Based on items you liked, here are similar items."
     *
     * Algorithm:
     * 1. Build user profile: collect tags from highly-rated items
     * 2. Score each unseen item by tag overlap with user profile
     * 3. Higher overlap = stronger recommendation
     */
    public List<String> recommendContentBased(String userId, int maxResults) {
        Map<String, Double> myRatings = userRatings.getOrDefault(userId, Collections.emptyMap());

        // Build user profile: weighted tag frequency
        Map<String, Double> userProfile = new HashMap<>();
        for (Map.Entry<String, Double> entry : myRatings.entrySet()) {
            if (entry.getValue() >= 3.5) { // Only consider liked items
                Set<String> tags = itemTags.getOrDefault(entry.getKey(), Collections.emptySet());
                for (String tag : tags) {
                    userProfile.merge(tag, entry.getValue(), Double::sum);
                }
            }
        }

        // Score unseen items
        Map<String, Double> scores = new HashMap<>();
        for (String itemId : itemTags.keySet()) {
            if (myRatings.containsKey(itemId)) continue;

            Set<String> tags = itemTags.get(itemId);
            double score = 0;
            for (String tag : tags) {
                score += userProfile.getOrDefault(tag, 0.0);
            }
            if (score > 0) scores.put(itemId, score);
        }

        List<Map.Entry<String, Double>> sorted = new ArrayList<>(scores.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        List<String> recommendations = new ArrayList<>();
        for (int i = 0; i < Math.min(maxResults, sorted.size()); i++) {
            recommendations.add(sorted.get(i).getKey());
        }
        return recommendations;
    }

    // ==================== ITEM-ITEM COLLABORATIVE ====================

    /**
     * ITEM-ITEM SIMILARITY — "Customers who liked X also liked Y"
     *
     * INTERVIEW: Amazon's approach. More stable than user-user
     * because items change less frequently than users.
     */
    public double itemSimilarity(String item1, String item2) {
        List<Double> vec1 = new ArrayList<>(), vec2 = new ArrayList<>();

        for (Map<String, Double> ratings : userRatings.values()) {
            if (ratings.containsKey(item1) && ratings.containsKey(item2)) {
                vec1.add(ratings.get(item1));
                vec2.add(ratings.get(item2));
            }
        }
        if (vec1.isEmpty()) return 0;

        double dot = 0, n1 = 0, n2 = 0;
        for (int i = 0; i < vec1.size(); i++) {
            dot += vec1.get(i) * vec2.get(i);
            n1 += vec1.get(i) * vec1.get(i);
            n2 += vec2.get(i) * vec2.get(i);
        }
        return (n1 == 0 || n2 == 0) ? 0 : dot / (Math.sqrt(n1) * Math.sqrt(n2));
    }

    /** Find items similar to a given item */
    public void findSimilarItems(String itemId, int maxResults) {
        Map<String, Double> similarities = new TreeMap<>();
        for (String other : itemNames.keySet()) {
            if (!other.equals(itemId)) {
                double sim = itemSimilarity(itemId, other);
                if (sim > 0) similarities.put(other, sim);
            }
        }

        List<Map.Entry<String, Double>> sorted = new ArrayList<>(similarities.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        System.out.println("\n  Items similar to \"" + itemNames.get(itemId) + "\":");
        for (int i = 0; i < Math.min(maxResults, sorted.size()); i++) {
            var e = sorted.get(i);
            System.out.printf("    %.2f  %s%n", e.getValue(), itemNames.get(e.getKey()));
        }
    }

    // ==================== POPULARITY FALLBACK ====================

    /**
     * POPULARITY-BASED — Cold start fallback
     * INTERVIEW: When a new user joins, no ratings → no collaborative filtering.
     * Fall back to globally popular items until we have enough data.
     */
    public List<String> recommendPopular(String userId, int maxResults) {
        Map<String, Double> myRatings = userRatings.getOrDefault(userId, Collections.emptyMap());

        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(itemPopularity.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        List<String> recommendations = new ArrayList<>();
        for (var entry : sorted) {
            if (!myRatings.containsKey(entry.getKey())) {
                recommendations.add(entry.getKey());
                if (recommendations.size() >= maxResults) break;
            }
        }
        return recommendations;
    }

    // ==================== HYBRID RECOMMENDATION ====================

    /**
     * HYBRID — Combine collaborative + content-based
     * INTERVIEW: Real systems blend multiple signals:
     * - Collaborative (60%) + Content (30%) + Popularity (10%)
     */
    public void recommendHybrid(String userId, int maxResults) {
        List<String> collabRecs = recommendCollaborative(userId, maxResults * 2);
        List<String> contentRecs = recommendContentBased(userId, maxResults * 2);
        List<String> popularRecs = recommendPopular(userId, maxResults * 2);

        // Score each item from all sources
        Map<String, Double> hybridScores = new HashMap<>();
        for (int i = 0; i < collabRecs.size(); i++)
            hybridScores.merge(collabRecs.get(i), 0.6 * (collabRecs.size() - i), Double::sum);
        for (int i = 0; i < contentRecs.size(); i++)
            hybridScores.merge(contentRecs.get(i), 0.3 * (contentRecs.size() - i), Double::sum);
        for (int i = 0; i < popularRecs.size(); i++)
            hybridScores.merge(popularRecs.get(i), 0.1 * (popularRecs.size() - i), Double::sum);

        List<Map.Entry<String, Double>> sorted = new ArrayList<>(hybridScores.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        System.out.println("\n  ═══ Hybrid Recommendations for " + userId + " ═══");
        for (int i = 0; i < Math.min(maxResults, sorted.size()); i++) {
            var entry = sorted.get(i);
            String itemId = entry.getKey();
            System.out.printf("  %d. %-30s  (score: %.2f)  tags: %s%n",
                i + 1, itemNames.get(itemId), entry.getValue(),
                itemTags.getOrDefault(itemId, Collections.emptySet()));
        }
    }

    // ==================== DISPLAY ====================

    public void showUserProfile(String userId) {
        Map<String, Double> ratings = userRatings.getOrDefault(userId, Collections.emptyMap());
        System.out.println("\n  Profile: " + userId);
        System.out.println("  Rated " + ratings.size() + " items:");
        for (var e : ratings.entrySet()) {
            System.out.printf("    %-30s  %.1f ★%n", itemNames.get(e.getKey()), e.getValue());
        }
    }

    public void showSimilarUsers(String userId, int topN) {
        Map<String, Double> sims = new HashMap<>();
        for (String other : userRatings.keySet()) {
            if (!other.equals(userId)) sims.put(other, cosineSimilarity(userId, other));
        }
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(sims.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        System.out.println("\n  Users similar to " + userId + ":");
        for (int i = 0; i < Math.min(topN, sorted.size()); i++) {
            var e = sorted.get(i);
            System.out.printf("    %-10s  similarity: %.4f  (jaccard: %.4f)%n",
                e.getKey(), e.getValue(), jaccardSimilarity(userId, e.getKey()));
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Real-Time Recommendation System =====\n");

        RecommendationSystem rec = new RecommendationSystem();

        // Add movies
        rec.addItem("m1", "The Shawshank Redemption", "drama", "classic");
        rec.addItem("m2", "The Dark Knight", "action", "thriller", "superhero");
        rec.addItem("m3", "Inception", "sci-fi", "thriller", "action");
        rec.addItem("m4", "Interstellar", "sci-fi", "drama", "space");
        rec.addItem("m5", "Avengers: Endgame", "action", "superhero", "sci-fi");
        rec.addItem("m6", "The Godfather", "drama", "crime", "classic");
        rec.addItem("m7", "Pulp Fiction", "crime", "drama", "thriller");
        rec.addItem("m8", "Forrest Gump", "drama", "comedy", "classic");
        rec.addItem("m9", "The Matrix", "sci-fi", "action", "thriller");
        rec.addItem("m10", "Titanic", "romance", "drama", "classic");
        rec.addItem("m11", "Gravity", "sci-fi", "thriller", "space");
        rec.addItem("m12", "Iron Man", "action", "superhero", "sci-fi");

        // User ratings
        rec.addUser("alice"); rec.addUser("bob"); rec.addUser("charlie");
        rec.addUser("diana"); rec.addUser("eve"); rec.addUser("newuser");

        rec.rate("alice", "m1", 5.0); rec.rate("alice", "m3", 4.5);
        rec.rate("alice", "m4", 5.0); rec.rate("alice", "m6", 4.0);
        rec.rate("alice", "m8", 4.5); rec.rate("alice", "m11", 4.0);

        rec.rate("bob", "m2", 5.0); rec.rate("bob", "m3", 4.0);
        rec.rate("bob", "m5", 5.0); rec.rate("bob", "m9", 4.5);
        rec.rate("bob", "m12", 4.0);

        rec.rate("charlie", "m1", 4.5); rec.rate("charlie", "m3", 4.0);
        rec.rate("charlie", "m4", 4.5); rec.rate("charlie", "m7", 4.0);
        rec.rate("charlie", "m9", 3.5); rec.rate("charlie", "m10", 4.0);

        rec.rate("diana", "m2", 4.5); rec.rate("diana", "m5", 5.0);
        rec.rate("diana", "m9", 4.0); rec.rate("diana", "m12", 4.5);
        rec.rate("diana", "m3", 3.5);

        rec.rate("eve", "m1", 5.0); rec.rate("eve", "m4", 4.5);
        rec.rate("eve", "m6", 5.0); rec.rate("eve", "m8", 4.0);
        rec.rate("eve", "m10", 3.5);

        // Show profiles
        rec.showUserProfile("alice");
        rec.showUserProfile("bob");

        // Similar users
        rec.showSimilarUsers("alice", 5);

        // Collaborative recommendations
        System.out.println("\n--- Collaborative Filtering for Alice ---");
        List<String> collabRecs = rec.recommendCollaborative("alice", 5);
        for (int i = 0; i < collabRecs.size(); i++)
            System.out.printf("  %d. %s%n", i + 1, rec.itemNames.get(collabRecs.get(i)));

        // Content-based recommendations
        System.out.println("\n--- Content-Based for Alice ---");
        List<String> contentRecs = rec.recommendContentBased("alice", 5);
        for (int i = 0; i < contentRecs.size(); i++)
            System.out.printf("  %d. %s  tags: %s%n", i + 1,
                rec.itemNames.get(contentRecs.get(i)), rec.itemTags.get(contentRecs.get(i)));

        // Hybrid
        rec.recommendHybrid("alice", 5);

        // Cold start: new user with no ratings
        System.out.println("\n--- Cold Start: newuser (no ratings) ---");
        List<String> popularRecs = rec.recommendPopular("newuser", 5);
        System.out.println("  Popularity-based fallback:");
        for (int i = 0; i < popularRecs.size(); i++)
            System.out.printf("  %d. %s%n", i + 1, rec.itemNames.get(popularRecs.get(i)));

        // Item-Item similarity
        rec.findSimilarItems("m3", 5); // Similar to Inception
        rec.findSimilarItems("m1", 5); // Similar to Shawshank

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Recommend (hybrid)  2. Similar users  3. Similar items  4. Rate  5. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1: System.out.print("User: "); rec.recommendHybrid(scanner.nextLine(), 5); break;
                case 2: System.out.print("User: "); rec.showSimilarUsers(scanner.nextLine(), 5); break;
                case 3: System.out.print("Item ID: "); rec.findSimilarItems(scanner.nextLine(), 5); break;
                case 4:
                    System.out.print("User: "); String u = scanner.nextLine();
                    System.out.print("Item ID: "); String it = scanner.nextLine();
                    System.out.print("Rating (1-5): "); rec.rate(u, it, scanner.nextDouble()); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
