package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.Category;
import model.Transaction;
import model.TransactionFactory;
import model.Wallet;

class TransactionPanel extends BasePanel {
    private static final String[] SORTS =
            {"Newest first", "Oldest first", "Highest amount", "Lowest amount", "Title A to Z"};

    private final JTextField search = new JTextField(18);
    private final FilterDropdown<String> type = new FilterDropdown<>("typeFilter", TransactionDialog::typeLabel);
    private final FilterDropdown<Category> category = new FilterDropdown<>("categoryFilter",
            c -> c == null ? "All categories" : c.getName());
    private final FilterDropdown<String> sort = new FilterDropdown<>("sort", s -> s);
    private final DateField from = new DateField();
    private final DateField to = new DateField();
    private final TransactionTable table = new TransactionTable(this::edit, this::delete);
    private final JPanel summary = holder();
    private final JLabel count = Ui.muted(" ");
    private boolean loading;
    private final JPanel results = holder();
    private final JScrollPane scroll = new JScrollPane(table);

    private final javax.swing.JComponent actions;

    TransactionPanel(AppContext app, MainFrame frame) {
        super(app, frame);
        search.setName("search");
        from.setName("fromFilter");
        to.setName("toFilter");
        search.putClientProperty("JTextField.placeholderText", "Search title or description");
        search.putClientProperty("JTextField.leadingIcon", Icons.line("search", Theme.muted(), 14));
        from.putClientProperty("JTextField.placeholderText", "Start date");
        to.putClientProperty("JTextField.placeholderText", "End date");
        type.addItem(null);
        TransactionFactory.types().forEach(type::addItem);
        for (String s : SORTS) {
            sort.addItem(s);
        }

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                autoReload();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                autoReload();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                autoReload();
            }
        });
        type.addActionListener(e -> autoReload());
        category.addActionListener(e -> autoReload());
        from.addActionListener(e -> autoReload());
        to.addActionListener(e -> autoReload());
        sort.addActionListener(e -> applySort());

        JPanel filters = Ui.column(Ui.row(search, Ui.inline(type, category, sort)));
        Ui.add(filters, Ui.row(Ui.inline(Ui.muted("From"), from, Ui.muted("to"), to,
                Ui.button("Clear filters", this::clear)),
                count), Theme.MD);

        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.surface());
        scroll.setPreferredSize(new Dimension(300, 440));
        Card history = new Card();
        history.pad(Theme.GAP);
        history.add(filters, BorderLayout.NORTH);
        history.add(results, BorderLayout.CENTER);

        actions = Ui.inline(new PrimaryButton("Add transaction",
                () -> TransactionDialog.open(this, app, null, null, this::changed)));
        page.block(summary);
        page.block(history);
    }

    @Override
    javax.swing.JComponent headerActions() {
        return actions;
    }

    @Override
    String subtitle() {
        return "Every income and expense.";
    }

    private void changed() {
        refresh();
        frame.refreshChrome();
    }

    @Override
    void refresh() {
        loading = true;
        Object selected = category.getSelectedItem();
        category.removeAllItems();
        category.addItem(null);
        app.categories().findAll().forEach(category::addItem);
        if (selected != null) {
            category.setSelectedItem(selected);
        }
        loading = false;
        reload();
    }

    /** Shows the results of a search started elsewhere. */
    void search(String keyword) {
        clear();
        search.setText(keyword);
    }

    private void autoReload() {
        if (!loading) {
            Ui.run(this, this::reload);
        }
    }

    private void applySort() {
        switch (sort.getSelectedIndex()) {
            case 1 -> table.sortBy(TransactionTable.DATE, true);
            case 2 -> table.sortBy(TransactionTable.AMOUNT, false);
            case 3 -> table.sortBy(TransactionTable.AMOUNT, true);
            case 4 -> table.sortBy(TransactionTable.TITLE, true);
            default -> table.sortBy(TransactionTable.DATE, false);
        }
    }

    private void reload() {
        List<Transaction> rows = app.transactions().search(app.transactions().filter(search.getText(),
                (String) type.getSelectedItem(), (Category) category.getSelectedItem(),
                from.getText(), to.getText()));
        table.show(rows, app.settings().user().getCurrency());
        javax.swing.JComponent view = app.transactions().findAll().isEmpty()
                ? new EmptyState("Transactions", "No transactions yet",
                        "Use Add transaction to record your first income or expense.")
                : scroll;
        view.setPreferredSize(new Dimension(300, 440));
        if (results.getComponentCount() == 0 || results.getComponent(0) != view) {
            replace(results, view);
        }
        Wallet wallet = new Wallet(rows);
        count.setText(rows.isEmpty() ? "No transactions match" : rows.size() + " transaction(s)");
        replace(summary, Layouts.row(700, 1, new int[]{1, 1, 1},
                new SummaryCard("Total income", money(wallet.calculateTotalIncome()), "down",
                        Ui.muted("Matching the filters")),
                new SummaryCard("Total expenses", money(wallet.calculateTotalExpense()), "up",
                        Ui.muted("Matching the filters")),
                new SummaryCard(Card.Tone.DARK, "Net balance", money(wallet.calculateBalance()), "wallet",
                        Ui.label("Income minus expenses", Theme.CAPTION, java.awt.Font.PLAIN, Theme.LIME))));
    }

    private void clear() {
        loading = true;
        search.setText("");
        type.setSelectedIndex(0);
        category.setSelectedIndex(0);
        from.setText("");
        to.setText("");
        loading = false;
        reload();
    }

    private void edit(Transaction selected) {
        TransactionDialog.open(this, app, selected, null, this::changed);
    }

    private void delete(Transaction selected) {
        if (ModalDialog.confirm(this, "Delete transaction",
                "Delete \"" + selected.getTitle() + "\" (" + money(selected.getAmount()) + ")?", "Delete")) {
            app.transactions().delete(selected.getId());
            changed();
            ToastNotification.success(this, "Transaction deleted");
        }
    }
}
