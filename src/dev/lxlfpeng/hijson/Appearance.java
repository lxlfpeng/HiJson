package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.Theme;

final class Appearance {
    private final Path darkMode;
    private static final Theme LIGHT = loadTheme("idea");
    private static final Theme DARK = loadTheme("dark");

    Appearance(Path directory) {
        darkMode = directory.resolve("dark-mode");
    }

    boolean isDark() {
        return Files.isRegularFile(darkMode);
    }

    void install() {
        if (isDark()) FlatDarkLaf.setup();
        else FlatLightLaf.setup();
    }

    void select(boolean dark) throws IOException {
        if (dark) {
            Files.createDirectories(darkMode.getParent());
            Files.write(darkMode, new byte[0]);
        } else {
            Files.deleteIfExists(darkMode);
        }
        install();
        FlatLaf.updateUI();
    }

    static void applyEditor(RSyntaxTextArea editor) {
        (FlatLaf.isLafDark() ? DARK : LIGHT).apply(editor);
    }

    private static Theme loadTheme(String name) {
        String resource = "/org/fife/ui/rsyntaxtextarea/themes/" + name + ".xml";
        try (InputStream in = Theme.class.getResourceAsStream(resource)) {
            return Theme.load(in);
        } catch (IOException ex) {
            throw new IllegalStateException(resource, ex);
        }
    }
}
