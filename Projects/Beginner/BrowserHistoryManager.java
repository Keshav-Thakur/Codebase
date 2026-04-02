import java.util.Scanner;
import java.util.Stack;

/**
 * ============================================================
 * BROWSER HISTORY MANAGER
 * ============================================================
 * 
 * CONCEPT: Uses two stacks to simulate browser back/forward navigation.
 * This is the same two-stack pattern as undo/redo but applied to URLs.
 * 
 * HOW IT WORKS:
 * - backStack: stores pages visited before current page
 * - forwardStack: stores pages we navigated back from
 * - currentPage: the page currently being viewed
 * 
 * NAVIGATION:
 *   Visit new page → push current to backStack, clear forwardStack
 *   Go back       → push current to forwardStack, pop from backStack
 *   Go forward    → push current to backStack, pop from forwardStack
 * 
 * KEY INTERVIEW TOPICS:
 * - Two-stack pattern (used in browsers, text editors, etc.)
 * - Java's built-in Stack class (extends Vector)
 * - When to clear the forward stack
 * 
 * INTERVIEW NOTE ON JAVA'S STACK:
 * - Stack<E> is synchronized (thread-safe but slower)
 * - In practice, Deque<E> (ArrayDeque) is preferred:
 *     Deque<String> stack = new ArrayDeque<>();
 *     stack.push(), stack.pop(), stack.peek()
 * ============================================================
 */
public class BrowserHistoryManager {

    // Using Java's built-in Stack class here
    // INTERVIEW: Know that ArrayDeque is preferred for production code
    static Stack<String> backStack = new Stack<>();
    static Stack<String> forwardStack = new Stack<>();
    static String currentPage = "about:blank"; // Starting page

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("===== Browser History Manager =====");
        System.out.println("Starting page: " + currentPage + "\n");

        while (running) {
            System.out.println("\nCurrent Page: [ " + currentPage + " ]");
            System.out.println("1. Visit New Page");
            System.out.println("2. Go Back");
            System.out.println("3. Go Forward");
            System.out.println("4. View History");
            System.out.println("5. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: visitPage(scanner); break;
                case 2: goBack(); break;
                case 3: goForward(); break;
                case 4: viewHistory(); break;
                case 5: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * VISIT NEW PAGE
     * INTERVIEW WALKTHROUGH:
     * 1. Save current page to backStack (we can go back to it)
     * 2. Set new page as current
     * 3. Clear forward stack (new navigation branch)
     * 
     * Why clear forward? Imagine you're at page C, go back to A,
     * then visit D. The sequence C→D doesn't make sense for forward.
     */
    static void visitPage(Scanner scanner) {
        System.out.print("Enter URL: ");
        String url = scanner.nextLine();

        // Save current page to back history
        backStack.push(currentPage);

        // Navigate to new page
        currentPage = url;

        // Clear forward history — new navigation invalidates it
        forwardStack.clear();

        System.out.println("Navigated to: " + url);
    }

    /**
     * GO BACK — Pop from backStack, push current to forwardStack
     * INTERVIEW: Check if backStack is empty first!
     * This mirrors the browser's back button behavior.
     */
    static void goBack() {
        if (backStack.isEmpty()) {
            System.out.println("Cannot go back! No previous pages.");
            return;
        }

        // Save current page so we can go forward to it
        forwardStack.push(currentPage);

        // Go back to previous page
        currentPage = backStack.pop();

        System.out.println("Went back to: " + currentPage);
    }

    /**
     * GO FORWARD — Pop from forwardStack, push current to backStack
     */
    static void goForward() {
        if (forwardStack.isEmpty()) {
            System.out.println("Cannot go forward! No forward pages.");
            return;
        }

        // Save current page to back history
        backStack.push(currentPage);

        // Go forward
        currentPage = forwardStack.pop();

        System.out.println("Went forward to: " + currentPage);
    }

    /**
     * VIEW HISTORY — Display both stacks and current page
     * Gives a visual representation of the navigation state.
     */
    static void viewHistory() {
        System.out.println("\n--- Navigation State ---");

        // Back history (bottom to top = oldest to newest)
        System.out.println("Back Stack (oldest → newest):");
        if (backStack.isEmpty()) {
            System.out.println("  (empty)");
        } else {
            for (int i = 0; i < backStack.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + backStack.get(i));
            }
        }

        System.out.println("\n▶ Current: " + currentPage);

        // Forward history
        System.out.println("\nForward Stack (next → furthest):");
        if (forwardStack.isEmpty()) {
            System.out.println("  (empty)");
        } else {
            for (int i = forwardStack.size() - 1; i >= 0; i--) {
                System.out.println("  " + (forwardStack.size() - i) + ". " + forwardStack.get(i));
            }
        }
    }
}
