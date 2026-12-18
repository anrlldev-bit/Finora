package repository;

import database.DatabaseManager;
import interfaces.BudgetRepository;
import java.time.YearMonth;
import java.util.List;
import model.Budget;
import model.Category;
import model.Money;

/** Penyimpanan anggaran di SQLite. */
public class SQLiteBudgetRepository implements BudgetRepository {
    private final DatabaseManager db;

    public SQLiteBudgetRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public Budget save(Budget b) {
        db.inTransaction(() -> b.setId(db.insert(
                "INSERT INTO budgets(month, category_id, limit_cents) VALUES (?, ?, ?)",
                b.getMonth().toString(), b.isOverall() ? null : b.getCategory().getId(),
                Money.toCents(b.getLimit()))));
        return b;
    }

    @Override
    public void update(Budget b) {
        db.update("UPDATE budgets SET month = ?, category_id = ?, limit_cents = ? WHERE id = ?",
                b.getMonth().toString(), b.isOverall() ? null : b.getCategory().getId(),
                Money.toCents(b.getLimit()), b.getId());
    }

    @Override
    public void delete(int id) {
        db.update("DELETE FROM budgets WHERE id = ?", id);
    }

    @Override
    public List<Budget> findByMonth(YearMonth month) {
        return db.query("""
                SELECT b.id, b.month, b.limit_cents, c.id, c.name, c.type, c.icon, c.color
                FROM budgets b LEFT JOIN categories c ON c.id = b.category_id
                WHERE b.month = ? ORDER BY b.category_id IS NOT NULL, c.name""",
                row -> {
                    int categoryId = row.getInt(4);
                    Category category = row.wasNull() ? null : new Category(categoryId,
                            row.getString(5), row.getString(6), row.getString(7), row.getString(8));
                    return new Budget(row.getInt(1), YearMonth.parse(row.getString(2)), category,
                            Money.fromCents(row.getLong(3)));
                }, month.toString());
    }
}
