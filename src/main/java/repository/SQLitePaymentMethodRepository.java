package repository;

import database.DatabaseManager;
import interfaces.PaymentMethodRepository;
import java.util.List;
import model.PaymentMethod;

/** Penyimpanan metode pembayaran di SQLite. */
public class SQLitePaymentMethodRepository implements PaymentMethodRepository {
    private final DatabaseManager db;

    public SQLitePaymentMethodRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public PaymentMethod save(PaymentMethod method) {
        db.inTransaction(() -> method.setId(
                db.insert("INSERT INTO payment_methods(name) VALUES (?)", method.getName())));
        return method;
    }

    @Override
    public void update(PaymentMethod method) {
        db.update("UPDATE payment_methods SET name = ? WHERE id = ?", method.getName(), method.getId());
    }

    @Override
    public void delete(int id) {
        db.update("DELETE FROM payment_methods WHERE id = ?", id);
    }

    @Override
    public List<PaymentMethod> findAll() {
        return db.query("SELECT id, name FROM payment_methods ORDER BY id",
                row -> new PaymentMethod(row.getInt(1), row.getString(2)));
    }

    @Override
    public int countTransactions(int methodId) {
        return (int) db.count("SELECT COUNT(*) FROM transactions WHERE payment_method_id = ?", methodId);
    }
}
