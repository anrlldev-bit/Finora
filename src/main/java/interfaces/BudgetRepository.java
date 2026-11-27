package interfaces;

import java.time.YearMonth;
import java.util.List;
import model.Budget;

public interface BudgetRepository {
    Budget save(Budget budget);

    void update(Budget budget);

    void delete(int id);

    List<Budget> findByMonth(YearMonth month);
}
