package interfaces;

import java.util.List;
import model.Category;

public interface CategoryRepository {
    Category save(Category category);

    void update(Category category);

    List<Category> findAll();

    int countTransactions(int categoryId);

    /** Deletes the category, first moving its transactions to replacementId when given. Atomic. */
    void delete(int categoryId, Integer replacementId);
}
