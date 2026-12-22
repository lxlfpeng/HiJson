package dev.lxlfpeng.hijson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class SessionStoreTest {
    @Rule public TemporaryFolder directory = new TemporaryFolder();

    @Test public void staleInstanceCannotOverwriteOrRestoreDeletedData() throws IOException {
        Path file = directory.getRoot().toPath().resolve("session.json");
        SessionStore first = new SessionStore(file);
        SessionStore second = new SessionStore(file);
        assertNull(first.load());
        EditorSession original = new EditorSession();
        original.tabs.add(new EditorSession.Tab("old", "draft1"));
        first.save(original);
        EditorSession stale = second.load();
        EditorSession current = new EditorSession();
        current.tabs.add(new EditorSession.Tab("new", "draft2"));
        first.save(current);
        assertThrows(IOException.class, () -> second.save(stale));
        assertThrows(IOException.class, second::delete);
        assertEquals("draft2", second.load().tabs.get(0).text);
        first.delete();
        assertThrows(IOException.class, () -> second.save(stale));
        assertFalse(Files.exists(file));
        first.save(current);
        assertEquals("draft2", first.load().tabs.get(0).text);
    }

    @Test public void corruptedFileCannotBeOverwrittenAfterLoadFailure() throws IOException {
        Path file = directory.newFile().toPath();
        byte[] corrupt = {123};
        Files.write(file, corrupt);
        SessionStore store = new SessionStore(file);
        assertThrows(IOException.class, store::load);
        assertThrows(IOException.class, () -> store.save(new EditorSession()));
        assertArrayEquals(corrupt, Files.readAllBytes(file));
    }
}
