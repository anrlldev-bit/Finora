package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.function.Function;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import model.SavingsGoal;

/** One savings goal with progress and its actions. */
class SavingsGoalCard extends Card {

    SavingsGoalCard(SavingsGoal goal, Function<BigDecimal, String> money, Runnable contribute,
                    Runnable edit, Runnable delete) {
        LocalDate today = LocalDate.now();
        boolean overdue = goal.isOverdue(today);
        long days = ChronoUnit.DAYS.between(today, goal.getDeadline());
        int percent = (int) Math.floor(goal.getProgressPercent());

        JLabel name = Ui.heading(goal.getName());
        name.setIcon(Icons.disc("Savings Goals", Theme.INK, Theme.LIME, 36));
        name.setIconTextGap(Theme.MD);
        add(Ui.row(name, Ui.label(percent + "%", Theme.VALUE, Font.BOLD, Theme.text())), BorderLayout.NORTH);

        JLabel saved = Ui.value(money.apply(goal.getCurrentAmount()));
        JPanel body = Ui.column(
                Ui.muted(goal.getDescription().isEmpty() ? "No description" : goal.getDescription()));
        Ui.add(body, saved, Theme.MD);
        Ui.add(body, Ui.muted("of " + money.apply(goal.getTargetAmount()) + " target, "
                + money.apply(goal.getRemainingAmount()) + " to go"), Theme.XS);
        Ui.add(body, new AnimatedProgress(goal.getProgressPercent(), Theme.SAVINGS_FILL), Theme.MD);
        String when = goal.isCompleted() ? "Completed" : overdue ? "Overdue" : days + " days left";
        Color color = overdue ? Theme.expense() : goal.isCompleted() ? Theme.income() : Theme.muted();
        Ui.add(body, Ui.label("Deadline " + goal.getDeadline() + "  ·  " + when, Theme.CAPTION, Font.PLAIN,
                color), Theme.SM);
        add(body, BorderLayout.CENTER);

        JButton add = new PrimaryButton("Add contribution", contribute);
        add.setEnabled(!goal.isCompleted());
        IconButton editButton = new IconButton("edit", "Edit", edit);
        IconButton deleteButton = new IconButton("trash", "Delete", delete);
        add(Ui.row(Ui.inline(add), Ui.inline(editButton, deleteButton)), BorderLayout.SOUTH);
        liftOnHover();
    }
}
