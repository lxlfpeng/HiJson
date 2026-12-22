package dev.lxlfpeng.hijson;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Copy only the opted-in JSON session and theme before creating a new HiJson profile. */
final class LegacyProfile {
    private LegacyProfile() {}

    static Path previous(Path directory) {
        Path json;
        Path tools;
        if (directory.endsWith(Path.of("lxlfpeng", "dev.lxlfpeng.hijson"))) {
            // Windows includes the vendor in the profile path. Read the old path only for migration.
            Path vendor = directory.getParent();
            json = vendor.resolveSibling("chylg").resolve("HiJson");
            tools = vendor.resolveSibling("hitools").resolve("HiTools");
        } else {
            String prefix = directory.getFileName().toString().startsWith(".") ? "." : "";
            json = directory.resolveSibling(prefix + "HiJson");
            tools = directory.resolveSibling(prefix + "HiTools");
        }
        // A profile without a session can mean the user explicitly disabled restoration.
        return Files.notExists(json) ? tools : json;
    }

    static void importOnce(Path directory) throws IOException {
        // An existing directory also covers users who turned session restore off.
        if (!Files.notExists(directory)) return;
        Path legacy = previous(directory);
        Path session = legacy.resolve("session.json");
        boolean dark = Files.isRegularFile(legacy.resolve("dark-mode"));
        if (!dark && !Files.isRegularFile(session)) return;

        Files.createDirectories(directory.getParent());
        Path staging = Files.createTempDirectory(directory.getParent(), ".hijson-import-");
        try {
            if (dark) Files.createFile(staging.resolve("dark-mode"));
            if (Files.isRegularFile(session)) {
                Files.copy(session, staging.resolve("session.json"));
                EditorSession.load(staging.resolve("session.json"));
            }
            try {
                Files.move(staging, directory);
            } catch (FileAlreadyExistsException concurrentLaunch) {
                // A different instance initialized the profile first.
            }
        } finally {
            Files.deleteIfExists(staging.resolve("session.json"));
            Files.deleteIfExists(staging.resolve("dark-mode"));
            Files.deleteIfExists(staging);
        }
    }
}
