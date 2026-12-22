package dev.lxlfpeng.hijson;

import com.fasterxml.jackson.core.JsonToken;
import com.google.gson.JsonPrimitive;
import javax.swing.tree.DefaultMutableTreeNode;

/** Store the key and scalar text separately from the tree label. */
final class JsonTreeNode extends DefaultMutableTreeNode {
    final JsonToken type;
    final String text;

    JsonTreeNode(String key, JsonToken type, String text) {
        super(key);
        this.type = type;
        this.text = text;
    }

    String key() {
        return (String) getUserObject();
    }

    String pathText() {
        if (isRoot()) return "$";
        StringBuilder path = new StringBuilder();
        for (Object part : getPath()) {
            JsonTreeNode current = (JsonTreeNode) part;
            if (current.isRoot()) continue;
            JsonTreeNode parent = (JsonTreeNode) current.getParent();
            if (parent.type == JsonToken.START_ARRAY) {
                path.append(current.key());
            } else if (current.key().matches("[a-zA-Z_$][a-zA-Z0-9_$]*")) {
                if (path.length() > 0) path.append('.');
                path.append(current.key());
            } else {
                path.append('[').append(new JsonPrimitive(current.key())).append(']');
            }
        }
        return path.toString();
    }

    String displayValue() {
        if (type == null || type == JsonToken.START_OBJECT) return "Object";
        if (type == JsonToken.START_ARRAY) return "Array";
        return type == JsonToken.VALUE_NULL ? "<null>" : text;
    }

    @Override
    public String toString() {
        if (type == null || !type.isScalarValue()) return key();
        return key() + " : " + (type == JsonToken.VALUE_STRING ? new JsonPrimitive(text).toString() : displayValue());
    }
}
