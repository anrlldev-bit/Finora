package view;

import app.AppContext;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import model.Money;
import model.SavingsGoal;
import view.Card.SavingsGoalCard;
import view.Card.SummaryCard;
import view.MainFrame.BasePanel;
import view.ModalDialog.ToastNotification;
import view.Ui.DateField;
import view.Ui.EmptyState;
import view.Ui.Layouts;
import view.Ui.PrimaryButton;

/** Layar target tabungan. */
class SavingsPanel extends BasePanel {
    private final JPanel body = holder();

    private final javax.swing.JComponent actions;

    SavingsPanel(AppContext app, MainFrame frame) {
        super(app, frame);
        actions = Ui.inline(new PrimaryButton("New goal", () -> goalDialog(null)));
        page.block(body);
    }

    @Override
    javax.swing.JComponent headerActions() {
        return actions;
    }

    @Override
    String subtitle() {
        return "Set targets and fill them up.";
    }

    private void changed() {
        refresh();
        frame.refreshChrome();
    }

    @Override
    void refresh() {
        List<SavingsGoal> goals = app.savings().findAll();
        long completed = goals.stream().filter(SavingsGoal::isCompleted).count();
        BigDecimal saved = app.savings().totalSaved();
        BigDecimal target = goals.stream().map(SavingsGoal::getTargetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        double progress = Money.percent(saved, target);

        Layouts.Page sections = new Layouts.Page();
        sections.setBorder(null);
        sections.block(Layouts.row(900, 2, new int[]{1, 1, 1, 1},
                new SummaryCard(Card.Tone.DARK, "Total savings", money(saved), "Savings Goals",
                        Ui.label(money(app.savings().availableBalance()) + " available", Theme.CAPTION,
                                Font.PLAIN, Theme.LIME)),
                new SummaryCard("Active goals", String.valueOf(goals.size() - completed), "up",
                        Ui.muted("In progress")),
                new SummaryCard("Completed goals", String.valueOf(completed), "wallet", Ui.muted("Reached")),
                new SummaryCard("Savings progress", (long) Math.floor(progress) + "%", "Budgets",
                        Ui.muted("of " + money(target)))));

        List<SavingsGoalCard> cards = goals.stream().map(goal -> new SavingsGoalCard(goal, this::money,
                () -> contribute(goal), () -> goalDialog(goal), () -> delete(goal))).toList();
        sections.block(cards.isEmpty()
                ? Card.titled("Goals", null, null,
                        new EmptyState("Savings Goals", "No savings goals yet", "Use New goal to create one."))
                : Layouts.grid(340, 3, cards));
        replace(body, sections);
    }

    /** Dialog tambah (existing null) atau ubah target. */
    void goalDialog(SavingsGoal existing) {
        ModalDialog dialog = new ModalDialog(this, existing == null ? "New savings goal" : "Edit goal");
        var currency = app.settings().user().getCurrency();
        JTextField name = new JTextField(22);
        JTextField target = new JTextField();
        JTextField initial = new JTextField();
        initial.putClientProperty("JTextField.placeholderText", "Optional");
        DateField deadline = new DateField();
        deadline.setText(LocalDate.now().plusMonths(6).toString());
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
            changed();
            ToastNotification.success(this, "Goal saved");
            return true;
        });
    }

    /** Dialog untuk menambah setoran ke target. */
    private void contribute(SavingsGoal goal) {
        ModalDialog dialog = new ModalDialog(this, "Contribute to " + goal.getName());
        JTextField amount = new JTextField(18);
        dialog.field("Amount", amount);
        JLabel limits = Ui.muted("Remaining " + money(goal.getRemainingAmount()) + "  ·  Available "
                + money(app.savings().availableBalance()));
        dialog.field("Limits", limits);
        dialog.open("Add", () -> {
            app.savings().contribute(goal, amount.getText());
            changed();
            ToastNotification.success(this, "Contribution added");
            return true;
        });
    }

    private void delete(SavingsGoal goal) {
        if (ModalDialog.confirm(this, "Delete goal", "Delete \"" + goal.getName() + "\"?\nIts "
                + money(goal.getCurrentAmount()) + " returns to your available balance.", "Delete")) {
            app.savings().delete(goal);
            changed();
            ToastNotification.success(this, "Goal deleted");
        }
    }
}
