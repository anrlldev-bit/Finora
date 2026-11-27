package interfaces;

import java.util.List;
import java.util.Optional;
import model.Transaction;
import model.TransactionFilter;

public interface TransactionRepository {
    Transaction save(Transaction transaction);

    void update(Transaction transaction);

    void delete(int id);

    Optional<Transaction> findById(int id);

    /** Newest first. */
    List<Transaction> find(TransactionFilter filter);
}
