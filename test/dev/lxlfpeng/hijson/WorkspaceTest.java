package dev.lxlfpeng.hijson;

import javax.swing.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class WorkspaceTest {
    @Test public void jsonUsesOriginalThreePanes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EditorTab tab = new EditorTab();
            assertEquals(JSplitPane.HORIZONTAL_SPLIT, tab.split.getOrientation());
            JSplitPane preview = (JSplitPane) SwingUtilities.getAncestorOfClass(JSplitPane.class, tab.tree);
            assertTrue(SwingUtilities.isDescendingFrom(tab.search, tab.split.getRightComponent()));
            assertTrue(SwingUtilities.isDescendingFrom(tab.editor, tab.split.getLeftComponent()));
            assertEquals(JSplitPane.HORIZONTAL_SPLIT, preview.getOrientation());
            assertSame(tab.tree, ((JScrollPane) preview.getLeftComponent()).getViewport().getView());
            assertTrue(((JScrollPane) preview.getRightComponent()).getViewport().getView() instanceof JTable);
        });
    }

    @Test public void comparisonCopiesTabSnapshotsAndKeepsEditorsAndDraftsIndependent() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            WorkspaceTabs tabs = new WorkspaceTabs();
            EditorTab a = new EditorTab(), b = new EditorTab();
            a.editor.setText("[1]");
            b.editor.setText("[2]");
            tabs.addTab("A", a);
            tabs.addTab("B", b);
            tabs.setSelectedIndex(1);
            var workspace = new JsonWorkspace(tabs, () -> null, () -> {});
            assertFalse(workspace.comparing());
            assertEquals(1, workspace.getComponentCount());
            workspace.toggle();
            var panel = (DiffPanel) workspace.getComponent(1);
            assertTrue(workspace.comparing());
            assertEquals("[2]", panel.left.input.getText());
            assertFalse(panel.compare.isEnabled());
            ((JMenuItem) panel.right.tabMenu().getComponent(0)).doClick(0);
            assertEquals("[1]", panel.right.input.getText());
            assertTrue(panel.compare.isEnabled());
            panel.right.input.setText("[3]");
            workspace.toggle();
            assertSame(b, tabs.getSelectedComponent());
            assertEquals("[1]", a.editor.getText());
            assertEquals("[2]", b.editor.getText());
            workspace.toggle();
            assertEquals("[3]", panel.right.input.getText());
            assertEquals(2, tabs.getTabCount());
        });
    }
}
