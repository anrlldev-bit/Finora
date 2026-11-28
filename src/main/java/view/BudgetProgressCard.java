package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.function.Function;
import javax.swing.JLabel;
import javax.swing.JPanel;
import model.BudgetStatus;
import service.BudgetProgress;

/** One budget: category, allocated, spent, remaining, progress and status. */
class BudgetProgressCard extends Card {

    /** Pass null actions for the read-only version used on the dashboard. */
    BudgetProgressCard(BudgetProgress p, Function<BigDecimal, String> money, Runnable edit, Runnable delete) {
        BudgetStatus status = p.status();
        JLabel name = Ui.heading(p.budget().getName());
        name.setIcon(p.budget().isOverall() ? Icons.disc("wallet", Theme.INK, Theme.LIME, 34)
                : CategoryIcons.tile(p.budget().getCategory(), 34));
        name.setIconTextGap(Theme.MD);
        JLabel chip = Ui.label(status.label(), Theme.CAPTION, Font.BOLD, textColor(status));
        add(Ui.row(name, chip), BorderLayout.NORTH);

        BigDecimal remaining = p.remaining();
        JPanel figures = new JPanel(new GridLayout(1, 3, Theme.SM, 0));
        figures.setOpaque(false);
        figures.add(figure("Allocated", money.apply(p.budget().getLimit()), Theme.text()));
        figures.add(figure("Spent", money.apply(p.spent()), Theme.text()));
        figures.add(figure(remaining.signum() < 0 ? "Over by" : "Remaining", money.apply(remaining.abs()),
                remaining.signum() < 0 ? Theme.expense() : Theme.text()));

        JPanel body = Ui.column(figures);
        Ui.add(body, new AnimatedProgress(p.percent(), fillColor(status)), Theme.MD);
        Ui.add(body, Ui.muted(Math.round(p.percent()) + "% used"), Theme.XS);
        add(body, BorderLayout.CENTER);

        if (edit != null) {
            add(Ui.inline(Ui.button("Edit", edit), Ui.button("Delete", delete)), BorderLayout.SOUTH);
            liftOnHover();
        }
    }

    private static JPanel figure(String label, String value, Color color) {
        JLabel amount = Ui.label(value, Theme.BODY, Font.BOLD, color);
        amount.setToolTipText(value);
        return Ui.column(Ui.muted(label), amount);
    }

    static Color fillColor(BudgetStatus status) {
        return switch (status) {
            case SAFE -> Theme.incomeLine();
            case WARNING -> Theme.WARNING_FILL;
            case EXCEEDED -> Theme.EXPENSE_FILL;
        };
    }

    static Color textColor(BudgetStatus status) {
        return switch (status) {
            case SAFE -> Theme.income();
            case WARNING -> Theme.warning();
            case EXCEEDED -> Theme.expense();
        };
    }
}
