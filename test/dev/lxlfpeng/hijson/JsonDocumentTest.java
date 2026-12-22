package dev.lxlfpeng.hijson;

import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import org.junit.Test;
import static org.junit.Assert.*;
import static dev.lxlfpeng.hijson.JsonDocument.Operation.*;

public class JsonDocumentTest {
    @Test public void compactKeepsStringsNullAndNumberLiterals() {
        String input = " [\n { \"k\" : \"a  b\\n\\\"c\", \"n\": null },\n -0, 1.200e+04 ] ";
        JsonDocument doc = JsonDocument.transform(input, COMPACT);
        assertEquals("[{\"k\":\"a  b\\n\\\"c\",\"n\":null},-0,1.200e+04]", doc.formatted);
        assertEquals(3, doc.root.getChildCount());
        assertThrows(JsonParseException.class, () -> JsonDocument.transform("{\"id\":1,\"id\":2}", COMPACT));
    }

    @Test public void escapeAndUnescapeExactlyOneLayer() {
        String json = "{\"name\":\"张三\"}";
        String escaped = "{\\\"name\\\":\\\"张三\\\"}";
        assertEquals(escaped, JsonDocument.transform(json, ESCAPE).formatted);
        assertEquals(json, JsonDocument.transform(escaped, UNESCAPE).formatted);
        assertEquals(json, JsonDocument.transform("\"" + escaped + "\"", UNESCAPE).formatted);
        for (String original : new String[]{"\n{\n\t\"path\": \"C:\\\\temp\\\\x\", \"s\": \"\\n\\\"🌱<>&\\u0041\"\n}\n",
                "\"text\"", "[true, 1, null]", " 42 ", "{\"s\":\"\\ud800\"}"}) {
            String encoded = JsonDocument.transform(original, ESCAPE).formatted;
            assertFalse(encoded.contains("\n"));
            assertEquals(original, JsonDocument.transform(encoded, UNESCAPE).formatted);
        }
    }

    @Test public void invalidEscapesAndInvalidResultsAreRejected() {
        for (String invalid : new String[]{"{\\\"key\\\":\\q}", "{\\\"key\\\":}", "{\"s\":\"a\\nb\"}", "\\", "\\uZZZZ"}) {
            assertThrows(invalid, JsonParseException.class, () -> JsonDocument.transform(invalid, UNESCAPE));
        }
    }

    @Test public void unescapeRetainsPastedLineBreaksAndIndentation() {
        String fragment = "{\r\n\t\\\"name\\\":\\\"张三\\\"\r\n}\n";
        assertEquals("{\r\n\t\"name\":\"张三\"\r\n}\n", JsonDocument.transform(fragment, UNESCAPE).formatted);
        assertThrows(JsonParseException.class, () -> JsonDocument.transform("\\\"a\nb\\\"", UNESCAPE));
    }

    @Test public void escapeValidatesTheEntireInputWithoutReturningAPreview() {
        for (String invalid : new String[]{"", "[{\"id\":1,\"id\":2}]", "[\"\\q\"]", "[1", "[] []", "1 2"}) {
            assertThrows(invalid, JsonParseException.class, () -> JsonDocument.transform(invalid, ESCAPE));
        }
        String dense = "[" + "0,".repeat(500_000) + "0]";
        JsonDocument result = JsonDocument.transform(dense, ESCAPE);
        assertEquals(dense, result.formatted);
        assertNull(result.root.type);
        assertEquals(0, result.root.getChildCount());
    }

    @Test public void formattingRoundTripsEscapesAndNumbers() {
        String input = "{\"quote\":\"a\\\"b\\nc\",\"path\":\"C:\\\\temp\\\\x\","
                + "\"a : b\":[null,true,12345678901234567890123456789,\"🌱<>&\\t\"]}";
        JsonDocument doc = JsonDocument.parse(input);
        assertEquals(JsonParser.parseString(input), JsonParser.parseString(doc.formatted));
        assertTrue(doc.formatted.contains("a\\\"b\\nc"));
        assertTrue(doc.formatted.contains("C:\\\\temp\\\\x"));
        assertTrue(doc.formatted.contains("12345678901234567890123456789"));
        assertEquals(doc.formatted, JsonDocument.parse(doc.formatted).formatted);
        assertEquals(3, doc.root.getChildCount());
    }

    @Test public void handlesRootValuesAndRejectsBadInput() {
        assertEquals("null", JsonDocument.parse("null").formatted);
        assertEquals(1, JsonDocument.parse("[{\"id\":1}]").root.getChildCount());
        for (String bad : new String[]{"", "  ", "{", "{\"id\":}", "{} {}", "\"a\nb\""}) {
            assertThrows(bad, JsonParseException.class, () -> JsonDocument.parse(bad));
        }
    }
}
