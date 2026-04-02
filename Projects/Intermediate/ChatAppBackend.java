import java.util.*;

/**
 * ============================================================
 * CHAT APPLICATION BACKEND
 * ============================================================
 *
 * CONCEPT: Simulates a chat system with users, channels, direct
 * messages, and message history. Demonstrates multiple data
 * structures working together: HashMap, LinkedList, HashSet.
 *
 * KEY INTERVIEW TOPICS:
 * - System design: Chat/Messaging architecture
 * - HashMap of HashMaps (nested data structures)
 * - Observer pattern (notify subscribers)
 * - Message ordering (LinkedList maintains insertion order)
 * - Online presence tracking (HashSet)
 *
 * DATA STRUCTURES USED:
 * - HashMap<userId, User>: user registry
 * - HashMap<channelName, Channel>: channel registry
 * - LinkedList<Message>: ordered message history per channel
 * - HashSet<User>: channel members, online users
 * - HashMap<String, List<Message>>: DM conversations
 *
 * SYSTEM DESIGN INTERVIEW POINTS:
 * - How to handle message delivery guarantee? (ACK mechanism)
 * - How to scale? (Sharding by userId, message queues)
 * - How to store messages? (Time-series DB, partition by time)
 * - How to handle real-time? (WebSocket, long polling, SSE)
 * ============================================================
 */
public class ChatAppBackend {

    static class User {
        String id;
        String name;
        boolean online;

        User(String id, String name) {
            this.id = id;
            this.name = name;
            this.online = false;
        }

        @Override
        public String toString() { return name + (online ? " (online)" : " (offline)"); }
    }

    static class Message {
        String senderId;
        String senderName;
        String content;
        long timestamp;
        String channelOrDm; // Where it was sent

        Message(String senderId, String senderName, String content, String channelOrDm) {
            this.senderId = senderId;
            this.senderName = senderName;
            this.content = content;
            this.timestamp = System.currentTimeMillis();
            this.channelOrDm = channelOrDm;
        }

        @Override
        public String toString() {
            return String.format("[%s] %s: %s", channelOrDm, senderName, content);
        }
    }

    /**
     * CHANNEL — Group chat with members and message history
     * INTERVIEW: Observer pattern — when a message is sent,
     * all members of the channel are "notified"
     */
    static class Channel {
        String name;
        Set<String> memberIds;           // HashSet for O(1) membership check
        LinkedList<Message> messages;     // Ordered history
        int maxHistory;

        Channel(String name, int maxHistory) {
            this.name = name;
            this.memberIds = new HashSet<>();
            this.messages = new LinkedList<>();
            this.maxHistory = maxHistory;
        }

        void addMember(String userId) { memberIds.add(userId); }
        void removeMember(String userId) { memberIds.remove(userId); }
        boolean hasMember(String userId) { return memberIds.contains(userId); }

        /**
         * ADD MESSAGE — O(1) append to LinkedList
         * INTERVIEW: LinkedList.addLast() is O(1).
         * If history exceeds max, remove oldest (removeFirst = O(1)).
         */
        void addMessage(Message msg) {
            messages.addLast(msg);
            // Evict oldest messages if over limit
            while (messages.size() > maxHistory) {
                messages.removeFirst(); // O(1) — dequeue oldest
            }
        }

        List<Message> getRecentMessages(int count) {
            int start = Math.max(0, messages.size() - count);
            return new ArrayList<>(messages.subList(start, messages.size()));
        }
    }

    // ==================== CHAT SYSTEM CORE ====================

    // User registry — O(1) lookup
    private Map<String, User> users = new HashMap<>();
    // Channel registry
    private Map<String, Channel> channels = new HashMap<>();
    // Online users
    private Set<String> onlineUsers = new HashSet<>();
    // Direct messages: "user1_user2" (sorted) → message list
    // INTERVIEW: DM key is created by sorting both user IDs
    // so user1→user2 and user2→user1 share the same conversation
    private Map<String, LinkedList<Message>> directMessages = new HashMap<>();
    // Unread counts per user per channel
    private Map<String, Map<String, Integer>> unreadCounts = new HashMap<>();

    /**
     * REGISTER USER
     */
    public User register(String userId, String name) {
        User user = new User(userId, name);
        users.put(userId, user);
        unreadCounts.put(userId, new HashMap<>());
        return user;
    }

    public void login(String userId) {
        User user = users.get(userId);
        if (user != null) {
            user.online = true;
            onlineUsers.add(userId);
            System.out.println(user.name + " logged in.");
        }
    }

    public void logout(String userId) {
        User user = users.get(userId);
        if (user != null) {
            user.online = false;
            onlineUsers.remove(userId);
            System.out.println(user.name + " logged out.");
        }
    }

    /**
     * CREATE CHANNEL — Group chat
     */
    public Channel createChannel(String name) {
        Channel channel = new Channel(name, 1000);
        channels.put(name, channel);
        return channel;
    }

    public void joinChannel(String userId, String channelName) {
        Channel channel = channels.get(channelName);
        if (channel != null && users.containsKey(userId)) {
            channel.addMember(userId);
            System.out.println(users.get(userId).name + " joined #" + channelName);
        }
    }

    /**
     * SEND CHANNEL MESSAGE
     * INTERVIEW: Notify all online members (Observer pattern).
     * In real systems, this would push events via WebSocket.
     */
    public void sendChannelMessage(String senderId, String channelName, String content) {
        Channel channel = channels.get(channelName);
        User sender = users.get(senderId);
        if (channel == null || sender == null || !channel.hasMember(senderId)) {
            System.out.println("Cannot send message!");
            return;
        }

        Message msg = new Message(senderId, sender.name, content, "#" + channelName);
        channel.addMessage(msg);

        // Update unread counts for all members except sender
        for (String memberId : channel.memberIds) {
            if (!memberId.equals(senderId)) {
                unreadCounts.computeIfAbsent(memberId, k -> new HashMap<>())
                    .merge(channelName, 1, Integer::sum);
            }
        }
        System.out.println(msg);
    }

    /**
     * SEND DIRECT MESSAGE
     * INTERVIEW: DM key = sorted pair of user IDs.
     * This ensures both users share the same conversation.
     */
    public void sendDirectMessage(String senderId, String receiverId, String content) {
        User sender = users.get(senderId);
        User receiver = users.get(receiverId);
        if (sender == null || receiver == null) return;

        // Create consistent DM key by sorting IDs
        String dmKey = senderId.compareTo(receiverId) < 0 ?
            senderId + "_" + receiverId : receiverId + "_" + senderId;

        Message msg = new Message(senderId, sender.name, content, "DM→" + receiver.name);
        directMessages.computeIfAbsent(dmKey, k -> new LinkedList<>()).addLast(msg);

        // Unread notification
        unreadCounts.computeIfAbsent(receiverId, k -> new HashMap<>())
            .merge("DM:" + senderId, 1, Integer::sum);

        System.out.println(msg);
    }

    /**
     * GET CHANNEL HISTORY — Last N messages
     */
    public void viewChannelHistory(String channelName, int count) {
        Channel channel = channels.get(channelName);
        if (channel == null) { System.out.println("Channel not found!"); return; }

        System.out.println("\n--- #" + channelName + " (last " + count + " messages) ---");
        List<Message> recent = channel.getRecentMessages(count);
        if (recent.isEmpty()) System.out.println("  (no messages)");
        for (Message m : recent) System.out.println("  " + m);
    }

    /**
     * GET DM HISTORY
     */
    public void viewDMHistory(String user1, String user2, int count) {
        String dmKey = user1.compareTo(user2) < 0 ?
            user1 + "_" + user2 : user2 + "_" + user1;

        LinkedList<Message> msgs = directMessages.get(dmKey);
        System.out.println("\n--- DM Conversation ---");
        if (msgs == null || msgs.isEmpty()) {
            System.out.println("  (no messages)"); return;
        }
        int start = Math.max(0, msgs.size() - count);
        for (int i = start; i < msgs.size(); i++) {
            System.out.println("  " + msgs.get(i));
        }
    }

    public void showOnlineUsers() {
        System.out.println("\nOnline users:");
        for (String uid : onlineUsers) {
            System.out.println("  ● " + users.get(uid));
        }
    }

    public void showUnread(String userId) {
        Map<String, Integer> unreads = unreadCounts.get(userId);
        if (unreads == null || unreads.isEmpty()) {
            System.out.println("No unread messages."); return;
        }
        System.out.println("\nUnread for " + users.get(userId).name + ":");
        for (Map.Entry<String, Integer> e : unreads.entrySet()) {
            System.out.println("  " + e.getKey() + ": " + e.getValue() + " new");
        }
    }

    // ==================== DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== Chat Application Backend =====\n");

        ChatAppBackend chat = new ChatAppBackend();

        // Register users
        chat.register("alice", "Alice");
        chat.register("bob", "Bob");
        chat.register("charlie", "Charlie");
        chat.register("diana", "Diana");

        // Login
        chat.login("alice"); chat.login("bob"); chat.login("charlie");

        // Create channels
        chat.createChannel("general");
        chat.createChannel("engineering");

        // Join channels
        chat.joinChannel("alice", "general");
        chat.joinChannel("bob", "general");
        chat.joinChannel("charlie", "general");
        chat.joinChannel("alice", "engineering");
        chat.joinChannel("bob", "engineering");

        // Send channel messages
        System.out.println("\n--- Channel Messages ---");
        chat.sendChannelMessage("alice", "general", "Good morning team!");
        chat.sendChannelMessage("bob", "general", "Morning Alice!");
        chat.sendChannelMessage("charlie", "general", "Hey everyone 👋");
        chat.sendChannelMessage("alice", "engineering", "Sprint review at 3pm");

        // Send DMs
        System.out.println("\n--- Direct Messages ---");
        chat.sendDirectMessage("alice", "bob", "Can you review my PR?");
        chat.sendDirectMessage("bob", "alice", "Sure, I'll check it now.");

        // View history
        chat.viewChannelHistory("general", 10);
        chat.viewDMHistory("alice", "bob", 10);

        // Show unread
        chat.showUnread("charlie");
        chat.showOnlineUsers();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Send channel msg  2. Send DM  3. View channel  4. View DM  5. Unread  6. Exit");
            System.out.print("Choose: ");
            int choice = scanner.nextInt(); scanner.nextLine();
            switch (choice) {
                case 1:
                    System.out.print("Your userId: "); String uid = scanner.nextLine();
                    System.out.print("Channel: "); String ch = scanner.nextLine();
                    System.out.print("Message: "); String msg = scanner.nextLine();
                    chat.sendChannelMessage(uid, ch, msg); break;
                case 2:
                    System.out.print("From userId: "); String from = scanner.nextLine();
                    System.out.print("To userId: "); String to = scanner.nextLine();
                    System.out.print("Message: "); String dm = scanner.nextLine();
                    chat.sendDirectMessage(from, to, dm); break;
                case 3:
                    System.out.print("Channel: "); chat.viewChannelHistory(scanner.nextLine(), 20); break;
                case 4:
                    System.out.print("User 1: "); String u1 = scanner.nextLine();
                    System.out.print("User 2: "); String u2 = scanner.nextLine();
                    chat.viewDMHistory(u1, u2, 20); break;
                case 5:
                    System.out.print("UserId: "); chat.showUnread(scanner.nextLine()); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
