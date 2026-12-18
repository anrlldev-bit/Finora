package view;

import app.AppContext;
import exception.BudgetExceededException;
import exception.FinoraException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.GraphicsDevice;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.function.BooleanSupplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import model.Category;
import model.Expense;
import model.PaymentMethod;
import model.Transaction.TransactionFactory;
import model.Transaction;
import service.BudgetService.BudgetProgress;
import service.TransactionService;
import view.ModalDialog.ToastNotification;
import view.Theme.Icons;
import view.Ui.DateField;
import view.Ui.FilterDropdown;
import view.Ui.PrimaryButton;

/**
 * Modal bersudut membulat yang muncul perlahan di atas jendela yang digelapkan. Pada form, callback
 * simpan mengembalikan true untuk menutup; FinoraException ditampilkan di dalam dialog agar input
 * tidak hilang.
 */
class ModalDialog extends JDialog {
    private static final int WIDTH = 440;

    private final JPanel fields = Ui.column();
    private final JLabel error = Ui.label(" ", Theme.CAPTION, Font.PLAIN, Theme.expense());
    private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SM, 0));
    private final boolean translucent;

    ModalDialog(Component parent, String title) {
        super(parent == null ? null : parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent),
                title, Dialog.ModalityType.APPLICATION_MODAL);
        setName("modal");
        setUndecorated(true);
        GraphicsDevice device = getGraphicsConfiguration().getDevice();
        translucent = device.isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT);

        JPanel root = new JPanel(new BorderLayout(0, Theme.LG));
        root.setBackground(Theme.surface());
        root.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.border()),
                BorderFactory.createEmptyBorder(Theme.XL, Theme.XL, Theme.LG, Theme.XL)));
        JLabel heading = Ui.label(title, 18f, Font.BOLD, Theme.text());
        root.add(Ui.row(heading, new IconButtonClose(this::dispose)), BorderLayout.NORTH);
        root.add(fields, BorderLayout.CENTER);
        actions.setOpaque(false);
        JPanel south = Ui.column();
        error.setVisible(false);
        Ui.add(south, error, 0);
        Ui.add(south, actions, Theme.SM);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setWindowDecorationStyle(JRootPane.NONE);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        draggable(heading);
    }

    private static final class IconButtonClose extends JButton {
        IconButtonClose(Runnable close) {
            super("✕");
            setName("close");
            getAccessibleContext().setAccessibleName("Close");
            setToolTipText("Close");
            putClientProperty("JButton.buttonType", "borderless");
            addActionListener(e -> close.run());
        }
    }

    /** Membuat dialog dapat digeser dengan menarik judulnya. */
    private void draggable(Component handle) {
        MouseAdapter drag = new MouseAdapter() {
            private Point from;

            @Override
            public void mousePressed(MouseEvent e) {
                from = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                setLocation(getX() + e.getX() - from.x, getY() + e.getY() - from.y);
            }
        };
        handle.addMouseListener(drag);
        handle.addMouseMotionListener(drag);
    }

    void field(String label, JComponent input) {
        JLabel caption = Ui.muted(label);
        caption.setLabelFor(input);
        input.setName(label);
        input.getAccessibleContext().setAccessibleName(label);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, input.getPreferredSize().height + 8));
        Ui.add(fields, caption, fields.getComponentCount() == 0 ? 0 : Theme.MD);
        Ui.add(fields, input, Theme.XS);
    }

    void note(String text) {
        JLabel note = Ui.body(text);
        // HTML membungkus pesan panjang ke baris baru; teksnya di-escape terlebih dahulu.
        note.putClientProperty("html.disable", null);
        note.setText("<html><body style='width:280px'>" + escape(text) + "</body></html>");
        Ui.add(fields, note, fields.getComponentCount() == 0 ? 0 : Theme.MD);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>");
    }

    /** Menampilkan form dengan tombol Cancel dan tombol simpan utama. */
    void open(String saveText, BooleanSupplier onSave) {
        JButton save = new PrimaryButton(saveText, () -> {
        });
        save.setName("save");
        save.addActionListener(e -> {
            error.setVisible(false);
            try {
                if (onSave.getAsBoolean()) {
                    dispose();
                }
            } catch (FinoraException ex) {
                showError(ex.getMessage());
            } catch (RuntimeException ex) {
                ex.printStackTrace();
                showError("Unexpected error: " + ex.getMessage());
            }
        });
        actions.add(Ui.button("Cancel", this::dispose));
        actions.add(save);
        getRootPane().setDefaultButton(save);
        present();
    }

    /** Menampilkan pesan error di dalam dialog tanpa menghapus isian. */
    private void showError(String text) {
        error.putClientProperty("html.disable", null);
        error.setText("<html><body style='width:280px'>" + escape(text) + "</body></html>");
        error.setVisible(true);
        pack();
        setSize(Math.max(WIDTH, getWidth()), getHeight());
    }

    private void present() {
        pack();
        setSize(Math.max(WIDTH, getWidth()), getHeight());
        setLocationRelativeTo(getOwner());
        Component previousGlass = dim();
        if (translucent) {
            setShape(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 28, 28));
            setOpacity(0f);
            Timer fade = new Timer(15, null);
            fade.addActionListener(e -> {
                float next = Math.min(1f, getOpacity() + 0.12f);
                setOpacity(next);
                if (next >= 1f) {
                    fade.stop();
                }
            });
            fade.start();
        }
        setVisible(true);
        // setVisible menahan eksekusi sampai dialog ditutup; setelah itu efek gelap dihilangkan.
        if (previousGlass != null) {
            RootPaneContainer owner = (RootPaneContainer) getOwner();
            owner.getGlassPane().setVisible(false);
            owner.getRootPane().setGlassPane(previousGlass);
        }
    }

    /** Menggelapkan jendela induk dan mengembalikan glass pane sebelumnya. */
    private Component dim() {
        if (!(getOwner() instanceof RootPaneContainer owner) || getOwner() instanceof ModalDialog) {
            return null;
        }
        Component previous = owner.getGlassPane();
        JPanel shade = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(0, 0, 0, 110));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        shade.setOpaque(false);
        owner.getRootPane().setGlassPane(shade);
        shade.setVisible(true);
        return previous;
    }

    @Override
    public void setSize(int width, int height) {
        super.setSize(width, height);
        if (translucent && isUndecorated()) {
            setShape(new java.awt.geom.RoundRectangle2D.Float(0, 0, width, height, 28, 28));
        }
    }

    static void message(Component parent, String title, String text) {
        ModalDialog dialog = new ModalDialog(parent, title);
        dialog.note(text);
        JButton ok = new PrimaryButton("OK", dialog::dispose);
        dialog.actions.add(ok);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.present();
    }

    /** Dialog konfirmasi; bernilai true jika pengguna menyetujui. */
    static boolean confirm(Component parent, String title, String text, String yes) {
        ModalDialog dialog = new ModalDialog(parent, title);
        dialog.note(text);
        boolean[] answer = {false};
        JButton accept = new PrimaryButton(yes, () -> {
            answer[0] = true;
            dialog.dispose();
        });
        accept.setName("confirm");
        dialog.actions.add(Ui.button("Cancel", dialog::dispose));
        dialog.actions.add(accept);
        dialog.present();
        return answer[0];
    }

    /** Pesan singkat yang meluncur masuk di kanan bawah jendela. */
    static class ToastNotification extends JLabel {

        private ToastNotification(String message, Color dot) {
            super(message);
            setName("toast");
            putClientProperty("html.disable", Boolean.TRUE);
            setIcon(Icons.text("•", dot, Theme.INK, 14));
            setIconTextGap(Theme.SM);
            setForeground(Color.WHITE);
            setFont(Theme.font(java.awt.Font.PLAIN, Theme.BODY));
            setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 20));
        }

        static void success(Component source, String message) {
            show(source, message, Theme.LIME);
        }

        static void warning(Component source, String message) {
            show(source, message, Theme.WARNING_FILL);
        }

        static void error(Component source, String message) {
            show(source, message, Theme.EXPENSE_FILL);
        }

        private static void show(Component source, String message, Color dot) {
            Component root = source instanceof RootPaneContainer ? source : SwingUtilities.getWindowAncestor(source);
            if (!(root instanceof RootPaneContainer container)) {
                return;
            }
            JLayeredPane layers = container.getLayeredPane();
            for (Component old : layers.getComponentsInLayer(JLayeredPane.POPUP_LAYER)) {
                if (old instanceof ToastNotification) {
                    layers.remove(old);
                }
            }
            ToastNotification toast = new ToastNotification(message, dot);
            Dimension size = toast.getPreferredSize();
            int width = Math.min(size.width, layers.getWidth() - 48);
            int x = layers.getWidth() - width - 24;
            int target = layers.getHeight() - size.height - 24;
            toast.setBounds(x, target + 24, width, size.height);
            layers.add(toast, JLayeredPane.POPUP_LAYER);
            Timer slide = new Timer(15, null);
            slide.addActionListener(e -> {
                int y = Math.max(target, toast.getY() - 4);
                toast.setLocation(x, y);
                if (y == target) {
                    slide.stop();
                }
            });
            slide.start();
            Timer hide = new Timer(3500, e -> {
                layers.remove(toast);
                layers.repaint();
            });
            hide.setRepeats(false);
            hide.start();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = Icons.smooth(graphics);
            g.setColor(Theme.isDark() ? new Color(0x303030) : Theme.INK);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Dialog tambah dan edit; semua aturan berada di TransactionService. */
    final static class TransactionDialog {

        private TransactionDialog() {
        }

        static String typeLabel(String code) {
            return code == null ? "All types"
                    : code.charAt(0) + code.substring(1).toLowerCase(java.util.Locale.ROOT);
        }

        /**
         * existing bernilai null saat menambah; startType memilih jenis awal untuk catatan baru.
         */
        static void open(Component parent, AppContext app, Transaction existing, String startType,
                         Runnable onSaved) {
            ModalDialog dialog = new ModalDialog(parent,
                    existing == null ? "Add transaction" : "Edit transaction");

            FilterDropdown<String> type = new FilterDropdown<>("Type", TransactionDialog::typeLabel);
            TransactionFactory.types().forEach(type::addItem);
            JTextField title = new JTextField(24);
            JTextField amount = new JTextField();
            amount.putClientProperty("JTextField.placeholderText",
                    "e.g. " + app.settings().user().getCurrency().example());
            FilterDropdown<Category> category = new FilterDropdown<>("Category",
                    c -> c == null ? "" : c.getName());
            DateField date = new DateField();
            date.setText(LocalDate.now().toString());
            FilterDropdown<PaymentMethod> method = new FilterDropdown<>("Payment method",
                    m -> m == null ? "" : m.getName());
            app.settings().paymentMethods().forEach(method::addItem);
            JTextField description = new JTextField();

            Runnable loadCategories = () -> {
                category.removeAllItems();
                app.categories().findByType((String) type.getSelectedItem()).forEach(category::addItem);
            };
            type.setSelectedItem(existing != null ? existing.getTransactionType()
                    : startType != null ? startType : Expense.TYPE);
            loadCategories.run();
            type.addActionListener(e -> Ui.run(dialog, loadCategories));

            if (existing != null) {
                title.setText(existing.getTitle());
                amount.setText(app.settings().user().getCurrency().formatPlain(existing.getAmount()));
                category.setSelectedItem(existing.getCategory());
                date.setText(existing.getDate().toString());
                method.setSelectedItem(existing.getPaymentMethod());
                description.setText(existing.getDescription());
            }

            dialog.field("Type", type);
            dialog.field("Title", title);
            dialog.field("Amount", amount);
            dialog.field("Category", category);
            dialog.field("Date", date);
            dialog.field("Payment method", method);
            dialog.field("Description", description);

            dialog.open("Save", () -> {
                Transaction t = app.transactions().build(existing == null ? 0 : existing.getId(),
                        new TransactionService.Form((String) type.getSelectedItem(), title.getText(),
                                amount.getText(), (Category) category.getSelectedItem(), date.getText(),
                                (PaymentMethod) method.getSelectedItem(), description.getText()));
                try {
                    app.transactions().save(t, false);
                } catch (BudgetExceededException e) {
                    if (!ModalDialog.confirm(dialog, "Budget exceeded", e.getMessage() + "\n\nSave it anyway?",
                            "Save anyway")) {
                        return false;
                    }
                    app.transactions().save(t, true);
                }
                onSaved.run();
                notifyResult(parent, app, t);
                return true;
            });
        }

        /**
         * Pesan berhasil, diganti dengan peringatan anggaran jika bulan tersebut mendekati batas.
         */
        private static void notifyResult(Component parent, AppContext app, Transaction t) {
            if (t.calculateBalanceImpact().signum() < 0) {
                for (BudgetProgress p : app.budgets().alerts(YearMonth.from(t.getDate()))) {
                    if (p.budget().isOverall() || p.budget().getCategory().equals(t.getCategory())) {
                        ToastNotification.warning(parent, "Saved. " + p.budget().getName() + " is at "
                                + Math.round(p.percent()) + "% (" + p.status().label() + ")");
                        return;
                    }
                }
            }
            ToastNotification.success(parent, "Transaction saved");
        }
    }
}
