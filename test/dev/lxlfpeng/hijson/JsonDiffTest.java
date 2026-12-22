package dev.lxlfpeng.hijson;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class JsonDiffTest {
    @Test public void alignsObjectFieldsAndComparesNumbersWithoutRounding() {
        var diff = JsonDiff.compare("""
                {"b":{"x":1.000,"y":"a"},"a":-0}
                """, """
                {"a":0.0,"b":{"y":"\\u0061","x":1e0}}
                """, false);
        assertTrue(diff.changes.isEmpty());
        var rows = diff.visible(false);
        assertEquals("  \"b\": {", rows.get(1).left().text());
        assertEquals(rows.get(1).left().text(), rows.get(1).right().text());
        assertEquals("    \"x\": 1e0,", rows.get(2).right().text());
        assertEquals(1, JsonDiff.compare("9007199254740992","9007199254740993",false).modified);
        assertEquals(1, JsonDiff.compare("1","\"1\"",false).modified);
    }

    @Test public void countsEachChangedFieldOnceAndKeepsNullDistinctFromMissing() {
        var diff = JsonDiff.compare("""
                {"user":{"a.b":false,"old":null,"same":0}}
                """, """
                {"user":{"same":0,"a.b":true,"new":{"id":1,"tags":[]}}}
                """, false);
        assertEquals(1, diff.added);
        assertEquals(1, diff.removed);
        assertEquals(1, diff.modified);
        assertEquals(List.of("user[\"a.b\"]", "user.old", "user.new"),
                diff.changes.stream().map(row -> row.path(true)).toList());
        var rows = diff.visible(true);
        assertTrue(rows.stream().noneMatch(r -> r.left().text().contains("same")));
        assertTrue(rows.stream().anyMatch(r -> r.right().text().contains("\"id\": 1")));
        assertTrue(rows.stream().anyMatch(r -> r.right().text().contains("\"user\"")));
    }

    @Test public void orderedInsertionDoesNotTurnLaterItemsIntoModifications() {
        var diff = JsonDiff.compare("[1,2,3]", "[1,0,2,3]", false);
        assertEquals(1, diff.added);
        assertEquals(1, diff.changes.size());
        assertEquals("[1]", diff.changes.getFirst().path(false));
        assertFalse(JsonDiff.compare("[1,2]", "[2,1]", false).changes.isEmpty());
    }

    @Test public void unorderedArraysMatchNestedValuesAndRespectMultiplicity() {
        String left = "[{\"id\":1,\"v\":[2,3]},null,1,1]";
        String right = "[1.0,null,1,{\"v\":[3,2],\"id\":1}]";
        assertTrue(JsonDiff.compare(left, right, true).changes.isEmpty());
        var diff = JsonDiff.compare(left, "[1,null,{\"id\":1,\"v\":[3,2]}]", true);
        assertEquals(1, diff.removed);
        assertEquals(1, diff.changes.size());
        assertEquals(1, JsonDiff.compare("[1,1,2]", "[2,2,1]", true).modified);
        assertEquals(1, JsonDiff.compare("[]","{}",true).modified);
    }

    @Test public void pathsUseOriginalIndicesAfterRealignmentAndNavigationReopensAncestors() {
        var diff = JsonDiff.compare("[{\"x\":0},{\"x\":1}]", "[{\"x\":1},{\"x\":2}]", true);
        assertEquals(1, diff.changes.size());
        assertEquals("[0].x", diff.changes.getFirst().path(true));
        assertEquals("[1].x", diff.changes.getFirst().path(false));
        diff.foldAll(true);
        assertEquals(1, diff.visible(false).size());
        assertTrue(diff.reveal(0));
        var rows = diff.visible(false);
        assertTrue(rows.get(diff.changes.getFirst().index).left().text().contains("\"x\": 0"));
    }

    @Test public void reportsSideAndLocationForInvalidJson() {
        var left = assertThrows(JsonDiff.Invalid.class, () -> JsonDiff.compare("{\n\"x\":1,\n\"x\":2}", "{}", false));
        assertTrue(left.original);
        assertTrue(left.getMessage().contains("重复"));
        assertTrue(left.getMessage().contains("第 3 行"));
        var right = assertThrows(JsonDiff.Invalid.class, () -> JsonDiff.compare("[]", "{}\n{}", false));
        assertFalse(right.original);
        assertTrue(right.getMessage().contains("第 2 行"));
    }

    @Test public void comparesNumbersBeyondDecimalScaleLimits() {
        assertTrue(JsonDiff.compare("1e2147483649", "10e2147483648", false).changes.isEmpty());
        assertTrue(JsonDiff.compare("0", "-0.0e-2147483650", false).changes.isEmpty());
        assertEquals(1, JsonDiff.compare("1e2147483649", "1e2147483648", false).modified);
    }

    @Test public void foldedBranchesIndicateHiddenChangesWithoutMarkingUnchangedSiblings() {
        var diff = JsonDiff.compare("{\"changed\":{\"v\":0},\"same\":[0]}",
                "{\"changed\":{\"v\":1},\"same\":[0]}", false);
        diff.foldAll(true);
        diff.reveal(0);
        diff.visible(false);
        diff.displayed.get(1).folded = true;
        var rows = diff.visible(false);
        assertTrue(rows.get(1).changed());
        assertFalse(rows.get(2).changed());
        assertEquals(1, diff.changes.size());
    }

    @Test public void renderingTypeChangesAndEscapedKeysPreservesBothValues() {
        String a = "{\"a\\\"b\":{\"x\":null},\"z\":[],\"old\":0}";
        String b = "{\"a\\\"b\":\"x\\ny\",\"z\":[{},true],\"new\":false}";
        var diff = JsonDiff.compare(a, b, false);
        var rows = diff.visible(false);
        StringBuilder first = new StringBuilder(), second = new StringBuilder();
        for (var row : rows) {
            first.append(row.left().text()).append('\n');
            second.append(row.right().text()).append('\n');
        }
        assertEquals(JsonDocument.parse(a).formatted, JsonDocument.parse(first.toString()).formatted);
        assertEquals(JsonDocument.parse(b).formatted, JsonDocument.parse(second.toString()).formatted);
    }
}
