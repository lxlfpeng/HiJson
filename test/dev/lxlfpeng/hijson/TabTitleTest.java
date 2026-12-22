package dev.lxlfpeng.hijson;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class TabTitleTest {
    @Rule public TemporaryFolder directory = new TemporaryFolder();

    private final LocalDateTime opened = LocalDateTime.of(2026, 12, 31, 23, 5, 7);
    private final LocalDate day = opened.toLocalDate();

    @Test public void suggestedJsonNameUsesOpeningTimeOrSafeCustomName() {
        TabTitle title = new TabTitle(opened, null);
        assertEquals("2026-12-31_23-05-07.json", title.jsonFileName());
        assertEquals("请求参数.json", title.renamed("请求参数").jsonFileName());
        assertEquals("orders.JSON", title.renamed("orders.JSON").jsonFileName());
        assertEquals("a_b_c_d.json", title.renamed("a/b:c\\d").jsonFileName());
    }

    @Test public void calendarDayChangesOnlyTheShortTitle() {
        TabTitle title = new TabTitle(opened, null);
        assertEquals("23:05:07", title.display(day));
        assertEquals("昨天 23:05", title.display(day.plusDays(1)));
        assertEquals("12-31 23:05", title.display(day.plusDays(2)));
        assertEquals("2026-12-31 23:05:07", title.tooltip());
    }

    @Test public void sessionKeepsOpeningTimeAndDistinguishesRenamedTabs() throws Exception {
        Path file = directory.newFile().toPath();
        EditorSession session = new EditorSession();
        TabTitle title = new TabTitle(opened, null);
        session.tabs.add(new EditorSession.Tab(title, "draft"));
        session.tabs.add(new EditorSession.Tab(title.renamed("23:05:07"), "other"));
        session.tabs.add(new EditorSession.Tab(title.renamed("NewTab"), "custom"));
        session.save(file);
        var saved = EditorSession.load(file).tabs;
        assertEquals("昨天 23:05", saved.get(0).restoreTitle().display(day.plusDays(1)));
        assertEquals("23:05:07", saved.get(1).restoreTitle().display(day.plusDays(1)));
        assertEquals("NewTab", saved.get(2).restoreTitle().display(day.plusDays(2)));
        assertEquals(title.tooltip(), saved.get(1).restoreTitle().tooltip());
    }

    @Test public void oldSessionsKeepFileNamesAndReplaceDefaultLabels() throws Exception {
        Path file = directory.newFile().toPath();
        Files.writeString(file, """
                {"tabs":[{"title":"Welcome!","text":""},{"title":"NewTab","text":""},
                         {"title":"orders.json","text":"{}"}]}
                """);
        var saved = EditorSession.load(file).tabs;
        assertNull(saved.get(0).restoreTitle().name());
        assertNull(saved.get(1).restoreTitle().name());
        assertEquals("orders.json", saved.get(2).restoreTitle().display(day));
    }

    @Test public void invalidOpeningTimeDoesNotBlockOtherDrafts() throws Exception {
        Path file = directory.newFile().toPath();
        Files.writeString(file, """
                {"selectedIndex":1,"tabs":[
                  {"title":"09:00:00","text":"draft","openedAt":"bad","automaticTitle":true},
                  {"title":"NewTab","text":"custom","openedAt":"2026-02-30T12:30:00","automaticTitle":false},
                  {"title":"23:05:07","text":"other","openedAt":"2026-12-31T23:05:07","automaticTitle":true},
                  {"title":"Welcome!","text":"missing time","automaticTitle":false}]}
                """);
        EditorSession session = EditorSession.load(file);
        assertEquals(1, session.selectedIndex);
        assertEquals("draft", session.tabs.get(0).text);
        assertNull(session.tabs.get(0).restoreTitle().name());
        assertEquals("NewTab", session.tabs.get(1).restoreTitle().name());
        assertEquals("昨天 23:05", session.tabs.get(2).restoreTitle().display(day.plusDays(1)));
        assertEquals("Welcome!", session.tabs.get(3).restoreTitle().name());
    }
}
