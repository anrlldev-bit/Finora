package model;

import interfaces.Exportable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Rangkuman keuangan satu bulan yang dapat diekspor ke CSV. */
public class FinancialReport implements Exportable {
    private final YearMonth month;
    private final List<Transaction> transactions;
    private final List<SavingsGoal> goals;
    private final Wallet wallet;

    public FinancialReport(YearMonth month, List<Transaction> transactions, List<SavingsGoal> goals) {
        this.month = month;
        this.transactions = new ArrayList<>(transactions);
        this.goals = new ArrayList<>(goals);
        this.wallet = new Wallet(transactions);
    }

    public YearMonth getMonth() {
        return month;
    }

    public List<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }

    public List<SavingsGoal> getGoals() {
        return new ArrayList<>(goals);
    }

    public BigDecimal getTotalIncome() {
        return wallet.calculateTotalIncome();
    }

    public BigDecimal getTotalExpense() {
        return wallet.calculateTotalExpense();
    }

    public BigDecimal getNet() {
        return wallet.calculateBalance();
    }

    public Map<Category, BigDecimal> getExpensesByCategory() {
        return wallet.expensesByCategory();
    }

    /** Kategori pengeluaran, diurutkan dari yang terbesar. */
    public List<Map.Entry<Category, BigDecimal>> getTopSpending() {
        List<Map.Entry<Category, BigDecimal>> entries =
                new ArrayList<>(getExpensesByCategory().entrySet());
        entries.sort(Map.Entry.<Category, BigDecimal>comparingByValue(Comparator.reverseOrder()));
        return entries;
    }

    /** Menyusun isi CSV: ringkasan, per kategori, daftar transaksi, lalu target tabungan. */
    @Override
    public String exportToCSV() {
        StringBuilder csv = new StringBuilder();
        row(csv, "Finora monthly report", month.toString());
        row(csv, "Total income", getTotalIncome().toPlainString());
        row(csv, "Total expenses", getTotalExpense().toPlainString());
        row(csv, "Net", getNet().toPlainString());
        csv.append("\r\n");
        row(csv, "Category", "Spent", "Share %");
        for (Map.Entry<Category, BigDecimal> entry : getTopSpending()) {
            row(csv, entry.getKey().getName(), entry.getValue().toPlainString(),
                    percent(Money.percent(entry.getValue(), getTotalExpense())));
        }
        csv.append("\r\n");
        row(csv, "ID", "Date", "Type", "Title", "Category", "Payment method", "Amount",
                "Balance impact", "Description");
        for (Transaction t : transactions) {
            row(csv, String.valueOf(t.getId()), t.getDate().toString(), t.getTransactionType(),
                    t.getTitle(), t.getCategory().getName(), t.getPaymentMethod().getName(),
                    t.getAmount().toPlainString(), t.calculateBalanceImpact().toPlainString(),
                    t.getDescription());
        }
        csv.append("\r\n");
        row(csv, "Savings goal", "Saved", "Target", "Progress %", "Deadline");
        for (SavingsGoal goal : goals) {
            row(csv, goal.getName(), goal.getCurrentAmount().toPlainString(),
                    goal.getTargetAmount().toPlainString(), percent(goal.getProgressPercent()),
                    goal.getDeadline().toString());
        }
        return csv.toString();
    }

    @Override
    public String getExportFileName() {
        return "finora-report-" + month + "-exported-" + LocalDate.now() + ".csv";
    }

    private static String percent(double value) {
        return String.format(Locale.US, "%.1f", value);
    }

    /** Menambahkan satu baris CSV yang dipisahkan koma. */
    private static void row(StringBuilder csv, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                csv.append(',');
            }
            csv.append(escape(cells[i]));
        }
        csv.append("\r\n");
    }

    /**
     * Mengapit isi sel dengan tanda kutip dan mencegah spreadsheet menjalankan teks pengguna
     * sebagai rumus.
     */
    private static String escape(String cell) {
        String value = cell;
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0
                && !value.matches("-?\\d+(\\.\\d+)?")) {
            value = "'" + value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
