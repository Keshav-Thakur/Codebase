import java.util.*;

/**
 * ============================================================
 * SOCIAL NETWORK FRIEND RECOMMENDATION (Graph)
 * ============================================================
 *
 * CONCEPT: Uses graph algorithms to recommend friends in a
 * social network. Users are nodes, friendships are edges.
 * Recommendations are based on "mutual friends" (BFS depth-2)
 * and graph analysis.
 *
 * KEY INTERVIEW TOPICS:
 * - Graph representation: Adjacency List (HashMap<node, Set>)
 * - BFS for shortest path / distance
 * - Mutual friends = common neighbors (set intersection)
 * - "People You May Know" algorithm (Facebook-style)
 * - Connected components (who is in whose network?)
 * - Degree centrality (most connected users)
 *
 * ALGORITHM — "People You May Know":
 * 1. For user U, find all friends (distance 1)
 * 2. For each friend F, find THEIR friends (distance 2)
 * 3. Filter out U's existing friends and U itself
 * 4. Rank by number of mutual friends
 *
 * COMPLEXITY:
 * ┌──────────────────────┬──────────────────────────┐
 * │ Operation            │ Time Complexity          │
 * ├──────────────────────┼──────────────────────────┤
 * │ Add friendship       │ O(1)                     │
 * │ Check friendship     │ O(1) — HashSet lookup    │
 * │ Mutual friends       │ O(min(F1, F2))           │
 * │ Recommendations      │ O(F × avg_friends)       │
 * │ BFS shortest path    │ O(V + E)                 │
 * │ Connected components │ O(V + E)                 │
 * └──────────────────────┴──────────────────────────┘
 *   F = number of friends, V = vertices, E = edges
 * ============================================================
 */
public class FriendRecommendation {

    /**
     * GRAPH — Adjacency list using HashMap<String, Set<String>>
     * INTERVIEW: Undirected graph — if A→B then B→A.
     * Using HashSet for O(1) friendship checks.
     */
    private Map<String, Set<String>> graph = new HashMap<>();
    private Map<String, String> userNames = new HashMap<>();

    public void addUser(String userId, String name) {
        graph.putIfAbsent(userId, new HashSet<>());
        userNames.put(userId, name);
    }

    /**
     * ADD FRIENDSHIP — Undirected edge
     * INTERVIEW: For undirected graph, add edge in both directions
     */
    public void addFriendship(String user1, String user2) {
        graph.computeIfAbsent(user1, k -> new HashSet<>()).add(user2);
        graph.computeIfAbsent(user2, k -> new HashSet<>()).add(user1);
    }

    public boolean areFriends(String user1, String user2) {
        return graph.containsKey(user1) && graph.get(user1).contains(user2);
    }

    // ==================== MUTUAL FRIENDS ====================

    /**
     * MUTUAL FRIENDS — Set intersection of two users' friend sets
     * INTERVIEW: Classic set intersection problem.
     * Time: O(min(|F1|, |F2|)) with HashSet
     */
    public Set<String> getMutualFriends(String user1, String user2) {
        Set<String> friends1 = graph.getOrDefault(user1, Collections.emptySet());
        Set<String> friends2 = graph.getOrDefault(user2, Collections.emptySet());

        // Use smaller set to iterate, check against larger
        Set<String> smaller = friends1.size() <= friends2.size() ? friends1 : friends2;
        Set<String> larger = friends1.size() > friends2.size() ? friends1 : friends2;

        Set<String> mutual = new HashSet<>();
        for (String f : smaller) {
            if (larger.contains(f)) mutual.add(f);
        }
        return mutual;
    }

    // ==================== FRIEND RECOMMENDATIONS ====================

    /**
     * RECOMMEND FRIENDS — "People You May Know"
     *
     * ALGORITHM:
     * 1. Get user's friends (depth 1)
     * 2. For each friend, get THEIR friends (depth 2)
     * 3. Count mutual friends for each candidate
     * 4. Exclude existing friends and self
     * 5. Sort by mutual friend count (descending)
     *
     * INTERVIEW: This is essentially BFS to depth 2,
     * counting how many paths lead to each candidate.
     */
    public void recommendFriends(String userId, int maxRecommendations) {
        Set<String> myFriends = graph.getOrDefault(userId, Collections.emptySet());

        // Count mutual friends for each potential recommendation
        // candidateId → number of mutual friends
        Map<String, Integer> mutualCount = new HashMap<>();

        for (String friend : myFriends) {
            Set<String> friendsOfFriend = graph.getOrDefault(friend, Collections.emptySet());
            for (String candidate : friendsOfFriend) {
                // Skip if candidate is me or already my friend
                if (candidate.equals(userId) || myFriends.contains(candidate)) continue;
                mutualCount.merge(candidate, 1, Integer::sum);
            }
        }

        // Sort by mutual friend count (descending)
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(mutualCount.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        System.out.println("\n  Friend recommendations for " + getName(userId) + ":");
        System.out.println("  " + "-".repeat(45));
        int count = 0;
        for (Map.Entry<String, Integer> entry : sorted) {
            if (count >= maxRecommendations) break;
            String candidateId = entry.getKey();
            int mutuals = entry.getValue();
            System.out.printf("  %d. %s — %d mutual friend(s): %s%n",
                ++count, getName(candidateId), mutuals,
                getMutualFriends(userId, candidateId).stream()
                    .map(this::getName).reduce((a, b) -> a + ", " + b).orElse(""));
        }
        if (count == 0) System.out.println("  No recommendations available.");
    }

    // ==================== BFS SHORTEST PATH ====================

    /**
     * SHORTEST PATH (BFS) — Degrees of separation
     * INTERVIEW: Classic BFS on unweighted graph.
     * "Six Degrees of Separation" — everyone is ≤6 hops away.
     *
     * Time: O(V + E)
     * Space: O(V) for visited set and queue
     */
    public int degreesOfSeparation(String from, String to) {
        if (from.equals(to)) return 0;
        if (!graph.containsKey(from) || !graph.containsKey(to)) return -1;

        Queue<String> queue = new LinkedList<>();
        Map<String, Integer> distance = new HashMap<>();
        Map<String, String> parent = new HashMap<>();

        queue.offer(from);
        distance.put(from, 0);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (String neighbor : graph.getOrDefault(current, Collections.emptySet())) {
                if (!distance.containsKey(neighbor)) {
                    distance.put(neighbor, distance.get(current) + 1);
                    parent.put(neighbor, current);
                    queue.offer(neighbor);

                    if (neighbor.equals(to)) {
                        // Reconstruct path
                        List<String> path = new ArrayList<>();
                        String node = to;
                        while (node != null) {
                            path.add(getName(node));
                            node = parent.get(node);
                        }
                        Collections.reverse(path);
                        System.out.println("  Path: " + String.join(" → ", path));
                        return distance.get(to);
                    }
                }
            }
        }
        return -1; // Not connected
    }

    // ==================== CONNECTED COMPONENTS ====================

    /**
     * FIND CONNECTED COMPONENTS — Separate friend groups
     * INTERVIEW: BFS/DFS from each unvisited node.
     * Each component = one isolated social group.
     */
    public List<Set<String>> findConnectedComponents() {
        Set<String> visited = new HashSet<>();
        List<Set<String>> components = new ArrayList<>();

        for (String user : graph.keySet()) {
            if (!visited.contains(user)) {
                // BFS to find entire component
                Set<String> component = new HashSet<>();
                Queue<String> queue = new LinkedList<>();
                queue.offer(user);
                visited.add(user);

                while (!queue.isEmpty()) {
                    String current = queue.poll();
                    component.add(current);
                    for (String neighbor : graph.getOrDefault(current, Collections.emptySet())) {
                        if (!visited.contains(neighbor)) {
                            visited.add(neighbor);
                            queue.offer(neighbor);
                        }
                    }
                }
                components.add(component);
            }
        }
        return components;
    }

    // ==================== NETWORK ANALYSIS ====================

    /**
     * DEGREE CENTRALITY — Most connected users (influencers)
     * INTERVIEW: In graph theory, degree = number of edges.
     * High degree = well-connected "hub" node.
     */
    public void showInfluencers(int topN) {
        List<Map.Entry<String, Set<String>>> sorted = new ArrayList<>(graph.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()));

        System.out.println("\n  Top " + topN + " Influencers (by connections):");
        System.out.println("  " + "-".repeat(40));
        for (int i = 0; i < Math.min(topN, sorted.size()); i++) {
            var entry = sorted.get(i);
            System.out.printf("  %d. %s — %d friends%n",
                i + 1, getName(entry.getKey()), entry.getValue().size());
        }
    }

    private String getName(String userId) {
        return userNames.getOrDefault(userId, userId);
    }

    public void showFriends(String userId) {
        Set<String> friends = graph.getOrDefault(userId, Collections.emptySet());
        System.out.println(getName(userId) + "'s friends (" + friends.size() + "): ");
        for (String f : friends) System.out.print("  " + getName(f));
        System.out.println();
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Social Network Friend Recommendation =====\n");

        FriendRecommendation network = new FriendRecommendation();

        // Create users
        String[][] users = {
            {"alice", "Alice"}, {"bob", "Bob"}, {"charlie", "Charlie"},
            {"diana", "Diana"}, {"eve", "Eve"}, {"frank", "Frank"},
            {"grace", "Grace"}, {"hank", "Hank"}, {"ivy", "Ivy"},
            {"jack", "Jack"}, {"kate", "Kate"}, {"leo", "Leo"}
        };
        for (String[] u : users) network.addUser(u[0], u[1]);

        // Build social graph
        //     Alice --- Bob --- Charlie --- Diana
        //       |       / \        |
        //      Eve   Frank Grace   Hank
        //       |     |
        //      Ivy   Jack       Kate --- Leo (isolated pair)
        network.addFriendship("alice", "bob");
        network.addFriendship("alice", "eve");
        network.addFriendship("bob", "charlie");
        network.addFriendship("bob", "frank");
        network.addFriendship("bob", "grace");
        network.addFriendship("charlie", "diana");
        network.addFriendship("charlie", "hank");
        network.addFriendship("eve", "ivy");
        network.addFriendship("frank", "jack");
        network.addFriendship("kate", "leo"); // Separate component

        // Show network
        System.out.println("--- Network Overview ---");
        for (String[] u : users) network.showFriends(u[0]);

        // Mutual friends
        System.out.println("\n--- Mutual Friends ---");
        Set<String> mutual = network.getMutualFriends("alice", "charlie");
        System.out.println("Alice & Charlie mutual friends: ");
        for (String m : mutual) System.out.print("  " + network.getName(m));
        System.out.println();

        mutual = network.getMutualFriends("alice", "frank");
        System.out.println("Alice & Frank mutual friends: ");
        for (String m : mutual) System.out.print("  " + network.getName(m));
        System.out.println();

        // Friend recommendations
        System.out.println("\n--- Friend Recommendations ---");
        network.recommendFriends("alice", 5);
        network.recommendFriends("diana", 5);
        network.recommendFriends("eve", 5);

        // Degrees of separation
        System.out.println("\n--- Degrees of Separation ---");
        int deg = network.degreesOfSeparation("alice", "diana");
        System.out.println("  Alice → Diana: " + deg + " degrees\n");
        deg = network.degreesOfSeparation("alice", "jack");
        System.out.println("  Alice → Jack: " + deg + " degrees\n");
        deg = network.degreesOfSeparation("alice", "kate");
        System.out.println("  Alice → Kate: " + (deg == -1 ? "NOT CONNECTED" : deg + " degrees"));

        // Connected components
        System.out.println("\n--- Connected Components ---");
        List<Set<String>> components = network.findConnectedComponents();
        for (int i = 0; i < components.size(); i++) {
            System.out.print("  Group " + (i + 1) + ": ");
            for (String uid : components.get(i)) System.out.print(network.getName(uid) + " ");
            System.out.println();
        }

        // Influencers
        network.showInfluencers(5);

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Recommend friends  2. Mutual friends  3. Degrees  4. Influencers  5. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("User ID: ");
                    network.recommendFriends(scanner.nextLine(), 5); break;
                case 2:
                    System.out.print("User 1: "); String u1 = scanner.nextLine();
                    System.out.print("User 2: "); String u2 = scanner.nextLine();
                    Set<String> m = network.getMutualFriends(u1, u2);
                    System.out.print("Mutual: ");
                    for (String f : m) System.out.print(network.getName(f) + " ");
                    System.out.println(); break;
                case 3:
                    System.out.print("From: "); String f = scanner.nextLine();
                    System.out.print("To: "); String t = scanner.nextLine();
                    int d = network.degreesOfSeparation(f, t);
                    System.out.println(d == -1 ? "Not connected" : d + " degrees"); break;
                case 4:
                    network.showInfluencers(5); break;
                case 5: running = false; break;
            }
        }
        scanner.close();
    }
}
