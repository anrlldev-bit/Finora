package view;

import app.AppContext;
import java.awt.Dimension;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.Category;
import model.Transaction;
import model.TransactionFactory;
import model.Wallet;

class TransactionPanel extends BasePanel {
    private final JTextField search = new JTextField(16);
    private final JComboBox<String> type = new JComboBox<>();
    private final JComboBox<Object> category = new JComboBox<>();
    private final JTextField from = new JTextField(9);
    private final JTextField to = new JTextField(9);
    private final TransactionTable table = new TransactionTable();
    private final JLabel summary = Ui.muted(" ");
    private boolean loading;

    TransactionPanel(AppContext app) {
        super(app);
        search.setName("search");
        type.setName("typeFilter");
        category.setName("categoryFilter");
        from.setName("fromFilter");
        to.setName("toFilter");
        table.setName("transactionTable");
        search.putClientProperty("JTextField.placeholderText", "Search title or description");
        from.putClientProperty("JTextField.placeholderText", "YYYY-MM-DD");
        to.putClientProperty("JTextField.placeholderText", "YYYY-MM-DD");
        type.setRenderer(new TypeRenderer());
        type.addItem(null);
        TransactionFactory.types().forEach(type::addItem);

        Ui.Toolbar filters = new Ui.Toolbar();
        filters.add(search);
        filters.add(type);
        filters.add(category);
        filters.add(new JLabel("From"));
        filters.add(from);
        filters.add(new JLabel("to"));
        filters.add(to);
        filters.add(Ui.button("Apply dates", this::reload));
        filters.add(Ui.button("Clear filters", this::clear));

        Ui.Toolbar actions = new Ui.Toolbar();
        actions.add(Ui.primary("+ Add transaction",
                () -> TransactionDialog.open(this, app, null, this::refresh)));
        actions.add(Ui.button("Edit", this::edit));
        actions.add(Ui.button("Delete", this::delete));
        actions.add(Ui.muted("Click a column header to sort."));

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
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Ui.run(TransactionPanel.this, TransactionPanel.this::edit);
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(300, 460));
        page.addBlock(filters);
        page.addBlock(actions);
        page.addBlock(scroll);
        page.addBlock(summary);
    }

    @Override
    void refresh() {
        loading = true;
        Object selected = category.getSelectedItem();
        category.removeAllItems();
        category.addItem("All categories");
        app.categories().findAll().forEach(category::addItem);
        if (selected instanceof Category) {
            category.setSelectedItem(selected);
        }
        loading = false;
        reload();
    }

    private void autoReload() {
        if (!loading) {
            Ui.run(this, this::reload);
        }
    }

    private void reload() {
        Category chosen = category.getSelectedItem() instanceof Category c ? c : null;
        List<Transaction> rows = app.transactions().search(app.transactions().filter(
                search.getText(), (String) type.getSelectedItem(), chosen, from.getText(), to.getText()));
        table.show(rows, app.settings().user().getCurrency());
        Wallet wallet = new Wallet(rows);
        summary.setText(rows.isEmpty() ? "No transactions match. Add one or clear the filters."
                : rows.size() + " transaction(s)   Income " + money(wallet.calculateTotalIncome())
                        + "   Expenses " + money(wallet.calculateTotalExpense())
                        + "   Net " + money(wallet.calculateBalance()));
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

    private Transaction requireSelection() {
        Transaction selected = table.selected();
        if (selected == null) {
            Ui.error(this, "Select a transaction in the table first.");
        }
        return selected;
    }

    private void edit() {
        Transaction selected = requireSelection();
        if (selected != null) {
            TransactionDialog.open(this, app, selected, this::refresh);
        }
    }

    private void delete() {
        Transaction selected = requireSelection();
        if (selected != null && Ui.confirm(this, "Delete transaction",
                "Delete \"" + selected.getTitle() + "\" (" + money(selected.getAmount()) + ")?")) {
            app.transactions().delete(selected.getId());
            refresh();
            Ui.success(this, "Transaction deleted");
        }
    }
}
