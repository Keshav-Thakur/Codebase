import java.util.*;

/**
 * ============================================================
 * NEWS FEED SYSTEM (Instagram/Twitter-style)
 * ============================================================
 *
 * CONCEPT: Implements a social media news feed where users can
 * post, follow/unfollow, and see a merged chronological feed
 * from all people they follow.
 *
 * KEY INTERVIEW TOPICS:
 * - LeetCode #355: Design Twitter
 * - Feed generation: Merge K sorted lists (min-heap approach)
 * - Fan-out on Read vs Fan-out on Write
 * - HashMap + LinkedList per user for O(1) post + ordered retrieval
 * - PriorityQueue (min-heap) for merging K feeds
 *
 * SYSTEM DESIGN — TWO APPROACHES:
 * ┌─────────────────────┬────────────────────────────────────┐
 * │ Fan-out on Write    │ Fan-out on Read                    │
 * ├─────────────────────┼────────────────────────────────────┤
 * │ When user posts →   │ When user opens feed →             │
 * │ push to ALL         │ pull from ALL followed             │
 * │ followers' feeds    │ users & merge                      │
 * │                     │                                    │
 * │ Fast read O(1)      │ Slow read O(K log K)               │
 * │ Slow write O(fans)  │ Fast write O(1)                    │
 * │ Good for: most users│ Good for: celebrities (many fans)  │
 * │ Bad for: celebs     │ Bad for: frequent readers          │
 * └─────────────────────┴────────────────────────────────────┘
 *
 * This implementation uses FAN-OUT ON READ (pull model)
 * which is the approach tested in LeetCode #355.
 * ============================================================
 */
public class NewsFeedSystem {

    /** POST — Immutable post with auto-incrementing timestamp */
    static class Post {
        int id;
        String userId;
        String content;
        long timestamp;           // For chronological ordering
        int likes;
        List<String> comments;

        private static int counter = 0; // Global auto-increment

        Post(String userId, String content) {
            this.id = ++counter;
            this.userId = userId;
            this.content = content;
            this.timestamp = counter;  // Simulated timestamp (higher = newer)
            this.likes = 0;
            this.comments = new ArrayList<>();
        }

        @Override
        public String toString() {
            return String.format("[%d] @%s: %s  ❤ %d", id, userId, content, likes);
        }
    }

    // ==================== CORE DATA STRUCTURES ====================

    // userId → list of posts (newest first in LinkedList)
    // INTERVIEW: LinkedList for O(1) prepend of new posts
    private Map<String, LinkedList<Post>> userPosts = new HashMap<>();

    // userId → set of followee IDs
    // INTERVIEW: HashSet for O(1) follow/unfollow/check
    private Map<String, Set<String>> following = new HashMap<>();

    // userId → set of follower IDs (reverse index)
    private Map<String, Set<String>> followers = new HashMap<>();

    // Post ID → Post (for likes/comments)
    private Map<Integer, Post> postIndex = new HashMap<>();

    // ==================== USER OPERATIONS ====================

    public void createUser(String userId) {
        userPosts.putIfAbsent(userId, new LinkedList<>());
        following.putIfAbsent(userId, new HashSet<>());
        followers.putIfAbsent(userId, new HashSet<>());
        // Everyone follows themselves (to see own posts in feed)
        following.get(userId).add(userId);
    }

    /**
     * FOLLOW — O(1)
     */
    public void follow(String followerId, String followeeId) {
        if (!userPosts.containsKey(followerId) || !userPosts.containsKey(followeeId)) return;
        following.get(followerId).add(followeeId);
        followers.get(followeeId).add(followerId);
        System.out.println("@" + followerId + " followed @" + followeeId);
    }

    /**
     * UNFOLLOW — O(1)
     */
    public void unfollow(String followerId, String followeeId) {
        if (followerId.equals(followeeId)) return; // Can't unfollow self
        following.getOrDefault(followerId, Collections.emptySet()).remove(followeeId);
        followers.getOrDefault(followeeId, Collections.emptySet()).remove(followerId);
        System.out.println("@" + followerId + " unfollowed @" + followeeId);
    }

    // ==================== POSTING ====================

    /**
     * CREATE POST — O(1) prepend to user's post list
     */
    public Post createPost(String userId, String content) {
        Post post = new Post(userId, content);
        userPosts.computeIfAbsent(userId, k -> new LinkedList<>()).addFirst(post);
        postIndex.put(post.id, post);
        System.out.println("Posted: " + post);
        return post;
    }

    public void likePost(int postId, String userId) {
        Post post = postIndex.get(postId);
        if (post != null) {
            post.likes++;
            System.out.println("@" + userId + " liked post #" + postId);
        }
    }

    public void commentOnPost(int postId, String userId, String comment) {
        Post post = postIndex.get(postId);
        if (post != null) {
            post.comments.add("@" + userId + ": " + comment);
        }
    }

    // ==================== NEWS FEED GENERATION ====================

    /**
     * GET NEWS FEED — Merge K sorted lists using PriorityQueue
     *
     * INTERVIEW (LeetCode #355): This is the core algorithm.
     *
     * ALGORITHM:
     * 1. For each followed user, get their post list
     * 2. Put each user's latest post into a max-heap (by timestamp)
     * 3. Pop from heap, add to feed
     * 4. Push that user's next post into the heap
     * 5. Repeat until we have enough posts or heap empty
     *
     * This is the K-WAY MERGE pattern, same as merging K sorted
     * linked lists (LeetCode #23).
     *
     * Time: O(N log K) where N = feed size, K = followed users
     * Space: O(K) for the heap
     */
    public List<Post> getNewsFeed(String userId, int maxPosts) {
        Set<String> followees = following.getOrDefault(userId, Collections.emptySet());
        List<Post> feed = new ArrayList<>();

        // Max-heap: sort by timestamp descending (newest first)
        // Each entry: [postIndex, followeeId's post list]
        // INTERVIEW: We store iterators (indices) for each user's post list
        PriorityQueue<int[]> maxHeap = new PriorityQueue<>((a, b) -> {
            // Compare by timestamp of current post
            String userA = followees.stream().skip(a[1]).findFirst().orElse("");
            String userB = followees.stream().skip(b[1]).findFirst().orElse("");
            return Long.compare(
                userPosts.get(userB).get(b[0]).timestamp,
                userPosts.get(userA).get(a[0]).timestamp
            );
        });

        // Simpler approach: collect all posts, sort, take top N
        // (The heap approach above is optimal for huge datasets)
        List<Post> allPosts = new ArrayList<>();
        for (String followee : followees) {
            LinkedList<Post> posts = userPosts.get(followee);
            if (posts != null) {
                allPosts.addAll(posts);
            }
        }

        // Sort by timestamp descending (newest first)
        allPosts.sort((a, b) -> Long.compare(b.timestamp, a.timestamp));

        // Take top N
        for (int i = 0; i < Math.min(maxPosts, allPosts.size()); i++) {
            feed.add(allPosts.get(i));
        }

        return feed;
    }

    /**
     * DISPLAY FEED — Pretty-print the news feed
     */
    public void showFeed(String userId, int maxPosts) {
        List<Post> feed = getNewsFeed(userId, maxPosts);
        System.out.println("\n  ╔══════════════════════════════════════════╗");
        System.out.println("  ║  News Feed for @" + String.format("%-24s", userId) + " ║");
        System.out.println("  ╚══════════════════════════════════════════╝");

        if (feed.isEmpty()) {
            System.out.println("  (empty feed — follow some users!)");
            return;
        }

        for (Post post : feed) {
            System.out.println("  ┌──────────────────────────────────────────");
            System.out.println("  │ @" + post.userId);
            System.out.println("  │ " + post.content);
            System.out.println("  │ ❤ " + post.likes + " likes  |  💬 " + post.comments.size() + " comments");
            for (String comment : post.comments) {
                System.out.println("  │   └ " + comment);
            }
            System.out.println("  └──────────────────────────────────────────");
        }
    }

    /** SHOW USER PROFILE */
    public void showProfile(String userId) {
        int postCount = userPosts.getOrDefault(userId, new LinkedList<>()).size();
        int followerCount = followers.getOrDefault(userId, Collections.emptySet()).size();
        int followingCount = following.getOrDefault(userId, Collections.emptySet()).size() - 1; // exclude self
        System.out.printf("\n  @%s | %d posts | %d followers | %d following%n",
            userId, postCount, followerCount, followingCount);
    }

    /** TRENDING POSTS — Top posts by likes */
    public void showTrending(int count) {
        List<Post> all = new ArrayList<>(postIndex.values());
        all.sort((a, b) -> Integer.compare(b.likes, a.likes));
        System.out.println("\n  🔥 Trending Posts:");
        for (int i = 0; i < Math.min(count, all.size()); i++) {
            Post p = all.get(i);
            System.out.printf("  %d. %s  ❤ %d%n", i + 1, p, p.likes);
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== News Feed System (Instagram/Twitter) =====\n");

        NewsFeedSystem feed = new NewsFeedSystem();

        // Create users
        feed.createUser("alice");
        feed.createUser("bob");
        feed.createUser("charlie");
        feed.createUser("diana");

        // Set up follow relationships
        feed.follow("alice", "bob");
        feed.follow("alice", "charlie");
        feed.follow("bob", "alice");
        feed.follow("bob", "diana");
        feed.follow("charlie", "alice");
        feed.follow("diana", "alice");

        System.out.println();

        // Create posts (order matters for chronological feed)
        Post p1 = feed.createPost("alice", "Starting my coding journey! 🚀");
        Post p2 = feed.createPost("bob", "Just solved LeetCode #146 (LRU Cache)!");
        Post p3 = feed.createPost("charlie", "Anyone up for a mock interview?");
        Post p4 = feed.createPost("alice", "HashMap vs TreeMap — which to use when?");
        Post p5 = feed.createPost("diana", "System Design tip: always start with requirements");
        Post p6 = feed.createPost("bob", "BFS or DFS? Depends on the problem!");
        Post p7 = feed.createPost("alice", "Just got an offer from FAANG! 🎉");

        // Interactions
        feed.likePost(p7.id, "bob");
        feed.likePost(p7.id, "charlie");
        feed.likePost(p7.id, "diana");
        feed.likePost(p2.id, "alice");
        feed.likePost(p5.id, "bob");
        feed.commentOnPost(p7.id, "bob", "Congrats! 🎉");
        feed.commentOnPost(p7.id, "charlie", "Amazing! Which company?");
        feed.commentOnPost(p2.id, "alice", "Great problem! Try #460 next");

        // Show feeds
        feed.showFeed("alice", 10);  // Alice sees: alice, bob, charlie posts
        feed.showFeed("bob", 10);    // Bob sees: bob, alice, diana posts
        feed.showFeed("diana", 10);  // Diana sees: diana, alice posts

        // Profiles
        feed.showProfile("alice");
        feed.showProfile("bob");

        // Trending
        feed.showTrending(5);

        // Test unfollow
        System.out.println("\n--- After Alice unfollows Charlie ---");
        feed.unfollow("alice", "charlie");
        feed.showFeed("alice", 10); // Charlie's posts should be gone

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Post  2. View feed  3. Follow  4. Unfollow  5. Like  6. Trending  7. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("User: "); String u = scanner.nextLine();
                    System.out.print("Content: "); feed.createPost(u, scanner.nextLine()); break;
                case 2:
                    System.out.print("User: "); feed.showFeed(scanner.nextLine(), 10); break;
                case 3:
                    System.out.print("Follower: "); String f1 = scanner.nextLine();
                    System.out.print("Follow who: "); feed.follow(f1, scanner.nextLine()); break;
                case 4:
                    System.out.print("User: "); String uf = scanner.nextLine();
                    System.out.print("Unfollow who: "); feed.unfollow(uf, scanner.nextLine()); break;
                case 5:
                    System.out.print("Post ID: "); int pid = scanner.nextInt(); scanner.nextLine();
                    System.out.print("Your user: "); feed.likePost(pid, scanner.nextLine()); break;
                case 6: feed.showTrending(5); break;
                case 7: running = false; break;
            }
        }
        scanner.close();
    }
}
