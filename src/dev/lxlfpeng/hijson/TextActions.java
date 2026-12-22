package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import static com.formdev.flatlaf.util.UIScale.scale;

final class TextActions {
    static final String PRIMARY = "font: bold; foreground: #ffffff; borderWidth: 1; "
            + "[dark]disabledBackground: #4b515a; [dark]disabledBorderColor: #707986; [dark]disabledText: #c4cbd4; "
            + "[light]disabledBackground: #e6eaf0; [light]disabledBorderColor: #b6bfcc; [light]disabledText: #606c7b";

    private static final String ACCENT = "[light]foreground: #2356bc; [dark]foreground: #99bcff";
    static final String BLUE_PRIMARY = PRIMARY + "; arc: 12; minimumWidth: 94; "
            + "background: #3566d6; borderColor: #3566d6; hoverBackground: #4477e6; pressedBackground: #254fb7";

    private TextActions() {}

    static void style(JComponent c, String style) {
        c.putClientProperty(FlatClientProperties.STYLE, style);
    }

    static JPanel editor(String title, JTextArea area, JLabel status, JButton... buttons) {
        area.setLineWrap(true);
        return editor(title, area, new JScrollPane(area), status, buttons);
    }

    static JPanel editor(String title, JTextArea area, JScrollPane scroll, JLabel status, JButton... buttons) {
        JPanel pane = new JPanel(new BorderLayout(0, scale(6)));
        JPanel head = new JPanel(new BorderLayout(scale(12), 0));
        JLabel name = new JLabel(title);
        name.setLabelFor(area);
        style(name, "font: bold");
        head.add(name, BorderLayout.WEST);
        if (status != null) head.add(status);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, scale(4), 0));
        for (JButton button : buttons) {
            button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
            style(button, ACCENT + "; minimumWidth: 0; margin: 3,8,3,8");
            bar.add(button);
        }
        head.add(bar, BorderLayout.EAST);
        pane.add(head, BorderLayout.NORTH);
        area.setTabSize(4);
        area.setMargin(new Insets(scale(12),scale(13),scale(12),scale(13)));
        style(area, "[dark]background: #292e34; [light]background: #ffffff; font: +1");
        style(scroll, "arc: 16; [dark]borderColor: #535c66; [light]borderColor: #ced6e1");
        scroll.setPreferredSize(new Dimension(0, scale(94)));
        scroll.setMinimumSize(scroll.getPreferredSize());
        pane.add(scroll);
        return pane;
    }

    static void watch(javax.swing.text.JTextComponent field, Runnable changed) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { changed.run(); }
            @Override public void removeUpdate(DocumentEvent event) { changed.run(); }
            @Override public void changedUpdate(DocumentEvent event) {}
        });
    }

    static JButton copy(String label, Supplier<String> value) {
        JButton copy = new JButton(label);
        copy.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        Timer reset = new Timer(1100, e -> copy.setText(label));
        reset.setRepeats(false);
        copy.addActionListener(e -> {
            String data = value.get();
            if (data.isEmpty()) return;
            try {
                copy.getToolkit().getSystemClipboard().setContents(new StringSelection(data), null);
                copy.setText("已复制");
                reset.restart();
            } catch (IllegalStateException ex) {
                JOptionPane.showMessageDialog(copy, "剪贴板正忙，请重试。");
            }
        });
        return copy;
    }
}
