package dev.lxlfpeng.hijson;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import javax.swing.*;
import static com.formdev.flatlaf.util.UIScale.scale;

final class DiffPanel extends JPanel {
    final WorkspaceTabs tabs = new WorkspaceTabs();
    final JButton compare = new JButton("开始对比");
    final JButton swap = new JButton("交换左右", Glyph.SWAP);
    final JCheckBox ignoreOrder = new JCheckBox("忽略数组顺序");
    final JCheckBox onlyChanges = new JCheckBox("仅显示差异");
    final JButton collapseAll = new JButton(Glyph.COLLAPSE_ALL);
    private final JButton expandAll = new JButton(Glyph.EXPAND_ALL);
    final JButton previous = new JButton("上一处", Glyph.UP);
    final JButton next = new JButton("下一处", Glyph.DOWN);
    final JLabel summary = new JLabel();
    private final JLabel position = new JLabel();
    final Side left;
    final Side right;
    private Side active;
    private final Supplier<Path> chooseFile;
    private final WorkspaceTabs documents;
    private record Comparison(JsonDiff json, List<DiffRows.Row> rows) {}
    private SwingWorker<Comparison, Void> task;
    private JsonDiff json;
    private int index;

    DiffPanel(Supplier<Path> chooseFile, WorkspaceTabs documents) {
        super(new BorderLayout());
        this.chooseFile = chooseFile;
        this.documents = documents;
        left = new Side(true);
        right = new Side(false);
        active = left;
        WorkspaceToolbar inputs = new WorkspaceToolbar();
        inputs.add(compare);
        TextActions.style(compare, TextActions.BLUE_PRIMARY);
        compare.setToolTipText("开始对比 (Ctrl / ⌘ + Enter)");
        compare.addActionListener(e -> tabs.setSelectedIndex(1));
        inputs.addButton(swap);
        swap.addActionListener(e -> {
            String original = left.input.getText();
            left.setText(right.input.getText());
            right.setText(original);
        });
        inputs.addSeparator();
        inputs.add(ignoreOrder);
        ignoreOrder.setToolTipText("对所有数组忽略顺序，保留重复元素的数量");
        ignoreOrder.addItemListener(e -> changed());
        tabs.addTab("编辑 JSON", page(inputs, left.editor, right.editor));

        WorkspaceToolbar results = new WorkspaceToolbar();
        results.addButton(previous);
        results.add(position);
        results.addButton(next);
        results.addSeparator();
        results.add(onlyChanges);
        results.addButton(expandAll);
        results.addButton(collapseAll);
        results.add(summary);
        expandAll.setToolTipText("全部展开");
        collapseAll.setToolTipText("全部收起");
        expandAll.addActionListener(e -> foldAll(false));
        collapseAll.addActionListener(e -> foldAll(true));
        onlyChanges.addActionListener(e -> {
            refresh();
            navigate(0);
        });
        previous.addActionListener(e -> navigate(-1));
        next.addActionListener(e -> navigate(1));
        right.result.scroll.getVerticalScrollBar().setModel(left.result.scroll.getVerticalScrollBar().getModel());
        tabs.addTab("对比结果", page(results, left.preview, right.preview));
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 1) {
                if (json == null) start();
            } else if (task != null) {
                task.cancel(true);
                task = null;
            }
        });
        add(tabs);
        changed();
    }

    private JPanel page(WorkspaceToolbar toolbar, JPanel a, JPanel b) {
        JPanel page = new JPanel(new BorderLayout());
        page.add(toolbar, BorderLayout.NORTH);
        JPanel body = new JPanel(new GridLayout(1, 2, scale(14), 0));
        body.setBorder(BorderFactory.createEmptyBorder(scale(5), scale(16), scale(14), scale(16)));
        body.add(a);
        body.add(b);
        page.add(body);
        return page;
    }

    void openFile() { active.open.doClick(0); }

    private void changed() {
        tabs.setSelectedIndex(0);
        onlyChanges.setEnabled(false);
        expandAll.setEnabled(false);
        collapseAll.setEnabled(false);
        if (json != null) {
            json = null;
            left.showPath("");
            right.showPath("");
            rows(List.of());
        }
        boolean idle = left.loader == null && right.loader == null;
        boolean hasLeft = left.input.getDocument().getLength() > 0;
        boolean hasRight = right.input.getDocument().getLength() > 0;
        compare.setEnabled(idle && hasLeft && hasRight);
        swap.setEnabled(idle && (hasLeft || hasRight));
        tabs.setEnabledAt(1, compare.isEnabled());
        previous.setEnabled(false);
        next.setEnabled(false);
        summary.setText("");
        position.setText("");
    }

    private void start() {
        String a = left.input.getText(), b = right.input.getText();
        boolean unordered = ignoreOrder.isSelected();
        boolean filtered = onlyChanges.isSelected();
        left.clearError();
        right.clearError();
        summary.setText("正在对比…  返回编辑可取消");
        task = new SwingWorker<>() {
            @Override protected Comparison doInBackground() {
                JsonDiff result = JsonDiff.compare(a, b, unordered);
                return new Comparison(result, result.visible(filtered && !result.changes.isEmpty()));
            }
            @Override protected void done() {
                if (task != this || isCancelled()) return;
                task = null;
                try {
                    display(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof JsonDiff.Invalid invalid) {
                        tabs.setSelectedIndex(0);
                        (invalid.original ? left : right).error(invalid);
                    } else summary.setText("对比失败，请返回编辑后重试");
                }
            }
        };
        task.execute();
    }

    private void rows(List<DiffRows.Row> rows) {
        left.result.display(rows, json);
        right.result.display(rows, json);
    }

    private int count() {
        return json.changes.size();
    }

    private void display(Comparison result) {
        json = result.json;
        rows(result.rows);
        int count = count();
        if (count == 0) onlyChanges.setSelected(false);
        onlyChanges.setEnabled(count > 0);
        expandAll.setEnabled(result.rows.size() > 1);
        collapseAll.setEnabled(result.rows.size() > 1);
        previous.setEnabled(count > 0);
        next.setEnabled(count > 0);
        if (count == 0) {
            summary.setText("JSON 内容一致" + orderHint());
        } else {
            summary.setText("新增 " + json.added + " 项    删除 " + json.removed + " 项    修改 "
                    + json.modified + " 项" + orderHint());
            index = 0;
            navigate(0);
        }
    }

    private String orderHint() {
        return ignoreOrder.isSelected() ? "（忽略数组顺序）" : "";
    }

    private void navigate(int step) {
        int count = count();
        index = Math.floorMod(index + step, count);
        position.setText((index + 1) + " / " + count);
        if (json.reveal(index)) refresh();
        JsonDiff.Row target = json.changes.get(index);
        left.showPath(target.left == null ? "" : target.path(true));
        right.showPath(target.right == null ? "" : target.path(false));
        locate(target.index);
    }

    private void locate(int row) {
        left.result.locate(row);
        right.result.locate(row);
    }

    private void refresh() {
        rows(json.visible(onlyChanges.isSelected()));
    }

    private void foldAll(boolean folded) {
        json.foldAll(folded);
        refresh();
        if (!folded && count() > 0) navigate(0);
    }

    private void toggle(JsonDiff.Row row) {
        row.folded = !row.folded;
        refresh();
        locate(row.index);
    }

    final class Side {
        final JTextArea input = new JTextArea();
        final JButton open = new JButton("打开文件");
        final DiffView result;
        private final JPanel editor;
        private final JPanel preview;
        final JLabel status = new JLabel();
        final JLabel path = new JLabel();
        private boolean invalid;
        private SwingWorker<String, Void> loader;

        Side(boolean original) {
            String name = original ? "原始 JSON" : "新版 JSON";
            JButton paste = new JButton("粘贴");
            paste.addActionListener(e -> {
                input.paste();
                input.requestFocusInWindow();
            });
            JButton clear = new JButton("清空");
            clear.addActionListener(e -> setText(""));
            open.addActionListener(e -> {
                Path path = chooseFile.get();
                if (path != null) load(path);
            });
            JButton importTab = new JButton("从标签导入");
            importTab.addActionListener(e -> tabMenu().show(importTab, 0, importTab.getHeight()));
            editor = TextActions.editor(name, input, null, importTab, paste, clear, open);
            status.putClientProperty("html.disable", true);
            editor.add(status, BorderLayout.SOUTH);
            result = new DiffView(original);
            result.onFold = DiffPanel.this::toggle;
            TextActions.style(path, "[light]foreground: #526682; [dark]foreground: #aebacd; font: -1");
            preview = TextActions.editor(name, result, result.scroll, path, TextActions.copy("复制原文", input::getText));
            input.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { active = Side.this; }
            });
            for (int mask : new int[]{InputEvent.CTRL_DOWN_MASK, InputEvent.META_DOWN_MASK}) {
                input.registerKeyboardAction(e -> compare.doClick(0), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, mask),
                        WHEN_FOCUSED);
            }
            TextActions.watch(input, this::edited);
        }

        JPopupMenu tabMenu() {
            var menu = new JPopupMenu();
            for (int i = 0; i < documents.getTabCount(); i++) {
                var source = (EditorTab) documents.getComponentAt(i);
                var item = menu.add((i + 1) + "   " + documents.getTitleAt(i));
                item.setEnabled(!source.isOpeningFile());
                item.addActionListener(e -> setText(source.editor.getText()));
            }
            return menu;
        }

        private void showPath(String text) {
            path.setText(text);
            path.setToolTipText(text.isEmpty() ? null : text);
        }

        private void error(JsonDiff.Invalid error) {
            invalid = true;
            String[] parts = error.getMessage().split("\\n");
            String location = parts.length > 1 ? parts[parts.length - 1] + "  " : "";
            status.setText("JSON 错误  " + location + parts[0]);
            status.setToolTipText(status.getText());
            TextActions.style(status, "[dark]foreground: #ff968b; [light]foreground: #b63025");
            if (error.offset >= 0) input.setCaretPosition(Math.min(error.offset, input.getDocument().getLength()));
            input.requestFocusInWindow();
        }

        private void clearError() {
            if (!invalid) return;
            invalid = false;
            status.setText("");
            status.setToolTipText(null);
            TextActions.style(status, null);
        }

        private void edited() {
            clearError();
            if (loader != null) loader.cancel(true);
            loader = null;
            status.setText("");
            changed();
        }

        private void setText(String text) {
            if (text.isEmpty() && input.getDocument().getLength() == 0) edited();
            else input.setText(text);
            input.setCaretPosition(0);
        }

        private void load(Path path) {
            clearError();
            if (loader != null) loader.cancel(true);
            active = this;
            status.setText("正在读取…");
            loader = new SwingWorker<>() {
                @Override protected String doInBackground() throws Exception {
                    return JsonFiles.read(path, StandardCharsets.UTF_8).replace("\r\n", "\n").replace('\r', '\n');
                }
                @Override protected void done() {
                    if (loader != this || isCancelled()) return;
                    loader = null;
                    try {
                        setText(get());
                        status.setText(path.getFileName().toString());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException e) {
                        status.setText("读取失败，请检查文件和 UTF-8 编码");
                        changed();
                    }
                }
            };
            changed();
            loader.execute();
        }
    }
}
