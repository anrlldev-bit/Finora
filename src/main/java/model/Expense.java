package model;

import java.math.BigDecimal;

/** Money going out: lowers the balance. */
public class Expense extends Transaction {
    public static final String TYPE = "EXPENSE";

    @Override
    public String getTransactionType() {
        return TYPE;
    }

    @Override
    public BigDecimal calculateBalanceImpact() {
        return getAmount().negate();
    }
}
