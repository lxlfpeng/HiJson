package dev.lxlfpeng.hijson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class LegacyProfileTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private static final String ID = "dev.lxlfpeng.hijson";

    @Test public void prefersPreviousHiJsonOnAllDesktopsEvenWithRestoreDisabled() throws Exception {
        Path root = temp.getRoot().toPath();
        Path mac = root.resolve(ID);
        Path linux = root.resolve("." + ID);
        Path windows = root.resolve("lxlfpeng").resolve(ID);
        assertEquals(root.resolve("HiTools"), LegacyProfile.previous(mac));
        assertEquals(root.resolve(".HiTools"), LegacyProfile.previous(linux));
        assertEquals(root.resolve("hitools/HiTools"), LegacyProfile.previous(windows));
        var oldMac = Files.createDirectory(root.resolve("HiJson"));
        var oldLinux = Files.createDirectory(root.resolve(".HiJson"));
        var oldWindows = Files.createDirectories(root.resolve("chylg/HiJson"));
        assertEquals(oldMac, LegacyProfile.previous(mac));
        assertEquals(oldLinux, LegacyProfile.previous(linux));
        assertEquals(oldWindows, LegacyProfile.previous(windows));
        Files.createFile(temp.newFolder("HiTools").toPath().resolve("dark-mode"));
        LegacyProfile.importOnce(mac);
        assertFalse(Files.exists(mac.resolve("dark-mode")));
    }

    @Test public void importsExistingHiJsonSessionBeforeToolbox() throws Exception {
        Path old = temp.newFolder("HiJson").toPath();
        Path current = old.resolveSibling(ID);
        var saved = new EditorSession();
        saved.tabs.add(new EditorSession.Tab("draft", "[123]"));
        saved.save(old.resolve("session.json"));
        Files.writeString(temp.newFolder("HiTools").toPath().resolve("session.json"), "invalid");
        LegacyProfile.importOnce(current);
        assertEquals("[123]", EditorSession.load(current.resolve("session.json")).tabs.getFirst().text);
        assertEquals(-1, Files.mismatch(old.resolve("session.json"), current.resolve("session.json")));
    }

    @Test public void importsDraftsAndDarkModeOnlyOnceWithoutChangingOriginal() throws Exception {
        Path old = temp.newFolder("HiTools").toPath();
        Path current = old.resolveSibling(ID);
        var drafts = new EditorSession();
        drafts.tabs.add(new EditorSession.Tab("原稿", "{unfinished"));
        drafts.tabs.add(new EditorSession.Tab("对照", "[1]"));
        drafts.selectedIndex = 1;
        drafts.save(old.resolve("session.json"));
        Files.createFile(old.resolve("dark-mode"));
        Files.createFile(old.resolve("adb.json"));

        LegacyProfile.importOnce(current);
        var target = new SessionStore(current.resolve("session.json"));
        var imported = target.load();
        assertEquals(1, imported.selectedIndex);
        assertEquals("原稿", imported.tabs.getFirst().title);
        assertEquals("{unfinished", imported.tabs.getFirst().text);
        assertEquals(drafts.tabs.getLast().openedAt, imported.tabs.getLast().openedAt);
        assertTrue(Files.exists(current.resolve("dark-mode")));
        assertFalse(Files.exists(current.resolve("adb.json")));
        target.delete();
        LegacyProfile.importOnce(current);
        assertNull(target.load());
        assertEquals(2, EditorSession.load(old.resolve("session.json")).tabs.size());
    }

    @Test public void neverOverwritesAnExistingProfileOrImportsBrokenData() throws Exception {
        Path old = temp.newFolder("HiTools").toPath();
        Path current = old.resolveSibling(ID);
        Files.writeString(old.resolve("session.json"), "bad");
        assertThrows(IOException.class, () -> LegacyProfile.importOnce(current));
        assertFalse(Files.exists(current));
        Files.createDirectory(current);
        Files.writeString(current.resolve("session.json"), "existing");
        LegacyProfile.importOnce(current);
        assertEquals("existing", Files.readString(current.resolve("session.json")));
    }
}
