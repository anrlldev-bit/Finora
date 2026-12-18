package database;

import exception.DataAccessException;
import exception.FinoraException;
import exception.ValidationException;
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

/** Mengelola koneksi SQLite, struktur tabel, dan fungsi bantu JDBC yang dipakai oleh repository. */
public class DatabaseManager implements AutoCloseable {

    /** Mengubah satu baris hasil query menjadi objek Java. */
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
            confirm_over_budget INTEGER NOT NULL DEFAULT 1,
            password_hash TEXT,
            password_salt TEXT)""",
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
        // Kategori NULL berarti "keseluruhan"; IFNULL membuatnya tetap unik untuk setiap bulan.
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

    /** Membuka (atau membuat) database, mengaktifkan foreign key, lalu menyiapkan tabel. */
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

    /** Melepaskan kunci file jika proses membuka database gagal di tengah jalan. */
    private void closeAfterFailure(Exception cause) {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                cause.addSuppressed(e);
            }
        }
    }

    /** Membuat tabel, menjalankan migrasi, dan mengisi data awal dalam satu transaksi. */
    private void initialise() {
        inTransaction(() -> {
            for (String sql : SCHEMA) {
                update(sql);
            }
            migrate();
            if (count("SELECT COUNT(*) FROM users") == 0) {
                seed();
            }
        });
    }

    /**
     * Kategori bawaan: nama, jenis, kunci ikon, warna, dan simbol yang disimpan oleh versi lama.
     */
    private static final String[][] CATEGORIES = {
        {"Salary", "INCOME", "salary", "#10B981", "$"},
        {"Freelance", "INCOME", "freelance", "#14B8A6", "✎"},
        {"Business", "INCOME", "business", "#0EA5E9", "■"},
        {"Investment", "INCOME", "investment", "#6366F1", "▲"},
        {"Allowance", "INCOME", "gift", "#8B5CF6", "♥"},
        {"Other Income", "INCOME", "coins", "#64748B", "●"},
        {"Food", "EXPENSE", "food", "#F97316", "☕"},
        {"Transportation", "EXPENSE", "car", "#3B82F6", "✈"},
        {"Education", "EXPENSE", "education", "#8B5CF6", "✎"},
        {"Shopping", "EXPENSE", "shopping", "#EC4899", "♦"},
        {"Entertainment", "EXPENSE", "music", "#F59E0B", "♪"},
        {"Healthcare", "EXPENSE", "health", "#EF4444", "✚"},
        {"Bills", "EXPENSE", "bills", "#0F766E", "⌂"},
        {"Subscription", "EXPENSE", "subscription", "#6366F1", "★"},
        {"Other Expenses", "EXPENSE", "other", "#64748B", "●"}};

    /** Memperbarui database buatan versi lama. Hanya menambah kolom atau mengganti label. */
    private void migrate() {
        List<String> columns = query("PRAGMA table_info(users)", row -> row.getString("name"));
        for (String column : new String[]{"password_hash", "password_salt"}) {
            if (!columns.contains(column)) {
                update("ALTER TABLE users ADD COLUMN " + column + " TEXT");
            }
        }
        for (String[] c : CATEGORIES) {
            update("UPDATE categories SET icon = ? WHERE name = ? AND type = ? AND icon = ?",
                    c[2], c[0], c[1], c[4]);
        }
    }

    /** Data awal untuk instalasi baru. Tidak ada contoh catatan keuangan yang dibuat. */
    private void seed() {
        insert("INSERT INTO users(name, currency) VALUES (?, ?)", "My Account", "IDR");
        for (String[] c : CATEGORIES) {
            insert("INSERT INTO categories(name, type, icon, color) VALUES (?, ?, ?, ?)",
                    c[0], c[1], c[2], c[3]);
        }
        for (String name : new String[]{"Cash", "Bank Transfer", "Debit Card", "Credit Card", "E-Wallet"}) {
            insert("INSERT INTO payment_methods(name) VALUES (?)", name);
        }
    }

    /**
     * Menjalankan pekerjaan secara atomik; pemanggilan bersarang bergabung dengan transaksi luar.
     */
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

    /** Menjalankan perintah tulis; nilai dikirim sebagai parameter agar aman dari SQL injection. */
    public int update(String sql, Object... params) {
        try (PreparedStatement statement = prepare(sql, params)) {
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /** Menjalankan INSERT dan mengembalikan id yang dihasilkan. */
    public int insert(String sql, Object... params) {
        update(sql, params);
        return (int) count("SELECT last_insert_rowid()");
    }

    /** Menjalankan SELECT lalu mengubah setiap baris menjadi objek. */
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

    /** Mengambil satu angka, misalnya hasil COUNT atau SUM. */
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

    /** Mengubah SQLException menjadi exception aplikasi dengan pesan yang dimengerti. */
    private static FinoraException translate(SQLException e) {
        String message = String.valueOf(e.getMessage());
        if (message.contains("UNIQUE")) {
            return new ValidationException("A record with the same name or period already exists.");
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
