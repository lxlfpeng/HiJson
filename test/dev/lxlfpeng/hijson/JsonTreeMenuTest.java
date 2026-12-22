package dev.lxlfpeng.hijson;

import java.awt.Component;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.TreePath;

public final class JsonTreeMenuTest {
    private final Clipboard clipboard = new Clipboard("preview test");

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static JMenuItem item(JPopupMenu menu, String name) {
        for (Component component : menu.getComponents()) {
            if (component instanceof JMenuItem && name.equals(((JMenuItem) component).getText())) {
                return (JMenuItem) component;
            }
        }
        throw new AssertionError("Missing item " + name);
    }

    private void copy(JPopupMenu menu, String name, String expected) throws Exception {
        item(menu, name).doClick(0);
        Object actual = clipboard.getData(DataFlavor.stringFlavor);
        check(expected.equals(actual), name + " got " + actual);
    }

    private static TreePath child(TreePath path, int index) {
        JsonTreeNode node = (JsonTreeNode) path.getLastPathComponent();
        return path.pathByAddingChild(node.getChildAt(index));
    }

    private void run() throws Exception {
        String json = "{\"body\":{\"user\":{\"id\":1},\"tags\":[[null]]},\"id\":99,"
                + "\"other\":{\"nested\":{\"a : b\":\"x\\\"y\"}}}";
        JsonTreeNode root = JsonDocument.parse(json).root;
        JTree tree = new JTree(root);
        TreePath all = new TreePath(root);
        TreePath body = child(all, 0);
        TreePath user = child(body, 0);
        TreePath tags = child(body, 1);
        TreePath nested = child(child(all, 2), 0);
        JPopupMenu menu = new JsonTreeMenu(tree, body, clipboard);
        copy(menu, "复制Key", "body");
        copy(menu, "复制Value", "{\"user\":{\"id\":1},\"tags\":[[null]]}");
        copy(menu, "复制Key+Value", "\"body\": {\"user\":{\"id\":1},\"tags\":[[null]]}");
        copy(new JsonTreeMenu(tree, tags, clipboard), "复制Value", "[[null]]");
        copy(new JsonTreeMenu(tree, user, clipboard), "复制 节点内容带格式", "{\n    \"id\": 1\n}");
        JPopupMenu id = new JsonTreeMenu(tree, child(user, 0), clipboard);
        copy(id, "复制Value", "1");
        copy(id, "复制 节点内容", "1");
        copy(id, "复制 路径", "body.user.id");
        check(!item(id, "展开所有子节点").isEnabled(), "Leaf has no children");
        JPopupMenu nil = new JsonTreeMenu(tree, child(child(tags, 0), 0), clipboard);
        copy(nil, "复制 路径", "body.tags[0][0]");
        copy(nil, "复制Value", "null");
        JPopupMenu string = new JsonTreeMenu(tree, child(nested, 0), clipboard);
        copy(string, "复制Key", "a : b");
        copy(string, "复制Value", "x\"y");
        copy(string, "复制Key+Value", "\"a : b\": \"x\\\"y\"");
        copy(string, "复制 MAP式内容", "\"a : b\",\"x\\\"y\"");

        item(menu, "展开所有子节点").doClick(0);
        check(tree.isExpanded(user) && tree.isExpanded(child(tags, 0)), "Missed descendants");
        check(!tree.isExpanded(child(all, 2)), "Expanded unrelated branch");
        item(menu, "展开所有节点").doClick(0);
        check(tree.isExpanded(nested), "Missed other branch");
        item(menu, "收起所有子节点").doClick(0);
        check(tree.isCollapsed(body) && tree.isExpanded(nested), "Wrong collapse scope");
        tree.expandPath(body);
        check(tree.isCollapsed(user) && tree.isCollapsed(tags), "Nested expansion survived");
        item(id, "收起所有节点").doClick(0);
        check(tree.getRowCount() == 1, "Root should be collapsed");
        tree.expandPath(all);
        check(tree.isCollapsed(body) && tree.isCollapsed(child(all, 2)), "Branches reopened");
        item(menu, "展开所有节点").doClick(0);
        check(tree.isExpanded(nested) && tree.isExpanded(user), "Re-expand failed");

        JsonTreeNode array = JsonDocument.parse("[{\"id\":7},{\"id\":8}]").root;
        JPopupMenu entry = new JsonTreeMenu(new JTree(array), child(child(new TreePath(array), 0), 0), clipboard);
        copy(entry, "复制 路径", "[0].id");
        copy(entry, "复制Value", "7");
        copy(entry, "复制 同路径键值", "7\n8\n");
        JsonTreeNode nestedArray = JsonDocument.parse("[{\"user\":{\"id\":1},\"meta\":{\"id\":77}},"
                + "{\"user\":null},{\"user\":{\"id\":2}}]").root;
        TreePath firstId = child(child(child(new TreePath(nestedArray), 0), 0), 0);
        copy(new JsonTreeMenu(new JTree(nestedArray), firstId, clipboard), "复制 同路径键值", "1\n2\n");
    }

    @org.junit.Test
    public void largeExpansionYieldsAndCanBeCancelled() throws Exception {
        String input = "[" + String.join(",", java.util.Collections.nCopies(2000, "[0]")) + "]";
        JsonTreeNode root = JsonDocument.parse(input).root;
        java.util.concurrent.atomic.AtomicReference<JTree> ref = new java.util.concurrent.atomic.AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JTree tree = new JTree(root);
            ref.set(tree);
            JPopupMenu menu = new JsonTreeMenu(tree, new TreePath(root), clipboard);
            item(menu, "展开所有节点").doClick(0);
            check(tree.getRowCount() < 4001, "Blocked the EDT for the entire tree");
            JsonTreeMenu.cancelExpansion(tree);
            tree.collapseRow(0);
        });
        SwingUtilities.invokeAndWait(() -> check(ref.get().getRowCount() == 1, "Stale expansion resumed"));
    }

    @org.junit.Test
    public void copiesAndExpandsSelectedBranches() throws Exception {
        SwingUtilities.invokeAndWait(new Runnable() {
            public void run() {
                try {
                    new JsonTreeMenuTest().run();
                } catch (Exception e) {
                    throw new AssertionError(e);
                }
            }
        });
        System.out.println("JsonTreeMenuTest passed");
    }
}
