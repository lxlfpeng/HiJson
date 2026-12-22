package dev.lxlfpeng.hijson;

import java.awt.Component;
import java.awt.Point;
import java.awt.dnd.DragSource;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.folding.Fold;
import org.fife.ui.rtextarea.FoldIndicator;
import org.fife.ui.rtextarea.Gutter;

/** macOS can omit MOUSE_CLICKED even for a one-pixel drag on a fold arrow. */
final class FoldClick extends MouseAdapter {
    private final Gutter gutter;
    private final RSyntaxTextArea editor;
    private Point start;
    private Fold pressedFold;
    private boolean dragged;

    static void install(Gutter gutter, RSyntaxTextArea editor) {
        for (Component child : gutter.getComponents()) {
            if (child instanceof FoldIndicator arrow) {
                FoldClick listener = new FoldClick(gutter, editor);
                arrow.addMouseListener(listener);
                arrow.addMouseMotionListener(listener);
            }
        }
    }

    private FoldClick(Gutter gutter, RSyntaxTextArea editor) {
        this.gutter = gutter;
        this.editor = editor;
    }

    @Override public void mousePressed(MouseEvent e) {
        start = e.getPoint();
        pressedFold = SwingUtilities.isLeftMouseButton(e) && !e.isPopupTrigger() ? foldAt(e.getY()) : null;
        dragged = false;
    }

    @Override public void mouseDragged(MouseEvent e) {
        dragged = true;
        if (pressedFold != null && !withinArrow(e)) pressedFold = null;
    }

    private boolean withinArrow(MouseEvent e) {
        return e.getComponent().contains(e.getPoint())
                && start.distance(e.getPoint()) <= DragSource.getDragThreshold();
    }

    @Override public void mouseReleased(MouseEvent e) {
        Fold fold = pressedFold;
        pressedFold = null;
        if (!dragged || fold == null || !SwingUtilities.isLeftMouseButton(e) || e.isPopupTrigger()
                || !withinArrow(e) || fold != foldAt(e.getY())) return;

        // Let the normal click handler run first on platforms that still send MOUSE_CLICKED.
        boolean collapsed = fold.isCollapsed();
        SwingUtilities.invokeLater(() -> {
            if (fold.isCollapsed() == collapsed && fold == foldAt(e.getY())) {
                fold.toggleCollapsedState();
                gutter.repaint();
            }
        });
    }

    private Fold foldAt(int y) {
        int offset = editor.viewToModel2D(new Point(0, y));
        if (offset < 0) return null;
        int line = editor.getDocument().getDefaultRootElement().getElementIndex(offset);
        return editor.getFoldManager().getFoldForLine(line);
    }
}
