package hi.chyl.json;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.*;

public class EditorTabTest {
    @Test public void backgroundWorkRespectsNewEditsAndTabOwnership() throws Exception {
        AtomicReference<EditorTab> first = new AtomicReference<>();
        AtomicReference<EditorTab> second = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            EditorTab a = new EditorTab();
            EditorTab b = new EditorTab();
            first.set(a);
            second.set(b);
            a.editor.setText("{\"obsolete\":true}");
            a.format();
            assertTrue(a.isBusy());
            a.editor.setText("new draft");
            b.editor.setText("[{\"id\":2}]");
            b.format();
            assertTrue(b.isBusy());
        });
        waitUntilReady(second.get());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("new draft", first.get().editor.getText());
            assertFalse(first.get().isBusy());
            assertEquals(0, root(first.get()).getChildCount());
            assertEquals(1, root(second.get()).getChildCount());
            assertTrue(second.get().editor.getText().contains("\n"));
            second.get().editor.setText("{");
            assertEquals(0, root(second.get()).getChildCount());
            first.get().restore("{\"raw\":1}");
        });
        waitUntilReady(first.get());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("{\"raw\":1}", first.get().editor.getText());
            assertEquals(1, root(first.get()).getChildCount());
        });
    }

    private static JsonTreeNode root(EditorTab tab) {
        return (JsonTreeNode) tab.tree.getModel().getRoot();
    }

    private static void waitUntilReady(EditorTab tab) throws Exception {
        AtomicReference<Boolean> busy = new AtomicReference<>();
        for (int i = 0; i < 500; i++) {
            SwingUtilities.invokeAndWait(() -> busy.set(tab.isBusy()));
            if (!busy.get()) return;
            Thread.sleep(10);
        }
        fail("Preview did not finish");
    }

    @Test public void themePersistsAndRecolorsAnExistingEditor() throws Exception {
        Path settings = Files.createTempDirectory("hijson-theme");
        try {
            SwingUtilities.invokeAndWait(() -> {
                Appearance appearance = new Appearance(settings);
                assertFalse(appearance.isDark());
                EditorTab tab = new EditorTab();
                tab.editor.setText("draft");
                for (boolean dark : new boolean[]{true, false}) {
                    try {
                        appearance.select(dark);
                    } catch (Exception e) {
                        throw new AssertionError(e);
                    }
                    tab.applyTheme();
                    assertEquals(dark, tab.editor.getBackground().getRed() < 128);
                    assertEquals(dark, new Appearance(settings).isDark());
                    assertEquals("draft", tab.editor.getText());
                }
            });
        } finally {
            Files.deleteIfExists(settings);
        }
    }
}
