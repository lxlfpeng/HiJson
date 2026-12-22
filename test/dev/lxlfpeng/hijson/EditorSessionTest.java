package dev.lxlfpeng.hijson;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class EditorSessionTest {
    @org.junit.Test
    public void roundTripsDraftsAndDetectsCorruption() throws Exception {
        Path directory = Files.createTempDirectory("hijson-session");
        Path file = directory.resolve("session.json");
        try {
            check(EditorSession.load(file) == null, "Persistence must be opt-in");
            EditorSession session = new EditorSession();
            session.tabs.add(new EditorSession.Tab("测试", "{\n  \"id\": null\n}"));
            session.tabs.add(new EditorSession.Tab("草稿", "  {\"x\": "));
            session.selectedIndex = 1;
            session.save(file);
            EditorSession loaded = EditorSession.load(file);
            check(loaded.selectedIndex == 1 && loaded.tabs.size() == 2, "Tab order or selection");
            check("测试".equals(loaded.tabs.get(0).title)
                    && "{\n  \"id\": null\n}".equals(loaded.tabs.get(0).text), "Formatted text");
            check("  {\"x\": ".equals(loaded.tabs.get(1).text), "Incomplete draft");

            new EditorSession().save(file);
            check(EditorSession.load(file).tabs.isEmpty(), "Closed tabs came back");
            for (String bad : Arrays.asList("", "{", "{\"tabs\":[null]}", "{\"tabs\":null}")) {
                byte[] bytes = bad.getBytes(StandardCharsets.UTF_8);
                Files.write(file, bytes);
                try {
                    EditorSession.load(file);
                    throw new AssertionError("Accepted damaged session");
                } catch (IOException expected) {
                    check(Arrays.equals(bytes, Files.readAllBytes(file)), "Overwrote damaged file");
                }
            }
            System.out.println("EditorSessionTest passed");
        } finally {
            Files.deleteIfExists(file);
            Files.delete(directory);
        }
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
