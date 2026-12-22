package dev.lxlfpeng.hijson;

import org.junit.Test;
import static dev.lxlfpeng.hijson.JsonSearch.Scope.*;
import static org.junit.Assert.*;

public class JsonSearchTest {
    @Test public void linksEachOccurrenceInOrderAcrossArraysAndNestedKeys() throws Exception {
        for (var op : new JsonDocument.Operation[]{JsonDocument.Operation.PREVIEW, JsonDocument.Operation.FORMAT}) {
            var doc = JsonDocument.transform("[{\"a:\\\"id\":{\"id\":1}, \"id\":99}, {\"ID\":\"id\"}]", op);
            var hits = JsonSearch.find(doc.formatted, doc.root, "id", false, ALL, 0);
            assertEquals(5, hits.total());
            int offset = 0;
            for (int i = 0; i < 5; i++) {
                var hit = hits.hit(i);
                assertEquals(doc.formatted.toLowerCase().indexOf("id", offset), hit.start());
                assertEquals(hit.start() + 2, hit.end());
                offset = hit.end();
            }
            assertEquals("a:\"id", hits.hit(0).node().key());
            assertEquals("1", hits.hit(1).node().text);
            assertEquals("99", hits.hit(2).node().text);
            assertSame(hits.hit(3).node(), hits.hit(4).node());
            assertEquals(4, JsonSearch.find(doc.formatted, doc.root, "id", false, NODE, 0).total());
            assertEquals(4, JsonSearch.find(doc.formatted, doc.root, "id", true, ALL, 0).total());
        }
    }

    @Test public void textWorksOnDraftsAndCanCrossTokenBoundaries() throws Exception {
        var doc = JsonDocument.parse("{\"id\":null}");
        assertNull(JsonSearch.find(doc.formatted, doc.root, "id", false, TEXT, 0).hit(0).node());
        assertEquals("null", JsonSearch.find(doc.formatted, doc.root, "id\": n", false, ALL, 0).hit(0).node().text);
        assertEquals(1, JsonSearch.find("{id", null, "id", true, ALL, 0).total());
        assertEquals(0, JsonSearch.find("{id", null, "id", true, NODE, 0).total());
    }

    @Test public void decodedNodeAndEscapedSourceBothWork() throws Exception {
        var doc = JsonDocument.transform("{\"a\":\"\\u5f20三\"}", JsonDocument.Operation.PREVIEW);
        for (var scope : new JsonSearch.Scope[]{NODE, ALL}) {
            var hit = JsonSearch.find(doc.formatted, doc.root, "张三", false, scope, 0).hit(0);
            assertEquals("a", hit.node().key());
            assertTrue(doc.formatted.substring(hit.start(), hit.end()).contains("\\u5f20三"));
        }
        assertEquals(0, JsonSearch.find(doc.formatted, doc.root, "张三", false, TEXT, 0).total());
    }

    @Test public void mixedEscapedAndLiteralMatchesUseExactSourceOffsets() throws Exception {
        String text = "{\"x\\u5f20\":\"\\n\\u5f20张\\u5f20\"}";
        var doc = JsonDocument.transform(text, JsonDocument.Operation.PREVIEW);
        var hits = JsonSearch.find(text, doc.root, "张", false, ALL, 0);
        assertEquals(4, hits.total());
        int cursor = 0;
        for (String expected : new String[]{"\\u5f20", "\\u5f20", "张", "\\u5f20"}) {
            var hit = hits.hit(cursor++);
            assertEquals(expected, text.substring(hit.start(), hit.end()));
            assertSame(doc.root.getChildAt(0), hit.node());
        }
        var nodes = JsonSearch.find(text, doc.root, "张", false, NODE, 0);
        assertEquals(1, nodes.total());
        assertEquals(text.indexOf("\\u5f20"), nodes.hit(0).start());
        assertEquals(1, JsonSearch.find(text, doc.root, "张", false, TEXT, 0).total());
    }

    @Test public void nodeMatchSkipsEscapeSyntaxAndMapsSupplementaryCharacters() throws Exception {
        String text = "[\"\\nname\", \"\\ud83c\\udf31枝\"]";
        var doc = JsonDocument.transform(text, JsonDocument.Operation.PREVIEW);
        var letter = JsonSearch.find(text, doc.root, "n", false, NODE, 0).hit(0);
        assertEquals(text.indexOf("name"), letter.start());
        var pair = JsonSearch.find(text, doc.root, "🌱枝", false, ALL, 0).hit(0);
        assertEquals("\\ud83c\\udf31枝", text.substring(pair.start(), pair.end()));
    }

    @Test public void frequentMatchesAreCountedWithoutKeepingEveryHit() throws Exception {
        var results = JsonSearch.find("ab".repeat(100000), null, "a", true, ALL, 99999);
        assertEquals(100000, results.total());
        assertEquals(199998, results.hit(99999).start());
        assertNull(results.hit(0));
    }
}
