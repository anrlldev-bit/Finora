package view;

import app.AppContext;
import exception.BudgetExceededException;
import java.awt.Component;
import java.time.LocalDate;
import java.time.YearMonth;
import javax.swing.JTextField;
import model.Category;
import model.Expense;
import model.PaymentMethod;
import model.Transaction;
import model.TransactionFactory;
import service.BudgetProgress;
import service.TransactionService;

/** Add and edit dialog; all rules live in TransactionService. */
final class TransactionDialog {

    private TransactionDialog() {
    }

    static String typeLabel(String code) {
        return code == null ? "All types"
                : code.charAt(0) + code.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    /** existing is null when adding; startType preselects a type for new records. */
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
        JTextField date = new JTextField(LocalDate.now().toString());
        date.putClientProperty("JTextField.placeholderText", "YYYY-MM-DD");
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

    /** Success message, replaced by a budget warning when the month is close to a limit. */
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
