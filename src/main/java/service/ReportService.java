package service;

import exception.FinoraException;
import interfaces.Exportable;
import interfaces.SavingsRepository;
import interfaces.TransactionRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import model.FinancialReport;
import model.Transaction.TransactionFilter;
import model.Wallet;

/** Menyusun laporan dan data grafik dari data tersimpan, serta menulis file ekspor. */
public class ReportService {

    /** Angka satu bulan yang disandingkan dengan bulan sebelumnya. */
    public record Summary(BigDecimal balance, BigDecimal previousBalance,
                          BigDecimal income, BigDecimal previousIncome,
                          BigDecimal expense, BigDecimal previousExpense,
                          BigDecimal saved, BigDecimal previousSaved) {
    }

    /** Total pemasukan dan pengeluaran satu bulan, dipakai grafik. */
    public record MonthTotal(YearMonth month, BigDecimal income, BigDecimal expense) {
    }

    private final TransactionRepository transactions;
    private final SavingsRepository savings;

    public ReportService(TransactionRepository transactions, SavingsRepository savings) {
        this.transactions = transactions;
        this.savings = savings;
    }

    /** Mengumpulkan transaksi dan target tabungan untuk laporan satu bulan. */
    public FinancialReport monthlyReport(YearMonth month) {
        return new FinancialReport(month,
                transactions.find(TransactionFilter.between(month.atDay(1), month.atEndOfMonth())),
                savings.findAll());
    }

    /** Membandingkan bulan yang dipilih dengan bulan sebelumnya. */
    public Summary summary(YearMonth month) {
        List<MonthTotal> two = monthlyTotals(month, 2);
        LocalDate end = month.atEndOfMonth();
        LocalDate previousEnd = month.minusMonths(1).atEndOfMonth();
        return new Summary(balanceUpTo(end), balanceUpTo(previousEnd),
                two.get(1).income(), two.get(0).income(),
                two.get(1).expense(), two.get(0).expense(),
                savings.totalSavedUpTo(end), savings.totalSavedUpTo(previousEnd));
    }

    /** Saldo dari seluruh transaksi sampai tanggal tersebut. */
    private BigDecimal balanceUpTo(LocalDate date) {
        return new Wallet(transactions.find(TransactionFilter.between(null, date))).calculateBalance();
    }

    /**
     * Pemasukan dan pengeluaran untuk sejumlah bulan (count) yang berakhir pada bulan last, dari
     * yang terlama.
     */
    public List<MonthTotal> monthlyTotals(YearMonth last, int count) {
        List<MonthTotal> result = new ArrayList<>();
        for (int i = count - 1; i >= 0; i--) {
            YearMonth month = last.minusMonths(i);
            Wallet wallet = new Wallet(transactions.find(
                    TransactionFilter.between(month.atDay(1), month.atEndOfMonth())));
            result.add(new MonthTotal(month, wallet.calculateTotalIncome(),
                    wallet.calculateTotalExpense()));
        }
        return result;
    }

    /** Total pengeluaran berjalan untuk setiap hari dalam satu bulan. */
    public List<Map.Entry<LocalDate, BigDecimal>> cumulativeSpending(FinancialReport report) {
        List<Map.Entry<LocalDate, BigDecimal>> result = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        YearMonth month = report.getMonth();
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            total = total.add(new Wallet(report.getTransactions().stream()
                    .filter(t -> t.getDate().equals(date)).toList()).calculateTotalExpense());
            result.add(Map.entry(date, total));
        }
        return result;
    }

    /**
     * Menulis objek Exportable apa pun sebagai UTF-8 dengan BOM agar terbaca benar oleh aplikasi
     * spreadsheet.
     */
    public void export(Exportable exportable, Path file) {
        try {
            Files.writeString(file, "﻿" + exportable.exportToCSV(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FinoraException("Could not save the file. Is it open in another program?", e);
        }
    }
}
