package interfaces;

import java.util.List;
import model.Category;

public interface CategoryRepository {
    Category save(Category category);

    void update(Category category);

    List<Category> findAll();

    int countTransactions(int categoryId);

    /**
     * Menghapus kategori. Jika replacementId diberikan, transaksinya dipindahkan lebih dahulu.
     * Bersifat atomik.
     */
    void delete(int categoryId, Integer replacementId);
}
