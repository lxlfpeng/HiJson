package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.*;
import javax.swing.*;
import static com.formdev.flatlaf.util.UIScale.scale;

/** A single row of bordered buttons. FlatLaf suppresses their borders inside JToolBar. */
class WorkspaceToolbar extends JPanel {
    static final int HEIGHT = scale(36);
    static final int GAP = scale(5);

    WorkspaceToolbar() {
        super(null);
        setBorder(BorderFactory.createEmptyBorder(0, GAP, 0, GAP));
    }

    void addButton(AbstractButton button) {
        String style = "arc: 12; minimumWidth: 0; margin: "
                + (button.getIcon() != null ? "3,5,3,5" : "4,8,4,8");
        if (button instanceof JToggleButton) {
            style += "; [dark]selectedBackground: #304467; [dark]selectedForeground: #accbff; "
                    + "[light]selectedBackground: #dce8ff; [light]selectedForeground: #204da8";
        }
        button.putClientProperty(FlatClientProperties.STYLE, style);
        add(button);
    }

    void addSeparator() {
        JSeparator divider = new JSeparator(SwingConstants.VERTICAL);
        divider.setPreferredSize(new Dimension(scale(1), scale(20)));
        add(divider);
    }

    @Override public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        int width = getInsets().left + getInsets().right;
        for (Component item : getComponents()) {
            if (item.isVisible()) width += item.getPreferredSize().width + GAP;
        }
        return new Dimension(Math.max(0, width - GAP), HEIGHT);
    }

    @Override public void doLayout() {
        int x = getInsets().left;
        for (Component item : getComponents()) {
            if (!item.isVisible()) continue;
            Dimension size = item.getPreferredSize();
            int width = size.width;
            int height = item instanceof JSeparator ? size.height : scale(28);
            item.setBounds(x, (getHeight() - height) / 2, width, height);
            x += width + GAP;
        }
    }
}
