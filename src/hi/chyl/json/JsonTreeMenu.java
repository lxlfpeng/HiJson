package hi.chyl.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Enumeration;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.tree.TreePath;

final class JsonTreeMenu extends JPopupMenu {
    private static final Gson JSON = new GsonBuilder().disableHtmlEscaping().serializeNulls().create();
    private static final Gson PRETTY = new GsonBuilder().disableHtmlEscaping().serializeNulls()
            .setPrettyPrinting().create();

    private enum Copy { KEY, VALUE, PAIR, PATH, NODE, FORMATTED, SIMILAR, MAP }

    private final JTree tree;
    private final JsonTreeNode node;
    private final Clipboard clipboard;

    static void install(final JTree tree) {
        tree.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { showPopup(e); }
            @Override public void mouseReleased(MouseEvent e) { showPopup(e); }

            private void showPopup(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                TreePath path = tree.getPathForLocation(e.getX(), e.getY());
                if (path == null || ((JsonTreeNode) path.getLastPathComponent()).value == null) return;
                tree.setSelectionPath(path);
                new JsonTreeMenu(tree, path, tree.getToolkit().getSystemClipboard())
                        .show(tree, e.getX(), e.getY());
            }
        });
    }

    JsonTreeMenu(JTree tree, TreePath path, Clipboard clipboard) {
        this.tree = tree;
        this.node = (JsonTreeNode) path.getLastPathComponent();
        this.clipboard = clipboard;
        JsonTreeNode root = (JsonTreeNode) path.getPathComponent(0);

        addCopy("复制Key", Copy.KEY);
        addCopy("复制Value", Copy.VALUE);
        addCopy("复制Key+Value", Copy.PAIR);
        addSeparator();
        addExpansion("展开所有子节点", node, true);
        addExpansion("展开所有节点", root, true);
        addExpansion("收起所有子节点", node, false);
        addExpansion("收起所有节点", root, false);
        addSeparator();
        addCopy("复制 路径", Copy.PATH);
        addCopy("复制 节点内容", Copy.NODE);
        addCopy("复制 节点内容带格式", Copy.FORMATTED);
        addCopy("复制 同路径键值", Copy.SIMILAR).setEnabled(node.getLevel() >= 2);
        addCopy("复制 MAP式内容", Copy.MAP);
    }

    private JMenuItem addCopy(String title, final Copy action) {
        JMenuItem item = add(new JMenuItem(title));
        item.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent event) {
                clipboard.setContents(new StringSelection(copyText(action)), null);
            }
        });
        return item;
    }

    private String copyText(Copy action) {
        switch (action) {
            case KEY: return node.key();
            case VALUE: return valueText(node);
            case PAIR: return JSON.toJson(node.key()) + ": " + JSON.toJson(node.value);
            case NODE: return JSON.toJson(node.value);
            case FORMATTED: return PRETTY.toJson(node.value);
            case PATH: return nodePath();
            case SIMILAR: return similarValues();
            case MAP: return JSON.toJson(node.key()) + "," + JSON.toJson(valueText(node));
            default: throw new AssertionError(action);
        }
    }

    private static String valueText(JsonTreeNode current) {
        return current.value.isJsonPrimitive() ? current.value.getAsString() : JSON.toJson(current.value);
    }

    private String nodePath() {
        if (node.isRoot()) return "$";
        StringBuilder path = new StringBuilder();
        for (Object part : node.getPath()) {
            JsonTreeNode current = (JsonTreeNode) part;
            if (current.isRoot()) continue;
            JsonTreeNode parent = (JsonTreeNode) current.getParent();
            if (parent.value.isJsonArray()) {
                path.append(current.key());
            } else if (current.key().matches("[a-zA-Z_$][a-zA-Z0-9_$]*")) {
                if (path.length() > 0) path.append('.');
                path.append(current.key());
            } else {
                path.append('[').append(JSON.toJson(current.key())).append(']');
            }
        }
        return path.toString();
    }

    private String similarValues() {
        StringBuilder result = new StringBuilder();
        JsonTreeNode group = (JsonTreeNode) node.getParent().getParent();
        for (int i = 0; i < group.getChildCount(); i++) {
            JsonTreeNode sibling = (JsonTreeNode) group.getChildAt(i);
            for (int j = 0; j < sibling.getChildCount(); j++) {
                JsonTreeNode child = (JsonTreeNode) sibling.getChildAt(j);
                if (child.key().equals(node.key())) result.append(valueText(child)).append('\n');
            }
        }
        return result.toString();
    }

    private void addExpansion(String title, final JsonTreeNode start, final boolean expand) {
        JMenuItem item = add(new JMenuItem(title));
        item.setEnabled(!start.isLeaf());
        item.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent event) {
                setExpanded(start, expand);
            }
        });
    }

    private void setExpanded(JsonTreeNode start, boolean expand) {
        boolean scroll = tree.getScrollsOnExpand();
        tree.setScrollsOnExpand(false);
        try {
            // Parents open first. Close descendants first so they stay closed on re-open.
            Enumeration<?> nodes = expand ? start.preorderEnumeration() : start.postorderEnumeration();
            while (nodes.hasMoreElements()) {
                JsonTreeNode current = (JsonTreeNode) nodes.nextElement();
                if (current.isLeaf()) continue;
                TreePath path = new TreePath(current.getPath());
                if (expand) tree.expandPath(path);
                else if (tree.hasBeenExpanded(path)) tree.collapsePath(path);
            }
        } finally {
            tree.setScrollsOnExpand(scroll);
        }
    }
}
