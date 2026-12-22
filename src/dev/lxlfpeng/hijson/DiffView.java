package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.FlatLaf;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import static com.formdev.flatlaf.util.UIScale.scale;

/** A read-only half of the comparison. Only visible rows need paint work. */
final class DiffView extends JTextArea {
    final JScrollPane scroll = new JScrollPane(this);
    private final boolean original;
    private final JComponent gutter = new Gutter();
    private List<DiffRows.Row> rows = List.of();
    private JsonDiff json;
    Consumer<JsonDiff.Row> onFold;
    private int current = -1;

    DiffView(boolean original) {
        this.original = original;
        setEditable(false);
        scroll.setRowHeaderView(gutter);
        // Both viewports need identical heights even if only one side has a long line.
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        setHighlighter(new DefaultHighlighter() {
            @Override public void paint(Graphics g) {
                paintRows(g, false);
                super.paint(g);
            }
        });
    }

    private DiffRows.Line line(DiffRows.Row row) { return original ? row.left() : row.right(); }

    void display(List<DiffRows.Row> rows, JsonDiff json) {
        this.rows = rows;
        this.json = json;
        current = -1;
        setText(rows.stream().map(row -> line(row).text()).collect(Collectors.joining("\n")));
        setCaretPosition(0);
        scroll.getViewport().setViewPosition(new Point());
        gutter.revalidate();
        gutter.repaint();
        repaint();
    }

    int currentRow() { return current; }

    void locate(int index) {
        current = index;
        gutter.repaint();
        repaint();
        // The text UI schedules a scroll to the caret after setText. Let it finish first.
        SwingUtilities.invokeLater(() -> {
            if (current == index) scrollToRow(index);
        });
    }

    private void scrollToRow(int index) {
        scroll.validate();
        try {
            int offset = Math.max(0, line(rows.get(index)).firstChange());
            var position = modelToView2D(getLineStartOffset(index) + offset);
            if (position == null) return;
            Rectangle visible = getVisibleRect();
            int x = Math.max(0, (int) position.getX() - visible.width / 3);
            int y = Math.max(0, (int) position.getY() - visible.height / 3);
            scrollRectToVisible(new Rectangle(x, y, visible.width, visible.height));
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void paintRows(Graphics g, boolean numbers) {
        Rectangle clip = g.getClipBounds();
        int h = getRowHeight(), top = getInsets().top;
        int first = Math.max(0, (clip.y - top) / h);
        boolean dark = FlatLaf.isLafDark();
        Color stripe = original ? new Color(dark ? 0x4b3039 : 0xffe9e9) : new Color(dark ? 0x1d4339 : 0xe0f7eb);
        Color focus = new Color(dark ? 0x94b9ff : 0x3566d6);
        Color modified = new Color(dark ? 0x534429 : 0xffefbd);
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        for (int i = first, y = top + first*h; i < rows.size() && y < clip.y + clip.height; i++, y += h) {
            DiffRows.Row row = rows.get(i);
            DiffRows.Line line = line(row);
            boolean gap = line.number() == 0;
            boolean changed = row.changed();
            boolean yellow = json != null && json.displayed.get(i).highlightModified();
            if (changed) {
                g.setColor(gap ? new Color(dark ? 0x343941 : 0xeff2f6) : yellow ? modified : stripe);
                g.fillRect(clip.x, y, clip.width, h);
            }
            if (numbers) {
                if (i == current) {
                    g.setColor(focus);
                    g.fillRect(0, y, scale(4), h);
                }
                if (gap) continue;
                g.setColor(i == current ? focus : new Color(dark ? 0xbac4d4 : 0x5c697d));
                String number = String.valueOf(line.number());
                g.drawString(number, gutter.getWidth() - scale(21) - fm.stringWidth(number), y + fm.getAscent());
                if (changed) g.drawString(yellow ? "~" : original ? "−" : "+",
                        gutter.getWidth() - scale(15), y + fm.getAscent());
                if (foldable(i)) {
                    boolean folded = json.displayed.get(i).folded;
                    int x = scale(7), mid = y + h/2, r = scale(4);
                    g.setColor(focus);
                    if (folded) g.fillPolygon(new int[]{x,x,x+r+1}, new int[]{mid-r,mid+r,mid}, 3);
                    else g.fillPolygon(new int[]{x,x+2*r,x+r}, new int[]{mid-r/2,mid-r/2,mid+r}, 3);
                }
            } else {
                if (i == current) {
                    g.setColor(focus);
                    g.drawLine(clip.x, y + h - 1, clip.x + clip.width, y + h - 1);
                }
            }
        }
    }

    private boolean foldable(int i) {
        if (json == null || i < 0 || i >= rows.size() || line(rows.get(i)).number() == 0) return false;
        var row = json.displayed.get(i);
        return row.index == i && !row.children.isEmpty();
    }

    private final class Gutter extends JComponent {
        Gutter() {
            MouseAdapter mouse = new MouseAdapter() {
                private int rowAt(MouseEvent event) {
                    int y = event.getY() - DiffView.this.getInsets().top;
                    return y < 0 ? -1 : y / getRowHeight();
                }
                @Override public void mouseClicked(MouseEvent e) {
                    int i = rowAt(e);
                    if (SwingUtilities.isLeftMouseButton(e) && foldable(i)) onFold.accept(json.displayed.get(i));
                }
                @Override public void mouseMoved(MouseEvent e) {
                    boolean active = foldable(rowAt(e));
                    setCursor(Cursor.getPredefinedCursor(active ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    setToolTipText(active ? "点击展开或收起两侧节点" : null);
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        @Override public Dimension getPreferredSize() {
            int digits = Math.max(2, Integer.toString(rows.size()).length());
            int width = DiffView.this.getFontMetrics(DiffView.this.getFont()).charWidth('0') * digits;
            return new Dimension(width + scale(44), DiffView.this.getPreferredSize().height);
        }

        @Override protected void paintComponent(Graphics g) { paintRows(g, true); }
    }
}
