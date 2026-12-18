package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import model.Category;
import model.Expense;
import model.Income;
import model.Transaction.TransactionFilter;
import model.Transaction;
import model.Wallet;
import service.BudgetService.BudgetProgress;
import service.ReportService.Summary;
import service.TransactionService.InputParser;
import view.Card.BudgetProgressCard;
import view.Card.Charts;
import view.Card.FinancialChartCard;
import view.Card.SummaryCard;
import view.MainFrame.BasePanel;
import view.ModalDialog.TransactionDialog;
import view.Theme.CategoryIcons;
import view.Theme.Icons;
import view.Ui.AnimatedProgress;
import view.Ui.DateField;
import view.Ui.EmptyState;
import view.Ui.FilterDropdown;
import view.Ui.IconButton;
import view.Ui.Layouts;
import view.Ui.PrimaryButton;

/** Layar utama: ringkasan, grafik, transaksi terbaru, dan aksi cepat. */
class DashboardPanel extends BasePanel {
    private static final String BY_MONTH = "Selected month";
    private static final String CUSTOM = "Custom range";
    private static final String ALL_TIME = "All time";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final FilterDropdown<String> period = new FilterDropdown<>("period", s -> s);
    private final FilterDropdown<Integer> range = new FilterDropdown<>("range", n -> n + " months");
    private final DateField from = new DateField();
    private final DateField to = new DateField();
    private final JPanel dates;
    private final JPanel body = holder();

    DashboardPanel(AppContext app, MainFrame frame) {
        super(app, frame);
        List.of(BY_MONTH, CUSTOM, ALL_TIME).forEach(period::addItem);
        range.addItem(6);
        range.addItem(12);
        from.setName("dashboardFrom");
        to.setName("dashboardTo");
        from.addActionListener(e -> Ui.run(this, this::refresh));
        to.addActionListener(e -> Ui.run(this, this::refresh));
        from.setText(YearMonth.now().atDay(1).toString());
        to.setText(LocalDate.now().toString());
        dates = Ui.inline(Ui.muted("From"), from, Ui.muted("to"), to);
        dates.setVisible(false);
        period.addActionListener(e -> {
            dates.setVisible(CUSTOM.equals(period.getSelectedItem()));
            Ui.run(this, this::refresh);
        });
        range.addActionListener(e -> Ui.run(this, this::refresh));

        page.block(body);
    }

    @Override
    JComponent headerActions() {
        return period;
    }

    @Override
    String subtitle() {
        return "Welcome back, " + app.settings().user().getName().split(" ")[0] + ".";
    }

    /** Menerjemahkan pilihan periode menjadi filter tanggal. */
    private TransactionFilter selectedPeriod() {
        if (ALL_TIME.equals(period.getSelectedItem())) {
            return TransactionFilter.all();
        }
        if (CUSTOM.equals(period.getSelectedItem())) {
            return TransactionFilter.between(InputParser.date(from.getText(), "From date"),
                    InputParser.date(to.getText(), "To date"));
        }
        return TransactionFilter.between(frame.month().atDay(1), frame.month().atEndOfMonth());
    }

    private void changed() {
        frame.navigate("Dashboard");
    }

    private void addTransaction(String type) {
        TransactionDialog.open(this, app, null, type, this::changed);
    }

    /** Membaca ulang data lalu menyusun seluruh isi dashboard. */
    @Override
    void refresh() {
        List<Transaction> shown = app.transactions().search(selectedPeriod());
        Wallet wallet = new Wallet(shown);
        List<Map.Entry<Category, BigDecimal>> spending = new ArrayList<>(wallet.expensesByCategory().entrySet());
        spending.sort(Map.Entry.<Category, BigDecimal>comparingByValue().reversed());

        Layouts.Page sections = new Layouts.Page();
        sections.setBorder(null);
        if (CUSTOM.equals(period.getSelectedItem())) {
            sections.block(dates);
        }
        sections.block(summaryCards(wallet));
        sections.block(Layouts.row(900, 1, new int[]{2, 1}, activity(),
                Card.titled("Expense breakdown", periodName(), new IconButton("up", "Open reports",
                        () -> frame.navigate("Financial Reports")), breakdown(spending, 4))));
        JPanel side = Ui.column(quickActions());
        Ui.add(side, budgets(), Theme.GAP);
        sections.block(Layouts.row(900, 1, new int[]{2, 1}, recent(shown), Ui.top(side)));
        replace(body, sections);
    }

    private String periodName() {
        return BY_MONTH.equals(period.getSelectedItem())
                ? frame.month().format(MONTH) : (String) period.getSelectedItem();
    }

    /** Empat kartu: saldo, pemasukan, pengeluaran, dan tabungan. */
    private JPanel summaryCards(Wallet wallet) {
        Summary s = app.reports().summary(frame.month());
        boolean byMonth = BY_MONTH.equals(period.getSelectedItem());
        Color light = new Color(0xBDBDBD);
        JLabel balanceNote = SummaryCard.change(s.balance(), s.previousBalance(), true, true);
        JLabel savedNote = SummaryCard.change(s.saved(), s.previousSaved(), true, false);
        JLabel incomeNote = byMonth ? SummaryCard.change(s.income(), s.previousIncome(), true, false)
                : Ui.muted(periodName());
        JLabel expenseNote = byMonth ? SummaryCard.change(s.expense(), s.previousExpense(), false, false)
                : Ui.muted(periodName());
        balanceNote.setToolTipText("Total balance, all time");
        if (s.previousBalance().signum() == 0) {
            balanceNote.setForeground(light);
        }
        return Layouts.row(1000, 2, new int[]{1, 1, 1, 1},
                new SummaryCard(Card.Tone.DARK, "Total balance", money(app.transactions().totalBalance()),
                        "wallet", balanceNote),
                new SummaryCard("Total income", money(wallet.calculateTotalIncome()), "down", incomeNote),
                new SummaryCard("Total expenses", money(wallet.calculateTotalExpense()), "up", expenseNote),
                new SummaryCard("Total savings", money(app.savings().totalSaved()), "Savings Goals", savedNote));
    }

    private FinancialChartCard activity() {
        if (range.getSelectedItem() == null) {
            range.setSelectedIndex(0);
        }
        Summary s = app.reports().summary(frame.month());
        BigDecimal net = s.income().subtract(s.expense());
        JPanel compare = new JPanel(new GridLayout(1, 3, Theme.MD, 0));
        compare.setOpaque(false);
        compare.add(figure("Income in " + frame.month().format(MONTH), money(s.income()), Theme.incomeLine()));
        compare.add(figure("Expenses", money(s.expense()), Theme.EXPENSE_FILL));
        compare.add(figure("Net", money(net), net.signum() >= 0 ? Theme.LIME : Theme.EXPENSE_FILL));
        return new FinancialChartCard("Financial activity", "Income and expenses by month",
                Ui.inline(range),
                Charts.activity(app.reports().monthlyTotals(frame.month(), (Integer) range.getSelectedItem())))
                .footer(compare);
    }

    /** Kotak lembut dengan titik berwarna, keterangan, dan jumlah. */
    private static JPanel figure(String caption, String value, Color dot) {
        JLabel name = Ui.muted(caption);
        name.setIcon(Icons.text("", dot, Theme.INK, 8));
        name.setIconTextGap(Theme.SM);
        JPanel tile = new JPanel(new BorderLayout(0, Theme.XS)) {
            @Override
            protected void paintComponent(java.awt.Graphics graphics) {
                java.awt.Graphics2D g = Icons.smooth(graphics);
                g.setColor(Theme.soft());
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g.dispose();
            }
        };
        tile.setOpaque(false);
        tile.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        tile.add(name, BorderLayout.NORTH);
        tile.add(Ui.label(value, 17f, Font.BOLD, Theme.text()), BorderLayout.SOUTH);
        return tile;
    }

    private Card recent(List<Transaction> shown) {
        JPanel list = Ui.column();
        for (Transaction t : shown.stream().limit(7).toList()) {
            JLabel title = Ui.label(t.getTitle(), Theme.BODY, Font.BOLD, Theme.text());
            boolean income = t.calculateBalanceImpact().signum() > 0;
            JLabel icon = new JLabel(CategoryIcons.tile(t.getCategory(), 38));
            JPanel left = new JPanel(new BorderLayout(Theme.MD, 0));
            left.setOpaque(false);
            left.add(icon, BorderLayout.WEST);
            left.add(Ui.column(title, Ui.muted(t.getCategory().getName() + "  ·  "
                    + t.getDate().format(DAY))), BorderLayout.CENTER);
            JLabel amount = Ui.label((income ? "+" : "") + money(t.calculateBalanceImpact()), Theme.BODY,
                    Font.BOLD, income ? Theme.income() : Theme.expense());
            amount.setIcon(Icons.line(income ? "down" : "up", amount.getForeground(), 12));
            JPanel row = Ui.row(left, amount);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(list.getComponentCount() == 0 ? 0 : 1, 0, 0, 0,
                            Theme.border()),
                    BorderFactory.createEmptyBorder(10, 0, 10, 0)));
            Ui.add(list, row, 0);
        }
        JButton all = Ui.button("View all", () -> frame.navigate("Transactions"));
        return Card.titled("Recent transactions", periodName(), Ui.inline(all), shown.isEmpty()
                ? new EmptyState("Transactions", "No transactions", "Use Add income or Add expense.") : Ui.top(list));
    }

    private Card quickActions() {
        JPanel grid = new JPanel(new GridLayout(2, 2, Theme.SM, Theme.SM));
        grid.setOpaque(false);
        grid.add(new PrimaryButton("Add income", () -> addTransaction(Income.TYPE)));
        grid.add(new PrimaryButton("Add expense", () -> addTransaction(Expense.TYPE)));
        grid.add(Ui.button("Create budget",
                () -> frame.open("Budgets", BudgetPanel.class).create()));
        grid.add(Ui.button("Add savings goal",
                () -> frame.open("Savings Goals", SavingsPanel.class).goalDialog(null)));
        return Card.titled("Quick actions", null, null, Ui.top(grid));
    }

    private JComponent budgets() {
        List<BudgetProgress> progress = app.budgets().progress(frame.month());
        JPanel list = Ui.column();
        for (BudgetProgress p : progress.stream().limit(3).toList()) {
            JLabel name = Ui.label(p.budget().getName(), Theme.BODY, Font.BOLD, Theme.text());
            JLabel left = Ui.label(Math.round(p.percent()) + "%  " + p.status().label(), Theme.CAPTION,
                    Font.BOLD, BudgetProgressCard.textColor(p.status()));
            JPanel item = Ui.column(Ui.row(name, left));
            Ui.add(item, new AnimatedProgress(p.percent(), BudgetProgressCard.fillColor(p.status())), 6);
            Ui.add(item, Ui.muted(money(p.spent()) + " of " + money(p.budget().getLimit()) + ", "
                    + (p.remaining().signum() < 0 ? "over by " + money(p.remaining().negate())
                    : money(p.remaining()) + " left")), 4);
            Ui.add(list, item, list.getComponentCount() == 0 ? 0 : Theme.GAP);
        }
        return Card.titled("Budget overview", frame.month().format(MONTH),
                new IconButton("up", "Manage budgets", () -> frame.navigate("Budgets")),
                progress.isEmpty() ? new EmptyState("Budgets", "No budgets", "Create one with Create budget.") : Ui.top(list));
    }
}
