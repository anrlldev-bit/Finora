package view;

import app.AppContext;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import model.Category;
import model.Currency;
import model.PaymentMethod;
import model.TransactionFactory;
import model.User;

class SettingsPanel extends BasePanel {
    private static final String[] ICONS =
            {"●", "■", "▲", "♦", "★", "♥", "♪", "✈", "✎", "✚", "☕", "⌂", "$"};

    private final MainFrame frame;
    private final JTextField name = new JTextField(20);
    private final JComboBox<Currency> currency = new JComboBox<>(Currency.values());
    private final JCheckBox darkMode = new JCheckBox("Use dark mode");
    private final JSpinner threshold = new JSpinner(new SpinnerNumberModel(80, 50, 100, 5));
    private final JCheckBox confirmOverBudget = new JCheckBox("Ask before saving an expense over budget");
    private final DefaultListModel<Category> categories = new DefaultListModel<>();
    private final JList<Category> categoryList = new JList<>(categories);
    private final DefaultListModel<PaymentMethod> methods = new DefaultListModel<>();
    private final JList<PaymentMethod> methodList = new JList<>(methods);

    SettingsPanel(AppContext app, MainFrame frame) {
        super(app);
        this.frame = frame;
        name.setName("profileName");
        currency.setName("currency");
        darkMode.setName("darkMode");
        threshold.setName("threshold");
        confirmOverBudget.setName("confirmOverBudget");
        darkMode.setOpaque(false);
        confirmOverBudget.setOpaque(false);
        categoryList.setName("categoryList");
        methodList.setName("methodList");
        categoryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        methodList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        categoryList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                Category c = (Category) value;
                putClientProperty("html.disable", Boolean.TRUE);
                super.getListCellRendererComponent(list,
                        c.getName() + "  (" + TypeRenderer.label(c.getType()) + ")", index, selected, focus);
                setIcon(Ui.badge(c, 22));
                setIconTextGap(10);
                return this;
            }
        });

        JButton save = Ui.primary("Save preferences", this::savePreferences);
        Ui.Card preferences = Ui.card("Profile and preferences", Ui.column(
                Ui.muted("Your name"), name,
                Ui.muted("Currency (changes the symbol only, amounts are not converted)"), currency,
                Ui.muted("Budget warning threshold (% used)"), threshold,
                darkMode, confirmOverBudget, save));

        Ui.Grid lists = new Ui.Grid(320, 2);
        lists.add(Ui.card("Categories", listWithActions(categoryList,
                Ui.button("Add category", () -> categoryDialog(null)),
                Ui.button("Edit category", () -> withSelection(categoryList, this::categoryDialog)),
                Ui.button("Delete category", () -> withSelection(categoryList, this::deleteCategory)))));
        lists.add(Ui.card("Payment methods", listWithActions(methodList,
                Ui.button("Add method", () -> methodDialog(null)),
                Ui.button("Rename method", () -> withSelection(methodList, this::methodDialog)),
                Ui.button("Delete method", () -> withSelection(methodList, this::deleteMethod)))));

        page.addBlock(preferences);
        page.addBlock(lists);
    }

    private javax.swing.JPanel listWithActions(JList<?> list, JButton... actions) {
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(280, 260));
        Ui.Toolbar bar = new Ui.Toolbar();
        for (JButton action : actions) {
            bar.add(action);
        }
        return Ui.column(scroll, bar);
    }

    private <T> void withSelection(JList<T> list, java.util.function.Consumer<T> action) {
        T value = list.getSelectedValue();
        if (value == null) {
            Ui.error(this, "Select an item in the list first.");
        } else {
            action.accept(value);
        }
    }

    @Override
    void refresh() {
        User user = app.settings().user();
        name.setText(user.getName());
        currency.setSelectedItem(user.getCurrency());
        darkMode.setSelected(user.isDarkMode());
        threshold.setValue(user.getWarningThreshold());
        confirmOverBudget.setSelected(user.isConfirmOverBudget());
        categories.clear();
        app.categories().findAll().forEach(categories::addElement);
        methods.clear();
        app.settings().paymentMethods().forEach(methods::addElement);
    }

    private void savePreferences() {
        boolean themeChanged = darkMode.isSelected() != app.settings().user().isDarkMode();
        app.settings().savePreferences(name.getText(), (Currency) currency.getSelectedItem(),
                darkMode.isSelected(), (Integer) threshold.getValue(), confirmOverBudget.isSelected());
        if (themeChanged) {
            frame.applyTheme();
        } else {
            frame.refreshProfile();
        }
        Ui.success(frame, "Preferences saved");
    }

    private void categoryDialog(Category existing) {
        FormDialog dialog = new FormDialog(this, existing == null ? "New category" : "Edit category");
        JTextField title = new JTextField(existing == null ? "" : existing.getName(), 20);
        JComboBox<String> type = new JComboBox<>(TransactionFactory.types().toArray(new String[0]));
        type.setRenderer(new TypeRenderer());
        JComboBox<String> icon = new JComboBox<>(ICONS);
        icon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 14));
        Color[] chosen = {Color.decode(existing == null ? "#0F766E" : existing.getColor())};
        JButton colour = new JButton("Choose colour");
        colour.setIcon(Ui.badge(" ", chosen[0], 16));
        colour.addActionListener(e -> {
            Color picked = JColorChooser.showDialog(dialog, "Category colour", chosen[0]);
            if (picked != null) {
                chosen[0] = picked;
                colour.setIcon(Ui.badge(" ", picked, 16));
            }
        });
        if (existing != null) {
            type.setSelectedItem(existing.getType());
            icon.setSelectedItem(existing.getIcon());
        }
        dialog.field("Name", title);
        dialog.field("Type", type);
        dialog.field("Icon", icon);
        dialog.field("Colour", colour);
        dialog.open("Save", () -> {
            app.categories().save(existing == null ? 0 : existing.getId(), title.getText(),
                    (String) type.getSelectedItem(), (String) icon.getSelectedItem(),
                    String.format("#%06X", chosen[0].getRGB() & 0xFFFFFF));
            refresh();
            Ui.success(this, "Category saved");
            return true;
        });
    }

    private void deleteCategory(Category category) {
        int used = app.categories().usage(category);
        Category replacement = null;
        if (used > 0) {
            List<Category> others = app.categories().findByType(category.getType()).stream()
                    .filter(c -> !c.equals(category)).toList();
            replacement = (Category) JOptionPane.showInputDialog(this,
                    "\"" + category.getName() + "\" is used by " + used + " transaction(s).\n"
                            + "Move them to this category, then delete it:",
                    "Reassign transactions", JOptionPane.WARNING_MESSAGE, null, others.toArray(),
                    others.isEmpty() ? null : others.get(0));
            if (replacement == null) {
                return;
            }
        } else if (!Ui.confirm(this, "Delete category", "Delete \"" + category.getName()
                + "\"?\nBudgets set for this category are removed too.")) {
            return;
        }
        app.categories().delete(category, replacement);
        refresh();
        Ui.success(this, "Category deleted");
    }

    private void methodDialog(PaymentMethod existing) {
        FormDialog dialog = new FormDialog(this, existing == null ? "New payment method" : "Rename method");
        JTextField title = new JTextField(existing == null ? "" : existing.getName(), 20);
        dialog.field("Name", title);
        dialog.open("Save", () -> {
            app.settings().savePaymentMethod(existing == null ? 0 : existing.getId(), title.getText());
            refresh();
            Ui.success(this, "Payment method saved");
            return true;
        });
    }

    private void deleteMethod(PaymentMethod method) {
        if (Ui.confirm(this, "Delete payment method", "Delete \"" + method.getName() + "\"?")) {
            app.settings().deletePaymentMethod(method);
            refresh();
            Ui.success(this, "Payment method deleted");
        }
    }
}
