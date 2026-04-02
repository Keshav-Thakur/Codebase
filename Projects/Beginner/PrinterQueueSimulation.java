import java.util.Scanner;

/**
 * ============================================================
 * PRINTER QUEUE SIMULATION
 * ============================================================
 * 
 * CONCEPT: Queues follow FIFO (First In, First Out) principle.
 * Just like a real printer queue — first document submitted
 * gets printed first.
 * 
 * IMPLEMENTATION: Array-based circular queue
 * - 'front' points to the first element
 * - 'rear' points to the last element
 * - Uses modular arithmetic to wrap around: (index + 1) % capacity
 * 
 * KEY INTERVIEW TOPICS:
 * - Queue vs Stack (FIFO vs LIFO)
 * - Circular queue to avoid wasting space
 * - Enqueue (add to rear) and Dequeue (remove from front)
 * - Queue full/empty conditions
 * 
 * TIME COMPLEXITIES:
 *   Enqueue (add print job)      → O(1)
 *   Dequeue (process print job)  → O(1)
 *   Peek (view next job)         → O(1)
 * 
 * CIRCULAR QUEUE vs LINEAR QUEUE:
 * - Linear queue wastes space: after dequeue, front moves forward
 *   and that space is never reused.
 * - Circular queue wraps around using modulo, reusing freed space.
 * ============================================================
 */
public class PrinterQueueSimulation {

    static String[] jobNames;
    static int[] jobPages;
    static int front = -1;    // Points to front of queue
    static int rear = -1;     // Points to rear of queue
    static int capacity;
    static int size = 0;      // Current number of elements

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter printer queue capacity: ");
        capacity = scanner.nextInt();
        scanner.nextLine();

        jobNames = new String[capacity];
        jobPages = new int[capacity];

        boolean running = true;
        while (running) {
            System.out.println("\n===== Printer Queue =====");
            System.out.println("1. Add Print Job (Enqueue)");
            System.out.println("2. Process Next Job (Dequeue)");
            System.out.println("3. View Next Job (Peek)");
            System.out.println("4. Display All Jobs");
            System.out.println("5. Queue Status");
            System.out.println("6. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: enqueue(scanner); break;
                case 2: dequeue(); break;
                case 3: peek(); break;
                case 4: displayAll(); break;
                case 5: status(); break;
                case 6: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * ENQUEUE — Add job to the rear of queue: O(1)
     * INTERVIEW: In a circular queue, rear advances using modulo.
     * Formula: rear = (rear + 1) % capacity
     */
    static void enqueue(Scanner scanner) {
        // Check if queue is full
        if (size == capacity) {
            System.out.println("Queue is full! Cannot add more jobs.");
            return;
        }

        System.out.print("Enter document name: ");
        String name = scanner.nextLine();
        System.out.print("Enter number of pages: ");
        int pages = scanner.nextInt();
        scanner.nextLine();

        // CIRCULAR ADVANCEMENT — wraps around to index 0
        // INTERVIEW: This is the key formula for circular queues!
        rear = (rear + 1) % capacity;
        jobNames[rear] = name;
        jobPages[rear] = pages;

        // If queue was empty, set front to same position
        if (front == -1) {
            front = 0;
        }

        size++;
        System.out.println("Job added: " + name + " (" + pages + " pages)");
    }

    /**
     * DEQUEUE — Remove and process job from front: O(1)
     * INTERVIEW: front also advances circularly.
     * Don't forget to handle the case when queue becomes empty!
     */
    static void dequeue() {
        if (size == 0) {
            System.out.println("Queue is empty! No jobs to process.");
            return;
        }

        System.out.println("Processing: " + jobNames[front] + " (" + jobPages[front] + " pages)");
        System.out.println("Printing...");

        // Advance front circularly
        front = (front + 1) % capacity;
        size--;

        // If queue becomes empty, reset pointers
        // INTERVIEW: This reset is important for clean state management
        if (size == 0) {
            front = -1;
            rear = -1;
        }

        System.out.println("Job completed!");
    }

    /**
     * PEEK — View front element without removing: O(1)
     * INTERVIEW: peek() is a read-only operation.
     * Useful when you need to check what's next without consuming it.
     */
    static void peek() {
        if (size == 0) {
            System.out.println("Queue is empty!");
            return;
        }
        System.out.println("Next job: " + jobNames[front] + " (" + jobPages[front] + " pages)");
    }

    /**
     * DISPLAY ALL — Show all jobs in queue order: O(n)
     * INTERVIEW: Must traverse using circular indexing!
     * Start from front, advance with (i + 1) % capacity
     */
    static void displayAll() {
        if (size == 0) {
            System.out.println("Queue is empty!");
            return;
        }

        System.out.println("\n--- Print Queue (front → rear) ---");
        int index = front;
        for (int i = 0; i < size; i++) {
            System.out.println((i + 1) + ". " + jobNames[index] + " (" + jobPages[index] + " pages)");
            index = (index + 1) % capacity; // Circular traversal
        }
    }

    /**
     * STATUS — Display queue metadata
     */
    static void status() {
        System.out.println("Queue Size: " + size + "/" + capacity);
        System.out.println("Is Empty: " + (size == 0));
        System.out.println("Is Full: " + (size == capacity));
    }
}
