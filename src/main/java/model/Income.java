package model;

import java.math.BigDecimal;

/** Money coming in: raises the balance. */
public class Income extends Transaction {
    public static final String TYPE = "INCOME";

    @Override
    public String getTransactionType() {
        return TYPE;
    }

    @Override
    public BigDecimal calculateBalanceImpact() {
        return getAmount();
    }
}
