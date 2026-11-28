package view;

import java.awt.Component;
import java.awt.Cursor;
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
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import model.Currency;
import model.Transaction;

/** Sortable history with row hover and per-row edit and delete actions. */
class TransactionTable extends JTable {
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
        // Headers follow their column: money to the right, the rest to the left.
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
