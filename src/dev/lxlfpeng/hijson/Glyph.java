package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.util.UIScale;
import java.awt.*;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/** Small vector icons that inherit button text color and scale with FlatLaf. */
enum Glyph implements Icon {
    JSON, PLUS, SEARCH, SETTINGS, UP, DOWN, MORE, EXPAND_ALL, COLLAPSE_ALL, SWAP, DIFF;

    @Override public int getIconWidth() { return UIScale.scale(18); }
    @Override public int getIconHeight() { return getIconWidth(); }

    @Override public void paintIcon(Component c, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(x, y);
            double scale = getIconWidth() / 20d;
            g.scale(scale, scale);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(c.getForeground());
            draw(g);
        } finally {
            g.dispose();
        }
    }

    private void draw(Graphics2D g) {
        switch (this) {
            case JSON -> {
                for (int i = 0; i < 2; i++) {
                    Path2D path = new Path2D.Float();
                    path.moveTo(8, 4);
                    path.curveTo(4, 4, 8, 10, 3.5, 10);
                    path.curveTo(8, 10, 4, 16, 8, 16);
                    g.draw(path);
                    g.translate(20, 0);
                    g.scale(-1, 1);
                }
            }
            case SWAP -> { line(g,2,6,16,6,12,2); line(g,18,14,4,14,8,18); }
            case UP -> line(g,5,12,10,7,15,12);
            case DOWN -> line(g,5,8,10,13,15,8);
            case EXPAND_ALL -> { line(g,5,7,10,2,15,7); line(g,5,13,10,18,15,13); }
            case COLLAPSE_ALL -> { line(g,5,3,10,8,15,3); line(g,5,17,10,12,15,17); }
            case MORE -> {
                for (int x = 3; x <= 15; x += 6) g.fillOval(x,9,3,3);
            }
            case PLUS -> { g.drawLine(3,10,17,10); g.drawLine(10,3,10,17); }
            case SEARCH -> {
                g.drawOval(2,2,12,12);
                g.drawLine(13,13,17,17);
            }
            case DIFF -> {
                line(g,7,2,7,18); line(g,13,2,13,18);
                line(g,4,7,1,10,4,13); line(g,16,7,19,10,16,13);
            }
            case SETTINGS -> {
                g.drawOval(4,4,12,12); g.drawOval(8,8,4,4);
                for (int i=0;i<8;i++) { g.drawLine(10,2,10,4); g.rotate(Math.PI/4,10,10); }
            }
        }
    }

    private static void line(Graphics2D g, int... xy) {
        for (int i=2;i<xy.length;i+=2) g.drawLine(xy[i-2],xy[i-1],xy[i],xy[i+1]);
    }
}
