package view;

import app.AppContext;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import model.Currency;
import model.PaymentMethod;
import model.User;

class SettingsPanel extends BasePanel {
    private final JTextField name = new JTextField(20);
    private final FilterDropdown<Currency> currency = new FilterDropdown<>("currency", Currency::name);
    private final JCheckBox darkMode = new JCheckBox("Use dark mode");
    private final JSpinner threshold = new JSpinner(new SpinnerNumberModel(80, 50, 100, 5));
    private final JCheckBox confirmOverBudget = new JCheckBox("Ask before saving an expense over budget");
    private final DefaultListModel<PaymentMethod> methods = new DefaultListModel<>();
    private final JList<PaymentMethod> methodList = new JList<>(methods);

    SettingsPanel(AppContext app, MainFrame frame) {
        super(app, frame);
        name.setName("profileName");
        darkMode.setName("darkMode");
        threshold.setName("threshold");
        confirmOverBudget.setName("confirmOverBudget");
        methodList.setName("methodList");
        for (Currency c : Currency.values()) {
            currency.addItem(c);
        }
        darkMode.setOpaque(false);
        confirmOverBudget.setOpaque(false);

        JPanel form = Ui.column(field("Your name", name));
        Ui.add(form, field("Currency (symbol only, amounts are not converted)", currency), Theme.MD);
        Ui.add(form, field("Budget warning at (% used)", threshold), Theme.MD);
        Ui.add(form, darkMode, Theme.MD);
        Ui.add(form, confirmOverBudget, Theme.XS);
        Ui.add(form, Ui.inline(new PrimaryButton("Save preferences", this::savePreferences)), Theme.LG);

        methodList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        methodList.setFixedCellHeight(36);
        methodList.setBackground(Theme.surface());
        JScrollPane scroll = new JScrollPane(methodList);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.border()));
        scroll.setPreferredSize(new Dimension(260, 230));
        JPanel payment = Ui.column(scroll);
        Ui.add(payment, Ui.inline(Ui.button("Add method", () -> methodDialog(null)),
                Ui.button("Rename method", () -> withSelection(this::methodDialog)),
                Ui.button("Delete method", () -> withSelection(this::deleteMethod))), Theme.MD);

        page.block(Layouts.row(800, 1, new int[]{1, 1},
                Card.titled("Profile and preferences", null, null, form),
                Card.titled("Payment methods", null, null, payment)));
    }

    private static JPanel field(String label, JComponent input) {
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JPanel group = Ui.column(Ui.muted(label));
        Ui.add(group, input, Theme.XS);
        return group;
    }

    @Override
    String subtitle() {
        return "Your profile, currency, appearance and payment methods.";
    }

    @Override
    void refresh() {
        User user = app.settings().user();
        name.setText(user.getName());
        currency.setSelectedItem(user.getCurrency());
        darkMode.setSelected(user.isDarkMode());
        threshold.setValue(user.getWarningThreshold());
        confirmOverBudget.setSelected(user.isConfirmOverBudget());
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
            frame.refreshChrome();
        }
        ToastNotification.success(frame, "Preferences saved");
    }

    private void withSelection(java.util.function.Consumer<PaymentMethod> action) {
        PaymentMethod value = methodList.getSelectedValue();
        if (value == null) {
            ModalDialog.message(this, "Payment methods", "Select a method in the list first.");
        } else {
            action.accept(value);
        }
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

    private void deleteMethod(PaymentMethod method) {
        if (ModalDialog.confirm(this, "Delete payment method", "Delete \"" + method.getName() + "\"?",
                "Delete")) {
            app.settings().deletePaymentMethod(method);
            refresh();
            ToastNotification.success(this, "Payment method deleted");
        }
    }
}
