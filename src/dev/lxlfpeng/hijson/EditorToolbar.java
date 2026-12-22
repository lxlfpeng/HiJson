package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.util.SystemInfo;
import dev.lxlfpeng.hijson.JsonDocument.Operation;
import java.awt.Component;
import javax.swing.*;

/** Keep actions reachable even when the user drags the divider over the toolbar. */
final class EditorToolbar extends WorkspaceToolbar {
    private final JButton more = new JButton(Glyph.MORE);

    EditorToolbar(EditorTab tab) {
        action("格式化", SystemInfo.isMacOS ? "格式化 (Ctrl+F)" : "格式化 (Ctrl+Shift+F)", tab::format);
        action("压缩", "将当前 JSON 压缩为单行", () -> tab.transform(Operation.COMPACT));
        action("转义", "转义当前 JSON，不添加外层双引号", () -> tab.transform(Operation.ESCAPE));
        action("反转义", "还原一层转义，保留原始缩进和换行", () -> tab.transform(Operation.UNESCAPE));
        action("清空", "清空当前标签 (Ctrl+D)", () -> tab.editor.setText(""));
        action("粘贴", "粘贴并格式化 JSON", () -> {
            tab.editor.paste();
            tab.format();
        });
        action("清除换行符", "删除实际换行，保留转义序列", () ->
                tab.editor.setText(tab.editor.getText().replace("\n", "").replace("\r", "")));
        action("清除反斜杠", "删除所有反斜杠，可能改变字符串内容", () ->
                tab.editor.setText(tab.editor.getText().replace("\\", "")));
        more.setToolTipText("更多编辑操作");
        more.setRequestFocusEnabled(false);
        more.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            for (Component item : getComponents()) {
                if (item instanceof JButton button && button != more && !button.isVisible()) {
                    menu.add(button.getText()).addActionListener(event -> button.doClick(0));
                }
            }
            menu.show(more, 0, more.getHeight());
        });
        addButton(more);
    }

    private void action(String name, String tooltip, Runnable action) {
        JButton button = new JButton(name);
        button.setRequestFocusEnabled(false);
        button.setToolTipText(tooltip);
        button.addActionListener(e -> action.run());
        addButton(button);
    }

    @Override public void doLayout() {
        int available = getWidth() - getInsets().left - getInsets().right;
        Component[] items = getComponents();
        int visible = items.length - 1; // The last component is the overflow button.
        int required = -GAP;
        for (int i = 0; i < visible; i++) required += items[i].getPreferredSize().width + GAP;
        boolean overflow = required > available;
        if (overflow) {
            available -= more.getPreferredSize().width + GAP;
            while (visible > 0 && required > available) {
                required -= items[--visible].getPreferredSize().width + GAP;
            }
        }
        for (int i = 0; i < items.length - 1; i++) items[i].setVisible(i < visible);
        more.setVisible(overflow);
        super.doLayout();
    }
}
