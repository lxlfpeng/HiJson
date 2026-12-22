package dev.lxlfpeng.hijson;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.util.Locale;
import java.util.function.Predicate;

final class JsonFiles {
    private JsonFiles() {}

    static Path selection(String directory, String file) {
        return file == null || file.isEmpty() ? null : new File(directory, file).toPath();
    }

    static String withJsonExtension(String name) {
        return name.toLowerCase(Locale.ROOT).endsWith(".json") ? name : name + ".json";
    }

    static Path jsonTarget(Path selected, Predicate<Path> confirmOverwrite) {
        if (selected == null) return null;
        Path target = selected.resolveSibling(withJsonExtension(selected.getFileName().toString()));
        // The native save dialog only checked the name that the user entered.
        if (!target.equals(selected) && Files.exists(target) && !confirmOverwrite.test(target)) return null;
        return target;
    }

    static String read(Path path, Charset charset) throws IOException {
        ByteBuffer bytes = ByteBuffer.wrap(Files.readAllBytes(path));
        String text = charset.newDecoder().decode(bytes).toString();
        return text.startsWith("\ufeff") ? text.substring(1) : text;
    }

    static void save(Path path, String text) throws IOException {
        writeAtomically(path, temp -> {
            try (BufferedWriter out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                out.write(text);
            }
        });
    }

    interface Writer {
        void write(Path file) throws IOException;
    }

    static void writeAtomically(Path path, Writer writer) throws IOException {
        // Write beside the target so encoding or disk errors cannot truncate the original.
        Path target = Files.exists(path) ? path.toRealPath() : path.toAbsolutePath();
        if (Files.isDirectory(target)) throw new IOException("不能覆盖文件夹 " + target);
        Path temp = Files.createTempFile(target.getParent(), ".hijson-", ".tmp");
        try {
            writer.write(temp);
            if (Files.exists(target) && Files.getFileAttributeView(target, PosixFileAttributeView.class) != null) {
                Files.setPosixFilePermissions(temp, Files.getPosixFilePermissions(target));
            }
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
