package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.FlatClientProperties;
import dev.lxlfpeng.hijson.JsonSearch.Hit;
import dev.lxlfpeng.hijson.JsonSearch.Results;
import dev.lxlfpeng.hijson.JsonSearch.Scope;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.tree.TreePath;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import static com.formdev.flatlaf.util.UIScale.scale;

final class SearchBar extends JPanel {
    private static final String SEARCH_HINT = "输入关键字，按 Enter 查找下一个，Shift+Enter 查找上一个";
    final JTextField query = new JTextField();
    final JLabel count = new JLabel();
    private final WorkspaceToolbar controls = new WorkspaceToolbar();
    private final JToggleButton matchCase = new JToggleButton("Aa");
    private final JButton previous = new JButton(Glyph.UP);
    private final JButton next = new JButton(Glyph.DOWN);
    private final JButton settings = new JButton(Glyph.SETTINGS);
    private final JButton expandAll = new JButton("全部展开");
    private final JButton collapseAll = new JButton("全部收起");
    private final RSyntaxTextArea editor;
    private final JTree tree;
    private final Timer delay = new Timer(180, e -> search(0, false));
    private SwingWorker<Results, Void> worker;
    private Scope scope = Scope.ALL;
    private Results results;
    private int position;
    private Object highlight;
    private JsonTreeNode linked;

    SearchBar(RSyntaxTextArea editor, JTree tree) {
        super(new BorderLayout(scale(6), 0));
        this.editor = editor;
        this.tree = tree;
        setBorder(BorderFactory.createEmptyBorder(scale(4), scale(6), scale(4), scale(4)));
        query.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        query.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Glyph.SEARCH);
        query.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        query.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "搜索内容…");
        query.setToolTipText(SEARCH_HINT);
        add(query);
        controls.setBorder(null);
        controls.add(count);
        controls.addSeparator();
        button(controls, previous, "上一个 (Shift+Enter)", () -> move(-1));
        button(controls, next, "下一个 (Enter)", () -> move(1));
        button(controls, matchCase, "区分大小写", this::refresh);
        button(controls, settings, "搜索范围", this::showScopes);
        controls.addSeparator();
        button(controls, expandAll, "全部展开", () -> JsonTreeMenu.setAllExpanded(tree, true));
        button(controls, collapseAll, "全部收起，保留顶层字段", () -> JsonTreeMenu.setAllExpanded(tree, false));
        tree.addPropertyChangeListener("model", e -> updateTreeActions());
        updateTreeActions();
        add(controls, BorderLayout.EAST);
        delay.setRepeats(false);
        query.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) {}
        });
        query.addActionListener(e -> move(1));
        query.registerKeyboardAction(e -> move(-1), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER,
                InputEvent.SHIFT_DOWN_MASK), WHEN_FOCUSED);
        query.registerKeyboardAction(e -> query.setText(""), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                WHEN_FOCUSED);
        refresh();
    }

    private void updateTreeActions() {
        boolean enabled = !tree.getModel().isLeaf(tree.getModel().getRoot());
        expandAll.setEnabled(enabled);
        collapseAll.setEnabled(enabled);
    }

    @Override public void doLayout() {
        // Reserve space for the query even when the match count or scope label grows.
        settings.setText(scope == Scope.ALL || getWidth() < scale(360) ? null : scopeLabel(scope));
        boolean compact = getWidth() < scale(400) + count.getPreferredSize().width + settings.getPreferredSize().width;
        if (compact != (expandAll.getIcon() != null)) {
            expandAll.setText(compact ? null : "全部展开");
            expandAll.setIcon(compact ? Glyph.EXPAND_ALL : null);
            collapseAll.setText(compact ? null : "全部收起");
            collapseAll.setIcon(compact ? Glyph.COLLAPSE_ALL : null);
        }
        // At the divider limit a long count can consume the entire text field.
        int width = getWidth() - controls.getPreferredSize().width - scale(16);
        if (!count.isVisible()) width -= count.getPreferredSize().width + WorkspaceToolbar.GAP;
        boolean showCount = width >= scale(90);
        count.setVisible(showCount);
        query.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, showCount ? Glyph.SEARCH : null);
        query.setToolTipText(showCount || count.getText().isEmpty() ? SEARCH_HINT
                : "搜索结果 " + count.getText() + "  ·  " + SEARCH_HINT);
        super.doLayout();
    }

    private static void button(WorkspaceToolbar bar, AbstractButton button, String tip, Runnable action) {
        button.setFocusable(false);
        button.setToolTipText(tip);
        button.addActionListener(e -> action.run());
        bar.addButton(button);
    }

    private static String scopeLabel(Scope scope) {
        return switch (scope) {
            case ALL -> "全部";
            case TEXT -> "文本";
            case NODE -> "节点";
        };
    }

    private void showScopes() {
        JPopupMenu menu = new JPopupMenu();
        for (Scope option : Scope.values()) {
            String label = scopeLabel(option);
            var item = new JRadioButtonMenuItem(label, option == scope);
            item.addActionListener(e -> {
                scope = option;
                settings.setToolTipText("搜索范围 · " + label);
                revalidate();
                refresh();
            });
            menu.add(item);
        }
        menu.show(settings, settings.getWidth() - menu.getPreferredSize().width, settings.getHeight());
    }

    void focusQuery() {
        query.requestFocusInWindow();
        query.selectAll();
    }

    void dispose() {
        delay.stop();
        if (worker != null) worker.cancel(true);
        worker = null;
        results = null;
        clearHighlight();
    }

    void refresh() {
        dispose();
        previous.setEnabled(false);
        next.setEnabled(false);
        count.setText("");
        count.setToolTipText(null);
        if (!query.getText().isEmpty()) delay.restart();
    }

    private void search(int target, boolean navigate) {
        String source = editor.getText();
        String keyword = query.getText();
        boolean sensitive = matchCase.isSelected();
        Scope selected = scope;
        JsonTreeNode root = (JsonTreeNode) tree.getModel().getRoot();
        count.setText("…");
        worker = new SwingWorker<>() {
            @Override protected Results doInBackground() throws Exception {
                return JsonSearch.find(source, root, keyword, sensitive, selected, target);
            }

            @Override protected void done() {
                if (worker != this || isCancelled()) return;
                worker = null;
                try {
                    results = get();
                    previous.setEnabled(results.total() > 0);
                    next.setEnabled(results.total() > 0);
                    if (results.total() > 0) showHit(target, navigate || !editor.isFocusOwner());
                    else count.setText(selected == Scope.NODE && root.type == null ? "暂无预览" : "0/0");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    count.setText("搜索失败");
                    count.setToolTipText(ex.getCause().getMessage());
                }
            }
        };
        worker.execute();
    }

    private void move(int step) {
        if (delay.isRunning()) {
            delay.stop();
            search(0, true);
        } else if (worker == null && results != null && results.total() > 0) {
            int index = Math.floorMod(position + step, results.total());
            if (results.hit(index) == null) search(index, true);
            else showHit(index, true);
        }
    }

    private void clearHighlight() {
        if (highlight != null) editor.getHighlighter().removeHighlight(highlight);
        highlight = null;
        if (linked != null && tree.getLastSelectedPathComponent() == linked) tree.clearSelection();
        linked = null;
    }

    private void showHit(int index, boolean reveal) {
        position = index;
        count.setText((index + 1) + "/" + results.total());
        Hit hit = results.hit(index);
        clearHighlight();
        try {
            // A search highlight must not change the insertion point or replace a user's selection.
            if (reveal) editor.getFoldManager().ensureOffsetNotInClosedFold(hit.start());
            highlight = editor.getHighlighter().addHighlight(hit.start(), hit.end(),
                    new DefaultHighlighter.DefaultHighlightPainter(new Color(255, 181, 46, 110)));
            if (reveal) {
                var rect = editor.modelToView2D(hit.start());
                if (rect != null) {
                    var bounds = rect.getBounds();
                    var end = editor.modelToView2D(hit.end());
                    if (end != null && end.getX() - rect.getX() < editor.getVisibleRect().width) {
                        bounds.add(end.getBounds());
                    }
                    editor.scrollRectToVisible(bounds);
                }
            }
        } catch (BadLocationException ex) {
            throw new IllegalStateException(ex);
        }
        if (hit.node() != null) {
            linked = hit.node();
            TreePath path = new TreePath(linked.getPath());
            tree.setSelectionPath(path);
            tree.scrollPathToVisible(path);
        }
    }
}
