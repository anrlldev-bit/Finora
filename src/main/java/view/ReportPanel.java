package view;

import app.AppContext;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Month;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;
import model.FinancialReport;
import model.SavingsGoal;
import service.ReportService.Summary;
import view.Card.Charts;
import view.Card.FinancialChartCard;
import view.Card.SummaryCard;
import view.MainFrame.BasePanel;
import view.ModalDialog.ToastNotification;
import view.Theme.Icons;
import view.Ui.FilterDropdown;
import view.Ui.Layouts;
import view.Ui.PrimaryButton;

/** Layar laporan bulanan dengan grafik dan ekspor CSV. */
class ReportPanel extends BasePanel {
    private final FilterDropdown<Month> month = new FilterDropdown<>("reportMonth",
            m -> m.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
    private final FilterDropdown<Integer> year = new FilterDropdown<>("reportYear", String::valueOf);
    private final JProgressBar loading = new JProgressBar();
    private final JPanel body = holder();
    private final JButton export;
    private boolean syncing;

    private final javax.swing.JComponent actions;

    ReportPanel(AppContext app, MainFrame frame) {
        super(app, frame);
        for (Month m : Month.values()) {
            month.addItem(m);
        }
        for (int y = Year.now().getValue() + 1; y >= 2000; y--) {
            year.addItem(y);
        }
        month.addActionListener(e -> pick());
        year.addActionListener(e -> pick());
        export = new PrimaryButton("Export CSV", this::export);
        loading.setIndeterminate(true);
        loading.setVisible(false);

        actions = Ui.inline(loading, month, year, export);
        page.block(body);
    }

    @Override
    javax.swing.JComponent headerActions() {
        return actions;
    }

    @Override
    String subtitle() {
        return "Your month in charts.";
    }

    private void pick() {
        if (!syncing) {
            Ui.run(this, () -> frame.setMonth(
                    YearMonth.of((Integer) year.getSelectedItem(), (Month) month.getSelectedItem())));
        }
    }

    /** Membuat laporan bulan terpilih lalu menampilkannya. */
    @Override
    void refresh() {
        syncing = true;
        month.setSelectedItem(frame.month().getMonth());
        year.setSelectedItem(frame.month().getYear());
        syncing = false;

        FinancialReport report = app.reports().monthlyReport(frame.month());
        Summary s = app.reports().summary(frame.month());
        Layouts.Page sections = new Layouts.Page();
        sections.setBorder(null);
        sections.block(Layouts.row(900, 2, new int[]{1, 1, 1, 1},
                new SummaryCard("Monthly income", money(report.getTotalIncome()), "down",
                        SummaryCard.change(s.income(), s.previousIncome(), true, false)),
                new SummaryCard("Monthly expenses", money(report.getTotalExpense()), "up",
                        SummaryCard.change(s.expense(), s.previousExpense(), false, false)),
                new SummaryCard(Card.Tone.DARK, "Net", money(report.getNet()), "wallet",
                        Ui.label(report.getTransactions().size() + " transaction(s)", Theme.CAPTION,
                                java.awt.Font.PLAIN, Theme.LIME)),
                new SummaryCard("Saved so far", money(s.saved()), "Savings Goals",
                        SummaryCard.change(s.saved(), s.previousSaved(), true, false))));

        sections.block(Layouts.row(900, 1, new int[]{2, 1},
                new FinancialChartCard("Income vs expense", "12 months to " + frame.month().format(MONTH), null,
                        Charts.comparison(app.reports().monthlyTotals(frame.month(), 12))),
                Card.titled("Expense distribution", "Highest first", null,
                        breakdown(report.getTopSpending(), 6))));
        sections.block(Layouts.row(900, 1, new int[]{2, 1},
                new FinancialChartCard("Spending trend", "Running total through the month", null,
                        Charts.trend(app.reports().cumulativeSpending(report))),
                comparisonCard(s)));

        BigDecimal target = report.getGoals().stream().map(SavingsGoal::getTargetAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        sections.block(new FinancialChartCard("Savings analysis",
                money(app.savings().totalSaved()) + " saved of " + money(target) + " across all goals", null,
                Charts.savings(report.getGoals())));
        replace(body, sections);
    }

    private Card comparisonCard(Summary s) {
        JPanel list = Ui.column();
        compare(list, "Income", "down", s.previousIncome(), s.income(), true);
        compare(list, "Expenses", "up", s.previousExpense(), s.expense(), false);
        compare(list, "Net", "wallet", s.previousIncome().subtract(s.previousExpense()),
                s.income().subtract(s.expense()), true);
        return Card.titled("Monthly comparison", "Against " + frame.month().minusMonths(1).format(MONTH),
                null, Ui.top(list));
    }

    /** Di kiri ikon, nama, dan bulan lalu; di kanan bulan ini beserta perubahannya. */
    private void compare(JPanel list, String name, String icon, BigDecimal before, BigDecimal now,
                         boolean risingIsGood) {
        javax.swing.JLabel badge = new javax.swing.JLabel(Icons.disc(icon, Theme.soft(), Theme.text(), 38));
        JPanel left = new JPanel(new java.awt.BorderLayout(Theme.MD, 0));
        left.setOpaque(false);
        left.add(badge, java.awt.BorderLayout.WEST);
        left.add(Ui.column(Ui.label(name, Theme.BODY, java.awt.Font.BOLD, Theme.text()),
                Ui.muted("Was " + money(before) + " ")), java.awt.BorderLayout.CENTER);

        javax.swing.JLabel amount = Ui.label(money(now), 16f, java.awt.Font.BOLD, Theme.text());
        amount.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        javax.swing.JLabel change;
        if (before.signum() == 0) {
            change = Ui.muted("No earlier data");
        } else {
            double percent = model.Money.percent(now.subtract(before), before.abs());
            boolean good = percent == 0 || percent > 0 == risingIsGood;
            change = Ui.label(String.format(Locale.US, "%+.1f%%", percent), Theme.CAPTION, java.awt.Font.BOLD,
                    good ? Theme.income() : Theme.expense());
        }
        change.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        JPanel right = new JPanel(new java.awt.GridLayout(2, 1, 0, 2));
        right.setOpaque(false);
        right.add(amount);
        right.add(change);

        JPanel row = Ui.row(left, right);
        row.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(list.getComponentCount() == 0 ? 0 : 1, 0, 0, 0,
                        Theme.border()),
                javax.swing.BorderFactory.createEmptyBorder(14, 0, 14, 0)));
        Ui.add(list, row, 0);
    }

    /** Meminta lokasi file lalu menyimpan laporan sebagai CSV. */
    void export() {
        FinancialReport report = app.reports().monthlyReport(frame.month());
        File chosen = frame.askSaveFile(report.getExportFileName());
        if (chosen == null) {
            return;
        }
        boolean typed = chosen.getName().toLowerCase(Locale.ROOT).endsWith(".csv");
        Path file = typed ? chosen.toPath() : Path.of(chosen.getPath() + ".csv");
        // Dialog sistem sudah bertanya untuk nama yang dilihatnya; tanyakan lagi jika .csv
        // ditambahkan.
        if (!typed && file.toFile().exists() && !ModalDialog.confirm(this, "Replace file",
                file.getFileName() + " already exists. Replace it?", "Replace")) {
            return;
        }
        loading.setVisible(true);
        export.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                app.reports().export(report, file);
                return null;
            }

            @Override
            protected void done() {
                loading.setVisible(false);
                export.setEnabled(true);
                try {
                    get();
                    ToastNotification.success(ReportPanel.this, "Report saved to " + file.toAbsolutePath());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    ToastNotification.error(ReportPanel.this, e.getCause().getMessage());
                }
            }
        }.execute();
    }
}
