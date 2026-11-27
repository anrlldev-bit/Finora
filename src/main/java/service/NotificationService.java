package service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import model.BudgetStatus;
import model.SavingsGoal;

/** Things the user should look at, derived from budgets and savings goals. */
public class NotificationService {

    /** page is the screen that deals with the notice. */
    public record Notice(String title, String detail, String page, boolean urgent) {
    }

    private final BudgetService budgets;
    private final SavingsService savings;

    public NotificationService(BudgetService budgets, SavingsService savings) {
        this.budgets = budgets;
        this.savings = savings;
    }

    public List<Notice> notices(YearMonth month, LocalDate today) {
        List<Notice> notices = new ArrayList<>();
        for (BudgetProgress p : budgets.alerts(month)) {
            boolean over = p.status() == BudgetStatus.EXCEEDED;
            notices.add(new Notice(p.budget().getName() + (over ? " exceeded" : " near its limit"),
                    Math.round(p.percent()) + "% used in " + month, "Budgets", over));
        }
        for (SavingsGoal goal : savings.findAll()) {
            if (goal.isOverdue(today)) {
                notices.add(new Notice(goal.getName() + " is overdue",
                        "Deadline was " + goal.getDeadline(), "Savings Goals", true));
            } else if (!goal.isCompleted() && !goal.getDeadline().isAfter(today.plusDays(30))) {
                notices.add(new Notice(goal.getName() + " is due soon",
                        "Deadline " + goal.getDeadline(), "Savings Goals", false));
            }
        }
        return notices;
    }
}
