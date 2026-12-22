package dev.lxlfpeng.hijson;

import java.io.IOException;
import javax.swing.JOptionPane;
import org.jdesktop.application.Application;
import org.jdesktop.application.SingleFrameApplication;

public class MainApp extends SingleFrameApplication {
    @Override protected void startup() {
        var directory = getContext().getLocalStorage().getDirectory().toPath();
        try {
            LegacyProfile.importOnce(directory);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(null, "未能导入旧版设置，原文件已保留。\n" + ex.getMessage(),
                    "HiJson", JOptionPane.WARNING_MESSAGE);
        }
        Appearance appearance = new Appearance(directory);
        appearance.install();
        show(new MainView(this, appearance));
    }

    @Override protected void configureWindow(java.awt.Window root) {}

    public static MainApp getApplication() {
        return Application.getInstance(MainApp.class);
    }

    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name", "HiJson");
        System.setProperty("apple.eawt.quitStrategy", "CLOSE_ALL_WINDOWS");
        launch(MainApp.class, args);
    }
}
