package view;

import app.Accounts;
import app.AppContext;
import exception.FinoraException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import view.Card.Charts;
import view.Theme.Icons;
import view.Ui.IconButton;
import view.Ui.Layouts;
import view.Ui.PrimaryButton;

/** Masuk atau daftar, dipilih lewat dua tab. */
class AuthPanel extends JPanel {
    private static final int FORM_WIDTH = 340;

    private final Accounts accounts;
    private final Consumer<AppContext> signedIn;
    private final Card card = new Card();
    private String typedName = "";

    AuthPanel(Accounts accounts, boolean signingUp, Consumer<AppContext> signedIn, Runnable back) {
        super(new BorderLayout());
        setBackground(Theme.background());
        this.accounts = accounts;
        this.signedIn = signedIn;

        card.pad(32);
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        centre.add(card);

        IconButton home = new IconButton("left", "Back", 40, back);
        home.setName("back");
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.setBorder(BorderFactory.createEmptyBorder(Theme.LG, Theme.LG, Theme.LG, Theme.LG));
        right.add(Ui.inline(home), BorderLayout.NORTH);
        right.add(centre, BorderLayout.CENTER);

        JPanel art = new Art();
        art.setPreferredSize(new Dimension(500, 0));
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setBorder(BorderFactory.createEmptyBorder(Theme.LG, Theme.LG, Theme.LG, 0));
        left.add(art);

        add(left, BorderLayout.WEST);
        add(right, BorderLayout.CENTER);
        showTab(signingUp);
    }

    /** Menyusun ulang kartu sesuai tab yang dipilih. */
    private void showTab(boolean signingUp) {
        JTextField name = new JTextField(typedName);
        name.setName("authName");
        name.putClientProperty("JTextField.placeholderText", "Your name");
        JPasswordField password = passwordField();
        password.setName("authPassword");
        password.putClientProperty("JTextField.placeholderText",
                signingUp ? "At least 6 characters" : "Your password");
        JPasswordField confirm = passwordField();
        confirm.setName("authConfirm");
        confirm.putClientProperty("JTextField.placeholderText", "Type it again");

        JPanel form = Ui.column(tabs(signingUp));
        Ui.add(form, Ui.label(signingUp ? "Create account" : "Welcome back", 26f, Font.BOLD, Theme.text()),
                Theme.XL);
        Ui.add(form, Ui.muted(signingUp ? "Your data is stored only on this computer."
                : "Log in to open your finances."), Theme.XS);
        field(form, "Name", name);
        field(form, "Password", password);
        if (signingUp) {
            field(form, "Confirm password", confirm);
        }
        JLabel error = Ui.label(" ", Theme.CAPTION, Font.PLAIN, Theme.expense());
        error.setVisible(false);
        Ui.add(form, error, Theme.MD);

        PrimaryButton submit = new PrimaryButton(signingUp ? "Sign up" : "Log in", () -> {
        });
        submit.setName("submit");
        submit.addActionListener(e -> {
            char[] first = password.getPassword();
            char[] second = confirm.getPassword();
            try {
                signedIn.accept(signingUp ? accounts.register(name.getText(), first, second)
                        : accounts.login(name.getText(), first));
            } catch (FinoraException ex) {
                error.setText(ex.getMessage());
                error.setVisible(true);
                password.selectAll();
                password.requestFocusInWindow();
                card.revalidate();
            } finally {
                Arrays.fill(first, '\0');
                Arrays.fill(second, '\0');
            }
        });
        // Tombol Enter pada kolom terakhir langsung mengirim form.
        (signingUp ? confirm : password).addActionListener(e -> submit.doClick());
        submit.setMaximumSize(new Dimension(FORM_WIDTH, 44));
        submit.setPreferredSize(new Dimension(FORM_WIDTH, 44));
        Ui.add(form, submit, Theme.LG);

        card.removeAll();
        card.add(form);
        card.revalidate();
        card.repaint();
        SwingUtilities.invokeLater(() -> (name.getText().isEmpty() ? name : password).requestFocusInWindow());
        name.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                typedName = name.getText();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                typedName = name.getText();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                typedName = name.getText();
            }
        });
    }

    /** Tab pilihan antara masuk dan daftar. */
    private JPanel tabs(boolean signingUp) {
        JPanel tabs = new JPanel(new java.awt.GridLayout(1, 2, 4, 0)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = Icons.smooth(graphics);
                g.setColor(Theme.soft());
                g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g.dispose();
            }
        };
        tabs.setOpaque(false);
        tabs.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        ButtonGroup group = new ButtonGroup();
        for (boolean register : new boolean[]{false, true}) {
            JToggleButton tab = new JToggleButton(register ? "Sign up" : "Log in", register == signingUp);
            tab.setName(register ? "tab:register" : "tab:login");
            tab.setFont(Theme.font(Font.BOLD, Theme.BODY));
            tab.putClientProperty("FlatLaf.style", "borderWidth: 0; focusWidth: 0; background: "
                    + Theme.hex(Theme.soft()) + "; selectedBackground: " + Theme.hex(Theme.INK)
                    + "; selectedForeground: #FFFFFF");
            tab.addActionListener(e -> {
                if (register != signingUp) {
                    showTab(register);
                }
            });
            group.add(tab);
            tabs.add(tab);
        }
        tabs.setPreferredSize(new Dimension(FORM_WIDTH, 44));
        tabs.setMaximumSize(new Dimension(FORM_WIDTH, 44));
        return tabs;
    }

    static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField(20);
        field.putClientProperty("FlatLaf.style", "showRevealButton: true");
        return field;
    }

    private static void field(JPanel form, String label, JComponent input) {
        JLabel caption = Ui.muted(label);
        caption.setLabelFor(input);
        input.getAccessibleContext().setAccessibleName(label);
        input.setPreferredSize(new Dimension(FORM_WIDTH, 42));
        input.setMaximumSize(new Dimension(FORM_WIDTH, 42));
        Ui.add(form, caption, Theme.GAP);
        Ui.add(form, input, 6);
    }

    /** Panel merek berwarna gelap: judul utama dan manfaat yang diperoleh dari akun. */
    private static final class Art extends JPanel {
        Art() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(40, 44, 44, 44));
            JLabel brand = Ui.label("Finora", 20f, Font.BOLD, Color.WHITE);
            brand.setIcon(Icons.disc("up", Theme.LIME, Theme.INK, 36));
            brand.setIconTextGap(Theme.MD);

            JPanel words = Ui.column(
                    Ui.label("Know where every", 36f, Font.BOLD, Color.WHITE),
                    Ui.label("rupiah goes.", 36f, Font.BOLD, Theme.LIME));
            int gap = 32;
            for (String[] point : new String[][]{{"Transactions", "Income and expenses in one place"},
                {"Budgets", "Warnings before you overspend"},
                {"Savings Goals", "Progress toward what you want"}}) {
                JLabel line = Ui.label(point[1], 14f, Font.PLAIN, new Color(0xD6D6D6));
                line.setIcon(Icons.disc(point[0], new Color(255, 255, 255, 22), Theme.LIME, 36));
                line.setIconTextGap(Theme.MD);
                Ui.add(words, line, gap);
                gap = Theme.MD;
            }
            add(brand, BorderLayout.NORTH);
            add(words, BorderLayout.SOUTH);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = Icons.smooth(graphics);
            g.setColor(Theme.INK);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 36, 36);
            g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 36, 36));
            g.setPaint(new java.awt.RadialGradientPaint(getWidth(), 0, Math.max(1, getWidth()),
                    new float[]{0f, 1f}, new Color[]{new Color(198, 255, 0, 130), new Color(198, 255, 0, 0)}));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }

    /**
     * Layar pertama: judul besar, gambaran produk, dan penjelasan fungsi aplikasi. Gambaran
     * tersebut hanya ilustrasi, bukan data pengguna.
     */
    static class LandingPanel extends JPanel {

        LandingPanel(boolean hasAccount, Runnable logIn, Runnable signUp) {
            super(new BorderLayout());
            setBackground(Theme.background());
            JLabel brand = Ui.label("Finora", 20f, Font.BOLD, Theme.text());
            brand.setIcon(Icons.disc("up", Theme.LIME, Theme.INK, 34));
            brand.setIconTextGap(Theme.MD);
            JButton login = Ui.button("Log in", logIn);
            login.setName("landingLogin");
            JButton register = new PrimaryButton("Sign up", signUp);
            register.setName("landingSignUp");
            JPanel header = Ui.row(brand, Ui.inline(login, register));
            header.setBorder(BorderFactory.createEmptyBorder(Theme.LG, 48, Theme.MD, 48));

            Layouts.Page page = new Layouts.Page();
            page.setBorder(BorderFactory.createEmptyBorder(Theme.LG, 48, 48, 48));

            JPanel headline = Ui.column(
                    Ui.label("Money, finally", 64f, Font.BOLD, Theme.text()),
                    Ui.label("in focus.", 64f, Font.BOLD, Theme.text()));
            JButton start = new PrimaryButton(hasAccount ? "Open my finances" : "Create my account",
                    hasAccount ? logIn : signUp);
            start.setName("landingStart");
            JPanel pitch = Ui.column(
                    Ui.body("Track income and expenses, set budgets and grow your savings."),
                    Ui.muted("Everything is stored on this computer. No internet account needed."));
            Ui.add(pitch, Ui.inline(start), Theme.GAP);
            JPanel bottomAligned = new JPanel(new BorderLayout());
            bottomAligned.setOpaque(false);
            bottomAligned.add(pitch, BorderLayout.SOUTH);
            page.block(Layouts.row(900, 1, new int[]{3, 2}, headline, bottomAligned));

            page.block(new Preview());

            page.block(spacer(Ui.label("What you can do", 28f, Font.BOLD, Theme.text())));
            page.block(Layouts.grid(240, 4, List.of(
                    feature(Card.Tone.DARK, "Transactions", "Record everything",
                            "Income and expenses with category, date and payment method."),
                    feature(Card.Tone.LIGHT, "Budgets", "Stay inside limits",
                            "Monthly and per-category budgets that warn before you overspend."),
                    feature(Card.Tone.LIGHT, "Savings Goals", "Reach your goals",
                            "Set a target and a deadline, then add contributions."),
                    feature(Card.Tone.LIGHT, "Financial Reports", "See the picture",
                            "Charts by month and category, with CSV export."))));
            page.block(spacer(Ui.muted("Finora  ·  Personal finance for your desktop")));

            JScrollPane scroll = new JScrollPane(page);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.getViewport().setBackground(Theme.background());
            add(header, BorderLayout.NORTH);
            add(scroll, BorderLayout.CENTER);
            SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
        }

        private static JComponent spacer(JComponent content) {
            JPanel panel = Ui.top(content);
            panel.setBorder(BorderFactory.createEmptyBorder(Theme.XL, 0, 0, 0));
            return panel;
        }

        private static Card feature(Card.Tone tone, String icon, String title, String text) {
            boolean dark = tone == Card.Tone.DARK;
            Card card = new Card(tone);
            card.pad(Theme.XL);
            card.add(new JLabel(Icons.disc(icon, dark ? Theme.LIME : Theme.soft(), dark ? Theme.INK : Theme.text(), 44),
                    JLabel.LEFT), BorderLayout.NORTH);
            JLabel body = Ui.label("<html><body style='width:170px'>" + text + "</body></html>", Theme.CAPTION,
                    Font.PLAIN, dark ? new Color(0xBDBDBD) : Theme.muted());
            body.putClientProperty("html.disable", null);
            JPanel words = Ui.column(Ui.label(title, 17f, Font.BOLD, dark ? Color.WHITE : Theme.text()));
            Ui.add(words, body, Theme.SM);
            card.add(words, BorderLayout.SOUTH);
            card.setPreferredSize(new Dimension(240, 200));
            card.liftOnHover();
            return card;
        }

        /**
         * Ilustrasi produk yang digambar pada kanvas 1000 x 440 lalu diskalakan mengikuti lebar.
         */
        private static final class Preview extends JComponent {
            private Timer timer;
            private long start;
            private double progress = 1;

            Preview() {
                setAlignmentX(LEFT_ALIGNMENT);
                getAccessibleContext();
                setToolTipText(null);
            }

            @Override
            public Dimension getPreferredSize() {
                int width = getWidth() > 0 ? getWidth() : 1100;
                return new Dimension(width, (int) (Math.min(width, 1200) * 0.44));
            }

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }

            @Override
            public void setBounds(int x, int y, int width, int height) {
                boolean changed = width != getWidth();
                super.setBounds(x, y, width, height);
                if (changed) {
                    SwingUtilities.invokeLater(this::revalidate);
                }
            }

            @Override
            public void addNotify() {
                super.addNotify();
                start = System.currentTimeMillis();
                progress = 0;
                timer = new Timer(16, e -> {
                    double t = Math.min(1, (System.currentTimeMillis() - start) / 900.0);
                    progress = 1 - Math.pow(1 - t, 3);
                    repaint();
                    if (t >= 1) {
                        timer.stop();
                    }
                });
                timer.start();
            }

            @Override
            public void removeNotify() {
                timer.stop();
                super.removeNotify();
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = Icons.smooth(graphics);
                double scale = Math.min(getWidth(), 1200) / 1000.0;
                g.translate((getWidth() - 1000 * scale) / 2, 0);
                g.scale(scale, scale);

                g.setColor(Theme.isDark() ? new Color(0x191919) : new Color(0xE9E9ED));
                g.fillRoundRect(0, 20, 1000, 420, 44, 44);

                // kartu saldo gelap dengan pendaran warna lime
                g.setColor(Theme.INK);
                g.fillRoundRect(24, 44, 290, 180, 30, 30);
                g.setPaint(new java.awt.RadialGradientPaint(300, 220, 230, new float[]{0f, 1f},
                        new Color[]{new Color(198, 255, 0, 150), new Color(198, 255, 0, 0)}));
                g.fillRoundRect(24, 44, 290, 180, 30, 30);
                text(g, "Total balance", 48, 80, 13, Font.PLAIN, new Color(0xBDBDBD));
                text(g, "Rp 12.450.000", 48, 150, 30, Font.BOLD, Color.WHITE);
                text(g, "+12.5% vs last month", 48, 192, 12, Font.PLAIN, Theme.LIME);

                // kartu grafik
                panel(g, 330, 44, 420, 372);
                text(g, "Financial activity", 354, 80, 15, Font.BOLD, Theme.text());
                int[] heights = {120, 170, 140, 205, 175, 245};
                String[] months = {"Jun", "Jul", "Aug", "Sep", "Oct", "Nov"};
                for (int i = 0; i < heights.length; i++) {
                    int h = (int) (heights[i] * progress);
                    g.setColor(i == 5 ? Theme.LIME : Theme.soft());
                    g.fillRoundRect(356 + i * 64, 380 - h, 44, h, 16, 16);
                    text(g, months[i], 366 + i * 64, 402, 11, Font.PLAIN, Theme.muted());
                }

                // kartu anggaran
                panel(g, 24, 240, 290, 176);
                text(g, "Budget overview", 48, 276, 15, Font.BOLD, Theme.text());
                String[] names = {"Food", "Transport", "Shopping"};
                double[] used = {0.62, 0.40, 0.86};
                for (int i = 0; i < 3; i++) {
                    int y = 308 + i * 36;
                    text(g, names[i], 48, y, 12, Font.PLAIN, Theme.muted());
                    g.setColor(Theme.soft());
                    g.fillRoundRect(130, y - 8, 160, 8, 8, 8);
                    g.setColor(i == 2 ? Theme.WARNING_FILL : Theme.incomeLine());
                    g.fillRoundRect(130, y - 8, (int) (160 * used[i] * progress), 8, 8, 8);
                }

                // kartu grafik cincin
                panel(g, 766, 44, 210, 372);
                text(g, "Savings", 790, 80, 15, Font.BOLD, Theme.text());
                g.setStroke(new java.awt.BasicStroke(16, java.awt.BasicStroke.CAP_ROUND,
                        java.awt.BasicStroke.JOIN_ROUND));
                g.setColor(Theme.soft());
                g.drawOval(806, 118, 130, 130);
                g.setColor(Theme.incomeLine());
                g.drawArc(806, 118, 130, 130, 90, (int) (-250 * progress));
                text(g, Math.round(69 * progress) + "%", 846, 194, 28, Font.BOLD, Theme.text());
                text(g, "Laptop fund", 790, 300, 13, Font.BOLD, Theme.text());
                text(g, "Rp 8.300.000 saved", 790, 322, 12, Font.PLAIN, Theme.muted());

                g.dispose();
            }

            private static void panel(Graphics2D g, int x, int y, int width, int height) {
                g.setColor(Theme.surface());
                g.fillRoundRect(x, y, width, height, 30, 30);
            }

            private static void text(Graphics2D g, String value, int x, int y, float size, int style, Color color) {
                g.setFont(Theme.font(style, size));
                g.setColor(color);
                g.drawString(value, x, y);
            }
        }
    }
}
