package database;

import exception.DataAccessException;
import exception.DuplicateDataException;
import exception.FinoraException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Owns the SQLite connection, the schema and the small JDBC helpers used by repositories. */
public class DatabaseManager implements AutoCloseable {

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    private static final String[] SCHEMA = {
        """
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            currency TEXT NOT NULL,
            dark_mode INTEGER NOT NULL DEFAULT 0,
            warning_threshold INTEGER NOT NULL DEFAULT 80,
            confirm_over_budget INTEGER NOT NULL DEFAULT 1)""",
        """
        CREATE TABLE IF NOT EXISTS categories (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL COLLATE NOCASE,
            type TEXT NOT NULL,
            icon TEXT NOT NULL,
            color TEXT NOT NULL,
            UNIQUE (name, type))""",
        """
        CREATE TABLE IF NOT EXISTS payment_methods (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL UNIQUE COLLATE NOCASE)""",
        """
        CREATE TABLE IF NOT EXISTS transactions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT NOT NULL,
            amount_cents INTEGER NOT NULL CHECK (amount_cents > 0),
            type TEXT NOT NULL,
            category_id INTEGER NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
            payment_method_id INTEGER NOT NULL REFERENCES payment_methods(id) ON DELETE RESTRICT,
            date TEXT NOT NULL,
            description TEXT NOT NULL DEFAULT '')""",
        "CREATE INDEX IF NOT EXISTS idx_transactions_date ON transactions(date)",
        """
        CREATE TABLE IF NOT EXISTS budgets (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            month TEXT NOT NULL,
            category_id INTEGER REFERENCES categories(id) ON DELETE CASCADE,
            limit_cents INTEGER NOT NULL CHECK (limit_cents > 0))""",
        // NULL category means "overall"; IFNULL makes that unique per month too.
        "CREATE UNIQUE INDEX IF NOT EXISTS idx_budget_unique ON budgets(month, IFNULL(category_id, 0))",
        """
        CREATE TABLE IF NOT EXISTS savings_goals (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL UNIQUE COLLATE NOCASE,
            target_cents INTEGER NOT NULL CHECK (target_cents > 0),
            deadline TEXT NOT NULL,
            description TEXT NOT NULL DEFAULT '')""",
        """
        CREATE TABLE IF NOT EXISTS savings_contributions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            goal_id INTEGER NOT NULL REFERENCES savings_goals(id) ON DELETE CASCADE,
            amount_cents INTEGER NOT NULL CHECK (amount_cents > 0),
            date TEXT NOT NULL)"""
    };

    private Connection connection;

    public DatabaseManager(Path file) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                statement.execute("PRAGMA busy_timeout = 3000");
            }
            initialise();
        } catch (SQLException | IOException | FinoraException e) {
            closeAfterFailure(e);
            throw new DataAccessException("Could not open the database at " + file
                    + ". Check that the folder is writable and the file is not damaged.", e);
        }
    }

    /** Releases the file lock when opening fails part way. */
    private void closeAfterFailure(Exception cause) {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                cause.addSuppressed(e);
            }
        }
    }

    private void initialise() {
        inTransaction(() -> {
            for (String sql : SCHEMA) {
                update(sql);
            }
            if (count("SELECT COUNT(*) FROM users") == 0) {
                seed();
            }
        });
    }

    /** Defaults for a new installation. No sample financial records are created. */
    private void seed() {
        insert("INSERT INTO users(name, currency) VALUES (?, ?)", "My Account", "IDR");
        String[][] income = {{"Salary", "$", "#10B981"}, {"Freelance", "✎", "#14B8A6"},
            {"Business", "■", "#0EA5E9"}, {"Investment", "▲", "#6366F1"},
            {"Allowance", "♥", "#8B5CF6"}, {"Other Income", "●", "#64748B"}};
        String[][] expense = {{"Food", "☕", "#F97316"}, {"Transportation", "✈", "#3B82F6"},
            {"Education", "✎", "#8B5CF6"}, {"Shopping", "♦", "#EC4899"},
            {"Entertainment", "♪", "#F59E0B"}, {"Healthcare", "✚", "#EF4444"},
            {"Bills", "⌂", "#0F766E"}, {"Subscription", "★", "#6366F1"},
            {"Other Expenses", "●", "#64748B"}};
        String sql = "INSERT INTO categories(name, type, icon, color) VALUES (?, ?, ?, ?)";
        for (String[] c : income) {
            insert(sql, c[0], "INCOME", c[1], c[2]);
        }
        for (String[] c : expense) {
            insert(sql, c[0], "EXPENSE", c[1], c[2]);
        }
        for (String name : new String[]{"Cash", "Bank Transfer", "Debit Card", "Credit Card", "E-Wallet"}) {
            insert("INSERT INTO payment_methods(name) VALUES (?)", name);
        }
    }

    /** Runs the work atomically; nested calls join the outer transaction. */
    public void inTransaction(Runnable work) {
        try {
            if (!connection.getAutoCommit()) {
                work.run();
                return;
            }
            connection.setAutoCommit(false);
            try {
                work.run();
                connection.commit();
            } catch (RuntimeException | SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public int update(String sql, Object... params) {
        try (PreparedStatement statement = prepare(sql, params)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /** Executes an INSERT and returns the generated id. */
    public int insert(String sql, Object... params) {
        update(sql, params);
        return (int) count("SELECT last_insert_rowid()");
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (PreparedStatement statement = prepare(sql, params);
             ResultSet rows = statement.executeQuery()) {
            List<T> result = new ArrayList<>();
            while (rows.next()) {
                result.add(mapper.map(rows));
            }
            return result;
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public long count(String sql, Object... params) {
        return query(sql, row -> row.getLong(1), params).get(0);
    }

    private PreparedStatement prepare(String sql, Object... params) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);
        }
        return statement;
    }

    private static FinoraException translate(SQLException e) {
        String message = String.valueOf(e.getMessage());
        if (message.contains("UNIQUE")) {
            return new DuplicateDataException("A record with the same name or period already exists.");
        }
        return new DataAccessException("Database error: " + message, e);
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw translate(e);
        }
    }
}
