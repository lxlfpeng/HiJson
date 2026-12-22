package dev.lxlfpeng.hijson;

import java.awt.event.MouseEvent;
import java.util.Arrays;
import javax.swing.SwingUtilities;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rtextarea.FoldIndicator;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.junit.Before;
import org.junit.Test;

import static java.awt.event.MouseEvent.*;
import static org.junit.Assert.*;

public class FoldClickTest {
    private RSyntaxTextArea editor;
    private FoldIndicator arrow;
    private int x, y;
    private final String json = JsonDocument.parse(
            "{\"common\":{\"link\":[1,2,3,4,5,6,7,8,9],\"httpdns\":[1,2]}}").formatted;

    @Before public void collapseLinkArray() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EditorTab tab = new EditorTab();
            editor = tab.editor;
            editor.setSize(500, 600);
            editor.setText(json);
            editor.getFoldManager().reparse();
            var gutter = ((RTextScrollPane) SwingUtilities.getAncestorOfClass(RTextScrollPane.class, editor)).getGutter();
            arrow = Arrays.stream(gutter.getComponents()).filter(FoldIndicator.class::isInstance)
                    .map(FoldIndicator.class::cast).findFirst().orElseThrow();
            arrow.setSize(arrow.getPreferredSize());
            x = arrow.getWidth() / 2;
            y = editor.getInsets().top + editor.getLineHeight() * 5 / 2;
            gesture(0, 0, true);
            assertEquals(10, editor.getFoldManager().getHiddenLineCount());
        });
    }

    @Test public void tinyMovementStillExpandsWithoutMouseClicked() throws Exception {
        SwingUtilities.invokeAndWait(() -> gesture(1, 0, false));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(0, editor.getFoldManager().getHiddenLineCount());
            assertEquals(json, editor.getText());
        });
    }

    @Test public void nativeClickAfterMovementTogglesOnlyOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> gesture(1, 0, true));
        SwingUtilities.invokeAndWait(() -> assertEquals(0, editor.getFoldManager().getHiddenLineCount()));
    }

    @Test public void draggingToNextArrowDoesNotToggleEitherArray() throws Exception {
        SwingUtilities.invokeAndWait(() -> gesture(0, editor.getLineHeight(), false));
        SwingUtilities.invokeAndWait(() -> assertEquals(10, editor.getFoldManager().getHiddenLineCount()));
    }

    @Test public void tinyMovementAcrossRowBoundaryDoesNotToggleEitherArray() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            y = editor.getInsets().top + editor.getLineHeight() * 3 - 1;
            gesture(0, 1, false);
        });
        SwingUtilities.invokeAndWait(() -> assertEquals(10, editor.getFoldManager().getHiddenLineCount()));
    }

    @Test public void arrowBelowCollapsedArrayTargetsItsOwnFold() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            y += editor.getLineHeight();
            gesture(1, 0, false);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(editor.getFoldManager().getFoldForLine(2).isCollapsed());
            assertTrue(editor.getFoldManager().getFoldForLine(13).isCollapsed());
            gesture(1, 0, false);
        });
        SwingUtilities.invokeAndWait(() -> assertEquals(10, editor.getFoldManager().getHiddenLineCount()));
    }

    private void gesture(int dx, int dy, boolean clicked) {
        send(MOUSE_PRESSED, x, y);
        if (dx != 0 || dy != 0) send(MOUSE_DRAGGED, x + dx, y + dy);
        send(MOUSE_RELEASED, x + dx, y + dy);
        if (clicked) send(MOUSE_CLICKED, x + dx, y + dy);
    }

    private void send(int id, int x, int y) {
        int modifiers = id == MOUSE_PRESSED || id == MOUSE_DRAGGED ? BUTTON1_DOWN_MASK : 0;
        arrow.dispatchEvent(new MouseEvent(arrow, id, System.currentTimeMillis(), modifiers, x, y,
                1, false, id == MOUSE_DRAGGED ? NOBUTTON : BUTTON1));
    }
}
