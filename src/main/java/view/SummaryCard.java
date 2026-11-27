package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.Locale;
import javax.swing.JLabel;
import model.Money;

/** Label, large value, comparison with an arrow and a small icon. */
class SummaryCard extends Card {

    SummaryCard(String title, String value, String icon, JLabel note) {
        this(Tone.LIGHT, title, value, icon, note);
    }

    SummaryCard(Tone tone, String title, String value, String icon, JLabel note) {
        super(tone);
        boolean featured = tone == Tone.DARK;
        Color ink = featured ? Color.WHITE : Theme.text();
        JLabel name = Ui.label(title, Theme.BODY, Font.PLAIN, featured ? new Color(0xBDBDBD) : Theme.muted());
        JLabel badge = new JLabel(Icons.disc(icon, featured ? Theme.LIME : Theme.soft(),
                featured ? Theme.INK : Theme.text(), 34));
        JLabel amount = Ui.label(value, Theme.DISPLAY - 2, Font.BOLD, ink);
        amount.setToolTipText(value);
        add(Ui.row(name, badge), BorderLayout.NORTH);
        add(Ui.column(amount, note), BorderLayout.SOUTH);
        liftOnHover();
    }

    /** "+12.5% vs last month", coloured by whether the direction is good news. */
    static JLabel change(BigDecimal now, BigDecimal before, boolean risingIsGood, boolean onDark) {
        Color quiet = onDark ? new Color(0xBDBDBD) : Theme.muted();
        if (before.signum() == 0) {
            return Ui.label("No data last month", Theme.CAPTION, Font.PLAIN, quiet);
        }
        double percent = Money.percent(now.subtract(before), before.abs());
        boolean good = percent == 0 || (percent > 0) == risingIsGood;
        Color color = onDark ? (good ? Theme.LIME : Theme.EXPENSE_FILL) : good ? Theme.income() : Theme.expense();
        JLabel label = Ui.label(String.format(Locale.US, "%+.1f%% vs last month", percent), Theme.CAPTION,
                Font.PLAIN, color);
        if (percent != 0) {
            label.setIcon(Icons.line(percent > 0 ? "up" : "down", color, 12));
        }
        return label;
    }
}
