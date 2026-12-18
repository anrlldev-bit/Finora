package model;

import exception.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Target tabungan. Jumlah saat ini adalah total dari seluruh setorannya. */
public class SavingsGoal {
    private int id;
    private String name;
    private BigDecimal targetAmount;
    private BigDecimal currentAmount = BigDecimal.ZERO.setScale(2);
    private LocalDate deadline;
    private String description;

    public SavingsGoal(int id, String name, BigDecimal targetAmount, LocalDate deadline,
                       String description) {
        this.id = id;
        setName(name);
        setTargetAmount(targetAmount);
        setDeadline(deadline);
        setDescription(description);
    }

    /** Menambahkan uang ke target; jumlahnya tidak boleh melewati target. */
    public void contribute(BigDecimal amount) {
        BigDecimal value = Money.requirePositive(amount, "Contribution");
        if (value.compareTo(getRemainingAmount()) > 0) {
            throw new ValidationException("Contribution is larger than the remaining target.");
        }
        currentAmount = currentAmount.add(value);
    }

    /** Memulihkan total yang tersimpan saat target dimuat. */
    public void restoreCurrentAmount(BigDecimal total) {
        if (total == null || total.signum() < 0) {
            throw new ValidationException("Saved amount cannot be negative.");
        }
        currentAmount = total;
    }

    public BigDecimal getRemainingAmount() {
        return targetAmount.subtract(currentAmount).max(BigDecimal.ZERO);
    }

    public double getProgressPercent() {
        return Math.min(100, Money.percent(currentAmount, targetAmount));
    }

    public boolean isCompleted() {
        return currentAmount.compareTo(targetAmount) >= 0;
    }

    public boolean isOverdue(LocalDate today) {
        return !isCompleted() && deadline.isBefore(today);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Goal name is required.");
        }
        if (name.trim().length() > 60) {
            throw new ValidationException("Goal name must be 60 characters or fewer.");
        }
        this.name = name.trim();
    }

    public BigDecimal getTargetAmount() {
        return targetAmount;
    }

    public void setTargetAmount(BigDecimal targetAmount) {
        this.targetAmount = Money.requirePositive(targetAmount, "Target amount");
    }

    public BigDecimal getCurrentAmount() {
        return currentAmount;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        if (deadline == null) {
            throw new ValidationException("Deadline is required.");
        }
        this.deadline = deadline;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }
}
