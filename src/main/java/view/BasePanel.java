package view;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import model.Category;
import model.Money;

/** A screen: scrollable content that reloads itself from the services. */
abstract class BasePanel extends JPanel {
    static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    protected final AppContext app;
    protected final MainFrame frame;
    protected final Layouts.Page page = new Layouts.Page();

    BasePanel(AppContext app, MainFrame frame) {
        super(new BorderLayout());
        this.app = app;
        this.frame = frame;
        setBackground(Theme.background());
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Theme.background());
        add(scroll, BorderLayout.CENTER);
    }

    /** Reloads everything shown from the database. */
    abstract void refresh();

    /** Page controls shown in the header, or null. */
    javax.swing.JComponent headerActions() {
        return null;
    }

    /** One line under the page title. */
    abstract String subtitle();

    protected String money(BigDecimal value) {
        return app.settings().user().getCurrency().format(value);
    }

    protected static void replace(JPanel holder, JComponent content) {
        holder.removeAll();
        holder.add(content);
        holder.revalidate();
        holder.repaint();
    }

    protected static JPanel holder() {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        return holder;
    }

    /** Donut with a list of categories, their share and amount. */
    protected JComponent breakdown(List<Map.Entry<Category, BigDecimal>> spending, int rows) {
        if (spending.isEmpty()) {
            return new EmptyState("Budgets", "No expenses", "Spending by category appears here.");
        }
        BigDecimal total = spending.stream().map(Map.Entry::getValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        JPanel list = Ui.column();
        for (Map.Entry<Category, BigDecimal> entry : spending.stream().limit(rows).toList()) {
            JLabel name = Ui.body(entry.getKey().getName() + "  "
                    + Math.round(Money.percent(entry.getValue(), total)) + "%");
            name.setIcon(Icons.text("", java.awt.Color.decode(entry.getKey().getColor()), Theme.text(), 10));
            name.setIconTextGap(Theme.SM);
            Ui.add(list, Ui.row(name, Ui.label(money(entry.getValue()), Theme.CAPTION, Font.BOLD,
                    Theme.text())), Theme.SM);
        }
        if (spending.size() > rows) {
            Ui.add(list, Ui.muted("+" + (spending.size() - rows) + " more in Financial Reports"), Theme.SM);
        }
        JPanel panel = new JPanel(new BorderLayout(0, Theme.MD));
        panel.setOpaque(false);
        panel.add(Charts.donut(spending, 170), BorderLayout.CENTER);
        panel.add(list, BorderLayout.SOUTH);
        return panel;
    }
}
