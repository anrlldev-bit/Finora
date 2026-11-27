package view;

import app.AppContext;
import java.awt.Color;
import java.awt.Font;
import java.time.YearMonth;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import model.BudgetStatus;
import model.Expense;
import service.BudgetProgress;

class BudgetPanel extends BasePanel {
    private static final String OVERALL = "Whole month (all expenses)";

    private final JPanel body = new JPanel(new java.awt.BorderLayout());
    private YearMonth month = YearMonth.now();

    BudgetPanel(AppContext app) {
        super(app);
        Ui.Toolbar toolbar = new Ui.Toolbar();
        toolbar.add(new MonthSelector(month, value -> {
            month = value;
            refresh();
        }));
        toolbar.add(Ui.primary("+ New budget", this::create));
        body.setOpaque(false);
        page.addBlock(toolbar);
        page.addBlock(body);
    }

    static Color color(BudgetStatus status) {
        return switch (status) {
            case SAFE -> Theme.income();
            case WARNING -> Theme.warning();
            case EXCEEDED -> Theme.expense();
        };
    }

    @Override
    void refresh() {
        List<BudgetProgress> all = app.budgets().progress(month);
        Ui.Page sections = new Ui.Page();
        sections.setBorder(null);

        BudgetProgress overall = all.stream().filter(p -> p.budget().isOverall()).findFirst().orElse(null);
        sections.addBlock(overall == null
                ? Ui.card("Monthly budget overview", Ui.emptyState("No monthly budget for "
                        + month.format(MonthSelector.FORMAT), "Use New budget to set a spending limit."))
                : budgetCard(overall));

        Ui.Grid grid = new Ui.Grid(280, 3);
        all.stream().filter(p -> !p.budget().isOverall()).forEach(p -> grid.add(budgetCard(p)));
        sections.addBlock(Ui.title("Category budgets"));
        sections.addBlock(grid.getComponentCount() == 0
                ? Ui.emptyState("No category budgets", "Limit a single category such as Food.")
                : grid);
        replace(body, sections);
    }

    private Ui.Card budgetCard(BudgetProgress p) {
        JLabel name = Ui.title(p.budget().getName());
        if (!p.budget().isOverall()) {
            name.setIcon(Ui.badge(p.budget().getCategory(), 24));
        }
        JLabel status = Ui.label(p.status().label(), 12f, Font.BOLD, color(p.status()));
        String remaining = p.remaining().signum() >= 0
                ? money(p.remaining()) + " remaining"
                : money(p.remaining().negate()) + " over the limit";

        Ui.Card card = new Ui.Card();
        card.add(Ui.column(
                Ui.row(name, status),
                Ui.label(money(p.spent()) + " of " + money(p.budget().getLimit()), 14f, Font.BOLD,
                        Theme.text()),
                Ui.progress(p.percent(), color(p.status())),
                Ui.muted(Math.round(p.percent()) + "% used, " + remaining),
                Ui.buttons(Ui.button("Edit", () -> edit(p)), Ui.button("Delete", () -> delete(p)))));
        return card;
    }

    private void create() {
        FormDialog dialog = new FormDialog(this, "New budget for " + month.format(MonthSelector.FORMAT));
        JComboBox<Object> category = new JComboBox<>();
        category.addItem(OVERALL);
        app.categories().findByType(Expense.TYPE).forEach(category::addItem);
        JTextField limit = new JTextField(18);
        limit.putClientProperty("JTextField.placeholderText",
                "e.g. " + app.settings().user().getCurrency().example());
        dialog.field("Applies to", category);
        dialog.field("Limit", limit);
        dialog.open("Create", () -> {
            app.budgets().createBudget(month,
                    category.getSelectedItem() instanceof model.Category c ? c : null, limit.getText());
            refresh();
            Ui.success(this, "Budget created");
            return true;
        });
    }

    private void edit(BudgetProgress p) {
        FormDialog dialog = new FormDialog(this, "Edit " + p.budget().getName());
        JTextField limit = new JTextField(
                app.settings().user().getCurrency().formatPlain(p.budget().getLimit()), 18);
        dialog.field("Limit", limit);
        dialog.open("Save", () -> {
            app.budgets().updateLimit(p.budget(), limit.getText());
            refresh();
            Ui.success(this, "Budget updated");
            return true;
        });
    }

    private void delete(BudgetProgress p) {
        if (Ui.confirm(this, "Delete budget", "Delete the budget \"" + p.budget().getName() + "\"?")) {
            app.budgets().delete(p.budget());
            refresh();
            Ui.success(this, "Budget deleted");
        }
    }
}
