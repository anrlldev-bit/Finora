package model;

import java.math.BigDecimal;

/** Uang keluar: mengurangi saldo. */
public class Expense extends Transaction {
    public static final String TYPE = "EXPENSE";

    @Override
    public String getTransactionType() {
        return TYPE;
    }

    /** Pengeluaran bernilai negatif (contoh polymorphism). */
    @Override
    public BigDecimal calculateBalanceImpact() {
        return getAmount().negate();
    }
}
