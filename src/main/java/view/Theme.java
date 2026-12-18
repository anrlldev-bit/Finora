package view;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.Map;
import javax.swing.Icon;
import javax.swing.UIManager;
import model.Category;
import view.Theme.Icons;

/** Token desain: warna, huruf, jarak, radius sudut, dan ukuran komponen. */
public final class Theme {
    // warna merek
    public static final Color LIME = new Color(0xC6FF00);
    public static final Color LIME_HOVER = new Color(0xB4EB00);
    public static final Color INK = new Color(0x111111);
    public static final Color INK_SOFT = new Color(0x242424);
    // warna isi sesuai makna (teks memakai income() / expense() agar tetap terbaca)
    public static final Color EXPENSE_FILL = new Color(0xFF6868);
    public static final Color SAVINGS_FILL = new Color(0xA5D96A);
    public static final Color NEUTRAL = new Color(0x999999);
    public static final Color WARNING_FILL = new Color(0xFF9F1C);

    // jarak, radius, dan ukuran
    static final int XS = 4;
    static final int SM = 8;
    static final int MD = 12;
    static final int GAP = 16;
    static final int LG = 20;
    static final int XL = 24;
    static final int CARD_RADIUS = 24;
    static final int TILE_RADIUS = 18;
    static final int CONTROL_HEIGHT = 40;
    static final int SIDEBAR_WIDTH = 224;

    // skala ukuran huruf
    static final float DISPLAY = 28f;
    static final float VALUE = 22f;
    static final float HEADING = 15f;
    static final float BODY = 13f;
    static final float CAPTION = 12f;

    private static boolean dark;

    private Theme() {
    }

    /** Memasang tema terang atau gelap beserta pengaturan komponen Swing. */
    public static void apply(boolean darkMode) {
        dark = darkMode;
        FlatInterFont.install();
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "@accentColor", darkMode ? "#C6FF00" : "#6C8C00",
                "@background", hex(background()),
                "@foreground", hex(text())));
        if (darkMode) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        UIManager.put("defaultFont", font(Font.PLAIN, BODY));
        UIManager.put("Button.arc", 999);
        UIManager.put("Component.arc", 14);
        UIManager.put("TextComponent.arc", 14);
        UIManager.put("Component.focusWidth", 0);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.focusedBorderColor", darkMode ? new Color(0x8CB300) : new Color(0x9BC400));
        UIManager.put("Component.borderColor", border());
        UIManager.put("Button.borderColor", border());
        UIManager.put("Button.background", surface());
        UIManager.put("TextField.background", surface());
        UIManager.put("ComboBox.background", surface());
        UIManager.put("ScrollBar.width", 9);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.track", background());
        UIManager.put("Table.rowHeight", 52);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", border());
        UIManager.put("Table.background", surface());
        UIManager.put("Table.cellMargins", new Insets(0, 10, 0, 10));
        UIManager.put("Table.selectionBackground", dark ? new Color(0x2F3A0F) : new Color(0xEEFFB3));
        UIManager.put("Table.selectionForeground", text());
        UIManager.put("Table.selectionInactiveBackground", soft());
        UIManager.put("Table.selectionInactiveForeground", text());
        UIManager.put("TableHeader.background", surface());
        UIManager.put("TableHeader.foreground", muted());
        UIManager.put("TableHeader.height", 38);
        UIManager.put("TableHeader.separatorColor", surface());
        UIManager.put("TableHeader.bottomSeparatorColor", border());
        UIManager.put("PopupMenu.borderCornerRadius", 16);
        FlatLaf.updateUI();
    }

    /** Font Inter disertakan dalam aplikasi; bold berarti varian semibold yang asli. */
    static Font font(int style, float size) {
        String family = style == Font.BOLD ? FlatInterFont.FAMILY_SEMIBOLD : FlatInterFont.FAMILY;
        return new Font(family, Font.PLAIN, 1).deriveFont(size);
    }

    public static String hex(Color color) {
        return String.format("#%06X", color.getRGB() & 0xFFFFFF);
    }

    public static boolean isDark() {
        return dark;
    }

    /** Warna latar; setiap fungsi warna berikut mengikuti tema yang aktif. */
    public static Color background() {
        return dark ? new Color(0x101010) : new Color(0xF4F4F6);
    }

    public static Color surface() {
        return dark ? new Color(0x191919) : Color.WHITE;
    }

    /** Permukaan sekunder: kotak, jalur progres, dan chip yang tidak aktif. */
    public static Color soft() {
        return dark ? new Color(0x242424) : new Color(0xF4F4F6);
    }

    public static Color border() {
        return dark ? new Color(0x303030) : new Color(0xEAEAEA);
    }

    public static Color text() {
        return dark ? new Color(0xF5F5F5) : new Color(0x171717);
    }

    /** Sedikit lebih gelap daripada #858585 pada mode terang agar teks kecil tetap terbaca. */
    public static Color muted() {
        return dark ? new Color(0x999999) : new Color(0x717171);
    }

    public static Color income() {
        return dark ? LIME : new Color(0x4A7300);
    }

    public static Color expense() {
        return dark ? EXPENSE_FILL : new Color(0xC93C3C);
    }

    public static Color warning() {
        return dark ? WARNING_FILL : new Color(0x9A5B00);
    }

    /** Warna lime yang cukup kuat untuk garis grafik di latar putih. */
    static Color incomeLine() {
        return dark ? LIME : new Color(0x86B300);
    }

    /**
     * Ikon garis dan lencana kategori yang digambar lewat kode: tanpa file gambar atau font ikon.
     */
    final static class Icons {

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

        /** Menggambar ikon garis sesuai namanya. */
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

        /** Ikon garis di tengah lingkaran berwarna. */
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
                    // Inisial memakai font aplikasi; simbol seperti ! dan tanda centang memerlukan
                    // font simbol.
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

    /** Gambar garis untuk kategori, dipilih berdasarkan kunci yang disimpan bersama kategori. */
    final static class CategoryIcons {
        static final List<String> KEYS = List.of("salary", "freelance", "business", "investment", "gift", "coins",
                "food", "car", "education", "shopping", "music", "health", "bills", "subscription",
                "home", "travel", "phone", "pet", "other");

        private CategoryIcons() {
        }

        /** Ikon di atas kotak bersudut membulat yang diberi warna kategori. */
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

        /** Garis terbuka dari pasangan x,y pada grid berukuran 24 satuan. */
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
                case "salary" -> { // tas kerja
                    g.drawRoundRect(3, 8, 18, 12, 4, 4);
                    line(g, 9, 8, 9, 5, 15, 5, 15, 8);
                    line(g, 3, 13, 21, 13);
                }
                case "freelance" -> { // laptop
                    g.drawRoundRect(5, 5, 14, 10, 3, 3);
                    line(g, 2, 19, 22, 19);
                }
                case "business" -> { // tampak depan toko
                    line(g, 4, 10, 4, 20, 20, 20, 20, 10);
                    line(g, 3, 9, 5, 4, 19, 4, 21, 9, 3, 9);
                    line(g, 10, 20, 10, 14, 14, 14, 14, 20);
                }
                case "investment" -> { // garis naik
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
                case "food" -> { // garpu dan pisau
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
                case "education" -> { // topi wisuda
                    line(g, 2, 9, 12, 4, 22, 9, 12, 14, 2, 9);
                    line(g, 6, 11, 6, 17, 12, 20, 18, 17, 18, 11);
                }
                case "shopping" -> { // tas belanja
                    line(g, 5, 8, 19, 8, 20, 21, 4, 21, 5, 8);
                    g.drawArc(8, 3, 8, 10, 0, 180);
                }
                case "music" -> {
                    line(g, 9, 18, 9, 5, 20, 3, 20, 16);
                    g.drawOval(4, 15, 5, 5);
                    g.drawOval(15, 13, 5, 5);
                }
                case "health" -> { // hati
                    Path2D heart = new Path2D.Double();
                    heart.moveTo(12, 20);
                    heart.curveTo(2, 13, 2, 5, 8, 4);
                    heart.curveTo(10.5, 4, 12, 6, 12, 7);
                    heart.curveTo(12, 6, 13.5, 4, 16, 4);
                    heart.curveTo(22, 5, 22, 13, 12, 20);
                    g.draw(heart);
                }
                case "bills" -> { // struk
                    line(g, 5, 21, 5, 3, 19, 3, 19, 21, 16, 19, 12, 21, 8, 19, 5, 21);
                    line(g, 9, 8, 15, 8);
                    line(g, 9, 12, 15, 12);
                }
                case "subscription" -> { // tanda ulang
                    line(g, 4, 11, 4, 7, 19, 7);
                    line(g, 16, 4, 19, 7, 16, 10);
                    line(g, 20, 13, 20, 17, 5, 17);
                    line(g, 8, 14, 5, 17, 8, 20);
                }
                case "home" -> {
                    line(g, 3, 11, 12, 3, 21, 11);
                    line(g, 5, 10, 5, 20, 19, 20, 19, 10);
                }
                case "travel" -> { // pesawat kertas
                    line(g, 21, 3, 3, 10, 10, 14, 14, 21, 21, 3);
                    line(g, 10, 14, 21, 3);
                }
                case "phone" -> {
                    g.drawRoundRect(7, 2, 10, 20, 4, 4);
                    line(g, 11, 18, 13, 18);
                }
                case "pet" -> { // jejak kaki hewan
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
}
