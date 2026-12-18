package interfaces;

import java.math.BigDecimal;

/** Kontrak perhitungan saldo, total pemasukan, dan total pengeluaran. */
public interface FinancialCalculation {
    BigDecimal calculateBalance();

    BigDecimal calculateTotalIncome();

    BigDecimal calculateTotalExpense();
}
