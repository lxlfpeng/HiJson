package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;
import javax.swing.*;

/** Fixed tool modes and closable document tabs share the native FlatLaf tab strip. */
final class WorkspaceTabs extends JTabbedPane {
    WorkspaceTabs() {
        super(TOP, SCROLL_TAB_LAYOUT);
    }

    void enableSessions(String newTabTip, Runnable create, IntConsumer close) {
        putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSABLE, true);
        putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSE_CALLBACK, close);
        putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSE_TOOLTIPTEXT, "关闭标签");
        JButton plus = new JButton(Glyph.PLUS);
        plus.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        plus.setToolTipText(newTabTip);
        plus.setFocusable(false);
        plus.addActionListener(e -> create.run());
        putClientProperty(FlatClientProperties.TABBED_PANE_LEADING_COMPONENT, plus);
    }

    @Override public String getToolTipText(MouseEvent event) {
        if (MenuSelectionManager.defaultManager().getSelectedPath().length > 0) return null;
        return super.getToolTipText(event);
    }
}
