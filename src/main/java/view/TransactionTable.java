package view;

import java.awt.Component;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import model.Currency;
import model.Transaction;

/** Sortable transaction history with coloured, signed amounts. */
class TransactionTable extends JTable {
    private static final String[] COLUMNS = {"Date", "Title", "Category", "Type", "Payment method", "Amount"};

    private final Model model = new Model();

    TransactionTable() {
        setModel(model);
        setAutoCreateRowSorter(true);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        getTableHeader().setReorderingAllowed(false);
        setDefaultRenderer(String.class, new Renderer());
        setDefaultRenderer(LocalDate.class, new Renderer());
        setDefaultRenderer(BigDecimal.class, new Renderer());
        int[] widths = {90, 200, 130, 80, 120, 130};
        for (int i = 0; i < widths.length; i++) {
            getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    void show(List<Transaction> rows, Currency currency) {
        model.rows = new ArrayList<>(rows);
        model.currency = currency;
        model.fireTableDataChanged();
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
            return column == 0 ? LocalDate.class : column == 5 ? BigDecimal.class : String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            Transaction t = rows.get(row);
            return switch (column) {
                case 0 -> t.getDate();
                case 1 -> t.getTitle();
                case 2 -> t.getCategory().getName();
                case 3 -> TypeRenderer.label(t.getTransactionType());
                case 4 -> t.getPaymentMethod().getName();
                default -> t.calculateBalanceImpact();
            };
        }
    }

    private class Renderer extends DefaultTableCellRenderer {
        Renderer() {
            putClientProperty("html.disable", Boolean.TRUE);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            JLabel cell = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus,
                    row, column);
            int modelColumn = table.convertColumnIndexToModel(column);
            Transaction t = model.rows.get(table.convertRowIndexToModel(row));
            cell.setIcon(modelColumn == 2 ? Ui.badge(t.getCategory(), 20) : null);
            cell.setHorizontalAlignment(modelColumn == 5 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            cell.setFont(table.getFont().deriveFont(modelColumn == 5 ? Font.BOLD : Font.PLAIN));
            if (value instanceof BigDecimal amount) {
                cell.setText((amount.signum() > 0 ? "+" : "") + model.currency.format(amount));
            }
            if (!selected) {
                boolean coloured = modelColumn == 3 || modelColumn == 5;
                cell.setForeground(!coloured ? Theme.text()
                        : t.calculateBalanceImpact().signum() > 0 ? Theme.income() : Theme.expense());
            }
            return cell;
        }
    }
}
