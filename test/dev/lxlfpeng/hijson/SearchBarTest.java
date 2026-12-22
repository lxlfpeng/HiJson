package dev.lxlfpeng.hijson;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.*;

public class SearchBarTest {
    private EditorTab tab;

    @Test public void navigatesFoldedMatchesWithoutChangingCaretAndClearsOldResults() throws Exception {
        CountDownLatch found = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> {
            tab = new EditorTab();
            tab.editor.setSize(480, 650);
            tab.restore(JsonDocument.parse("{\"user\":{\"id\":1},\"id\":99}").formatted);
            tab.editor.getFoldManager().reparse();
            tab.editor.getFoldManager().getFold(0).setCollapsed(true);
            tab.editor.setCaretPosition(0);
            tab.search.count.addPropertyChangeListener("text", event -> {
                if ("1/2".equals(event.getNewValue()) && !tab.isBusy()) found.countDown();
            });
            tab.search.query.setText("id");
        });
        assertTrue(found.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("1", ((JsonTreeNode) tab.tree.getLastSelectedPathComponent()).text);
            assertEquals(0, tab.editor.getFoldManager().getHiddenLineCount());
            tab.search.query.postActionEvent();
            assertEquals("2/2", tab.search.count.getText());
            assertEquals("99", ((JsonTreeNode) tab.tree.getLastSelectedPathComponent()).text);
            assertEquals(0, tab.editor.getCaretPosition());
            tab.search.query.postActionEvent();
            assertEquals("1/2", tab.search.count.getText());
            tab.search.query.setText("");
            assertTrue(tab.tree.isSelectionEmpty());
            assertEquals("", tab.search.count.getText());
            assertEquals(0, tab.editor.getHighlighter().getHighlights().length);
        });
    }

    @Test public void editDuringSearchInvalidatesPreviousResultsAndKeepsQueryLocal() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> {
            tab = new EditorTab();
            tab.editor.setText("old old");
            tab.search.query.setText("old");
            tab.search.query.postActionEvent();
            tab.editor.setText("new draft");
            tab.search.count.addPropertyChangeListener("text", event -> {
                if ("0/0".equals(event.getNewValue())) done.countDown();
            });
        });
        assertTrue(done.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("old", tab.search.query.getText());
            assertEquals("", new EditorTab().search.query.getText());
            assertEquals(0, tab.editor.getHighlighter().getHighlights().length);
        });
    }
}
