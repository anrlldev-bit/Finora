package view;

import app.AppContext;
import exception.BudgetExceededException;
import java.awt.Component;
import java.time.LocalDate;
import java.time.YearMonth;
import javax.swing.JComboBox;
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

    /** Opens the dialog; existing is null when adding. onSaved runs after a successful save. */
    static void open(Component parent, AppContext app, Transaction existing, Runnable onSaved) {
        FormDialog dialog = new FormDialog(parent, existing == null ? "Add transaction" : "Edit transaction");

        JComboBox<String> type = new JComboBox<>(TransactionFactory.types().toArray(new String[0]));
        type.setRenderer(new TypeRenderer());
        JTextField title = new JTextField(24);
        JTextField amount = new JTextField();
        amount.putClientProperty("JTextField.placeholderText",
                "e.g. " + app.settings().user().getCurrency().example());
        JComboBox<Category> category = new JComboBox<>();
        JTextField date = new JTextField(LocalDate.now().toString());
        date.putClientProperty("JTextField.placeholderText", "YYYY-MM-DD");
        JComboBox<PaymentMethod> method = new JComboBox<>(
                app.settings().paymentMethods().toArray(new PaymentMethod[0]));
        JTextField description = new JTextField();

        Runnable loadCategories = () -> {
            category.removeAllItems();
            app.categories().findByType((String) type.getSelectedItem()).forEach(category::addItem);
        };
        type.setSelectedItem(existing == null ? Expense.TYPE : existing.getTransactionType());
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
                if (!Ui.confirm(dialog, "Budget exceeded", e.getMessage() + "\n\nSave it anyway?")) {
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
                    Ui.toast(parent, "Saved. " + p.budget().getName() + ": " + Math.round(p.percent())
                            + "% used (" + p.status().label() + ")", Theme.warning());
                    return;
                }
            }
        }
        Ui.success(parent, "Transaction saved");
    }
}
