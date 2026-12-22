package dev.lxlfpeng.hijson;

import java.nio.charset.StandardCharsets;
import java.util.ResourceBundle;
import java.util.ServiceLoader;
import javax.xml.parsers.DocumentBuilderFactory;
import org.jdesktop.application.Application;
import org.junit.Test;
import static org.junit.Assert.*;

public class BrandingTest {
    @Test public void iconHasTransparentMarginsAndAnOpaqueCenter() {
        for (int size : new int[]{16, 32, 64, 256, 1024}) {
            var icon = AppIcon.image(size);
            assertEquals(size, icon.getWidth());
            assertEquals(size, icon.getHeight());
            assertEquals(0, icon.getRGB(0, 0) >>> 24);
            assertEquals(255, icon.getRGB(size / 2, size / 2) >>> 24);
        }
    }

    @Test public void appIdentityAndBuildAgree() throws Exception {
        var resources = ResourceBundle.getBundle("dev.lxlfpeng.hijson.resources.MainApp");
        var project = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse("pom.xml");
        assertEquals("HiJson", resources.getString("Application.name"));
        String id = MainApp.class.getPackageName();
        assertEquals("dev.lxlfpeng.hijson", id);
        assertEquals(id, resources.getString("Application.id"));
        assertEquals("lxlfpeng", resources.getString("Application.vendorId"));
        assertEquals("lxlfpeng", resources.getString("Application.vendor"));
        assertEquals(id, project.getElementsByTagName("groupId").item(0).getTextContent()
                + "." + project.getElementsByTagName("artifactId").item(0).getTextContent());
        assertEquals(MainApp.class.getName(), project.getElementsByTagName("mainClass").item(0).getTextContent());
        String script = java.nio.file.Files.readString(java.nio.file.Path.of("scripts/package.sh"));
        assertTrue(script.contains("--mac-package-identifier " + id + " "));
        assertTrue(script.contains("--main-class " + MainApp.class.getName() + " "));
        assertTrue(script.contains("--vendor " + resources.getString("Application.vendor") + " "));
        assertEquals(resources.getString("Application.name"), project.getElementsByTagName("finalName").item(0).getTextContent());
        assertEquals(project.getElementsByTagName("version").item(0).getTextContent(),
                resources.getString("Application.version"));
    }

    @Test public void serviceAndLauncherUseTheSameEntryPoint() throws Exception {
        String app = "dev.lxlfpeng.hijson.MainApp";
        try (var service = getClass().getResourceAsStream("/META-INF/services/" + Application.class.getName())) {
            assertNotNull(service);
            assertEquals(app, new String(service.readAllBytes(), StandardCharsets.UTF_8).strip());
        }
        assertTrue(ServiceLoader.load(Application.class).stream().anyMatch(p -> p.type().getName().equals(app)));
    }
}
