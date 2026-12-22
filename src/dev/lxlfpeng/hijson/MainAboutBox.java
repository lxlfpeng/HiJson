package dev.lxlfpeng.hijson;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.KeyEvent;
import javax.swing.*;
import static com.formdev.flatlaf.util.UIScale.scale;
import static dev.lxlfpeng.hijson.TextActions.style;

final class MainAboutBox extends JDialog {
    MainAboutBox(Frame parent) {
        super(parent, true);
        var resources = MainApp.getApplication().getContext().getResourceMap(MainAboutBox.class);
        setTitle(resources.getString("title"));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        var content = new JPanel(new BorderLayout(scale(18), scale(20)));
        content.setBorder(BorderFactory.createEmptyBorder(scale(24), scale(26), scale(18), scale(26)));
        content.add(new JLabel(new AppIcon(80)), BorderLayout.WEST);
        var details = new JPanel(new BorderLayout(0, scale(5)));
        var name = new JLabel(resources.getString("Application.name"));
        style(name, "font: bold +12");
        details.add(name, BorderLayout.NORTH);
        var info = new JPanel(new java.awt.GridLayout(0, 1, 0, scale(4)));
        info.add(new JLabel(resources.getString("Application.description")));
        info.add(new JLabel("维护者  " + resources.getString("Application.vendor")));
        details.add(info);
        var release = new JLabel(resources.getString("Application.version") + "   ·   Apache License 2.0");
        style(release, "[light]foreground: #58667b; [dark]foreground: #aebacd");
        details.add(release, BorderLayout.SOUTH);
        content.add(details);

        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        var close = new JButton(resources.getString("closeButton.text"));
        close.addActionListener(e -> dispose());
        actions.add(close);
        content.add(actions, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(close);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
    }
}
