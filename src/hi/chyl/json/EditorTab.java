package hi.chyl.json;

import com.google.gson.JsonParseException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.tree.DefaultTreeModel;
import org.fife.ui.rsyntaxtextarea.RSyntaxDocument;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.RTextScrollPane;

/** One editor owns one background job. A result never follows the active tab. */
final class EditorTab extends JPanel {
    final RSyntaxTextArea editor = new RSyntaxTextArea();
    final JTree tree = new JTree(new JsonTreeNode("JSON", null));
    final JSplitPane split;
    private final JPanel progress = new JPanel(new BorderLayout());
    private final JLabel message = new JLabel();
    private PreviewJob current;

    EditorTab() {
        super(new BorderLayout());
        editor.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_JSON);
        ((RSyntaxDocument) editor.getDocument()).setSyntaxStyle(new JsonTokenMaker());
        editor.setCodeFoldingEnabled(true);
        editor.setAntiAliasingEnabled(true);
        RTextScrollPane scroll = new RTextScrollPane(editor);
        scroll.setFoldIndicatorEnabled(true);
        scroll.setPreferredSize(new Dimension(480, 650));
        JsonTreeMenu.install(tree);

        NodeTable model = new NodeTable();
        JTable details = new JTable(model);
        details.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        details.getColumnModel().getColumn(0).setPreferredWidth(105);
        details.getColumnModel().getColumn(1).setPreferredWidth(160);
        tree.addTreeSelectionListener(event -> {
            model.selected = (JsonTreeNode) tree.getLastSelectedPathComponent();
            model.fireTableDataChanged();
            // Only measure visible-sized samples, even for arrays with thousands of rows.
            for (int col = 0; col < 2; col++) {
                int width = 100;
                for (int row = 0; row < Math.min(80, model.getRowCount()); row++) {
                    Component cell = details.prepareRenderer(details.getCellRenderer(row, col), row, col);
                    width = Math.max(width, cell.getPreferredSize().width + 12);
                }
                details.getColumnModel().getColumn(col).setPreferredWidth(width);
            }
        });
        JScrollPane treePane = new JScrollPane(tree);
        treePane.setPreferredSize(new Dimension(360, 650));
        JScrollPane detailPane = new JScrollPane(details);
        detailPane.setPreferredSize(new Dimension(230, 650));
        JSplitPane preview = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, treePane, detailPane);
        preview.setResizeWeight(0.65);
        split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scroll, preview);
        split.setResizeWeight(0.45);
        split.setPreferredSize(new Dimension(1080, 650));
        add(split, BorderLayout.CENTER);
        JButton cancel = new JButton("取消");
        cancel.addActionListener(e -> cancelPreview());
        progress.add(message, BorderLayout.CENTER);
        progress.add(cancel, BorderLayout.EAST);
        progress.setVisible(false);
        add(progress, BorderLayout.SOUTH);
        applyTheme();
        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { edited(); }
            @Override public void removeUpdate(DocumentEvent e) { edited(); }
            @Override public void changedUpdate(DocumentEvent e) {}
        });
    }

    void applyTheme() {
        Appearance.applyEditor(editor);
    }

    private void edited() {
        cancelPreview();
        if (((JsonTreeNode) tree.getModel().getRoot()).value != null) {
            setRoot(new JsonTreeNode("JSON", null));
        }
    }

    private void setRoot(JsonTreeNode root) {
        tree.setModel(new DefaultTreeModel(root));
        if (!root.isLeaf()) tree.expandRow(0);
    }

    void format() {
        start(new PreviewJob(null, null, false));
    }

    void open(Path path) {
        start(new PreviewJob(path, StandardCharsets.UTF_8, false));
    }

    void restore(String text) {
        editor.setText(text);
        editor.discardAllEdits();
        editor.setCaretPosition(0);
        if (!text.isEmpty()) start(new PreviewJob(null, null, true));
    }

    private void start(PreviewJob job) {
        cancelPreview();
        current = job;
        message.setText(job.path == null ? "正在解析 JSON…" : "正在打开 " + job.path.getFileName());
        progress.setVisible(true);
        job.execute();
    }

    boolean isBusy() {
        return current != null;
    }

    void cancelPreview() {
        if (current != null) {
            PreviewJob previous = current;
            current = null;
            previous.cancel(true);
            progress.setVisible(false);
        }
    }

    private final class PreviewJob extends SwingWorker<JsonDocument, Void> {
        private final Path path;
        private final Charset charset;
        private final boolean restoring;
        private String text;

        PreviewJob(Path path, Charset charset, boolean restoring) {
            this.path = path;
            this.charset = charset;
            this.restoring = restoring;
            if (path == null) text = editor.getText();
        }

        @Override protected JsonDocument doInBackground() throws IOException {
            if (path != null) text = JsonFiles.read(path, charset);
            return JsonDocument.parse(text, !restoring);
        }

        @Override protected void done() {
            if (current != this || isCancelled()) return;
            current = null;
            progress.setVisible(false);
            try {
                JsonDocument doc = get();
                if (!restoring && (path != null || !doc.formatted.equals(text))) {
                    editor.setText(doc.formatted);
                    editor.setCaretPosition(0);
                }
                setRoot(doc.root);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException ex) {
                Throwable cause = ex.getCause();
                if (restoring && cause instanceof JsonParseException) return;
                if (cause instanceof CharacterCodingException && StandardCharsets.UTF_8.equals(charset)) {
                    int answer = JOptionPane.showConfirmDialog(EditorTab.this,
                            "文件不是有效的 UTF-8。尝试按 GBK 打开吗？保存时将使用 UTF-8。", "选择编码",
                            JOptionPane.YES_NO_OPTION);
                    if (answer == JOptionPane.YES_OPTION) {
                        start(new PreviewJob(path, Charset.forName("GBK"), false));
                    }
                    return;
                }
                if (path != null && text != null && cause instanceof JsonParseException) {
                    editor.setText(text);
                    editor.setCaretPosition(0);
                }
                String title = cause instanceof IOException ? "打开文件失败" : "无法解析 JSON";
                String detail = cause instanceof StackOverflowError ? "JSON 嵌套层数过多" : cause.getMessage();
                JOptionPane.showMessageDialog(EditorTab.this, detail, title, JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static final class NodeTable extends AbstractTableModel {
        JsonTreeNode selected;

        @Override public int getRowCount() {
            return selected == null ? 0 : Math.max(1, selected.getChildCount());
        }

        @Override public int getColumnCount() { return 2; }

        @Override public String getColumnName(int col) { return col == 0 ? "key" : "value"; }

        @Override public Object getValueAt(int row, int col) {
            JsonTreeNode node = selected.isLeaf() ? selected : (JsonTreeNode) selected.getChildAt(row);
            return col == 0 ? node.key() : node.displayValue();
        }
    }
}
