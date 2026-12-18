package model;

import exception.ValidationException;
import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Batas pengeluaran untuk satu bulan, baik keseluruhan (tanpa kategori) maupun untuk satu kategori.
 */
public class Budget {
    private int id;
    private YearMonth month;
    private Category category;
    private BigDecimal limit;

    public Budget(int id, YearMonth month, Category category, BigDecimal limit) {
        this.id = id;
        if (month == null) {
            throw new ValidationException("Budget month is required.");
        }
        if (category != null && !Expense.TYPE.equals(category.getType())) {
            throw new ValidationException("Budgets can only be set for expense categories.");
        }
        this.month = month;
        this.category = category;
        setLimit(limit);
    }

    /** Kunci unik anggaran: gabungan bulan dan kategori. */
    public static String key(YearMonth month, Category category) {
        return month + ":" + (category == null ? "ALL" : category.getId());
    }

    public String key() {
        return key(month, category);
    }

    public boolean isOverall() {
        return category == null;
    }

    /** Sisa anggaran; bernilai negatif jika sudah terlampaui. */
    public BigDecimal remaining(BigDecimal spent) {
        return limit.subtract(spent);
    }

    /** Persentase anggaran yang sudah terpakai. */
    public double usedPercent(BigDecimal spent) {
        return Money.percent(spent, limit);
    }

    /**
     * Pengeluaran yang tepat sama dengan batas berstatus peringatan; status terlampaui hanya jika
     * melebihi batas.
     */
    public BudgetStatus status(BigDecimal spent, int warningThreshold) {
        if (spent.compareTo(limit) > 0) {
            return BudgetStatus.EXCEEDED;
        }
        return usedPercent(spent) >= warningThreshold ? BudgetStatus.WARNING : BudgetStatus.SAFE;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public YearMonth getMonth() {
        return month;
    }

    public Category getCategory() {
        return category;
    }

    public String getName() {
        return category == null ? "Monthly budget" : category.getName();
    }

    public BigDecimal getLimit() {
        return limit;
    }

    public void setLimit(BigDecimal limit) {
        this.limit = Money.requirePositive(limit, "Budget limit");
    }

    /** Tiga kondisi anggaran: aman, peringatan, dan terlampaui. */
    public enum BudgetStatus {
        SAFE("Safe"), WARNING("Warning"), EXCEEDED("Exceeded");

        private final String label;

        BudgetStatus(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }
}
