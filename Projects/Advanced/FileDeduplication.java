import java.util.*;
import java.security.*;

/**
 * ============================================================
 * FILE DEDUPLICATION SYSTEM
 * ============================================================
 *
 * CONCEPT: Detects and eliminates duplicate files using content
 * hashing (SHA-256), chunk-based deduplication, and reference
 * counting. Used in backup systems, cloud storage, and CDNs.
 *
 * SYSTEM DESIGN INTERVIEW — "Design a File Deduplication System":
 * ┌──────────────────────────────────────────────────────────┐
 * │ Strategies:                                              │
 * │ 1. Whole-file dedup: hash entire file → O(1) lookup    │
 * │ 2. Fixed-size chunking: split into blocks → hash each  │
 * │ 3. Content-defined chunking: Rabin fingerprint boundaries│
 * │ 4. Delta encoding: store only differences between files │
 * └──────────────────────────────────────────────────────────┘
 *
 * DEDUP APPROACHES:
 * ┌──────────────────────┬──────────────────────────────────┐
 * │ Inline (hot path)    │ Dedup before writing. Saves I/O  │
 * │ Post-process (cold)  │ Dedup after writing. Less latency│
 * │ Source-side           │ Client computes hash, skips upload│
 * │ Target-side           │ Server detects duplicates        │
 * └──────────────────────┴──────────────────────────────────┘
 *
 * COMPLEXITY:
 * ┌────────────────────┬───────────────────────────────────┐
 * │ Store file          │ O(chunks) for chunking + hashing │
 * │ Dedup check         │ O(1) per chunk via hash lookup   │
 * │ Space saved         │ Typically 60-80% for backups     │
 * └────────────────────┴───────────────────────────────────┘
 * ============================================================
 */
public class FileDeduplication {

    // ==================== DATA MODELS ====================

    static class FileMetadata {
        String fileId, fileName, path;
        long size, createdAt;
        String wholeFileHash;
        List<String> chunkHashes;
        String ownerId;
        boolean isDuplicate;
        String duplicateOf; // Original file ID

        FileMetadata(String fileId, String fileName, String path, long size, String ownerId) {
            this.fileId = fileId; this.fileName = fileName; this.path = path;
            this.size = size; this.ownerId = ownerId;
            this.createdAt = System.currentTimeMillis();
            this.chunkHashes = new ArrayList<>();
        }
    }

    static class Chunk {
        String hash;
        byte[] data;
        int refCount; // How many files reference this chunk
        long size;

        Chunk(String hash, byte[] data) {
            this.hash = hash; this.data = data;
            this.refCount = 1; this.size = data.length;
        }
    }

    // ==================== STORAGE ====================

    /** File registry: fileId → metadata */
    private Map<String, FileMetadata> fileRegistry = new LinkedHashMap<>();

    /**
     * CHUNK STORE — Hash → chunk data
     *
     * INTERVIEW: This is the content-addressable store (CAS).
     * Key = SHA-256 hash of content.
     * If two files have identical content → same hash → stored once.
     *
     * Used by: Git (blob object store), Docker (layer dedup),
     * ZFS (block-level dedup), Dropbox
     */
    private Map<String, Chunk> chunkStore = new HashMap<>();

    /** Whole-file hash → file ID (for whole-file dedup) */
    private Map<String, String> hashToFileId = new HashMap<>();

    /** User storage accounting */
    private Map<String, long[]> userStorage = new HashMap<>(); // [logical, physical]

    private int fileCounter = 0;
    private long totalLogicalSize = 0;
    private long totalPhysicalSize = 0;
    private int chunkSize = 64; // Bytes per chunk (small for demo)

    // ==================== HASHING ====================

    /**
     * SHA-256 HASH — Cryptographic fingerprint of content
     *
     * INTERVIEW: Why SHA-256 over MD5?
     * - MD5: 128-bit, collision-prone, fast but insecure
     * - SHA-256: 256-bit, collision-resistant, industry standard
     * - SHA-1: Deprecated (Google found collision in 2017)
     *
     * Collision probability for SHA-256: ~1 in 2^128
     * Safe for dedup without secondary comparison.
     */
    private String computeHash(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(data);
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString().substring(0, 16); // Truncated for display
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    // ==================== FILE OPERATIONS ====================

    /**
     * STORE FILE — With deduplication
     *
     * INTERVIEW: Two-level dedup:
     * 1. Whole-file dedup: If exact file already exists → just add reference
     * 2. Chunk-level dedup: Split into chunks, dedup each chunk
     *
     * Step 1 catches exact duplicates (same file uploaded twice).
     * Step 2 catches partial duplicates (files with shared sections).
     */
    public FileMetadata storeFile(String fileName, String path, String content, String ownerId) {
        String fileId = "file-" + (++fileCounter);
        byte[] data = content.getBytes();
        long size = data.length;

        FileMetadata metadata = new FileMetadata(fileId, fileName, path, size, ownerId);
        totalLogicalSize += size;

        // Level 1: Whole-file dedup
        String wholeHash = computeHash(data);
        metadata.wholeFileHash = wholeHash;

        if (hashToFileId.containsKey(wholeHash)) {
            // Exact duplicate found!
            String originalId = hashToFileId.get(wholeHash);
            metadata.isDuplicate = true;
            metadata.duplicateOf = originalId;

            // Reference existing chunks (increment ref counts)
            FileMetadata original = fileRegistry.get(originalId);
            metadata.chunkHashes = new ArrayList<>(original.chunkHashes);
            for (String chunkHash : metadata.chunkHashes) {
                Chunk chunk = chunkStore.get(chunkHash);
                if (chunk != null) chunk.refCount++;
            }

            fileRegistry.put(fileId, metadata);
            updateUserStorage(ownerId, size, 0);
            System.out.printf("  [DEDUP] '%s' is exact duplicate of '%s' → 0 bytes stored%n",
                fileName, original.fileName);
            return metadata;
        }

        // Level 2: Chunk-level dedup
        int newChunks = 0, dedupedChunks = 0;
        long physicalAdded = 0;

        for (int offset = 0; offset < data.length; offset += chunkSize) {
            int end = Math.min(offset + chunkSize, data.length);
            byte[] chunkData = Arrays.copyOfRange(data, offset, end);
            String chunkHash = computeHash(chunkData);

            metadata.chunkHashes.add(chunkHash);

            if (chunkStore.containsKey(chunkHash)) {
                // Chunk already exists — just reference it
                chunkStore.get(chunkHash).refCount++;
                dedupedChunks++;
            } else {
                // New unique chunk — store it
                chunkStore.put(chunkHash, new Chunk(chunkHash, chunkData));
                newChunks++;
                physicalAdded += chunkData.length;
            }
        }

        totalPhysicalSize += physicalAdded;
        hashToFileId.put(wholeHash, fileId);
        fileRegistry.put(fileId, metadata);
        updateUserStorage(ownerId, size, physicalAdded);

        System.out.printf("  [STORE] '%s' (%d bytes) → %d chunks (%d new, %d deduped) → %d bytes stored%n",
            fileName, size, newChunks + dedupedChunks, newChunks, dedupedChunks, physicalAdded);
        return metadata;
    }

    /**
     * DELETE FILE — Decrement reference counts, free orphaned chunks
     *
     * INTERVIEW: Can't just delete data — other files may reference
     * the same chunks. Must decrement ref count and only free when 0.
     * This is like garbage collection with reference counting.
     */
    public void deleteFile(String fileId) {
        FileMetadata metadata = fileRegistry.get(fileId);
        if (metadata == null) return;

        long freedBytes = 0;
        for (String chunkHash : metadata.chunkHashes) {
            Chunk chunk = chunkStore.get(chunkHash);
            if (chunk != null) {
                chunk.refCount--;
                if (chunk.refCount <= 0) {
                    freedBytes += chunk.size;
                    totalPhysicalSize -= chunk.size;
                    chunkStore.remove(chunkHash);
                }
            }
        }

        totalLogicalSize -= metadata.size;
        updateUserStorage(metadata.ownerId, -metadata.size, -freedBytes);
        fileRegistry.remove(fileId);

        // Remove from hash map if this was the original
        if (!metadata.isDuplicate) {
            hashToFileId.remove(metadata.wholeFileHash);
        }

        System.out.printf("  [DELETE] '%s' removed. %d bytes freed from physical storage.%n",
            metadata.fileName, freedBytes);
    }

    /**
     * READ FILE — Reconstruct from chunks
     */
    public String readFile(String fileId) {
        FileMetadata metadata = fileRegistry.get(fileId);
        if (metadata == null) return null;

        StringBuilder content = new StringBuilder();
        for (String chunkHash : metadata.chunkHashes) {
            Chunk chunk = chunkStore.get(chunkHash);
            if (chunk != null) content.append(new String(chunk.data));
        }
        return content.toString();
    }

    /** Find duplicates of a file */
    public List<FileMetadata> findDuplicates(String fileId) {
        FileMetadata target = fileRegistry.get(fileId);
        if (target == null) return Collections.emptyList();

        List<FileMetadata> duplicates = new ArrayList<>();
        for (FileMetadata f : fileRegistry.values()) {
            if (!f.fileId.equals(fileId) && f.wholeFileHash.equals(target.wholeFileHash)) {
                duplicates.add(f);
            }
        }
        return duplicates;
    }

    private void updateUserStorage(String userId, long logicalDelta, long physicalDelta) {
        long[] storage = userStorage.computeIfAbsent(userId, k -> new long[2]);
        storage[0] += logicalDelta;
        storage[1] += physicalDelta;
    }

    // ==================== DISPLAY ====================

    public void showStats() {
        double dedupRatio = totalLogicalSize > 0 ?
            (1 - (double) totalPhysicalSize / totalLogicalSize) * 100 : 0;

        System.out.println("\n  ╔═══════════════════════════════════════════╗");
        System.out.println("  ║     File Deduplication Dashboard          ║");
        System.out.println("  ╠═══════════════════════════════════════════╣");
        System.out.printf("  ║  Files:           %-23d ║%n", fileRegistry.size());
        System.out.printf("  ║  Unique chunks:   %-23d ║%n", chunkStore.size());
        System.out.printf("  ║  Logical size:    %-20s B  ║%n", totalLogicalSize);
        System.out.printf("  ║  Physical size:   %-20s B  ║%n", totalPhysicalSize);
        System.out.printf("  ║  Space saved:     %-20s B  ║%n", totalLogicalSize - totalPhysicalSize);
        System.out.printf("  ║  Dedup ratio:     %-21.1f%%  ║%n", dedupRatio);
        System.out.println("  ╚═══════════════════════════════════════════╝");
    }

    public void showFiles() {
        System.out.println("\n  Files:");
        for (FileMetadata f : fileRegistry.values()) {
            String status = f.isDuplicate ? " [DUP of " + f.duplicateOf + "]" : "";
            System.out.printf("  %-10s %-25s %6d B  %d chunks  %s%s%n",
                f.fileId, f.fileName, f.size, f.chunkHashes.size(), f.path, status);
        }
    }

    public void showChunkDetails() {
        System.out.println("\n  Chunk Store:");
        for (Chunk c : chunkStore.values()) {
            System.out.printf("  [%s] %d B, ref_count=%d%n", c.hash, c.size, c.refCount);
        }
    }

    public void showUserStorage() {
        System.out.println("\n  User Storage:");
        for (var entry : userStorage.entrySet()) {
            long logical = entry.getValue()[0];
            long physical = entry.getValue()[1];
            double savings = logical > 0 ? (1 - (double)physical/logical) * 100 : 0;
            System.out.printf("  %-15s: logical=%dB  physical=%dB  savings=%.1f%%%n",
                entry.getKey(), logical, physical, savings);
        }
    }

    // ==================== MAIN ====================

    public static void main(String[] args) {
        System.out.println("===== File Deduplication System =====\n");

        FileDeduplication system = new FileDeduplication();

        // Store files with varying degrees of overlap
        System.out.println("--- Storing Files ---");

        String doc1 = "The quick brown fox jumps over the lazy dog. This is a common test sentence used in typing tests and font demonstrations.";
        String doc2 = "The quick brown fox jumps over the lazy dog. This is a common test sentence used in typing tests and font demonstrations."; // Exact duplicate
        String doc3 = "The quick brown fox jumps over the lazy cat. This is a different sentence with some shared content."; // Partial overlap
        String doc4 = "Lorem ipsum dolor sit amet, consectetur adipiscing elit. Completely unique content here."; // Unique
        String doc5 = "The quick brown fox jumps over the lazy dog. Extra content appended at the end of this file."; // Partial overlap

        system.storeFile("report_v1.txt", "/docs/", doc1, "alice");
        system.storeFile("report_v1_backup.txt", "/backup/", doc2, "alice"); // Should be full dedup
        system.storeFile("report_v2.txt", "/docs/", doc3, "alice"); // Partial dedup
        system.storeFile("readme.txt", "/project/", doc4, "bob"); // Unique
        system.storeFile("report_shared.txt", "/shared/", doc5, "bob"); // Partial dedup
        system.storeFile("report_copy.txt", "/temp/", doc1, "charlie"); // Another exact dupe

        // Display state
        system.showFiles();
        system.showStats();
        system.showUserStorage();

        // Read back a duplicated file
        System.out.println("\n--- Reading deduplicated file ---");
        String content = system.readFile("file-2");
        System.out.println("  file-2 content: " + (content != null ? content.substring(0, Math.min(50, content.length())) + "..." : "null"));

        // Find duplicates
        System.out.println("\n--- Finding duplicates of file-1 ---");
        for (FileMetadata f : system.findDuplicates("file-1")) {
            System.out.printf("  Duplicate: %s (%s)%n", f.fileName, f.fileId);
        }

        // Delete and observe chunk cleanup
        System.out.println("\n--- Deleting file-2 (duplicate) ---");
        system.deleteFile("file-2");
        system.showStats();

        System.out.println("\n--- Deleting file-1 (original) ---");
        system.deleteFile("file-1");
        system.showStats();

        // Interactive
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n1. Store file  2. List files  3. Stats  4. Read file  5. Delete  6. Chunks  7. Exit");
            System.out.print("Choose: ");
            int c = scanner.nextInt(); scanner.nextLine();
            switch (c) {
                case 1:
                    System.out.print("Filename: "); String fn = scanner.nextLine();
                    System.out.print("Content: "); String ct = scanner.nextLine();
                    System.out.print("Owner: "); String owner = scanner.nextLine();
                    system.storeFile(fn, "/user/" + owner + "/", ct, owner); break;
                case 2: system.showFiles(); break;
                case 3: system.showStats(); break;
                case 4: System.out.print("File ID: "); String fc = system.readFile(scanner.nextLine());
                    System.out.println("  Content: " + (fc != null ? fc : "Not found")); break;
                case 5: System.out.print("File ID: "); system.deleteFile(scanner.nextLine()); break;
                case 6: system.showChunkDetails(); break;
                case 7: running = false; break;
            }
        }
        scanner.close();
    }
}
