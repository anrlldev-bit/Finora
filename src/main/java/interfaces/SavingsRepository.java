package interfaces;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import model.SavingsGoal;

public interface SavingsRepository {
    /** Saves the goal and, when positive, its first contribution in one database transaction. */
    SavingsGoal save(SavingsGoal goal, BigDecimal initialAmount, LocalDate date);

    void update(SavingsGoal goal);

    void delete(int id);

    List<SavingsGoal> findAll();

    void addContribution(int goalId, BigDecimal amount, LocalDate date);

    BigDecimal totalSaved();

    /** Sum of contributions made on or before the date. */
    BigDecimal totalSavedUpTo(LocalDate date);
}
