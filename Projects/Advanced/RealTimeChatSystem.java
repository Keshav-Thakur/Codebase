import java.util.*;
import java.util.concurrent.*;

/**
 * ============================================================
 * REAL-TIME CHAT SYSTEM (WebSocket + Queue Simulation)
 * ============================================================
 *
 * CONCEPT: Chat system with rooms, direct messages, typing indicators,
 * message history, read receipts, and online presence tracking.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a Chat System (WhatsApp/Slack)":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Components:                                              │
 * │ 1. Chat Service — handles messages, rooms               │
 * │ 2. Presence Service — online/offline/typing status      │
 * │ 3. Message Queue — async delivery, ordering             │
 * │ 4. Storage — message history (Cassandra/DynamoDB)       │
 * │ 5. Push Service — notifications for offline users       │
 * │ 6. Media Service — file/image uploads (S3)              │
 * └──────────────────────────────────────────────────────────┘
 *
 * MESSAGE DELIVERY:
 * ┌────────────────┬──────────────────────────────────────────┐
 * │ Sent           │ Server received from sender              │
 * │ Delivered      │ Pushed to recipient's device             │
 * │ Read           │ Recipient opened the message             │
 * │ ✓              │ Sent                                     │
 * │ ✓✓             │ Delivered                                │
 * │ ✓✓ (blue)      │ Read                                     │
 * └────────────────┴──────────────────────────────────────────┘
 *
 * SCALING:
 * - WebSocket servers: stateful connections, sticky sessions
 * - Consistent hashing: route user to same server
 * - Fan-out: group msg → deliver to each member
 * - Message ordering: sequence numbers per conversation
 * ============================================================
 */
public class RealTimeChatSystem {

    // ==================== DATA MODELS ====================

    enum MessageStatus { SENT, DELIVERED, READ }
    enum UserStatus { ONLINE, OFFLINE, TYPING, AWAY }

    static class Message {
        String id, senderId, content, roomId;
        long timestamp;
        MessageStatus status;
        long sequenceNum;
        String replyTo; // For threaded replies

        Message(String id, String senderId, String roomId, String content, long sequenceNum) {
            this.id = id; this.senderId = senderId; this.roomId = roomId;
            this.content = content; this.sequenceNum = sequenceNum;
            this.timestamp = System.currentTimeMillis();
            this.status = MessageStatus.SENT;
        }
    }

    static class ChatUser {
        String id, name;
        UserStatus status;
        long lastSeen;
        Set<String> joinedRooms = new HashSet<>();
        Map<String, Long> lastReadSeq = new HashMap<>(); // roomId → last read sequence

        ChatUser(String id, String name) {
            this.id = id; this.name = name;
            this.status = UserStatus.ONLINE;
            this.lastSeen = System.currentTimeMillis();
        }
    }

    static class ChatRoom {
        String id, name;
        boolean isDirect; // true = DM, false = group
        Set<String> members = new LinkedHashSet<>();
        List<Message> messages = new ArrayList<>();
        long sequenceCounter = 0;

        ChatRoom(String id, String name, boolean isDirect) {
            this.id = id; this.name = name; this.isDirect = isDirect;
        }
    }

    // ==================== CORE SYSTEM ====================

    private Map<String, ChatUser> users = new LinkedHashMap<>();
    private Map<String, ChatRoom> rooms = new LinkedHashMap<>();
    private int messageCounter = 0;
    private int roomCounter = 0;

    /**
     * MESSAGE QUEUE — For async delivery
     * INTERVIEW: In production, use Kafka/RabbitMQ.
     * Each user has a delivery queue. When online, drain immediately.
     * When offline, persist to DB for later delivery.
     */
    private Map<String, Queue<Message>> deliveryQueues = new ConcurrentHashMap<>();

    /** Typing indicators: roomId → set of users currently typing */
    private Map<String, Set<String>> typingIndicators = new ConcurrentHashMap<>();

    // ==================== USER MANAGEMENT ====================

    public void registerUser(String id, String name) {
        users.put(id, new ChatUser(id, name));
        deliveryQueues.put(id, new ConcurrentLinkedQueue<>());
        System.out.printf("  [USER] %s joined the chat%n", name);
    }

    public void setStatus(String userId, UserStatus status) {
        ChatUser user = users.get(userId);
        if (user == null) return;
        user.status = status;
        if (status == UserStatus.OFFLINE) user.lastSeen = System.currentTimeMillis();
        System.out.printf("  [STATUS] %s is now %s%n", user.name, status);
    }

    // ==================== ROOM MANAGEMENT ====================

    /**
     * CREATE ROOM — Group chat
     * INTERVIEW: Room = conversation thread. Members stored as set.
     * Messages stored per-room with sequence numbers for ordering.
     */
    public String createRoom(String name, String... memberIds) {
        String roomId = "room-" + (++roomCounter);
        ChatRoom room = new ChatRoom(roomId, name, false);
        for (String mid : memberIds) {
            room.members.add(mid);
            ChatUser user = users.get(mid);
            if (user != null) user.joinedRooms.add(roomId);
        }
        rooms.put(roomId, room);
        System.out.printf("  [ROOM] '%s' created with %d members%n", name, memberIds.length);
        return roomId;
    }

    /**
     * DIRECT MESSAGE ROOM — 1:1 conversation
     * INTERVIEW: Generate deterministic room ID from user pair.
     * Sort user IDs → "dm:alice:bob" so both users find same room.
     */
    public String getOrCreateDM(String userId1, String userId2) {
        String[] sorted = userId1.compareTo(userId2) < 0 ?
            new String[]{userId1, userId2} : new String[]{userId2, userId1};
        String dmId = "dm:" + sorted[0] + ":" + sorted[1];

        if (!rooms.containsKey(dmId)) {
            ChatRoom dm = new ChatRoom(dmId, "DM", true);
            dm.members.add(userId1);
            dm.members.add(userId2);
            rooms.put(dmId, dm);
            users.get(userId1).joinedRooms.add(dmId);
            users.get(userId2).joinedRooms.add(dmId);
        }
        return dmId;
    }

    public void joinRoom(String userId, String roomId) {
        ChatRoom room = rooms.get(roomId);
        if (room == null) return;
        room.members.add(userId);
        users.get(userId).joinedRooms.add(roomId);
        System.out.printf("  [JOIN] %s joined '%s'%n", users.get(userId).name, room.name);
    }

    // ==================== MESSAGING ====================

    /**
     * SEND MESSAGE — Core operation
     *
     * INTERVIEW: Message flow:
     * 1. Client sends via WebSocket to chat server
     * 2. Server assigns sequence number (ordering)
     * 3. Server persists to message store
     * 4. Server fans out to all room members
     * 5. Online members: push via WebSocket
     * 6. Offline members: push notification + persist
     *
     * Ordering: Sequence numbers per room guarantee order.
     * Vector clocks or Lamport timestamps for distributed ordering.
     */
    public Message sendMessage(String senderId, String roomId, String content) {
        ChatRoom room = rooms.get(roomId);
        ChatUser sender = users.get(senderId);
        if (room == null || sender == null) return null;

        String msgId = "msg-" + (++messageCounter);
        long seq = ++room.sequenceCounter;
        Message msg = new Message(msgId, senderId, roomId, content, seq);
        room.messages.add(msg);

        System.out.printf("  [MSG] %s → %s: \"%s\" (seq=%d)%n",
            sender.name, room.isDirect ? "DM" : room.name, content, seq);

        // Fan-out to all room members
        for (String memberId : room.members) {
            if (!memberId.equals(senderId)) {
                deliverMessage(memberId, msg);
            }
        }

        // Clear typing indicator
        Set<String> typing = typingIndicators.get(roomId);
        if (typing != null) typing.remove(senderId);

        return msg;
    }

    /**
     * DELIVER MESSAGE — Push to recipient
     * INTERVIEW: At-least-once delivery. Client ACKs to confirm receipt.
     */
    private void deliverMessage(String recipientId, Message msg) {
        ChatUser recipient = users.get(recipientId);
        if (recipient == null) return;

        if (recipient.status == UserStatus.ONLINE || recipient.status == UserStatus.TYPING) {
            msg.status = MessageStatus.DELIVERED;
            System.out.printf("    ✓✓ Delivered to %s%n", recipient.name);
        } else {
            deliveryQueues.get(recipientId).offer(msg);
            System.out.printf("    → Queued for %s (offline)%n", recipient.name);
        }
    }

    /**
     * READ RECEIPT — Mark messages as read up to sequence number
     *
     * INTERVIEW: Read receipts use watermark approach:
     * "I've read all messages up to sequence N in this room"
     * More efficient than per-message read status.
     */
    public void markAsRead(String userId, String roomId) {
        ChatRoom room = rooms.get(roomId);
        ChatUser user = users.get(userId);
        if (room == null || user == null) return;

        user.lastReadSeq.put(roomId, room.sequenceCounter);
        // Update message status for messages sent to this user
        for (Message msg : room.messages) {
            if (!msg.senderId.equals(userId) && msg.status != MessageStatus.READ) {
                msg.status = MessageStatus.READ;
            }
        }
        System.out.printf("  [READ] %s read all messages in %s%n",
            user.name, room.isDirect ? "DM" : room.name);
    }

    /**
     * TYPING INDICATOR — Show who's typing
     * INTERVIEW: Ephemeral state, not persisted.
     * Client sends "typing" event, server broadcasts to room.
     * Auto-expires after ~3 seconds of no activity.
     */
    public void startTyping(String userId, String roomId) {
        typingIndicators.computeIfAbsent(roomId, k -> ConcurrentHashMap.newKeySet())
            .add(userId);
        ChatUser user = users.get(userId);
        if (user != null) {
            user.status = UserStatus.TYPING;
            System.out.printf("  [TYPING] %s is typing in %s...%n", user.name, rooms.get(roomId).name);
        }
    }

    /** Get unread count for a user in a room */
    public int getUnreadCount(String userId, String roomId) {
        ChatRoom room = rooms.get(roomId);
        ChatUser user = users.get(userId);
        if (room == null || user == null) return 0;

        long lastRead = user.lastReadSeq.getOrDefault(roomId, 0L);
        int unread = 0;
        for (Message msg : room.messages) {
            if (msg.sequenceNum > lastRead && !msg.senderId.equals(userId)) unread++;
        }
        return unread;
    }

    /**
     * DELIVER PENDING — When user comes online
     * Flush their delivery queue.
     */
    public void deliverPending(String userId) {
        Queue<Message> pending = deliveryQueues.get(userId);
        if (pending == null || pending.isEmpty()) return;

        int count = pending.size();
        while (!pending.isEmpty()) {
            Message msg = pending.poll();
            msg.status = MessageStatus.DELIVERED;
        }
        System.out.printf("  [DELIVERED] %d pending messages to %s%n",
            count, users.get(userId).name);
    }

    // ==================== DISPLAY ====================

    public void showRoom(String roomId, int lastN) {
        ChatRoom room = rooms.get(roomId);
        if (room == null) return;

        System.out.printf("\n  ═══ %s ═══%n", room.isDirect ? "Direct Message" : room.name);
        System.out.printf("  Members: ");
        for (String mid : room.members) {
            ChatUser u = users.get(mid);
            System.out.printf("%s(%s) ", u.name, u.status == UserStatus.ONLINE ? "●" : "○");
        }
        System.out.println();

        // Show typing indicators
        Set<String> typingUsers = typingIndicators.getOrDefault(roomId, Collections.emptySet());
        if (!typingUsers.isEmpty()) {
            StringBuilder sb = new StringBuilder("  ");
            for (String uid : typingUsers) sb.append(users.get(uid).name).append(", ");
            sb.setLength(sb.length() - 2);
            sb.append(typingUsers.size() == 1 ? " is typing..." : " are typing...");
            System.out.println(sb);
        }

        System.out.println("  ─────────────────────────────────");
        int start = Math.max(0, room.messages.size() - lastN);
        for (int i = start; i < room.messages.size(); i++) {
            Message msg = room.messages.get(i);
            ChatUser sender = users.get(msg.senderId);
            String statusIcon = msg.status == MessageStatus.READ ? "✓✓" :
                               msg.status == MessageStatus.DELIVERED ? "✓✓" : "✓";
            System.out.printf("  [%s] %s: %s %s%n", formatTime(msg.timestamp),
                sender.name, msg.content, statusIcon);
        }
        System.out.println("  ─────────────────────────────────");
    }

    public void showUserRooms(String userId) {
        ChatUser user = users.get(userId);
        if (user == null) return;

        System.out.printf("\n  Conversations for %s:%n", user.name);
        for (String roomId : user.joinedRooms) {
            ChatRoom room = rooms.get(roomId);
            int unread = getUnreadCount(userId, roomId);
            String lastMsg = room.messages.isEmpty() ? "(no messages)" :
                room.messages.get(room.messages.size() - 1).content;
            if (lastMsg.length() > 30) lastMsg = lastMsg.substring(0, 30) + "...";

            String display = room.isDirect ? getDMPartnerName(userId, room) : room.name;
            System.out.printf("  %-20s │ %s %s%n", display, lastMsg,
                unread > 0 ? "(" + unread + " unread)" : "");
        }
    }

    private String getDMPartnerName(String userId, ChatRoom room) {
        for (String mid : room.members) {
            if (!mid.equals(userId)) return users.get(mid).name;
        }
        return "Unknown";
    }

    public void showOnlineUsers() {
        System.out.println("\n  Online Users:");
        for (ChatUser u : users.values()) {
            String indicator = u.status == UserStatus.ONLINE ? "● Online" :
                              u.status == UserStatus.TYPING ? "● Typing..." :
                              "○ Last seen " + formatTime(u.lastSeen);
            System.out.printf("  %-15s %s%n", u.name, indicator);
        }
    }

    private String formatTime(long timestamp) {
        return new java.text.SimpleDateFormat("HH:mm:ss").format(new Date(timestamp));
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== Real-Time Chat System =====\n");

        RealTimeChatSystem chat = new RealTimeChatSystem();

        // Register users
        chat.registerUser("alice", "Alice");
        chat.registerUser("bob", "Bob");
        chat.registerUser("charlie", "Charlie");
        chat.registerUser("diana", "Diana");

        // Create group room
        String devRoom = chat.createRoom("Dev Team", "alice", "bob", "charlie", "diana");

        // Create DM
        String dm = chat.getOrCreateDM("alice", "bob");

        // Simulate conversation
        System.out.println("\n--- Group Chat ---");
        chat.sendMessage("alice", devRoom, "Hey team! Sprint review at 3pm today");
        chat.sendMessage("bob", devRoom, "Got it!");
        chat.startTyping("charlie", devRoom);
        chat.sendMessage("charlie", devRoom, "I'll prepare the demo");
        chat.sendMessage("diana", devRoom, "Can we push it to 3:30? I have a conflict");
        chat.sendMessage("alice", devRoom, "Sure, 3:30 works!");

        // DM conversation
        System.out.println("\n--- Direct Message ---");
        chat.sendMessage("alice", dm, "Hey Bob, can you review my PR?");
        chat.sendMessage("bob", dm, "Sure, sending comments now");
        chat.sendMessage("alice", dm, "Thanks!");

        // Read receipts
        chat.markAsRead("bob", devRoom);
        chat.markAsRead("bob", dm);

        // Show rooms
        chat.showRoom(devRoom, 10);
        chat.showRoom(dm, 10);

        // Offline user scenario
        System.out.println("\n--- Offline Delivery ---");
        chat.setStatus("diana", UserStatus.OFFLINE);
        chat.sendMessage("alice", devRoom, "Diana, don't forget the deployment");
        chat.setStatus("diana", UserStatus.ONLINE);
        chat.deliverPending("diana");

        // User's room list
        chat.showUserRooms("alice");
        chat.showOnlineUsers();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Send msg  2. View room  3. My rooms  4. Status  5. Online users  6. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Your user ID: "); String uid = scanner.nextLine();
                    System.out.print("Room ID: "); String rid = scanner.nextLine();
                    System.out.print("Message: "); chat.sendMessage(uid, rid, scanner.nextLine()); break;
                case 2:
                    System.out.print("Room ID: "); chat.showRoom(scanner.nextLine(), 20); break;
                case 3:
                    System.out.print("User ID: "); chat.showUserRooms(scanner.nextLine()); break;
                case 4:
                    System.out.print("User ID: "); String sid = scanner.nextLine();
                    System.out.print("Status (ONLINE/OFFLINE/AWAY): ");
                    chat.setStatus(sid, UserStatus.valueOf(scanner.nextLine().toUpperCase())); break;
                case 5: chat.showOnlineUsers(); break;
                case 6: running = false; break;
            }
        }
        scanner.close();
    }
}
