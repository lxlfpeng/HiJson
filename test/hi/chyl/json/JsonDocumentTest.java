package hi.chyl.json;

import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import org.junit.Test;
import static org.junit.Assert.*;

public class JsonDocumentTest {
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
