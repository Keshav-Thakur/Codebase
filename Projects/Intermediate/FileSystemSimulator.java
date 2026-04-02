import java.util.*;

/**
 * ============================================================
 * FILE SYSTEM SIMULATOR (In-Memory)
 * ============================================================
 *
 * CONCEPT: Simulates a hierarchical file system using a tree
 * structure (N-ary tree). Each node is either a directory or
 * a file. Supports mkdir, touch, ls, cd, pwd, rm, find, du.
 *
 * KEY INTERVIEW TOPICS:
 * - N-ary tree (each directory has N children)
 * - Tree traversal (DFS for find, du calculations)
 * - Path parsing and resolution (absolute vs relative)
 * - Design patterns: Composite pattern (File/Dir same interface)
 *
 * COMPLEXITY:
 * - mkdir/touch: O(path length) to traverse + O(1) to create
 * - ls:          O(children count)
 * - find:        O(total nodes) — DFS over entire subtree
 * - du:          O(total nodes) — sum sizes recursively
 *
 * INTERVIEW QUESTION: "Design an in-memory file system"
 * (LeetCode #588 — Design In-Memory File System)
 * ============================================================
 */
public class FileSystemSimulator {

    /**
     * FSNODE — Represents both files and directories
     * INTERVIEW: Composite pattern — treat files and dirs uniformly
     * through a common interface. The 'isDirectory' flag determines
     * behavior. Children stored in TreeMap for alphabetical order.
     */
    static class FSNode {
        String name;
        boolean isDirectory;
        int fileSize;                             // bytes (only for files)
        String content;                           // file content
        TreeMap<String, FSNode> children;          // sorted children (dirs only)
        FSNode parent;

        // Directory constructor
        FSNode(String name, FSNode parent) {
            this.name = name;
            this.isDirectory = true;
            this.children = new TreeMap<>();
            this.parent = parent;
        }

        // File constructor
        FSNode(String name, FSNode parent, String content) {
            this.name = name;
            this.isDirectory = false;
            this.content = content;
            this.fileSize = content.length();
            this.parent = parent;
        }
    }

    private FSNode root;
    private FSNode currentDir;

    public FileSystemSimulator() {
        root = new FSNode("/", null);
        root.parent = root; // Root's parent is itself
        currentDir = root;
    }

    // ==================== PATH RESOLUTION ====================

    /**
     * RESOLVE PATH — Handle absolute (/a/b) and relative (a/b) paths
     * INTERVIEW: Path resolution is a common system design question.
     * Key: handle ".", "..", absolute vs relative, trailing slashes.
     */
    private FSNode resolvePath(String path) {
        if (path == null || path.isEmpty()) return currentDir;

        // Absolute path starts from root, relative from currentDir
        FSNode node = path.startsWith("/") ? root : currentDir;
        String[] parts = path.split("/");

        for (String part : parts) {
            if (part.isEmpty() || part.equals(".")) continue;  // Skip empty and "."
            if (part.equals("..")) {
                node = node.parent;  // Go up to parent
                continue;
            }
            if (!node.isDirectory || !node.children.containsKey(part)) {
                return null; // Path not found
            }
            node = node.children.get(part);
        }
        return node;
    }

    /**
     * GET FULL PATH — Walk up parent pointers to build path string
     * INTERVIEW: Building path from leaf to root = stack usage
     */
    private String getFullPath(FSNode node) {
        if (node == root) return "/";
        Deque<String> stack = new ArrayDeque<>();
        while (node != root) {
            stack.push(node.name);
            node = node.parent;
        }
        StringBuilder sb = new StringBuilder();
        while (!stack.isEmpty()) {
            sb.append("/").append(stack.pop());
        }
        return sb.toString();
    }

    // ==================== COMMANDS ====================

    /** PWD — Print Working Directory */
    public String pwd() {
        return getFullPath(currentDir);
    }

    /** CD — Change Directory */
    public void cd(String path) {
        FSNode target = resolvePath(path);
        if (target == null || !target.isDirectory) {
            System.out.println("cd: no such directory: " + path);
            return;
        }
        currentDir = target;
    }

    /**
     * MKDIR -p — Create directory (and parents if needed)
     * INTERVIEW: Recursive directory creation like "mkdir -p"
     */
    public void mkdir(String path) {
        FSNode node = path.startsWith("/") ? root : currentDir;
        String[] parts = path.split("/");

        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!node.children.containsKey(part)) {
                // Create new directory
                FSNode newDir = new FSNode(part, node);
                node.children.put(part, newDir);
            }
            node = node.children.get(part);
            if (!node.isDirectory) {
                System.out.println("mkdir: '" + part + "' is a file, not a directory"); return;
            }
        }
        System.out.println("Created directory: " + path);
    }

    /** TOUCH — Create a file with optional content */
    public void touch(String name, String content) {
        if (currentDir.children.containsKey(name)) {
            FSNode existing = currentDir.children.get(name);
            if (!existing.isDirectory) {
                existing.content = content;
                existing.fileSize = content.length();
                System.out.println("Updated: " + name);
            } else {
                System.out.println("touch: '" + name + "' is a directory");
            }
            return;
        }
        FSNode file = new FSNode(name, currentDir, content);
        currentDir.children.put(name, file);
        System.out.println("Created file: " + name + " (" + content.length() + " bytes)");
    }

    /**
     * LS — List directory contents
     * Shows [DIR] for directories and size for files
     */
    public void ls(String path) {
        FSNode target = (path == null) ? currentDir : resolvePath(path);
        if (target == null) { System.out.println("ls: not found: " + path); return; }

        if (!target.isDirectory) {
            System.out.println(target.name + " (" + target.fileSize + " bytes)");
            return;
        }

        System.out.println("\n  Directory: " + getFullPath(target));
        System.out.println("  " + "-".repeat(40));
        if (target.children.isEmpty()) {
            System.out.println("  (empty)");
        }
        for (Map.Entry<String, FSNode> e : target.children.entrySet()) {
            FSNode child = e.getValue();
            if (child.isDirectory) {
                System.out.printf("  [DIR]  %s/%n", child.name);
            } else {
                System.out.printf("  [FILE] %-20s  %d bytes%n", child.name, child.fileSize);
            }
        }
    }

    /** CAT — Display file contents */
    public void cat(String name) {
        FSNode target = resolvePath(name);
        if (target == null) { System.out.println("cat: file not found: " + name); return; }
        if (target.isDirectory) { System.out.println("cat: is a directory"); return; }
        System.out.println(target.content);
    }

    /**
     * RM — Remove file or directory (recursive for dirs)
     * INTERVIEW: Recursive deletion = post-order traversal
     */
    public void rm(String name) {
        FSNode target = resolvePath(name);
        if (target == null) { System.out.println("rm: not found: " + name); return; }
        if (target == root) { System.out.println("rm: cannot remove root"); return; }

        target.parent.children.remove(target.name);
        System.out.println("Removed: " + name);
    }

    /**
     * FIND — Search for files/dirs by name pattern
     * INTERVIEW: DFS traversal of the tree, collecting matches
     */
    public void find(String pattern) {
        System.out.println("\nSearching for '*" + pattern + "*':");
        List<String> results = new ArrayList<>();
        findDFS(root, pattern.toLowerCase(), results);
        if (results.isEmpty()) System.out.println("  No matches found.");
        for (String r : results) System.out.println("  " + r);
    }

    private void findDFS(FSNode node, String pattern, List<String> results) {
        if (node.name.toLowerCase().contains(pattern)) {
            results.add(getFullPath(node) + (node.isDirectory ? "/" : ""));
        }
        if (node.isDirectory) {
            for (FSNode child : node.children.values()) {
                findDFS(child, pattern, results);
            }
        }
    }

    /**
     * DU — Disk Usage (total size of directory subtree)
     * INTERVIEW: Recursive size calculation = post-order traversal
     * Time: O(n) where n = total nodes in subtree
     */
    public int du(String path) {
        FSNode target = path == null ? currentDir : resolvePath(path);
        if (target == null) return 0;
        int size = duHelper(target);
        System.out.println("Total size of " + getFullPath(target) + ": " + size + " bytes");
        return size;
    }

    private int duHelper(FSNode node) {
        if (!node.isDirectory) return node.fileSize;
        int total = 0;
        for (FSNode child : node.children.values()) {
            total += duHelper(child);
        }
        return total;
    }

    /**
     * TREE — Display directory tree visually
     * INTERVIEW: Pre-order traversal with indentation
     */
    public void tree() {
        System.out.println("\n" + getFullPath(currentDir));
        treePrint(currentDir, "", true);
    }

    private void treePrint(FSNode node, String prefix, boolean isLast) {
        List<FSNode> childList = new ArrayList<>(node.children.values());
        for (int i = 0; i < childList.size(); i++) {
            FSNode child = childList.get(i);
            boolean last = (i == childList.size() - 1);
            String connector = last ? "└── " : "├── ";
            String display = child.isDirectory ? child.name + "/" : child.name;
            System.out.println(prefix + connector + display);
            if (child.isDirectory) {
                treePrint(child, prefix + (last ? "    " : "│   "), last);
            }
        }
    }

    // ==================== MAIN DEMO ====================

    public static void main(String[] args) {
        System.out.println("===== File System Simulator =====\n");

        FileSystemSimulator fs = new FileSystemSimulator();

        // Build a directory structure
        fs.mkdir("/home");
        fs.mkdir("/home/user");
        fs.mkdir("/home/user/documents");
        fs.mkdir("/home/user/photos");
        fs.mkdir("/etc");
        fs.mkdir("/var/log");

        // Create files
        fs.cd("/home/user/documents");
        fs.touch("readme.txt", "Welcome to the file system simulator!");
        fs.touch("notes.md", "# Interview Notes\n- LRU Cache\n- System Design");
        fs.touch("code.java", "public class Main { public static void main(String[] args) {} }");

        fs.cd("/home/user/photos");
        fs.touch("vacation.jpg", "BINARY_IMAGE_DATA_PLACEHOLDER_2048_BYTES");
        fs.touch("profile.png", "BINARY_IMAGE_DATA_512");

        fs.cd("/var/log");
        fs.touch("system.log", "2024-01-01 Server started\n2024-01-02 Request received");

        // Demonstrate commands
        System.out.println("\n--- pwd ---");
        System.out.println(fs.pwd());

        fs.cd("/");
        fs.ls(null);

        System.out.println("\n--- Tree view from root ---");
        fs.cd("/");
        fs.tree();

        System.out.println("\n--- cat ---");
        fs.cd("/home/user/documents");
        fs.cat("readme.txt");

        System.out.println("\n--- find ---");
        fs.find(".txt");
        fs.find("log");

        System.out.println("\n--- du ---");
        fs.du("/home");
        fs.du("/");

        // Interactive mode
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        System.out.println("\n=== Interactive Mode ===");
        while (running) {
            System.out.print("\n" + fs.pwd() + " $ ");
            String line = scanner.nextLine().trim();
            String[] cmdParts = line.split("\\s+", 2);
            String cmd = cmdParts[0];
            String arg = cmdParts.length > 1 ? cmdParts[1] : null;

            switch (cmd) {
                case "pwd":    System.out.println(fs.pwd()); break;
                case "ls":     fs.ls(arg); break;
                case "cd":     if (arg != null) fs.cd(arg); break;
                case "mkdir":  if (arg != null) fs.mkdir(arg); break;
                case "touch":
                    if (arg != null) {
                        System.out.print("Content: ");
                        fs.touch(arg, scanner.nextLine());
                    }
                    break;
                case "cat":    if (arg != null) fs.cat(arg); break;
                case "rm":     if (arg != null) fs.rm(arg); break;
                case "find":   if (arg != null) fs.find(arg); break;
                case "tree":   fs.tree(); break;
                case "du":     fs.du(arg); break;
                case "exit": case "quit": running = false; break;
                default:       System.out.println("Unknown command: " + cmd);
            }
        }
        scanner.close();
    }
}
