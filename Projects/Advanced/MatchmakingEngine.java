import java.util.*;

/**
 * ============================================================
 * MULTIPLAYER GAME MATCHMAKING ENGINE
 * ============================================================
 *
 * CONCEPT: Elo-based matchmaking system for competitive games.
 * Features skill-based matching, queue management, Elo rating
 * updates, and match quality optimization.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Matchmaking System":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Requirements:                                            │
 * │ 1. Match players of similar skill (±200 Elo)            │
 * │ 2. Minimize wait time (< 60 seconds avg)                │
 * │ 3. Queue timeout: widen skill range over time           │
 * │ 4. Team balancing for team games                        │
 * │ 5. Party/group queue support                            │
 * │ 6. Regional matchmaking (latency-based)                 │
 * └──────────────────────────────────────────────────────────┘
 *
 * ELO RATING SYSTEM:
 * ┌──────────────────────────────────────────────────────────┐
 * │ Expected score: EA = 1 / (1 + 10^((RB-RA)/400))        │
 * │ New rating: RA' = RA + K × (SA - EA)                    │
 * │ K-factor: 32 (new), 24 (established), 16 (masters)     │
 * │                                                          │
 * │ Elo 1000 vs 1400: Expected win = 9.1% vs 90.9%         │
 * │ Elo 1500 vs 1500: Expected win = 50.0% vs 50.0%        │
 * └──────────────────────────────────────────────────────────┘
 *
 * MATCHING STRATEGY:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Strict Elo           │ Small range, long wait           │
 * │ Expanding window     │ Wider range over time            │
 * │ Bucket-based         │ Pre-grouped by skill tiers       │
 * │ Glicko-2             │ Elo + uncertainty + volatility   │
 * └──────────────────────┴──────────────────────────────────┘
 * ============================================================
 */
public class MatchmakingEngine {

    // ==================== DATA MODELS ====================

    enum Rank { BRONZE, SILVER, GOLD, PLATINUM, DIAMOND, MASTER, GRANDMASTER }
    enum Region { NA, EU, ASIA, OCE }
    enum GameMode { SOLO, DUO, SQUAD }

    static class Player {
        String id, name;
        int elo;
        int gamesPlayed, wins, losses;
        Rank rank;
        Region region;
        long queuedAt; // When they entered queue
        int preferredTeamSize;
        double winRate;
        boolean inQueue, inMatch;
        int winStreak, loseStreak;

        Player(String id, String name, int elo, Region region) {
            this.id = id; this.name = name; this.elo = elo;
            this.region = region; this.rank = eloToRank(elo);
        }

        static Rank eloToRank(int elo) {
            if (elo >= 2400) return Rank.GRANDMASTER;
            if (elo >= 2100) return Rank.MASTER;
            if (elo >= 1800) return Rank.DIAMOND;
            if (elo >= 1500) return Rank.PLATINUM;
            if (elo >= 1200) return Rank.GOLD;
            if (elo >= 900) return Rank.SILVER;
            return Rank.BRONZE;
        }

        void updateWinRate() {
            int total = wins + losses;
            winRate = total > 0 ? (double) wins / total * 100 : 0;
        }
    }

    static class Match {
        String id;
        List<Player> team1, team2;
        int avgElo;
        int eloDifference;
        double matchQuality;
        long createdAt;
        String winnerId; // "team1" or "team2"

        Match(String id, List<Player> team1, List<Player> team2) {
            this.id = id; this.team1 = team1; this.team2 = team2;
            this.createdAt = System.currentTimeMillis();
            int avg1 = team1.stream().mapToInt(p -> p.elo).sum() / team1.size();
            int avg2 = team2.stream().mapToInt(p -> p.elo).sum() / team2.size();
            this.avgElo = (avg1 + avg2) / 2;
            this.eloDifference = Math.abs(avg1 - avg2);
            this.matchQuality = Math.max(0, 100 - eloDifference / 4.0);
        }
    }

    // ==================== MATCHMAKING SYSTEM ====================

    private Map<String, Player> allPlayers = new LinkedHashMap<>();
    private Queue<Player> matchQueue = new LinkedList<>();
    private List<Match> matchHistory = new ArrayList<>();
    private int matchCounter = 0;

    /**
     * INITIAL SKILL RANGE — Widens over time in queue
     *
     * INTERVIEW: Start with tight range (±100 Elo), widen by 50
     * every 10 seconds. This balances match quality vs wait time.
     */
    private int baseEloRange = 100;
    private int expandPerTick = 50;
    private int maxEloRange = 500;

    // ==================== QUEUE MANAGEMENT ====================

    public void joinQueue(String playerId) {
        Player player = allPlayers.get(playerId);
        if (player == null || player.inQueue || player.inMatch) return;

        player.inQueue = true;
        player.queuedAt = System.currentTimeMillis();
        matchQueue.offer(player);
        System.out.printf("  [QUEUE] %s (Elo %d, %s) entered queue. Queue size: %d%n",
            player.name, player.elo, player.rank, matchQueue.size());
    }

    public void leaveQueue(String playerId) {
        Player player = allPlayers.get(playerId);
        if (player == null) return;
        player.inQueue = false;
        matchQueue.remove(player);
        System.out.printf("  [QUEUE] %s left queue%n", player.name);
    }

    // ==================== MATCHING ALGORITHM ====================

    /**
     * FIND MATCH — Core matching algorithm
     *
     * INTERVIEW: Expanding window approach:
     * 1. For each player in queue, compute current acceptable Elo range
     * 2. Range = baseRange + (timeInQueue / 10s) × expandPerTick
     * 3. Find the best opponent within that range
     * 4. "Best" = closest Elo rating
     *
     * Time: O(n²) naive, O(n log n) with sorted queue + binary search
     */
    public Match tryMatch() {
        if (matchQueue.size() < 2) return null;

        List<Player> queueList = new ArrayList<>(matchQueue);
        long now = System.currentTimeMillis();

        for (int i = 0; i < queueList.size(); i++) {
            Player p1 = queueList.get(i);
            // Calculate expanded range based on wait time
            long waitTime = now - p1.queuedAt;
            int currentRange = Math.min(maxEloRange,
                baseEloRange + (int)(waitTime / 10000) * expandPerTick);

            Player bestMatch = null;
            int bestDiff = Integer.MAX_VALUE;

            for (int j = i + 1; j < queueList.size(); j++) {
                Player p2 = queueList.get(j);
                int diff = Math.abs(p1.elo - p2.elo);

                // Also check p2's expanded range
                long p2Wait = now - p2.queuedAt;
                int p2Range = Math.min(maxEloRange,
                    baseEloRange + (int)(p2Wait / 10000) * expandPerTick);

                if (diff <= currentRange && diff <= p2Range && diff < bestDiff) {
                    // Region preference (same region preferred)
                    if (p1.region == p2.region || diff < bestDiff - 50) {
                        bestMatch = p2;
                        bestDiff = diff;
                    }
                }
            }

            if (bestMatch != null) {
                // Create match
                matchQueue.remove(p1);
                matchQueue.remove(bestMatch);
                p1.inQueue = false; p1.inMatch = true;
                bestMatch.inQueue = false; bestMatch.inMatch = true;

                String matchId = "match-" + (++matchCounter);
                Match match = new Match(matchId,
                    Collections.singletonList(p1),
                    Collections.singletonList(bestMatch));
                matchHistory.add(match);

                System.out.printf("  [MATCH] %s: %s (%d) vs %s (%d) | Quality: %.1f%%  Elo diff: %d%n",
                    matchId, p1.name, p1.elo, bestMatch.name, bestMatch.elo,
                    match.matchQuality, match.eloDifference);
                return match;
            }
        }
        return null;
    }

    /** Process all possible matches from queue */
    public int processQueue() {
        int matched = 0;
        while (matchQueue.size() >= 2) {
            Match m = tryMatch();
            if (m == null) break;
            matched++;
        }
        if (matched == 0 && !matchQueue.isEmpty()) {
            System.out.printf("  [QUEUE] %d players waiting, no suitable matches%n", matchQueue.size());
        }
        return matched;
    }

    // ==================== ELO RATING ====================

    /**
     * UPDATE ELO — After match result
     *
     * INTERVIEW: Elo formula:
     * Expected: EA = 1 / (1 + 10^((RB - RA) / 400))
     * Update:   RA' = RA + K × (actual - expected)
     *
     * K-factor:
     * - New players (< 30 games): K = 32 (volatile)
     * - Established: K = 24
     * - Masters: K = 16 (stable)
     *
     * Actual score: win = 1.0, loss = 0.0, draw = 0.5
     */
    public void resolveMatch(String matchId, String winningSide) {
        Match match = matchHistory.stream()
            .filter(m -> m.id.equals(matchId)).findFirst().orElse(null);
        if (match == null) return;

        match.winnerId = winningSide;
        List<Player> winners = winningSide.equals("team1") ? match.team1 : match.team2;
        List<Player> losers = winningSide.equals("team1") ? match.team2 : match.team1;

        for (Player winner : winners) {
            for (Player loser : losers) {
                int kW = getKFactor(winner);
                int kL = getKFactor(loser);

                double expectedW = 1.0 / (1 + Math.pow(10, (loser.elo - winner.elo) / 400.0));
                double expectedL = 1.0 - expectedW;

                int newWinnerElo = (int)(winner.elo + kW * (1.0 - expectedW));
                int newLoserElo = (int)(loser.elo + kL * (0.0 - expectedL));

                System.out.printf("  [ELO] %s: %d → %d (+%d) | %s: %d → %d (%d)%n",
                    winner.name, winner.elo, newWinnerElo, newWinnerElo - winner.elo,
                    loser.name, loser.elo, newLoserElo, newLoserElo - loser.elo);

                winner.elo = newWinnerElo;
                loser.elo = Math.max(100, newLoserElo); // Floor at 100

                winner.wins++; winner.gamesPlayed++;
                winner.winStreak++; winner.loseStreak = 0;
                loser.losses++; loser.gamesPlayed++;
                loser.loseStreak++; loser.winStreak = 0;

                winner.rank = Player.eloToRank(winner.elo);
                loser.rank = Player.eloToRank(loser.elo);
                winner.updateWinRate();
                loser.updateWinRate();
            }
        }

        // Free players
        for (Player p : winners) p.inMatch = false;
        for (Player p : losers) p.inMatch = false;
    }

    private int getKFactor(Player player) {
        if (player.gamesPlayed < 30) return 32;
        if (player.elo >= 2100) return 16;
        return 24;
    }

    // ==================== PLAYER MANAGEMENT ====================

    public void addPlayer(String id, String name, int elo, Region region) {
        allPlayers.put(id, new Player(id, name, elo, region));
    }

    // ==================== DISPLAY ====================

    public void showRankings() {
        System.out.println("\n  ╔═══════════════════════════════════════════════════════════╗");
        System.out.println("  ║                     Player Rankings                       ║");
        System.out.println("  ╠═══════════════════════════════════════════════════════════╣");
        System.out.printf("  ║  %-3s  %-12s  %5s  %-12s  %3s  %3s  %6s  ║%n",
            "#", "Player", "Elo", "Rank", "W", "L", "WR%");
        System.out.println("  ╠═══════════════════════════════════════════════════════════╣");

        List<Player> ranked = new ArrayList<>(allPlayers.values());
        ranked.sort((a, b) -> Integer.compare(b.elo, a.elo));
        int pos = 1;
        for (Player p : ranked) {
            System.out.printf("  ║  %-3d  %-12s  %5d  %-12s  %3d  %3d  %5.1f%%  ║%n",
                pos++, p.name, p.elo, p.rank, p.wins, p.losses, p.winRate);
        }
        System.out.println("  ╚═══════════════════════════════════════════════════════════╝");
    }

    public void showQueueStatus() {
        System.out.printf("\n  Queue: %d players waiting%n", matchQueue.size());
        for (Player p : matchQueue) {
            long waitSec = (System.currentTimeMillis() - p.queuedAt) / 1000;
            int range = Math.min(maxEloRange, baseEloRange + (int)(waitSec / 10) * expandPerTick);
            System.out.printf("  %-12s Elo:%d Range:±%d Wait:%ds%n",
                p.name, p.elo, range, waitSec);
        }
    }

    public void showMatchHistory(int lastN) {
        System.out.println("\n  Match History:");
        int start = Math.max(0, matchHistory.size() - lastN);
        for (int i = start; i < matchHistory.size(); i++) {
            Match m = matchHistory.get(i);
            String p1 = m.team1.stream().map(p -> p.name).reduce((a, b) -> a + "," + b).orElse("?");
            String p2 = m.team2.stream().map(p -> p.name).reduce((a, b) -> a + "," + b).orElse("?");
            String winner = m.winnerId != null ? m.winnerId : "pending";
            System.out.printf("  %s: %s vs %s | Quality:%.0f%% Winner:%s%n",
                m.id, p1, p2, m.matchQuality, winner);
        }
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Multiplayer Game Matchmaking Engine =====\n");

        MatchmakingEngine engine = new MatchmakingEngine();

        // Create players with various Elo ratings
        engine.addPlayer("p1", "DragonSlayer", 1850, Region.NA);
        engine.addPlayer("p2", "NinjaMaster", 1780, Region.NA);
        engine.addPlayer("p3", "ShadowKnight", 1200, Region.EU);
        engine.addPlayer("p4", "PhoenixRise", 1250, Region.EU);
        engine.addPlayer("p5", "IceQueen", 2100, Region.NA);
        engine.addPlayer("p6", "StormBreaker", 2050, Region.ASIA);
        engine.addPlayer("p7", "LunarWolf", 980, Region.NA);
        engine.addPlayer("p8", "CyberHawk", 920, Region.ASIA);
        engine.addPlayer("p9", "BlazeFire", 1500, Region.EU);
        engine.addPlayer("p10", "FrostByte", 1580, Region.NA);

        // Queue players
        System.out.println("--- Queuing Players ---");
        for (String pid : new String[]{"p1","p2","p3","p4","p5","p6","p7","p8","p9","p10"}) {
            engine.joinQueue(pid);
        }

        // Process matches
        System.out.println("\n--- Processing Matches ---");
        engine.processQueue();

        // Resolve matches with simulated results
        System.out.println("\n--- Match Results ---");
        Random rand = new Random(42);
        for (Match m : engine.matchHistory) {
            String winner = rand.nextBoolean() ? "team1" : "team2";
            engine.resolveMatch(m.id, winner);
        }

        // Updated rankings
        engine.showRankings();
        engine.showMatchHistory(10);

        // Second round
        System.out.println("\n--- Round 2: Re-queue ---");
        for (String pid : new String[]{"p1","p2","p3","p4","p5","p6","p7","p8","p9","p10"}) {
            engine.joinQueue(pid);
        }
        engine.processQueue();
        for (Match m : engine.matchHistory.subList(engine.matchHistory.size() - 5, engine.matchHistory.size())) {
            engine.resolveMatch(m.id, rand.nextBoolean() ? "team1" : "team2");
        }
        engine.showRankings();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Queue player  2. Match  3. Rankings  4. History  5. Queue status  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1: System.out.print("Player ID: "); engine.joinQueue(scanner.nextLine()); break;
                case 2: engine.processQueue(); break;
                case 3: engine.showRankings(); break;
                case 4: engine.showMatchHistory(10); break;
                case 5: engine.showQueueStatus(); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
