package dev.lxlfpeng.hijson;

import java.awt.Component;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultTreeModel;
import org.junit.Test;
import static com.formdev.flatlaf.util.UIScale.scale;
import static org.junit.Assert.*;

public class TreeActionsTest {
    private static JButton button(SearchBar bar, String label) {
        for (Component component : bar.getComponents()) {
            if (component instanceof WorkspaceToolbar controls) {
                for (Component item : controls.getComponents()) {
                    if (item instanceof JButton button && label.equals(button.getText())) return button;
                }
            }
        }
        throw new AssertionError("Missing button " + label);
    }

    private static void resize(SearchBar bar, int width) {
        bar.setSize(scale(width), scale(36));
        bar.doLayout();
    }

    @Test public void actionsFollowTheCurrentPreviewAndLeaveTopLevelVisible() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EditorTab tab = new EditorTab();
            resize(tab.search, 800);
            JButton expand = button(tab.search, "全部展开");
            JButton collapse = button(tab.search, "全部收起");
            assertFalse(expand.isEnabled());
            assertFalse(collapse.isEnabled());

            var root = JsonDocument.parse("[{\"a\":{\"id\":1}},{\"b\":[2]}]").root;
            tab.tree.setModel(new DefaultTreeModel(root));
            tab.tree.collapseRow(0);
            assertTrue(expand.isEnabled());
            assertTrue(collapse.isEnabled());
            expand.doClick(0);
            assertEquals(7, tab.tree.getRowCount());
            collapse.doClick(0);
            assertEquals(3, tab.tree.getRowCount());
            assertTrue(tab.tree.isExpanded(0));
            tab.tree.expandRow(1);
            assertEquals(4, tab.tree.getRowCount());
            tab.tree.collapseRow(0);
            collapse.doClick(0);
            assertEquals(3, tab.tree.getRowCount());

            tab.tree.setModel(new DefaultTreeModel(JsonDocument.parse("{}").root));
            assertFalse(expand.isEnabled());
            assertFalse(collapse.isEnabled());
        });
    }

    @Test public void compactButtonsStillOperateAndLabelsReturnWhenWidened() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EditorTab tab = new EditorTab();
            tab.tree.setModel(new DefaultTreeModel(JsonDocument.parse("{\"a\":[1]}").root));
            resize(tab.search, 800);
            JButton expand = button(tab.search, "全部展开");
            JButton collapse = button(tab.search, "全部收起");
            resize(tab.search, 340);
            assertNotNull(expand.getIcon());
            assertNotNull(collapse.getIcon());
            assertNotEquals(expand.getIcon(), collapse.getIcon());
            assertNull(expand.getText());
            assertNull(collapse.getText());
            expand.doClick(0);
            assertEquals(3, tab.tree.getRowCount());
            collapse.doClick(0);
            assertEquals(2, tab.tree.getRowCount());
            resize(tab.search, 800);
            assertEquals("全部展开", expand.getText());
            assertEquals("全部收起", collapse.getText());
        });
    }

    @Test public void longCountsLeaveRoomForTypingAtMinimumWidth() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SearchBar bar = new EditorTab().search;
            bar.count.setText("12345/1234567");
            resize(bar, 300);
            assertFalse(bar.count.isVisible());
            assertTrue(bar.query.getToolTipText().contains(bar.count.getText()));
            resize(bar, 800);
            assertTrue(bar.count.isVisible());
            assertEquals("12345/1234567", bar.count.getText());
        });
    }
}
