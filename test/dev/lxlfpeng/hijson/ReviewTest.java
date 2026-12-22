package dev.lxlfpeng.hijson;

import com.google.gson.JsonParseException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Collections;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class ReviewTest {
    @Rule public TemporaryFolder dir = new TemporaryFolder();

    @Test public void duplicateKeysNeverDisappearSilently() {
        for (String json : new String[]{"{\"id\":1,\"id\":2}", "[{\"a\":null,\"\\u0061\":2}]"}) {
            assertThrows(JsonParseException.class, () -> JsonDocument.parse(json));
        }
    }

    @Test public void escapedSurrogatesCanStillBeSaved() throws Exception {
        String formatted = JsonDocument.parse("{\"x\":\"\\ud800a\\udc00🌱\"}").formatted;
        Path file = dir.newFile().toPath();
        JsonFiles.save(file, formatted);
        assertTrue(formatted.contains("\\ud800"));
        assertThrows(JsonParseException.class, () -> JsonDocument.parse("{\"\\ud800\":1}"));
        assertTrue(formatted.contains("a\\udc00🌱"));
        assertEquals(formatted, JsonDocument.parse(formatted).formatted);
    }

    @Test public void longNumbersKeepTheirSpelling() {
        String number = "-" + String.join("", Collections.nCopies(1100, "1")) + ".00e+5";
        assertEquals(number, JsonDocument.parse(number).formatted);
    }

    @Test public void overwriteKeepsExistingPermissions() throws Exception {
        Path file = dir.newFile().toPath();
        assumeTrue(Files.getFileAttributeView(file, PosixFileAttributeView.class) != null);
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-r-----"));
        JsonFiles.save(file, "[]");
        assertEquals("rw-r-----", PosixFilePermissions.toString(Files.getPosixFilePermissions(file)));
    }

    @Test public void searchIncludesStartAndEnd() throws Exception {
        for (String input : new String[]{"abc ABC", "abc ABC "}) {
            var results = JsonSearch.find(input, null, "abc", false, JsonSearch.Scope.TEXT, 0);
            assertEquals(2, results.total());
            assertEquals(0, results.hit(0).start());
            assertEquals(7, results.hit(1).end());
            assertEquals(0, JsonSearch.find(input, null, "", false, JsonSearch.Scope.TEXT, 0).total());
        }
    }
}
