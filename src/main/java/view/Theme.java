package view;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import java.util.Map;
import javax.swing.UIManager;

/** Design tokens: colours, type, spacing, radius and component sizes. */
public final class Theme {
    // brand
    public static final Color LIME = new Color(0xC6FF00);
    public static final Color LIME_HOVER = new Color(0xB4EB00);
    public static final Color INK = new Color(0x111111);
    public static final Color INK_SOFT = new Color(0x242424);
    // semantic fills (text uses income() / expense(), which stay readable)
    public static final Color EXPENSE_FILL = new Color(0xFF6868);
    public static final Color SAVINGS_FILL = new Color(0xA5D96A);
    public static final Color NEUTRAL = new Color(0x999999);
    public static final Color WARNING_FILL = new Color(0xFF9F1C);

    // spacing, radius, sizes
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

    // type scale
    static final float DISPLAY = 28f;
    static final float VALUE = 22f;
    static final float HEADING = 15f;
    static final float BODY = 13f;
    static final float CAPTION = 12f;

    private static boolean dark;

    private Theme() {
    }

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

    /** Inter, bundled with the application; bold means the real semibold cut. */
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

    public static Color background() {
        return dark ? new Color(0x101010) : new Color(0xF4F4F6);
    }

    public static Color surface() {
        return dark ? new Color(0x191919) : Color.WHITE;
    }

    /** Secondary surface: tiles, tracks, idle chips. */
    public static Color soft() {
        return dark ? new Color(0x242424) : new Color(0xF4F4F6);
    }

    public static Color border() {
        return dark ? new Color(0x303030) : new Color(0xEAEAEA);
    }

    public static Color text() {
        return dark ? new Color(0xF5F5F5) : new Color(0x171717);
    }

    /** Slightly darker than #858585 in light mode so small text stays legible. */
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

    /** Lime strong enough for chart lines on white. */
    static Color incomeLine() {
        return dark ? LIME : new Color(0x86B300);
    }
}
