package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import javax.swing.Icon;

/** Line icons and category badges drawn in code: no image files or icon fonts. */
final class Icons {

    private Icons() {
    }

    static Icon line(String kind, Color color) {
        return line(kind, color, 18);
    }

    static Icon line(String kind, Color color, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = smooth(graphics);
                g.translate(x, y);
                g.scale(size / 18.0, size / 18.0);
                g.setColor(color);
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g, kind);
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

    private static void draw(Graphics2D g, String kind) {
        switch (kind) {
            case "Dashboard" -> {
                for (int i = 0; i < 4; i++) {
                    g.drawRoundRect(2 + (i % 2) * 8, 2 + (i / 2) * 8, 6, 6, 3, 3);
                }
            }
            case "Transactions" -> {
                g.drawLine(3, 6, 14, 6);
                g.drawPolyline(new int[]{11, 14, 11}, new int[]{3, 6, 9}, 3);
                g.drawLine(15, 12, 4, 12);
                g.drawPolyline(new int[]{7, 4, 7}, new int[]{9, 12, 15}, 3);
            }
            case "Budgets" -> {
                g.drawOval(2, 2, 14, 14);
                g.drawLine(9, 9, 9, 2);
                g.drawLine(9, 9, 15, 12);
            }
            case "Savings Goals" -> {
                g.drawOval(2, 2, 14, 14);
                g.drawOval(6, 6, 6, 6);
                g.fillOval(8, 8, 2, 2);
            }
            case "Financial Reports" -> {
                g.drawLine(3, 15, 3, 10);
                g.drawLine(9, 15, 9, 3);
                g.drawLine(15, 15, 15, 7);
            }
            case "Categories" -> {
                g.drawPolygon(new int[]{2, 9, 16, 9}, new int[]{9, 2, 2, 16}, 4);
                g.drawOval(11, 5, 2, 2);
            }
            case "Settings" -> {
                g.drawLine(3, 5, 15, 5);
                g.drawLine(3, 13, 15, 13);
                g.fillOval(10, 3, 5, 5);
                g.fillOval(4, 11, 5, 5);
            }
            case "logout" -> {
                g.drawPolyline(new int[]{10, 3, 3, 10}, new int[]{3, 3, 15, 15}, 4);
                g.drawLine(8, 9, 16, 9);
                g.drawPolyline(new int[]{13, 16, 13}, new int[]{6, 9, 12}, 3);
            }
            case "bell" -> {
                g.drawArc(5, 3, 8, 9, 0, 180);
                g.drawPolyline(new int[]{5, 5, 3, 15, 13, 13}, new int[]{7, 11, 13, 13, 11, 7}, 6);
                g.drawArc(7, 13, 4, 3, 180, 180);
            }
            case "sun" -> {
                g.drawOval(6, 6, 6, 6);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    g.drawLine((int) Math.round(9 + 5.5 * Math.cos(a)), (int) Math.round(9 + 5.5 * Math.sin(a)),
                            (int) Math.round(9 + 7 * Math.cos(a)), (int) Math.round(9 + 7 * Math.sin(a)));
                }
            }
            case "moon" -> {
                Area moon = new Area(new Ellipse2D.Double(2, 2, 14, 14));
                moon.subtract(new Area(new Ellipse2D.Double(7, 0, 13, 13)));
                g.fill(moon);
            }
            case "plus" -> {
                g.drawLine(9, 4, 9, 14);
                g.drawLine(4, 9, 14, 9);
            }
            case "up" -> {
                g.drawLine(5, 13, 13, 5);
                g.drawPolyline(new int[]{6, 13, 13}, new int[]{5, 5, 12}, 3);
            }
            case "down" -> {
                g.drawLine(5, 5, 13, 13);
                g.drawPolyline(new int[]{13, 13, 6}, new int[]{6, 13, 13}, 3);
            }
            case "edit" -> {
                g.drawPolygon(new int[]{3, 4, 12, 15, 7}, new int[]{15, 11, 3, 6, 14}, 5);
                g.drawLine(10, 5, 13, 8);
            }
            case "trash" -> {
                g.drawLine(3, 5, 15, 5);
                g.drawPolyline(new int[]{7, 7, 11, 11}, new int[]{5, 3, 3, 5}, 4);
                g.drawPolyline(new int[]{5, 6, 12, 13}, new int[]{5, 15, 15, 5}, 4);
            }
            case "calendar" -> {
                g.drawRoundRect(3, 4, 12, 11, 3, 3);
                g.drawLine(3, 8, 15, 8);
                g.drawLine(6, 2, 6, 5);
                g.drawLine(12, 2, 12, 5);
            }
            case "left" -> g.drawPolyline(new int[]{11, 7, 11}, new int[]{5, 9, 13}, 3);
            case "right" -> g.drawPolyline(new int[]{7, 11, 7}, new int[]{5, 9, 13}, 3);
            case "search" -> {
                g.drawOval(3, 3, 9, 9);
                g.drawLine(11, 11, 15, 15);
            }
            case "export" -> {
                g.drawLine(9, 3, 9, 11);
                g.drawPolyline(new int[]{5, 9, 13}, new int[]{7, 11, 7}, 3);
                g.drawPolyline(new int[]{3, 3, 15, 15}, new int[]{12, 15, 15, 12}, 4);
            }
            default -> {
                g.drawRoundRect(2, 4, 14, 11, 4, 4);
                g.drawLine(12, 10, 13, 10);
            }
        }
    }

    /** A line icon centred on a filled circle. */
    static Icon disc(String kind, Color fill, Color ink, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = smooth(graphics);
                g.setColor(fill);
                g.fillOval(x, y, size, size);
                g.dispose();
                int inner = size / 2;
                line(kind, ink, inner).paintIcon(c, graphics, x + (size - inner) / 2, y + (size - inner) / 2);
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

    static Icon text(String symbol, Color fill, Color ink, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = smooth(graphics);
                g.setColor(fill);
                g.fillOval(x, y, size, size);
                g.setColor(ink);
                // Initials use the app font; symbols such as ! and the check mark need a symbol font.
                g.setFont(!symbol.isEmpty() && Character.isLetter(symbol.charAt(0))
                        ? Theme.font(Font.BOLD, size * 2f / 5 + 1)
                        : new Font("Segoe UI Symbol", Font.PLAIN, size * 2 / 5 + 1));
                var metrics = g.getFontMetrics();
                g.drawString(symbol, x + (size - metrics.stringWidth(symbol)) / 2,
                        y + (size - metrics.getHeight()) / 2 + metrics.getAscent());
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

    static Graphics2D smooth(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }
}
