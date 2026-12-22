package dev.lxlfpeng.hijson;

import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class TabMenuTest {
    @Test public void menuTargetsClickedTabAndRestoresItsOriginalTime() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTabbedPane tabs = new JTabbedPane();
            EditorTab first = new EditorTab();
            EditorTab second = new EditorTab();
            TabTitle opened = second.title;
            tabs.addTab("first", first);
            tabs.addTab(opened.display(LocalDate.now()), second);
            AtomicReference<EditorTab> saved = new AtomicReference<>();
            TabMenu handler = new TabMenu(tabs, tabs::removeTabAt, saved::set, old -> "  请求参数  ");
            JPopupMenu menu = handler.menuFor(second);
            assertFalse(menu.getComponent(1).isEnabled());
            ((JMenuItem) menu.getComponent(0)).doClick(0);
            assertEquals("请求参数", tabs.getTitleAt(1));
            assertEquals("请求参数", second.title.name());
            assertSame(first, tabs.getSelectedComponent());
            assertEquals("first", tabs.getTitleAt(0));
            menu = handler.menuFor(second);
            ((JMenuItem) menu.getComponent(1)).doClick(0);
            assertEquals(opened, second.title);
            assertEquals(opened.display(LocalDate.now()), tabs.getTitleAt(1));
            assertEquals(opened, new EditorSession.Tab(second.title, "").restoreTitle());

            tabs.insertTab("new", null, new EditorTab(), null, 0);
            JMenuItem save = (JMenuItem) menu.getComponent(3);
            assertEquals("另存为 JSON 文件…", save.getText());
            save.doClick(0);
            assertSame(second, saved.get());
            assertSame(first, tabs.getSelectedComponent());
            ((JMenuItem) menu.getComponent(5)).doClick(0);
            saved.set(null);
            save.doClick(0);
            assertNull(saved.get());
            assertEquals(-1, tabs.indexOfComponent(second));
            assertEquals(1, tabs.indexOfComponent(first));
        });
    }

    @Test public void doubleClickRenamesButCancelAndBlankKeepTheTitle() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTabbedPane tabs = new JTabbedPane();
            EditorTab tab = new EditorTab(TabTitle.now("orders.json"));
            tabs.addTab("orders.json", tab);
            tabs.setSize(600, 350);
            tabs.doLayout();
            Rectangle bounds = tabs.getBoundsAt(0);
            AtomicReference<String> input = new AtomicReference<>();
            TabMenu handler = new TabMenu(tabs, tabs::removeTabAt, unused -> fail(), old -> input.get());
            MouseEvent click = new MouseEvent(tabs, MouseEvent.MOUSE_CLICKED, 1, 0,
                    (int) bounds.getCenterX(), (int) bounds.getCenterY(), 2, false, MouseEvent.BUTTON1);
            handler.mouseClicked(click);
            input.set("  ");
            handler.mouseClicked(click);
            assertEquals("orders.json", tabs.getTitleAt(0));
            input.set("订单");
            handler.mouseClicked(click);
            assertEquals("订单", tabs.getTitleAt(0));
        });
    }
}
