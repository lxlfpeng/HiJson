package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.nio.file.Path;
import java.util.function.Supplier;
import javax.swing.*;

/** Keep editor tabs and the comparison alive independently, without a tool sidebar. */
final class JsonWorkspace extends JPanel {
    private final WorkspaceTabs documents;
    private final Supplier<Path> chooseFile;
    private final Runnable modeChanged;
    private DiffPanel comparison;

    JsonWorkspace(WorkspaceTabs documents, Supplier<Path> chooseFile, Runnable modeChanged) {
        super(new CardLayout());
        this.documents = documents;
        this.chooseFile = chooseFile;
        this.modeChanged = modeChanged;
        add(documents, "editor");
        action(documents, "JSON 对比", Glyph.DIFF);
    }

    private void action(WorkspaceTabs strip, String label, Glyph icon) {
        JButton button = new JButton(label, icon);
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        button.addActionListener(e -> toggle());
        // FlatLaf stretches the trailing component across all unused tab space.
        var trailing = new JPanel(new BorderLayout());
        trailing.setOpaque(false);
        trailing.add(button, BorderLayout.LINE_END);
        strip.putClientProperty(FlatClientProperties.TABBED_PANE_TRAILING_COMPONENT, trailing);
    }

    boolean comparing() { return comparison != null && comparison.isVisible(); }

    void toggle() {
        if (comparing()) {
            showEditor();
            return;
        }
        if (comparison == null) {
            comparison = new DiffPanel(chooseFile, documents);
            action(comparison.tabs, "返回编辑器", Glyph.JSON);
            add(comparison, "compare");
            comparison.left.input.setText(current().editor.getText());
            comparison.left.input.setCaretPosition(0);
        }
        ((CardLayout) getLayout()).show(this, "compare");
        modeChanged.run();
        if (comparison.tabs.getSelectedIndex() == 0) {
            (comparison.left.input.getDocument().getLength() == 0
                    ? comparison.left : comparison.right).input.requestFocusInWindow();
        }
    }

    void openComparisonFile() { comparison.openFile(); }

    void showEditor() {
        ((CardLayout) getLayout()).show(this, "editor");
        modeChanged.run();
        current().editor.requestFocusInWindow();
    }

    private EditorTab current() { return (EditorTab) documents.getSelectedComponent(); }
}
