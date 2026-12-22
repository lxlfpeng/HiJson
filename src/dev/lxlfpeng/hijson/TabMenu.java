package dev.lxlfpeng.hijson;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.UnaryOperator;
import javax.swing.JPopupMenu;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;

/** Resolve actions against the clicked editor, even if the tab order changes. */
final class TabMenu extends MouseAdapter {
    private final JTabbedPane tabs;
    private final IntConsumer close;
    private final Consumer<EditorTab> saveAsJson;
    private final UnaryOperator<String> prompt;

    TabMenu(JTabbedPane tabs, IntConsumer close, Consumer<EditorTab> saveAsJson, UnaryOperator<String> prompt) {
        this.tabs = tabs;
        this.close = close;
        this.saveAsJson = saveAsJson;
        this.prompt = prompt;
    }

    @Override public void mousePressed(MouseEvent e) { showPopup(e); }
    @Override public void mouseReleased(MouseEvent e) { showPopup(e); }

    private void showPopup(MouseEvent e) {
        if (!e.isPopupTrigger()) return;
        int index = tabs.indexAtLocation(e.getX(), e.getY());
        if (index >= 0) {
            // Also dismiss a pending hover on systems that trigger the popup on release.
            ToolTipManager.sharedInstance().mousePressed(e);
            menuFor((EditorTab) tabs.getComponentAt(index)).show(tabs, e.getX(), e.getY());
        }
    }

    @Override public void mouseClicked(MouseEvent e) {
        if (e.getClickCount() != 2 || !SwingUtilities.isLeftMouseButton(e) || e.isControlDown()) return;
        int index = tabs.indexAtLocation(e.getX(), e.getY());
        if (index >= 0) rename((EditorTab) tabs.getComponentAt(index));
    }

    JPopupMenu menuFor(EditorTab tab) {
        JPopupMenu menu = new JPopupMenu();
        menu.add("重命名…").addActionListener(e -> rename(tab));
        var reset = menu.add("恢复默认名称");
        reset.setEnabled(tab.title.name() != null);
        reset.addActionListener(e -> setName(tab, null));
        menu.addSeparator();
        menu.add("另存为 JSON 文件…").addActionListener(e -> {
            if (tabs.indexOfComponent(tab) >= 0) saveAsJson.accept(tab);
        });
        menu.addSeparator();
        menu.add("关闭标签").addActionListener(e -> {
            int index = tabs.indexOfComponent(tab);
            if (index >= 0) close.accept(index);
        });
        return menu;
    }

    private void rename(EditorTab tab) {
        String old = tab.title.display(LocalDate.now());
        String name = prompt.apply(old);
        if (name != null && !name.isBlank() && !old.equals(name.strip())) setName(tab, name.strip());
    }

    private void setName(EditorTab tab, String name) {
        int index = tabs.indexOfComponent(tab);
        if (index < 0) return;
        tab.title = tab.title.renamed(name);
        tabs.setTitleAt(index, tab.title.display(LocalDate.now()));
    }
}
