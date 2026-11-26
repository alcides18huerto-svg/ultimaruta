package pe.viaresiliente.desktop;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/** Vector interpretation of the road-and-warning mark supplied for ÚLTIMA RUTA. */
final class BrandMark implements Icon {
    private final int size;
    BrandMark(int size) { this.size = size; }
    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }
    @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y); g.scale(size / 64.0, size / 64.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(10, 38, 55)); g.fillRoundRect(0, 0, 64, 64, 18, 18);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Color.WHITE);
        Path2D road = new Path2D.Double(); road.moveTo(29, 57); road.curveTo(31, 46, 35, 38, 45, 30);
        road.curveTo(55, 23, 54, 18, 43, 16); road.curveTo(56, 15, 61, 20, 52, 29);
        road.curveTo(42, 38, 40, 47, 38, 57); road.closePath(); g.fill(road);
        g.setColor(new Color(10, 38, 55)); g.setStroke(new BasicStroke(2.3f));
        g.drawLine(35, 53, 36, 49); g.drawLine(39, 43, 41, 39); g.drawLine(45, 33, 48, 30);
        g.setColor(Color.WHITE); g.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D sign = new Path2D.Double(); sign.moveTo(16, 8); sign.lineTo(8, 23); sign.quadTo(7, 25, 10, 25);
        sign.lineTo(24, 25); sign.quadTo(27, 25, 26, 23); sign.lineTo(19, 8); sign.quadTo(17, 5, 16, 8); g.draw(sign);
        g.drawLine(17, 13, 17, 18); g.fillOval(16, 20, 3, 3);
        g.drawRoundRect(7, 30, 21, 7, 2, 2); g.drawLine(11, 31, 8, 36); g.drawLine(19, 31, 16, 36); g.drawLine(27, 31, 24, 36);
        g.drawLine(9, 38, 9, 45); g.drawLine(25, 38, 25, 44);
        Path2D blocked = new Path2D.Double(); blocked.moveTo(7, 44); blocked.curveTo(13, 47, 19, 50, 23, 56); g.draw(blocked);
        g.dispose();
    }
}
