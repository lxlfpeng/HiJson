package hi.chyl.json;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.google.gson.FormattingStyle;
import com.google.gson.JsonSyntaxException;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.io.StringWriter;
import java.util.concurrent.CancellationException;

/** Parse directly into the preview tree, keeping number literals as written. */
final class JsonDocument {
    private static final JsonFactory FACTORY = JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(JsonFactory.Feature.INTERN_FIELD_NAMES)
            .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(255)
                    .maxNumberLength(Integer.MAX_VALUE).maxStringLength(Integer.MAX_VALUE)
                    .maxNameLength(Integer.MAX_VALUE).build())
            .build();
    private static final FormattingStyle PRETTY = FormattingStyle.PRETTY.withIndent("    ");

    final String formatted;
    final JsonTreeNode root;

    private JsonDocument(String formatted, JsonTreeNode root) {
        this.formatted = formatted;
        this.root = root;
    }

    static JsonDocument parse(String text) {
        return parse(text, true);
    }

    static JsonDocument parse(String text, boolean format) {
        try (JsonParser parser = FACTORY.createParser(text)) {
            if (parser.nextToken() == null) throw new JsonSyntaxException("请输入 JSON 内容");
            JsonTreeNode root = read(parser, "JSON");
            if (parser.nextToken() != null) throw new JsonSyntaxException("只能输入一个 JSON 值");
            return new JsonDocument(format ? serialize(root, true) : text, root);
        } catch (JsonProcessingException ex) {
            String message = ex.getOriginalMessage();
            if (message.startsWith("Duplicate field ")) {
                message = "同一对象中有重复的键 " + message.substring("Duplicate field ".length()) + "，已保留原文。";
            }
            if (ex.getLocation() != null) {
                message += "\n第 " + ex.getLocation().getLineNr() + " 行，第 " + ex.getLocation().getColumnNr() + " 列";
            }
            throw new JsonSyntaxException(message, ex);
        } catch (IOException ex) {
            throw new JsonSyntaxException(ex);
        }
    }

    private static JsonTreeNode read(JsonParser parser, String key) throws IOException {
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
        JsonToken type = parser.currentToken();
        JsonTreeNode node = new JsonTreeNode(key, type, type.isScalarValue() ? parser.getText() : null);
        if (type == JsonToken.START_OBJECT) {
            while (parser.nextToken() != JsonToken.END_OBJECT) {
                String name = parser.currentName();
                parser.nextToken();
                node.add(read(parser, name));
            }
        } else if (type == JsonToken.START_ARRAY) {
            while (parser.nextToken() != JsonToken.END_ARRAY) {
                node.add(read(parser, "[" + node.getChildCount() + "]"));
            }
        }
        return node;
    }

    static String serialize(JsonTreeNode node, boolean pretty) {
        StringWriter buffer = new StringWriter();
        try (JsonWriter writer = new JsonWriter(buffer)) {
            if (pretty) writer.setFormattingStyle(PRETTY);
            write(writer, node);
        } catch (IOException ex) {
            throw new AssertionError(ex); // In-memory writer.
        }
        return escapeSurrogates(buffer.toString());
    }

    private static void write(JsonWriter writer, JsonTreeNode node) throws IOException {
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
        if (node.type == JsonToken.VALUE_STRING) {
            writer.value(node.text);
        } else if (node.type.isScalarValue()) {
            // Keep the original spelling of numbers, including -0 and exponent notation.
            writer.jsonValue(node.text);
        } else {
            boolean object = node.type == JsonToken.START_OBJECT;
            if (object) writer.beginObject(); else writer.beginArray();
            for (int i = 0; i < node.getChildCount(); i++) {
                JsonTreeNode child = (JsonTreeNode) node.getChildAt(i);
                if (object) writer.name(child.key());
                write(writer, child);
            }
            if (object) writer.endObject(); else writer.endArray();
        }
    }

    // An isolated UTF-16 surrogate must remain an escape to be writable as UTF-8.
    static String escapeSurrogates(String text) {
        StringBuilder result = null;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!Character.isSurrogate(c)) continue;
            if (i + 1 < text.length() && Character.isSurrogatePair(c, text.charAt(i + 1))) {
                i++;
                continue;
            }
            if (result == null) result = new StringBuilder(text.length());
            result.append(text, start, i).append("\\u").append(Integer.toHexString(c));
            start = i + 1;
        }
        return result == null ? text : result.append(text, start, text.length()).toString();
    }
}
