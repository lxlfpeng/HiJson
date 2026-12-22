import dev.lxlfpeng.hijson.AppIcon;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Run on macOS after the Maven build with java -cp target/HiJson.jar scripts/ExportIcons.java */
class ExportIcons {
    public static void main(String[] args) throws Exception {
        Path dir = args.length == 0 ? Path.of("scripts/icons") : Path.of(args[0]);
        String platform = args.length == 0 ? "all" : args[1];
        Files.createDirectories(dir);
        if (platform.equals("all") || platform.startsWith("Linux-"))
            ImageIO.write(AppIcon.image(512), "png", dir.resolve("hijson.png").toFile());
        if (platform.equals("all") || platform.startsWith("Windows-")) windows(dir);
        if (platform.equals("all") || platform.startsWith("macOS-")) mac(dir);
    }

    private static void windows(Path dir) throws Exception {
        int[] sizes = {16, 20, 24, 32, 40, 48, 64, 128, 256};
        var header = ByteBuffer.allocate(6 + 16 * sizes.length).order(ByteOrder.LITTLE_ENDIAN);
        header.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        var images = new ByteArrayOutputStream();
        for (int size : sizes) {
            int offset = images.size();
            ImageIO.write(AppIcon.image(size), "png", images);
            // ICO encodes 256 as a zero byte.
            header.put((byte) size).put((byte) size).putShort((short) 0);
            header.putShort((short) 1).putShort((short) 32);
            header.putInt(images.size() - offset).putInt(header.capacity() + offset);
        }
        try (var out = Files.newOutputStream(dir.resolve("hijson.ico"))) {
            out.write(header.array());
            images.writeTo(out);
        }
    }

    private static void mac(Path dir) throws Exception {
        var icons = Files.createTempDirectory("hijson-icons").resolve("hijson.iconset");
        Files.createDirectory(icons);
        for (int size : new int[]{16, 32, 128, 256, 512}) {
            for (int density : new int[]{1, 2}) {
                var canvas = AppIcon.image(size * density);
                String name = "icon_" + size + "x" + size + (density == 2 ? "@2x" : "") + ".png";
                ImageIO.write(canvas, "png", icons.resolve(name).toFile());
            }
        }
        int status = new ProcessBuilder("iconutil", "-c", "icns", "-o", dir.resolve("hijson.icns").toString(),
                icons.toString()).inheritIO().start().waitFor();
        if (status != 0) throw new IllegalStateException("iconutil failed");
        try (var files = Files.list(icons)) {
            for (var file : files.toList()) Files.delete(file);
        }
        Files.delete(icons);
        Files.delete(icons.getParent());
    }
}
