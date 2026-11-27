package view;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Previous / next month control. */
class MonthSelector extends JPanel {
    static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final JLabel label = new JLabel("", SwingConstants.CENTER);
    private YearMonth month;

    MonthSelector(YearMonth initial, Consumer<YearMonth> onChange) {
        setOpaque(false);
        month = initial;
        JButton previous = Ui.button("‹", () -> change(month.minusMonths(1), onChange));
        previous.setName("previousMonth");
        previous.setToolTipText("Previous month");
        JButton next = Ui.button("›", () -> change(month.plusMonths(1), onChange));
        next.setName("nextMonth");
        next.setToolTipText("Next month");
        label.setPreferredSize(new java.awt.Dimension(120, 24));
        label.setText(month.format(FORMAT));
        add(previous);
        add(label);
        add(next);
        add(Ui.button("This month", () -> change(YearMonth.now(), onChange)));
    }

    private void change(YearMonth value, Consumer<YearMonth> onChange) {
        month = value;
        label.setText(value.format(FORMAT));
        onChange.accept(value);
    }
}
