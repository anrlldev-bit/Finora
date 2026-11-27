package view;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Font;
import java.util.Map;
import javax.swing.UIManager;

/** The colour palette and FlatLaf configuration for light and dark mode. */
public final class Theme {
    public static final Color NAVY = new Color(0x0F1B33);
    public static final Color EMERALD = new Color(0x047857);

    private static boolean dark;

    private Theme() {
    }

    public static void apply(boolean darkMode) {
        dark = darkMode;
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "@accentColor", darkMode ? "#10B981" : "#047857",
                "@background", darkMode ? "#161A22" : "#F3F5F8"));
        if (darkMode) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ProgressBar.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Table.rowHeight", 34);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", border());
        UIManager.put("Table.background", surface());
        UIManager.put("TableHeader.background", surface());
        FlatLaf.updateUI();
    }

    public static boolean isDark() {
        return dark;
    }

    public static Color background() {
        return dark ? new Color(0x161A22) : new Color(0xF3F5F8);
    }

    public static Color surface() {
        return dark ? new Color(0x1F2430) : Color.WHITE;
    }

    public static Color border() {
        return dark ? new Color(0x303749) : new Color(0xE3E7EE);
    }

    public static Color text() {
        return dark ? new Color(0xE8ECF4) : NAVY;
    }

    public static Color muted() {
        return dark ? new Color(0x9BA5B7) : new Color(0x5B6577);
    }

    public static Color income() {
        return dark ? new Color(0x34D399) : EMERALD;
    }

    public static Color expense() {
        return dark ? new Color(0xFF8A80) : new Color(0xC2413B);
    }

    public static Color warning() {
        return dark ? new Color(0xFBBF24) : new Color(0xA45A04);
    }
}
