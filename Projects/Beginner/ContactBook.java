import java.util.Scanner;

/**
 * ============================================================
 * CONTACT BOOK USING LINKED LIST
 * ============================================================
 * 
 * CONCEPT: A singly linked list where each node holds contact info
 * and a pointer to the next node. Unlike arrays, linked lists
 * allow O(1) insertion/deletion at head without shifting elements.
 * 
 * KEY INTERVIEW TOPICS:
 * - Singly Linked List implementation from scratch
 * - Node structure (data + next pointer)
 * - Head pointer management
 * - Traversal, insertion, deletion patterns
 * 
 * TIME COMPLEXITIES:
 *   Add contact (head)  → O(1)
 *   Add contact (tail)  → O(n) — must traverse to end
 *   Search by name      → O(n)
 *   Delete by name      → O(n)
 *   Display all          → O(n)
 * 
 * SPACE COMPLEXITY: O(n) — each node uses extra space for pointer
 * 
 * ARRAY vs LINKED LIST (Common Interview Question):
 * | Feature          | Array         | Linked List    |
 * |------------------|---------------|----------------|
 * | Access by index  | O(1)          | O(n)           |
 * | Insert at head   | O(n) shift    | O(1)           |
 * | Insert at tail   | O(1) if space | O(n) or O(1)*  |
 * | Delete           | O(n) shift    | O(1) if ref    |
 * | Memory           | Contiguous    | Scattered      |
 * | Cache friendly    | Yes           | No             |
 * (* O(1) with tail pointer)
 * ============================================================
 */
public class ContactBook {

    /**
     * NODE CLASS — The building block of a linked list.
     * INTERVIEW: Always be ready to write this from scratch.
     * Each node stores data and a reference to the next node.
     */
    static class ContactNode {
        String name;
        String phone;
        String email;
        ContactNode next; // Pointer to next node (null if last node)

        ContactNode(String name, String phone, String email) {
            this.name = name;
            this.phone = phone;
            this.email = email;
            this.next = null; // New nodes point to nothing initially
        }
    }

    // Head pointer — entry point to the linked list
    // INTERVIEW: If head is null, the list is empty.
    static ContactNode head = null;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n===== Contact Book (Linked List) =====");
            System.out.println("1. Add Contact");
            System.out.println("2. Display All Contacts");
            System.out.println("3. Search Contact");
            System.out.println("4. Delete Contact");
            System.out.println("5. Count Contacts");
            System.out.println("6. Exit");
            System.out.print("Choose option: ");

            int choice = scanner.nextInt();
            scanner.nextLine(); // consume newline

            switch (choice) {
                case 1: addContact(scanner); break;
                case 2: displayAll(); break;
                case 3: searchContact(scanner); break;
                case 4: deleteContact(scanner); break;
                case 5: System.out.println("Total contacts: " + countContacts()); break;
                case 6: running = false; break;
                default: System.out.println("Invalid option!");
            }
        }
        scanner.close();
    }

    /**
     * ADD CONTACT — Insert at the end of linked list: O(n)
     * INTERVIEW VARIATION: Insert at head is O(1):
     *   newNode.next = head;
     *   head = newNode;
     */
    static void addContact(Scanner scanner) {
        System.out.print("Enter name: ");
        String name = scanner.nextLine();
        System.out.print("Enter phone: ");
        String phone = scanner.nextLine();
        System.out.print("Enter email: ");
        String email = scanner.nextLine();

        ContactNode newNode = new ContactNode(name, phone, email);

        // Case 1: List is empty — new node becomes head
        if (head == null) {
            head = newNode;
        } else {
            // Case 2: Traverse to the last node, then attach
            // INTERVIEW TIP: We need a temporary pointer to traverse.
            // Never move 'head' itself, or you'll lose the list!
            ContactNode current = head;
            while (current.next != null) { // Stop at the last node
                current = current.next;
            }
            current.next = newNode; // Link last node to new node
        }
        System.out.println("Contact added!");
    }

    /**
     * DISPLAY ALL — Traverse the entire list: O(n)
     * INTERVIEW PATTERN: This is the standard linked list traversal.
     * Start at head, visit each node, move to next until null.
     */
    static void displayAll() {
        if (head == null) {
            System.out.println("Contact book is empty.");
            return;
        }

        System.out.println("\n--- All Contacts ---");
        ContactNode current = head;
        int index = 1;
        while (current != null) {
            System.out.println(index + ". " + current.name + " | " + current.phone + " | " + current.email);
            current = current.next; // Move to next node
            index++;
        }
    }

    /**
     * SEARCH CONTACT — Linear search: O(n)
     * Must traverse from head since there's no random access in linked lists.
     */
    static void searchContact(Scanner scanner) {
        System.out.print("Enter name to search: ");
        String name = scanner.nextLine();

        ContactNode current = head;
        while (current != null) {
            if (current.name.equalsIgnoreCase(name)) {
                System.out.println("Found: " + current.name + " | " + current.phone + " | " + current.email);
                return;
            }
            current = current.next;
        }
        System.out.println("Contact not found!");
    }

    /**
     * DELETE CONTACT — O(n)
     * INTERVIEW KEY CONCEPT: Deletion requires handling 3 cases:
     * 1. Delete head node
     * 2. Delete middle node
     * 3. Delete tail node
     * For cases 2 & 3, we need the PREVIOUS node to relink.
     */
    static void deleteContact(Scanner scanner) {
        System.out.print("Enter name to delete: ");
        String name = scanner.nextLine();

        if (head == null) {
            System.out.println("Contact book is empty.");
            return;
        }

        // CASE 1: Deleting the head node
        if (head.name.equalsIgnoreCase(name)) {
            head = head.next; // Simply move head to next node
            System.out.println("Contact deleted!");
            return;
        }

        // CASE 2 & 3: Deleting a middle or tail node
        // We need TWO pointers: previous and current
        // INTERVIEW TIP: This two-pointer technique is very common!
        ContactNode prev = head;
        ContactNode current = head.next;

        while (current != null) {
            if (current.name.equalsIgnoreCase(name)) {
                // Bypass the current node: prev links to current's next
                prev.next = current.next;
                System.out.println("Contact deleted!");
                return;
            }
            prev = current;       // Move prev forward
            current = current.next; // Move current forward
        }
        System.out.println("Contact not found!");
    }

    /**
     * COUNT CONTACTS — O(n)
     * INTERVIEW: Can also be done recursively:
     *   int count(Node n) { return n == null ? 0 : 1 + count(n.next); }
     */
    static int countContacts() {
        int count = 0;
        ContactNode current = head;
        while (current != null) {
            count++;
            current = current.next;
        }
        return count;
    }
}
