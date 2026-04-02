import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * ============================================================
 * LEADERBOARD RANKING SYSTEM
 * ============================================================
 * 
 * CONCEPT: Manages a dynamic leaderboard where players can be
 * added, scores updated, and rankings computed using sorting.
 * Uses HashMap for O(1) player lookup and ArrayList for sorting.
 * 
 * KEY INTERVIEW TOPICS:
 * - HashMap for fast key-value lookup
 * - Sorting with Comparator (custom sort logic)
 * - Collections.sort() — uses TimSort O(n log n)
 * - Comparable vs Comparator interfaces
 * - Maintaining sorted order vs sorting on demand
 * 
 * DATA STRUCTURES USED:
 * - HashMap<String, Player>: O(1) lookup by name
 * - ArrayList<Player>: sortable list for ranking
 * 
 * COMPARABLE vs COMPARATOR (Interview classic):
 * | Feature      | Comparable          | Comparator           |
 * |-------------|--------------------|--------------------- |
 * | Interface   | java.lang.Comparable | java.util.Comparator |
 * | Method      | compareTo(o)       | compare(o1, o2)      |
 * | Where       | Inside the class   | Separate class/lambda|
 * | Sort call   | Collections.sort(list) | Collections.sort(list, comp) |
 * | # of orders | One natural order  | Multiple orders      |
 * ============================================================
 */
public class LeaderboardRankingSystem {

    static class Player {
        String name;
        int score;
        int gamesPlayed;

        Player(String name) {
            this.name = name;
            this.score = 0;
            this.gamesPlayed = 0;
        }

        @Override
        public String toString() {
            return name + " | Score: " + score + " | Games: " + gamesPlayed;
        }
    }

    // HashMap for O(1) player lookup by name
    // INTERVIEW: HashMap uses hashing for constant-time operations
    static Map<String, Player> playerMap = new HashMap<>();

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // Pre-load some players
        addPlayer("Alice");
        addPlayer("Bob");
        addPlayer("Charlie");
        addPlayer("Diana");
        updateScore("Alice", 150);
        updateScore("Bob", 200);
        updateScore("Charlie", 180);
        updateScore("Diana", 220);

        boolean running = true;
        while (running) {
            System.out.println("\n===== Leaderboard =====");
            System.out.println("1. Add Player");
            System.out.println("2. Update Score");
            System.out.println("3. View Leaderboard (by Score)");
            System.out.println("4. View Leaderboard (by Games Played)");
            System.out.println("5. Search Player");
            System.out.println("6. Top N Players");
            System.out.println("7. Remove Player");
            System.out.println("8. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: addPlayerFromInput(scanner); break;
                case 2: updateScoreFromInput(scanner); break;
                case 3: viewLeaderboard("score"); break;
                case 4: viewLeaderboard("games"); break;
                case 5: searchPlayer(scanner); break;
                case 6: topN(scanner); break;
                case 7: removePlayer(scanner); break;
                case 8: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * ADD PLAYER — O(1) HashMap put
     * INTERVIEW: HashMap.put() replaces value if key exists.
     * Use putIfAbsent() to avoid overwriting.
     */
    static void addPlayer(String name) {
        if (playerMap.containsKey(name)) {
            System.out.println("Player already exists!");
            return;
        }
        playerMap.put(name, new Player(name));
    }

    static void addPlayerFromInput(Scanner scanner) {
        System.out.print("Enter player name: ");
        String name = scanner.nextLine();
        addPlayer(name);
        System.out.println("Player added: " + name);
    }

    /**
     * UPDATE SCORE — O(1) HashMap get + update
     * INTERVIEW: get() returns null if key doesn't exist.
     * Always null-check, or use getOrDefault().
     */
    static void updateScore(String name, int points) {
        Player player = playerMap.get(name);
        if (player == null) {
            System.out.println("Player not found!");
            return;
        }
        player.score += points;
        player.gamesPlayed++;
    }

    static void updateScoreFromInput(Scanner scanner) {
        System.out.print("Enter player name: ");
        String name = scanner.nextLine();
        System.out.print("Enter points to add: ");
        int points = scanner.nextInt();
        scanner.nextLine();
        updateScore(name, points);
        System.out.println("Score updated!");
    }

    /**
     * VIEW LEADERBOARD — Sort and display: O(n log n)
     * 
     * INTERVIEW KEY CONCEPT: Sorting with Comparator
     * 
     * Java's sorting options:
     * 1. Comparable — natural ordering, class implements compareTo()
     * 2. Comparator — custom ordering, separate compare() method
     * 3. Lambda — concise comparator since Java 8
     * 
     * Comparator.comparingInt() is a method reference — very clean!
     */
    static void viewLeaderboard(String sortBy) {
        if (playerMap.isEmpty()) {
            System.out.println("No players!");
            return;
        }

        // Convert HashMap values to ArrayList for sorting
        // INTERVIEW: HashMap doesn't maintain order!
        // Must extract to List to sort.
        List<Player> players = new ArrayList<>(playerMap.values());

        // SORT USING COMPARATOR
        if (sortBy.equals("score")) {
            // Sort by score DESCENDING (highest first)
            // INTERVIEW: Comparator.comparingInt extracts the int key
            // .reversed() changes ascending to descending
            players.sort(Comparator.comparingInt((Player p) -> p.score).reversed());
            System.out.println("\n--- Leaderboard (by Score) ---");
        } else {
            // Sort by games played descending
            players.sort(Comparator.comparingInt((Player p) -> p.gamesPlayed).reversed());
            System.out.println("\n--- Leaderboard (by Games Played) ---");
        }

        // Display with rank
        System.out.printf("%-6s %-15s %-10s %-10s%n", "Rank", "Name", "Score", "Games");
        System.out.println("-".repeat(45));
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            System.out.printf("%-6d %-15s %-10d %-10d%n", i + 1, p.name, p.score, p.gamesPlayed);
        }
    }

    /**
     * SEARCH PLAYER — O(1) HashMap lookup
     */
    static void searchPlayer(Scanner scanner) {
        System.out.print("Enter player name: ");
        String name = scanner.nextLine();

        Player player = playerMap.get(name);
        if (player != null) {
            // Find rank
            List<Player> sorted = new ArrayList<>(playerMap.values());
            sorted.sort(Comparator.comparingInt((Player p) -> p.score).reversed());
            int rank = sorted.indexOf(player) + 1;

            System.out.println("Found: " + player + " | Rank: " + rank);
        } else {
            System.out.println("Player not found!");
        }
    }

    /**
     * TOP N PLAYERS — Sort and take first N: O(n log n)
     * INTERVIEW: For top-K problems, a min-heap of size K
     * gives O(n log K) which is better for large n, small K.
     * Java's PriorityQueue can be used as a min-heap.
     */
    static void topN(Scanner scanner) {
        System.out.print("Enter N: ");
        int n = scanner.nextInt();
        scanner.nextLine();

        List<Player> players = new ArrayList<>(playerMap.values());
        players.sort(Comparator.comparingInt((Player p) -> p.score).reversed());

        int limit = Math.min(n, players.size());
        System.out.println("\n--- Top " + limit + " Players ---");
        for (int i = 0; i < limit; i++) {
            Player p = players.get(i);
            System.out.println((i + 1) + ". " + p);
        }
    }

    /**
     * REMOVE PLAYER — O(1) HashMap remove
     * INTERVIEW: HashMap.remove() returns the removed value,
     * or null if key wasn't present.
     */
    static void removePlayer(Scanner scanner) {
        System.out.print("Enter player name to remove: ");
        String name = scanner.nextLine();
        Player removed = playerMap.remove(name);
        if (removed != null) {
            System.out.println("Removed: " + removed);
        } else {
            System.out.println("Player not found!");
        }
    }
}
