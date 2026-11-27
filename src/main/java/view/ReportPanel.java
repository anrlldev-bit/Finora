package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Month;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;
import model.Category;
import model.FinancialReport;
import model.Money;
import model.SavingsGoal;

class ReportPanel extends BasePanel {
    private final JComboBox<Month> month = new JComboBox<>(Month.values());
    private final JComboBox<Integer> year = new JComboBox<>();
    private final JProgressBar loading = new JProgressBar();
    private final JPanel body = new JPanel(new BorderLayout());
    private final JButton export;

    ReportPanel(AppContext app) {
        super(app);
        month.setName("reportMonth");
        year.setName("reportYear");
        for (int y = Year.now().getValue() + 1; y >= 2000; y--) {
            year.addItem(y);
        }
        month.setSelectedItem(YearMonth.now().getMonth());
        year.setSelectedItem(Year.now().getValue());
        month.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list,
                        ((Month) value).getDisplayName(TextStyle.FULL, Locale.ENGLISH), index,
                        selected, focus);
            }
        });
        month.addActionListener(e -> Ui.run(this, this::refresh));
        year.addActionListener(e -> Ui.run(this, this::refresh));
        export = Ui.primary("Export CSV", this::export);
        loading.setIndeterminate(true);
        loading.setVisible(false);

        Ui.Toolbar toolbar = new Ui.Toolbar();
        toolbar.add(month);
        toolbar.add(year);
        toolbar.add(export);
        toolbar.add(loading);
        body.setOpaque(false);
        page.addBlock(toolbar);
        page.addBlock(body);
    }

    private YearMonth selected() {
        return YearMonth.of((Integer) year.getSelectedItem(), (Month) month.getSelectedItem());
    }

    @Override
    void refresh() {
        FinancialReport report = app.reports().monthlyReport(selected());
        Ui.Page sections = new Ui.Page();
        sections.setBorder(null);

        Ui.Grid totals = new Ui.Grid(200, 4);
        totals.add(total("Income", money(report.getTotalIncome())));
        totals.add(total("Expenses", money(report.getTotalExpense())));
        totals.add(total("Net", money(report.getNet())));
        totals.add(total("Transactions", String.valueOf(report.getTransactions().size())));
        sections.addBlock(totals);

        Ui.Grid charts = new Ui.Grid(340, 2);
        charts.add(Ui.card("Income vs expense, 12 months to " + selected().format(MonthSelector.FORMAT),
                Charts.incomeVsExpense(app.reports().monthlyTotals(selected(), 12))));
        charts.add(Ui.card("Expense breakdown by category",
                Charts.expenseDistribution(report.getTopSpending())));
        charts.add(Ui.card("Spending trend (running total)",
                Charts.spendingTrend(app.reports().cumulativeSpending(report))));
        charts.add(Ui.card("Highest spending categories", topSpending(report)));
        sections.addBlock(charts);
        sections.addBlock(Ui.card("Savings progress (current)", savings(report.getGoals())));
        replace(body, sections);
    }

    private Ui.Card total(String name, String value) {
        Ui.Card card = new Ui.Card();
        card.add(Ui.column(Ui.muted(name), Ui.label(value, 19f, Font.BOLD, Theme.text())));
        return card;
    }

    private JComponent topSpending(FinancialReport report) {
        List<Map.Entry<Category, BigDecimal>> top = report.getTopSpending();
        if (top.isEmpty()) {
            return Ui.emptyState("No expenses this month", "Nothing to rank yet.");
        }
        JPanel list = new JPanel(new GridLayout(0, 1, 0, 8));
        list.setOpaque(false);
        top.stream().limit(5).forEach(entry -> {
            double share = Money.percent(entry.getValue(), report.getTotalExpense());
            var name = Ui.label(entry.getKey().getName() + "  " + money(entry.getValue()) + "  ("
                    + Math.round(share) + "%)", 13f, Font.PLAIN, Theme.text());
            name.setIcon(Ui.badge(entry.getKey(), 20));
            list.add(Ui.column(name, Ui.progress(share, Theme.expense())));
        });
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(list, BorderLayout.NORTH);
        holder.setPreferredSize(new Dimension(320, Math.max(260, list.getPreferredSize().height)));
        return holder;
    }

    private JComponent savings(List<SavingsGoal> goals) {
        if (goals.isEmpty()) {
            return Ui.emptyState("No savings goals", "Create goals under Savings Goals.");
        }
        JPanel list = new JPanel(new GridLayout(0, 1, 0, 8));
        list.setOpaque(false);
        for (SavingsGoal g : goals) {
            list.add(Ui.column(Ui.label(g.getName() + "  " + money(g.getCurrentAmount()) + " of "
                    + money(g.getTargetAmount()), 13f, Font.PLAIN, Theme.text()),
                    Ui.progress(g.getProgressPercent(), Theme.income())));
        }
        return list;
    }

    private void export() {
        FinancialReport report = app.reports().monthlyReport(selected());
        JFileChooser chooser = new JFileChooser();
        chooser.setName("exportChooser");
        chooser.setSelectedFile(new File(report.getExportFileName()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File chosen = chooser.getSelectedFile();
        Path file = chosen.getName().toLowerCase(Locale.ROOT).endsWith(".csv")
                ? chosen.toPath() : Path.of(chosen.getPath() + ".csv");
        if (file.toFile().exists()
                && !Ui.confirm(this, "Replace file", file.getFileName() + " already exists. Replace it?")) {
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
                    Ui.success(ReportPanel.this, "Report saved to " + file.toAbsolutePath());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Ui.error(ReportPanel.this, e.getCause().getMessage());
                }
            }
        }.execute();
    }
}
