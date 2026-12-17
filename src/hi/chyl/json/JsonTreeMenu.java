package hi.chyl.json;

import com.fasterxml.jackson.core.JsonToken;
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
import javax.swing.SwingUtilities;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;

final class JsonTreeMenu extends JPopupMenu {
    private static final Gson JSON = new GsonBuilder().disableHtmlEscaping().serializeNulls().create();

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
                if (path == null || ((JsonTreeNode) path.getLastPathComponent()).type == null) return;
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
                clipboard.setContents(new StringSelection(JsonDocument.escapeSurrogates(copyText(action))), null);
            }
        });
        return item;
    }

    private String copyText(Copy action) {
        switch (action) {
            case KEY: return node.key();
            case VALUE: return valueText(node);
            case PAIR: return JSON.toJson(node.key()) + ": " + JsonDocument.serialize(node, false);
            case NODE: return JsonDocument.serialize(node, false);
            case FORMATTED: return JsonDocument.serialize(node, true);
            case PATH: return nodePath();
            case SIMILAR: return similarValues();
            case MAP: return JSON.toJson(node.key()) + "," + JSON.toJson(valueText(node));
            default: throw new AssertionError(action);
        }
    }

    private static String valueText(JsonTreeNode current) {
        return current.type.isScalarValue() ? current.text : JsonDocument.serialize(current, false);
    }

    private String nodePath() {
        if (node.isRoot()) return "$";
        StringBuilder path = new StringBuilder();
        for (Object part : node.getPath()) {
            JsonTreeNode current = (JsonTreeNode) part;
            if (current.isRoot()) continue;
            JsonTreeNode parent = (JsonTreeNode) current.getParent();
            if (parent.type == JsonToken.START_ARRAY) {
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
        TreeNode[] path = node.getPath();
        // Vary the nearest enclosing array index, keeping every following key.
        // With no enclosing array, keep the original sibling-object behavior.
        int groupIndex = path.length - 3;
        for (int i = groupIndex; i >= 0; i--) {
            if (((JsonTreeNode) path[i]).type == JsonToken.START_ARRAY) {
                groupIndex = i;
                break;
            }
        }
        TreeNode group = path[groupIndex];
        for (int i = 0; i < group.getChildCount(); i++) {
            JsonTreeNode match = (JsonTreeNode) group.getChildAt(i);
            for (int j = groupIndex + 2; j < path.length && match != null; j++) {
                JsonTreeNode parent = match;
                match = null;
                if (parent.type != ((JsonTreeNode) path[j - 1]).type) break;
                for (int k = 0; k < parent.getChildCount(); k++) {
                    JsonTreeNode child = (JsonTreeNode) parent.getChildAt(k);
                    if (child.key().equals(((JsonTreeNode) path[j]).key())) {
                        match = child;
                        break;
                    }
                }
            }
            if (match != null) result.append(valueText(match)).append('\n');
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

    private static final Object EXPANSION = new Object();

    static void cancelExpansion(JTree tree) {
        tree.putClientProperty(EXPANSION, null);
    }

    private void setExpanded(JsonTreeNode start, boolean expand) {
        Enumeration<?> nodes = expand ? start.preorderEnumeration() : start.postorderEnumeration();
        tree.putClientProperty(EXPANSION, nodes);
        expandBatch(tree, nodes, expand);
    }

    private static void expandBatch(JTree tree, Enumeration<?> nodes, boolean expand) {
        if (tree.getClientProperty(EXPANSION) != nodes) return;
        boolean scroll = tree.getScrollsOnExpand();
        tree.setScrollsOnExpand(false);
        // Yield to the event queue between batches of a large tree.
        long deadline = System.nanoTime() + 8_000_000L;
        int processed = 0;
        try {
            while (nodes.hasMoreElements()) {
                JsonTreeNode current = (JsonTreeNode) nodes.nextElement();
                if (!current.isLeaf()) {
                    TreePath path = new TreePath(current.getPath());
                    if (expand) tree.expandPath(path);
                    else if (tree.hasBeenExpanded(path)) tree.collapsePath(path);
                }
                if ((++processed >= 512 || System.nanoTime() >= deadline) && nodes.hasMoreElements()) {
                    SwingUtilities.invokeLater(() -> expandBatch(tree, nodes, expand));
                    return;
                }
            }
            cancelExpansion(tree);
        } finally {
            tree.setScrollsOnExpand(scroll);
        }
    }
}
