package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import model.Category;
import model.Money.Currency;
import model.Transaction.TransactionFactory;
import model.Transaction;
import model.Wallet;
import view.Card.SummaryCard;
import view.MainFrame.BasePanel;
import view.ModalDialog.ToastNotification;
import view.ModalDialog.TransactionDialog;
import view.Theme.CategoryIcons;
import view.Theme.Icons;
import view.Ui.DateField;
import view.Ui.EmptyState;
import view.Ui.FilterDropdown;
import view.Ui.Layouts;
import view.Ui.PrimaryButton;

/** Layar riwayat transaksi dengan pencarian, filter, dan urutan. */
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

    /** Menampilkan hasil pencarian yang dimulai dari tempat lain. */
    void search(String keyword) {
        clear();
        search.setText(keyword);
    }

    /** Memuat ulang otomatis saat filter berubah. */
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

    /** Mencari sesuai filter lalu memperbarui tabel dan ringkasan. */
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

    /**
     * Riwayat yang dapat diurutkan, dengan sorotan baris serta aksi edit dan hapus pada tiap baris.
     */
    static class TransactionTable extends JTable {
        static final int TITLE = 0;
        static final int DATE = 2;
        static final int AMOUNT = 4;
        private static final int ACTIONS = 5;
        private static final String[] COLUMNS =
                {"Transaction", "Category", "Date", "Payment method", "Amount", "Actions"};
        private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

        private final Model model = new Model();
        private final Consumer<Transaction> edit;
        private final Consumer<Transaction> delete;
        private int hovered = -1;

        TransactionTable(Consumer<Transaction> edit, Consumer<Transaction> delete) {
            this.edit = edit;
            this.delete = delete;
            setModel(model);
            setName("transactionTable");
            setAutoCreateRowSorter(true);
            setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setFillsViewportHeight(true);
            getTableHeader().setReorderingAllowed(false);
            Renderer renderer = new Renderer();
            setDefaultRenderer(String.class, renderer);
            setDefaultRenderer(LocalDate.class, renderer);
            setDefaultRenderer(BigDecimal.class, renderer);
            int[] widths = {210, 140, 100, 120, 130, 80};
            for (int i = 0; i < widths.length; i++) {
                getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
            ((javax.swing.table.TableRowSorter<?>) getRowSorter()).setSortable(ACTIONS, false);

            TableCellRenderer header = getTableHeader().getDefaultRenderer();
            // Judul kolom mengikuti isinya: uang rata kanan, sisanya rata kiri.
            getTableHeader().setDefaultRenderer((table, value, selected, focus, row, column) -> {
                Component cell = header.getTableCellRendererComponent(table, value, selected, focus, row, column);
                if (cell instanceof JLabel label) {
                    label.setHorizontalAlignment(table.convertColumnIndexToModel(column) >= AMOUNT
                            ? SwingConstants.RIGHT : SwingConstants.LEFT);
                    label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                }
                return cell;
            });

            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    hover(rowAtPoint(e.getPoint()));
                    boolean action = columnAtPoint(e.getPoint()) == ACTIONS && hovered >= 0;
                    setCursor(Cursor.getPredefinedCursor(action ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover(-1);
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    click(e.getPoint(), e.getClickCount());
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
            getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "edit");
            getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "delete");
            getActionMap().put("edit", action(edit));
            getActionMap().put("delete", action(delete));
        }

        private javax.swing.AbstractAction action(Consumer<Transaction> consumer) {
            return new javax.swing.AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent e) {
                    Transaction selected = selected();
                    if (selected != null) {
                        Ui.run(TransactionTable.this, () -> consumer.accept(selected));
                    }
                }
            };
        }

        private void click(Point point, int count) {
            int row = rowAtPoint(point);
            int column = columnAtPoint(point);
            if (row < 0) {
                return;
            }
            Transaction t = model.rows.get(convertRowIndexToModel(row));
            if (column == ACTIONS) {
                Rectangle cell = getCellRect(row, column, false);
                Consumer<Transaction> chosen = point.x < cell.x + cell.width - 40 ? edit : delete;
                Ui.run(this, () -> chosen.accept(t));
            } else if (count == 2) {
                Ui.run(this, () -> edit.accept(t));
            }
        }

        private void hover(int row) {
            if (row != hovered) {
                hovered = row;
                repaint();
            }
        }

        void show(List<Transaction> rows, Currency currency) {
            model.rows = new ArrayList<>(rows);
            model.currency = currency;
            model.fireTableDataChanged();
        }

        void sortBy(int column, boolean ascending) {
            getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(column,
                    ascending ? SortOrder.ASCENDING : SortOrder.DESCENDING)));
        }

        Transaction selected() {
            int row = getSelectedRow();
            return row < 0 ? null : model.rows.get(convertRowIndexToModel(row));
        }

        /** Model data tabel: menentukan kolom dan isi setiap sel. */
        private static class Model extends AbstractTableModel {
            private List<Transaction> rows = new ArrayList<>();
            private Currency currency = Currency.IDR;

            @Override
            public int getRowCount() {
                return rows.size();
            }

            @Override
            public int getColumnCount() {
                return COLUMNS.length;
            }

            @Override
            public String getColumnName(int column) {
                return COLUMNS[column];
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return column == DATE ? LocalDate.class : column == AMOUNT ? BigDecimal.class : String.class;
            }

            @Override
            public Object getValueAt(int row, int column) {
                Transaction t = rows.get(row);
                return switch (column) {
                    case TITLE -> t.getTitle();
                    case 1 -> t.getCategory().getName();
                    case DATE -> t.getDate();
                    case 3 -> t.getPaymentMethod().getName();
                    case AMOUNT -> t.calculateBalanceImpact();
                    default -> "";
                };
            }
        }

        /** Mengatur tampilan setiap sel tabel. */
        private class Renderer extends DefaultTableCellRenderer {
            private boolean actions;

            Renderer() {
                putClientProperty("html.disable", Boolean.TRUE);
            }

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, false, row, column);
                int modelColumn = table.convertColumnIndexToModel(column);
                Transaction t = model.rows.get(table.convertRowIndexToModel(row));
                boolean income = t.calculateBalanceImpact().signum() > 0;
                actions = modelColumn == ACTIONS;
                setBackground(selected ? table.getSelectionBackground()
                        : row == hovered ? Theme.soft() : Theme.surface());
                setIcon(modelColumn == TITLE ? CategoryIcons.tile(t.getCategory(), 34) : null);
                setIconTextGap(Theme.MD);
                setHorizontalAlignment(modelColumn == AMOUNT ? SwingConstants.RIGHT : SwingConstants.LEFT);
                setFont(Theme.font(modelColumn == AMOUNT || modelColumn == TITLE ? Font.BOLD : Font.PLAIN,
                        Theme.BODY));
                setForeground(modelColumn == AMOUNT ? (income ? Theme.income() : Theme.expense())
                        : modelColumn == TITLE ? Theme.text() : Theme.muted());
                if (value instanceof BigDecimal amount) {
                    setText((amount.signum() > 0 ? "+" : "") + model.currency.format(amount));
                } else if (value instanceof LocalDate date) {
                    setText(date.format(DAY));
                }
                return this;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (actions) {
                    int y = (getHeight() - 16) / 2;
                    Icons.line("edit", Theme.muted(), 16).paintIcon(this, g, getWidth() - 64, y);
                    Icons.line("trash", Theme.expense(), 16).paintIcon(this, g, getWidth() - 28, y);
                }
            }
        }
    }
}
