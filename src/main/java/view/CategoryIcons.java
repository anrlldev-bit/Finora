package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;
import javax.swing.Icon;
import model.Category;

/** Line drawings for categories, chosen by the key stored with the category. */
final class CategoryIcons {
    static final List<String> KEYS = List.of("salary", "freelance", "business", "investment", "gift", "coins",
            "food", "car", "education", "shopping", "music", "health", "bills", "subscription",
            "home", "travel", "phone", "pet", "other");

    private CategoryIcons() {
    }

    /** Icon on a rounded tile tinted with the category colour. */
    static Icon tile(Category category, int size) {
        return tile(category.getIcon(), Color.decode(category.getColor()), size);
    }

    static Icon tile(String key, Color color, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = Icons.smooth(graphics);
                g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), Theme.isDark() ? 55 : 32));
                int arc = Math.round(size * 0.62f);
                g.fillRoundRect(x, y, size, size, arc, arc);
                double scale = size * 0.56 / 24;
                double inset = (size - 24 * scale) / 2;
                g.translate(x + inset, y + inset);
                g.scale(scale, scale);
                g.setColor(Theme.isDark() ? color.brighter() : color.darker());
                g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g, key);
                g.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    /** Open polyline from x,y pairs on a 24 unit grid. */
    private static void line(Graphics2D g, double... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        g.draw(path);
    }

    private static void draw(Graphics2D g, String key) {
        switch (key) {
            case "salary" -> { // briefcase
                g.drawRoundRect(3, 8, 18, 12, 4, 4);
                line(g, 9, 8, 9, 5, 15, 5, 15, 8);
                line(g, 3, 13, 21, 13);
            }
            case "freelance" -> { // laptop
                g.drawRoundRect(5, 5, 14, 10, 3, 3);
                line(g, 2, 19, 22, 19);
            }
            case "business" -> { // shop front
                line(g, 4, 10, 4, 20, 20, 20, 20, 10);
                line(g, 3, 9, 5, 4, 19, 4, 21, 9, 3, 9);
                line(g, 10, 20, 10, 14, 14, 14, 14, 20);
            }
            case "investment" -> { // rising line
                line(g, 3, 17, 9, 11, 13, 15, 21, 7);
                line(g, 15, 7, 21, 7, 21, 13);
            }
            case "gift" -> {
                g.drawRoundRect(4, 10, 16, 10, 2, 2);
                line(g, 3, 10, 21, 10);
                line(g, 12, 7, 12, 20);
                g.drawOval(7, 4, 5, 5);
                g.drawOval(12, 4, 5, 5);
            }
            case "coins" -> {
                g.drawOval(3, 9, 11, 11);
                g.drawArc(9, 4, 12, 12, -60, 200);
            }
            case "food" -> { // fork and knife
                line(g, 7, 3, 7, 21);
                line(g, 4, 3, 4, 8, 7, 11, 10, 8, 10, 3);
                line(g, 17, 21, 17, 3, 20, 6, 20, 13, 17, 13);
            }
            case "car" -> {
                line(g, 4, 17, 4, 12, 6, 7, 18, 7, 20, 12, 20, 17, 4, 17);
                line(g, 4, 12, 20, 12);
                line(g, 7, 17, 7, 20);
                line(g, 17, 17, 17, 20);
            }
            case "education" -> { // mortar board
                line(g, 2, 9, 12, 4, 22, 9, 12, 14, 2, 9);
                line(g, 6, 11, 6, 17, 12, 20, 18, 17, 18, 11);
            }
            case "shopping" -> { // bag
                line(g, 5, 8, 19, 8, 20, 21, 4, 21, 5, 8);
                g.drawArc(8, 3, 8, 10, 0, 180);
            }
            case "music" -> {
                line(g, 9, 18, 9, 5, 20, 3, 20, 16);
                g.drawOval(4, 15, 5, 5);
                g.drawOval(15, 13, 5, 5);
            }
            case "health" -> { // heart
                Path2D heart = new Path2D.Double();
                heart.moveTo(12, 20);
                heart.curveTo(2, 13, 2, 5, 8, 4);
                heart.curveTo(10.5, 4, 12, 6, 12, 7);
                heart.curveTo(12, 6, 13.5, 4, 16, 4);
                heart.curveTo(22, 5, 22, 13, 12, 20);
                g.draw(heart);
            }
            case "bills" -> { // receipt
                line(g, 5, 21, 5, 3, 19, 3, 19, 21, 16, 19, 12, 21, 8, 19, 5, 21);
                line(g, 9, 8, 15, 8);
                line(g, 9, 12, 15, 12);
            }
            case "subscription" -> { // repeat
                line(g, 4, 11, 4, 7, 19, 7);
                line(g, 16, 4, 19, 7, 16, 10);
                line(g, 20, 13, 20, 17, 5, 17);
                line(g, 8, 14, 5, 17, 8, 20);
            }
            case "home" -> {
                line(g, 3, 11, 12, 3, 21, 11);
                line(g, 5, 10, 5, 20, 19, 20, 19, 10);
            }
            case "travel" -> { // paper plane
                line(g, 21, 3, 3, 10, 10, 14, 14, 21, 21, 3);
                line(g, 10, 14, 21, 3);
            }
            case "phone" -> {
                g.drawRoundRect(7, 2, 10, 20, 4, 4);
                line(g, 11, 18, 13, 18);
            }
            case "pet" -> { // paw
                g.drawOval(8, 12, 8, 8);
                g.drawOval(3, 8, 4, 4);
                g.drawOval(7, 3, 4, 4);
                g.drawOval(13, 3, 4, 4);
                g.drawOval(17, 8, 4, 4);
            }
            default -> {
                for (int x = 4; x <= 18; x += 7) {
                    g.fillOval(x, 11, 3, 3);
                }
            }
        }
    }
}
