package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import model.User;

/** Application window: sidebar, header and the screens. Holds the selected month. */
public class MainFrame extends JFrame {
    private final AppContext app;
    private final CardLayout cards = new CardLayout();
    private final Map<String, BasePanel> screens = new LinkedHashMap<>();
    private NavigationSidebar sidebar;
    private TopNavigation top;
    private JPanel content;
    private String current = "Dashboard";
    private YearMonth month = YearMonth.now();

    public MainFrame(AppContext app) {
        super("Finora");
        this.app = app;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1440, screen.width), Math.min(900, screen.height));
        setLocationRelativeTo(null);
        setIconImage(logo());
        build();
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
        boolean monthMatters = current.equals("Dashboard") || current.equals("Budgets")
                || current.equals("Financial Reports");
        top.show(current, screens.get(current).subtitle(), month, monthMatters,
                app.notifications().notices(month, LocalDate.now()), user.getName());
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
        build();
    }

    /** There are no passwords: signing out hides the data until the user continues. */
    private void signOut() {
        if (!ModalDialog.confirm(this, "Log out", "Hide your finances and return to the welcome screen?",
                "Log out")) {
            return;
        }
        JPanel welcome = new JPanel(new GridBagLayout());
        welcome.setBackground(Theme.background());
        Card card = new Card();
        card.pad(40);
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(6, 0, 6, 0);
        body.add(new JLabel(Icons.disc("up", Theme.LIME, Theme.INK, 56)), c);
        body.add(Ui.label("You're logged out", 22f, Font.BOLD, Theme.text()), c);
        body.add(Ui.muted("Your data stays on this computer."), c);
        PrimaryButton back = new PrimaryButton("Continue as " + app.settings().user().getName(), () -> {
            current = "Dashboard";
            build();
        });
        back.setName("continue");
        c.insets = new Insets(20, 0, 0, 0);
        body.add(back, c);
        card.add(body);
        welcome.add(card);
        setContentPane(welcome);
        revalidate();
        repaint();
    }
}
