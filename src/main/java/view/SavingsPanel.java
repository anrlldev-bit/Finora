package view;

import app.AppContext;
import java.awt.Font;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import model.SavingsGoal;

class SavingsPanel extends BasePanel {
    private final JPanel body = new JPanel(new java.awt.BorderLayout());
    private final JLabel summary = Ui.muted(" ");

    SavingsPanel(AppContext app) {
        super(app);
        Ui.Toolbar toolbar = new Ui.Toolbar();
        toolbar.add(Ui.primary("+ New goal", () -> goalDialog(null)));
        toolbar.add(summary);
        body.setOpaque(false);
        page.addBlock(toolbar);
        page.addBlock(body);
    }

    @Override
    void refresh() {
        List<SavingsGoal> goals = app.savings().findAll();
        summary.setText("Saved " + money(app.savings().totalSaved()) + "   Available to save "
                + money(app.savings().availableBalance()));
        if (goals.isEmpty()) {
            replace(body, Ui.card("Savings goals",
                    Ui.emptyState("No savings goals yet", "Create a goal and add contributions to it.")));
            return;
        }
        Ui.Grid grid = new Ui.Grid(300, 3);
        goals.forEach(goal -> grid.add(goalCard(goal)));
        replace(body, grid);
    }

    private Ui.Card goalCard(SavingsGoal goal) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), goal.getDeadline());
        String deadline = "Deadline " + goal.getDeadline() + (goal.isCompleted() ? ", completed"
                : goal.isOverdue(LocalDate.now()) ? ", overdue" : ", " + days + " day(s) left");

        JButton contribute = Ui.primary("Add contribution", () -> contribute(goal));
        contribute.setEnabled(!goal.isCompleted());

        Ui.Card card = new Ui.Card();
        card.add(Ui.column(
                Ui.title(goal.getName()),
                Ui.muted(goal.getDescription().isEmpty() ? "No description" : goal.getDescription()),
                Ui.label(money(goal.getCurrentAmount()) + " of " + money(goal.getTargetAmount()), 14f,
                        Font.BOLD, Theme.text()),
                Ui.progress(goal.getProgressPercent(), Theme.income()),
                Ui.muted(String.format("%.0f%% saved, %s to go", Math.floor(goal.getProgressPercent()),
                        money(goal.getRemainingAmount()))),
                Ui.label(deadline, 12f, Font.PLAIN,
                        goal.isOverdue(LocalDate.now()) ? Theme.expense() : Theme.muted()),
                contribute,
                Ui.buttons(Ui.button("Edit", () -> goalDialog(goal)),
                        Ui.button("Delete", () -> delete(goal)))));
        return card;
    }

    private void goalDialog(SavingsGoal existing) {
        FormDialog dialog = new FormDialog(this, existing == null ? "New savings goal" : "Edit goal");
        var currency = app.settings().user().getCurrency();
        JTextField name = new JTextField(22);
        JTextField target = new JTextField();
        JTextField initial = new JTextField();
        initial.putClientProperty("JTextField.placeholderText", "Optional");
        JTextField deadline = new JTextField(LocalDate.now().plusMonths(6).toString());
        JTextField description = new JTextField();
        if (existing != null) {
            name.setText(existing.getName());
            target.setText(currency.formatPlain(existing.getTargetAmount()));
            deadline.setText(existing.getDeadline().toString());
            description.setText(existing.getDescription());
        }
        dialog.field("Goal name", name);
        dialog.field("Target amount", target);
        if (existing == null) {
            dialog.field("Current amount", initial);
        }
        dialog.field("Deadline", deadline);
        dialog.field("Description", description);
        dialog.open("Save", () -> {
            if (existing == null) {
                app.savings().create(name.getText(), target.getText(), initial.getText(),
                        deadline.getText(), description.getText());
            } else {
                app.savings().update(existing, name.getText(), target.getText(), deadline.getText(),
                        description.getText());
            }
            refresh();
            Ui.success(this, "Goal saved");
            return true;
        });
    }

    private void contribute(SavingsGoal goal) {
        FormDialog dialog = new FormDialog(this, "Contribute to " + goal.getName());
        JTextField amount = new JTextField(18);
        dialog.field("Amount", amount);
        dialog.field("Remaining target", Ui.muted(money(goal.getRemainingAmount())));
        dialog.field("Available", Ui.muted(money(app.savings().availableBalance())));
        dialog.open("Add", () -> {
            app.savings().contribute(goal, amount.getText());
            refresh();
            Ui.success(this, "Contribution added");
            return true;
        });
    }

    private void delete(SavingsGoal goal) {
        if (Ui.confirm(this, "Delete goal", "Delete \"" + goal.getName() + "\"?\nIts "
                + money(goal.getCurrentAmount()) + " returns to your available balance.")) {
            app.savings().delete(goal);
            refresh();
            Ui.success(this, "Goal deleted");
        }
    }
}
