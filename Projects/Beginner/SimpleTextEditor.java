import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.Stack;

/**
 * ============================================================
 * SIMPLE TEXT EDITOR (UNDO/REDO)
 * ============================================================
 * 
 * CONCEPT: A more complete text editor simulation using the
 * Command Pattern with Stack-based undo/redo. Each edit operation
 * is stored as a "command" object that knows how to execute
 * and reverse itself.
 * 
 * DESIGN PATTERN: Command Pattern
 * - Each action (insert, delete, replace) is encapsulated as an object
 * - Commands are pushed to an undo stack
 * - Undo: pop command, call its reverse
 * - Redo: pop from redo stack, re-execute
 * 
 * KEY INTERVIEW TOPICS:
 * - Command Design Pattern (encapsulate actions as objects)
 * - Stack for state/history management
 * - String manipulation (StringBuilder)
 * - Object-oriented design
 * 
 * OPERATIONS:
 *   Insert text at position
 *   Delete text (range)
 *   Replace text
 *   Undo / Redo any operation
 * ============================================================
 */
public class SimpleTextEditor {

    /**
     * COMMAND INTERFACE — Each operation knows how to do and undo itself.
     * INTERVIEW: This is the Command Design Pattern!
     * It decouples the invoker (editor) from the receiver (text).
     */
    static abstract class EditCommand {
        abstract void execute(StringBuilder buffer);
        abstract void undo(StringBuilder buffer);
        abstract String describe();
    }

    /**
     * INSERT COMMAND — Inserts text at a position
     */
    static class InsertCommand extends EditCommand {
        int position;
        String text;

        InsertCommand(int position, String text) {
            this.position = position;
            this.text = text;
        }

        @Override
        void execute(StringBuilder buffer) {
            buffer.insert(position, text);
        }

        @Override
        void undo(StringBuilder buffer) {
            // Undo insert = delete the inserted text
            buffer.delete(position, position + text.length());
        }

        @Override
        String describe() {
            return "INSERT \"" + text + "\" at position " + position;
        }
    }

    /**
     * DELETE COMMAND — Deletes text from start to end position
     */
    static class DeleteCommand extends EditCommand {
        int start;
        int end;
        String deletedText; // Save what was deleted for undo

        DeleteCommand(int start, int end) {
            this.start = start;
            this.end = end;
        }

        @Override
        void execute(StringBuilder buffer) {
            // Save the text being deleted (needed for undo!)
            // INTERVIEW: This is why commands store state
            deletedText = buffer.substring(start, end);
            buffer.delete(start, end);
        }

        @Override
        void undo(StringBuilder buffer) {
            // Undo delete = re-insert the deleted text
            buffer.insert(start, deletedText);
        }

        @Override
        String describe() {
            return "DELETE from " + start + " to " + end + " (\"" + deletedText + "\")";
        }
    }

    /**
     * REPLACE COMMAND — Replaces text in a range with new text
     */
    static class ReplaceCommand extends EditCommand {
        int start;
        int end;
        String newText;
        String oldText; // Saved for undo

        ReplaceCommand(int start, int end, String newText) {
            this.start = start;
            this.end = end;
            this.newText = newText;
        }

        @Override
        void execute(StringBuilder buffer) {
            oldText = buffer.substring(start, end);
            buffer.replace(start, end, newText);
        }

        @Override
        void undo(StringBuilder buffer) {
            buffer.replace(start, start + newText.length(), oldText);
        }

        @Override
        String describe() {
            return "REPLACE \"" + oldText + "\" with \"" + newText + "\"";
        }
    }

    // The text buffer — StringBuilder is mutable and efficient for edits
    // INTERVIEW: StringBuilder vs String:
    // String is immutable → each modification creates new object
    // StringBuilder is mutable → modifies in place, much faster for edits
    static StringBuilder textBuffer = new StringBuilder();

    // Undo/Redo stacks store Command objects
    static Stack<EditCommand> undoStack = new Stack<>();
    static Stack<EditCommand> redoStack = new Stack<>();

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("===== Simple Text Editor =====");
        System.out.println("Commands: insert, delete, replace, undo, redo, view, history, exit\n");

        boolean running = true;
        while (running) {
            displayBuffer();
            System.out.print("\nCommand: ");
            String command = scanner.nextLine().trim().toLowerCase();

            switch (command) {
                case "insert": case "i":
                    handleInsert(scanner);
                    break;
                case "delete": case "d":
                    handleDelete(scanner);
                    break;
                case "replace": case "r":
                    handleReplace(scanner);
                    break;
                case "undo": case "u":
                    handleUndo();
                    break;
                case "redo":
                    handleRedo();
                    break;
                case "view": case "v":
                    displayDetailed();
                    break;
                case "history": case "h":
                    showHistory();
                    break;
                case "exit": case "q":
                    running = false;
                    break;
                default:
                    System.out.println("Unknown command. Try: insert, delete, replace, undo, redo, view, history, exit");
            }
        }
        scanner.close();
    }

    /**
     * EXECUTE COMMAND — Run command and add to undo stack
     * INTERVIEW: This is the core of the Command Pattern.
     * All operations go through this method for consistent undo/redo.
     */
    static void executeCommand(EditCommand command) {
        command.execute(textBuffer);
        undoStack.push(command);
        redoStack.clear(); // New action invalidates redo history
        System.out.println("Executed: " + command.describe());
    }

    static void handleInsert(Scanner scanner) {
        System.out.println("Current length: " + textBuffer.length());
        System.out.print("Position (0 to " + textBuffer.length() + "): ");
        int pos = Integer.parseInt(scanner.nextLine().trim());

        if (pos < 0 || pos > textBuffer.length()) {
            System.out.println("Invalid position!");
            return;
        }

        System.out.print("Text to insert: ");
        String text = scanner.nextLine();

        executeCommand(new InsertCommand(pos, text));
    }

    static void handleDelete(Scanner scanner) {
        if (textBuffer.length() == 0) {
            System.out.println("Buffer is empty!");
            return;
        }

        System.out.print("Start position: ");
        int start = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("End position: ");
        int end = Integer.parseInt(scanner.nextLine().trim());

        if (start < 0 || end > textBuffer.length() || start >= end) {
            System.out.println("Invalid range!");
            return;
        }

        executeCommand(new DeleteCommand(start, end));
    }

    static void handleReplace(Scanner scanner) {
        if (textBuffer.length() == 0) {
            System.out.println("Buffer is empty!");
            return;
        }

        System.out.print("Start position: ");
        int start = Integer.parseInt(scanner.nextLine().trim());
        System.out.print("End position: ");
        int end = Integer.parseInt(scanner.nextLine().trim());

        if (start < 0 || end > textBuffer.length() || start >= end) {
            System.out.println("Invalid range!");
            return;
        }

        System.out.print("Replacement text: ");
        String newText = scanner.nextLine();

        executeCommand(new ReplaceCommand(start, end, newText));
    }

    /**
     * UNDO — Pop from undo stack, call command's undo method
     * INTERVIEW: The command object knows how to undo itself!
     * This is the beauty of the Command Pattern.
     */
    static void handleUndo() {
        if (undoStack.isEmpty()) {
            System.out.println("Nothing to undo!");
            return;
        }

        EditCommand command = undoStack.pop();
        command.undo(textBuffer);
        redoStack.push(command);
        System.out.println("Undone: " + command.describe());
    }

    /**
     * REDO — Pop from redo stack, re-execute
     */
    static void handleRedo() {
        if (redoStack.isEmpty()) {
            System.out.println("Nothing to redo!");
            return;
        }

        EditCommand command = redoStack.pop();
        command.execute(textBuffer);
        undoStack.push(command);
        System.out.println("Redone: " + command.describe());
    }

    static void displayBuffer() {
        System.out.println("\nBuffer: \"" + textBuffer.toString() + "\"");
    }

    /**
     * DETAILED VIEW — Show text with position indices
     * Helpful for knowing where to insert/delete.
     */
    static void displayDetailed() {
        System.out.println("\n--- Buffer Details ---");
        System.out.println("Content: \"" + textBuffer.toString() + "\"");
        System.out.println("Length: " + textBuffer.length());

        if (textBuffer.length() > 0) {
            // Show character positions
            System.out.print("Indices: ");
            for (int i = 0; i < textBuffer.length(); i++) {
                System.out.printf("%-3d", i);
            }
            System.out.print("\nChars:   ");
            for (int i = 0; i < textBuffer.length(); i++) {
                System.out.printf("%-3c", textBuffer.charAt(i));
            }
            System.out.println();
        }
    }

    /**
     * SHOW HISTORY — Display all commands in undo/redo stacks
     */
    static void showHistory() {
        System.out.println("\n--- Edit History ---");
        System.out.println("Undo Stack (" + undoStack.size() + " commands):");
        if (undoStack.isEmpty()) {
            System.out.println("  (empty)");
        } else {
            List<EditCommand> commands = new ArrayList<>(undoStack);
            for (int i = commands.size() - 1; i >= 0; i--) {
                System.out.println("  " + (commands.size() - i) + ". " + commands.get(i).describe());
            }
        }

        System.out.println("Redo Stack (" + redoStack.size() + " commands):");
        if (redoStack.isEmpty()) {
            System.out.println("  (empty)");
        } else {
            List<EditCommand> commands = new ArrayList<>(redoStack);
            for (int i = commands.size() - 1; i >= 0; i--) {
                System.out.println("  " + (commands.size() - i) + ". " + commands.get(i).describe());
            }
        }
    }
}
