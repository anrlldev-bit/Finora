package view;

import app.Accounts;
import app.AppContext;
import exception.FinoraException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.util.Arrays;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

/** Log in or sign up, switched with two tabs. */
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

    /** Rebuilds the card for the chosen tab. */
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
        // Enter in the last field submits.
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

    /** Dark brand panel: headline and what the account gives you. */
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
}
