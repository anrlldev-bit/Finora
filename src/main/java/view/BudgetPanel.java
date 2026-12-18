package view;

import app.AppContext;
import java.awt.Font;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import model.Category;
import model.Expense;
import service.BudgetService.BudgetProgress;
import service.BudgetService.Overview;
import view.Card.BudgetProgressCard;
import view.Card.SummaryCard;
import view.MainFrame.BasePanel;
import view.ModalDialog.ToastNotification;
import view.Ui.EmptyState;
import view.Ui.FilterDropdown;
import view.Ui.Layouts;
import view.Ui.PrimaryButton;

/** Layar anggaran bulanan beserta progresnya. */
class BudgetPanel extends BasePanel {
    private final JPanel body = holder();

    private final javax.swing.JComponent actions;

    BudgetPanel(AppContext app, MainFrame frame) {
        super(app, frame);
        actions = Ui.inline(new PrimaryButton("New budget", this::create));
        page.block(body);
    }

    @Override
    javax.swing.JComponent headerActions() {
        return actions;
    }

    @Override
    String subtitle() {
        return "Keep spending inside your limits.";
    }

    private void changed() {
        refresh();
        frame.refreshChrome();
    }

    /** Membaca ulang anggaran lalu menyusun kartunya. */
    @Override
    void refresh() {
        Overview overview = app.budgets().overview(frame.month());
        List<BudgetProgress> all = app.budgets().progress(frame.month());
        Layouts.Page sections = new Layouts.Page();
        sections.setBorder(null);

        boolean over = overview.remaining().signum() < 0;
        sections.block(Layouts.row(700, 1, new int[]{1, 1, 1},
                new SummaryCard(Card.Tone.DARK, "Total allocated", money(overview.allocated()), "Budgets",
                        Ui.label(all.isEmpty() ? "No budgets yet" : all.size() + " budget(s)", Theme.CAPTION,
                                Font.PLAIN, Theme.LIME)),
                new SummaryCard("Total spent", money(overview.spent()), "up", Ui.muted("All expenses")),
                new SummaryCard(over ? "Over budget" : "Remaining", money(overview.remaining().abs()), "wallet",
                        Ui.muted(over ? "Spending passed the allocation" : "Still available"))));

        List<BudgetProgressCard> cards = all.stream()
                .map(p -> new BudgetProgressCard(p, this::money, () -> edit(p), () -> delete(p)))
                .toList();
        sections.block(cards.isEmpty()
                ? Card.titled("Budgets", null, null, new EmptyState("Budgets", "No budget for "
                        + frame.month().format(MONTH), "Use New budget to set a spending limit."))
                : Layouts.grid(360, 3, cards));
        replace(body, sections);
    }

    /** Dialog untuk membuat anggaran baru. */
    void create() {
        ModalDialog dialog = new ModalDialog(this, "New budget for " + frame.month().format(MONTH));
        FilterDropdown<Object> category = new FilterDropdown<>("Applies to", String::valueOf);
        category.addItem("Whole month (all expenses)");
        app.categories().findByType(Expense.TYPE).forEach(category::addItem);
        JTextField limit = new JTextField(18);
        limit.putClientProperty("JTextField.placeholderText",
                "e.g. " + app.settings().user().getCurrency().example());
        dialog.field("Applies to", category);
        dialog.field("Limit", limit);
        dialog.open("Create", () -> {
            app.budgets().createBudget(frame.month(),
                    category.getSelectedItem() instanceof Category c ? c : null, limit.getText());
            changed();
            ToastNotification.success(this, "Budget created");
            return true;
        });
    }

    private void edit(BudgetProgress p) {
        ModalDialog dialog = new ModalDialog(this, "Edit " + p.budget().getName());
        JTextField limit = new JTextField(
                app.settings().user().getCurrency().formatPlain(p.budget().getLimit()), 18);
        dialog.field("Limit", limit);
        dialog.open("Save", () -> {
            app.budgets().updateLimit(p.budget(), limit.getText());
            changed();
            ToastNotification.success(this, "Budget updated");
            return true;
        });
    }

    private void delete(BudgetProgress p) {
        if (ModalDialog.confirm(this, "Delete budget",
                "Delete the budget \"" + p.budget().getName() + "\"?", "Delete")) {
            app.budgets().delete(p.budget());
            changed();
            ToastNotification.success(this, "Budget deleted");
        }
    }
}
