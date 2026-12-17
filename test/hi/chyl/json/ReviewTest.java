package hi.chyl.json;

import com.google.gson.JsonParseException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Collections;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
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

    @Test public void previousSearchIncludesStartAndEnd() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (String input : new String[]{"abc ABC", "abc ABC "}) {
                JTextArea area = new JTextArea(input);
                area.select(4, 7);
                assertTrue(MainView.findText(area, "abc", true, false, false));
                assertEquals(0, area.getSelectionStart());
                assertFalse(MainView.findText(area, "abc", true, false, false));
                assertFalse(MainView.findText(area, "", true, true, false));
            }
        });
    }
}
