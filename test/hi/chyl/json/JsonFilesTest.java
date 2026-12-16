package hi.chyl.json;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class JsonFilesTest {
    @Rule public TemporaryFolder dir = new TemporaryFolder();

    @Test public void utf8RoundTripKeepsNewlinesAndRemovesOnlyLeadingBom() throws IOException {
        Path path = dir.newFile("中文.json").toPath();
        String text = "{\r\n  \"name\": \"中文🌿\ufeff\"\n}\n";
        JsonFiles.save(path, text);
        assertArrayEquals(text.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(path));
        Files.write(path, ("\ufeff" + text).getBytes(StandardCharsets.UTF_8));
        assertEquals(text, JsonFiles.read(path, StandardCharsets.UTF_8));
    }

    @Test public void gbkRequiresExplicitFallback() throws IOException {
        Path path = dir.newFile().toPath();
        String text = "{\"id\":\"中文\"}";
        Charset gbk = Charset.forName("GBK");
        Files.write(path, text.getBytes(gbk));
        assertThrows(CharacterCodingException.class, () -> JsonFiles.read(path, StandardCharsets.UTF_8));
        assertEquals(text, JsonFiles.read(path, gbk));
    }

    @Test public void cancellationAndIoErrorsAreNotSuccessfulWrites() throws IOException {
        assertNull(JsonFiles.selection(null, null));
        assertNull(JsonFiles.selection("/tmp", null));
        Path directory = dir.getRoot().toPath();
        assertThrows(IOException.class, () -> JsonFiles.read(directory.resolve("missing"), StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> JsonFiles.save(directory, "abc"));
        Path path = dir.newFile().toPath();
        Files.write(path, new byte[]{65});
        assertThrows(IOException.class, () -> JsonFiles.save(path, "\ud800"));
        assertArrayEquals(new byte[]{65}, Files.readAllBytes(path));
    }
}
