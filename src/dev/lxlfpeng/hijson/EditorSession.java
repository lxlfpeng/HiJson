package dev.lxlfpeng.hijson;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** A session file exists only when the user has opted in. */
final class EditorSession {
    static final class Tab {
        final String title;
        final String text;
        final String openedAt;
        final Boolean automaticTitle;

        Tab(String title, String text) {
            this(TabTitle.now(title), text);
        }

        Tab(TabTitle title, String text) {
            this.title = title.display(LocalDate.now());
            this.text = text;
            this.openedAt = title.openedAt().toString();
            this.automaticTitle = title.name() == null;
        }

        TabTitle restoreTitle() {
            // Only legacy sessions lack the flag distinguishing custom names from defaults.
            boolean automatic = automaticTitle != null ? automaticTitle
                    : "Welcome!".equals(title) || "NewTab".equals(title);
            String name = automatic ? null : title;
            if (openedAt != null) {
                try {
                    return new TabTitle(LocalDateTime.parse(openedAt), name);
                } catch (DateTimeParseException ignored) {
                    // An invalid timestamp must not prevent recovery of the draft.
                }
            }
            return TabTitle.now(name);
        }
    }

    int selectedIndex;
    List<Tab> tabs = new ArrayList<Tab>();

    static EditorSession load(Path file) throws IOException {
        if (Files.notExists(file)) return null;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            EditorSession session = new Gson().fromJson(reader, EditorSession.class);
            if (session == null || session.tabs == null) {
                throw new IOException("Invalid session");
            }
            for (Tab tab : session.tabs) {
                if (tab == null || tab.title == null || tab.text == null) {
                    throw new IOException("Invalid tab");
                }
            }
            if (session.selectedIndex < 0 || session.selectedIndex >= session.tabs.size()) {
                session.selectedIndex = 0;
            }
            return session;
        } catch (JsonParseException ex) {
            throw new IOException("Cannot read session", ex);
        }
    }

    void save(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "session-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                new Gson().toJson(this, writer);
            }
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (JsonParseException ex) {
            throw new IOException("Cannot write session", ex);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
