package hi.chyl.json;

import com.google.gson.FormattingStyle;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonSyntaxException;
import com.google.gson.Strictness;
import java.util.concurrent.CancellationException;

/** Construct a complete result off the EDT before publishing it to a tab. */
final class JsonDocument {
    static final Gson PRETTY = new GsonBuilder().disableHtmlEscaping().serializeNulls()
            .setStrictness(Strictness.STRICT)
            .setFormattingStyle(FormattingStyle.PRETTY.withIndent("    ")).create();

    final String formatted;
    final JsonTreeNode root;

    private JsonDocument(String formatted, JsonElement value) {
        this.formatted = formatted;
        this.root = new JsonTreeNode("JSON", value);
    }

    static JsonDocument parse(String text) {
        return parse(text, true);
    }

    static JsonDocument parse(String text, boolean format) {
        JsonElement value = PRETTY.fromJson(text, JsonElement.class);
        if (value == null) throw new JsonSyntaxException("请输入 JSON 内容");
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
        return new JsonDocument(format ? PRETTY.toJson(value) : text, value);
    }
}
