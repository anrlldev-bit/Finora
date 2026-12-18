package repository;

import database.DatabaseManager;
import interfaces.UserRepository;
import java.util.Optional;
import model.Money.Currency;
import model.User;

/** Penyimpanan data pengguna di SQLite. */
public class SQLiteUserRepository implements UserRepository {
    private final DatabaseManager db;

    public SQLiteUserRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public User load() {
        return db.query("SELECT id, name, currency, dark_mode, warning_threshold, confirm_over_budget"
                        + " FROM users ORDER BY id LIMIT 1",
                row -> new User(row.getInt(1), row.getString(2), Currency.valueOf(row.getString(3)),
                        row.getInt(4) == 1, row.getInt(5), row.getInt(6) == 1)).get(0);
    }

    @Override
    public Optional<String[]> credentials() {
        return db.query("SELECT password_hash, password_salt FROM users"
                        + " WHERE password_hash IS NOT NULL ORDER BY id LIMIT 1",
                row -> new String[]{row.getString(1), row.getString(2)}).stream().findFirst();
    }

    @Override
    public void saveCredentials(String hash, String salt) {
        db.update("UPDATE users SET password_hash = ?, password_salt = ?", hash, salt);
    }

    @Override
    public void update(User user) {
        db.update("UPDATE users SET name = ?, currency = ?, dark_mode = ?, warning_threshold = ?,"
                        + " confirm_over_budget = ? WHERE id = ?",
                user.getName(), user.getCurrency().name(), user.isDarkMode() ? 1 : 0,
                user.getWarningThreshold(), user.isConfirmOverBudget() ? 1 : 0, user.getId());
    }
}
