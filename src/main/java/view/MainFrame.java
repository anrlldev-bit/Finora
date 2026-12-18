package view;

import app.Accounts;
import app.AppContext;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagLayout;
import java.awt.Rectangle;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import model.Category;
import model.Money;
import model.User;
import service.BudgetService.NotificationService.Notice;
import view.AuthPanel.LandingPanel;
import view.Card.Charts;
import view.MainFrame.BasePanel;
import view.Theme.Icons;
import view.Ui.EmptyState;
import view.Ui.IconButton;
import view.Ui.Layouts;

/** Jendela aplikasi: sidebar, header, dan layar-layar. Menyimpan bulan yang dipilih. */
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

    /** Membangun (atau, setelah tema diganti, membangun ulang) seluruh jendela. */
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

    /**
     * Menggantikan dialog simpan bawaan sistem, sehingga pengujian otomatis tidak memerlukannya.
     */
    public void setSavePicker(java.util.function.Function<String, java.io.File> picker) {
        savePicker = picker;
    }

    /** Mengembalikan file yang dipilih, atau null jika pengguna membatalkan. */
    java.io.File askSaveFile(String suggested) {
        return savePicker.apply(suggested);
    }

    private java.io.File systemSaveDialog(String suggested) {
        java.awt.FileDialog dialog = new java.awt.FileDialog(this, "Save report", java.awt.FileDialog.SAVE);
        dialog.setFile(suggested);
        dialog.setVisible(true);
        return dialog.getFile() == null ? null : new java.io.File(dialog.getDirectory(), dialog.getFile());
    }

    /** Berpindah layar lalu memuat ulang datanya. */
    void navigate(String name) {
        current = name;
        cards.show(content, name);
        Ui.run(this, screens.get(name)::refresh);
        sidebar.select(name);
        refreshChrome();
    }

    /** Memperbarui header dan sidebar setelah data atau preferensi berubah. */
    void refreshChrome() {
        User user = app.settings().user();
        // Layar laporan memiliki pilihan bulan dan tahun sendiri.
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

    /** Membuka sebuah layar lalu mengembalikannya, agar pintasan dapat menjalankan aksinya. */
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
            // Setiap akun menyimpan temanya sendiri.
            Theme.apply(app.settings().user().isDarkMode());
            build();
        }, this::showLanding));
    }

    /** Kembali ke halaman awal; kata sandi diperlukan untuk masuk lagi. */
    void signOut() {
        if (ModalDialog.confirm(this, "Log out", "Close your finances and return to the start page?",
                "Log out")) {
            signedIn = false;
            screens.clear();
            showLanding();
        }
    }

    /** Sebuah layar: konten yang dapat digulir dan memuat ulang dirinya dari service. */
    abstract static class BasePanel extends JPanel {
        static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

        protected final AppContext app;
        protected final MainFrame frame;
        protected final Layouts.Page page = new Layouts.Page();

        BasePanel(AppContext app, MainFrame frame) {
            super(new BorderLayout());
            this.app = app;
            this.frame = frame;
            setBackground(Theme.background());
            JScrollPane scroll = new JScrollPane(page);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.getViewport().setBackground(Theme.background());
            add(scroll, BorderLayout.CENTER);
        }

        /** Memuat ulang semua yang ditampilkan dari database. */
        abstract void refresh();

        /** Kontrol halaman yang ditampilkan di header, atau null. */
        javax.swing.JComponent headerActions() {
            return null;
        }

        /** Satu baris keterangan di bawah judul halaman. */
        abstract String subtitle();

        protected String money(BigDecimal value) {
            return app.settings().user().getCurrency().format(value);
        }

        protected static void replace(JPanel holder, JComponent content) {
            holder.removeAll();
            holder.add(content);
            holder.revalidate();
            holder.repaint();
        }

        protected static JPanel holder() {
            JPanel holder = new JPanel(new BorderLayout());
            holder.setOpaque(false);
            return holder;
        }

        /** Grafik donat dengan daftar kategori, porsi, dan jumlahnya. */
        protected JComponent breakdown(List<Map.Entry<Category, BigDecimal>> spending, int rows) {
            if (spending.isEmpty()) {
                return new EmptyState("Budgets", "No expenses", "Spending by category appears here.");
            }
            BigDecimal total = spending.stream().map(Map.Entry::getValue).reduce(BigDecimal.ZERO, BigDecimal::add);
            JPanel list = Ui.column();
            for (Map.Entry<Category, BigDecimal> entry : spending.stream().limit(rows).toList()) {
                JLabel name = Ui.body(entry.getKey().getName() + "  "
                        + Math.round(Money.percent(entry.getValue(), total)) + "%");
                name.setIcon(Icons.text("", java.awt.Color.decode(entry.getKey().getColor()), Theme.text(), 10));
                name.setIconTextGap(Theme.SM);
                Ui.add(list, Ui.row(name, Ui.label(money(entry.getValue()), Theme.CAPTION, Font.BOLD,
                        Theme.text())), Theme.SM);
            }
            if (spending.size() > rows) {
                Ui.add(list, Ui.muted("+" + (spending.size() - rows) + " more in Financial Reports"), Theme.SM);
            }
            JPanel panel = new JPanel(new BorderLayout(0, Theme.MD));
            panel.setOpaque(false);
            panel.add(Charts.donut(spending, 170), BorderLayout.CENTER);
            panel.add(list, BorderLayout.SOUTH);
            return panel;
        }
    }

    /** Sidebar tetap: merek, daftar halaman, akun, dan tombol keluar. */
    static class NavigationSidebar extends JPanel {
        private final Map<String, JToggleButton> items = new LinkedHashMap<>();
        private final JPanel menu = Ui.column();
        private final JLabel account = Ui.label("", Theme.BODY, Font.BOLD, Theme.text());
        private final JLabel detail = Ui.muted("Local account");
        private final JLabel avatar = new JLabel();

        NavigationSidebar(List<String> pages, Consumer<String> navigate, Runnable signOut) {
            super(new BorderLayout());
            setBackground(Theme.surface());
            setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, 0));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.border()),
                    BorderFactory.createEmptyBorder(Theme.XL, Theme.GAP, Theme.GAP, Theme.GAP)));

            JLabel brand = Ui.label("Finora", 20f, Font.BOLD, Theme.text());
            brand.setIcon(Icons.disc("up", Theme.LIME, Theme.INK, 34));
            brand.setIconTextGap(Theme.MD);
            brand.setBorder(BorderFactory.createEmptyBorder(0, Theme.SM, Theme.XL, 0));

            String style = "background: " + Theme.hex(Theme.surface()) + "; foreground: " + Theme.hex(Theme.muted())
                    + "; hoverBackground: " + Theme.hex(Theme.soft()) + "; selectedBackground: "
                    + Theme.hex(Theme.isDark() ? Theme.INK_SOFT : Theme.INK)
                    + "; borderWidth: 0; margin: 10,14,10,10; focusWidth: 0; innerFocusWidth: 0; focusedBackground: "
                    + Theme.hex(Theme.soft());
            ButtonGroup group = new ButtonGroup();
            for (String name : pages) {
                JToggleButton item = new JToggleButton(name) {
                    @Override
                    protected void fireStateChanged() {
                        super.fireStateChanged();
                        java.awt.Color ink = isSelected() ? java.awt.Color.WHITE : Theme.muted();
                        setForeground(ink);
                        setIcon(Icons.line(name, isSelected() ? Theme.LIME : ink));
                    }
                };
                item.setName("nav:" + name);
                item.setIcon(Icons.line(name, Theme.muted()));
                item.setIconTextGap(Theme.MD);
                item.setHorizontalAlignment(SwingConstants.LEFT);
                item.putClientProperty("FlatLaf.style", style);
                item.addActionListener(e -> navigate.accept(name));
                item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
                group.add(item);
                items.put(name, item);
                Ui.add(menu, item, Theme.XS);
            }

            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            top.add(brand, BorderLayout.NORTH);
            top.add(menu, BorderLayout.CENTER);

            JButton open = new JButton();
            open.setName("account");
            open.setLayout(new BorderLayout(Theme.SM, 0));
            open.add(avatar, BorderLayout.WEST);
            open.add(Ui.column(account, detail), BorderLayout.CENTER);
            open.setToolTipText("Profile and settings");
            open.getAccessibleContext().setAccessibleName("Profile and settings");
            open.putClientProperty("JButton.buttonType", "borderless");
            open.putClientProperty("FlatLaf.style", "margin: 0,0,0,0; arc: 14");
            open.addActionListener(e -> navigate.accept("Settings"));
            IconButton out = new IconButton("logout", "Log out", 32, signOut);
            out.setName("logout");

            JPanel bottom = new JPanel(new BorderLayout(Theme.XS, 0)) {
                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = Icons.smooth(graphics);
                    g.setColor(Theme.soft());
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                    g.dispose();
                }
            };
            bottom.setOpaque(false);
            bottom.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 8));
            bottom.add(open, BorderLayout.CENTER);
            JPanel side = new JPanel(new java.awt.GridBagLayout());
            side.setOpaque(false);
            side.add(out);
            bottom.add(side, BorderLayout.EAST);

            add(top, BorderLayout.NORTH);
            add(bottom, BorderLayout.SOUTH);
        }

        void select(String name) {
            items.get(name).setSelected(true);
        }

        void showUser(User user) {
            account.setText(user.getName());
            avatar.setIcon(Icons.text(user.getName().substring(0, 1).toUpperCase(java.util.Locale.ROOT),
                    Theme.LIME, Theme.INK, 36));
            detail.setText("Local  ·  " + user.getCurrency().name());
        }
    }

    /** Header: judul dan deskripsi halaman, pemilih bulan, notifikasi, tema, dan avatar. */
    static class TopNavigation extends JPanel {
        private final JLabel title = Ui.label("", 24f, Font.BOLD, Theme.text());
        private final JLabel subtitle = Ui.muted("");
        private final JButton monthLabel;
        private final JPanel monthPill;
        private final IconButton bell;
        private final JButton avatar;
        private List<Notice> notices = List.of();
        private final JPanel pageActions = new JPanel(new java.awt.BorderLayout());

        TopNavigation(Consumer<Integer> shiftMonth, Runnable thisMonth, Consumer<String> navigate,
                      Runnable toggleTheme) {
            super(new java.awt.BorderLayout(Theme.GAP, 0));
            setBackground(Theme.background());
            setBorder(BorderFactory.createEmptyBorder(Theme.LG, Theme.XL, Theme.MD, Theme.XL));

            IconButton previous = new IconButton("left", "Previous month", Theme.CONTROL_HEIGHT, () -> shiftMonth.accept(-1));
            previous.setName("previousMonth");
            IconButton next = new IconButton("right", "Next month", Theme.CONTROL_HEIGHT, () -> shiftMonth.accept(1));
            next.setName("nextMonth");
            monthLabel = Ui.button("", thisMonth);
            monthLabel.setName("monthLabel");
            monthLabel.setToolTipText("Back to the current month");
            monthLabel.setPreferredSize(new Dimension(150, Theme.CONTROL_HEIGHT));
            monthPill = Ui.inline(previous, monthLabel, next);

            bell = new IconButton("bell", "Notifications", Theme.CONTROL_HEIGHT, this::showNotices);
            IconButton theme = new IconButton(Theme.isDark() ? "sun" : "moon",
                    Theme.isDark() ? "Light mode" : "Dark mode", Theme.CONTROL_HEIGHT, toggleTheme);
            theme.setName("themeToggle");
            avatar = new JButton();
            avatar.setName("avatar");
            avatar.putClientProperty("JButton.buttonType", "borderless");
            avatar.putClientProperty("FlatLaf.style", "margin: 0,0,0,0");
            avatar.setPreferredSize(new Dimension(Theme.CONTROL_HEIGHT, Theme.CONTROL_HEIGHT));
            avatar.addActionListener(e -> navigate.accept("Settings"));

            JPanel actions = new JPanel(new GridBagLayout());
            actions.setOpaque(false);
            pageActions.setOpaque(false);
            actions.add(Ui.inline(pageActions, monthPill, bell, theme, avatar));
            add(Ui.column(title, subtitle), java.awt.BorderLayout.CENTER);
            add(actions, java.awt.BorderLayout.EAST);
            this.navigate = navigate;
        }

        private final Consumer<String> navigate;

        void show(String page, String description, YearMonth month, boolean monthMatters,
                  List<Notice> current, String userName, javax.swing.JComponent extra) {
            pageActions.removeAll();
            pageActions.setVisible(extra != null);
            if (extra != null) {
                level(extra);
                pageActions.add(extra);
            }
            revalidate();
            repaint();
            title.setText(page);
            subtitle.setText(description);
            monthLabel.setText(month.format(BasePanel.MONTH));
            monthPill.setVisible(monthMatters);
            notices = current;
            bell.setToolTipText(current.isEmpty() ? "No notifications" : current.size() + " notification(s)");
            bell.setIcon(new javax.swing.Icon() {
                @Override
                public void paintIcon(java.awt.Component c, Graphics graphics, int x, int y) {
                    Icons.line("bell", Theme.text()).paintIcon(c, graphics, x, y);
                    if (!current.isEmpty()) {
                        Graphics2D g = Icons.smooth(graphics);
                        g.setColor(Theme.EXPENSE_FILL);
                        g.fillOval(x + 11, y, 7, 7);
                        g.dispose();
                    }
                }

                @Override
                public int getIconWidth() {
                    return 18;
                }

                @Override
                public int getIconHeight() {
                    return 18;
                }
            });
            avatar.setIcon(Icons.text(userName.substring(0, 1).toUpperCase(java.util.Locale.ROOT),
                    Theme.isDark() ? Theme.LIME : Theme.INK, Theme.isDark() ? Theme.INK : Theme.LIME, 36));
            avatar.setToolTipText(userName + ": profile and preferences");
            avatar.getAccessibleContext().setAccessibleName("Profile");
        }

        /** Menyamakan tinggi semua tombol dan drop-down di header. */
        private static void level(java.awt.Component component) {
            if (component instanceof javax.swing.JComboBox<?> combo) {
                // Tombol digambar 1px di dalam batasnya untuk cincin fokus; combo box tidak.
                combo.setPreferredSize(null);
                combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, Theme.CONTROL_HEIGHT - 2));
            } else if (component instanceof javax.swing.AbstractButton) {
                // FlatLaf menaikkan tinggi dan tetap menyesuaikan lebar dengan teks.
                ((javax.swing.JComponent) component).putClientProperty("JComponent.minimumHeight",
                        Theme.CONTROL_HEIGHT);
            } else if (component instanceof java.awt.Container container) {
                for (java.awt.Component child : container.getComponents()) {
                    level(child);
                }
            }
        }

        /** Menampilkan daftar pemberitahuan di bawah ikon lonceng. */
        private void showNotices() {
            JPopupMenu menu = new JPopupMenu();
            menu.setName("notifications");
            menu.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.border()),
                    BorderFactory.createEmptyBorder(Theme.SM, Theme.SM, Theme.SM, Theme.SM)));
            if (notices.isEmpty()) {
                JMenuItem none = new JMenuItem("You're all caught up.");
                none.setEnabled(false);
                menu.add(none);
            }
            for (Notice notice : notices) {
                JMenuItem item = new JMenuItem(notice.title() + "  ·  " + notice.detail());
                item.putClientProperty("html.disable", Boolean.TRUE);
                Color dot = notice.urgent() ? Theme.EXPENSE_FILL : Theme.WARNING_FILL;
                item.setIcon(Icons.text("!", dot, Theme.INK, 18));
                item.addActionListener(e -> navigate.accept(notice.page()));
                menu.add(item);
            }
            menu.show(bell, bell.getWidth() - menu.getPreferredSize().width, bell.getHeight() + 6);
        }
    }
}
