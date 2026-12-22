package dev.lxlfpeng.hijson;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** A null name means the tab follows its opening date. */
record TabTitle(LocalDateTime openedAt, String name) {
    private static final DateTimeFormatter TODAY = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter YESTERDAY = DateTimeFormatter.ofPattern("'昨天 'HH:mm");
    private static final DateTimeFormatter OTHER = DateTimeFormatter.ofPattern("MM-dd HH:mm");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    static TabTitle now(String name) {
        return new TabTitle(LocalDateTime.now().withNano(0), name);
    }

    TabTitle renamed(String name) {
        return new TabTitle(openedAt, name);
    }

    String display(LocalDate today) {
        if (name != null) return name;
        LocalDate day = openedAt.toLocalDate();
        if (day.equals(today)) return TODAY.format(openedAt);
        if (day.equals(today.minusDays(1))) return YESTERDAY.format(openedAt);
        return OTHER.format(openedAt);
    }

    String tooltip() {
        return FULL.format(openedAt);
    }

    String jsonFileName() {
        String base = name == null ? "" : name.strip().replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        if (base.isEmpty() || base.equals(".") || base.equals("..")) base = FILE.format(openedAt);
        return JsonFiles.withJsonExtension(base);
    }
}
