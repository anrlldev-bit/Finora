package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import model.User;

/** Application window: sidebar navigation, top bar and the six screens. */
public class MainFrame extends JFrame {
    private final AppContext app;
    private final CardLayout cards = new CardLayout();
    private final Map<String, BasePanel> screens = new LinkedHashMap<>();
    private final Map<String, JToggleButton> navigation = new LinkedHashMap<>();
    private JPanel content;
    private JLabel pageTitle;
    private JButton profile;
    private String current = "Dashboard";

    public MainFrame(AppContext app) {
        super("Finora");
        this.app = app;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(920, 620));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        setIconImage(logo());
        build();
    }

    private static java.awt.Image logo() {
        var image = new java.awt.image.BufferedImage(32, 32, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        Ui.badge("F", Theme.EMERALD, 32).paintIcon(null, g, 0, 0);
        g.dispose();
        return image;
    }

    /** Builds (or, after a theme change, rebuilds) the whole window. */
    void build() {
        getContentPane().removeAll();
        screens.clear();
        navigation.clear();
        screens.put("Dashboard", new DashboardPanel(app, this));
        screens.put("Transactions", new TransactionPanel(app));
        screens.put("Budgets", new BudgetPanel(app));
        screens.put("Savings Goals", new SavingsPanel(app));
        screens.put("Reports", new ReportPanel(app));
        screens.put("Settings", new SettingsPanel(app, this));

        content = new JPanel(cards);
        screens.forEach((name, screen) -> content.add(screen, name));

        JPanel main = new JPanel(new BorderLayout());
        main.add(topBar(), BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        add(sidebar(), BorderLayout.WEST);
        add(main, BorderLayout.CENTER);
        navigate(current);
        revalidate();
        repaint();
    }

    void navigate(String name) {
        current = name;
        pageTitle.setText(name);
        navigation.get(name).setSelected(true);
        cards.show(content, name);
        Ui.run(this, screens.get(name)::refresh);
        refreshProfile();
    }

    void refreshProfile() {
        User user = app.settings().user();
        profile.setText(user.getName());
        profile.setIcon(Ui.badge(user.getName().substring(0, 1).toUpperCase(Locale.ROOT),
                Theme.EMERALD, 26));
    }

    void applyTheme() {
        Theme.apply(app.settings().user().isDarkMode());
        build();
    }

    private JPanel sidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.NAVY);
        sidebar.setPreferredSize(new Dimension(200, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 12, 16, 12));

        JLabel brand = new JLabel("Finora", Ui.badge("F", Theme.EMERALD, 30), SwingConstants.LEFT);
        brand.setForeground(Color.WHITE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 20f));
        brand.setIconTextGap(10);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 6, 22, 0));
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel items = new JPanel(new GridLayout(0, 1, 0, 4));
        items.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (String name : screens.keySet()) {
            JToggleButton item = new JToggleButton(name);
            item.setName("nav:" + name);
            item.setHorizontalAlignment(SwingConstants.LEFT);
            item.putClientProperty("FlatLaf.style",
                    "background: #0F1B33; foreground: #C9D2E3; hoverBackground: #1B2A4A;"
                            + "selectedBackground: #047857; selectedForeground: #FFFFFF;"
                            + "borderWidth: 0; margin: 9,12,9,12; focusColor: #34D399");
            item.addActionListener(e -> navigate(name));
            group.add(item);
            navigation.put(name, item);
            items.add(item);
        }
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(items, BorderLayout.NORTH);
        sidebar.add(top, BorderLayout.CENTER);
        return sidebar;
    }

    private JPanel topBar() {
        pageTitle = Ui.label(current, 21f, Font.BOLD, Theme.text());
        JLabel today = Ui.muted(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)));
        JButton theme = Ui.button(Theme.isDark() ? "Light mode" : "Dark mode", () -> {
            app.settings().toggleDarkMode();
            applyTheme();
        });
        theme.setName("themeToggle");
        profile = Ui.button("", () -> navigate("Settings"));
        profile.setName("profile");
        profile.setToolTipText("Profile and preferences");

        JPanel bar = Ui.row(Ui.column(pageTitle, today), Ui.buttons(theme, profile));
        bar.setOpaque(true);
        bar.setBackground(Theme.surface());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.border()),
                BorderFactory.createEmptyBorder(10, 22, 8, 22)));
        return bar;
    }
}
