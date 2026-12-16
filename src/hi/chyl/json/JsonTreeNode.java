package hi.chyl.json;

import com.google.gson.JsonElement;
import java.util.Map;
import java.util.concurrent.CancellationException;
import javax.swing.tree.DefaultMutableTreeNode;

/** Keep the original key and value independent of the rendered tree label. */
final class JsonTreeNode extends DefaultMutableTreeNode {
    final JsonElement value;

    JsonTreeNode(String key, JsonElement value) {
        super(key);
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
        this.value = value;
        if (value == null) return; // Empty preview before the first parse.
        if (value.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : value.getAsJsonObject().entrySet()) {
                add(new JsonTreeNode(entry.getKey(), entry.getValue()));
            }
        } else if (value.isJsonArray()) {
            int index = 0;
            for (JsonElement item : value.getAsJsonArray()) {
                add(new JsonTreeNode(Kit.fkey(index++), item));
            }
        }
    }

    String key() {
        return (String) getUserObject();
    }

    String displayValue() {
        if (value == null || value.isJsonObject()) return Kit.object;
        if (value.isJsonArray()) return Kit.array;
        if (value.isJsonNull()) return "<null>";
        return value.getAsString();
    }

    @Override
    public String toString() {
        if (value == null || value.isJsonObject() || value.isJsonArray()) return key();
        return key() + Kit.split + (value.isJsonNull() ? "<null>" : value.toString());
    }
}
