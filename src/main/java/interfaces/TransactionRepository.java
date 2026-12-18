package interfaces;

import java.util.List;
import java.util.Optional;
import model.Transaction.TransactionFilter;
import model.Transaction;

public interface TransactionRepository {
    Transaction save(Transaction transaction);

    void update(Transaction transaction);

    void delete(int id);

    Optional<Transaction> findById(int id);

    /** Urutan dari yang terbaru. */
    List<Transaction> find(TransactionFilter filter);
}
