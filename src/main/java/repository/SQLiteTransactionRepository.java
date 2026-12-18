package repository;

import database.DatabaseManager;
import interfaces.TransactionRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import model.Category;
import model.Money;
import model.PaymentMethod;
import model.Transaction.TransactionFactory;
import model.Transaction.TransactionFilter;
import model.Transaction;

/** Penyimpanan transaksi di SQLite. */
public class SQLiteTransactionRepository implements TransactionRepository {
    private static final String SELECT = """
            SELECT t.id, t.title, t.amount_cents, t.type, t.date, t.description,
                   c.id AS cid, c.name AS cname, c.type AS ctype, c.icon, c.color,
                   p.id AS pid, p.name AS pname
            FROM transactions t
            JOIN categories c ON c.id = t.category_id
            JOIN payment_methods p ON p.id = t.payment_method_id
            """;

    private final DatabaseManager db;

    public SQLiteTransactionRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public Transaction save(Transaction t) {
        db.inTransaction(() -> t.setId(db.insert(
                "INSERT INTO transactions(title, amount_cents, type, category_id,"
                        + " payment_method_id, date, description) VALUES (?, ?, ?, ?, ?, ?, ?)",
                t.getTitle(), Money.toCents(t.getAmount()), t.getTransactionType(),
                t.getCategory().getId(), t.getPaymentMethod().getId(), t.getDate().toString(),
                t.getDescription())));
        return t;
    }

    @Override
    public void update(Transaction t) {
        db.update("UPDATE transactions SET title = ?, amount_cents = ?, type = ?, category_id = ?,"
                        + " payment_method_id = ?, date = ?, description = ? WHERE id = ?",
                t.getTitle(), Money.toCents(t.getAmount()), t.getTransactionType(),
                t.getCategory().getId(), t.getPaymentMethod().getId(), t.getDate().toString(),
                t.getDescription(), t.getId());
    }

    @Override
    public void delete(int id) {
        db.update("DELETE FROM transactions WHERE id = ?", id);
    }

    @Override
    public Optional<Transaction> findById(int id) {
        return db.query(SELECT + " WHERE t.id = ?", this::map, id).stream().findFirst();
    }

    /** Menyusun query sesuai filter; hanya kriteria yang diisi yang ditambahkan. */
    @Override
    public List<Transaction> find(TransactionFilter filter) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (filter.keyword() != null && !filter.keyword().isBlank()) {
            // instr() memperlakukan % dan _ sebagai karakter biasa, berbeda dengan LIKE.
            sql.append(" AND (instr(lower(t.title), lower(?)) > 0"
                    + " OR instr(lower(t.description), lower(?)) > 0)");
            params.add(filter.keyword().trim());
            params.add(filter.keyword().trim());
        }
        if (filter.type() != null) {
            sql.append(" AND t.type = ?");
            params.add(filter.type());
        }
        if (filter.categoryId() != null) {
            sql.append(" AND t.category_id = ?");
            params.add(filter.categoryId());
        }
        if (filter.from() != null) {
            sql.append(" AND t.date >= ?");
            params.add(filter.from().toString());
        }
        if (filter.to() != null) {
            sql.append(" AND t.date <= ?");
            params.add(filter.to().toString());
        }
        sql.append(" ORDER BY t.date DESC, t.id DESC");
        return db.query(sql.toString(), this::map, params.toArray());
    }

    /** Factory mengembalikan subclass yang sesuai dengan kode jenis yang tersimpan. */
    private Transaction map(ResultSet row) throws SQLException {
        Transaction t = TransactionFactory.create(row.getString("type"));
        t.setId(row.getInt("id"));
        t.setTitle(row.getString("title"));
        t.setAmount(Money.fromCents(row.getLong("amount_cents")));
        t.setCategory(new Category(row.getInt("cid"), row.getString("cname"),
                row.getString("ctype"), row.getString("icon"), row.getString("color")));
        t.setPaymentMethod(new PaymentMethod(row.getInt("pid"), row.getString("pname")));
        t.setDate(LocalDate.parse(row.getString("date")));
        t.setDescription(row.getString("description"));
        return t;
    }
}
