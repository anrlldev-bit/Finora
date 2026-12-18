package model;

import interfaces.FinancialCalculation;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Perhitungan saldo atas sekumpulan transaksi. Semua method memakai
 * Transaction.calculateBalanceImpact(), sehingga tidak pernah memeriksa jenis class konkretnya.
 */
public class Wallet implements FinancialCalculation {
    private final List<Transaction> transactions;

    public Wallet(Collection<? extends Transaction> transactions) {
        this.transactions = new ArrayList<>(transactions);
    }

    /** Saldo: jumlah pengaruh semua transaksi. */
    @Override
    public BigDecimal calculateBalance() {
        BigDecimal balance = zero();
        for (Transaction transaction : transactions) {
            balance = balance.add(transaction.calculateBalanceImpact());
        }
        return balance;
    }

    /** Total dari pengaruh yang bernilai positif. */
    @Override
    public BigDecimal calculateTotalIncome() {
        BigDecimal total = zero();
        for (Transaction transaction : transactions) {
            total = total.add(transaction.calculateBalanceImpact().max(zero()));
        }
        return total;
    }

    /** Total dari pengaruh yang bernilai negatif, ditampilkan sebagai angka positif. */
    @Override
    public BigDecimal calculateTotalExpense() {
        BigDecimal total = zero();
        for (Transaction transaction : transactions) {
            total = total.add(transaction.calculateBalanceImpact().negate().max(zero()));
        }
        return total;
    }

    /** Uang yang dibelanjakan per kategori (hanya transaksi yang mengurangi saldo). */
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
