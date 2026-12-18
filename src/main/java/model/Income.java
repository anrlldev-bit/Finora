package model;

import java.math.BigDecimal;

/** Uang masuk: menambah saldo. */
public class Income extends Transaction {
    public static final String TYPE = "INCOME";

    @Override
    public String getTransactionType() {
        return TYPE;
    }

    /** Pemasukan bernilai positif (contoh polymorphism). */
    @Override
    public BigDecimal calculateBalanceImpact() {
        return getAmount();
    }
}
