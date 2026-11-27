package view;

import app.AppContext;
import java.awt.GridLayout;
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
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;
import model.FinancialReport;
import model.SavingsGoal;
import service.ReportService.Summary;

class ReportPanel extends BasePanel {
    private final FilterDropdown<Month> month = new FilterDropdown<>("reportMonth",
            m -> m.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
    private final FilterDropdown<Integer> year = new FilterDropdown<>("reportYear", String::valueOf);
    private final JProgressBar loading = new JProgressBar();
    private final JPanel body = holder();
    private final JButton export;
    private boolean syncing;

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

        page.block(Ui.row(Ui.inline(month, year, loading), Ui.inline(export)));
        page.block(body);
    }

    @Override
    String subtitle() {
        return "Analyse income, spending and savings from your records.";
    }

    private void pick() {
        if (!syncing) {
            Ui.run(this, () -> frame.setMonth(
                    YearMonth.of((Integer) year.getSelectedItem(), (Month) month.getSelectedItem())));
        }
    }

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
        JPanel table = new JPanel(new GridLayout(0, 3, Theme.SM, Theme.GAP));
        table.setOpaque(false);
        table.add(Ui.muted(""));
        table.add(Ui.muted(frame.month().minusMonths(1).format(MONTH)));
        table.add(Ui.muted(frame.month().format(MONTH)));
        compare(table, "Income", s.previousIncome(), s.income());
        compare(table, "Expenses", s.previousExpense(), s.expense());
        compare(table, "Net", s.previousIncome().subtract(s.previousExpense()),
                s.income().subtract(s.expense()));
        return Card.titled("Monthly comparison", "Against the previous month", null, Ui.top(table));
    }

    private void compare(JPanel table, String name, BigDecimal before, BigDecimal now) {
        table.add(Ui.body(name));
        table.add(Ui.muted(money(before)));
        table.add(Ui.label(money(now), Theme.BODY, java.awt.Font.BOLD, Theme.text()));
    }

    void export() {
        FinancialReport report = app.reports().monthlyReport(frame.month());
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(report.getExportFileName()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File chosen = chooser.getSelectedFile();
        Path file = chosen.getName().toLowerCase(Locale.ROOT).endsWith(".csv")
                ? chosen.toPath() : Path.of(chosen.getPath() + ".csv");
        if (file.toFile().exists() && !ModalDialog.confirm(this, "Replace file",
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
