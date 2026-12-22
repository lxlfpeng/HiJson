package dev.lxlfpeng.hijson;

import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/** Each instance may only replace the snapshot that it read or wrote itself. */
final class SessionStore {
    final Path file;
    private byte[] revision;

    SessionStore(Path file) {
        this.file = file;
    }

    EditorSession load() throws IOException {
        if (Files.notExists(file)) return null;
        try (FileChannel channel = channel(); FileLock ignored = lock(channel)) {
            EditorSession session = EditorSession.load(file);
            revision = fingerprint();
            return session;
        }
    }

    void save(EditorSession session) throws IOException {
        Files.createDirectories(file.getParent());
        try (FileChannel channel = channel(); FileLock ignored = lock(channel)) {
            checkRevision();
            session.save(file);
            revision = fingerprint();
        }
    }

    void delete() throws IOException {
        try (FileChannel channel = channel(); FileLock ignored = lock(channel)) {
            checkRevision();
            Files.deleteIfExists(file);
            revision = null;
        }
    }

    private void checkRevision() throws IOException {
        if (!Arrays.equals(revision, fingerprint())) {
            throw new IOException("会话文件已被其他窗口修改或删除。为保护已有内容，未写入本窗口的更改。");
        }
    }

    // The session itself is atomically replaced. Lock a stable sibling instead.
    private FileChannel channel() throws IOException {
        return FileChannel.open(file.resolveSibling("session.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
    }

    private static FileLock lock(FileChannel channel) throws IOException {
        try {
            FileLock lock = channel.tryLock();
            if (lock != null) return lock;
        } catch (OverlappingFileLockException busy) {
            // Another window in this process is writing.
        }
        throw new IOException("其他窗口正在读写会话，请稍后重试。");
    }

    private byte[] fingerprint() throws IOException {
        if (Files.notExists(file)) return null;
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[16384];
            for (int count; (count = in.read(buffer)) != -1;) {
                digest.update(buffer, 0, count);
            }
            return digest.digest();
        } catch (NoSuchAlgorithmException ex) {
            throw new AssertionError(ex);
        }
    }
}
