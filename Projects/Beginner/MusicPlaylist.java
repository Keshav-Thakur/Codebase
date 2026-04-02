import java.util.Scanner;

/**
 * ============================================================
 * MUSIC PLAYLIST USING CIRCULAR LINKED LIST
 * ============================================================
 * 
 * CONCEPT: A Circular Linked List is like a singly linked list,
 * but the LAST node points back to the FIRST node instead of null.
 * This creates a loop — perfect for a music playlist that repeats!
 * 
 * STRUCTURE:
 *   [Song A] → [Song B] → [Song C] → [Song A] → ...
 *       ↑                                  |
 *       └──────────────────────────────────┘
 * 
 * KEY INTERVIEW TOPICS:
 * - Circular Linked List vs Singly Linked List
 * - Tail pointer optimization (tail.next = head)
 * - Traversal must check for return to head (infinite loop risk!)
 * - Use cases: round-robin scheduling, music players, turn-based games
 * 
 * WHY CIRCULAR? (Interview Question)
 * - No null checks needed during traversal
 * - Natural looping behavior
 * - Can start traversal from any node
 * - Efficiently represents cyclic structures
 * 
 * TIME COMPLEXITIES:
 *   Add song (at end)    → O(1) with tail pointer
 *   Remove song          → O(n)
 *   Next/Previous song   → O(1)
 * ============================================================
 */
public class MusicPlaylist {

    /**
     * NODE for Circular Linked List
     * Same as singly linked list node — the circular property
     * is in HOW we link the last node, not in the node structure.
     */
    static class SongNode {
        String title;
        String artist;
        SongNode next;

        SongNode(String title, String artist) {
            this.title = title;
            this.artist = artist;
            this.next = null;
        }
    }

    // We maintain both head AND tail for O(1) insertion at end
    // INTERVIEW: In a circular list, tail.next always equals head
    static SongNode head = null;
    static SongNode tail = null;
    static SongNode current = null; // Currently playing song
    static int size = 0;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        // Pre-load some songs for demonstration
        addSong("Bohemian Rhapsody", "Queen");
        addSong("Hotel California", "Eagles");
        addSong("Stairway to Heaven", "Led Zeppelin");
        addSong("Imagine", "John Lennon");

        System.out.println("===== Music Playlist (Circular Linked List) =====");
        System.out.println("Pre-loaded " + size + " songs!\n");

        while (running) {
            if (current != null) {
                System.out.println("\n♫ Now Playing: " + current.title + " by " + current.artist);
            }
            System.out.println("\n1. Next Song");
            System.out.println("2. Add Song");
            System.out.println("3. Remove Song");
            System.out.println("4. Display All Songs");
            System.out.println("5. Play From Beginning");
            System.out.println("6. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: nextSong(); break;
                case 2: addSongFromInput(scanner); break;
                case 3: removeSong(scanner); break;
                case 4: displayAll(); break;
                case 5: playFromBeginning(); break;
                case 6: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * ADD SONG — Insert at the end of circular list: O(1) with tail
     * 
     * INTERVIEW KEY CONCEPT:
     * - New node is placed after tail
     * - New node's next must point to head (maintaining circular link)
     * - Update tail to point to new node
     * 
     * WITHOUT tail pointer, adding to end would be O(n)
     * because we'd need to traverse to find the last node.
     */
    static void addSong(String title, String artist) {
        SongNode newNode = new SongNode(title, artist);

        if (head == null) {
            // First node: it points to itself (circular!)
            head = newNode;
            tail = newNode;
            newNode.next = head; // Points to itself — the circular link
            current = head;     // Start playing from first song
        } else {
            // Add after tail, maintain circular link
            tail.next = newNode;  // Current tail points to new node
            newNode.next = head;  // New node points back to head
            tail = newNode;       // Update tail to new node
        }
        size++;
    }

    static void addSongFromInput(Scanner scanner) {
        System.out.print("Enter song title: ");
        String title = scanner.nextLine();
        System.out.print("Enter artist: ");
        String artist = scanner.nextLine();
        addSong(title, artist);
        System.out.println("Added: " + title);
    }

    /**
     * NEXT SONG — O(1)
     * Simply move current to current.next.
     * Because it's circular, after the last song it automatically
     * goes back to the first song — no special handling needed!
     */
    static void nextSong() {
        if (current == null) {
            System.out.println("Playlist is empty!");
            return;
        }
        current = current.next;
        System.out.println("♫ Now Playing: " + current.title + " by " + current.artist);
    }

    /**
     * REMOVE SONG — O(n)
     * INTERVIEW TRICKY CASES:
     * 1. Removing the only song
     * 2. Removing head
     * 3. Removing tail
     * 4. Removing a middle node
     * 5. Removing the currently playing song
     * 
     * MUST update: head, tail, circular link, current pointer, size
     */
    static void removeSong(Scanner scanner) {
        if (head == null) {
            System.out.println("Playlist is empty!");
            return;
        }

        System.out.print("Enter song title to remove: ");
        String title = scanner.nextLine();

        // CASE 1: Only one song in the list
        if (size == 1) {
            if (head.title.equalsIgnoreCase(title)) {
                head = tail = current = null;
                size = 0;
                System.out.println("Removed. Playlist is now empty.");
            } else {
                System.out.println("Song not found!");
            }
            return;
        }

        // CASE 2: Removing head
        if (head.title.equalsIgnoreCase(title)) {
            if (current == head) current = head.next; // Move current if needed
            head = head.next;
            tail.next = head; // Maintain circular link!
            size--;
            System.out.println("Removed: " + title);
            return;
        }

        // CASE 3 & 4: Search for the node (need previous pointer)
        SongNode prev = head;
        SongNode curr = head.next;

        // INTERVIEW: Traverse but stop if we loop back to head!
        // This is the circular list traversal termination condition.
        while (curr != head) {
            if (curr.title.equalsIgnoreCase(title)) {
                if (curr == tail) {
                    tail = prev;  // Update tail if removing last node
                }
                if (curr == current) {
                    current = curr.next; // Update current if removing playing song
                }
                prev.next = curr.next; // Bypass the node
                size--;
                System.out.println("Removed: " + title);
                return;
            }
            prev = curr;
            curr = curr.next;
        }
        System.out.println("Song not found!");
    }

    /**
     * DISPLAY ALL — Traverse the circular list: O(n)
     * INTERVIEW WARNING: You MUST have a termination condition!
     * Without it, you'll loop forever. Use do-while or count-based.
     */
    static void displayAll() {
        if (head == null) {
            System.out.println("Playlist is empty!");
            return;
        }

        System.out.println("\n--- Playlist (" + size + " songs) ---");
        SongNode temp = head;

        // Use do-while because we start at head and want to
        // print head before checking if we've returned to it
        int index = 1;
        do {
            String marker = (temp == current) ? " ♫ (playing)" : "";
            System.out.println(index + ". " + temp.title + " - " + temp.artist + marker);
            temp = temp.next;
            index++;
        } while (temp != head); // Stop when we circle back to head

        System.out.println("(↻ loops back to: " + head.title + ")");
    }

    static void playFromBeginning() {
        if (head == null) {
            System.out.println("Playlist is empty!");
            return;
        }
        current = head;
        System.out.println("♫ Playing from beginning: " + current.title);
    }
}
