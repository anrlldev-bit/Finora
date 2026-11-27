package service;

import exception.BudgetExceededException;
import exception.DuplicateDataException;
import exception.ValidationException;
import interfaces.BudgetRepository;
import interfaces.TransactionRepository;
import interfaces.UserRepository;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Budget;
import model.BudgetStatus;
import model.Category;
import model.Transaction;
import model.TransactionFilter;
import model.Wallet;

/** Budget rules and progress calculations. */
public class BudgetService {
    private final BudgetRepository budgets;
    private final TransactionRepository transactions;
    private final UserRepository users;

    public BudgetService(BudgetRepository budgets, TransactionRepository transactions,
                         UserRepository users) {
        this.budgets = budgets;
        this.transactions = transactions;
        this.users = users;
    }

    /** Creates a budget; one month can hold one budget per category plus one overall. */
    public Budget createBudget(YearMonth month, Category category, String limitText) {
        if (lookup(month).containsKey(Budget.key(month, category))) {
            throw new DuplicateDataException(
                    "That budget already exists for " + month + ". Use Edit to change it.");
        }
        return budgets.save(new Budget(0, month, category, parse(limitText)));
    }

    public void updateLimit(Budget budget, String limitText) {
        budget.setLimit(parse(limitText));
        budgets.update(budget);
    }

    public void delete(Budget budget) {
        if (budget == null) {
            throw new ValidationException("No budget selected.");
        }
        budgets.delete(budget.getId());
    }

    /** Budgets of a month keyed by Budget.key(month, category). */
    public Map<String, Budget> lookup(YearMonth month) {
        Map<String, Budget> map = new HashMap<>();
        for (Budget budget : budgets.findByMonth(month)) {
            map.put(budget.key(), budget);
        }
        return map;
    }

    /** Progress of every budget in the month, overall budget first. */
    public List<BudgetProgress> progress(YearMonth month) {
        List<Transaction> spending = monthTransactions(month);
        int threshold = users.load().getWarningThreshold();
        List<BudgetProgress> result = new ArrayList<>();
        for (Budget budget : budgets.findByMonth(month)) {
            BigDecimal spent = spent(budget, spending);
            result.add(new BudgetProgress(budget, spent, budget.remaining(spent),
                    budget.usedPercent(spent), budget.status(spent, threshold)));
        }
        return result;
    }

    /** Whole-month figures: the overall budget if set, otherwise the category budgets added up. */
    public Overview overview(YearMonth month) {
        List<BudgetProgress> all = progress(month);
        BigDecimal allocated = all.stream().filter(p -> p.budget().isOverall())
                .map(p -> p.budget().getLimit()).findFirst()
                .orElseGet(() -> all.stream().map(p -> p.budget().getLimit())
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal spent = new Wallet(monthTransactions(month)).calculateTotalExpense();
        return new Overview(allocated, spent, allocated.subtract(spent));
    }

    public record Overview(BigDecimal allocated, BigDecimal spent, BigDecimal remaining) {
    }

    /** Budgets in WARNING or EXCEEDED state. */
    public List<BudgetProgress> alerts(YearMonth month) {
        return progress(month).stream().filter(p -> p.status() != BudgetStatus.SAFE).toList();
    }

    /**
     * Throws when saving the transaction would exceed a budget, or exceed it further.
     * A transaction being edited is not counted twice.
     */
    public void ensureWithinBudget(Transaction candidate) {
        if (candidate.calculateBalanceImpact().signum() >= 0) {
            return;
        }
        YearMonth month = YearMonth.from(candidate.getDate());
        List<Transaction> current = monthTransactions(month);
        List<Transaction> after = new ArrayList<>(current);
        after.removeIf(t -> candidate.getId() != 0 && t.getId() == candidate.getId());
        after.add(candidate);

        List<String> exceeded = new ArrayList<>();
        for (Budget budget : budgets.findByMonth(month)) {
            if (!budget.isOverall() && !budget.getCategory().equals(candidate.getCategory())) {
                continue;
            }
            BigDecimal now = spent(budget, after);
            if (now.compareTo(budget.getLimit()) > 0 && now.compareTo(spent(budget, current)) > 0) {
                exceeded.add(budget.getName() + " by "
                        + users.load().getCurrency().format(now.subtract(budget.getLimit())));
            }
        }
        if (!exceeded.isEmpty()) {
            throw new BudgetExceededException(
                    "This expense exceeds your budget for " + month + ": " + String.join(", ", exceeded));
        }
    }

    private BigDecimal parse(String limitText) {
        return users.load().getCurrency().parse(limitText, "Budget limit");
    }

    private static BigDecimal spent(Budget budget, List<Transaction> list) {
        Wallet wallet = new Wallet(list);
        return budget.isOverall() ? wallet.calculateTotalExpense()
                : wallet.expensesByCategory()
                        .getOrDefault(budget.getCategory(), BigDecimal.ZERO.setScale(2));
    }

    private List<Transaction> monthTransactions(YearMonth month) {
        return transactions.find(TransactionFilter.between(month.atDay(1), month.atEndOfMonth()));
    }
}
