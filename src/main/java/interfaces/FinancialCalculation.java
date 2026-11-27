package interfaces;

import java.math.BigDecimal;

public interface FinancialCalculation {
    BigDecimal calculateBalance();

    BigDecimal calculateTotalIncome();

    BigDecimal calculateTotalExpense();
}
