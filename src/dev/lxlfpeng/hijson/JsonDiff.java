package dev.lxlfpeng.hijson;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import java.math.BigInteger;
import java.util.*;
import java.util.concurrent.CancellationException;
import static com.fasterxml.jackson.core.JsonToken.*;

/** Pairs nodes by structure, retaining the input trees for source paths and number literals. */
final class JsonDiff {
    enum Kind { SAME, ADDED, REMOVED, MODIFIED }

    static final class Invalid extends IllegalArgumentException {
        final boolean original;
        final int offset;
        Invalid(boolean original, JsonSyntaxException error) {
            super(error.getMessage(), error);
            this.original = original;
            offset = error.getCause() instanceof JsonProcessingException e && e.getLocation() != null
                    ? (int) e.getLocation().getCharOffset() : -1;
        }
    }

    static final class Row {
        final Row parent;
        final JsonTreeNode left, right;
        final Kind kind;
        final List<Row> children = new ArrayList<>();
        boolean changed, folded;
        int index;

        Row(Row parent, JsonTreeNode left, JsonTreeNode right, Kind kind) {
            this.parent = parent;
            this.left = left;
            this.right = right;
            this.kind = kind;
            changed = kind != Kind.SAME;
        }

        String path(boolean original) {
            JsonTreeNode node = original ? left : right;
            if (node == null) node = original ? right : left;
            return node.pathText();
        }

        boolean highlightModified() {
            return kind == Kind.MODIFIED || kind == Kind.SAME && folded && changed;
        }
    }

    private final boolean unordered;
    private final Row root;
    final List<Row> changes = new ArrayList<>();
    final List<Row> displayed = new ArrayList<>();
    int added, removed, modified;

    static JsonDiff compare(String a, String b, boolean unordered) {
        return new JsonDiff(parse(a, true), parse(b, false), unordered);
    }

    private static JsonTreeNode parse(String text, boolean original) {
        try {
            return JsonDocument.transform(text, JsonDocument.Operation.PREVIEW).root;
        } catch (JsonSyntaxException e) {
            throw new Invalid(original, e);
        }
    }

    private JsonDiff(JsonTreeNode a, JsonTreeNode b, boolean unordered) {
        this.unordered = unordered;
        root = pair(null, a, b);
    }

    private Row pair(Row parent, JsonTreeNode a, JsonTreeNode b) {
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
        // A whole added, removed or replaced subtree is a single navigation target.
        boolean inherited = parent != null && parent.kind != Kind.SAME;
        Kind kind = inherited ? parent.kind : difference(a, b);
        Row row = new Row(parent, a, b, kind);
        if (!inherited && kind != Kind.SAME) {
            changes.add(row);
            switch (kind) {
                case ADDED -> added++;
                case REMOVED -> removed++;
                case MODIFIED -> modified++;
            }
        }
        if (kind != Kind.SAME) {
            for (var child : children(a)) pair(row, child, null);
            for (var child : children(b)) pair(row, null, child);
        } else if (a.type == START_OBJECT) {
            Map<String, JsonTreeNode> fields = new LinkedHashMap<>();
            for (var child : children(b)) fields.put(child.key(), child);
            for (var child : children(a)) pair(row, child, fields.remove(child.key()));
            for (var child : fields.values()) pair(row, null, child);
        } else if (a.type == START_ARRAY) {
            if (unordered) unordered(row, children(a), children(b));
            else ordered(row, children(a), children(b));
        }
        if (parent != null) {
            parent.children.add(row);
            parent.changed |= row.changed;
        }
        return row;
    }

    private static Kind difference(JsonTreeNode a, JsonTreeNode b) {
        if (a == null) return Kind.ADDED;
        if (b == null) return Kind.REMOVED;
        if (a.type.isNumeric() && b.type.isNumeric()) return number(a).equals(number(b)) ? Kind.SAME : Kind.MODIFIED;
        return a.type == b.type && Objects.equals(a.text, b.text) ? Kind.SAME : Kind.MODIFIED;
    }

    private static List<JsonTreeNode> children(JsonTreeNode node) {
        if (node == null || node.isLeaf()) return List.of();
        List<JsonTreeNode> list = new ArrayList<>(node.getChildCount());
        for (int i = 0; i < node.getChildCount(); i++) list.add((JsonTreeNode) node.getChildAt(i));
        return list;
    }

    private void ordered(Row row, List<JsonTreeNode> a, List<JsonTreeNode> b) {
        int i = 0, j = 0;
        // Equal lengths use the original indices. For insertions anchor on unchanged values.
        if (a.size() != b.size() && !a.isEmpty() && !b.isEmpty()) {
            var edits = DiffRows.edits(a.stream().map(this::value).toList(),
                    b.stream().map(this::value).toList(), Object::equals);
            for (var edit : edits) {
                while (i < edit.startA()) pair(row, a.get(i++), b.get(j++));
                while (i < edit.endA() || j < edit.endB()) {
                    pair(row, i < edit.endA() ? a.get(i++) : null, j < edit.endB() ? b.get(j++) : null);
                }
            }
        }
        while (i < a.size() || j < b.size()) {
            pair(row, i < a.size() ? a.get(i++) : null, j < b.size() ? b.get(j++) : null);
        }
    }

    private void unordered(Row row, List<JsonTreeNode> a, List<JsonTreeNode> b) {
        // Reserve all exact matches before pairing the remaining elements as edits.
        Map<Object, Queue<Integer>> byValue = new HashMap<>();
        for (int j = 0; j < b.size(); j++) {
            byValue.computeIfAbsent(value(b.get(j)), key -> new ArrayDeque<>()).add(j);
        }
        boolean[] used = new boolean[b.size()];
        JsonTreeNode[] matches = new JsonTreeNode[a.size()];
        for (int i = 0; i < a.size(); i++) {
            var indices = byValue.get(value(a.get(i)));
            if (indices == null || indices.isEmpty()) continue;
            int j = indices.remove();
            matches[i] = b.get(j);
            used[j] = true;
        }
        Queue<JsonTreeNode> remaining = new ArrayDeque<>();
        for (int j = 0; j < b.size(); j++) if (!used[j]) remaining.add(b.get(j));
        for (int i = 0; i < a.size(); i++) {
            pair(row, a.get(i), matches[i] != null ? matches[i] : remaining.poll());
        }
        for (var extra : remaining) pair(row, null, extra);
    }

    private record Bag(Map<Object, Integer> counts) {}
    private record Decimal(String digits, BigInteger exponent) {}

    // JSON numbers may exceed both double precision and BigDecimal's 32-bit scale.
    // Represent 12.300e4 as 123 × 10^3, without expanding the exponent.
    private static Decimal number(JsonTreeNode node) {
        String text = node.text;
        int e = Math.max(text.indexOf('e'), text.indexOf('E'));
        String mantissa = e < 0 ? text : text.substring(0, e);
        int point = mantissa.indexOf('.');
        int fraction = point < 0 ? 0 : mantissa.length() - point - 1;
        String digits = mantissa.replace(".", "");
        boolean negative = digits.startsWith("-");
        int first = negative ? 1 : 0, end = digits.length();
        while (first < end && digits.charAt(first) == '0') first++;
        if (first == end) return new Decimal("0", BigInteger.ZERO);
        while (digits.charAt(end - 1) == '0') end--;
        BigInteger exponent = e < 0 ? BigInteger.ZERO : new BigInteger(text.substring(e + 1));
        return new Decimal((negative ? "-" : "") + digits.substring(first, end),
                exponent.add(BigInteger.valueOf(digits.length() - end - fraction)));
    }

    private Object value(JsonTreeNode node) {
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
        if (node.type.isNumeric()) return number(node);
        if (node.type == VALUE_STRING) return node.text;
        if (node.type.isScalarValue()) return node.type;
        if (node.type == START_OBJECT) {
            Map<String, Object> fields = new HashMap<>();
            for (var child : children(node)) fields.put(child.key(), value(child));
            return fields;
        }
        if (!unordered) return children(node).stream().map(this::value).toList();
        Map<Object, Integer> counts = new HashMap<>();
        for (var child : children(node)) counts.merge(value(child), 1, Integer::sum);
        return new Bag(counts);
    }

    void foldAll(boolean folded) {
        fold(root, folded);
    }

    private void fold(Row row, boolean folded) {
        row.folded = folded;
        for (var child : row.children) fold(child, folded);
    }

    boolean reveal(int change) {
        boolean expanded = false;
        for (Row row = changes.get(change).parent; row != null; row = row.parent) {
            expanded |= row.folded;
            row.folded = false;
        }
        return expanded;
    }

    List<DiffRows.Row> visible(boolean onlyChanges) {
        displayed.clear();
        var view = new View(onlyChanges);
        if (!onlyChanges || root.changed) view.render(root, "", false, false);
        return view.lines;
    }

    private final class View {
        final List<DiffRows.Row> lines = new ArrayList<>();
        final boolean onlyChanges;
        int leftNumber, rightNumber;

        View(boolean onlyChanges) { this.onlyChanges = onlyChanges; }

        void render(Row row, String indent, boolean commaLeft, boolean commaRight) {
            if (Thread.currentThread().isInterrupted()) throw new CancellationException();
            row.index = lines.size();
            append(row, indent, commaLeft, commaRight, false);
            if (row.folded || row.children.isEmpty()) return;
            Row lastLeft = null, lastRight = null;
            for (var child : row.children) {
                if (onlyChanges && !child.changed) continue;
                if (child.left != null) lastLeft = child;
                if (child.right != null) lastRight = child;
            }
            for (var child : row.children) {
                if (onlyChanges && !child.changed) continue;
                render(child, indent + "  ", child != lastLeft, child != lastRight);
            }
            append(row, indent, commaLeft, commaRight, true);
        }

        void append(Row row, String indent, boolean commaLeft, boolean commaRight, boolean close) {
            displayed.add(row);
            lines.add(new DiffRows.Row(line(row, row.left, true, indent, commaLeft, close),
                    line(row, row.right, false, indent, commaRight, close)));
        }

        DiffRows.Line line(Row row, JsonTreeNode node, boolean original, String indent, boolean comma, boolean close) {
            if (node == null || close && node.isLeaf()) return DiffRows.Line.GAP;
            String prefix = indent;
            if (!close && node.getParent() instanceof JsonTreeNode parent && parent.type == START_OBJECT) {
                prefix += JsonDocument.escapeSurrogates(new JsonPrimitive(node.key()).toString()) + ": ";
            }
            String value;
            if (node.isLeaf()) value = JsonDocument.serialize(node, false);
            else {
                String end = node.type == START_OBJECT ? "}" : "]";
                value = close ? end : node.type == START_OBJECT ? "{" : "[";
                if (!close && row.folded) value += " … " + end;
            }
            String text = prefix + value + (comma && (close || node.isLeaf() || row.folded) ? "," : "");
            int first = row.highlightModified() ? prefix.length() : -1;
            return new DiffRows.Line(original ? ++leftNumber : ++rightNumber, text, first);
        }
    }
}
