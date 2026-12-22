package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.util.ScaledImageIcon;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/** Draw the same brace mark at native resolution in Swing and the platform launchers. */
public final class AppIcon extends ScaledImageIcon {
    public AppIcon(int size) {
        super(null, size, size);
    }

    @Override protected BufferedImage getResolutionVariant(int width, int height) {
        return image(width);
    }

    public static BufferedImage image(int pixels) {
        var image = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        try {
            g.scale(pixels / 128.0, pixels / 128.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            var tile = new RoundRectangle2D.Float(10, 10, 108, 108, 48, 48);
            g.setPaint(new GradientPaint(26, 10, new Color(0x2879ff), 86, 118, new Color(0x2531aa)));
            g.fill(tile);
            g.setStroke(new BasicStroke(1.2f));
            g.setColor(new Color(255, 255, 255, 65));
            g.draw(tile);
            var brace = new Path2D.Float();
            brace.moveTo(49, 34);
            brace.curveTo(31, 34, 47, 61, 29, 64);
            brace.curveTo(47, 67, 31, 94, 49, 94);
            g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Color.WHITE);
            g.draw(brace);
            g.translate(128, 0);
            g.scale(-1, 1);
            g.draw(brace);
            g.setColor(new Color(0x83f5dc));
            for (int y : new int[]{49, 69}) g.fillRoundRect(59, y, 10, 10, 4, 4);
        } finally {
            g.dispose();
        }
        return image;
    }
}
