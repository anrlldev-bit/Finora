package repository;

import database.DatabaseManager;
import interfaces.SavingsRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import model.Money;
import model.SavingsGoal;

/** Penyimpanan target tabungan dan setorannya di SQLite. */
public class SQLiteSavingsRepository implements SavingsRepository {
    private final DatabaseManager db;

    public SQLiteSavingsRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public SavingsGoal save(SavingsGoal goal, BigDecimal initialAmount, LocalDate date) {
        db.inTransaction(() -> {
            goal.setId(db.insert(
                    "INSERT INTO savings_goals(name, target_cents, deadline, description) VALUES (?, ?, ?, ?)",
                    goal.getName(), Money.toCents(goal.getTargetAmount()),
                    goal.getDeadline().toString(), goal.getDescription()));
            if (initialAmount.signum() > 0) {
                addContribution(goal.getId(), initialAmount, date);
            }
        });
        return goal;
    }

    @Override
    public void update(SavingsGoal goal) {
        db.update("UPDATE savings_goals SET name = ?, target_cents = ?, deadline = ?, description = ?"
                        + " WHERE id = ?",
                goal.getName(), Money.toCents(goal.getTargetAmount()), goal.getDeadline().toString(),
                goal.getDescription(), goal.getId());
    }

    @Override
    public void delete(int id) {
        db.update("DELETE FROM savings_goals WHERE id = ?", id);
    }

    /** Jumlah tersimpan tiap target dihitung dari total setorannya. */
    @Override
    public List<SavingsGoal> findAll() {
        return db.query("""
                SELECT g.id, g.name, g.target_cents, g.deadline, g.description,
                       COALESCE(SUM(c.amount_cents), 0)
                FROM savings_goals g LEFT JOIN savings_contributions c ON c.goal_id = g.id
                GROUP BY g.id ORDER BY g.deadline, g.id""",
                row -> {
                    SavingsGoal goal = new SavingsGoal(row.getInt(1), row.getString(2),
                            Money.fromCents(row.getLong(3)), LocalDate.parse(row.getString(4)),
                            row.getString(5));
                    goal.restoreCurrentAmount(Money.fromCents(row.getLong(6)));
                    return goal;
                });
    }

    @Override
    public void addContribution(int goalId, BigDecimal amount, LocalDate date) {
        db.update("INSERT INTO savings_contributions(goal_id, amount_cents, date) VALUES (?, ?, ?)",
                goalId, Money.toCents(amount), date.toString());
    }

    @Override
    public BigDecimal totalSavedUpTo(LocalDate date) {
        return Money.fromCents(db.count(
                "SELECT COALESCE(SUM(amount_cents), 0) FROM savings_contributions WHERE date <= ?",
                date.toString()));
    }

    @Override
    public BigDecimal totalSaved() {
        return Money.fromCents(db.count("SELECT COALESCE(SUM(amount_cents), 0) FROM savings_contributions"));
    }
}
