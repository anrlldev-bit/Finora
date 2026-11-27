package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import model.Category;
import model.Money;
import model.SavingsGoal;
import model.Transaction;
import model.TransactionFilter;
import model.Wallet;
import service.BudgetProgress;
import service.InputParser;

class DashboardPanel extends BasePanel {
    private static final String BY_MONTH = "Selected month";
    private static final String CUSTOM = "Custom range";
    private static final String ALL_TIME = "All time";

    private final JComboBox<String> period = new JComboBox<>(new String[]{BY_MONTH, CUSTOM, ALL_TIME});
    private final JTextField from = new JTextField(9);
    private final JTextField to = new JTextField(9);
    private final JPanel body = new JPanel(new BorderLayout());
    private YearMonth month = YearMonth.now();

    DashboardPanel(AppContext app, MainFrame frame) {
        super(app);
        period.setName("period");
        from.setName("dashboardFrom");
        to.setName("dashboardTo");
        from.putClientProperty("JTextField.placeholderText", "YYYY-MM-DD");
        to.putClientProperty("JTextField.placeholderText", "YYYY-MM-DD");
        from.setText(month.atDay(1).toString());
        to.setText(LocalDate.now().toString());

        Ui.Toolbar toolbar = new Ui.Toolbar();
        toolbar.add(new MonthSelector(month, value -> {
            month = value;
            period.setSelectedItem(BY_MONTH);
            refresh();
        }));
        toolbar.add(period);
        JPanel range = Ui.buttons(new JLabel("From "), from, new JLabel("to "), to,
                Ui.button("Apply", this::refresh));
        range.setVisible(false);
        toolbar.add(range);
        toolbar.add(Ui.primary("+ Quick add transaction",
                () -> TransactionDialog.open(this, app, null, this::refresh)));
        toolbar.add(Ui.button("View all transactions", () -> frame.navigate("Transactions")));
        period.addActionListener(e -> {
            range.setVisible(CUSTOM.equals(period.getSelectedItem()));
            Ui.run(this, this::refresh);
        });

        body.setOpaque(false);
        page.addBlock(toolbar);
        page.addBlock(body);
    }

    private TransactionFilter selectedPeriod() {
        if (ALL_TIME.equals(period.getSelectedItem())) {
            return TransactionFilter.all();
        }
        if (CUSTOM.equals(period.getSelectedItem())) {
            return TransactionFilter.between(InputParser.date(from.getText(), "From date"),
                    InputParser.date(to.getText(), "To date"));
        }
        return TransactionFilter.between(month.atDay(1), month.atEndOfMonth());
    }

    @Override
    void refresh() {
        List<Transaction> shown = app.transactions().search(selectedPeriod());
        Wallet wallet = new Wallet(shown);
        BigDecimal balance = app.transactions().totalBalance();
        BigDecimal saved = app.savings().totalSaved();
        String label = BY_MONTH.equals(period.getSelectedItem())
                ? month.format(MonthSelector.FORMAT) : (String) period.getSelectedItem();

        List<BudgetProgress> budgets = app.budgets().progress(month);
        BudgetProgress overall = budgets.stream().filter(p -> p.budget().isOverall())
                .findFirst().orElse(null);

        Ui.Page sections = new Ui.Page();
        sections.setBorder(null);

        Ui.Grid summary = new Ui.Grid(180, 5);
        summary.add(stat("Total balance", money(balance), "All time", Theme.text()));
        summary.add(stat("Income", money(wallet.calculateTotalIncome()), label, Theme.income()));
        summary.add(stat("Expenses", money(wallet.calculateTotalExpense()), label, Theme.expense()));
        summary.add(stat("Savings", money(saved),
                money(balance.subtract(saved)) + " still available", Theme.text()));
        summary.add(overall == null
                ? stat("Remaining budget", "Not set", "Create one under Budgets", Theme.muted())
                : stat("Remaining budget", money(overall.remaining()),
                        overall.status().label() + ", " + Math.round(overall.percent()) + "% used",
                        BudgetPanel.color(overall.status())));
        sections.addBlock(summary);

        List<BudgetProgress> alerts = app.budgets().alerts(month);
        if (!alerts.isEmpty()) {
            JPanel list = Ui.column();
            for (BudgetProgress p : alerts) {
                JLabel warning = Ui.label(p.budget().getName() + ": " + p.status().label() + " ("
                        + money(p.spent()) + " of " + money(p.budget().getLimit()) + ")",
                        13f, Font.PLAIN, BudgetPanel.color(p.status()));
                warning.setIcon(Ui.badge("!", BudgetPanel.color(p.status()), 18));
                list.add(warning);
            }
            sections.addBlock(Ui.card("Budget warnings", list));
        }

        Ui.Grid charts = new Ui.Grid(340, 2);
        charts.add(Ui.card("Income vs expense, last 6 months",
                Charts.incomeVsExpense(app.reports().monthlyTotals(month, 6))));
        List<Map.Entry<Category, BigDecimal>> spending = new java.util.ArrayList<>(
                wallet.expensesByCategory().entrySet());
        spending.sort(Map.Entry.<Category, BigDecimal>comparingByValue().reversed());
        charts.add(Ui.card("Expense distribution", Charts.expenseDistribution(spending)));
        sections.addBlock(charts);

        Ui.Grid lower = new Ui.Grid(340, 2);
        lower.add(Ui.card("Financial overview", overview(wallet, spending)));
        lower.add(Ui.card("Savings summary", savingsSummary()));
        sections.addBlock(lower);

        sections.addBlock(Ui.card("Recent transactions", recent(shown)));
        replace(body, sections);
    }

    private Ui.Card stat(String title, String value, String note, Color color) {
        Ui.Card card = new Ui.Card();
        JLabel amount = Ui.label(value, 20f, Font.BOLD, color);
        amount.setToolTipText(value);
        card.add(Ui.column(Ui.muted(title), amount, Ui.muted(note)));
        return card;
    }

    private JPanel overview(Wallet wallet, List<Map.Entry<Category, BigDecimal>> spending) {
        BigDecimal income = wallet.calculateTotalIncome();
        BigDecimal net = wallet.calculateBalance();
        JPanel grid = new JPanel(new GridLayout(0, 2, 8, 10));
        grid.setOpaque(false);
        line(grid, "Net cash flow", money(net));
        line(grid, "Savings rate", income.signum() == 0 ? "No income yet"
                : Math.round(Money.percent(net, income)) + "% of income kept");
        line(grid, "Largest expense", spending.isEmpty() ? "None"
                : spending.get(0).getKey().getName() + " (" + money(spending.get(0).getValue()) + ")");
        line(grid, "Available to save", money(app.savings().availableBalance()));
        return grid;
    }

    private void line(JPanel grid, String name, String value) {
        grid.add(Ui.muted(name));
        grid.add(Ui.label(value, 13f, Font.BOLD, Theme.text()));
    }

    private java.awt.Component savingsSummaryRow(SavingsGoal goal) {
        return Ui.column(
                Ui.label(goal.getName() + "  " + (long) Math.floor(goal.getProgressPercent()) + "%", 13f,
                        Font.PLAIN, Theme.text()),
                Ui.progress(goal.getProgressPercent(), Theme.income()));
    }

    private javax.swing.JComponent savingsSummary() {
        List<SavingsGoal> goals = app.savings().findAll();
        if (goals.isEmpty()) {
            return Ui.emptyState("No savings goals yet", "Create one under Savings Goals.");
        }
        JPanel list = new JPanel(new GridLayout(0, 1, 0, 8));
        list.setOpaque(false);
        goals.stream().limit(3).forEach(g -> list.add(savingsSummaryRow(g)));
        return list;
    }

    private javax.swing.JComponent recent(List<Transaction> shown) {
        if (shown.isEmpty()) {
            return Ui.emptyState("No transactions in this period",
                    "Use Quick add transaction to record one.");
        }
        List<Transaction> latest = shown.stream().limit(8).toList();
        TransactionTable table = new TransactionTable();
        table.show(latest, app.settings().user().getCurrency());
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(300, 36 + latest.size() * table.getRowHeight()));
        return scroll;
    }
}
