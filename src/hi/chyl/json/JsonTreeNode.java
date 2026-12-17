package hi.chyl.json;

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
