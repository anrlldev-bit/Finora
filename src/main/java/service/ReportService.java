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
import model.TransactionFilter;
import model.Wallet;

/** Builds reports and chart series from stored data, and writes exports. */
public class ReportService {

    public record MonthTotal(YearMonth month, BigDecimal income, BigDecimal expense) {
    }

    private final TransactionRepository transactions;
    private final SavingsRepository savings;

    public ReportService(TransactionRepository transactions, SavingsRepository savings) {
        this.transactions = transactions;
        this.savings = savings;
    }

    public FinancialReport monthlyReport(YearMonth month) {
        return new FinancialReport(month,
                transactions.find(TransactionFilter.between(month.atDay(1), month.atEndOfMonth())),
                savings.findAll());
    }

    /** Income and expense for count months ending at last, oldest first. */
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

    /** Running total of spending for each day of the month. */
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

    /** Writes any Exportable as UTF-8 with a BOM so spreadsheet apps read it correctly. */
    public void export(Exportable exportable, Path file) {
        try {
            Files.writeString(file, "﻿" + exportable.exportToCSV(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FinoraException("Could not save the file. Is it open in another program?", e);
        }
    }
}
