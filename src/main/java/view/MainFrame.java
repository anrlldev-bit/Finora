package view;

import app.Accounts;
import app.AppContext;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JPanel;
import model.User;

/** Application window: sidebar, header and the screens. Holds the selected month. */
public class MainFrame extends JFrame {
    private final Accounts accounts;
    private AppContext app;
    private final CardLayout cards = new CardLayout();
    private final Map<String, BasePanel> screens = new LinkedHashMap<>();
    private NavigationSidebar sidebar;
    private TopNavigation top;
    private JPanel content;
    private String current = "Dashboard";
    private YearMonth month = YearMonth.now();
    private boolean signedIn;
    private java.util.function.Function<String, java.io.File> savePicker = this::systemSaveDialog;

    public MainFrame(Accounts accounts) {
        super("Finora");
        this.accounts = accounts;
        this.app = accounts.current();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1440, screen.width), Math.min(900, screen.height));
        setLocationRelativeTo(null);
        setIconImage(logo());
        showLanding();
    }

    private static java.awt.Image logo() {
        var image = new java.awt.image.BufferedImage(32, 32, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        Icons.disc("up", Theme.LIME, Theme.INK, 32).paintIcon(null, g, 0, 0);
        g.dispose();
        return image;
    }

    /** Builds (or, after a theme change, rebuilds) the whole window. */
    void build() {
        screens.clear();
        screens.put("Dashboard", new DashboardPanel(app, this));
        screens.put("Transactions", new TransactionPanel(app, this));
        screens.put("Budgets", new BudgetPanel(app, this));
        screens.put("Savings Goals", new SavingsPanel(app, this));
        screens.put("Financial Reports", new ReportPanel(app, this));
        screens.put("Categories", new CategoryPanel(app, this));
        screens.put("Settings", new SettingsPanel(app, this));

        content = new JPanel(cards);
        content.setBackground(Theme.background());
        screens.forEach((name, screen) -> content.add(screen, name));

        sidebar = new NavigationSidebar(new ArrayList<>(screens.keySet()), this::navigate, this::signOut);
        top = new TopNavigation(step -> setMonth(month.plusMonths(step)), () -> setMonth(YearMonth.now()),
                this::navigate, () -> {
            app.settings().toggleDarkMode();
            applyTheme();
        });

        JPanel main = new JPanel(new BorderLayout());
        main.add(top, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        JPanel shell = new JPanel(new BorderLayout());
        shell.add(sidebar, BorderLayout.WEST);
        shell.add(main, BorderLayout.CENTER);
        setContentPane(shell);
        revalidate();
        navigate(current);
        repaint();
    }

    /** Replaces the system save dialog, so automated tests do not need it. */
    public void setSavePicker(java.util.function.Function<String, java.io.File> picker) {
        savePicker = picker;
    }

    /** Returns the chosen file, or null when the user cancels. */
    java.io.File askSaveFile(String suggested) {
        return savePicker.apply(suggested);
    }

    private java.io.File systemSaveDialog(String suggested) {
        java.awt.FileDialog dialog = new java.awt.FileDialog(this, "Save report", java.awt.FileDialog.SAVE);
        dialog.setFile(suggested);
        dialog.setVisible(true);
        return dialog.getFile() == null ? null : new java.io.File(dialog.getDirectory(), dialog.getFile());
    }

    void navigate(String name) {
        current = name;
        cards.show(content, name);
        Ui.run(this, screens.get(name)::refresh);
        sidebar.select(name);
        refreshChrome();
    }

    /** Updates the header and sidebar after data or preferences change. */
    void refreshChrome() {
        User user = app.settings().user();
        // Reports has its own month and year drop-downs.
        boolean monthMatters = current.equals("Dashboard") || current.equals("Budgets");
        top.show(current, screens.get(current).subtitle(), month, monthMatters,
                app.notifications().notices(month, LocalDate.now()), user.getName(),
                screens.get(current).headerActions());
        sidebar.showUser(user);
    }

    YearMonth month() {
        return month;
    }

    void setMonth(YearMonth value) {
        month = value;
        navigate(current);
    }

    /** Opens a screen and returns it, so shortcuts can start its actions. */
    <T extends BasePanel> T open(String name, Class<T> type) {
        navigate(name);
        return type.cast(screens.get(name));
    }

    void applyTheme() {
        Theme.apply(app.settings().user().isDarkMode());
        if (signedIn) {
            build();
        } else {
            showLanding();
        }
    }

    private void show(javax.swing.JPanel screen) {
        setContentPane(screen);
        revalidate();
        repaint();
    }

    private void showLanding() {
        show(new LandingPanel(accounts.any(), () -> showAuth(false), () -> showAuth(true)));
    }

    private void showAuth(boolean signingUp) {
        show(new AuthPanel(accounts, signingUp, context -> {
            app = context;
            signedIn = true;
            current = "Dashboard";
            month = YearMonth.now();
            // Each account keeps its own theme.
            Theme.apply(app.settings().user().isDarkMode());
            build();
        }, this::showLanding));
    }

    /** Returns to the landing page; the password is needed to get back in. */
    void signOut() {
        if (ModalDialog.confirm(this, "Log out", "Close your finances and return to the start page?",
                "Log out")) {
            signedIn = false;
            screens.clear();
            showLanding();
        }
    }
}
