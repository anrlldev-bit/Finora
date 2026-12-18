package service;

import exception.BudgetExceededException;
import exception.ValidationException;
import interfaces.BudgetRepository;
import interfaces.TransactionRepository;
import interfaces.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Budget.BudgetStatus;
import model.Budget;
import model.Category;
import model.SavingsGoal;
import model.Transaction.TransactionFilter;
import model.Transaction;
import model.Wallet;
import service.BudgetService.BudgetProgress;

/** Aturan anggaran dan perhitungan progresnya. */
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

    /**
     * Membuat anggaran; satu bulan dapat memiliki satu anggaran per kategori ditambah satu anggaran
     * keseluruhan.
     */
    public Budget createBudget(YearMonth month, Category category, String limitText) {
        if (lookup(month).containsKey(Budget.key(month, category))) {
            throw new ValidationException(
                    "That budget already exists for " + month + ". Use Edit to change it.");
        }
        return budgets.save(new Budget(0, month, category, parse(limitText)));
    }

    /** Mengubah batas anggaran yang sudah ada. */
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

    /** Anggaran satu bulan, dengan kunci Budget.key(month, category). */
    public Map<String, Budget> lookup(YearMonth month) {
        Map<String, Budget> map = new HashMap<>();
        for (Budget budget : budgets.findByMonth(month)) {
            map.put(budget.key(), budget);
        }
        return map;
    }

    /** Progres semua anggaran pada bulan tersebut, anggaran keseluruhan lebih dahulu. */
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

    /**
     * Angka sebulan penuh: memakai anggaran keseluruhan jika ada, jika tidak, jumlah semua anggaran
     * kategori.
     */
    public Overview overview(YearMonth month) {
        List<BudgetProgress> all = progress(month);
        BigDecimal allocated = all.stream().filter(p -> p.budget().isOverall())
                .map(p -> p.budget().getLimit()).findFirst()
                .orElseGet(() -> all.stream().map(p -> p.budget().getLimit())
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal spent = new Wallet(monthTransactions(month)).calculateTotalExpense();
        return new Overview(allocated, spent, allocated.subtract(spent));
    }

    /** Ringkasan anggaran: dialokasikan, terpakai, dan sisa. */
    public record Overview(BigDecimal allocated, BigDecimal spent, BigDecimal remaining) {
    }

    /** Anggaran yang berstatus WARNING atau EXCEEDED. */
    public List<BudgetProgress> alerts(YearMonth month) {
        return progress(month).stream().filter(p -> p.status() != BudgetStatus.SAFE).toList();
    }

    /**
     * Melempar exception jika menyimpan transaksi akan melewati anggaran, atau menambah
     * kelebihannya. Transaksi yang sedang diedit tidak dihitung dua kali.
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

    /** Pengeluaran yang dihitung untuk satu anggaran: semua, atau per kategori. */
    private static BigDecimal spent(Budget budget, List<Transaction> list) {
        Wallet wallet = new Wallet(list);
        return budget.isOverall() ? wallet.calculateTotalExpense()
                : wallet.expensesByCategory()
                        .getOrDefault(budget.getCategory(), BigDecimal.ZERO.setScale(2));
    }

    private List<Transaction> monthTransactions(YearMonth month) {
        return transactions.find(TransactionFilter.between(month.atDay(1), month.atEndOfMonth()));
    }

    /** Sebuah anggaran beserta jumlah yang sudah dibelanjakan. */
    public record BudgetProgress(Budget budget, BigDecimal spent, BigDecimal remaining,
                                 double percent, BudgetStatus status) {
    }

    /** Hal-hal yang perlu diperhatikan pengguna, diambil dari anggaran dan target tabungan. */
    public static class NotificationService {

        /** page adalah layar yang menangani pemberitahuan tersebut. */
        public record Notice(String title, String detail, String page, boolean urgent) {
        }

        private final BudgetService budgets;
        private final SavingsService savings;

        public NotificationService(BudgetService budgets, SavingsService savings) {
            this.budgets = budgets;
            this.savings = savings;
        }

        /** Mengumpulkan peringatan anggaran serta target yang terlambat atau hampir jatuh tempo. */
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
}
