package repository;

import database.DatabaseManager;
import interfaces.CategoryRepository;
import java.util.List;
import model.Category;

/** Penyimpanan kategori di SQLite. */
public class SQLiteCategoryRepository implements CategoryRepository {
    private final DatabaseManager db;

    public SQLiteCategoryRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public Category save(Category c) {
        db.inTransaction(() -> c.setId(db.insert(
                "INSERT INTO categories(name, type, icon, color) VALUES (?, ?, ?, ?)",
                c.getName(), c.getType(), c.getIcon(), c.getColor())));
        return c;
    }

    @Override
    public void update(Category c) {
        db.update("UPDATE categories SET name = ?, type = ?, icon = ?, color = ? WHERE id = ?",
                c.getName(), c.getType(), c.getIcon(), c.getColor(), c.getId());
    }

    @Override
    public List<Category> findAll() {
        return db.query("SELECT id, name, type, icon, color FROM categories ORDER BY type DESC, id",
                row -> new Category(row.getInt(1), row.getString(2), row.getString(3),
                        row.getString(4), row.getString(5)));
    }

    @Override
    public int countTransactions(int categoryId) {
        return (int) db.count("SELECT COUNT(*) FROM transactions WHERE category_id = ?", categoryId);
    }

    /** Memindahkan transaksi (jika ada pengganti) lalu menghapus kategori sekaligus. */
    @Override
    public void delete(int categoryId, Integer replacementId) {
        db.inTransaction(() -> {
            if (replacementId != null) {
                db.update("UPDATE transactions SET category_id = ? WHERE category_id = ?",
                        replacementId, categoryId);
            }
            db.update("DELETE FROM categories WHERE id = ?", categoryId);
        });
    }
}
