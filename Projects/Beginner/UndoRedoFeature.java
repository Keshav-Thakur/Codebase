import java.util.Scanner;

/**
 * ============================================================
 * UNDO/REDO FEATURE USING STACK
 * ============================================================
 * 
 * CONCEPT: Stacks follow LIFO (Last In, First Out) principle.
 * The most recent action is on top and gets undone first —
 * exactly how undo/redo works in text editors!
 * 
 * HOW IT WORKS:
 * - Two stacks: undoStack and redoStack
 * - When user performs an action → push to undoStack, clear redoStack
 * - When user undoes → pop from undoStack, push to redoStack
 * - When user redoes → pop from redoStack, push to undoStack
 * 
 * KEY INTERVIEW TOPICS:
 * - Stack implementation (array-based here)
 * - LIFO ordering and why it fits undo/redo
 * - Two-stack pattern (very common in interviews!)
 * - Stack overflow/underflow handling
 * 
 * TIME COMPLEXITIES:
 *   Perform action → O(1) push
 *   Undo           → O(1) pop + push
 *   Redo           → O(1) pop + push
 * 
 * SPACE COMPLEXITY: O(n) where n = number of actions stored
 * ============================================================
 */
public class UndoRedoFeature {

    /**
     * ARRAY-BASED STACK — Interview classic!
     * INTERVIEW: Be ready to implement a stack from scratch using arrays.
     * Key operations: push(), pop(), peek(), isEmpty(), isFull()
     */
    static class Stack {
        String[] data;
        int top;       // Index of the top element (-1 means empty)
        int capacity;

        Stack(int capacity) {
            this.capacity = capacity;
            this.data = new String[capacity];
            this.top = -1; // Stack starts empty
        }

        // PUSH — Add element on top: O(1)
        void push(String item) {
            if (isFull()) {
                System.out.println("Stack overflow! Cannot push: " + item);
                return;
            }
            data[++top] = item; // Increment top, then place item
        }

        // POP — Remove and return top element: O(1)
        // INTERVIEW: Always check for underflow before popping!
        String pop() {
            if (isEmpty()) {
                return null; // Stack underflow
            }
            return data[top--]; // Return item, then decrement top
        }

        // PEEK — View top element without removing: O(1)
        String peek() {
            if (isEmpty()) return null;
            return data[top];
        }

        boolean isEmpty() {
            return top == -1;
        }

        boolean isFull() {
            return top == capacity - 1;
        }

        // Clear all elements — O(1)
        // INTERVIEW NOTE: We don't need to null out elements;
        // just resetting top is enough since we track via index.
        void clear() {
            top = -1;
        }
    }

    static Stack undoStack = new Stack(100);
    static Stack redoStack = new Stack(100);
    static String currentText = "";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("===== Undo/Redo Text Feature =====");
        System.out.println("(Simulates undo/redo in a text editor)\n");

        while (running) {
            System.out.println("\nCurrent text: \"" + currentText + "\"");
            System.out.println("1. Type text (append)");
            System.out.println("2. Undo");
            System.out.println("3. Redo");
            System.out.println("4. Show Undo History");
            System.out.println("5. Exit");
            System.out.print("Choose: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1: typeText(scanner); break;
                case 2: undo(); break;
                case 3: redo(); break;
                case 4: showHistory(); break;
                case 5: running = false; break;
                default: System.out.println("Invalid!");
            }
        }
        scanner.close();
    }

    /**
     * TYPE TEXT — Perform a new action
     * INTERVIEW CONCEPT: When a new action is performed:
     * 1. Save current state to undoStack (so we can undo later)
     * 2. Apply the action
     * 3. Clear redoStack (redo history is invalidated by new action)
     */
    static void typeText(Scanner scanner) {
        System.out.print("Enter text to append: ");
        String input = scanner.nextLine();

        // Save current state before modification
        undoStack.push(currentText);

        // Apply the action
        currentText = currentText + input;

        // IMPORTANT: Clear redo stack!
        // INTERVIEW: Why? Because once you perform a new action after undoing,
        // the redo history no longer makes sense (it's a branching timeline).
        redoStack.clear();

        System.out.println("Text updated!");
    }

    /**
     * UNDO — Revert to previous state
     * INTERVIEW WALKTHROUGH:
     * 1. Pop previous state from undoStack
     * 2. Push CURRENT state to redoStack (so we can redo)
     * 3. Set current state to the popped state
     */
    static void undo() {
        if (undoStack.isEmpty()) {
            System.out.println("Nothing to undo!");
            return;
        }

        // Save current state to redo stack
        redoStack.push(currentText);

        // Restore previous state
        currentText = undoStack.pop();

        System.out.println("Undone! Text is now: \"" + currentText + "\"");
    }

    /**
     * REDO — Re-apply the undone action
     * INTERVIEW WALKTHROUGH:
     * 1. Pop from redoStack
     * 2. Push current state to undoStack
     * 3. Set current state to popped state
     */
    static void redo() {
        if (redoStack.isEmpty()) {
            System.out.println("Nothing to redo!");
            return;
        }

        // Save current state to undo stack
        undoStack.push(currentText);

        // Restore redo state
        currentText = redoStack.pop();

        System.out.println("Redone! Text is now: \"" + currentText + "\"");
    }

    /**
     * SHOW HISTORY — Display undo stack contents
     * Useful for understanding what states are saved.
     */
    static void showHistory() {
        if (undoStack.isEmpty()) {
            System.out.println("No undo history.");
            return;
        }
        System.out.println("\n--- Undo History (top = most recent) ---");
        for (int i = undoStack.top; i >= 0; i--) {
            System.out.println("  State " + (undoStack.top - i) + ": \"" + undoStack.data[i] + "\"");
        }
    }
}
