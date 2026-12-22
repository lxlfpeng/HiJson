package dev.lxlfpeng.hijson;

import java.awt.Component;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static com.formdev.flatlaf.util.UIScale.scale;
import static org.junit.Assert.*;

public class EditorToolbarTest {
    @Test public void mouseClicksLeaveFocusInEditorButKeyboardNavigationRemainsAvailable() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EditorToolbar bar = new EditorToolbar(new EditorTab());
            for (Component item : bar.getComponents()) {
                if (item instanceof JButton button) {
                    assertFalse(button.getToolTipText(), button.isRequestFocusEnabled());
                    assertTrue(button.getToolTipText(), button.isFocusable());
                }
            }
        });
    }

    @Test public void cleanupButtonsOverflowOnlyWhenNeededAndReturnOnResize() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EditorTab tab = new EditorTab();
            EditorToolbar bar = new EditorToolbar(tab);
            List<JButton> buttons = Arrays.stream(bar.getComponents())
                    .filter(JButton.class::isInstance).map(JButton.class::cast).toList();
            JButton more = buttons.getLast();
            int full = bar.getInsets().left + bar.getInsets().right;
            for (Component item : bar.getComponents()) {
                if (item != more) full += item.getPreferredSize().width + WorkspaceToolbar.GAP;
            }
            full -= WorkspaceToolbar.GAP;
            resize(bar, full);
            assertFalse(more.isVisible());
            assertEquals(full - bar.getInsets().right, buttons.get(7).getX() + buttons.get(7).getWidth());
            JButton lines = buttons.get(6);
            JButton slashes = buttons.get(7);
            assertEquals("清除换行符", lines.getText());
            assertEquals("清除反斜杠", slashes.getText());
            assertTrue(lines.isVisible() && slashes.isVisible());

            resize(bar, full - 1);
            assertTrue(more.isVisible());
            assertTrue(lines.isVisible());
            assertFalse(slashes.isVisible());
            resize(bar, full - slashes.getPreferredSize().width);
            assertTrue(more.isVisible());
            assertFalse(lines.isVisible());
            assertFalse(slashes.isVisible());

            resize(bar, scale(190));
            assertTrue(more.isVisible());
            assertTrue(more.getX() + more.getWidth() <= bar.getWidth() - bar.getInsets().right);

            resize(bar, full);
            assertFalse(more.isVisible());
            assertTrue(lines.isVisible() && slashes.isVisible());
            tab.editor.setText("a\nb\\nc");
            lines.doClick(0);
            assertEquals("ab\\nc", tab.editor.getText());
            slashes.doClick(0);
            assertEquals("abnc", tab.editor.getText());
        });
    }

    private static void resize(EditorToolbar bar, int width) {
        bar.setSize(width, WorkspaceToolbar.HEIGHT);
        bar.doLayout();
        JButton previous = null;
        for (Component item : bar.getComponents()) {
            if (!(item instanceof JButton button) || !button.isVisible()) continue;
            if (previous != null) {
                assertEquals(scale(5), button.getX() - previous.getX() - previous.getWidth());
            }
            previous = button;
        }
    }
}
