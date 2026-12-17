package hi.chyl.json;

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

final class JsonFiles {
    private JsonFiles() {}

    static Path selection(String directory, String file) {
        return file == null || file.isEmpty() ? null : new File(directory, file).toPath();
    }

    static String read(Path path, Charset charset) throws IOException {
        ByteBuffer bytes = ByteBuffer.wrap(Files.readAllBytes(path));
        String text = charset.newDecoder().decode(bytes).toString();
        return text.startsWith("\ufeff") ? text.substring(1) : text;
    }

    static void save(Path path, String text) throws IOException {
        // Write beside the target so encoding or disk errors cannot truncate the original.
        Path target = Files.exists(path) ? path.toRealPath() : path.toAbsolutePath();
        if (Files.isDirectory(target)) throw new IOException("不能覆盖文件夹 " + target);
        Path temp = Files.createTempFile(target.getParent(), ".hijson-", ".tmp");
        try {
            try (BufferedWriter out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                out.write(text);
            }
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
