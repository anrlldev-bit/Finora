package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import model.Money.Currency;
import model.PaymentMethod;
import model.User;
import view.MainFrame.BasePanel;
import view.ModalDialog.ToastNotification;
import view.Theme.CategoryIcons;
import view.Theme.Icons;
import view.Ui.FilterDropdown;
import view.Ui.IconButton;
import view.Ui.Layouts;
import view.Ui.PrimaryButton;
import view.Ui.ToggleSwitch;

/** Layar profil, tema, peringatan anggaran, keamanan, dan metode pembayaran. */
class SettingsPanel extends BasePanel {
    private final JTextField name = new JTextField(20);
    private final FilterDropdown<Currency> currency = new FilterDropdown<>("currency",
            c -> c == null ? "" : c.name() + "  (" + c.format(java.math.BigDecimal.valueOf(1000)) + ")");
    private final JToggleButton light = themeTile("Light", false);
    private final JToggleButton dark = themeTile("Dark", true);
    private final JSpinner threshold = new JSpinner(new SpinnerNumberModel(80, 50, 100, 5));
    private final ToggleSwitch confirmOverBudget = new ToggleSwitch("Ask before saving an expense over budget");
    private final JPanel profile = holder();
    private final JPanel methods = holder();

    SettingsPanel(AppContext app, MainFrame frame) {
        super(app, frame);
        name.setName("profileName");
        threshold.setName("threshold");
        confirmOverBudget.setName("confirmOverBudget");
        for (Currency c : Currency.values()) {
            currency.addItem(c);
        }
        ButtonGroup themes = new ButtonGroup();
        light.addActionListener(e -> Ui.run(this, () -> pickTheme(false)));
        dark.addActionListener(e -> Ui.run(this, () -> pickTheme(true)));
        themes.add(light);
        themes.add(dark);

        JPanel account = Layouts.grid(240, 2, java.util.List.of(
                field("Your name", name), field("Currency (symbol only, no conversion)", currency)));

        JPanel appearance = new JPanel(new GridLayout(1, 2, Theme.MD, 0));
        appearance.setOpaque(false);
        appearance.add(light);
        appearance.add(dark);

        JPanel alerts = Ui.column(Ui.row(Ui.column(Ui.body("Budget warning level"),
                Ui.muted("A budget turns to Warning at this percentage")), Ui.top(threshold)));
        Ui.add(alerts, confirmOverBudget, Theme.GAP);

        JPanel security = Ui.row(Ui.column(Ui.body("Password"),
                Ui.muted("Needed to open your finances in Finora")),
                Ui.top(Ui.button("Change password", this::changePassword)));

        JPanel right = Ui.column(Card.titled("Profile", null, null, account));
        Ui.add(right, Card.titled("Appearance", "Applied as soon as you pick one", null, appearance), Theme.GAP);
        Ui.add(right, Card.titled("Budget alerts", null, null, alerts), Theme.GAP);
        Ui.add(right, Ui.inline(new PrimaryButton("Save preferences", this::savePreferences)), Theme.GAP);
        Ui.add(right, Card.titled("Security", null, null, security), Theme.XL);
        Ui.add(right, Card.titled("Payment methods", "Used on every transaction",
                Ui.inline(Ui.button("Add method", () -> methodDialog(null))), methods), Theme.GAP);

        page.block(Layouts.row(940, 1, new int[]{1, 2}, Ui.top(profile), right));
    }

    private static JPanel field(String label, JComponent input) {
        input.setPreferredSize(new Dimension(200, Theme.CONTROL_HEIGHT));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.CONTROL_HEIGHT));
        JPanel group = Ui.column(Ui.muted(label));
        Ui.add(group, input, Theme.XS);
        return group;
    }

    /** Gambar kecil jendela dalam tema tersebut. */
    private static JToggleButton themeTile(String text, boolean darkTile) {
        JToggleButton tile = new JToggleButton(text);
        tile.setName("theme:" + text);
        tile.setVerticalTextPosition(SwingConstants.BOTTOM);
        tile.setHorizontalTextPosition(SwingConstants.CENTER);
        tile.setIconTextGap(Theme.SM);
        tile.setIcon(preview(darkTile));
        // Tanpa hiasan tombol: pratinjau bergaris tepi dan nama tebal menunjukkan pilihan.
        tile.setContentAreaFilled(false);
        tile.setBorderPainted(false);
        tile.setOpaque(false);
        tile.addItemListener(e -> tile.setFont(Theme.font(tile.isSelected() ? Font.BOLD : Font.PLAIN, Theme.BODY)));
        return tile;
    }

    private static Icon preview(boolean darkTile) {
        return new Icon() {
            @Override
            public void paintIcon(java.awt.Component c, Graphics graphics, int x, int y) {
                Graphics2D g = Icons.smooth(graphics);
                g.setColor(new Color(darkTile ? 0x101010 : 0xF4F4F6));
                g.fillRoundRect(x, y, 150, 84, 18, 18);
                g.setColor(new Color(darkTile ? 0x191919 : 0xFFFFFF));
                g.fillRoundRect(x + 8, y + 8, 30, 68, 10, 10);
                g.fillRoundRect(x + 46, y + 30, 96, 46, 10, 10);
                g.setColor(darkTile ? new Color(0x4A4A4A) : Theme.INK);
                g.fillRoundRect(x + 46, y + 8, 46, 16, 8, 8);
                g.setColor(new Color(darkTile ? 0x303030 : 0xFFFFFF));
                g.fillRoundRect(x + 96, y + 8, 46, 16, 8, 8);
                g.setColor(Theme.LIME);
                g.fillRoundRect(x + 12, y + 16, 22, 7, 7, 7);
                g.fillRoundRect(x + 56, y + 56, 12, 14, 4, 4);
                g.fillRoundRect(x + 74, y + 44, 12, 26, 4, 4);
                g.fillRoundRect(x + 92, y + 50, 12, 20, 4, 4);
                // Garis tepi mengikuti warna gambar, bukan tema aplikasi.
                Color edge = new Color(darkTile ? 0x3A3A3A : 0xDCDCE0);
                g.setColor(((JToggleButton) c).isSelected() ? Theme.incomeLine() : edge);
                g.setStroke(new java.awt.BasicStroke(((JToggleButton) c).isSelected() ? 2.5f : 1f));
                g.drawRoundRect(x, y, 149, 83, 18, 18);
                g.dispose();
            }

            @Override
            public int getIconWidth() {
                return 150;
            }

            @Override
            public int getIconHeight() {
                return 84;
            }
        };
    }

    @Override
    String subtitle() {
        return "Profile, theme and security.";
    }

    @Override
    void refresh() {
        User user = app.settings().user();
        name.setText(user.getName());
        currency.setSelectedItem(user.getCurrency());
        (user.isDarkMode() ? dark : light).setSelected(true);
        threshold.setValue(user.getWarningThreshold());
        confirmOverBudget.setSelected(user.isConfirmOverBudget());
        replace(profile, profileCard(user));
        replace(methods, methodList());
    }

    private Card profileCard(User user) {
        Card card = new Card(Card.Tone.DARK);
        card.pad(Theme.XL);
        Color quiet = new Color(0xBDBDBD);
        JLabel avatar = new JLabel(Icons.text(user.getName().substring(0, 1).toUpperCase(Locale.ROOT),
                Theme.LIME, Theme.INK, 72));
        JPanel body = Ui.column(avatar);
        Ui.add(body, Ui.label(user.getName(), 22f, Font.BOLD, Color.WHITE), Theme.GAP);
        Ui.add(body, Ui.label("Local account on this computer", Theme.CAPTION, Font.PLAIN, quiet), Theme.XS);
        Ui.add(body, stat("Transactions", app.transactions().findAll().size()), Theme.XL);
        Ui.add(body, stat("Savings goals", app.savings().findAll().size()), Theme.SM);
        Ui.add(body, stat("Categories", app.categories().findAll().size()), Theme.SM);
        card.add(body, BorderLayout.CENTER);
        card.add(Ui.inline(new PrimaryButton("Log out", frame::signOut)), BorderLayout.SOUTH);
        return card;
    }

    private static JPanel stat(String label, int value) {
        JPanel row = Ui.row(Ui.label(label, Theme.BODY, Font.PLAIN, new Color(0xBDBDBD)),
                Ui.label(String.valueOf(value), Theme.BODY, Font.BOLD, Color.WHITE));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 30)),
                BorderFactory.createEmptyBorder(8, 0, 0, 0)));
        return row;
    }

    private JPanel methodList() {
        JPanel list = Ui.column();
        for (PaymentMethod method : app.settings().paymentMethods()) {
            JLabel label = Ui.body(method.getName());
            String key = method.getName().contains("Cash") ? "coins"
                    : method.getName().contains("Bank") ? "business"
                    : method.getName().contains("Wallet") ? "phone" : "bills";
            label.setIcon(CategoryIcons.tile(key, new Color(0x64748B), 34));
            label.setIconTextGap(Theme.MD);
            IconButton rename = new IconButton("edit", "Rename " + method.getName(), 32,
                    () -> methodDialog(method));
            rename.setName("rename:" + method.getName());
            IconButton delete = new IconButton("trash", "Delete " + method.getName(), 32,
                    () -> deleteMethod(method));
            delete.setName("delete:" + method.getName());
            JPanel row = Ui.row(label, Ui.inline(rename, delete));
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(list.getComponentCount() == 0 ? 0 : 1, 0, 0, 0,
                            Theme.border()),
                    BorderFactory.createEmptyBorder(8, 0, 8, 0)));
            Ui.add(list, row, 0);
        }
        return list;
    }

    /** Langsung menerapkan tema; isian lain yang belum disimpan tetap dipertahankan. */
    private void pickTheme(boolean darkMode) {
        if (darkMode == app.settings().user().isDarkMode()) {
            return;
        }
        app.settings().toggleDarkMode();
        frame.applyTheme();
        SettingsPanel fresh = frame.open("Settings", SettingsPanel.class);
        fresh.name.setText(name.getText());
        fresh.currency.setSelectedItem(currency.getSelectedItem());
        fresh.threshold.setValue(threshold.getValue());
        fresh.confirmOverBudget.setSelected(confirmOverBudget.isSelected());
    }

    /** Menyimpan preferensi; jendela dibangun ulang jika tema berubah. */
    private void savePreferences() {
        boolean themeChanged = dark.isSelected() != app.settings().user().isDarkMode();
        app.settings().savePreferences(name.getText(), (Currency) currency.getSelectedItem(),
                dark.isSelected(), (Integer) threshold.getValue(), confirmOverBudget.isSelected());
        if (themeChanged) {
            frame.applyTheme();
        } else {
            refresh();
            frame.refreshChrome();
        }
        ToastNotification.success(frame, "Preferences saved");
    }

    private void changePassword() {
        ModalDialog dialog = new ModalDialog(this, "Change password");
        JPasswordField current = AuthPanel.passwordField();
        JPasswordField next = AuthPanel.passwordField();
        JPasswordField again = AuthPanel.passwordField();
        dialog.field("Current password", current);
        dialog.field("New password", next);
        dialog.field("Confirm password", again);
        dialog.open("Change", () -> {
            app.auth().changePassword(current.getPassword(), next.getPassword(), again.getPassword());
            ToastNotification.success(this, "Password changed");
            return true;
        });
    }

    private void methodDialog(PaymentMethod existing) {
        ModalDialog dialog = new ModalDialog(this, existing == null ? "New payment method" : "Rename method");
        JTextField title = new JTextField(existing == null ? "" : existing.getName(), 20);
        dialog.field("Name", title);
        dialog.open("Save", () -> {
            app.settings().savePaymentMethod(existing == null ? 0 : existing.getId(), title.getText());
            refresh();
            ToastNotification.success(this, "Payment method saved");
            return true;
        });
    }

    /** Menghapus metode pembayaran setelah dikonfirmasi. */
    private void deleteMethod(PaymentMethod method) {
        if (ModalDialog.confirm(this, "Delete payment method", "Delete \"" + method.getName() + "\"?",
                "Delete")) {
            app.settings().deletePaymentMethod(method);
            refresh();
            ToastNotification.success(this, "Payment method deleted");
        }
    }
}
