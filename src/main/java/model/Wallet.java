package model;

import interfaces.FinancialCalculation;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Balance calculations over a set of transactions. Every method works through
 * Transaction.calculateBalanceImpact(), so it never checks the concrete class.
 */
public class Wallet implements FinancialCalculation {
    private final List<Transaction> transactions;

    public Wallet(Collection<? extends Transaction> transactions) {
        this.transactions = new ArrayList<>(transactions);
    }

    @Override
    public BigDecimal calculateBalance() {
        BigDecimal balance = zero();
        for (Transaction transaction : transactions) {
            balance = balance.add(transaction.calculateBalanceImpact());
        }
        return balance;
    }

    @Override
    public BigDecimal calculateTotalIncome() {
        BigDecimal total = zero();
        for (Transaction transaction : transactions) {
            total = total.add(transaction.calculateBalanceImpact().max(zero()));
        }
        return total;
    }

    @Override
    public BigDecimal calculateTotalExpense() {
        BigDecimal total = zero();
        for (Transaction transaction : transactions) {
            total = total.add(transaction.calculateBalanceImpact().negate().max(zero()));
        }
        return total;
    }

    /** Money spent per category (only transactions that lower the balance). */
    public Map<Category, BigDecimal> expensesByCategory() {
        Map<Category, BigDecimal> totals = new HashMap<>();
        for (Transaction transaction : transactions) {
            BigDecimal impact = transaction.calculateBalanceImpact();
            if (impact.signum() < 0) {
                totals.merge(transaction.getCategory(), impact.negate(), BigDecimal::add);
            }
        }
        return totals;
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }
}
