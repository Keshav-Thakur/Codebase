import java.util.*;
import java.util.concurrent.*;

/**
 * ============================================================
 * REAL-TIME LEADERBOARD SYSTEM (Redis + Heap Logic)
 * ============================================================
 *
 * CONCEPT: High-performance leaderboard supporting real-time score
 * updates, ranking, top-K queries, and percentile calculations.
 * Combines sorted set (TreeMap), min-heap, and HashMap strategies.
 *
 * SYSTEM DESIGN — "Design a Gaming Leaderboard":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Requirements:                                            │
 * │ 1. Update score in real-time: O(log n)                  │
 * │ 2. Get rank of user: O(log n)                           │
 * │ 3. Get top K players: O(K)                              │
 * │ 4. Get players around a rank: O(log n + K)              │
 * │ 5. Support millions of concurrent players               │
 * │                                                          │
 * │ Redis approach: ZADD, ZRANK, ZRANGE, ZREVRANGE          │
 * │ In-memory: TreeMap + HashMap combo                      │
 * └──────────────────────────────────────────────────────────┘
 *
 * DATA STRUCTURES:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ TreeMap<Score,Set>   │ Sorted scores → O(log n) rank   │
 * │ HashMap<id,score>    │ O(1) score lookup per player    │
 * │ PriorityQueue        │ Top-K with min-heap of size K   │
 * └──────────────────────┴──────────────────────────────────┘
 * ============================================================
 */
public class LeaderboardSystem {

    static class Player implements Comparable<Player> {
        String id, name;
        long score;
        int gamesPlayed;
        long lastUpdateTime;

        Player(String id, String name) {
            this.id = id; this.name = name;
            this.score = 0; this.gamesPlayed = 0;
        }

        @Override
        public int compareTo(Player other) {
            if (this.score != other.score) return Long.compare(other.score, this.score); // Higher first
            return this.id.compareTo(other.id); // Tie-break by ID
        }

        @Override
        public boolean equals(Object o) { return o instanceof Player && ((Player) o).id.equals(id); }
        @Override
        public int hashCode() { return id.hashCode(); }
    }

    // ==================== CORE DATA STRUCTURES ====================

    /**
     * SORTED SET — TreeSet of Players (sorted by score desc)
     * INTERVIEW: Mirrors Redis ZSET. TreeSet gives O(log n) for:
     * - add/remove: O(log n)
     * - rank lookup: O(n) in Java TreeSet (Redis skip list is O(log n))
     * - range queries: O(log n + K)
     *
     * Note: Java TreeSet doesn't support rank in O(log n).
     * For true O(log n) rank, you'd need an order-statistic tree
     * or augmented BST. Redis uses a skip list for this.
     */
    private TreeSet<Player> leaderboard = new TreeSet<>();

    /** Player lookup: id → Player. O(1) access. */
    private Map<String, Player> playerMap = new ConcurrentHashMap<>();

    /** Leaderboard ID (for multiple leaderboards) */
    private String leaderboardId;
    private String leaderboardName;

    // Multiple leaderboard support
    private static Map<String, LeaderboardSystem> allBoards = new HashMap<>();

    public LeaderboardSystem(String id, String name) {
        this.leaderboardId = id;
        this.leaderboardName = name;
        allBoards.put(id, this);
    }

    // ==================== SCORE OPERATIONS ====================

    /**
     * UPDATE SCORE — O(log n) TreeSet remove + add
     *
     * INTERVIEW: Must REMOVE before UPDATE, then RE-ADD.
     * TreeSet ordering is based on compareTo(). If score changes
     * without remove+add, the tree structure becomes invalid.
     *
     * Redis equivalent: ZADD leaderboard score player
     */
    public synchronized void updateScore(String playerId, String name, long score) {
        Player player = playerMap.get(playerId);
        if (player != null) {
            leaderboard.remove(player); // O(log n) — remove with old score
            player.score = score;
            player.gamesPlayed++;
            player.lastUpdateTime = System.currentTimeMillis();
        } else {
            player = new Player(playerId, name);
            player.score = score;
            player.gamesPlayed = 1;
            player.lastUpdateTime = System.currentTimeMillis();
            playerMap.put(playerId, player);
        }
        leaderboard.add(player); // O(log n) — add with new score
    }

    /** INCREMENT SCORE — Add delta to existing score */
    public void incrementScore(String playerId, long delta) {
        Player player = playerMap.get(playerId);
        if (player != null) {
            updateScore(playerId, player.name, player.score + delta);
        }
    }

    // ==================== RANKING QUERIES ====================

    /**
     * GET TOP K — First K elements from sorted set
     * O(K) iteration from the top
     * Redis equivalent: ZREVRANGE leaderboard 0 K-1
     */
    public List<Player> getTopK(int k) {
        List<Player> top = new ArrayList<>();
        int count = 0;
        for (Player p : leaderboard) {
            if (count >= k) break;
            top.add(p);
            count++;
        }
        return top;
    }

    /**
     * GET RANK — Position of a player (1-based)
     * O(n) in Java TreeSet. Redis skip list does this in O(log n).
     *
     * INTERVIEW: To get O(log n) rank, you'd need an augmented BST
     * where each node stores the size of its subtree.
     * rank = left subtree size + 1 (for nodes above target)
     */
    public int getRank(String playerId) {
        Player target = playerMap.get(playerId);
        if (target == null) return -1;

        int rank = 1;
        for (Player p : leaderboard) {
            if (p.id.equals(playerId)) return rank;
            rank++;
        }
        return -1;
    }

    /**
     * GET SCORE — O(1) HashMap lookup
     * Redis: ZSCORE leaderboard player
     */
    public long getScore(String playerId) {
        Player p = playerMap.get(playerId);
        return p != null ? p.score : -1;
    }

    /**
     * GET AROUND RANK — Players near a specific rank
     * Shows context: who's above and below
     */
    public List<Player> getAroundRank(String playerId, int window) {
        int rank = getRank(playerId);
        if (rank == -1) return Collections.emptyList();

        int start = Math.max(1, rank - window);
        int end = rank + window;

        List<Player> result = new ArrayList<>();
        int pos = 1;
        for (Player p : leaderboard) {
            if (pos >= start && pos <= end) result.add(p);
            if (pos > end) break;
            pos++;
        }
        return result;
    }

    /**
     * PERCENTILE — What percentage of players scored below this player
     * INTERVIEW: percentile = (players below / total) × 100
     */
    public double getPercentile(String playerId) {
        int rank = getRank(playerId);
        if (rank == -1) return 0;
        int total = leaderboard.size();
        return ((double)(total - rank) / total) * 100;
    }

    /**
     * TOP K USING MIN-HEAP — Alternative O(n log K) approach
     *
     * INTERVIEW: Classic Top-K pattern.
     * Maintain a min-heap of size K. For each player:
     * - If heap.size < K: add
     * - If player.score > heap.peek().score: replace min
     *
     * Use when: data is streaming / distributed / can't sort all
     */
    public List<Player> getTopKWithHeap(int k) {
        PriorityQueue<Player> minHeap = new PriorityQueue<>(
            Comparator.comparingLong(p -> p.score) // Min-heap by score
        );

        for (Player p : playerMap.values()) {
            minHeap.offer(p);
            if (minHeap.size() > k) minHeap.poll(); // Remove smallest
        }

        List<Player> result = new ArrayList<>(minHeap);
        result.sort(Comparator.comparingLong((Player p) -> p.score).reversed());
        return result;
    }

    // ==================== ANALYTICS ====================

    public void showLeaderboard(int topN) {
        System.out.println("\n  ╔══════════════════════════════════════════════════════╗");
        System.out.printf("  ║  🏆 %-48s ║%n", leaderboardName);
        System.out.println("  ╠══════════════════════════════════════════════════════╣");
        System.out.printf("  ║  %-4s  %-15s  %10s  %6s  %8s  ║%n",
            "Rank", "Player", "Score", "Games", "Pctile");
        System.out.println("  ╠══════════════════════════════════════════════════════╣");

        int rank = 1;
        for (Player p : leaderboard) {
            if (rank > topN) break;
            String medal = rank == 1 ? "🥇" : rank == 2 ? "🥈" : rank == 3 ? "🥉" : "  ";
            double pctile = getPercentile(p.id);
            System.out.printf("  ║ %s%-3d  %-15s  %10d  %6d  %6.1f%%  ║%n",
                medal, rank, p.name, p.score, p.gamesPlayed, pctile);
            rank++;
        }
        System.out.printf("  ║  Total players: %-37d ║%n", leaderboard.size());
        System.out.println("  ╚══════════════════════════════════════════════════════╝");
    }

    public void showPlayerCard(String playerId) {
        Player p = playerMap.get(playerId);
        if (p == null) { System.out.println("Player not found!"); return; }
        int rank = getRank(playerId);
        double pctile = getPercentile(playerId);
        System.out.printf("\n  Player: %s | Score: %d | Rank: #%d | Top %.1f%% | Games: %d%n",
            p.name, p.score, rank, 100 - pctile, p.gamesPlayed);
    }

    /** Score distribution histogram */
    public void showDistribution() {
        if (leaderboard.isEmpty()) return;
        long maxScore = leaderboard.first().score;
        long minScore = leaderboard.last().score;
        int buckets = 10;
        long range = maxScore - minScore + 1;
        long bucketSize = Math.max(1, range / buckets);

        Map<Long, Integer> dist = new TreeMap<>();
        for (Player p : leaderboard) {
            long bucket = ((p.score - minScore) / bucketSize) * bucketSize + minScore;
            dist.merge(bucket, 1, Integer::sum);
        }

        int maxCount = dist.values().stream().mapToInt(Integer::intValue).max().orElse(1);
        System.out.println("\n  Score Distribution:");
        for (var entry : dist.entrySet()) {
            int barLen = (int) (30.0 * entry.getValue() / maxCount);
            System.out.printf("  %6d+ │%s %d%n", entry.getKey(), "█".repeat(barLen), entry.getValue());
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Real-Time Leaderboard System =====\n");

        LeaderboardSystem board = new LeaderboardSystem("global", "Global Gaming Leaderboard");

        // Add players with scores
        String[][] players = {
            {"p1","Alice"}, {"p2","Bob"}, {"p3","Charlie"}, {"p4","Diana"},
            {"p5","Eve"}, {"p6","Frank"}, {"p7","Grace"}, {"p8","Hank"},
            {"p9","Ivy"}, {"p10","Jack"}, {"p11","Kate"}, {"p12","Leo"},
            {"p13","Mia"}, {"p14","Noah"}, {"p15","Olivia"}, {"p16","Pete"},
            {"p17","Quinn"}, {"p18","Rosa"}, {"p19","Sam"}, {"p20","Tina"}
        };

        Random rand = new Random(42);
        for (String[] p : players) {
            long score = 500 + rand.nextInt(9500);
            board.updateScore(p[0], p[1], score);
            // Simulate multiple games
            for (int i = 0; i < rand.nextInt(10); i++) {
                board.incrementScore(p[0], rand.nextInt(500) - 100);
            }
        }

        // Show leaderboard
        board.showLeaderboard(15);

        // Player card
        board.showPlayerCard("p1");
        board.showPlayerCard("p5");

        // Rank and surrounding players
        System.out.println("\n--- Players around p5 ---");
        List<Player> around = board.getAroundRank("p5", 2);
        int startRank = board.getRank("p5") - 2;
        for (Player p : around) {
            System.out.printf("  #%-3d %s: %d%n", Math.max(1, startRank++), p.name, p.score);
        }

        // Top-K using heap approach
        System.out.println("\n--- Top 5 (Heap approach) ---");
        for (Player p : board.getTopKWithHeap(5)) {
            System.out.printf("  %s: %d%n", p.name, p.score);
        }

        // Score distribution
        board.showDistribution();

        // Real-time update simulation
        System.out.println("\n--- Simulating real-time updates ---");
        board.updateScore("p1", "Alice", 15000);
        System.out.println("Alice scored 15000!");
        board.showLeaderboard(5);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Leaderboard  2. Update score  3. Player card  4. Rank  5. Distribution  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1: System.out.print("Top N: "); board.showLeaderboard(scanner.nextInt()); scanner.nextLine(); break;
                case 2:
                    System.out.print("Player ID: "); String pid = scanner.nextLine();
                    System.out.print("New score: "); long s = scanner.nextLong(); scanner.nextLine();
                    board.updateScore(pid, pid, s); board.showLeaderboard(5); break;
                case 3: System.out.print("Player ID: "); board.showPlayerCard(scanner.nextLine()); break;
                case 4: System.out.print("Player ID: "); System.out.println("Rank: #" + board.getRank(scanner.nextLine())); break;
                case 5: board.showDistribution(); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
